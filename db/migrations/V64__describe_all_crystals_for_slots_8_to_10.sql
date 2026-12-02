-- Catalog descriptions follow the owner's shared material rules for slots 8-10.
-- Preserve applied migrations and existing identities, icons and rolled stats.
UPDATE item_template SET description=CONCAT(description, '. Khảm ô 8, 9 hoặc 10 đã cường hóa')
WHERE id IN (SELECT item_id FROM item_template_legacy_id WHERE legacy_id IN (964,965)) AND TYPE=30;

UPDATE item_template SET description='Khảm ô 8, 9 hoặc 10 đã cường hóa, hoặc đánh bóng tại Bà Hạt Mít'
WHERE id BETWEEN 3098 AND 3104 AND TYPE=30;

UPDATE item_template SET description='Khảm ô 8, 9 hoặc 10 đã cường hóa tại Bà Hạt Mít'
WHERE id BETWEEN 3105 AND 3113 AND TYPE=30;

UPDATE item_template SET description=REPLACE(description,'Khảm ô 10 đã cường hóa','Khảm ô 8, 9 hoặc 10 đã cường hóa')
WHERE id BETWEEN 3120 AND 3127 AND TYPE=30;

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
