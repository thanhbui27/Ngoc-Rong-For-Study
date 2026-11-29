package nro.models.map.mabu;

import nro.consts.ConstNpc;
import nro.models.boss.Boss;
import nro.models.boss.BossFactory;
import nro.models.boss.BossManager;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.npc.Npc;
import nro.models.npc.NpcManager;
import nro.models.player.Player;
import nro.services.EffSkinService;
import nro.services.MapService;
import nro.services.NpcService;
import nro.services.Service;
import nro.services.func.ChangeMapService;
import nro.utils.TimeUtil;
import nro.utils.Util;

import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author outcast c-cute hột me 😳
 */
public class MabuWar {

    private static MabuWar i;
    public final List<Boss> bosses = new CopyOnWriteArrayList<>();
    private final java.util.Map<Zone, Long> pendingMabu = new HashMap<>();
    public static long TIME_OPEN;

    public static long TIME_CLOSE;
    public static final byte HOUR_OPEN = 12;
    public static final byte MIN_OPEN = 0;
    public static final byte SECOND_OPEN = 0;
    public static final byte HOUR_CLOSE = 13;
    public static final byte MIN_CLOSE = 0;
    public static final byte SECOND_CLOSE = 0;
    private LocalDate day;
    public boolean initBoss;
    public boolean clearBoss;

    public static synchronized MabuWar gI() {
        if (i == null) {
            i = new MabuWar();
        }
        i.setTime();
        return i;
    }

    public synchronized void setTime() {
        setTime(System.currentTimeMillis());
    }

    synchronized void setTime(long now) {
        ZoneId timezone = ZoneId.systemDefault();
        LocalDate today = Instant.ofEpochMilli(now).atZone(timezone).toLocalDate();
        if (!today.equals(day)) {
            if (day != null) {
                removeAllBoss();
                initBoss = false;
                clearBoss = false;
                pendingMabu.clear();
                for (int mapId = 114; mapId <= 120; mapId++) {
                    Map map = MapService.gI().getMapById(mapId);
                    if (map != null) {
                        for (Zone zone : map.zones) {
                            zone.percentMabuEgg = 0;
                            zone.initBossMabu = false;
                            zone.finishMabuWar = false;
                        }
                    }
                }
            }
            day = today;
            TIME_OPEN = today.atTime(HOUR_OPEN, MIN_OPEN, SECOND_OPEN).atZone(timezone).toInstant().toEpochMilli();
            TIME_CLOSE = today.atTime(HOUR_CLOSE, MIN_CLOSE, SECOND_CLOSE).atZone(timezone).toInstant().toEpochMilli();
        }
    }

    public boolean isTimeMabuWar() {
        long now = System.currentTimeMillis();
        if (now >= TIME_OPEN && now < TIME_CLOSE) {
            return true;
        }
        return false;
    }

    public String getClosedMessage() {
        return System.currentTimeMillis() < TIME_OPEN
                ? "Đại chiến Mabư chưa tới giờ, mở lúc 12:00"
                : "Đại chiến Mabư đã kết thúc, mở lại lúc 12:00 ngày mai";
    }

    public synchronized void updateEvent() {
        setTime();
        if (isTimeMabuWar()) {
            if (!initBoss) {
                initBoss = true;
                BossFactory.initBossMabuWar();
            }
            for (var entry : new ArrayList<>(pendingMabu.entrySet())) {
                if (System.currentTimeMillis() < entry.getValue()) continue;
                Zone zone = entry.getKey();
                pendingMabu.remove(zone);
                if (zone.finishMabuWar || zone.initBossMabu || zone.percentMabuEgg < 100) continue;
                Boss boss = BossFactory.createBoss(BossFactory.MABU_MAP);
                boss.zone = zone;
                addBoss(boss);
                zone.initBossMabu = true;
            }
        } else if (initBoss && !clearBoss) {
            removeAllBoss();
        }
    }

    public synchronized void addBoss(Boss boss) {
        if (boss == null) {
            return;
        }
        if (isTimeMabuWar() && !clearBoss) {
            bosses.add(boss);
        } else {
            boss.leaveMap();
            BossManager.gI().removeBoss(boss);
        }
    }

    public void update(Player player) {
        if (player == null || player.zone == null) {
            return;
        }
        if (MapService.gI().isMapMabuWar(player.zone.map.mapId)) {
            if (isTimeMabuWar()) {
                if (Util.canDoWithTime(player.lastTimeBabiday, 30000)) {
                    if (player.cFlag == 9) {
                        if (Util.isTrue(50, 100)) {
                            Service.getInstance().changeFlag(player, 10);
                            Service.getInstance().sendThongBao(player, "Bạn bị Babiđây thôi miên");
                        }
                    } else if (Util.isTrue(50, 100)) {
                        Service.getInstance().changeFlag(player, 9);
                        Service.getInstance().sendThongBao(player, "Bạn được Ôsin giải trừ phép thuật");
                    }
                    player.lastTimeBabiday = System.currentTimeMillis();
                }
                sendMenuGotoNextFloorMabuWar(player);
                Zone zone = player.zone;
                if (zone.map.mapId == 117) {
                    EffSkinService.gI().setSlow(player, System.currentTimeMillis(), 1000);
                }
                if (zone.map.mapId == 120) {
                    if (!zone.initBossMabu) {
                        Service.getInstance().sendPercentMabuEgg(player, zone.percentMabuEgg);
                    }
                }
                if (zone.finishMabuWar) {
                    sendMenuFinishMabuWar(player);
                }
            }
            try {
                if (!isTimeMabuWar()) {
                    kickOutOfMap(player);
                }

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    private void kickOutOfMap(Player player) {
        Service.getInstance().sendThongBao(player, getClosedMessage());
        ChangeMapService.gI().changeMapBySpaceShip(player, player.gender + 21, -1, 250);
    }

    public void joinMapMabuWar(Player player) {
        if (!player.isBoss) {
            player.sendMenuGotoNextFloorMabuWar = false;
            Service.getInstance().changeFlag(player, 9);
        }
    }

    public synchronized void removeAllBoss() {
        if (!clearBoss) {
            for (Boss boss : bosses) {
                try {
                    boss.leaveMap();
                } catch (Exception e) {
                    nro.utils.Log.error(MabuWar.class, e);
                } finally {
                    BossManager.gI().removeBoss(boss);
                }
            }
            this.bosses.clear();
            pendingMabu.clear();
            clearBoss = true;
        }
    }

    public void sendMenuGotoNextFloorMabuWar(Player player) {
        if (player.zone.map.mapId != 120) {
            if (!player.sendMenuGotoNextFloorMabuWar) {
                if (player.getPowerPoint() >= 20 || player.getPercentPowerPont() >= 20) {
                    NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_MABU_WAR, player.cFlag == 9 ? 4390 : 4388, "Mau theo ta xuống tầng tiếp theo",
                            "Ok");
                    player.sendMenuGotoNextFloorMabuWar = true;
                }
            }
        }
    }

    public void sendMenuFinishMabuWar(Player player) {
        if (!player.sendMenuGotoNextFloorMabuWar) {
            NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_MABU_WAR, 4390, "Trận chiến đã kết thúc,mau rời khỏi đây",
                    "Ok");
            player.sendMenuGotoNextFloorMabuWar = true;
        }
    }

    public void BabidayTalk(Player player, String text) {
        Npc npc = NpcManager.getByIdAndMap(ConstNpc.BABIDAY, player.zone.map.mapId);
        if (npc != null) npc.npcChat(text);
    }

    public Zone getMapLastFloor(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        try {
            if (map != null) {
                for (Zone zone : map.zones) {
                    if (!zone.finishMabuWar && !zone.isFullPlayer()) {
                        return zone;
                    }
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    public synchronized void initMabu(Zone zone) {
        if (zone == null || zone.map.mapId != 120 || zone.percentMabuEgg < 100
                || zone.initBossMabu || zone.finishMabuWar || !isTimeMabuWar() || clearBoss) {
            return;
        }
        pendingMabu.putIfAbsent(zone, System.currentTimeMillis() + 4000);
    }

    public boolean canEnter(Player player, Zone target) {
        if (!isTimeMabuWar() || target.finishMabuWar) return false;
        int next = target.map.mapId;
        if (next == 114) return true;
        if (player.zone == null || !MapService.gI().isMapMabuWar(player.zone.map.mapId)) return false;
        int current = player.zone.map.mapId;
        if (next == current) return true;
        return !player.isDie() && !player.zone.finishMabuWar
                && next == (current == 115 ? 117 : current + 1)
                && (player.getPowerPoint() >= 20 || player.getPercentPowerPont() >= 20);
    }

    public void advanceFloor(Player player) {
        // Trade settlement takes its own lock before the player locks.
        nro.services.func.TransactionService.gI().cancelTrade(player);
        synchronized (player) {
            if (player.zone == null || !MapService.gI().isMapMabuWar(player.zone.map.mapId)
                    || !isTimeMabuWar() || !player.sendMenuGotoNextFloorMabuWar || player.isDie()) return;
            Zone old = player.zone;
            if (old.finishMabuWar) {
                player.sendMenuGotoNextFloorMabuWar = false;
                kickOutOfMap(player);
                return;
            }
            if (old.map.mapId == 120 || (player.getPowerPoint() < 20 && player.getPercentPowerPont() < 20)) return;
            int next = old.map.mapId == 115 ? 117 : old.map.mapId + 1;
            Zone target = next == 120 ? getMapLastFloor(next) : MapService.gI().getMapCanJoin(player, next);
            if (target == null || !canEnter(player, target)) return;
            ChangeMapService.gI().changeMap(player, target, 354, 240);
            if (player.zone != target) return;
            player.resetPowerPoint();
            player.sendMenuGotoNextFloorMabuWar = false;
            Service.getInstance().sendPowerInfo(player, "TL", player.getPowerPoint());
            if (Util.isTrue(1, 30)) {
                player.inventory.ruby++;
                Service.getInstance().sendMoney(player);
                Service.getInstance().sendThongBao(player, "Bạn nhận được 1 Hồng Ngọc");
            }
        }
    }
}
