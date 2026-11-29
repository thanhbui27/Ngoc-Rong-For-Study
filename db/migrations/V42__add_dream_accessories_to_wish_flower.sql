-- Full client-capture source IDs 1711/1713 currently belong to preserved legacy
-- placeholders. Allocate new IDs rather than replacing any existing identity.
INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
VALUES
    (3093, 24, 3, 'Cân Đẩu Vân Thơ Mộng', 'Đi cùng Chi Chi Võ Đài: +5% Giảm Sát Thương', 14203, 44, 0, 0),
    (3094, 11, 3, 'Khủng Long Thơ Mộng', 'Đi cùng Cân Đẩu Vân Thơ Mộng: +5% Giảm Sát Thương', 14242, 144, 0, 0);

-- Reuse the original pink dinosaur art as a static back accessory.
INSERT INTO flag_bag (id, NAME, icon_id, icon_data, gold, gem)
VALUES (144, 'Khủng Long Thơ Mộng', 14242, '14242', -1, -1);

-- Original cloud art, one visible body frame and a transparent rear layer.
-- Existing names also abort rather than silently changing another mount's frames.
INSERT INTO img_by_name (NAME, n_frame)
VALUES ('mount_44_0', 1), ('mount_44_1', 1);

-- Option 94 already reduces damage in NPoint; align its old display name with
-- the captured dragon stats instead of describing that reduction as armour.
UPDATE item_option_template SET NAME='Giảm #% sát thương'
WHERE id=94 AND NAME='Giáp #%';

UPDATE item_template
SET description='Mở nhận Pan VIP, Chi Chi Áo Cưới Mới, Khủng Long Thơ Mộng, Cân Đẩu Vân Thơ Mộng, Pet Hải Ly hoặc nguyên liệu. Trang bị có hạn 15 ngày hoặc vĩnh viễn.'
WHERE id=3091 AND TYPE=27 AND icon_id=16144;
