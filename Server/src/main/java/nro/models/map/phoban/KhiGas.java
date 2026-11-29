package nro.models.map.phoban;

import nro.models.boss.boss_ban_do_kho_bau.BossBanDoKhoBau;
import nro.models.clan.Clan;
import nro.models.map.TrapMap;
import nro.models.map.Zone;
import nro.models.mob.GuardRobot;
import nro.models.mob.Mob;
import nro.models.mob.Octopus;
import nro.models.player.Player;
import nro.services.ItemTimeService;
import nro.services.MobService;
import nro.services.func.ChangeMapService;
import nro.utils.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.models.boss.boss_ban_do_kho_bau.TrungUyXanhLo;
import nro.models.boss.boss_khi_gas_huy_diet.BossKhiGasHuyDiet;
import nro.models.boss.boss_khi_gas_huy_diet.DrLychee;
import static nro.models.item.ItemTime.BAN_DO_KHO_BAU;
import nro.services.MapService;
import nro.services.Service;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class KhiGas {

    public static final long POWER_CAN_GO_TO_KHI_GAS = 2000000000;

    public static final List<KhiGas> KHI_GAS;

    public static final int MAX_AVAILABLE = 50;

    public static final int TIME_KHI_GAS = 1800000; // 30 phút

    private long finishAt;

    static {
        KHI_GAS = new ArrayList<>();
        for (int i = 0; i < MAX_AVAILABLE; i++) {
            KHI_GAS.add(new KhiGas(i));
        }
    }

    public int id;

    public byte level;

    public final List<Zone> zones;

    public final List<BossKhiGasHuyDiet> bosses;

    public Clan clan;

    public volatile boolean isOpened;

    public long lastTimeOpen;

    public volatile boolean doneKGSom = false;

    public long lasTimeDoneKhiGasSom;

    public boolean removeText = false;

    public boolean sendTextThongBaoSapKetThuc = false;

    public long timeSendThongBaoKhiGas;

    public volatile boolean isSpawnDrLychee = false;

    public boolean isDoneSpawnBoss = false;

    public KhiGas(int id) {
        this.id = id;
        this.zones = new ArrayList<>();
        this.bosses = new ArrayList<>();
    }

    public void update() {
        update(System.currentTimeMillis());
    }

    synchronized void update(long now) {
        if (!isOpened) return;
        if (finishAt == 0) {
            if (doneKGSom) {
                startCountdown(now);
            } else if (now >= lastTimeOpen + TIME_KHI_GAS) {
                startCountdown(lastTimeOpen + TIME_KHI_GAS);
            }
        }
        if (finishAt != 0) {
            if (now >= finishAt) {
                finish();
                return;
            }
            if (!removeText && clan != null) {
                for (Player player : new ArrayList<>(clan.membersInGame)) {
                    ItemTimeService.gI().removeTextKhiGas(player);
                    if (doneKGSom) sendThanhTichKhiGas(player);
                }
                removeText = true;
            }
            sendCountdown(now);
        } else if (isSpawnDrLychee && !isDoneSpawnBoss) {
            initBoss();
            isDoneSpawnBoss = true;
        }
    }

    private void startCountdown(long now) {
        if (finishAt == 0) {
            finishAt = now + 60000;
            sendTextThongBaoSapKetThuc = true;
            timeSendThongBaoKhiGas = 0;
        }
    }

    public void openKhiGasHuyDiet(Player plOpen, Clan clan, byte level) {
        synchronized (this) {
            if (isOpened || clan.khiGas != null) return;
            this.level = level;
            this.lastTimeOpen = System.currentTimeMillis();
            this.clan = clan;
            this.clan.timeOpenKhiGas = this.lastTimeOpen;
            this.clan.playerOpenKhiGas = plOpen;
            this.clan.khiGas = this;
            finishAt = 0;
            doneKGSom = false;
            removeText = false;
            sendTextThongBaoSapKetThuc = false;
            timeSendThongBaoKhiGas = 0;
            isSpawnDrLychee = false;
            isDoneSpawnBoss = false;
            resetKhiGas();
            this.isOpened = true;
        }
        ChangeMapService.gI().goToKhiGas(plOpen); // xíu sửa
        sendTextKhiGasHuyDiet();
    }

    private void resetKhiGas() {
        for (Zone zone : zones) {
            zone.clearItems();
            for (TrapMap trap : zone.trapMaps) {
                trap.dame = this.level * 10000;
            }
        }
        for (Zone zone : zones) {
            for (Mob m : zone.mobs) {
                if (m instanceof Octopus) {
                    m.location.x = 740;
                    m.location.y = 576;
                }
                if (m instanceof GuardRobot) {
                    m.location.x = 550;
                    m.location.y = 336;
                }
                MobService.gI().initMobKhiGas(m, this.level); // xíu sửa
                MobService.gI().hoiSinhMob(m);
            }
        }
        for (BossKhiGasHuyDiet boss : bosses) {
            boss.leaveMap();
        }
        this.bosses.clear();
        // initBoss();
    }

    private void initBoss() {
        this.bosses.add(new DrLychee(this));
    }

    public void doneKG_byAdmin() {
        finish();
    }

    // kết thúc bản đồ kho báu
    private synchronized void finish() {
        if (!isOpened) return;
        List<Player> plOutDT = new ArrayList();
        for (Zone zone : zones) {
            List<Player> players = zone.getPlayers();
            synchronized (players) {
                for (Player pl : players) {
                    plOutDT.add(pl);
                }
            }
        }
        for (Player pl : plOutDT) {
            ChangeMapService.gI().changeMapBySpaceShip(pl, 0, -1, 568);
            ItemTimeService.gI().removeTextKhiGas(pl);
        }
        for (BossKhiGasHuyDiet boss : new ArrayList<>(bosses)) boss.leaveMap();
        bosses.clear();
        for (Zone zone : zones) zone.clearItems();
        if (this.clan != null) this.clan.khiGas = null;
        this.clan = null;
        this.isOpened = false;

    }

    public Zone getMapById(int mapId) {
        for (Zone zone : zones) {
            if (zone.map.mapId == mapId) {
                return zone;
            }
        }
        return null;
    }

    public synchronized void checkTimeKhiGas() {
        startCountdown(System.currentTimeMillis());
        sendThongBaoKhiGasHuyDiet();
    }

    public void sendThanhTichKhiGas(Player pl) {
        // long timeDoneBDKB;
        // timeDoneBDKB = System.currentTimeMillis() - pl.clan.timeOpenBanDoKhoBau;
        // int levelDoneBDKB;
        // levelDoneBDKB = pl.clan.banDoKhoBau.level;
        // if (levelDoneBDKB > pl.clan.levelDoneBanDoKhoBau) {
        // pl.clan.levelDoneBanDoKhoBau = levelDoneBDKB;
        // pl.clan.thoiGianHoanThanhBDKB = timeDoneBDKB;
        // System.out.println("levelDoneBDKB: " + levelDoneBDKB);
        // System.out.println("timeDoneBDKB: " + timeDoneBDKB);
        // } else if (levelDoneBDKB == pl.clan.levelDoneBanDoKhoBau) {
        // if (timeDoneBDKB < pl.clan.thoiGianHoanThanhBDKB) {
        // pl.clan.thoiGianHoanThanhBDKB = timeDoneBDKB;
        // }
        // }
        // pl.clan.updatethanhTichBDKB(pl.clan.id);
        // pl.clan.updatethanhTichBDKBForLeader();
        // pl.clan.updateThongTinLeader(pl.clan.id);
    }

    public synchronized void sendThongBaoKhiGasHuyDiet() {
        sendCountdown(System.currentTimeMillis());
    }

    private void sendCountdown(long now) {
        if (!sendTextThongBaoSapKetThuc || clan == null || now - timeSendThongBaoKhiGas < 10000) return;
        timeSendThongBaoKhiGas = now;
        long seconds = Math.max(0, (finishAt - now + 999) / 1000);
        for (Player player : new ArrayList<>(clan.membersInGame)) {
            if (player.zone != null && zones.contains(player.zone)) {
                Service.getInstance().sendThongBao(player, "Về làng Aru sau " + seconds + " giây nữa");
            }
        }
    }

    public static void addZone(int idBanDo, Zone zone) {
        KHI_GAS.get(idBanDo).zones.add(zone);
    }

    private void sendTextKhiGasHuyDiet() {
        for (Player pl : this.clan.membersInGame) {
            ItemTimeService.gI().sendTextKhiGas(pl);
        }
    }
}
