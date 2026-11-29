# Hoa Ước Nguyện and Trứng Rồng May Mắn

V41 adds two current/client item IDs after the reviewed V40 allocation (3005–3090).
It uses an ordinary INSERT: an occupied ID aborts rather than overwriting an item.
Apply migrations in order. No historical migration or reference JSON is modified.

| Item ID | Name | Icon | Type / gender |
| --- | --- | --- | --- |
| 3091 | Hoa Ước Nguyện | 16144 | 27 / 3 |
| 3092 | Trứng Rồng May Mắn | 15127 | 27 / 3 |

Shop prices and shop placement are not configured by this migration.
Existing icon images at zoom 1–4 are reused.

## Flower rewards

After adding Chi Chi to the requested Pan pool, the configured rates are:

| Outcome | Per-opening chance |
| --- | ---: |
| Pan VIP, 15 days | 59.6% |
| Pan VIP, permanent | 0.4% |
| Chi Chi Áo Cưới Mới, 15 days | 19.9% |
| Chi Chi Áo Cưới Mới, permanent | 0.1% |
| Materials | 20% |

The permanent rate is 0.5% overall. Timed/permanent variants have the same stats.
Both costumes are bound (option 30). A new timed costume starts with option 93 = 15;
the screenshots' displayed 14 days are not used as the initial duration.

Stats follow the supplied screenshots, with fixed values rather than random rolls:

| JSON/current ID | Costume | Options |
| --- | --- | --- |
| 1921 | Pan VIP | 95 = 14 (damage-to-HP), 269 = 100 (drop luck), 30 = 0 |
| 1919 | Chi Chi Áo Cưới Mới | 50 = 24 (attack %), 77 = 23 (HP %), 103 = 29 (KI %), 244 = 21 (Cute attack aura), 14 = 7 (critical chance), 30 = 0 |

The pre-existing Pan/Gohan combination description is unchanged; this change does
not add a Pan-specific Gohan combination bonus. General Gohan set bonuses remain
handled by the existing set logic.

Materials choose equally among three families: angel equipment shards 1066–1070
(20–50 pieces), upgrade stones 220–224 (3–8), crystal stars 441–447 (1–3).
Items within each family are equally likely. Food/capsules are excluded.
These authored material IDs explicitly use the legacy namespace.

Option 244 now adds to the wearer's ordinary attack-percentage options. Nearby
players/pets receive the strongest equipped Cute aura within 200 map units when
attacking, checked live on each attack. Multiple auras do not stack. Removing
the costume, moving out of range, changing zones or the source dying stops the
nearby bonus. Bosses and mini pets do not receive it. Nearby-only buffs affect
combat damage; the character panel continues to show the wearer's own stats.

## Egg rewards

Every opening awards one baby dragon, equally likely among the seven stars:
current JSON IDs 1813–1819. Each receives option 93 = 7 (seven days), with no
permanent outcome and no additional stat options configured.

**Never pass 1813–1819 to createLegacyItem.** In the reviewed V40 plan those
legacy numbers point to preserved unrelated items at 3051–3057. The pet rewards
must use createNewItem in the current namespace. Costume rewards also use current
JSON IDs. The opener checks the expected item types and icons before awarding.

Both openers require one empty bag slot and a live gift instance in the bag.
Reward construction/visual validation precedes inventory mutation. A failed grant
does not consume the gift. A successful grant consumes exactly one gift, and stale
or repeated use of a depleted gift is rejected. A full matching material stack
uses the required empty slot instead of rejecting the roll and allowing retries.
