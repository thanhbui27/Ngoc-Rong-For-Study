package nro.services;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import nro.models.item.ItemReward;
import nro.models.item.ItemTemplate;
import nro.models.player.Player;
import nro.server.Manager;
import org.junit.Test;
import static org.junit.Assert.*;

public class RewardServiceTest extends nro.support.ItemTestCase {
    @Test public void luckAboveOneHundredAndGohanIncreaseBaseOddsWithoutOverflow() {
        Player player = new Player();
        assertEquals(0.01, RewardService.rewardChance(player, 1, 100), 1e-12);
        player.nPoint.tlMayMan = 100;
        assertEquals(0.02, RewardService.rewardChance(player, 1, 100), 1e-12);
        player.nPoint.tlMayMan = 450;
        assertEquals(0.055, RewardService.rewardChance(player, 1, 100), 1e-12);
        player.setClothes.gohan = 5;
        assertEquals(0.085, RewardService.rewardChance(player, 1, 100), 1e-12);
        player.nPoint.tlMayMan = Integer.MAX_VALUE;
        assertEquals(1.0, RewardService.rewardChance(player, 1, 100), 0);
        assertEquals(0.0, RewardService.rewardChance(player, 0, 100), 0);
        assertEquals(0.0, RewardService.rewardChance(player, 1, 0), 0);
    }

    @Test public void goldOptionsAndGohanAddToGoldQuantityAndRespectItsIntegerLimit() {
        Player player = new Player();
        assertEquals(1000, RewardService.applyGoldBonus(player, 1000));
        player.nPoint.tlGold = 30;
        assertEquals(1300, RewardService.applyGoldBonus(player, 1000));
        player.setClothes.gohan = 5;
        assertEquals(1800, RewardService.applyGoldBonus(player, 1000));
        player.nPoint.tlGold = Integer.MAX_VALUE;
        assertEquals(Integer.MAX_VALUE, RewardService.applyGoldBonus(player, Integer.MAX_VALUE));
        // Luck changes the chance of gold dropping, not the size of each pile.
        player.nPoint.tlGold = 0; player.setClothes.gohan = 0; player.nPoint.tlMayMan = 500;
        assertEquals(1000, RewardService.applyGoldBonus(player, 1000));
    }

    @Test public void ordinaryItemRewardOnlyUsesLuckForEquipment() throws Exception {
        List<ItemTemplate> saved = new ArrayList<>(Manager.ITEM_TEMPLATES);
        try {
            Player player = new Player(); player.nPoint.tlMayMan = Integer.MAX_VALUE;
            ItemTemplate template = new ItemTemplate();
            int id = 32000;
            while (Manager.ITEM_TEMPLATES.size() <= id) Manager.ITEM_TEMPLATES.add(null);
            Manager.ITEM_TEMPLATES.set(id, template);
            ItemReward reward = new ItemReward(); reward.tempId = id;
            reward.ratio = 1; reward.typeRatio = 10_000_000;
            Method roll = RewardService.class.getDeclaredMethod("isItemRewardSuccessful", Player.class, ItemReward.class);
            roll.setAccessible(true);
            // Maximum luck guarantees eligible drops at these base odds.
            for (int type : new int[]{0,1,2,3,4,5,11,17,18,21,23,24,32,35,39,72}) {
                template.type = (byte) type;
                assertTrue("equipment type " + type, (boolean) roll.invoke(RewardService.gI(), player, reward));
            }
            // Other items retain 1% base odds even with maximum luck.
            for (int type : new int[]{6,7,8,12,27,30,31,40}) {
                template.type = (byte) type;
                int successes = 0;
                reward.ratio = 1; reward.typeRatio = 100;
                for (int i = 0; i < 1000; i++) if ((boolean) roll.invoke(RewardService.gI(), player, reward)) successes++;
                assertTrue("non-equipment type " + type + " unexpectedly boosted: " + successes,
                        successes < 100);
                reward.typeRatio = 10_000_000;
            }
        } finally {
            Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(saved);
        }
    }
}
