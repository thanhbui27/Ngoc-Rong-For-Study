-- Preserve old item IDs after catalog deduplication. Multiple captured source
-- identities may refer to the same canonical runtime item.
CREATE TABLE IF NOT EXISTS `item_template_alias` (
  `old_id` INT NOT NULL PRIMARY KEY,
  `item_id` INT NOT NULL,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_item_template_alias_target` (`item_id`),
  CONSTRAINT `chk_item_alias_forward` CHECK (`old_id` < `item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE `admin_catalog_item_source`
  DROP INDEX `uq_admin_catalog_item_id`,
  ADD INDEX `idx_admin_catalog_item_id` (`item_id`);
