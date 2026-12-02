package nro.services;

import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstItem;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.map.ItemMap;
import nro.models.player.Player;
import nro.utils.Util;

/** Shared crystal definitions for creation, rewards and reversible tenth sockets. */
public final class CrystalStarService {
    private static final int[] MIN = {1, 3, 5, 5, 1, 3, 5, 10};
    private static final int[] MAX = {3, 10, 20, 20, 5, 10, 10, 25};
    private static final int[] OPTIONS = {ConstItem.OPTION_SAT_THUONG_CUOI, 50, 77, 103, 14, 94, 95, 100};

    private CrystalStarService() { }

    public static int endgameKind(Item item) {
        if (item == null || !item.isNotNullItem() || item.template.type != 30) return 0;
        int id = item.template.behaviorId();
        return id >= ConstItem.NGOC_RONG_XANH_FIRST && id <= ConstItem.SPL_ANH_KIM
                ? id - ConstItem.NGOC_RONG_XANH_FIRST + 1 : 0;
    }

    public static List<ItemOption> endgameStats(int kind, int value) {
        if (kind < 1 || kind > 8 || value < MIN[kind - 1] || value > MAX[kind - 1]) return List.of();
        List<ItemOption> stats = new ArrayList<>();
        stats.add(new ItemOption(OPTIONS[kind - 1], value));
        if (kind == 7) stats.add(new ItemOption(96, value));
        return stats;
    }

    /** Only canonical permanent crystals can be socketed and recovered losslessly. */
    public static int endgameValue(Item item) {
        int kind = endgameKind(item);
        if (kind == 0) return 0;
        int value = item.itemOptions.stream().filter(o -> o.optionTemplate.id == OPTIONS[kind - 1])
                .mapToInt(o -> o.param).findFirst().orElse(0);
        List<ItemOption> expected = endgameStats(kind, value);
        if (expected.isEmpty()) return 0;
        List<ItemOption> actual = item.itemOptions.stream()
                .filter(o -> o.optionTemplate.id != 30 && o.optionTemplate.id != 73).toList();
        if (actual.size() != expected.size()) return 0;
        for (ItemOption stat : expected) if (actual.stream().filter(o -> o.optionTemplate.id == stat.optionTemplate.id
                && o.param == stat.param).count() != 1) return 0;
        return value;
    }

    /** Values 1-8 retain the encoding already persisted on tenth sockets. */
    public static int socketKind(Item item) {
        int kind = endgameKind(item);
        if (kind != 0) return kind;
        if (item == null || !item.isNotNullItem()) return 0;
        int id = item.template.behaviorId();
        if (id >= 14 && id <= 20) return 100 + id;
        return item.template.type == 30 && crystalOptionId(id) >= 0 ? 100 + id : 0;
    }

    public static int crystalOptionId(int id) {
        if (id >= 14 && id <= 20) return new int[]{108, 94, 50, 81, 80, 103, 77}[id - 14];
        if (id >= 441 && id <= 447) return 95 + id - 441;
        if (id >= ConstItem.SPL_CAP_2_FIRST && id < ConstItem.SPL_CAP_2_FIRST + 7)
            return 95 + id - ConstItem.SPL_CAP_2_FIRST;
        if (id == 964) return 14;
        if (id == 965) return ConstItem.OPTION_NE_CHI_MANG;
        int color = id - ConstItem.SPL_LAP_LANH_FIRST;
        if (color < 0 || color >= 9) return -1;
        return color < 7 ? 95 + color : color == 7 ? 14 : ConstItem.OPTION_NE_CHI_MANG;
    }

    public static List<ItemOption> socketStats(int kind, int value) {
        if (kind >= 1 && kind <= 8) return endgameStats(kind, value);
        int id = kind - 100, stat = crystalOptionId(id);
        if (stat < 0 || value <= 0) return List.of();
        if (id >= 14 && id <= 20 && value != (id <= 15 ? 2 : id == 16 ? 3 : 5)) return List.of();
        return List.of(new ItemOption(stat, value));
    }

    public static int socketValue(Item item) {
        int kind = socketKind(item);
        if (kind >= 1 && kind <= 8) return endgameValue(item);
        if (kind == 0) return 0;
        int id = item.template.behaviorId();
        if (id >= 14 && id <= 20) return id <= 15 ? 2 : id == 16 ? 3 : 5;
        List<ItemOption> stats = item.itemOptions.stream()
                .filter(o -> o.optionTemplate.id == crystalOptionId(id)).toList();
        return stats.size() == 1 && stats.get(0).optionTemplate.id == crystalOptionId(id)
                && stats.get(0).param > 0 ? stats.get(0).param : 0;
    }

    /** Prevent removal from laundering expiry or unrecorded options into a permanent crystal. */
    public static int recoveryValue(Item item) {
        int value = socketValue(item), kind = socketKind(item);
        if (value == 0 || kind <= 8) return value;
        int id = item.template.behaviorId();
        long stats = item.itemOptions.stream()
                .filter(o -> o.optionTemplate.id != 30 && o.optionTemplate.id != 73).count();
        return stats == (id >= 14 && id <= 20 ? 0 : 1) ? value : 0;
    }

    public static void initialize(Item item) {
        int id = item.template.behaviorId();
        if (id == 964 || id == 965) {
            item.itemOptions.add(new ItemOption(id == 964 ? 14 : ConstItem.OPTION_NE_CHI_MANG, 2));
        } else if (endgameKind(item) != 0) {
            int kind = endgameKind(item);
            item.itemOptions.addAll(endgameStats(kind, Util.nextInt(MIN[kind - 1], MAX[kind - 1])));
            item.itemOptions.add(new ItemOption(30, 0));
        }
    }

    public static Item recover(int kind, int value) {
        List<ItemOption> stats = socketStats(kind, value);
        if (stats.isEmpty()) return null;
        int id = kind <= 8 ? ConstItem.NGOC_RONG_XANH_FIRST + kind - 1 : kind - 100;
        Item item = ItemService.gI().createLegacyItem((short)id);
        item.itemOptions.clear();
        if (id < 14 || id > 20) item.itemOptions.addAll(stats);
        item.itemOptions.add(new ItemOption(30, 0));
        return item;
    }

    public static List<Item> ordinaryWishRewards() {
        Item special = ItemService.gI().createLegacyItem((short)(Util.isTrue(1, 2) ? 964 : 965));
        Item normal = ItemService.gI().createLegacyItem((short)Util.nextInt(441, 447));
        RewardService.gI().initBaseOptionSaoPhaLe(normal);
        return List.of(special, normal);
    }

    public static Item randomEndgame() {
        return ItemService.gI().createLegacyItem((short)Util.nextInt(ConstItem.NGOC_RONG_XANH_FIRST, ConstItem.SPL_ANH_KIM));
    }

    public static Item chestReward() {
        int choice = Util.nextInt(0, 4);
        if (choice < 3) return ItemService.gI().createLegacyItem((short)(ConstItem.HEMATITE + choice));
        int color = Util.nextInt(0, 8);
        Item base = ItemService.gI().createLegacyItem((short)(color < 7 ? 441 + color : color == 7 ? 964 : 965));
        if (color < 7) RewardService.gI().initBaseOptionSaoPhaLe(base);
        if (choice == 3 && color < 7) base.template = ItemService.gI().getLegacyTemplate(ConstItem.SPL_CAP_2_FIRST + color);
        if (choice == 4) {
            base.template = ItemService.gI().getLegacyTemplate(ConstItem.SPL_LAP_LANH_FIRST + color);
            base.itemOptions.get(0).param += color == 2 ? 3 : 1;
        }
        base.itemOptions.add(new ItemOption(30, 0));
        return base;
    }

    public static boolean grant(Player player, Item consumed, List<Item> rewards) {
        if (!InventoryService.gI().exchangeRewards(player, consumed, rewards, 0, 0, 0)) {
            Service.getInstance().sendThongBao(player, "Hành trang không đủ chỗ nhận phần thưởng");
            return false;
        }
        return true;
    }

    public static void drop(Player player, int legacyId) {
        if (player == null || player.zone == null) return;
        Item item = legacyId == 0 ? randomEndgame() : ItemService.gI().createLegacyItem((short)legacyId);
        ItemMap drop = ItemMap.fromCurrent(player.zone, item.getId(), 1, player.location.x,
                player.zone.map.yPhysicInTop(player.location.x, player.location.y - 24), player.id);
        drop.options.clear();
        for (ItemOption option : item.itemOptions) drop.options.add(new ItemOption(option));
        Service.getInstance().dropItemMap(player.zone, drop);
    }
}
