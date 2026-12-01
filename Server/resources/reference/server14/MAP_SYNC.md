# Sa mạc hoang vu (181) / Cađíc M (95)

Active resources: `resources/map/181` and `mob/x1/95` through `mob/x4/95`.
Migration V59 and both SQL seeds register the map and mob. Ôsin at Đại hội võ
thuật (52), option 3, opens the map; Ôsin inside returns to map 52.

## Captured data

- Local clone `NRO-clones/smoke-server14-maps`, dragon14.teamobi.com:18001:
  map name 181 and `raw/maps/181.bin` (copied here as `map181.bin`). SHA256:
  `8465a31a64445777c5740be0f2703e29ad6088372b8827fcf36495179b9c538a`.
  Active terrain strips the subcommand byte and final background count byte:
  width 30, height 20, 600 tiles, 720×480 pixels, ground at y=336.
- The same clone's global template packet identifies mob 95 as Cađíc M,
  type 1, HP 6,000,000, range 33, speed 2, dart 66.
- The clone has no mob 95 sprite packet. Artwork and all 15 frame definitions
  come from the public client capture [DataNro](https://github.com/duykhongphai/DataNro):
  `TeaMobi/Mobs/95.png`, `TeaMobi/Mobs/MobFrames.json` (entry 95).
  `TeaMobi/Server14/MobTemplates.json` agrees with the local template above.
  `mob95-frames.json` retains the exported frame metadata. Zoom 4 preserves
  the captured PNG; zooms 1–3 use nearest-neighbor scaling of that atlas.

## Local configuration and limits

The clone contains no authenticated map spawn/visual profile. V59 configures
five ordinary zones, 30 players/zone, two level-20 mobs at (300,336)/(540,336),
and Ôsin at (96,336). Damage/potential percentages 5/50 reuse normal BE values.
Tileset 30 and background 17 reuse an existing BE profile compatible with the
captured floor tiles. These settings are not a verified copy of live server 14.

The public sprite export omits the original typeData=2 action tables. The wire
files therefore retain every rectangle/frame/animation index but use typeData=0
for ordinary client mob actions. They are adapted assets, not original packets.

This sync enables the map and ordinary combat/respawn only. It does not implement
Kilis bottles, bottle progress/drops, exchanging pets, or pet skill unlocking.

## New disciple research (2026-12-01)

The requested target is TeaMobi behavior, not private-server balancing. The
following observations are implementation evidence, not a claim that the
complete feature exists in this BE. Videos describe historical live behavior;
the November server-14 capture supplies assets, not the live server algorithms.

### Exchange mechanism

[MT's live demonstration](https://www.youtube.com/watch?v=lI7luKxb9eo&t=302s)
shows a full bottle marked non-tradable, its consumption, a random new disciple
and power reset to 40 billion. A Saiyan disciple becomes Kid Jiren: the result
does not preserve the old planet. Santa's separate reroll item costs 1,000 gems;
rerolls can repeat a planet and reset skills to level 1 (06:35–08:10).
At 60 billion, slot 5 opens. The same video demonstrates Mafuba and Super
Kamehameha across different attempts, and upgrading slot 5 via the Super Dragon
to level 3; the next upgrade wish disappears (09:30–14:15).

Observed forms and already available BE parts:

| Planet | Form | Head/body/leg |
|---|---|---|
| Earth | Uub | 946/947/948 |
| Namek | Kid Jiren | 876/877/878 |
| Saiyan | Kid Beer | 1378/1379/1380 |

### Bottle acquisition and training

[KimTrong's gameplay guide](https://www.youtube.com/watch?v=HztY7E0J4x0&t=121s)
reports a Mabuu disciple above 40 billion, or a normal disciple above that power
with a ready-to-hatch Mabuu egg. Bottle holders meeting the requirements enter
Sa mạc hoang vu via Ôsin at map 52. Training requires Tự động luyện tập; the
target is 3,000 Kilis. Ôsin's boost costs 5 gems/10 minutes, stacks to 60 minutes
in that version and doubles absorption chance (03:30–04:57).
Its historical hunt times are 15:00/22:30, differing from the BE's existing 22h
event: do not silently change that schedule from this old recording alone.

The local server-14 anonymous item template identifies bottle ID 1852,
type 27, icon 15359; option template 253 is `# Kilis`. These are reference IDs;
check runtime item identity aliases before registering or wiring behavior.
The local template does not contain per-bottle progress or drop probabilities.

### Stats and limits

At 05:17–05:22, MT's unequipped result shows 40 billion power, 33,800 attack,
747,500 maximum HP/KI, critical 4 and defense 3,255. Attack and HP/KI match
1.30 times the old 26,000/575,000 profile. This verifies that example, not a
universal fixed starting stat line for every converted disciple. The actual
conversion formula for undertrained stats, defense, potential and power-limit
tiers still needs direct verification.

The broader [NubaGame overview](https://nubagame.com/bai-viet/de-tu-moi-nro/)
also describes the 40-billion reset, 30% stronger base stats, five skills and
back equipment. Treat it as supporting community documentation, not an exact
server formula. Private-server pages disagree on bonuses and must not supply
TeaMobi defaults (e.g. 20% drop chance or a 20% stat conversion).

### Existing BE integration points

- `NpcFactory`: map 52 → map 181 and the return already work. Entry currently
  remains ordinary map access, without the bottle/40-billion qualification.
- `RewardService` / `Hirudegarn`: existing boss rewards and transformation
  phases must be reused; bottle ownership, participant eligibility and final
  phase timing need to be established before adding a new reward.
- `UseItem` / `PetService`: reuse item dispatch and disciple replacement;
  existing `changeSuperPet` creates unrelated custom forms at 1.5 million power
  and is not the correct conversion for this feature.
- `Pet`: only four skill slots currently exist. Existing `isBillNhi` is a
  custom pet flag, not the new three-planet disciple generation. Do not reuse
  that flag merely because its art matches Kid Beer.
- `GodGK` / `PlayerDAO`: extend existing pet JSON to persist the new generation
  and restore it compatibly; verify a save/reload before enabling exchanges.
- `NPoint`: preserve separate base stats, progression limits and fusion
  bonuses. The observed base-stat increase is not proof of a fusion bonus.
- `InventoryService` / `ItemTime`: reuse per-item options, equipment movement
  and the existing TDLT timer rather than a second progress storage/timer.

### Unresolved before TeaMobi-compatible activation

- Exact bottle award chance, participating-player selection, allowed number
  of bottles and whether the current game still uses the recorded hunt times.
- Whether Kilis rolls occur on a hit, kill or time interval; exact chance,
  cooldown, pet-hit attribution and current boost duration/stack cap. One
  player's hourly yield is not an authoritative probability table.
- Exact conversion of each stat/potential/limit; probabilities of planets and
  skills, and any changes since the recordings. Random does not prove uniform.
- Skill-5 AI/targeting and equipment slot restrictions for the complete feature.

### Local implementation notes (V62)

- Registered `Bình hút năng lượng` (`3118`, type 27, icon `15359`), `Đổi đệ tử 2`
  (`3119`, type 27, icon `15767`, sold at Santa tab `Đặc biệt` for 1,000 gems),
  and option `271` (`# Kilis`) without overwriting occupied/placeholder IDs (`1852`,
  `1890`, option `253`).
- Implemented the full flow: Hirudegarn final-phase participant drop, Ôsin
  map 52 qualification & map 181 progress/guide/Kilis boost (5 gems/10m, max 60m,
  x2 absorption probability only), Cađíc M Kilis absorption with TĐLT in map 181,
  atomic full-bottle exchange (power -> 40B, base stats x1.3, potential preserved,
  1.3x progression caps, no unverified fusion bonus), Gen2 `isGen2` flag & JSON
  persistence, skill 5 unlock at 60B (`SUPER_KAME` / `SUPER_ANTOMIC` / `MAFUBA`)
  with AI + Super Dragon upgrade to level 3, Gen2 back/pet/mount equipment slots,
  and Santa reroll item.
- Unverified TeaMobi parameters kept as explicit local configuration in
  `Server/resources/config/game.properties` (not claimed as TeaMobi values):
  `disciple2.hirudegarn.bottle.drop.{numerator,denominator}` (`1/10`),
  `disciple2.kilis.absorb.{numerator,denominator}` (`1/100` per Cađíc M kill),
  uniform 1/3 planet and skill-5 weights, and resetting power to 40B on Santa
  reroll. Existing Hirudegarn schedule is preserved unchanged.
