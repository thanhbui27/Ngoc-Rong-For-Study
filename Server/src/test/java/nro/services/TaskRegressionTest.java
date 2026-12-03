package nro.services;

import java.util.*;
import java.util.concurrent.*;
import nro.consts.*;
import nro.models.clan.Clan;
import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.BossFactory;
import nro.models.boss.BossManager;
import nro.models.item.*;
import nro.models.map.ItemMap;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.mob.MobTemplate;
import nro.models.npc.Npc;
import nro.models.player.*;
import nro.models.task.*;
import nro.server.Manager;
import nro.server.io.Message;
import org.junit.*;
import static org.junit.Assert.*;

public class TaskRegressionTest extends nro.support.ItemTestCase {
    private List<TaskMain> tasks;
    private List<SideTaskTemplate> sides;
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private List<Npc> npcs;
    private List<MobTemplate> mobs;
    private List<nro.models.map.Map> maps;
    private List<Boss> bosses;
    private List<nro.models.skill.NClass> classes;
    private long nextId;
    private final TaskService service=TaskService.gI();
    private static class TestPlayer extends Player {
        final List<String> notices=new ArrayList<>();
        @Override public int version(){return 238;}
        @Override public boolean isAdmin(){return false;}
        @Override public void sendMessage(Message message) {
            if(message.command==-25)notices.add(Arrays.toString(message.getData()));
        }
    }
    @Before public void setup() {
        tasks=new ArrayList<>(Manager.TASKS);sides=new ArrayList<>(Manager.SIDE_TASKS_TEMPLATE);
        templates=new ArrayList<>(Manager.ITEM_TEMPLATES);options=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);npcs=new ArrayList<>(Manager.NPCS);
        maps=new ArrayList<>(Manager.MAPS);
        bosses=new ArrayList<>(BossManager.BOSSES_IN_GAME);
        classes=new ArrayList<>(Manager.NCLASS);
        while(Manager.NCLASS.size()<3)Manager.NCLASS.add(new nro.models.skill.NClass());
        mobs=new ArrayList<>(Manager.MOB_TEMPLATES);
        Manager.TASKS.clear();Manager.SIDE_TASKS_TEMPLATE.clear();Manager.ITEM_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.clear();
        for(int id=0;id<3200;id++){ItemTemplate t=new ItemTemplate();t.id=(short)id;t.type=27;t.name="fixture"+id;t.description="";Manager.ITEM_TEMPLATES.add(t);}
        for(int id=0;id<300;id++)Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id,"#",0));
        sideTemplate(0,1,2);
        Manager.MAPS.add(new nro.models.map.Map(153,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>()));
    }
    @After public void cleanup() {
        Manager.TASKS.clear();Manager.TASKS.addAll(tasks);Manager.SIDE_TASKS_TEMPLATE.clear();Manager.SIDE_TASKS_TEMPLATE.addAll(sides);
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_TEMPLATES.addAll(templates);Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(options);
        Manager.NPCS.clear();Manager.NPCS.addAll(npcs);
        Manager.MAPS.clear();Manager.MAPS.addAll(maps);
        Manager.MOB_TEMPLATES.clear();Manager.MOB_TEMPLATES.addAll(mobs);
        BossManager.BOSSES_IN_GAME.clear();BossManager.BOSSES_IN_GAME.addAll(bosses);
        Manager.NCLASS.clear();Manager.NCLASS.addAll(classes);
    }
    private TestPlayer player() {
        TestPlayer p=new TestPlayer();p.id=++nextId;p.loaded=true;p.name="fixture";
        p.setRewardLimit(new byte[1]);
        p.nPoint=new NPoint(p) {
            @Override public void calPoint(){}
            @Override public void refreshEquipmentBonuses(){}
            @Override public void powerUp(long amount){power+=amount;}
            @Override public void tiemNangUp(long amount){tiemNang+=amount;}
        };
        p.nPoint.hp=100;p.nPoint.hpMax=100;p.nPoint.power=1000;
        var map=new nro.models.map.Map(0,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        p.zone=map.zones.get(0);
        for(int i=0;i<20;i++)p.inventory.itemsBag.add(new Item());
        for(int i=0;i<13;i++)p.inventory.itemsBody.add(new Item());
        return p;
    }
    private TaskMain task(int id,int count,int goal) {
        TaskMain t=new TaskMain();t.id=id;t.name="fixture";t.detail="fixture";
        for(int i=0;i<count;i++){SubTaskMain s=new SubTaskMain();s.maxCount=(short)goal;s.name="fixture";s.notify="";s.mapId=-1;s.npcId=-1;t.subTasks.add(s);}
        Manager.TASKS.add(t);return t;
    }
    private void assign(Player p,int id,int steps,int goal,int index){task(id,steps,goal);p.playerTask.taskMain=service.getTaskMainById(p,id);p.playerTask.taskMain.index=index;}
    private SideTaskTemplate sideTemplate(int id,int low,int high) {
        SideTaskTemplate t=new SideTaskTemplate();t.id=id;t.name="Kill %1";
        for(int i=0;i<5;i++){t.count[i][0]=low;t.count[i][1]=high;}Manager.SIDE_TASKS_TEMPLATE.add(t);return t;
    }
    private void side(Player p,int id,int count,int goal) {
        p.playerTask.sideTask.template=service.getSideTaskTemplateById(id);p.playerTask.sideTask.count=count;
        p.playerTask.sideTask.maxCount=goal;p.playerTask.sideTask.receivedTime=System.currentTimeMillis();
    }
    private Item item(int id,int qty){return ItemService.gI().createLegacyItem((short)id,qty);}
    private Boss questBoss(Player p) {
        BossData data=new BossData("fixture",(byte)0,(byte)0,(byte)0,1,new int[][]{{1000}},
                new short[]{0,0,0},new short[]{0},new int[0][],1);
        Boss boss=new Boss(-99999,data) {
            @Override public void initTalk() {}
            @Override public void idle() {}
            @Override public void checkPlayerDie(Player player) {}
            @Override protected boolean useSpecialSkill() {return false;}
            @Override protected void notifyPlayeKill(Player player) {}
            @Override public void rewards(Player player) {service.checkDoneTaskKillBoss(player,this);}
        };
        boss.bossType=BossFactory.KUKU;boss.zone=p.zone;boss.nPoint.hp=1000;
        return boss;
    }

    @Test public void bossDeathCreditsDynamicTypeOnceEvenWhenRewardCallbackAlsoCredits() {
        Player p=player();assign(p,21,5,3,0);Boss boss=questBoss(p);
        boss.injured(p,1000000,true,false);
        assertEquals(1,p.playerTask.taskMain.subTasks.get(0).count);
        service.checkDoneTaskKillBoss(p,boss);
        assertEquals(1,p.playerTask.taskMain.subTasks.get(0).count);
        boss.init();boss.nPoint.hp=1000;boss.injured(p,1000000,true,false);
        assertEquals(2,p.playerTask.taskMain.subTasks.get(0).count);
    }

    @Test public void bossKillClaimIsAtomicUnderDuplicateCallbacks() throws Exception {
        Boss boss=questBoss(player());var workers=Executors.newFixedThreadPool(4);
        try {
            List<Future<Boolean>> claims=new ArrayList<>();
            for(int i=0;i<20;i++)claims.add(workers.submit(boss::claimTaskKill));
            int accepted=0;for(var claim:claims)if(claim.get(2,TimeUnit.SECONDS))accepted++;
            assertEquals(1,accepted);
        } finally {workers.shutdownNow();}
    }

    @Test public void barracksVictoryCreditsLivingClanTeammatesInTheSameZoneOnlyOnce() {
        Player killer=player(),ally=player(),outsider=player(),far=player(),dead=player();
        assign(killer,19,3,2,1);
        Clan clan=new Clan();killer.clan=ally.clan=far.clan=dead.clan=clan;outsider.clan=new Clan();
        for(Player p:List.of(ally,outsider,far,dead))p.playerTask.taskMain=new TaskMain(killer.playerTask.taskMain);
        for(Player p:List.of(killer,ally,outsider,dead)) {p.zone=killer.zone;killer.zone.addPlayer(p);}
        dead.nPoint.hp=0;
        Boss boss=questBoss(killer);boss.bossType=BossFactory.TRUNG_UY_TRANG;
        boss.injured(killer,1000000,true,false);
        service.checkDoneTaskKillBoss(killer,boss);
        assertEquals(1,killer.playerTask.taskMain.subTasks.get(1).count);
        assertEquals(1,ally.playerTask.taskMain.subTasks.get(1).count);
        for(Player p:List.of(outsider,far,dead))assertEquals(0,p.playerTask.taskMain.subTasks.get(1).count);
    }

    @Test public void plantPlanetArrivalRequiresActualTimeRingTravel() {
        Player p=player();assign(p,31,10,1,1);p.zone.map.mapId=161;
        service.checkDoneTaskGoToMap(p,p.zone);assertEquals(1,p.playerTask.taskMain.index);
        p.isgotoPrimaryForest=true;service.checkDoneTaskGoToMap(p,p.zone);
        assertEquals(2,p.playerTask.taskMain.index);
    }

    @Test public void rejoiningOpenBarracksKeepsClanSizeAndMembershipAgeRequirements() {
        Player p=player();assign(p,19,3,1,1);p.zone.map.mapId=27;
        p.clan=new Clan();p.clan.addClanMember(p,(byte)0);
        for(int i=0;i<4;i++)p.clan.addClanMember(player(),(byte)2);
        var instance=new nro.models.map.phoban.DoanhTrai(99);instance.isOpened=true;
        var map=new nro.models.map.Map(53,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,
                new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        map.npcs=new ArrayList<>();Manager.MAPS.add(map);instance.zones.add(map.zones.get(0));p.clan.doanhTrai=instance;
        var outside=p.zone;
        p.clanMember.joinTime=(int)(System.currentTimeMillis()/1000);
        DoanhTraiService.gI().joinDoanhTrai(p);assertSame(outside,p.zone);
        p.clanMember.joinTime-=3*86400;
        DoanhTraiService.gI().joinDoanhTrai(p);assertSame(map.zones.get(0),p.zone);
    }

    @Test public void plantPlanetKillsOnlyCountAtTheTwoCombatSteps() {
        Player p=player();assign(p,31,10,3,3);
        service.checkDoneTaskKillMob(p,mob(ConstMob.MOC_NHAN,p.zone));
        assertEquals(0,p.playerTask.taskMain.subTasks.get(3).count);
        service.checkDoneTaskKillMob(p,mob(ConstMob.CABIRA,p.zone));
        service.checkDoneTaskKillMob(p,mob(ConstMob.TOBI,p.zone));
        assertEquals(2,p.playerTask.taskMain.subTasks.get(3).count);
        p.playerTask.taskMain.index=8;
        service.checkDoneTaskKillMob(p,mob(ConstMob.CABIRA,p.zone));
        assertEquals(1,p.playerTask.taskMain.subTasks.get(8).count);
        assertEquals(ConstTask.TASK_31_8,service.getIdTask(p));
    }

    @Test public void finalPlantPlanetReportRequiresAndConsumesNinetyNineFood() {
        Player p=player();assign(p,31,10,1,9);task(32,1,1);
        p.inventory.itemsBag.set(0,item(993,98));
        assertFalse(service.doneTask(p,ConstTask.TASK_31_9));
        assertEquals(98,p.inventory.itemsBag.get(0).quantity);
        p.inventory.itemsBag.set(1,item(993,3));
        assertTrue(service.doneTask(p,ConstTask.TASK_31_9));
        assertEquals(32,p.playerTask.taskMain.id);
        assertEquals(2,p.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.template.behaviorId()==993).mapToInt(i->i.quantity).sum());
    }
    private Mob mob(int id,Zone zone){Mob m=new Mob();m.tempId=id;m.zone=zone;return m;}

    @Test public void legacyNpcTaskMapsResolveForEveryRaceWithoutChangingTheSharedSeed() {
        for (int gender=0;gender<3;gender++) {
            Player p=player();p.gender=(byte)gender;
            for(int id:new int[]{9,10,18,19}) {
                TaskMain raw=task(id,id<18?4:3,1);
                for(SubTaskMain s:raw.subTasks)s.mapId=0;
                TaskMain resolved=service.getTaskMainById(p,id);
                int[] expected=id==9?new int[]{47,47,46,46}:id==10?new int[]{46,47,47,21+gender}:new int[]{0,0,new int[]{5,13,20}[gender]};
                for(int i=0;i<expected.length;i++) {
                    assertEquals(expected[i],resolved.subTasks.get(i).mapId);
                    assertEquals(0,raw.subTasks.get(i).mapId);
                }
                Manager.TASKS.remove(raw);
            }
        }
    }

    @Test public void boMongAndHomeAcceptRealTurnInsWithLegacyMapZeroTemplates() {
        for(int gender=0;gender<3;gender++) {
            Manager.TASKS.clear();Player p=player();p.gender=(byte)gender;
            TaskMain raw=task(10,4,1);for(SubTaskMain s:raw.subTasks)s.mapId=0;
            task(11,2,1);p.playerTask.taskMain=service.getTaskMainById(p,10);p.playerTask.taskMain.index=2;
            p.zone.map.mapId=47;
            Npc bo=new Npc(47,15,0,0,ConstNpc.BO_MONG,0){@Override public void openBaseMenu(Player p){} @Override public void confirmMenu(Player p,int s){}};
            assertTrue(service.checkDoneTaskTalkNpc(p,bo));assertEquals(3,p.playerTask.taskMain.index);
            p.zone.map.mapId=21+gender;
            int npcId=new int[]{ConstNpc.ONG_GOHAN,ConstNpc.ONG_MOORI,ConstNpc.ONG_PARAGUS}[gender];
            Npc home=new Npc(21+gender,15,0,0,npcId,0){@Override public void openBaseMenu(Player p){} @Override public void confirmMenu(Player p,int s){}};
            assertTrue(service.checkDoneTaskTalkNpc(p,home));assertEquals(11,p.playerTask.taskMain.id);
        }
    }

    @Test public void normalChatCannotSkipAQuest(){Player p=player();assign(p,0,1,1,0);task(1,2,5);Service.gI().chat(p,"nnvquanct");assertEquals(0,p.playerTask.taskMain.id);assertEquals(1000,p.nPoint.power);}
    @Test public void reportAfterThreeMothersDoesNotSkipTwoWoodenDummyQuests(){Player p=player();assign(p,4,4,1,3);task(5,1,50);task(6,1,100);task(7,4,1);service.doneTask(p,ConstTask.TASK_4_3);assertEquals(5,p.playerTask.taskMain.id);assertEquals(0,p.playerTask.taskMain.subTasks.get(0).count);}
    @Test public void talkingToTeacherDoesNotSkipTheReportHome(){Player p=player();assign(p,11,2,1,0);task(12,2,1);service.doneTask(p,ConstTask.TASK_11_0);assertEquals(11,p.playerTask.taskMain.id);assertEquals(1,p.playerTask.taskMain.index);}
    @Test public void missingNextQuestDoesNotCrashOrRepeatedlyGrantPower(){Player p=player();assign(p,1,1,1,0);service.doneTask(p,ConstTask.TASK_1_0);service.doneTask(p,ConstTask.TASK_1_0);assertEquals(0,p.playerTask.taskMain.index);assertEquals(1000,p.nPoint.power);}
    @Test public void backtrackingCannotGrantTheCurrentQuestReward(){Player p=player();assign(p,2,2,1,0);task(1,2,1);service.sendBackTaskMain(p);assertEquals(2,p.playerTask.taskMain.id);assertEquals(1000,p.nPoint.power);}
    @Test public void turningInFoodRequiresTheTenOwnedItems(){Player p=player();assign(p,2,2,1,1);task(3,3,1);assertFalse(service.doneTask(p,ConstTask.TASK_2_1));assertEquals(2,p.playerTask.taskMain.id);}
    @Test public void turningInFoodConsumesExactlyTenAcrossStacks(){Player p=player();assign(p,2,2,1,1);task(3,3,1);new ItemMap(p.zone,74,1,100,100,p.id);p.inventory.itemsBag.set(0,item(73,6));p.inventory.itemsBag.set(1,item(73,7));service.doneTask(p,ConstTask.TASK_2_1);assertEquals(3,p.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.template.behaviorId()==73).mapToInt(i->i.quantity).sum());}
    @Test public void mapPlaceholderForFiveHundredHpMobsIsResolvedForEveryRace(){for(int gender=0;gender<3;gender++){Player p=player();p.gender=(byte)gender;TaskMain t=task(4,1,1);t.subTasks.get(0).mapId=ConstTask.MAP_500;assertEquals(new int[]{2,9,16}[gender],service.getTaskMainById(p,4).subTasks.get(0).mapId);Manager.TASKS.clear();}}
    @Test public void clanKillCreditsEachTeammateOnceInsteadOfMultiplyingTheKillersCount(){Player killer=player(),ally=player();assign(killer,24,6,100,4);ally.playerTask.taskMain=new TaskMain(killer.playerTask.taskMain);killer.clan=ally.clan=new Clan();ally.zone=killer.zone;killer.zone.addPlayer(killer);killer.zone.addPlayer(ally);service.checkDoneTaskKillMob(killer,mob(ConstMob.XEN_CON_CAP_1,killer.zone));assertEquals(1,killer.playerTask.taskMain.subTasks.get(4).count);assertEquals(1,ally.playerTask.taskMain.subTasks.get(4).count);}
    @Test public void dailyQuotaResetsWhileOnlineAtMidnight(){Player p=player();p.firstTimeLogin=new Date(System.currentTimeMillis()-86400000L);side(p,0,1,2);p.playerTask.sideTask.receivedTime-=86400000L;p.playerTask.sideTask.leftTask=0;PlayerService.gI().dailyLogin(p);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);assertNull(p.playerTask.sideTask.template);}
    @Test public void sideTaskLookupUsesItsIdRatherThanListPosition(){Manager.SIDE_TASKS_TEMPLATE.clear();SideTaskTemplate wanted=sideTemplate(58,1,2);sideTemplate(0,1,2);assertSame(wanted,service.getSideTaskTemplateById(58));}
    @Test public void invalidDailyDifficultyDoesNotEraseTheCurrentTaskOrSpendQuota(){Player p=player();side(p,0,2,10);SideTaskTemplate before=p.playerTask.sideTask.template;try{service.changeSideTask(p,(byte)-1);}catch(RuntimeException expected){}assertSame(before,p.playerTask.sideTask.template);assertEquals(2,p.playerTask.sideTask.count);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);}
    @Test public void acceptingAnotherDailyTaskCannotOverwriteAnActiveOne(){Player p=player();side(p,0,2,10);service.changeSideTask(p,(byte)0);assertEquals(2,p.playerTask.sideTask.count);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);}
    @Test public void zeroGoalDailyTaskCannotBePaid(){Player p=player();side(p,0,0,0);service.paySideTask(p);assertNotNull(p.playerTask.sideTask.template);assertEquals(0,p.inventory.gold);}
    @Test public void dailyProgressStopsAtTheGoal(){Player p=player();side(p,0,1,2);Mob m=mob(ConstMob.KHUNG_LONG,p.zone);service.checkDoneSideTaskKillMob(p,m);service.checkDoneSideTaskKillMob(p,m);assertEquals(2,p.playerTask.sideTask.count);}
    @Test public void dailyGoldPickupCannotOverflowOrUseANegativeQuantity(){Player p=player();Manager.SIDE_TASKS_TEMPLATE.clear();sideTemplate(58,1,2);side(p,58,Integer.MAX_VALUE-2,Integer.MAX_VALUE);Manager.ITEM_TEMPLATES.get(190).type=9;service.checkDoneSideTaskPickItem(p,new ItemMap(p.zone,190,100,0,0,p.id));assertEquals(Integer.MAX_VALUE,p.playerTask.sideTask.count);p.playerTask.sideTask.count=1;service.checkDoneSideTaskPickItem(p,new ItemMap(p.zone,190,-10,0,0,p.id));assertEquals(1,p.playerTask.sideTask.count);}
    @Test public void emptySideTaskIsNotComplete(){assertFalse(new SideTask().isDone());assertEquals(0,new SideTask().getPercentProcess());}
    @Test public void highPowerAchievementsDoNotWrapNegative(){Player p=player();p.nPoint.power=3000000000L;for(int id:new int[]{ConstAchive.GIA_NHAP_THAN_CAP,ConstAchive.SUC_MANH_GIOI_VUONG_THAN}){Achivement a=new Achivement();a.setId(id);a.setMaxCount(1500000);assertTrue(a.isDone(p));assertTrue(a.getCount()>=0);}}
    @Test public void achievementThresholdIsNotRoundedDownByDivisor(){Achivement a=new Achivement();a.setMaxCount(1501);a.setCount(1500);assertFalse(a.isDone(1000));assertFalse(a.isDone(0));}

    private Achivement achievement(Player p,int id,int goal) {
        Achivement a=new Achivement();a.setId(id);a.setMaxCount(goal);a.setName("fixture");a.setDetail("%s/%s");a.setMoney(10);p.playerTask.achivements.add(a);return a;
    }
    @Test public void noNextQuestDoesNotConsumeTurnInItems(){Player p=player();assign(p,2,2,1,1);p.inventory.itemsBag.set(0,item(73,10));assertFalse(service.doneTask(p,ConstTask.TASK_2_1));assertEquals(10,p.inventory.itemsBag.get(0).quantity);}
    @Test public void sameDummyKillCannotAlsoCountTowardTheNextQuest(){Player p=player();assign(p,5,1,1,0);task(6,1,100);service.checkDoneTaskKillMob(p,mob(ConstMob.MOC_NHAN,p.zone));assertEquals(6,p.playerTask.taskMain.id);assertEquals(0,p.playerTask.taskMain.subTasks.get(0).count);}
    @Test public void onlyTheRightHomeNpcCanCompleteATalkStep(){Player p=player();assign(p,0,6,1,2);SubTaskMain step=p.playerTask.taskMain.subTasks.get(2);step.npcId=ConstNpc.ONG_GOHAN;Npc wrong=new Npc(0,15,0,0,ConstNpc.ONG_MOORI,0){@Override public void openBaseMenu(Player player){} @Override public void confirmMenu(Player player,int select){}};assertFalse(service.checkDoneTaskTalkNpc(p,wrong));assertEquals(2,p.playerTask.taskMain.index);}
    @Test public void joiningAClanCannotBeClaimedByTalkingWithoutAClan(){Player p=player();assign(p,12,2,1,0);assertFalse(service.doneTask(p,ConstTask.TASK_12_0));assertEquals(0,p.playerTask.taskMain.index);}
    @Test public void openingBoxAdvancesTheTutorialWithoutTakingOrLosingAnItem(){Player p=player();assign(p,0,6,1,3);InventoryService.gI().openBox(p);assertEquals(4,p.playerTask.taskMain.index);}
    @Test public void failedBoxWithdrawalCannotAdvanceTheOpenBoxObjective(){Player p=player();assign(p,0,6,1,3);InventoryService.gI().itemBoxToBodyOrBag(p,-1);assertEquals(3,p.playerTask.taskMain.index);}
    @Test public void harvestingNoPeasCannotAdvanceTheTutorial(){Player p=player();assign(p,0,6,1,4);p.magicTree=new nro.models.npc.specialnpc.MagicTree(p,(byte)1,(byte)0,0,false,0);p.magicTree.harvestPea();assertEquals(4,p.playerTask.taskMain.index);}
    @Test public void successfullyHarvestedPeasAdvanceBeforeARefreshFailure(){Player p=player();assign(p,0,6,1,4);Manager.ITEM_TEMPLATES.get(13).type=6;p.magicTree=new nro.models.npc.specialnpc.MagicTree(p,(byte)1,(byte)1,0,false,0);p.nPoint=new NPoint(p){@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("synthetic refresh failure");}};assertThrows(IllegalStateException.class,()->p.magicTree.harvestPea());assertEquals(5,p.playerTask.taskMain.index);assertEquals(0,p.magicTree.currPeas);}
    @Test public void dailyResetKeepsTodaysProgressAndQuota(){Player p=player();side(p,0,3,10);p.playerTask.sideTask.leftTask=12;p.playerTask.sideTask.refreshDay(System.currentTimeMillis());assertEquals(3,p.playerTask.sideTask.count);assertEquals(12,p.playerTask.sideTask.leftTask);}
    @Test public void onlineTaskTickerResetsYesterdayEvenWithoutAnActiveTask(){Player p=player();p.playerTask.sideTask.leftTask=0;p.playerTask.sideTask.receivedTime=System.currentTimeMillis()-86400000L;p.lastimelogin3=0;p.send_text_time_nhiem_vu();assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);}
    @Test public void exhaustedYesterdayTaskCannotBePaidToday(){Player p=player();side(p,0,2,2);p.playerTask.sideTask.receivedTime-=86400000L;service.paySideTask(p);assertEquals(0,p.inventory.gold);assertNull(p.playerTask.sideTask.template);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);}
    @Test public void dailyAcceptWithEmptyOrInvalidConfigDoesNotSpendQuota(){Player p=player();Manager.SIDE_TASKS_TEMPLATE.clear();service.changeSideTask(p,(byte)3);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);sideTemplate(0,0,-1);service.changeSideTask(p,(byte)3);assertEquals(ConstTask.MAX_SIDE_TASK,p.playerTask.sideTask.leftTask);assertNull(p.playerTask.sideTask.template);}
    @Test public void dailyDifficultyNamesMatchAllFiveConfiguredLevels(){String[] expected={"Dễ","Bình thường","Khó","Siêu khó","Địa ngục"};SideTask s=new SideTask();for(int i=0;i<5;i++){s.level=i;assertEquals(expected[i],s.getLevel());}}
    @Test public void achievementEventsUseIdsEvenWhenTheListOrderChanges(){Player p=player();Achivement flying=achievement(p,ConstAchive.THO_SAN_THIEN_XA,1000),dummy=achievement(p,ConstAchive.TAP_LUYEN_BAI_BAN,1000);assign(p,31,1,100,0);service.checkDoneTaskKillMob(p,mob(ConstMob.MOC_NHAN,p.zone));assertEquals(1,dummy.count);assertEquals(0,flying.count);}
    @Test public void flyingAndSuperMobKillsUpdateBothAchievements(){Player p=player();assign(p,31,1,100,0);Achivement flying=achievement(p,ConstAchive.THO_SAN_THIEN_XA,1000),superMob=achievement(p,ConstAchive.DANH_BAI_BOSS,100);MobTemplate t=new MobTemplate();t.id=ConstMob.THAN_LAN_BAY;t.type=4;Manager.MOB_TEMPLATES.clear();Manager.MOB_TEMPLATES.add(t);Mob m=mob(t.id,p.zone);m.sieuquai=1;service.checkDoneTaskKillMob(p,m);assertEquals(1,flying.count);assertEquals(1,superMob.count);}
    @Test public void gemPickupAddsItsQuantityToTheAchievement(){Player p=player();assign(p,31,1,100,0);Achivement gems=achievement(p,ConstAchive.TRUM_NHAT_NGOC,1000);Manager.ITEM_TEMPLATES.get(200).type=10;service.checkDoneTaskPickItem(p,new ItemMap(p.zone,200,3,0,0,p.id));assertEquals(3,gems.count);}
    @Test public void achievementProgressSaturatesAndFinishesWithoutReopeningTheNpc(){Player p=player();Achivement a=achievement(p,ConstAchive.TAP_LUYEN_BAI_BAN,1000);a.count=Integer.MAX_VALUE-1;p.playerTask.addAchievementProgress(a.getId(),100);assertEquals(Integer.MAX_VALUE,a.count);assertTrue(a.isFinish());}
    @Test public void incompleteAchievementIsNotFinishedByAnUnrelatedProgressEvent(){Player p=player();Achivement a=achievement(p,ConstAchive.TAP_LUYEN_BAI_BAN,1000);p.playerTask.addAchievementProgress(a.getId(),5);assertEquals(5,a.count);assertFalse(a.isFinish());}
    @Test public void petsCannotMakeProgressOnAPlayerAchievement(){Player p=player();Achivement a=achievement(p,ConstAchive.TAP_LUYEN_BAI_BAN,1000);p.isPet=true;p.playerTask.addAchievementProgress(a.getId(),10);assertEquals(0,a.count);}
    @Test public void repeatedStationaryMovementCannotFarmFlightAchievement(){Player p=player();assign(p,31,1,100,0);Achivement flight=achievement(p,ConstAchive.KHINH_CONG_THANH_THAO,20000);p.location.x=p.location.y=100;for(int i=0;i<10;i++)p.zone.playerMove(p,100,100);assertEquals(0,flight.count);}
    @Test public void concurrentDailyAcceptsSpendOnlyOneQuota() throws Exception {
        Player p=player();var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{Callable<Void> accept=()->{start.await();service.changeSideTask(p,(byte)3);return null;};var a=pool.submit(accept);var b=pool.submit(accept);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);}finally{pool.shutdownNow();}
        assertNotNull(p.playerTask.sideTask.template);assertEquals(ConstTask.MAX_SIDE_TASK-1,p.playerTask.sideTask.leftTask);
    }
    @Test public void mabuReportStepIsRecognizedAndOsinCompletesIt(){Player p=player();assign(p,30,8,1,7);task(31,10,1);Npc osin=new Npc(0,15,0,0,ConstNpc.OSIN,0){@Override public void openBaseMenu(Player player){} @Override public void confirmMenu(Player player,int select){}};assertEquals(ConstTask.TASK_30_7,service.getIdTask(p));assertTrue(service.checkDoneTaskTalkNpc(p,osin));assertEquals(31,p.playerTask.taskMain.id);}
    @Test public void actualFlightCountsDistanceButWalkingAndLargeJumpsDoNot(){Player p=player();assign(p,31,1,100,0);Achivement flight=achievement(p,ConstAchive.KHINH_CONG_THANH_THAO,20000);int[][] tiles=new int[60][80];for(int x=0;x<80;x++)tiles[20][x]=1;var map=new nro.models.map.Map(0,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,tiles,new int[]{1},1,false,256,new ArrayList<>(),new ArrayList<>());p.zone=map.zones.get(0);p.location.x=100;p.location.y=100;p.zone.playerMove(p,130,100);assertEquals(30,flight.count);p.location.y=480;p.zone.playerMove(p,160,480);assertEquals(30,flight.count);p.zone.playerMove(p,1000,100);assertEquals(30,flight.count);}
    @Test public void concurrentMainProgressDoesNotLoseIncrementsOrCrossACompletedStep() throws Exception {
        Player p=player();assign(p,13,4,100,0);var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{Callable<Void> progress=()->{start.await();for(int i=0;i<50;i++)service.doneTask(p,ConstTask.TASK_13_0);return null;};var a=pool.submit(progress);var b=pool.submit(progress);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);}finally{pool.shutdownNow();}
        assertEquals(1,p.playerTask.taskMain.index);assertEquals(100,p.playerTask.taskMain.subTasks.get(0).count);assertEquals(0,p.playerTask.taskMain.subTasks.get(1).count);
    }
    @Test public void shortMainCounterDoesNotOverflowAtItsMaximum(){Player p=player();assign(p,13,4,Short.MAX_VALUE,0);p.playerTask.taskMain.subTasks.get(0).count=Short.MAX_VALUE-1;service.doneTask(p,ConstTask.TASK_13_0);assertEquals(1,p.playerTask.taskMain.index);assertEquals(Short.MAX_VALUE,p.playerTask.taskMain.subTasks.get(0).count);}
    @Test public void removingDailyTaskKeepsItsSpentQuotaAndCannotCancelTheReplacementLater(){Player p=player();side(p,0,1,2);p.playerTask.sideTask.leftTask=29;service.removeSideTask(p);assertNull(p.playerTask.sideTask.template);assertEquals(29,p.playerTask.sideTask.leftTask);service.changeSideTask(p,(byte)3);assertEquals(28,p.playerTask.sideTask.leftTask);}
    @Test public void winningAgainstTheSamePlayerOnlyCountsOnce(){Player p=player(),a=player(),b=player();Achivement wins=achievement(p,ConstAchive.TRAM_TRAN_TRAM_THANG,100);p.playerTask.recordPlayerVictory(a);p.playerTask.recordPlayerVictory(a);p.playerTask.recordPlayerVictory(b);p.playerTask.recordPlayerVictory(p);b.isPet=true;p.playerTask.recordPlayerVictory(b);assertEquals(2,wins.count);assertEquals(Set.of(a.id,b.id),wins.getDefeatedPlayers());}
    @Test public void restoredVictimIdsCannotBeFarmedAgainAfterRelog(){Player p=player(),opponent=player();Achivement wins=achievement(p,ConstAchive.TRAM_TRAN_TRAM_THANG,100);wins.count=1;wins.getDefeatedPlayers().add(opponent.id);p.playerTask.recordPlayerVictory(opponent);assertEquals(1,wins.count);}
}
