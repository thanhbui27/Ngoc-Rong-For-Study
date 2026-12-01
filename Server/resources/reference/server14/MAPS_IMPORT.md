# Remaining server 14 maps

Migration V60 adds 33 normal maps with one zone each (30 players).
The temporary Ôsin map-selection menus are hidden while work focuses on the
new disciple system. Ôsin still returns players from imported maps to Đại hội
võ thuật (52); administrators can still use the existing map teleport command.
Sa mạc hoang vu (181) remains on its separate menu option.

## Provenance and limits

`maps-import.json` records source/runtime IDs, geometry hashes and local visual
bindings. The 32 available local packets are retained in `maps/`. Source map
169 was absent locally; its terrain comes from the public client capture
[DataNro MapTiles.json](https://github.com/duykhongphai/DataNro/blob/main/TeaMobi/Maps/MapTiles.json).
All other imported terrains were byte-compared against that export.

This is a terrain import with local playability settings, not a full live-map
clone. Tilesets, backgrounds, collision groups, zones and Ôsin positions are
configured locally; live map-info/spawn packets were not captured. V61 adds
222 ordinary mobs/training targets across all 33 maps and map-appropriate props;
see [POPULATION.md](POPULATION.md). Boss/event/quest scripts are not imported.
Source names `95` and `101` are retained as numbered maps because the source gives no real name.
Visual bindings were reviewed using terrain previews and adjacent tile-edge
continuity in the existing artwork. They remain inferred local bindings.

Source IDs 165–175 conflict with custom BE map identities and use 187–197.
Source 116 uses 198 to avoid the BE Mabu War range; source 128 uses 199 to
preserve different existing BE terrain. No existing registered map is replaced.
Map 78 is excluded: both local copies have a truncated 70×23 packet, and it is
absent from the public terrain export.

## Collision and image compatibility

The first 32 collision profiles retain their exact old bytes. The old file is
stored as `tile_set_info-before-map-import.bin`. Four local profiles are appended:
33 reuses the basic shape groups of 32 without its ice flag; 34 uses Bill ground
indices; 35/36 use floor/wall groups selected from the supplied artwork. These
are local compatibility profiles and have not been verified against the live
server's collision table. Full traversal and original visuals still need a
client playthrough and a matching live map-info capture.

Zooms 2–4 already contain the artwork for sets 33–36. The 178 missing zoom-1 PNGs
were produced from the existing zoom-4 images by nearest-neighbor scaling.
Resource versions derive from folder size, so these additions refresh client
resources; map catalog version is also bumped to 8.

## Imported maps

| Source ID | BE ID | Name |
|---|---|---|
| 95 | 95 | 95 |
| 101 | 101 | 101 |
| 116 | 198 | Thánh địa Kaio |
| 121 | 121 | Đấu trường |
| 125 | 125 | Võ đài Bang |
| 128 | 199 | Bụng Mabư |
| 130 | 130 | Đại hội võ thuật Vũ Trụ |
| 134 | 134 | Đại hội võ thuật Vũ Trụ 6-7 |
| 156 | 156 | Tây thánh địa |
| 157 | 157 | Đông thánh Địa |
| 158 | 158 | Bắc thánh địa |
| 159 | 159 | Nam thánh Địa |
| 165 | 187 | Map Boss |
| 166 | 188 | Hành tinh ngục tù |
| 167 | 189 | Địa ngục tầng 1 |
| 168 | 190 | Địa ngục tầng 2 |
| 169 | 191 | Địa ngục tầng 3 |
| 170 | 192 | Phòng tập thời gian |
| 171 | 193 | Địa ngục tầng 4 |
| 172 | 194 | Phòng chờ thời gian |
| 173 | 195 | Cánh đồng tuyết 2 |
| 174 | 196 | Rừng tuyết 2 |
| 175 | 197 | Hang băng 2 |
| 176 | 176 | NEW Nam Kamê |
| 177 | 177 | Rừng nguyên sinh |
| 178 | 178 | Ngọn núi phía bắc |
| 179 | 179 | Phòng thí nghiệm Myuu |
| 180 | 180 | Mù căng chải |
| 182 | 182 | Hành tinh Bill |
| 183 | 183 | Hành tinh Bill |
| 184 | 184 | Tường thành cổ 1 |
| 185 | 185 | Tường thành cổ 2 |
| 186 | 186 | Đấu trường thành cổ |
