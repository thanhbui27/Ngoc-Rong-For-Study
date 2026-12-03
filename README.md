# Ngoc-Rong-For-Study

Source code for the Ngọc Rồng game and login servers, with a clean MariaDB seed. This repository is for study and local development.

## Build

Requires JDK 17+ and Maven. Run `mvn clean package` in both `Login` and `Server`, then copy each `target/*-jar-with-dependencies.jar` to `Login/Login.jar` and `Server/Server.jar` respectively. Start each process from its own module directory so relative resource paths resolve.

## Configuration

Copy `.env.example` to `.env`, `Login/server.ini.example` to `Login/server.ini`, and `Server/resources/config/server.properties.example` to `Server/resources/config/server.properties`. Set private passwords and keys in those local files. The two Java configs must use the same database credentials.

`compose.yaml` is an optional MariaDB setup. Check for an existing compatible DB/container before running `docker compose up -d db`; reuse it when available. For a new database, Compose imports `ngocrong-clean.sql`, which contains schema and game templates without existing accounts or characters. The historical `ngocrong.sql` contains old account and character data, is currently tracked in this public repository, and should not be used as the fresh seed.

See [DEPLOY.md](DEPLOY.md) for VPS sizing, ports, and legacy password migration.

## Activation-set drops

As of the 2026-11-30 balance, activation-set options are rolled only after a mob
successfully drops an equipment item (types 0–4) from its existing reward table.
The player must have an active Mầm Xanh (the existing 30-day new-member badge).
The KH roll has a base chance of 1/100 (1%) with luck bonuses, conditional on
an equipment drop. It adds options to that same item, retaining
its tier, base stats and stars. Every naturally dropped equipment tier is eligible;
Destroyer and Angel equipment are not added to mob loot. Map/race restrictions
and the mob's original item drop rates remain in effect. Without Mầm Xanh,
equipment drops normally and receives no activation-set roll.
This is a server-code change; rebuild and restart the game server to apply it.

## Kaio activation set

Kaio bonuses unlock at 2 pieces (+10 critical chance), 4 pieces (10% less
HP/KI consumed by Kaioken), and 5 pieces (+25% Kaioken damage and 25% less
HP/KI consumed). The five-piece cost reduction replaces the four-piece value.
Apply `db/migrations/V47__fix_kaio_four_piece_cost_reduction.sql` to correct
option 253 on existing databases, then rebuild and restart the game server.
Existing equipment keeps its option IDs; fresh seeds include the corrected label.

## Training armor levels 4 and 5

Migration V66 adds level 4 (ID 3129, icon 14260) and level 5 (ID 3130,
icon 16897), preserving the occupied reference IDs 1716 and 2006. Apply
`db/migrations/V66__add_training_armor_levels_4_and_5.sql` after prior migrations,
then rebuild/restart the server. Both appear in Kho admin under Khác/Tất cả
and can be granted through the existing item/gift systems.

Level 4 is in Thượng Đế's existing shared gold/gem wheel reward pool at 0.1%
(this fork's configured rare-reward rate). New wheel rewards roll 1–5% incoming
damage reduction (option 94), active only while worn. Existing owned armor is
unchanged; admins can explicitly add option `94-1` through `94-5` when granting it.
Level 5 is admin-awarded only:
use the existing `quanct1` form, enter the recipient's online character name,
item ID `3130`, options `9-0`, and quantity `1`. No separate armor menu is added.

Both reduce attack by 40% while worn. After removal, charged armor grants
40% (level 4) or 50% (level 5), matching the captured server-14 descriptions.
They use the existing training timer: one minute charged per active combat
minute, a 10,000-minute cap (retained from level 3 as this fork's balance),
and one minute consumed per online minute in bag/box. Plain granted armor
gets option 9 on its first training tick. No new client assets are needed.

Acquisition research (2026-12-03): the official
[Universe 15 announcement](https://forum.ngocrongonline.com/post/khai-mo-vu-tru-15-19526713)
awards level 5 for event rankings. The level-4
[Thượng Đế wheel announcement](https://dragoncharming.com/vongquay) found during
research belongs to the private server Charming, so it does not establish the
official game's acquisition method or odds. This change adds no shop prices,
or automatic ranking rewards. The level-4 wheel and manual level-5 awards
are configured for this fork at the owner's request, not claimed as official odds.

## Server 14 costume/pet reference

The observed server 14 item templates and part data are staged under
`Server/resources/reference/server14/`. Migration V4 adds them to a separate
`reference_item_template` table because this fork reuses some item IDs with
different meanings. V5 corrects four verified costume head mappings; V6 adds
the 55 server parts whose IDs are absent from the BE seed; V7 stores all 2,097
server parts in an isolated reference table. Existing part rows
and pet mappings are preserved. Missing downloaded icon and normal/data PNGs have been
filled for zoom levels x1–x4 without overwriting existing files. See the reference
directory's README for provenance, gaps, and reproduction commands.

## Admin item catalog

NPC `Kho admin` appears on Đảo Kame (map 5, near x=1260) only to accounts
whose server session has admin permission. It lists the BE's loaded item
templates by category, 50 items per page. Purchases are free and grant one
plain template item to the admin's bag; no shop-specific bonus options or
special pickup effects are applied. The server checks admin permission,
location, and the currently selected page again when processing each purchase.
Apply `db/migrations/V8__add_admin_catalog_npc.sql` to an existing database
before restarting the game server. Fresh seeds already include NPC template 80.

Migration V9 appends observed server-14 costume/pet templates that are absent
from this BE or whose inventory icon differs. On the original clean seed it
adds 482 costume/avatar entries and 112 pet entries, while retaining all old
item IDs. V9 historically copied 370 conflicting source icons to new IDs across
x1–x4. V17 remaps those imported items to the existing local icon IDs and
removes the duplicate PNGs; the original local images are preserved. Imported
entries are labeled `S14` and have
`part=-1` because the captured item data lacks verified full model mappings.
They can be bought as inspection items; imported pets do not summon a pet in
this BE. These entries are from the verified server-14 client session; their
identity on server 15 remains unverified. Run
`python tools/part-editor/prepare_admin_catalog.py` to audit the original import.
The script no longer rewrites the applied V9 migration or copies icon aliases.

## Part Studio

Double-click `PartStudio.cmd`, enter the game host and port, then sign in with
an admin account in the browser. The local UI sends all item, part and image
actions through command -126 in the game's `Controller`; the game server reads
and writes its own SQL. Deploy the updated BE first. See
`tools/part-editor/README.md` for the workflow and restart requirement.
