package nro.models.item;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import nro.server.Manager;
import nro.services.ItemService;
import org.junit.Test;
import static org.junit.Assert.*;

public class ItemIdAliasesTest {
    @Test public void resolvesOldRewardsAndKeepsLegacyCostumeBehavior() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:item_aliases");
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE item_template(id INT PRIMARY KEY)");
            statement.execute("CREATE TABLE item_template_alias(old_id INT PRIMARY KEY,item_id INT)");
            statement.execute("INSERT INTO item_template VALUES(2682),(2400)");
            statement.execute("INSERT INTO item_template_alias VALUES(1921,2682),(592,2400)");
            ItemIdAliases.load(connection);
            assertEquals(2682, ItemIdAliases.resolve(1921));
            assertEquals(2682, ItemIdAliases.resolve(2682));
            assertTrue(ItemIdAliases.same(1921,2682));
            assertEquals(592, ItemIdAliases.behaviorId(2400));
            assertEquals(2400, ItemIdAliases.fromLegacy(592));
            assertTrue(ItemIdAliases.sameLegacy(2400,592));
            assertEquals(-1, ItemIdAliases.resolve(-1));
            List<ItemTemplate> previous = new ArrayList<>(Manager.ITEM_TEMPLATES);
            try {
                Manager.ITEM_TEMPLATES.clear();
                for (int id = 0; id <= 2682; id++) {
                    ItemTemplate template = new ItemTemplate();
                    template.id = (short) id;
                    template.type = -1;
                    Manager.ITEM_TEMPLATES.add(template);
                }
                Manager.ITEM_TEMPLATES.get(2682).type = 5;
                assertSame(ItemService.gI().getTemplate(2682), ItemService.gI().getTemplate(1921));
                // The old implicit client index stays a hidden placeholder.
                assertEquals(-1, Manager.ITEM_TEMPLATES.get(1921).type);
            } finally {
                Manager.ITEM_TEMPLATES.clear();
                Manager.ITEM_TEMPLATES.addAll(previous);
            }
            statement.execute("INSERT INTO item_template_alias VALUES(2400,9999)");
            try { ItemIdAliases.load(connection); fail("Dangling aliases must abort startup"); }
            catch (SQLException expected) { }
            assertEquals(2682, ItemIdAliases.resolve(1921));
            statement.execute("DELETE FROM item_template_alias");
            ItemIdAliases.load(connection);
        }
    }
}
