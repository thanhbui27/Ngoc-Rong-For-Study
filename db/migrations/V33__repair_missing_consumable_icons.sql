-- Reuse existing artwork for the exact same item/category; no new character art.
-- 20178 is absent at every zoom; all its named users are gift boxes.
UPDATE `item_template` SET `icon_id`=11201 WHERE `TYPE`=27 AND `icon_id`=20178;
UPDATE `item_template` SET `icon_id`=11201 WHERE `id`=2065 AND `TYPE`=27 AND `icon_id`=-1;
-- 748 is the existing Thit heo item, whose icon 7068 is available at every zoom.
UPDATE `item_template` SET `icon_id`=7068 WHERE `id`=2029 AND `TYPE`=27 AND `icon_id`=15036;
UPDATE `admin_editor_state` SET `data_version`=34,`item_version`=32
WHERE `id`=1 AND `data_version`=33 AND `item_version`=31;
