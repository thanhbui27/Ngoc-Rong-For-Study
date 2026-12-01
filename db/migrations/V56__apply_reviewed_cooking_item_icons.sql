-- User-approved image_gen artwork. These are new designs, not recovered originals.
-- Keep item IDs, gameplay fields and images shared by other items unchanged.
INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template`
    WHERE id=2031 AND TYPE=27 AND NAME='Gia vị tổng hợp' AND icon_id IN(15038,32386));

INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template`
    WHERE id=2032 AND TYPE=27 AND NAME='Phụ gia tạo màu' AND icon_id IN(15039,32387));

UPDATE `item_template` SET icon_id=32386
WHERE id=2031 AND TYPE=27 AND NAME='Gia vị tổng hợp' AND icon_id=15038;

UPDATE `item_template` SET icon_id=32387
WHERE id=2032 AND TYPE=27 AND NAME='Phụ gia tạo màu' AND icon_id=15039;

UPDATE `admin_editor_state`
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
