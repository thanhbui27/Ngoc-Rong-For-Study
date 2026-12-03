package nro.services;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import nro.consts.ConstTask;
import nro.models.item.*;
import nro.models.mob.*;
import nro.models.npc.Npc;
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

/** Offline event adapter for the Python bot audit. No DB, sockets or saved players.
 * TaskService, its templates, item consumption and outgoing task packets are real.
 * World travel, respawns, drops and combat damage are simulated by the driver.
 */
public final class QuestSimulationBridge {
    private static final Gson JSON = new Gson();
    private static final TaskService TASKS = TaskService.gI();
    private static final List<JsonObject> packets = new ArrayList<>();
    private static SimPlayer player;
    private static final java.util.Map<Integer, nro.models.map.Map> maps = new HashMap<>();

    private static final class SimPlayer extends Player {
        @Override public int version() { return 238; }
        @Override public boolean isAdmin() { return false; }
        @Override public void sendMessage(Message msg) {
            JsonObject packet = new JsonObject();
            packet.addProperty("command", msg.command);
            packet.addProperty("payload", Base64.getEncoder().encodeToString(msg.getData()));
            packets.add(packet);
        }
    }

    private static int number(JsonObject o, String field) { return o.get(field).getAsInt(); }

    private static void load(JsonObject input) {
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
        BossManager.BOSSES_IN_GAME.clear();
        maps.clear(); Manager.MAPS.clear();
        player = new SimPlayer(); player.id = 1234; player.name = "QuestAudit"; player.loaded = true;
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
        for (int i = 0; i < 40; i++) player.inventory.itemsBag.add(new Item());
        for (int i = 0; i < 13; i++) player.inventory.itemsBody.add(new Item());
        for (int i = 0; i < 10; i++) player.inventory.itemsBox.add(new Item());
        player.inventory.itemsBox.set(0, ItemService.gI().createNewItem((short) 12));
        location(153, 100, 300, false); // Clan's in-memory constructor needs its area map.
        location(number(input, "map"), 100, 300, false);
        player.playerTask.taskMain = TASKS.getTaskMainById(player, number(input, "task"));
        player.playerTask.taskMain.index = number(input, "index");
        // Independent step probes have the prerequisites earned in preceding steps.
        if (input.has("prerequisites") && input.get("prerequisites").getAsBoolean()) {
            int task = number(input, "task"), index = number(input, "index");
            if (task == 2 && index == 1) give(73, 10);
            if (task == 3 && index == 2) give(78, 1);
            if (task >= 13) player.clan = new Clan();
        }
        TASKS.sendTaskMain(player);
    }

    private static void location(int id, int x, int y, boolean progress) {
        nro.models.map.Map map = maps.computeIfAbsent(id, key -> {
            var created = new nro.models.map.Map(key, "audit", (byte) 0, (byte) 0, (byte) 0,
                    (byte) 0, (byte) 0, new int[60][160], new int[]{0}, 1, false, 256,
                    new ArrayList<>(), new ArrayList<>());
            Manager.MAPS.add(created); return created;
        });
        if (player.zone != map.zones.get(0)) {
            if (player.zone != null) player.zone.removePlayer(player);
            player.zone = map.zones.get(0); player.zone.addPlayer(player);
        }
        player.location.x = x; player.location.y = y;
        if (progress) TASKS.checkDoneTaskGoToMap(player, player.zone);
    }

    private static void give(int id, int quantity) {
        Item item = ItemService.gI().createNewItem((short) id); item.quantity = quantity;
        InventoryService.gI().addItemBag(player, item, 9999);
    }

    private static JsonObject run(JsonObject input) {
        packets.clear();
        String op = input.get("op").getAsString();
        switch (op) {
            case "load" -> load(input);
            case "reset" -> reset(input);
            case "location" -> location(number(input, "map"), number(input, "x"), number(input, "y"), true);
            case "npc" -> {
                int id = number(input, "id"), x = number(input, "x"), y = number(input, "y");
                Npc npc = new Npc(player.zone.map.mapId, 15, x, y, id, 0) {
                    @Override public void openBaseMenu(Player p) {}
                    @Override public void confirmMenu(Player p, int select) {}
                };
                if (npc.canOpenNpc(player)) TASKS.checkDoneTaskTalkNpc(player, npc);
                Manager.NPCS.remove(npc);
            }
            case "kill" -> {
                Mob mob = new Mob(); mob.tempId = number(input, "id");
                mob.zone = player.zone; mob.location.x = player.location.x; mob.location.y = player.location.y;
                MobService.gI().dropItemTask(player, mob);
                TASKS.checkDoneTaskKillMob(player, mob);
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
        PrintStream output = System.out;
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
        }
    }
}
