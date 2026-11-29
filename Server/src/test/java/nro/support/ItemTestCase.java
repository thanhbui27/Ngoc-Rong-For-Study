package nro.support;

import java.util.ArrayList;
import java.util.List;
import nro.models.item.ItemOptionTemplate;
import nro.server.Manager;
import org.junit.BeforeClass;

/** Item's empty-display option needs catalog 73 even without game startup. */
public abstract class ItemTestCase {
    @BeforeClass public static void initializeEmptyDisplayOption() throws Exception {
        List<ItemOptionTemplate> saved = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            while (Manager.ITEM_OPTION_TEMPLATES.size() <= 73) {
                int id = Manager.ITEM_OPTION_TEMPLATES.size();
                Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "", 0));
            }
            Class.forName("nro.models.item.Item");
        } finally {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(saved);
        }
    }
}
