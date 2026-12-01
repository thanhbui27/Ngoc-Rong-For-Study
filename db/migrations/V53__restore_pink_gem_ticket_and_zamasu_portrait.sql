-- The paired legacy SQL/PNG source names icon 11177 as the pink-gem ticket.
-- Give that image a private alias; current icon 11177 belongs to a different pack.
-- Legacy icon 14015 is the verified Fusion Zamasu portrait already restored by V50.
INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM item_template
    WHERE id=2023 AND TYPE=27 AND NAME='Vé Tặng Hồng Ngọc' AND icon_id IN(14518,32370));

INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM item_template
    WHERE id=3090 AND TYPE=27 AND NAME='Hộp Zamasu Tối Thượng' AND icon_id IN(14015,32212));

UPDATE item_template SET icon_id=32370
WHERE id=2023 AND TYPE=27 AND NAME='Vé Tặng Hồng Ngọc' AND icon_id=14518;

UPDATE item_template SET icon_id=32212
WHERE id=3090 AND TYPE=27 AND NAME='Hộp Zamasu Tối Thượng' AND icon_id=14015;

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
