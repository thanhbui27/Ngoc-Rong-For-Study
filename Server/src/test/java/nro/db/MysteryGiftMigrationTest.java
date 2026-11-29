package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class MysteryGiftMigrationTest {
    @SuppressWarnings("unchecked")
    @Test public void activatesOnlyTheCanonicalSantaTabWithExactPricesAndNoDuplicateListings() throws Exception {
        String script = Files.readString(Path.of("../db/migrations/V43__enable_mystery_rewards_and_gogeta_event.sql"));
        var parser = MigrationRunner.class.getDeclaredMethod("splitStatements", String.class);
        parser.setAccessible(true);
        List<String> statements = (List<String>) parser.invoke(null, script);
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:mystery_shops;MODE=MySQL"); var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,NAME VARCHAR(100),description VARCHAR(500),icon_id INT)");
            for (int id = 3000; id <= 3004; id++) sql.execute("INSERT INTO item_template VALUES("+id+",27,'old','old',"+(14518+id-3000)+")");
            sql.execute("INSERT INTO item_template VALUES(1697,5,'Gogeta','old',14047),(3091,27,'Flower','old',16144),(3092,27,'Egg','old',15127)");
            sql.execute("CREATE TABLE shop(id INT PRIMARY KEY,npc_id INT,shop_order INT)");
            sql.execute("INSERT INTO shop VALUES(1,39,0),(2,39,1),(3,7,0)");
            sql.execute("CREATE TABLE tab_shop(id INT PRIMARY KEY,shop_id INT,NAME VARCHAR)");
            sql.execute("INSERT INTO tab_shop VALUES(5,1,'Hộp mù<>đặc biệt'),(6,2,'Hộp mù<>đặc biệt'),(7,3,'Hộp mù<>đặc biệt')");
            sql.execute("CREATE TABLE item_shop(id INT AUTO_INCREMENT PRIMARY KEY,tab_id INT,temp_id INT,gold INT,gem INT,is_new INT,is_sell INT,item_exchange INT,quantity_exchange INT)");
            for (int id=3000;id<=3004;id++) sql.execute("INSERT INTO item_shop(tab_id,temp_id,gold,gem,is_sell) VALUES(5,"+id+",-1,-1,1)");
            sql.execute("INSERT INTO item_shop(tab_id,temp_id,gold,gem) VALUES(6,3091,123,456),(7,3091,123,456)");
            sql.execute("INSERT INTO item_shop(tab_id,temp_id,gold,gem,is_sell) VALUES(7,1697,0,777,1)");
            for (int repeat=0;repeat<2;repeat++) for (String statement:statements) sql.execute(statement);
            try (var rows=sql.executeQuery("SELECT COUNT(*) FROM item_shop WHERE tab_id=5")) {
                assertTrue(rows.next()); assertEquals(8,rows.getInt(1));
            }
            for (int id:new int[]{3000,3001,3002,3003,3004,1697,3091,3092}) {
                int expected=id==3000||id==3002?50:id==3004?500:id==1697?999:100;
                try(var rows=sql.executeQuery("SELECT gold,gem,is_sell,item_exchange FROM item_shop WHERE tab_id=5 AND temp_id="+id)) {
                    assertTrue(rows.next()); assertEquals(0,rows.getInt(1)); assertEquals(expected,rows.getInt(2));
                    assertEquals(1,rows.getInt(3)); assertEquals(-1,rows.getInt(4)); assertFalse(rows.next());
                }
            }
            try(var rows=sql.executeQuery("SELECT COUNT(*) FROM item_shop WHERE tab_id IN(6,7) AND gold=123 AND gem=456")) {
                assertTrue(rows.next()); assertEquals(2,rows.getInt(1));
            }
            try(var rows=sql.executeQuery("SELECT is_sell FROM item_shop WHERE tab_id=7 AND temp_id=1697")) {
                assertTrue(rows.next()); assertEquals(0,rows.getInt(1));
            }
        }
    }
}
