package nro.services;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import nro.models.item.ItemTemplate;
import org.junit.Test;
import static org.junit.Assert.*;

public class LuckyGiftRewardsTest {
    private static Map<Integer, Integer> options(LuckyGiftRewards.Reward reward) {
        Map<Integer, Integer> result = new HashMap<>();
        for (var bonus : reward.bonuses()) result.put(bonus.optionId(), bonus.value());
        return result;
    }

    @Test public void allFlowerRollsHaveTheConfiguredOddsAndImageStats() {
        Map<String, Integer> totals = new HashMap<>();
        Random random = new Random(123);
        for (int roll = 0; roll < 10_000; roll++) {
            var reward = LuckyGiftRewards.flower(roll, random);
            var stats = options(reward);
            if (java.util.Set.of(1921, 1919, 3094, 3093, 1682).contains(reward.templateId())) {
                assertEquals(LuckyGiftRewards.Namespace.CURRENT, reward.namespace());
                String key = reward.templateId() + (stats.containsKey(93) ? ":timed" : ":permanent");
                totals.merge(key, 1, Integer::sum);
                if (stats.containsKey(93)) assertEquals(Integer.valueOf(15), stats.get(93));
                stats.remove(93);
                assertEquals(switch (reward.templateId()) {
                    case 1921 -> Map.of(95, 14, 269, 100, 30, 0);
                    case 1919 -> Map.of(50, 24, 77, 23, 103, 29, 244, 21, 14, 7, 30, 0);
                    case 3094 -> Map.of(50, 18, 77, 15, 103, 15, 244, 3, 269, 15, 30, 0);
                    case 3093 -> Map.of(50, 8, 77, 8, 103, 8, 85, 0, 244, 5, 269, 10, 30, 0);
                    default -> Map.of(50, 15, 77, 15, 103, 18, 269, 15, 160, 20, 30, 0);
                }, stats);
            } else {
                totals.merge("materials", 1, Integer::sum);
                assertEquals(LuckyGiftRewards.Namespace.LEGACY, reward.namespace());
                int id = reward.templateId();
                assertTrue(id >= 1066 && id <= 1070 || id >= 220 && id <= 225 || id >= 441 && id <= 447
                        || id >= 1074 && id <= 1083 || id == 987 || java.util.Set.of(381,382,383,385).contains(id));
                boolean shard = id >= 1066 && id <= 1070;
                int min = shard ? 2 : 1;
                int max = shard ? 5 : id == 225 ? 3 : id >= 220 && id <= 224 ? 2 : 1;
                assertTrue(reward.quantity() >= min && reward.quantity() <= max);
            }
        }
        assertEquals(Map.ofEntries(Map.entry("1921:timed", 397), Map.entry("1921:permanent", 3),
                Map.entry("1919:timed", 79), Map.entry("1919:permanent", 1),
                Map.entry("3094:timed", 39), Map.entry("3094:permanent", 1),
                Map.entry("3093:timed", 39), Map.entry("3093:permanent", 1),
                Map.entry("1682:timed", 39), Map.entry("1682:permanent", 1), Map.entry("materials", 9400)), totals);
    }

    @Test public void eggsOnlyAwardTheSevenCurrentDragonIdsForSevenDays() {
        for (int index = 0; index < 7; index++) {
            var reward = LuckyGiftRewards.dragon(index);
            assertEquals(1813 + index, reward.templateId());
            assertEquals(LuckyGiftRewards.Namespace.CURRENT, reward.namespace());
            assertEquals(1, reward.quantity());
            Map<Integer, Integer> stats = options(reward);
            assertEquals(Integer.valueOf(7), stats.remove(93));
            assertEquals(Integer.valueOf(0), stats.remove(30));
            assertEquals(switch (index) {
                case 0 -> Map.of(77, 22, 50, 22, 94, 8, 5, 11, 14, 8, 106, 0);
                case 1 -> Map.of(77, 22, 50, 22, 94, 8, 5, 11, 14, 8);
                case 2 -> Map.of(77, 18, 94, 5, 108, 7);
                case 3 -> Map.of(77, 18, 5, 7, 14, 5);
                case 4 -> Map.of(50, 18, 94, 5, 108, 7);
                case 5 -> Map.of(50, 18, 5, 7, 14, 5);
                default -> Map.of(77, 16, 50, 16, 103, 16, 269, 20);
            }, stats);
        }
    }

    @Test public void flowerIncludesAllEightMaterialFamiliesWithLevelOneBuffs() {
        Map<String,Integer> totals = new HashMap<>();
        for (int family = 0; family < 100; family++) {
            int selected = family;
            Random random = new Random() {
                @Override public int nextInt(int bound) { return bound == 100 ? selected : 0; }
                @Override public int nextInt(int origin, int bound) { return origin; }
            };
            var reward = LuckyGiftRewards.flower(9999, random);
            int id = reward.templateId();
            String name = id >= 1066 && id <= 1070 ? "shards" : id >= 220 && id <= 224 ? "stones"
                    : id >= 441 && id <= 447 ? "crystals" : id >= 1074 && id <= 1078 ? "angel"
                    : id >= 1079 && id <= 1083 ? "luck" : id == 987 ? "protection"
                    : id == 225 ? "fragments" : "buffs";
            if (name.equals("buffs")) assertEquals(381, id);
            totals.merge(name, 1, Integer::sum);
        }
        assertEquals(Map.of("shards",35,"stones",15,"crystals",10,"angel",4,"luck",4,
                "protection",2,"fragments",10,"buffs",20), totals);
    }

    @Test public void giftsRequireBothTheirCurrentItemIdAndTheirIcon() {
        ItemTemplate item = new ItemTemplate();
        item.id = (short) LuckyGiftRewards.FLOWER_ID;
        item.type = 27;
        item.iconID = 16144;
        assertEquals(LuckyGiftRewards.Kind.FLOWER, LuckyGiftRewards.kind(item));
        item.iconID = 15127;
        assertNull(LuckyGiftRewards.kind(item));
        item.id = (short) LuckyGiftRewards.EGG_ID;
        assertEquals(LuckyGiftRewards.Kind.EGG, LuckyGiftRewards.kind(item));
        item.type = 5;
        assertNull(LuckyGiftRewards.kind(item));
    }
}
