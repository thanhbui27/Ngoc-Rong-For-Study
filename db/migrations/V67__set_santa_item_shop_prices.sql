-- Reprice only Santa's Shop Item tab, preserving the other shops and tabs.
-- item_shop uses catalog IDs after V40; resolve the protection stone's legacy ID.
UPDATE item_shop
SET gold = CASE WHEN temp_id = COALESCE(
        (SELECT item_id FROM item_template_legacy_id WHERE legacy_id = 987), 987)
        THEN 0 ELSE 10000000 END,
    gem = CASE WHEN temp_id = COALESCE(
        (SELECT item_id FROM item_template_legacy_id WHERE legacy_id = 987), 987)
        THEN 50 ELSE 0 END,
    item_exchange = -1,
    quantity_exchange = 0
WHERE tab_id IN (
    SELECT tab.id FROM tab_shop tab JOIN shop ON shop.id = tab.shop_id
    WHERE shop.npc_id = 39 AND shop.shop_order = 1
      AND REPLACE(tab.NAME, '<>', ' ') = 'Shop Item'
);
