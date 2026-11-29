-- Forward-only reward activation. Keep all existing templates and owned boxes.
UPDATE item_template SET description='Mở nhận Goku SSJ2 hoặc SSJ3, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE id=3000 AND TYPE=27 AND icon_id=14518;
UPDATE item_template SET description='Mở nhận Goku SSJ4 hoặc Cadic SSJ4, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE TYPE=27 AND ((id=3001 AND icon_id=14519) OR (id=3003 AND icon_id=14521));
UPDATE item_template SET description='Mở nhận Cadic SSJ2 hoặc SSJ3, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE id=3002 AND TYPE=27 AND icon_id=14520;
UPDATE item_template SET NAME='Túi Mù Hắc Kim', description='Mở nhận Goku cận vô cực, hạn 15 ngày hoặc vĩnh viễn; có thể nhận nguyên liệu hữu ích.'
WHERE id=3004 AND TYPE=27 AND icon_id=14522;
UPDATE item_template SET description='Sở hữu đủ Goku SSJ4 và Cadic SSJ4 còn hạn để mua với 999 ngọc xanh. Nhận vĩnh viễn, kế thừa chỉ số cao nhất từng dòng; giữ nguyên hai bộ gốc.'
WHERE id=1697 AND TYPE=5 AND icon_id=14047;

-- Santa's main mystery tab already exists from V19. Register the two new gifts
-- and the conditional Gogeta sale without duplicating an existing listing.
INSERT INTO item_shop (tab_id,temp_id,gold,gem,is_new,is_sell,item_exchange,quantity_exchange)
SELECT tab.id,gift.id,0,CASE WHEN gift.id=1697 THEN 999 ELSE 100 END,1,1,-1,0
FROM shop
JOIN tab_shop tab ON tab.shop_id=shop.id
JOIN item_template gift ON ((gift.id=1697 AND gift.TYPE=5 AND gift.icon_id=14047)
    OR (gift.id=3091 AND gift.TYPE=27 AND gift.icon_id=16144)
    OR (gift.id=3092 AND gift.TYPE=27 AND gift.icon_id=15127))
WHERE shop.npc_id=39 AND shop.shop_order=0 AND REPLACE(tab.NAME,'<>',' ')='Hộp mù đặc biệt'
AND NOT EXISTS (SELECT 1 FROM item_shop sale WHERE sale.tab_id=tab.id AND sale.temp_id=gift.id);

-- Gogeta has one public acquisition rule. Hide older normal-shop listings
-- outside the event tab; owned costumes and staff catalog access are unchanged.
UPDATE item_shop SET is_sell=0
WHERE temp_id=1697 AND tab_id NOT IN (SELECT tab.id FROM tab_shop tab JOIN shop ON shop.id=tab.shop_id
    WHERE shop.npc_id=39 AND shop.shop_order=0 AND REPLACE(tab.NAME,'<>',' ')='Hộp mù đặc biệt');

UPDATE item_shop
SET gold=0, gem=CASE temp_id WHEN 3000 THEN 50 WHEN 3002 THEN 50 WHEN 3004 THEN 500 WHEN 1697 THEN 999 ELSE 100 END,
    is_sell=1,item_exchange=-1,quantity_exchange=0
WHERE tab_id IN (SELECT tab.id FROM tab_shop tab JOIN shop ON shop.id=tab.shop_id
    WHERE shop.npc_id=39 AND shop.shop_order=0 AND REPLACE(tab.NAME,'<>',' ')='Hộp mù đặc biệt')
AND temp_id IN (SELECT id FROM item_template WHERE
    (id=3000 AND TYPE=27 AND icon_id=14518) OR (id=3001 AND TYPE=27 AND icon_id=14519)
    OR (id=3002 AND TYPE=27 AND icon_id=14520) OR (id=3003 AND TYPE=27 AND icon_id=14521)
    OR (id=3004 AND TYPE=27 AND icon_id=14522) OR (id=3091 AND TYPE=27 AND icon_id=16144)
    OR (id=3092 AND TYPE=27 AND icon_id=15127) OR (id=1697 AND TYPE=5 AND icon_id=14047));
