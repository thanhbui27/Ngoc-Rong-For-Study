-- Captured server14 mob identities, adapted ordinary-mob sprites.
-- Encounter selection/positions and 5/50 percentages are local configuration.
-- Fill only V60 empty maps; preserve custom non-empty encounters and old templates.
INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 86, 1, 'Ếch mặt đỏ', 4000000, 33, 2, 62, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=86 AND TYPE=1 AND NAME='Ếch mặt đỏ'
    AND hp=4000000 AND range_move=33 AND speed=2 AND dart_type=62
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 87, 4, 'Jinai', 6000000, 33, 2, 66, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=87 AND TYPE=4 AND NAME='Jinai'
    AND hp=6000000 AND range_move=33 AND speed=2 AND dart_type=66
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 88, 1, 'Quỷ đỏ', 1000000, 33, 2, 66, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=88 AND TYPE=1 AND NAME='Quỷ đỏ'
    AND hp=1000000 AND range_move=33 AND speed=2 AND dart_type=66
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 89, 1, 'Quỷ xanh', 1500000, 33, 2, 62, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=89 AND TYPE=1 AND NAME='Quỷ xanh'
    AND hp=1500000 AND range_move=33 AND speed=2 AND dart_type=62
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 90, 1, 'Quỷ xanh lá', 1000000, 33, 2, 66, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=90 AND TYPE=1 AND NAME='Quỷ xanh lá'
    AND hp=1000000 AND range_move=33 AND speed=2 AND dart_type=66
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 91, 1, 'Quỷ vàng', 1500000, 33, 2, 62, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=91 AND TYPE=1 AND NAME='Quỷ vàng'
    AND hp=1500000 AND range_move=33 AND speed=2 AND dart_type=62
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 92, 1, 'Godzilla', 1500000, 33, 2, 43, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=92 AND TYPE=1 AND NAME='Godzilla'
    AND hp=1500000 AND range_move=33 AND speed=2 AND dart_type=43
    AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 93, 1, 'Kong', 1500000, 33, 2, 43, 5, 50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=93 AND TYPE=1 AND NAME='Kong'
    AND hp=1500000 AND range_move=33 AND speed=2 AND dart_type=43
    AND percent_dame=5 AND percent_tiem_nang=50);

UPDATE map_template SET mobs='[[37,10,30000,84,288],[38,10,30000,252,288],[37,10,30000,564,288],[38,10,30000,732,360],[37,10,30000,948,192],[38,10,30000,1164,360],[37,10,30000,1380,144],[38,10,30000,1596,360]]' WHERE id=95 AND NAME='95'
    AND data='[0,0,0,12,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[61,15,350000,84,384],[62,15,400000,180,384],[61,15,350000,516,240],[62,15,400000,732,288],[61,15,350000,948,288],[62,15,400000,1164,336],[61,15,350000,1380,384],[62,15,400000,1596,336]]' WHERE id=101 AND NAME='101'
    AND data='[0,0,0,23,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,276,336],[82,20,2000000000,396,336],[82,20,2000000000,516,336],[82,20,2000000000,636,336]]' WHERE id=198 AND NAME='Thánh địa Kaio'
    AND data='[0,0,0,30,17]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,312],[82,20,2000000000,300,288],[82,20,2000000000,492,288],[82,20,2000000000,684,312]]' WHERE id=121 AND NAME='Đấu trường'
    AND data='[0,0,0,23,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,216],[82,20,2000000000,588,360],[82,20,2000000000,1092,432],[82,20,2000000000,1596,360]]' WHERE id=125 AND NAME='Võ đài Bang'
    AND data='[0,0,0,8,2]' AND mobs='[]';

UPDATE map_template SET mobs='[[66,15,350000,348,336],[67,15,400000,444,336],[66,15,350000,540,336],[67,15,400000,636,336]]' WHERE id=199 AND NAME='Bụng Mabư'
    AND data='[0,0,0,12,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,360],[82,20,2000000000,300,360],[82,20,2000000000,492,360],[82,20,2000000000,684,360]]' WHERE id=130 AND NAME='Đại hội võ thuật Vũ Trụ'
    AND data='[0,0,0,23,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,360],[82,20,2000000000,300,360],[82,20,2000000000,492,360],[82,20,2000000000,684,360]]' WHERE id=134 AND NAME='Đại hội võ thuật Vũ Trụ 6-7'
    AND data='[0,0,0,23,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[73,10,50000,84,816],[74,10,55000,180,504],[75,10,60000,444,288],[73,10,50000,636,360],[74,10,55000,804,624],[75,10,60000,996,288],[73,10,50000,1164,624],[74,10,55000,1356,624]]' WHERE id=156 AND NAME='Tây thánh địa'
    AND data='[0,0,0,19,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[73,10,50000,108,1128],[74,10,55000,348,768],[75,10,60000,612,936],[73,10,50000,876,1008]]' WHERE id=157 AND NAME='Đông thánh Địa'
    AND data='[0,0,0,19,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[54,15,300000,84,456],[55,15,350000,372,336],[54,15,300000,492,624],[55,15,350000,708,552],[54,15,300000,924,624],[55,15,350000,1140,600],[54,15,300000,1332,600],[55,15,350000,1548,600]]' WHERE id=158 AND NAME='Bắc thánh địa'
    AND data='[0,0,0,7,2]' AND mobs='[]';

UPDATE map_template SET mobs='[[56,15,400000,84,984],[57,15,450000,300,672],[56,15,400000,492,1032],[57,15,450000,708,1104],[56,15,400000,900,1128],[57,15,450000,1116,1344]]' WHERE id=159 AND NAME='Nam thánh Địa'
    AND data='[0,0,0,3,2]' AND mobs='[]';

UPDATE map_template SET mobs='[[39,10,40000,84,552],[40,10,50000,180,552],[41,10,60000,540,552],[42,10,70000,636,552],[39,10,40000,804,552],[40,10,50000,996,552],[41,10,60000,1164,552],[42,10,70000,1356,552]]' WHERE id=187 AND NAME='Map Boss'
    AND data='[0,0,0,1,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[78,20,2000000,84,480],[79,20,3000000,252,456],[80,20,4000000,564,600],[81,20,5000000,732,600],[78,20,2000000,948,600],[79,20,3000000,1164,528],[80,20,4000000,1380,576],[81,20,5000000,1596,576]]' WHERE id=188 AND NAME='Hành tinh ngục tù'
    AND data='[0,0,0,30,17]' AND mobs='[]';

UPDATE map_template SET mobs='[[88,20,1000000,84,288],[89,20,1500000,300,288],[88,20,1000000,612,432],[89,20,1500000,756,408],[88,20,1000000,972,408],[89,20,1500000,1188,408],[88,20,1000000,1428,432],[89,20,1500000,1644,288]]' WHERE id=189 AND NAME='Địa ngục tầng 1'
    AND data='[0,0,0,33,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[90,20,1000000,84,288],[91,20,1500000,300,288],[90,20,1000000,612,432],[91,20,1500000,756,408],[90,20,1000000,972,312],[91,20,1500000,1188,312],[90,20,1000000,1428,432],[91,20,1500000,1644,288]]' WHERE id=190 AND NAME='Địa ngục tầng 2'
    AND data='[0,0,0,33,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[88,20,1000000,84,288],[90,20,1000000,348,288],[88,20,1000000,660,432],[90,20,1000000,876,312],[88,20,1000000,1164,312],[90,20,1000000,1428,432],[88,20,1000000,1692,288],[90,20,1000000,1956,408]]' WHERE id=191 AND NAME='Địa ngục tầng 3'
    AND data='[0,0,0,33,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,480],[82,20,2000000000,708,480],[82,20,2000000000,1332,480],[82,20,2000000000,1956,480]]' WHERE id=192 AND NAME='Phòng tập thời gian'
    AND data='[0,0,0,14,12]' AND mobs='[]';

UPDATE map_template SET mobs='[[89,20,1500000,84,288],[91,20,1500000,348,288],[89,20,1500000,660,432],[91,20,1500000,852,408],[89,20,1500000,1164,312],[91,20,1500000,1428,432],[89,20,1500000,1692,288],[91,20,1500000,1956,408]]' WHERE id=193 AND NAME='Địa ngục tầng 4'
    AND data='[0,0,0,33,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,456],[82,20,2000000000,276,408],[82,20,2000000000,444,408],[82,20,2000000000,636,408]]' WHERE id=194 AND NAME='Phòng chờ thời gian'
    AND data='[0,0,0,14,12]' AND mobs='[]';

UPDATE map_template SET mobs='[[66,15,350000,84,456],[67,15,400000,228,456],[66,15,350000,588,456],[67,15,400000,732,456],[66,15,350000,948,456],[67,15,400000,1164,456],[66,15,350000,1380,456],[67,15,400000,1596,456]]' WHERE id=195 AND NAME='Cánh đồng tuyết 2'
    AND data='[0,0,0,32,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[68,15,450000,84,456],[69,15,500000,228,384],[68,15,450000,588,456],[69,15,500000,756,384],[68,15,450000,948,456],[69,15,500000,1164,192],[68,15,450000,1380,456],[69,15,500000,1596,384]]' WHERE id=196 AND NAME='Rừng tuyết 2'
    AND data='[0,0,0,32,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[66,15,350000,84,456],[69,15,500000,300,120],[66,15,350000,516,192],[69,15,500000,732,384],[66,15,350000,900,456],[69,15,500000,1140,384],[66,15,350000,1356,456],[69,15,500000,1548,360]]' WHERE id=197 AND NAME='Hang băng 2'
    AND data='[0,0,0,32,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[16,5,1500,84,168],[19,5,12000,300,240],[16,5,1500,636,360],[19,5,12000,732,360],[16,5,1500,876,360],[19,5,12000,1068,360],[16,5,1500,1284,360],[19,5,12000,1476,360]]' WHERE id=176 AND NAME='NEW Nam Kamê'
    AND data='[0,0,0,3,2]' AND mobs='[]';

UPDATE map_template SET mobs='[[86,20,4000000,84,312],[87,20,6000000,252,288],[86,20,4000000,540,432],[87,20,6000000,684,360],[86,20,4000000,900,432],[87,20,6000000,1092,312],[86,20,4000000,1308,312],[87,20,6000000,1500,240]]' WHERE id=177 AND NAME='Rừng nguyên sinh'
    AND data='[0,0,0,10,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[58,15,200000,84,384],[59,15,250000,252,384],[60,15,300000,564,384],[58,15,200000,732,168],[59,15,250000,948,168],[60,15,300000,1164,384],[58,15,200000,1380,312],[59,15,250000,1596,384]]' WHERE id=178 AND NAME='Ngọn núi phía bắc'
    AND data='[0,0,0,23,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[37,10,30000,84,144],[38,10,30000,300,240],[76,10,80000,612,336],[37,10,30000,756,264],[38,10,30000,972,336],[76,10,80000,1188,336],[37,10,30000,1428,288],[38,10,30000,1644,240]]' WHERE id=179 AND NAME='Phòng thí nghiệm Myuu'
    AND data='[0,0,0,33,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[86,20,4000000,84,408],[86,20,4000000,252,408],[86,20,4000000,588,312],[86,20,4000000,732,408],[86,20,4000000,948,312],[86,20,4000000,1164,312],[86,20,4000000,1380,408],[86,20,4000000,1596,408]]' WHERE id=180 AND NAME='Mù căng chải'
    AND data='[0,0,0,20,0]' AND mobs='[]';

UPDATE map_template SET mobs='[[92,20,1500000,84,1056],[93,20,1500000,324,1008],[92,20,1500000,588,1032],[93,20,1500000,852,696],[92,20,1500000,1092,696],[93,20,1500000,1356,816],[92,20,1500000,1596,768],[93,20,1500000,1836,768]]' WHERE id=182 AND NAME='Hành tinh Bill'
    AND data='[0,0,0,34,16]' AND mobs='[]';

UPDATE map_template SET mobs='[[92,20,1500000,84,816],[93,20,1500000,300,912],[92,20,1500000,588,1008],[93,20,1500000,948,840],[92,20,1500000,1068,840],[93,20,1500000,1332,960],[92,20,1500000,1596,744],[93,20,1500000,1836,744]]' WHERE id=183 AND NAME='Hành tinh Bill'
    AND data='[0,0,0,34,16]' AND mobs='[]';

UPDATE map_template SET mobs='[[34,10,30000,84,264],[35,10,30000,252,240],[34,10,30000,564,240],[35,10,30000,732,264],[34,10,30000,948,264],[35,10,30000,1164,264],[34,10,30000,1380,264],[35,10,30000,1596,264]]' WHERE id=184 AND NAME='Tường thành cổ 1'
    AND data='[0,0,0,35,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[51,15,150000,84,264],[52,15,160000,252,240],[53,15,170000,564,240],[51,15,150000,732,264],[52,15,160000,948,264],[53,15,170000,1164,264],[51,15,150000,1380,264],[52,15,160000,1596,264]]' WHERE id=185 AND NAME='Tường thành cổ 2'
    AND data='[0,0,0,35,8]' AND mobs='[]';

UPDATE map_template SET mobs='[[82,20,2000000000,84,264],[82,20,2000000000,588,192],[82,20,2000000000,1092,168],[82,20,2000000000,1596,264]]' WHERE id=186 AND NAME='Đấu trường thành cổ'
    AND data='[0,0,0,36,8]' AND mobs='[]';
