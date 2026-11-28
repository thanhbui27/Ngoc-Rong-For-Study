package nro.models.item;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/** DB/client IDs and legacy source/config IDs must never be interpreted twice. */
public final class ItemIdAliases {
    private record Ids(Map<Integer, Integer> aliases, Map<Integer, Integer> legacy,
                      Map<Integer, Integer> behavior) { }
    private static volatile Ids ids = new Ids(Map.of(), Map.of(), Map.of());

    private ItemIdAliases() { }

    public static void load(Connection connection) throws SQLException {
        Map<Integer, Integer> loaded = new HashMap<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(
                "SELECT a.old_id,a.item_id,t.id AS target_id,o.id AS occupied_id FROM item_template_alias a "
                + "LEFT JOIN item_template t ON t.id=a.item_id LEFT JOIN item_template o ON o.id=a.old_id")) {
            while (rows.next()) {
                int oldId = rows.getInt("old_id");
                int itemId = rows.getInt("item_id");
                if (oldId < 0 || oldId >= itemId || itemId > Short.MAX_VALUE || rows.getObject("target_id") == null
                        || rows.getObject("occupied_id") != null) {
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
        Map<Integer, Integer> legacy = new HashMap<>(loaded);
        if (tableExists(connection, "item_template_legacy_id")) {
            try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(
                    "SELECT l.legacy_id,l.item_id,t.id AS target_id FROM item_template_legacy_id l "
                    + "LEFT JOIN item_template t ON t.id=l.item_id")) {
                while (rows.next()) {
                    int source = rows.getInt("legacy_id"), target = rows.getInt("item_id");
                    if (source < 0 || source > Short.MAX_VALUE || target < 0 || target > Short.MAX_VALUE || rows.getObject("target_id") == null) {
                        throw new SQLException("Invalid legacy item ID: " + source + " -> " + target);
                    }
                    legacy.put(source, target);
                }
            }
            try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(
                    "SELECT b.item_id,b.behavior_id,t.id AS target_id FROM item_template_behavior b "
                    + "LEFT JOIN item_template t ON t.id=b.item_id")) {
                while (rows.next()) {
                    if (rows.getObject("target_id") == null || rows.getInt("behavior_id") < 0) {
                        throw new SQLException("Invalid item behavior ID");
                    }
                    behavior.put(rows.getInt("item_id"), rows.getInt("behavior_id"));
                }
            }
        }
        ids = new Ids(Map.copyOf(loaded), Map.copyOf(legacy), Map.copyOf(behavior));
    }

    private static boolean tableExists(Connection connection, String name) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (tables.next()) if (name.equalsIgnoreCase(tables.getString("TABLE_NAME"))) return true;
        }
        return false;
    }

    public static int resolve(int id) {
        return ids.aliases.getOrDefault(id, id);
    }

    /** Constants, reward files and legacy gameplay tables use this explicitly. */
    public static int fromLegacy(int id) {
        Ids current = ids;
        return current.legacy.getOrDefault(id, current.aliases.getOrDefault(id, id));
    }

    /** Used only for legacy gameplay switches/ranges; persist and send resolve(id). */
    public static int behaviorId(int id) {
        Ids current = ids;
        int canonical = current.aliases.getOrDefault(id, id);
        return current.behavior.getOrDefault(canonical, canonical);
    }

    public static boolean same(int first, int second) {
        Ids current = ids;
        return current.aliases.getOrDefault(first, first).equals(current.aliases.getOrDefault(second, second));
    }

    public static boolean sameLegacy(int currentId, int legacyId) {
        Ids current = ids;
        int canonical = current.aliases.getOrDefault(currentId, currentId);
        int legacy = current.legacy.getOrDefault(legacyId, current.aliases.getOrDefault(legacyId, legacyId));
        // Separate JSON IDs may be copies of one previously merged identity.
        // Gameplay searches accept those equivalents; current-ID searches and
        // stacking still use same(), which keeps their actual IDs distinct.
        return canonical == legacy || current.behavior.getOrDefault(canonical, canonical)
                .equals(current.behavior.getOrDefault(legacy, legacy));
    }
}
