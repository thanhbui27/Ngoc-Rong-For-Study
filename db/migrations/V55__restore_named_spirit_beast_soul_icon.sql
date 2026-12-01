-- Paired source metadata names legacy icon 15075 "Hồn linh thú".
-- The current 14047 image belongs to another asset namespace.
INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template`
    WHERE id=2096 AND TYPE=27 AND NAME='Hồn Linh Thú' AND icon_id IN(14047,32385));

UPDATE `item_template` SET icon_id=32385
WHERE id=2096 AND TYPE=27 AND NAME='Hồn Linh Thú' AND icon_id=14047;

UPDATE `admin_editor_state`
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
