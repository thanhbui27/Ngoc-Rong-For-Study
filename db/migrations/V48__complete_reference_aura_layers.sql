-- These captured auras contain artwork in layer 0 only. Register the empty
-- layer 1 supplied with the resources so VisualEquipment.namedPair can enable
-- them and the client receives a valid response for both layer requests.
-- Keep existing/custom frame counts and require the known four-frame base.
INSERT INTO `img_by_name` (`NAME`, `n_frame`)
SELECT 'aura_2_1', 1
WHERE EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_2_0' AND `n_frame`=4)
  AND NOT EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_2_1');

INSERT INTO `img_by_name` (`NAME`, `n_frame`)
SELECT 'aura_6_1', 1
WHERE EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_6_0' AND `n_frame`=4)
  AND NOT EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_6_1');

INSERT INTO `img_by_name` (`NAME`, `n_frame`)
SELECT 'aura_7_1', 1
WHERE EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_7_0' AND `n_frame`=4)
  AND NOT EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_7_1');

INSERT INTO `img_by_name` (`NAME`, `n_frame`)
SELECT 'aura_8_1', 1
WHERE EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_8_0' AND `n_frame`=4)
  AND NOT EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_8_1');

INSERT INTO `img_by_name` (`NAME`, `n_frame`)
SELECT 'aura_31_1', 1
WHERE EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_31_0' AND `n_frame`=4)
  AND NOT EXISTS (SELECT 1 FROM `img_by_name` WHERE `NAME`='aura_31_1');
