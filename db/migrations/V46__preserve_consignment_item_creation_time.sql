-- Listing age and item expiry must have separate clocks. Old listings only
-- recorded the listing time, so retain that value as their best known baseline.
ALTER TABLE consignment_shop ADD COLUMN item_create_time BIGINT NOT NULL DEFAULT 0;
UPDATE consignment_shop SET item_create_time=time_consign WHERE item_create_time=0;
