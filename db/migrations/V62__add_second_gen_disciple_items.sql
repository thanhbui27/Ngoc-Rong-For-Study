-- Append second-generation disciple items and Kilis option rather than
-- overwriting occupied/placeholder IDs (1852, 1890, option 253) in this fork.
-- Names and icons follow the captured server-14 client catalog; icons 15359
-- and 15767 already exist across all four zoom levels.
INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
SELECT 3118, 27, 3, 'Bình hút năng lượng',
       'Dùng để hút năng lượng tại Sa mạc hoang vu. Đủ 3.000 Kilis có thể dùng để đổi đệ tử mới',
       15359, -1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM item_template WHERE id=3118 AND TYPE=27 AND gender=3
    AND NAME='Bình hút năng lượng' AND icon_id=15359);

INSERT INTO item_template
    (id, TYPE, gender, NAME, description, icon_id, part, is_up_to_up, power_require)
SELECT 3119, 27, 3, 'Đổi đệ tử 2',
       'Đổi đệ tử thế hệ mới ngẫu nhiên (Uub, Kid Jiren, Kid Beer). Chỉ dùng cho đệ tử thế hệ mới',
       15767, -1, 0, 0
WHERE NOT EXISTS (SELECT 1 FROM item_template WHERE id=3119 AND TYPE=27 AND gender=3
    AND NAME='Đổi đệ tử 2' AND icon_id=15767);

-- Official option 253 is already occupied by the Kaio set in this source;
-- V45 allocated 270, so 271 is the next free option template ID.
INSERT INTO item_option_template (id, NAME, TYPE)
SELECT 271, '# Kilis', 0
WHERE NOT EXISTS (SELECT 1 FROM item_option_template WHERE id=271 AND NAME='# Kilis' AND TYPE=0);

-- Sell "Đổi đệ tử 2" at Santa for 1,000 gems in the existing "Đặc biệt" tab
-- (same tab as "Đổi đệ tử" 401; create the tab only if absent).
INSERT INTO tab_shop (shop_id, NAME)
SELECT shop.id, 'Đặc<>biệt' FROM shop
WHERE shop.npc_id=39 AND shop.shop_order=0
AND NOT EXISTS (SELECT 1 FROM tab_shop tab WHERE tab.shop_id=shop.id
    AND REPLACE(tab.NAME,'<>',' ')='Đặc biệt');

INSERT INTO item_shop (tab_id,temp_id,gold,gem,is_new,is_sell,item_exchange,quantity_exchange)
SELECT tab.id,item.id,0,1000,1,1,-1,0
FROM shop JOIN tab_shop tab ON tab.shop_id=shop.id
JOIN item_template item ON item.id=3119
WHERE shop.npc_id=39 AND shop.shop_order=0
AND REPLACE(tab.NAME,'<>',' ')='Đặc biệt'
AND NOT EXISTS (SELECT 1 FROM item_shop sale WHERE sale.tab_id=tab.id AND sale.temp_id=item.id);

UPDATE admin_editor_state
SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,
    item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;
