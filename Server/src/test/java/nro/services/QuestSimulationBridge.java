package nro.services;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import nro.consts.ConstTask;
import nro.models.item.*;
import nro.models.mob.*;
import nro.models.npc.Npc;
import nro.models.npc.NpcFactory;
import nro.models.map.mabu.MabuWar;
import nro.models.map.phoban.DoanhTrai;
import nro.models.clan.ClanMember;
import nro.models.player.*;
import nro.models.task.*;
import nro.models.skill.*;
import nro.models.boss.BossManager;
import nro.models.boss.BossData;
import nro.models.boss.mapoffline.Boss_ThanMeo;
import nro.models.clan.Clan;
import nro.utils.Util;
import nro.server.Manager;
import nro.server.io.Message;
import nro.jdbc.DBService;
import nro.jdbc.DBHika;
import nro.models.boss.Boss;
import nro.models.boss.BossFactory;
import nro.services.func.PVPServcice;
import nro.server.io.Session;
import java.net.Socket;
import java.net.ServerSocket;

/** Offline event adapter using an isolated H2 database and a loopback test session.
 * TaskService, its templates, item consumption and outgoing task packets are real.
 * World travel, respawns, drops and combat damage are simulated by the driver.
 */
public final class QuestSimulationBridge {
    private static final Gson JSON = new Gson();
    private static final TaskService TASKS = TaskService.gI();
    private static final List<JsonObject> packets = new ArrayList<>();
    private static SimPlayer player;
    private static final java.util.Map<Integer, nro.models.map.Map> maps = new HashMap<>();
    private static final List<Boss> worldBosses = new ArrayList<>();
    private static JsonArray bossTypes;
    private static Session session;
    private static Socket sessionPeer;
    private static final List<SimPlayer> peers = new ArrayList<>();
    private static final java.util.Map<Boss,Double> respawnAt = new IdentityHashMap<>();
    private static final java.util.Map<Boss,nro.models.map.Zone> spawnZones = new IdentityHashMap<>();
    private static double worldNow, ringReady;
    private static nro.models.map.DaiHoiVoThuat.QuestTournamentSimulation tournament;
    private static long tournamentClock;
    private static final java.util.Map<Integer,Npc> menus = new HashMap<>();
    private static JsonArray worldMaps;
    private static boolean multi;
    private static final java.util.Map<Long,SimPlayer> controlled = new LinkedHashMap<>();

    private static class SimPlayer extends Player {
        @Override public int version() { return 218; }
        @Override public boolean isAdmin() { return false; }
        @Override public Session getSession() { return session; }
        @Override public void sendMessage(Message msg) {
            // The driver supplies seed geometry after each production transport.
            if(msg.command == -24) return;
            if(this != player && !controlled.containsKey(this.id)) {
                if(msg.command == -59 && msg.getData()[0] == 3) {
                    try {
                        var data = new ByteArrayOutputStream();var out = new DataOutputStream(data);
                        out.writeByte(1);out.writeByte(0);out.writeInt((int)player.id);
                        PVPServcice.gI().controller(this,new Message((byte)-59,data.toByteArray()));
                    } catch(Exception e) { throw new IllegalStateException(e); }
                }
                return;
            }
            JsonObject packet = new JsonObject();
            packet.addProperty("player_id",id);
            packet.addProperty("command", msg.command);
            packet.addProperty("payload", Base64.getEncoder().encodeToString(msg.getData()));
            packets.add(packet);
        }
    }

    private static int number(JsonObject o, String field) { return o.get(field).getAsInt(); }

    private static void load(JsonObject input) {
        try {
            var ctor=nro.server.Client.class.getDeclaredConstructor(boolean.class);ctor.setAccessible(true);
            var singleton=nro.server.Client.class.getDeclaredField("i");singleton.setAccessible(true);
            singleton.set(null,ctor.newInstance(false));
        } catch(Exception e) {throw new IllegalStateException(e);}
        worldMaps=input.getAsJsonArray("world_maps");
        try(var listener = new ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress())) {
            sessionPeer = new Socket(java.net.InetAddress.getLoopbackAddress(),listener.getLocalPort());
            session = new Session(listener.accept(),nro.server.Controller.getInstance(),"quest-fixture");
            session.connected = true;session.actived = true;
        } catch(Exception e) { throw new IllegalStateException(e); }
        DBService.DRIVER = "org.h2.Driver";
        DBService.URL = "jdbc:h2:mem:quest_sim;MODE=MySQL;DB_CLOSE_DELAY=-1";
        DBService.DB_USER = "sa"; DBService.DB_PASSWORD = "";
        DBService.MIN_IDLE = 1; DBService.MAX_POOL_SIZE = 2;
        try (var con = DBService.gI().getConnectionForClan(); var sql = con.createStatement()) {
            sql.execute("CREATE TABLE clan_sv" + Manager.SERVER + "(id INT PRIMARY KEY,name VARCHAR(100),slogan VARCHAR(100),img_id INT,power_point BIGINT,max_member INT,clan_point INT,level INT,members CLOB,thanhTichBDKB CLOB,thongTinLeader CLOB)");
        } catch (Exception e) { throw new IllegalStateException(e); }
        bossTypes = input.getAsJsonArray("boss_types");
        for (JsonElement row : input.getAsJsonArray("flags")) {
            JsonObject data = row.getAsJsonObject();
            FlagBag flag = new FlagBag(); flag.id = number(data,"id"); flag.name = data.get("name").getAsString();
            flag.gold = number(data,"gold"); flag.gem = number(data,"gems"); flag.iconEffect = new short[0];
            Manager.FLAGS_BAGS.add(flag);
        }
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_OPTION_TEMPLATES.clear();
        Manager.TASKS.clear();
        Manager.MOB_TEMPLATES.clear();
        for (int i = 0; i < 3200; i++) {
            ItemTemplate item = new ItemTemplate();
            item.id = (short) i; item.type = 27; item.name = "fixture" + i; item.description = "";
            Manager.ITEM_TEMPLATES.add(item);
        }
        for (int i = 0; i < 400; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        for (JsonElement row : input.getAsJsonArray("items")) {
            JsonObject data = row.getAsJsonObject();
            ItemTemplate item = Manager.ITEM_TEMPLATES.get(number(data, "id"));
            item.name = data.get("name").getAsString(); item.type = (byte) number(data, "type");
        }
        for (JsonElement row : input.getAsJsonArray("tasks")) {
            JsonObject data = row.getAsJsonObject();
            TaskMain task = new TaskMain();
            task.id = number(data, "id"); task.name = data.get("name").getAsString(); task.detail = "";
            for (JsonElement child : data.getAsJsonArray("steps")) {
                JsonObject s = child.getAsJsonObject();
                SubTaskMain step = new SubTaskMain();
                step.name = s.get("title").getAsString(); step.notify = "";
                step.mapId = (short) number(s, "map_id"); step.npcId = (byte) number(s, "npc_id");
                step.maxCount = (short) number(s, "max_count"); task.subTasks.add(step);
            }
            Manager.TASKS.add(task);
        }
        for (int i = 0; i < 128; i++) {
            MobTemplate mob = new MobTemplate(); mob.id = i; mob.name = "fixture" + i;
            Manager.MOB_TEMPLATES.add(mob);
        }
        for (int i = 0; i < 3; i++) { NClass c = new NClass(); c.classId = i; Manager.NCLASS.add(c); }
        for (JsonElement row : input.getAsJsonArray("skills")) {
            JsonObject data = row.getAsJsonObject();
            int gender = number(data, "gender"), templateId = number(data, "template_id");
            if (gender > 2) continue;
            NClass c = Manager.NCLASS.get(gender);
            SkillTemplate template = c.getSkillTemplate(templateId);
            if (template == null) {
                template = new SkillTemplate(); template.id = (byte) templateId;
                template.name = data.get("name").getAsString(); c.skillTemplatess.add(template);
            }
            Skill skill = new Skill(); skill.template = template; skill.skillId = (short) number(data, "id");
            skill.point = number(data, "point"); skill.moreInfo = ""; template.skillss.add(skill);
        }
    }

    private static void reset(JsonObject input) {
        multi=false;controlled.clear();
        BossManager.BOSSES_IN_GAME.clear();
        worldBosses.clear();
        peers.clear();respawnAt.clear();spawnZones.clear();worldNow=0;ringReady=0;
        tournament=null;
        menus.clear();
        Manager.NPCS.clear();
        NpcFactory.createNpcConMeo();
        for (DoanhTrai dungeon : DoanhTrai.DOANH_TRAIS) {
            dungeon.zones.clear(); dungeon.bosses.clear(); dungeon.isOpened=false; dungeon.clan=null;
        }
        MabuWar war=MabuWar.gI();
        MabuWar.TIME_OPEN=System.currentTimeMillis()-60000;
        MabuWar.TIME_CLOSE=System.currentTimeMillis()+3600000;
        war.initBoss=true;war.clearBoss=false;war.bosses.clear();
        maps.clear(); Manager.MAPS.clear();
        player = new SimPlayer(); player.id = 1234; player.name = "QuestAudit"; player.loaded = true;
        controlled.put(player.id,player);
        player.gender = (byte) number(input, "gender"); player.setRewardLimit(new byte[1]);
        player.nPoint = new NPoint(player) {
            @Override public void calPoint() {}
            @Override public void refreshEquipmentBonuses() {}
            @Override public void powerUp(long amount) { power += amount; }
            @Override public void tiemNangUp(long amount) { tiemNang += amount; }
        };
        player.nPoint.hp = player.nPoint.hpMax = 10000;
        player.nPoint.mp = player.nPoint.mpMax = 10000;
        player.nPoint.power = input.get("power").getAsLong(); player.nPoint.tiemNang = 100000;
        player.nPoint.dameg = 10000;
        player.playerSkill.skills.add(nro.utils.SkillUtil.createSkill(new int[]{0,2,4}[player.gender],1));
        player.playerSkill.skillSelect = player.playerSkill.skills.get(0);
        player.inventory.gold = 1000000000;
        for (int i = 0; i < 40; i++) player.inventory.itemsBag.add(new Item());
        for (int i = 0; i < 13; i++) player.inventory.itemsBody.add(new Item());
        for (int i = 0; i < 10; i++) player.inventory.itemsBox.add(new Item());
        player.inventory.itemsBox.set(0, ItemService.gI().createNewItem((short) 12));
        int[][] gear = {{0,6,21,27,12},{1,7,22,28,12},{2,8,23,29,12}};
        for(int slot=0;slot<5;slot++) player.inventory.itemsBody.set(slot, ItemService.gI().createNewItem((short)gear[player.gender][slot]));
        location(153, 100, 300, false); // Clan's in-memory constructor needs its area map.
        location(number(input, "map"), 100, 300, false);
        player.playerTask.taskMain = TASKS.getTaskMainById(player, number(input, "task"));
        player.playerTask.taskMain.index = number(input, "index");
        // Independent step probes have the prerequisites earned in preceding steps.
        if (input.has("prerequisites") && input.get("prerequisites").getAsBoolean()) {
            int task = number(input, "task"), index = number(input, "index");
            if (task == 2 && index == 1) give(73, 10);
            if (task == 3 && index == 2) give(78, 1);
            if (task == 31 && index >= 1) give(992, 1);
            if (task == 31 && index >= 8) give(993, 99);
            if (task >= 13) player.clan = new Clan();
        }
        TASKS.sendTaskMain(player);
        InventoryService.gI().sendItemBody(player);
        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);
        for(int i=0;i<10;i++) {
            SimPlayer peer = new SimPlayer();peer.id=2000+i;peer.name="Quest partner " + i;
            peer.nPoint.hp=peer.nPoint.hpMax=1000;peer.nPoint.mp=peer.nPoint.mpMax=1000;
            peer.inventory.gold=10000000;peer.nPoint.power=2000000000;
            for(int n=0;n<13;n++)peer.inventory.itemsBody.add(new Item());
            peer.location.x=400+i*10;peer.location.y=300;peers.add(peer);
        }
        if (input.has("cooperative") && input.get("cooperative").getAsBoolean()
                || input.has("prerequisites") && input.get("prerequisites").getAsBoolean() && number(input,"task")==19) {
            player.clan=new Clan();player.clan.addClanMember(player,(byte)0);
            player.clan.membersInGame.add(player);
            player.clanMember.joinTime=(int)(System.currentTimeMillis()/1000-3*86400);
            for(SimPlayer peer:peers.subList(0,4)) {
                peer.clan=player.clan;player.clan.addClanMember(peer,(byte)2);
                peer.clanMember.joinTime=player.clanMember.joinTime;
            }
            initDungeonMaps();
        }
        try {
            var mapField = Boss.class.getDeclaredField("mapJoin"); mapField.setAccessible(true);
            for (JsonElement entry : bossTypes) {
                String type = entry.getAsString(); int id = BossFactory.class.getField(type).getInt(null);
                Boss boss = BossFactory.createBoss(id);
                if (boss == null && type.contains("TANG")) {
                    String className=switch(type) {
                        case "DRABULA_TANG1" -> "Drabula_Tang1";
                        case "BUIBUI_TANG2" -> "BuiBui_Tang2";
                        case "BUIBUI_TANG3" -> "BuiBui_Tang3";
                        case "YACON_TANG4" -> "Yacon_Tang4";
                        case "DRABULA_TANG5" -> "Drabula_Tang5";
                        default -> throw new IllegalArgumentException(type);
                    };
                    boss=(Boss)Class.forName("nro.models.boss.mabu_war."+className)
                            .getConstructor(int.class,int.class).newInstance(114,0);
                }
                if (boss == null) {
                    BossData data = (BossData) BossData.class.getField(type).get(null);
                    boss = new Boss(id,data) {
                        @Override public void initTalk() {}
                        @Override public void idle() {}
                        @Override public void checkPlayerDie(Player p) {}
                        @Override protected boolean useSpecialSkill() { return false; }
                        @Override public void rewards(Player p) {}
                    };
                }
                short[] locations = (short[])mapField.get(boss);
                int target = locations != null && locations.length > 0 ? locations[0] : 120;
                location(target,100,300,false);
                boss.zone = player.zone; boss.location.x = 400; boss.location.y = 300;
                boss.nPoint.hp = boss.nPoint.hpMax = boss.nPoint.hpg = 1000;
                boss.changeToAttack();
                worldBosses.add(boss);
                spawnZones.put(boss,boss.zone);
                if(target==119 || target==120) for(int z=1;z<20;z++) {
                    Boss copy=target==119 ? new nro.models.boss.mabu_war.Drabula_Tang5(119,z)
                            : new nro.models.boss.mabu_war.Mabu_Tang6();
                    copy.zone=maps.get(target).zones.get(z);copy.location.x=400;copy.location.y=300;
                    copy.nPoint.hp=copy.nPoint.hpMax=copy.nPoint.hpg=1000;
                    copy.changeToAttack();
                    worldBosses.add(copy);spawnZones.put(copy,copy.zone);
                }
            }
            location(number(input,"map"),100,300,false);
            if(player.clanMember!=null) ClanService.gI().sendMyClan(player);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static void initDungeonMaps() {
        int oldMap=player.zone.map.mapId,oldX=player.location.x,oldY=player.location.y;
        for(int id=53;id<=62;id++) {
            location(id,100,300,false);DoanhTrai.DOANH_TRAIS.get(0).zones.add(player.zone);
            for(JsonElement entry:worldMaps) if(number(entry.getAsJsonObject(),"id")==id) {
                for(JsonElement row:entry.getAsJsonObject().getAsJsonArray("mobs")) {
                    JsonArray data=row.getAsJsonArray();Mob mob=new Mob();
                    mob.id=player.zone.mobs.size();mob.tempId=data.get(0).getAsInt();mob.zone=player.zone;
                    mob.point.setHP(1000);mob.point.setHpFull(1000);player.zone.mobs.add(mob);
                }
            }
        }
        location(oldMap,oldX,oldY,false);
    }

    private static void location(int id, int x, int y, boolean progress) {
        nro.models.map.Map map = maps.computeIfAbsent(id, key -> {
            var created = new nro.models.map.Map(key, "audit", (byte) 0, (byte) 0, (byte) 0,
                    (byte) 0, (byte) 0, new int[60][160], new int[]{0}, key==51?8:(key==119||key==120?20:1), false, 256,
                    new ArrayList<>(), new ArrayList<>());
            created.npcs=new ArrayList<>();
            Manager.MAPS.add(created); return created;
        });
        var target = player.zone != null && player.zone.map.mapId == id ? player.zone : map.zones.get(0);
        if (player.zone != target) {
            if (player.zone != null) player.zone.removePlayer(player);
            player.zone = target; player.zone.addPlayer(player);
        }
        player.location.x = x; player.location.y = y;
        if (progress) TASKS.checkDoneTaskGoToMap(player, player.zone);
    }

    private static void give(int id, int quantity) {
        Item item = ItemService.gI().createNewItem((short) id); item.quantity = quantity;
        InventoryService.gI().addItemBag(player, item, 9999);
    }

    private static JsonObject run(JsonObject input) throws Exception {
        packets.clear();
        if(input.has("actor")) player=controlled.get(input.get("actor").getAsLong());
        String op = input.get("op").getAsString();
        switch (op) {
            case "load" -> load(input);
            case "reset" -> reset(input);
            case "adopt_peer" -> {
                multi=true;controlled.put(player.id,player);
                if(DoanhTrai.DOANH_TRAIS.get(0).zones.isEmpty()) initDungeonMaps();
                SimPlayer peer=peers.stream().filter(p->p.id==input.get("id").getAsLong()).findFirst().orElseThrow();
                peer.loaded=true;peer.gender=(byte)number(input,"gender");peer.setRewardLimit(new byte[1]);
                peer.nPoint=new NPoint(peer) {
                    @Override public void calPoint() {}
                    @Override public void refreshEquipmentBonuses() {}
                    @Override public void powerUp(long n) {power+=n;}
                    @Override public void tiemNangUp(long n) {tiemNang+=n;}
                };
                peer.nPoint.hp=peer.nPoint.hpMax=10000;peer.nPoint.mp=peer.nPoint.mpMax=10000;
                peer.nPoint.power=2000000000L;peer.nPoint.dameg=10000;peer.inventory.gold=1000000000;
                peer.clan=null;peer.clanMember=null;
                for(int i=0;i<40;i++)peer.inventory.itemsBag.add(new Item());
                for(int i=0;i<10;i++)peer.inventory.itemsBox.add(new Item());
                int[][] gear={{0,6,21,27,12},{1,7,22,28,12},{2,8,23,29,12}};
                for(int i=0;i<5;i++)peer.inventory.itemsBody.set(i,ItemService.gI().createNewItem((short)gear[peer.gender][i]));
                peer.playerSkill.skills.add(nro.utils.SkillUtil.createSkill(new int[]{0,2,4}[peer.gender],1));
                peer.playerSkill.skillSelect=peer.playerSkill.skills.get(0);
                peer.playerTask.taskMain=TASKS.getTaskMainById(peer,number(input,"task"));
                peer.playerTask.taskMain.index=number(input,"index");
                controlled.put(peer.id,peer);
                var registry=nro.server.Client.class.getDeclaredField("players_id");registry.setAccessible(true);
                @SuppressWarnings("unchecked") var online=(java.util.Map<Long,Player>)registry.get(nro.server.Client.gI());
                online.putAll(controlled);
                player=peer;location(number(input,"map"),100,300,false);
                TASKS.sendTaskMain(peer);InventoryService.gI().sendItemBody(peer);
                InventoryService.gI().sendItemBags(peer);Service.gI().sendMoney(peer);
            }
            case "supplies" -> {
                give(65,50);
                Item pea=player.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.template.behaviorId()==65).findFirst().orElseThrow();
                pea.itemOptions.add(new ItemOption(48,10000));
                InventoryService.gI().sendItemBags(player);
            }
            case "state" -> { }
            case "home" -> {
                nro.services.func.PVPServcice.gI().finishPVP(player,nro.models.pvp.PVP.TYPE_LEAVE_MAP);
                if(player.isDie())Service.gI().hsChar(player,1,1);
                location(21+player.gender,200,336,true);
            }
            case "establish_clan_age" -> {
                // Explicit world prerequisite for the dungeon scenario, not quest completion.
                if(player.clan!=null) {
                    for(var member:player.clan.members)member.joinTime=(int)(System.currentTimeMillis()/1000-3*86400);
                    player.clan.sendMyClanForAllMember();
                }
            }
            case "location" -> location(number(input, "map"), number(input, "x"), number(input, "y"), true);
            case "dungeon_waypoint" -> {
                int target=number(input,"map");
                if(DoanhTraiService.gI().getMapDoanhTrai(player,
                        target>=53&&target<=62?target:player.zone.map.mapId)!=null)
                    location(target,number(input,"x"),number(input,"y"),true);
            }
            case "npc" -> {
                int id = number(input, "id"), x = number(input, "x"), y = number(input, "y");
                if(id==25 || id==44) {
                    Npc npc=NpcFactory.createNPC(player.zone.map.mapId,15,x,y,id,0);
                    menus.put(id,npc);npc.openBaseMenu(player);break;
                }
                Npc npc = new Npc(player.zone.map.mapId, 15, x, y, id, 0) {
                    @Override public void openBaseMenu(Player p) {}
                    @Override public void confirmMenu(Player p, int select) {}
                };
                if (npc.canOpenNpc(player)) TASKS.checkDoneTaskTalkNpc(player, npc);
                Manager.NPCS.remove(npc);
            }
            case "client" -> {
                int command = number(input,"command");
                Message message = new Message((byte)command, Base64.getDecoder().decode(input.get("payload").getAsString()));
                if(command == -46) ClanService.gI().getClan(player,message);
                else if(command == -57) ClanService.gI().clanInvite(player,message);
                else if(command == -59) PVPServcice.gI().controller(player,message);
                else if(command == 34) SkillService.gI().selectSkill(player,message.reader().readShort());
                else if(command == 21) {
                    player.lastTimeChangeZone=0;
                    nro.services.func.ChangeMapService.gI().changeZone(player,message.reader().readUnsignedByte());
                }
                else if(command == 32) {
                    int npc=message.reader().readShort();int choice=message.reader().readByte();
                    if(menus.containsKey(npc))menus.get(npc).confirmMenu(player,choice);
                    else if(npc==5 && player.playerTask.taskMain.id==30) MabuWar.gI().advanceFloor(player);
                    else if(npc==5)nro.server.MenuController.getInstance().doSelectMenu(player,npc,choice);
                    else if(npc==23 && choice==0 && player.zone.map.mapId==52) {
                        if(tournament==null) {
                        tournamentClock=java.time.LocalDate.now().atTime(23,multi?29:10).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                        tournament=new nro.models.map.DaiHoiVoThuat.QuestTournamentSimulation();
                        var lobby=player.zone;location(51,100,300,false);location(52,252,336,false);
                        tournament.add(player);
                        if(!multi) for(SimPlayer peer:peers.subList(0,3)) {
                            if(peer.zone!=null)peer.zone.removePlayer(peer);
                            peer.zone=lobby;lobby.addPlayer(peer);peer.nPoint.hp=1000;
                            tournament.add(peer);tournament.registerAt(peer,tournamentClock);
                        }
                        }
                        tournament.add(player);
                        tournament.registerAt(player,tournamentClock);
                    }
                }
                else if(command == -43) {
                    if(multi) {nro.services.func.UseItem.gI().doItem(player,message);break;}
                    if(message.reader().readByte() == 0 && message.reader().readByte() == 1) {
                        int slot=message.reader().readUnsignedByte();Item item=player.inventory.itemsBag.get(slot);
                        if(item.isNotNullItem() && item.template.behaviorId() == 992) {
                            nro.services.func.UseItem.gI().nhanthoikhong(player,item);ringReady=worldNow+6;
                        }
                    }
                }
                else throw new IllegalArgumentException("Unhandled client command: " + command);
                message.cleanup();
            }
            case "future_start" -> nro.services.func.ChangeMapService.gI().goToTuongLai(player);
            case "transport_ack" -> {
                if(player.isGotoFuture) {location(102,143,360,true);player.isGotoFuture=false;}
            }
            case "world_tick" -> {
                worldNow=input.get("now").getAsDouble();
                for(Boss boss:worldBosses) if(boss.isDie()) {
                    var spawn=spawnZones.get(boss);
                    if(spawn==null || (53<=spawn.map.mapId && spawn.map.mapId<=62)
                            || boss instanceof nro.models.boss.mabu_war.Drabula_Tang5) continue;
                    if(spawn.map.mapId==120) {
                        if(boss.zone!=null) boss.attack();
                        continue;
                    }
                    double due=respawnAt.computeIfAbsent(boss,b->worldNow+3);
                    if(worldNow>=due) {boss.init();boss.zone=spawn;boss.nPoint.hp=1000;boss.changeToAttack();respawnAt.remove(boss);}
                }
                if(player.isgotoPrimaryForest && worldNow>=ringReady) {
                    location(161,169,312,true);player.isgotoPrimaryForest=false;
                }
                if(!multi && player.playerTask.taskMain.id==16) for(SimPlayer peer:peers) {
                    if(peer.zone!=player.zone && !peer.isDie()) {
                        if(peer.zone!=null)peer.zone.removePlayer(peer);
                        peer.zone=player.zone;peer.zone.addPlayer(peer);
                    }
                }
                if(tournament!=null) {
                    tournamentClock+=multi || player.zone.map.mapId==51?800:60000;
                    tournament.update(tournamentClock);
                }
                if(!multi && player.playerTask.taskMain.id==19 && player.zone.map.mapId==27
                        && player.clan!=null && player.clan.members.size()>=5) {
                    for(SimPlayer peer:peers.subList(0,2)) {
                        if(peer.zone!=null)peer.zone.removePlayer(peer);
                        peer.zone=player.zone;peer.location.x=1450;peer.location.y=432;player.zone.addPlayer(peer);
                    }
                }
                if(player.clan!=null && player.clan.doanhTrai!=null) {
                    for(var boss:player.clan.doanhTrai.bosses) if(!worldBosses.contains(boss)) {
                        boss.joinMap();boss.location.y=300;boss.nPoint.hp=1000;boss.changeToAttack();worldBosses.add(boss);
                        spawnZones.put(boss,boss.zone);
                    }
                    worldBosses.removeIf(b->b.id==BossFactory.TRUNG_UY_TRANG
                            && !(b instanceof nro.models.boss.boss_doanh_trai.BossDoanhTrai));
                }
                for(Boss boss:MabuWar.gI().bosses) if(!worldBosses.contains(boss)) {
                    boss.joinMap();boss.location.x=400;boss.location.y=300;
                    boss.nPoint.hp=boss.nPoint.hpMax=boss.nPoint.hpg=1000;
                    boss.changeToAttack();
                    worldBosses.add(boss);spawnZones.put(boss,boss.zone);
                }
                if(114<=player.zone.map.mapId && player.zone.map.mapId<=120)
                    MabuWar.gI().sendMenuGotoNextFloorMabuWar(player);
                if(player.zone.finishMabuWar) MabuWar.gI().sendMenuFinishMabuWar(player);
            }
            case "pvp_attack" -> {
                long id=input.get("id").getAsLong();
                SimPlayer peer=multi?controlled.get(id):peers.stream().filter(p->p.id==id).findFirst().orElse(null);
                if(peer!=null && peer.zone==player.zone && player.typePk==3 && peer.typePk==3
                        && Util.getDistance(player,peer)<=50 && !peer.isDie()) peer.setDie(player);
            }
            case "boss_attack" -> {
                long id = input.get("id").getAsLong();
                Boss boss = worldBosses.stream().filter(b -> b.id == id && !b.isDie() && b.zone == player.zone).findFirst().orElse(null);
                if(boss != null && Util.getDistance(player,boss) <= 50 && SkillService.gI().canAttackPlayer(player,boss)) {
                    boss.injured(player,2000000,false,false);
                }
            }
            case "kill" -> {
                Mob mob = new Mob(); mob.tempId = number(input, "id");
                mob.zone = player.zone; mob.location.x = player.location.x; mob.location.y = player.location.y;
                MobService.gI().dropItemTask(player, mob);
                TASKS.checkDoneTaskKillMob(player, mob);
                if(input.has("index") && 53<=player.zone.map.mapId && player.zone.map.mapId<=62)
                    player.zone.mobs.get(number(input,"index")).point.setHP(0);
                player.nPoint.power += 1000;
                TASKS.checkDoneTaskPower(player, player.nPoint.power);
            }
            case "pickup" -> {
                var item = player.zone.getItemMapByItemMapId(number(input, "map_item_id"));
                if (item == null) throw new IllegalArgumentException("No such world drop");
                give(item.itemTemplate.id, 1);
                TASKS.checkDoneTaskPickItem(player, item);
                player.zone.removeItemMap(item);
                InventoryService.gI().sendItemBags(player);
            }
            case "open_box" -> InventoryService.gI().sendItemBox(player);
            case "box" -> {
                give(12, 1); player.inventory.itemsBox.set(0, new Item());
                InventoryService.gI().sendItemBags(player);
                TASKS.checkDoneTaskGetItemBox(player);
            }
            case "harvest" -> {
                if (player.zone.map.mapId == 21 + player.gender) TASKS.doneTask(player, ConstTask.TASK_0_4);
            }
            case "potential" -> TASKS.checkDoneTaskUseTiemNang(player);
            // These world events model callbacks made by the private quest bosses.
            case "encounter" -> {
                if (player.zone.map.mapId == 47) {
                    Service.gI().callTau77(player);
                    BossManager.gI().getBossTau77ByPlayer(player).checkPlayerDie(player);
                }
            }
            case "duel" -> {
                if (player.zone.map.mapId == 46) {
                    player.thachDauNPC = 1;
                    try {
                        var karin = new Boss_ThanMeo(Util.createIdDuongTank((byte) player.id),
                                BossData.THAN_MEO, player.zone, 420, 408, (int) player.id);
                        karin.rewards(player);
                    } catch (Exception e) { throw new IllegalStateException(e); }
                } else if (player.zone.map.mapId == 47) {
                    Service.gI().callTau77(player);
                    BossManager.gI().getBossTau77ByPlayer(player).rewards(player);
                }
            }
            default -> throw new IllegalArgumentException("Unknown simulation event: " + op);
        }
        JsonObject result = new JsonObject();
        result.add("packets", JSON.toJsonTree(packets));
        if (player != null) {
            result.addProperty("task", player.playerTask.taskMain.id);
            result.addProperty("index", player.playerTask.taskMain.index);
            result.addProperty("count", player.playerTask.taskMain.subTasks.get(player.playerTask.taskMain.index).count);
            result.addProperty("power", player.nPoint.power);
            result.addProperty("map",player.zone.map.mapId);
            result.addProperty("x",player.location.x);result.addProperty("y",player.location.y);
            result.addProperty("zone",player.zone.zoneId);
            result.addProperty("hp",player.nPoint.hp);result.addProperty("mp",player.nPoint.mp);
            result.addProperty("flag",player.cFlag);
            List<JsonObject> actors = new ArrayList<>();
            for(Boss boss:worldBosses) if(boss.zone == player.zone && !boss.isDie()) {
                JsonObject actor = new JsonObject(); actor.addProperty("id",boss.id);actor.addProperty("name",boss.name);
                actor.addProperty("x",boss.location.x);actor.addProperty("y",boss.location.y);
                actor.addProperty("hp",boss.nPoint.hp);actor.addProperty("max_hp",boss.nPoint.hpMax);actors.add(actor);
                actor.addProperty("pk",boss.typePk);actor.addProperty("flag",boss.cFlag);
            }
            result.add("bosses",JSON.toJsonTree(actors));
            List<JsonObject> players = new ArrayList<>();
            for(SimPlayer peer:multi?controlled.values():peers) if(peer!=player && peer.zone==player.zone && !peer.isDie()) {
                JsonObject actor = new JsonObject();actor.addProperty("id",peer.id);actor.addProperty("name",peer.name);
                actor.addProperty("x",peer.location.x);actor.addProperty("y",peer.location.y);
                actor.addProperty("hp",peer.nPoint.hp);actor.addProperty("max_hp",peer.nPoint.hpMax);actor.addProperty("pk",peer.typePk);
                players.add(actor);
            }
            result.add("players",JSON.toJsonTree(players));
            List<JsonObject> drops = new ArrayList<>();
            for (var item : player.zone.getItemMapsForPlayer(player)) {
                JsonObject drop = new JsonObject();
                drop.addProperty("map_id", item.itemMapId); drop.addProperty("template_id", item.itemTemplate.id);
                drop.addProperty("x", item.x); drop.addProperty("y", item.y); drop.addProperty("owner_id", item.playerId);
                drops.add(drop);
            }
            result.add("drops", JSON.toJsonTree(drops));
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        PrintStream output = new PrintStream(System.out,true,StandardCharsets.UTF_8);
        System.setOut(System.err); // Keep server diagnostics out of the JSON protocol.
        try (var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                try { output.println(JSON.toJson(run(JsonParser.parseString(line).getAsJsonObject()))); }
                catch (Throwable error) {
                    error.printStackTrace(System.err);
                    JsonObject result = new JsonObject(); result.addProperty("error", error.toString());
                    output.println(JSON.toJson(result));
                }
                output.flush();
            }
        } finally {
            if(sessionPeer != null)sessionPeer.close();
            if(session != null)session.disconnect();
            DBHika.close();
        }
    }
}
