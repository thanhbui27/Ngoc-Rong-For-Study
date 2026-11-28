-- -1 denotes an empty sprite layer, never an image-array index.
-- 2955 is the existing transparent sprite used by the surrounding part rows.
UPDATE `part` SET `DATA`=JSON_SET(`DATA`,
    '$[3]',JSON_ARRAY(2955,0,0),'$[4]',JSON_ARRAY(2955,0,0),
    '$[5]',JSON_ARRAY(2955,0,0),'$[6]',JSON_ARRAY(2955,0,0))
WHERE `id`=2098 AND `TYPE`=1
  AND JSON_EXTRACT(`DATA`,'$[3][0]')=-1 AND JSON_EXTRACT(`DATA`,'$[6][0]')=-1;
UPDATE `part` SET `DATA`=JSON_SET(`DATA`,'$[1]',JSON_ARRAY(2955,0,0))
WHERE `id`=2118 AND `TYPE`=2 AND JSON_EXTRACT(`DATA`,'$[1][0]')=-1;
UPDATE `admin_editor_state` SET `data_version`=35,`item_version`=33
WHERE `id`=1 AND `data_version`=34 AND `item_version`=32;
