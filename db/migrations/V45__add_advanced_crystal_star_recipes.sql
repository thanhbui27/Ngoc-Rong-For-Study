-- Append identities rather than overwriting official IDs occupied by this fork.
-- Names/icons come from the observed server-14 client catalog. Existing icon PNGs
-- already cover all four zooms. Recipes/rates and Santa prices are server rules.
INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
VALUES
    (3095, 27, 3, 'Hematite', 'Nguyên liệu. Gặp bà Hạt Mít để sử dụng', 11759, -1, 0, 0),
    (3096, 27, 3, 'Dùi đục', 'Vật phẩm hổ trợ. Gặp bà Hạt Mít để sử dụng', 12139, -1, 0, 0),
    (3097, 27, 3, 'Đá mài', 'Vật phẩm hổ trợ. Gặp bà Hạt Mít để sử dụng', 12140, -1, 0, 0),
    (3098, 30, 3, 'Sao pha lê đỏ cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12231, -1, 0, 1),
    (3099, 30, 3, 'Sao pha lê lam cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12232, -1, 0, 1),
    (3100, 30, 3, 'Sao pha lê hồng cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12233, -1, 0, 1),
    (3101, 30, 3, 'Sao pha lê tím cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12234, -1, 0, 1),
    (3102, 30, 3, 'Sao pha lê cam cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12235, -1, 0, 1),
    (3103, 30, 3, 'Sao pha lê vàng cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12236, -1, 0, 1),
    (3104, 30, 3, 'Sao pha lê lục cấp 2', 'Dùng đánh bóng thành sao pha lê lấp lánh tại Bà Hạt Mít', 12237, -1, 0, 1),
    (3105, 30, 3, 'Sao pha lê đỏ lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12181, -1, 0, 1),
    (3106, 30, 3, 'Sao pha lê lam lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12182, -1, 0, 1),
    (3107, 30, 3, 'Sao pha lê hồng lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12183, -1, 0, 1),
    (3108, 30, 3, 'Sao pha lê tím lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12184, -1, 0, 1),
    (3109, 30, 3, 'Sao pha lê cam lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12185, -1, 0, 1),
    (3110, 30, 3, 'Sao pha lê vàng lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12186, -1, 0, 1),
    (3111, 30, 3, 'Sao pha lê lục lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12187, -1, 0, 1),
    (3112, 30, 3, 'Sao pha lê đen lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12190, -1, 0, 1),
    (3113, 30, 3, 'Sao pha lê trắng lấp lánh', 'Khảm vào ô sao thứ 8 đã cường hóa tại Bà Hạt Mít', 12189, -1, 0, 1);

-- Official option 228 is already an unrelated tooltip in this source.
INSERT INTO item_option_template (id, NAME, TYPE)
VALUES (270, 'Cường hóa tới ô sao pha lê #', 0);

-- Reuse Santa and the normal shop pipeline to make the three materials obtainable.
INSERT INTO tab_shop (shop_id, NAME)
SELECT shop.id, 'Nguyên liệu<>Sao pha lê' FROM shop
WHERE shop.npc_id=39 AND shop.shop_order=0
AND NOT EXISTS (SELECT 1 FROM tab_shop tab WHERE tab.shop_id=shop.id
    AND REPLACE(tab.NAME,'<>',' ')='Nguyên liệu Sao pha lê');

INSERT INTO item_shop (tab_id,temp_id,gold,gem,is_new,is_sell,item_exchange,quantity_exchange)
SELECT tab.id,item.id,CASE WHEN item.id=3095 THEN 100000000 ELSE 50000000 END,0,1,1,-1,0
FROM shop JOIN tab_shop tab ON tab.shop_id=shop.id
JOIN item_template item ON item.id BETWEEN 3095 AND 3097
WHERE shop.npc_id=39 AND shop.shop_order=0
AND REPLACE(tab.NAME,'<>',' ')='Nguyên liệu Sao pha lê'
AND NOT EXISTS (SELECT 1 FROM item_shop sale WHERE sale.tab_id=tab.id AND sale.temp_id=item.id)
ORDER BY item.id;

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
