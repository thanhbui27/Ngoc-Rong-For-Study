package nro.services.func;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import nro.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Map;
import nro.models.map.MapTemplate;
import nro.models.map.Zone;
import nro.models.player.NPoint;
import nro.models.player.Player;
import nro.models.shop.ItemShop;
import nro.models.shop.Shop;
import nro.models.shop.TabShop;
import nro.server.Manager;
import nro.services.InventoryService;
import nro.services.ItemService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Offline accounts and isolated H2 persistence only. */
public class TradeShopInventoryRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> items;
    private List<ItemOptionTemplate> options;
    private List<Map> maps;
    private List<Shop> shops;
    private MapTemplate[] mapTemplates;
    private Zone zone;
    private long nextId;
    private final List<String> dialogs = new ArrayList<>();
    private final List<Byte> commands = new ArrayList<>();
    private final InventoryService inventory = InventoryService.gI();

    @Before public void setup() {
        items = new ArrayList<>(Manager.ITEM_TEMPLATES); options = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        maps = new ArrayList<>(Manager.MAPS); shops = new ArrayList<>(Manager.SHOPS); mapTemplates = Manager.MAP_TEMPLATES;
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.MAPS.clear(); Manager.SHOPS.clear();
        Manager.MAP_TEMPLATES = new MapTemplate[0];
        for (int i = 0; i < 2400; i++) {
            ItemTemplate t = new ItemTemplate(); t.id = (short)i; t.type = 27; t.gender = 3; t.name = "fixture" + i; t.description = "";
            Manager.ITEM_TEMPLATES.add(t);
        }
        for (int i = 0; i < 300; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        Map map = new Map(0, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, 1, false, 256, new ArrayList<>(), new ArrayList<>());
        map.npcs = new ArrayList<>(); Manager.MAPS.add(map); zone = map.zones.get(0);
    }
    @After public void cleanup() {
        for (Trade t : new ArrayList<>(TransactionService.PLAYER_TRADE.values())) t.dispose();
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(items);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(options);
        Manager.MAPS.clear(); Manager.MAPS.addAll(maps); Manager.SHOPS.clear(); Manager.SHOPS.addAll(shops);
        Manager.MAP_TEMPLATES = mapTemplates;
    }
    private Player player() {
        Player p = new Player() {
            @Override public int version() { return 223; }
            @Override public boolean isAdmin() { return false; }
            @Override public void sendMessage(nro.server.io.Message msg) {
                commands.add(msg.command);
                if (msg.command == -26) {
                    try {
                        dialogs.add(new java.io.DataInputStream(new java.io.ByteArrayInputStream(msg.getData())).readUTF());
                    } catch (java.io.IOException e) { throw new AssertionError(e); }
                }
            }
        };
        p.id = ++nextId; p.name = "account" + p.id; p.zone = zone; p.loaded = true;
        p.nPoint = new NPoint(p) { @Override public void calPoint() { } };
        p.nPoint.hp = p.nPoint.hpMax = 1000; p.nPoint.mp = p.nPoint.mpMax = 1000; p.nPoint.power = 100000000000L;
        p.inventory.gold = p.inventory.gem = p.inventory.ruby = 1000;
        p.playerIntrinsic.intrinsic = new nro.models.intrinsic.Intrinsic();
        for (int i = 0; i < 13; i++) p.inventory.itemsBody.add(new Item());
        for (int i = 0; i < 4; i++) { p.inventory.itemsBag.add(new Item()); p.inventory.itemsBox.add(new Item()); }
        return p;
    }
    private static Item item(int id, int quantity, int... pairs) {
        Item it = new Item(); it.template = Manager.ITEM_TEMPLATES.get(id); it.quantity = quantity;
        for (int i = 0; i < pairs.length; i += 2) it.itemOptions.add(new ItemOption(pairs[i], pairs[i + 1]));
        return it;
    }
    private static List<Item> slots(int n) {
        List<Item> list = new ArrayList<>(); for (int i = 0; i < n; i++) list.add(new Item()); return list;
    }
    private static int count(List<Item> bag, int id) {
        return bag.stream().filter(i -> i.isNotNullItem() && i.getId() == id).mapToInt(i -> i.quantity).sum();
    }
    private static void field(Object object, String name, Object value) throws Exception {
        Field f = Trade.class.getDeclaredField(name); f.setAccessible(true); f.set(object, value);
    }
    private static class TestTrade extends Trade {
        int commits; boolean fail; String database;
        TestTrade(Player a, Player b) { super(a, b); openTabTrade(); }
        @Override void persistTrade() throws SQLException {
            commits++;
            if (fail) throw new SQLException("Synthetic save failure");
            if (database != null) try (Connection con = DriverManager.getConnection(database)) { super.persistTrade(con); }
        }
    }
    private static void confirm(Trade t, Player a, Player b) {
        t.lockTran(a); t.lockTran(b); t.acceptTrade(a); t.acceptTrade(b);
    }
    private static ItemShop listing(Player p, int id, int gold, int gem, int exchange, int cost) {
        Shop shop = new Shop(); shop.npcId = ConstNpc.BUNMA; shop.shopOrder = 0;
        TabShop tab = new TabShop(); tab.shop = shop; shop.tabShops.add(tab);
        ItemShop it = new ItemShop(); it.temp = Manager.ITEM_TEMPLATES.get(id); it.gold = gold; it.gem = gem;
        it.itemExchange = exchange; it.costSpec = cost; it.tabShop = tab; tab.itemShops.add(it);
        Manager.SHOPS.add(shop); p.iDMark.setShopId(ConstNpc.SHOP_BUNMA_QK_0); return it;
    }
    private static void buy(Player p, ItemShop it) { ShopService.gI().buyItem(p, (byte)0, it.temp.id); }
    private static void directBuy(Player p, ItemShop it) throws Exception {
        Method m = ShopService.class.getDeclaredMethod("buyItemShopNormal", Player.class, ItemShop.class);
        m.setAccessible(true); m.invoke(ShopService.gI(), p, it);
    }

    @Test public void tradeNeedsLocksAndTwoDifferentConfirmations() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 3); t.acceptTrade(a); t.acceptTrade(b); assertEquals(0, t.commits);
        t.lockTran(a); t.lockTran(b); t.acceptTrade(a); t.acceptTrade(a); assertEquals(0, t.commits);
        t.acceptTrade(b); assertEquals(1, t.commits); assertEquals(2, count(a.inventory.itemsBag, 100)); assertEquals(3, count(b.inventory.itemsBag, 100));
        t.acceptTrade(b); t.cancelTrade(); assertEquals(1, t.commits); assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
    }
    @Test public void lockedOffersCannotChangeAndOutsiderCannotConfirmOrRemove() {
        Player a = player(), b = player(), outsider = player(); a.inventory.itemsBag.set(0, item(100, 5)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 3); t.lockTran(a); t.addItemTrade(a, (byte)0, 2); t.addItemTrade(a, (byte)-1, 500);
        t.removeOfferedItem(a, (byte)0); t.removeOfferedItem(outsider, (byte)0); t.lockTran(b); t.acceptTrade(a); t.acceptTrade(outsider);
        assertEquals(0, t.commits); t.acceptTrade(b);
        assertEquals(3, count(b.inventory.itemsBag, 100)); assertEquals(1000, a.inventory.gold);
    }
    @Test public void invalidQuantitiesAndSlotsNeverCreateItemsOrMoney() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, -1); t.addItemTrade(a, (byte)0, 6); t.addItemTrade(a, (byte)4, 1);
        t.addItemTrade(a, (byte)-2, 1); t.addItemTrade(a, (byte)-1, -10); t.addItemTrade(a, (byte)-1, 1001);
        confirm(t, a, b); assertEquals(5, count(a.inventory.itemsBag, 100)); assertEquals(0, count(b.inventory.itemsBag, 100));
        assertEquals(1000, a.inventory.gold); assertEquals(1000, b.inventory.gold);
    }
    @Test public void removingOfferRestoresTheWholeOriginalSlot() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 2); t.addItemTrade(a, (byte)0, 3); t.removeOfferedItem(a, (byte)0);
        confirm(t, a, b); assertEquals(5, count(a.inventory.itemsBag, 100)); assertEquals(0, count(b.inventory.itemsBag, 100));
    }
    @Test public void changingBagDuringTradeCancelsInsteadOfRestoringOldItems() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 5); a.inventory.itemsBag.set(0, new Item()); a.inventory.itemsBox.set(0, item(100, 5));
        confirm(t, a, b); assertEquals(0, t.commits); assertEquals(0, count(b.inventory.itemsBag, 100)); assertEquals(5, count(a.inventory.itemsBox, 100));
    }
    @Test public void alteredOptionsAndNewRewardsAreNotOverwrittenByTrade() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 1, 50, 10)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 1); a.inventory.itemsBag.get(0).itemOptions.get(0).param = 20;
        a.inventory.itemsBag.set(1, item(101, 1)); confirm(t, a, b);
        assertEquals(0, t.commits); assertEquals(20, a.inventory.itemsBag.get(0).itemOptions.get(0).param); assertEquals(1, count(a.inventory.itemsBag, 101));
    }
    @Test public void insufficientCurrentGoldCancelsWithNoTransfer() {
        Player a = player(), b = player(); TestTrade t = new TestTrade(a, b); t.addItemTrade(a, (byte)-1, 900); a.inventory.gold = 100;
        confirm(t, a, b); assertEquals(0, t.commits); assertEquals(100, a.inventory.gold); assertEquals(1000, b.inventory.gold);
    }
    @Test public void goldCapChecksTheNetBalanceInsteadOfGrossIncoming() {
        Player a = player(), b = player(); a.inventory.gold = a.inventory.getGoldLimit(); b.inventory.gold = b.inventory.getGoldLimit();
        TestTrade t = new TestTrade(a, b); t.addItemTrade(a, (byte)-1, 100); t.addItemTrade(b, (byte)-1, 100);
        confirm(t, a, b); assertEquals(1, t.commits); assertEquals(a.inventory.getGoldLimit(), a.inventory.gold);
    }
    @Test public void goldOverCapOrFullRecipientLeavesBothInventoriesUntouched() {
        Player a = player(), b = player(); b.inventory.gold = b.inventory.getGoldLimit(); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)-1, 1); confirm(t, a, b); assertEquals(0, t.commits); assertEquals(1000, a.inventory.gold);
        for (int i = 0; i < b.inventory.itemsBag.size(); i++) b.inventory.itemsBag.set(i, item(200 + i, 1));
        a.inventory.itemsBag.set(0, item(100, 5)); t = new TestTrade(a, b); t.addItemTrade(a, (byte)0, 5);
        confirm(t, a, b); assertEquals(0, t.commits); assertEquals(5, count(a.inventory.itemsBag, 100)); assertEquals(0, count(b.inventory.itemsBag, 100));
    }
    @Test public void saveFailureRestoresOriginalReferencesAndBalances() {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic save failure")) {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5)); List<Item> original = a.inventory.itemsBag;
        TestTrade t = new TestTrade(a, b); t.fail = true; t.addItemTrade(a, (byte)0, 5); t.addItemTrade(b, (byte)-1, 100);
        confirm(t, a, b); assertSame(original, a.inventory.itemsBag); assertEquals(5, count(original, 100)); assertEquals(1000, a.inventory.gold); assertEquals(1000, b.inventory.gold);

        }
    }
    @Test public void expiredTradeCleansRegistryFromPlayerTickWithoutWorkerThread() throws Exception {
        Player a = player(), b = player(); TestTrade t = new TestTrade(a, b);
        field(t, "lastTimeStart", System.currentTimeMillis() - 180001); TransactionService.gI().update(a);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty()); t.acceptTrade(a); assertEquals(0, t.commits);
    }
    @Test public void duplicateParallelAcceptsCommitExactlyOnce() throws Exception {
        Player a = player(), b = player(); TestTrade t = new TestTrade(a, b); t.addItemTrade(a, (byte)-1, 100); t.lockTran(a); t.lockTran(b);
        var executor = Executors.newFixedThreadPool(2); CountDownLatch start = new CountDownLatch(1);
        try {
            var f1 = executor.submit(() -> { start.await(); for (int i=0;i<10;i++) t.acceptTrade(a); return null; });
            var f2 = executor.submit(() -> { start.await(); for (int i=0;i<10;i++) t.acceptTrade(b); return null; });
            start.countDown(); f1.get(5, TimeUnit.SECONDS); f2.get(5, TimeUnit.SECONDS);
        } finally { executor.shutdownNow(); }
        assertEquals(1, t.commits); assertEquals(900, a.inventory.gold); assertEquals(1100, b.inventory.gold);
    }
    @Test public void refreshFailureAfterCommitCannotReplayAGoldOnlyTrade() {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic refresh failure")) {
        Player a=player(), b=player(); TestTrade t=new TestTrade(a,b); t.addItemTrade(a,(byte)-1,100);
        boolean[] recipientRefreshed={false};
        a.nPoint=new NPoint(a) {
            @Override public void refreshEquipmentBonuses() { throw new IllegalStateException("Synthetic refresh failure"); }
        };
        a.nPoint.hp=1000;
        b.nPoint=new NPoint(b) {
            @Override public void refreshEquipmentBonuses() { recipientRefreshed[0]=true; }
        };
        b.nPoint.hp=1000;
        for(int attempt=0;attempt<2;attempt++) {
            try { confirm(t,a,b); } catch(IllegalStateException expected) { }
        }
        assertEquals(1,t.commits); assertEquals(900,a.inventory.gold); assertEquals(1100,b.inventory.gold);
        assertTrue(recipientRefreshed[0]);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty());

        }
    }
    @Test public void changedProtectionOrLogoutStateCancelsBeforeSettlement() {
        for(int mode=0;mode<4;mode++) {
            Player a=player(), b=player(); TestTrade t=new TestTrade(a,b);
            t.addItemTrade(a,(byte)-1,100); t.lockTran(a); t.lockTran(b); t.acceptTrade(a);
            switch(mode) {
                case 0 -> a.isUseMaBaoVe=true;
                case 1 -> a.beforeDispose=true;
                case 2 -> a.loaded=false;
                case 3 -> a.setDisposed(true);
            }
            t.acceptTrade(b);
            assertEquals("mode "+mode,0,t.commits); assertEquals(1000,a.inventory.gold); assertEquals(1000,b.inventory.gold);
            assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
        }
    }
    @Test public void playerTickCancelsTradeWhenProtectionIsEnabled() {
        Player a=player(), b=player(); TestTrade t=new TestTrade(a,b); b.isUseMaBaoVe=true;
        TransactionService.gI().update(a); assertTrue(TransactionService.PLAYER_TRADE.isEmpty()); assertEquals(0,t.commits);
    }
    @Test public void cancelPacketWorksAfterProtectionWasEnabledEvenWithoutASession() {
        Player a=player(), b=player(); TestTrade t=new TestTrade(a,b); a.isUseMaBaoVe=true;
        nro.server.io.Message cancel=new nro.server.io.Message((byte)-86,new byte[]{3});
        TransactionService.gI().controller(a,cancel);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty()); assertEquals(0,t.commits);
    }
    @Test public void databaseCommitSurvivesARefreshFailureWithoutDuplicateHistoryOrPayment() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic post-commit refresh failure")) {
        String url="jdbc:h2:mem:tradeRefreshFailure;DB_CLOSE_DELAY=-1";
        Player a=player(), b=player();
        try(Connection connection=DriverManager.getConnection(url)) { createTables(connection,true); }
        TestTrade t=new TestTrade(a,b); t.database=url; t.addItemTrade(a,(byte)-1,100);
        a.nPoint=new NPoint(a) {
            @Override public void refreshEquipmentBonuses() { throw new IllegalStateException("Synthetic post-commit refresh failure"); }
        };
        a.nPoint.hp=1000;
        confirm(t,a,b); confirm(t,a,b);
        assertEquals(1,t.commits); assertEquals(900,a.inventory.gold); assertEquals(1100,b.inventory.gold);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
        try(Connection connection=DriverManager.getConnection(url);var sql=connection.createStatement()) {
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM history_transaction")) {
                assertTrue(rows.next()); assertEquals(1,rows.getInt(1));
            }
            try(var rows=sql.executeQuery("SELECT data_inventory FROM player ORDER BY id")) {
                assertTrue(rows.next()); assertTrue(rows.getString(1).startsWith("[900,"));
                assertTrue(rows.next()); assertTrue(rows.getString(1).startsWith("[1100,"));
            }
        }

        }
    }
    @Test public void protectionChangedWhileWaitingForInventoryLocksCancelsBeforeCommit() throws Exception {
        Player a=player(), b=player(); TestTrade t=new TestTrade(a,b); t.addItemTrade(a,(byte)-1,100);
        t.lockTran(a); t.lockTran(b); t.acceptTrade(a);
        var executor=Executors.newSingleThreadExecutor(); CountDownLatch entered=new CountDownLatch(1);
        try {
            java.util.concurrent.Future<?> confirmation;
            synchronized(a) {
                confirmation=executor.submit(()->{entered.countDown();t.acceptTrade(b);});
                assertTrue(entered.await(5,TimeUnit.SECONDS)); a.isUseMaBaoVe=true;
            }
            confirmation.get(5,TimeUnit.SECONDS);
        } finally { executor.shutdownNow(); }
        assertEquals(0,t.commits); assertEquals(1000,a.inventory.gold); assertEquals(1000,b.inventory.gold);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
    }
    @Test public void fullBagSwapConsumesEachOutgoingItemBeforeCheckingIncomingCapacity() {
        Player a=player(), b=player();
        a.inventory.itemsBag=new ArrayList<>(List.of(item(100,1)));
        b.inventory.itemsBag=new ArrayList<>(List.of(item(101,1)));
        TestTrade t=new TestTrade(a,b); t.addItemTrade(a,(byte)0,1); t.addItemTrade(b,(byte)0,1); confirm(t,a,b);
        assertEquals(1,t.commits); assertEquals(0,count(a.inventory.itemsBag,100)); assertEquals(1,count(a.inventory.itemsBag,101));
        assertEquals(1,count(b.inventory.itemsBag,100)); assertEquals(0,count(b.inventory.itemsBag,101));
    }
    @Test public void chargedOptionItemTransfersOnceWithoutCloningRemainingCharges() {
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(933, 1, 31, 100)); TestTrade t = new TestTrade(a, b);
        t.addItemTrade(a, (byte)0, 1); confirm(t, a, b);
        assertEquals(0, count(a.inventory.itemsBag, 933)); assertEquals(1, count(b.inventory.itemsBag, 933));
        assertEquals(100, b.inventory.itemsBag.get(0).itemOptions.get(0).param);
    }
    @Test public void tradeDatabaseSavesBothBagsMoneyAndAccurateHistoryTogether() throws Exception {
        String url = "jdbc:h2:mem:tradeSuccess;DB_CLOSE_DELAY=-1";
        Player a = player(), b = player(); a.inventory.itemsBag.set(0, item(100, 5));
        try (Connection c = DriverManager.getConnection(url)) { createTables(c, true); }
        TestTrade t = new TestTrade(a, b); t.database = url; t.addItemTrade(a, (byte)0, 3); t.addItemTrade(b, (byte)-1, 100); confirm(t, a, b);
        try (Connection c = DriverManager.getConnection(url); var st = c.createStatement()) {
            var rs = st.executeQuery("select data_inventory, items_bag from player where id = 1"); rs.next();
            assertTrue(rs.getString(1).startsWith("[1100,")); assertTrue(rs.getString(2).contains("100"));
            rs = st.executeQuery("select before1, after1, after2 from history_transaction"); rs.next();
            assertTrue(rs.getString(1).contains("x5")); assertTrue(rs.getString(2).contains("x2"));
            assertTrue(rs.getString(2).startsWith("Gold: 1100")); assertTrue(rs.getString(3).startsWith("Gold: 900"));
        }
    }
    @Test public void auditFailureRollsBackBothDatabaseWritesAndMemory() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("HISTORY_TRANSACTION")) {
        String url = "jdbc:h2:mem:tradeRollback;DB_CLOSE_DELAY=-1"; Player a = player(), b = player();
        try (Connection c = DriverManager.getConnection(url)) { createTables(c, false); }
        TestTrade t = new TestTrade(a, b); t.database = url; t.addItemTrade(a, (byte)-1, 100); confirm(t, a, b);
        assertEquals(1000, a.inventory.gold); assertEquals(1000, b.inventory.gold);
        try (Connection c = DriverManager.getConnection(url); var st = c.createStatement(); var rs = st.executeQuery("select data_inventory from player order by id")) {
            while (rs.next()) assertEquals("original", rs.getString(1));
        }

        }
    }
    private static void createTables(Connection c, boolean history) throws SQLException {
        try (var s = c.createStatement()) {
            s.execute("drop all objects");
            s.execute("create table player(id int primary key, items_bag varchar, data_inventory varchar)");
            s.execute("insert into player values(1,'original','original'),(2,'original','original')");
            if (history) s.execute("create table history_transaction(p1 varchar,p2 varchar,t1 varchar,t2 varchar,before1 varchar,before2 varchar,after1 varchar,after2 varchar,at timestamp)");
        }
    }

    @Test public void fullStackSpillsIntoFreeSlotAndConsumesSourceExactlyOnce() {
        List<Item> bag = slots(2); bag.set(0, item(100, 98)); Item source = item(100, 3);
        assertTrue(inventory.addItemList(bag, source, 99)); assertEquals(99, bag.get(0).quantity); assertEquals(2, bag.get(1).quantity); assertEquals(0, source.quantity);
        assertFalse(inventory.addItemList(bag, source, 99)); assertEquals(101, count(bag, 100));
    }
    @Test public void stoneFragmentsMergeInBagAndBoxEvenBeyondOrdinaryStackLimits() {
        Manager.ITEM_TEMPLATES.get(225).type = 15;
        Player p = player();
        p.inventory.itemsBag = new ArrayList<>(List.of(item(225, 9999, 73, 0)));
        assertTrue(inventory.addItemBag(p, item(225, 3), 99));
        assertEquals(10002, p.inventory.itemsBag.get(0).quantity);
        inventory.itemBagToBox(p, 0);
        assertTrue(inventory.addItemBox(p, item(225, 5, 73, 0), 99));
        assertEquals(10007, count(p.inventory.itemsBox, 225));
        assertEquals(1, p.inventory.itemsBox.stream().filter(Item::isNotNullItem).count());
    }
    @Test public void everyAngelEquipmentAndOtherWearableTypesStayInSingleItemSlots() {
        for (int id = 1048; id <= 1062; id++) {
            Manager.ITEM_TEMPLATES.get(id).type = (byte) ((id - 1048) / 3);
            List<Item> bag = slots(3); bag.set(0, item(id, 1, 47, 100));
            assertTrue(inventory.addItemList(bag, item(id, 2, 47, 100), 0));
            for (Item gear : bag) assertEquals(1, gear.quantity);
            assertFalse(inventory.addItemList(bag, item(id, 1, 47, 100), 0));
        }
        for (int type : new int[]{5, 11, 18, 21, 23, 24, 32, 35, 39, 72}) {
            Manager.ITEM_TEMPLATES.get(100).type = (byte) type;
            List<Item> bag = slots(2);
            assertTrue(inventory.addItemList(bag, item(100, 2), 0));
            assertEquals(1, bag.get(0).quantity); assertEquals(1, bag.get(1).quantity);
        }
    }
    @Test public void separateRewardInsertionCannotBypassEquipmentCapacityOrShareOptions() {
        Manager.ITEM_TEMPLATES.get(1048).type = 0;
        Item reward = item(1048, 2, 47, 100);
        List<Item> bag = slots(1);
        assertFalse(inventory.addItemNotUpToUpQuantity(bag, reward));
        assertFalse(bag.get(0).isNotNullItem()); assertEquals(2, reward.quantity);
        bag.add(new Item());
        assertTrue(inventory.addItemNotUpToUpQuantity(bag, reward));
        assertEquals(1, bag.get(0).quantity); assertEquals(1, bag.get(1).quantity);
        bag.get(0).itemOptions.get(0).param = 200;
        assertEquals(100, bag.get(1).itemOptions.get(0).param);
        assertEquals(100, reward.itemOptions.get(0).param);
    }
    @Test public void luckyRoundCurrencyRewardsRemainOneAmountInsteadOfEquipmentUnits() {
        for (int type : new int[]{9, 10, 34}) {
            Manager.ITEM_TEMPLATES.get(189).type = (byte) type;
            List<Item> box = slots(2); Item reward = item(189, 50000);
            assertTrue(inventory.addItemNotUpToUpQuantity(box, reward));
            inventory.normalizeItemStacks(box);
            assertEquals(50000, box.get(0).quantity); assertFalse(box.get(1).isNotNullItem());
            assertEquals(50000, reward.quantity);
        }
    }
    @Test public void stackedEquipmentCannotBeEquippedWhileWaitingForSpace() {
        Manager.ITEM_TEMPLATES.get(1060).type = 4;
        Player p = player(); Item gear = item(1060, 2, 14, 10);
        p.inventory.itemsBag = new ArrayList<>(List.of(gear));
        inventory.itemBagToBody(p, 0);
        assertSame(gear, p.inventory.itemsBag.get(0)); assertEquals(2, gear.quantity);
        assertFalse(p.inventory.itemsBody.get(4).isNotNullItem());
    }
    @Test public void refreshingInventoryRepairsOldFragmentsAndEquipmentWithoutLosingMetadata() {
        Manager.ITEM_TEMPLATES.get(225).type = 15;
        Manager.ITEM_TEMPLATES.get(1048).type = 0;
        Player p = player(); Item gear = item(1048, 3, 47, 100, 93, 7); gear.createTime = 123;
        p.inventory.itemsBag = new ArrayList<>(List.of(item(225, 1), item(225, 2, 73, 0), gear, new Item()));
        inventory.sendItemBags(p);
        assertEquals(3, count(p.inventory.itemsBag, 225));
        assertEquals(3, count(p.inventory.itemsBag, 1048));
        assertEquals(1, p.inventory.itemsBag.stream().filter(i -> i.getId() == 225).count());
        for (Item it : p.inventory.itemsBag) if (it.getId() == 1048) {
            assertEquals(1, it.quantity); assertEquals(123, it.createTime);
            assertEquals(100, it.itemOptions.get(0).param); assertEquals(7, it.itemOptions.get(1).param);
        }
        inventory.sendItemBags(p);
        assertEquals(3, count(p.inventory.itemsBag, 1048));
        assertTrue(p.inventory.itemsBag.contains(gear));
    }
    @Test public void fullInventoryKeepsEquipmentOverflowUntilSlotsAreFreed() {
        Manager.ITEM_TEMPLATES.get(1048).type = 0;
        Player p = player(); Item gear = item(1048, 3, 47, 100);
        p.inventory.itemsBox = new ArrayList<>(List.of(gear, item(100, 1)));
        inventory.sendItemBox(p); assertEquals(3, gear.quantity);
        p.inventory.itemsBox.set(1, new Item());
        inventory.sendItemBox(p); assertEquals(2, gear.quantity);
        assertEquals(1, p.inventory.itemsBox.get(1).quantity); assertEquals(3, count(p.inventory.itemsBox, 1048));
        p.inventory.itemsBox.add(new Item()); inventory.sendItemBox(p);
        assertEquals(1, gear.quantity); assertEquals(3, count(p.inventory.itemsBox, 1048));
    }
    @Test public void repairingFragmentsPreservesDistinctOptionsExpiryAndIntegerOverflow() {
        Manager.ITEM_TEMPLATES.get(225).type = 15;
        Item timed = item(225, 1, 93, 7), newer = item(225, 2, 93, 7);
        timed.createTime = 1; newer.createTime = 2;
        List<Item> bag = new ArrayList<>(List.of(item(225, Integer.MAX_VALUE), item(225, 2),
                item(225, 3, 30, 1), timed, newer));
        inventory.normalizeItemStacks(bag);
        assertEquals(Integer.MAX_VALUE, bag.get(0).quantity); assertEquals(2, bag.get(1).quantity);
        assertEquals(3, bag.get(2).quantity); assertEquals(1, timed.quantity); assertEquals(2, newer.quantity);
        List<Item> charged = new ArrayList<>(List.of(item(933, 2, 31, 100), new Item()));
        inventory.normalizeItemStacks(charged);
        assertEquals(2, charged.get(0).quantity); assertFalse(charged.get(1).isNotNullItem());
    }
    @Test public void insufficientStackCapacityDoesNotPartiallyGrantOrConsume() {
        List<Item> bag = slots(1); Item existing = item(100, 998), source = item(100, 2); bag.set(0, existing);
        assertFalse(inventory.addItemList(bag, source, 999)); assertEquals(998, existing.quantity); assertEquals(2, source.quantity);
    }
    @Test public void unlimitedStackCannotOverflowAnInt() {
        List<Item> bag = slots(1); bag.set(0, item(100, Integer.MAX_VALUE)); Item source = item(100, 1);
        assertFalse(inventory.addItemList(bag, source, 0)); assertEquals(Integer.MAX_VALUE, bag.get(0).quantity); assertEquals(1, source.quantity);
    }
    @Test public void stacksKeepDifferentOptionsAndExpirationsSeparate() {
        List<Item> bag = slots(3); bag.set(0, item(100, 1, 50, 10));
        assertTrue(inventory.addItemList(bag, item(100, 1, 50, 20), 99)); assertEquals(2, bag.stream().filter(Item::isNotNullItem).count());
        List<Item> timed = slots(2); Item old = item(101, 1, 93, 7), fresh = item(101, 1, 93, 7); old.createTime = 1; fresh.createTime = 2; timed.set(0, old);
        assertTrue(inventory.addItemList(timed, fresh, 99)); assertEquals(1, timed.get(0).quantity); assertEquals(2, timed.get(1).createTime);
    }
    @Test public void optionOrderAndEmptyDisplayOptionDoNotPreventEquivalentStacking() {
        List<Item> bag = slots(1); bag.set(0, item(100, 1, 50, 10, 77, 20));
        assertTrue(inventory.addItemList(bag, item(100, 2, 73, 0, 77, 20, 50, 10), 99)); assertEquals(3, bag.get(0).quantity);
    }
    @Test public void negativeAndSelfReferentialOperationsCannotIncreaseQuantity() {
        Player p = player(); Item source = item(100, 5); p.inventory.itemsBag.set(0, source);
        inventory.subQuantityItemsBag(p, source, -10); assertEquals(5, source.quantity);
        assertFalse(inventory.addItemList(p.inventory.itemsBag, source, 0)); assertEquals(5, source.quantity);
        assertFalse(inventory.addItemList(slots(1), item(100, -1), 0));
    }
    @Test public void chargedOptionsNeverOverflowOrMergeDifferentAttributes() {
        List<Item> bag = slots(2); bag.set(0, item(933, 1, 31, Integer.MAX_VALUE)); Item source = item(933, 1, 31, 1);
        assertFalse(inventory.addItemList(bag, source, 0)); assertEquals(1, source.quantity);
        bag.set(0, item(933, 1, 31, 100, 50, 10)); assertTrue(inventory.addItemList(bag, item(933, 1, 31, 10, 50, 20), 0));
        assertEquals(100, bag.get(0).itemOptions.get(0).param); assertTrue(bag.get(1).isNotNullItem());
    }
    @Test public void currencyPickupChecksOverflowAndIncludesBaseGoldWithIntrinsicBonus() {
        Player p = player(); Manager.ITEM_TEMPLATES.get(189).type = 9; p.playerIntrinsic.intrinsic.id = 23; p.playerIntrinsic.intrinsic.param1 = 10;
        assertTrue(inventory.addItemBag(p, item(189, 100), 0)); assertEquals(1110, p.inventory.gold);
        p.inventory.gold = p.inventory.getGoldLimit() - 100; assertFalse(inventory.addItemBag(p, item(189, 100), 0));
        Manager.ITEM_TEMPLATES.get(190).type = 10; p.inventory.gem = Integer.MAX_VALUE;
        assertFalse(inventory.addItemBag(p, item(190, 1), 0)); assertEquals(Integer.MAX_VALUE, p.inventory.gem);
    }
    @Test public void currencyWithdrawnFromStorageIsRemovedAndCannotBeClaimedAgain() {
        Player p = player(); Manager.ITEM_TEMPLATES.get(189).type = 9; p.inventory.itemsBox.set(0, item(189, 100));
        inventory.itemBoxToBodyOrBag(p, 0); inventory.itemBoxToBodyOrBag(p, 0);
        assertEquals(1100, p.inventory.gold); assertFalse(p.inventory.itemsBox.get(0).isNotNullItem());
    }
    @Test public void bagAndBoxTransferKeepsOptionsAndTotalQuantity() {
        Player p = player(); p.inventory.itemsBag.set(0, item(100, 5, 50, 10));
        inventory.itemBagToBox(p, 0); assertEquals(0, count(p.inventory.itemsBag, 100)); assertEquals(5, count(p.inventory.itemsBox, 100));
        inventory.itemBoxToBodyOrBag(p, 0); assertEquals(5, count(p.inventory.itemsBag, 100)); assertEquals(0, count(p.inventory.itemsBox, 100));
        assertEquals(10, p.inventory.itemsBag.get(0).itemOptions.get(0).param);
    }
    @Test public void fullStorageNeverConsumesSourceOrChangesExistingStack() {
        Player p = player(); p.inventory.itemsBox = slots(1); p.inventory.itemsBox.set(0, item(100, 99)); p.inventory.itemsBag.set(0, item(100, 2));
        inventory.itemBagToBox(p, 0); assertEquals(2, count(p.inventory.itemsBag, 100)); assertEquals(99, count(p.inventory.itemsBox, 100));
    }
    @Test public void invalidStorageAndThrowIndexesAreHarmless() {
        Player p = player(); p.inventory.itemsBag.set(0, item(100, 1));
        inventory.itemBagToBox(p, 4); inventory.itemBoxToBodyOrBag(p, -1); inventory.throwItem(p, 1, 4); inventory.throwItem(p, 2, 0);
        assertEquals(1, count(p.inventory.itemsBag, 100));
    }
    @Test public void storageCannotEquipPetOnlyGearEvenWhenPowerOptionComesFirst() {
        Player p = player(); Manager.ITEM_TEMPLATES.get(100).type = 4;
        p.inventory.itemsBox.set(0, item(100, 1, 21, 1, 197, 0));
        inventory.itemBoxToBodyOrBag(p, 0);
        assertFalse(p.inventory.itemsBody.get(4).isNotNullItem());
        assertEquals(1, count(p.inventory.itemsBag, 100)); assertEquals(0, count(p.inventory.itemsBox, 100));
    }
    @Test public void goldBarSaleRejectsMissingNegativeZeroOverflowAndInsufficientItems() {
        Player p = player(); assertFalse(ShopService.gI().sellGoldBars(p, 1));
        p.inventory.itemsBag.set(0, item(457, 2));
        for (long quantity : new long[]{-1, 0, 3, Long.MAX_VALUE}) assertFalse(ShopService.gI().sellGoldBars(p, quantity));
        assertEquals(1000, p.inventory.gold); assertEquals(2, count(p.inventory.itemsBag, 457));
        assertTrue(ShopService.gI().sellGoldBars(p, 1)); assertEquals(25001000, p.inventory.gold);
        assertEquals(1, count(p.inventory.itemsBag, 457));
    }

    @Test public void failedPowerGemsOrExchangeValidationNeverChargesAnyCurrency() {
        Player p = player(); p.nPoint.power = 100; ItemShop it = listing(p, 100, 100, 100, -1, 0); it.temp.strRequire = 101;
        buy(p, it); assertEquals(1000, p.inventory.gold); it.temp.strRequire = 0; p.inventory.gem = 99;
        buy(p, it); assertEquals(1000, p.inventory.gold); p.inventory.gem = 1000; it.itemExchange = 101; it.costSpec = 1;
        buy(p, it); assertEquals(1000, p.inventory.gold); assertEquals(1000, p.inventory.gem);
    }
    @Test public void fullBagCanBuyIntoCompatibleStackButNotDifferentOptions() {
        Player p = player(); p.inventory.itemsBag = slots(1); p.inventory.itemsBag.set(0, item(100, 1)); ItemShop it = listing(p, 100, 100, 0, -1, 0);
        buy(p, it); assertEquals(2, count(p.inventory.itemsBag, 100)); assertEquals(900, p.inventory.gold);
        it.options.add(new ItemOption(50, 10)); buy(p, it); assertEquals(2, count(p.inventory.itemsBag, 100)); assertEquals(900, p.inventory.gold);
    }
    @Test public void exchangeCanUseSlotFreedByPaymentAndChargesOnlyOnce() {
        Player p = player(); p.inventory.itemsBag = slots(1); p.inventory.itemsBag.set(0, item(101, 2)); ItemShop it = listing(p, 100, 100, 10, 101, 2);
        buy(p, it); assertEquals(1, count(p.inventory.itemsBag, 100)); assertEquals(900, p.inventory.gold); assertEquals(990, p.inventory.gem);
    }
    @Test public void failedGrantRestoresExchangeItemsAndDailyLimit() {
        Player p = player(); p.inventory.itemsBag = slots(1); p.inventory.itemsBag.set(0, item(101, 3)); Item original = p.inventory.itemsBag.get(0);
        ItemShop it = listing(p, 1074, 100, 10, 101, 2); buy(p, it);
        assertSame(original, p.inventory.itemsBag.get(0)); assertEquals(3, original.quantity); assertEquals(1000, p.inventory.gold); assertEquals(0, p.buyLimit[0]);
    }
    @Test public void bundle361HasNormalPaymentAndIsNotFree() {
        Player p = player(); ItemShop it = listing(p, 361, 100, 0, -1, 0); buy(p, it);
        assertEquals(10, count(p.inventory.itemsBag, 361)); assertEquals(900, p.inventory.gold);
    }
    @Test public void negativeListingPricesCannotMintCurrency() {
        Player p = player(); ItemShop it = listing(p, 100, -100, 0, -1, 0); buy(p, it);
        assertEquals(1000, p.inventory.gold); assertEquals(0, count(p.inventory.itemsBag, 100));
    }
    @Test public void copiedShopRetainsExchangeCostAndDoesNotShareMutableOptions() {
        Player p = player(); ItemShop it = listing(p, 100, 100, 50, 101, 10); it.iconSpec = 20; it.options.add(new ItemOption(50, 10));
        ItemShop copy = new Shop(it.tabShop.shop).tabShops.get(0).itemShops.get(0);
        assertEquals(101, copy.itemExchange); assertEquals(10, copy.costSpec); assertEquals(20, copy.iconSpec);
        copy.options.get(0).param = 100; assertEquals(10, it.options.get(0).param);
    }
    @Test public void perPlayerExpansionPricesNeverMutateSharedCatalog() throws Exception {
        Player a = player(), b = player(); ItemShop it = listing(a, 517, 0, 999, -1, 0);
        a.inventory.itemsBag = slots(20); b.inventory.itemsBag = slots(30);
        Method get = ShopService.class.getDeclaredMethod("getShop", Player.class, int.class, int.class, int.class); get.setAccessible(true);
        Shop sa = (Shop)get.invoke(ShopService.gI(), a, (int)ConstNpc.BUNMA, 0, -1);
        Shop sb = (Shop)get.invoke(ShopService.gI(), b, (int)ConstNpc.BUNMA, 0, -1);
        assertEquals(50, sa.tabShops.get(0).itemShops.get(0).gem); assertEquals(550, sb.tabShops.get(0).itemShops.get(0).gem); assertEquals(999, it.gem);
    }
    @Test public void finalBagExpansionAt59SlotsSucceedsAnd60DoesNotChargeAgain() {
        Player p = player(); p.inventory.itemsBag = slots(59); p.inventory.gem = 10000;
        ItemShop it = listing(p, 517, 0, 0, -1, 0); buy(p, it); assertEquals(60, p.inventory.itemsBag.size()); assertEquals(8000, p.inventory.gem);
        buy(p, it); assertEquals(60, p.inventory.itemsBag.size()); assertEquals(8000, p.inventory.gem);
    }
    private ItemShop santaExpansion(Player p, int id) {
        ItemShop offer = listing(p, id, 0, 0, -1, 0);
        offer.tabShop.shop.npcId = ConstNpc.SANTA;
        offer.tabShop.shop.shopOrder = 2;
        p.iDMark.setShopId(ConstNpc.SHOP_SANTA_2);
        return offer;
    }
    @Test public void santaBagExpansionUsesDisplayedPriceEvenWithNoEmptySlot() {
        Player p = player(); p.inventory.itemsBag = slots(59); p.inventory.gem = 10000;
        for (int i = 0; i < 59; i++) p.inventory.itemsBag.set(i, item(100, 1));
        ItemShop offer = santaExpansion(p, 517); ShopService.gI().buyItem(p, (byte)1, offer.temp.id);
        assertEquals(60, p.inventory.itemsBag.size()); assertEquals(59, count(p.inventory.itemsBag, 100));
        assertEquals(8000, p.inventory.gem); assertEquals(0, count(p.inventory.itemsBag, 517));
        assertTrue(commands.contains((byte)-36));
        assertTrue(dialogs.stream().anyMatch(text -> text.contains("60 ô")));
    }
    @Test public void santaBoxExpansionAddsOneSlotAndChargesDisplayedGoldPriceOnce() {
        Player p = player(); p.inventory.itemsBox = slots(59); p.inventory.gold = 1200000000L;
        ItemShop offer = santaExpansion(p, 518); buy(p, offer);
        assertEquals(60, p.inventory.itemsBox.size()); assertEquals(200000000L, p.inventory.gold);
        assertEquals(0, count(p.inventory.itemsBag, 518));
        assertTrue(commands.contains((byte)-35));
        buy(p, offer); assertEquals(60, p.inventory.itemsBox.size()); assertEquals(200000000L, p.inventory.gold);
        assertTrue(dialogs.get(dialogs.size() - 1).contains("tối đa 60 ô"));
    }
    @Test public void santaMaxBagAndInsufficientGemReturnDialogsWithoutCharging() {
        Player p = player(); p.inventory.itemsBag = slots(60); p.inventory.gem = 10000;
        ItemShop offer = santaExpansion(p, 517); buy(p, offer);
        assertEquals(60, p.inventory.itemsBag.size()); assertEquals(10000, p.inventory.gem);
        assertTrue(dialogs.stream().anyMatch(text -> text.contains("tối đa 60 ô")));
        p.inventory.itemsBag = slots(59); p.inventory.gem = 1999; dialogs.clear(); buy(p, offer);
        assertEquals(59, p.inventory.itemsBag.size()); assertEquals(1999, p.inventory.gem);
        assertFalse(dialogs.isEmpty());
    }
    @Test public void unknownPurchaseReturnsDialogInsteadOfLeavingClientWaiting() {
        Player p = player(); p.iDMark.setShopId(ConstNpc.SHOP_SANTA_2);
        ShopService.gI().buyItem(p, (byte)1, 517);
        assertEquals(1000, p.inventory.gem); assertEquals(4, p.inventory.itemsBag.size());
        assertFalse(dialogs.isEmpty());
    }
    @Test public void gemPurchaseSuccessAndFullBagFailureBothReplaceWaitDialog() {
        Player p = player(); p.inventory.itemsBag = slots(1);
        ItemShop offer = listing(p, 100, 0, 50, -1, 0);
        ShopService.gI().buyItem(p, (byte)1, offer.temp.id);
        assertEquals(1, count(p.inventory.itemsBag, 100)); assertEquals(950, p.inventory.gem);
        assertTrue(dialogs.stream().anyMatch(text -> text.contains("Mua thành công")));
        offer.options.add(new ItemOption(50, 10)); dialogs.clear();
        ShopService.gI().buyItem(p, (byte)1, offer.temp.id);
        assertEquals(1, count(p.inventory.itemsBag, 100)); assertEquals(950, p.inventory.gem);
        assertTrue(dialogs.stream().anyMatch(text -> text.contains("không đủ chỗ")));
    }
    @Test public void lockedGoldSalePaysOnlyForOneConsumedUnit() {
        Player p = player(); p.inventory.itemsBag.set(0, item(2011, 100));
        ShopService.gI().showConfirmSellItem(p,1,-4); ShopService.gI().sellItem(p, 1, 0);
        assertEquals(99, count(p.inventory.itemsBag, 2011)); assertEquals(1001, p.inventory.gold);
    }
    @Test public void shopExchangeCanConsumeRequiredMaterialAcrossSeparateStacksInAFullBag() throws Exception {
        Player p=player();p.inventory.itemsBag=new ArrayList<>(List.of(item(100,2,30,0),item(100,3)));
        ItemShop offer=listing(p,101,25,10,100,5);directBuy(p,offer);
        assertEquals(0,count(p.inventory.itemsBag,100));assertEquals(1,count(p.inventory.itemsBag,101));
        assertEquals(975,p.inventory.gold);assertEquals(990,p.inventory.gem);
    }
    @Test public void shopExchangeWithInsufficientCombinedMaterialDoesNotConsumeEitherStack() throws Exception {
        Player p=player();p.inventory.itemsBag=new ArrayList<>(List.of(item(100,2,30,0),item(100,2)));
        ItemShop offer=listing(p,101,25,10,100,5);directBuy(p,offer);
        assertEquals(4,count(p.inventory.itemsBag,100));assertEquals(0,count(p.inventory.itemsBag,101));
        assertEquals(1000,p.inventory.gold);assertEquals(1000,p.inventory.gem);
    }
    @Test public void invalidOrOverCapSaleKeepsTheItem() {
        Player p = player(); p.inventory.itemsBag.set(0, item(100, 5)); ShopService.gI().sellItem(p, 99, 0);
        p.inventory.gold = p.inventory.getGoldLimit(); ShopService.gI().showConfirmSellItem(p,1,-4); ShopService.gI().sellItem(p, 1, 0);
        assertEquals(5, count(p.inventory.itemsBag, 100)); assertEquals(p.inventory.getGoldLimit(), p.inventory.gold);
    }
    @Test public void saleRequiresAFreshConfirmationAndCannotSellTheNextItemOnReplay() {
        Player p=player();p.inventory.itemsBag.set(0,item(100,5));p.inventory.itemsBag.set(1,item(101,7));
        ShopService.gI().sellItem(p,1,0);assertEquals(5,count(p.inventory.itemsBag,100));
        ShopService.gI().showConfirmSellItem(p,1,-4);ShopService.gI().sellItem(p,1,0);ShopService.gI().sellItem(p,1,0);
        assertEquals(0,count(p.inventory.itemsBag,100));assertEquals(7,count(p.inventory.itemsBag,101));assertEquals(1005,p.inventory.gold);
    }
    @Test public void staleSaleNeverSellsAReplacementOrModifiedStack() {
        Player p=player();p.inventory.itemsBag.set(0,item(100,5));ShopService.gI().showConfirmSellItem(p,1,-4);
        p.inventory.itemsBag.set(0,item(101,7));ShopService.gI().sellItem(p,1,0);
        assertEquals(7,count(p.inventory.itemsBag,101));assertEquals(1000,p.inventory.gold);
        ShopService.gI().showConfirmSellItem(p,1,-4);p.inventory.itemsBag.get(0).quantity=8;ShopService.gI().sellItem(p,1,0);
        assertEquals(8,count(p.inventory.itemsBag,101));assertEquals(1000,p.inventory.gold);
    }
    @Test public void sellingAChargedItemRemovesTheWholePhysicalItem() {
        Player p=player();p.inventory.itemsBag.set(0,item(933,1,31,100));ShopService.gI().showConfirmSellItem(p,1,-4);
        ShopService.gI().sellItem(p,1,0);assertEquals(0,count(p.inventory.itemsBag,933));assertEquals(1001,p.inventory.gold);
    }
    @Test public void refreshFailureDoesNotLeaveASoldItemWithoutItsPayment() {
        Player p=player();p.inventory.itemsBag.set(0,item(100,5));ShopService.gI().showConfirmSellItem(p,1,-4);
        p.nPoint=new NPoint(p){@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("Synthetic sale refresh failure");}};
        try{ShopService.gI().sellItem(p,1,0);}catch(IllegalStateException expected){}
        assertEquals(0,count(p.inventory.itemsBag,100));assertEquals(1005,p.inventory.gold);
        ShopService.gI().sellItem(p,1,0);assertEquals(1005,p.inventory.gold);
    }
    @Test public void luckyBoxRefreshFailureCannotGrantTheSameRewardTwice() {
        Player p=player();p.inventory.itemsBoxCrackBall.add(item(100,5));p.iDMark.setShopId(ConstNpc.SIDE_BOX_LUCKY_ROUND);
        p.nPoint=new NPoint(p){@Override public void refreshEquipmentBonuses(){throw new IllegalStateException("Synthetic reward refresh failure");}};
        try{ShopService.gI().buyItem(p,(byte)0,0);}catch(IllegalStateException expected){}
        ShopService.gI().buyItem(p,(byte)0,0);assertEquals(5,count(p.inventory.itemsBag,100));
        assertFalse(p.inventory.itemsBoxCrackBall.get(0).isNotNullItem());
    }
    @Test public void warehouseRoundTripKeepsExpiryAndBothDifferentOptionStacks() {
        Player p=player();Item first=item(100,5,93,7,50,10),second=item(100,3,93,7,50,20);first.createTime=123;second.createTime=456;
        p.inventory.itemsBag.set(0,first);p.inventory.itemsBox.set(0,second);inventory.itemBagToBox(p,0);
        assertEquals(0,count(p.inventory.itemsBag,100));assertEquals(8,count(p.inventory.itemsBox,100));
        inventory.itemBoxToBodyOrBag(p,0);inventory.itemBoxToBodyOrBag(p,1);
        assertEquals(8,count(p.inventory.itemsBag,100));assertEquals(0,count(p.inventory.itemsBox,100));
        assertTrue(p.inventory.itemsBag.stream().anyMatch(i->i.isNotNullItem()&&i.createTime==123&&i.quantity==5));
        assertTrue(p.inventory.itemsBag.stream().anyMatch(i->i.isNotNullItem()&&i.createTime==456&&i.quantity==3));
    }
    @Test public void warehouseCannotConsumeSourceWhenDestinationCannotFitItsWholeStack() {
        Player p=player();Item source=item(100,100);p.inventory.itemsBag=new ArrayList<>(List.of(source));p.inventory.itemsBox=slots(1);
        inventory.itemBagToBox(p,0);assertSame(source,p.inventory.itemsBag.get(0));assertEquals(100,source.quantity);assertEquals(0,count(p.inventory.itemsBox,100));
        p.inventory.itemsBox=new ArrayList<>(List.of(item(101,100)));inventory.itemBoxToBodyOrBag(p,0);
        assertEquals(100,count(p.inventory.itemsBox,101));assertEquals(0,count(p.inventory.itemsBag,101));
    }
    @Test public void luckyBoxClaimFailureKeepsRewardAndClaimAllSkipsEmptySlots() {
        Player p = player(); Manager.ITEM_TEMPLATES.get(189).type = 9; p.inventory.gold = p.inventory.getGoldLimit();
        p.inventory.itemsBoxCrackBall.add(item(189, 100)); p.iDMark.setShopId(ConstNpc.SIDE_BOX_LUCKY_ROUND);
        ShopService.gI().buyItem(p, (byte)0, 0); assertTrue(p.inventory.itemsBoxCrackBall.get(0).isNotNullItem());
        p.inventory.itemsBoxCrackBall.clear(); p.inventory.itemsBoxCrackBall.add(new Item()); p.inventory.itemsBoxCrackBall.add(item(100, 5));
        ShopService.gI().buyItem(p, (byte)2, 0); assertEquals(5, count(p.inventory.itemsBag, 100)); assertFalse(p.inventory.itemsBoxCrackBall.get(1).isNotNullItem());
    }
    @Test public void peaHarvestStillFillsAvailableSpaceAcrossBagAndBox() {
        Player p=player(); Manager.ITEM_TEMPLATES.get(13).type=6;
        p.inventory.itemsBag=new ArrayList<>(List.of(item(13,98,48,nro.models.npc.specialnpc.MagicTree.PEA_PARAM[0])));
        p.inventory.itemsBox=new ArrayList<>(List.of(item(13,98,48,nro.models.npc.specialnpc.MagicTree.PEA_PARAM[0])));
        int remainder=inventory.addPeaHarvest(p,(byte)1,2);
        assertEquals(0,remainder);assertEquals(99,count(p.inventory.itemsBag,13));assertEquals(99,count(p.inventory.itemsBox,13));
    }
    @Test public void partiallyFullPeaStorageLeavesOnlyUncollectedPeasOnTree() {
        Player p=player(); Manager.ITEM_TEMPLATES.get(13).type=6;
        p.inventory.itemsBag=new ArrayList<>(List.of(item(13,99,48,nro.models.npc.specialnpc.MagicTree.PEA_PARAM[0])));
        p.inventory.itemsBox=new ArrayList<>(List.of(item(13,98,48,nro.models.npc.specialnpc.MagicTree.PEA_PARAM[0])));
        assertEquals(4,inventory.addPeaHarvest(p,(byte)1,5));assertEquals(99,count(p.inventory.itemsBox,13));
    }

    @Test public void poolReleaseFailureAfterTradeCommitCannotRestoreOldBalances() throws Exception {
        String url="jdbc:h2:mem:tradePoolRelease_"+java.util.UUID.randomUUID()+";DB_CLOSE_DELAY=-1";
        Player a=player(),b=player();
        a.inventory.itemsBag.set(0,item(100,3));b.inventory.itemsBag.set(0,item(101,2));
        try(Connection con=DriverManager.getConnection(url)) {createTables(con,true);}
        Trade trade=new Trade(a,b) {
            @Override Connection openTradeConnection() throws SQLException {
                Connection real=DriverManager.getConnection(url);
                return (Connection)java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(),new Class[]{Connection.class},(proxy,method,args)->{
                    if(method.getName().equals("close")) {real.close();throw new SQLException("Synthetic trade pool release failure");}
                    try {return method.invoke(real,args);}catch(java.lang.reflect.InvocationTargetException error){throw error.getCause();}
                });
            }
        };
        trade.openTabTrade();trade.addItemTrade(a,(byte)-1,100);
        trade.addItemTrade(a,(byte)0,2);trade.addItemTrade(b,(byte)0,1);
        try(var expectedLog=new nro.support.ExpectedErrorLog("Synthetic trade pool release failure")) {confirm(trade,a,b);}
        assertEquals(900,a.inventory.gold);assertEquals(1100,b.inventory.gold);
        assertEquals(1,count(a.inventory.itemsBag,100));assertEquals(1,count(a.inventory.itemsBag,101));
        assertEquals(2,count(b.inventory.itemsBag,100));assertEquals(1,count(b.inventory.itemsBag,101));
        confirm(trade,a,b);
        assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
        try(Connection con=DriverManager.getConnection(url);var sql=con.createStatement();var rows=sql.executeQuery("SELECT data_inventory,items_bag FROM player ORDER BY id")) {
            for(Player player:List.of(a,b)) {
                assertTrue(rows.next());assertTrue(rows.getString(1).startsWith("["+player.inventory.gold+","));
                var saved=com.google.gson.JsonParser.parseString(rows.getString(2)).getAsJsonArray();
                assertEquals(player.inventory.itemsBag.size(),saved.size());
                for(int slot=0;slot<saved.size();slot++) {
                    var data=saved.get(slot).getAsJsonObject();Item item=player.inventory.itemsBag.get(slot);
                    assertEquals(item.isNotNullItem()?item.template.id:-1,data.get("temp_id").getAsInt());
                    assertEquals(item.isNotNullItem()?item.quantity:0,data.get("quantity").getAsInt());
                }
            }
            assertFalse(rows.next());
        }
        try(Connection con=DriverManager.getConnection(url);var sql=con.createStatement();var rows=sql.executeQuery("SELECT COUNT(*) FROM history_transaction")) {
            assertTrue(rows.next());assertEquals(1,rows.getInt(1));
        }
    }

    @Test public void simultaneousTradesAndRepeatedConfirmationsUseRealMySqlTransactions() throws Exception {
        try(var db=new nro.support.MySqlTestDatabase()) {
            try(var con=db.connect();var sql=con.createStatement()) {
                sql.execute("CREATE TABLE player(id INT PRIMARY KEY,items_bag TEXT,data_inventory TEXT) ENGINE=InnoDB");
                sql.execute("CREATE TABLE history_transaction(p1 TEXT,p2 TEXT,t1 TEXT,t2 TEXT,before1 TEXT,before2 TEXT,after1 TEXT,after2 TEXT,at TIMESTAMP) ENGINE=InnoDB");
            }
            var pool=Executors.newFixedThreadPool(8);
            try {
                for(int round=0;round<6;round++) {
                    List<Player> participants=new ArrayList<>();List<Trade> trades=new ArrayList<>();
                    try(var con=db.connect();var insert=con.prepareStatement("INSERT INTO player VALUES(?,'original','original')")) {
                        for(int pair=0;pair<4;pair++) {
                            Player a=player(),b=player();participants.add(a);participants.add(b);
                            a.inventory.itemsBag.set(0,item(100,3));b.inventory.itemsBag.set(0,item(101,2));
                            for(Player p:List.of(a,b)){insert.setLong(1,p.id);insert.executeUpdate();}
                            Trade trade=new Trade(a,b){@Override Connection openTradeConnection() throws SQLException{return db.connect();}};
                            trade.openTabTrade();trade.addItemTrade(a,(byte)-1,100);
                            trade.addItemTrade(a,(byte)0,2);trade.addItemTrade(b,(byte)0,1);
                            trade.lockTran(a);trade.lockTran(b);trades.add(trade);
                        }
                    }
                    var gate=new CountDownLatch(1);List<java.util.concurrent.Future<?>> tasks=new ArrayList<>();
                    for(int index=0;index<participants.size();index++) {
                        Player p=participants.get(index);Trade trade=trades.get(index/2);
                        tasks.add(pool.submit(()->{gate.await();for(int replay=0;replay<20;replay++)trade.acceptTrade(p);return null;}));
                    }
                    gate.countDown();for(var task:tasks)task.get(45,TimeUnit.SECONDS);
                    for(int index=0;index<participants.size();index++) {
                        Player p=participants.get(index);boolean sender=index%2==0;
                        assertEquals(sender?900:1100,p.inventory.gold);
                        assertEquals(sender?1:2,count(p.inventory.itemsBag,100));assertEquals(1,count(p.inventory.itemsBag,101));
                        try(var con=db.connect();var sql=con.createStatement();var rows=sql.executeQuery("SELECT data_inventory,items_bag FROM player WHERE id="+p.id)) {
                            assertTrue(rows.next());assertTrue(rows.getString(1).startsWith("["+p.inventory.gold+","));
                            var bag=new org.json.JSONArray(rows.getString(2));int first=0,second=0;
                            for(int slot=0;slot<bag.length();slot++) {
                                var it=bag.getJSONObject(slot);if(it.getInt("temp_id")==100)first+=it.getInt("quantity");
                                if(it.getInt("temp_id")==101)second+=it.getInt("quantity");
                            }
                            assertEquals(count(p.inventory.itemsBag,100),first);assertEquals(count(p.inventory.itemsBag,101),second);
                        }
                    }
                    assertTrue(TransactionService.PLAYER_TRADE.isEmpty());
                }
                try(var con=db.connect();var sql=con.createStatement();var rows=sql.executeQuery("SELECT COUNT(*) FROM history_transaction")) {
                    assertTrue(rows.next());assertEquals(24,rows.getInt(1));
                }
                // Real SQL failure after both bag writes must roll back RAM and the database.
                Player a=player(),b=player();a.inventory.itemsBag.set(0,item(100,3));
                try(var con=db.connect();var sql=con.createStatement()) {
                    sql.execute("INSERT INTO player VALUES("+a.id+",'original','original'),("+b.id+",'original','original')");
                    sql.execute("DROP TABLE history_transaction");
                }
                Trade failed=new Trade(a,b){@Override Connection openTradeConnection() throws SQLException{return db.connect();}};
                failed.openTabTrade();failed.addItemTrade(a,(byte)-1,100);failed.addItemTrade(a,(byte)0,2);
                try(var expected=new nro.support.ExpectedErrorLog("history_transaction")){confirm(failed,a,b);}
                assertEquals(1000,a.inventory.gold);assertEquals(1000,b.inventory.gold);
                assertEquals(3,count(a.inventory.itemsBag,100));assertEquals(0,count(b.inventory.itemsBag,100));
                try(var con=db.connect();var sql=con.createStatement();var rows=sql.executeQuery("SELECT items_bag,data_inventory FROM player WHERE id IN ("+a.id+","+b.id+")")) {
                    int count=0;while(rows.next()){assertEquals("original",rows.getString(1));assertEquals("original",rows.getString(2));count++;}assertEquals(2,count);
                }
            } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
        }
    }
    @Test public void luckyRoundRejectsInvalidCountsWithoutSpendingGoldOrTickets() {
        for (byte quantity : new byte[]{-1, 0, 8, 43, 127}) {
            Player p = player(); p.inventory.gold = 1_000_000_000L;
            p.inventory.itemsBag.set(0, item(821, 2));
            p.inventory.itemsBoxCrackBall = slots(110);
            nro.services.func.lr.LuckyRoundGold.gI().payAndGetStarted(p, quantity);
            assertEquals(1_000_000_000L, p.inventory.gold);
            assertEquals(2, count(p.inventory.itemsBag, 821));
            assertTrue(p.inventory.itemsBoxCrackBall.stream().noneMatch(Item::isNotNullItem));
        }
    }

    @Test public void luckyRoundFullBoxKeepsGoldAndTickets() {
        Player p = player(); p.inventory.gold = 1_000_000_000L;
        p.inventory.itemsBag.set(0, item(821, 2));
        p.inventory.itemsBoxCrackBall = slots(6);
        nro.services.func.lr.LuckyRoundGold.gI().payAndGetStarted(p, (byte)7);
        assertEquals(1_000_000_000L, p.inventory.gold);
        assertEquals(2, count(p.inventory.itemsBag, 821));
        assertTrue(p.inventory.itemsBoxCrackBall.stream().noneMatch(Item::isNotNullItem));
    }

    @Test public void billShopRequiresGodClothesAndMealsBeforeChargingAndGranting() {
        Player p = player(); p.inventory.gold = 3_000_000_000L;
        ItemShop it = listing(p, 650, 2_000_000_000, 0, -1, 0);
        it.tabShop.shop.npcId = ConstNpc.BILL;
        p.iDMark.setShopId(ConstNpc.SHOP_BILL_HUY_DIET_0);
        p.inventory.itemsBag.set(0, item(663, 200));
        buy(p, it);
        assertEquals(3_000_000_000L, p.inventory.gold);
        assertEquals(200, count(p.inventory.itemsBag, 663));
        assertEquals(0, count(p.inventory.itemsBag, 650));
        p.setClothes.godClothes = true;
        p.inventory.itemsBag.set(0, item(663, 199));
        buy(p, it);
        assertEquals(3_000_000_000L, p.inventory.gold);
        assertEquals(199, count(p.inventory.itemsBag, 663));
        assertEquals(0, count(p.inventory.itemsBag, 650));
        p.inventory.itemsBag.set(0, item(663, 200));
        buy(p, it);
        assertEquals(1_000_000_000L, p.inventory.gold);
        assertEquals(0, count(p.inventory.itemsBag, 663));
        assertEquals(1, count(p.inventory.itemsBag, 650));
    }

    @Test public void concurrentPvpInitializationStartsOneDaemonWorker() throws Exception {
        var pool=Executors.newFixedThreadPool(8);var gate=new CountDownLatch(1);
        try {
            List<java.util.concurrent.Future<PVPServcice>> calls=new ArrayList<>();
            for(int attempt=0;attempt<8;attempt++)calls.add(pool.submit(()->{gate.await();return PVPServcice.gI();}));
            gate.countDown();var instances=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<PVPServcice,Boolean>());
            for(var call:calls)instances.add(call.get(5,TimeUnit.SECONDS));assertEquals(1,instances.size());
            List<Thread> workers=List.of();
            for(int attempt=0;attempt<100 && workers.isEmpty();attempt++) {
                workers=Thread.getAllStackTraces().entrySet().stream().filter(entry->java.util.Arrays.stream(entry.getValue())
                        .anyMatch(frame->frame.getClassName().equals(PVPServcice.class.getName()) && frame.getMethodName().equals("run")))
                        .map(java.util.Map.Entry::getKey).toList();
                if(workers.isEmpty())Thread.sleep(1);
            }
            assertEquals(1,workers.size());assertTrue("PvP worker must not keep a stopped JVM alive",workers.get(0).isDaemon());
        } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));}
    }

}
