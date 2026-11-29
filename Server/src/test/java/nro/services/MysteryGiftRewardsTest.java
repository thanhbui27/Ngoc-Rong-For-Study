package nro.services;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class MysteryGiftRewardsTest {
    private static Map<Integer, Integer> stats(LuckyGiftRewards.Reward reward) {
        Map<Integer, Integer> result = new HashMap<>();
        reward.bonuses().forEach(bonus -> result.put(bonus.optionId(), bonus.value()));
        return result;
    }

    @Test public void fullRollSpaceHasTheAgreedRatesAndContainsOnlyTheAllowedCostumes() {
        for (var kind : new LuckyGiftRewards.Kind[]{LuckyGiftRewards.Kind.GOKU_NORMAL, LuckyGiftRewards.Kind.CADIC_NORMAL,
                LuckyGiftRewards.Kind.VIP, LuckyGiftRewards.Kind.BLACK}) {
            int timed = 0, permanent = 0, materials = 0;
            Set<Integer> allowed = switch (kind) {
                case GOKU_NORMAL -> Set.of(1595, 1587);
                case CADIC_NORMAL -> Set.of(1743, 1745);
                case VIP -> Set.of(1553, 1693);
                default -> Set.of(2020);
            };
            Random random = new Random(456);
            for (int bucket = 0; bucket < 10_000; bucket++) {
                var reward = MysteryGiftRewards.roll(kind, bucket, random);
                if (reward.namespace() == LuckyGiftRewards.Namespace.LEGACY) {
                    materials++;
                    int id = reward.templateId();
                    assertTrue(id >= 1066 && id <= 1070 || id >= 220 && id <= 224 || id >= 441 && id <= 447
                            || id >= 1074 && id <= 1083 || id == 987);
                    assertTrue(reward.quantity() > 0);
                } else {
                    assertTrue(allowed.contains(reward.templateId()));
                    Map<Integer, Integer> options = stats(reward);
                    assertEquals(Integer.valueOf(0), options.get(30));
                    if (options.containsKey(93)) { timed++; assertEquals(Integer.valueOf(15), options.get(93)); }
                    else permanent++;
                }
            }
            assertEquals(kind == LuckyGiftRewards.Kind.VIP ? 10 : 20, permanent);
            assertEquals(kind == LuckyGiftRewards.Kind.VIP ? 1490 : kind == LuckyGiftRewards.Kind.BLACK ? 1980 : 980, timed);
            assertEquals(kind == LuckyGiftRewards.Kind.VIP ? 8500 : kind == LuckyGiftRewards.Kind.BLACK ? 8000 : 9000, materials);
        }
    }

    @Test public void fixedStatLinesAreVipOnlyAndBlackGetsBothWithIndependentPercentRanges() {
        Random low = new Random() { @Override public int nextInt(int origin, int bound) { return origin; } };
        Random high = new Random() { @Override public int nextInt(int origin, int bound) { return bound - 1; } };
        for (int id : new int[]{1595,1587,1743,1745,1553,1693,2020}) {
            Map<Integer, Integer> a = stats(MysteryGiftRewards.costume(id, true, low));
            Map<Integer, Integer> b = stats(MysteryGiftRewards.costume(id, false, high));
            assertEquals(id == 1553 || id == 2020, a.containsKey(0));
            assertEquals(id == 1693 || id == 2020, a.containsKey(22));
            if (a.containsKey(0)) { assertEquals(Integer.valueOf(10_000), a.get(0)); assertEquals(Integer.valueOf(25_000), b.get(0)); }
            if (a.containsKey(22)) { assertEquals(Integer.valueOf(200), a.get(22)); assertEquals(Integer.valueOf(500), b.get(22)); }
            int[] bounds = switch (id) {
                case 1595 -> new int[]{20,22,20,22,8,10};
                case 1587 -> new int[]{24,26,24,26,10,12};
                case 1743 -> new int[]{20,22,28,30,0,0};
                case 1745 -> new int[]{24,26,34,36,0,0};
                case 1553 -> new int[]{30,34,30,34,15,18};
                case 1693 -> new int[]{30,34,42,46,0,0};
                default -> new int[]{40,44,40,44,20,24};
            };
            assertEquals(Integer.valueOf(bounds[0]), a.get(50)); assertEquals(Integer.valueOf(bounds[1]), b.get(50));
            assertEquals(Integer.valueOf(bounds[2]), a.get(77)); assertEquals(Integer.valueOf(bounds[3]), b.get(77));
            assertEquals(Integer.valueOf(bounds[0]), a.get(103)); assertEquals(Integer.valueOf(bounds[1]), b.get(103));
            if (bounds[5] > 0) { assertEquals(Integer.valueOf(bounds[4]), a.get(5)); assertEquals(Integer.valueOf(bounds[5]), b.get(5)); }
            else assertFalse(a.containsKey(5));
            assertFalse(b.containsKey(93));
        }
    }

    @Test public void materialsFavorAngelShardsWithoutChangingTierQuantities() {
        var kinds = new LuckyGiftRewards.Kind[]{LuckyGiftRewards.Kind.GOKU_NORMAL,
                LuckyGiftRewards.Kind.VIP, LuckyGiftRewards.Kind.BLACK};
        int[][] quantities = {{10,20},{20,50},{50,100}};
        for (int tier = 0; tier < kinds.length; tier++) {
            Map<String,Integer> totals = new HashMap<>();
            for (int family = 0; family < 100; family++) for (boolean high : new boolean[]{false,true}) {
                int selected = family;
                Random random = new Random() {
                    @Override public int nextInt(int bound) { return bound == 100 ? selected : high ? bound - 1 : 0; }
                    @Override public int nextInt(int origin, int bound) { return high ? bound - 1 : origin; }
                };
                var reward = MysteryGiftRewards.roll(kinds[tier], 9999, random);
                assertEquals(LuckyGiftRewards.Namespace.LEGACY, reward.namespace());
                int id = reward.templateId();
                String name = id >= 1066 && id <= 1070 ? "shards" : id >= 220 && id <= 224 ? "stones"
                        : id >= 441 && id <= 447 ? "crystals" : id >= 1074 && id <= 1078 ? "angel"
                        : id >= 1079 && id <= 1083 ? "luck" : "protection";
                if (!high) totals.merge(name, 1, Integer::sum);
                if (name.equals("shards")) assertEquals(quantities[tier][high ? 1 : 0], reward.quantity());
            }
            assertEquals(Map.of("shards",70,"stones",10,"crystals",10,"angel",4,"luck",4,"protection",2), totals);
        }
    }
}
