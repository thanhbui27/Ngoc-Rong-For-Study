-- Add regular Cell armor using its catalog ID after V40.
INSERT INTO item_shop
    (tab_id, temp_id, gold, gem, is_new, is_sell, item_exchange, quantity_exchange)
SELECT tab.id, item.id, 1000000, 0, 1, 1, -1, 0
FROM shop JOIN tab_shop tab ON tab.shop_id = shop.id
JOIN item_template item ON item.id = COALESCE(
    (SELECT item_id FROM item_template_legacy_id WHERE legacy_id = 384), 384)
WHERE shop.npc_id = 39 AND shop.shop_order = 1
  AND REPLACE(tab.NAME, '<>', ' ') = 'Shop Item'
  AND NOT EXISTS (
      SELECT 1 FROM item_shop sale WHERE sale.tab_id = tab.id AND sale.temp_id = item.id
  );

-- Lower Santa's Shop Item gold prices to one million; keep the protection
-- stone's existing 50-gem price from V67.
UPDATE item_shop
SET gold = 1000000,
    gem = 0,
    item_exchange = -1,
    quantity_exchange = 0
WHERE tab_id IN (
    SELECT tab.id FROM tab_shop tab JOIN shop ON shop.id = tab.shop_id
    WHERE shop.npc_id = 39 AND shop.shop_order = 1
      AND REPLACE(tab.NAME, '<>', ' ') = 'Shop Item'
)
AND temp_id <> COALESCE(
    (SELECT item_id FROM item_template_legacy_id WHERE legacy_id = 987), 987);
