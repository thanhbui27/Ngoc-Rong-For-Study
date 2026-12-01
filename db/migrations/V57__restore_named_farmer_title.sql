-- The paired source identifies effect 223 as "Nông dân chăm chỉ" (a title).
-- Repair the incorrect back-accessory classification; keep ID, icon and stats.
INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template`
    WHERE id=1298 AND NAME='Nông dân chăm chỉ' AND icon_id=11612
    AND ((TYPE=11 AND part=-1) OR (TYPE=39 AND part=223)));

UPDATE `item_template` SET TYPE=39,part=223
WHERE id=1298 AND TYPE=11 AND NAME='Nông dân chăm chỉ' AND icon_id=11612 AND part=-1;

UPDATE `admin_editor_state`
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
