package nro.models.kigui;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import nro.manager.KiGuiManager;
import nro.models.item.*;
import nro.models.player.*;
import nro.server.Manager;
import nro.server.io.Message;
import nro.services.ItemService;
import org.junit.*;
import static org.junit.Assert.*;

public class KiGuiRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private long nextPlayer;
    private TestShop shop;
    private static class TestShop extends KiGuiShop {
        int saves; boolean fail; String database;
        @Override void persist(Player player, KiGuiItem before, KiGuiItem after) throws SQLException {
            saves++;
            if(fail) throw new SQLException("Synthetic consignment save failure");
            if(database!=null) try(var con=DriverManager.getConnection(database)) {
                KiGuiManager.getInstance().saveChange(con,player,before,after);
            }
        }
    }
    private static class TestPlayer extends Player {
        final List<byte[]> shops=new ArrayList<>(),pages=new ArrayList<>();
        @Override public int version() { return 238; }
        @Override public boolean isAdmin() { return false; }
        @Override public void sendMessage(Message message) {
            if(message.command==-44) shops.add(message.getData().clone());
            if(message.command==-100) pages.add(message.getData().clone());
        }
    }
    @Before public void setup() {
        templates=new ArrayList<>(Manager.ITEM_TEMPLATES);options=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.clear();
        for(int id=0;id<3200;id++) {
            ItemTemplate item=new ItemTemplate();item.id=(short)id;item.type=27;item.gender=3;item.name="fixture"+id;item.description="";
            Manager.ITEM_TEMPLATES.add(item);
        }
        for(int id=0;id<300;id++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id,"#",0));
        shop=new TestShop();
    }
    @After public void cleanup() {
        Manager.ITEM_TEMPLATES.clear();Manager.ITEM_TEMPLATES.addAll(templates);
        Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(options);
    }
    private TestPlayer player() {
        TestPlayer p=new TestPlayer();p.id=++nextPlayer;p.name="account"+p.id;p.loaded=true;
        p.inventory.gem=p.inventory.ruby=1000;
        p.nPoint=new NPoint(p) { @Override public void refreshEquipmentBonuses() { } };
        for(int i=0;i<8;i++)p.inventory.itemsBag.add(new Item());
        return p;
    }
    private Item item(int id,int quantity,int... pairs) {
        Item item=ItemService.gI().createNewItem((short)id,quantity);
        for(int i=0;i<pairs.length;i+=2)item.itemOptions.add(new ItemOption(pairs[i],pairs[i+1]));return item;
    }
    private long count(Player p,int id) {
        return p.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.getId()==id).mapToLong(i->i.quantity).sum();
    }
    private void request(Player player,int action,int id,int currency,int price,int quantity) throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
        out.writeByte(action);out.writeShort(id);
        if(action==0||action==3) {out.writeByte(currency);out.writeInt(price);}
        if(action==0)out.writeInt(quantity);
        shop.handler(player,new Message((byte)-100,bytes.toByteArray()));
    }
    private void consign(Player player,int slot,int currency,int price,int quantity) throws Exception {
        shop.show(player);request(player,0,selectionHandle((TestPlayer)player,slot),currency,price,quantity);
    }
    private short selectionHandle(TestPlayer player,int slot) throws Exception {
        byte[] packet=player.shops.get(player.shops.size()-1);
        var input=new DataInputStream(new ByteArrayInputStream(packet));input.readByte();int tabs=input.readByte();
        int wanted=player.inventory.itemsBag.get(slot).getId();short selected=Short.MIN_VALUE;
        for(int tab=0;tab<tabs;tab++) {
            input.readUTF();input.readByte();int count=input.readUnsignedByte();
            for(int i=0;i<count;i++) {
                int template=input.readShort();short handle=input.readShort();
                input.readInt();input.readInt();input.readByte();input.readInt();input.readByte();
                int options=input.readUnsignedByte();for(int option=0;option<options;option++){input.readShort();input.readShort();}
                input.readByte();input.readByte();input.readUTF();
                if(tab==4&&handle<0&&template==wanted)selected=handle;
            }
        }
        return selected;
    }
    private KiGuiItem listing(Player owner,int id,int template,int quantity,int currency,int price) {
        KiGuiItem item=ItemService.gI().convertToConsignmentItem(item(template,quantity));
        item.setConsignID(id);item.setConsignorID(owner.id);item.setConsignName(owner.name);item.setTab((byte)2);
        item.setPriceGold(currency==0?price:-1);item.setPriceGem(currency==1?price:-1);item.setTimeConsign(System.currentTimeMillis());
        shop.addItem(item);return item;
    }

    @Test public void postingRequiresAnOwnedFeeAndExactPositiveQuantity() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,item(100,5));
        consign(p,0,0,10,2);assertTrue(shop.getList().isEmpty());assertEquals(5,count(p,100));
        p.inventory.itemsBag.set(1,item(457,3));
        for(int quantity:new int[]{-1,0,6,100})consign(p,0,0,10,quantity);
        assertTrue(shop.getList().isEmpty());assertEquals(3,count(p,457));assertEquals(0,shop.saves);
    }
    @Test public void postingChargesOneFeeKeepsExpiryAndUsesASeparateListingClock() throws Exception {
        Player p=player();Item source=item(100,5,93,7,87,0);source.createTime=System.currentTimeMillis()-86_400_000L;
        p.inventory.itemsBag.set(0,source);p.inventory.itemsBag.set(1,item(457,2));consign(p,0,1,50,2);
        KiGuiItem listed=shop.getList().get(0);assertEquals(2,listed.quantity);assertEquals(source.createTime,listed.createTime);
        assertTrue(listed.getTimeConsign()>listed.createTime);assertEquals(3,count(p,100));assertEquals(1,count(p,457));
        assertEquals(50,listed.getPriceGem());assertEquals(-1,listed.getPriceGold());
    }
    @Test public void staleOrUnshownBagHandlesCannotConsignAnotherItem() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,item(100,2));p.inventory.itemsBag.set(1,item(457,2));
        request(p,0,-1,0,10,1);assertEquals(0,shop.saves);
        shop.show(p);p.inventory.itemsBag.set(0,item(101,2));request(p,0,-1,0,10,1);
        assertEquals(0,shop.saves);assertEquals(2,count(p,101));assertEquals(2,count(p,457));
    }
    @Test public void duplicatePostingPacketCannotSpendTheSameSelectionTwice() throws Exception {
        Player p=player();p.inventory.itemsBag.set(0,item(100,5));p.inventory.itemsBag.set(1,item(457,3));
        shop.show(p);request(p,0,-1,0,10,2);request(p,0,-1,0,10,2);
        assertEquals(1,shop.getList().size());assertEquals(3,count(p,100));assertEquals(2,count(p,457));
    }
    @Test public void restrictionAndCurrencyChecksAreEnforcedOnPostingPackets() throws Exception {
        for(int[] test:new int[][]{{457,0,0},{100,30,0},{100,86,1},{100,87,0},{100,0,9}}) {
            Player p=player();p.inventory.itemsBag.set(0,item(test[0],2,test[1],0));p.inventory.itemsBag.set(1,item(457,5));
            consign(p,0,test[2],10,1);
        }
        assertTrue(shop.getList().isEmpty());assertEquals(0,shop.saves);
        Player p=player();p.inventory.itemsBag.set(0,item(100,2,30,0,87,0));p.inventory.itemsBag.set(1,item(457,2));
        consign(p,0,1,10,1);assertEquals(1,shop.getList().size());
    }
    @Test public void costumesRequireTheEventMarketAndMarkedEquipmentRemainsAllowed() throws Exception {
        Manager.ITEM_TEMPLATES.get(101).type=5;
        Player p=player();p.inventory.itemsBag.set(0,item(101,1,87,0));p.inventory.itemsBag.set(1,item(457,3));
        consign(p,0,1,10,1);assertEquals(0,shop.saves);assertEquals(1,count(p,101));
        p.isShopKiGuiSuKien=true;consign(p,0,1,10,1);assertEquals(1,shop.saves);assertTrue(shop.getList().get(0).isSuKien());
        Manager.ITEM_TEMPLATES.get(102).type=0;
        assertTrue(item(102,1,86,0).canConsign());
        for(int type:new int[]{11,21,23,24}) {Manager.ITEM_TEMPLATES.get(103).type=(byte)type;assertFalse(item(103,1,86,0).canConsign());}
    }
    @Test public void postingFailureRestoresOriginalObjectsAndFee() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic consignment save failure")) {
        Player p=player();Item source=item(100,5),fee=item(457,2);p.inventory.itemsBag.set(0,source);p.inventory.itemsBag.set(1,fee);
        List<Item> original=p.inventory.itemsBag;shop.fail=true;consign(p,0,0,10,2);
        assertSame(original,p.inventory.itemsBag);assertSame(source,p.inventory.itemsBag.get(0));assertSame(fee,p.inventory.itemsBag.get(1));
        assertEquals(5,source.quantity);assertEquals(2,fee.quantity);assertTrue(shop.getList().isEmpty());

        }
    }
    @Test public void purchaseRejectsForgedPriceCurrencyAndSelfPurchase() {
        Player owner=player(),buyer=player();listing(owner,55,100,3,0,20);buyer.inventory.itemsBag.set(0,item(457,100));
        for(int price:new int[]{-1,0,1,19,21})shop.buy(buyer,(short)55,(byte)0,price);
        shop.buy(buyer,(short)55,(byte)1,20);shop.buy(buyer,(short)55,(byte)5,20);shop.buy(owner,(short)55,(byte)0,20);
        assertEquals(0,shop.saves);assertEquals(100,count(buyer,457));assertEquals(0,count(buyer,100));
    }
    @Test public void uniqueListingIdBuysTheChosenVariantAndKeepsSellerEntitlement() {
        Player owner=player(),buyer=player();KiGuiItem first=listing(owner,11,100,2,0,20),second=listing(owner,12,100,3,0,5);
        second.itemOptions.add(new ItemOption(50,10));buyer.inventory.itemsBag.set(0,item(457,10));
        shop.buy(buyer,(short)12,(byte)0,5);
        assertEquals(0,first.getSold());assertEquals(3,count(buyer,100));assertEquals(5,count(buyer,457));
        KiGuiItem sold=shop.findItemConsign(owner.id,(short)12);assertEquals(1,sold.getSold());assertEquals(3,sold.quantity);
        assertEquals(10,buyer.inventory.itemsBag.stream().filter(i->i.isNotNullItem()&&i.getId()==100).findFirst().orElseThrow().itemOptions.get(0).param);
    }
    @Test public void gemPurchaseAndClaimUseActualGemsAndChargeThePostingFeeOnlyOnce() {
        Player owner=player(),buyer=player();listing(owner,10,100,2,1,125);
        shop.buy(buyer,(short)10,(byte)1,125);assertEquals(875,buyer.inventory.gem);assertEquals(1000,buyer.inventory.ruby);
        shop.getMoney(owner,(short)10);shop.getMoney(owner,(short)10);assertEquals(1125,owner.inventory.gem);
        assertTrue(shop.getList().isEmpty());assertEquals(2,shop.saves);
    }
    @Test public void paymentCanUseMultipleStacksAndTheFreedSlot() {
        Player owner=player(),buyer=player();listing(owner,10,100,2,0,5);
        buyer.inventory.itemsBag=new ArrayList<>(List.of(item(457,2),item(457,3)));
        shop.buy(buyer,(short)10,(byte)0,5);assertEquals(0,count(buyer,457));assertEquals(2,count(buyer,100));
    }
    @Test public void fullBagOrMissingFundsNeverSpendOrMarkTheListingSold() {
        Player owner=player(),buyer=player();listing(owner,10,100,2,0,5);
        buyer.inventory.itemsBag=new ArrayList<>(List.of(item(457,10)));
        shop.buy(buyer,(short)10,(byte)0,5);assertEquals(10,count(buyer,457));assertEquals(0,shop.saves);
        buyer.inventory.itemsBag=new ArrayList<>(List.of(new Item()));shop.buy(buyer,(short)10,(byte)0,5);
        assertEquals(0,shop.saves);assertEquals(0,shop.findItemConsign(owner.id,(short)10).getSold());
    }
    @Test public void cancelWithFullBagKeepsTheListingAndCanBeRetried() throws Exception {
        Player owner=player();listing(owner,10,100,2,0,5);owner.inventory.itemsBag=new ArrayList<>(List.of(item(101,1)));
        request(owner,1,10,0,0,0);assertEquals(1,shop.getList().size());assertEquals(0,shop.saves);
        owner.inventory.itemsBag.set(0,new Item());request(owner,1,10,0,0,0);request(owner,1,10,0,0,0);
        assertEquals(2,count(owner,100));assertTrue(shop.getList().isEmpty());assertEquals(1,shop.saves);
    }
    @Test public void claimingGoldWithFullBagOrGemOverflowKeepsTheEntitlement() {
        Player owner=player();KiGuiItem gold=listing(owner,10,100,2,0,5);gold.setSold(1);
        owner.inventory.itemsBag=new ArrayList<>(List.of(item(101,1)));shop.getMoney(owner,(short)10);
        assertEquals(1,shop.getList().size());owner.inventory.itemsBag.set(0,new Item());shop.getMoney(owner,(short)10);
        assertEquals(5,count(owner,457));assertTrue(shop.getList().isEmpty());
        KiGuiItem gems=listing(owner,11,100,1,1,5);gems.setSold(1);owner.inventory.gem=Integer.MAX_VALUE;
        shop.getMoney(owner,(short)11);assertEquals(Integer.MAX_VALUE,owner.inventory.gem);assertEquals(1,shop.getList().size());
    }
    @Test public void purchaseSaveFailureRestoresMoneyAndListing() {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic consignment save failure")) {
        Player owner=player(),buyer=player();listing(owner,10,100,2,1,5);shop.fail=true;shop.buy(buyer,(short)10,(byte)1,5);
        assertEquals(1000,buyer.inventory.gem);assertEquals(0,count(buyer,100));assertEquals(0,shop.findItemConsign(owner.id,(short)10).getSold());

        }
    }
    @Test public void cancelAndClaimSaveFailuresRetainBothEscrows() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Synthetic consignment save failure")) {
        Player owner=player();KiGuiItem item=listing(owner,10,100,2,0,5);shop.fail=true;
        request(owner,1,10,0,0,0);assertEquals(0,count(owner,100));assertEquals(1,shop.getList().size());
        item.setSold(1);shop.getMoney(owner,(short)10);assertEquals(0,count(owner,457));assertEquals(1,shop.getList().size());

        }
    }
    @Test public void parallelBuyersCanPurchaseTheSameListingOnlyOnce() throws Exception {
        Player owner=player(),a=player(),b=player();listing(owner,10,100,2,1,5);
        var executor=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try {
            var first=executor.submit(()->{start.await();shop.buy(a,(short)10,(byte)1,5);return null;});
            var second=executor.submit(()->{start.await();shop.buy(b,(short)10,(byte)1,5);return null;});
            start.countDown();first.get(5,TimeUnit.SECONDS);second.get(5,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        assertEquals(2,count(a,100)+count(b,100));assertEquals(1995,a.inventory.gem+b.inventory.gem);assertEquals(1,shop.saves);
    }
    @Test public void buyingAndCancellingTheSameListingCannotBothReceiveTheItem() throws Exception {
        Player owner=player(),buyer=player();listing(owner,10,100,2,1,5);
        var executor=Executors.newFixedThreadPool(2);CountDownLatch start=new CountDownLatch(1);
        try {
            var purchase=executor.submit(()->{start.await();shop.buy(buyer,(short)10,(byte)1,5);return null;});
            var cancel=executor.submit(()->{start.await();request(owner,1,10,0,0,0);return null;});
            start.countDown();purchase.get(5,TimeUnit.SECONDS);cancel.get(5,TimeUnit.SECONDS);
        } finally {executor.shutdownNow();}
        assertEquals(2,count(owner,100)+count(buyer,100));assertEquals(1,shop.saves);
        assertEquals(count(buyer,100)==2?995:1000,buyer.inventory.gem);
    }
    @Test public void marketModesAndOwnershipCannotBeBypassedByPackets() throws Exception {
        Player owner=player(),outsider=player();KiGuiItem item=listing(owner,10,100,2,1,5);item.setSuKien(true);
        shop.buy(outsider,(short)10,(byte)1,5);request(owner,1,10,0,0,0);item.setSold(1);shop.getMoney(owner,(short)10);
        outsider.isShopKiGuiSuKien=true;shop.getMoney(outsider,(short)10);request(outsider,1,10,0,0,0);
        assertEquals(0,shop.saves);assertEquals(1,shop.getList().size());
    }
    @Test public void expiredItemsCannotBePostedOrPurchasedAndDoNotHaveTheirClockReset() throws Exception {
        Player owner=player(),buyer=player();Item expired=item(100,2,93,1);expired.createTime=1;
        owner.inventory.itemsBag.set(0,expired);owner.inventory.itemsBag.set(1,item(457,1));consign(owner,0,0,5,1);
        KiGuiItem listing=listing(owner,10,100,2,1,5);listing.itemOptions.add(new ItemOption(93,1));listing.createTime=1;
        shop.buy(buyer,(short)10,(byte)1,5);assertEquals(0,shop.saves);assertEquals(1000,buyer.inventory.gem);
    }

    private void readItem(DataInputStream in,boolean next) throws IOException {
        in.readShort();in.readShort();in.readInt();in.readInt();in.readByte();in.readInt();in.readByte();
        int options=in.readUnsignedByte();for(int i=0;i<options;i++){in.readShort();in.readShort();}
        if(!next)in.readByte();in.readByte();if(!next)in.readUTF();
    }
    @Test public void paginationHasPerTabCeilingCountsAndACompletePagePacket() throws Exception {
        Player owner=player();TestPlayer buyer=player();for(int i=0;i<21;i++)listing(owner,i,100,1,1,5);
        shop.show(buyer);var in=new DataInputStream(new ByteArrayInputStream(buyer.shops.get(0)));
        assertEquals(2,in.readByte());assertEquals(5,in.readByte());
        for(int tab=0;tab<5;tab++) {
            in.readUTF();assertEquals(tab==2?2:1,in.readUnsignedByte());int n=in.readUnsignedByte();assertEquals(tab==2?20:0,n);
            for(int i=0;i<n;i++)readItem(in,false);
        }
        assertEquals(0,in.available());shop.nextPage(buyer,(byte)2,1);
        in=new DataInputStream(new ByteArrayInputStream(buyer.pages.get(0)));
        assertEquals(2,in.readByte());assertEquals(2,in.readByte());assertEquals(1,in.readByte());assertEquals(1,in.readUnsignedByte());
        readItem(in,true);assertEquals(0,in.available());
        shop.nextPage(buyer,(byte)2,-1);shop.nextPage(buyer,(byte)2,2);shop.nextPage(buyer,(byte)-1,0);
        assertEquals(1,buyer.pages.size());
    }
    @Test public void upTopRechecksDeletedListingAndCannotChargeTwice() throws Exception {
        Player owner=player();listing(owner,10,100,2,1,5);request(owner,5,10,0,0,0);
        var confirmation=owner.getConfirmDialog();confirmation.run();confirmation.run();assertEquals(950,owner.inventory.ruby);
        request(owner,5,10,0,0,0);var stale=owner.getConfirmDialog();request(owner,1,10,0,0,0);stale.run();
        assertEquals(950,owner.inventory.ruby);
    }
    @Test public void protectionBlocksEveryMutation() throws Exception {
        Player owner=player(),buyer=player();listing(owner,10,100,2,1,5);owner.isUseMaBaoVe=buyer.isUseMaBaoVe=true;
        shop.buy(buyer,(short)10,(byte)1,5);request(owner,1,10,0,0,0);shop.getMoney(owner,(short)10);
        assertEquals(0,shop.saves);assertEquals(1000,buyer.inventory.gem);assertEquals(1,shop.getList().size());
    }

    private void database(String name) throws Exception {
        shop.database="jdbc:h2:mem:"+name+";MODE=MySQL;DB_CLOSE_DELAY=-1";
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {
            sql.execute("CREATE TABLE player(id INT PRIMARY KEY,items_bag VARCHAR,data_inventory VARCHAR)");
            sql.execute("INSERT INTO player VALUES(1,'original','original'),(2,'original','original')");
            sql.execute("CREATE TABLE consignment_shop(id INT PRIMARY KEY,consignor_id BIGINT,tab INT,item_id INT,gold INT,gem INT,quantity INT,"
                    +"item_options VARCHAR,up_top BOOLEAN,sold INT,time_consign BIGINT,consignor_name VARCHAR,su_kien BOOLEAN)");
            sql.execute(Files.readString(Path.of("../db/migrations/V46__preserve_consignment_item_creation_time.sql")).replaceAll("(?m)^--.*$", ""));
        }
    }
    @Test public void postingBuyingAndClaimingAreDurableTransactions() throws Exception {
        database("consignment_success");Player seller=player(),buyer=player();
        Item source=item(100,5,93,7);source.createTime=System.currentTimeMillis()-1000;
        seller.inventory.itemsBag.set(0,source);seller.inventory.itemsBag.set(1,item(457,2));consign(seller,0,1,25,2);
        short id=(short)shop.getList().get(0).getConsignID();shop.buy(buyer,id,(byte)1,25);
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {
            try(var rows=sql.executeQuery("SELECT sold,quantity,item_create_time FROM consignment_shop")) {
                assertTrue(rows.next());assertEquals(1,rows.getInt(1));assertEquals(2,rows.getInt(2));assertEquals(source.createTime,rows.getLong(3));
            }
            try(var rows=sql.executeQuery("SELECT data_inventory FROM player WHERE id=2")) {assertTrue(rows.next());assertTrue(rows.getString(1).startsWith("[0,975,"));}
        }
        shop.getMoney(seller,id);
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM consignment_shop")) {assertTrue(rows.next());assertEquals(0,rows.getInt(1));}
            try(var rows=sql.executeQuery("SELECT data_inventory FROM player WHERE id=1")) {assertTrue(rows.next());assertTrue(rows.getString(1).startsWith("[0,1025,"));}
        }
    }
    @Test public void missingPlayerRowRollsBackListingAndInventoryTogether() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing trade participant 1")) {
        database("consignment_rollback");Player seller=player();seller.inventory.itemsBag.set(0,item(100,5));seller.inventory.itemsBag.set(1,item(457,2));
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {sql.execute("DELETE FROM player WHERE id=1");}
        consign(seller,0,0,25,2);assertEquals(5,count(seller,100));assertEquals(2,count(seller,457));assertTrue(shop.getList().isEmpty());
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement();var rows=sql.executeQuery("SELECT COUNT(*) FROM consignment_shop")) {
            assertTrue(rows.next());assertEquals(0,rows.getInt(1));
        }

        }
    }
    @Test public void failedBuyAndFailedClaimRollBackTheListingStateInTheDatabase() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing trade participant 2", "Missing trade participant 1")) {
        database("consignment_failed_settlement");Player owner=player(),buyer=player();
        owner.inventory.itemsBag.set(0,item(100,3));owner.inventory.itemsBag.set(1,item(457,2));consign(owner,0,1,25,2);
        short id=(short)shop.getList().get(0).getConsignID();
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {sql.execute("DELETE FROM player WHERE id=2");}
        shop.buy(buyer,id,(byte)1,25);assertEquals(1000,buyer.inventory.gem);assertEquals(0,count(buyer,100));
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement();var row=sql.executeQuery("SELECT sold FROM consignment_shop")) {
            assertTrue(row.next());assertEquals(0,row.getInt(1));
        }
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {sql.execute("INSERT INTO player VALUES(2,'original','original')");}
        shop.buy(buyer,id,(byte)1,25);assertEquals(975,buyer.inventory.gem);
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement()) {sql.execute("DELETE FROM player WHERE id=1");}
        shop.getMoney(owner,id);assertEquals(1000,owner.inventory.gem);assertEquals(1,shop.getList().size());
        try(var con=DriverManager.getConnection(shop.database);var sql=con.createStatement();var row=sql.executeQuery("SELECT sold FROM consignment_shop")) {
            assertTrue(row.next());assertEquals(1,row.getInt(1));
        }

        }
    }
    @Test public void reloadKeepsStableListingIdsOptionsExpiryAndSoldEntitlements() throws Exception {
        database("consignment_reload");Player owner=player(),buyer=player();
        Item source=item(100,3,93,7,50,10);source.createTime=System.currentTimeMillis()-86_400_000L;
        owner.inventory.itemsBag.set(0,source);owner.inventory.itemsBag.set(1,item(457,3));consign(owner,0,1,25,2);
        short id=(short)shop.getList().get(0).getConsignID();shop.buy(buyer,id,(byte)1,25);
        TestShop restored=new TestShop();restored.database=shop.database;
        try(var con=DriverManager.getConnection(shop.database)) {KiGuiManager.getInstance().load(con,restored);}
        KiGuiItem loaded=restored.findItemConsign(owner.id,id);assertNotNull(loaded);assertEquals(1,loaded.getSold());
        assertEquals(2,loaded.quantity);assertEquals(source.createTime,loaded.createTime);assertEquals(2,loaded.itemOptions.size());
        restored.buy(buyer,id,(byte)1,25);assertEquals(975,buyer.inventory.gem);restored.getMoney(owner,id);
        assertEquals(1025,owner.inventory.gem);assertTrue(restored.getList().isEmpty());
    }
    @Test public void oldClientPostingAndShopQuantitiesUseOneByte() throws Exception {
        Player p=new TestPlayer(){@Override public int version(){return 221;}};p.id=++nextPlayer;p.name="old";p.loaded=true;
        for(int i=0;i<3;i++)p.inventory.itemsBag.add(new Item());
        p.inventory.itemsBag.set(0,item(100,99));p.inventory.itemsBag.set(1,item(457,2));shop.show(p);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
        out.writeByte(0);out.writeShort(-1);out.writeByte(0);out.writeInt(5);out.writeByte(99);
        shop.handler(p,new Message((byte)-100,bytes.toByteArray()));
        assertEquals(1,shop.getList().size());assertEquals(99,shop.getList().get(0).quantity);assertEquals(0,count(p,100));
    }
}
