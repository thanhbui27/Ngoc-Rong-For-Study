-- Icon/head 15622/15615 depicts the blue Potara fusion. The source mapping
-- accidentally reused the complete golden Piccolo body, covering that head.
-- Keep the item's own head; reuse the existing blue Potara suit/legs already
-- mapped by the Vegito SSJ Blue item (1866/2660), rather than Piccolo artwork.
UPDATE `cai_trang` SET `body`=2410,`leg`=2411
WHERE `id_temp` IN (1869,2662) AND `head`=2415 AND `body`=2413 AND `leg`=2414;
UPDATE `admin_editor_state` SET `data_version`=38,`item_version`=36
WHERE `id`=1 AND `data_version`=37 AND `item_version`=35;
