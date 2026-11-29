package nro.db;

import com.google.gson.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import nro.models.item.*;
import nro.server.Manager;
import nro.services.InventoryService;
import nro.services.ItemService;
import org.junit.Test;
import org.junit.Assume;
import static org.junit.Assert.*;

public class ItemCatalogIdMigrationTest {
    private static final String INVENTORY = "[{\"temp_id\":20,\"quantity\":20,\"create_time\":9223372036854775807,\"option\":[[20,20],[93,7]],\"extra\":{\"id\":20}},"
            + "{\"temp_id\":10,\"quantity\":1,\"create_time\":123,\"option\":[]},{\"temp_id\":\"30\",\"quantity\":2},"
            + "{\"temp_id\":-1,\"quantity\":0,\"option\":[]}]";

    private Connection fixture() throws Exception {
        Connection c=DriverManager.getConnection("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        try(Statement s=c.createStatement()) {
            s.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR,description VARCHAR,icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            s.execute("CREATE TABLE item_template_alias(old_id INT PRIMARY KEY,item_id INT,CHECK(old_id<item_id))");
            s.execute("CREATE TABLE item_template_legacy_id(legacy_id INT PRIMARY KEY,item_id INT)");
            s.execute("CREATE TABLE item_template_behavior(item_id INT PRIMARY KEY,behavior_id INT)");
            s.execute("CREATE TABLE item_catalog_id_sync(id INT PRIMARY KEY,reference_sha256 VARCHAR)");
            s.execute("CREATE TABLE admin_catalog_item_source(source_server VARCHAR,source_item_id INT,item_id INT,PRIMARY KEY(source_server,source_item_id))");
            s.execute("CREATE TABLE cai_trang(id_temp INT PRIMARY KEY,head INT,body INT,leg INT,bag INT)");
            s.execute("CREATE TABLE mini_pet(id_temp INT PRIMARY KEY,head INT,body INT,leg INT)");
            s.execute("CREATE TABLE pet_follow(id_temp INT PRIMARY KEY,icon INT,width INT,height INT,frame INT)");
            s.execute("CREATE TABLE item_shop(id INT PRIMARY KEY,temp_id INT,item_exchange INT,price INT)");
            s.execute("CREATE TABLE consignment_shop(id INT PRIMARY KEY,item_id INT,item_options VARCHAR,quantity INT)");
            s.execute("CREATE TABLE collection_book(id INT PRIMARY KEY,item_id INT)");
            s.execute("CREATE TABLE player(id INT PRIMARY KEY,items_body VARCHAR,items_bag VARCHAR,items_box VARCHAR,items_box_lucky_round VARCHAR,pet_body VARCHAR,unrelated VARCHAR)");
            s.execute("CREATE TABLE gift_codes(id INT PRIMARY KEY,items VARCHAR,code VARCHAR)");
            s.execute("CREATE TABLE account(id INT PRIMARY KEY,reward VARCHAR,unrelated VARCHAR)");
            s.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            s.execute("INSERT INTO item_template VALUES(10,27,3,'Local box','do not overwrite',900,77,0,1200),"
                    + "(20,5,3,'Goku Blue','costume',13223,200,0,0),(30,21,3,'Pet','pet',300,400,0,0)");
            s.execute("INSERT INTO item_template_alias VALUES(5,20)");
            s.execute("INSERT INTO admin_catalog_item_source VALUES('dragon14.teamobi.com:18001',10,20),('dragon14.teamobi.com:18001',11,20),('dragon14.teamobi.com:18001',15,30)");
            s.execute("INSERT INTO cai_trang VALUES(20,100,101,102,20)");
            s.execute("INSERT INTO mini_pet VALUES(30,300,301,302)");
            s.execute("INSERT INTO pet_follow VALUES(10,10,16,17,4)");
            s.execute("INSERT INTO item_shop VALUES(1,20,10,555)");
            s.execute("INSERT INTO consignment_shop VALUES(1,30,'[[30,30],[93,7]]',8)");
            s.execute("INSERT INTO collection_book VALUES(1,5)");
            s.execute("INSERT INTO admin_editor_state VALUES(1,120,119)");
        }
        try(PreparedStatement s=c.prepareStatement("INSERT INTO player VALUES(1,?,?,?,?,?,'same')")) {
            for(int i=1;i<=5;i++) s.setString(i,INVENTORY); s.executeUpdate();
        }
        try(PreparedStatement s=c.prepareStatement("INSERT INTO gift_codes VALUES(1,?,'same')")) {
            s.setString(1,"[{\"id\":20,\"quantity\":3,\"options\":[{\"id\":20,\"param\":20}]}]");s.executeUpdate();
        }
        try(Statement s=c.createStatement()) {
            s.execute("INSERT INTO account VALUES(1,'{20:2|20:20,93:7};[10:1|77:35]','same')");
        }
        return c;
    }

    private Path reference() throws Exception {
        Path path=Files.createTempFile("nro-item-reference-", ".json");
        Files.writeString(path,"{\"source_server\":\"dragon14.teamobi.com:18001\",\"items\":["
                + "{\"id\":10,\"type\":5,\"gender\":3,\"name\":\"Goku Blue\",\"icon_id\":13223},"
                + "{\"id\":11,\"type\":5,\"gender\":3,\"name\":\"Goku Blue\",\"icon_id\":13223},"
                + "{\"id\":15,\"type\":18,\"gender\":3,\"name\":\"Pet\",\"icon_id\":300}]}");
        return path;
    }

    private String value(Connection c,String sql) throws Exception {
        try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)) { assertTrue(r.next());return r.getString(1); }
    }

    @Test public void movesCollisionsAndAllOwnedReferencesWithoutChangingOptionsOrExpiry() throws Exception {
        Path ref=reference();
        try(Connection c=fixture()) {
            c.setAutoCommit(false);
            var plan=ItemCatalogIdMigration.apply(c,ref);
            c.commit();
            assertEquals(Integer.valueOf(31),plan.moves().get(10));
            assertEquals("Goku Blue",value(c,"SELECT NAME FROM item_template WHERE id=10"));
            assertEquals("Local box",value(c,"SELECT NAME FROM item_template WHERE id=31"));
            assertEquals("77",value(c,"SELECT part FROM item_template WHERE id=31"));
            assertEquals("100",value(c,"SELECT head FROM cai_trang WHERE id_temp=11"));
            assertEquals("20",value(c,"SELECT bag FROM cai_trang WHERE id_temp=10"));
            assertEquals("10",value(c,"SELECT icon FROM pet_follow WHERE id_temp=31"));
            assertEquals("10",value(c,"SELECT temp_id FROM item_shop"));
            assertEquals("31",value(c,"SELECT item_exchange FROM item_shop"));
            assertEquals("15",value(c,"SELECT item_id FROM consignment_shop"));
            assertEquals("[[30,30],[93,7]]",value(c,"SELECT item_options FROM consignment_shop"));
            assertEquals("10",value(c,"SELECT item_id FROM collection_book"));
            JsonArray bag=JsonParser.parseString(value(c,"SELECT items_bag FROM player")).getAsJsonArray();
            assertEquals(10,bag.get(0).getAsJsonObject().get("temp_id").getAsInt());
            assertEquals(Long.MAX_VALUE,bag.get(0).getAsJsonObject().get("create_time").getAsLong());
            assertEquals("[[20,20],[93,7]]",bag.get(0).getAsJsonObject().get("option").toString());
            assertEquals(31,bag.get(1).getAsJsonObject().get("temp_id").getAsInt());
            assertEquals("15",bag.get(2).getAsJsonObject().get("temp_id").getAsString());
            assertTrue(bag.get(2).getAsJsonObject().get("temp_id").getAsJsonPrimitive().isString());
            assertEquals(-1,bag.get(3).getAsJsonObject().get("temp_id").getAsInt());
            assertEquals("{10:2|20:20,93:7};[31:1|77:35]",value(c,"SELECT reward FROM account"));
            assertEquals(20,JsonParser.parseString(value(c,"SELECT items FROM gift_codes")).getAsJsonArray().get(0)
                    .getAsJsonObject().getAsJsonArray("options").get(0).getAsJsonObject().get("id").getAsInt());
            assertEquals("1",value(c,"SELECT data_version FROM admin_editor_state"));
            assertNull(ItemCatalogIdMigration.apply(c,ref));
            assertEquals("1",value(c,"SELECT data_version FROM admin_editor_state"));
            c.rollback();
        } finally { Files.deleteIfExists(ref); }
    }

    @Test public void reusedIdKeepsCurrentLookupSeparateFromLegacyFactoriesAndInventorySearch() throws Exception {
        Path ref=reference();
        List<ItemTemplate> previous=new ArrayList<>(Manager.ITEM_TEMPLATES);
        List<ItemOptionTemplate> previousOptions=new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try(Connection c=fixture()) {
            c.setAutoCommit(false);ItemCatalogIdMigration.apply(c,ref);c.commit();
            ItemIdAliases.load(c);
            Manager.ITEM_TEMPLATES.clear();
            while (Manager.ITEM_OPTION_TEMPLATES.size() <= 73) {
                ItemOptionTemplate option=new ItemOptionTemplate();
                option.id=Manager.ITEM_OPTION_TEMPLATES.size();option.name="test";
                Manager.ITEM_OPTION_TEMPLATES.add(option);
            }
            for(int i=0;i<=31;i++) { ItemTemplate t=new ItemTemplate();t.id=(short)i;t.name="";t.description="";Manager.ITEM_TEMPLATES.add(t); }
            assertEquals(10,ItemService.gI().getTemplate(10).id);
            assertEquals(31,ItemService.gI().getLegacyTemplate(10).id);
            assertEquals(10,ItemService.gI().createLegacyItem((short)20).template.id);
            assertEquals(31,ItemService.gI().createLegacyItem((short)10).template.id);
            assertEquals(5,ItemIdAliases.behaviorId(10));
            assertEquals(10,ItemIdAliases.behaviorId(31));
            Item costume=ItemService.gI().createNewItem((short)10);
            Item box=ItemService.gI().createNewItem((short)31);
            Item duplicateJsonCostume=ItemService.gI().createNewItem((short)11);
            assertSame(box,InventoryService.gI().findItem(List.of(costume,box),10));
            assertSame(costume,InventoryService.gI().findCurrentItem(List.of(costume,box),10));
            assertFalse(ItemIdAliases.sameLegacy(10,10));
            assertTrue(ItemIdAliases.sameLegacy(31,10));
            assertSame(duplicateJsonCostume,InventoryService.gI().findItem(List.of(duplicateJsonCostume),20));
            assertFalse(ItemIdAliases.same(10,11));
            assertNull(InventoryService.gI().findCurrentItem(List.of(duplicateJsonCostume),10));
        } finally {
            Manager.ITEM_TEMPLATES.clear();Manager.ITEM_TEMPLATES.addAll(previous);Files.deleteIfExists(ref);
            Manager.ITEM_OPTION_TEMPLATES.clear();Manager.ITEM_OPTION_TEMPLATES.addAll(previousOptions);
            try(Connection empty=DriverManager.getConnection("jdbc:h2:mem:"+UUID.randomUUID());Statement s=empty.createStatement()) {
                s.execute("CREATE TABLE item_template(id INT PRIMARY KEY)");s.execute("CREATE TABLE item_template_alias(old_id INT,item_id INT)");ItemIdAliases.load(empty);
            }
        }
    }

    @Test public void invalidInventoryRollsBackAlreadyMovedTemplatesAndScalarReferences() throws Exception {
        Path ref=reference();
        try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute("UPDATE player SET items_bag='[{\"temp_id\":true}]'");
            c.setAutoCommit(false);
            try { ItemCatalogIdMigration.apply(c,ref);fail("Invalid inventory must stop migration"); }
            catch(IllegalArgumentException expected) { c.rollback(); }
            assertEquals("Local box",value(c,"SELECT NAME FROM item_template WHERE id=10"));
            assertEquals("20",value(c,"SELECT temp_id FROM item_shop"));
            assertEquals("0",value(c,"SELECT COUNT(*) FROM item_catalog_id_sync"));
            assertEquals("0",value(c,"SELECT COUNT(*) FROM item_template_legacy_id"));
        } finally { Files.deleteIfExists(ref); }
    }

    @Test public void cyclicIdsAreStagedAndReferenceChangesRejectAmbiguousIdentity() throws Exception {
        Path ref=reference();
        try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute("DELETE FROM item_template_alias");s.execute("DELETE FROM admin_catalog_item_source");
            Files.writeString(ref,"{\"source_server\":\"dragon14.teamobi.com:18001\",\"items\":["
                    + "{\"id\":10,\"type\":5,\"gender\":3,\"name\":\"Goku Blue\",\"icon_id\":13223},"
                    + "{\"id\":20,\"type\":27,\"gender\":3,\"name\":\"Local box\",\"icon_id\":900}]}");
            c.setAutoCommit(false);ItemCatalogIdMigration.apply(c,ref);c.commit();
            assertEquals("Local box",value(c,"SELECT NAME FROM item_template WHERE id=20"));
            assertEquals("Goku Blue",value(c,"SELECT NAME FROM item_template WHERE id=10"));
            assertEquals("20",value(c,"SELECT item_exchange FROM item_shop"));
            Files.writeString(ref,Files.readString(ref)+" ");
            try { ItemCatalogIdMigration.apply(c,ref);fail("Changed reference must not reapply"); }
            catch(IllegalStateException expected) { c.rollback(); }
        } finally { Files.deleteIfExists(ref); }
    }

    @Test public void migrateCompleteDbeaverMetadataWithAllOldIdsInSyntheticInventories() throws Exception {
        String snapshot=System.getProperty("nro.itemSnapshot");
        Assume.assumeNotNull(snapshot);
        JsonObject data=JsonParser.parseString(Files.readString(Path.of(snapshot))).getAsJsonObject();
        if (!data.has("aliases")) data.add("aliases",new JsonArray());
        Path ref=Path.of("resources/reference/server14/item-templates.json");
        try(Connection c=fixture();Statement s=c.createStatement()) {
            for(String table:List.of("item_template","item_template_alias","admin_catalog_item_source","cai_trang","mini_pet","pet_follow")) {
                s.execute("DELETE FROM "+table);
            }
            for(JsonElement element:data.getAsJsonArray("items")) {
                JsonObject r=element.getAsJsonObject();
                try(PreparedStatement p=c.prepareStatement("INSERT INTO item_template VALUES(?,?,?,?,?,?,?,?,?)")) {
                    int index=1;
                    for(String key:List.of("id","type","gender","name","description","icon_id","part","upgradable","power")) {
                        p.setObject(index++,r.get(key).getAsJsonPrimitive().isNumber()?r.get(key).getAsInt():r.get(key).getAsString());
                    }
                    p.executeUpdate();
                }
            }
            for(JsonElement element:data.getAsJsonArray("aliases")) {
                JsonObject r=element.getAsJsonObject();s.execute("INSERT INTO item_template_alias VALUES("+r.get("old_id")+","+r.get("id")+")");
            }
            for(JsonElement element:data.getAsJsonArray("sources")) {
                JsonObject r=element.getAsJsonObject();
                try(PreparedStatement p=c.prepareStatement("INSERT INTO admin_catalog_item_source VALUES(?,?,?)")) {
                    p.setString(1,r.get("server").getAsString());p.setInt(2,r.get("source_id").getAsInt());p.setInt(3,r.get("id").getAsInt());p.executeUpdate();
                }
            }
            for(String kind:List.of("costumes","mini_pets","follow_pets")) {
                String table=kind.equals("costumes")?"cai_trang":kind.equals("mini_pets")?"mini_pet":"pet_follow";
                List<String> keys=kind.equals("costumes")?List.of("id","head","body","leg","bag"):
                        kind.equals("mini_pets")?List.of("id","head","body","leg"):List.of("id","icon","width","height","frame");
                for(JsonElement element:data.getAsJsonArray(kind)) {
                    JsonObject r=element.getAsJsonObject();
                    s.execute("INSERT INTO "+table+" VALUES("+String.join(",",keys.stream().map(k->r.get(k).getAsString()).toList())+")");
                }
            }
            JsonArray allIds=new JsonArray();
            for(String kind:List.of("items","aliases")) for(JsonElement element:data.getAsJsonArray(kind)) {
                JsonObject item=new JsonObject();
                int id=element.getAsJsonObject().get(kind.equals("items")?"id":"old_id").getAsInt();
                item.addProperty("temp_id",id);item.addProperty("quantity",id+1);item.addProperty("create_time",Long.MAX_VALUE-id);
                item.add("option",JsonParser.parseString("[["+id+","+id+"],[93,30]]"));allIds.add(item);
            }
            for(String column:List.of("items_body","items_bag","items_box","items_box_lucky_round","pet_body")) {
                try(PreparedStatement p=c.prepareStatement("UPDATE player SET "+column+"=?")) { p.setString(1,allIds.toString());p.executeUpdate(); }
            }
            c.setAutoCommit(false);
            var plan=ItemCatalogIdMigration.apply(c,ref);c.commit();
            int before=data.getAsJsonArray("items").size();
            assertEquals(before+plan.clones().size(),Integer.parseInt(value(c,"SELECT COUNT(*) FROM item_template")));
            assertEquals(599,plan.sourceTargets().size());
            assertEquals("CT Goku SSJ Blue",value(c,"SELECT NAME FROM item_template WHERE id=1590"));
            assertEquals("CT Cađíc SSJ4",value(c,"SELECT NAME FROM item_template WHERE id=1693"));
            assertEquals("Cải trang Vegito SSJ Blue",value(c,"SELECT NAME FROM item_template WHERE id=1866"));
            assertEquals("Hộp quà thời không",value(c,"SELECT NAME FROM item_template WHERE id="+plan.references().get(1318)));
            assertEquals("Pet Mông Quỷ",value(c,"SELECT NAME FROM item_template WHERE id=1318"));
            assertNull(ItemCatalogIdMigration.apply(c,ref));c.rollback();
            System.out.printf("DBeaver metadata integration passed: %d original templates, %d reference IDs, %d moves, %d clones, %d synthetic owned IDs across five inventories.%n",
                    before,plan.sourceTargets().size(),plan.moves().size(),plan.clones().size(),allIds.size());
        }
    }

    @Test public void skippingBackupStillRequiresOfflineItemsAndALocalDatabase() throws Exception {
        try { MigrationRunner.requireOfflineItems(false,null,true,"127.0.0.1");fail("Skipping backup must not bypass offline mode"); }
        catch(IllegalStateException expected) { assertTrue(expected.getMessage().contains("--offline-items")); }
        try { MigrationRunner.requireOfflineItems(true,null,true,"remote-db.example");fail("Skipping backup must not bypass the local DB check"); }
        catch(IllegalStateException expected) { assertTrue(expected.getMessage().contains("DB host")); }
        try { MigrationRunner.main(new String[]{"--apply","--offline-items","--skip-backup","--backup","unused.sql"});fail("Conflicting backup flags must be rejected"); }
        catch(IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("not both")); }
        try { MigrationRunner.requireOfflineItems(true,null,false,"127.0.0.1");fail("Backup is required without an explicit opt-out"); }
        catch(IllegalStateException expected) { assertTrue(expected.getMessage().contains("--skip-backup")); }
        Path backup=Files.createTempFile("nro-item-backup-check-", ".sql");
        try {
            try { MigrationRunner.requireOfflineItems(true,backup,false,"127.0.0.1");fail("Empty backup must be rejected"); }
            catch(IllegalStateException expected) { }
            Files.writeString(backup,"test fixture, never a production backup");
            try { MigrationRunner.requireOfflineItems(true,backup,false,"remote-db.example");fail("Local process checks cannot protect a remote DB"); }
            catch(IllegalStateException expected) { assertTrue(expected.getMessage().contains("DB host")); }
        } finally { Files.deleteIfExists(backup); }
        Path ref=reference();
        try(Connection c=fixture()) {
            try { ItemCatalogIdMigration.apply(c,ref);fail("Autocommit must be rejected"); }
            catch(IllegalStateException expected) { }
            assertEquals("Local box",value(c,"SELECT NAME FROM item_template WHERE id=10"));
        } finally { Files.deleteIfExists(ref); }
    }

    @Test public void ambiguousSourceIdentityIsRejectedWithoutChangingTemplates() throws Exception {
        Path ref=reference();
        try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute("DELETE FROM admin_catalog_item_source");s.execute("DELETE FROM item_template_alias");
            s.execute("INSERT INTO item_template SELECT 40,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require FROM item_template WHERE id=20");
            try { ItemCatalogIdMigration.plan(ItemCatalogIdMigration.snapshot(c),JsonParser.parseString(Files.readString(ref)).getAsJsonObject());fail("Ambiguous matches must not be guessed"); }
            catch(IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("Ambiguous")); }
            assertEquals("Local box",value(c,"SELECT NAME FROM item_template WHERE id=10"));
            assertEquals("4",value(c,"SELECT COUNT(*) FROM item_template"));
        } finally { Files.deleteIfExists(ref); }
    }

    @Test public void referenceHashSurvivesWindowsAndLinuxCheckouts() throws Exception {
        byte[] bytes=Files.readAllBytes(Path.of("resources/reference/server14/item-templates.json"));
        String text=new String(bytes,java.nio.charset.StandardCharsets.UTF_8).replace("\r\n","\n");
        assertEquals(ItemCatalogIdMigration.REFERENCE_SHA256,ItemCatalogIdMigration.referenceHash(bytes));
        assertEquals(ItemCatalogIdMigration.referenceHash(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                ItemCatalogIdMigration.referenceHash(text.replace("\n","\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
}
