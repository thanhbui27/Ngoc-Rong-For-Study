-- SELECT only. Export the entire result in DBeaver as UTF-8 CSV.
-- No accounts, player inventories, passwords or options on owned items.
SELECT 'items' AS kind,
       JSON_OBJECT('id',id,'type',TYPE,'gender',gender,'name',NAME,
                   'description',description,'icon_id',icon_id,'part',part,
                   'upgradable',is_up_to_up,'power',power_require) AS payload
FROM item_template
UNION ALL SELECT 'aliases',JSON_OBJECT('old_id',old_id,'id',item_id) FROM item_template_alias
UNION ALL SELECT 'sources',JSON_OBJECT('server',source_server,'source_id',source_item_id,'id',item_id)
FROM admin_catalog_item_source
UNION ALL SELECT 'costumes',JSON_OBJECT('id',id_temp,'head',head,'body',body,'leg',leg,'bag',bag) FROM cai_trang
UNION ALL SELECT 'mini_pets',JSON_OBJECT('id',id_temp,'head',head,'body',body,'leg',leg) FROM mini_pet
UNION ALL SELECT 'follow_pets',JSON_OBJECT('id',id_temp,'icon',icon,'width',width,'height',height,'frame',frame) FROM pet_follow
UNION ALL SELECT 'columns',JSON_OBJECT('table',TABLE_NAME,'column',COLUMN_NAME,'type',DATA_TYPE,'key',COLUMN_KEY)
FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE()
UNION ALL SELECT 'migrations',JSON_OBJECT('version',version,'checksum',checksum) FROM schema_migrations;
