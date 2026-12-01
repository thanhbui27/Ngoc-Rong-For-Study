-- SUPERSEDED: DO NOT APPLY. Whole-body torso rig rejected; separate native part data required.
-- DRAFT ONLY: new designs and compatible source pets remain pending user review.

-- Keep all item IDs, names, gender, descriptions, requirements and stats.

-- Exclude Nro Not Buff #1273 and Cai trang Test #1849.

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2700' AND NOT (`id`='2700' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2700','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2700');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2701' AND NOT (`id`='2701' AND `TYPE`='1' AND `DATA`='[[32394,-27,-31],[32388,-23,-39],[32389,-26,-41],[32390,-21,-41],[32391,-25,-39],[32392,-23,-39],[32393,-24,-40],[32394,-21,-31],[32395,-17,-28],[32396,-24,-27],[32397,-25,-37],[32398,-22,-37],[32399,-22,-29],[32400,-20,-40],[32401,-24,-38],[32402,-26,-37],[32403,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2701','1','[[32394,-27,-31],[32388,-23,-39],[32389,-26,-41],[32390,-21,-41],[32391,-25,-39],[32392,-23,-39],[32393,-24,-40],[32394,-21,-31],[32395,-17,-28],[32396,-24,-27],[32397,-25,-37],[32398,-22,-37],[32399,-22,-29],[32400,-20,-40],[32401,-24,-38],[32402,-26,-37],[32403,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2701');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2702' AND NOT (`id`='2702' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2702','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2702');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2703' AND NOT (`id`='2703' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2703','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2703');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2704' AND NOT (`id`='2704' AND `TYPE`='1' AND `DATA`='[[32411,-27,-31],[32405,-23,-39],[32406,-26,-41],[32407,-21,-41],[32408,-25,-39],[32409,-23,-39],[32410,-24,-40],[32411,-21,-31],[32412,-17,-28],[32413,-24,-27],[32414,-25,-37],[32415,-22,-37],[32416,-22,-29],[32417,-20,-40],[32418,-24,-38],[32419,-26,-37],[32420,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2704','1','[[32411,-27,-31],[32405,-23,-39],[32406,-26,-41],[32407,-21,-41],[32408,-25,-39],[32409,-23,-39],[32410,-24,-40],[32411,-21,-31],[32412,-17,-28],[32413,-24,-27],[32414,-25,-37],[32415,-22,-37],[32416,-22,-29],[32417,-20,-40],[32418,-24,-38],[32419,-26,-37],[32420,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2704');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2705' AND NOT (`id`='2705' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2705','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2705');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2706' AND NOT (`id`='2706' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2706','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2706');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2707' AND NOT (`id`='2707' AND `TYPE`='1' AND `DATA`='[[32428,-27,-31],[32422,-23,-39],[32423,-26,-41],[32424,-21,-41],[32425,-25,-39],[32426,-23,-39],[32427,-24,-40],[32428,-21,-31],[32429,-17,-28],[32430,-24,-27],[32431,-25,-37],[32432,-22,-37],[32433,-22,-29],[32434,-20,-40],[32435,-24,-38],[32436,-26,-37],[32437,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2707','1','[[32428,-27,-31],[32422,-23,-39],[32423,-26,-41],[32424,-21,-41],[32425,-25,-39],[32426,-23,-39],[32427,-24,-40],[32428,-21,-31],[32429,-17,-28],[32430,-24,-27],[32431,-25,-37],[32432,-22,-37],[32433,-22,-29],[32434,-20,-40],[32435,-24,-38],[32436,-26,-37],[32437,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2707');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2708' AND NOT (`id`='2708' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2708','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2708');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2709' AND NOT (`id`='2709' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2709','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2709');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2710' AND NOT (`id`='2710' AND `TYPE`='1' AND `DATA`='[[32445,-27,-31],[32439,-23,-39],[32440,-26,-41],[32441,-21,-41],[32442,-25,-39],[32443,-23,-39],[32444,-24,-40],[32445,-21,-31],[32446,-17,-28],[32447,-24,-27],[32448,-25,-37],[32449,-22,-37],[32450,-22,-29],[32451,-20,-40],[32452,-24,-38],[32453,-26,-37],[32454,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2710','1','[[32445,-27,-31],[32439,-23,-39],[32440,-26,-41],[32441,-21,-41],[32442,-25,-39],[32443,-23,-39],[32444,-24,-40],[32445,-21,-31],[32446,-17,-28],[32447,-24,-27],[32448,-25,-37],[32449,-22,-37],[32450,-22,-29],[32451,-20,-40],[32452,-24,-38],[32453,-26,-37],[32454,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2710');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2711' AND NOT (`id`='2711' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2711','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2711');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2712' AND NOT (`id`='2712' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2712','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2712');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2713' AND NOT (`id`='2713' AND `TYPE`='1' AND `DATA`='[[32462,-27,-31],[32456,-23,-39],[32457,-26,-41],[32458,-21,-41],[32459,-25,-39],[32460,-23,-39],[32461,-24,-40],[32462,-21,-31],[32463,-17,-28],[32464,-24,-27],[32465,-25,-37],[32466,-22,-37],[32467,-22,-29],[32468,-20,-40],[32469,-24,-38],[32470,-26,-37],[32471,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2713','1','[[32462,-27,-31],[32456,-23,-39],[32457,-26,-41],[32458,-21,-41],[32459,-25,-39],[32460,-23,-39],[32461,-24,-40],[32462,-21,-31],[32463,-17,-28],[32464,-24,-27],[32465,-25,-37],[32466,-22,-37],[32467,-22,-29],[32468,-20,-40],[32469,-24,-38],[32470,-26,-37],[32471,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2713');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2714' AND NOT (`id`='2714' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2714','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2714');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2715' AND NOT (`id`='2715' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2715','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2715');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2716' AND NOT (`id`='2716' AND `TYPE`='1' AND `DATA`='[[32479,-27,-31],[32473,-23,-39],[32474,-26,-41],[32475,-21,-41],[32476,-25,-39],[32477,-23,-39],[32478,-24,-40],[32479,-21,-31],[32480,-17,-28],[32481,-24,-27],[32482,-25,-37],[32483,-22,-37],[32484,-22,-29],[32485,-20,-40],[32486,-24,-38],[32487,-26,-37],[32488,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2716','1','[[32479,-27,-31],[32473,-23,-39],[32474,-26,-41],[32475,-21,-41],[32476,-25,-39],[32477,-23,-39],[32478,-24,-40],[32479,-21,-31],[32480,-17,-28],[32481,-24,-27],[32482,-25,-37],[32483,-22,-37],[32484,-22,-29],[32485,-20,-40],[32486,-24,-38],[32487,-26,-37],[32488,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2716');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2717' AND NOT (`id`='2717' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2717','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2717');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2718' AND NOT (`id`='2718' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2718','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2718');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2719' AND NOT (`id`='2719' AND `TYPE`='1' AND `DATA`='[[32496,-27,-31],[32490,-23,-39],[32491,-26,-41],[32492,-21,-41],[32493,-25,-39],[32494,-23,-39],[32495,-24,-40],[32496,-21,-31],[32497,-17,-28],[32498,-24,-27],[32499,-25,-37],[32500,-22,-37],[32501,-22,-29],[32502,-20,-40],[32503,-24,-38],[32504,-26,-37],[32505,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2719','1','[[32496,-27,-31],[32490,-23,-39],[32491,-26,-41],[32492,-21,-41],[32493,-25,-39],[32494,-23,-39],[32495,-24,-40],[32496,-21,-31],[32497,-17,-28],[32498,-24,-27],[32499,-25,-37],[32500,-22,-37],[32501,-22,-29],[32502,-20,-40],[32503,-24,-38],[32504,-26,-37],[32505,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2719');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2720' AND NOT (`id`='2720' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2720','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2720');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2721' AND NOT (`id`='2721' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2721','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2721');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2722' AND NOT (`id`='2722' AND `TYPE`='1' AND `DATA`='[[32513,-27,-31],[32507,-23,-39],[32508,-26,-41],[32509,-21,-41],[32510,-25,-39],[32511,-23,-39],[32512,-24,-40],[32513,-21,-31],[32514,-17,-28],[32515,-24,-27],[32516,-25,-37],[32517,-22,-37],[32518,-22,-29],[32519,-20,-40],[32520,-24,-38],[32521,-26,-37],[32522,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2722','1','[[32513,-27,-31],[32507,-23,-39],[32508,-26,-41],[32509,-21,-41],[32510,-25,-39],[32511,-23,-39],[32512,-24,-40],[32513,-21,-31],[32514,-17,-28],[32515,-24,-27],[32516,-25,-37],[32517,-22,-37],[32518,-22,-29],[32519,-20,-40],[32520,-24,-38],[32521,-26,-37],[32522,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2722');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2723' AND NOT (`id`='2723' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2723','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2723');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2724' AND NOT (`id`='2724' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2724','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2724');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2725' AND NOT (`id`='2725' AND `TYPE`='1' AND `DATA`='[[32530,-27,-31],[32524,-23,-39],[32525,-26,-41],[32526,-21,-41],[32527,-25,-39],[32528,-23,-39],[32529,-24,-40],[32530,-21,-31],[32531,-17,-28],[32532,-24,-27],[32533,-25,-37],[32534,-22,-37],[32535,-22,-29],[32536,-20,-40],[32537,-24,-38],[32538,-26,-37],[32539,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2725','1','[[32530,-27,-31],[32524,-23,-39],[32525,-26,-41],[32526,-21,-41],[32527,-25,-39],[32528,-23,-39],[32529,-24,-40],[32530,-21,-31],[32531,-17,-28],[32532,-24,-27],[32533,-25,-37],[32534,-22,-37],[32535,-22,-29],[32536,-20,-40],[32537,-24,-38],[32538,-26,-37],[32539,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2725');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2726' AND NOT (`id`='2726' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2726','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2726');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2727' AND NOT (`id`='2727' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2727','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2727');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2728' AND NOT (`id`='2728' AND `TYPE`='1' AND `DATA`='[[32548,-27,-31],[32541,-23,-39],[32542,-26,-41],[32543,-21,-41],[32544,-25,-39],[32545,-23,-39],[32547,-24,-40],[32548,-21,-31],[32549,-17,-28],[32550,-24,-27],[32551,-25,-37],[32552,-22,-37],[32553,-22,-29],[32554,-20,-40],[32555,-24,-38],[32556,-26,-37],[32557,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2728','1','[[32548,-27,-31],[32541,-23,-39],[32542,-26,-41],[32543,-21,-41],[32544,-25,-39],[32545,-23,-39],[32547,-24,-40],[32548,-21,-31],[32549,-17,-28],[32550,-24,-27],[32551,-25,-37],[32552,-22,-37],[32553,-22,-29],[32554,-20,-40],[32555,-24,-38],[32556,-26,-37],[32557,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2728');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2729' AND NOT (`id`='2729' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2729','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2729');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2730' AND NOT (`id`='2730' AND `TYPE`='0' AND `DATA`='[[2955,0,-12],[2955,0,-12],[2955,0,-12]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2730','0','[[2955,0,-12],[2955,0,-12],[2955,0,-12]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2730');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2731' AND NOT (`id`='2731' AND `TYPE`='1' AND `DATA`='[[32565,-27,-31],[32559,-23,-39],[32560,-26,-41],[32561,-21,-41],[32562,-25,-39],[32563,-23,-39],[32564,-24,-40],[32565,-21,-31],[32566,-17,-28],[32567,-24,-27],[32568,-25,-37],[32569,-22,-37],[32570,-22,-29],[32571,-20,-40],[32572,-24,-38],[32573,-26,-37],[32574,-21,-31]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2731','1','[[32565,-27,-31],[32559,-23,-39],[32560,-26,-41],[32561,-21,-41],[32562,-25,-39],[32563,-23,-39],[32564,-24,-40],[32565,-21,-31],[32566,-17,-28],[32567,-24,-27],[32568,-25,-37],[32569,-22,-37],[32570,-22,-29],[32571,-20,-40],[32572,-24,-38],[32573,-26,-37],[32574,-21,-31]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2731');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2732' AND NOT (`id`='2732' AND `TYPE`='2' AND `DATA`='[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2732','2','[[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2732');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='628' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='628' AND `head`='2700' AND `body`='2701' AND `leg`='2702' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2700',`body`='2701',`leg`='2702',`bag`='-1' WHERE `id_temp`='628' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2700' AND NOT (`head_id`='2700' AND `avatar_id`='32404'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2700','32404' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2700');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='5721' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='32404' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Hải Tặc',`description`='Cải trang Hải Tặc Tí Hon',`icon_id`='32404',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='5721' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='1303' AND NOT (`id_temp`='1303' AND `head`='2703' AND `body`='2704' AND `leg`='2705' AND `bag`='-1'));

INSERT INTO `cai_trang` (`id_temp`,`head`,`body`,`leg`,`bag`) SELECT '1303','2703','2704','2705','-1' WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='1303');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2703' AND NOT (`head_id`='2703' AND `avatar_id`='32421'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2703','32421' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2703');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='11183' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='32421' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Bình',`description`='Test',`icon_id`='32421',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='11183' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1790' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='1790' AND `head`='2706' AND `body`='2707' AND `leg`='2708' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2706',`body`='2707',`leg`='2708',`bag`='-1' WHERE `id_temp`='1790' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2706' AND NOT (`head_id`='2706' AND `avatar_id`='32438'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2706','32438' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2706');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='14794' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32438' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='CT Đặng Văn Chiến',`description`='Vật phẩm sự kiện',`icon_id`='32438',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='14794' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1839' AND `head`='2397' AND `body`='2398' AND `leg`='2399' AND `bag`='-1') OR (`id_temp`='1839' AND `head`='2709' AND `body`='2710' AND `leg`='2711' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2709',`body`='2710',`leg`='2711',`bag`='-1' WHERE `id_temp`='1839' AND `head`='2397' AND `body`='2398' AND `leg`='2399' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2709' AND NOT (`head_id`='2709' AND `avatar_id`='32455'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2709','32455' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2709');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15327' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32455' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Fide chai',`description`='Vật phẩm sự kiện',`icon_id`='32455',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15327' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1905' AND `head`='2428' AND `body`='2429' AND `leg`='2430' AND `bag`='-1') OR (`id_temp`='1905' AND `head`='2712' AND `body`='2713' AND `leg`='2714' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2712',`body`='2713',`leg`='2714',`bag`='-1' WHERE `id_temp`='1905' AND `head`='2428' AND `body`='2429' AND `leg`='2430' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2712' AND NOT (`head_id`='2712' AND `avatar_id`='32472'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2712','32472' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2712');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15948' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32472' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Sida',`description`='Vật phẩm sự kiện',`icon_id`='32472',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15948' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1908' AND `head`='2431' AND `body`='2432' AND `leg`='2433' AND `bag`='-1') OR (`id_temp`='1908' AND `head`='2715' AND `body`='2716' AND `leg`='2717' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2715',`body`='2716',`leg`='2717',`bag`='-1' WHERE `id_temp`='1908' AND `head`='2431' AND `body`='2432' AND `leg`='2433' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2715' AND NOT (`head_id`='2715' AND `avatar_id`='32489'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2715','32489' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2715');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15977' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32489' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Heles',`description`='Vật phẩm sự kiện',`icon_id`='32489',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15977' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1911' AND `head`='2434' AND `body`='2435' AND `leg`='2436' AND `bag`='-1') OR (`id_temp`='1911' AND `head`='2718' AND `body`='2719' AND `leg`='2720' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2718',`body`='2719',`leg`='2720',`bag`='-1' WHERE `id_temp`='1911' AND `head`='2434' AND `body`='2435' AND `leg`='2436' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2718' AND NOT (`head_id`='2718' AND `avatar_id`='32506'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2718','32506' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2718');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16007' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32506' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Rumsshi',`description`='Vật phẩm sự kiện',`icon_id`='32506',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16007' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1912' AND `head`='2437' AND `body`='2438' AND `leg`='2439' AND `bag`='-1') OR (`id_temp`='1912' AND `head`='2721' AND `body`='2722' AND `leg`='2723' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2721',`body`='2722',`leg`='2723',`bag`='-1' WHERE `id_temp`='1912' AND `head`='2437' AND `body`='2438' AND `leg`='2439' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2721' AND NOT (`head_id`='2721' AND `avatar_id`='32523'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2721','32523' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2721');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32523' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Mosco',`description`='Vật phẩm sự kiện',`icon_id`='32523',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1991' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='1991' AND `head`='2724' AND `body`='2725' AND `leg`='2726' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2724',`body`='2725',`leg`='2726',`bag`='-1' WHERE `id_temp`='1991' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2724' AND NOT (`head_id`='2724' AND `avatar_id`='32540'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2724','32540' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2724');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16761' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32540' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Thủy Thủ Mặt Trăng',`description`='Vật phẩm sự kiện',`icon_id`='32540',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16761' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='2047' AND NOT (`id_temp`='2047' AND `head`='2727' AND `body`='2728' AND `leg`='2729' AND `bag`='-1'));

INSERT INTO `cai_trang` (`id_temp`,`head`,`body`,`leg`,`bag`) SELECT '2047','2727','2728','2729','-1' WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='2047');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2727' AND NOT (`head_id`='2727' AND `avatar_id`='32558'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2727','32558' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2727');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='18178' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='32558' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Kamin',`description`='Cải trang thành Kamin',`icon_id`='32558',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='18178' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='2063' AND `head`='2042' AND `body`='2043' AND `leg`='2044' AND `bag`='-1') OR (`id_temp`='2063' AND `head`='2730' AND `body`='2731' AND `leg`='2732' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2730',`body`='2731',`leg`='2732',`bag`='-1' WHERE `id_temp`='2063' AND `head`='2042' AND `body`='2043' AND `leg`='2044' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2730' AND NOT (`head_id`='2730' AND `avatar_id`='32575'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2730','32575' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2730');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='17470' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32575' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Belmod',`description`='Vật phẩm sự kiện',`icon_id`='32575',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='17470' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2055' AND `icon`='18280' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2055' AND `icon`='32373' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32373',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2055' AND `icon`='18280' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2055' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Lửa' AND `description`='Có Sức Mạnh To Lớn Của Lửa' AND `icon_id`='18281' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2055' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Lửa' AND `description`='Có Sức Mạnh To Lớn Của Lửa' AND `icon_id`='32374' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Thú Lửa',`description`='Có Sức Mạnh To Lớn Của Lửa',`icon_id`='32374',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2055' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Lửa' AND `description`='Có Sức Mạnh To Lớn Của Lửa' AND `icon_id`='18281' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2056' AND `icon`='18278' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2056' AND `icon`='32375' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32375',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2056' AND `icon`='18278' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2056' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Băng' AND `description`='Có Sức Mạnh To Lớn Của Băng' AND `icon_id`='18281' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2056' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Băng' AND `description`='Có Sức Mạnh To Lớn Của Băng' AND `icon_id`='32376' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Thú Băng',`description`='Có Sức Mạnh To Lớn Của Băng',`icon_id`='32376',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2056' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Thú Băng' AND `description`='Có Sức Mạnh To Lớn Của Băng' AND `icon_id`='18281' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2057' AND `icon`='18274' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2057' AND `icon`='32377' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32377',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2057' AND `icon`='18274' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2057' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Rừng Xanh' AND `description`='Pet Thần Thoại Rừng Xanh' AND `icon_id`='18275' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2057' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Rừng Xanh' AND `description`='Pet Thần Thoại Rừng Xanh' AND `icon_id`='32378' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Rừng Xanh',`description`='Pet Thần Thoại Rừng Xanh',`icon_id`='32378',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2057' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Rừng Xanh' AND `description`='Pet Thần Thoại Rừng Xanh' AND `icon_id`='18275' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2058' AND `icon`='18276' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2058' AND `icon`='32379' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32379',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2058' AND `icon`='18276' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2058' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Chiến Binh' AND `description`='Linh Thú Chiến Binh' AND `icon_id`='18277' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2058' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Chiến Binh' AND `description`='Linh Thú Chiến Binh' AND `icon_id`='32380' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Chiến Binh',`description`='Linh Thú Chiến Binh',`icon_id`='32380',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2058' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Chiến Binh' AND `description`='Linh Thú Chiến Binh' AND `icon_id`='18277' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2060' AND `icon`='18304' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2060' AND `icon`='32381' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32381',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2060' AND `icon`='18304' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2060' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Phượng Hoàng Lửa' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='18305' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2060' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Phượng Hoàng Lửa' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32382' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Phượng Hoàng Lửa',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32382',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2060' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Phượng Hoàng Lửa' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='18305' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `pet_follow` WHERE `id_temp`='2097' AND NOT (`id_temp`='2097' AND `icon`='32383' AND `width`='75' AND `height`='75' AND `frame`='8'));

INSERT INTO `pet_follow` (`id_temp`,`icon`,`width`,`height`,`frame`) SELECT '2097','32383','75','75','8' WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE `id_temp`='2097');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2097' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14069' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2097' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32384' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Dragon',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32384',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2097' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14069' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2071' AND `icon`='14000' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2071' AND `icon`='32576' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32576',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2071' AND `icon`='14000' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2071' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon Rider' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14001' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2071' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon Rider' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32577' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Dragon Rider',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32577',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2071' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Dragon Rider' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14001' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2073' AND `icon`='14004' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2073' AND `icon`='32578' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32578',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2073' AND `icon`='14004' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2073' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Red)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14005' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2073' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Red)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32579' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Devil (Red)',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32579',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2073' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Red)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14005' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='2074' AND `icon`='14008' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='2074' AND `icon`='32580' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32580',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='2074' AND `icon`='14008' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2074' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Pure)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2074' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Pure)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32581' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Devil (Pure)',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32581',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2074' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Devil (Pure)' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='3087' AND `icon`='18282' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='3087' AND `icon`='32703' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32703',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='3087' AND `icon`='18282' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='3087' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Tử Điểu' AND `description`='Ma Thú Chim Tối Thượng' AND `icon_id`='18283' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='3087' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Tử Điểu' AND `description`='Ma Thú Chim Tối Thượng' AND `icon_id`='32704' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Tử Điểu',`description`='Ma Thú Chim Tối Thượng',`icon_id`='32704',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='3087' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Tử Điểu' AND `description`='Ma Thú Chim Tối Thượng' AND `icon_id`='18283' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow` WHERE (`id_temp`='3088' AND `icon`='14002' AND `width`='75' AND `height`='75' AND `frame`='8') OR (`id_temp`='3088' AND `icon`='32705' AND `width`='75' AND `height`='75' AND `frame`='8'));

UPDATE `pet_follow` SET `icon`='32705',`width`='75',`height`='75',`frame`='8' WHERE `id_temp`='3088' AND `icon`='14002' AND `width`='75' AND `height`='75' AND `frame`='8';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='3088' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Angel Rose' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14003' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='3088' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Angel Rose' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='32706' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='72',`gender`='3',`NAME`='Angel Rose',`description`='Vật Phẩm Quý Hiếm',`icon_id`='32706',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='3088' AND `TYPE`='72' AND `gender`='3' AND `NAME`='Angel Rose' AND `description`='Vật Phẩm Quý Hiếm' AND `icon_id`='14003' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `flag_bag` WHERE `id`='194' AND NOT (`id`='194' AND `NAME`='Hồn Ma Fide' AND `icon_id`='32715' AND `icon_data`='32707,32708,32709,32710,32711,32712,32713,32714' AND `gold`='-1' AND `gem`='-1'));

INSERT INTO `flag_bag` (`id`,`NAME`,`icon_id`,`icon_data`,`gold`,`gem`) SELECT '194','Hồn Ma Fide','32715','32707,32708,32709,32710,32711,32712,32713,32714','-1','-1' WHERE NOT EXISTS (SELECT 1 FROM `flag_bag` WHERE `id`='194');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1258' AND `TYPE`='11' AND `gender`='3' AND `NAME`='Hồn Ma Fide' AND `description`='Vật phẩm sự kiện' AND `icon_id`='20058' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1258' AND `TYPE`='11' AND `gender`='3' AND `NAME`='Hồn Ma Fide' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32715' AND `part`='194' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='11',`gender`='3',`NAME`='Hồn Ma Fide',`description`='Vật phẩm sự kiện',`icon_id`='32715',`part`='194',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1258' AND `TYPE`='11' AND `gender`='3' AND `NAME`='Hồn Ma Fide' AND `description`='Vật phẩm sự kiện' AND `icon_id`='20058' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2018' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Vé Đổi Kẹo' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15026' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000') OR (`id`='2018' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Vé Đổi Kẹo' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32716' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000'));

UPDATE `item_template` SET `TYPE`='27',`gender`='3',`NAME`='Vé Đổi Kẹo',`description`='Vật phẩm sự kiện',`icon_id`='32716',`part`='-1',`is_up_to_up`='0',`power_require`='1500000' WHERE `id`='2018' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Vé Đổi Kẹo' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15026' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='1500000';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2080' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Cá tiên tri' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16412' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2080' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Cá tiên tri' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32717' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='27',`gender`='3',`NAME`='Cá tiên tri',`description`='Vật phẩm sự kiện',`icon_id`='32717',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2080' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Cá tiên tri' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16412' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2090' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Trứng Linh Thú' AND `description`='Mở ra để nhận linh thú, có 10% tỉ lệ mở ra linh thú vĩnh viễn 10%' AND `icon_id`='14011' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2090' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Trứng Linh Thú' AND `description`='Mở ra để nhận linh thú, có 10% tỉ lệ mở ra linh thú vĩnh viễn 10%' AND `icon_id`='32718' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='27',`gender`='3',`NAME`='Trứng Linh Thú',`description`='Mở ra để nhận linh thú, có 10% tỉ lệ mở ra linh thú vĩnh viễn 10%',`icon_id`='32718',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2090' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Trứng Linh Thú' AND `description`='Mở ra để nhận linh thú, có 10% tỉ lệ mở ra linh thú vĩnh viễn 10%' AND `icon_id`='14011' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='3079' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Bánh Quy Halloween' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15022' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='3079' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Bánh Quy Halloween' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32719' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='27',`gender`='3',`NAME`='Bánh Quy Halloween',`description`='Vật phẩm sự kiện',`icon_id`='32719',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='3079' AND `TYPE`='27' AND `gender`='3' AND `NAME`='Bánh Quy Halloween' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15022' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1308' AND `TYPE`='39' AND `gender`='3' AND `NAME`='Danh hiệu đại gia check var' AND `description`='Danh hiệu' AND `icon_id`='11608' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1308' AND `TYPE`='39' AND `gender`='3' AND `NAME`='Danh hiệu đại gia check var' AND `description`='Danh hiệu' AND `icon_id`='32720' AND `part`='221' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='39',`gender`='3',`NAME`='Danh hiệu đại gia check var',`description`='Danh hiệu',`icon_id`='32720',`part`='221',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1308' AND `TYPE`='39' AND `gender`='3' AND `NAME`='Danh hiệu đại gia check var' AND `description`='Danh hiệu' AND `icon_id`='11608' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

UPDATE `admin_editor_state` SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END, item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
