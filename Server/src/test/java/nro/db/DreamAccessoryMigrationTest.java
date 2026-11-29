package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import nro.models.item.ItemTemplate;
import nro.models.item.VisualEquipment;
import nro.server.Manager;
import org.junit.Test;
import static org.junit.Assert.*;

public class DreamAccessoryMigrationTest {
    @Test public void registersCorrectEquipmentWithoutReplacingLegacyPlaceholders() throws Exception {
        String migration = Files.readString(Path.of("../db/migrations/V42__add_dream_accessories_to_wish_flower.sql"));
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:dream_accessories;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR(100),"
                    + "description VARCHAR(500),icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute("INSERT INTO item_template VALUES(1711,0,0,'','',-1,-1,0,0),(1713,0,0,'','',-1,-1,0,0),"
                    + "(3091,27,3,'Hoa Ước Nguyện','old',16144,-1,0,0)");
            sql.execute("CREATE TABLE flag_bag(id INT PRIMARY KEY,NAME VARCHAR,icon_id INT,icon_data VARCHAR,gold INT,gem INT)");
            sql.execute("CREATE TABLE img_by_name(id INT AUTO_INCREMENT PRIMARY KEY,NAME VARCHAR UNIQUE,n_frame INT)");
            sql.execute("CREATE TABLE item_option_template(id INT PRIMARY KEY,NAME VARCHAR)");
            sql.execute("INSERT INTO item_option_template VALUES(94,'Giáp #%')");
            for (String statement : migration.replaceAll("(?m)^--.*$", "").split(";")) {
                if (!statement.isBlank()) sql.execute(statement);
            }
            try (var rows = sql.executeQuery("SELECT id,TYPE,icon_id,part FROM item_template WHERE id IN(3093,3094) ORDER BY id")) {
                assertTrue(rows.next());
                assertEquals(3093, rows.getInt(1));
                assertEquals(24, rows.getInt(2));
                assertEquals(14203, rows.getInt(3));
                assertEquals(44, rows.getInt(4));
                assertTrue(rows.next());
                assertEquals(3094, rows.getInt(1));
                assertEquals(11, rows.getInt(2));
                assertEquals(14242, rows.getInt(3));
                assertEquals(144, rows.getInt(4));
                assertFalse(rows.next());
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id IN(1711,1713) AND icon_id=-1")) {
                assertTrue(rows.next());
                assertEquals(2, rows.getInt(1));
            }
            try (var rows = sql.executeQuery("SELECT NAME FROM item_option_template WHERE id=94")) {
                assertTrue(rows.next());
                assertEquals("Giảm #% sát thương", rows.getString(1));
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM img_by_name WHERE n_frame=1")) {
                assertTrue(rows.next());
                assertEquals(2, rows.getInt(1));
            }
            // A pre-existing flag identity must abort and roll back new items.
            sql.execute("DELETE FROM item_template WHERE id IN(3093,3094)");
            sql.execute("UPDATE flag_bag SET NAME='owned flag' WHERE id=144");
            connection.setAutoCommit(false);
            try {
                for (String statement : migration.replaceAll("(?m)^--.*$", "").split(";")) {
                    if (!statement.isBlank()) sql.execute(statement);
                }
                fail("Existing visual identities must stop the migration");
            } catch (SQLException expected) { connection.rollback(); }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id IN(3093,3094)")) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
            try (var rows = sql.executeQuery("SELECT NAME FROM flag_bag WHERE id=144")) {
                assertTrue(rows.next());
                assertEquals("owned flag", rows.getString(1));
            }
        }
    }

    @Test public void mountUsesTheOriginalPinkCloudAndIsAvailableForEveryRace() throws Exception {
        Byte oldBack = Manager.IMAGES_BY_NAME.put("mount_44_0", (byte) 1);
        Byte oldBody = Manager.IMAGES_BY_NAME.put("mount_44_1", (byte) 1);
        try {
            for (int zoom = 1; zoom <= 4; zoom++) {
                Path root = Path.of("resources/ThanhBN/img_by_name/x" + zoom);
                Path original = Path.of("resources/normal/image/" + zoom + "/icon/14203.png");
                assertTrue(Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(root.resolve("mount_44_1.png"))));
                var back = ImageIO.read(root.resolve("mount_44_0.png").toFile());
                var body = ImageIO.read(root.resolve("mount_44_1.png").toFile());
                assertEquals(body.getWidth(), back.getWidth());
                assertEquals(body.getHeight(), back.getHeight());
                for (int y = 0; y < back.getHeight(); y++) for (int x = 0; x < back.getWidth(); x++) {
                    assertEquals(0, back.getRGB(x, y) >>> 24);
                }
            }
            ItemTemplate cloud = new ItemTemplate();
            cloud.id = 3093;
            cloud.type = 24;
            cloud.gender = 3;
            cloud.part = 44;
            for (int race = 0; race < 3; race++) assertEquals(30044, VisualEquipment.mount(cloud, race, VisualEquipment::mountImages));
        } finally {
            if (oldBack == null) Manager.IMAGES_BY_NAME.remove("mount_44_0"); else Manager.IMAGES_BY_NAME.put("mount_44_0", oldBack);
            if (oldBody == null) Manager.IMAGES_BY_NAME.remove("mount_44_1"); else Manager.IMAGES_BY_NAME.put("mount_44_1", oldBody);
        }
    }
}
