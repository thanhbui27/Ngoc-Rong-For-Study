package nro.services;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstItem;
import nro.models.item.ItemIdAliases;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemReward;
import nro.models.item.ItemTemplate;
import nro.models.map.ItemMap;
import nro.models.mob.Mob;
import nro.models.mob.MobReward;
import nro.models.player.Player;
import nro.server.Manager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class RewardServiceTest extends nro.support.ItemTestCase {
    @Test public void temporaryActivationBoostUsesVietnamMidnightBoundaries() {
        assertEquals(100, RewardService.activationDropDenominator(Instant.parse("2026-11-29T16:59:59.999Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-11-29T17:00:00Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-11-30T16:59:59.999Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-11-30T17:00:00Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-12-01T12:00:00Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-12-01T16:59:59.999Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-12-01T17:00:00Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-12-02T12:00:00Z")));
        assertEquals(10, RewardService.activationDropDenominator(Instant.parse("2026-12-30T16:59:59.999Z")));
        assertEquals(100, RewardService.activationDropDenominator(Instant.parse("2026-12-30T17:00:00Z")));
        assertEquals(100, RewardService.activationDropDenominator(Instant.parse("2026-12-31T12:00:00Z")));
    }

    @Test public void temporaryActivationBoostStillAppliesLuck() {
        Player player = new Player();
        player.nPoint.tlMayMan = 150;
        assertEquals(0.25, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-11-30T10:00:00Z"))), 1e-12);
        assertEquals(0.25, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-11-30T17:00:00Z"))), 1e-12);
        assertEquals(0.25, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-12-01T16:59:59.999Z"))), 1e-12);
        assertEquals(0.25, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-12-01T17:00:00Z"))), 1e-12);
        assertEquals(0.25, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-12-30T16:59:59.999Z"))), 1e-12);
        assertEquals(0.025, RewardService.rewardChance(player, 1,
                RewardService.activationDropDenominator(Instant.parse("2026-12-30T17:00:00Z"))), 1e-12);
    }
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private List<MobReward> rewards;
    private Player dropPlayer;
    private Mob mob;
    private ItemReward drop;

    @Before public void setupDropCatalog() {
        templates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        options = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        rewards = new ArrayList<>(Manager.MOB_REWARDS);
        Manager.ITEM_TEMPLATES.clear();
        for (int id = 0; id < 3200; id++) Manager.ITEM_TEMPLATES.add(null);
        Manager.ITEM_OPTION_TEMPLATES.clear();
        for (int id = 0; id < 300; id++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "#", 0));
        Manager.MOB_REWARDS.clear();
    }

    @After public void restoreDropCatalog() {
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(templates);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(options);
        Manager.MOB_REWARDS.clear(); Manager.MOB_REWARDS.addAll(rewards);
    }

    private void prepareDrop(int legacyId, int gender, int type) {
        ItemTemplate template = new ItemTemplate();
        template.id = (short) ItemIdAliases.fromLegacy(legacyId);
        template.type = (byte) type;
        template.gender = (byte) (legacyId == 656 || type == 4 && legacyId < 1048 ? 3 : gender);
        template.name = "equipment";
        template.description = "";
        Manager.ITEM_TEMPLATES.set(template.id, template);
        dropPlayer = new Player(); dropPlayer.name = "fixture"; dropPlayer.gender = (byte) gender;
        dropPlayer.createTime = System.currentTimeMillis();
        // Maximum luck makes the real 1/100 KH roll deterministic; zero item odds still fail.
        dropPlayer.nPoint.tlMayMan = Integer.MAX_VALUE;
        var map = new nro.models.map.Map(0, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, 1, false, 256, new ArrayList<>(), new ArrayList<>());
        dropPlayer.zone = map.zones.get(0);
        mob = new Mob(); mob.tempId = 32000; mob.zone = dropPlayer.zone;
        drop = new ItemReward(); drop.tempId = legacyId; drop.ratio = 1; drop.typeRatio = 1; drop.mapId = new int[]{-1};
        MobReward reward = new MobReward(); reward.tempId = mob.tempId; reward.itemRewards.add(drop);
        Manager.MOB_REWARDS.clear(); Manager.MOB_REWARDS.add(reward);
    }

    private List<ItemMap> mobDrops() {
        return RewardService.gI().getRewardItems(dropPlayer, mob, 100, 100);
    }

    private static long activationTags(ItemMap item) {
        return item.options.stream().filter(option -> {
            int id = option.optionTemplate.id;
            return id >= 127 && id <= 135 || id == 251 || id == 255 || id == 259 || id == 263 || id == 265;
        }).count();
    }

    @Test public void activationOnlyAugmentsTheActualMobDropAcrossAllClothingTiers() {
        for (int gender = 0; gender < 3; gender++) for (int type = 0; type < 5; type++) {
            int[] clothes = ConstItem.LIST_ITEM_CLOTHES[gender][type];
            for (int tier = 0; tier < clothes.length; tier++) {
                int id = clothes[tier]; prepareDrop(id, gender, type);
                List<ItemMap> drops = mobDrops();
                assertEquals(1, drops.size());
                ItemMap item = drops.get(0);
                assertEquals(id, item.itemTemplate.behaviorId());
                assertEquals(type, item.itemTemplate.type);
                assertEquals(1, item.quantity);
                assertEquals(1, activationTags(item));
                int stat = type == 0 ? 47 : type == 1 ? (tier == 12 ? 22 : 6)
                        : type == 2 ? 0 : type == 3 ? (tier == 12 ? 23 : 7) : 14;
                assertTrue("Missing base stat for " + id, item.options.stream()
                        .anyMatch(option -> option.optionTemplate.id == stat && option.param > 0));
                assertEquals(1, item.options.stream().filter(option -> option.optionTemplate.id == 30).count());
            }
        }
    }

    @Test public void missingOrExpiredMamXanhLeavesEquipmentDropsWithoutActivation() {
        for (long created : new long[]{0, System.currentTimeMillis() - 31L * 24 * 60 * 60 * 1000}) {
            prepareDrop(233, 0, 0); dropPlayer.createTime = created;
            assertFalse(dropPlayer.hasNewMemberBadge());
            List<ItemMap> drops = mobDrops(); assertEquals(1, drops.size());
            assertEquals(233, drops.get(0).itemTemplate.behaviorId());
            assertEquals(0, activationTags(drops.get(0)));
        }
    }

    @Test public void failedOrAbsentMobDropCannotGenerateAnyActivationEquipment() {
        prepareDrop(233, 0, 0); drop.ratio = 0;
        assertTrue(dropPlayer.hasNewMemberBadge());
        assertTrue(mobDrops().isEmpty()); assertTrue(mob.zone.getItemMapsForPlayer(dropPlayer).isEmpty());
        Manager.MOB_REWARDS.get(0).itemRewards.clear();
        assertTrue(mobDrops().isEmpty()); assertTrue(mob.zone.getItemMapsForPlayer(dropPlayer).isEmpty());
    }

    @Test public void mobMapAndRaceRestrictionsStillApplyBeforeActivation() {
        prepareDrop(233, 0, 0); drop.mapId = new int[]{1};
        assertTrue(mobDrops().isEmpty());
        drop.mapId = new int[]{-1}; dropPlayer.gender = 1;
        assertTrue(mobDrops().isEmpty());
    }

    @Test public void ineligibleMapAndRaceEntriesCannotConsumeTheOnlyValidDropRoll() {
        prepareDrop(233, 2, 0);
        ItemTemplate foreign = new ItemTemplate();
        foreign.id = (short) ItemIdAliases.fromLegacy(234); foreign.type = 0; foreign.gender = 1;
        Manager.ITEM_TEMPLATES.set(foreign.id, foreign);
        MobReward pool = Manager.MOB_REWARDS.get(0);
        for (int i = 0; i < 100; i++) {
            ItemReward wrongRace = new ItemReward(); wrongRace.tempId = 234;
            wrongRace.ratio = 1; wrongRace.typeRatio = 1; wrongRace.mapId = new int[]{-1};
            pool.itemRewards.add(wrongRace);
            ItemReward wrongMap = new ItemReward(); wrongMap.tempId = 233;
            wrongMap.ratio = 1; wrongMap.typeRatio = 1; wrongMap.mapId = new int[]{99};
            pool.itemRewards.add(wrongMap);
        }
        for (int i = 0; i < 30; i++) {
            List<ItemMap> items = mobDrops();
            assertEquals(1, items.size());
            assertEquals(233, items.get(0).itemTemplate.behaviorId());
        }
    }

    @Test public void nativeClothingAndNeutralRadarAllRemainInTheEligiblePool() {
        prepareDrop(2, 2, 0);
        MobReward pool = Manager.MOB_REWARDS.get(0); pool.itemRewards.clear();
        int[] ids = {2,8,23,29,12};
        for (int type = 0; type < ids.length; type++) {
            ItemTemplate template = new ItemTemplate();
            template.id = (short) ItemIdAliases.fromLegacy(ids[type]); template.type = (byte) type;
            template.gender = (byte) (type == 4 ? 3 : 2); template.name = "fixture"; template.description = "";
            Manager.ITEM_TEMPLATES.set(template.id, template);
            ItemReward reward = new ItemReward(); reward.tempId = ids[type]; reward.mapId = new int[]{-1};
            reward.ratio = 1; reward.typeRatio = 1; pool.itemRewards.add(reward);
        }
        int[] counts = new int[5];
        for (int i = 0; i < 500; i++) {
            List<ItemMap> items = mobDrops(); assertEquals(1, items.size());
            counts[items.get(0).itemTemplate.type]++;
        }
        for (int type = 0; type < counts.length; type++) assertTrue("Missing clothing type " + type, counts[type] > 20);
    }

    @Test public void nonEquipmentDropsNeverReceiveActivationOptions() {
        prepareDrop(ConstItem.CUONG_NO, 0, 29);
        List<ItemMap> drops = mobDrops(); assertEquals(1, drops.size());
        assertEquals(ConstItem.CUONG_NO, drops.get(0).itemTemplate.behaviorId());
        assertEquals(0, activationTags(drops.get(0)));
    }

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
