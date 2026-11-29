-- The inventory icon is not a wearable frame. Use the original padded flying
-- dinosaur PNGs so the native back anchor positions the creature beside its owner.
UPDATE flag_bag
SET icon_data='14243,14244,14245,14246'
WHERE id=144 AND NAME='Khủng Long Thơ Mộng' AND icon_id=14242 AND icon_data='14242'
AND EXISTS (SELECT 1 FROM item_template WHERE id=3094 AND TYPE=11 AND icon_id=14242 AND part=144);
