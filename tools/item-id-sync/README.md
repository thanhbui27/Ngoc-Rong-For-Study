# Align item IDs with the captured JSON

The authority is `Server/resources/reference/server14/item-templates.json`:
599 costume/avatar/mini-pet definitions, not the complete item catalog. V40
puts each of those definitions at its JSON ID. All other items are preserved.
Runtime mini-pet type 21 remains type 21 (the capture calls it type 18).
Combat options, descriptions, power requirements, visual part/image IDs and
shop prices are not replaced with captured values.

The read-only DBeaver snapshot reviewed on 2026-11-29 has 2,216 templates,
506 old aliases and migrations through V38. Its plan moves 642 existing rows,
copies 14 separate JSON definitions, and retains all 2,216 originals (2,230 rows
afterward). See [the reviewed mapping](reviewed-id-map.csv), including preserved
local collisions. Examples: 2560 → 1590 (Goku Blue), 2595 → 1693 (Cadic SSJ4),
2660 → 1866 (Vegito Blue). Mystery bags 3000–3004 keep their IDs.
These numbers describe the reviewed plan, not an applied production change;
the migration recalculates and verifies identities against the actual DB.

## Review without changing a DB

Run `snapshot.sql` in the existing DBeaver connection and export **all query
rows** as UTF-8 CSV, using "Query the database" rather than only fetched rows.
It exports only catalog/appearance/schema metadata. Keep generated files under
ignored `target/`; no Docker, SSH or new database is needed.

```powershell
python tools/item-id-sync/prepare_review.py target/export.csv target/item-snapshot.json
mvn -f Server/pom.xml test
java -cp 'Server/target/classes;Server/target/TeaMobi-1.0-RELEASE-jar-with-dependencies.jar' nro.db.ItemCatalogIdMigration target/item-snapshot.json Server/resources/reference/server14/item-templates.json target/item-id-plan.json
mvn -f Server/pom.xml '-Dtest=ItemCatalogIdMigrationTest,ItemIdAliasesTest' '-Dnro.itemSnapshot=D:/Code/game nro/Folder Server/target/item-snapshot.json' test
```

The final command migrates the metadata and synthetic inventories inside H2
memory only. It does not connect to the game's MariaDB. This checks all exported
item IDs/aliases across all five inventory columns, alongside rollback, cyclic
ID swaps, repeated source identities, options, quantities and expiration times.
H2 verification does not substitute for a future offline MariaDB restore test.

## Identity and reference handling

The plan uses the source-provenance table and verified name/type/gender/icon
identity. Ambiguous or missing identities abort before any update. Three source
pet variants deliberately removed by V15/V16 are recreated by copying their
reviewed playable bases: 1550 from 1047 (Godzilla), 1748 from 2152 (reindeer),
2059 from 1207 (Minion). Only the new variant's name/icon is adjusted; each
original and its owned instances remain intact. Repeated JSON identities get
separate templates and copies of their existing complete/partial visual rows.

An unrelated item already occupying a JSON ID moves to a free ID above the
current catalog, preserving even empty placeholders. Existing rows are never
deleted or merged. A two-stage move avoids PK collisions and cyclic swaps.

One transaction updates and verifies:

- `item_template.id`, `cai_trang.id_temp`, `mini_pet.id_temp`, `pet_follow.id_temp`;
- `item_shop.temp_id`, `item_shop.item_exchange`, `consignment_shop.item_id`, `collection_book.item_id`;
- the root `temp_id` in player body/bag/box/lucky-round/pet-body item arrays;
- the root `id` in gift-code items and only item prefixes in `account.reward`;
- source provenance, unambiguous aliases, legacy/behavior maps and client data versions.

The migration compares **every column of every existing row** in the affected
data tables against its expected transformation before recording success.
Option IDs/params, quantities, creation/expiry values, string-ID types, empty
slots, icons, parts, animation frames, card IDs and prices remain unchanged.
Malformed inventory data aborts and rolls back. Foreign keys not supported by
this plan and non-InnoDB tables are refused. Historical trade records contain
names/text rather than reloadable inventories and stay historical.
`data_item_time` uses timer values/icons; `reward_limit` and `data_item_noel`
are not item-template references consumed by this source.

## Source API audit

`ConstItem` and existing hand-authored reward arrays/files keep the legacy
namespace required by their gameplay switches. `createLegacyItem` and
`getLegacyTemplate` translate them exactly once. Inventory searches for source
constants use `sameLegacy`; searches for SQL shop exchange IDs or consignment
requests use `findCurrentItem`.
Separate JSON copies of a formerly merged identity match the same legacy
gameplay search, while current-ID selection and stacking keep them distinct.

SQL/network loaders, admin-entered IDs, item copies, saved inventories,
gift-code/account rewards, top-player loaders, current appearance lookups and
outgoing packets continue using the current namespace. Gameplay switches,
ranges, recipes, fusion, armor, aura, stacking, charms, drops and event material
checks use the preserved behavior ID. `ItemMap` drop constructors take legacy
reward IDs; `ItemMap.fromCurrent` is for an already equipped/current ID.
This separation is necessary: current ID 1318 becomes Pet Mông Quỷ, while old
source ID 1318 still means the existing time-space gift box.

The neighboring Unity scripts were also searched for the changed local-only
IDs and the three example imported IDs; matches were decompiler comments,
not live gameplay conditions. No client edits were needed for those IDs.

## Test-server deployment

The `main` push workflow fetches/fast-forwards the checkout **before** starting
`deploy.sh`, so the current deploy script is used on the first run. The script
builds both modules, runs Server tests, and checks pending migrations. This test
server deliberately skips database backups and does not invoke Docker.
`deploy.sh` deploys the checked-out revision; manual callers should pull first.
The old `--skip-database-backup` deploy argument remains accepted for compatibility.

If V40 is pending, deploy compiles/reuses `tools/item-dedup/AttachMaintenance.java`
and `MaintenanceAgent.java`, disables automatic game restarts temporarily, stops
login, and invokes the game's existing maintenance/save path as its service user.
It waits up to 60 seconds for shutdown and verifies the maintenance success marker
from that game PID's journal. An already stopped game does not require attach.
Only then does it run `MigrationRunner --apply --offline-items --skip-backup`.
V39–V43 run in order; JAR replacement and service restarts follow successful
migrations. A build/preflight failure leaves the running services alone.
A maintenance/migration failure leaves the old JARs in place and retains the
`/run/systemd/system/nro-server.service.d/item-id-deploy.conf` restart override
for retry; successful deploy removes that override and restores normal restarts.
Deploy needs passwordless sudo for these systemd/journal/runtime-override actions
and Java attach as the game service user, plus a JDK with `javac` and `jar`.

V39 creates compatibility tables. V40 is a **Java-backed migration**; running its
SQL alone deliberately fails its completion guard. Use the matching updated JAR.
For manual execution after saving players and stopping game/login on the DB host:

```bash
java -cp Server/target/TeaMobi-1.0-RELEASE-jar-with-dependencies.jar nro.db.MigrationRunner --apply --offline-items --skip-backup
```

Skipping backup does not bypass the loopback DB connection or stopped-service
checks. Manual callers can still choose `--backup /absolute/path/to/backup.sql`
instead; `--backup` and `--skip-backup` cannot be combined. The transaction stores
the reference JSON SHA-256 (CRLF normalized to LF) and migration checksum, making
a repeat a no-op; a changed reference afterward is refused. No owned inventory
or account contents are printed.

Validate the deployment branches without running services or connecting to a DB:

```bash
python -m unittest discover -s tools/item-id-sync -p test_deploy.py -v
```

These tests mock VPS commands and use temporary JAR files, covering online and
stopped V40 migration, no pending V40, build/preflight/helper failure, attach/save/
shutdown failure, and migration failure. Push normally to `main`; CI is not skipped.
