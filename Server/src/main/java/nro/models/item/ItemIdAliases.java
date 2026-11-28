package nro.models.item;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/** Old reward/config IDs remain valid after merging catalog rows. */
public final class ItemIdAliases {
    private static volatile Map<Integer, Integer> aliases = Map.of();
    private static volatile Map<Integer, Integer> behaviorIds = Map.of();

    private ItemIdAliases() { }

    public static void load(Connection connection) throws SQLException {
        Map<Integer, Integer> loaded = new HashMap<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(
                "SELECT a.old_id,a.item_id,t.id AS target_id FROM item_template_alias a "
                + "LEFT JOIN item_template t ON t.id=a.item_id")) {
            while (rows.next()) {
                int oldId = rows.getInt("old_id");
                int itemId = rows.getInt("item_id");
                if (oldId < 0 || oldId >= itemId || itemId > Short.MAX_VALUE || rows.getObject("target_id") == null) {
                    throw new SQLException("Invalid item alias: " + oldId + " -> " + itemId);
                }
                loaded.put(oldId, itemId);
            }
        }
        Map<Integer, Integer> behavior = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : loaded.entrySet()) {
            if (loaded.containsKey(entry.getValue())) {
                throw new SQLException("Item aliases must point directly to their final target");
            }
            behavior.merge(entry.getValue(), entry.getKey(), Math::min);
        }
        behaviorIds = Map.copyOf(behavior);
        aliases = Map.copyOf(loaded);
    }

    public static int resolve(int id) {
        return aliases.getOrDefault(id, id);
    }

    /** Used only for legacy gameplay switches/ranges; persist and send resolve(id). */
    public static int behaviorId(int id) {
        int canonical = resolve(id);
        return behaviorIds.getOrDefault(canonical, canonical);
    }

    public static boolean same(int first, int second) {
        return resolve(first) == resolve(second);
    }
}
