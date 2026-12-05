package nro.models.map.DaiHoiVoThuat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.consts.ConstItem;
import nro.consts.ConstMap;
import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.BossManager;
import nro.models.boss.BossFactory;
import nro.models.boss.broly.Broly;
import nro.models.boss.broly.SuperBroly;
import nro.models.boss.boss_doanh_trai.BossDoanhTrai;
import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.item.Item;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.ItemMap;
import nro.models.map.Map;
import nro.models.map.MapTemplate;
import nro.models.map.Zone;
import nro.models.map.dungeon.Dungeon;
import nro.models.map.dungeon.DungeonManager;
import nro.models.map.dungeon.SnakeRoad;
import nro.models.map.dungeon.zones.ZDungeon;
import nro.models.map.dungeon.zones.ZSnakeRoad;
import nro.models.map.mabu.MabuWar;
import nro.models.map.phoban.BanDoKhoBau;
import nro.models.map.phoban.DoanhTrai;
import nro.models.map.phoban.KhiGas;
import nro.models.map.zones.Barrack;
import nro.models.mob.Mob;
import nro.models.npc.Npc;
import nro.models.npc.NpcFactory;
import nro.models.player.Player;
import nro.models.player.Pet;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.skill.SkillTemplate;
import nro.server.Manager;
import nro.services.BanDoKhoBauService;
import nro.services.DoanhTraiService;
import nro.services.ItemService;
import nro.services.KhiGasHuyDietService;
import nro.services.MapService;
import nro.services.MobService;
import nro.services.func.ChangeMapService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Synthetic world only: no socket, live account, database, or background event timers. */
public class TournamentDungeonRegressionTest extends nro.support.ItemTestCase {
    private List<Map> savedMaps;
    private MapTemplate[] savedMapTemplates;
    private List<ItemTemplate> savedItems;
    private List<ItemOptionTemplate> savedOptions;
    private List<NClass> savedClasses;
    private List<Boss> savedBosses;
    private nro.server.ServerManager savedServer;
    private List<Boss> savedMabuBosses;
    private final java.util.Map<NClass, List<SkillTemplate>> savedSkills = new java.util.IdentityHashMap<>();
    private List<List<Zone>> savedTreasureZones;
    private int savedEvent;
    private long savedOpen, savedClose;
    private Object savedDay;
    private boolean savedInitBoss, savedClearBoss;
    private java.util.Map<Zone, Long> savedPending;
    private final java.util.Map<Long, Player> online = new HashMap<>();
    private DaiHoiVoThuatService tournament;
    private long registration, start;

    private static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(target);
    }
    private static void field(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name); f.setAccessible(true); f.set(target, value);
    }
    private static void invoke(Object target, String name) throws Exception {
        Method m = target.getClass().getDeclaredMethod(name); m.setAccessible(true); m.invoke(target);
    }
    @SuppressWarnings("unchecked")
    private static java.util.Map<Zone, Long> pending(MabuWar war) throws Exception {
        return (java.util.Map<Zone, Long>) field(war, "pendingMabu");
    }

    @Before public void setUp() throws Exception {
        Field server = nro.server.ServerManager.class.getDeclaredField("instance"); server.setAccessible(true);
        savedServer = (nro.server.ServerManager) server.get(null);
        nro.server.ServerManager offlineServer = new nro.server.ServerManager();
        offlineServer.setAttributeManager(new nro.attr.AttributeManager()); server.set(null, offlineServer);
        savedMaps = new ArrayList<>(Manager.MAPS); savedItems = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedMapTemplates = Manager.MAP_TEMPLATES; Manager.MAP_TEMPLATES = new MapTemplate[0];
        savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES); savedClasses = new ArrayList<>(Manager.NCLASS);
        savedBosses = new ArrayList<>(BossManager.BOSSES_IN_GAME); savedEvent = Manager.EVENT_SEVER;
        savedTreasureZones = BanDoKhoBau.BAN_DO_KHO_BAUS.stream().<List<Zone>>map(d -> new ArrayList<>(d.zones)).toList();
        Manager.MAPS.clear(); Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.EVENT_SEVER = 0;
        for (int i = 0; i < 2400; i++) {
            ItemTemplate t = new ItemTemplate(); t.id = (short)i; t.type = 27; t.name = "fixture"; t.description = "";
            Manager.ITEM_TEMPLATES.add(t);
        }
        Manager.ITEM_TEMPLATES.get(ConstItem.VANG).type = 9;
        for (int i = 0; i < 300; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        // SkillUtil caches the three class catalogs. Populate its existing catalogs too.
        while (Manager.NCLASS.size() < 3) Manager.NCLASS.add(new NClass());
        Class<?> util = Class.forName("nro.utils.SkillUtil");
        for (String name : new String[]{"nClassTD", "nClassNM", "nClassXD"}) {
            Field f = util.getDeclaredField(name); f.setAccessible(true);
            NClass catalog = (NClass)f.get(null);
            savedSkills.putIfAbsent(catalog, new ArrayList<>(catalog.skillTemplatess));
            for (int id = 0; id < 28; id++) {
                if (catalog.getSkillTemplate(id) != null) continue;
                SkillTemplate template = new SkillTemplate(); template.id = (byte)id;
                for (int level = 1; level <= 7; level++) {
                    Skill skill = new Skill(); skill.template = template; skill.point = level;
                    template.skillss.add(skill);
                }
                catalog.skillTemplatess.add(template);
            }
        }
        for (int id : new int[]{0,5,7,13,21,27,45,46,47,48,51,52,53,57,114,115,116,117,118,119,120,137,141,142,143,148,153}) map(id);
        for (int id : new int[]{ConstMap.CON_DUONG_RAN_DOC, ConstMap.CON_DUONG_RAN_DOC_142,
                ConstMap.CON_DUONG_RAN_DOC_143, ConstMap.THAN_DIEN, ConstMap.THAP_KARIN,
                ConstMap.RUNG_KARIN, ConstMap.HOANG_MAC}) {
            if (MapService.gI().getMapById(id) == null) map(id);
        }
        MabuWar war = MabuWar.gI(); savedOpen = MabuWar.TIME_OPEN; savedClose = MabuWar.TIME_CLOSE;
        savedMabuBosses = new ArrayList<>(war.bosses);
        savedDay = field(war, "day"); savedInitBoss = war.initBoss; savedClearBoss = war.clearBoss;
        savedPending = new HashMap<>(pending(war)); pending(war).clear();
        war.bosses.clear(); war.initBoss = true; war.clearBoss = false;
        MabuWar.TIME_OPEN = System.currentTimeMillis() - 60000; MabuWar.TIME_CLOSE = System.currentTimeMillis() + 60000;
        tournament = new DaiHoiVoThuatService() {
            @Override Player findPlayer(long id) { return online.get(id); }
            @Override void move(Player player, Zone target, int x) {
                Zone old=player.zone;
                if (old != null) old.getPlayers().remove(player);
                player.zone = target; player.location.x = x; target.getPlayers().add(player);
                // Production MapService.exitMap calls this hook when leaving arena 51.
                if (old != null && old.map.mapId == 51) leaveArena(player,old);
            }
        };
        registration = ZonedDateTime.of(2026, 11, 29, 8, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli();
        start = registration + TimeUnit.MINUTES.toMillis(30);
        tournament.update(registration);
    }

    @After public void tearDown() throws Exception {
        for (Boss boss : new ArrayList<>(BossManager.BOSSES_IN_GAME)) {
            if (!savedBosses.contains(boss)) { boss.leaveMap(); BossManager.gI().removeBoss(boss); }
        }
        BossManager.BOSSES_IN_GAME.clear(); BossManager.BOSSES_IN_GAME.addAll(savedBosses);
        MabuWar war = MabuWar.gI(); pending(war).clear(); pending(war).putAll(savedPending);
        war.initBoss = savedInitBoss; war.clearBoss = savedClearBoss; field(war, "day", savedDay);
        MabuWar.TIME_OPEN = savedOpen; MabuWar.TIME_CLOSE = savedClose; war.bosses.clear(); war.bosses.addAll(savedMabuBosses);
        Manager.MAP_TEMPLATES = savedMapTemplates;
        Manager.MAPS.clear(); Manager.MAPS.addAll(savedMaps);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(savedItems);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        Manager.NCLASS.clear(); Manager.NCLASS.addAll(savedClasses); Manager.EVENT_SEVER = savedEvent;
        for (var entry : savedSkills.entrySet()) {
            entry.getKey().skillTemplatess.clear(); entry.getKey().skillTemplatess.addAll(entry.getValue());
        }
        for (int i = 0; i < savedTreasureZones.size(); i++) {
            BanDoKhoBau.BAN_DO_KHO_BAUS.get(i).zones.clear();
            BanDoKhoBau.BAN_DO_KHO_BAUS.get(i).zones.addAll(savedTreasureZones.get(i));
        }
        DaiHoiVoThuatManager.gI().lstIDPlayers.clear(); DaiHoiVoThuatManager.gI().lstIDPlayers2.clear();
        Field server = nro.server.ServerManager.class.getDeclaredField("instance"); server.setAccessible(true); server.set(null, savedServer);
    }

    private static Map map(int id) {
        Map map = new Map(id, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, id == 51 ? 4 : 1, false, 256, new ArrayList<>(), new ArrayList<>());
        map.npcs = new ArrayList<>(); Manager.MAPS.add(map); return map;
    }
    private static Zone zone(int id) { return MapService.gI().getMapById(id).zones.get(0); }
    private static Player player(long id, Zone zone, Clan clan) {
        Player p = new Player() {
            @Override public int version() { return 214; }
            @Override public boolean isAdmin() { return false; }
        };
        p.id = id; p.name = "fixture" + id; p.zone = zone; p.clan = clan; p.isBoss = true;
        p.nPoint.hp = p.nPoint.hpg = p.nPoint.hpMax = 1000; p.nPoint.dameg = 100;
        p.nPoint.power = 1000000; p.inventory.gem = 1000; p.inventory.gold = 100000;
        for (int i = 0; i < 12; i++) p.inventory.itemsBody.add(new Item());
        return p;
    }
    private Player entrant(int id) {
        Player p = player(id, zone(52), null); online.put(p.id, p); zone(52).getPlayers().add(p);
        assertTrue(tournament.register(p, registration)); return p;
    }

    @Test public void wastelandMobsSpawnOnCapturedGroundAndRespawnInEachZone() throws Exception {
        byte[] terrain = java.nio.file.Files.readAllBytes(java.nio.file.Path.of("resources/map/181"));
        int width = terrain[0] & 255, height = terrain[1] & 255;
        int[][] tiles = new int[height][width];
        for (int y=0;y<height;y++) for (int x=0;x<width;x++) tiles[y][x]=terrain[2+y*width+x]&255;
        Map wasteland = new Map(ConstMap.SA_MAC_HOANG_VU,"Sa mạc hoang vu",(byte)0,(byte)30,(byte)17,
                (byte)0,ConstMap.MAP_NORMAL,tiles,new int[]{1,2,3,4,5,6,7,8},5,false,30,new ArrayList<>(),new ArrayList<>());
        var mobTemplate = new nro.models.mob.MobTemplate(); mobTemplate.id=95; mobTemplate.name="Cađíc M";
        mobTemplate.percentDame=5; mobTemplate.percentTiemNang=50;
        Manager.MOB_TEMPLATES.add(mobTemplate);
        try {
            wasteland.initMob(new byte[]{95,95},new byte[]{20,20},new int[]{6000000,6000000},
                    new short[]{300,540},new short[]{336,336});
            assertEquals(720,wasteland.mapWidth); assertEquals(480,wasteland.mapHeight);
            assertEquals(5,wasteland.zones.size());
            for (Zone zone : wasteland.zones) {
                assertEquals(2,zone.mobs.size());
                for (Mob mob : zone.mobs) {
                    assertSame(zone,mob.zone); assertEquals(95,mob.tempId); assertEquals(20,mob.level);
                    assertEquals(6000000,mob.point.getHP());
                    assertEquals(mob.location.y,wasteland.yPhysicInTop(mob.location.x,100));
                    mob.point.setHP(0); mob.lastTimeDie=System.currentTimeMillis()-3000; mob.update();
                    assertFalse(mob.isDie()); assertEquals(6000000,mob.point.getHP());
                }
            }
        } finally { Manager.MOB_TEMPLATES.remove(mobTemplate); }
    }

    @Test public void osinWastelandRouteWorksInsideAndOutsideMabuHours() {
        Map wasteland=map(ConstMap.SA_MAC_HOANG_VU);
        var entrance=nro.models.npc.NpcFactory.createNPC(52,1,214,336,nro.consts.ConstNpc.OSIN,4390);
        var exit=nro.models.npc.NpcFactory.createNPC(ConstMap.SA_MAC_HOANG_VU,1,96,336,nro.consts.ConstNpc.OSIN,4390);
        var savedTemplates=new ArrayList<>(Manager.ITEM_TEMPLATES);
        var savedOptions=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            while (Manager.ITEM_TEMPLATES.size()<=nro.consts.ConstItem.BINH_HUT_NANG_LUONG) {
                var t=new nro.models.item.ItemTemplate(); t.id=(short)Manager.ITEM_TEMPLATES.size();
                t.type=27; t.gender=3; t.name="item"+t.id; t.description=""; Manager.ITEM_TEMPLATES.add(t);
            }
            while (Manager.ITEM_OPTION_TEMPLATES.size()<=nro.consts.ConstItem.OPTION_KILIS) {
                Manager.ITEM_OPTION_TEMPLATES.add(new nro.models.item.ItemOptionTemplate(
                        Manager.ITEM_OPTION_TEMPLATES.size(),"#",0));
            }
            Player p=player(1,zone(52),null); p.isBoss=false;
            p.location.x=214; p.location.y=336;
            // Unqualified player without disciple/bottle is blocked from entering map 181.
            entrance.openBaseMenu(p); entrance.confirmMenu(p,2); assertEquals(52,p.zone.map.mapId);
            // Qualified player (Mabu >= 40B + Kilis bottle) can enter inside and outside Mabu hours and return.
            nro.models.player.Pet mabu=new nro.models.player.Pet(p); mabu.isMabu=true;
            mabu.nPoint.power=nro.models.player.Pet.GEN2_EXCHANGE_POWER; p.pet=mabu;
            p.inventory.itemsBag.add(nro.services.PetService.gI().createKilisBottle());
            for (boolean active : new boolean[]{false,true}) {
                long now=System.currentTimeMillis(); MabuWar.TIME_OPEN=now-60000;
                MabuWar.TIME_CLOSE=active ? now+60000 : now-1;
                p.location.x=214; p.location.y=336;
                entrance.openBaseMenu(p); entrance.confirmMenu(p,1); assertEquals(52,p.zone.map.mapId);
                entrance.confirmMenu(p,2); assertEquals(ConstMap.SA_MAC_HOANG_VU,p.zone.map.mapId);
                assertEquals(120,p.location.x); assertEquals(336,p.location.y);
                exit.openBaseMenu(p); exit.confirmMenu(p,4); assertEquals(ConstMap.SA_MAC_HOANG_VU,p.zone.map.mapId);
                exit.confirmMenu(p,3); assertEquals(52,p.zone.map.mapId);
            }
            MabuWar.TIME_CLOSE=System.currentTimeMillis()-1;
            entrance.openBaseMenu(p); entrance.confirmMenu(p,0); assertEquals(52,p.zone.map.mapId);
        } finally {
            Manager.NPCS.remove(entrance); Manager.NPCS.remove(exit); Manager.MAPS.remove(wasteland);
            Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(savedTemplates);
            Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        }
    }

    @Test public void importedMapsKeepReturnRoutesButCannotBeSelectedThroughOsin() throws Exception {
        var manifest=(org.json.simple.JSONObject)org.json.simple.JSONValue.parse(java.nio.file.Files.readString(
                java.nio.file.Path.of("resources/reference/server14/maps-import.json")));
        var imported=new ArrayList<Map>();
        var npcs=new ArrayList<nro.models.npc.Npc>();
        var savedMobTemplates=new ArrayList<>(Manager.MOB_TEMPLATES);
        Manager.MOB_TEMPLATES.clear();
        for (int id=0;id<=95;id++) {
            var template=new nro.models.mob.MobTemplate(); template.id=id;
            template.percentDame=5; template.percentTiemNang=50; Manager.MOB_TEMPLATES.add(template);
        }
        var tops=new HashMap<Integer,int[]>();
        try (var in=new java.io.DataInputStream(java.nio.file.Files.newInputStream(
                java.nio.file.Path.of("resources/ThanhBN/map/tile_set_info")))) {
            int count=in.readUnsignedByte();
            for (int set=1;set<=count;set++) {
                int groups=in.readUnsignedByte();
                for (int group=0;group<groups;group++) {
                    int flag=in.readInt(),size=in.readUnsignedByte(); int[] tiles=new int[size];
                    for (int i=0;i<size;i++) tiles[i]=in.readUnsignedByte();
                    if (flag==ConstMap.TILE_TOP) tops.put(set,tiles);
                }
            }
        }
        var entrance=nro.models.npc.NpcFactory.createNPC(52,1,184,330,nro.consts.ConstNpc.OSIN,4390); npcs.add(entrance);
        try {
            for (Object value:(org.json.simple.JSONArray)manifest.get("maps")) {
                var row=(org.json.simple.JSONObject)value;
                int id=((Number)row.get("id")).intValue(),set=((Number)row.get("tile_id")).intValue();
                byte[] terrain=java.nio.file.Files.readAllBytes(java.nio.file.Path.of("resources/map/"+id));
                int width=terrain[0]&255,height=terrain[1]&255; int[][] tiles=new int[height][width];
                for (int y=0;y<height;y++) for (int x=0;x<width;x++) tiles[y][x]=terrain[2+y*width+x]&255;
                Map map=new Map(id,(String)row.get("name"),(byte)0,(byte)set,((Number)row.get("bg_id")).byteValue(),
                        (byte)0,ConstMap.MAP_NORMAL,tiles,tops.get(set),1,false,30,new ArrayList<>(),new ArrayList<>());
                Manager.MAPS.add(map); imported.add(map);
                short x=((Number)row.get("x")).shortValue(),y=((Number)row.get("y")).shortValue();
                assertEquals(y,map.yPhysicInTop(x,y));
                map.initNpc(new byte[]{nro.consts.ConstNpc.OSIN},new short[]{x},new short[]{y},new short[]{4390});
                npcs.addAll(map.npcs);
                var spawns=(org.json.simple.JSONArray)row.get("mobs");
                assertTrue("Map must have encounters: "+id,spawns.size()>=4);
                byte[] types=new byte[spawns.size()],levels=new byte[spawns.size()];
                int[] hp=new int[spawns.size()]; short[] mx=new short[spawns.size()],my=new short[spawns.size()];
                for (int i=0;i<spawns.size();i++) {
                    var spawn=(org.json.simple.JSONArray)spawns.get(i);
                    types[i]=((Number)spawn.get(0)).byteValue(); levels[i]=((Number)spawn.get(1)).byteValue();
                    hp[i]=((Number)spawn.get(2)).intValue(); mx[i]=((Number)spawn.get(3)).shortValue(); my[i]=((Number)spawn.get(4)).shortValue();
                    int floor=map.yPhysicInTop(mx[i],my[i]);
                    assertTrue("Invalid ground/hover in map "+id+" mob "+types[i]+" at "+mx[i]+","+my[i]+" floor="+floor,
                            floor==my[i] || floor==my[i]+72);
                    assertTrue(Math.hypot(mx[i]-x,my[i]-y)>=(types[i]==82 ? 96 : 160));
                }
                map.initMob(types,levels,hp,mx,my); assertEquals(spawns.size(),map.zones.get(0).mobs.size());
                for (Mob mob:map.zones.get(0).mobs) {
                    int full=mob.point.getHP(); mob.injured(null,1,false); assertEquals(full-1,mob.point.getHP());
                    mob.injured(null,Integer.MAX_VALUE,true); assertTrue(mob.isDie());
                    mob.lastTimeDie=System.currentTimeMillis()-3000; mob.update();
                    assertFalse(mob.isDie()); assertEquals(full,mob.point.getHP());
                }
            }
            Player p=player(1,zone(52),null); p.isBoss=false; MabuWar.TIME_CLOSE=System.currentTimeMillis()-1;
            for (Map target:imported) {
                p.location.x=184; p.location.y=330; entrance.openBaseMenu(p); entrance.confirmMenu(p,3);
                assertEquals(52,p.zone.map.mapId);
                assertNull(p.getConfirmDialog());
                var exit=target.npcs.get(0);
                ChangeMapService.gI().changeMap(p,target.mapId,-1,exit.cx,exit.cy);
                assertSame(target,p.zone.map);
                exit.openBaseMenu(p); exit.confirmMenu(p,1);
                assertSame(target,p.zone.map);
                assertNull(p.getConfirmDialog());
                exit.confirmMenu(p,0);
                assertEquals(52,p.zone.map.mapId);
            }
        } finally {
            Manager.NPCS.removeAll(npcs); Manager.MAPS.removeAll(imported);
            Manager.MOB_TEMPLATES.clear(); Manager.MOB_TEMPLATES.addAll(savedMobTemplates);
        }
    }

    @Test public void duplicateAndStaleRegistrationNeverChargeTwice() throws Exception {
        Player p = entrant(1); int balance = p.inventory.gem;
        assertFalse(tournament.register(p, registration)); assertEquals(balance, p.inventory.gem);
        assertFalse(tournament.register(p, start)); assertEquals(balance + 2, p.inventory.gem);
        int after = p.inventory.gem; tournament.update(start + 1000); assertEquals(after, p.inventory.gem);
    }

    @Test public void simultaneousRegistrationHasOneCharge() throws Exception {
        Player p = player(1, zone(52), null); online.put(p.id, p);
        var pool = Executors.newFixedThreadPool(2); CountDownLatch gate = new CountDownLatch(1);
        try {
            var a = pool.submit(() -> { gate.await(); return tournament.register(p, registration); });
            var b = pool.submit(() -> { gate.await(); return tournament.register(p, registration); });
            gate.countDown(); assertTrue(a.get(3, TimeUnit.SECONDS) ^ b.get(3, TimeUnit.SECONDS));
            assertEquals(998, p.inventory.gem); assertEquals(1, DaiHoiVoThuatManager.gI().lstIDPlayers.size());
        } finally { pool.shutdownNow(); }
    }

    @Test public void registrationChecksMapPowerMoneyAndCapacity() {
        Player wrongMap = player(1, zone(27), null);
        assertFalse(tournament.register(wrongMap, registration)); assertEquals(1000, wrongMap.inventory.gem);
        Player wrongPower = player(2, zone(52), null); wrongPower.nPoint.power = 1500000;
        assertFalse(tournament.register(wrongPower, registration));
        Player poor = player(3, zone(52), null); poor.inventory.gem = 1;
        assertFalse(tournament.register(poor, registration)); assertEquals(1, poor.inventory.gem);
        for (int i = 10; i < 18; i++) entrant(i);
        assertFalse(tournament.register(player(19, zone(52), null), registration));
        assertNotNull(tournament.textDaiHoi(1500000000L));
        assertEquals(tournament.hourToTypeDHVT(0), tournament.hourToTypeDHVT(24));
        assertEquals(" vào lúc 15h", DaiHoiVoThuatManager.gI().timeDHVTnext(14));
    }

    @Test public void offlineEntrantsAreFilteredAndOddPlayerWaitsForNextRound() {
        entrant(1); entrant(2); entrant(3); entrant(4); online.remove(4L);
        tournament.update(start);
        assertEquals(2, DaiHoiVoThuatManager.gI().lstIDPlayers2.size());
        assertEquals(1, DaiHoiVoThuatManager.gI().lstIDPlayers.size());
        assertFalse(DaiHoiVoThuatManager.gI().lstIDPlayers2.contains(4L));
        tournament.update(start + 5000);
        for (Long id : DaiHoiVoThuatManager.gI().lstIDPlayers2) assertTrue(online.get(id).lockPK);
    }

    @Test public void deathResolvesOnceResetsBothFightersAndPaysActualRewards() {
        Player a = entrant(1), b = entrant(2); tournament.update(start);
        assertNotEquals(a.location.x, b.location.x);
        b.nPoint.hp = 0; tournament.update(start + 5000);
        assertEquals(52, a.zone.map.mapId); assertEquals(52, b.zone.map.mapId);
        assertFalse(a.lockPK); assertFalse(b.lockPK); assertNull(a._friendGiaoDich); assertNull(b._friendGiaoDich);
        assertEquals(1100, a.inventory.gem); assertEquals(998, b.inventory.gem);
        tournament.winRoundDHVT(a, b); tournament.update(start + 65000);
        assertEquals(1100, a.inventory.gem);
        assertTrue(DaiHoiVoThuatManager.gI().lstIDPlayers.isEmpty());
    }

    @Test public void disconnectsAndDifferentArenaCannotWinOrCrash() {
        Player a = entrant(1), b = entrant(2); tournament.update(start);
        online.remove(a.id); online.remove(b.id); tournament.update(start + 1000);
        assertTrue(DaiHoiVoThuatManager.gI().lstIDPlayers2.isEmpty());
        assertFalse(a.lockPK); assertFalse(b.lockPK); assertEquals(998, a.inventory.gem);
    }

    @Test public void timeoutUsesHpAndNewHourCannotReceiveOldRoundResult() {
        Player a = entrant(1), b = entrant(2); tournament.update(start); a.nPoint.hp = 900; b.nPoint.hp = 800;
        tournament.update(start + 65000); assertEquals(1100, a.inventory.gem);
        tournament.update(registration + TimeUnit.HOURS.toMillis(1));
        tournament.winRoundDHVT(a, b); assertEquals(1100, a.inventory.gem);
        assertTrue(DaiHoiVoThuatManager.gI().lstIDPlayers.isEmpty());
    }

    @Test public void allPairsFinishBeforeDeclaringChampionAndByeNeverDuplicates() {
        entrant(1); entrant(2); entrant(3); entrant(4);
        tournament.update(start);
        List<Long> active = new ArrayList<>(DaiHoiVoThuatManager.gI().lstIDPlayers2);
        Player firstWinner = online.get(active.get(0)); online.get(active.get(1)).nPoint.hp = 0;
        tournament.update(start + 5000); assertEquals(1000, firstWinner.inventory.gem);
        assertEquals(2, DaiHoiVoThuatManager.gI().lstIDPlayers2.size());
        online.get(active.get(3)).nPoint.hp = 0; tournament.update(start + 6000);
        assertEquals(2, DaiHoiVoThuatManager.gI().lstIDPlayers.size());
        tournament.update(start + 130000); assertEquals(2, DaiHoiVoThuatManager.gI().lstIDPlayers2.size());
    }

    @Test public void eliteTournamentChargesAndPaysGoldWithoutSpendingGems() {
        long noon = registration + TimeUnit.HOURS.toMillis(4);
        tournament.update(noon);
        Player a = player(1, zone(52), null), b = player(2, zone(52), null);
        online.put(a.id, a); online.put(b.id, b);
        assertTrue(tournament.register(a, noon)); assertTrue(tournament.register(b, noon));
        assertEquals(90000, a.inventory.gold); assertEquals(1000, a.inventory.gem);
        long round = noon + TimeUnit.MINUTES.toMillis(30);
        tournament.update(round); b.nPoint.hp = 0; tournament.update(round + 5000);
        assertEquals(100000, a.inventory.gold); assertEquals(1100, a.inventory.gem);
        assertEquals(90000, b.inventory.gold);
    }

    @Test public void championGemsCannotOverflow() {
        Player a = entrant(1), b = entrant(2); a.inventory.gem = Integer.MAX_VALUE;
        tournament.update(start); b.nPoint.hp = 0; tournament.update(start + 5000);
        assertEquals(Integer.MAX_VALUE, a.inventory.gem);
    }

    @Test public void playersCanOnlyEnterTheirAssignedArena() {
        Player a = entrant(1), b = entrant(2); tournament.update(start);
        assertTrue(tournament.canEnterArena(a, a.zone));
        assertFalse(tournament.canEnterArena(player(3, zone(52), null), a.zone));
        Zone other = a.zone.map.zones.stream().filter(z -> z != a.zone).findFirst().orElseThrow();
        assertFalse(tournament.canEnterArena(a, other));
        b.nPoint.hp = 0; tournament.update(start + 5000);
        assertFalse(tournament.canEnterArena(a, other));
    }

    @Test public void leavingArenaImmediatelyForfeitsAndCannotReenterWithOldMatch() {
        Player a = entrant(1), b = entrant(2); tournament.update(start); Zone arena = a.zone;
        tournament.leaveArena(b, arena);
        assertFalse(tournament.canEnterArena(b, arena)); assertFalse(a.lockPK); assertFalse(b.lockPK);
        assertEquals(1000, a.inventory.gem); assertEquals(998, b.inventory.gem);
        tournament.leaveArena(b, arena); tournament.update(start + 1000);
        assertEquals(1100, a.inventory.gem);
    }

    private static class LoveBoss extends SuperBroly {
        @Override public Zone getMapCanJoin(int mapId) { return zone(0); }
        void target(Player player) { plAttack = player; targetCountChangePlayerAttack = 100; countChangePlayerAttack = 0; }
    }

    @Test public void superBrolySpecialSkillsKeepFullDamageBeforeDefense() {
        Zone arena = zone(0);
        Player attacker = player(1, arena, null);
        Skill skill = new Skill();
        skill.template = new SkillTemplate();
        attacker.playerSkill.skillSelect = skill;
        for (Boss boss : new Boss[] { new ScriptedBroly(0), new LoveBoss() }) {
            boss.zone = arena;
            for (int bossType : new int[] { BossFactory.SUPER_BROLY, BossFactory.SUPER_BROLY_RED }) {
                boss.bossType = bossType;
                boss.nPoint.hp = boss.nPoint.hpMax = 1_000_000;
                boss.nPoint.def = 100;
                for (int skillId : new int[] { Skill.TU_SAT, Skill.QUA_CAU_KENH_KHI, Skill.MAKANKOSAPPO }) {
                    skill.template.id = (byte) skillId;
                    int hpBefore = boss.nPoint.hp;
                    assertEquals(900, boss.injured(attacker, 1000, true, false));
                    assertEquals(hpBefore - 900, boss.nPoint.hp);
                }
                skill.template.id = Skill.DRAGON;
                assertEquals(400, boss.injured(attacker, 1000, true, false));
            }
        }
        Boss otherBoss = new LoveBoss(); otherBoss.zone = arena;
        otherBoss.bossType = BossFactory.BILL;
        otherBoss.nPoint.hp = otherBoss.nPoint.hpMax = 1_000_000;
        otherBoss.nPoint.def = 100;
        skill.template.id = Skill.TU_SAT;
        assertEquals(400, otherBoss.injured(attacker, 1000, true, false));
    }

    @Test public void transformedBrolyRespawnsAsBrolyAndRemovesOldCompanion() {
        class PhasedBroly extends Broly {
            void transformForTest() { bossType = BossFactory.SUPER_BROLY; data = BossData.BROLY.get(bossType); init(); }
        }
        PhasedBroly boss = new PhasedBroly(); boss.zone = zone(0); boss.transformForTest();
        nro.services.PetService.gI().createNewPet(boss, false, false, false, false, false, false);
        Pet companion = boss.pet; companion.joinMapMaster();
        boss.leaveMap(); assertNull(companion.zone); assertNull(companion.master); assertNull(boss.pet);
        boss.respawn(); assertEquals(BossFactory.BROLY, boss.bossType); assertTrue(boss.name.startsWith("Broly "));
    }

    private static class ScriptedBroly extends Broly {
        long now = 10_000L;
        Boolean forcedSuperOnLeave = false;
        Integer forcedSuperType = BossFactory.SUPER_BROLY;
        ScriptedBroly() { super(); }
        ScriptedBroly(int fixedMapId) { super(fixedMapId); }
        @Override protected long currentBossTimeMillis() { return now; }
        @Override protected long getTransformDelayMillis() { return 0L; }
        @Override protected boolean shouldTransformToSuperOnLeave(int hpMax) {
            return forcedSuperOnLeave != null ? forcedSuperOnLeave : super.shouldTransformToSuperOnLeave(hpMax);
        }
        @Override protected int selectSuperBrolyType() {
            return forcedSuperType != null ? forcedSuperType : super.selectSuperBrolyType();
        }
        void triggerTransform(int nextType, int inheritedHp) { applySuperBrolyTransform(nextType, inheritedHp); }
        void triggerAngryCheck() { brolyAngry(); }
        int hitForResetPoint(int damage, Player att) { return handleDamageForSpecialBoss(damage, att); }
        boolean notLastPhase() { return isNotLastTypeBoss(); }
        boolean announcesLocation() { return shouldAnnounceLocation(); }
        int restSeconds() { return secondTimeRestToNextTimeAppear; }
        void markJoined(long at) { lastTimeJoinMap = at; }
    }

    @Test public void worldBossAutoDespawnsAfterLifetimeAndSchedulesRespawnWhileOfflineBossDoesNot() {
        Zone arena = zone(0);
        ScriptedBroly superBoss = new ScriptedBroly(0);
        superBoss.now = 1_000_000L;
        superBoss.zone = arena;
        superBoss.triggerTransform(BossFactory.SUPER_BROLY, 4_000_000);
        superBoss.changeToAttack();
        Pet companion = superBoss.pet;
        assertNotNull(companion);
        assertSame(arena, companion.zone);

        superBoss.now = 1_000_000L + Boss.DEFAULT_LIVE_TIME_MS - 1;
        superBoss.update();
        assertNotNull(superBoss.zone);
        assertFalse(superBoss.isDie());

        superBoss.now = 1_000_000L + Boss.DEFAULT_LIVE_TIME_MS;
        superBoss.update();
        assertNull(superBoss.zone);
        assertNull(superBoss.pet);
        assertNull(companion.zone);
        assertTrue(superBoss.isDie());

        // Next update respawns into Broly while keeping 30-minute rest timer
        superBoss.update();
        assertEquals(BossFactory.BROLY, superBoss.bossType);
        assertEquals(1800, superBoss.restSeconds());

        // Offline map boss must not auto-despawn on world timer
        Map offlineMap = new Map(199, "Offline", (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[60][80], new int[]{0}, 1, true, 256, new ArrayList<>(), new ArrayList<>());
        offlineMap.npcs = new ArrayList<>();
        Manager.MAPS.add(offlineMap);
        ScriptedBroly offlineBoss = new ScriptedBroly(199);
        offlineBoss.now = 1_000_000L;
        offlineBoss.zone = offlineMap.zones.get(0);
        offlineBoss.markJoined(1_000_000L);
        offlineBoss.changeToAttack();
        offlineBoss.now = 1_000_000L + Boss.DEFAULT_LIVE_TIME_MS + 60_000L;
        offlineBoss.update();
        assertSame(offlineMap.zones.get(0), offlineBoss.zone);
        assertFalse(offlineBoss.isDie());
    }

    @Test public void brolyPinnedToMapSpreadsFiveInstancesAcrossDistinctRandomZonesAndOnlyAnnouncesSuperForm() {
        Map map = new Map(ConstMap.DAO_BULONG, "Dao Bulong", (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[60][80], new int[]{0}, 8, false, 256, new ArrayList<>(), new ArrayList<>());
        map.npcs = new ArrayList<>();
        Manager.MAPS.add(map);
        java.util.Set<Integer> usedZoneIds = new java.util.HashSet<>();
        for (int i = 0; i < BossFactory.BROLY_PER_MAP; i++) {
            ScriptedBroly broly = new ScriptedBroly(ConstMap.DAO_BULONG);
            assertFalse(broly.announcesLocation());
            broly.joinMap();
            assertNotNull(broly.zone);
            assertEquals(ConstMap.DAO_BULONG, broly.zone.map.mapId);
            assertTrue("Expected distinct zone for each Broly on same map", usedZoneIds.add(broly.zone.zoneId));
        }
        assertEquals(5, usedZoneIds.size());
        ScriptedBroly transformed = new ScriptedBroly(ConstMap.DAO_BULONG);
        transformed.zone = map.zones.get(0);
        transformed.triggerTransform(BossFactory.SUPER_BROLY, 3_000_000);
        assertTrue(transformed.announcesLocation());
    }

    @Test public void brolyTransformToSuperBrolyInheritsOfficialHpJoinsCompanionAndGrantsVipPet() {
        Zone arena = zone(0);
        ScriptedBroly boss = new ScriptedBroly();
        boss.zone = arena;
        boss.location.x = 200;
        boss.location.y = 200;

        assertEquals(5, Broly.getSuperSpawnRatePercent(100_000));
        assertEquals(20, Broly.getSuperSpawnRatePercent(500_000));
        assertEquals(50, Broly.getSuperSpawnRatePercent(1_000_000));
        assertEquals(100, Broly.getSuperSpawnRatePercent(1_500_000));

        assertEquals(10, Broly.getSuperSpawnRatePercent(100_000, true));
        assertEquals(40, Broly.getSuperSpawnRatePercent(500_000, true));
        assertEquals(80, Broly.getSuperSpawnRatePercent(1_000_000, true));
        assertEquals(100, Broly.getSuperSpawnRatePercent(1_500_000, true));
        assertEquals(20, Broly.getSuperBrolyRedRatePercent(false));
        assertEquals(30, Broly.getSuperBrolyRedRatePercent(true));

        long h1959 = ZonedDateTime.of(2026, 12, 4, 19, 59, 0, 0, Broly.VIETNAM_ZONE).toInstant().toEpochMilli();
        long h2000 = ZonedDateTime.of(2026, 12, 4, 20, 0, 0, 0, Broly.VIETNAM_ZONE).toInstant().toEpochMilli();
        long h0559 = ZonedDateTime.of(2026, 12, 5, 5, 59, 0, 0, Broly.VIETNAM_ZONE).toInstant().toEpochMilli();
        long h0600 = ZonedDateTime.of(2026, 12, 5, 6, 0, 0, 0, Broly.VIETNAM_ZONE).toInstant().toEpochMilli();
        assertFalse(Broly.isNightTime(h1959));
        assertTrue(Broly.isNightTime(h2000));
        assertTrue(Broly.isNightTime(h0559));
        assertFalse(Broly.isNightTime(h0600));

        boss.triggerTransform(BossFactory.SUPER_BROLY, 5_000_000);
        assertEquals(BossFactory.SUPER_BROLY, boss.bossType);
        assertEquals(5_000_000, boss.nPoint.hpMax);
        assertEquals(5_000_000, boss.nPoint.hp);
        assertEquals(5_000_000 / 25, boss.nPoint.dame);
        assertFalse(boss.notLastPhase());
        assertNotNull(boss.pet);
        assertSame(arena, boss.pet.zone);
        assertEquals(Pet.FOLLOW, boss.pet.status);
        assertEquals(Broly.SUPER_BROLY_PET_POWER, boss.pet.nPoint.power);

        Player winner = player(10, arena, null); winner.isBoss = false;
        boss.rewards(winner);
        assertNotNull(winner.pet);
        assertEquals(Broly.SUPER_BROLY_PET_POWER, winner.pet.nPoint.power);
    }

    @Test public void brolyLeaveAfterThirtyMinutesOrDeathTransformsOneToOneIntoSuperInAnotherRandomZone() {
        Map map = new Map(ConstMap.NAM_KAME, "Nam Kame", (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                new int[60][80], new int[]{0}, 6, false, 256, new ArrayList<>(), new ArrayList<>());
        map.npcs = new ArrayList<>();
        Manager.MAPS.add(map);

        int bossCountBefore = BossManager.BOSSES_IN_GAME.size();
        ScriptedBroly broly = new ScriptedBroly(ConstMap.NAM_KAME);
        broly.now = 1_000_000L;
        broly.startImmediately();
        broly.update(); // JUST_JOIN_MAP -> joins a random zone of NAM_KAME
        assertNotNull(broly.zone);
        int oldZoneId = broly.zone.zoneId;
        broly.nPoint.hpMax = 80_000; // untouched Broly (< 500k -> 5% rate)
        broly.forcedSuperOnLeave = true;
        broly.forcedSuperType = BossFactory.SUPER_BROLY;
        broly.changeToAttack();

        // Untouched for 30 minutes -> leaves map and transforms 1-to-1 into Super Broly
        broly.timeAppear = broly.TIME_RESEND_LOCATION;
        broly.now = 1_000_000L + Boss.DEFAULT_LIVE_TIME_MS;
        broly.update(); // expireAndDespawn() -> RESPAWN
        assertNull(broly.zone);
        broly.update(); // respawn() as SUPER_BROLY -> startImmediately() -> JUST_JOIN_MAP
        assertEquals(BossFactory.SUPER_BROLY, broly.bossType);
        assertEquals(0, broly.restSeconds());
        assertEquals(0, broly.timeAppear);
        assertTrue(broly.nPoint.hpMax >= Broly.MIN_SUPER_HP && broly.nPoint.hpMax <= Broly.MAX_HP);
        broly.update(); // JUST_JOIN_MAP -> joins another random zone of NAM_KAME with companion pet
        assertNotNull(broly.zone);
        assertEquals(ConstMap.NAM_KAME, broly.zone.map.mapId);
        assertNotEquals("Super Broly should spawn in a different zone when available", oldZoneId, broly.zone.zoneId);
        assertNotNull(broly.pet);
        assertSame(broly.zone, broly.pet.zone);
        assertEquals(Broly.SUPER_BROLY_PET_POWER, broly.pet.nPoint.power);
        // Strictly 1-to-1: no extra boss spawned in BossManager
        assertEquals(bossCountBefore + 1, BossManager.BOSSES_IN_GAME.size());

        // When this Super Broly expires after 30 min, it returns to normal Broly with 30-min rest
        broly.changeToAttack();
        broly.now += Boss.DEFAULT_LIVE_TIME_MS;
        broly.update(); // expireAndDespawn()
        broly.update(); // respawn() back to BROLY
        assertEquals(BossFactory.BROLY, broly.bossType);
        assertEquals(1800, broly.restSeconds());

        // Killed at >= 1.5M HP -> 100% Super Broly inheriting kicked HP in another random zone
        broly.forcedSuperOnLeave = null; // use real probability (100% at >= 1.5M)
        broly.forcedSuperType = BossFactory.SUPER_BROLY;
        broly.zone = map.zones.get(0);
        broly.nPoint.hpMax = 6_000_000;
        broly.die();
        broly.respawn();
        assertEquals(BossFactory.SUPER_BROLY, broly.bossType);
        assertEquals(6_000_000, broly.nPoint.hpMax);
        assertEquals(0, broly.restSeconds());
    }

    @Test public void brolyTransformToSuperBrolyRedJoinsCompanionAndGrantsFifteenMillionPet() {
        Zone arena = zone(0);
        ScriptedBroly boss = new ScriptedBroly();
        boss.zone = arena;
        boss.location.x = 250;
        boss.location.y = 200;

        boss.triggerTransform(BossFactory.SUPER_BROLY_RED, 8_000_000);
        assertEquals(BossFactory.SUPER_BROLY_RED, boss.bossType);
        assertEquals(BossData.SUPER_BROLY_RED.hp[0][0], boss.nPoint.hpMax);
        assertFalse(boss.notLastPhase());
        assertNotNull(boss.pet);
        assertSame(arena, boss.pet.zone);
        assertEquals(Pet.FOLLOW, boss.pet.status);
        assertEquals(Broly.SUPER_BROLY_RED_PET_POWER, boss.pet.nPoint.power);

        Player winner = player(11, arena, null); winner.isBoss = false;
        boss.rewards(winner);
        assertNotNull(winner.pet);
        assertEquals(Broly.SUPER_BROLY_RED_PET_POWER, winner.pet.nPoint.power);
    }

    @Test public void superBrolyDeathPreservesThirtyMinuteRestWhileNormalBrolyRespawnsImmediately() {
        Zone arena = zone(0);
        ScriptedBroly superBoss = new ScriptedBroly();
        superBoss.zone = arena;
        superBoss.triggerTransform(BossFactory.SUPER_BROLY, 3_000_000);
        superBoss.die();
        superBoss.respawn();
        assertEquals(BossFactory.BROLY, superBoss.bossType);
        assertEquals(1800, superBoss.restSeconds());

        ScriptedBroly redBoss = new ScriptedBroly();
        redBoss.zone = arena;
        redBoss.triggerTransform(BossFactory.SUPER_BROLY_RED, 3_000_000);
        redBoss.die();
        redBoss.respawn();
        assertEquals(BossFactory.BROLY, redBoss.bossType);
        assertEquals(1800, redBoss.restSeconds());

        ScriptedBroly normalBoss = new ScriptedBroly();
        normalBoss.zone = arena;
        normalBoss.nPoint.hpMax = 500_000;
        normalBoss.die();
        normalBoss.respawn();
        assertEquals(BossFactory.BROLY, normalBoss.bossType);
        assertEquals(0, normalBoss.restSeconds());
    }

    @Test public void brolyAngryTracksProximityPerPlayerWithoutFarPlayerResettingTimer() {
        Zone arena = zone(0);
        ScriptedBroly boss = new ScriptedBroly();
        boss.zone = arena;
        boss.location.x = 200;
        boss.location.y = 200;

        Player nearPlayer = player(1, arena, null); nearPlayer.isBoss = false;
        nearPlayer.location.x = 230; nearPlayer.location.y = 200;
        Player farPlayer = player(2, arena, null); farPlayer.isBoss = false;
        farPlayer.location.x = 700; farPlayer.location.y = 200;
        arena.addPlayer(nearPlayer);
        arena.addPlayer(farPlayer);

        boss.now = 10_000L;
        boss.triggerAngryCheck();
        assertNull(boss.getPlayerAttack());
        assertFalse(boss.effectSkill.isCharging);

        boss.now = 13_000L;
        boss.triggerAngryCheck();
        assertNull(boss.getPlayerAttack());
        assertFalse(boss.effectSkill.isCharging);

        boss.now = 15_000L;
        boss.triggerAngryCheck();
        assertSame(nearPlayer, boss.getPlayerAttack());
        assertFalse(boss.effectSkill.isCharging);
    }

    @Test public void leaderTimeoutCleansUpMinionsAndEvolvedChainTimeoutWakesRootWithoutAdvancing() throws Exception {
        Zone arena = zone(0);
        Field lastJoin = Boss.class.getDeclaredField("lastTimeJoinMap");
        lastJoin.setAccessible(true);

        Boss android20 = BossFactory.createBoss(BossFactory.ANDROID_20);
        Boss android19 = BossFactory.createBoss(BossFactory.ANDROID_19);
        android20.zone = arena;
        android19.zone = arena;
        arena.addPlayer(android20);
        arena.addPlayer(android19);
        android20.changeToAttack();
        lastJoin.setLong(android20, System.currentTimeMillis() - Boss.DEFAULT_LIVE_TIME_MS - 1_000L);
        android20.update();
        assertNull(android20.zone);
        assertNull(android19.zone);
        assertNull(BossManager.gI().getBossById(BossFactory.ANDROID_19));
        assertNotNull(BossManager.gI().getBossById(BossFactory.ANDROID_20));

        Boss fide1 = BossFactory.createBoss(BossFactory.FIDE_DAI_CA_1);
        fide1.setJustRestToFuture();
        long farFutureRest = fide1.lastTimeRest;
        Boss fide2 = BossFactory.createBoss(BossFactory.FIDE_DAI_CA_2);
        fide2.zone = arena;
        arena.addPlayer(fide2);
        fide2.changeToAttack();
        lastJoin.setLong(fide2, System.currentTimeMillis() - Boss.DEFAULT_LIVE_TIME_MS - 1_000L);
        fide2.update();
        assertNull(fide2.zone);
        assertNull(BossManager.gI().getBossById(BossFactory.FIDE_DAI_CA_2));
        assertNull(BossManager.gI().getBossById(BossFactory.FIDE_DAI_CA_3));
        assertTrue("Expected chain root Fide 1 to wake up from far-future rest", fide1.lastTimeRest < farFutureRest);
    }

    @Test public void brolyResetPointGrowsWithinFixedBoundsAndCapsAtSixteenMillion() {
        ScriptedBroly boss = new ScriptedBroly();
        boss.zone = zone(0);
        boss.nPoint.hpMax = 1_000_000;
        boss.nPoint.hp = 600_000;
        for (int i = 0; i < 40; i++) {
            boss.hitForResetPoint(1, null);
        }
        assertTrue("Expected mid-HP growth in [14%, 17%], got " + boss.nPoint.hpMax,
                boss.nPoint.hpMax >= 1_140_000 && boss.nPoint.hpMax <= 1_170_000);

        boss.nPoint.hpMax = 15_500_000;
        boss.nPoint.hp = 5_000_000;
        for (int i = 0; i < 40; i++) {
            boss.hitForResetPoint(1, null);
        }
        assertEquals(Broly.MAX_HP, boss.nPoint.hpMax);
        assertEquals(Broly.MAX_HP / 25, boss.nPoint.dame);
    }

    @Test public void brolyLoveGrantsNormalPetAtFifteenMillionPowerOnlyOnce() {
        SuperBroly boss = new LoveBoss(); Player winner = player(1, zone(0), null); winner.isBoss = false;
        boss.rewards(winner);
        assertNotNull(winner.pet); assertEquals(15_000_000, winner.pet.nPoint.power);
        assertFalse(winner.pet.isMabu); assertSame(winner, winner.pet.master);
        Pet granted = winner.pet; boss.rewards(winner); assertSame(granted, winner.pet);
        granted.nPoint.power = 20_000_000; boss.rewards(winner); assertEquals(20_000_000, winner.pet.nPoint.power);
    }

    @Test public void brolyLoveRejectsInvalidWinnersAndPetKillsKeepMastersExistingPet() {
        SuperBroly boss = new LoveBoss(); boss.rewards(null);
        Player otherBoss = player(2, zone(0), null); boss.rewards(otherBoss); assertNull(otherBoss.pet);
        Player master = player(1, zone(0), null); master.isBoss = false;
        Pet pet = new Pet(master); master.pet = pet;
        boss.zone = zone(0); boss.nPoint.hp = 1;
        assertEquals(1, boss.injured(pet, 100, true, false));
        assertTrue(boss.isDie()); assertSame(pet, master.pet); assertNull(pet.pet);
    }

    @Test public void bossListHidesNormalBrolyKeepsSuperBrolyPreventsYardratByteCollisionAndCapsAt127() {
        Zone arena = zone(0);
        // Normal Broly must be hidden
        ScriptedBroly normalBroly = new ScriptedBroly(0);
        normalBroly.zone = arena;

        // Super Broly whose low byte collides with TAP_SU_1 (-104) must STILL be visible
        ScriptedBroly superBroly = new ScriptedBroly(0);
        superBroly.zone = arena;
        superBroly.triggerTransform(BossFactory.SUPER_BROLY, 4_000_000);
        superBroly.id = -1_000_000_104L; // low byte == -104 (TAP_SU_1)
        assertFalse(BossFactory.isYar(superBroly.id));
        assertTrue(BossFactory.isYar(BossFactory.TAP_SU_1));

        // MabuWar boss must be excluded so event/dungeon bosses do not crowd out world bosses
        Boss mabuBoss = new nro.models.boss.mabu_war.Drabula_Tang1(114, 0);
        mabuBoss.zone = zone(114);

        // Add >130 extra non-Broly bosses to verify signed byte cap (127)
        for (int i = 0; i < 135; i++) {
            Boss extra = new SuperBroly();
            extra.id = -2_000_000 - i;
            extra.zone = (i < 5) ? arena : null;
        }

        List<Boss> visible = nro.services.Service.getVisibleBossesForList();
        assertEquals(Byte.MAX_VALUE, visible.size());
        assertFalse("Normal Broly should be hidden from boss list", visible.contains(normalBroly));
        assertFalse("MabuWar boss should be excluded from world boss list", visible.contains(mabuBoss));
        assertTrue("Super Broly must appear even if low byte collides with Yardrat id", visible.contains(superBroly));
        // Alive bosses appear before dead bosses
        assertNotNull(visible.get(0).zone);
    }

    @Test public void startImmediatelySpawnsBossOnFirstTickWithoutWaitingInitialRest() {
        LoveBoss boss = new LoveBoss();
        assertNull(boss.zone);
        boss.update(); // JUST_RESPAWN -> REST
        boss.update(); // still waiting 30-minute rest cooldown
        assertNull(boss.zone);

        boss.startImmediately();
        boss.update(); // JUST_JOIN_MAP -> joins immediately
        assertNotNull(boss.zone);
        assertSame(zone(0), boss.zone);
    }

    @Test public void brolyLoveCompanionFollowsAndIsRemovedBeforeNextSpawn() throws Exception {
        LoveBoss boss = new LoveBoss(); boss.joinMap(); Pet companion = boss.pet;
        assertNotNull(companion); assertSame(boss, companion.master); assertSame(boss.zone, companion.zone);
        assertEquals(Pet.FOLLOW, companion.status); assertEquals(15_000_000, companion.nPoint.power);
        boss.target(companion); assertNull(boss.getPlayerAttack()); assertNull(boss.getPlayerAttack());
        int x = boss.location.x < 500 ? 1000 : 100;
        nro.services.PlayerService.gI().playerMove(boss, x, boss.location.y);
        assertTrue(Math.abs(companion.location.x - boss.location.x) <= 100);
        Zone arena = boss.zone; boss.leaveMap();
        assertNull(boss.pet); assertNull(companion.master); assertNull(companion.zone);
        assertFalse(arena.getHumanoids().contains(companion));
        boss.respawn(); boss.joinMap(); assertNotSame(companion, boss.pet); assertSame(boss.zone, boss.pet.zone);
        Pet replacement = boss.pet; BossManager.gI().removeBoss(boss);
        assertNull(replacement.master); assertNull(replacement.zone); assertNull(boss.zone);
    }

    @Test public void brolyLoveTargetsOnlyVisibleLivingCombatants() throws Exception {
        LoveBoss boss = new LoveBoss(); boss.joinMap();
        Player winner = player(1, boss.zone, null); winner.isBoss = false; boss.zone.addPlayer(winner);
        Player hidden = player(2, boss.zone, null); hidden.isBoss = false; hidden.effectSkin.isVoHinh = true; boss.zone.addPlayer(hidden);
        Player dead = player(3, boss.zone, null); dead.isBoss = false; dead.nPoint.hp = 0; boss.zone.addPlayer(dead);
        assertSame(winner, boss.getPlayerAttack());
        boss.target(hidden); assertNull(boss.getPlayerAttack()); assertSame(winner, boss.getPlayerAttack());
        boss.target(dead); assertNull(boss.getPlayerAttack()); assertSame(winner, boss.getPlayerAttack());
    }

    @Test public void mabuEggFastHatchRequiresGoldAndCannotChargeTwice() {
        Player p = player(1, zone(0), null);
        nro.models.npc.specialnpc.MabuEgg.createMabuEgg(p);
        long duration = p.mabuEgg.timeDone; p.location.x = p.location.y = 0;
        nro.models.npc.Npc npc = nro.models.npc.NpcFactory.createNPC(0, 1, 0, 0, nro.consts.ConstNpc.QUA_TRUNG, 0);
        try {
            p.iDMark.setIndexMenu(nro.consts.ConstNpc.CAN_NOT_OPEN_EGG);
            p.inventory.gold = 999_999_999; npc.confirmMenu(p, 0);
            assertEquals(999_999_999, p.inventory.gold); assertEquals(duration, p.mabuEgg.timeDone);
            p.inventory.gold = 1_000_000_000; npc.confirmMenu(p, 0);
            assertEquals(0, p.inventory.gold); assertEquals(0, p.mabuEgg.getSecondDone());
            npc.confirmMenu(p, 0); assertEquals(0, p.inventory.gold);
            p.mabuEgg = null; npc.confirmMenu(p, 0); npc.openBaseMenu(p);
            assertEquals(0, p.inventory.gold);
        } finally { Manager.NPCS.remove(npc); }
    }

    @Test public void mabuEggOldConfirmationCannotOpenUnreadyEggOrMissingPet() {
        Player p = player(1, zone(0), null); p.location.x = p.location.y = 0;
        nro.models.npc.specialnpc.MabuEgg.createMabuEgg(p);
        nro.models.npc.specialnpc.MabuEgg egg = p.mabuEgg;
        Pet pet = new Pet(p); p.pet = pet; pet.nPoint.power = 1_500_000;
        nro.models.npc.Npc npc = nro.models.npc.NpcFactory.createNPC(0, 1, 0, 0, nro.consts.ConstNpc.QUA_TRUNG, 0);
        try {
            p.iDMark.setIndexMenu(nro.consts.ConstNpc.CONFIRM_OPEN_EGG); npc.confirmMenu(p, 0);
            assertSame(egg, p.mabuEgg); assertSame(pet, p.pet);
            egg.timeDone = 0; p.pet = null; npc.confirmMenu(p, 0);
            assertSame(egg, p.mabuEgg); assertNull(p.pet);
        } finally { Manager.NPCS.remove(npc); }
    }

    @Test public void mabuFloorRequiresCurrentMapPointsAndActiveHours() {
        MabuWar war = MabuWar.gI(); Player p = player(1, zone(114), null);
        assertFalse(war.canEnter(p, zone(115))); p.addPercentPowerPoint(20);
        assertTrue(war.canEnter(p, zone(115))); assertFalse(war.canEnter(p, zone(117)));
        p.zone = zone(115); assertTrue(war.canEnter(p, zone(117))); assertFalse(war.canEnter(p, zone(116)));
        p.zone = zone(27); assertFalse(war.canEnter(p, zone(120))); assertTrue(war.canEnter(p, zone(114)));
        MabuWar.TIME_CLOSE = System.currentTimeMillis() - 1; assertFalse(war.canEnter(p, zone(114)));
    }

    @Test public void defeatedMabuFinishesItsZoneAndLeavesBothBossRegistries() {
        MabuWar war = MabuWar.gI();
        nro.models.boss.mabu_war.Mabu_Tang6 boss = new nro.models.boss.mabu_war.Mabu_Tang6();
        boss.zone = zone(120); war.addBoss(boss); boss.nPoint.hp = 1;
        assertEquals(1, boss.injured(null, 100, true, false)); assertTrue(boss.isDie());
        boss.attack(); assertTrue(zone(120).finishMabuWar); assertNull(boss.zone);
        assertFalse(war.bosses.contains(boss)); assertFalse(BossManager.BOSSES_IN_GAME.contains(boss));
    }

    @Test public void hirudegarnRestoresHpForTwoTransformationsThenLeavesDead() {
        Mob seed = new Mob(); seed.tempId = nro.consts.ConstMob.HIRUDEGARN; seed.point.setHpFull(1000);
        nro.models.mob.Hirudegarn boss = new nro.models.mob.Hirudegarn(seed); boss.zone = zone(0);
        for (int phase = 1; phase <= 3; phase++) {
            boss.point.hp = 0; boss.transform(); assertEquals(phase, boss.getSys());
            if (phase < 3) { assertFalse(boss.isDie()); assertEquals(1000, boss.point.hp); }
        }
        assertTrue(boss.isDie()); assertEquals(-1000, boss.location.x); assertEquals(-1000, boss.location.y);
    }

    @Test public void mabuOldMenuWithoutPointsDoesNotTeleportOrGrantRuby() {
        Player p = player(1, zone(114), null); p.sendMenuGotoNextFloorMabuWar = true;
        MabuWar.gI().advanceFloor(p); assertSame(zone(114), p.zone); assertEquals(0, p.inventory.ruby);
        p.zone = zone(27); p.addPercentPowerPoint(20); MabuWar.gI().advanceFloor(p);
        assertSame(zone(27), p.zone); assertEquals(20, p.getPercentPowerPont());
    }

    @Test public void mabuSuccessfulAdvanceConsumesPointsAndReplayCannotAdvanceAgain() {
        Player p = player(1, zone(114), null); p.sendMenuGotoNextFloorMabuWar = true;
        p.addPercentPowerPoint(20); MabuWar.gI().advanceFloor(p);
        assertSame(zone(115), p.zone); assertEquals(0, p.getPercentPowerPont());
        assertFalse(p.sendMenuGotoNextFloorMabuWar);
        int ruby = p.inventory.ruby; MabuWar.gI().advanceFloor(p);
        assertSame(zone(115), p.zone); assertEquals(ruby, p.inventory.ruby);
    }

    @Test public void osinNpcAcceptsPercentEnergyAndConsumesItOnlyAfterMoving() {
        Player p=player(1,zone(114),null);p.cFlag=9;p.location.x=200;p.location.y=300;
        p.addPercentPowerPoint(20);
        Npc osin=NpcFactory.createNPC(114,15,200,300,44,0);
        try {
            osin.openBaseMenu(p);osin.confirmMenu(p,1);
            assertSame(zone(115),p.zone);assertEquals(0,p.getPercentPowerPont());
            osin.confirmMenu(p,1);assertSame(zone(115),p.zone);
        } finally {Manager.NPCS.remove(osin);}
    }

    @Test public void drabulaRetreatCountsOnceWithoutRequiringALethalHit() {
        Player p=player(1,zone(119),null);p.isBoss=false;p.loaded=true;
        var task=new nro.models.task.TaskMain();task.id=30;task.index=5;
        for(int i=0;i<8;i++) {var step=new nro.models.task.SubTaskMain();step.maxCount=10;task.subTasks.add(step);}
        p.playerTask.taskMain=task;
        var skill=new nro.models.skill.Skill();skill.template=new nro.models.skill.SkillTemplate();skill.template.id=0;
        p.playerSkill.skillSelect=skill;
        var boss=new nro.models.boss.mabu_war.Drabula_Tang5(119,0);
        boss.zone=zone(119);boss.nPoint.hpMax=boss.nPoint.hpg=1000;boss.nPoint.hp=400;
        boss.injured(p,10,true,false);
        assertFalse(boss.isDie());assertNull(boss.zone);
        assertEquals(1,task.subTasks.get(5).count);
        nro.services.TaskService.gI().checkDoneTaskKillBoss(p,boss);
        assertEquals(1,task.subTasks.get(5).count);
    }

    @Test public void secondContestedTournamentWinCreditsQuestButFirstRoundDoesNot() {
        var savedTasks=new ArrayList<>(Manager.TASKS);
        try {
            Manager.TASKS.clear();
            var template=new nro.models.task.TaskMain();template.id=18;template.name="fixture";template.detail="";
            for(int i=0;i<3;i++) {
                var step=new nro.models.task.SubTaskMain();step.name="fixture";step.notify="";
                step.maxCount=1;step.mapId=-1;step.npcId=-1;template.subTasks.add(step);
            }
            Manager.TASKS.add(template);
            for(int i=1;i<=4;i++) {
                Player p=entrant(i);p.loaded=true;p.isBoss=false;p.playerTask.taskMain=new nro.models.task.TaskMain(template);
                p.playerTask.taskMain.index=1;
            }
            tournament.update(start);
            var active=new ArrayList<>(DaiHoiVoThuatManager.gI().lstIDPlayers2);
            online.get(active.get(1)).nPoint.hp=0;online.get(active.get(3)).nPoint.hp=0;
            tournament.update(start+6000);
            Player winner=online.get(active.get(0));assertEquals(1,winner.playerTask.taskMain.index);
            tournament.update(start+130000);
            for(Player p:online.values())if(p!=winner&&p.zone==winner.zone)p.nPoint.hp=0;
            tournament.update(start+136000);
            assertEquals(2,winner.playerTask.taskMain.index);
        } finally {Manager.TASKS.clear();Manager.TASKS.addAll(savedTasks);}
    }

    @Test public void mabuSpawnIsQueuedOnceAndClosingCancelsIt() throws Exception {
        MabuWar war = MabuWar.gI(); Zone zone = zone(120); zone.percentMabuEgg = 100;
        war.initMabu(zone); war.initMabu(zone); assertEquals(1, pending(war).size());
        assertFalse(zone.initBossMabu);
        MabuWar.TIME_CLOSE = System.currentTimeMillis() - 1; war.updateEvent();
        assertTrue(pending(war).isEmpty()); assertTrue(war.clearBoss);
    }

    @Test public void mabuPendingBossSpawnsOnlyOnceInItsOwnZone() throws Exception {
        MabuWar war = MabuWar.gI(); Zone zone = zone(120); zone.percentMabuEgg = 100;
        pending(war).put(zone, System.currentTimeMillis() - 1);
        war.updateEvent(); assertTrue(zone.initBossMabu); assertEquals(1, war.bosses.size());
        assertSame(zone, war.bosses.get(0).zone);
        war.initMabu(zone); war.updateEvent(); assertEquals(1, war.bosses.size());
    }

    @Test public void mabuNewDateResetsEveryZoneAndPendingSpawn() throws Exception {
        MabuWar war = MabuWar.gI(); Zone zone = zone(120);
        zone.finishMabuWar = zone.initBossMabu = true; zone.percentMabuEgg = 100;
        pending(war).put(zone, 1L);
        Method clock = MabuWar.class.getDeclaredMethod("setTime", long.class); clock.setAccessible(true);
        clock.invoke(war, System.currentTimeMillis() + TimeUnit.DAYS.toMillis(7));
        assertFalse(zone.finishMabuWar); assertFalse(zone.initBossMabu); assertEquals(0, zone.percentMabuEgg);
        assertTrue(pending(war).isEmpty()); assertFalse(war.initBoss); assertFalse(war.clearBoss);
    }

    @Test public void treasureMapRegistersEachInstanceZoneExactlyOnce() {
        List<Integer> before = BanDoKhoBau.BAN_DO_KHO_BAUS.stream().map(d -> d.zones.size()).toList();
        Map map = new Map(135, "treasure", (byte)0, (byte)0, (byte)0, (byte)0, ConstMap.MAP_BAN_DO_KHO_BAU,
                new int[60][80], new int[]{0}, 1, false, 50, new ArrayList<>(), new ArrayList<>());
        for (int i = 0; i < BanDoKhoBau.MAX_AVAILABLE; i++) {
            assertEquals((int)before.get(i) + 1, BanDoKhoBau.BAN_DO_KHO_BAUS.get(i).zones.size());
            assertSame(map.zones.get(i), BanDoKhoBau.BAN_DO_KHO_BAUS.get(i).zones.get(before.get(i)));
        }
    }

    @Test public void directZoneChangeCannotEnterAnotherClansInstance() {
        Clan clan = new Clan(); Player p = player(1, zone(27), clan); p.isBoss = false;
        DoanhTrai owned = new DoanhTrai(0); owned.clan = clan; owned.isOpened = true; owned.zones.add(zone(53)); clan.doanhTrai = owned;
        assertSame(zone(53), ChangeMapService.gI().checkMapCanJoin(p, zone(53)));
        Zone foreign = new Zone(zone(53).map, 1, 50);
        assertNull(ChangeMapService.gI().checkMapCanJoin(p, foreign));
        owned.isOpened = false; assertNull(ChangeMapService.gI().checkMapCanJoin(p, zone(53)));
        assertNull(ChangeMapService.gI().checkMapCanJoin(p, null));
        assertNull(MapService.gI().getMapCanJoin(p, 9999));
    }

    @Test public void gasWithoutTicketOrTreasureBelowPowerCannotOpen() {
        Clan clan = new Clan(); Player p = player(1, zone(27), clan); p.nPoint.power = 2000000000L;
        KhiGasHuyDietService.gI().openKhiGas(p, (byte)1); assertNull(clan.khiGas);
        p.inventory.itemsBag.add(ItemService.gI().createLegacyItem((short)611));
        p.nPoint.power = 1; BanDoKhoBauService.gI().openBanDoKhoBau(p, (byte)1);
        assertNull(clan.banDoKhoBau); assertEquals(1, p.inventory.itemsBag.get(0).quantity);
    }

    @Test public void dojoCannotOpenFromStaleMenuWithoutClanSizeOrTeam() {
        Clan clan = new Clan(); Player p = player(1, zone(27), clan);
        DoanhTraiService.gI().openDoanhTrai(p); assertNull(clan.doanhTrai);
        for (int i = 0; i < 5; i++) clan.members.add(new ClanMember());
        p.clanMember = new ClanMember(); p.clanMember.joinTime = (int)(System.currentTimeMillis() / 1000 - 3 * 86400);
        DoanhTraiService.gI().openDoanhTrai(p); assertNull(clan.doanhTrai);
    }

    @Test public void clearingInstanceItemsInvalidatesOldPickupReferences() {
        Zone zone = zone(53); ItemMap old = new ItemMap(zone, 16, 1, 20, 20, -1);
        zone.clearItems(); assertTrue(old.isPickedUp); assertNull(zone.getItemMapByItemMapId(old.itemMapId));
        assertTrue(zone.getItemMapsForPlayer(player(1, zone, null)).isEmpty());
    }

    @Test public void doanhTraiBallsLastFiveMinutesAndNormalExpiryDoesNotThrow() {
        Zone zone = zone(53); ItemMap ball = new ItemMap(zone, 16, 1, 20, 20, -1);
        ball.isDoanhTraiBall = true; ball.createTime = System.currentTimeMillis() - 60000;
        ball.update(); assertSame(ball, zone.getItemMapByItemMapId(ball.itemMapId));
        ball.createTime = System.currentTimeMillis() - 300001; ball.update();
        assertNull(zone.getItemMapByItemMapId(ball.itemMapId));
        ItemMap ordinary = new ItemMap(zone, 16, 1, 20, 20, -1);
        ordinary.createTime = System.currentTimeMillis() - 30000; ordinary.update();
        assertNull(zone.getItemMapByItemMapId(ordinary.itemMapId));
    }

    @Test public void gasScalingAlwaysUsesBaseHpAndCannotCompoundAcrossRuns() {
        Mob mob = new Mob(); mob.level = 10; mob.point.setHpFull(1000000);
        MobService.gI().initMobKhiGas(mob, (byte)2); assertEquals(20000000, mob.point.maxHp);
        MobService.gI().initMobKhiGas(mob, (byte)2); assertEquals(20000000, mob.point.maxHp);
        MobService.gI().initMobKhiGas(mob, (byte)1); assertEquals(10000000, mob.point.maxHp);
        mob = new Mob(); mob.level = 1; mob.point.setHpFull(100000000);
        MobService.gI().initMobKhiGas(mob, (byte)110); assertEquals(Integer.MAX_VALUE, mob.point.maxHp);
    }

    @Test public void treasureEliteScalingCannotOverflow() {
        Mob mob = new Mob(); mob.level = 9; mob.tempId = 71;
        MobService.gI().initMobBanDoKhoBau(mob, (byte)110);
        assertEquals(Integer.MAX_VALUE, mob.point.maxHp); assertTrue(mob.point.dame > 0);
    }

    @Test public void clanMobDifficultyCanDecreaseWhenInstanceIsReused() {
        Clan clan = new Clan(); Player p = player(1, zone(27), clan);
        ClanMember member = new ClanMember(); member.id = 1; clan.members.add(member); clan.membersInGame.add(p);
        Mob mob = new Mob(); p.nPoint.dame = 2000000000; p.nPoint.hpMax = 2000000000;
        MobService.gI().initMobDoanhTrai(mob, clan); assertEquals(Integer.MAX_VALUE, mob.point.maxHp);
        p.nPoint.dame = 10; p.nPoint.hpMax = 100;
        MobService.gI().initMobDoanhTrai(mob, clan);
        assertEquals(100, mob.point.maxHp); assertEquals(100, mob.point.hp); assertEquals(2, mob.point.dame);
    }

    @Test public void barrackScalingUsesLongPlayerStatsAndCapsMonsterHp() {
        Barrack barrack = new Barrack(zone(53).map, 0, 50);
        Mob mob = new Mob(); mob.point.setHpFull(1000); mob.point.setHP(1000); barrack.addMob(mob);
        Player boss = player(2, barrack, null); barrack.addPlayer(boss);
        Player p = player(1, barrack, null); p.isBoss = false; p.nPoint.dame = Integer.MAX_VALUE;
        barrack.addPlayer(p);
        assertEquals(Integer.MAX_VALUE, mob.point.hp); assertEquals(Integer.MAX_VALUE, boss.nPoint.hpMax);
    }

    @Test public void highHpMobDamageAndPotentialRemainPositiveAndHpCanRecover() throws Exception {
        Mob mob = new Mob(); mob.point.setHpFull(Integer.MAX_VALUE); mob.pDame = 100; mob.pTiemNang = 100;
        for (int i = 0; i < 100; i++) assertTrue(mob.point.getDameAttack() > 0);
        mob.setTiemNang(); assertTrue((long)field(mob, "maxTiemNang") > 1000000000L);
        mob.point.setHP(-1); assertEquals(0, mob.point.getHP());
        mob.point.hp = -1; mob.point.setHP(100); assertEquals(100, mob.point.getHP());
    }

    @Test public void doanhTraiCompletionChecksBossesAndIsIdempotent() {
        Clan clan = new Clan(); DoanhTrai dt = new DoanhTrai(0); dt.clan = clan; dt.isOpened = true; clan.doanhTrai = dt;
        dt.zones.add(zone(57)); dt.zones.add(zone(53)); Player p = player(1, zone(57), clan);
        BossDoanhTrai boss = new BossDoanhTrai(-900001, BossData.builder().name("fixture")
                .typeHp(Boss.HP_NORMAL).typeDame(Boss.DAME_NORMAL).hp(new int[][]{{100}}).dame(1)
                .outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build(), dt) {};
        dt.bosses.add(boss);
        assertFalse(dt.complete(p)); boss.nPoint.hp = 0;
        assertTrue(dt.complete(p)); assertFalse(dt.complete(p));
        assertEquals(1, zone(53).getItemMapsForPlayer(p).size());
    }

    @Test public void closedInstancesRemoveDropsBossesAndClanReferences() throws Exception {
        Clan clan = new Clan(); DoanhTrai dt = new DoanhTrai(0); dt.clan = clan; dt.isOpened = true; clan.doanhTrai = dt;
        dt.zones.add(zone(53)); new ItemMap(zone(53), 16, 1, 20, 20, -1);
        invoke(dt, "finish"); invoke(dt, "finish");
        assertNull(clan.doanhTrai); assertTrue(clan.haveGoneDoanhTrai); assertFalse(dt.isOpened);
        assertTrue(zone(53).getItemMapsForPlayer(player(1, zone(53), clan)).isEmpty());
        BanDoKhoBau treasure = new BanDoKhoBau(0); treasure.clan = clan; treasure.isOpened = true; clan.banDoKhoBau = treasure;
        treasure.doneBDKB_byAdmin(); treasure.doneBDKB_byAdmin(); assertNull(clan.banDoKhoBau);
        KhiGas gas = new KhiGas(0); gas.clan = clan; gas.isOpened = true; clan.khiGas = gas;
        gas.doneKG_byAdmin(); gas.doneKG_byAdmin(); assertNull(clan.khiGas);
    }

    @Test public void reusedDoanhTraiClearsCompletionAndTimerFlags() throws Exception {
        DoanhTrai dt = new DoanhTrai(0); dt.clan = new Clan(); dt.isHaveDoneDoanhTrai = true;
        dt.doneSendTextAgain = true; dt.lastTimeDoneDoanhTrai = 1;
        invoke(dt, "resetDoanhTrai");
        assertFalse(dt.isHaveDoneDoanhTrai); assertFalse(dt.doneSendTextAgain); assertEquals(0, dt.lastTimeDoneDoanhTrai);
        assertEquals(8, dt.bosses.size());
    }

    @Test public void snakeRoadAtMaximumLevelNeverOverflowsHp() {
        SnakeRoad road = new SnakeRoad(110);
        assertEquals(7, road.getBosses().size());
        assertEquals(Integer.MAX_VALUE, road.getBoss(5).nPoint.hpMax);
        assertEquals(Integer.MAX_VALUE, road.getBoss(6).nPoint.hpMax);
        Mob mob = new Mob(); mob.point.setHpFull(100000000); mob.point.setHP(100000000);
        ((ZSnakeRoad)road.find(ConstMap.HOANG_MAC)).initMob(mob);
        assertEquals(Integer.MAX_VALUE, mob.point.getHpFull()); assertEquals(Integer.MAX_VALUE, mob.point.getHP());
        road.close(); assertTrue(road.getBosses().isEmpty());
    }

    @Test public void privateSnakeZoneRejectsForeignClansAndClosedDungeons() {
        SnakeRoad road = new SnakeRoad(1); Clan owner = new Clan(); owner.snakeRoad = road;
        Player p = player(1, zone(27), owner); p.isBoss = false;
        ZDungeon zone = road.find(ConstMap.CON_DUONG_RAN_DOC_143);
        assertSame(zone, ChangeMapService.gI().checkMapCanJoin(p, zone));
        assertNull(ChangeMapService.gI().checkMapCanJoin(p, road.find(ConstMap.HOANG_MAC)));
        p.clan = new Clan(); assertNull(ChangeMapService.gI().checkMapCanJoin(p, zone));
        p.clan = owner; road.close(); assertNull(ChangeMapService.gI().checkMapCanJoin(p, zone));
    }

    @Test public void dungeonTimeoutUsesElapsedTimeAndRemovesEveryPrivateZone() throws Exception {
        SnakeRoad road = new SnakeRoad(1); List<ZDungeon> zones = new ArrayList<>(road.getZones());
        Field expiry = Dungeon.class.getDeclaredField("expiresAt"); expiry.setAccessible(true); long end = expiry.getLong(road);
        road.update(end - 1); assertFalse(road.isClosed());
        road.update(end); assertTrue(road.isClosed()); assertTrue(road.getBosses().isEmpty());
        for (ZDungeon zone : zones) assertFalse(zone.map.zones.contains(zone));
        road.update(end + 5000); assertTrue(road.isClosed());
    }

    @Test public void dailyLimitsReopenOnlyClosedRunsFromPreviousDates() {
        Clan clan = new Clan(); long now = System.currentTimeMillis();
        clan.timeOpenDoanhTrai = now; clan.haveGoneDoanhTrai = true;
        clan.snakeRoad = new SnakeRoad(1); clan.snakeRoad.close();
        clan.refreshDungeonDailyLimits(now); assertTrue(clan.haveGoneDoanhTrai); assertNotNull(clan.snakeRoad);
        clan.refreshDungeonDailyLimits(now + TimeUnit.DAYS.toMillis(1));
        assertFalse(clan.haveGoneDoanhTrai); assertNull(clan.snakeRoad);
    }

    @Test(expected = IllegalArgumentException.class) public void snakeRoadRejectsInvalidLevel() { new SnakeRoad(0); }
    @Test public void mabuAdvanceCancelsTradeBeforeTakingThePlayerLock() {
        Player p=player(1,zone(114),null),other=player(2,zone(114),null);
        p.sendMenuGotoNextFloorMabuWar=true;p.addPercentPowerPoint(20);
        int[] cancellations={0};
        var trade=new nro.services.func.Trade(p,other) {
            @Override public synchronized void cancelTrade() {
                assertFalse("Taking trade lock while holding player lock can deadlock settlement",Thread.holdsLock(p));
                cancellations[0]++;super.cancelTrade();
            }
        };
        try { MabuWar.gI().advanceFloor(p);assertEquals(1,cancellations[0]);assertSame(zone(115),p.zone); }
        finally { trade.dispose(); }
    }

    @Test public void hourRolloverCancelsLiveMatchesWithoutAwardingForfeitRewards() {
        for(int id=1;id<=4;id++)entrant(id);
        tournament.update(start);assertEquals(4,DaiHoiVoThuatManager.gI().lstIDPlayers2.size());
        tournament.update(registration+TimeUnit.HOURS.toMillis(1));
        for(Player player:online.values()) {
            assertEquals(52,player.zone.map.mapId);assertEquals(998,player.inventory.gem);
            assertFalse(player.lockPK);assertNull(player._friendGiaoDich);
        }
        assertTrue(DaiHoiVoThuatManager.gI().lstIDPlayers.isEmpty());
        assertTrue(DaiHoiVoThuatManager.gI().lstIDPlayers2.isEmpty());
    }

    @Test public void dungeonUpdateDoesNotBlockRegistrationBehindGameplayCallbacks() throws Exception {
        DungeonManager manager=new DungeonManager();var callback=new CountDownLatch(1);var release=new CountDownLatch(1);
        Dungeon blocked=new Dungeon(1) {
            @Override protected void init(){}
            @Override public void finish(){}
            @Override public void join(Player player){}
            @Override public void update(){callback.countDown();try{assertTrue(release.await(10,TimeUnit.SECONDS));}catch(InterruptedException error){Thread.currentThread().interrupt();throw new AssertionError(error);}}
        };
        Dungeon added=new Dungeon(1){@Override protected void init(){} @Override public void finish(){} @Override public void join(Player player){}};
        manager.addDungeon(blocked);var pool=Executors.newFixedThreadPool(2);
        try {
            var update=pool.submit(manager::update);assertTrue(callback.await(5,TimeUnit.SECONDS));
            var register=pool.submit(()->manager.addDungeon(added));register.get(2,TimeUnit.SECONDS);
            assertSame(added,manager.find(added.getId()));release.countDown();update.get(5,TimeUnit.SECONDS);
        } finally {release.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));manager.shutdown();}
    }
    private static void runTogether(Runnable... actions) throws Exception {
        var pool=Executors.newFixedThreadPool(actions.length);var gate=new CountDownLatch(1);
        try {
            List<java.util.concurrent.Future<?>> tasks=new ArrayList<>();
            for(Runnable action:actions)tasks.add(pool.submit(()->{gate.await();action.run();return null;}));
            gate.countDown();for(var task:tasks)task.get(10,TimeUnit.SECONDS);
        } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }

    @Test public void treasureAndGasCannotLoseTicketsBeforeOpeningWhenBagRefreshFails() {
        Clan owner=new Clan();Player p=player(1,zone(27),owner);p.nPoint.power=Long.MAX_VALUE;
        p.nPoint=new nro.models.player.NPoint(p){@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("Synthetic dungeon refresh failure");}};
        p.nPoint.hp=100;p.nPoint.power=Long.MAX_VALUE;
        p.inventory.itemsBag.add(ItemService.gI().createLegacyItem((short)611,2));
        BanDoKhoBau oldTreasure=BanDoKhoBau.BAN_DO_KHO_BAUS.get(0);KhiGas oldGas=KhiGas.KHI_GAS.get(0);
        BanDoKhoBau treasure=new BanDoKhoBau(0){@Override public synchronized void openBanDoKhoBau(Player opener,Clan clan,byte level){isOpened=true;this.clan=clan;clan.banDoKhoBau=this;}};
        KhiGas gas=new KhiGas(0){@Override public void openKhiGasHuyDiet(Player opener,Clan clan,byte level){isOpened=true;this.clan=clan;clan.khiGas=this;}};
        BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,treasure);KhiGas.KHI_GAS.set(0,gas);
        try {
            assertThrows(IllegalStateException.class,()->BanDoKhoBauService.gI().openBanDoKhoBau(p,(byte)1));
            assertSame(treasure,owner.banDoKhoBau);assertEquals(1,p.inventory.itemsBag.get(0).quantity);
            assertThrows(IllegalStateException.class,()->KhiGasHuyDietService.gI().openKhiGas(p,(byte)1));
            assertSame(gas,owner.khiGas);assertFalse(p.inventory.itemsBag.get(0).isNotNullItem());
        } finally {BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,oldTreasure);KhiGas.KHI_GAS.set(0,oldGas);}
    }

    @Test public void simultaneousClanDungeonRequestsOpenAndSpendOnlyOnce() throws Exception {
        Clan owner=new Clan();List<Player> members=new ArrayList<>();
        for(int id=1;id<=5;id++) {
            Player p=player(id,zone(27),owner);p.location.x=1400;p.nPoint.power=Long.MAX_VALUE;
            p.clanMember=new ClanMember();p.clanMember.joinTime=(int)(System.currentTimeMillis()/1000-3*86400);
            owner.members.add(p.clanMember);zone(27).getPlayers().add(p);p.inventory.itemsBag.add(ItemService.gI().createLegacyItem((short)611,2));members.add(p);
        }
        var opens=new java.util.concurrent.atomic.AtomicInteger();
        DoanhTrai oldDojo=DoanhTrai.DOANH_TRAIS.get(0);BanDoKhoBau oldTreasure=BanDoKhoBau.BAN_DO_KHO_BAUS.get(0);KhiGas oldGas=KhiGas.KHI_GAS.get(0);
        DoanhTrai dojo=new DoanhTrai(0){@Override public synchronized void openDoanhTrai(Player p,Clan clan){opens.incrementAndGet();isOpened=true;this.clan=clan;clan.doanhTrai=this;}};
        BanDoKhoBau treasure=new BanDoKhoBau(0){@Override public synchronized void openBanDoKhoBau(Player p,Clan clan,byte level){opens.incrementAndGet();isOpened=true;this.clan=clan;clan.banDoKhoBau=this;}};
        KhiGas gas=new KhiGas(0){@Override public void openKhiGasHuyDiet(Player p,Clan clan,byte level){opens.incrementAndGet();isOpened=true;this.clan=clan;clan.khiGas=this;}};
        DoanhTrai.DOANH_TRAIS.set(0,dojo);BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,treasure);KhiGas.KHI_GAS.set(0,gas);
        try {
            runTogether(members.stream().<Runnable>map(p->()->DoanhTraiService.gI().openDoanhTrai(p)).toArray(Runnable[]::new));assertSame(dojo,owner.doanhTrai);
            runTogether(members.stream().<Runnable>map(p->()->BanDoKhoBauService.gI().openBanDoKhoBau(p,(byte)1)).toArray(Runnable[]::new));assertSame(treasure,owner.banDoKhoBau);
            runTogether(members.stream().<Runnable>map(p->()->KhiGasHuyDietService.gI().openKhiGas(p,(byte)1)).toArray(Runnable[]::new));assertSame(gas,owner.khiGas);
            assertEquals(3,opens.get());
            assertEquals(8,members.stream().flatMap(p->p.inventory.itemsBag.stream()).filter(Item::isNotNullItem).mapToInt(it->it.quantity).sum());
        } finally {DoanhTrai.DOANH_TRAIS.set(0,oldDojo);BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,oldTreasure);KhiGas.KHI_GAS.set(0,oldGas);}
    }

    @Test public void concurrentCompletionAndExpiryDoNotDuplicateDungeonRewards() throws Exception {
        Clan owner=new Clan();DoanhTrai dojo=new DoanhTrai(0);dojo.clan=owner;dojo.isOpened=true;owner.doanhTrai=dojo;
        for(int id:new int[]{53,58,59,60,61,62,55,57}) {if(MapService.gI().getMapById(id)==null)map(id);dojo.zones.add(zone(id));}
        Player p=player(1,zone(57),owner);
        runTogether(()->dojo.complete(p),()->dojo.complete(p),()->dojo.complete(p),()->dojo.complete(p));
        assertTrue(dojo.isHaveDoneDoanhTrai);
        assertEquals(7,dojo.zones.stream().mapToInt(z->z.getItemMapsForPlayer(p).size()).sum());
        dojo.lastTimeDoneDoanhTrai=1;runTogether(dojo::update,dojo::update,dojo::update,dojo::update);
        assertFalse(dojo.isOpened);assertNull(owner.doanhTrai);
        BanDoKhoBau treasure=new BanDoKhoBau(0);treasure.clan=owner;treasure.isOpened=true;owner.banDoKhoBau=treasure;
        KhiGas gas=new KhiGas(0);gas.clan=owner;gas.isOpened=true;owner.khiGas=gas;
        runTogether(treasure::doneBDKB_byAdmin,treasure::doneBDKB_byAdmin,gas::doneKG_byAdmin,gas::doneKG_byAdmin);
        assertNull(owner.banDoKhoBau);assertNull(owner.khiGas);assertFalse(treasure.isOpened);assertFalse(gas.isOpened);
        SnakeRoad road=new SnakeRoad(1);owner.snakeRoad=road;List<ZDungeon> zones=new ArrayList<>(road.getZones());
        runTogether(road::finish,road::close,road::finish,road::close);
        assertTrue(road.isClosed());assertTrue(road.getBosses().isEmpty());
        for(ZDungeon zone:zones)assertFalse(zone.map.zones.contains(zone));
    }

    @Test public void simultaneousMabuFloorRequestsSpendAndRewardOnlyOnce() throws Exception {
        Player p=player(1,zone(114),null);p.addPercentPowerPoint(20);p.sendMenuGotoNextFloorMabuWar=true;
        int before=p.inventory.ruby;MabuWar war=MabuWar.gI();
        runTogether(()->war.advanceFloor(p),()->war.advanceFloor(p),()->war.advanceFloor(p),()->war.advanceFloor(p));
        assertEquals(115,p.zone.map.mapId);assertTrue(p.inventory.ruby>=before && p.inventory.ruby<=before+1);
        assertEquals(0,p.getPercentPowerPont());assertFalse(p.sendMenuGotoNextFloorMabuWar);
    }

    @Test public void oneTicketCannotOpenTreasureAndGasAtTheSameTime() throws Exception {
        Clan owner=new Clan();Player p=player(1,zone(27),owner);p.nPoint.power=Long.MAX_VALUE;
        p.inventory.itemsBag.add(ItemService.gI().createLegacyItem((short)611,1));var opens=new java.util.concurrent.atomic.AtomicInteger();
        BanDoKhoBau oldTreasure=BanDoKhoBau.BAN_DO_KHO_BAUS.get(0);KhiGas oldGas=KhiGas.KHI_GAS.get(0);
        BanDoKhoBau treasure=new BanDoKhoBau(0){@Override public synchronized void openBanDoKhoBau(Player opener,Clan clan,byte level){opens.incrementAndGet();isOpened=true;clan.banDoKhoBau=this;}};
        KhiGas gas=new KhiGas(0){@Override public void openKhiGasHuyDiet(Player opener,Clan clan,byte level){opens.incrementAndGet();isOpened=true;clan.khiGas=this;}};
        BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,treasure);KhiGas.KHI_GAS.set(0,gas);
        var error=new java.util.concurrent.atomic.AtomicReference<Throwable>();
        Thread a=new Thread(()->{try{BanDoKhoBauService.gI().openBanDoKhoBau(p,(byte)1);}catch(Throwable failure){error.compareAndSet(null,failure);}},"test-treasure-entry");
        Thread b=new Thread(()->{try{KhiGasHuyDietService.gI().openKhiGas(p,(byte)1);}catch(Throwable failure){error.compareAndSet(null,failure);}},"test-gas-entry");
        try {
            synchronized(p) {
                a.start();b.start();long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
                while((a.getState()!=Thread.State.BLOCKED || b.getState()!=Thread.State.BLOCKED) && System.nanoTime()<deadline)Thread.sleep(1);
                assertEquals(Thread.State.BLOCKED,a.getState());assertEquals(Thread.State.BLOCKED,b.getState());
            }
            a.join(5000);b.join(5000);assertFalse(a.isAlive());assertFalse(b.isAlive());
            if(error.get()!=null)throw new AssertionError(error.get());
            assertEquals(1,opens.get());assertFalse(p.inventory.itemsBag.get(0).isNotNullItem());
        } finally {a.join(5000);b.join(5000);BanDoKhoBau.BAN_DO_KHO_BAUS.set(0,oldTreasure);KhiGas.KHI_GAS.set(0,oldGas);}
    }

}
