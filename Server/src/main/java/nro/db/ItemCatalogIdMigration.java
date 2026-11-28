package nro.db;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** V40: move identities, never overwrite the item occupying a requested ID. */
public final class ItemCatalogIdMigration {
    public static final String FILE = "V40__sync_item_ids_with_reference_json.sql";
    public static final String REFERENCE_SHA256 = "d8d411acbf420694a97513afbe05af8d593d126b2cf1c684c788a8fbe55dc49a";
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String SERVER = "dragon14.teamobi.com:18001";
    private static final Map<String, List<String>> VISUALS = Map.of(
            "cai_trang", List.of("head", "body", "leg", "bag"),
            "mini_pet", List.of("head", "body", "leg"),
            "pet_follow", List.of("icon", "width", "height", "frame"));
    private static final Map<String, List<String>> SCALARS = Map.of(
            "item_shop", List.of("temp_id", "item_exchange"),
            "consignment_shop", List.of("item_id"), "collection_book", List.of("item_id"));
    private static final Map<String, List<String>> INVENTORIES = Map.of(
            "player", List.of("items_body", "items_bag", "items_box", "items_box_lucky_round", "pet_body"),
            "gift_codes", List.of("items"), "account", List.of("reward"));
    // V15/V16 deliberately removed these source variants in favour of older
    // playable pets with different icons/capitalisation. Recreate a separate
    // source variant, preserving the older template and every owned instance.
    private static final Map<Integer, Integer> PET_VARIANTS = Map.of(1550, 1047, 1748, 2152, 2059, 1207);

    private ItemCatalogIdMigration() { }

    /** Git checkouts may use CRLF on Windows and LF on the DB host. */
    public static String referenceHash(byte[] bytes) throws Exception {
        byte[] normalized = new String(bytes,StandardCharsets.UTF_8).replace("\r\n","\n").getBytes(StandardCharsets.UTF_8);
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(normalized));
    }

    public record Plan(Map<Integer, Integer> moves, Map<Integer, Integer> references,
                       Map<Integer, Integer> legacy, Map<Integer, Integer> behavior,
                       Map<Integer, Integer> sourceTargets, Map<Integer, Integer> owners,
                       Map<Integer, JsonObject> variants, Map<Integer, Integer> clones) { }

    private static int number(JsonObject row, String key) { return row.get(key).getAsInt(); }
    private static String string(JsonObject row, String key) { return row.get(key).getAsString(); }
    private static JsonArray array(JsonObject data, String key) {
        return data.has(key) ? data.getAsJsonArray(key) : new JsonArray();
    }
    private static Map<Integer, JsonObject> index(JsonObject data, String key) {
        Map<Integer, JsonObject> result = new TreeMap<>();
        for (JsonElement value : array(data, key)) {
            JsonObject row = value.getAsJsonObject();
            if (result.put(number(row, "id"), row) != null) throw new IllegalArgumentException("Duplicate " + key + " ID");
        }
        return result;
    }
    private static boolean matches(JsonObject local, JsonObject source) {
        return local != null && number(local, "gender") == number(source, "gender")
                && string(local, "name").equals(string(source, "name"))
                && number(local, "icon_id") == number(source, "icon_id")
                && (number(local, "type") == number(source, "type")
                    || number(source, "type") == 18 && number(local, "type") == 21);
    }

    /** Pure planner, also usable on a metadata-only DBeaver export. */
    public static Plan plan(JsonObject data, JsonObject reference) {
        if (!SERVER.equals(string(reference, "source_server"))) throw new IllegalArgumentException("Unexpected reference server");
        Map<Integer, JsonObject> items = index(data, "items"), wanted = index(reference, "items");
        if (wanted.isEmpty()) throw new IllegalArgumentException("Empty reference catalog");
        for (int id:items.keySet()) if (id<0 || id>Short.MAX_VALUE) throw new IllegalArgumentException("Runtime item ID outside client range");
        Map<Integer, Integer> aliases = new TreeMap<>(), sources = new TreeMap<>();
        for (JsonElement value : array(data, "aliases")) {
            JsonObject row = value.getAsJsonObject();
            int old = number(row, "old_id"), target = number(row, "id");
            if (old<0 || old>Short.MAX_VALUE || items.containsKey(old) || !items.containsKey(target)) {
                throw new IllegalArgumentException("Invalid pre-sync alias");
            }
            aliases.put(old, target);
        }
        for (JsonElement value : array(data, "sources")) {
            JsonObject row = value.getAsJsonObject();
            if (SERVER.equals(string(row, "server"))) sources.put(number(row, "source_id"), number(row, "id"));
        }
        Map<Integer, List<Integer>> identities = new TreeMap<>();
        Map<Integer, JsonObject> variants = new TreeMap<>();
        Map<Integer, Integer> clones = new TreeMap<>(), owners = new TreeMap<>();
        for (var entry : wanted.entrySet()) {
            int id = entry.getKey();
            if (id < 0 || id > Short.MAX_VALUE) throw new IllegalArgumentException("Reference ID outside client range");
            JsonObject source = entry.getValue();
            Integer candidate = sources.get(id);
            if (candidate == null || !matches(items.get(candidate), source)) candidate = aliases.getOrDefault(id, id);
            if (!matches(items.get(candidate), source)) {
                List<Integer> exact = items.entrySet().stream().filter(e -> matches(e.getValue(), source)).map(Map.Entry::getKey).toList();
                if (exact.size() == 1) candidate = exact.get(0);
                else if (exact.size() > 1) throw new IllegalArgumentException("Ambiguous source identity " + id);
                else if (PET_VARIANTS.containsKey(id)) {
                    int baseId = PET_VARIANTS.get(id);
                    JsonObject base = items.get(baseId);
                    if (base == null || number(base, "type") != 21 || number(source, "type") != 18
                            || !string(base, "name").equalsIgnoreCase(string(source, "name"))) {
                        throw new IllegalArgumentException("Missing reviewed pet variant base " + id);
                    }
                    JsonObject variant = base.deepCopy();
                    variant.addProperty("id", id);
                    variant.addProperty("name", string(source, "name"));
                    variant.addProperty("icon_id", number(source, "icon_id"));
                    variants.put(id, variant);
                    clones.put(id, baseId);
                    continue;
                } else throw new IllegalArgumentException("No verified runtime identity for source " + id);
            }
            identities.computeIfAbsent(candidate, ignored -> new ArrayList<>()).add(id);
        }
        Map<Integer, Integer> targets = new TreeMap<>();
        for (var entry : identities.entrySet()) {
            int old = entry.getKey();
            int primary = entry.getValue().contains(old) ? old : Collections.min(entry.getValue());
            targets.put(old, primary);
            for (int id : entry.getValue()) {
                owners.put(id, old);
                if (id != primary) clones.put(id, old);
            }
        }
        // Keep every pre-existing row, including placeholders and local-only items.
        // Allocate above all current/JSON/alias IDs, never in a recycled legacy slot.
        int next = Collections.max(items.keySet()) + 1;
        for (int id : wanted.keySet()) next = Math.max(next, id + 1);
        for (int id : aliases.keySet()) next = Math.max(next, id + 1);
        for (int old : items.keySet()) {
            if (!targets.containsKey(old)) targets.put(old, wanted.containsKey(old) ? next++ : old);
        }
        Set<Integer> unique = new HashSet<>(targets.values());
        if (unique.size() != targets.size() || next > Short.MAX_VALUE) throw new IllegalArgumentException("Unsafe target allocation");
        Map<Integer, Integer> moves = new TreeMap<>(), references = new TreeMap<>(targets), legacy = new TreeMap<>(targets);
        Map<Integer, Integer> oldBehavior = new TreeMap<>();
        for (int id : items.keySet()) oldBehavior.put(id, id);
        for (var entry : aliases.entrySet()) {
            references.put(entry.getKey(), targets.get(entry.getValue()));
            legacy.put(entry.getKey(), targets.get(entry.getValue()));
            oldBehavior.merge(entry.getValue(), entry.getKey(), Math::min);
        }
        Map<Integer, Integer> behavior = new TreeMap<>();
        for (var entry : targets.entrySet()) {
            if (!entry.getKey().equals(entry.getValue())) moves.put(entry.getKey(), entry.getValue());
            behavior.put(entry.getValue(), oldBehavior.get(entry.getKey()));
        }
        for (var entry : clones.entrySet()) behavior.put(entry.getKey(), oldBehavior.get(entry.getValue()));
        Map<Integer, Integer> sourceTargets = new TreeMap<>();
        for (int id : wanted.keySet()) sourceTargets.put(id, id);
        return new Plan(moves, references, legacy, behavior, sourceTargets, owners, variants, clones);
    }

    public static String transformItems(String raw, Map<Integer, Integer> mapping, String key) {
        if (raw == null || raw.isBlank() || raw.trim().equals("null")) return raw;
        JsonElement parsed = JsonParser.parseString(raw);
        if (!parsed.isJsonArray()) throw new IllegalArgumentException("Expected inventory array");
        boolean changed = false;
        for (JsonElement value : parsed.getAsJsonArray()) {
            if (!value.isJsonObject() || !value.getAsJsonObject().has(key)) throw new IllegalArgumentException("Invalid inventory item");
            JsonObject row = value.getAsJsonObject();
            JsonElement id = row.get(key);
            if (!id.isJsonPrimitive() || id.getAsJsonPrimitive().isBoolean()
                    || !id.getAsString().matches("-?\\d+")) throw new IllegalArgumentException("Invalid inventory ID");
            int old = new java.math.BigInteger(id.getAsString()).intValueExact();
            if (old < -1 || old > Short.MAX_VALUE) throw new IllegalArgumentException("Inventory ID outside client range");
            int target = mapping.getOrDefault(old, old);
            if (old != target) {
                if (id.getAsJsonPrimitive().isString()) row.addProperty(key, Integer.toString(target));
                else row.addProperty(key, target);
                changed = true;
            }
        }
        return changed ? parsed.toString() : raw;
    }

    public static String transformRewards(String raw, Map<Integer, Integer> mapping) {
        if (raw == null || raw.isBlank()) return raw;
        Matcher matcher = Pattern.compile("(^\\s*[\\[{]*\\s*|;\\s*[\\[{]*\\s*)(\\d+)(?=\\s*:)").matcher(raw);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            int old = Integer.parseInt(matcher.group(2));
            matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(1) + mapping.getOrDefault(old, old)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static JsonArray query(Connection connection, String sql) throws SQLException {
        JsonArray result = new JsonArray();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            ResultSetMetaData meta = rows.getMetaData();
            while (rows.next()) {
                JsonObject row = new JsonObject();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    Object value = rows.getObject(i);
                    String key = meta.getColumnLabel(i).toLowerCase(Locale.ROOT);
                    if (value == null) row.add(key, JsonNull.INSTANCE);
                    else if (value instanceof Number n) row.addProperty(key, n);
                    else if (value instanceof Boolean b) row.addProperty(key, b ? 1 : 0);
                    else row.addProperty(key, rows.getString(i));
                }
                result.add(row);
            }
        }
        return result;
    }

    public static JsonObject snapshot(Connection connection) throws SQLException {
        JsonObject data = new JsonObject();
        data.add("items", query(connection, "SELECT id,TYPE AS type,gender,NAME AS name,description,icon_id,part,is_up_to_up AS upgradable,power_require AS power FROM item_template ORDER BY id"));
        data.add("aliases", query(connection, "SELECT old_id,item_id AS id FROM item_template_alias ORDER BY old_id"));
        data.add("sources", query(connection, "SELECT source_server AS server,source_item_id AS source_id,item_id AS id FROM admin_catalog_item_source"));
        data.add("costumes", query(connection, "SELECT id_temp AS id,head,body,leg,bag FROM cai_trang"));
        data.add("mini_pets", query(connection, "SELECT id_temp AS id,head,body,leg FROM mini_pet"));
        data.add("follow_pets", query(connection, "SELECT id_temp AS id,icon,width,height,frame FROM pet_follow"));
        return data;
    }

    private static void execute(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }

    private static Map<String, JsonArray> preservedTables(Connection connection) throws SQLException {
        Set<String> tables = new TreeSet<>(VISUALS.keySet());
        tables.addAll(SCALARS.keySet());
        tables.addAll(INVENTORIES.keySet());
        tables.add("item_template");
        Map<String, JsonArray> result = new TreeMap<>();
        for (String table : tables) result.put(table, query(connection, "SELECT * FROM " + table + " FOR UPDATE"));
        return result;
    }

    private static void changeIds(Connection connection, String table, String column, Map<Integer, Integer> changes) throws SQLException {
        // A single CASE statement applies a permutation exactly once. PKs are
        // staged into unused positive IDs first, so cyclic swaps cannot collide.
        if (changes.isEmpty()) return;
        StringBuilder sql = new StringBuilder("UPDATE " + table + " SET " + column + "=CASE " + column);
        List<Object> values = new ArrayList<>();
        for (var entry : changes.entrySet()) {
            sql.append(" WHEN ? THEN ?"); values.add(entry.getKey()); values.add(entry.getValue());
        }
        sql.append(" ELSE ").append(column).append(" END WHERE ").append(column).append(" IN (")
                .append(String.join(",", Collections.nCopies(changes.size(), "?"))).append(")");
        values.addAll(changes.keySet());
        execute(connection, sql.toString(), values.toArray());
    }

    private static void insertTemplate(Connection connection, int id, JsonObject row) throws SQLException {
        execute(connection, "INSERT INTO item_template(id,TYPE,gender,NAME,description,icon_id,part,is_up_to_up,power_require) VALUES(?,?,?,?,?,?,?,?,?)",
                id, number(row,"type"), number(row,"gender"), string(row,"name"), string(row,"description"),
                number(row,"icon_id"), number(row,"part"), number(row,"upgradable"), number(row,"power"));
    }

    /** Caller owns the transaction and must roll back on any failure. No DDL. */
    public static Plan apply(Connection connection, Path referencePath) throws Exception {
        if (connection.getAutoCommit()) throw new IllegalStateException("Item sync requires an offline transaction");
        requireTransactionalTables(connection);
        byte[] referenceBytes = Files.readAllBytes(referencePath);
        String hash = referenceHash(referenceBytes);
        JsonObject reference = JsonParser.parseString(new String(referenceBytes, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray state = query(connection, "SELECT reference_sha256 FROM item_catalog_id_sync WHERE id=1 FOR UPDATE");
        if (state.size() != 0) {
            if (!hash.equals(string(state.get(0).getAsJsonObject(), "reference_sha256"))) throw new IllegalStateException("Reference JSON changed after ID sync");
            assertReference(snapshot(connection), reference);
            return null;
        }
        Map<String, JsonArray> beforeTables = preservedTables(connection);
        JsonObject before = snapshot(connection);
        Plan plan = plan(before, reference);
        Map<Integer, JsonObject> items = index(before,"items");
        Set<Integer> used = new HashSet<>(plan.references.keySet());
        used.addAll(plan.references.values()); used.addAll(plan.sourceTargets.keySet());
        Map<Integer, Integer> staging = new TreeMap<>(), finalIds = new TreeMap<>();
        int next = Collections.max(used) + 1;
        for (var entry : plan.references.entrySet()) {
            if (entry.getKey().equals(entry.getValue())) continue;
            if (next > Short.MAX_VALUE) throw new IllegalStateException("Insufficient safe staging IDs");
            staging.put(entry.getKey(), next); finalIds.put(next++, entry.getValue());
        }
        changeIds(connection,"item_template","id",staging);
        changeIds(connection,"item_template","id",finalIds);
        for (var table : VISUALS.entrySet()) {
            changeIds(connection,table.getKey(),"id_temp",staging);
            changeIds(connection,table.getKey(),"id_temp",finalIds);
        }
        for (var table : SCALARS.entrySet()) for (String column : table.getValue()) {
            changeIds(connection,table.getKey(),column,staging);
            changeIds(connection,table.getKey(),column,finalIds);
        }
        for (var table : INVENTORIES.entrySet()) for (String column : table.getValue()) {
            for (JsonElement value : beforeTables.get(table.getKey())) {
                JsonObject row = value.getAsJsonObject();
                String old = row.get(column).isJsonNull() ? null : string(row,column);
                String updated = column.equals("reward") ? transformRewards(old,plan.references)
                        : transformItems(old,plan.references,column.equals("items") ? "id" : "temp_id");
                if (!Objects.equals(old,updated)) execute(connection,"UPDATE " + table.getKey() + " SET " + column + "=? WHERE id=?",updated,row.get("id").getAsLong());
            }
        }
        for (var entry : plan.clones.entrySet()) {
            int target = entry.getKey(), original = entry.getValue();
            insertTemplate(connection,target,plan.variants.getOrDefault(target,items.get(original)));
            for (var table : VISUALS.entrySet()) {
                String fields = String.join(",",table.getValue());
                execute(connection,"INSERT INTO " + table.getKey() + "(id_temp," + fields + ") SELECT ?," + fields
                        + " FROM " + table.getKey() + " WHERE id_temp=?",target,plan.references.get(original));
            }
        }
        for (JsonElement value : array(before,"sources")) {
            JsonObject row=value.getAsJsonObject();
            int target = SERVER.equals(string(row,"server")) && plan.sourceTargets.containsKey(number(row,"source_id"))
                    ? number(row,"source_id") : plan.references.getOrDefault(number(row,"id"),number(row,"id"));
            execute(connection,"UPDATE admin_catalog_item_source SET item_id=? WHERE source_server=? AND source_item_id=?",
                    target,string(row,"server"),number(row,"source_id"));
        }
        for (int source : plan.sourceTargets.keySet()) {
            boolean exists = false;
            for (JsonElement value : array(before,"sources")) {
                JsonObject row = value.getAsJsonObject();
                if (SERVER.equals(string(row,"server")) && number(row,"source_id")==source) exists = true;
            }
            if (!exists) {
                execute(connection,"INSERT INTO admin_catalog_item_source(source_server,source_item_id,item_id) VALUES(?,?,?)",SERVER,source,source);
            }
        }
        execute(connection,"DELETE FROM item_template_alias");
        // Only unoccupied, unambiguous aliases may remain in the current namespace.
        Set<Integer> live = new HashSet<>(plan.references.values()); live.addAll(plan.sourceTargets.keySet());
        for (var entry : plan.legacy.entrySet()) {
            execute(connection,"INSERT INTO item_template_legacy_id(legacy_id,item_id) VALUES(?,?)",entry.getKey(),entry.getValue());
            if (!live.contains(entry.getKey()) && entry.getKey() < entry.getValue()) {
                execute(connection,"INSERT INTO item_template_alias(old_id,item_id) VALUES(?,?)",entry.getKey(),entry.getValue());
            }
        }
        for (var entry : plan.behavior.entrySet()) execute(connection,
                "INSERT INTO item_template_behavior(item_id,behavior_id) VALUES(?,?)",entry.getKey(),entry.getValue());
        execute(connection,"UPDATE admin_editor_state SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,"
                + "item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1");
        verifyPreserved(connection,beforeTables,plan);
        assertReference(snapshot(connection),reference);
        execute(connection,"INSERT INTO item_catalog_id_sync(id,reference_sha256) VALUES(1,?)",hash);
        return plan;
    }

    private static void requireTransactionalTables(Connection connection) throws SQLException {
        try (ResultSet keys = connection.getMetaData().getExportedKeys(connection.getCatalog(), null, "item_template")) {
            if (keys.next()) throw new SQLException("Review foreign keys referencing item_template before renumbering");
        }
        String product=connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
        if (!product.contains("mysql") && !product.contains("mariadb")) return;
        Set<String> tables=new TreeSet<>(VISUALS.keySet());tables.addAll(SCALARS.keySet());tables.addAll(INVENTORIES.keySet());
        tables.addAll(List.of("item_template","item_template_alias","admin_catalog_item_source","admin_editor_state",
                "item_template_legacy_id","item_template_behavior","item_catalog_id_sync","schema_migrations"));
        for (String table:tables) {
            try (PreparedStatement statement=connection.prepareStatement(
                    "SELECT ENGINE FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=?")) {
                statement.setString(1,table);
                try (ResultSet rows=statement.executeQuery()) {
                    if (!rows.next() || !"InnoDB".equalsIgnoreCase(rows.getString(1))) {
                        throw new SQLException("Transactional InnoDB table required for item sync: "+table);
                    }
                }
            }
        }
    }

    private static void assertReference(JsonObject after, JsonObject reference) {
        Map<Integer,JsonObject> items=index(after,"items");
        for (var entry:index(reference,"items").entrySet()) {
            if (!matches(items.get(entry.getKey()),entry.getValue())) throw new IllegalStateException("Reference identity mismatch " + entry.getKey());
        }
    }

    private static Map<String,Integer> bag(JsonArray rows) {
        Map<String,Integer> result=new TreeMap<>();
        for (JsonElement row:rows) result.merge(row.toString(),1,Integer::sum);
        return result;
    }

    private static void verifyPreserved(Connection connection, Map<String,JsonArray> before, Plan plan) throws SQLException {
        for (var table:before.entrySet()) {
            String name=table.getKey();
            JsonArray expected=table.getValue().deepCopy();
            for (JsonElement value:expected) {
                JsonObject row=value.getAsJsonObject();
                List<String> columns = name.equals("item_template") ? List.of("id") : VISUALS.containsKey(name)
                        ? List.of("id_temp") : SCALARS.getOrDefault(name,List.of());
                for (String column:columns) {
                    int id=number(row,column);
                    row.addProperty(column,plan.references.getOrDefault(id,id));
                }
                for (String column:INVENTORIES.getOrDefault(name,List.of())) {
                    if (row.get(column).isJsonNull()) continue;
                    String original=string(row,column);
                    row.addProperty(column,column.equals("reward") ? transformRewards(original,plan.references)
                            : transformItems(original,plan.references,column.equals("items") ? "id" : "temp_id"));
                }
            }
            if (name.equals("item_template") || VISUALS.containsKey(name)) {
                String idColumn=name.equals("item_template") ? "id" : "id_temp";
                for (var clone:plan.clones.entrySet()) for (JsonElement original:table.getValue()) {
                    JsonObject base=original.getAsJsonObject();
                    if (number(base,idColumn)!=clone.getValue()) continue;
                    JsonObject copy=base.deepCopy(); copy.addProperty(idColumn,clone.getKey());
                    if (name.equals("item_template") && plan.variants.containsKey(clone.getKey())) {
                        JsonObject variant=plan.variants.get(clone.getKey());
                        copy.addProperty("name",string(variant,"name")); copy.addProperty("icon_id",number(variant,"icon_id"));
                    }
                    expected.add(copy);
                }
            }
            if (!bag(expected).equals(bag(query(connection,"SELECT * FROM " + name)))) {
                throw new IllegalStateException("Item sync verification failed for " + name + "; roll back transaction");
            }
        }
    }

    /** Metadata-only offline review; never connects to a database. */
    public static void main(String[] args) throws Exception {
        if (args.length!=3) throw new IllegalArgumentException("Usage: ItemCatalogIdMigration SNAPSHOT.json REFERENCE.json REPORT.json");
        JsonObject data=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        JsonObject reference=JsonParser.parseString(Files.readString(Path.of(args[1]))).getAsJsonObject();
        Plan plan=plan(data,reference);
        Files.writeString(Path.of(args[2]),JSON.toJson(plan),StandardCharsets.UTF_8);
        System.out.printf("Reference IDs: %d; moved existing items: %d; copied source variants: %d%n",plan.sourceTargets.size(),plan.moves.size(),plan.clones.size());
    }
}
