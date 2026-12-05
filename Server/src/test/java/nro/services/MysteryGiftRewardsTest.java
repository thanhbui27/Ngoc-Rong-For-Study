package nro.services;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import nro.models.item.ItemTemplate;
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
                LuckyGiftRewards.Kind.GOKU_VIP, LuckyGiftRewards.Kind.CADIC_VIP, LuckyGiftRewards.Kind.BLACK}) {
            int timed = 0, permanent = 0, materials = 0;
            Set<Integer> allowed = switch (kind) {
                case GOKU_NORMAL -> Set.of(1595, 1587);
                case CADIC_NORMAL -> Set.of(1743, 1745);
                case GOKU_VIP -> Set.of(1553);
                case CADIC_VIP -> Set.of(1693);
                default -> Set.of(2020);
            };
            Random random = new Random(456);
            for (int bucket = 0; bucket < 10_000; bucket++) {
                var reward = MysteryGiftRewards.roll(kind, bucket, random);
                if (reward.namespace() == LuckyGiftRewards.Namespace.LEGACY) {
                    materials++;
                    int id = reward.templateId();
                    assertTrue(id >= 1066 && id <= 1070 || id >= 220 && id <= 225 || id >= 441 && id <= 447
                            || id >= 1074 && id <= 1083 || id == 987
                            || (kind == LuckyGiftRewards.Kind.BLACK ? Set.of(1150,1151,1152,1154)
                            : Set.of(381,382,383,385)).contains(id));
                    assertTrue(reward.quantity() > 0);
                } else {
                    assertTrue(allowed.contains(reward.templateId()));
                    Map<Integer, Integer> options = stats(reward);
                    assertEquals(Integer.valueOf(0), options.get(30));
                    if (options.containsKey(93)) { timed++; assertEquals(Integer.valueOf(15), options.get(93)); }
                    else permanent++;
                }
            }
            boolean vip = kind == LuckyGiftRewards.Kind.GOKU_VIP || kind == LuckyGiftRewards.Kind.CADIC_VIP;
            assertEquals(vip ? 10 : 20, permanent);
            assertEquals(vip ? 1490 : kind == LuckyGiftRewards.Kind.BLACK ? 1980 : 980, timed);
            assertEquals(vip ? 8500 : kind == LuckyGiftRewards.Kind.BLACK ? 8000 : 9000, materials);
        }
    }

    @Test public void vipBagTemplatesOnlyAwardTheirOwnCharacter() {
        for (int bagId : new int[]{3001, 3003}) {
            ItemTemplate template = new ItemTemplate();
            template.id = (short) bagId;
            template.type = 27;
            template.iconID = (short) (14518 + bagId - 3000);
            var kind = LuckyGiftRewards.kind(template);
            assertEquals(bagId == 3001 ? LuckyGiftRewards.Kind.GOKU_VIP : LuckyGiftRewards.Kind.CADIC_VIP, kind);
            Random random = new Random(456);
            for (int bucket = 0; bucket < 1500; bucket++) {
                var reward = MysteryGiftRewards.roll(kind, bucket, random);
                assertEquals(bagId == 3001 ? 1553 : 1693, reward.templateId());
                assertEquals(LuckyGiftRewards.Namespace.CURRENT, reward.namespace());
            }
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

    @Test public void allMaterialFamiliesUseReducedQuantitiesAtBothEndsOfEveryTier() {
        var kinds = new LuckyGiftRewards.Kind[]{LuckyGiftRewards.Kind.GOKU_NORMAL,
                LuckyGiftRewards.Kind.GOKU_VIP, LuckyGiftRewards.Kind.CADIC_VIP, LuckyGiftRewards.Kind.BLACK};
        int[][] quantities = {{1,3},{2,5},{2,5},{5,10}};
        for (int index = 0; index < kinds.length; index++) {
            int tier = index == 0 ? 0 : index == 3 ? 2 : 1;
            Map<String,Integer> totals = new HashMap<>();
            for (int family = 0; family < 100; family++) for (boolean high : new boolean[]{false,true}) {
                int selected = family;
                Random random = new Random() {
                    @Override public int nextInt(int bound) { return bound == 100 ? selected : high ? bound - 1 : 0; }
                    @Override public int nextInt(int origin, int bound) { return high ? bound - 1 : origin; }
                };
                var reward = MysteryGiftRewards.roll(kinds[index], 9999, random);
                assertEquals(LuckyGiftRewards.Namespace.LEGACY, reward.namespace());
                int id = reward.templateId();
                String name = id >= 1066 && id <= 1070 ? "shards" : id >= 220 && id <= 224 ? "stones"
                        : id >= 441 && id <= 447 ? "crystals" : id >= 1074 && id <= 1078 ? "angel"
                        : id >= 1079 && id <= 1083 ? "luck" : id == 987 ? "protection"
                        : id == 225 ? "fragments" : "buffs";
                if (!high) totals.merge(name, 1, Integer::sum);
                int expected = name.equals("shards") ? quantities[index][high ? 1 : 0]
                        : name.equals("stones") && high ? tier + 1 : name.equals("fragments") && high ? 3 : 1;
                assertEquals(name + " tier " + tier, expected, reward.quantity());
            }
            assertEquals(Map.of("shards",35,"stones",15,"crystals",10,"angel",4,"luck",4,
                    "protection",2,"fragments",10,"buffs",20), totals);
        }
    }

    @Test public void everyRequestedVariantIsReachableAndOnlyBlackAwardsLevelTwoBuffs() {
        Set<Integer> materials = new java.util.HashSet<>(Set.of(225,987));
        for (int id = 220; id <= 224; id++) materials.add(id);
        for (int id = 441; id <= 447; id++) materials.add(id);
        for (int id = 1066; id <= 1070; id++) materials.add(id);
        for (int id = 1074; id <= 1083; id++) materials.add(id);
        for (var kind : new LuckyGiftRewards.Kind[]{LuckyGiftRewards.Kind.FLOWER,
                LuckyGiftRewards.Kind.GOKU_NORMAL, LuckyGiftRewards.Kind.CADIC_NORMAL,
                LuckyGiftRewards.Kind.GOKU_VIP, LuckyGiftRewards.Kind.CADIC_VIP, LuckyGiftRewards.Kind.BLACK}) {
            Set<Integer> expected = new java.util.HashSet<>(materials);
            expected.addAll(kind == LuckyGiftRewards.Kind.BLACK ? Set.of(1150,1151,1152,1154) : Set.of(381,382,383,385));
            Set<Integer> actual = new java.util.HashSet<>();
            for (int family = 0; family < 100; family++) for (int variant = 0; variant < 7; variant++) {
                int selected = family, choice = variant;
                Random random = new Random() {
                    @Override public int nextInt(int bound) { return bound == 100 ? selected : choice % bound; }
                    @Override public int nextInt(int origin, int bound) { return origin; }
                };
                var reward = kind == LuckyGiftRewards.Kind.FLOWER ? LuckyGiftRewards.flower(9999, random)
                        : MysteryGiftRewards.roll(kind, 9999, random);
                actual.add(reward.templateId());
                assertEquals(LuckyGiftRewards.Namespace.LEGACY, reward.namespace());
                assertTrue(reward.bonuses().isEmpty());
                if (family >= 80) assertEquals(1, reward.quantity());
            }
            assertEquals(kind.toString(), expected, actual);
        }
    }
}
