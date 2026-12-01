-- Import remaining valid server14 terrains; local one-zone visual/NPC configuration.
-- No source mob positions, rewards or event behavior are available.
-- Conflicting runtime IDs fail instead of replacing custom BE maps.
INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 95, '95', '[0,0,0,12,0]', 1, 30, '[]', '[]', '[[44,408,360,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=95 AND NAME='95'
    AND data='[0,0,0,12,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,360,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 101, '101', '[0,0,0,23,8]', 1, 30, '[]', '[]', '[[44,336,336,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=101 AND NAME='101'
    AND data='[0,0,0,23,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,336,336,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 198, 'Thánh địa Kaio', '[0,0,0,30,17]', 1, 30, '[]', '[]', '[[44,168,336,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=198 AND NAME='Thánh địa Kaio'
    AND data='[0,0,0,30,17]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,168,336,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 121, 'Đấu trường', '[0,0,0,23,8]', 1, 30, '[]', '[]', '[[44,192,312,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=121 AND NAME='Đấu trường'
    AND data='[0,0,0,23,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,192,312,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 125, 'Võ đài Bang', '[0,0,0,8,2]', 1, 30, '[]', '[]', '[[44,480,360,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=125 AND NAME='Võ đài Bang'
    AND data='[0,0,0,8,2]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,480,360,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 199, 'Bụng Mabư', '[0,0,0,12,0]', 1, 30, '[]', '[]', '[[44,168,336,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=199 AND NAME='Bụng Mabư'
    AND data='[0,0,0,12,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,168,336,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 130, 'Đại hội võ thuật Vũ Trụ', '[0,0,0,23,8]', 1, 30, '[]', '[]', '[[44,192,360,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=130 AND NAME='Đại hội võ thuật Vũ Trụ'
    AND data='[0,0,0,23,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,192,360,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 134, 'Đại hội võ thuật Vũ Trụ 6-7', '[0,0,0,23,8]', 1, 30, '[]', '[]', '[[44,192,360,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=134 AND NAME='Đại hội võ thuật Vũ Trụ 6-7'
    AND data='[0,0,0,23,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,192,360,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 156, 'Tây thánh địa', '[0,0,0,19,8]', 1, 30, '[]', '[]', '[[44,360,504,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=156 AND NAME='Tây thánh địa'
    AND data='[0,0,0,19,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,360,504,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 157, 'Đông thánh Địa', '[0,0,0,19,8]', 1, 30, '[]', '[]', '[[44,240,888,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=157 AND NAME='Đông thánh Địa'
    AND data='[0,0,0,19,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,240,888,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 158, 'Bắc thánh địa', '[0,0,0,7,2]', 1, 30, '[]', '[]', '[[44,336,528,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=158 AND NAME='Bắc thánh địa'
    AND data='[0,0,0,7,2]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,336,528,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 159, 'Nam thánh Địa', '[0,0,0,3,2]', 1, 30, '[]', '[]', '[[44,288,1032,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=159 AND NAME='Nam thánh Địa'
    AND data='[0,0,0,3,2]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,288,1032,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 187, 'Map Boss', '[0,0,0,1,0]', 1, 30, '[]', '[]', '[[44,360,552,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=187 AND NAME='Map Boss'
    AND data='[0,0,0,1,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,360,552,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 188, 'Hành tinh ngục tù', '[0,0,0,30,17]', 1, 30, '[]', '[]', '[[44,408,528,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=188 AND NAME='Hành tinh ngục tù'
    AND data='[0,0,0,30,17]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,528,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 189, 'Địa ngục tầng 1', '[0,0,0,33,0]', 1, 30, '[]', '[]', '[[44,456,384,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=189 AND NAME='Địa ngục tầng 1'
    AND data='[0,0,0,33,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,456,384,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 190, 'Địa ngục tầng 2', '[0,0,0,33,0]', 1, 30, '[]', '[]', '[[44,456,384,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=190 AND NAME='Địa ngục tầng 2'
    AND data='[0,0,0,33,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,456,384,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 191, 'Địa ngục tầng 3', '[0,0,0,33,0]', 1, 30, '[]', '[]', '[[44,504,384,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=191 AND NAME='Địa ngục tầng 3'
    AND data='[0,0,0,33,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,504,384,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 192, 'Phòng tập thời gian', '[0,0,0,14,12]', 1, 30, '[]', '[]', '[[44,504,480,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=192 AND NAME='Phòng tập thời gian'
    AND data='[0,0,0,14,12]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,504,480,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 193, 'Địa ngục tầng 4', '[0,0,0,33,0]', 1, 30, '[]', '[]', '[[44,504,384,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=193 AND NAME='Địa ngục tầng 4'
    AND data='[0,0,0,33,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,504,384,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 194, 'Phòng chờ thời gian', '[0,0,0,14,12]', 1, 30, '[]', '[]', '[[44,168,408,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=194 AND NAME='Phòng chờ thời gian'
    AND data='[0,0,0,14,12]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,168,408,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 195, 'Cánh đồng tuyết 2', '[0,0,0,32,8]', 1, 30, '[]', '[]', '[[44,408,456,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=195 AND NAME='Cánh đồng tuyết 2'
    AND data='[0,0,0,32,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,456,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 196, 'Rừng tuyết 2', '[0,0,0,32,8]', 1, 30, '[]', '[]', '[[44,408,456,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=196 AND NAME='Rừng tuyết 2'
    AND data='[0,0,0,32,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,456,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 197, 'Hang băng 2', '[0,0,0,32,8]', 1, 30, '[]', '[]', '[[44,408,456,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=197 AND NAME='Hang băng 2'
    AND data='[0,0,0,32,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,456,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 176, 'NEW Nam Kamê', '[0,0,0,3,2]', 1, 30, '[]', '[]', '[[44,480,312,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=176 AND NAME='NEW Nam Kamê'
    AND data='[0,0,0,3,2]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,480,312,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 177, 'Rừng nguyên sinh', '[0,0,0,10,8]', 1, 30, '[]', '[]', '[[44,384,384,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=177 AND NAME='Rừng nguyên sinh'
    AND data='[0,0,0,10,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,384,384,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 178, 'Ngọn núi phía bắc', '[0,0,0,23,8]', 1, 30, '[]', '[]', '[[44,408,312,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=178 AND NAME='Ngọn núi phía bắc'
    AND data='[0,0,0,23,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,312,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 179, 'Phòng thí nghiệm Myuu', '[0,0,0,33,0]', 1, 30, '[]', '[]', '[[44,432,336,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=179 AND NAME='Phòng thí nghiệm Myuu'
    AND data='[0,0,0,33,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,432,336,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 180, 'Mù căng chải', '[0,0,0,20,0]', 1, 30, '[]', '[]', '[[44,408,312,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=180 AND NAME='Mù căng chải'
    AND data='[0,0,0,20,0]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,312,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 182, 'Hành tinh Bill', '[0,0,0,34,16]', 1, 30, '[]', '[]', '[[44,480,792,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=182 AND NAME='Hành tinh Bill'
    AND data='[0,0,0,34,16]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,480,792,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 183, 'Hành tinh Bill', '[0,0,0,34,16]', 1, 30, '[]', '[]', '[[44,720,840,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=183 AND NAME='Hành tinh Bill'
    AND data='[0,0,0,34,16]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,720,840,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 184, 'Tường thành cổ 1', '[0,0,0,35,8]', 1, 30, '[]', '[]', '[[44,408,288,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=184 AND NAME='Tường thành cổ 1'
    AND data='[0,0,0,35,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,288,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 185, 'Tường thành cổ 2', '[0,0,0,35,8]', 1, 30, '[]', '[]', '[[44,408,288,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=185 AND NAME='Tường thành cổ 2'
    AND data='[0,0,0,35,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,288,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 186, 'Đấu trường thành cổ', '[0,0,0,36,8]', 1, 30, '[]', '[]', '[[44,408,480,4390]]', '[]', '[]', '[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=186 AND NAME='Đấu trường thành cổ'
    AND data='[0,0,0,36,8]' AND zones=1 AND max_player=30
    AND waypoints='[]' AND mobs='[]' AND npcs='[[44,408,480,4390]]'
    AND effect_noel='[]' AND eff_event='[]' AND effect='[]');
