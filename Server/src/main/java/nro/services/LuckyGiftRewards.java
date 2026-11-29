package nro.services;

import java.util.List;
import java.util.random.RandomGenerator;
import nro.models.item.ItemTemplate;

/** New gift IDs are current DB/client IDs, not legacy constants. */
public final class LuckyGiftRewards {
    public static final int FLOWER_ID = 3091;
    public static final int EGG_ID = 3092;
    public static final int PAN_ID = 1921;
    public static final int CHICHI_ID = 1919;

    public enum Kind { FLOWER, EGG }
    public enum Namespace { CURRENT, LEGACY }
    public record Bonus(int optionId, int value) { }
    public record Reward(int templateId, Namespace namespace, int quantity, List<Bonus> bonuses) {
        public Reward { bonuses = List.copyOf(bonuses); }
    }

    private LuckyGiftRewards() { }

    public static Kind kind(ItemTemplate template) {
        if (template == null || template.type != 27) return null;
        if (template.id == FLOWER_ID && template.iconID == 16144) return Kind.FLOWER;
        if (template.id == EGG_ID && template.iconID == 15127) return Kind.EGG;
        return null;
    }

    public static Reward roll(Kind kind, RandomGenerator random) {
        return kind == Kind.EGG ? dragon(random.nextInt(7)) : flower(random.nextInt(10_000), random);
    }

    // Pan 60%, Chi Chi 20%, materials 20%. Permanent costumes total 0.5%.
    static Reward flower(int roll, RandomGenerator random) {
        if (roll < 0 || roll >= 10_000) throw new IllegalArgumentException("Invalid gift roll");
        if (roll < 40) return costume(PAN_ID, false);
        if (roll < 6_000) return costume(PAN_ID, true);
        if (roll < 6_010) return costume(CHICHI_ID, false);
        if (roll < 8_000) return costume(CHICHI_ID, true);
        return switch (random.nextInt(3)) {
            case 0 -> new Reward(1066 + random.nextInt(5), Namespace.LEGACY,
                    random.nextInt(20, 51), List.of());
            case 1 -> new Reward(220 + random.nextInt(5), Namespace.LEGACY,
                    random.nextInt(3, 9), List.of());
            default -> new Reward(441 + random.nextInt(7), Namespace.LEGACY,
                    random.nextInt(1, 4), List.of());
        };
    }

    static Reward dragon(int index) {
        if (index < 0 || index >= 7) throw new IllegalArgumentException("Invalid dragon index");
        // Legacy 1813..1819 now identify other preserved items. These must use
        // the JSON/current namespace to award the actual seven baby dragons.
        return new Reward(1813 + index, Namespace.CURRENT, 1, List.of(new Bonus(93, 7)));
    }

    private static Reward costume(int id, boolean timed) {
        List<Bonus> bonuses = new java.util.ArrayList<>();
        if (id == PAN_ID) {
            bonuses.add(new Bonus(95, 14));
            bonuses.add(new Bonus(269, 100));
        } else {
            bonuses.add(new Bonus(50, 24));
            bonuses.add(new Bonus(77, 23));
            bonuses.add(new Bonus(103, 29));
            bonuses.add(new Bonus(244, 21));
            bonuses.add(new Bonus(14, 7));
        }
        bonuses.add(new Bonus(30, 0));
        if (timed) bonuses.add(new Bonus(93, 15));
        return new Reward(id, Namespace.CURRENT, 1, bonuses);
    }
}
