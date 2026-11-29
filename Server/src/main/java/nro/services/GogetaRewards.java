package nro.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.player.EquipmentBonuses;
import nro.models.player.Player;

public final class GogetaRewards {
    public static final int ID = 1697;
    public static final int PRICE = 999;
    private static final Set<Integer> STATS = Set.of(0, 5, 14, 50, 77, 94, 95, 96, 97, 103, 106, 108, 117, 244, 269);
    private GogetaRewards() { }

    /** Snapshot the highest owned value per stat; neither source item is changed. */
    public static Optional<LuckyGiftRewards.Reward> inherit(Player player, long now) {
        boolean goku = false, cadic = false;
        Map<Integer, Integer> best = new TreeMap<>();
        int hp = 0, ki = 0;
        List<List<Item>> lists = new ArrayList<>(List.of(player.inventory.itemsBody, player.inventory.itemsBag, player.inventory.itemsBox));
        if (player.pet != null && player.pet.inventory != null) lists.add(player.pet.inventory.itemsBody);
        for (List<Item> items : lists) for (Item item : items) {
            boolean isGoku = EquipmentBonuses.is(item, 1553, 12898, now);
            boolean isCadic = EquipmentBonuses.is(item, 1693, 13992, now);
            if ((!isGoku && !isCadic) || item.template.type != 5) continue;
            goku |= isGoku;
            cadic |= isCadic;
            for (ItemOption option : item.itemOptions) {
                if (option.optionTemplate == null || option.param < 0) continue;
                int id = option.optionTemplate.id, value = option.param;
                if (id == 6 || id == 22) hp = Math.max(hp, (int) Math.min(Integer.MAX_VALUE, (long) value * (id == 22 ? 1000 : 1)));
                else if (id == 7 || id == 23) ki = Math.max(ki, (int) Math.min(Integer.MAX_VALUE, (long) value * (id == 23 ? 1000 : 1)));
                else {
                    if (id == 49 || id == 147) id = 50;
                    if (STATS.contains(id)) best.merge(id, value, Math::max);
                }
            }
        }
        if (!goku || !cadic) return Optional.empty();
        if (hp > 0) best.put(hp % 1000 == 0 ? 22 : 6, hp % 1000 == 0 ? hp / 1000 : hp);
        if (ki > 0) best.put(ki % 1000 == 0 ? 23 : 7, ki % 1000 == 0 ? ki / 1000 : ki);
        List<LuckyGiftRewards.Bonus> bonuses = new ArrayList<>();
        best.forEach((id, value) -> bonuses.add(new LuckyGiftRewards.Bonus(id, value)));
        bonuses.add(new LuckyGiftRewards.Bonus(30, 0));
        return Optional.of(new LuckyGiftRewards.Reward(ID, LuckyGiftRewards.Namespace.CURRENT, 1, bonuses));
    }
}
