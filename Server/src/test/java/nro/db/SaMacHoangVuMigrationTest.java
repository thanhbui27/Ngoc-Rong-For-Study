package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.Test;
import static org.junit.Assert.*;

public class SaMacHoangVuMigrationTest {
    private static void migrate(Connection connection) throws Exception {
        String migration = Files.readString(Path.of("../db/migrations/V59__add_sa_mac_hoang_vu_and_cadic_m.sql"));
        try (var sql = connection.createStatement()) {
            for (String statement : migration.replaceAll("(?m)^--.*$", "").split(";")) {
                if (!statement.isBlank()) sql.execute(statement);
            }
        }
    }

    @Test public void registersMapAndMobIdempotentlyAndRejectsOccupiedIds() throws Exception {
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:sa_mac;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE mob_template(id INT PRIMARY KEY,TYPE INT,NAME VARCHAR,hp INT,"
                    + "range_move INT,speed INT,dart_type INT,percent_dame INT,percent_tiem_nang INT)");
            sql.execute("CREATE TABLE map_template(id INT PRIMARY KEY,NAME VARCHAR,data VARCHAR,zones INT,"
                    + "max_player INT,waypoints VARCHAR,mobs VARCHAR,npcs VARCHAR,effect_noel VARCHAR,eff_event VARCHAR,effect VARCHAR)");
            migrate(connection); migrate(connection);
            try (var row = sql.executeQuery("SELECT * FROM map_template WHERE id=181")) {
                assertTrue(row.next()); assertEquals("Sa mạc hoang vu", row.getString("NAME"));
                assertEquals(5, row.getInt("zones")); assertEquals(30, row.getInt("max_player"));
                assertEquals("[[95,20,6000000,300,336],[95,20,6000000,540,336]]", row.getString("mobs"));
                assertEquals("[[44,96,336,4390]]", row.getString("npcs")); assertFalse(row.next());
            }
            try (var row = sql.executeQuery("SELECT * FROM mob_template WHERE id=95")) {
                assertTrue(row.next()); assertEquals("Cađíc M", row.getString("NAME"));
                assertEquals(6000000, row.getInt("hp")); assertEquals(66, row.getInt("dart_type"));
                assertFalse(row.next());
            }
            sql.execute("DELETE FROM mob_template WHERE id=95");
            sql.execute("UPDATE map_template SET NAME='custom map' WHERE id=181");
            connection.setAutoCommit(false);
            try { migrate(connection); fail("Conflicting map ID must abort"); }
            catch (SQLException expected) { connection.rollback(); }
            try (var row = sql.executeQuery("SELECT COUNT(*) FROM mob_template")) {
                assertTrue(row.next()); assertEquals(0, row.getInt(1));
            }
            sql.execute("INSERT INTO mob_template VALUES(95,1,'custom mob',1,0,0,0,0,0)");
            connection.commit();
            try { migrate(connection); fail("Conflicting mob ID must abort"); }
            catch (SQLException expected) { connection.rollback(); }
            try (var row = sql.executeQuery("SELECT NAME FROM mob_template WHERE id=95")) {
                assertTrue(row.next()); assertEquals("custom mob", row.getString(1));
            }
            try (var row = sql.executeQuery("SELECT NAME FROM map_template WHERE id=181")) {
                assertTrue(row.next()); assertEquals("custom map", row.getString(1));
            }
        }
    }
}
