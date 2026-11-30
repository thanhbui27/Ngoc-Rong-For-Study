-- The client reference unlocks Kaioken HP/KI cost reduction at four pieces.
-- Keep option IDs unchanged so existing equipment receives the corrected label.
UPDATE `item_option_template`
SET `NAME` = '(4 món giảm 10% hao HP, KI khi dùng Kaioken)'
WHERE `id` = 253;
