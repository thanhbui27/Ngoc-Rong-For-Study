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
