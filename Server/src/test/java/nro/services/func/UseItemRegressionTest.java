package nro.services.func;

import java.util.*;
import java.util.concurrent.*;
import nro.models.item.*;
import nro.models.player.*;
import nro.server.Manager;
import nro.server.io.Message;
import nro.services.*;
import nro.models.task.Achivement;
import nro.models.task.SideTaskTemplate;
import nro.consts.ConstTask;
import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.models.map.Zone;
import nro.models.npc.NpcFactory;
import nro.models.boss.BossManager;
import nro.models.boss.td.TuanLocEvent;
import nro.models.skill.Skill;
import org.junit.*;
import static org.junit.Assert.*;

public class UseItemRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private static class TestPlayer extends Player {
        @Override public int version() {return 238;}
        @Override public boolean isAdmin() {return false;}
        @Override public void sendMessage(Message message) { }
    }
    @Before public void setup() {
        templates=new ArrayList<>(Manager.ITEM_TEMPLATES);options=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.clear();
        for(int id=0;id<3200;id++) {ItemTemplate t=new ItemTemplate();t.id=(short)id;t.type=27;t.gender=0;t.name="fixture"+id;t.description="";Manager.ITEM_TEMPLATES.add(t);}
        for(int id=0;id<300;id++)Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id,"#",0));
        for(int id=441;id<=447;id++)Manager.ITEM_TEMPLATES.get(id).type=30;
        for(int id=0;id<35;id++)Manager.ITEM_TEMPLATES.get(id).type=(byte)(id<3?0:id<9?1:id<12?3:id==12?4:2);
    }
    @After public void cleanup() {
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_TEMPLATES.addAll(templates);
        Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(options);
    }

    @Test public void crystalChestConsumesOneAndAlwaysCreatesAUsableReward() throws Exception {
        for(int id : new int[]{964,965}) Manager.ITEM_TEMPLATES.get(id).type=30;
        for(int id=ConstItem.SPL_CAP_2_FIRST;id<ConstItem.SPL_LAP_LANH_FIRST+9;id++)Manager.ITEM_TEMPLATES.get(id).type=30;
        for(int attempt=0;attempt<50;attempt++) {
            Player p=player(); p.inventory.itemsBag.set(0,item(ConstItem.RUONG_SAO_PHA_LE,1)); use(p,0,1,0);
            assertEquals(0,count(p,ConstItem.RUONG_SAO_PHA_LE));
            Item reward=p.inventory.itemsBag.stream().filter(Item::isNotNullItem).findFirst().orElseThrow();
            assertEquals(1,reward.quantity);
            if(reward.template.type==30)assertTrue(reward.itemOptions.stream().anyMatch(o->o.param>0&&o.optionTemplate.id!=30));
        }
    }

    @Test public void fullCrystalChestBagDoesNotConsumeTheChestWhenTheRewardCannotFit() throws Exception {
        for(int id : new int[]{964,965}) Manager.ITEM_TEMPLATES.get(id).type=30;
        for(int id=ConstItem.SPL_CAP_2_FIRST;id<ConstItem.SPL_LAP_LANH_FIRST+9;id++)Manager.ITEM_TEMPLATES.get(id).type=30;
        Player p=player(); p.inventory.itemsBag=new ArrayList<>(List.of(item(ConstItem.RUONG_SAO_PHA_LE,2)));
        use(p,0,1,0); assertEquals(2,count(p,ConstItem.RUONG_SAO_PHA_LE));
    }
    private Player player() {
        Player p=new TestPlayer();p.id=-1;p.name="fixture";p.loaded=true;
        p.nPoint=new NPoint(p) {@Override public void calPoint() {} @Override public void refreshEquipmentBonuses() {}};
        p.nPoint.power=1000000000L;
        for(int i=0;i<20;i++)p.inventory.itemsBag.add(new Item());return p;
    }
    private Item item(int id,int qty,int... pairs) {Item i=ItemService.gI().createLegacyItem((short)id,qty);for(int n=0;n<pairs.length;n+=2)i.itemOptions.add(new ItemOption(pairs[n],pairs[n+1]));return i;}
    private void use(Player p,int type,int where,int index) throws Exception {
        UseItem.gI().doItem(p,new Message((byte)-43,new byte[]{(byte)type,(byte)where,(byte)index}));
    }
    private long count(Player p,int id) {return p.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.template.behaviorId()==id).mapToLong(i->i.quantity).sum();}

    @Test public void zeroOrNegativeQuantityCannotActivateABuff() throws Exception {
        for(int qty:new int[]{0,-1}) {Player p=player();p.inventory.itemsBag.set(0,item(381,qty));use(p,0,1,0);assertFalse(p.itemTime.isUseCuongNo);}
    }
    @Test public void blackBagBuffsCanBeUsedAndConsumeExactlyOneItem() throws Exception {
        for (int id : new int[]{ConstItem.CUONG_NO_2, ConstItem.BO_HUYET_2, ConstItem.BO_KHI_2, ConstItem.AN_DANH_2}) {
            Player p=player();p.inventory.itemsBag.set(0,item(id,2));use(p,0,1,0);
            assertEquals(1,count(p,id));
            assertTrue(switch(id) {
                case ConstItem.CUONG_NO_2 -> p.itemTime.isUseCuongNo2;
                case ConstItem.BO_HUYET_2 -> p.itemTime.isUseBoHuyet2;
                case ConstItem.BO_KHI_2 -> p.itemTime.isUseBoKhi2;
                default -> p.itemTime.isUseAnDanh;
            });
        }
    }
    @Test public void woodChestWithInsufficientSpaceDoesNotLoseAnyRewardOrTheChest() throws Exception {
        Player p=player();Item chest=item(570,1,72,11);chest.createTime-=86400001L;
        p.inventory.itemsBag=new ArrayList<>(List.of(chest));use(p,0,1,0);
        assertEquals(1,count(p,570));assertEquals(0,p.inventory.gold);assertEquals(0,p.inventory.ruby);assertTrue(p.textRuongGo.isEmpty());
    }
    @Test public void woodChestRefreshFailureCannotAwardWithoutConsumingTheChest() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("synthetic refresh failure")) {
        Player p=player();Item chest=item(570,1,72,1);chest.createTime-=86400001L;p.inventory.itemsBag.set(0,chest);
        p.nPoint=new NPoint(p) {@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};
        use(p,0,1,0);assertEquals(0,count(p,570));assertEquals(100000,p.inventory.gold);

        }
    }
    @Test public void starterGiftContainsTheLastCrystalColorToo() {
        Player p=player();Item gift=item(1312,1);p.inventory.itemsBag.set(0,gift);UseItem.gI().hopQuaTanThu(p,gift);
        assertEquals(10,count(p,447));assertEquals(0,count(p,1312));
    }
    @Test public void stalePublicGiftReferenceCannotBeOpenedAgain() {
        Player p=player();Item gift=item(1312,1);p.inventory.itemsBag.set(0,gift);
        UseItem.gI().hopQuaTanThu(p,gift);long total=p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum();
        p.inventory.itemsBag.addAll(Collections.nCopies(15,new Item()));UseItem.gI().hopQuaTanThu(p,gift);
        assertEquals(total,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).mapToLong(i->i.quantity).sum());
    }
    private Achivement achievement(Player p) {
        Achivement a=new Achivement();a.setId(0);a.setName("fixture");a.setDetail("");a.setFinish(true);a.setMoney(100);
        p.playerTask.achivements.add(a);return a;
    }
    @Test public void achievementCanOnlyBeClaimedOnce() {
        Player p=player();achievement(p);TaskService.gI().rewardAchivement(p,(byte)0);TaskService.gI().rewardAchivement(p,(byte)0);
        assertEquals(100,p.inventory.ruby);
    }
    @Test public void invalidAchievementIndexAndOverflowNeverAwardAnything() {
        Player p=player();Achivement a=achievement(p);p.inventory.ruby=Integer.MAX_VALUE;
        TaskService.gI().rewardAchivement(p,(byte)-1);TaskService.gI().rewardAchivement(p,(byte)1);TaskService.gI().rewardAchivement(p,(byte)0);
        assertEquals(Integer.MAX_VALUE,p.inventory.ruby);assertFalse(a.isReceive());
    }
    @Test public void protectionBlocksAchievementClaim() {
        Player p=player();Achivement a=achievement(p);p.isUseMaBaoVe=true;TaskService.gI().rewardAchivement(p,(byte)0);
        assertEquals(0,p.inventory.ruby);assertFalse(a.isReceive());
    }
    private void sideTask(Player p) {
        p.playerTask.sideTask.template=new SideTaskTemplate();p.playerTask.sideTask.template.name="fixture";
        p.playerTask.sideTask.level=ConstTask.EASY;p.playerTask.sideTask.count=p.playerTask.sideTask.maxCount=1;
    }
    @Test public void fullBagDoesNotFinishASideTaskWithoutItsItemReward() {
        Player p=player();sideTask(p);p.inventory.itemsBag=new ArrayList<>(List.of(item(300,1)));
        TaskService.gI().paySideTask(p);assertNotNull(p.playerTask.sideTask.template);assertEquals(0,p.inventory.gold);
    }
    @Test public void sideTaskRefreshFailureCannotRepeatItsItemReward() {
        Player p=player();sideTask(p);p.nPoint=new NPoint(p) {@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};
        try {TaskService.gI().paySideTask(p);}catch(IllegalStateException expected) { }
        assertNull(p.playerTask.sideTask.template);assertEquals(ConstTask.GOLD_EASY,p.inventory.gold);
        TaskService.gI().paySideTask(p);
        assertEquals(1,p.inventory.itemsBag.stream().filter(Item::isNotNullItem).count());
    }
    @Test public void successfulPacketOpenUsesTheWholeStarterBundle() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,item(1312,1));use(p,0,1,0);
        assertEquals(10,count(p,447));assertEquals(0,count(p,1312));
    }
    @Test public void unrequestedAndStaleUseConfirmationsCannotOpenAReplacementGift() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,item(1312,1));use(p,3,1,0);
        assertEquals(1,count(p,1312));assertEquals(0,count(p,447));
        Manager.ITEM_TEMPLATES.get(381).type=22;p.inventory.itemsBag.set(0,item(381,1));use(p,0,1,0);
        assertNotNull(p.iDMark.getPendingItemUse());p.inventory.itemsBag.set(0,item(1312,1));use(p,3,1,0);
        assertEquals(1,count(p,1312));assertEquals(0,count(p,447));assertNull(p.iDMark.getPendingItemUse());
    }
    @Test public void confirmedUseIsOneShotAndRejectsChangedQuantities() throws Exception {
        Player p=player();Manager.ITEM_TEMPLATES.get(381).type=22;Item satellite=item(381,2);
        p.inventory.itemsBag.set(0,satellite);use(p,0,1,0);satellite.quantity=3;use(p,3,1,0);
        assertNull(p.iDMark.getPendingItemUse());assertEquals(3,count(p,381));
    }
    @Test public void futureDatedWoodChestCannotBypassItsWait() throws Exception {
        Player p=player();Item chest=item(570,1,72,1);chest.createTime+=2*86400000L;
        p.inventory.itemsBag.set(0,chest);use(p,0,1,0);assertEquals(1,count(p,570));assertEquals(0,p.inventory.gold);
    }
    @Test public void woodChestLevelDoesNotDependOnLeadingMetadata() throws Exception {
        Player p=player();Item chest=item(570,1,30,0,72,1);chest.createTime-=86400001L;
        p.inventory.itemsBag.set(0,chest);use(p,0,1,0);assertEquals(0,count(p,570));assertEquals(100000,p.inventory.gold);
    }
    @Test public void multiRewardOverflowOrLackOfSpaceDoesNotPartiallyGrantAnything() {
        Player p=player();Item gift=item(2139,2);p.inventory.itemsBag=new ArrayList<>(List.of(gift,new Item()));
        assertFalse(InventoryService.gI().exchangeRewards(p,gift,List.of(item(200,1),item(201,1)),10,20,30));
        assertEquals(2,count(p,2139));assertEquals(0,count(p,200));assertEquals(0,p.inventory.gold);
        p.inventory.ruby=Integer.MAX_VALUE;
        assertFalse(InventoryService.gI().exchangeRewards(p,gift,List.of(item(200,1)),0,0,1));
        assertEquals(2,count(p,2139));assertEquals(0,count(p,200));
        Manager.ITEM_TEMPLATES.get(201).type=9;
        assertFalse(InventoryService.gI().exchangeRewards(p,gift,List.of(item(201,1)),Long.MAX_VALUE,0,0));
        assertEquals(2,count(p,2139));assertEquals(0,p.inventory.gold);
    }
    @Test public void consumedGiftSlotAndWalletRewardsAreCommittedTogether() {
        Player p=player();Item gift=item(2139,1),reward=item(200,1);
        Manager.ITEM_TEMPLATES.get(201).type=9;Manager.ITEM_TEMPLATES.get(202).type=10;Manager.ITEM_TEMPLATES.get(203).type=34;
        p.inventory.itemsBag=new ArrayList<>(List.of(gift));
        assertTrue(InventoryService.gI().exchangeRewards(p,gift,List.of(reward,item(201,10),item(202,20),item(203,30)),100,200,300));
        assertEquals(1,count(p,200));assertEquals(0,count(p,2139));assertEquals(110,p.inventory.gold);
        assertEquals(220,p.inventory.gem);assertEquals(330,p.inventory.ruby);assertEquals(1,reward.quantity);
        assertFalse(InventoryService.gI().exchangeRewards(p,gift,List.of(reward),0,0,0));
    }
    @Test public void fullBagEventGiftWithExtraBoxesKeepsTheGiftWhenNoRewardFits() {
        Player p=player();Item gift=item(2139,2);p.inventory.itemsBag=new ArrayList<>(List.of(gift));
        UseItem.gI().hopquaHalloween(p,1,gift);assertEquals(2,count(p,2139));
    }
    @Test public void eventGiftRefreshFailureConsumesExactlyOneBeforeAnyRetry() {
        Player p=player();Item gift=item(2135,1);p.inventory.itemsBag.set(0,gift);
        p.nPoint=new NPoint(p) {@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};
        assertThrows(IllegalStateException.class,()->UseItem.gI().hopquatrungthu(p,1,gift));
        UseItem.gI().hopquatrungthu(p,1,gift);assertEquals(0,count(p,2135));assertEquals(1,count(p,2136));
    }
    @Test public void concurrentAchievementClaimsHaveOnlyOneWinner() throws Exception {
        Player p=player();achievement(p);var executor=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            Callable<Void> claim=()->{start.await();TaskService.gI().rewardAchivement(p,(byte)0);return null;};
            var a=executor.submit(claim);var b=executor.submit(claim);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        assertEquals(100,p.inventory.ruby);
    }
    private Zone zone(Player p) {
        var map=new nro.models.map.Map(0,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,
                new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        p.zone=map.zones.get(0);p.nPoint.hp=100;return p.zone;
    }
    @Test public void staleOrUnrequestedThrowConfirmationCannotDiscardAnotherItem() throws Exception {
        Player p=player();zone(p);p.inventory.itemsBag.set(0,item(300,1));use(p,2,1,0);assertEquals(1,count(p,300));
        use(p,1,1,0);p.inventory.itemsBag.set(0,item(301,1));use(p,2,1,0);assertEquals(1,count(p,301));
        assertNull(p.iDMark.getPendingItemThrow());
    }
    @Test public void validSatelliteConfirmationConsumesOnce() throws Exception {
        Player p=player();zone(p);Manager.ITEM_TEMPLATES.get(ConstItem.VE_TINH_TRI_LUC).type=22;
        p.inventory.itemsBag.set(0,item(ConstItem.VE_TINH_TRI_LUC,2));use(p,0,1,0);use(p,3,1,0);use(p,3,1,0);
        assertEquals(1,count(p,ConstItem.VE_TINH_TRI_LUC));
    }
    @Test public void buffPointRefreshFailureCannotLeaveTheConsumedBuffInTheBag() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("synthetic point failure")) {
        Player p=player();p.inventory.itemsBag.set(0,item(381,1));
        p.nPoint=new NPoint(p) {@Override public void calPoint(){throw new IllegalStateException("synthetic point failure");}};
        use(p,0,1,0);assertTrue(p.itemTime.isUseCuongNo);assertEquals(0,count(p,381));

        }
    }
    @Test public void fourthPetSkillPotionRerollsTheFourthSkillAndKeepsTheThird() throws Exception {
        Player p=player();int[] calls=new int[2];
        p.pet=new Pet(p) {@Override public void openSkill3(){calls[0]++;} @Override public void openSkill4(){calls[1]++;}};
        for(int i=0;i<4;i++){Skill skill=new Skill();skill.skillId=1;p.pet.playerSkill.skills.add(skill);}
        p.inventory.itemsBag.set(0,item(2086,1));use(p,0,1,0);
        assertEquals(0,calls[0]);assertEquals(1,calls[1]);assertEquals(0,count(p,2086));
    }
    @Test public void claimingWoodChestFinalizesDailyFlagBeforeRefresh() {
        Player p=player();zone(p);var saved=new ArrayList<>(Manager.NPCS);
        try {
            var npc=NpcFactory.createNPC(0,15,0,0,ConstNpc.GHI_DANH,0);assertNotNull(npc);
            p.levelWoodChest=1;p.iDMark.setIndexMenu(ConstNpc.MENU_NHAN_RUONG);
            p.nPoint=new NPoint(p) {@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};
            assertThrows(IllegalStateException.class,()->npc.confirmMenu(p,0));
            npc.confirmMenu(p,0);assertTrue(p.receivedWoodChest);assertEquals(0,p.levelWoodChest);assertEquals(1,count(p,570));
        } finally {Manager.NPCS.clear();Manager.NPCS.addAll(saved);}
    }
    @Test public void invalidBellPositionDoesNotReserveTheBossOrSpendTheBell() throws Exception {
        Player p=player();Zone zone=zone(p);p.location.x=-1;
        TuanLocEvent boss=new TuanLocEvent() {@Override public void respawn(){}};
        try {
            boss.zone=zone;zone.addPlayer(boss);p.inventory.itemsBag.set(0,item(2150,1));use(p,0,1,0);
            assertFalse(boss.checkNhatChuong());assertEquals(1,count(p,2150));
        } finally {BossManager.BOSSES_IN_GAME.remove(boss);}
    }
}
