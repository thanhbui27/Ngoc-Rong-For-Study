package nro.models.player;

import java.util.List;
import nro.models.item.Item;
import nro.models.item.ItemOption;

/** Option 244: strongest equipped Cute aura within 200 map units, including self. */
public final class CuteDamageAura {
    public static final int RANGE = 200;

    private CuteDamageAura() { }

    public static int strongestBonus(Player recipient) {
        if (recipient == null || recipient.isBoss || recipient.isMiniPet) return 0;
        long now = System.currentTimeMillis();
        int strongest = ownBonus(recipient, now);
        if (recipient.zone == null) return strongest;
        List<Player> nearby = recipient.zone.getNotBosses();
        synchronized (nearby) {
            for (Player source : nearby) {
                if (source == null || source == recipient || source.zone != recipient.zone
                        || source.isBoss || source.isMiniPet || source.isDie()
                        || source.location == null || recipient.location == null) continue;
                long dx = (long) source.location.x - recipient.location.x;
                long dy = (long) source.location.y - recipient.location.y;
                if (dx * dx + dy * dy <= (long) RANGE * RANGE) {
                    strongest = Math.max(strongest, ownBonus(source, now));
                }
            }
        }
        return strongest;
    }

    private static int ownBonus(Player player, long now) {
        if (player.inventory == null) return 0;
        long result = 0;
        for (Item equipped : player.inventory.itemsBody) {
            if (!EquipmentBonuses.active(equipped, now)) continue;
            for (ItemOption option : equipped.itemOptions) {
                if (option.optionTemplate != null && option.optionTemplate.id == 244) {
                    result += Math.max(0, option.param);
                }
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, result);
    }

}
