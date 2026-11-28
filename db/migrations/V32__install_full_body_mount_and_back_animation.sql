-- Full-body hand-drawn action atlases replace the V31 icon-motion atlases.
-- 17 recovered source sequences and all existing item/part IDs stay unchanged.
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_11_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_11_1' AND `n_frame`=8;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_12_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_12_1' AND `n_frame`=8;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_13_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_13_1' AND `n_frame`=8;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_14_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_14_1' AND `n_frame`=8;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_15_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_15_1' AND `n_frame`=8;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_16_0' AND `n_frame`=1;
UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='mount_16_1' AND `n_frame`=8;
UPDATE `admin_editor_state` SET `data_version`=33,`item_version`=31 WHERE `id`=1 AND `data_version`=32 AND `item_version`=30;
