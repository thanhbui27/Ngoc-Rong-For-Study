-- Apply reviewed designs after user requested continuing integration and native tests.
-- Costume art is separated into native head/body/leg parts; frame order follows source.

-- Keep all item IDs, names, gender, descriptions, requirements and stats.

-- Exclude Nro Not Buff #1273 and Cai trang Test #1849.

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2700' AND NOT (`id`='2700' AND `TYPE`='0' AND `DATA`='[[32388,-2,-3],[32389,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2700','0','[[32388,-2,-3],[32389,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2700');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2701' AND NOT (`id`='2701' AND `TYPE`='1' AND `DATA`='[[32390,0,0],[32391,0,0],[32392,0,0],[32393,0,-1],[32394,0,0],[32395,0,0],[32396,0,0],[32397,0,-1],[32398,0,0],[32399,0,0],[32400,0,0],[32401,1,0],[32402,0,0],[32403,0,0],[32404,1,0],[32405,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2701','1','[[32390,0,0],[32391,0,0],[32392,0,0],[32393,0,-1],[32394,0,0],[32395,0,0],[32396,0,0],[32397,0,-1],[32398,0,0],[32399,0,0],[32400,0,0],[32401,1,0],[32402,0,0],[32403,0,0],[32404,1,0],[32405,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2701');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2702' AND NOT (`id`='2702' AND `TYPE`='2' AND `DATA`='[[32406,0,0],[32407,0,0],[32408,1,1],[32409,0,1],[32410,0,1],[32411,0,0],[32412,0,0],[32413,0,1],[32414,0,0],[32415,0,0],[32416,0,0],[32417,0,0],[32418,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2702','2','[[32406,0,0],[32407,0,0],[32408,1,1],[32409,0,1],[32410,0,1],[32411,0,0],[32412,0,0],[32413,0,1],[32414,0,0],[32415,0,0],[32416,0,0],[32417,0,0],[32418,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2702');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2703' AND NOT (`id`='2703' AND `TYPE`='0' AND `DATA`='[[32420,-2,-3],[32421,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2703','0','[[32420,-2,-3],[32421,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2703');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2704' AND NOT (`id`='2704' AND `TYPE`='1' AND `DATA`='[[32422,0,0],[32423,0,0],[32424,0,0],[32425,0,-1],[32426,0,0],[32427,0,0],[32428,0,0],[32429,0,-1],[32430,0,0],[32431,0,0],[32432,0,0],[32433,1,0],[32434,0,0],[32435,0,0],[32436,1,0],[32437,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2704','1','[[32422,0,0],[32423,0,0],[32424,0,0],[32425,0,-1],[32426,0,0],[32427,0,0],[32428,0,0],[32429,0,-1],[32430,0,0],[32431,0,0],[32432,0,0],[32433,1,0],[32434,0,0],[32435,0,0],[32436,1,0],[32437,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2704');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2705' AND NOT (`id`='2705' AND `TYPE`='2' AND `DATA`='[[32438,0,0],[32439,0,0],[32440,1,1],[32441,0,1],[32442,0,1],[32443,0,0],[32444,0,0],[32445,0,1],[32446,0,0],[32447,0,0],[32448,0,0],[32449,0,0],[32450,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2705','2','[[32438,0,0],[32439,0,0],[32440,1,1],[32441,0,1],[32442,0,1],[32443,0,0],[32444,0,0],[32445,0,1],[32446,0,0],[32447,0,0],[32448,0,0],[32449,0,0],[32450,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2705');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2706' AND NOT (`id`='2706' AND `TYPE`='0' AND `DATA`='[[32452,-2,-3],[32453,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2706','0','[[32452,-2,-3],[32453,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2706');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2707' AND NOT (`id`='2707' AND `TYPE`='1' AND `DATA`='[[32454,0,0],[32455,0,0],[32456,0,0],[32457,0,-1],[32458,0,0],[32459,0,0],[32460,0,0],[32461,0,-1],[32462,0,0],[32463,0,0],[32464,0,0],[32465,1,0],[32466,0,0],[32467,0,0],[32468,1,0],[32469,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2707','1','[[32454,0,0],[32455,0,0],[32456,0,0],[32457,0,-1],[32458,0,0],[32459,0,0],[32460,0,0],[32461,0,-1],[32462,0,0],[32463,0,0],[32464,0,0],[32465,1,0],[32466,0,0],[32467,0,0],[32468,1,0],[32469,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2707');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2708' AND NOT (`id`='2708' AND `TYPE`='2' AND `DATA`='[[32470,0,0],[32471,0,0],[32472,1,1],[32473,0,1],[32474,0,1],[32475,0,0],[32476,0,0],[32477,0,1],[32478,0,0],[32479,0,0],[32480,0,0],[32481,0,0],[32482,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2708','2','[[32470,0,0],[32471,0,0],[32472,1,1],[32473,0,1],[32474,0,1],[32475,0,0],[32476,0,0],[32477,0,1],[32478,0,0],[32479,0,0],[32480,0,0],[32481,0,0],[32482,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2708');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2709' AND NOT (`id`='2709' AND `TYPE`='0' AND `DATA`='[[32484,-2,-3],[32485,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2709','0','[[32484,-2,-3],[32485,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2709');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2710' AND NOT (`id`='2710' AND `TYPE`='1' AND `DATA`='[[32486,0,0],[32487,0,0],[32488,0,0],[32489,0,-1],[32490,0,0],[32491,0,0],[32492,0,0],[32493,0,-1],[32494,0,0],[32495,0,0],[32496,0,0],[32497,1,0],[32498,0,0],[32499,0,0],[32500,1,0],[32501,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2710','1','[[32486,0,0],[32487,0,0],[32488,0,0],[32489,0,-1],[32490,0,0],[32491,0,0],[32492,0,0],[32493,0,-1],[32494,0,0],[32495,0,0],[32496,0,0],[32497,1,0],[32498,0,0],[32499,0,0],[32500,1,0],[32501,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2710');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2711' AND NOT (`id`='2711' AND `TYPE`='2' AND `DATA`='[[32502,0,0],[32503,0,0],[32504,1,1],[32505,0,1],[32506,0,1],[32507,0,0],[32508,0,0],[32509,0,1],[32510,0,0],[32511,0,0],[32512,0,0],[32513,0,0],[32514,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2711','2','[[32502,0,0],[32503,0,0],[32504,1,1],[32505,0,1],[32506,0,1],[32507,0,0],[32508,0,0],[32509,0,1],[32510,0,0],[32511,0,0],[32512,0,0],[32513,0,0],[32514,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2711');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2712' AND NOT (`id`='2712' AND `TYPE`='0' AND `DATA`='[[32516,-4,-5],[32517,-4,-5],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2712','0','[[32516,-4,-5],[32517,-4,-5],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2712');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2713' AND NOT (`id`='2713' AND `TYPE`='1' AND `DATA`='[[32518,0,0],[32519,0,0],[32520,0,0],[32521,0,-1],[32522,0,0],[32523,0,0],[32524,0,0],[32525,0,-1],[32526,0,0],[32527,0,0],[32528,0,0],[32529,1,0],[32530,0,0],[32531,0,0],[32532,1,0],[32533,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2713','1','[[32518,0,0],[32519,0,0],[32520,0,0],[32521,0,-1],[32522,0,0],[32523,0,0],[32524,0,0],[32525,0,-1],[32526,0,0],[32527,0,0],[32528,0,0],[32529,1,0],[32530,0,0],[32531,0,0],[32532,1,0],[32533,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2713');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2714' AND NOT (`id`='2714' AND `TYPE`='2' AND `DATA`='[[32534,0,0],[32535,0,0],[32536,1,1],[32537,0,1],[32538,0,1],[32539,0,0],[32540,0,0],[32541,0,1],[32542,0,0],[32543,0,0],[32544,0,0],[32545,0,0],[32547,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2714','2','[[32534,0,0],[32535,0,0],[32536,1,1],[32537,0,1],[32538,0,1],[32539,0,0],[32540,0,0],[32541,0,1],[32542,0,0],[32543,0,0],[32544,0,0],[32545,0,0],[32547,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2714');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2715' AND NOT (`id`='2715' AND `TYPE`='0' AND `DATA`='[[32549,-2,-3],[32550,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2715','0','[[32549,-2,-3],[32550,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2715');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2716' AND NOT (`id`='2716' AND `TYPE`='1' AND `DATA`='[[32551,0,0],[32552,0,0],[32553,0,0],[32554,0,-1],[32555,0,0],[32556,0,0],[32557,0,0],[32558,0,-1],[32559,0,0],[32560,0,0],[32561,0,0],[32562,1,0],[32563,0,0],[32564,0,0],[32565,1,0],[32566,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2716','1','[[32551,0,0],[32552,0,0],[32553,0,0],[32554,0,-1],[32555,0,0],[32556,0,0],[32557,0,0],[32558,0,-1],[32559,0,0],[32560,0,0],[32561,0,0],[32562,1,0],[32563,0,0],[32564,0,0],[32565,1,0],[32566,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2716');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2717' AND NOT (`id`='2717' AND `TYPE`='2' AND `DATA`='[[32567,0,0],[32568,0,0],[32569,1,1],[32570,0,1],[32571,0,1],[32572,0,0],[32573,0,0],[32574,0,1],[32575,0,0],[32721,0,0],[32722,0,0],[32723,0,0],[32724,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2717','2','[[32567,0,0],[32568,0,0],[32569,1,1],[32570,0,1],[32571,0,1],[32572,0,0],[32573,0,0],[32574,0,1],[32575,0,0],[32721,0,0],[32722,0,0],[32723,0,0],[32724,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2717');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2718' AND NOT (`id`='2718' AND `TYPE`='0' AND `DATA`='[[32726,-4,-5],[32727,-4,-5],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2718','0','[[32726,-4,-5],[32727,-4,-5],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2718');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2719' AND NOT (`id`='2719' AND `TYPE`='1' AND `DATA`='[[32728,0,0],[32729,0,0],[32730,0,0],[32731,0,-1],[32732,0,0],[32733,0,0],[32734,0,0],[32735,0,-1],[32736,0,0],[32737,0,0],[32738,0,0],[32739,1,0],[32740,0,0],[32741,0,0],[32742,1,0],[32743,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2719','1','[[32728,0,0],[32729,0,0],[32730,0,0],[32731,0,-1],[32732,0,0],[32733,0,0],[32734,0,0],[32735,0,-1],[32736,0,0],[32737,0,0],[32738,0,0],[32739,1,0],[32740,0,0],[32741,0,0],[32742,1,0],[32743,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2719');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2720' AND NOT (`id`='2720' AND `TYPE`='2' AND `DATA`='[[32744,0,0],[32745,0,0],[32746,1,1],[32747,0,1],[32748,0,1],[32749,0,0],[32750,0,0],[32751,0,1],[32752,0,0],[32753,0,0],[32754,0,0],[32755,0,0],[32756,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2720','2','[[32744,0,0],[32745,0,0],[32746,1,1],[32747,0,1],[32748,0,1],[32749,0,0],[32750,0,0],[32751,0,1],[32752,0,0],[32753,0,0],[32754,0,0],[32755,0,0],[32756,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2720');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2721' AND NOT (`id`='2721' AND `TYPE`='0' AND `DATA`='[[32758,-4,-5],[32759,-4,-5],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2721','0','[[32758,-4,-5],[32759,-4,-5],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2721');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2722' AND NOT (`id`='2722' AND `TYPE`='1' AND `DATA`='[[32760,0,0],[32761,0,0],[32762,0,0],[32763,0,-1],[32764,0,0],[32765,0,0],[32766,0,0],[20004,0,-1],[20025,0,0],[20040,0,0],[20041,0,0],[20042,1,0],[20043,0,0],[20044,0,0],[20045,1,0],[20046,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2722','1','[[32760,0,0],[32761,0,0],[32762,0,0],[32763,0,-1],[32764,0,0],[32765,0,0],[32766,0,0],[20004,0,-1],[20025,0,0],[20040,0,0],[20041,0,0],[20042,1,0],[20043,0,0],[20044,0,0],[20045,1,0],[20046,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2722');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2723' AND NOT (`id`='2723' AND `TYPE`='2' AND `DATA`='[[20047,0,0],[20048,0,0],[20049,1,1],[20050,0,1],[20051,0,1],[20052,0,0],[20053,0,0],[20054,0,1],[20055,0,0],[20059,0,0],[20085,0,0],[20092,0,0],[20093,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2723','2','[[20047,0,0],[20048,0,0],[20049,1,1],[20050,0,1],[20051,0,1],[20052,0,0],[20053,0,0],[20054,0,1],[20055,0,0],[20059,0,0],[20085,0,0],[20092,0,0],[20093,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2723');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2724' AND NOT (`id`='2724' AND `TYPE`='0' AND `DATA`='[[20126,-2,-3],[20127,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2724','0','[[20126,-2,-3],[20127,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2724');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2725' AND NOT (`id`='2725' AND `TYPE`='1' AND `DATA`='[[20153,0,0],[20160,0,0],[20161,0,0],[20162,0,-1],[20163,0,0],[20164,0,0],[20165,0,0],[20166,0,-1],[20167,0,0],[20168,0,0],[20169,0,0],[20170,1,0],[20171,0,0],[20172,0,0],[20173,1,0],[20174,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2725','1','[[20153,0,0],[20160,0,0],[20161,0,0],[20162,0,-1],[20163,0,0],[20164,0,0],[20165,0,0],[20166,0,-1],[20167,0,0],[20168,0,0],[20169,0,0],[20170,1,0],[20171,0,0],[20172,0,0],[20173,1,0],[20174,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2725');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2726' AND NOT (`id`='2726' AND `TYPE`='2' AND `DATA`='[[20175,0,0],[20176,0,0],[20177,1,1],[20178,0,1],[20179,0,1],[20208,0,0],[20209,0,0],[20210,0,1],[20211,0,0],[20212,0,0],[20213,0,0],[20214,0,0],[20216,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2726','2','[[20175,0,0],[20176,0,0],[20177,1,1],[20178,0,1],[20179,0,1],[20208,0,0],[20209,0,0],[20210,0,1],[20211,0,0],[20212,0,0],[20213,0,0],[20214,0,0],[20216,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2726');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2727' AND NOT (`id`='2727' AND `TYPE`='0' AND `DATA`='[[20218,-2,-3],[20219,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2727','0','[[20218,-2,-3],[20219,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2727');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2728' AND NOT (`id`='2728' AND `TYPE`='1' AND `DATA`='[[20220,0,0],[20221,0,0],[20222,0,0],[20223,0,-1],[20224,0,0],[20225,0,0],[20226,0,0],[20227,0,-1],[20228,0,0],[20229,0,0],[20230,0,0],[20231,1,0],[20232,0,0],[20233,0,0],[20234,1,0],[20235,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2728','1','[[20220,0,0],[20221,0,0],[20222,0,0],[20223,0,-1],[20224,0,0],[20225,0,0],[20226,0,0],[20227,0,-1],[20228,0,0],[20229,0,0],[20230,0,0],[20231,1,0],[20232,0,0],[20233,0,0],[20234,1,0],[20235,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2728');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2729' AND NOT (`id`='2729' AND `TYPE`='2' AND `DATA`='[[20236,0,0],[20237,0,0],[20238,1,1],[20239,0,1],[20240,0,1],[20241,0,0],[20242,0,0],[20243,0,1],[20244,0,0],[20245,0,0],[20246,0,0],[20247,0,0],[20248,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2729','2','[[20236,0,0],[20237,0,0],[20238,1,1],[20239,0,1],[20240,0,1],[20241,0,0],[20242,0,0],[20243,0,1],[20244,0,0],[20245,0,0],[20246,0,0],[20247,0,0],[20248,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2729');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2730' AND NOT (`id`='2730' AND `TYPE`='0' AND `DATA`='[[20250,-2,-3],[20251,-2,-3],[20,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2730','0','[[20250,-2,-3],[20251,-2,-3],[20,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2730');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2731' AND NOT (`id`='2731' AND `TYPE`='1' AND `DATA`='[[20252,0,0],[20253,0,0],[20254,0,0],[20255,0,-1],[20256,0,0],[20257,0,0],[20258,0,0],[20259,0,-1],[20260,0,0],[20261,0,0],[20262,0,0],[20263,1,0],[20264,0,0],[20265,0,0],[20266,1,0],[20267,0,0],[16,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2731','1','[[20252,0,0],[20253,0,0],[20254,0,0],[20255,0,-1],[20256,0,0],[20257,0,0],[20258,0,0],[20259,0,-1],[20260,0,0],[20261,0,0],[20262,0,0],[20263,1,0],[20264,0,0],[20265,0,0],[20266,1,0],[20267,0,0],[16,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2731');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `part` WHERE `id`='2732' AND NOT (`id`='2732' AND `TYPE`='2' AND `DATA`='[[20268,0,0],[20269,0,0],[20270,1,1],[20271,0,1],[20272,0,1],[20273,0,0],[20274,0,0],[20275,0,1],[20276,0,0],[20277,0,0],[20278,0,0],[20279,0,0],[20280,0,0],[34,0,0]]'));

INSERT INTO `part` (`id`,`TYPE`,`DATA`) SELECT '2732','2','[[20268,0,0],[20269,0,0],[20270,1,1],[20271,0,1],[20272,0,1],[20273,0,0],[20274,0,0],[20275,0,1],[20276,0,0],[20277,0,0],[20278,0,0],[20279,0,0],[20280,0,0],[34,0,0]]' WHERE NOT EXISTS (SELECT 1 FROM `part` WHERE `id`='2732');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='628' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='628' AND `head`='2700' AND `body`='2701' AND `leg`='2702' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2700',`body`='2701',`leg`='2702',`bag`='-1' WHERE `id_temp`='628' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2700' AND NOT (`head_id`='2700' AND `avatar_id`='32419'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2700','32419' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2700');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='5721' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='32419' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Hải Tặc',`description`='Cải trang Hải Tặc Tí Hon',`icon_id`='32419',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='628' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Hải Tặc' AND `description`='Cải trang Hải Tặc Tí Hon' AND `icon_id`='5721' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='1303' AND NOT (`id_temp`='1303' AND `head`='2703' AND `body`='2704' AND `leg`='2705' AND `bag`='-1'));

INSERT INTO `cai_trang` (`id_temp`,`head`,`body`,`leg`,`bag`) SELECT '1303','2703','2704','2705','-1' WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='1303');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2703' AND NOT (`head_id`='2703' AND `avatar_id`='32451'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2703','32451' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2703');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='11183' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='32451' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Bình',`description`='Test',`icon_id`='32451',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1303' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Bình' AND `description`='Test' AND `icon_id`='11183' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1790' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='1790' AND `head`='2706' AND `body`='2707' AND `leg`='2708' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2706',`body`='2707',`leg`='2708',`bag`='-1' WHERE `id_temp`='1790' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2706' AND NOT (`head_id`='2706' AND `avatar_id`='32483'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2706','32483' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2706');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='14794' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32483' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='CT Đặng Văn Chiến',`description`='Vật phẩm sự kiện',`icon_id`='32483',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1790' AND `TYPE`='5' AND `gender`='3' AND `NAME`='CT Đặng Văn Chiến' AND `description`='Vật phẩm sự kiện' AND `icon_id`='14794' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1839' AND `head`='2397' AND `body`='2398' AND `leg`='2399' AND `bag`='-1') OR (`id_temp`='1839' AND `head`='2709' AND `body`='2710' AND `leg`='2711' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2709',`body`='2710',`leg`='2711',`bag`='-1' WHERE `id_temp`='1839' AND `head`='2397' AND `body`='2398' AND `leg`='2399' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2709' AND NOT (`head_id`='2709' AND `avatar_id`='32515'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2709','32515' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2709');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15327' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32515' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Fide chai',`description`='Vật phẩm sự kiện',`icon_id`='32515',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1839' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Fide chai' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15327' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1905' AND `head`='2428' AND `body`='2429' AND `leg`='2430' AND `bag`='-1') OR (`id_temp`='1905' AND `head`='2712' AND `body`='2713' AND `leg`='2714' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2712',`body`='2713',`leg`='2714',`bag`='-1' WHERE `id_temp`='1905' AND `head`='2428' AND `body`='2429' AND `leg`='2430' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2712' AND NOT (`head_id`='2712' AND `avatar_id`='32548'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2712','32548' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2712');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15948' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32548' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Sida',`description`='Vật phẩm sự kiện',`icon_id`='32548',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1905' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Sida' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15948' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1908' AND `head`='2431' AND `body`='2432' AND `leg`='2433' AND `bag`='-1') OR (`id_temp`='1908' AND `head`='2715' AND `body`='2716' AND `leg`='2717' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2715',`body`='2716',`leg`='2717',`bag`='-1' WHERE `id_temp`='1908' AND `head`='2431' AND `body`='2432' AND `leg`='2433' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2715' AND NOT (`head_id`='2715' AND `avatar_id`='32725'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2715','32725' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2715');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15977' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32725' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Heles',`description`='Vật phẩm sự kiện',`icon_id`='32725',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1908' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Heles' AND `description`='Vật phẩm sự kiện' AND `icon_id`='15977' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1911' AND `head`='2434' AND `body`='2435' AND `leg`='2436' AND `bag`='-1') OR (`id_temp`='1911' AND `head`='2718' AND `body`='2719' AND `leg`='2720' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2718',`body`='2719',`leg`='2720',`bag`='-1' WHERE `id_temp`='1911' AND `head`='2434' AND `body`='2435' AND `leg`='2436' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2718' AND NOT (`head_id`='2718' AND `avatar_id`='32757'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2718','32757' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2718');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16007' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='32757' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Rumsshi',`description`='Vật phẩm sự kiện',`icon_id`='32757',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1911' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Rumsshi' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16007' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1912' AND `head`='2437' AND `body`='2438' AND `leg`='2439' AND `bag`='-1') OR (`id_temp`='1912' AND `head`='2721' AND `body`='2722' AND `leg`='2723' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2721',`body`='2722',`leg`='2723',`bag`='-1' WHERE `id_temp`='1912' AND `head`='2437' AND `body`='2438' AND `leg`='2439' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2721' AND NOT (`head_id`='2721' AND `avatar_id`='20119'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2721','20119' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2721');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='20119' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Mosco',`description`='Vật phẩm sự kiện',`icon_id`='20119',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1912' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Mosco' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16009' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='1991' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1') OR (`id_temp`='1991' AND `head`='2724' AND `body`='2725' AND `leg`='2726' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2724',`body`='2725',`leg`='2726',`bag`='-1' WHERE `id_temp`='1991' AND `head`='-1' AND `body`='-1' AND `leg`='-1' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2724' AND NOT (`head_id`='2724' AND `avatar_id`='20217'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2724','20217' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2724');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16761' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='20217' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Thủy Thủ Mặt Trăng',`description`='Vật phẩm sự kiện',`icon_id`='20217',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='1991' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Thủy Thủ Mặt Trăng' AND `description`='Vật phẩm sự kiện' AND `icon_id`='16761' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='2047' AND NOT (`id_temp`='2047' AND `head`='2727' AND `body`='2728' AND `leg`='2729' AND `bag`='-1'));

INSERT INTO `cai_trang` (`id_temp`,`head`,`body`,`leg`,`bag`) SELECT '2047','2727','2728','2729','-1' WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE `id_temp`='2047');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2727' AND NOT (`head_id`='2727' AND `avatar_id`='20249'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2727','20249' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2727');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='18178' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='20249' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Kamin',`description`='Cải trang thành Kamin',`icon_id`='20249',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2047' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Kamin' AND `description`='Cải trang thành Kamin' AND `icon_id`='18178' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `cai_trang` WHERE (`id_temp`='2063' AND `head`='2042' AND `body`='2043' AND `leg`='2044' AND `bag`='-1') OR (`id_temp`='2063' AND `head`='2730' AND `body`='2731' AND `leg`='2732' AND `bag`='-1'));

UPDATE `cai_trang` SET `head`='2730',`body`='2731',`leg`='2732',`bag`='-1' WHERE `id_temp`='2063' AND `head`='2042' AND `body`='2043' AND `leg`='2044' AND `bag`='-1';

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2730' AND NOT (`head_id`='2730' AND `avatar_id`='20281'));

INSERT INTO `head_avatar` (`head_id`,`avatar_id`) SELECT '2730','20281' WHERE NOT EXISTS (SELECT 1 FROM `head_avatar` WHERE `head_id`='2730');

INSERT INTO `admin_editor_state` (id,data_version,item_version) SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template` WHERE (`id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='17470' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0') OR (`id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='20281' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0'));

UPDATE `item_template` SET `TYPE`='5',`gender`='3',`NAME`='Cải trang Belmod',`description`='Vật phẩm sự kiện',`icon_id`='20281',`part`='-1',`is_up_to_up`='0',`power_require`='0' WHERE `id`='2063' AND `TYPE`='5' AND `gender`='3' AND `NAME`='Cải trang Belmod' AND `description`='Vật phẩm sự kiện' AND `icon_id`='17470' AND `part`='-1' AND `is_up_to_up`='0' AND `power_require`='0';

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
