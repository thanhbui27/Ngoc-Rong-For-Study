-- Match each VIP bag's description to its character-specific costume reward.
UPDATE item_template
SET description='Mở nhận Goku SSJ4, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE id=3001 AND TYPE=27 AND icon_id=14519;

UPDATE item_template
SET description='Mở nhận Cadic SSJ4, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE id=3003 AND TYPE=27 AND icon_id=14521;

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
