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

## Future application (not performed by the push)

V39 creates the compatibility tables. V40 is a **Java-backed migration**;
running its SQL alone deliberately fails its completion guard. Use the updated
`MigrationRunner`, not a manual table-ID edit or an older server JAR.

An ordinary `deploy.sh` refuses pending V40 before applying any migration. On
the actual DB host, use the existing maintenance/save path, verify all players
have been saved, stop both `nro-server` and `nro-login`, take a fresh full backup,
and build/test the matching server JAR. Do not use SIGTERM as a substitute for
the game's save path. Then, from the repository root:

```bash
java -cp Server/target/TeaMobi-1.0-RELEASE-jar-with-dependencies.jar nro.db.MigrationRunner --apply --offline-items --backup /absolute/path/to/fresh-full-backup.sql
```

The runner checks the backup exists, the DB is loopback/local, and both services
are stopped. It never prints owned inventory/account contents. The transaction
stores the reference JSON SHA-256 (CRLF normalized to LF) and migration checksum, making a repeat a
no-op; a different reference afterward is refused. Preserve the backup and old
JAR, deploy the matching new runtime, and verify before allowing players back.

Push normally to `main` so the repository's deployment workflow runs. A request
to only push changes does not disable CI. The V40 offline/backup checks still
apply when that workflow reaches the database migration step.
