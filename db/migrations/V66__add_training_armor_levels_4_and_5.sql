-- Captured server-14 templates use 1716/2006, already occupied in this fork.
-- Append new identities and reuse the existing icons at every zoom level.
INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
SELECT 3129, 32, 3, 'Giáp tập luyện cấp 4',
       'Khi mặc vào sẽ đánh yếu hơn bình thường 40%, khi cởi ra sẽ tăng sức đánh 40%',
       14260, -1, 0, 15000000
WHERE NOT EXISTS (SELECT 1 FROM item_template WHERE id=3129 AND TYPE=32 AND gender=3
    AND NAME='Giáp tập luyện cấp 4' AND icon_id=14260);

INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
SELECT 3130, 32, 3, 'Giáp tập luyện cấp 5',
       'Khi mặc vào sẽ đánh yếu hơn bình thường 40%, khi cởi ra sẽ tăng sức đánh 50%',
       16897, -1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM item_template WHERE id=3130 AND TYPE=32 AND gender=3
    AND NAME='Giáp tập luyện cấp 5' AND icon_id=16897);

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
