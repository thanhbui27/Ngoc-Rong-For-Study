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
            if (reward.templateId() == 1921 || reward.templateId() == 1919) {
                assertEquals(LuckyGiftRewards.Namespace.CURRENT, reward.namespace());
                String key = reward.templateId() + (stats.containsKey(93) ? ":timed" : ":permanent");
                totals.merge(key, 1, Integer::sum);
                if (stats.containsKey(93)) assertEquals(Integer.valueOf(15), stats.get(93));
                stats.remove(93);
                assertEquals(reward.templateId() == 1921
                        ? Map.of(95, 14, 269, 100, 30, 0)
                        : Map.of(50, 24, 77, 23, 103, 29, 244, 21, 14, 7, 30, 0), stats);
            } else {
                totals.merge("materials", 1, Integer::sum);
                assertEquals(LuckyGiftRewards.Namespace.LEGACY, reward.namespace());
                int id = reward.templateId();
                assertTrue(id >= 1066 && id <= 1070 || id >= 220 && id <= 224 || id >= 441 && id <= 447);
                int min = id >= 1066 ? 20 : id >= 441 ? 1 : 3;
                int max = id >= 1066 ? 50 : id >= 441 ? 3 : 8;
                assertTrue(reward.quantity() >= min && reward.quantity() <= max);
            }
        }
        assertEquals(Map.of("1921:timed", 5960, "1921:permanent", 40,
                "1919:timed", 1990, "1919:permanent", 10, "materials", 2000), totals);
    }

    @Test public void eggsOnlyAwardTheSevenCurrentDragonIdsForSevenDays() {
        for (int index = 0; index < 7; index++) {
            var reward = LuckyGiftRewards.dragon(index);
            assertEquals(1813 + index, reward.templateId());
            assertEquals(LuckyGiftRewards.Namespace.CURRENT, reward.namespace());
            assertEquals(1, reward.quantity());
            assertEquals(Map.of(93, 7), options(reward));
        }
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
