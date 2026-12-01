# Imported map encounters and decorations

V61 fills all 33 V60 maps with 222 mobs/training targets, 4–8 per zone.
Combat maps use ordinary mobs; the eight arena/Kaio/time-room maps use the BE's
existing stationary Mộc nhân (82). Their entry/exit NPCs and geometry are unchanged.
Sa mạc hoang vu retains its existing two Cađíc M per zone.

## Provenance and local configuration

The local server14 global template capture supplies new identities 86–93,
including their HP, movement type/range/speed and dart type. Sprite rectangles,
frames and zoom-4 atlases come from the public client capture
[DataNro](https://github.com/duykhongphai/DataNro/tree/main/TeaMobi/Mobs).
`mob86-93-frames.json` retains the source metadata. Zooms 1–3 use nearest-neighbor
scaling. Their packets use wide-coordinate kind 2 and ordinary-mob typeData 0;
Godzilla/Kong originally have typeData 1, but the export lacks their action table.
The supplied normal actions all reference existing, visible frames 0–9. Quỷ vàng
also retains source frame 10, intentionally blank and unused by normal actions.
Old BE mob identities 82/83 are preserved; they differ from source 82/83.

**Encounter assignments, counts, levels, positions, 5/50 damage/potential
percentages and prop positions are local configuration, not verified live
server14 spawns.** HP for ordinary mobs reuses the captured template; training
Mộc nhân uses the existing BE HP. Spawn positions come from exposed walkable
terrain, with a safe space around Ôsin and 72-pixel hover for flying mobs.

Ordinary item/gold drop rules for new mobs 86–93 and Cađíc M (95) copy the BE's
existing mob-78 rules at their existing rates, with map selector -1 so the
new maps are eligible. No boss/event reward is added.
Migration replay preserves non-empty custom spawn configurations. Matching mob
rows are retained; conflicting new mob identities abort the transaction.

## Decoration data

All 34 maps (the 33 imports plus Sa mạc hoang vu) now have valid decoration
packets: 136 prop placements in total, using existing BG templates and images
at all four zooms. No collision cells or new BG templates are introduced.
Themed props reuse trees/plants/rocks, temple/arena furniture, cave objects,
laboratory structures and Bill's trees/pillars already present in the BE.

Each map receives four curated props. Old placements on the newly imported
maps included out-of-bounds coordinates and unrelated aircraft/structures;
177/178/180/181 original packets are backed up in `decor-before-population/`.
Map 180 also had an extra trailing zero short after its BG records; replacement
packets contain exactly their declared records. Placement selection favors
exposed floor/caps so props and mobs do not sit in the opaque soil interior.

Offline checks cover loading every encounter, taking damage, death, respawn,
entry/exit menus, sprite/action bounds, PNG availability and exact BG packet
lengths. These checks do not replace a live client playthrough.

## Map configuration

| BE ID | Map | Mobs / targets | Count | Props |
|---|---|---|---|---|
| 95 | 95 | Robot bay, Robot thép | 8 | 4 |
| 101 | 101 | Xên con cấp  4, Xên con cấp  5 | 8 | 4 |
| 198 | Thánh địa Kaio | Mộc nhân | 4 | 4 |
| 121 | Đấu trường | Mộc nhân | 4 | 4 |
| 125 | Võ đài Bang | Mộc nhân | 4 | 4 |
| 199 | Bụng Mabư | Tai tím, Abo | 4 | 4 |
| 130 | Đại hội võ thuật Vũ Trụ | Mộc nhân | 4 | 4 |
| 134 | Đại hội võ thuật Vũ Trụ 6-7 | Mộc nhân | 4 | 4 |
| 156 | Tây thánh địa | Kawazu, Kinkarn, Arbee | 8 | 4 |
| 157 | Đông thánh Địa | Kawazu, Kinkarn, Arbee | 4 | 4 |
| 158 | Bắc thánh địa | Khỉ lông đen, Khỉ giáp sắt | 8 | 4 |
| 159 | Nam thánh Địa | Khỉ lông đỏ, Khỉ lông vàng | 6 | 4 |
| 187 | Map Boss | Nappa, Soldier, Appule, Raspberry | 8 | 4 |
| 188 | Hành tinh ngục tù | Khỉ lông xanh, Taburine Đỏ, Cabira, Tobi | 8 | 4 |
| 189 | Địa ngục tầng 1 | Quỷ đỏ, Quỷ xanh | 8 | 4 |
| 190 | Địa ngục tầng 2 | Quỷ xanh lá, Quỷ vàng | 8 | 4 |
| 191 | Địa ngục tầng 3 | Quỷ đỏ, Quỷ xanh lá | 8 | 4 |
| 192 | Phòng tập thời gian | Mộc nhân | 4 | 4 |
| 193 | Địa ngục tầng 4 | Quỷ xanh, Quỷ vàng | 8 | 4 |
| 194 | Phòng chờ thời gian | Mộc nhân | 4 | 4 |
| 195 | Cánh đồng tuyết 2 | Tai tím, Abo | 8 | 4 |
| 196 | Rừng tuyết 2 | Kado, Da xanh | 8 | 4 |
| 197 | Hang băng 2 | Tai tím, Da xanh | 8 | 4 |
| 176 | NEW Nam Kamê | Heo rừng, Heo rừng mẹ | 8 | 4 |
| 177 | Rừng nguyên sinh | Ếch mặt đỏ, Jinai | 8 | 4 |
| 178 | Ngọn núi phía bắc | Xên con cấp 1, Xên con cấp 2, Xên con cấp 3 | 8 | 4 |
| 179 | Phòng thí nghiệm Myuu | Robot bay, Robot thép, Cỗ máy hủy diệt | 8 | 4 |
| 180 | Mù căng chải | Ếch mặt đỏ | 8 | 4 |
| 182 | Hành tinh Bill | Godzilla, Kong | 8 | 4 |
| 183 | Hành tinh Bill | Godzilla, Kong | 8 | 4 |
| 184 | Tường thành cổ 1 | Lính độc nhãn | 8 | 4 |
| 185 | Tường thành cổ 2 | Lính đầu trọc, Lính tai dài, Lính vũ trụ | 8 | 4 |
| 186 | Đấu trường thành cổ | Mộc nhân | 4 | 4 |
