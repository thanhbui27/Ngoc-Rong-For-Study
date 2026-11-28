-- Legacy gameplay/config IDs and current DB/client IDs are separate namespaces.
-- A JSON ID may be occupied by a different legacy item; aliases alone cannot
-- represent both meanings. Empty tables leave the pre-sync runtime unchanged.
CREATE TABLE IF NOT EXISTS item_template_legacy_id (
    legacy_id INT NOT NULL PRIMARY KEY,
    item_id INT NOT NULL,
    KEY idx_item_legacy_target (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS item_template_behavior (
    item_id INT NOT NULL PRIMARY KEY,
    behavior_id INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS item_catalog_id_sync (
    id INT NOT NULL PRIMARY KEY,
    reference_sha256 CHAR(64) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
