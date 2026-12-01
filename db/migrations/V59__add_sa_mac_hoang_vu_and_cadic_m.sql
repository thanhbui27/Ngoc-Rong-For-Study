-- Map tiles and Cađíc M template captured from dragon14.teamobi.com:18001.
-- The capture has no live spawn/visual profile: use existing BE tileset 30/bg 17,
-- five normal zones, two mobs per zone and the existing Osin NPC. Percent damage
-- and potential reuse the BE's normal 5/50 values; these are local configuration.
-- Replays preserve matching rows. A conflicting ID fails instead of overwriting.
INSERT INTO mob_template (id,TYPE,NAME,hp,range_move,speed,dart_type,percent_dame,percent_tiem_nang)
SELECT 95,1,'Cađíc M',6000000,33,2,66,5,50
WHERE NOT EXISTS (SELECT 1 FROM mob_template WHERE id=95 AND TYPE=1 AND NAME='Cađíc M'
    AND hp=6000000 AND range_move=33 AND speed=2 AND dart_type=66 AND percent_dame=5 AND percent_tiem_nang=50);

INSERT INTO map_template (id,NAME,data,zones,max_player,waypoints,mobs,npcs,effect_noel,eff_event,effect)
SELECT 181,'Sa mạc hoang vu','[0,0,0,30,17]',5,30,'[]',
    '[[95,20,6000000,300,336],[95,20,6000000,540,336]]','[[44,96,336,4390]]','[]','[]','[]'
WHERE NOT EXISTS (SELECT 1 FROM map_template WHERE id=181 AND NAME='Sa mạc hoang vu'
    AND data='[0,0,0,30,17]' AND zones=5 AND max_player=30 AND waypoints='[]'
    AND mobs='[[95,20,6000000,300,336],[95,20,6000000,540,336]]'
    AND npcs='[[44,96,336,4390]]' AND effect_noel='[]' AND eff_event='[]' AND effect='[]');
