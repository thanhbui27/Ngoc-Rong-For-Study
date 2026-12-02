package nro.jdbc.daos;

import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import nro.models.intrinsic.Intrinsic;
import nro.models.item.*;
import nro.models.npc.specialnpc.MagicTree;
import nro.models.player.*;
import nro.models.task.*;
import nro.server.Manager;
import nro.server.io.Session;
import org.junit.*;
import static org.junit.Assert.*;

/** Full character serialization against an isolated database; never connects to the game database. */
public class PlayerSaveRegressionTest extends nro.support.ItemTestCase {
    private Connection database;
    private Player player;
    private List<ItemOptionTemplate> options;
    @Before public void setup() throws Exception {
        options=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        Manager.ITEM_OPTION_TEMPLATES.clear();for(int id=0;id<300;id++)Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id,"#",0));
        database=DriverManager.getConnection("jdbc:h2:mem:save_"+UUID.randomUUID()+";MODE=MySQL");
        player=new Player();player.id=1;player.name="fixture";player.loaded=true;player.firstTimeLogin=new java.util.Date();player.setRewardLimit(new byte[1]);
        player.magicTree=new MagicTree(player,(byte)1,(byte)0,0,false,0);player.playerIntrinsic.intrinsic=new Intrinsic();
        player.setCollectionBook(new nro.card.CollectionBook(player));player.getCollectionBook().setCards(new ArrayList<>());
        player.playerTask.taskMain=new TaskMain();player.playerTask.taskMain.subTasks.add(new SubTaskMain());
        player.nPoint.hp=100;player.nPoint.power=10000;player.inventory.gold=12345;player.inventory.gem=123;player.inventory.ruby=456;
        player.mapIdBeforeLogout=21;
        Session session=allocate(Session.class);session.userId=7;player.setSession(session);
        // Match the public player schema while leaving optional gameplay data empty.
        String columns="head,have_tennis_space_ship,clan_id_sv"+Manager.SERVER+",data_inventory,data_location,data_point,data_magic_tree,"
                +"items_body,items_bag,items_box,items_box_lucky_round,friends,enemies,data_intrinsic,data_item_time,data_task,data_mabu_egg,"
                +"pet_info,pet_point,pet_body,pet_skill,power,pet_power,data_black_ball,data_side_task,data_charm,skills,skills_shortcut,"
                +"thoi_vang,1sao,2sao,3sao,collection_book,event_point,firstTimeLogin,challenge,sk_tet,buy_limit,moc_nap,achivements,reward_limit,"
                +"dhtime,dhtime2,dhtime3,dhtime4,dhtime5,killWhis,MaBaoVe,levelKillWhis,timeKillWhis,checkNhanQua";
        try(var s=database.createStatement()) {
            StringBuilder create=new StringBuilder("CREATE TABLE player(id INT PRIMARY KEY");
            for(String column:columns.split(","))create.append(",`").append(column).append("` VARCHAR");
            s.execute(create.append(')').toString());s.execute("INSERT INTO player(id,data_inventory) VALUES(1,'original')");
            s.execute("CREATE TABLE account(id INT PRIMARY KEY,last_time_logout TIMESTAMP)");
            s.execute("INSERT INTO account(id,last_time_logout) VALUES(7,'2000-01-01 00:00:00')");
        }
    }
    @After public void cleanup() throws Exception {database.close();Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(options);}
    @SuppressWarnings("unchecked") private static <T>T allocate(Class<T> type) throws Exception {
        var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);
        return (T)((sun.misc.Unsafe)field.get(null)).allocateInstance(type);
    }
    private String value(String sql) throws Exception {try(var s=database.createStatement();var r=s.executeQuery(sql)){assertTrue(r.next());return r.getString(1);}}
    @Test public void serializationFailureMustNotBeReportedAsSuccess() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("magicTree")) {
        player.magicTree=null;
        assertFalse(PlayerDAO.updatePlayer(player,database));assertFalse(player.isSaving());
        assertEquals("original",value("SELECT data_inventory FROM player"));

        }
    }
    @Test public void sqlFailureMustNotBeReportedAsSuccess() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("data_task")) {
        try(var s=database.createStatement()){s.execute("ALTER TABLE player DROP COLUMN data_task");}
        assertFalse(PlayerDAO.updatePlayer(player,database));assertFalse(player.isSaving());

        }
    }
    @Test public void missingPlayerRowMustNotCountAsASave() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing player 1")) {
        try(var s=database.createStatement()){s.execute("DELETE FROM player");}
        assertFalse(PlayerDAO.updatePlayer(player,database));

        }
    }
    @Test public void successfulSavePersistsMoneyAndCanBeReadBack() throws Exception {
        assertTrue(PlayerDAO.updatePlayer(player,database));
        assertEquals("[12345,123,456,0]",value("SELECT data_inventory FROM player"));assertFalse(player.isSaving());
        assertTrue(value("SELECT last_time_logout FROM account").startsWith("2000-01-01"));
    }
    @Test public void unloadedOrDisposedCharactersMustNotBeReportedAsSaved() throws Exception {
        player.loaded=false;assertFalse(PlayerDAO.updatePlayer(player,database));player.loaded=true;player.dispose();assertFalse(PlayerDAO.updatePlayer(player,database));
    }
    @Test public void logoutAndCharacterSaveCommitTogether() throws Exception {
        assertTrue(PlayerDAO.updatePlayer(player,database,true));assertEquals("[12345,123,456,0]",value("SELECT data_inventory FROM player"));
        assertFalse(value("SELECT last_time_logout FROM account").startsWith("2000-01-01"));assertTrue(database.getAutoCommit());
    }
    @Test public void failedLogoutWriteRollsBackTheCharacterSaveAsWell() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing logout account")) {
        try(var s=database.createStatement()){s.execute("DELETE FROM account");}
        assertFalse(PlayerDAO.updatePlayer(player,database,true));assertEquals("original",value("SELECT data_inventory FROM player"));assertTrue(database.getAutoCommit());

        }
    }
    @Test public void autosaveNeverUnlocksAnOnlineAccount() throws Exception {
        assertTrue(PlayerDAO.updatePlayer(player,database,false));assertTrue(value("SELECT last_time_logout FROM account").startsWith("2000-01-01"));
    }
    @Test public void externalTransactionIsNotCommittedByCharacterSave() throws Exception {
        database.setAutoCommit(false);assertTrue(PlayerDAO.updatePlayer(player,database,true));database.rollback();
        assertEquals("original",value("SELECT data_inventory FROM player"));assertTrue(value("SELECT last_time_logout FROM account").startsWith("2000-01-01"));assertFalse(database.getAutoCommit());
    }
    @Test public void externalTransactionFailureRollsBackOnlyToTheSaveCheckpoint() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("Missing logout account")) {
        database.setAutoCommit(false);try(var s=database.createStatement()){s.execute("DELETE FROM account");}
        assertFalse(PlayerDAO.updatePlayer(player,database,true));database.commit();assertEquals("original",value("SELECT data_inventory FROM player"));
        try(var s=database.createStatement();var r=s.executeQuery("SELECT COUNT(*) FROM account")){r.next();assertEquals(0,r.getInt(1));}

        }
    }
    private void pendingRuby(int amount) throws Exception {
        // Optional legacy top-up schema; the shipped account table has no ruby column.
        try(var s=database.createStatement()) { s.execute("ALTER TABLE account ADD COLUMN ruby INT DEFAULT 0"); s.execute("UPDATE account SET ruby="+amount); }
        player.getSession().ruby=amount; database.setAutoCommit(false);
    }
    @Test public void loginRubyIsDebitedAndCreditedInTheSameTransaction() throws Exception {
        pendingRuby(100);player.loaded=false;Session session=player.getSession();session.ruby=999;
        assertEquals(100,PlayerDAO.transferLoginRuby(database,player,session));database.commit();
        assertEquals(556,player.inventory.ruby);assertEquals("0",value("SELECT ruby FROM account"));
        assertEquals("[12345,123,556,0]",value("SELECT data_inventory FROM player"));assertEquals(0,session.ruby);
        assertEquals(0,PlayerDAO.transferLoginRuby(database,player,session));assertEquals(556,player.inventory.ruby);
    }
    @Test public void rollbackAfterLoginCreditLeavesTheAccountCreditAvailable() throws Exception {
        pendingRuby(100);PlayerDAO.transferLoginRuby(database,player,player.getSession());database.rollback();
        assertEquals("100",value("SELECT ruby FROM account"));assertEquals("original",value("SELECT data_inventory FROM player"));
    }
    @Test public void loginCreditPlayerWriteFailureKeepsCurrencyAndAchievementUnchanged() throws Exception {
        pendingRuby(100);var achievement=new Achivement();achievement.setId(nro.consts.ConstAchive.LAN_DAU_NAP_NGOC);achievement.setMaxCount(150);achievement.count=100;player.playerTask.achivements.add(achievement);
        try(var s=database.createStatement()){s.execute("ALTER TABLE player DROP COLUMN achivements");}
        assertThrows(SQLException.class,()->PlayerDAO.transferLoginRuby(database,player,player.getSession()));database.commit();
        assertEquals(456,player.inventory.ruby);assertEquals(100,achievement.count);assertFalse(achievement.isFinish());
        assertEquals("100",value("SELECT ruby FROM account"));assertEquals("original",value("SELECT data_inventory FROM player"));
    }
    @Test public void loginCreditOverflowDoesNotConsumeThePendingCredit() throws Exception {
        pendingRuby(100);player.inventory.ruby=Integer.MAX_VALUE;
        assertThrows(SQLException.class,()->PlayerDAO.transferLoginRuby(database,player,player.getSession()));database.commit();
        assertEquals(Integer.MAX_VALUE,player.inventory.ruby);assertEquals("100",value("SELECT ruby FROM account"));
    }
    @Test public void saveServicePropagatesSqlFailureInsteadOfReportingSuccess() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("data_task")) {
        String url=database.getMetaData().getURL();var service=new nro.services.PlayerService(){@Override protected Connection openSaveConnection() throws SQLException{return DriverManager.getConnection(url);}};
        try(var s=database.createStatement()){s.execute("ALTER TABLE player DROP COLUMN data_task");}
        assertFalse(service.savePlayer(player));assertEquals("original",value("SELECT data_inventory FROM player"));

        }
    }
    @Test public void fullSaveKeepsBagBoxBindingAndItemExpiryTogether() throws Exception {
        Item gear=new Item();gear.template=new ItemTemplate();gear.template.id=100;gear.quantity=1;gear.createTime=123456789;
        gear.itemOptions.add(new ItemOption(30,1));gear.itemOptions.add(new ItemOption(93,7));
        player.inventory.itemsBag.add(gear);player.inventory.itemsBox.add(nro.services.ItemService.gI().copyItem(gear));
        assertTrue(PlayerDAO.updatePlayer(player,database));
        for(String column:List.of("items_bag","items_box")) {
            var saved=new org.json.JSONArray(value("SELECT "+column+" FROM player")).getJSONObject(0);
            assertEquals(100,saved.getInt("temp_id"));assertEquals(1,saved.getInt("quantity"));assertEquals(123456789,saved.getLong("create_time"));
            assertEquals(30,saved.getJSONArray("option").getJSONArray(0).getInt(0));assertEquals(7,saved.getJSONArray("option").getJSONArray(1).getInt(1));
        }
    }
    @Test public void onlineSaveUsesTheCurrentMapAndLogoutKeepsItsLastRecordedMap() throws Exception {
        var map=new nro.models.map.Map(0,"fixture",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        player.zone=map.zones.get(0);player.mapIdBeforeLogout=21;
        assertTrue(PlayerDAO.updatePlayer(player,database));assertEquals(0,new org.json.JSONArray(value("SELECT data_location FROM player")).getInt(2));
        player.beforeDispose=true;player.zone=null;assertTrue(PlayerDAO.updatePlayer(player,database,true));
        assertEquals(21,new org.json.JSONArray(value("SELECT data_location FROM player")).getInt(2));
    }

    @Test public void saveBetweenLeavingAndJoiningMapsKeepsTheLastActualMap() throws Exception {
        var vegeta=new nro.models.map.Map(19,"Vegeta",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        player.zone=vegeta.zones.get(0);player.zone.addPlayer(player);player.mapIdBeforeLogout=46;
        player.location.x=876;player.location.y=360;
        nro.services.MapService.gI().exitMap(player);assertNull(player.zone);
        assertTrue(PlayerDAO.updatePlayer(player,database));
        var saved=new org.json.JSONArray(value("SELECT data_location FROM player"));
        assertEquals(19,saved.getInt(2));assertEquals(876,saved.getInt(0));assertEquals(360,saved.getInt(1));
    }

    @Test public void disconnectAfterLeavingKarinPersistsVegetaAndLatestCharacterData() throws Exception {
        var karin=new nro.models.map.Map(46,"Karin",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,true,256,new ArrayList<>(),new ArrayList<>());
        var vegeta=new nro.models.map.Map(19,"Vegeta",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        player.zone=karin.zones.get(0);player.zone.addPlayer(player);
        assertTrue(PlayerDAO.updatePlayer(player,database));
        nro.services.MapService.gI().goToMap(player,vegeta.zones.get(0));
        player.location.x=876;player.location.y=360;
        player.inventory.gold=54321;player.playerTask.taskMain.id=10;player.playerTask.taskMain.index=1;
        player.playerTask.taskMain.subTasks.add(new SubTaskMain());
        var singleton=nro.services.PlayerService.class.getDeclaredField("i");singleton.setAccessible(true);
        Object original=singleton.get(null);String url=database.getMetaData().getURL();
        var service=new nro.services.PlayerService(){@Override protected Connection openSaveConnection() throws SQLException{return DriverManager.getConnection(url);}};
        var constructor=nro.server.Client.class.getDeclaredConstructor(boolean.class);constructor.setAccessible(true);
        var client=constructor.newInstance(false);
        try {
            singleton.set(null,service);
            assertTrue(client.dispose(player));
            assertEquals(19,player.mapIdBeforeLogout);assertNull(player.zone);
            var position=new org.json.JSONArray(value("SELECT data_location FROM player"));
            assertEquals(876,position.getInt(0));assertEquals(360,position.getInt(1));assertEquals(19,position.getInt(2));
            assertEquals(54321,new org.json.JSONArray(value("SELECT data_inventory FROM player")).getLong(0));
            assertTrue(player.beforeDispose);
        } finally {singleton.set(null,original);}
    }

    @Test public void socketEofAfterMapTravelRunsTheRealLogoutAndCommitsTheNewLocation() throws Exception {
        var karin=new nro.models.map.Map(46,"Karin",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,true,256,new ArrayList<>(),new ArrayList<>());
        var vegeta=new nro.models.map.Map(19,"Vegeta",(byte)0,(byte)0,(byte)0,(byte)0,(byte)0,new int[60][80],new int[]{0},1,false,256,new ArrayList<>(),new ArrayList<>());
        player.zone=karin.zones.get(0);player.zone.addPlayer(player);assertTrue(PlayerDAO.updatePlayer(player,database));
        nro.services.MapService.gI().goToMap(player,vegeta.zones.get(0));
        player.location.x=876;player.location.y=360;player.inventory.gold=54321;
        var serviceField=nro.services.PlayerService.class.getDeclaredField("i");serviceField.setAccessible(true);Object previousService=serviceField.get(null);
        var clientField=nro.server.Client.class.getDeclaredField("i");clientField.setAccessible(true);Object previousClient=clientField.get(null);
        var managerField=nro.server.ServerManager.class.getDeclaredField("instance");managerField.setAccessible(true);Object previousManager=managerField.get(null);
        String url=database.getMetaData().getURL();
        var service=new nro.services.PlayerService(){@Override protected Connection openSaveConnection() throws SQLException{return DriverManager.getConnection(url);}};
        var constructor=nro.server.Client.class.getDeclaredConstructor(boolean.class);constructor.setAccessible(true);var client=constructor.newInstance(false);
        Thread receiver=null;
        try(var listener=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress());
            var remote=new java.net.Socket(java.net.InetAddress.getLoopbackAddress(),listener.getLocalPort());
            var socket=listener.accept()) {
            serviceField.set(null,service);clientField.set(null,client);managerField.set(null,allocate(nro.server.ServerManager.class));
            Session session=player.getSession();session.id=62;session.connected=session.loginSuccess=session.joinedGame=true;session.player=player;
            var socketField=Session.class.getDeclaredField("socket");socketField.setAccessible(true);socketField.set(session,socket);
            client.put(session);client.put(player);
            receiver=new Thread(new nro.server.io.MessageCollector(session,socket));receiver.start();remote.shutdownOutput();receiver.join(5000);
            assertFalse(receiver.isAlive());assertTrue(session.logoutComplete);assertTrue(player.isDisposed());assertNull(client.getPlayerByUser(7));
            var position=new org.json.JSONArray(value("SELECT data_location FROM player"));
            assertEquals(19,position.getInt(2));assertEquals(876,position.getInt(0));assertEquals(360,position.getInt(1));
            assertEquals(54321,new org.json.JSONArray(value("SELECT data_inventory FROM player")).getLong(0));
            assertFalse(value("SELECT last_time_logout FROM account").startsWith("2000-01-01"));
        } finally {
            if(receiver!=null)receiver.join(5000);
            serviceField.set(null,previousService);clientField.set(null,previousClient);managerField.set(null,previousManager);
        }
    }
    @Test public void ordinaryLoginWithoutPendingCreditWorksWithShippedAccountSchema() throws Exception {
        // The production seed and Login.User both disable account-level ruby top-ups.
        try(var query=database.createStatement();var row=query.executeQuery("SELECT * FROM account WHERE id=7")) {
            assertTrue(row.next()); assertThrows(SQLException.class,()->row.findColumn("ruby"));
        }
        database.setAutoCommit(false); player.getSession().ruby=0;
        assertEquals(0,PlayerDAO.transferLoginRuby(database,player,player.getSession()));
        assertEquals(456,player.inventory.ruby); assertEquals("original",value("SELECT data_inventory FROM player"));
        assertFalse(database.getAutoCommit());
    }
    @Test public void loginWithoutPendingCreditDoesNotReadOrConvertOtherAccountBalances() throws Exception {
        try(var sql=database.createStatement()) {
            sql.execute("ALTER TABLE account ADD COLUMN vnd INT DEFAULT 1000");
            sql.execute("ALTER TABLE account ADD COLUMN coin INT DEFAULT 200");
            sql.execute("ALTER TABLE account ADD COLUMN tongnap INT DEFAULT 300");
        }
        database.setAutoCommit(false); assertEquals(0,PlayerDAO.transferLoginRuby(database,player,player.getSession()));
        assertEquals("1000",value("SELECT vnd FROM account")); assertEquals("200",value("SELECT coin FROM account"));
        assertEquals("300",value("SELECT tongnap FROM account")); assertEquals(456,player.inventory.ruby);
    }

    @Test public void shippedSqlSeedsConfirmRubyIsNotAnAccountColumn() throws Exception {
        for(String file:List.of("ngocrong.sql","ngocrong-clean.sql")) {
            String schema=java.nio.file.Files.readString(java.nio.file.Path.of("..",file));
            var table=java.util.regex.Pattern.compile(java.util.regex.Pattern.quote("CREATE TABLE `account` (")+"(.*?)"+java.util.regex.Pattern.quote(") ENGINE"),java.util.regex.Pattern.DOTALL).matcher(schema);
            assertTrue(file,table.find()); assertFalse(file,table.group(1).contains("`ruby`"));
        }
    }

    @Test public void nonPositiveLoginCreditDoesNotRequireTheOptionalColumn() throws Exception {
        database.setAutoCommit(false); player.getSession().ruby=-1;
        assertEquals(0,PlayerDAO.transferLoginRuby(database,player,player.getSession()));
        assertEquals(456,player.inventory.ruby); assertEquals("original",value("SELECT data_inventory FROM player"));
    }

    private java.util.Map<String,Object> serializedPlayerValues() throws Exception {
        assertTrue(PlayerDAO.updatePlayer(player,database));
        java.util.Map<String,Object> values=new java.util.LinkedHashMap<>();
        try(var query=database.createStatement();var row=query.executeQuery("SELECT * FROM player WHERE id=1")) {
            assertTrue(row.next());var meta=row.getMetaData();
            for(int i=1;i<=meta.getColumnCount();i++)values.put(meta.getColumnName(i).toLowerCase(java.util.Locale.ROOT),row.getObject(i));
        }
        values.put("have_tennis_space_ship",player.haveTennisSpaceShip?1:0);
        values.put("name","fixture");values.put("gender",0);values.put("account_id",7);
        values.put("lastimelogin",new Timestamp(System.currentTimeMillis()));
        return values;
    }

    private static void seedPlayerTable(Connection con,String file,java.util.Map<String,Object> values) throws Exception {
        String schema=java.nio.file.Files.readString(java.nio.file.Path.of("..",file));
        var table=java.util.regex.Pattern.compile(java.util.regex.Pattern.quote("CREATE TABLE `player` (")+"(.*?)"+java.util.regex.Pattern.quote(") ENGINE"),java.util.regex.Pattern.DOTALL).matcher(schema);
        assertTrue(file,table.find());
        // Both dumps add the primary key in a later ALTER TABLE statement.
        try(var sql=con.createStatement()) {sql.execute("DROP TABLE IF EXISTS player");sql.execute("CREATE TABLE `player` ("+table.group(1)+",PRIMARY KEY(id))");}
        String columns=values.keySet().stream().map(column->"`"+column+"`").collect(java.util.stream.Collectors.joining(","));
        try(var insert=con.prepareStatement("INSERT INTO player("+columns+") VALUES("+String.join(",",Collections.nCopies(values.size(),"?"))+")")) {
            int index=1;for(Object value:values.values())insert.setObject(index++,value);insert.executeUpdate();
        }
    }

    @Test public void fullCharacterSaveFitsTheActualPlayerTablesInBothSqlSeeds() throws Exception {
        var values=serializedPlayerValues();
        for(String file:List.of("ngocrong.sql","ngocrong-clean.sql")) {
            seedPlayerTable(database,file,values);
            assertTrue(file,PlayerDAO.updatePlayer(player,database,true));
            assertEquals("[12345,123,456,0]",value("SELECT data_inventory FROM player"));
            assertEquals(21,new org.json.JSONArray(value("SELECT data_location FROM player")).getInt(2));
            player.haveTennisSpaceShip=true;
            nro.models.npc.specialnpc.MabuEgg.createMabuEgg(player);
            PlayerDAO.saveGiftRewardState(database,player);
            assertEquals(player.mabuEgg.lastTimeCreate,new org.json.JSONObject(value("SELECT data_mabu_egg FROM player")).getLong("create_time"));
            assertEquals("1",value("SELECT have_tennis_space_ship FROM player"));
        }
    }

    @Test public void realMySqlSerializesTheShippedSchemasAndLocksConcurrentLoginCredits() throws Exception {
        try(var db=new nro.support.MySqlTestDatabase()) {
            var values=serializedPlayerValues();
            for(String file:List.of("ngocrong.sql","ngocrong-clean.sql")) {
                try(var con=db.connect();var sql=con.createStatement()) {
                    seedPlayerTable(con,file,values);
                    assertTrue(file,PlayerDAO.updatePlayer(player,con));
                    try(var row=sql.executeQuery("SELECT data_inventory,data_location FROM player WHERE id=1")) {
                        assertTrue(row.next());assertEquals("[12345,123,456,0]",row.getString(1));
                        assertEquals(21,new org.json.JSONArray(row.getString(2)).getInt(2));
                    }
                }
                var pool=java.util.concurrent.Executors.newFixedThreadPool(4);var gate=new java.util.concurrent.CountDownLatch(1);
                try {
                    List<java.util.concurrent.Future<Boolean>> saves=new ArrayList<>();
                    for(int attempt=0;attempt<8;attempt++)saves.add(pool.submit(()->{gate.await();try(var con=db.connect()){return PlayerDAO.updatePlayer(player,con);}}));
                    gate.countDown();for(var save:saves)assertTrue(save.get(40,java.util.concurrent.TimeUnit.SECONDS));
                } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,java.util.concurrent.TimeUnit.SECONDS));}
            }
            try(var con=db.connect();var sql=con.createStatement()) {
                sql.execute("CREATE TABLE account(id INT PRIMARY KEY,last_time_logout TIMESTAMP NULL) ENGINE=InnoDB");
                sql.execute("INSERT INTO account(id) VALUES(7)");
                con.setAutoCommit(false);assertEquals(0,PlayerDAO.transferLoginRuby(con,player,player.getSession()));con.rollback();
                // Also exercise optional legacy credits, whose row lock must permit only one claimant.
                sql.execute("ALTER TABLE account ADD ruby INT NOT NULL DEFAULT 0");sql.execute("UPDATE account SET ruby=100 WHERE id=7");con.commit();
            }
            var pool=java.util.concurrent.Executors.newFixedThreadPool(4);var gate=new java.util.concurrent.CountDownLatch(1);
            try {
                List<java.util.concurrent.Future<Integer>> claims=new ArrayList<>();
                for(int attempt=0;attempt<8;attempt++)claims.add(pool.submit(()->{
                    Player claimant=new Player();claimant.id=1;claimant.loaded=true;
                    claimant.inventory.gold=12345;claimant.inventory.gem=123;claimant.inventory.ruby=456;
                    Session session=allocate(Session.class);session.userId=7;session.ruby=100;
                    gate.await();try(var con=db.connect()) {
                        con.setAutoCommit(false);int credit=PlayerDAO.transferLoginRuby(con,claimant,session);con.commit();return credit;
                    }
                }));
                gate.countDown();int total=0;for(var claim:claims)total+=claim.get(40,java.util.concurrent.TimeUnit.SECONDS);assertEquals(100,total);
                try(var con=db.connect();var sql=con.createStatement();var row=sql.executeQuery("SELECT p.data_inventory,a.ruby FROM player p JOIN account a ON p.account_id=a.id WHERE p.id=1")) {
                    assertTrue(row.next());assertEquals(556,new org.json.JSONArray(row.getString(1)).getInt(2));assertEquals(0,row.getInt(2));
                }
            } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,java.util.concurrent.TimeUnit.SECONDS));}
        }
    }

}
