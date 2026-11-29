package nro.services;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import nro.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemTemplate;
import nro.models.player.Player;
import nro.models.shop.ItemShop;
import nro.utils.Log;

/** Paid gift/event paths charge green gems only after a successful grant. */
public final class GiftShopService {
    enum Result { SUCCESS, INVALID_LISTING, NEED_SSJ4, NO_GEMS, NO_POWER, FULL, NOT_READY }
    private GiftShopService() { }

    private static boolean target(int id) {
        return id == GogetaRewards.ID || id >= 3000 && id <= 3004 || id == 3091 || id == 3092;
    }

    static int price(ItemTemplate template) {
        if (template == null) return -1;
        if (template.id == GogetaRewards.ID) return template.type == 5 && template.iconID == 14047 ? GogetaRewards.PRICE : -1;
        LuckyGiftRewards.Kind kind = LuckyGiftRewards.kind(template);
        if (kind == null) return -1;
        return switch (kind) {
            case GOKU_NORMAL, CADIC_NORMAL -> 50;
            case BLACK -> 500;
            default -> 100;
        };
    }

    public static boolean buy(Player player, ItemShop listing) {
        if (listing == null || listing.temp == null || !target(listing.temp.id)) return false;
        Result result = purchase(player, listing, System.currentTimeMillis(), spec -> {
            Item reward = spec.templateId() == GogetaRewards.ID ? LuckyGiftService.buildReward(spec)
                    : ItemService.gI().createNewItem((short) spec.templateId());
            if (!LuckyGiftService.visualReady(reward.template)) throw new IllegalStateException("Missing purchase visuals");
            return reward;
        });
        if (result == Result.SUCCESS) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendMoney(player);
            Service.gI().sendThongBao(player, "Mua thành công " + listing.temp.name);
        } else {
            Service.gI().sendThongBao(player, switch (result) {
                case NEED_SSJ4 -> "Cần sở hữu đủ Goku SSJ4 và Cadic SSJ4 còn hạn để mua Gogeta SSJ4";
                case NO_GEMS -> "Bạn không đủ ngọc xanh";
                case NO_POWER -> "Bạn chưa đủ sức mạnh để mua vật phẩm này";
                case FULL -> "Bạn cần ít nhất 1 ô trống hành trang";
                case INVALID_LISTING -> "Mặt hàng chưa được cấu hình đúng giá tại Santa";
                default -> "Vật phẩm chưa đủ dữ liệu, vui lòng thử lại sau";
            });
        }
        return true;
    }

    static Result purchase(Player player, ItemShop listing, long now,
                           Function<LuckyGiftRewards.Reward, Item> factory) {
        int cost = price(listing.temp);
        if (cost < 0 || player.iDMark.getShopId() != ConstNpc.SHOP_SANTA_0
                || listing.gold != 0 || listing.gem != cost || listing.itemExchange >= 0
                || listing.tabShop == null || listing.tabShop.shop == null
                || listing.tabShop.shop.npcId != ConstNpc.SANTA || listing.tabShop.shop.shopOrder != 0) return Result.INVALID_LISTING;
        synchronized (player.inventory.itemsBag) {
            if (player.nPoint.power < listing.temp.strRequire) return Result.NO_POWER;
            if (InventoryService.gI().getCountEmptyBag(player) == 0) return Result.FULL;
            if (player.inventory.gem < cost) return Result.NO_GEMS;
            LuckyGiftRewards.Reward spec;
            if (listing.temp.id == GogetaRewards.ID) {
                var inherited = GogetaRewards.inherit(player, now);
                if (inherited.isEmpty()) return Result.NEED_SSJ4;
                spec = inherited.get();
            } else spec = new LuckyGiftRewards.Reward(listing.temp.id, LuckyGiftRewards.Namespace.CURRENT, 1, List.of());
            Item reward;
            try {
                reward = factory.apply(spec);
                if (reward == null || !reward.isNotNullItem() || reward.getId() != spec.templateId() || reward.quantity != 1) return Result.NOT_READY;
                if (!LuckyGiftService.addReward(player.inventory.itemsBag, reward)) return Result.FULL;
            } catch (RuntimeException error) {
                Log.error(GiftShopService.class, error);
                return Result.NOT_READY;
            }
            player.inventory.subGem(cost);
            return Result.SUCCESS;
        }
    }

    public static List<ItemOption> preview(Player player) {
        List<ItemOption> options = new ArrayList<>();
        GogetaRewards.inherit(player, System.currentTimeMillis()).ifPresent(spec -> {
            for (var bonus : spec.bonuses()) options.add(new ItemOption(bonus.optionId(), bonus.value()).format());
        });
        return options;
    }
}
