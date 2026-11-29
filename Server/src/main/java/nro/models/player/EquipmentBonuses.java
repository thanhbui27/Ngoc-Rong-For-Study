package nro.models.player;

import java.util.List;
import nro.consts.ConstPlayer;
import nro.models.item.Item;
import nro.models.item.ItemIdAliases;
import nro.models.item.ItemOption;

/** Current item identities only. Expired/empty items never unlock a bonus. */
public final class EquipmentBonuses {
    public record State(int attack, int hp, int ki, int luck, int criticalChance,
                        int criticalDamage, int reduction) {
        public static final State NONE = new State(0, 0, 0, 0, 0, 0, 0);
    }
    private EquipmentBonuses() { }

    public static boolean active(Item item, long now) {
        return item != null && item.isNotNullItem() && item.quantity > 0 && now < expiresAt(item);
    }

    static long expiresAt(Item item) {
        long expiry = Long.MAX_VALUE;
        for (ItemOption option : item.itemOptions) {
            if (option.optionTemplate == null) continue;
            if (option.optionTemplate.id == 93) {
                if (option.param <= 0) return 0;
                expiry = Math.min(expiry, item.createTime + (long) option.param * 86_400_000L);
            }
            if (option.optionTemplate.id == 196) expiry = Math.min(expiry, (long) option.param * 1000L);
        }
        return expiry;
    }

    public static boolean is(Item item, int id, int icon, long now) {
        return item != null && item.isNotNullItem() && ItemIdAliases.resolve(item.getId()) == id
                && item.template.iconID == icon && active(item, now);
    }

    public static Item equipped(Player player, int slot) {
        if (player == null || player.inventory == null || player.inventory.itemsBody.size() <= slot) return null;
        return player.inventory.itemsBody.get(slot);
    }

    private static boolean wears(Player player, int slot, int id, int icon, long now) {
        return is(equipped(player, slot), id, icon, now);
    }

    public static boolean ssj4Fusion(Player player, long now) {
        if (player == null || player.fusion == null || player.fusion.typeFusion == ConstPlayer.NON_FUSION || player.pet == null) return false;
        return wears(player, 5, 1553, 12898, now) && wears(player.pet, 5, 1693, 13992, now)
                || wears(player, 5, 1693, 13992, now) && wears(player.pet, 5, 1553, 12898, now);
    }

    public static boolean completeDragons(Inventory inventory, long now) {
        if (inventory == null) return false;
        int mask = 0;
        for (List<Item> list : List.of(inventory.itemsBody, inventory.itemsBag, inventory.itemsBox)) {
            for (Item item : list) {
                if (item == null || !item.isNotNullItem()) continue;
                int index = ItemIdAliases.resolve(item.getId()) - 1813;
                if (index >= 0 && index < 7 && (item.template.type == 18 || item.template.type == 21)
                        && item.template.iconID == 15125 - index * 8 && active(item, now)) mask |= 1 << index;
            }
        }
        return mask == 127;
    }

    public static State evaluate(Player player, long now) {
        if (player == null || player.inventory == null || player.isBoss || player.isMiniPet) return State.NONE;
        int attack = 0, hp = 0, ki = 0, luck = 0, crit = 0, criticalDamage = 0, reduction = 0;
        if (!player.isPet && completeDragons(player.inventory, now)) { attack++; hp++; ki++; }
        if (wears(player, 5, 1921, 16131, now)) {
            int gohan = 0;
            for (int slot = 0; slot < 5; slot++) {
                Item item = equipped(player, slot);
                if (active(item, now) && item.template.type == slot
                        && SetClothes.activationSet(item) == SetClothes.SET_GOHAN) gohan++;
            }
            if (gohan == 5) { attack += 20; luck += 50; }
        }
        boolean cloud = wears(player, 9, 3093, 14203, now);
        boolean dinosaur = wears(player, 8, 3094, 14242, now);
        boolean chichi = wears(player, 5, 1705, 14149, now);
        boolean giru = wears(player, 11, 1714, 14204, now);
        if (cloud && dinosaur) reduction += 5;
        if (cloud && chichi) reduction += 5;
        if (chichi && giru) criticalDamage += 15;
        if (giru && dinosaur) crit += 15;
        Item back = equipped(player, 8);
        // The full capture's owl is a back accessory; it was outside V40's
        // costume/pet-only catalog, so recognize its original unique artwork.
        if (wears(player, 5, 1926, 16172, now) && active(back, now)
                && back.template.type == 11 && back.template.iconID == 16137) {
            attack += 7; hp += 7; crit += 10;
        }
        if (ssj4Fusion(player, now)) { attack += 5; hp += 5; }
        return new State(attack, hp, ki, luck, crit, criticalDamage, reduction);
    }

    public static int nearbyDodge(Player recipient, long now) {
        if (recipient == null || recipient.zone == null || recipient.isBoss || recipient.isMiniPet) return 0;
        List<Player> nearby = recipient.zone.getNotBosses();
        synchronized (nearby) {
            for (Player source : nearby) {
                if (source == null || source == recipient || source.zone != recipient.zone || source.isDie()
                        || source.location == null || recipient.location == null) continue;
                long dx = (long) source.location.x - recipient.location.x, dy = (long) source.location.y - recipient.location.y;
                if (dx * dx + dy * dy <= 40_000 && wears(source, 5, 2033, 17121, now)) return 5;
            }
        }
        return 0;
    }
}
