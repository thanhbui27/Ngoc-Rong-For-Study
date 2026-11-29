package nro.event;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.dialog.MenuDialog;
import nro.manager.AbsManager;
import nro.manager.NamekBallManager;
import nro.models.clan.Buff;
import nro.models.clan.Clan;
import nro.models.dragon.AbsDragon;
import nro.models.dragon.Poruga;
import nro.models.item.Item;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Map;
import nro.models.map.NamekBall;
import nro.models.map.Zone;
import nro.models.map.phoban.KhiGas;
import nro.models.map.war.BlackBallWar;
import nro.models.map.war.NamekBallWar;
import nro.models.npc.Npc;
import nro.models.npc.NpcFactory;
import nro.models.player.Player;
import nro.server.Manager;
import nro.services.ItemService;
import nro.utils.TimeUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises production handlers using in-memory maps and players, without DB or sockets. */
public class EventLogicRegressionTest extends nro.support.ItemTestCase {
    private List<Map> savedMaps;
    private List<ItemTemplate> savedTemplates;
    private List<ItemOptionTemplate> savedOptions;
    private List<Npc> savedNpcs;
    private List<NamekBall> savedBalls;
    private Player[] savedHolders;
    private Object savedDragon;
    private long savedRespawn;
    private int savedEvent;

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void field(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static List<NamekBall> balls() throws Exception {
        Field field = AbsManager.class.getDeclaredField("list");
        field.setAccessible(true);
        return (List<NamekBall>) field.get(NamekBallManager.gI());
    }

    @Before public void setUp() throws Exception {
        savedMaps = new ArrayList<>(Manager.MAPS);
        savedTemplates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        savedNpcs = new ArrayList<>(Manager.NPCS);
        savedEvent = Manager.EVENT_SEVER;
        savedBalls = new ArrayList<>(balls());
        savedHolders = NamekBallWar.gI().getHolders().clone();
        savedDragon = field(NamekBallWar.gI(), "dragon");
        savedRespawn = (long) field(NamekBallManager.gI(), "respawnAt");
        balls().clear();
        Arrays.fill(NamekBallWar.gI().getHolders(), null);
        field(NamekBallWar.gI(), "dragon", null);
        field(NamekBallManager.gI(), "respawnAt", 0L);
        Manager.MAPS.clear(); Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear();
        Manager.EVENT_SEVER = 0;
        for (int i = 0; i <= 199; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        for (int i = 353; i <= 359; i++) template(i);
        for (int i = 372; i <= 378; i++) template(i);
        for (int id : new int[]{362, 457, ConstItem.CANH_KHO, ConstItem.NUOC_SUOI_TINH_KHIET,
                ConstItem.GO_LON, ConstItem.QUE_DOT, ConstItem.BON_TAM_GO, ConstItem.BON_TAM_VANG,
                ConstItem.BANH_TET_CHIN, ConstItem.BANH_CHUNG_CHIN}) template(id);
        map(0); for (int i = 7; i <= 13; i++) map(i); map(153);
        NamekBallManager.gI().initBall();
    }

    @After public void tearDown() throws Exception {
        Object dragon = field(NamekBallWar.gI(), "dragon");
        if (dragon instanceof Poruga poruga && poruga.isAppear()) poruga.leave();
        balls().clear(); balls().addAll(savedBalls);
        System.arraycopy(savedHolders, 0, NamekBallWar.gI().getHolders(), 0, 7);
        field(NamekBallWar.gI(), "dragon", savedDragon);
        field(NamekBallManager.gI(), "respawnAt", savedRespawn);
        Manager.MAPS.clear(); Manager.MAPS.addAll(savedMaps);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(savedTemplates);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        Manager.NPCS.clear(); Manager.NPCS.addAll(savedNpcs);
        Manager.EVENT_SEVER = savedEvent;
    }

    private static void template(int id) {
        while (Manager.ITEM_TEMPLATES.size() <= id) Manager.ITEM_TEMPLATES.add(null);
        ItemTemplate template = new ItemTemplate();
        template.id = (short) id; template.name = "audit-" + id; template.description = "";
        template.type = 27;
        Manager.ITEM_TEMPLATES.set(id, template);
    }

    private static Map map(int id) {
        Map result = new Map(id, "audit", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[24][80], new int[]{0}, 1, false, 50, new ArrayList<>(), new ArrayList<>());
        result.npcs = new ArrayList<>();
        Manager.MAPS.add(result);
        return result;
    }

    private static Player player(Zone zone, Clan clan) {
        Player player = new Player(); player.name = "audit"; player.zone = zone; player.clan = clan;
        player.isBoss = true; // Keeps stat tests independent of server attributes.
        player.nPoint.hp = 1000; player.nPoint.hpg = 1000; player.nPoint.mpg = 1000; player.nPoint.dameg = 1000;
        for (int i = 0; i < 12; i++) player.inventory.itemsBody.add(new Item());
        return player;
    }

    private static Item item(int id, int quantity) {
        return ItemService.gI().createLegacyItem((short)id, quantity);
    }

    private Player[] collect(Clan clan) {
        Player[] players = new Player[7];
        for (int i = 0; i < 7; i++) {
            NamekBall ball = NamekBallManager.gI().findByIndex(i);
            players[i] = player(ball.zone, clan);
            ball.zone.pickItem(players[i], ball.itemMapId);
            assertSame(players[i], NamekBallWar.gI().getHolders()[i]);
        }
        return players;
    }

    @Test public void summonRejectsMissingClanlessAndForeignHolders() {
        Clan clan = new Clan();
        NamekBall one = NamekBallManager.gI().findByIndex(0);
        Player caller = player(one.zone, clan);
        NamekBallWar.gI().pickBall(caller, one);
        NamekBallWar.gI().summonDragon(caller, null);
        assertFalse(one.isCleaning());
        Player[] holders = collectAfterReset(clan);
        caller = holders[0]; one = NamekBallManager.gI().findByIndex(0);
        holders[1].clan = null;
        NamekBallWar.gI().summonDragon(caller, null);
        assertFalse(one.isCleaning());
        holders[1].clan = new Clan();
        NamekBallWar.gI().summonDragon(caller, null);
        assertFalse(one.isCleaning());
    }

    private Player[] collectAfterReset(Clan clan) {
        NamekBallManager.gI().initBall();
        return collect(clan);
    }

    @Test public void simultaneousPickHasOneOwnerAndReplayCannotSteal() throws Exception {
        NamekBall ball = NamekBallManager.gI().findByIndex(0);
        Player a = player(ball.zone, null), b = player(ball.zone, null);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> first = executor.submit(() -> { await(start); ball.zone.pickItem(a, ball.itemMapId); });
            Future<?> second = executor.submit(() -> { await(start); ball.zone.pickItem(b, ball.itemMapId); });
            start.countDown(); first.get(3, TimeUnit.SECONDS); second.get(3, TimeUnit.SECONDS);
            assertTrue(a.isHoldNamecBall ^ b.isHoldNamecBall);
            Player winner = NamekBallWar.gI().getHolders()[0];
            NamekBallWar.gI().pickBall(winner == a ? b : a, ball);
            assertSame(winner, NamekBallWar.gI().getHolders()[0]);
            NamekBallWar.gI().dropBall(winner);
            assertFalse(ball.isHolding()); assertFalse(ball.isPickedUp);
            assertFalse(winner.isHoldNamecBall);
            ball.zone.pickItem(winner == a ? b : a, ball.itemMapId);
            assertNotSame(winner, NamekBallWar.gI().getHolders()[0]);
        } finally { executor.shutdownNow(); }
    }

    private static void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException e) { throw new AssertionError(e); }
    }

    @Test public void concurrentRespawnAndStalePickupCannotLeavePhantomHolder() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 25; attempt++) {
                NamekBall ball = NamekBallManager.gI().findByIndex(0);
                Zone zone = ball.zone;
                Player player = player(zone, null);
                CountDownLatch start = new CountDownLatch(1);
                Future<?> reset = executor.submit(() -> { await(start); NamekBallManager.gI().initBall(); });
                Future<?> pickup = executor.submit(() -> { await(start); zone.pickItem(player, ball.itemMapId); });
                start.countDown(); reset.get(3, TimeUnit.SECONDS); pickup.get(3, TimeUnit.SECONDS);
                assertFalse(player.isHoldNamecBall);
                assertNull(NamekBallWar.gI().getHolders()[0]);
                assertEquals(7, NamekBallManager.gI().getList().size());
            }
        } finally { executor.shutdownNow(); }
    }

    @Test public void cleaningRequiresNineMinutesAndDroppingAnyBallRestartsIt() {
        Player[] players = collect(new Clan()); Player caller = players[0];
        NamekBall one = NamekBallManager.gI().findByIndex(0);
        Npc npc = NpcFactory.createNPC(caller.zone.map.mapId, 1, 0, 0, ConstNpc.DENDE, 0);
        NamekBallWar.gI().summonDragon(caller, npc);
        assertTrue(one.isCleaning()); assertEquals(540, one.getCleaningTime());
        NamekBallWar.gI().summonDragon(caller, npc);
        assertNull(caller.getConfirmDialog());
        NamekBallWar.gI().dropBall(players[6]);
        assertFalse(one.isCleaning());
        NamekBall last = NamekBallManager.gI().findByIndex(6);
        NamekBallWar.gI().pickBall(players[6], last);
        NamekBallWar.gI().summonDragon(caller, npc);
        assertEquals(540, one.getCleaningTime());
    }

    @Test public void fossilRoundTripKeepsSevenAndRespawnsExactlyAtDeadline() throws Exception {
        Player[] holders = collect(new Clan());
        List<NamekBall> old = NamekBallManager.gI().getList();
        NamekBallManager.gI().initFossil();
        long reset = (long) field(NamekBallManager.gI(), "respawnAt");
        for (int i = 0; i < 7; i++) {
            NamekBall fossil = NamekBallManager.gI().findByIndex(i);
            assertTrue(fossil.isStone()); assertEquals(i, fossil.getIndex());
            assertNull(old.get(i).zone); assertNull(NamekBallWar.gI().getHolders()[i]);
            assertFalse(holders[i].isHoldNamecBall);
        }
        NamekBall fossil = NamekBallManager.gI().findByIndex(0);
        NamekBallManager.gI().initFossil();
        assertSame(fossil, NamekBallManager.gI().findByIndex(0));
        NamekBallManager.gI().update(reset - 1);
        assertSame(fossil, NamekBallManager.gI().findByIndex(0));
        NamekBallManager.gI().update(reset);
        assertEquals(7, NamekBallManager.gI().getList().size());
        for (int i = 0; i < 7; i++) assertFalse(NamekBallManager.gI().findByIndex(i).isStone());
        assertNull(NamekBallManager.gI().findByIndex(-1));
        assertNull(NamekBallManager.gI().findByIndex(7));
        NamekBall fresh = NamekBallManager.gI().findByIndex(0);
        NamekBallWar.gI().pickBall(player(fresh.zone, null), fresh);
        assertTrue(fresh.isHolding());
    }

    @Test public void porugaCanOnlySummonAndResolveOnce() throws Exception {
        Clan clan = new Clan(); Player caller = collect(clan)[0];
        NamekBall one = NamekBallManager.gI().findByIndex(0);
        one.setCleaning(true); one.setCleaningTime(0);
        NamekBallWar.gI().summonDragon(caller, null);
        Poruga dragon = (Poruga) field(NamekBallWar.gI(), "dragon");
        MenuDialog menu = (MenuDialog) caller.getConfirmDialog();
        NamekBallWar.gI().summonDragon(caller, null);
        assertSame(menu, caller.getConfirmDialog());
        menu.getRunable().setIndexSelected(0); menu.run();
        assertEquals(Buff.BUFF_ATK, clan.getBuff()); assertFalse(dragon.isAppear());
        NamekBall fossil = NamekBallManager.gI().findByIndex(0);
        long expires = (long) field(clan, "buffExpiresAt");
        menu.getRunable().setIndexSelected(1); menu.run(); dragon.leave();
        assertEquals(Buff.BUFF_ATK, clan.getBuff());
        assertEquals(expires, field(clan, "buffExpiresAt"));
        assertSame(fossil, NamekBallManager.gI().findByIndex(0));
    }

    @Test public void porugaTimeoutAndWishRacingProduceOnlyOneFossilSet() throws Exception {
        Player caller = collect(new Clan())[0];
        NamekBall one = NamekBallManager.gI().findByIndex(0);
        one.setCleaning(true); one.setCleaningTime(0);
        NamekBallWar.gI().summonDragon(caller, null);
        Poruga dragon = (Poruga) field(NamekBallWar.gI(), "dragon");
        MenuDialog menu = (MenuDialog) caller.getConfirmDialog();
        menu.getRunable().setIndexSelected(0);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> timeout = executor.submit(() -> { await(start); dragon.leave(); });
            Future<?> wish = executor.submit(() -> { await(start); menu.run(); });
            start.countDown(); timeout.get(3, TimeUnit.SECONDS); wish.get(3, TimeUnit.SECONDS);
            assertFalse(dragon.isAppear());
            assertEquals(7, NamekBallManager.gI().getList().size());
            for (NamekBall fossil : NamekBallManager.gI().getList()) {
                assertTrue(fossil.isStone());
                assertEquals(1, fossil.zone.getItemMapsForPlayer(caller).stream()
                        .filter(i -> i instanceof NamekBall).count());
            }
        } finally { executor.shutdownNow(); }
    }

    @Test public void droppingBallBeforeWishDoesNotGrantBlessing() throws Exception {
        Clan clan = new Clan(); Player[] players = collect(clan); Player caller = players[0];
        NamekBall one = NamekBallManager.gI().findByIndex(0);
        one.setCleaning(true); one.setCleaningTime(0);
        NamekBallWar.gI().summonDragon(caller, null);
        MenuDialog menu = (MenuDialog) caller.getConfirmDialog();
        NamekBallWar.gI().dropBall(players[3]); menu.getRunable().setIndexSelected(0); menu.run();
        assertEquals(Buff.NONE, clan.getBuff());
        assertFalse(((Poruga) field(NamekBallWar.gI(), "dragon")).isAppear());
        assertTrue(NamekBallManager.gI().findByIndex(0).isStone());
    }

    @Test public void blessingExpiresAndRefreshesCachedStatsAndClanChanges() throws Exception {
        Clan clan = new Clan(); Player player = player(Manager.MAPS.get(0).zones.get(0), clan);
        clan.setBuff(Buff.BUFF_HP); player.nPoint.calPoint();
        assertEquals(1200, player.nPoint.hpMax);
        field(clan, "buffExpiresAt", System.currentTimeMillis() - 1);
        player.nPoint.refreshEquipmentBonuses();
        assertEquals(Buff.NONE, player.getBuff()); assertEquals(1000, player.nPoint.hpMax);
        clan.setBuff(Buff.BUFF_ATK); player.nPoint.calPoint();
        assertEquals(1200, player.nPoint.dame);
        player.clan = null; player.nPoint.refreshEquipmentBonuses();
        assertEquals(1000, player.nPoint.dame);
        Player login = player(player.zone, clan);
        assertEquals(Buff.BUFF_ATK, login.getBuff());
    }

    @Test public void dailyResetUsesNextSixIncludingBoundaryAndYearRollover() {
        ZoneId zone = ZoneId.systemDefault();
        ZonedDateTime six = ZonedDateTime.of(2026, 12, 31, 6, 0, 0, 0, zone);
        long reset = six.toInstant().toEpochMilli();
        assertEquals(reset, TimeUtil.nextDailyReset(reset - 1, 6));
        assertEquals(six.plusDays(1).toInstant().toEpochMilli(), TimeUtil.nextDailyReset(reset, 6));
    }

    @Test public void blackRewardPreservesFailedClaimAndGrantsOnlyOnce() {
        Player player = player(Manager.MAPS.get(0).zones.get(0), null);
        player.inventory.itemsBag.add(item(353, 1));
        player.rewardBlackBall.timeOutOfDateReward[6] = System.currentTimeMillis() + 60000;
        player.rewardBlackBall.getRewardSelect((byte)0);
        assertEquals(0, player.rewardBlackBall.lastTimeGetReward[6]);
        player.inventory.itemsBag.set(0, new Item());
        player.rewardBlackBall.getRewardSelect((byte)0);
        assertEquals(457, player.inventory.itemsBag.get(0).template.id);
        assertEquals(2, player.inventory.itemsBag.get(0).quantity);
        player.rewardBlackBall.getRewardSelect((byte)0);
        assertEquals(2, player.inventory.itemsBag.get(0).quantity);
    }

    @Test public void blackDailyResetClearsFlagsAndSpawnsExactlyOneBall() throws Exception {
        Constructor<BlackBallWar> constructor = BlackBallWar.class.getDeclaredConstructor();
        constructor.setAccessible(true); BlackBallWar war = constructor.newInstance();
        long open = BlackBallWar.TIME_OPEN, close = BlackBallWar.TIME_CLOSE;
        Field pick = BlackBallWar.class.getDeclaredField("TIME_CAN_PICK_DB"); pick.setAccessible(true);
        long pickTime = pick.getLong(null);
        try {
            Map map = map(85); war.addMap(map); Zone zone = map.zones.get(0);
            Method setTime = BlackBallWar.class.getDeclaredMethod("setTime", long.class); setTime.setAccessible(true);
            long now = ZonedDateTime.of(2026, 12, 31, 20, 0, 0, 0, ZoneId.systemDefault()).toInstant().toEpochMilli();
            setTime.invoke(war, now);
            zone.finishBlackBallWar = true; zone.lastTimeDropBlackBall = now;
            Player player = player(zone, null); zone.getPlayers().add(player);
            player.isHoldBlackBall = true; player.tempIdBlackBallHold = 372;
            setTime.invoke(war, now + TimeUnit.DAYS.toMillis(1));
            assertFalse(zone.finishBlackBallWar); assertEquals(0, zone.lastTimeDropBlackBall);
            assertFalse(player.isHoldBlackBall); assertEquals(-1, player.tempIdBlackBallHold);
            assertEquals(1, zone.getItemMapsForPlayer(player).stream().filter(i -> i.isBlackBall).count());
            Object ball = zone.getItemMapByTempId(372);
            setTime.invoke(war, now + TimeUnit.DAYS.toMillis(1));
            assertSame(ball, zone.getItemMapByTempId(372));
            zone.removeItemMap(zone.getItemMapByTempId(372));
            setTime.invoke(war, now + TimeUnit.DAYS.toMillis(2));
            assertNotNull(zone.getItemMapByTempId(372));
        } finally { BlackBallWar.TIME_OPEN = open; BlackBallWar.TIME_CLOSE = close; pick.setLong(null, pickTime); }
    }

    private static void tick(KhiGas gas, long now) throws Exception {
        Method update = KhiGas.class.getDeclaredMethod("update", long.class); update.setAccessible(true);
        update.invoke(gas, now);
    }

    @Test public void gasInstancesEndIndependentlyEvenWhenNoPlayersRemain() throws Exception {
        long now = System.currentTimeMillis();
        KhiGas a = new KhiGas(0), b = new KhiGas(1);
        a.clan = new Clan(); b.clan = new Clan(); a.isOpened = b.isOpened = true;
        a.lastTimeOpen = b.lastTimeOpen = now; a.doneKGSom = true;
        tick(a, now); tick(b, now);
        tick(a, now + 59999); assertTrue(a.isOpened);
        tick(a, now + 60000); assertFalse(a.isOpened); assertTrue(b.isOpened);
        tick(b, now + KhiGas.TIME_KHI_GAS); assertTrue(b.isOpened);
        tick(b, now + KhiGas.TIME_KHI_GAS + 60000); assertFalse(b.isOpened);
    }

    @Test public void goldTubFailureDoesNotConsumeRubyGoldOrIngredients() {
        Map map = Manager.MAPS.get(0); new SummerEvent().initNpc();
        Npc npc = map.npcs.get(0); Player player = player(map.zones.get(0), null);
        player.inventory.gold = 299999999; player.inventory.ruby = 15;
        int[] ids = {ConstItem.CANH_KHO, ConstItem.NUOC_SUOI_TINH_KHIET, ConstItem.GO_LON, ConstItem.QUE_DOT};
        int[] quantities = {51, 21, 21, 3};
        for (int i = 0; i < ids.length; i++) player.inventory.itemsBag.add(item(ids[i], quantities[i]));
        player.iDMark.setIndexMenu(ConstNpc.ORTHER_MENU1); npc.confirmMenu(player, 1);
        player.getConfirmDialog().run();
        assertEquals(15, player.inventory.ruby); assertEquals(299999999, player.inventory.gold);
        assertEquals(51, player.inventory.itemsBag.get(0).quantity);
        player.inventory.gold = 300000000; player.getConfirmDialog().run(); // Full bag.
        assertEquals(15, player.inventory.ruby); assertEquals(300000000, player.inventory.gold);
        player.inventory.itemsBag.add(new Item()); player.getConfirmDialog().run();
        assertEquals(0, player.inventory.gold); assertEquals(0, player.inventory.ruby);
        assertEquals(ConstItem.BON_TAM_VANG, player.inventory.itemsBag.get(4).template.id);
        assertEquals(1, player.inventory.itemsBag.get(0).quantity);
    }

    @Test public void staleTubDialogRechecksIngredients() {
        Map map = Manager.MAPS.get(0); new SummerEvent().initNpc();
        Player player = player(map.zones.get(0), null);
        player.inventory.gold = 300000000; player.inventory.ruby = 15;
        player.inventory.itemsBag.add(item(ConstItem.CANH_KHO, 50));
        player.inventory.itemsBag.add(item(ConstItem.NUOC_SUOI_TINH_KHIET, 20));
        player.inventory.itemsBag.add(item(ConstItem.GO_LON, 20));
        player.inventory.itemsBag.add(item(ConstItem.QUE_DOT, 2)); player.inventory.itemsBag.add(new Item());
        player.iDMark.setIndexMenu(ConstNpc.ORTHER_MENU1); map.npcs.get(0).confirmMenu(player, 1);
        player.inventory.itemsBag.set(0, new Item()); player.getConfirmDialog().run();
        assertEquals(300000000, player.inventory.gold); assertEquals(15, player.inventory.ruby);
        assertFalse(player.inventory.itemsBag.get(4).isNotNullItem());
    }

    @Test public void bothCookedCakesRemainClaimableAfterFullBagFailure() {
        Map map = Manager.MAPS.get(0);
        Npc npc = NpcFactory.createNPC(0, 1, 0, 0, ConstNpc.NOI_BANH, 0);
        for (boolean tet : new boolean[]{true, false}) {
            Player player = player(map.zones.get(0), null);
            player.event.setCookingTetCake(tet); player.event.setCookingChungCake(!tet);
            player.inventory.itemsBag.add(item(353, 1));
            player.iDMark.setIndexMenu(ConstNpc.BASE_MENU); npc.confirmMenu(player, tet ? 2 : 3);
            assertTrue(tet ? player.event.isCookingTetCake() : player.event.isCookingChungCake());
            assertEquals(0, player.event.getEventPoint());
            player.inventory.itemsBag.set(0, new Item()); npc.confirmMenu(player, tet ? 2 : 3);
            assertFalse(tet ? player.event.isCookingTetCake() : player.event.isCookingChungCake());
            assertEquals(1, player.event.getEventPoint());
            assertEquals(tet ? ConstItem.BANH_TET_CHIN : ConstItem.BANH_CHUNG_CHIN,
                    player.inventory.itemsBag.get(0).template.id);
        }
    }

    @Test public void dragonWaitSleepsAndInterruptStopsIt() throws Exception {
        AbsDragon dragon = new AbsDragon(player(Manager.MAPS.get(0).zones.get(0), null)) {
            public void openMenu() { } public void summon() { } public void reSummon() { }
            public void showWishes() { } public void callDragon() { }
            public void leave() { setAppear(false); }
        };
        dragon.setAppear(true); dragon.setLastTimeAppear(System.currentTimeMillis());
        Thread thread = new Thread(dragon, "test dragon"); thread.setDaemon(true); thread.start();
        try {
            long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while (thread.getState() != Thread.State.TIMED_WAITING && System.nanoTime() < limit) Thread.yield();
            assertEquals(Thread.State.TIMED_WAITING, thread.getState());
            if (ManagementFactory.getThreadMXBean().isThreadCpuTimeSupported()) {
                assertTrue(ManagementFactory.getThreadMXBean().getThreadCpuTime(thread.getId())
                        < TimeUnit.MILLISECONDS.toNanos(100));
            }
        } finally { thread.interrupt(); thread.join(2000); }
        assertFalse(thread.isAlive()); assertFalse(dragon.isAppear());
    }
    @Test public void blackRewardRefreshFailureCannotGrantTheGoldBarsAgain() {
        Player player=player(Manager.MAPS.get(0).zones.get(0),null);
        player.inventory.itemsBag.add(new Item());
        player.nPoint=new nro.models.player.NPoint(player) {
            @Override public void refreshEquipmentBonuses() {throw new IllegalStateException("Synthetic black reward refresh failure");}
        };
        player.rewardBlackBall.timeOutOfDateReward[6]=System.currentTimeMillis()+60000;
        assertThrows(IllegalStateException.class,()->player.rewardBlackBall.getRewardSelect((byte)0));
        assertTrue(player.rewardBlackBall.lastTimeGetReward[6]>0);
        player.rewardBlackBall.getRewardSelect((byte)0);
        assertEquals(2,player.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.template.behaviorId()==457).mapToInt(i->i.quantity).sum());
    }

}
