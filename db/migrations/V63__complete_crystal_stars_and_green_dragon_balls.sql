-- Reuse existing black/white identities and observed icon assets.
UPDATE item_template SET NAME='Sao pha lê đen cấp 2', icon_id=12239,
    description='Chí mạng +2%. Nhận từ điều ước Ngọc Rồng. Dùng đánh bóng hoặc tạo Hematite'
WHERE id=(SELECT item_id FROM item_template_legacy_id WHERE legacy_id=964) AND TYPE=30;
UPDATE item_template SET NAME='Sao pha lê trắng cấp 2', icon_id=12238,
    description='Né chí mạng +2%. Nhận từ điều ước Ngọc Rồng. Dùng đánh bóng hoặc tạo Hematite'
WHERE id=(SELECT item_id FROM item_template_legacy_id WHERE legacy_id=965) AND TYPE=30;
UPDATE item_template SET description='Khảm vào ô sao 8 hoặc 9 đã cường hóa tại Bà Hạt Mít'
WHERE id BETWEEN 3105 AND 3113 AND TYPE=30;

-- New identities are appended; occupied IDs abort rather than overwrite data.
INSERT INTO item_template (id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require) VALUES
(3120,30,3,'Ngọc Rồng Xanh 1 sao','Sát thương cuối 1%-3%. Khảm ô 10 đã cường hóa',16580,-1,0,1),
(3121,30,3,'Ngọc Rồng Xanh 2 sao','Sức đánh 3%-10%. Khảm ô 10 đã cường hóa',16581,-1,0,1),
(3122,30,3,'Ngọc Rồng Xanh 3 sao','HP 5%-20%. Khảm ô 10 đã cường hóa',16582,-1,0,1),
(3123,30,3,'Ngọc Rồng Xanh 4 sao','KI 5%-20%. Khảm ô 10 đã cường hóa',16583,-1,0,1),
(3124,30,3,'Ngọc Rồng Xanh 5 sao','Chí mạng 1%-5%. Khảm ô 10 đã cường hóa',16584,-1,0,1),
(3125,30,3,'Ngọc Rồng Xanh 6 sao','Giảm sát thương 3%-10%. Khảm ô 10 đã cường hóa',16585,-1,0,1),
(3126,30,3,'Ngọc Rồng Xanh 7 sao','Biến tấn công thành HP và KI 5%-10%. Khảm ô 10 đã cường hóa',16586,-1,0,1),
(3127,30,3,'Sao pha lê Ánh Kim','Tăng 10%-25% vàng rơi. Khảm ô 10 đã cường hóa',17489,-1,0,1),
(3128,27,3,'Rương Sao pha lê','Mở nhận SPL cấp 2, SPL lấp lánh, Hematite, Dùi đục hoặc Đá mài',12846,-1,0,0);

INSERT INTO item_option_template (id,NAME,TYPE) VALUES
(272,'Né chí mạng+#%',0),
(273,'Sát thương cuối+#%',0),
(274,'Loại viên ô 10: #',0),
(275,'Chỉ số viên ô 10: #%',0),
(276,'Chí mạng từ sao pha lê+#%',0);

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
