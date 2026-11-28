-- Executed transactionally by ItemCatalogIdMigration in MigrationRunner.
-- Requires --offline-items and a full --backup file after maintenance saved
-- all players and both game/login services are stopped. Ordinary deploys
-- refuse this migration before changing anything; never renumber a live game.
-- The reference is Server/resources/reference/server14/item-templates.json.
-- SHA-256 (LF): d8d411acbf420694a97513afbe05af8d593d126b2cf1c684c788a8fbe55dc49a
-- Only IDs change on existing templates. Conflicting local items are moved
-- intact, and repeated source identities receive separate JSON-ID templates.
-- An older runner (or executing just this SQL in DBeaver) must fail instead of
-- marking V40 applied without having run the transactional Java migration.
CREATE TEMPORARY TABLE item_id_sync_guard (id INT NOT NULL PRIMARY KEY);
INSERT INTO item_id_sync_guard VALUES (1);
INSERT INTO item_id_sync_guard SELECT 1
WHERE NOT EXISTS (SELECT 1 FROM item_catalog_id_sync WHERE id = 1);
DROP TEMPORARY TABLE item_id_sync_guard;
