package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class CrystalStarMigrationTest {
    private String migration() throws Exception {
        return Files.readString(Path.of("../db/migrations/V45__add_advanced_crystal_star_recipes.sql"))
                .replaceAll("(?m)^--.*$", "");
    }

    private Connection database(String name) throws Exception {
        Connection connection=DriverManager.getConnection("jdbc:h2:mem:"+name+";MODE=MySQL");
        try(var sql=connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR(100),"
                    +"description VARCHAR(500),icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute("INSERT INTO item_template VALUES(1423,0,0,'legacy','',-1,-1,0,0),"
                    +"(3093,24,3,'existing mount','',14203,44,0,0),(3094,11,3,'existing back','',14242,144,0,0)");
            sql.execute("CREATE TABLE item_option_template(id INT PRIMARY KEY,NAME VARCHAR,TYPE INT)");
            sql.execute("INSERT INTO item_option_template VALUES(228,'unrelated existing tooltip',0)");
            sql.execute("CREATE TABLE shop(id INT PRIMARY KEY,npc_id INT,shop_order INT)");
            sql.execute("INSERT INTO shop VALUES(1,39,0),(2,39,1),(3,7,0)");
            sql.execute("CREATE TABLE tab_shop(id INT AUTO_INCREMENT PRIMARY KEY,shop_id INT,NAME VARCHAR)");
            sql.execute("CREATE TABLE item_shop(id INT AUTO_INCREMENT PRIMARY KEY,tab_id INT,temp_id INT,"
                    +"gold INT,gem INT,is_new INT,is_sell INT,item_exchange INT,quantity_exchange INT)");
            sql.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            sql.execute("INSERT INTO admin_editor_state VALUES(1,120,119)");
        }
        return connection;
    }

    private void apply(Connection connection) throws Exception {
        try(var sql=connection.createStatement()) {
            for(String statement:migration().split(";")) if(!statement.isBlank()) sql.execute(statement);
        }
    }

    private void applyCompletion(Connection connection) throws Exception {
        String migration=Files.readString(Path.of("../db/migrations/V63__complete_crystal_stars_and_green_dragon_balls.sql"))
                .replaceAll("(?m)^--.*$", "");
        try(var sql=connection.createStatement()) {
            for(String statement:migration.split(";")) if(!statement.isBlank()) sql.execute(statement);
        }
    }

    private void originalCrystals(Connection connection) throws Exception {
        try(var sql=connection.createStatement()) {
            sql.execute("CREATE TABLE item_template_legacy_id(legacy_id INT PRIMARY KEY,item_id INT)");
            sql.execute("INSERT INTO item_template VALUES(964,30,3,'old black','',9176,-1,0,1),(965,30,3,'old white','',9175,-1,0,1)");
            sql.execute("INSERT INTO item_template_legacy_id VALUES(964,964),(965,965)");
        }
    }

    @Test public void completionReusesBlackWhiteAndExistingIconsWithoutOverwritingOtherItems() throws Exception {
        try(var connection=database("complete_crystals");var sql=connection.createStatement()) {
            originalCrystals(connection); apply(connection); applyCompletion(connection);
            try(var rows=sql.executeQuery("SELECT id,icon_id FROM item_template WHERE id BETWEEN 3120 AND 3128 ORDER BY id")) {
                int count=0;
                while(rows.next()) {
                    assertEquals(3120+count++,rows.getInt(1));
                    for(int zoom=1;zoom<=4;zoom++) assertNotNull(ImageIO.read(Path.of("resources/normal/image/"+zoom+"/icon/"+rows.getInt(2)+".png").toFile()));
                }
                assertEquals(9,count);
            }
            try(var rows=sql.executeQuery("SELECT NAME,icon_id FROM item_template WHERE id=965")) {
                assertTrue(rows.next()); assertEquals("Sao pha lê trắng cấp 2",rows.getString(1)); assertEquals(12238,rows.getInt(2));
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_option_template WHERE id BETWEEN 272 AND 276")) {
                assertTrue(rows.next()); assertEquals(5,rows.getInt(1));
            }
        }
    }

    @Test public void sharedSocketDescriptionsPreserveIdentitiesStatsIconsAndRefreshCatalogVersions() throws Exception {
        try(var connection=database("shared_crystal_slots");var sql=connection.createStatement()) {
            originalCrystals(connection); apply(connection); applyCompletion(connection);
            String migration=Files.readString(Path.of("../db/migrations/V64__describe_all_crystals_for_slots_8_to_10.sql"))
                    .replaceAll("(?m)^--.*$", "");
            for(String statement:migration.split(";")) if(!statement.isBlank()) sql.execute(statement);
            try(var rows=sql.executeQuery("SELECT id,description,icon_id FROM item_template WHERE id IN(964,965) OR id BETWEEN 3098 AND 3113 OR id BETWEEN 3120 AND 3127")) {
                int count=0;
                while(rows.next()) {
                    assertTrue(rows.getString(2),rows.getString(2).contains("8, 9 hoặc 10"));
                    assertTrue(rows.getInt(3)>0); count++;
                }
                assertEquals(26,count);
            }
            try(var rows=sql.executeQuery("SELECT description FROM item_template WHERE id=3126")) {
                assertTrue(rows.next()); assertTrue(rows.getString(1).contains("HP và KI 5%-10%"));
            }
            try(var rows=sql.executeQuery("SELECT data_version,item_version FROM admin_editor_state WHERE id=1")) {
                assertTrue(rows.next()); assertEquals(3,rows.getInt(1)); assertEquals(2,rows.getInt(2));
            }
            try(var rows=sql.executeQuery("SELECT NAME,icon_id FROM item_template WHERE id=3093")) {
                assertTrue(rows.next()); assertEquals("existing mount",rows.getString(1)); assertEquals(14203,rows.getInt(2));
            }
        }
    }

    @Test public void completionCollisionRollsBackRenamesAndAllNewTemplates() throws Exception {
        try(var connection=database("complete_crystal_collision");var sql=connection.createStatement()) {
            originalCrystals(connection); apply(connection);
            sql.execute("INSERT INTO item_option_template VALUES(273,'owned option',0)"); connection.setAutoCommit(false);
            try { applyCompletion(connection); fail("Occupied IDs must abort"); }
            catch(SQLException expected) { connection.rollback(); }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id BETWEEN 3120 AND 3128")) {
                assertTrue(rows.next()); assertEquals(0,rows.getInt(1));
            }
            try(var rows=sql.executeQuery("SELECT NAME FROM item_template WHERE id=965")) {
                assertTrue(rows.next()); assertEquals("old white",rows.getString(1));
            }
        }
    }

    @Test public void appendsNineteenItemsWithValidIconsAndOneSantaMaterialsTab() throws Exception {
        try(var connection=database("crystal_star_catalog");var sql=connection.createStatement()) {
            apply(connection);
            try(var rows=sql.executeQuery("SELECT id,TYPE,icon_id FROM item_template WHERE id>=3095 ORDER BY id")) {
                int count=0;
                while(rows.next()) {
                    assertEquals(3095+count,rows.getInt(1)); assertEquals(count<3?27:30,rows.getInt(2));
                    for(int zoom=1;zoom<=4;zoom++) {
                        Path icon=Path.of("resources/normal/image/"+zoom+"/icon/"+rows.getInt(3)+".png");
                        assertTrue(Files.size(icon)>0); assertNotNull(ImageIO.read(icon.toFile()));
                    }
                    count++;
                }
                assertEquals(19,count);
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*),MIN(shop_id) FROM tab_shop")) {
                assertTrue(rows.next()); assertEquals(1,rows.getInt(1)); assertEquals(1,rows.getInt(2));
            }
            try(var rows=sql.executeQuery("SELECT temp_id,gold,gem,is_sell FROM item_shop ORDER BY temp_id")) {
                for(int id=3095;id<=3097;id++) {
                    assertTrue(rows.next()); assertEquals(id,rows.getInt(1));
                    assertEquals(id==3095?100000000:50000000,rows.getInt(2));
                    assertEquals(0,rows.getInt(3)); assertEquals(1,rows.getInt(4));
                }
                assertFalse(rows.next());
            }
            try(var rows=sql.executeQuery("SELECT data_version,item_version FROM admin_editor_state")) {
                assertTrue(rows.next()); assertEquals(1,rows.getInt(1)); assertEquals(120,rows.getInt(2));
            }
            try(var rows=sql.executeQuery("SELECT NAME FROM item_option_template WHERE id=228")) {
                assertTrue(rows.next()); assertEquals("unrelated existing tooltip",rows.getString(1));
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id IN(1423,3093,3094)")) {
                assertTrue(rows.next()); assertEquals(3,rows.getInt(1));
            }
        }
    }

    @Test public void occupiedItemIdAbortsWithoutOverwritingAnOwnedIdentity() throws Exception {
        try(var connection=database("crystal_star_item_collision");var sql=connection.createStatement()) {
            sql.execute("INSERT INTO item_template VALUES(3101,27,3,'owned item','',17,-1,0,0)");
            connection.setAutoCommit(false);
            try { apply(connection); fail("Occupied IDs must abort"); }
            catch(SQLException expected) { connection.rollback(); }
            try(var rows=sql.executeQuery("SELECT NAME FROM item_template WHERE id=3101")) {
                assertTrue(rows.next()); assertEquals("owned item",rows.getString(1));
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id>=3095")) {
                assertTrue(rows.next()); assertEquals(1,rows.getInt(1));
            }
        }
    }

    @Test public void occupiedOptionRollsBackEveryNewItemAndShopChange() throws Exception {
        try(var connection=database("crystal_star_option_collision");var sql=connection.createStatement()) {
            sql.execute("INSERT INTO item_option_template VALUES(270,'owned option',0)");
            connection.setAutoCommit(false);
            try { apply(connection); fail("Occupied option must abort"); }
            catch(SQLException expected) { connection.rollback(); }
            for(String table:new String[]{"tab_shop","item_shop"}) {
                try(var rows=sql.executeQuery("SELECT COUNT(*) FROM "+table)) { assertTrue(rows.next()); assertEquals(0,rows.getInt(1)); }
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id>=3095")) {
                assertTrue(rows.next()); assertEquals(0,rows.getInt(1));
            }
            try(var rows=sql.executeQuery("SELECT NAME FROM item_option_template WHERE id=270")) {
                assertTrue(rows.next()); assertEquals("owned option",rows.getString(1));
            }
        }
    }
}
