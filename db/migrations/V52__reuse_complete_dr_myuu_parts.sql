-- The named Dr. Myuu NPC uses the complete existing parts 258/259/260.
-- Verified against TeaMobi/Server1/NpcTemplates.json (NPC 83) and rendered poses.
-- Keep costume 1415 and its matching portrait 12098; restore its empty mapping.
INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (
    SELECT 1 FROM item_template WHERE id=1415 AND TYPE=5
    AND NAME='Cải trang Dr Myuu' AND icon_id=12098 AND part=-1);

INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE 3<>(SELECT COUNT(*) FROM part
    WHERE (id=258 AND TYPE=0 AND DATA LIKE '[[2653,%')
       OR (id=259 AND TYPE=1 AND DATA LIKE '[[2668,%')
       OR (id=260 AND TYPE=2 AND DATA LIKE '[[2670,%'));

INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (SELECT 1 FROM cai_trang WHERE id_temp=1415
    AND bag=-1 AND ((head=-1 AND body=-1 AND leg=-1)
        OR (head=258 AND body=259 AND leg=260)));

UPDATE cai_trang SET head=258,body=259,leg=260
WHERE id_temp=1415 AND head=-1 AND body=-1 AND leg=-1 AND bag=-1;

INSERT INTO head_avatar (head_id,avatar_id)
SELECT 258,12098 WHERE NOT EXISTS (
    SELECT 1 FROM head_avatar WHERE head_id=258 AND avatar_id=12098);

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
