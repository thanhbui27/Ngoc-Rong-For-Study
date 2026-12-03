package nro.services;

import nro.models.map.Zone;
import nro.models.map.phoban.DoanhTrai;
import nro.models.mob.Mob;
import nro.models.player.Player;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class DoanhTraiService {

    private static DoanhTraiService i;

    private DoanhTraiService() {

    }

    public static synchronized DoanhTraiService gI() {
        if (i == null) {
            i = new DoanhTraiService();
        }
        return i;
    }

    public Zone getMapDoanhTrai(Player player, int mapId) {
        if (MapService.gI().isMapDoanhTrai(player.zone.map.mapId) && !player.isAdmin()) {
            boolean canJoin = true;
            for (Mob mob : player.zone.mobs) {
                if (!mob.isDie()) {
                    canJoin = false;
                    break;
                }
            }
            if (canJoin) {
                for (Player boss : player.zone.getBosses()) {
                    if (!boss.isDie()) {
                        canJoin = false;
                        break;
                    }
                }
            }
            if (!canJoin) {
                return null;
            }
        }
        Zone zone = null;
        if (player.clan != null && player.clan.doanhTrai != null && player.clan.doanhTrai.isOpened) {
            for (Zone z : player.clan.doanhTrai.zones) {
                if (z.map.mapId == mapId) {
                    zone = z;
                    break;
                }
            }
        }
        return zone;
    }

    public synchronized void joinDoanhTrai(Player player) {
        if (player == null || player.zone == null || player.zone.map.mapId != 27 || player.isDie()
                || player.clan == null || player.clanMember == null || player.clan.members.size() < 5
                || System.currentTimeMillis()/1000-player.clanMember.joinTime < 2*86400L) return;
        Zone entrance = getMapDoanhTrai(player,53);
        if (entrance != null) nro.services.func.ChangeMapService.gI().changeMap(player,entrance,35,432);
    }

    public synchronized void openDoanhTrai(Player player) {
        if (player.clan != null) player.clan.refreshDungeonDailyLimits(System.currentTimeMillis());
        if (player.clan == null || player.zone == null || player.zone.map.mapId != 27
                || player.clan.members.size() < 5 || player.clanMember == null
                || System.currentTimeMillis() / 1000 - player.clanMember.joinTime < 2 * 86400L) return;
        long teammates;
        synchronized (player.zone.getPlayers()) {
            teammates = player.zone.getPlayers().stream().filter(other -> other != player && other.clan == player.clan
                    && other.location.x >= 1285 && other.location.x <= 1645 && !other.isDie()).count();
        }
        if (teammates < 2 || player.isDie()) return;
        if (player.clan != null && player.clan.doanhTrai == null
                && !player.clan.haveGoneDoanhTrai) {
            DoanhTrai doanhTrai = null;
            for (DoanhTrai dt : DoanhTrai.DOANH_TRAIS) {
                if (!dt.isOpened) {
                    doanhTrai = dt;
                    break;
                }
            }
            if (doanhTrai != null) {
                doanhTrai.openDoanhTrai(player, player.clan);
            } else {
                Service.getInstance().sendThongBao(player, "Doanh trại đã đầy, vui lòng quay lại sau");
            }
        } else {
            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
        }
    }

}
