-- Reuse the learned skills' existing icons for every level of these books.
-- Match identity by name/type because V40 remapped the legacy item IDs.
UPDATE item_template SET icon_id=717
WHERE TYPE=7 AND NAME LIKE 'Thái Dương Hạ San lv%';

UPDATE item_template SET icon_id=720
WHERE TYPE=7 AND NAME LIKE 'Tái tạo năng lượng lv%';

UPDATE item_template SET icon_id=711
WHERE TYPE=7 AND NAME LIKE 'Quả cầu Kênh Khi lv%';

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
