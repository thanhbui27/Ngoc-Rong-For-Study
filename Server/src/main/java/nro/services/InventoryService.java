package nro.services;

import nro.consts.ConstItem;
import nro.manager.PetFollowManager;
import nro.manager.MiniPetManager;
import nro.models.item.Item;
import nro.models.item.CostumeAppearance;
import nro.models.item.ItemOption;
import nro.models.item.ItemTemplate;
import nro.models.item.MinipetTemplate;
import nro.models.map.war.BlackBallWar;
import nro.models.npc.specialnpc.MabuEgg;
import nro.models.npc.specialnpc.MagicTree;
import nro.models.player.Pet;
import nro.models.player.PetFollow;
import nro.models.player.MiniPet;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.utils.Log;
import nro.utils.Util;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * @author 💖 YTB ThanhBN 💖
 *
 */
public class InventoryService {

    private static InventoryService i;

    public static InventoryService gI() {
        if (i == null) {
            i = new InventoryService();
        }
        return i;
    }

    public List<Item> copyItemsBag(Player player) {
        synchronized (player) {
            synchronized (player.inventory.itemsBag) { return copyList(player.inventory.itemsBag); }
        }
    }

    public List<Item> copyList(List<Item> items) {
        List<Item> list = new ArrayList<>();
        for (Item item : items) {
            list.add(ItemService.gI().copyItem(item));
        }
        return list;
    }

    public boolean existItemBag(Player player, int tempId) {
        return existItemInList(player.inventory.itemsBag, tempId);
    }

    private boolean existItemInList(List<Item> list, int tempId) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(list.get(i).template.id, tempId)) {
                return true;
            }
        }
        return false;
    }

    public byte getIndexBag(Player pl, Item it) {
        for (byte i = 0; i < pl.inventory.itemsBag.size(); ++i) {
            Item item = pl.inventory.itemsBag.get(i);
            if (item != null && it.equals(item)) {
                return i;
            }
        }
        return -1;
    }

    public boolean addItemBag(Player player, Item item, int maxQuantity) {
        synchronized (player) {
            if (item == null || !item.isNotNullItem() || item.quantity <= 0) return false;
            if (ItemMapService.gI().isBlackBall(item.template.id)) {
                return BlackBallWar.gI().pickBlackBall(player, item);
            }

            // quả trứng
            if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 568)) {
                if (player.mabuEgg == null) {
                    MabuEgg.createMabuEgg(player);
                }
                return true;
            }

            // tennis spaceship
            if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 453)) {
                player.haveTennisSpaceShip = true;
                return true;
            }
            // đùi gà nướng
            if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 74)) {
                player.nPoint.setFullHpMp();
                PlayerService.gI().sendInfoHpMp(player);
                return true;
            }

            // gold, gem, ruby
            switch (item.template.type) {
                case 9:
                    long amount = item.quantity;
                    if (player.playerIntrinsic.intrinsic != null && player.playerIntrinsic.intrinsic.id == 23) {
                        amount += (long) item.quantity * Math.max(0, player.playerIntrinsic.intrinsic.param1) / 100;
                    }
                    if (amount > player.inventory.getGoldLimit() - player.inventory.gold) return false;
                    player.inventory.gold += amount;
                    Service.getInstance().sendMoney(player);
                    return true;
                case 10:
                    if ((long) player.inventory.gem + item.quantity > Integer.MAX_VALUE) return false;
                    player.inventory.gem += item.quantity;
                    Service.getInstance().sendMoney(player);
                    return true;
                case 34:
                    if ((long) player.inventory.ruby + item.quantity > Integer.MAX_VALUE) return false;
                    player.inventory.ruby += item.quantity;
                    Service.getInstance().sendMoney(player);
                    return true;
            }

            // mở rộng hành trang - rương đồ
            if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 517)) {
                if (player.inventory.itemsBag.size() < 60) {
                    player.inventory.itemsBag.add(ItemService.gI().createItemNull());
                    return true;
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Hành trang của bạn đã đạt tối đa");
                    return false;
                }
            } else if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 518)) {
                if (player.inventory.itemsBox.size() < 60) {
                    player.inventory.itemsBox.add(ItemService.gI().createItemNull());
                    return true;
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Rương đồ của bạn đã đạt tối đa");
                    return false;
                }
            } else if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 988)) {
                if (player.inventory.getGoldLimit() < 10000000000L) {
                    player.inventory.goldLimit += 100000000;
                    Service.getInstance().sendThongBao(player, "Giới hạn vàng của bạn đã tăng lên 100Tr\n"
                            + "Giới hạn vàng hiện tại của bạn là " + Util.numberToMoney(player.inventory.getGoldLimit()));
                    return true;
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Giới hạn vàng của bạn đã đạt tối đa");
                    return false;
                }
            }
            return addItemList(player.inventory.itemsBag, item, maxQuantity);
        }
    }

    /** Stage the complete reward before consuming one owned gift or changing currency. No UI side effects. */
    public boolean exchangeRewards(Player player, Item gift, List<Item> rewards, long gold, int gem, int ruby) {
        synchronized (player) {
            if (player.isUseMaBaoVe) return false;
            List<Item> bag = player.inventory.itemsBag;
            List<Item> staged = copyList(bag);
            if (gold < 0 || gem < 0 || ruby < 0) return false;
            long gems = gem, rubies = ruby;
            if (gift != null) {
                int index = bag.indexOf(gift);
                if (index < 0 || !gift.isNotNullItem() || gift.quantity <= 0) return false;
                Item remaining = staged.get(index);
                if (--remaining.quantity == 0) staged.set(index, ItemService.gI().createItemNull());
            }
            for (Item reward : rewards) {
                if (reward == null || !reward.isNotNullItem() || reward.quantity <= 0
                        || reward.itemOptions.stream().anyMatch(o -> o == null || o.optionTemplate == null)) return false;
                switch (reward.template.type) {
                    case 9 -> {
                        long amount = reward.quantity;
                        if (player.playerIntrinsic.intrinsic != null && player.playerIntrinsic.intrinsic.id == 23)
                            amount += (long)reward.quantity * Math.max(0, player.playerIntrinsic.intrinsic.param1) / 100;
                        if (gold > Long.MAX_VALUE - amount) return false;
                        gold += amount;
                    }
                    case 10 -> gems += reward.quantity;
                    case 34 -> rubies += reward.quantity;
                    default -> {
                        if (!addItemList(staged, ItemService.gI().copyItem(reward), 0)) return false;
                    }
                }
            }
            if (player.inventory.gold < 0 || player.inventory.gem < 0 || player.inventory.ruby < 0
                    || gold > player.inventory.getGoldLimit() - player.inventory.gold
                    || gems > Integer.MAX_VALUE - (long)player.inventory.gem
                    || rubies > Integer.MAX_VALUE - (long)player.inventory.ruby) return false;
            synchronized (bag) { bag.clear(); bag.addAll(staged); }
            player.inventory.gold += gold; player.inventory.gem += (int)gems; player.inventory.ruby += (int)rubies;
            return true;
        }
    }

    public boolean addItemBody(Player player, Item item) {
        return addItemList2(player.inventory.itemsBody, item);
    }

    public boolean addItemList2(List<Item> items, Item itemAdd) {
        if (!items.get(itemAdd.template.type).isNotNullItem()) {
            items.set(itemAdd.template.type, ItemService.gI().copyItem(itemAdd));
            itemAdd.quantity = 0;
            return true;
        }
        return false;
    }

    public boolean addItemBox(Player player, Item item, int maxQuantity) {
        synchronized (player) {
            return addItemList(player.inventory.itemsBox, item, maxQuantity);
        }
    }

    public boolean addItemBody(Player player, Item item, int maxQuantity) {
        return addItemList(player.inventory.itemsBody, item, maxQuantity);
    }

    public boolean addItemNotUpToUpQuantity(List<Item> items, Item item) {
        if (items == null || item == null || !item.isNotNullItem() || item.quantity <= 0) return false;
        synchronized (items) {
            if (items.contains(item)) return false;
            List<Item> emptySlots = new ArrayList<>();
            for (Item existing : items) {
                if (!existing.isNotNullItem()) emptySlots.add(ItemService.gI().createItemNull());
            }
            // Keep separate reward rolls, but apply the normal per-item quantity rules.
            if (isCurrency(item)) {
                if (emptySlots.isEmpty()) return false;
                emptySlots.set(0, ItemService.gI().copyItem(item));
            } else if (!addItemList(emptySlots, ItemService.gI().copyItem(item), 0)) return false;
            int next = 0;
            for (int i = 0; i < items.size() && next < emptySlots.size(); i++) {
                if (!items.get(i).isNotNullItem()) items.set(i, emptySlots.get(next++));
            }
            return true;
        }
    }

    public boolean addItemList(List<Item> items, Item item, int maxQuantity) {
        if (items == null || item == null || !item.isNotNullItem() || item.quantity <= 0 || maxQuantity < 0) return false;
        synchronized (items) {
            if (items.contains(item)) return false;
            int optionId = isItemIncrementalOption(item);
            if (optionId != -1) {
                ItemOption incoming = item.itemOptions.stream().filter(o -> o.optionTemplate.id == optionId).findFirst().orElse(null);
                if (incoming == null || incoming.param <= 0) return false;
                for (Item existing : items) {
                    if (existing.isNotNullItem() && nro.models.item.ItemIdAliases.same(existing.template.id, item.template.id)
                            && sameOptions(existing, item, optionId)) {
                        ItemOption current = existing.itemOptions.stream().filter(o -> o.optionTemplate.id == optionId).findFirst().orElse(null);
                        if (current != null) {
                            long total = (long) current.param + incoming.param;
                            if (total > Integer.MAX_VALUE) return false;
                            current.param = (int) total;
                            item.quantity = 0;
                            return true;
                        }
                    }
                }
            }
            boolean stackable = isItemIncremental(item) && optionId == -1;
            int limit = stackable ? stackLimit(item, maxQuantity) : 1;
            long capacity = 0;
            for (Item existing : items) {
                if (!existing.isNotNullItem()) capacity += limit;
                else if (stackable && canStack(existing, item)) capacity += Math.max(0L, (long) limit - existing.quantity);
            }
            if (capacity < item.quantity) return false;
            int remaining = item.quantity;
            if (stackable) {
                for (Item existing : items) {
                    if (existing.isNotNullItem() && canStack(existing, item)) {
                        int amount = (int) Math.min(remaining, Math.max(0L, (long) limit - existing.quantity));
                        existing.quantity += amount;
                        remaining -= amount;
                    }
                }
            }
            for (int i = 0; i < items.size() && remaining > 0; i++) {
                if (!items.get(i).isNotNullItem()) {
                    Item added = ItemService.gI().copyItem(item);
                    added.quantity = Math.min(remaining, limit);
                    if (added.itemOptions.isEmpty()) added.itemOptions.add(new ItemOption(73, 0));
                    items.set(i, added);
                    remaining -= added.quantity;
                }
            }
            item.quantity = 0;
            return true;
        }
    }

    private int stackLimit(Item item, int maxQuantity) {
        if (maxQuantity == 0 || item.template.type == 14) return Integer.MAX_VALUE;
        return switch (item.template.behaviorId()) {
            case ConstItem.MANH_DA_VUN -> Integer.MAX_VALUE;
            case 457, 590, 462, 472, 903, 900, 2144, 2138, 1071, 1072, 1073, 934, 2130, 2013, 2014, 2015 -> Integer.MAX_VALUE;
            default -> maxQuantity;
        };
    }

    private boolean canStack(Item first, Item second) {
        return nro.models.item.ItemIdAliases.same(first.template.id, second.template.id)
                && sameOptions(first, second, -1)
                && (first.itemOptions.stream().noneMatch(o -> o.optionTemplate.id == 93) || first.createTime == second.createTime);
    }

    private boolean sameOptions(Item first, Item second, int ignoredId) {
        List<ItemOption> unmatched = new ArrayList<>(second.itemOptions);
        unmatched.removeIf(o -> o.optionTemplate.id == ignoredId || o.optionTemplate.id == 73);
        for (ItemOption option : first.itemOptions) {
            int id = option.optionTemplate.id;
            if (id == ignoredId || id == 73) continue;
            int match = -1;
            for (int i = 0; i < unmatched.size(); i++) {
                ItemOption other = unmatched.get(i);
                if (id == other.optionTemplate.id && option.param == other.param && option.activeCard == other.activeCard) {
                    match = i; break;
                }
            }
            if (match == -1) return false;
            unmatched.remove(match);
        }
        return unmatched.isEmpty();
    }

    public boolean sameItem(Item first, Item second) {
        if (first == null || second == null) return first == second;
        if (!first.isNotNullItem() || !second.isNotNullItem()) return first.isNotNullItem() == second.isNotNullItem();
        return first.template.id == second.template.id && first.quantity == second.quantity
                && first.createTime == second.createTime && sameOptions(first, second, -1);
    }

    private boolean isItemIncremental(Item item) { // item cộng dồn số lượng
        if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 454)
                || nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 921)
                || nro.models.item.ItemIdAliases.sameLegacy(item.template.id, ConstItem.BINH_HUT_NANG_LUONG)) {
            return false;
        }
        switch (item.template.type) {
            case 99: // vật phẩm hỗ trợ
            case 8: // vật phẩm nhiệm vụ
            case 12: // ngọc rồng
            case 30: // sao pha lê
            case 6: // đậu thần
            case 29: // item time, đồ ăn
            case 25: // rađa dò ngọc namếc
            case 27: // đồ tạp
                if (isminipet(item.template.id)) {
                    return false;
                }
            case 33: // mảnh rada
            case 14: // đá nâng cấp
            case 15: // mảnh đá vụn
            case 50: // vé đổi đồ hủy diệt
                return true;
            default:
                return false;
        }
    }

    private boolean isCurrency(Item item) {
        return item.template.type == 9 || item.template.type == 10 || item.template.type == 34;
    }

    private byte isItemIncrementalOption(Item item) { // trả về id option template
        int temp = item.template.behaviorId();
        byte opp = -1;
        switch (temp) {
            case 521:
                opp = 1;
                break;
            case 933:
                opp = 31;
                break;
            default:
                break;
        }
        return opp;
    }

    public void throwItem(Player player, int where, int index) {
        synchronized (player) {
            Item itemThrow = null;
            if (where == 0) {
                if (index >= 0 && index < player.inventory.itemsBody.size()) {
                    itemThrow = player.inventory.itemsBody.get(index);
                    if (itemThrow.isNotNullItem()) {
                        removeItemBody(player, index);
                        sendItemBody(player);
                    }
                }
            } else if (where == 1) {
                if (index >= 0 && index < player.inventory.itemsBag.size()) {
                    itemThrow = player.inventory.itemsBag.get(index);
                    if (itemThrow.isNotNullItem()) {
                        if (itemThrow.template.behaviorId() != 457) {
                            removeItemBag(player, index);
                            sortItemBag(player);
                            sendItemBags(player);
                        } else {
                            Service.getInstance().sendThongBao(player, "Thưa ngài");
                        }
                    }
                }
            }
            if (itemThrow == null || !itemThrow.isNotNullItem()) {
                return;
            } else {
                Service.getInstance().point(player);
            }

            // ItemMap itemMap = new ItemMap(player.map, itemThrow.template.id,
            // itemThrow.quantity, player.location.x, player.location.y, player.id);
            // itemMap.options = itemThrow.itemOptions;
            // Service.getInstance().dropItemMap(player.map, itemMap);
            Service.getInstance().Send_Caitrang(player);
        }
    }

    public void arrangeItems(List<Item> list) {
        for (int i = 0; i < list.size() - 1; i++) {
            if (!list.get(i).isNotNullItem()) {
                int indexSwap = -1;
                for (int j = i + 1; j < list.size(); j++) {
                    if (list.get(j).isNotNullItem()) {
                        indexSwap = j;
                        break;
                    }
                }
                if (indexSwap != -1) {
                    Item sItem = ItemService.gI().createItemNull();
                    list.set(i, list.get(indexSwap));
                    list.set(indexSwap, sItem);
                } else {
                    break;
                }
            }
        }
    }

    /** Repair old stacks in existing slots, preserving any overflow until space is available. */
    public void normalizeItemStacks(List<Item> items) {
        synchronized (items) {
            for (int i = 0; i < items.size(); i++) {
                Item fragment = items.get(i);
                if (!fragment.isNotNullItem() || fragment.quantity <= 0
                        || fragment.template.behaviorId() != ConstItem.MANH_DA_VUN) continue;
                for (int j = 0; j < i && fragment.quantity > 0; j++) {
                    Item target = items.get(j);
                    if (!target.isNotNullItem() || !canStack(target, fragment)) continue;
                    int moved = (int) Math.min(fragment.quantity, Math.max(0L, (long) Integer.MAX_VALUE - target.quantity));
                    target.quantity += moved;
                    fragment.quantity -= moved;
                }
                if (fragment.quantity == 0) items.set(i, ItemService.gI().createItemNull());
            }
            for (Item item : items) {
                if (!item.isNotNullItem() || item.quantity <= 1 || isCurrency(item) || isItemIncremental(item)
                        || isItemIncrementalOption(item) != -1) continue;
                for (int i = 0; i < items.size() && item.quantity > 1; i++) {
                    if (!items.get(i).isNotNullItem()) {
                        Item single = ItemService.gI().copyItem(item);
                        single.quantity = 1;
                        items.set(i, single);
                        item.quantity--;
                    }
                }
            }
        }
    }

    private Item putItemBag(Player player, Item item) {
        for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
            if (!player.inventory.itemsBag.get(i).isNotNullItem()) {
                player.inventory.itemsBag.set(i, item);
                Item sItem = ItemService.gI().createItemNull();
                return sItem;
            }
        }
        return item;
    }

    private Item putItemBox(Player player, Item item) {
        for (int i = 0; i < player.inventory.itemsBox.size(); i++) {
            if (!player.inventory.itemsBox.get(i).isNotNullItem()) {
                player.inventory.itemsBox.set(i, item);
                Item sItem = ItemService.gI().createItemNull();
                return sItem;
            }
        }
        return item;
    }

    // ==========================================================================
    static boolean usesMiniPet(ItemTemplate template) {
        if (template.type != 18 && template.type != 21) {
            return false;
        }
        MinipetTemplate mapping = MiniPetManager.gI().findByID(template.id);
        return mapping != null && mapping.getHead() >= 0 && mapping.getBody() >= 0
                && mapping.getLeg() >= 0;
    }

    private boolean costumeReady(Player player, Item item) {
        if (CostumeAppearance.isReady(item.template)) return true;
        Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                "Cải trang " + item.getId() + " chưa có đủ dữ liệu ngoại hình, chưa thể mặc.");
        return false;
    }

    private boolean isAllowedPetEquipmentType(Pet pet, byte type) {
        if (type >= 0 && type <= 5) {
            return true;
        }
        return pet.isGen2 && (type == 11 || type == 17 || type == 18 || type == 21
                || type == 23 || type == 24 || type == 72);
    }

    private Item putItemBody(Player player, Item item) {
        Item sItem = item;
        if (item.quantity != 1) {
            Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                    "Hãy chừa ô trống trong hành trang hoặc rương để tách trang bị trước khi mặc.");
            return sItem;
        }
        try {
            byte type = item.getType();
            if (item.isNotNullItem()) {
                boolean gen2Pet = player.isPet && ((Pet) player).isGen2;
                if (type == 5 && !costumeReady(player, item)) return sItem;
                boolean missing = (type == 0 && !nro.models.item.VisualEquipment.clothingPart(item.template.part, 1))
                        || (type == 1 && !nro.models.item.VisualEquipment.clothingPart(item.template.part, 2))
                        || ((type == 23 || type == 24) && nro.models.item.VisualEquipment.mount(
                        item.template, player.gender, nro.models.item.VisualEquipment::mountImages) < 0)
                        || ((type == 11 || type == 17) && FlagBagService.gI().forItem(item.template) == null)
                        || (type == 39 && !nro.models.item.VisualEquipment.effect(item.template.part));
                if (missing) {
                    Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                            "Vật phẩm " + item.getId() + " chưa có đủ dữ liệu ngoại hình, chưa thể trang bị.");
                    return sItem;
                }
                if (type == 72 && (!player.isPet || gen2Pet)) {
                    int slot = gen2Pet ? Pet.GEN2_SLOT_PET : 10;
                    List<Item> itemsBody = player.inventory.itemsBody;
                    if (itemsBody.size() > slot) {
                        sItem = itemsBody.get(slot);
                        itemsBody.set(slot, item);
                    }
                } else if (type >= 0 && type <= 5 || type == 32 || type == 11 || type == 17
                        || type == 23 || type == 24 || type == 35
                        || type == 21 && (!player.isPet || gen2Pet)
                        || type == 18 && (!player.isPet || gen2Pet) && usesMiniPet(item.template) || type == 39) {
                    if (item.template.gender == player.gender || item.template.gender == 3) {
                        if (nro.models.item.ItemIdAliases.sameLegacy(item.getId(), ConstItem.QUAN_DI_BIEN)) {
                            List<Item> itemsBody = player.inventory.itemsBody;
                            if (itemsBody.get(0).isNotNullItem() && itemsBody.get(5).isNotNullItem()) {
                                Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                                        "Vui lòng cởi áo để có thể sử dụng!");
                                return sItem;
                            }
                        }
                        boolean forPet = false;
                        long powerRequire = item.template.strRequire;
                        for (ItemOption io : item.itemOptions) {
                            if (io.optionTemplate.id == 21) {
                                powerRequire = io.param * 1000000000L;
                            } else if (io.optionTemplate.id == 197 && !player.isPet) {
                                forPet = true;
                            }
                        }
                        if (forPet) {
                            Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                                    "Trang bị chỉ dành cho đệ tử!");
                        } else if (player.isPet && !isAllowedPetEquipmentType((Pet) player, type)) {
                            Service.getInstance().sendThongBaoOK(((Pet) player).master,
                                    "Trang bị không phù hợp!");
                        } else if (powerRequire <= player.nPoint.power) {
                            byte index = 0;
                            if (gen2Pet) {
                                switch (type) {
                                    case 0, 1, 2, 3, 4, 5 -> index = type;
                                    case 11, 17 -> index = Pet.GEN2_SLOT_BACK;
                                    case 18, 21 -> index = Pet.GEN2_SLOT_PET;
                                    case 23, 24 -> index = Pet.GEN2_SLOT_MOUNT;
                                }
                            } else {
                                switch (type) {
                                    case 0:
                                    case 1:
                                    case 2:
                                    case 3:
                                    case 4:
                                    case 5:
                                        index = type;
                                        break;
                                    case 32:
                                        index = 6;
                                        break;
                                    case 35:
                                        index = 7;
                                        break;
                                    case 11:
                                    case 17:
                                        index = 8;
                                        break;
                                    case 24:
                                    case 23:
                                        index = 9;
                                        break;
                                    case 21:
                                    case 18:
                                        index = 11;
                                        break;
                                    case 39:
                                        index = 12;
                                        break;
                                }
                            }
                            if (index >= player.inventory.itemsBody.size()) {
                                Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                                        "Trang bị không phù hợp!");
                                return sItem;
                            }
                            sItem = player.inventory.itemsBody.get(index);
                            player.inventory.itemsBody.set(index, item);
                        } else {
                            Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                                    "Sức mạnh không đủ yêu cầu!");
                        }
                    } else {
                        Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                                "Trang bị không phù hợp!");
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player.isPet ? ((Pet) player).master : player,
                            "Trang bị không phù hợp!");
                }
            }
        } catch (Exception e) {
            Log.error(InventoryService.class, e);
        }
        return sItem;
    }

    public void itemBagToBody(Player player, int index) {
        synchronized (player) {
            if (index < 0 || index >= player.inventory.itemsBag.size()) {
                return;
            }
            Item item = player.inventory.itemsBag.get(index);
            if (item.isNotNullItem()) {
                PetFollow pet = null;
                boolean miniPet = usesMiniPet(item.template);
                if ((item.template.type == 18 || item.template.type == 21) && !miniPet) {
                    Service.getInstance().sendThongBaoOK(player,
                            "Pet " + item.getId() + " chưa có đủ dữ liệu hình ảnh hoặc part.");
                    return;
                }
                if (item.template.type == 72) {
                    pet = PetFollowManager.gI().findByID(item.getId());
                    if (pet == null) {
                        Service.getInstance().sendThongBaoOK(player,
                                "Pet " + item.getId() + " chưa được cấu hình trong pet_follow.");
                        return;
                    }
                }
                Item itemSwap = putItemBody(player, item);
                if (itemSwap == item) {
                    return;
                }
                player.inventory.itemsBag.set(index, itemSwap);
                if (miniPet) {
                    MiniPet.callMiniPet(player, item.getId());
                }
                if (pet != null) {
                    player.setPetFollow(pet);
                    PlayerService.gI().sendPetFollow(player);
                }
                if (item.template.type == 39) {
                    if (itemSwap.isNotNullItem() && itemSwap.template.type == 39) {
                        Service.getInstance().removeTitleEffect(player, itemSwap.template.part);
                    }
                    Service.getInstance().sendTitle1(player, item.template.part);
                }
                sendItemBags(player);
                sendItemBody(player);
                player.zone.load_Me_To_Another(player);
                player.zone.loadAnotherToMe(player);
                Service.getInstance().Send_Caitrang(player);
                Service.getInstance().point(player);
                Service.getInstance().sendFlagBag(player);
            }
        }
    }

    public void itemBodyToBag(Player player, int index) {
        synchronized (player) {
            if (index < 0 || index >= player.inventory.itemsBody.size()) {
                return;
            }
            Item item = player.inventory.itemsBody.get(index);
            if (item.isNotNullItem()) {
                Item emptySlot = putItemBag(player, item);
                if (emptySlot == item) {
                    Service.getInstance().sendThongBaoOK(player, "Hành trang đã đầy");
                    return;
                }
                if (item.template.type == 39) {
                    Service.getInstance().removeTitleEffect(player, item.template.part);
                }
                player.inventory.itemsBody.set(index, emptySlot);
                if (index == 10) {
                    player.setPetFollow(null);
                    PlayerService.gI().sendPetFollow(player);
                }
                sendItemBags(player);
                sendItemBody(player);
                player.zone.load_Me_To_Another(player);
                player.zone.loadAnotherToMe(player);
                Service.getInstance().Send_Caitrang(player);
                Service.getInstance().point(player);
                Service.getInstance().sendFlagBag(player);
            }
        }
    }

    public void itemBagToPetBody(Player player, int index) {
        synchronized (player) {
            if (player.pet != null && player.pet.nPoint.power >= 1500000) {
                if (index < 0 || index >= player.inventory.itemsBag.size()) {
                    return;
                }
                Item item = player.inventory.itemsBag.get(index);
                if (item.isNotNullItem()) {
                    PetFollow petFollow = null;
                    boolean miniPet = false;
                    if (player.pet.isGen2) {
                        miniPet = usesMiniPet(item.template);
                        if ((item.template.type == 18 || item.template.type == 21) && !miniPet) {
                            Service.getInstance().sendThongBaoOK(player,
                                    "Pet " + item.getId() + " chưa có đủ dữ liệu hình ảnh hoặc part.");
                            return;
                        }
                        if (item.template.type == 72) {
                            petFollow = PetFollowManager.gI().findByID(item.getId());
                            if (petFollow == null) {
                                Service.getInstance().sendThongBaoOK(player,
                                        "Pet " + item.getId() + " chưa được cấu hình trong pet_follow.");
                                return;
                            }
                        }
                    }
                    Item itemSwap = putItemBody(player.pet, item);
                    if (itemSwap == item) {
                        return;
                    }
                    player.inventory.itemsBag.set(index, itemSwap);
                    if (player.pet.isGen2) {
                        if (miniPet) {
                            if (itemSwap.isNotNullItem() && itemSwap.template.type == 72) {
                                player.pet.setPetFollow(null);
                                PlayerService.gI().sendPetFollow(player.pet);
                            }
                            MiniPet.callMiniPet(player.pet, item.getId());
                        } else if (petFollow != null) {
                            MiniPet.dismissMiniPet(player.pet);
                            player.pet.setPetFollow(petFollow);
                            PlayerService.gI().sendPetFollow(player.pet);
                        } else if (itemSwap.isNotNullItem() && itemSwap.template.type == 72) {
                            player.pet.setPetFollow(null);
                            PlayerService.gI().sendPetFollow(player.pet);
                        }
                    }
                    sendItemBags(player);
                    sendItemBody(player);

                    Service.getInstance().Send_Caitrang(player.pet);
                    Service.getInstance().sendFlagBag(player.pet);
                    if (player.pet.isGen2 && player.pet.zone != null
                            && (item.template.type == 11 || item.template.type == 17
                                    || item.template.type == 23 || item.template.type == 24)) {
                        player.pet.zone.load_Me_To_Another(player.pet);
                    }
                    Service.getInstance().Send_Caitrang(player);
                    Service.getInstance().point(player);
                    Service.getInstance().showInfoPet(player);
                }
            } else {
                Service.getInstance().sendThongBaoOK(player, "Đệ tử phải đạt 1tr5 sức mạnh mới có thể mặc");
            }
        }
    }

    public void itemPetBodyToBag(Player player, int index) {
        synchronized (player) {
            if (player.pet == null || index < 0 || index >= player.pet.inventory.itemsBody.size()) {
                return;
            }
            Item item = player.pet.inventory.itemsBody.get(index);
            if (item.isNotNullItem()) {
                Item emptySlot = putItemBag(player, item);
                if (emptySlot == item) {
                    Service.getInstance().sendThongBaoOK(player, "Hành trang đã đầy");
                    return;
                }
                player.pet.inventory.itemsBody.set(index, emptySlot);
                if (player.pet.isGen2 && index == Pet.GEN2_SLOT_PET) {
                    if (item.template.type == 72) {
                        player.pet.setPetFollow(null);
                        PlayerService.gI().sendPetFollow(player.pet);
                    } else if (item.template.type == 18 || item.template.type == 21) {
                        MiniPet.dismissMiniPet(player.pet);
                    }
                }
                sendItemBags(player);
                sendItemBody(player);
                Service.getInstance().Send_Caitrang(player.pet);
                Service.getInstance().sendFlagBag(player.pet);
                if (player.pet.isGen2 && player.pet.zone != null && index >= Pet.GEN2_SLOT_BACK) {
                    player.pet.zone.load_Me_To_Another(player.pet);
                }
                Service.getInstance().Send_Caitrang(player);
                Service.getInstance().point(player);
                Service.getInstance().showInfoPet(player);
            }
        }
    }

    // --------------------------------------------------------------------------
    public void itemBoxToBodyOrBag(Player player, int index) {
        synchronized (player) {
            if (index < 0 || index >= player.inventory.itemsBox.size()) {
                return;
            }
            Item item = player.inventory.itemsBox.get(index);
            if (item.isNotNullItem()) {
                boolean done = false;
                int bodyIndex = item.template.type == 32 ? 6 : item.template.type;
                if ((item.template.type >= 0 && item.template.type <= 5 || item.template.type == 32)
                        && bodyIndex < player.inventory.itemsBody.size()
                        && !player.inventory.itemsBody.get(bodyIndex).isNotNullItem()) {
                    Item swapped = putItemBody(player, item);
                    if (swapped != item) {
                        player.inventory.itemsBox.set(index, swapped); done = true;
                        sendItemBody(player); Service.getInstance().Send_Caitrang(player); Service.getInstance().point(player);
                    }
                }
                if (!done) {
                    if (addItemBag(player, item, 99)) {
                        player.inventory.itemsBox.set(index, ItemService.gI().createItemNull());
                        sendItemBags(player);
                    }
                }
                sendItemBox(player);
            }
        }
    }

    public void itemBagToBox(Player player, int index) {
        synchronized (player) {
            if (index < 0 || index >= player.inventory.itemsBag.size()) {
                return;
            }
            Item item = player.inventory.itemsBag.get(index);
            if (item.isNotNullItem()) {
                if (addItemBox(player, item, 99)) {
                    if (item.quantity == 0) {
                        Item sItem = ItemService.gI().createItemNull();
                        player.inventory.itemsBag.set(index, sItem);
                    }
                    arrangeItems(player.inventory.itemsBag);
                    sendItemBags(player);
                    sendItemBox(player);
                }
            }
        }
    }

    public void itemBodyToBox(Player player, int index) {
        synchronized (player) {
            if (index < 0 || index >= player.inventory.itemsBody.size()) {
                return;
            }
            Item item = player.inventory.itemsBody.get(index);
            if (item.isNotNullItem()) {
                Item emptySlot = putItemBox(player, item);
                if (emptySlot == item) {
                    Service.getInstance().sendThongBaoOK(player, "Rương đã đầy");
                    return;
                }
                player.inventory.itemsBody.set(index, emptySlot);
                if (item.template.type == 39) {
                    Service.getInstance().removeTitleEffect(player, item.template.part);
                }
                if (index == 10) {
                    player.setPetFollow(null);
                    PlayerService.gI().sendPetFollow(player);
                }
                arrangeItems(player.inventory.itemsBag);
                sendItemBody(player);
                sendItemBox(player);
                player.zone.load_Me_To_Another(player);
                player.zone.loadAnotherToMe(player);
                Service.getInstance().Send_Caitrang(player);
                Service.getInstance().point(player);
                Service.getInstance().sendFlagBag(player);
            }
        }
    }

    // --------------------------------------------------------------------------
    public void subQuantityItemsBag(Player player, Item item, int quantity) {
        synchronized (player) {
            subQuantityItem(player.inventory.itemsBag, item, quantity);
        }
    }

    public void subQuantityItemsBody(Player player, Item item, int quantity) {
        synchronized (player) {
            subQuantityItem(player.inventory.itemsBody, item, quantity);
        }
    }

    public void subQuantityItem(List<Item> items, Item item, int quantity) {
        if (item != null && quantity > 0) {
            for (Item it : items) {
                if (item.equals(it)) {
                    if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 933)) {
                        for (ItemOption io : item.itemOptions) {
                            if (io.optionTemplate.id == 31) {
                                io.param -= quantity;
                                if (io.param <= 0) {
                                    removeItem(items, item);
                                }
                            }
                        }
                        break;
                    } else {
                        it.quantity -= quantity;
                        if (it.quantity <= 0) {
                            removeItem(items, item);
                        }
                    }
                    break;
                }
            }
        }
    }

    public void sortItemBag(Player player) {
        sortItem(player.inventory.itemsBag);
    }

    public void sortItem(List<Item> items) {
        int index = 0;
        for (Item item : items) {
            if (item.isNotNullItem()) {
                items.set(index, item);
                index++;
            }
        }
        for (int i = index; i < items.size(); i++) {
            Item item = ItemService.gI().createItemNull();
            items.set(i, item);
        }
    }

    // --------------------------------------------------------------------------
    public void removeItem(List<Item> items, int index) {
        Item item = ItemService.gI().createItemNull();
        items.set(index, item);
    }

    public void removeItem(List<Item> items, Item item) {
        Item it = ItemService.gI().createItemNull();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equals(item)) {
                items.set(i, it);
                break;
            }
        }
    }

    public void removeItemBag(Player player, int index) {
        removeItem(player.inventory.itemsBag, index);
    }

    public void removeItemBag(Player player, Item item) {
        removeItem(player.inventory.itemsBag, item);
    }

    public void removeItemBody(Player player, int index) {
        removeItem(player.inventory.itemsBody, index);
    }

    public void removeItemPetBody(Player player, int index) {
        removeItemBody(player.pet, index);
    }

    public void removeItemBox(Player player, int index) {
        removeItem(player.inventory.itemsBox, index);
    }

    public Item findItem(List<Item> list, int tempId) {
        for (Item item : list) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, tempId)) {
                return item;
            }
        }
        return null;
    }

    /** Shop exchange IDs were read from SQL and are already current. */
    public Item findCurrentItem(List<Item> list, int currentId) {
        for (Item item : list) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.same(item.template.id, currentId)) return item;
        }
        return null;
    }

    public Item findCurrentItem(Player player, int currentId, int quantity) {
        Item item = findCurrentItem(player.inventory.itemsBag, currentId);
        return item != null && item.quantity >= quantity ? item : null;
    }

    /// item sự kiện
    public Item findVeTangNgoc(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2023))) {
                return item;
            }
        }
        return null;
    }

    public Item findBuaBaoVeNangCap(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2019)) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuKeo(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2013)) && item.quantity >= 10) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuBanh(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2014)) && item.quantity >= 10) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuBingo(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2015)) && item.quantity >= 10) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuGiokeo(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2016)) && item.quantity >= 3) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuVe(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2018)) && item.quantity >= 3) {
                return item;
            }
        }
        return null;
    }

    public Item finditemnguyenlieuHopmaquy(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2017)) && item.quantity >= 3) {
                return item;
            }
        }
        return null;
    }

    public Item finditemBongHoa(Player player, int soluong) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 589)) && item.quantity >= soluong) {
                return item;
            }
        }
        return null;
    }

    public boolean finditemWoodChest(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 570)) {
                return false;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 570)) {
                return false;
            }
        }
        return true;
    }

    public Item finditemKeoGiangSinh(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, 2026)) {
                return item;
            }
        }
        return null;
    }

    public Item findItem(Player player, int id, int quantity) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, id)) && item.quantity >= quantity) {
                return item;
            }
        }
        return null;
    }

    public Item findItemBagByTemp(Player player, int tempId) {
        return findItem(player.inventory.itemsBag, tempId);
    }

    public List<Item> getListItem(Player player, int... items) {
        return player.inventory.itemsBag.stream().filter(i -> in(i, items)).collect(Collectors.toList());
    }

    private boolean in(Item item, int... items) {
        return IntStream.of(items).anyMatch(id -> (item.isNotNullItem() && nro.models.item.ItemIdAliases.sameLegacy(item.template.id, id)));
    }

    public Item findMealChangeDestroyClothes(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (item.template.behaviorId() >= 663 && item.template.behaviorId() <= 667)
                    && item.quantity >= 200) {
                return item;
            }
        }
        return null;
    }

    public Item findTicketChangeDestroyClothes(Player player, byte typeClothe) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.type == 50 && item.template.behaviorId() == (2001 + typeClothe)) {
                return item;
            }
        }
        return null;
    }

    public Item findGodClothesByType(Player player, int type) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.type == type
                    && (item.template.behaviorId() >= 555 && item.template.behaviorId() <= 567)) {
                return item;
            }
        }
        return null;
    }

    // --------------------------------------------------------------------------
    public void sendItemBags(Player player) {
        normalizeItemStacks(player.inventory.itemsBag);
        arrangeItems(player.inventory.itemsBag);
        if (player.nPoint != null) player.nPoint.refreshEquipmentBonuses();
        Message msg;
        try {
            msg = new Message(-36);
            msg.writer().writeByte(0);
            msg.writer().writeByte(player.inventory.itemsBag.size());
            for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
                Item item = player.inventory.itemsBag.get(i);
                if (!item.isNotNullItem()) {
                    msg.writer().writeShort(-1);
                    continue;
                }
                msg.writer().writeShort(item.template.id);
                msg.writer().writeInt(item.quantity);
                msg.writer().writeUTF(item.getInfo());
                msg.writer().writeUTF(item.getContent());
                List<ItemOption> itemOptions = item.getDisplayOptions();
                msg.writer().writeByte(itemOptions.size()); // options
                for (ItemOption o : itemOptions) {
                    msg.writer().writeShort(o.optionTemplate.id);
                    msg.writer().writeShort(o.param);
                }
            }

            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void sendItemBody(Player player) {
        Message msg;
        try {
            msg = new Message(-37);
            msg.writer().writeByte(0);
            msg.writer().writeShort(player.getHead());
            msg.writer().writeByte(player.inventory.itemsBody.size());
            for (Item item : player.inventory.itemsBody) {
                if (!item.isNotNullItem()) {
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeShort(item.template.id);
                    msg.writer().writeInt(item.quantity);
                    msg.writer().writeUTF(item.getInfo());
                    msg.writer().writeUTF(item.getContent());
                    List<ItemOption> itemOptions = item.getDisplayOptions();
                    msg.writer().writeByte(itemOptions.size());
                    for (ItemOption itemOption : itemOptions) {
                        msg.writer().writeShort(itemOption.optionTemplate.id);
                        msg.writer().writeShort(itemOption.param);
                    }
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
        Service.getInstance().Send_Caitrang(player);
    }

    public void sendItemBox(Player player) {
        normalizeItemStacks(player.inventory.itemsBox);
        if (player.nPoint != null) player.nPoint.refreshEquipmentBonuses();
        Message msg;
        try {
            msg = new Message(-35);
            msg.writer().writeByte(0);
            msg.writer().writeByte(player.inventory.itemsBox.size());
            for (Item it : player.inventory.itemsBox) {
                msg.writer().writeShort(it.isNotNullItem() ? it.template.id : -1);
                if (it.isNotNullItem()) {
                    msg.writer().writeInt(it.quantity);
                    msg.writer().writeUTF(it.getInfo());
                    msg.writer().writeUTF(it.getContent());
                    List<ItemOption> itemOptions = it.getDisplayOptions();
                    msg.writer().writeByte(itemOptions.size());
                    for (ItemOption io : itemOptions) {
                        msg.writer().writeShort(io.optionTemplate.id);
                        msg.writer().writeShort(io.param);
                    }
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void openBox(Player player) {
        Message msg;
        try {
            msg = new Message(-35);
            msg.writer().writeByte(1);
            player.sendMessage(msg);
            msg.cleanup();
            TaskService.gI().checkDoneTaskGetItemBox(player);
        } catch (Exception e) {
        }
    }

    public void eatPea(Player player) {
        Item pea = null;
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.type == 6) {
                pea = item;
                break;
            }
        }
        if (pea != null) {
            int hpKiHoiPhuc = 0;
            int lvPea = Integer.parseInt(pea.template.name.substring(13));
            for (ItemOption io : pea.itemOptions) {
                if (io.optionTemplate.id == 2) {
                    hpKiHoiPhuc = io.param * 1000;
                    break;
                }
                if (io.optionTemplate.id == 48) {
                    hpKiHoiPhuc = io.param;
                    break;
                }
            }
            player.nPoint.setHp(player.nPoint.hp + hpKiHoiPhuc);
            player.nPoint.setMp(player.nPoint.mp + hpKiHoiPhuc);
            PlayerService.gI().sendInfoHpMp(player);
            Service.getInstance().sendInfoPlayerEatPea(player);
            if (player.pet != null && player.zone.equals(player.pet.zone) && !player.pet.isDie()) {
                int statima = 100 * lvPea;
                player.pet.nPoint.stamina += statima;
                if (player.pet.nPoint.stamina > player.pet.nPoint.maxStamina) {
                    player.pet.nPoint.stamina = player.pet.nPoint.maxStamina;
                }
                player.pet.nPoint.setHp(player.pet.nPoint.hp + hpKiHoiPhuc);
                player.pet.nPoint.setMp(player.pet.nPoint.mp + hpKiHoiPhuc);
                Service.getInstance().sendInfoPlayerEatPea(player.pet);
                Service.getInstance().chatJustForMe(player, player.pet, "Cảm ơn sư phụ đã cho con đậu thần");
            }
            subQuantityItemsBag(player, pea, 1);
            sendItemBags(player);
        }
    }

    public int addPeaHarvest(Player player, byte level, int quantity) {
        synchronized (player) {
            if (level < 1 || level > MagicTree.PEA_TEMP.length || quantity <= 0) return quantity;
            Item pea = ItemService.gI().createLegacyItem(MagicTree.PEA_TEMP[level - 1], 1);
            pea.itemOptions.add(new ItemOption(level - 1 > 1 ? 2 : 48, MagicTree.PEA_PARAM[level - 1]));
            int remaining = quantity;
            // Inventory transfers remain all-or-nothing; harvest may leave uncollected peas on the tree.
            while (remaining > 0) {
                Item next = ItemService.gI().copyItem(pea);
                if (!addItemBag(player, next, 99) && !addItemBox(player, next, 99)) break;
                remaining--;
            }
            if (remaining < quantity) Service.gI().sendThongBao(player,
                    "Bạn vừa thu hoạch được " + (quantity - remaining) + " hạt " + pea.template.name);
            return remaining;
        }
    }

    public Item getPeaBox(Player player) {
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.type == 6) {
                return item;
            }
        }
        return null;
    }

    private byte getNumPeaBag(Player player) {
        return getNumPea(player.inventory.itemsBag);
    }

    private byte getNumPeaBox(Player player) {
        return getNumPea(player.inventory.itemsBox);
    }

    private byte getNumPea(List<Item> items) {
        byte num = 0;
        for (Item item : items) {
            if (item.isNotNullItem() && item.template.type == 6) {
                num += item.quantity;
            }
        }
        return num;
    }

    public byte getCountEmptyBag(Player player) {
        return getCountEmptyListItem(player.inventory.itemsBag);
    }

    public byte getCountEmptyListItem(List<Item> list) {
        byte count = 0;
        for (Item item : list) {
            if (!item.isNotNullItem()) {
                count++;
            }
        }
        return count;
    }

    public boolean isminipet(int id) {
        return MiniPetManager.gI().findByID(id) != null;
    }

    public String itemsBagToString(Player player) {
        JSONArray dataBag = new JSONArray();
        for (Item item : player.inventory.itemsBag) {
            JSONObject dataItem = new JSONObject();
            if (item.isNotNullItem()) {
                JSONArray options = new JSONArray();
                dataItem.put("temp_id", item.template.id);
                dataItem.put("quantity", item.quantity);
                for (ItemOption io : item.itemOptions) {
                    JSONArray option = new JSONArray();
                    option.add(io.optionTemplate.id);
                    option.add(io.param);
                    options.add(option);
                }
                dataItem.put("option", options);
            } else {
                JSONArray options = new JSONArray();
                dataItem.put("temp_id", -1);
                dataItem.put("quantity", 0);
                dataItem.put("create_time", 0);
                dataItem.put("option", options);
            }
            dataBag.add(dataItem);
        }
        String itemsBag = dataBag.toJSONString();
        return itemsBag;
    }

    public Item findItemBagByIndex(Player player, int index) {
        if (player.inventory.itemsBag.get(index).isNotNullItem()) {
            return player.inventory.itemsBag.get(index);
        }
        return null;
    }

    public int getQuantity(Player player, int itemID) {
        Item item = findItem(player.inventory.itemsBag, itemID);
        if (item == null) {
            return -1;
        }
        return item.quantity;
    }

}
