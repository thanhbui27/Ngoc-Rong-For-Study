# Mystery gifts and conditional equipment bonuses (V43)

## Shop and reward identities

Santa (NPC 39, shop order 0), existing `Hộp mù<>đặc biệt` tab:

| Current item | Green gem price | Costume pool |
| --- | ---: | --- |
| 3000, Túi Mù Goku | 50 | 1595 Goku SSJ2 / 1587 Goku SSJ3 |
| 3002, Túi Mù Cadic | 50 | 1743 Cadic SSJ2 / 1745 Cadic SSJ3 |
| 3001 and 3003, existing VIP bags | 100 | 1553 Goku SSJ4 / 1693 Cadic SSJ4 |
| 3004, Túi Mù Hắc Kim | 500 | 2020 Goku cận vô cực |
| 3091, Hoa Ước Nguyện | 100 | See [lucky-gifts.md](lucky-gifts.md) |
| 3092, Trứng Rồng May Mắn | 100 | Baby dragons 1813–1819, seven days |
| 1697, Gogeta SSJ4 | 999 | Conditional permanent purchase; never random loot |

Both historical VIP bag IDs remain valid and share the same two-costume pool.
There is no Picolo/Namec bag. No existing owned bag or costume is removed.

Costume rewards use the current JSON namespace; materials explicitly use the
legacy namespace. The opener matches gift IDs, type 27 and exact icons 14518–14522
(or the registered flower/egg icons) before interpreting a gift.

## Per-opening rates

| Outcome | Normal | VIP | Black |
| --- | ---: | ---: | ---: |
| Materials | 90% | 85% | 80% |
| Fifteen-day costume | 9.8% | 14.9% | 19.8% |
| Permanent costume | 0.2% | 0.1% | 0.2% |

Two-costume pools split uniformly within each costume outcome. Each percentage
stat and fixed stat rolls independently. Timed/permanent copies use identical
stat ranges and are bound (option 30).

| Costume | Attack % | HP % | KI % | Critical damage % | Fixed attack | Fixed HP |
| --- | --- | --- | --- | --- | --- | --- |
| Goku SSJ2 | 20–22 | 20–22 | 20–22 | 8–10 | — | — |
| Goku SSJ3 | 24–26 | 24–26 | 24–26 | 10–12 | — | — |
| Cadic SSJ2 | 20–22 | 28–30 | 20–22 | — | — | — |
| Cadic SSJ3 | 24–26 | 34–36 | 24–26 | — | — | — |
| Goku SSJ4 | 30–34 | 30–34 | 30–34 | 15–18 | 10,000–25,000 | — |
| Cadic SSJ4 | 30–34 | 42–46 | 30–34 | — | — | 200,000–500,000 |
| Goku cận vô cực | 40–44 | 40–44 | 40–44 | 20–24 | 10,000–25,000 | 200,000–500,000 |

Fixed attack is option 0, capped by this recipe at 25,000 to fit the protocol.
Fixed HP uses option 22 in thousands (200–500). Critical *damage* uses option 5,
distinct from critical *chance* (14). Base percentages use options 50/77/103.

Within a material outcome: shards 1066–1070 (35%), normal upgrade stones 220–224
(15%), crystal stars 441–447 (10%), angel upgrade stones 1074–1078 (4%), luck
stones 1079–1083 (4%), protection stone 987 (2%), stone fragments 225 (10%),
Cuồng Nộ / Bổ Huyết / Bổ Khí / Ẩn Danh (20% combined). Item variants within a family
are equally likely. The 2026-11-30 balance reduces quantities as follows:

| Material | Normal | VIP | Black |
| --- | ---: | ---: | ---: |
| Angel equipment shards | 1–3 | 2–5 | 5–10 |
| Normal upgrade stones | 1 | 1–2 | 1–3 |
| Crystal stars | 1 | 1 | 1 |
| Angel upgrade stones | 1 | 1 | 1 |
| Luck stones | 1 | 1 | 1 |
| Protection stone | 1 | 1 | 1 |
| Stone fragments | 1–3 | 1–3 | 1–3 |
| Buff item | 1, level one | 1, level one | 1, level two |

Costume odds and stats remain as above. Only Hắc Kim awards the level-two
buffs (legacy IDs 1150 Cuồng Nộ 2, 1152 Bổ Huyết 2, 1151 Bổ Khí 2, 1154
Ẩn Danh 2); normal/VIP bags and the flower use level-one IDs 381/382/383/385.
Each buff has a 5% share of the material pool. Ẩn Danh 2 now routes to the
existing ten-minute anonymity effect when used. Food and capsule packs remain absent.
Shards alone occupy 31.5% / 29.75% / 28% of all normal / VIP / black openings.

## Gogeta purchase and inheritance

At purchase time, the player must own an active Goku SSJ4 and an active Cadic SSJ4
in body, bag, box, or the disciple's equipped body. Timed sources are accepted.
The purchase costs exactly 999 **green** gems; ruby is not a substitute. The two
source costumes are never consumed, shortened, or modified.

The resulting bound Gogeta is permanent (no option 93). Its stats snapshot the
highest value per supported stat across all eligible owned copies. Attack/HP/KI
percentages are maxima, not sums. Goku contributes fixed attack/critical damage;
Cadic contributes fixed HP. HP/KI flat-unit aliases are compared in actual units;
attack-percentage aliases 49/147 normalize to 50. Expiry, power requirements and
equipment-only restrictions are not copied. Conditional buffs are not baked into
the new costume. Later expiration of a source does not expire the purchased Gogeta.

Shop preview is calculated per player from current eligible sources. Purchase
revalidates ownership, active shop, exact configured price, currency and bag space.
Reward construction/visual validation and insertion finish before charging gems.
Failed purchases do not charge or consume equipment. Older non-event public shop
listings of Gogeta are hidden; the staff-only visual catalog remains a staff tool.

## Conditional bonuses

| Condition | Extra effect |
| --- | --- |
| Own all seven distinct active baby dragons, 1813–1819 | HP, attack, KI +1% each |
| Wear Pan VIP 1921 and five active Gohan-set pieces (tag 263) | Attack +20%, drop luck +50% |
| Wear dinosaur 3094 (back) and cloud 3093 (mount) | Damage reduction +5% |
| Wear cloud 3093 and arena Chi Chi 1705 | Damage reduction +5% |
| Wear arena Chi Chi 1705 and Giru 1714 | Critical damage +15% |
| Wear Giru 1714 and dinosaur 3094 | Critical chance +15% |
| Wear evil Pico 1926 and the owl back (original icon 16137) | Attack/HP +7%, critical chance +10% |
| Goku SSJ4 and Cadic SSJ4 equipped by master/disciple in either order while fused | Attack/HP +5%, Gogeta 1697 appearance |
| Stand within 200 map units of an active living clown Picolo 2033 | Dodge +5%; multiple clowns do not stack |

The collection scans body, bag and box. Duplicate stars do not substitute for
missing stars. Quantity-zero items, missing templates and expired day/absolute-time
options (93/196) do not qualify. Proper item IDs and icons are checked, preventing
old numeric aliases from unlocking unrelated bonuses. Gohan counts the first
recognized activation-set tag, matching SetClothes behaviour.

Both distinct dream reduction pairs can apply together; existing total damage
reduction cap 60% remains. Arena Chi Chi is **not** wedding Chi Chi 1919. The owl
back's full-capture source ID was outside V40's costume/pet-only reference; its
unique original art/type identifies it without replacing the preserved old item ID.

Bonuses are computed dynamically, not persisted into item options. Stats refresh
when bag/box contents are sent and recheck once per second for expiry or other
participant changes. Nearby effects check live range/zone/liveness. Base equipment
stats also refresh at the earliest equipped-item expiry, even if no pair bonus
changes; expired pieces stop counting toward ordinary activation sets as well.
Costume use is routed to equipment before legacy event/consumable dispatch, protecting
current Goku 2020 from the older capsule-2020 switch.

V43 is forward-only DML, scoped by item identity and Santa's canonical tab. Previous
migration checksums and pinned reference JSON are unchanged. Apply migrations in
order; V40 retains its offline checks. Test-server deploy explicitly skips backups
as described in [README.md](README.md). No Docker is required.
