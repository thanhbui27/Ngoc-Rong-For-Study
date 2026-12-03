package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class TrainingArmorMigrationTest {
    @Test public void wheelContainsLevelFourButReservesLevelFiveForAdminAwards() throws Exception {
        var rewards = org.json.simple.JSONValue.parse(Files.readString(
                Path.of("resources/ThanhBN/data/data_lucky_round_reward/lucky")));
        double total = 0;
        int armorCount = 0;
        for (Object entry : (org.json.simple.JSONArray) rewards) {
            var reward = (org.json.simple.JSONObject) entry;
            int id = ((Number) reward.get("id")).intValue();
            double chance = ((Number) reward.get("percent")).doubleValue();
            assertTrue(chance > 0);
            total += chance;
            assertNotEquals(nro.consts.ConstItem.GIAP_TAP_LUYEN_CAP_5, id);
            if (id == nro.consts.ConstItem.GIAP_TAP_LUYEN_CAP_4) {
                armorCount++;
                assertEquals(0.1, chance, 0.000001);
                var options = (org.json.simple.JSONArray) reward.get("options");
                assertEquals(2, options.size());
                var timer = (org.json.simple.JSONObject) options.get(0);
                assertEquals(9, ((Number) timer.get("id")).intValue());
                assertEquals("0", timer.get("param"));
                var reduction = (org.json.simple.JSONObject) options.get(1);
                assertEquals(94, ((Number) reduction.get("id")).intValue());
                assertEquals("1-5", reduction.get("param"));
            }
        }
        assertEquals(1, armorCount);
        assertTrue(total <= 100);
    }

    private Connection database(String name) throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:h2:mem:" + name + ";MODE=MySQL");
        try (var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR(100),"
                    + "description VARCHAR(500),icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute("INSERT INTO item_template VALUES(1716,0,0,'','',-1,-1,0,0),"
                    + "(2006,27,3,'Phiếu cải trang hải tặc','',5721,-1,0,0)");
            sql.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            sql.execute("INSERT INTO admin_editor_state VALUES(1,120,119)");
        }
        return connection;
    }

    private void apply(Connection connection) throws Exception {
        String migration = Files.readString(Path.of("../db/migrations/V66__add_training_armor_levels_4_and_5.sql"))
                .replaceAll("(?m)^--.*$", "");
        try (var sql = connection.createStatement()) {
            for (String statement : migration.split(";")) if (!statement.isBlank()) sql.execute(statement);
        }
    }

    @Test public void addsCapturedArmorWithoutReplacingOccupiedReferenceIds() throws Exception {
        try (var connection = database("training_armor"); var sql = connection.createStatement()) {
            apply(connection);
            try (var rows = sql.executeQuery("SELECT data_version,item_version FROM admin_editor_state")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
                assertEquals(120, rows.getInt(2));
            }
            apply(connection);
            try (var rows = sql.executeQuery("SELECT * FROM item_template WHERE id>=3129 ORDER BY id")) {
                for (int level = 4; level <= 5; level++) {
                    assertTrue(rows.next());
                    assertEquals(3125 + level, rows.getInt("id"));
                    assertEquals(32, rows.getInt("TYPE"));
                    assertEquals(3, rows.getInt("gender"));
                    assertEquals("Giáp tập luyện cấp " + level, rows.getString("NAME"));
                    assertEquals(level == 4 ? 15000000 : 0, rows.getInt("power_require"));
                    assertEquals(-1, rows.getInt("part"));
                    assertEquals(0, rows.getInt("is_up_to_up"));
                    assertTrue(rows.getString("description").contains("40%"));
                    assertTrue(rows.getString("description").endsWith(level * 10 + "%"));
                    int iconId = level == 4 ? 14260 : 16897;
                    assertEquals(iconId, rows.getInt("icon_id"));
                    for (int zoom = 1; zoom <= 4; zoom++) {
                        assertNotNull(ImageIO.read(Path.of("resources/normal/image/" + zoom
                                + "/icon/" + iconId + ".png").toFile()));
                    }
                }
                assertFalse(rows.next());
            }
            try (var rows = sql.executeQuery("SELECT NAME,icon_id FROM item_template WHERE id=2006")) {
                assertTrue(rows.next());
                assertEquals("Phiếu cải trang hải tặc", rows.getString(1));
                assertEquals(5721, rows.getInt(2));
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template")) {
                assertTrue(rows.next());
                assertEquals(4, rows.getInt(1));
            }
        }
    }

    @Test public void conflictingNewIdsAbortWithoutOverwritingData() throws Exception {
        try (var connection = database("training_armor_collision"); var sql = connection.createStatement()) {
            sql.execute("INSERT INTO item_template VALUES(3130,27,3,'occupied','',10,-1,0,0)");
            connection.setAutoCommit(false);
            try {
                apply(connection);
                fail("Occupied ID must abort");
            } catch (SQLException expected) {
                connection.rollback();
            }
            try (var rows = sql.executeQuery("SELECT NAME FROM item_template WHERE id=3130")) {
                assertTrue(rows.next());
                assertEquals("occupied", rows.getString(1));
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id=3129")) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        }
    }
}
