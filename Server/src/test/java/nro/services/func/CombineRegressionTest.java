package nro.services.func;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.consts.ConstNpc;
import nro.consts.ConstItem;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.ItemMap;
import nro.models.map.Map;
import nro.models.map.MapTemplate;
import nro.models.map.Zone;
import nro.models.npc.Npc;
import nro.models.player.NPoint;
import nro.models.player.Player;
import nro.server.Manager;
import nro.server.io.Message;
import nro.services.InventoryService;
import nro.services.RewardService;
import nro.services.CrystalStarService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static nro.services.func.CombineServiceNew.*;

/** Offline combine menus, real inventory operations, deterministic success/failure. */
public class CombineRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> items;
    private List<ItemOptionTemplate> options;
    private List<Map> maps;
    private List<Npc> npcs;
    private MapTemplate[] mapTemplates;
    private Zone zone;
    private TestService service;
    private MenuNpc menu;
    private static class TestService extends CombineServiceNew {
        boolean success; int successOn = 1, calls, total; float chance;
        @Override boolean roll(float chance, int total) {
            this.chance = chance; this.total = total; calls++; return success && calls >= successOn;
        }
    }
    private static class MenuNpc extends Npc {
        String text; String[] buttons;
        MenuNpc(int id) { super(0, 15, 0, 0, id, 0); }
        @Override public void openBaseMenu(Player p) { }
        @Override public void confirmMenu(Player p, int select) { }
        @Override public void createOtherMenu(Player p, int index, String text, String... buttons) {
            p.iDMark.setIndexMenu(index); this.text = text; this.buttons = buttons;
        }
    }
    private static class TestPlayer extends Player {
        final List<byte[]> combinePackets = new ArrayList<>();
        @Override public int version() { return 223; }
        @Override public boolean isAdmin() { return false; }
        @Override public void sendMessage(Message message) {
            if (message.command == -81) combinePackets.add(message.getData().clone());
        }
    }
    @Before public void setup() {
        items = new ArrayList<>(Manager.ITEM_TEMPLATES); options = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        maps = new ArrayList<>(Manager.MAPS); npcs = new ArrayList<>(Manager.NPCS); mapTemplates = Manager.MAP_TEMPLATES;
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.MAPS.clear(); Manager.NPCS.clear(); Manager.MAP_TEMPLATES = new MapTemplate[0];
        for (int i = 0; i < 3200; i++) {
            ItemTemplate t = new ItemTemplate(); t.id = (short)i; t.type = 27; t.gender = 0; t.name = "fixture" + i; t.description = "";
            Manager.ITEM_TEMPLATES.add(t);
        }
        for (int i = 0; i < 300; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        type(100,0); type(101,0); type(241,0); type(555,0); type(556,1); type(557,0);
        type(650,0); type(651,1); type(652,0); type(653,1); type(654,0); type(655,1); type(656,4);
        type(657,2); type(658,3); type(659,2); type(660,3); type(661,2); type(662,3);
        type(220,14); type(221,14); type(222,14); type(223,14); type(224,14);
        for (int i=441;i<=447;i++) type(i,30);
        type(964,30); type(965,30);
        for (int i=ConstItem.SPL_CAP_2_FIRST;i<ConstItem.SPL_LAP_LANH_FIRST+9;i++) type(i,30);
        for (int i=ConstItem.NGOC_RONG_XANH_FIRST;i<=ConstItem.SPL_ANH_KIM;i++) type(i,30);
        for (int i=1285;i<=1290;i++) type(i,35);
        for (int i=1048;i<=1062;i++) type(i, (i-1048)/3);
        Map m = new Map(0, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, 1, false, 256, new ArrayList<>(), new ArrayList<>());
        m.npcs = new ArrayList<>(); Manager.MAPS.add(m); zone = m.zones.get(0);
        menu = new MenuNpc(ConstNpc.BA_HAT_MIT); new MenuNpc(ConstNpc.WHIS); new MenuNpc(ConstNpc.OBITO);
        service = new TestService();
    }
    @After public void cleanup() {
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(items);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(options);
        Manager.MAPS.clear(); Manager.MAPS.addAll(maps); Manager.NPCS.clear(); Manager.NPCS.addAll(npcs); Manager.MAP_TEMPLATES = mapTemplates;
    }
    private static void type(int id, int type) { Manager.ITEM_TEMPLATES.get(id).type = (byte)type; }
    private TestPlayer player() {
        TestPlayer p = new TestPlayer(); p.id = -1; p.name = "fixture"; p.zone = zone;
        p.nPoint = new NPoint(p) { @Override public void calPoint() { } };
        p.nPoint.hp = p.nPoint.hpMax = 1000; p.nPoint.mp = p.nPoint.mpMax = 1000;
        p.inventory.gold = 20000000000L; p.inventory.gem = 100000;
        for (int i=0;i<8;i++) p.inventory.itemsBag.add(new Item());
        for (int i=0;i<13;i++) p.inventory.itemsBody.add(new Item());
        return p;
    }
    private static Item item(int id, int quantity, int... pairs) {
        Item i = new Item(); i.template = Manager.ITEM_TEMPLATES.get(id); i.quantity = quantity;
        for (int p=0;p<pairs.length;p+=2) i.itemOptions.add(new ItemOption(pairs[p], pairs[p+1])); return i;
    }
    private static int stat(Item i, int id) { return i.itemOptions.stream().filter(o -> o.optionTemplate.id == id).mapToInt(o -> o.param).findFirst().orElse(0); }
    private static long options(Item i, int id) { return i.itemOptions.stream().filter(o -> o.optionTemplate.id == id).count(); }
    private static Item find(Player p, int id) { return p.inventory.itemsBag.stream().filter(i -> i.isNotNullItem() && i.getId() == id).findFirst().orElse(null); }
    private void preview(Player p, int type, int... indices) { service.openTabCombine(p,type); service.showInfoCombine(p,indices); }
    private void ready(Player p, int type, int... indices) { preview(p,type,indices); assertEquals(type,p.combineNew.preparedType); }
    private TestPlayer upgrade(int level, boolean protection) {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(100,1,47,1000,72,level)); p.inventory.itemsBag.set(1,item(223,100));
        if (protection) p.inventory.itemsBag.set(2,item(987,100));
        ready(p,NANG_CAP_VAT_PHAM, protection ? new int[]{0,1,2} : new int[]{0,1}); return p;
    }
    private TestPlayer socket(int used, int slots) {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(100,1,47,1000,102,used,107,slots)); p.inventory.itemsBag.set(1,item(441,2,95,5));
        ready(p,EP_SAO_TRANG_BI,0,1); return p;
    }

    @Test public void invalidDuplicateAndEmptySelectionNeverCreatesAQuote() {
        Player p=player(); p.inventory.itemsBag.set(0,item(555,1,47,100));
        for (int[] indices : new int[][]{{0,0,0},{-1},{8},{1}}) {
            preview(p,NANG_CAP_DO_TL,indices); assertEquals(-1,p.combineNew.preparedType); assertTrue(p.combineNew.itemsCombine.isEmpty());
        }
    }
    @Test public void switchingTabsClearsPreviousQuoteAndProtectionCost() {
        Player p=upgrade(2,true); assertEquals(3,p.combineNew.countDaBaoVe);
        service.openTabCombine(p,EP_SAO_TRANG_BI); assertTrue(p.combineNew.itemsCombine.isEmpty()); assertEquals(0,p.combineNew.countDaBaoVe); assertEquals(-1,p.combineNew.preparedType);
    }
    @Test public void unpreviewedConfirmationCannotUpgradeForFree() {
        Player p=player(); p.combineNew.typeCombine=NANG_CAP_VAT_PHAM; Item gear=item(100,1,47,1000), stone=item(223,100);
        p.inventory.itemsBag.set(0,gear); p.inventory.itemsBag.set(1,stone); p.combineNew.itemsCombine.add(gear); p.combineNew.itemsCombine.add(stone);
        service.success=true; service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(1000,stat(gear,47)); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void movedIngredientCancelsInsteadOfUpgradingUnownedGear() {
        Player p=upgrade(0,false); Item gear=p.inventory.itemsBag.get(0); p.inventory.itemsBody.set(0,gear); p.inventory.itemsBag.set(0,new Item());
        service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(1000,stat(gear,47)); assertEquals(100,p.inventory.itemsBag.get(1).quantity);
    }
    @Test public void changedIngredientQuantityOrStatsInvalidatesQuote() {
        Player p=upgrade(0,false); p.inventory.itemsBag.get(1).quantity--;
        service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold);
        ready(p,NANG_CAP_VAT_PHAM,0,1); p.inventory.itemsBag.get(0).itemOptions.get(0).param++;
        service.startCombine(p,0); assertEquals(0,service.calls);
    }
    @Test public void cancelButtonNeverSpendsMoneyOrMaterials() {
        Player p=upgrade(0,false); service.startCombine(p,1); service.startCombine(p,0);
        assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold); assertEquals(100,p.inventory.itemsBag.get(1).quantity);
    }
    @Test public void upgradeSuccessUsesAuthoritativeCostAndConsumesStoneCount() {
        Player p=upgrade(0,false); service.success=true; p.combineNew.goldCombine=0; p.combineNew.countDaNangCap=0; p.combineNew.ratioCombine=0;
        service.startCombine(p,0); Item gear=p.inventory.itemsBag.get(0);
        assertEquals(1100,stat(gear,47)); assertEquals(1,stat(gear,72)); assertEquals(97,p.inventory.itemsBag.get(1).quantity);
        assertEquals(19999990000L,p.inventory.gold); assertEquals(80f,service.chance,0); assertEquals(100,service.total);
    }
    @Test public void repeatConfirmationRequiresANewQuoteAndNewLevelPrice() {
        Player p=upgrade(0,false); service.success=true; service.startCombine(p,0); p.combineNew.lastTimeCombine=0; service.startCombine(p,0);
        assertEquals(1,service.calls); assertEquals(19999990000L,p.inventory.gold);
        ready(p,NANG_CAP_VAT_PHAM,0,1); service.startCombine(p,0); assertEquals(2,service.calls); assertEquals(19999920000L,p.inventory.gold); assertEquals(90,p.inventory.itemsBag.get(1).quantity);
    }
    @Test public void failureDropsEligibleLevelAndStatsAndStillChargesOneAttempt() {
        Player p=upgrade(2,false); service.startCombine(p,0); assertEquals(1,stat(p.inventory.itemsBag.get(0),72)); assertEquals(850,stat(p.inventory.itemsBag.get(0),47));
        assertEquals(89,p.inventory.itemsBag.get(1).quantity); assertEquals(19999700000L,p.inventory.gold);
    }
    @Test public void protectionPreventsLevelDropButIsConsumedOnFailure() {
        Player p=upgrade(2,true); service.startCombine(p,0); assertEquals(2,stat(p.inventory.itemsBag.get(0),72)); assertEquals(1000,stat(p.inventory.itemsBag.get(0),47)); assertEquals(97,p.inventory.itemsBag.get(2).quantity);
    }
    @Test public void insufficientProtectionOrMoneyNeverConsumesAnything() {
        Player p=upgrade(2,true); p.inventory.gold=0; service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(100,p.inventory.itemsBag.get(1).quantity);
        p=upgrade(2,true); p.inventory.itemsBag.get(2).quantity=2; service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(100,p.inventory.itemsBag.get(1).quantity);
    }
    @Test public void maxLevelNegativeLevelAndMissingStatsCannotBeUpgraded() {
        for (int level : new int[]{-1,7,8}) { Player p=player(); p.inventory.itemsBag.set(0,item(100,1,47,100,72,level)); p.inventory.itemsBag.set(1,item(223,100)); preview(p,NANG_CAP_VAT_PHAM,0,1); service.startCombine(p,0); }
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,72,0)); p.inventory.itemsBag.set(1,item(223,100)); preview(p,NANG_CAP_VAT_PHAM,0,1); service.startCombine(p,0); assertEquals(0,service.calls);
    }
    @Test public void upgradingLargeStatsSaturatesWithoutOverflow() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,47,Integer.MAX_VALUE-1)); p.inventory.itemsBag.set(1,item(223,10));
        ready(p,NANG_CAP_VAT_PHAM,0,1); service.success=true; service.startCombine(p,0); assertEquals(Integer.MAX_VALUE,stat(p.inventory.itemsBag.get(0),47));
    }
    @Test public void parallelConfirmationsSpendOnlyOneAttempt() throws Exception {
        Player p=upgrade(0,false); service.success=true; var pool=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            var a=pool.submit(() -> { start.await(); service.startCombine(p,0); return null; }); var b=pool.submit(() -> { start.await(); service.startCombine(p,0); return null; });
            start.countDown(); a.get(5,TimeUnit.SECONDS); b.get(5,TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
        assertEquals(1,service.calls); assertEquals(19999990000L,p.inventory.gold);
    }
    @Test public void socketConsumesExactlyOneCrystalAndCorrectGems() {
        Player p=socket(0,2); service.startCombine(p,0); assertEquals(5,stat(p.inventory.itemsBag.get(0),95)); assertEquals(1,stat(p.inventory.itemsBag.get(0),102)); assertEquals(1,p.inventory.itemsBag.get(1).quantity); assertEquals(99999,p.inventory.gem);
    }
    @Test public void eighthSocketChargesConfiguredFeeInsteadOfZero() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,102,7,107,8,CUONG_HOA_SPL_OPTION,8));
        p.inventory.itemsBag.set(1,item(ConstItem.SPL_LAP_LANH_FIRST,2,95,6));
        ready(p,EP_SAO_TRANG_BI,0,1); assertEquals(200,p.combineNew.gemCombine);
        service.startCombine(p,0); assertEquals(99800,p.inventory.gem); assertEquals(8,stat(p.inventory.itemsBag.get(0),102));
    }
    @Test public void invalidSocketCountersAndOverflowDoNotCharge() {
        Player p=socket(0,2); p.inventory.itemsBag.get(0).itemOptions.add(new ItemOption(95,Integer.MAX_VALUE));
        ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0); assertEquals(100000,p.inventory.gem); assertEquals(2,p.inventory.itemsBag.get(1).quantity);
        p=socket(0,2); p.inventory.itemsBag.get(0).itemOptions.add(new ItemOption(107,3)); ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0); assertEquals(100000,p.inventory.gem);
    }
    @Test public void metadataAheadOfCrystalStatCannotAlterBindingOrCounters() {
        Player p=socket(0,2); p.inventory.itemsBag.set(1,item(441,1,30,1,73,0,95,5)); ready(p,EP_SAO_TRANG_BI,0,1);
        service.startCombine(p,0); assertEquals(5,stat(p.inventory.itemsBag.get(0),95)); assertEquals(0,options(p.inventory.itemsBag.get(0),30));
    }
    @Test public void malformedCrystalWithoutStatsIsRejectedAtPreview() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,1)); p.inventory.itemsBag.set(1,item(441,1,30,1,73,0));
        preview(p,EP_SAO_TRANG_BI,0,1); assertEquals(-1,p.combineNew.preparedType); service.startCombine(p,0); assertEquals(100000,p.inventory.gem);
    }
    @Test public void dragonBallCrystalKeepsItsDefinedSocketBonus() {
        Player p=socket(0,1); p.inventory.itemsBag.set(1,item(16,1)); ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0); assertEquals(3,stat(p.inventory.itemsBag.get(0),50)); assertNull(find(p,16));
    }
    @Test public void tenDrillingAttemptsNeedTenAttemptBudgetAndChargeTenFailures() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,47,100)); p.inventory.gold=50000000; p.inventory.gem=100;
        ready(p,PHA_LE_HOA_TRANG_BI,0); assertTrue(menu.text.contains("80.0%")); assertTrue(menu.buttons[1].contains("10 ngọc"));
        service.startCombine(p,1); assertEquals(10,service.calls); assertEquals(0,p.inventory.gold); assertEquals(0,p.inventory.gem); assertEquals(0,stat(p.inventory.itemsBag.get(0),107));
    }
    @Test public void batchStopsAtFirstSuccessAndChargesOnlyUsedAttempts() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,47,100)); ready(p,PHA_LE_HOA_TRANG_BI,0); service.success=true; service.successOn=3;
        service.startCombine(p,0); assertEquals(3,service.calls); assertEquals(19985000000L,p.inventory.gold); assertEquals(99970,p.inventory.gem); assertEquals(1,stat(p.inventory.itemsBag.get(0),107)); assertEquals(1,options(p.inventory.itemsBag.get(0),107));
    }
    @Test public void singleDrillingUsesServerPriceAndImprovedEarlyRate() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,47,100)); ready(p,PHA_LE_HOA_TRANG_BI,0); p.combineNew.goldCombine=0; p.combineNew.gemCombine=0; service.success=true;
        service.startCombine(p,2); assertEquals(19995000000L,p.inventory.gold); assertEquals(99990,p.inventory.gem); assertEquals(320f,service.chance,0); assertEquals(400,service.total);
    }
    @Test public void drillingMenuAndRollAgreeAtEveryLevelAndBatchSize() {
        float[] percentages = {80, 60, 40, 20, 10, 0.25f, 0.25f, 0.125f, 0.125f, 0.125f};
        for (int stars = 0; stars < percentages.length; stars++) {
            for (int select = stars < 5 ? 0 : 2; select <= 2; select++) {
                Player p = player(); p.inventory.itemsBag.set(0, item(100, 1, 107, stars));
                ready(p, PHA_LE_HOA_TRANG_BI, 0);
                assertTrue(menu.text, menu.text.contains(percentages[stars] + "%"));
                p.combineNew.ratioCombine = 0; service.calls = 0;
                service.startCombine(p, select);
                assertEquals(select == 0 ? 100 : select == 1 ? 10 : 1, service.calls);
                assertEquals(percentages[stars], service.chance * 100 / service.total, 0);
                assertEquals(stars, stat(p.inventory.itemsBag.get(0), 107));
            }
        }
    }
    @Test public void maxDrillingAndBatchCancelCannotCharge() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,10)); preview(p,PHA_LE_HOA_TRANG_BI,0); service.startCombine(p,0); assertEquals(0,service.calls);
        p.inventory.itemsBag.set(0,item(100,1)); ready(p,PHA_LE_HOA_TRANG_BI,0); service.startCombine(p,3); assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void reopenedPacketCountsOnlyStillOwnedIngredients() {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(100,1,107,1)); p.inventory.itemsBag.set(1,item(441,1,95,5)); ready(p,EP_SAO_TRANG_BI,0,1);
        service.startCombine(p,0); byte[] packet=p.combinePackets.stream().filter(b -> b.length>0 && b[0]==1).reduce((a,b)->b).orElseThrow();
        assertEquals(1,packet[1]); assertEquals(3,packet.length); assertEquals(0,packet[2]);
    }
    @Test public void goldTransferReplacesTwoItemsInAFullBagWithoutDuplicatingOptions() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(241,1,47,100,72,4,107,2,102,1,95,5),item(555,1,47,1000)));
        ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0); Item result=find(p,555);
        assertNotNull(result); assertNull(find(p,241)); assertEquals(1400,stat(result,47)); assertEquals(4,stat(result,72)); assertEquals(2,stat(result,107)); assertEquals(1,options(result,95)); assertEquals(18000000000L,p.inventory.gold);
    }
    @Test public void gemTransferWritesTheReducedLevelAdvertisedByPreview() {
        Player p=player(); p.inventory.itemsBag.set(0,item(241,1,47,100,72,4)); p.inventory.itemsBag.set(1,item(555,1,47,1000));
        ready(p,CHUYEN_HOA_BANG_NGOC,0,1); service.startCombine(p,0); Item result=find(p,555); assertEquals(3,stat(result,72)); assertEquals(1300,stat(result,47)); assertEquals(95000,p.inventory.gem);
    }
    @Test public void upgradedRecipientCannotBeUsedForTransfer() {
        Player p=player(); p.inventory.itemsBag.set(0,item(241,1,47,100,72,4)); p.inventory.itemsBag.set(1,item(555,1,47,1000,107,1));
        preview(p,CHUYEN_HOA_BANG_VANG,0,1); assertEquals(-1,p.combineNew.preparedType); service.startCombine(p,0); assertEquals(20000000000L,p.inventory.gold); assertNotNull(find(p,241));
    }
    @Test public void activationUpgradeUsesFirstOptionAndCapsLevel() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,127,1,136,100)); p.inventory.itemsBag.set(1,item(650,1)); p.inventory.itemsBag.set(2,item(1314,1));
        ready(p,NANG_CAP_SKH,0,1,2); service.success=true; service.startCombine(p,0);
        assertEquals(2,stat(p.inventory.itemsBag.get(0),127)); assertEquals(110,stat(p.inventory.itemsBag.get(0),136)); assertEquals(18000000000L,p.inventory.gold);
        p.inventory.itemsBag.get(0).itemOptions.get(0).param=10; p.inventory.itemsBag.set(1,item(650,1)); p.inventory.itemsBag.set(2,item(1314,1));
        preview(p,NANG_CAP_SKH,0,1,2); assertEquals(-1,p.combineNew.preparedType);
    }
    @Test public void activationGearCannotAlsoServeAsItsSacrificialIngredient() {
        Player p=player(); Item gear=item(650,1,127,1,136,100); p.inventory.itemsBag.set(0,gear); p.inventory.itemsBag.set(1,item(1314,1)); p.inventory.itemsBag.set(2,item(200,1));
        ready(p,NANG_CAP_SKH,0,1,2); service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold); assertSame(gear,p.inventory.itemsBag.get(0));
    }
    @Test public void advancedActivationRecipeAcceptsTheTwoPiecesItsMenuRequests() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(650,1),item(652,1)));
        ready(p,DAP_SET_KICH_HOAT_CAO_CAP,0,1); service.startCombine(p,0); assertEquals(19500000000L,p.inventory.gold);
        assertEquals(1,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }
    @Test public void threeGodPiecesCreateTheMatchingDestroyEquipment() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(556,1),item(555,1),item(557,1)));
        ready(p,NANG_CAP_DO_TL,0,1,2); service.startCombine(p,0); assertNotNull(find(p,651)); assertEquals(19500000000L,p.inventory.gold);
    }
    @Test public void craftingAngelGearRechecksFullCountsAndUsesFreedSlots() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(1071,99),item(1311,99),item(1066,999)));
        ready(p,CHE_TAO_DO_THIEN_SU,0,1,2); service.startCombine(p,0); assertNotNull(find(p,1048)); assertEquals(19500000000L,p.inventory.gold);
    }
    @Test public void changedCraftingCountCannotConsumePartialIngredients() {
        Player p=player(); p.inventory.itemsBag.set(0,item(1071,99)); p.inventory.itemsBag.set(1,item(1311,99)); p.inventory.itemsBag.set(2,item(1066,999));
        ready(p,CHE_TAO_DO_THIEN_SU,0,1,2); p.inventory.itemsBag.get(0).quantity=98; service.startCombine(p,0); assertNull(find(p,1048)); assertEquals(20000000000L,p.inventory.gold); assertEquals(99,p.inventory.itemsBag.get(1).quantity);
    }
    @Test public void dragonBallFusionUsesTheSameRewardAsItsPreview() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(14,7))); ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,0);
        assertNotNull(find(p,925)); assertNull(find(p,1015)); assertNull(find(p,14)); assertEquals(19500000000L,p.inventory.gold);
    }
    @Test public void bulkDragonBallFusionKeepsRemainderAndCannotReplay() {
        Player p=player(); p.inventory.itemsBag.set(0,item(20,703)); ready(p,NHAP_NGOC_RONG,0);
        assertEquals("Ép tất cả",menu.buttons[1]); assertTrue(menu.text.contains("dùng 700 viên, nhận 100"));
        service.startCombine(p,1); service.startCombine(p,1);
        assertEquals(100,find(p,19).quantity); assertEquals(3,find(p,20).quantity);
        assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void bulkDragonBallFusionSupportsEveryExistingTierAndReusesConsumedSlot() {
        for(int id=14;id<=20;id++) {
            Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(id,70)));
            ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,1);
            assertNull(find(p,id)); assertEquals(10,find(p,id==14?925:id-1).quantity);
            assertEquals(id==14?15000000000L:20000000000L,p.inventory.gold);
        }
    }
    @Test public void bulkIceDragonBallFusionIsLimitedByGoldAndPreservesRewardExpiry() {
        Player p=player(); p.inventory.gold=1200000000L; p.inventory.itemsBag.set(0,item(926,70));
        ready(p,NHAP_NGOC_RONG,0); assertTrue(menu.text.contains("dùng 14 viên, nhận 2"));
        assertTrue(menu.text.contains("1000000000 vàng")); service.startCombine(p,1);
        assertEquals(56,find(p,926).quantity); assertEquals(2,find(p,925).quantity);
        assertEquals(70,stat(find(p,925),93)); assertEquals(200000000L,p.inventory.gold);
    }
    @Test public void bulkDragonBallFusionRejectsFullBagWithoutConsumingAnything() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(14,15)));
        ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,1);
        assertEquals(15,find(p,14).quantity); assertNull(find(p,925)); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void bulkDragonBallFusionCanMergeIntoAnExistingStackInAFullBag() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(20,15),item(19,5,73,0)));
        ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,1);
        assertEquals(1,find(p,20).quantity); assertEquals(7,find(p,19).quantity);
    }
    @Test public void singleDragonBallFusionStillConsumesOnlySevenAndCancelDoesNothing() {
        Player p=player(); p.inventory.itemsBag.set(0,item(20,70)); ready(p,NHAP_NGOC_RONG,0);
        service.startCombine(p,2); assertEquals(70,find(p,20).quantity); assertNull(find(p,19));
        ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,0);
        assertEquals(63,find(p,20).quantity); assertEquals(1,find(p,19).quantity);
    }
    @Test public void bulkDragonBallFusionRejectsChangedIngredientsAndInsufficientGold() {
        Player p=player(); p.inventory.itemsBag.set(0,item(20,70)); ready(p,NHAP_NGOC_RONG,0);
        find(p,20).quantity=69; service.startCombine(p,1); assertEquals(69,find(p,20).quantity); assertNull(find(p,19));
        p=player(); p.inventory.gold=499999999L; p.inventory.itemsBag.set(0,item(14,70));
        ready(p,NHAP_NGOC_RONG,0); service.startCombine(p,1);
        assertEquals(70,find(p,14).quantity); assertNull(find(p,925)); assertEquals(499999999L,p.inventory.gold);
    }
    @Test public void bookUpgradeFailureConsumesToolsButKeepsBook() {
        Player p=player(); Item book=item(1285,1,50,10,230,3,231,1000); p.inventory.itemsBag.set(0,book); p.inventory.itemsBag.set(1,item(1282,10));
        ready(p,NANG_CAP_SACH_TUYET_KY,0,1); service.startCombine(p,0); assertSame(book,p.inventory.itemsBag.get(0)); assertNull(find(p,1282)); assertNull(find(p,1286)); assertEquals(10f,service.chance,0);
    }
    @Test public void successfulBookUpgradeWorksInFullBagAndPreservesOptions() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(1285,1,50,10,230,3,231,1000),item(1282,10)));
        ready(p,NANG_CAP_SACH_TUYET_KY,0,1); service.success=true; service.startCombine(p,0); assertNotNull(find(p,1286)); assertNull(find(p,1285)); assertNull(find(p,1282)); assertEquals(10,stat(find(p,1286),50));
    }
    @Test public void failedBookReplacementDoesNotEraseTheOriginalOrTools() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(1285,2,50,10,230,3,231,1000),item(1282,11)));
        ready(p,NANG_CAP_SACH_TUYET_KY,0,1); service.success=true; service.startCombine(p,0); assertEquals(2,p.inventory.itemsBag.get(0).quantity); assertEquals(11,p.inventory.itemsBag.get(1).quantity); assertNull(find(p,1286));
    }
    @Test public void washingBookInFullBagPreservesRestrictionsAndUsesOneWash() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(1285,1,50,10,230,3,231,1000,30,1)));
        p.inventory.itemsBag.get(0).createTime=123;
        ready(p,TAY_SACH,0); service.startCombine(p,0); Item book=find(p,1285); assertEquals(2,stat(book,230)); assertEquals(1,options(book,229)); assertEquals(1,stat(book,30));
        assertEquals(123,book.createTime);
    }
    @Test public void earringUpgradePreservesBindingExpiryAndOriginalTimestamp() {
        Player p=player(); Item earring=item(454,1,72,1,30,1,93,7); earring.createTime=123;
        p.inventory.itemsBag.set(0,earring); p.inventory.itemsBag.set(1,item(933,1,31,9999)); ready(p,NANG_CAP_BONG_TAI,0,1);
        service.success=true; service.startCombine(p,0); assertEquals(921,earring.getId()); assertEquals(1,stat(earring,30)); assertEquals(7,stat(earring,93)); assertEquals(123,earring.createTime); assertEquals(99980,p.inventory.gem); assertEquals(19995000000L,p.inventory.gold);
    }
    @Test public void dropCrystals444And445AlwaysHaveValidSocketAttributes() throws Exception {
        Method init=RewardService.class.getDeclaredMethod("initBaseOptionSaoPhaLe",ItemMap.class); init.setAccessible(true);
        for (int id:new int[]{444,445}) { ItemMap drop=new ItemMap(zone,id,1,0,0,-1); init.invoke(RewardService.gI(),drop); assertEquals(id==444?98:99,drop.options.get(0).optionTemplate.id); assertEquals(3,drop.options.get(0).param); }
    }
    @Test public void advancedCrystalMenusOpenTheirCombineTabsWithoutPreparingAnEmptyRecipe() {
        TestPlayer p=player();
        for (int type:new int[]{NANG_CAP_SAO_PHA_LE,DANH_BONG_SAO_PHA_LE,CUONG_HOA_LO_SAO_PHA_LE,TAO_DA_HEMATILE}) {
            p.combinePackets.clear(); service.openTabCombine(p,type); assertEquals(1,p.combinePackets.size()); assertEquals(-1,p.combineNew.preparedType);
        }
    }

    private TestPlayer crystalUpgrade(boolean protection) {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(441,3,95,5,30,0));
        p.inventory.itemsBag.set(1,item(ConstItem.HEMATITE,2));
        if (protection) p.inventory.itemsBag.set(2,item(987,4));
        ready(p,NANG_CAP_SAO_PHA_LE,protection ? new int[]{0,1,2} : new int[]{0,1}); return p;
    }
    private TestPlayer polish() {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(ConstItem.SPL_CAP_2_FIRST,4,95,5,30,0));
        p.inventory.itemsBag.set(1,item(ConstItem.DA_MAI,3)); ready(p,DANH_BONG_SAO_PHA_LE,0,1); return p;
    }
    private TestPlayer strengthen() {
        TestPlayer p=player(); p.inventory.itemsBag.set(0,item(100,1,47,1000,107,8,102,7,228,0,30,0));
        p.inventory.itemsBag.set(1,item(ConstItem.HEMATITE,2)); p.inventory.itemsBag.set(2,item(ConstItem.DUI_DUC,3));
        ready(p,CUONG_HOA_LO_SAO_PHA_LE,2,0,1); return p;
    }
    @Test public void crystalUpgradeSuccessConsumesOneOfEachAndPreservesSourceRestrictions() {
        Player p=crystalUpgrade(false); long created=p.inventory.itemsBag.get(0).createTime;
        service.success=true; service.startCombine(p,0); Item reward=find(p,ConstItem.SPL_CAP_2_FIRST);
        assertNotNull(reward); assertEquals(1,reward.quantity); assertEquals(5,stat(reward,95));
        assertEquals(1,options(reward,30)); assertEquals(created,reward.createTime);
        assertEquals(2,find(p,441).quantity); assertEquals(1,find(p,ConstItem.HEMATITE).quantity);
        assertEquals(19900000000L,p.inventory.gold); assertEquals(99950,p.inventory.gem);
        assertEquals(30f,service.chance,0); assertEquals(100,service.total);
    }
    @Test public void allSevenNormalCrystalColorsProduceMatchingLevelTwoIdentities() {
        for (int color=0;color<7;color++) {
            Player p=player(); p.inventory.itemsBag.set(0,item(441+color,1,95+color,color==3||color==4?3:5));
            p.inventory.itemsBag.set(1,item(ConstItem.HEMATITE,1)); ready(p,NANG_CAP_SAO_PHA_LE,0,1);
            service.success=true; service.startCombine(p,0);
            assertNotNull(find(p,ConstItem.SPL_CAP_2_FIRST+color)); assertNull(find(p,441+color));
        }
    }
    @Test public void crystalUpgradeFailureConsumesFullRecipeIncludingOneProtectionStone() {
        Player p=crystalUpgrade(true); service.startCombine(p,0);
        assertNull(find(p,ConstItem.SPL_CAP_2_FIRST)); assertEquals(2,find(p,441).quantity);
        assertEquals(1,find(p,ConstItem.HEMATITE).quantity); assertEquals(3,find(p,987).quantity);
        assertEquals(50f,service.chance,0); assertEquals(19900000000L,p.inventory.gold); assertEquals(99950,p.inventory.gem);
    }
    @Test public void crystalUpgradeCombinesRubyAndGemAndRecomputesFees() {
        Player p=crystalUpgrade(false); p.inventory.ruby=40; p.inventory.gem=20;
        p.combineNew.goldCombine=0; p.combineNew.gemCombine=0; p.combineNew.ratioCombine=100;
        service.success=true; service.startCombine(p,0);
        assertEquals(0,p.inventory.ruby); assertEquals(10,p.inventory.gem); assertEquals(19900000000L,p.inventory.gold);
        assertEquals(30f,service.chance,0);
    }
    @Test public void advancedCrystalInsufficientFundsNeverConsumeOrRoll() {
        for (int mode=0;mode<3;mode++) {
            Player p=crystalUpgrade(false);
            if (mode==0) p.inventory.gold=99_999_999; else if(mode==1) p.inventory.gem=49; else p.inventory.ruby=-1;
            service.startCombine(p,0); assertEquals(3,find(p,441).quantity); assertEquals(2,find(p,ConstItem.HEMATITE).quantity);
            assertEquals(0,service.calls);
        }
    }
    @Test public void polishSuccessAddsBonusAndKeepsExtraMaterials() {
        Player p=polish(); service.success=true; service.startCombine(p,0);
        Item reward=find(p,ConstItem.SPL_LAP_LANH_FIRST); assertNotNull(reward); assertEquals(6,stat(reward,95));
        assertEquals(1,options(reward,30)); assertEquals(2,find(p,ConstItem.SPL_CAP_2_FIRST).quantity);
        assertEquals(2,find(p,ConstItem.DA_MAI).quantity); assertEquals(19900000000L,p.inventory.gold);
        assertEquals(100000,p.inventory.gem); assertEquals(30f,service.chance,0);
    }
    @Test public void polishFailureConsumesTwoCrystalsOneStoneAndFullGold() {
        Player p=polish(); service.startCombine(p,0);
        assertNull(find(p,ConstItem.SPL_LAP_LANH_FIRST)); assertEquals(2,find(p,ConstItem.SPL_CAP_2_FIRST).quantity);
        assertEquals(2,find(p,ConstItem.DA_MAI).quantity); assertEquals(19900000000L,p.inventory.gold);
    }
    @Test public void polishSupportsEveryColorIncludingExistingBlackAndWhite() {
        for (int color=0;color<9;color++) {
            int id=color<7?ConstItem.SPL_CAP_2_FIRST+color:color==7?964:965;
            int statId=color<7?95+color:color==7?14:ConstItem.OPTION_NE_CHI_MANG;
            Player p=player(); p.inventory.itemsBag.set(0,item(id,2,statId,color<7?5:2));
            p.inventory.itemsBag.set(1,item(ConstItem.DA_MAI,1)); ready(p,DANH_BONG_SAO_PHA_LE,0,1);
            service.success=true; service.startCombine(p,0); Item reward=find(p,ConstItem.SPL_LAP_LANH_FIRST+color);
            assertNotNull(reward); assertEquals(color<7?(color==2?8:6):3,stat(reward,statId));
        }
    }
    @Test public void polishRequiresTwoRawCrystalsAndRejectsOverflow() {
        Player p=player(); p.inventory.itemsBag.set(0,item(ConstItem.SPL_CAP_2_FIRST,1,95,5));
        p.inventory.itemsBag.set(1,item(ConstItem.DA_MAI,1)); preview(p,DANH_BONG_SAO_PHA_LE,0,1);
        assertEquals(-1,p.combineNew.preparedType);
        p.inventory.itemsBag.set(0,item(ConstItem.SPL_CAP_2_FIRST,2,95,Integer.MAX_VALUE));
        preview(p,DANH_BONG_SAO_PHA_LE,0,1); service.startCombine(p,0);
        assertEquals(-1,p.combineNew.preparedType); assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void hematiteConsumesExactlyFiveAcrossDifferentColorsAndIsGuaranteed() {
        Player p=player(); p.inventory.itemsBag.set(0,item(ConstItem.SPL_CAP_2_FIRST,2,95,5));
        p.inventory.itemsBag.set(1,item(964,4,14,2)); p.inventory.itemsBag.set(2,item(965,6,ConstItem.OPTION_NE_CHI_MANG,2));
        ready(p,TAO_DA_HEMATILE,0,1,2); service.startCombine(p,0);
        assertNull(find(p,ConstItem.SPL_CAP_2_FIRST)); assertEquals(1,find(p,964).quantity); assertEquals(6,find(p,965).quantity);
        Item reward=find(p,ConstItem.HEMATITE); assertEquals(1,reward.quantity); assertEquals(1,options(reward,30));
        assertEquals(19999000000L,p.inventory.gold); assertEquals(0,service.calls);
    }
    @Test public void hematiteRequiresFiveLevelTwoCrystalsWithoutAcceptingShinyOrNormalOnes() {
        for (int id:new int[]{ConstItem.SPL_CAP_2_FIRST,441,ConstItem.SPL_LAP_LANH_FIRST}) {
            Player p=player(); p.inventory.itemsBag.set(0,item(id,id==ConstItem.SPL_CAP_2_FIRST?4:5,95,5));
            preview(p,TAO_DA_HEMATILE,0); service.startCombine(p,0);
            assertEquals(-1,p.combineNew.preparedType); assertEquals(20000000000L,p.inventory.gold); assertNull(find(p,ConstItem.HEMATITE));
        }
    }
    @Test public void hematiteCanReplaceFullyConsumedMaterialsInAFullBag() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(ConstItem.SPL_CAP_2_FIRST,5,95,5)));
        ready(p,TAO_DA_HEMATILE,0); service.startCombine(p,0); assertNotNull(find(p,ConstItem.HEMATITE));
        assertEquals(1,p.inventory.itemsBag.size()); assertEquals(19999000000L,p.inventory.gold);
    }
    @Test public void crystalOutputCapacityIsCheckedBeforeAnyCostOrRandomRoll() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(ConstItem.SPL_CAP_2_FIRST,10,95,5)));
        ready(p,TAO_DA_HEMATILE,0); service.startCombine(p,0);
        assertEquals(10,find(p,ConstItem.SPL_CAP_2_FIRST).quantity); assertEquals(20000000000L,p.inventory.gold);
        p=polish(); p.inventory.itemsBag=new ArrayList<>(List.of(p.inventory.itemsBag.get(0),p.inventory.itemsBag.get(1)));
        ready(p,DANH_BONG_SAO_PHA_LE,0,1); service.startCombine(p,0);
        assertEquals(4,find(p,ConstItem.SPL_CAP_2_FIRST).quantity); assertEquals(3,find(p,ConstItem.DA_MAI).quantity);
        assertEquals(20000000000L,p.inventory.gold); assertEquals(0,service.calls);
    }
    @Test public void strengtheningSuccessPreservesStatsAndUsesAnUnoccupiedOptionId() {
        Player p=strengthen(); service.success=true; service.startCombine(p,0); Item gear=find(p,100);
        assertEquals(1000,stat(gear,47)); assertEquals(7,stat(gear,102)); assertEquals(8,stat(gear,107));
        assertEquals(8,stat(gear,CUONG_HOA_SPL_OPTION)); assertEquals(1,options(gear,CUONG_HOA_SPL_OPTION));
        assertEquals(1,options(gear,228)); assertEquals(1,options(gear,30));
        assertEquals(1,find(p,ConstItem.HEMATITE).quantity); assertEquals(2,find(p,ConstItem.DUI_DUC).quantity);
        assertEquals(99950,p.inventory.gem); assertEquals(20000000000L,p.inventory.gold); assertEquals(50f,service.chance,0);
    }
    @Test public void strengtheningFailureConsumesBothMaterialsButKeepsEquipmentIntact() {
        Player p=strengthen(); Item original=nro.services.ItemService.gI().copyItem(find(p,100)); service.startCombine(p,0);
        assertTrue(InventoryService.gI().sameItem(original,find(p,100))); assertEquals(0,stat(find(p,100),CUONG_HOA_SPL_OPTION));
        assertEquals(1,find(p,ConstItem.HEMATITE).quantity); assertEquals(2,find(p,ConstItem.DUI_DUC).quantity);
        assertEquals(99950,p.inventory.gem); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void strengtheningRejectsMissingSocketsRepeatedAndMalformedStrengthening() {
        for (int mode=0;mode<4;mode++) {
            Player p=strengthen(); Item gear=find(p,100);
            if(mode==0) gear.itemOptions.stream().filter(o->o.optionTemplate.id==107).findFirst().orElseThrow().param=7;
            else { gear.itemOptions.add(new ItemOption(CUONG_HOA_SPL_OPTION,mode==1?8:0));
                if(mode==2) gear.itemOptions.add(new ItemOption(CUONG_HOA_SPL_OPTION,0));
                if(mode==3) gear.quantity=2; }
            preview(p,CUONG_HOA_LO_SAO_PHA_LE,0,1,2); service.startCombine(p,0);
            assertEquals(-1,p.combineNew.preparedType); assertEquals(99950+50,p.inventory.gem); assertEquals(0,service.calls);
        }
    }
    @Test public void eighthSocketRequiresStrengtheningAndAcceptsOrdinaryAndUnpolishedCrystals() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,8,102,7));
        p.inventory.itemsBag.set(1,item(ConstItem.SPL_LAP_LANH_FIRST,1,95,6));
        preview(p,EP_SAO_TRANG_BI,0,1); assertEquals(-1,p.combineNew.preparedType);
        p.inventory.itemsBag.get(0).itemOptions.add(new ItemOption(CUONG_HOA_SPL_OPTION,8));
        for(int id:new int[]{441,ConstItem.SPL_CAP_2_FIRST}) {
            p.inventory.itemsBag.set(1,item(id,1,95,5)); preview(p,EP_SAO_TRANG_BI,0,1);
            service.startCombine(p,0); assertEquals(8,stat(find(p,100),102)); assertEquals(99800,p.inventory.gem);
            p=player(); p.inventory.itemsBag.set(0,item(100,1,107,8,102,7,CUONG_HOA_SPL_OPTION,8));
        }
    }
    @Test public void shinyAndNewUnpolishedCrystalsCannotBypassTheAdvancedSocketInEarlierSlots() {
        for(int id:new int[]{ConstItem.SPL_CAP_2_FIRST,ConstItem.SPL_LAP_LANH_FIRST}) {
            Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,8)); p.inventory.itemsBag.set(1,item(id,1,95,5));
            preview(p,EP_SAO_TRANG_BI,0,1); assertEquals(-1,p.combineNew.preparedType);
        }
    }
    @Test public void dragonBallCanFillAStrengthenedEighthSocket() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,8,102,7,CUONG_HOA_SPL_OPTION,8));
        p.inventory.itemsBag.set(1,item(16,1)); ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
        assertEquals(8,stat(find(p,100),102)); assertEquals(3,stat(find(p,100),50)); assertNull(find(p,16));
    }
    @Test public void changedAdvancedRecipeAndRepeatedConfirmationCannotSpendAgain() {
        Player p=crystalUpgrade(false); p.inventory.itemsBag.get(1).quantity=1; service.startCombine(p,0);
        assertEquals(20000000000L,p.inventory.gold); assertEquals(0,service.calls);
        ready(p,NANG_CAP_SAO_PHA_LE,0,1); service.success=true; service.startCombine(p,0);
        p.combineNew.lastTimeCombine=0; service.startCombine(p,0);
        assertEquals(19900000000L,p.inventory.gold); assertEquals(1,service.calls); assertEquals(1,find(p,ConstItem.SPL_CAP_2_FIRST).quantity);
    }
    @Test public void concurrentHematiteConfirmationsSpendOnlyOneRecipe() throws Exception {
        Player p=player(); p.inventory.itemsBag.set(0,item(ConstItem.SPL_CAP_2_FIRST,10,95,5)); ready(p,TAO_DA_HEMATILE,0);
        var executor=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            var first=executor.submit(()->{start.await();service.startCombine(p,0);return null;});
            var second=executor.submit(()->{start.await();service.startCombine(p,0);return null;});
            start.countDown(); first.get(5,TimeUnit.SECONDS); second.get(5,TimeUnit.SECONDS);
        } finally { executor.shutdownNow(); }
        assertEquals(5,find(p,ConstItem.SPL_CAP_2_FIRST).quantity); assertEquals(1,find(p,ConstItem.HEMATITE).quantity);
        assertEquals(19999000000L,p.inventory.gold);
    }
    @Test public void advancedRecipeCancellationInvalidatesTheConfirmation() {
        Player p=crystalUpgrade(false); service.startCombine(p,1); service.startCombine(p,0);
        assertEquals(20000000000L,p.inventory.gold); assertEquals(3,find(p,441).quantity); assertEquals(0,service.calls);
    }
    @Test public void newlyCraftedCrystalIsBoundEvenWithAnUnboundBaseAndKeepsExpiry() {
        Player p=player(); Item base=item(441,1,95,5,93,7); base.createTime=123456;
        p.inventory.itemsBag.set(0,base); p.inventory.itemsBag.set(1,item(ConstItem.HEMATITE,1,30,0));
        ready(p,NANG_CAP_SAO_PHA_LE,0,1); service.success=true; service.startCombine(p,0);
        Item reward=find(p,ConstItem.SPL_CAP_2_FIRST); assertEquals(1,options(reward,30));
        assertEquals(7,stat(reward,93)); assertEquals(123456,reward.createTime);
    }
    @Test public void zeroStrengtheningMarkerIsUpdatedInsteadOfDuplicated() {
        Player p=strengthen(); find(p,100).itemOptions.add(new ItemOption(CUONG_HOA_SPL_OPTION,0));
        ready(p,CUONG_HOA_LO_SAO_PHA_LE,0,1,2); service.success=true; service.startCombine(p,0);
        assertEquals(1,options(find(p,100),CUONG_HOA_SPL_OPTION)); assertEquals(8,stat(find(p,100),CUONG_HOA_SPL_OPTION));
    }
    @Test public void transferringGearKeepsItsStrengthenedEighthSocket() {
        Player p=player(); p.inventory.itemsBag.set(0,item(241,1,47,100,72,4,107,8,102,7,CUONG_HOA_SPL_OPTION,8));
        p.inventory.itemsBag.set(1,item(555,1,47,1000)); ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0);
        Item target=find(p,555); assertEquals(8,stat(target,CUONG_HOA_SPL_OPTION)); assertEquals(7,stat(target,102));
        assertEquals(8,stat(target,107)); assertEquals(1,options(target,CUONG_HOA_SPL_OPTION));
    }

    @Test public void ninthDrillMatchesEighthAndTenthUsesItsOwnFees() {
        for (int slots : new int[]{7,8,9}) {
            Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,slots));
            ready(p,PHA_LE_HOA_TRANG_BI,0); service.success=true; service.startCombine(p,2);
            assertEquals(slots+1,stat(find(p,100),107));
            assertEquals(20000000000L-(slots==9?500000000L:200000000L),p.inventory.gold);
            assertEquals(100000-(slots==9?50:80),p.inventory.gem);
            assertEquals(0.5f,service.chance,0); assertEquals(400,service.total);
        }
    }

    @Test public void tenthDrillUsesPinkGemsBeforeGreenAndCannotStartAnUnaffordableBatch() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,9)); p.inventory.gem=20; p.inventory.ruby=40;
        ready(p,PHA_LE_HOA_TRANG_BI,0); service.success=true; service.startCombine(p,2);
        assertEquals(10,stat(find(p,100),107)); assertEquals(0,p.inventory.ruby); assertEquals(10,p.inventory.gem);
        p=player(); p.inventory.itemsBag.set(0,item(100,1,107,9)); p.inventory.gem=0; p.inventory.ruby=50;
        ready(p,PHA_LE_HOA_TRANG_BI,0); service.startCombine(p,1);
        assertEquals(9,stat(find(p,100),107)); assertEquals(50,p.inventory.ruby); assertEquals(20000000000L,p.inventory.gold);
    }

    @Test public void strengtheningTenSlotsMustUnlockEightNineThenTenWithoutAddingStats() {
        Player p=strengthen(); find(p,100).itemOptions.stream().filter(o->o.optionTemplate.id==107).findFirst().orElseThrow().param=10;
        p.inventory.itemsBag.set(1,item(ConstItem.HEMATITE,3));
        p.inventory.itemsBag.set(2,item(ConstItem.DUI_DUC,3));
        for (int next=8;next<=10;next++) {
            p.combineNew.lastTimeCombine=0; ready(p,CUONG_HOA_LO_SAO_PHA_LE,0,1,2);
            service.success=true; service.startCombine(p,0);
            assertEquals(next,stat(find(p,100),CUONG_HOA_SPL_OPTION)); assertEquals(7,stat(find(p,100),102));
            assertEquals(1000,stat(find(p,100),47));
        }
        assertEquals(99800,p.inventory.gem); assertNull(find(p,ConstItem.HEMATITE));
        preview(p,CUONG_HOA_LO_SAO_PHA_LE,0); assertEquals(-1,p.combineNew.preparedType);
    }

    @Test public void ninthSocketRequiresItsOwnStrengtheningAndSupportsTheEighthSocketMaterials() {
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,9,102,8,CUONG_HOA_SPL_OPTION,8));
        p.inventory.itemsBag.set(1,item(16,1)); preview(p,EP_SAO_TRANG_BI,0,1); assertEquals(-1,p.combineNew.preparedType);
        find(p,100).itemOptions.stream().filter(o->o.optionTemplate.id==CUONG_HOA_SPL_OPTION).findFirst().orElseThrow().param=9;
        ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
        assertEquals(9,stat(find(p,100),102)); assertEquals(3,stat(find(p,100),50)); assertEquals(99800,p.inventory.gem);
    }

    @Test public void allTenthCrystalsRoundTripTheirExactStatsWithoutRemovingEarlierBonuses() {
        for (int kind=1;kind<=8;kind++) {
            int value=kind==1||kind==5?3:10;
            Player p=player(); Item gear=item(100,1,107,10,102,9,CUONG_HOA_SPL_OPTION,10);
            for (ItemOption stat : CrystalStarService.endgameStats(kind,value)) gear.itemOptions.add(new ItemOption(stat.optionTemplate.id,40));
            p.inventory.itemsBag.set(0,gear); p.inventory.itemsBag.set(1,CrystalStarService.recover(kind,value));
            ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
            assertEquals(10,stat(find(p,100),102));
            for (ItemOption stat : CrystalStarService.endgameStats(kind,value)) assertEquals(40+value,stat(find(p,100),stat.optionTemplate.id));
            assertTrue(find(p,100).getDisplayOptions().stream().noneMatch(o->o.optionTemplate.id>=274&&o.optionTemplate.id<=276));
            p.combineNew.lastTimeCombine=0; p.inventory.ruby=100;
            ready(p,GO_SAO_PHA_LE_10,0); service.startCombine(p,0);
            assertEquals(9,stat(find(p,100),102)); assertEquals(10,stat(find(p,100),CUONG_HOA_SPL_OPTION));
            for (ItemOption stat : CrystalStarService.endgameStats(kind,value)) assertEquals(40,stat(find(p,100),stat.optionTemplate.id));
            Item recovered=find(p,ConstItem.NGOC_RONG_XANH_FIRST+kind-1);
            assertNotNull(recovered); assertEquals(value,CrystalStarService.endgameValue(recovered));
            assertEquals(0,p.inventory.ruby); assertEquals(99800,p.inventory.gem);
            p.combineNew.lastTimeCombine=0; service.startCombine(p,0); assertEquals(99800,p.inventory.gem);
        }
    }

    @Test public void everyCrystalFamilyWorksInAllThreeAdvancedSlotsAndTenthRemovalRestoresIt() {
        List<Item> crystals=new ArrayList<>();
        for(int id=14;id<=20;id++) crystals.add(item(id,1));
        for(int id=441;id<=447;id++) crystals.add(item(id,1,95+id-441,5));
        crystals.add(item(964,1,14,2)); crystals.add(item(965,1,ConstItem.OPTION_NE_CHI_MANG,2));
        for(int id=3098;id<=3104;id++) crystals.add(item(id,1,95+id-3098,5));
        for(int color=0;color<9;color++) crystals.add(item(3105+color,1,color<7?95+color:color==7?14:ConstItem.OPTION_NE_CHI_MANG,color==2?8:3));
        for(int kind=1;kind<=8;kind++) crystals.add(CrystalStarService.recover(kind,kind==1||kind==5?3:10));
        assertEquals(40,crystals.size());
        for(int slot=8;slot<=10;slot++) for(Item source:crystals) {
            Player p=player(); Item gear=item(100,1,107,slot,102,slot-1,CUONG_HOA_SPL_OPTION,slot);
            int kind=CrystalStarService.socketKind(source), value=CrystalStarService.socketValue(source);
            List<ItemOption> additions=CrystalStarService.socketStats(kind,value);
            for(ItemOption stat:additions) gear.itemOptions.add(new ItemOption(stat.optionTemplate.id,40));
            p.inventory.itemsBag.set(0,gear); p.inventory.itemsBag.set(1,nro.services.ItemService.gI().copyItem(source));
            ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
            String context="slot "+slot+", item "+source.getId();
            assertEquals(context,slot,stat(find(p,100),102)); assertEquals(context,99800,p.inventory.gem);
            assertNull(context,find(p,source.getId()));
            for(ItemOption stat:additions) assertEquals(context,40+stat.param,stat(find(p,100),stat.optionTemplate.id));
            if(slot!=10) continue;
            p.combineNew.lastTimeCombine=0; ready(p,GO_SAO_PHA_LE_10,0); service.startCombine(p,0);
            assertEquals(context,9,stat(find(p,100),102)); assertEquals(context,99700,p.inventory.gem);
            for(ItemOption stat:additions) assertEquals(context,40,stat(find(p,100),stat.optionTemplate.id));
            Item restored=find(p,source.getId()); assertNotNull(context,restored);
            assertEquals(context,value,CrystalStarService.socketValue(restored)); assertEquals(context,1,options(restored,30));
            if(additions.get(0).optionTemplate.id==14) assertEquals(context,0,stat(find(p,100),ConstItem.OPTION_CHI_MANG_KHAM));
        }
    }

    @Test public void earlierAdvancedSlotsKeepTimedCrystalsButTenthCannotMakeThemPermanent() {
        for(int slot=8;slot<=10;slot++) {
            Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,slot,102,slot-1,CUONG_HOA_SPL_OPTION,slot));
            p.inventory.itemsBag.set(1,item(3105,1,95,6,93,7)); preview(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
            assertEquals(slot==10?9:slot,stat(find(p,100),102)); assertEquals(slot==10?100000:99800,p.inventory.gem);
        }
    }

    @Test public void tenthSocketRejectsUnstrengthenedMalformedAndExpiringCrystals() {
        for (int mode=0;mode<4;mode++) {
            Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,10,102,9,CUONG_HOA_SPL_OPTION,mode==0?9:10));
            Item crystal=mode==1?item(441,1,108,5):CrystalStarService.recover(7,7);
            if(mode==2) crystal.itemOptions.add(new ItemOption(96,7));
            if(mode==3) crystal.itemOptions.add(new ItemOption(93,7));
            p.inventory.itemsBag.set(1,crystal); preview(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
            assertEquals(-1,p.combineNew.preparedType); assertEquals(100000,p.inventory.gem);
        }
    }

    @Test public void removingTenthCrystalFromFullBagOrCorruptGearCannotSpendOrStripStats() {
        for (boolean corrupt : new boolean[]{false,true}) {
            Player p=player(); Item gear=item(100,1,107,10,102,10,CUONG_HOA_SPL_OPTION,10,
                    ConstItem.OPTION_VIEN_O_10,7,ConstItem.OPTION_CHI_SO_O_10,7,95,12,96,corrupt?6:12);
            p.inventory.itemsBag=new ArrayList<>(List.of(gear)); preview(p,GO_SAO_PHA_LE_10,0); service.startCombine(p,0);
            assertEquals(100000,p.inventory.gem); assertEquals(10,stat(find(p,100),102)); assertEquals(12,stat(find(p,100),95));
        }
    }

    @Test public void blackAndWhiteCrystalsKeepDistinctStatsAndOrdinaryDodgeIsNotCriticalDodge() {
        for (int id:new int[]{964,965}) {
            Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,1));
            Item crystal=nro.services.ItemService.gI().createLegacyItem((short)id); p.inventory.itemsBag.set(1,crystal);
            ready(p,EP_SAO_TRANG_BI,0,1); service.startCombine(p,0);
            assertEquals(2,stat(find(p,100),id==964?14:ConstItem.OPTION_NE_CHI_MANG)); assertEquals(0,stat(find(p,100),108));
        }
        Player p=player(); p.inventory.itemsBag.set(0,item(100,1,107,1)); p.inventory.itemsBag.set(1,item(965,1,108,2));
        preview(p,EP_SAO_TRANG_BI,0,1); assertEquals(-1,p.combineNew.preparedType);
    }

    @Test public void polishingCanConsumeTwoSeparateMatchingStacksButRejectsMismatchedStats() {
        Player p=player(); p.inventory.itemsBag.set(0,item(964,1,14,2)); p.inventory.itemsBag.set(1,item(964,1,14,2));
        p.inventory.itemsBag.set(2,item(ConstItem.DA_MAI,1)); ready(p,DANH_BONG_SAO_PHA_LE,0,1,2);
        service.success=true; service.startCombine(p,0); assertEquals(3,stat(find(p,3112),14)); assertNull(find(p,964));
        p=player(); p.inventory.itemsBag.set(0,item(965,1,ConstItem.OPTION_NE_CHI_MANG,2));
        p.inventory.itemsBag.set(1,item(965,1,ConstItem.OPTION_NE_CHI_MANG,3)); p.inventory.itemsBag.set(2,item(ConstItem.DA_MAI,1));
        preview(p,DANH_BONG_SAO_PHA_LE,0,1,2); assertEquals(-1,p.combineNew.preparedType);
    }

    @Test public void transferPreservesSocketCriticalAndReversibleTenthCrystal() {
        Player p=player(); p.inventory.itemsBag.set(0,item(241,1,47,100,72,4,107,10,102,10,CUONG_HOA_SPL_OPTION,10,
                14,5,ConstItem.OPTION_CHI_MANG_KHAM,5,ConstItem.OPTION_VIEN_O_10,5,ConstItem.OPTION_CHI_SO_O_10,3));
        p.inventory.itemsBag.set(1,item(555,1,47,1000)); ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0);
        Item target=find(p,555); assertEquals(5,stat(target,14)); assertEquals(10,stat(target,102));
        p.combineNew.lastTimeCombine=0; int index=p.inventory.itemsBag.indexOf(target);
        ready(p,GO_SAO_PHA_LE_10,index); service.startCombine(p,0);
        assertEquals(2,stat(find(p,555),14)); assertEquals(3,stat(find(p,3124),14));
    }

    private static SummonDragon wish(Player p,int menu,int selection) throws Exception {
        SummonDragon dragon=new SummonDragon(false); dragon.playerSummonShenron=p;
        for (var value : java.util.Map.of("menuShenron",menu,"select",selection,menu==ConstNpc.BLACK_SHENRON?"isBlackShenronAppear":"isShenronAppear",true).entrySet()) {
            var field=SummonDragon.class.getDeclaredField(value.getKey()); field.setAccessible(true);
            if(value.getKey().equals("select")) field.setByte(dragon,((Integer)value.getValue()).byteValue());
            else field.set(dragon,value.getValue());
        }
        var star=SummonDragon.class.getDeclaredField("shenronStar"); star.setAccessible(true); star.setByte(dragon,(byte)1);
        return dragon;
    }

    @Test public void ordinaryCrystalWishGivesOneSpecialAndOneNormalExactlyOnce() throws Exception {
        Player p=player(); p.inventory.gold=0;
        SummonDragon dragon=wish(p,ConstNpc.SHENRON_1_2,4); dragon.confirmWish(p);
        long count=p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum();
        assertEquals(2,count);
        Item special=p.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&(i.getId()==964||i.getId()==965)).findFirst().orElseThrow();
        assertEquals(2,stat(special,special.getId()==964?14:ConstItem.OPTION_NE_CHI_MANG));
        dragon.confirmWish(p); assertEquals(2,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum());
    }

    @Test public void fullBagWishKeepsTheDragonAndCannotGrantOnlyHalfItsRewards() throws Exception {
        Player p=player(); p.inventory.gold=0; p.inventory.itemsBag=new ArrayList<>(List.of(new Item()));
        SummonDragon dragon=wish(p,ConstNpc.SHENRON_1_2,4); dragon.confirmWish(p);
        assertTrue(p.inventory.itemsBag.stream().noneMatch(Item::isNotNullItem)); assertSame(p,dragon.playerSummonShenron);
        p.inventory.itemsBag.add(new Item()); dragon.confirmWish(p); assertNull(dragon.playerSummonShenron);
        assertEquals(2,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }

    @Test public void superWishesProduceACrystalChestOrAValidTenthCrystal() throws Exception {
        for (int selection : new int[]{5,6}) {
            Player p=player(); p.inventory.gold=0; SummonDragon dragon=wish(p,ConstNpc.BLACK_SHENRON,selection);
            dragon.confirmWish(p); Item reward=p.inventory.itemsBag.stream().filter(Item::isNotNullItem).findFirst().orElseThrow();
            if(selection==5) assertEquals(ConstItem.RUONG_SAO_PHA_LE,reward.getId());
            else assertTrue(CrystalStarService.endgameValue(reward)>0);
            assertNull(dragon.playerSummonShenron);
        }
    }

    @Test public void loadingPersistedCrystalsDoesNotRerollOrDuplicateTheirOptions() {
        for(int id : new int[]{964,965,ConstItem.NGOC_RONG_XANH_FIRST,ConstItem.NGOC_RONG_XANH_FIRST+6}) {
            Item loaded=nro.services.ItemService.gI().createNewItem((short)id);
            assertTrue(loaded.itemOptions.isEmpty());
        }
        for(int kind=1;kind<=8;kind++) {
            Item created=nro.services.ItemService.gI().createLegacyItem((short)(ConstItem.NGOC_RONG_XANH_FIRST+kind-1));
            assertTrue(CrystalStarService.endgameValue(created)>0);
        }
    }

    @Test public void committedWishCannotRepeatEvenIfInventoryNotificationFails() throws Exception {
        Player p=player(); p.inventory.gold=0;
        p.nPoint=new NPoint(p) {@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};
        SummonDragon dragon=wish(p,ConstNpc.SHENRON_1_2,4);
        assertThrows(IllegalStateException.class,()->dragon.confirmWish(p));
        assertNull(dragon.playerSummonShenron); dragon.confirmWish(p);
        assertEquals(2,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum());
    }

    @Test public void strangersInvalidSelectionsAndWrongDragonMenusCannotChangeOrClaimAWish() throws Exception {
        Player p=player(), stranger=player(); SummonDragon dragon=wish(p,ConstNpc.SHENRON_1_2,4);
        dragon.showConfirmShenron(stranger,ConstNpc.SHENRON_1_1,(byte)0);
        dragon.showConfirmShenron(p,ConstNpc.SHENRON_1_2,(byte)-1);
        dragon.showConfirmShenron(p,ConstNpc.SHENRON_1_2,(byte)99);
        dragon.showConfirmShenron(p,ConstNpc.BLACK_SHENRON,(byte)5);
        dragon.showConfirmShenron(p,ConstNpc.SHENRON_3,(byte)0);
        dragon.confirmWish(stranger); dragon.shenronLeave(stranger,SummonDragon.WISHED);
        assertSame(p,dragon.playerSummonShenron); assertEquals(0,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
        dragon.confirmWish(p); assertNull(dragon.playerSummonShenron);
        assertEquals(2,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum());
    }

    @Test public void concurrentWishConfirmationsCannotDuplicateRewards() throws Exception {
        Player p=player(); SummonDragon dragon=wish(p,ConstNpc.SHENRON_1_2,4);
        var executor=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            var a=executor.submit(()->{start.await();dragon.confirmWish(p);return null;});
            var b=executor.submit(()->{start.await();dragon.confirmWish(p);return null;});
            start.countDown(); a.get(5,TimeUnit.SECONDS); b.get(5,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        assertEquals(2,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum());
    }

    @Test public void missingSelectedBallCannotSummonOrConsumeTheRestOfTheSet() {
        Player p=player(); for(int id=15;id<=20;id++) p.inventory.itemsBag.set(id-15,item(id,1));
        SummonDragon dragon=new SummonDragon(false); dragon.openMenuSummonShenron(p,(byte)1,SummonDragon.DRAGON_SHENRON);
        dragon.summonShenron(p); assertNull(dragon.playerSummonShenron);
        for(int id=15;id<=20;id++) assertEquals(1,find(p,id).quantity);
    }

    @Test public void allNormalDragonSetsConsumeExactlyTheirOwnBallsAndKeepTheirWishTier() throws Exception {
        for(int star=1;star<=3;star++) {
            Player p=player(); int first=13+star;
            for(int id=first;id<=20;id++) p.inventory.itemsBag.set(id-first,item(id,2));
            SummonDragon dragon=new SummonDragon(false); dragon.openMenuSummonShenron(p,(byte)star,SummonDragon.DRAGON_SHENRON);
            dragon.summonShenron(p); assertSame(p,dragon.playerSummonShenron);
            for(int id=first;id<=20;id++) assertEquals(1,find(p,id).quantity);
            dragon.openMenuSummonShenron(p,(byte)1,SummonDragon.DRAGON_SHENRON);
            var tier=SummonDragon.class.getDeclaredField("shenronStar");tier.setAccessible(true);assertEquals(star,tier.getByte(dragon));
            dragon.showConfirmShenron(p,star==1?ConstNpc.SHENRON_1_1:star==2?ConstNpc.SHENRON_2:ConstNpc.SHENRON_3,(byte)0);
            dragon.confirmWish(p); assertNull(dragon.playerSummonShenron);
        }
    }

    @Test public void superDragonStillConsumesOneBallAndOffersItsOwnCrystalWish() {
        Player p=player(); zone.map.mapId=5; p.inventory.itemsBag.set(0,item(1015,2));
        SummonDragon dragon=new SummonDragon(false); dragon.openMenuSummonShenron(p,(byte)1015,SummonDragon.DRAGON_BLACK_SHENRON);
        dragon.summonBlackShenron(p); assertSame(p,dragon.playerSummonShenron); assertEquals(1,find(p,1015).quantity);
        dragon.showConfirmShenron(p,ConstNpc.BLACK_SHENRON,(byte)5); dragon.confirmWish(p);
        assertNull(dragon.playerSummonShenron); assertEquals(1,find(p,ConstItem.RUONG_SAO_PHA_LE).quantity);
    }

    @Test public void concurrentSummonsReserveOneOwnerAndConsumeOnlyTheWinningSet() throws Exception {
        Player a=player(),b=player(); a.id=1;b.id=2;
        for(Player p:List.of(a,b)) for(int id=14;id<=20;id++) p.inventory.itemsBag.set(id-14,item(id,1));
        SummonDragon dragon=new SummonDragon(false);
        dragon.openMenuSummonShenron(a,(byte)1,SummonDragon.DRAGON_SHENRON);dragon.openMenuSummonShenron(b,(byte)1,SummonDragon.DRAGON_SHENRON);
        var executor=Executors.newFixedThreadPool(2); CountDownLatch start=new CountDownLatch(1);
        try {
            var first=executor.submit(()->{start.await();dragon.summonShenron(a);return null;});
            var second=executor.submit(()->{start.await();dragon.summonShenron(b);return null;});
            start.countDown();first.get(5,TimeUnit.SECONDS);second.get(5,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        Player winner=dragon.playerSummonShenron,loser=winner==a?b:a; assertNotNull(winner);
        assertEquals(0,winner.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
        assertEquals(7,loser.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }

    @Test public void activeDragonPreventsOtherDragonTypesFromReplacingItsOwnerOrConsumingBalls() throws Exception {
        Player owner=player(); SummonDragon dragon=wish(owner,ConstNpc.SHENRON_1_2,4);
        Player p=player(); zone.map.mapId=5; p.inventory.itemsBag.set(0,item(1015,1));
        dragon.openMenuSummonShenron(p,(byte)1015,SummonDragon.DRAGON_BLACK_SHENRON); dragon.summonBlackShenron(p);
        assertSame(owner,dragon.playerSummonShenron); assertEquals(1,find(p,1015).quantity);
        for(int i=0;i<7;i++) p.inventory.itemsBag.set(i,item(925+i,1));
        dragon.openMenuSummonShenron(p,(byte)925,SummonDragon.DRAGON_ICE_SHENRON); dragon.summonIceShenron(p);
        assertSame(owner,dragon.playerSummonShenron); for(int id=925;id<=931;id++) assertEquals(1,find(p,id).quantity);
        dragon.confirmWish(owner); assertNull(dragon.playerSummonShenron);
    }

    @Test public void radarTransferAddsSocketCriticalToTheUpgradedNativeCritical() {
        type(241,4); type(555,4); Player p=player();
        p.inventory.itemsBag.set(0,item(241,1,14,15,72,4,107,9,102,9,CUONG_HOA_SPL_OPTION,9,ConstItem.OPTION_CHI_MANG_KHAM,5));
        p.inventory.itemsBag.set(1,item(555,1,14,10));
        ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0);
        assertEquals(19,stat(find(p,555),14)); assertEquals(5,stat(find(p,555),ConstItem.OPTION_CHI_MANG_KHAM));
    }

    @Test public void hatMitConfirmationRoutesEveryAdvancedCrystalOperation() throws Exception {
        Map kame=new Map(5,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,
                new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        kame.npcs=new ArrayList<>(); Manager.MAPS.add(kame);
        Npc npc=nro.models.npc.NpcFactory.createNPC(5,1,0,0,ConstNpc.BA_HAT_MIT,0);
        var singleton=CombineServiceNew.class.getDeclaredField("i"); singleton.setAccessible(true);
        Object previous=singleton.get(null); singleton.set(null,service);
        try {
            for(int type:new int[]{NANG_CAP_SAO_PHA_LE,DANH_BONG_SAO_PHA_LE,CUONG_HOA_LO_SAO_PHA_LE,TAO_DA_HEMATILE,GO_SAO_PHA_LE_10}) {
                Player p;
                if(type==NANG_CAP_SAO_PHA_LE) p=crystalUpgrade(false);
                else if(type==DANH_BONG_SAO_PHA_LE) p=polish();
                else if(type==CUONG_HOA_LO_SAO_PHA_LE) p=strengthen();
                else {
                    p=player();
                    p.inventory.itemsBag.set(0,type==TAO_DA_HEMATILE?item(ConstItem.SPL_CAP_2_FIRST,5,95,5)
                            :item(100,1,107,10,102,10,CUONG_HOA_SPL_OPTION,10,50,10,
                                    ConstItem.OPTION_VIEN_O_10,2,ConstItem.OPTION_CHI_SO_O_10,10));
                    ready(p,type,0);
                }
                p.zone=kame.zones.get(0); service.success=true; npc.confirmMenu(p,0);
                assertEquals(-1,p.combineNew.preparedType); assertEquals(ConstNpc.IGNORE_MENU,p.iDMark.getIndexMenu());
                if(type==GO_SAO_PHA_LE_10) assertNotNull(find(p,ConstItem.NGOC_RONG_XANH_FIRST+1));
                else if(type==TAO_DA_HEMATILE) assertNotNull(find(p,ConstItem.HEMATITE));
                else if(type==CUONG_HOA_LO_SAO_PHA_LE) assertEquals(8,stat(find(p,100),CUONG_HOA_SPL_OPTION));
                else assertEquals(19900000000L,p.inventory.gold);
            }
        } finally { singleton.set(null,previous); }
    }
    @Test public void angelUpgradeMissingRecipeIsRejectedBeforePayment() {
        Player p=player(); p.inventory.itemsBag.set(0,item(1048,1,47,1000)); p.inventory.itemsBag.set(1,item(1074,1));
        preview(p,NANG_CAP_DO_THIEN_SU,0,1); service.startCombine(p,0); assertEquals(0,service.calls); assertEquals(20000000000L,p.inventory.gold);
    }
    @Test public void angelUpgradeFailureConsumesOnlyMaterialsAndKeepsTheArmor() {
        Player p=player(); Item gear=item(1048,1,47,1000); p.inventory.itemsBag.set(0,gear); p.inventory.itemsBag.set(1,item(1071,2));
        ready(p,NANG_CAP_DO_THIEN_SU,0,1); service.startCombine(p,0); assertSame(gear,p.inventory.itemsBag.get(0)); assertEquals(1,p.inventory.itemsBag.get(1).quantity);
        assertEquals(19500000000L,p.inventory.gold); assertEquals(150,service.total); assertEquals(20f,service.chance,0);
    }

    @Test public void washingBookFindsItsStatWithoutRemovingLeadingBindingOrExpiry() {
        Player p=player(); Item book=item(1285,1,30,1,93,7,231,1000,50,10,230,3);
        book.createTime=123; p.inventory.itemsBag.set(0,book); ready(p,TAY_SACH,0); service.startCombine(p,0);
        Item result=find(p,1285); assertEquals(1,stat(result,30)); assertEquals(7,stat(result,93));
        assertEquals(1000,stat(result,231)); assertEquals(123,result.createTime);
        assertEquals(0,options(result,50)); assertEquals(1,options(result,229)); assertEquals(2,stat(result,230));
    }

    @Test public void appraisalFindsTheMarkerAfterMetadataAndPreservesAllOtherOptions() {
        Player p=player(); Item book=item(1285,1,30,1,93,7,229,0,230,3,231,1000);
        book.createTime=123; p.inventory.itemsBag.set(0,book); p.inventory.itemsBag.set(1,item(1283,2));
        ready(p,GIAM_DINH_SACH,0,1); service.startCombine(p,0); Item result=find(p,1285);
        assertEquals(0,options(result,229)); assertEquals(1,stat(result,30)); assertEquals(7,stat(result,93));
        assertEquals(123,result.createTime); assertEquals(1,find(p,1283).quantity);
        assertEquals(1,options(result,50)+options(result,77)+options(result,103));
    }

    @Test public void unidentifiedBookCannotUpgradeWhenItsMarkerIsAfterMetadata() {
        Player p=player(); Item book=item(1285,1,30,1,229,0,230,3,231,1000);
        p.inventory.itemsBag.set(0,book); p.inventory.itemsBag.set(1,item(1282,10));
        ready(p,NANG_CAP_SACH_TUYET_KY,0,1); service.success=true; service.startCombine(p,0);
        assertSame(book,p.inventory.itemsBag.get(0)); assertEquals(10,find(p,1282).quantity);
        assertNull(find(p,1286)); assertEquals(0,service.calls);
    }

    @Test public void unidentifiedBookAndNegativeWashCountCannotBeWashed() {
        for (Item book : List.of(item(1285,1,30,1,229,0,230,3),item(1285,1,50,10,230,-1))) {
            Player p=player(); p.inventory.itemsBag.set(0,book); ready(p,TAY_SACH,0); service.startCombine(p,0);
            assertSame(book,p.inventory.itemsBag.get(0));
        }
    }

    @Test public void transferKeepsTheSourceExpirationClockInsteadOfRestartingIt() {
        Player p=player(); Item source=item(241,1,47,100,72,4,93,7);
        source.createTime=System.currentTimeMillis()-2*86400000L;
        p.inventory.itemsBag.set(0,source); p.inventory.itemsBag.set(1,item(555,1,47,1000));
        ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0);
        assertEquals(7,stat(find(p,555),93)); assertEquals(source.createTime,find(p,555).createTime);
    }

    @Test public void transferCannotReplaceAShorterTargetExpiryWithALongerSourceExpiry() {
        Player p=player(); Item source=item(241,1,47,100,72,4,93,10,196,2000000000);
        Item target=item(555,1,47,1000,93,2,196,1900000000);
        source.createTime=target.createTime-86400000L;
        p.inventory.itemsBag.set(0,source); p.inventory.itemsBag.set(1,target);
        ready(p,CHUYEN_HOA_BANG_VANG,0,1); service.startCombine(p,0); Item result=find(p,555);
        assertEquals(2,stat(result,93)); assertEquals(target.createTime,result.createTime);
        assertEquals(1900000000,stat(result,196));
    }

    @Test public void destroyTicketExchangeCanReuseTheConsumedEquipmentSlot() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(555,1,47,1000)));
        ready(p,DOI_VE_HUY_DIET,0); service.startCombine(p,0);
        assertNull(find(p,555)); assertNotNull(find(p,2001)); assertEquals(19500000000L,p.inventory.gold);
    }

    @Test public void activationConversionSucceedsInAFullBagUsingItsConsumedSlots() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(650,1),item(555,1)));
        ready(p,DAP_SET_KICH_HOAT,0,1); service.success=true; service.startCombine(p,0);
        assertNull(find(p,650)); assertNull(find(p,555)); assertEquals(19500000000L,p.inventory.gold);
        assertEquals(1,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }

    @Test public void activationFailureInAFullBagConsumesTheAdvertisedAttempt() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(650,1)));
        ready(p,DAP_SET_KICH_HOAT,0); service.startCombine(p,0);
        assertNull(find(p,650)); assertEquals(19500000000L,p.inventory.gold); assertEquals(1,service.calls);
    }

    @Test public void extendingCostumeInPlaceDoesNotRequireAnEmptyBagSlot() {
        type(200,5); Player p=player(); Item costume=item(200,1,93,7,30,1); costume.createTime=123;
        p.inventory.itemsBag=new ArrayList<>(List.of(costume,item(2022,2)));
        ready(p,GIA_HAN_CAI_TRANG,0,1); service.startCombine(p,0);
        assertEquals(8,stat(find(p,200),93)); assertEquals(123,find(p,200).createTime);
        assertEquals(1,find(p,2022).quantity); assertEquals(19500000000L,p.inventory.gold);
    }

    @Test public void refreshFailureStillFinalizesTheConsumedQuoteAndCooldown() {
        Player p=upgrade(0,false); p.nPoint=new NPoint(p) {
            @Override public void refreshEquipmentBonuses() { throw new IllegalStateException("synthetic refresh failure"); }
        };
        assertThrows(IllegalStateException.class,()->service.startCombine(p,0));
        assertEquals(-1,p.combineNew.preparedType); assertTrue(p.combineNew.preparedItems.isEmpty());
        assertEquals(ConstNpc.IGNORE_MENU,p.iDMark.getIndexMenu()); assertEquals(0,p.combineNew.goldCombine);
        assertTrue(p.combineNew.lastTimeCombine>0); assertEquals(19999990000L,p.inventory.gold);
    }

    @Test public void earringUpgradeAndRerollCannotRemoveAnAbsoluteExpiration() {
        Player p=player(); Item earring=item(454,1,72,1,196,1900000000,30,1);
        p.inventory.itemsBag.set(0,earring); p.inventory.itemsBag.set(1,item(933,1,31,9999));
        ready(p,NANG_CAP_BONG_TAI,0,1); assertTrue(menu.text.contains("50%"));
        service.success=true; service.startCombine(p,0); assertEquals(1900000000,stat(earring,196));
        p.combineNew.lastTimeCombine=0;
        p.inventory.itemsBag.set(1,item(934,99)); p.inventory.itemsBag.set(2,item(935,1));
        ready(p,MO_CHI_SO_BONG_TAI,0,1,2); assertTrue(menu.text.contains("22%"));
        service.startCombine(p,0); assertEquals(1900000000,stat(earring,196));
        assertEquals(22f,service.chance,0); assertEquals(1,stat(earring,30));
    }

    @Test public void transferredEarlierExpiryIsChosenByDeadlineRatherThanDayCount() {
        Player p=player(); Item source=item(241,1,47,100,72,4,93,7);
        Item target=item(555,1,47,1000,93,2); source.createTime=target.createTime-6*86400000L;
        p.inventory.itemsBag.set(0,source); p.inventory.itemsBag.set(1,target);
        ready(p,CHUYEN_HOA_BANG_NGOC,0,1); service.startCombine(p,0); Item result=find(p,555);
        assertEquals(7,stat(result,93)); assertEquals(source.createTime,result.createTime);
        assertEquals(95000,p.inventory.gem);
    }

    @Test public void fullBagActivationDoesNotRepeatAfterItsInventoryRefreshFails() {
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(650,1),item(555,1)));
        ready(p,DAP_SET_KICH_HOAT,0,1); service.success=true;
        p.nPoint=new NPoint(p) {
            @Override public void refreshEquipmentBonuses() { throw new IllegalStateException("synthetic refresh failure"); }
        };
        assertThrows(IllegalStateException.class,()->service.startCombine(p,0));
        service.startCombine(p,0);
        assertNull(find(p,650)); assertNull(find(p,555)); assertEquals(19500000000L,p.inventory.gold);
        assertEquals(1,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }
}
