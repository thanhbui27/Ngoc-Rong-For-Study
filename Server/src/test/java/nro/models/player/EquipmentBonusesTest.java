package nro.models.player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import nro.consts.ConstPlayer;
import nro.consts.ConstItem;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Zone;
import org.junit.Test;
import static org.junit.Assert.*;

public class EquipmentBonusesTest extends nro.support.ItemTestCase {
    private static final long NOW = 1_800_000_000_000L;
    private nro.server.ServerManager savedServer;

    @org.junit.Before public void useOfflineAttributeManager() throws Exception {
        var singleton = nro.server.ServerManager.class.getDeclaredField("instance");
        singleton.setAccessible(true);
        savedServer = (nro.server.ServerManager) singleton.get(null);
        var offline = new nro.server.ServerManager();
        offline.setAttributeManager(new nro.attr.AttributeManager());
        singleton.set(null, offline);
    }

    @org.junit.After public void restoreServerManager() throws Exception {
        var singleton = nro.server.ServerManager.class.getDeclaredField("instance");
        singleton.setAccessible(true);
        singleton.set(null, savedServer);
    }

    private static Item item(int id, int type, int icon, int... options) {
        Item item = new Item();
        item.template = new ItemTemplate();
        item.template.id = (short) id; item.template.type = (byte) type; item.template.iconID = (short) icon;
        item.quantity = 1; item.createTime = NOW;
        for (int index = 0; index < options.length; index += 2) {
            ItemOption option = new ItemOption();
            option.optionTemplate = new ItemOptionTemplate(options[index], "#", 0);
            option.param = options[index + 1]; item.itemOptions.add(option);
        }
        return item;
    }

    private static Player player() {
        Player result = new Player(); result.nPoint.hp = 100;
        for (int i = 0; i < 12; i++) result.inventory.itemsBody.add(new Item());
        return result;
    }

    @Test public void collectionRequiresSevenDistinctActiveDragonIdentitiesAcrossOwnedStorage() {
        Player player = player();
        for (int index = 0; index < 7; index++) {
            Item dragon = item(1813 + index, 21, 15125 - 8 * index, 93, 7);
            (index < 3 ? player.inventory.itemsBag : player.inventory.itemsBox).add(dragon);
        }
        assertTrue(EquipmentBonuses.completeDragons(player.inventory, NOW));
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).attack());
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).hp());
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).ki());
        Item last = player.inventory.itemsBox.get(3);
        last.createTime = NOW - 7 * 86_400_000L;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.createTime = NOW;
        last.quantity = 0;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.quantity = 1;
        last.template.id = 1818;
        last.template.iconID = 15085;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.template.id = 1819; last.template.iconID = 15077;
        player.inventory.itemsBody.set(11, last);
        player.inventory.itemsBox.remove(last);
        assertTrue(EquipmentBonuses.completeDragons(player.inventory, NOW));
    }

    @Test public void panNeedsFiveActiveGohanPiecesAndStopsWhenEitherParticipantExpires() {
        Player player = player();
        for (int slot = 0; slot < 5; slot++) player.inventory.itemsBody.set(slot, item(slot, slot, 1, 263, 0));
        player.inventory.itemsBody.set(5, item(1921, 5, 16131, 93, 15));
        assertEquals(20, EquipmentBonuses.evaluate(player, NOW).attack());
        assertEquals(50, EquipmentBonuses.evaluate(player, NOW).luck());
        player.inventory.itemsBody.set(0, item(0,0,1,129,0,263,0));
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).attack());
        player.inventory.itemsBody.set(0, item(0,0,1,263,0));
        player.inventory.itemsBody.get(0).quantity = 0;
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).attack());
        player.inventory.itemsBody.get(0).quantity = 1;
        player.inventory.itemsBody.get(5).createTime = NOW - 15 * 86_400_000L;
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).luck());
        Item absoluteExpiry = item(1921, 5, 16131, 196, (int) (NOW / 1000));
        assertFalse(EquipmentBonuses.active(absoluteExpiry, NOW));
    }

    @Test public void activationSetsKeepTheirOriginalTagFamiliesAndFirstTagWins() {
        int[][] families = {{129,141}, {127,139}, {128,140}, {131,143}, {132,144}, {130,142},
                {135,138}, {133,136}, {134,137}, {251}, {255}, {259}, {263}, {265}};
        Player player = player();
        for (int family = 0; family < families.length; family++) for (int tag : families[family]) {
            for (int slot = 0; slot < 5; slot++) {
                player.inventory.itemsBody.set(slot, item(slot, slot, 1, 73,0,tag,0,263,0));
            }
            player.setClothes.setup();
            SetClothes set = player.setClothes;
            int[] counts = {set.songoku,set.thienXinHang,set.kirin,set.ocTieu,set.pikkoroDaimao,set.picolo,
                    set.nappa,set.kakarot,set.cadic,set.kaio,set.cadicM,set.nail,set.gohan,set.champa};
            for (int index = 0; index < counts.length; index++) assertEquals(index == family ? 5 : 0, counts[index]);
        }
        player.inventory.itemsBody.set(0, item(0, 0, 1, 263,0,196,1));
        player.setClothes.setup();
        assertEquals(4, player.setClothes.champa);
        assertEquals(0, player.setClothes.gohan);
    }

    @Test public void kaioBonusesActivateAtTwoFourAndFiveEquippedPieces() {
        Player player = player();
        int[][] bonuses = {{0,0,0}, {0,0,0}, {10,0,0}, {10,0,0}, {10,10,0}, {10,25,25}};
        for (int count = 0; count <= 5; count++) {
            if (count > 0) player.inventory.itemsBody.set(count - 1,
                    item(count - 1, count - 1, 1, SetClothes.SET_KAIO,0,252,0,253,0,254,0));
            player.setClothes.setup();
            assertEquals(count, player.setClothes.kaio);
            assertEquals(bonuses[count][0], player.setClothes.getKaioCriticalBonus());
            assertEquals(bonuses[count][1], player.setClothes.getKaiokenCostReduction());
            assertEquals(bonuses[count][2], player.setClothes.getKaiokenDamageBonus());
        }
        player.inventory.itemsBody.set(0, new Item());
        player.setClothes.setup();
        assertEquals(10, player.setClothes.getKaiokenCostReduction());
        assertEquals(0, player.setClothes.getKaiokenDamageBonus());
        player.inventory.itemsBody.set(1, new Item());
        player.setClothes.setup();
        assertEquals(0, player.setClothes.getKaiokenCostReduction());
        assertEquals(10, player.setClothes.getKaioCriticalBonus());
    }

    @Test public void piccoloAddsOneHundredFiftyPercentKiOnlyWithFiveActivePieces() {
        Player player = player(); player.isBoss = true;
        player.nPoint.mpg = 1000;
        for (int count = 0; count <= 5; count++) {
            if (count > 0) player.inventory.itemsBody.set(count - 1, item(count - 1, count - 1, 1, 130,0));
            player.nPoint.calPoint();
            assertEquals(count == 5 ? 2500 : 1000, player.nPoint.mpMax);
        }
        player.nPoint.mpg = 1_000_000_000;
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.mpMax);
        player.inventory.itemsBody.set(0, new Item());
        player.nPoint.calPoint();
        assertEquals(1_000_000_000, player.nPoint.mpMax);
    }

    @Test public void kaioMigrationAndSeedsCorrectOnlyTheCostReductionLabel() throws Exception {
        String label = "(4 món giảm 10% hao HP, KI khi dùng Kaioken)";
        String migration = Files.readString(Path.of("../db/migrations/V47__fix_kaio_four_piece_cost_reduction.sql"))
                .replaceAll("(?m)^--.*$", "");
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:kaio_options;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_option_template(id INT PRIMARY KEY, NAME VARCHAR(255), TYPE INT)");
            sql.execute("INSERT INTO item_option_template VALUES(252,'critical',0),"
                    + "(253,'(2 món giảm 10% hao HP, KI khi dùng Kaioken)',0),(254,'five pieces',0)");
            for (int repeat = 0; repeat < 2; repeat++) sql.execute(migration);
            try (var rows = sql.executeQuery("SELECT id,NAME,TYPE FROM item_option_template ORDER BY id")) {
                for (int id = 252; id <= 254; id++) {
                    assertTrue(rows.next()); assertEquals(id, rows.getInt(1));
                    assertEquals(id == 253 ? label : id == 252 ? "critical" : "five pieces", rows.getString(2));
                    assertEquals(0, rows.getInt(3));
                }
                assertFalse(rows.next());
            }
        }
        for (String file : new String[]{"ngocrong.sql", "ngocrong-clean.sql"}) {
            String seed = Files.readString(Path.of("..", file));
            assertTrue(file, seed.contains("(253, '" + label + "', 0)"));
            assertFalse(file, seed.contains("(2 món giảm 10% hao HP, KI khi dùng Kaioken)"));
        }
    }

    @Test public void earliestExpiryWinsAndAnExpiredOrdinaryItemRefreshesCachedStatsWithoutAPairBonus() throws Exception {
        Item timed = item(1919, 5, 16102, 50,24,77,23,93,15,196,(int) (NOW / 1000 + 60));
        assertTrue(EquipmentBonuses.active(timed, NOW + 59_999));
        assertFalse(EquipmentBonuses.active(timed, NOW + 60_000));
        assertEquals(NOW + 60_000, EquipmentBonuses.expiresAt(timed));

        Player player = player();
        player.isBoss = true; // Isolate stat calculation from server-global attributes.
        player.nPoint.dameg = 1000; player.nPoint.hpg = 1000;
        timed.itemOptions.removeIf(option -> option.optionTemplate.id == 196);
        timed.createTime = System.currentTimeMillis();
        player.inventory.itemsBody.set(5, timed);
        player.nPoint.calPoint();
        assertEquals(1240, player.nPoint.dame);
        assertEquals(1230, player.nPoint.hpMax);
        timed.createTime -= 15 * 86_400_000L;
        // Represent the cached deadline reached while the player remains online.
        var deadline = NPoint.class.getDeclaredField("nextEquipmentExpiry");
        deadline.setAccessible(true); deadline.setLong(player.nPoint, 0);
        player.nPoint.refreshEquipmentBonuses();
        assertEquals(1000, player.nPoint.dame);
        assertEquals(1000, player.nPoint.hpMax);
        assertEquals(Long.MAX_VALUE, deadline.getLong(player.nPoint));
    }

    @Test public void dreamAndGiruPairsAreIndependentAndWeddingChichiDoesNotMatchArenaChichi() {
        Player player = player();
        player.inventory.itemsBody.set(5, item(1705, 5, 14149));
        player.inventory.itemsBody.set(8, item(3094, 11, 14242));
        player.inventory.itemsBody.set(9, item(3093, 24, 14203));
        player.inventory.itemsBody.set(11, item(1714, 21, 14204));
        var bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(10, bonus.reduction());
        assertEquals(15, bonus.criticalChance());
        assertEquals(15, bonus.criticalDamage());
        player.inventory.itemsBody.set(5, item(1919, 5, 16102));
        bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(5, bonus.reduction());
        assertEquals(0, bonus.criticalDamage());
        player.inventory.itemsBody.set(9, new Item());
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).reduction());
    }

    @Test public void evilPicoAndOwlReceiveBothReciprocalDescriptionBonuses() {
        Player player = player();
        player.inventory.itemsBody.set(5, item(1926, 5, 16172));
        player.inventory.itemsBody.set(8, item(32000, 11, 16137));
        var bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(7, bonus.attack()); assertEquals(7, bonus.hp()); assertEquals(10, bonus.criticalChance());
    }

    @Test public void ssj4PairOnlyActivatesWhileFusedAndAllowsEitherMasterPetOrientation() {
        Player master = player(); master.pet = new Pet(master);
        for (int i = 0; i < 12; i++) master.pet.inventory.itemsBody.add(new Item());
        master.inventory.itemsBody.set(5, item(1553, 5, 12898));
        master.pet.inventory.itemsBody.set(5, item(1693, 5, 13992));
        assertFalse(EquipmentBonuses.ssj4Fusion(master, NOW));
        master.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        assertTrue(EquipmentBonuses.ssj4Fusion(master, NOW));
        assertEquals(5, EquipmentBonuses.evaluate(master, NOW).hp());
        Item goku = master.inventory.itemsBody.get(5);
        master.inventory.itemsBody.set(5, master.pet.inventory.itemsBody.get(5));
        master.pet.inventory.itemsBody.set(5, goku);
        assertTrue(EquipmentBonuses.ssj4Fusion(master, NOW));
        master.pet.inventory.itemsBody.get(5).quantity = 0;
        assertFalse(EquipmentBonuses.ssj4Fusion(master, NOW));
    }

    @Test public void jokerDodgeIsLiveRangeLimitedAndDoesNotStackOrBuffTheWearer() {
        Zone zone = new Zone(null, 0, 20);
        Player recipient = player(), joker = player();
        recipient.zone = zone; joker.zone = zone;
        recipient.location.x = 0; joker.location.x = 200;
        joker.inventory.itemsBody.set(5, item(2033, 5, 17121));
        zone.getNotBosses().add(recipient); zone.getNotBosses().add(joker);
        assertEquals(5, EquipmentBonuses.nearbyDodge(recipient, NOW));
        assertEquals(0, EquipmentBonuses.nearbyDodge(joker, NOW));
        joker.location.x = 201;
        assertEquals(0, EquipmentBonuses.nearbyDodge(recipient, NOW));
        joker.location.x = 200; joker.nPoint.hp = 0;
        assertEquals(0, EquipmentBonuses.nearbyDodge(recipient, NOW));
    }

    @Test public void repeatedRecalculationAndRemovalDoNotAccumulateRecoveryOrEquipmentStats() {
        Player player = player();
        player.isBoss = true; // Keep these stat checks independent of server/database startup.
        player.nPoint.hpg = player.nPoint.mpg = player.nPoint.dameg = 1000;
        player.inventory.itemsBody.set(5, item(1919, 5, 16102,
                0,100,6,200,7,300,50,24,147,6,77,23,103,29,269,100,27,100,28,200));
        player.inventory.itemsBody.set(8, item(3094, 11, 14242, 50,18,77,15,103,15,269,15));
        player.inventory.itemsBody.set(9, item(3093, 24, 14203, 50,8,77,8,103,8,269,10));
        for (int i = 0; i < 100; i++) {
            player.nPoint.calPoint();
            assertEquals(1716, player.nPoint.dame);
            assertEquals(1752, player.nPoint.hpMax);
            assertEquals(1976, player.nPoint.mpMax);
            assertEquals(125, player.nPoint.tlMayMan);
            assertEquals(117, player.nPoint.hpHoi);
            assertEquals(219, player.nPoint.mpHoi);
        }
        for (int slot : new int[]{5, 8, 9}) player.inventory.itemsBody.set(slot, new Item());
        player.nPoint.calPoint();
        assertEquals(1000, player.nPoint.dame);
        assertEquals(1000, player.nPoint.hpMax);
        assertEquals(1000, player.nPoint.mpMax);
        assertEquals(0, player.nPoint.tlMayMan);
        assertEquals(10, player.nPoint.hpHoi);
        assertEquals(10, player.nPoint.mpHoi);
    }

    @Test public void hpBuffsAndFusionSaturateWithoutWrappingOrReducingCurrentHpToOne() {
        Player player = player(); player.isBoss = true;
        player.nPoint.hpg = 2_100_000_000;
        player.nPoint.hp = 2_100_000_000;
        player.itemTime.isUseBoHuyet = true;
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.hpMax);
        assertEquals(2_100_000_000, player.nPoint.hp);
        player.itemTime.isUseBoHuyet = false;
        player.itemTime.isUseBoHuyet2 = true;
        player.nPoint.hpg = 2_000_000_000;
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.hpMax);
        player.itemTime.isUseBoHuyet2 = false;
        player.DH1 = true; player.ChiSoHP_1 = 120;
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.hpMax);
        player.DH1 = false;
        player.pet = new Pet(player); player.pet.isBoss = true;
        for (int slot = 0; slot < 12; slot++) player.pet.inventory.itemsBody.add(new Item());
        player.pet.nPoint.hpg = 2_000_000_000;
        player.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.hpMax);
    }

    @Test public void option156ReducesHpKiAndAttackWhileTrainingArmorOnlyReducesAttack() {
        Player player = player(); player.isBoss = true;
        player.nPoint.hpg = player.nPoint.mpg = player.nPoint.dameg = 1000;
        player.inventory.itemsBody.set(5, item(1,5,1,156,30));
        player.nPoint.calPoint();
        assertEquals(500, player.nPoint.hpMax);
        assertEquals(500, player.nPoint.mpMax);
        assertEquals(500, player.nPoint.dame);
        assertEquals(30, player.nPoint.tlGold);
        player.inventory.itemsBody.set(5, new Item());
        player.nPoint.calPoint();
        assertEquals(1000, player.nPoint.hpMax);
        assertEquals(1000, player.nPoint.mpMax);
        assertEquals(0, player.nPoint.tlGold);
        player.nPoint.tlSubSD = 50;
        try {
            var calculate = NPoint.class.getDeclaredMethod("calculateDame", int.class);
            calculate.setAccessible(true);
            assertEquals(500, calculate.invoke(player.nPoint, 0));
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        assertEquals(1000, player.nPoint.hpMax);
        assertEquals(1000, player.nPoint.mpMax);
    }

    @Test public void allTrainingArmorLevelsReduceAttackAndOnlyBuffWhileCharged() {
        int[] ids = {529, 534, 530, 535, 531, 536,
                ConstItem.GIAP_TAP_LUYEN_CAP_4, ConstItem.GIAP_TAP_LUYEN_CAP_5};
        int[] bonuses = {10, 10, 20, 20, 30, 30, 40, 50};
        for (int i = 0; i < ids.length; i++) {
            Player player = player();
            player.nPoint.hpg = player.nPoint.mpg = player.nPoint.dameg = 1000;
            Item armor = item(ids[i], 32, 1, 9, 1);
            assertTrue(nro.services.ItemService.gI().isTrainArmor(armor));
            player.inventory.itemsBody.set(6, armor);
            player.nPoint.calPoint();
            assertTrue(player.nPoint.wearingTrainArmor);
            assertEquals(1000 - Math.min(40, bonuses[i]) * 10, player.nPoint.dame);
            assertEquals(1000, player.nPoint.hpMax);
            assertEquals(1000, player.nPoint.mpMax);
            player.inventory.itemsBody.set(6, new Item());
            player.inventory.itemsBag.add(armor);
            player.nPoint.calPoint();
            assertFalse(player.nPoint.wearingTrainArmor);
            assertEquals(1000 + bonuses[i] * 10, player.nPoint.dame);
            armor.itemOptions.get(0).param = 0;
            player.nPoint.calPoint();
            assertEquals(1000, player.nPoint.dame);
        }
        assertFalse(nro.services.ItemService.gI().isTrainArmor(new Item()));
        assertFalse(nro.services.ItemService.gI().isTrainArmor(null));
    }

    @Test public void levelFourArmorReducesIncomingDamageOnlyWhileWorn() throws Exception {
        var classes = new java.util.ArrayList<>(nro.server.Manager.NCLASS);
        try {
            while (nro.server.Manager.NCLASS.size() < 3) {
                nro.server.Manager.NCLASS.add(new nro.models.skill.NClass());
            }
            Class.forName("nro.utils.SkillUtil");
        } finally {
            nro.server.Manager.NCLASS.clear();
            nro.server.Manager.NCLASS.addAll(classes);
        }
        for (int reduction = 1; reduction <= 5; reduction++) {
            Player player = player();
            player.nPoint.hpg = 10000;
            player.nPoint.dameg = 1000;
            Item armor = item(ConstItem.GIAP_TAP_LUYEN_CAP_4, 32, 14260, 9, 10, 94, reduction);
            player.inventory.itemsBody.set(6, armor);
            player.nPoint.calPoint();
            player.nPoint.hp = player.nPoint.hpMax;
            assertEquals(reduction, player.nPoint.tlGiamst);
            assertEquals(600, player.nPoint.dame);
            assertEquals(1000 - reduction * 10, player.injured(null, 1000, true, true));
            player.inventory.itemsBody.set(6, new Item());
            player.inventory.itemsBag.add(armor);
            player.nPoint.calPoint();
            assertEquals(0, player.nPoint.tlGiamst);
            assertEquals(1400, player.nPoint.dame);
            assertEquals(1000, player.injured(null, 1000, true, true));
        }
    }

    @Test public void advancedTrainingArmorChargesCapsAndExpiresAcrossEmptyStorageSlots() throws Exception {
        var tick = EffectSkin.class.getDeclaredMethod("updateTrainArmor");
        tick.setAccessible(true);
        for (int id : new int[]{ConstItem.GIAP_TAP_LUYEN_CAP_4, ConstItem.GIAP_TAP_LUYEN_CAP_5}) {
            Player player = player();
            player.nPoint.dameg = 1000;
            Item armor = item(id, 32, 1, 9, 9999);
            player.inventory.itemsBody.set(6, armor);
            player.nPoint.calPoint();
            player.effectSkin.lastTimeAttack = System.currentTimeMillis();
            player.effectSkin.lastTimeSubTimeTrainArmor = System.currentTimeMillis();
            tick.invoke(player.effectSkin);
            assertEquals(10000, armor.itemOptions.get(0).param);
            player.effectSkin.lastTimeAddTimeTrainArmor = 0;
            tick.invoke(player.effectSkin);
            assertEquals(10000, armor.itemOptions.get(0).param);
            armor.itemOptions.get(0).param = 5;
            player.effectSkin.lastTimeAttack = 0;
            player.effectSkin.lastTimeAddTimeTrainArmor = 0;
            tick.invoke(player.effectSkin);
            assertEquals(5, armor.itemOptions.get(0).param);

            player.inventory.itemsBody.set(6, new Item());
            armor.itemOptions.get(0).param = 1;
            player.inventory.itemsBag.add(new Item());
            player.inventory.itemsBag.add(armor);
            Item boxed = item(id, 32, 1, 9, 1);
            player.inventory.itemsBox.add(new Item());
            player.inventory.itemsBox.add(boxed);
            player.nPoint.calPoint();
            player.effectSkin.lastTimeSubTimeTrainArmor = 0;
            tick.invoke(player.effectSkin);
            assertEquals(0, armor.itemOptions.get(0).param);
            assertEquals(0, boxed.itemOptions.get(0).param);
            assertEquals(1000, player.nPoint.dame);
            player.effectSkin.lastTimeSubTimeTrainArmor = 0;
            tick.invoke(player.effectSkin);
            assertEquals(0, armor.itemOptions.get(0).param);
        }
    }

    @Test public void plainAdminTrainingArmorGetsOneTimerOnFirstTrainingTick() throws Exception {
        var saved = new java.util.ArrayList<>(nro.server.Manager.ITEM_OPTION_TEMPLATES);
        try {
            while (nro.server.Manager.ITEM_OPTION_TEMPLATES.size() <= 9) {
                int id = nro.server.Manager.ITEM_OPTION_TEMPLATES.size();
                nro.server.Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "#", 0));
            }
            var tick = EffectSkin.class.getDeclaredMethod("updateTrainArmor");
            tick.setAccessible(true);
            for (int id : new int[]{ConstItem.GIAP_TAP_LUYEN_CAP_4, ConstItem.GIAP_TAP_LUYEN_CAP_5}) {
                Player player = player();
                Item armor = item(id, 32, 1);
                player.inventory.itemsBody.set(6, armor);
                player.nPoint.calPoint();
                player.effectSkin.lastTimeAttack = System.currentTimeMillis();
                player.effectSkin.lastTimeSubTimeTrainArmor = System.currentTimeMillis();
                tick.invoke(player.effectSkin);
                player.effectSkin.lastTimeAddTimeTrainArmor = 0;
                tick.invoke(player.effectSkin);
                assertEquals(1, armor.itemOptions.size());
                assertEquals(9, armor.itemOptions.get(0).optionTemplate.id);
                assertEquals(2, armor.itemOptions.get(0).param);
            }
        } finally {
            nro.server.Manager.ITEM_OPTION_TEMPLATES.clear();
            nro.server.Manager.ITEM_OPTION_TEMPLATES.addAll(saved);
        }
    }

    @Test public void luckAndGoldOptionsCanExceedOneHundredWithoutIntegerWraparound() {
        Player player = player(); player.isBoss = true;
        player.inventory.itemsBody.set(5, item(1,5,1,269,300,100,40_000));
        player.inventory.itemsBody.set(8, item(2,11,2,269,150,100,50_000));
        player.nPoint.calPoint();
        assertEquals(450, player.nPoint.tlMayMan);
        assertEquals(90_000, player.nPoint.tlGold);
        player.inventory.itemsBody.set(9, item(3,24,3,269,Integer.MAX_VALUE,100,Integer.MAX_VALUE));
        player.nPoint.calPoint();
        assertEquals(Integer.MAX_VALUE, player.nPoint.tlMayMan);
        assertEquals(Integer.MAX_VALUE, player.nPoint.tlGold);
    }
}
