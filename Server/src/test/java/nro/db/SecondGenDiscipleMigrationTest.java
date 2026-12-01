package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class SecondGenDiscipleMigrationTest {
    private String migration() throws Exception {
        return Files.readString(Path.of("../db/migrations/V62__add_second_gen_disciple_items.sql"))
                .replaceAll("(?m)^--.*$", "");
    }

    private Connection database(String name) throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:h2:mem:" + name + ";MODE=MySQL");
        try (var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR(100),"
                    + "description VARCHAR(500),icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute("INSERT INTO item_template VALUES(1852,0,0,'','',-1,-1,0,0),"
                    + "(1890,0,0,'','',-1,-1,0,0),(3117,39,3,'Danh Hiệu Bất Bại','',30508,219,0,0)");
            sql.execute("CREATE TABLE item_option_template(id INT PRIMARY KEY,NAME VARCHAR,TYPE INT)");
            sql.execute("INSERT INTO item_option_template VALUES(253,'(4 món giảm 10% hao HP, KI khi dùng Kaioken)',0),"
                    + "(270,'Cường hóa tới ô sao pha lê #',0)");
            sql.execute("CREATE TABLE shop(id INT PRIMARY KEY,npc_id INT,shop_order INT)");
            sql.execute("INSERT INTO shop VALUES(9,39,0),(5,39,1)");
            sql.execute("CREATE TABLE tab_shop(id INT AUTO_INCREMENT PRIMARY KEY,shop_id INT,NAME VARCHAR)");
            sql.execute("INSERT INTO tab_shop(id,shop_id,NAME) VALUES(17,9,'Đặc<>biệt')");
            sql.execute("CREATE TABLE item_shop(id INT AUTO_INCREMENT PRIMARY KEY,tab_id INT,temp_id INT,"
                    + "gold INT,gem INT,is_new INT,is_sell INT,item_exchange INT,quantity_exchange INT)");
            sql.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            sql.execute("INSERT INTO admin_editor_state VALUES(1,10,20)");
        }
        return connection;
    }

    private void apply(Connection connection) throws Exception {
        try (var sql = connection.createStatement()) {
            for (String statement : migration().split(";")) {
                if (!statement.isBlank()) {
                    sql.execute(statement);
                }
            }
        }
    }

    @Test
    public void registersItemsOptionAndSantaShopIdempotentlyWithValidIcons() throws Exception {
        try (var connection = database("gen2_disciple_catalog"); var sql = connection.createStatement()) {
            apply(connection);
            apply(connection);

            try (var rows = sql.executeQuery("SELECT id,TYPE,gender,NAME,icon_id FROM item_template WHERE id IN(3118,3119) ORDER BY id")) {
                assertTrue(rows.next());
                assertEquals(3118, rows.getInt(1));
                assertEquals(27, rows.getInt(2));
                assertEquals(3, rows.getInt(3));
                assertEquals("Bình hút năng lượng", rows.getString(4));
                assertEquals(15359, rows.getInt(5));

                assertTrue(rows.next());
                assertEquals(3119, rows.getInt(1));
                assertEquals(27, rows.getInt(2));
                assertEquals(3, rows.getInt(3));
                assertEquals("Đổi đệ tử 2", rows.getString(4));
                assertEquals(15767, rows.getInt(5));
                assertFalse(rows.next());
            }

            for (int iconId : new int[] { 15359, 15767 }) {
                for (int zoom = 1; zoom <= 4; zoom++) {
                    Path icon = Path.of("resources/normal/image/" + zoom + "/icon/" + iconId + ".png");
                    assertTrue("Missing icon " + icon, Files.size(icon) > 0);
                    assertNotNull(ImageIO.read(icon.toFile()));
                }
            }

            try (var rows = sql.executeQuery("SELECT NAME,TYPE FROM item_option_template WHERE id=271")) {
                assertTrue(rows.next());
                assertEquals("# Kilis", rows.getString(1));
                assertEquals(0, rows.getInt(2));
            }
            try (var rows = sql.executeQuery("SELECT NAME FROM item_option_template WHERE id=253")) {
                assertTrue(rows.next());
                assertTrue(rows.getString(1).contains("Kaioken"));
            }
            try (var rows = sql.executeQuery("SELECT tab_id,temp_id,gold,gem,is_sell FROM item_shop WHERE temp_id=3119")) {
                assertTrue(rows.next());
                assertEquals(17, rows.getInt(1));
                assertEquals(3119, rows.getInt(2));
                assertEquals(0, rows.getInt(3));
                assertEquals(1000, rows.getInt(4));
                assertEquals(1, rows.getInt(5));
                assertFalse(rows.next());
            }
        }
    }

    @Test
    public void occupiedIdsAbortWithoutOverwritingExistingRows() throws Exception {
        try (var connection = database("gen2_disciple_collision"); var sql = connection.createStatement()) {
            sql.execute("INSERT INTO item_template VALUES(3118,27,3,'occupied','',10,-1,0,0)");
            connection.setAutoCommit(false);
            try {
                apply(connection);
                fail("Occupied item ID must abort");
            } catch (SQLException expected) {
                connection.rollback();
            }
            try (var rows = sql.executeQuery("SELECT NAME FROM item_template WHERE id=3118")) {
                assertTrue(rows.next());
                assertEquals("occupied", rows.getString(1));
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_option_template WHERE id=271")) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        }
    }
}
