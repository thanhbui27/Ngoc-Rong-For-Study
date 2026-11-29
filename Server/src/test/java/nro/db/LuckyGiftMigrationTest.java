package nro.db;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.Test;
import static org.junit.Assert.*;

public class LuckyGiftMigrationTest {
    @Test public void newItemsHaveTheirIconsAndCannotOverwriteAnExistingId() throws Exception {
        Path file = Path.of("../db/migrations/V41__add_wish_flower_and_lucky_dragon_egg.sql");
        String migration = Files.readString(file, StandardCharsets.UTF_8);
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:lucky_gift_migration;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR(100),"
                    + "description VARCHAR(500),icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute(migration);
            try (var rows = sql.executeQuery("SELECT id,TYPE,gender,icon_id FROM item_template ORDER BY id")) {
                assertTrue(rows.next());
                assertEquals(3091, rows.getInt(1));
                assertEquals(27, rows.getInt(2));
                assertEquals(3, rows.getInt(3));
                assertEquals(16144, rows.getInt(4));
                assertTrue(rows.next());
                assertEquals(3092, rows.getInt(1));
                assertEquals(15127, rows.getInt(4));
                assertFalse(rows.next());
            }
            sql.execute("DELETE FROM item_template WHERE id=3091");
            sql.execute("UPDATE item_template SET NAME='owned item' WHERE id=3092");
            try { sql.execute(migration); fail("Occupied IDs must stop the migration"); }
            catch (SQLException expected) { }
            try (var rows = sql.executeQuery("SELECT NAME FROM item_template WHERE id=3092")) {
                assertTrue(rows.next());
                assertEquals("owned item", rows.getString(1));
            }
        }
    }
}
