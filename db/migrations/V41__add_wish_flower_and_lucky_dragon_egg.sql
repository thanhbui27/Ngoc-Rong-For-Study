-- V40's reviewed allocation ends at 3090. Fail on an occupied ID rather than
-- overwriting existing templates; no historical migration or inventory is changed.
INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
VALUES
    (3091, 27, 3, 'Hoa Ước Nguyện', 'Mở nhận cải trang Pan VIP, Chi Chi Áo Cưới Mới hoặc nguyên liệu hữu ích. Cải trang có hạn 15 ngày hoặc vĩnh viễn.', 16144, -1, 0, 0),
    (3092, 27, 3, 'Trứng Rồng May Mắn', 'Mở nhận ngẫu nhiên một Rồng nhí từ 1 đến 7 sao, hạn sử dụng 7 ngày.', 15127, -1, 0, 0);
