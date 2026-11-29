package nro.services;

import nro.models.item.Item;
import nro.models.map.Zone;
import nro.models.map.phoban.KhiGas;
import nro.models.mob.Mob;
import nro.models.player.Player;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class KhiGasHuyDietService {

    private static KhiGasHuyDietService i;

    private KhiGasHuyDietService() {

    }

    public static synchronized KhiGasHuyDietService gI() {
        if (i == null) {
            i = new KhiGasHuyDietService();
        }
        return i;
    }

    public Zone getMapKhiGasHuyDiet(Player player, int mapId) {
        if (player.zone == null || player.nPoint.power < KhiGas.POWER_CAN_GO_TO_KHI_GAS) return null;
        if (MapService.gI().isMapKhiGas(player.zone.map.mapId) && !player.isAdmin()) {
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
        if (player.clan != null && player.clan.khiGas != null && player.clan.khiGas.isOpened) {
            for (Zone z : player.clan.khiGas.zones) {
                if (z.map.mapId == mapId) {
                    zone = z;
                    break;
                }
            }
        }
        return zone;
    }

    public synchronized void openKhiGas(Player player, byte level) {
        if (player.isDie() || player.nPoint.power < KhiGas.POWER_CAN_GO_TO_KHI_GAS) return;
        if (level >= 1 && level <= 110) {
            if (player.clan != null && player.clan.khiGas == null) {
                Item item = InventoryService.gI().findItemBagByTemp(player, 611);
                if (item == null || item.quantity <= 0) {
                    Service.getInstance().sendThongBao(player, "Cần bản đồ kho báu để mở phó bản");
                    return;
                }
                KhiGas khiGas = null;
                for (KhiGas kghd : KhiGas.KHI_GAS) {
                    if (!kghd.isOpened) {
                        khiGas = kghd;
                        break;
                    }
                }
                if (khiGas != null) {
                    synchronized (player) {
                        if (!player.inventory.itemsBag.contains(item) || !item.isNotNullItem() || item.quantity <= 0) return;
                        InventoryService.gI().subQuantityItemsBag(player, item, 1);
                    }
                    khiGas.openKhiGasHuyDiet(player, player.clan, level);
                    InventoryService.gI().sendItemBags(player);
                } else {
                    Service.getInstance().sendThongBao(player, "Đang quá tải, hãy quay lại sau 30 phút");
                }
            } else {
                Service.getInstance().sendThongBao(player, "Không thể thực hiện");
            }
        } else {
            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
        }
    }
}
