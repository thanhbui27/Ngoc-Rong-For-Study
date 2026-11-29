package nro.services;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import nro.models.item.CostumeAppearance;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemTemplate;
import nro.models.item.VisualEquipment;
import nro.models.player.Player;
import nro.utils.Log;

public final class LuckyGiftService {
    private LuckyGiftService() { }

    /** Returns true for a recognized gift, including attempts that cannot award it. */
    public static boolean open(Player player, Item gift) {
        LuckyGiftRewards.Kind kind = LuckyGiftRewards.kind(gift.template);
        if (kind == null) return false;
        synchronized (player.inventory.itemsBag) {
            List<Item> bag = player.inventory.itemsBag;
            if (!owns(bag, gift)) return true;
            if (InventoryService.gI().getCountEmptyListItem(bag) == 0) {
                Service.gI().sendThongBao(player, "Bạn cần ít nhất 1 ô trống hành trang để mở quà");
                return true;
            }
            Item reward;
            try {
                reward = buildReward(LuckyGiftRewards.roll(kind, ThreadLocalRandom.current()));
                if (!visualReady(reward.template)) {
                    throw new IllegalStateException("Missing visual mapping for reward " + reward.getId());
                }
            } catch (RuntimeException error) {
                Log.error(LuckyGiftService.class, error);
                Service.gI().sendThongBao(player, "Phần thưởng chưa đủ dữ liệu, vui lòng thử lại sau");
                return true;
            }
            String name = reward.template.name;
            int quantity = reward.quantity;
            String giftName = gift.template.name;
            if (grant(bag, gift, reward)) {
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendThongBao(player, "Bạn nhận được " + quantity + " " + name + " từ " + giftName);
            } else {
                Service.gI().sendThongBao(player, "Không thể nhận quà, vui lòng kiểm tra hành trang");
            }
        }
        return true;
    }

    static boolean visualReady(ItemTemplate template) {
        return switch (template.type) {
            case 5 -> CostumeAppearance.isReady(template);
            case 18, 21 -> InventoryService.usesMiniPet(template);
            case 11, 17 -> FlagBagService.gI().forItem(template) != null;
            case 23, 24 -> VisualEquipment.mount(template, 0, VisualEquipment::mountImages) >= 0;
            default -> true;
        };
    }

    static Item buildReward(LuckyGiftRewards.Reward spec) {
        ItemService items = ItemService.gI();
        ItemTemplate template = spec.namespace() == LuckyGiftRewards.Namespace.CURRENT
                ? items.getTemplate(spec.templateId()) : items.getLegacyTemplate(spec.templateId());
        if (!matchesTemplate(spec, template)) throw new IllegalStateException("Missing or mismatched reward template");
        for (LuckyGiftRewards.Bonus bonus : spec.bonuses()) {
            if (items.getItemOptionTemplate(bonus.optionId()) == null) {
                throw new IllegalStateException("Missing reward option " + bonus.optionId());
            }
        }
        Item reward = items.createNewItem(template.id, spec.quantity());
        for (LuckyGiftRewards.Bonus bonus : spec.bonuses()) {
            reward.itemOptions.add(new ItemOption(bonus.optionId(), bonus.value()));
        }
        return reward;
    }

    private static boolean matchesTemplate(LuckyGiftRewards.Reward spec, ItemTemplate template) {
        if (template == null || template.type < 0) return false;
        if (spec.namespace() == LuckyGiftRewards.Namespace.LEGACY) return true;
        return switch (spec.templateId()) {
            case LuckyGiftRewards.PAN_ID -> template.type == 5 && template.iconID == 16131;
            case LuckyGiftRewards.CHICHI_ID -> template.type == 5 && template.iconID == 16102;
            case LuckyGiftRewards.OTTER_ID -> (template.type == 18 || template.type == 21) && template.iconID == 13877;
            case LuckyGiftRewards.DREAM_DINO_ID -> template.type == 11 && template.iconID == 14242 && template.part == 144;
            case LuckyGiftRewards.DREAM_CLOUD_ID -> template.type == 24 && template.iconID == 14203 && template.part == 44;
            default -> template.type == 5 && MysteryGiftRewards.icon(spec.templateId()) >= 0
                    && template.iconID == MysteryGiftRewards.icon(spec.templateId())
                    || spec.templateId() >= 1813 && spec.templateId() <= 1819
                    && (template.type == 18 || template.type == 21)
                    && template.iconID == 15125 - (spec.templateId() - 1813) * 8;
        };
    }

    private static boolean owns(List<Item> bag, Item gift) {
        return gift != null && gift.isNotNullItem() && gift.quantity > 0
                && bag.stream().anyMatch(item -> item == gift);
    }

    /** Add first, consume only after success. Reject stale and repeated use of an empty gift. */
    static boolean grant(List<Item> bag, Item gift, Item reward) {
        if (!owns(bag, gift) || InventoryService.gI().getCountEmptyListItem(bag) == 0) return false;
        if (!addReward(bag, reward)) return false;
        InventoryService.gI().subQuantityItem(bag, gift, 1);
        return true;
    }

    static boolean addReward(List<Item> bag, Item reward) {
        if (InventoryService.gI().getCountEmptyListItem(bag) == 0) return false;
        if (!InventoryService.gI().addItemList(bag, reward, 9999)) {
            // The generic adder rejects the first full matching stack before
            // considering empty slots. Still deliver this roll to an empty slot
            // so players cannot reroll unwanted materials without spending a gift.
            for (int slot = 0; slot < bag.size(); slot++) {
                if (!bag.get(slot).isNotNullItem()) {
                    bag.set(slot, ItemService.gI().copyItem(reward));
                    reward.quantity = 0;
                    break;
                }
            }
            if (reward.quantity != 0) return false;
        }
        return true;
    }
}
