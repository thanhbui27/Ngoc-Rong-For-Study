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
    public static final int OTTER_ID = 1682;
    public static final int DREAM_CLOUD_ID = 3093;
    public static final int DREAM_DINO_ID = 3094;

    public enum Kind { FLOWER, EGG, GOKU_NORMAL, CADIC_NORMAL, VIP, BLACK }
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
        if (template.id >= 3000 && template.id <= 3004 && template.iconID == 14518 + template.id - 3000) {
            return switch (template.id) {
                case 3000 -> Kind.GOKU_NORMAL;
                case 3002 -> Kind.CADIC_NORMAL;
                case 3001, 3003 -> Kind.VIP;
                default -> Kind.BLACK;
            };
        }
        return null;
    }

    public static Reward roll(Kind kind, RandomGenerator random) {
        return switch (kind) {
            case EGG -> dragon(random.nextInt(7));
            case FLOWER -> flower(random.nextInt(10_000), random);
            default -> MysteryGiftRewards.roll(kind, random);
        };
    }

    // Pan 60%, Chi Chi 10%, dinosaur 7%, cloud 6%, otter 7%, materials 10%.
    // All permanent outcomes combined remain 0.5% per opening.
    static Reward flower(int roll, RandomGenerator random) {
        if (roll < 0 || roll >= 10_000) throw new IllegalArgumentException("Invalid gift roll");
        if (roll < 30) return costume(PAN_ID, false);
        if (roll < 6_000) return costume(PAN_ID, true);
        if (roll < 6_010) return costume(CHICHI_ID, false);
        if (roll < 7_000) return costume(CHICHI_ID, true);
        if (roll < 7_004) return accessory(DREAM_DINO_ID, false);
        if (roll < 7_700) return accessory(DREAM_DINO_ID, true);
        if (roll < 7_703) return accessory(DREAM_CLOUD_ID, false);
        if (roll < 8_300) return accessory(DREAM_CLOUD_ID, true);
        if (roll < 8_303) return accessory(OTTER_ID, false);
        if (roll < 9_000) return accessory(OTTER_ID, true);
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
        List<Bonus> bonuses = new java.util.ArrayList<>(switch (index) {
            case 0 -> List.of(new Bonus(77, 22), new Bonus(50, 22), new Bonus(94, 8),
                    new Bonus(5, 11), new Bonus(14, 8), new Bonus(106, 0));
            case 1 -> List.of(new Bonus(77, 22), new Bonus(50, 22), new Bonus(94, 8),
                    new Bonus(5, 11), new Bonus(14, 8));
            case 2 -> List.of(new Bonus(77, 18), new Bonus(94, 5), new Bonus(108, 7));
            case 3 -> List.of(new Bonus(77, 18), new Bonus(5, 7), new Bonus(14, 5));
            case 4 -> List.of(new Bonus(50, 18), new Bonus(94, 5), new Bonus(108, 7));
            case 5 -> List.of(new Bonus(50, 18), new Bonus(5, 7), new Bonus(14, 5));
            default -> List.of(new Bonus(77, 16), new Bonus(50, 16), new Bonus(103, 16), new Bonus(269, 20));
        });
        bonuses.add(new Bonus(93, 7));
        bonuses.add(new Bonus(30, 0));
        return new Reward(1813 + index, Namespace.CURRENT, 1, bonuses);
    }

    static Reward accessory(int id, boolean timed) {
        List<Bonus> bonuses = new java.util.ArrayList<>(switch (id) {
            case DREAM_DINO_ID -> List.of(new Bonus(50, 18), new Bonus(77, 15), new Bonus(103, 15),
                    new Bonus(244, 3), new Bonus(269, 15));
            case DREAM_CLOUD_ID -> List.of(new Bonus(50, 8), new Bonus(77, 8), new Bonus(103, 8),
                    new Bonus(85, 0), new Bonus(244, 5), new Bonus(269, 10));
            case OTTER_ID -> List.of(new Bonus(50, 15), new Bonus(77, 15), new Bonus(103, 18),
                    new Bonus(269, 15), new Bonus(160, 20));
            default -> throw new IllegalArgumentException("Unknown flower accessory");
        });
        bonuses.add(new Bonus(30, 0));
        if (timed) bonuses.add(new Bonus(93, 15));
        return new Reward(id, Namespace.CURRENT, 1, bonuses);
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
