package nro.services;

import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import nro.models.item.*;
import nro.models.player.*;
import nro.server.Manager;
import nro.server.io.Message;
import org.junit.*;
import static org.junit.Assert.*;

public class GiftCodeRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private String database;
    private GiftService service;
    private long nextId;
    private static class TestPlayer extends Player {
        @Override public int version() { return 238; }
        @Override public boolean isAdmin() { return false; }
        @Override public void sendMessage(Message message) { }
    }
    @Before public void setup() throws Exception {
        templates=new ArrayList<>(Manager.ITEM_TEMPLATES); options=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear();
        for(int id=0;id<3200;id++) {
            ItemTemplate t=new ItemTemplate(); t.id=(short)id; t.type=27; t.name="fixture"+id; t.description="";
            Manager.ITEM_TEMPLATES.add(t);
        }
        for(int id=0;id<300;id++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id,"#",0));
        database="jdbc:h2:mem:gift_"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1";
        service=new GiftService() { @Override Connection openConnection() throws SQLException { return DriverManager.getConnection(database); } };
        try(var c=DriverManager.getConnection(database);var s=c.createStatement()) {
            s.execute("CREATE TABLE player(id INT PRIMARY KEY,items_bag VARCHAR,data_inventory VARCHAR,items_box VARCHAR,have_tennis_space_ship BOOLEAN,data_mabu_egg VARCHAR)");
            s.execute("CREATE TABLE gift_codes(id BIGINT PRIMARY KEY,type INT,code VARCHAR,gold INT,gem INT,ruby INT,items VARCHAR,status INT,active BOOLEAN,expires_at TIMESTAMP,updated_at TIMESTAMP)");
            s.execute("CREATE TABLE gift_code_histories(id BIGINT AUTO_INCREMENT PRIMARY KEY,player_id INT,gift_code_id BIGINT,code VARCHAR,created_at TIMESTAMP)");
            s.execute("INSERT INTO gift_codes VALUES(1,1,'hello',100,10,20,'[]',0,FALSE,NULL,NULL)");
        }
    }
    @After public void cleanup() throws Exception {
        try(var c=DriverManager.getConnection(database);var s=c.createStatement()) {s.execute("DROP ALL OBJECTS");}
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_TEMPLATES.addAll(templates);
        Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(options);
    }
    private Player player() throws Exception {
        Player p=new TestPlayer(); p.id=++nextId; p.loaded=true; p.name="fixture"; p.inventory.gem=100;
        p.nPoint=new NPoint(p) { @Override public void refreshEquipmentBonuses() { } };
        p.inventory.itemsBag.add(new Item());
        sql("INSERT INTO player(id,items_bag,data_inventory) VALUES("+p.id+",'original','original')"); return p;
    }
    private void sql(String sql) throws Exception {try(var c=DriverManager.getConnection(database);var s=c.createStatement()) {s.execute(sql);}}
    private int number(String sql) throws Exception {try(var c=DriverManager.getConnection(database);var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getInt(1);}}

    @Test public void refreshFailureCannotRedeemTheSameCodeTwice() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("synthetic refresh failure")) {
        Player p=player(); p.nPoint=new NPoint(p) { @Override public void refreshEquipmentBonuses() {throw new IllegalStateException("synthetic refresh failure");} };
        service.use(p,"hello");service.use(p,"hello");
        assertEquals(110,p.inventory.gem);assertEquals(1,number("SELECT COUNT(*) FROM gift_code_histories"));

        }
    }
    @Test public void historyFailureRollsBackBothItemsAndMoney() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("GIFT_CODE_HISTORIES")) {
        Player p=player();sql("DROP TABLE gift_code_histories");service.use(p,"hello");
        assertEquals(100,p.inventory.gem);assertEquals(0,p.inventory.gold);assertEquals(0,p.inventory.ruby);

        }
    }
    @Test public void playerSaveFailureLeavesSingleUseCodeAvailable() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing trade participant 1")) {
        Player p=player();sql("UPDATE gift_codes SET type=0");sql("DELETE FROM player");service.use(p,"hello");
        assertEquals(100,p.inventory.gem);assertEquals(0,number("SELECT status FROM gift_codes"));
        assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));

        }
    }
    @Test public void overflowDoesNotSpendCodeOrWrapCurrency() throws Exception {
        Player p=player();p.inventory.gem=Integer.MAX_VALUE;service.use(p,"hello");
        assertEquals(Integer.MAX_VALUE,p.inventory.gem);assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));
    }
    @Test public void malformedSecondRewardDoesNotPartiallyGrantTheFirstOne() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Invalid gift item")) {
        Player p=player();p.inventory.itemsBag.add(new Item());
        sql("UPDATE gift_codes SET items='[{\"id\":220,\"quantity\":1,\"options\":[]},{\"id\":221,\"quantity\":0,\"options\":[]}]'");
        service.use(p,"hello");assertFalse(p.inventory.itemsBag.get(0).isNotNullItem());
        assertEquals(100,p.inventory.gem);assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));

        }
    }
    @Test public void expiredStatusCannotBeRedeemedWithoutADate() throws Exception {
        Player p=player();sql("UPDATE gift_codes SET status=2");service.use(p,"hello");assertEquals(100,p.inventory.gem);
    }
    @Test public void protectionBlocksRedemption() throws Exception {
        Player p=player();p.isUseMaBaoVe=true;service.use(p,"hello");assertEquals(100,p.inventory.gem);
    }
    @Test public void concurrentSingleUseCodeHasExactlyOneWinner() throws Exception {
        Player first=player(),second=player();sql("UPDATE gift_codes SET type=0");
        var executor=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            var a=executor.submit(()->{try{start.await();service.use(first,"hello");}catch(InterruptedException e){throw new RuntimeException(e);}});
            var b=executor.submit(()->{try{start.await();service.use(second,"hello");}catch(InterruptedException e){throw new RuntimeException(e);}});
            start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        assertEquals(210,first.inventory.gem+second.inventory.gem);
        assertEquals(1,number("SELECT COUNT(*) FROM gift_code_histories"));assertEquals(1,number("SELECT status FROM gift_codes"));
    }
    @Test public void commonCodeIsOncePerPlayerAndSavesTheAwardInTheSameTransaction() throws Exception {
        Player a=player(),b=player();service.use(a,"HELLO");service.use(a,"hello");service.use(b,"hello");
        assertEquals(110,a.inventory.gem);assertEquals(110,b.inventory.gem);
        assertEquals(2,number("SELECT COUNT(*) FROM gift_code_histories"));
        try(var c=DriverManager.getConnection(database);var s=c.createStatement();var r=s.executeQuery("SELECT data_inventory FROM player WHERE id=1")) {
            assertTrue(r.next());var money=new org.json.JSONArray(r.getString(1));
            assertEquals(100,money.getLong(0));assertEquals(110,money.getInt(1));assertEquals(20,money.getInt(2));
        }
    }
    @Test public void fullBagCanReceiveIntoAnExistingMatchingStack() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,ItemService.gI().createNewItem((short)220,2));
        sql("UPDATE gift_codes SET items='[{\"id\":220,\"quantity\":3,\"options\":[]}]'");
        service.use(p,"hello");assertEquals(5,p.inventory.itemsBag.get(0).quantity);assertEquals(110,p.inventory.gem);
    }
    @Test public void expiredDateAndActivationRequirementDoNotSpendCode() throws Exception {
        Player p=player();sql("UPDATE gift_codes SET expires_at='2020-01-01 00:00:00'");service.use(p,"hello");
        assertEquals(100,p.inventory.gem);sql("UPDATE gift_codes SET expires_at=NULL,active=TRUE");service.use(p,"hello");
        assertEquals(100,p.inventory.gem);assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));
    }
    @Test public void giftCodeBagExpansionUnlocksASlotInsteadOfGivingAnUnusableItem() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,ItemService.gI().createNewItem((short)300));
        sql("UPDATE gift_codes SET items='[{\"id\":517,\"quantity\":1,\"options\":[]},{\"id\":301,\"quantity\":1,\"options\":[]}]'");
        service.use(p,"hello");assertEquals(2,p.inventory.itemsBag.size());
        assertTrue(p.inventory.itemsBag.stream().anyMatch(i->i.isNotNullItem()&&i.template.behaviorId()==301));
        assertFalse(p.inventory.itemsBag.stream().anyMatch(i->i.isNotNullItem()&&i.template.behaviorId()==517));
        assertEquals(1,number("SELECT COUNT(*) FROM gift_code_histories"));
        service.use(p,"hello");assertEquals(2,p.inventory.itemsBag.size());
    }
    @Test public void giftCodeActivatesAndPersistsTennisShipAndMabuEgg() throws Exception {
        Player p=player();
        sql("UPDATE gift_codes SET items='[{\"id\":453,\"quantity\":1,\"options\":[]},{\"id\":568,\"quantity\":1,\"options\":[]}]'");
        service.use(p,"hello");assertTrue(p.haveTennisSpaceShip);assertNotNull(p.mabuEgg);
        try(var con=DriverManager.getConnection(database);var sql=con.createStatement();var row=sql.executeQuery("SELECT have_tennis_space_ship,data_mabu_egg FROM player")) {
            assertTrue(row.next());assertTrue(row.getBoolean(1));assertEquals(p.mabuEgg.lastTimeCreate,new org.json.JSONObject(row.getString(2)).getLong("create_time"));
        }
    }
    @Test public void giftCodeWarehouseExpansionPersists() throws Exception {
        Player p=player();p.inventory.itemsBox.add(new Item());
        sql("UPDATE gift_codes SET items='[{\"id\":518,\"quantity\":1,\"options\":[]}]'");
        service.use(p,"hello");assertEquals(2,p.inventory.itemsBox.size());
        try(var con=DriverManager.getConnection(database);var sql=con.createStatement();var row=sql.executeQuery("SELECT items_box FROM player")) {
            assertTrue(row.next());assertEquals(2,new org.json.JSONArray(row.getString(1)).length());
        }
    }

    @Test public void failedGiftSaveRestoresPermanentUnlocksAndLeavesCodeAvailable() throws Exception {
        Player p=player();p.inventory.itemsBox.add(new Item());
        sql("UPDATE gift_codes SET type=0,items='[{\"id\":517,\"quantity\":1,\"options\":[]},{\"id\":518,\"quantity\":1,\"options\":[]},{\"id\":453,\"quantity\":1,\"options\":[]},{\"id\":568,\"quantity\":1,\"options\":[]}]'");
        sql("ALTER TABLE player DROP COLUMN data_mabu_egg");
        try(var capturedErrors=new nro.support.ExpectedErrorLog("DATA_MABU_EGG")) {service.use(p,"hello");}
        assertEquals(1,p.inventory.itemsBag.size());assertEquals(1,p.inventory.itemsBox.size());
        assertFalse(p.haveTennisSpaceShip);assertNull(p.mabuEgg);assertEquals(0,p.inventory.goldLimit);
        assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));assertEquals(0,number("SELECT status FROM gift_codes"));
        assertEquals(100,p.inventory.gem);assertEquals(0,p.inventory.gold);
    }
    @Test public void giftGoldExpansionAtExistingCapKeepsTheCodeAvailable() throws Exception {
        Player p=player();sql("UPDATE gift_codes SET items='[{\"id\":988,\"quantity\":1,\"options\":[]}]'");
        service.use(p,"hello");
        assertEquals(0,p.inventory.goldLimit);assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));
        assertEquals(100,p.inventory.gem);
        assertFalse(p.inventory.itemsBag.stream().anyMatch(i->i.isNotNullItem()&&i.template.behaviorId()==988));
    }

    @Test public void ordinaryRewardOverflowAlsoRollsBackTheSpecialUnlocks() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,ItemService.gI().createNewItem((short)300));
        sql("UPDATE gift_codes SET items='[{\"id\":453,\"quantity\":1,\"options\":[]},{\"id\":568,\"quantity\":1,\"options\":[]},{\"id\":301,\"quantity\":1,\"options\":[]}]'");
        service.use(p,"hello");assertFalse(p.haveTennisSpaceShip);assertNull(p.mabuEgg);
        assertEquals(1,p.inventory.itemsBag.size());assertEquals(0,number("SELECT COUNT(*) FROM gift_code_histories"));
        assertEquals(100,p.inventory.gem);
    }

}
