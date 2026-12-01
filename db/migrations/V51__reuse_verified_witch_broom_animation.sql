-- Item 1263 has the same identity as the working broom 1109, but still points
-- at a missing custom image family. Reuse the existing verified eight frames.
INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (
    SELECT 1 FROM flag_bag WHERE id=115 AND icon_id=10601
    AND icon_data='32615,32616,32617,32618,32619,32620,32621,32622');

INSERT INTO admin_editor_state (id,data_version,item_version)
SELECT 1,0,0 WHERE NOT EXISTS (
    SELECT 1 FROM item_template WHERE id=1263 AND TYPE=11
    AND NAME='Chổi Phù Thủy' AND ((icon_id=20039 AND part=-1)
        OR (icon_id=10601 AND part=115)));

UPDATE item_template SET icon_id=10601,part=115
WHERE id=1263 AND TYPE=11 AND NAME='Chổi Phù Thủy' AND icon_id=20039 AND part=-1;

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
