-- Restore local visual identities lost when their old item IDs became source
-- costumes. Use fresh item IDs; the existing costume IDs and player items stay.
-- Existing equivalent templates are reused by skipping their insertion.
-- Flags 77/78/79/83 are slices of source parts 1583/1584/1585, not complete
-- animation frames. Dynamic 220 composes those parts with CharInfo poses 0..7.
INSERT INTO flag_bag (id,NAME,icon_id,icon_data,gold,gem)
SELECT 220,'Urôn Trư Bát Giới',14048,'2955',-1,-1
WHERE NOT EXISTS (SELECT 1 FROM flag_bag WHERE id=220);

UPDATE item_template SET part=220
WHERE TYPE IN(11,17) AND ((part IN(77,83) AND icon_id=14048)
OR (part=78 AND icon_id=14055) OR (part=79 AND icon_id=14062));

INSERT INTO item_template (id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require)
SELECT 3114,11,3,'Con tím','Phụ kiện đeo lưng',9487,59,0,0
WHERE EXISTS (SELECT 1 FROM flag_bag WHERE id=59 AND icon_data='9487, 9488')
AND NOT EXISTS (SELECT 1 FROM item_template WHERE TYPE IN(11,17) AND part=59);

INSERT INTO item_template (id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require)
SELECT 3115,11,3,'Thổ Thần Lasuna','Vật phẩm sự kiện',14048,220,0,0
WHERE EXISTS (SELECT 1 FROM flag_bag WHERE id=83 AND icon_data='14049, 14050, 14051, 14052, 14053, 14054')
AND NOT EXISTS (SELECT 1 FROM item_template WHERE TYPE IN(11,17) AND icon_id=14048 AND part IN(77,83,220));

INSERT INTO item_template (id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require)
SELECT 3116,11,3,'Nguyện thần','Phụ kiện đeo lưng',20489,97,0,0
WHERE EXISTS (SELECT 1 FROM flag_bag WHERE id=97 AND icon_data='20467,20468,20469,20470,20471,20472,20473,20474,20475')
AND NOT EXISTS (SELECT 1 FROM item_template WHERE TYPE IN(11,17) AND part=97);

-- Flag #210 and dynamic effect #210 are different namespaces. Assemble the
-- six original title frames into a free dynamic ID instead of using effect 210.
INSERT INTO item_template (id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require)
SELECT 3117,39,3,'Danh Hiệu Bất Bại','Danh hiệu',30508,219,0,0
WHERE EXISTS (SELECT 1 FROM flag_bag WHERE id=210 AND icon_data='30502,30503,30504,30505,30506,30507')
AND NOT EXISTS (SELECT 1 FROM item_template WHERE TYPE=39 AND (part=219 OR (NAME='Danh Hiệu Bất Bại' AND icon_id=30508)));

-- Refresh cached dart/effect tables and the new templates on the next login.
UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
