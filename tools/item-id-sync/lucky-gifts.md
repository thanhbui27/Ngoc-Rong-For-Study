# Hoa Ước Nguyện and Trứng Rồng May Mắn

V41 adds two current/client item IDs after the reviewed V40 allocation (3005–3090).
It uses an ordinary INSERT: an occupied ID aborts rather than overwriting an item.
Apply migrations in order. No historical migration or reference JSON is modified.

| Item ID | Name | Icon | Type / gender |
| --- | --- | --- | --- |
| 3091 | Hoa Ước Nguyện | 16144 | 27 / 3 |
| 3092 | Trứng Rồng May Mắn | 15127 | 27 / 3 |
| 3093 | Cân Đẩu Vân Thơ Mộng | 14203 | 24 / 3 |
| 3094 | Khủng Long Thơ Mộng | 14242 | 11 / 3 |

V43 sells the flower and egg at Santa's main mystery tab for 100 green gems each.
Existing icon images at zoom 1–4 are reused.

## Flower rewards

After adding the three requested accessories to the flower (no separate box),
the configured rates are:

| Outcome | Per-opening chance |
| --- | ---: |
| Pan VIP, 15 days | 3.97% |
| Pan VIP, permanent | 0.03% |
| Chi Chi Áo Cưới Mới, 15 days | 0.79% |
| Chi Chi Áo Cưới Mới, permanent | 0.01% |
| Khủng Long Thơ Mộng, 15 days | 0.39% |
| Khủng Long Thơ Mộng, permanent | 0.01% |
| Cân Đẩu Vân Thơ Mộng, 15 days | 0.39% |
| Cân Đẩu Vân Thơ Mộng, permanent | 0.01% |
| Pet Hải Ly, 15 days | 0.39% |
| Pet Hải Ly, permanent | 0.01% |
| Materials | 94% |

The permanent rate is 0.07% overall. Pan remains the most likely equipment reward.
The 2026-11-30 balance reduces costumes from 24% to 4.8% and all equipment
from 30% to 6%, while reducing material quantities per opening.
Timed/permanent variants have the same stats.
All five equipment rewards are bound (option 30). New timed equipment starts with option 93 = 15;
the screenshots' displayed 14 days are not used as the initial duration.

Stats follow the supplied screenshots, with fixed values rather than random rolls:

| JSON/current ID | Costume | Options |
| --- | --- | --- |
| 1921 | Pan VIP | 95 = 14 (damage-to-HP), 269 = 100 (drop luck), 30 = 0 |
| 1919 | Chi Chi Áo Cưới Mới | 50 = 24 (attack %), 77 = 23 (HP %), 103 = 29 (KI %), 244 = 21 (Cute attack aura), 14 = 7 (critical chance), 30 = 0 |
| 3094 | Khủng Long Thơ Mộng | 50 = 18, 77 = 15, 103 = 15, 244 = 3, 269 = 15, 30 = 0 |
| 3093 | Cân Đẩu Vân Thơ Mộng | 50 = 8, 77 = 8, 103 = 8, 85 = 0 (flying/KI recovery), 244 = 5, 269 = 10, 30 = 0 |
| 1682 | Pet Hải Ly | 50 = 15, 77 = 15, 103 = 18, 269 = 15, 160 = 20 (disciple potential/power bonus), 30 = 0 |

V42 imports the missing accessories from the complete local client capture
`NRO-server14-assets/items-from-client.json`: original source ID 1711 (cloud,
type 23, icon 14203, mount 44) and 1713 (dinosaur, type 11, icon 14242, flag 144).
Those source item IDs are occupied by preserved legacy placeholders, so new
current IDs 3093/3094 are allocated. The cloud uses type 24 for the requested KI
recovery. No existing template is replaced; the pinned 599-item reference stays
unchanged. The otter already exists in that reference at current ID 1682.

The cloud's visible mount layer is an exact copy of original icon 14203 at each
zoom, with a transparent rear layer and one frame registered for each layer.
V44 corrects the dinosaur's flag 144: V42's inventory-icon fallback is replaced
by original source frames 14243–14246, downloaded at all four native zoom levels
from server 14 (`27.0.12.16:18001`). Their transparent canvas is retained byte for
byte: the native back anchor needs that padding to place the flying dinosaur
beside its owner. The inventory still uses icon 14242. No artwork is generated
or resized, and no neighbouring dinosaur/pet model is substituted. Occupied new
item IDs, flag 144 or the mount-44 asset names abort V42 rather than overwriting
an existing visual identity. The migration runner rolls back this DML transaction.
V44 changes only the known static fallback for item 3094/flag 144; item IDs,
equipment type/slot, owned copies, options and combo bonuses remain unchanged.
Clients retaining the old flag image in memory need to restart to reload it.

V43 enables the Pan/Gohan combination: wearing Pan and five active Gohan-set
pieces adds 20% attack and 50% drop luck. The ordinary Gohan set bonuses remain
unchanged. See [mystery-gifts.md](mystery-gifts.md) for all conditional bonuses.

The flower shares the expanded material pool with Santa's mystery bags:
angel equipment shards 1066–1070 (35%, 2–5 pieces), normal upgrade stones
220–224 (15%, 1–2), crystal stars 441–447 (10%, 1), angel upgrade stones
1074–1078 (4%, 1), luck stones 1079–1083 (4%, 1), protection stone 987
(2%, 1), stone fragments 225 (10%, 1–3), and level-one Cuồng Nộ / Bổ Huyết /
Bổ Khí / Ẩn Danh (20% combined, 1 item). Percentages are conditional on
rolling a material outcome. Each buff has a 5% share of that pool.
Shards alone occupy 32.9% of all flower openings; their expected output is
1.1515 pieces per opening, down from the original 17.15.
Items within each family are equally likely. Food/capsules are excluded.
These authored material IDs explicitly use the legacy namespace.

Option 244 now adds to the wearer's ordinary attack-percentage options. Nearby
players/pets receive the strongest equipped Cute aura within 200 map units when
attacking, checked live on each attack. A wearer's equipped Cute options add
together across costumes, backs, mounts and mini pets; different people's auras
do not stack. Removing
the costume, moving out of range, changing zones or the source dying stops the
nearby bonus. Bosses and mini pets do not receive it. Nearby-only buffs affect
combat damage; the character panel continues to show the wearer's own stats.

## Egg rewards

Every opening awards one baby dragon, equally likely among the seven stars:
current JSON IDs 1813–1819. Each receives option 93 = 7 (seven days), with no
permanent outcome. All are bound (option 30), with fixed screenshot stats:

| Stars / current ID | Stats |
| --- | --- |
| 1 / 1813 | HP 22%, attack 22%, damage reduction 8%, critical damage 11%, critical chance 8%, cold resistance |
| 2 / 1814 | HP 22%, attack 22%, damage reduction 8%, critical damage 11%, critical chance 8% |
| 3 / 1815 | HP 18%, damage reduction 5%, dodge 7% |
| 4 / 1816 | HP 18%, critical damage 7%, critical chance 5% |
| 5 / 1817 | Attack 18%, damage reduction 5%, dodge 7% |
| 6 / 1818 | Attack 18%, critical damage 7%, critical chance 5% |
| 7 / 1819 | HP/attack/KI 16% each, luck 20% |

Option 94 already contributes to actual damage reduction and is capped together
with other reduction options by existing NPoint logic. V42 corrects its old
`Giáp #%` label to `Giảm #% sát thương`, matching the client capture and actual
behaviour. Other custom labels are preserved. The screenshots' different day
counts do not override the explicitly requested seven-day egg duration.

V43 enables the seven-dragon ownership bonus and the dream-accessory pairs:
see [mystery-gifts.md](mystery-gifts.md). Expired items and duplicate stars do not
complete the dragon set; missing/expired participants turn pair bonuses off.

**Never pass 1813–1819 to createLegacyItem.** In the reviewed V40 plan those
legacy numbers point to preserved unrelated items at 3051–3057. The pet rewards
must use createNewItem in the current namespace. Costume rewards also use current
JSON IDs. The opener checks the expected item types and icons before awarding.

Both openers require one empty bag slot and a live gift instance in the bag.
Reward construction/visual validation precedes inventory mutation. A failed grant
does not consume the gift. A successful grant consumes exactly one gift, and stale
or repeated use of a depleted gift is rejected. A full matching material stack
uses the required empty slot instead of rejecting the roll and allowing retries.
