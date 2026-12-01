-- Paired source metadata names 15064 "Tử Thần 2" and its atlas 15063.
-- Private image IDs avoid collisions with the currently installed image pack.
INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `item_template`
    WHERE id=2054 AND TYPE=72 AND NAME='Tử Thần 2' AND icon_id IN(18293,32372));

INSERT INTO `admin_editor_state` (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM `pet_follow`
    WHERE id_temp=2054 AND icon IN(18292,32371) AND width=75 AND height=75 AND frame=8);

UPDATE `item_template` SET icon_id=32372
WHERE id=2054 AND TYPE=72 AND NAME='Tử Thần 2' AND icon_id=18293;

UPDATE `pet_follow` SET icon=32371
WHERE id_temp=2054 AND icon=18292 AND width=75 AND height=75 AND frame=8;

UPDATE `admin_editor_state`
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
