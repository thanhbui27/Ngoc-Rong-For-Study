-- Recover x4 placeholders from the same image IDs with intact lower zooms.
-- Source artwork, existing item IDs, names and part mappings are preserved.
UPDATE `admin_editor_state` SET `data_version`=37,`item_version`=35
WHERE `id`=1 AND `data_version`=36 AND `item_version`=34;
