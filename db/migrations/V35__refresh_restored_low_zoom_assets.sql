-- Restore fourteen empty/missing x1-x3 PNGs from their existing x4 counterparts.
-- No item identities, names, part mappings or frame counts are changed.
UPDATE `admin_editor_state` SET `data_version`=36,`item_version`=34
WHERE `id`=1 AND `data_version`=35 AND `item_version`=33;
