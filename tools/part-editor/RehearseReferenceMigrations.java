import com.google.gson.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** Rehearse V48/V49 on an in-memory copy of exported catalog metadata. */
public final class RehearseReferenceMigrations {
    public static void main(String[] args) throws Exception {
        JsonObject snapshot = JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        JsonObject original = snapshot.deepCopy();
        Map<String,String> schemas = new LinkedHashMap<>();
        schemas.put("item_template", "id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR,description VARCHAR,icon_id INT,part INT,is_up_to_up INT,power_require BIGINT");
        schemas.put("flag_bag", "id INT PRIMARY KEY,NAME VARCHAR,icon_id INT,icon_data VARCHAR,gold INT,gem INT");
        schemas.put("img_by_name", "id INT AUTO_INCREMENT PRIMARY KEY,NAME VARCHAR UNIQUE,n_frame INT");
        schemas.put("admin_editor_state", "id INT PRIMARY KEY,data_version INT,item_version INT");
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:reference_rehearsal;MODE=MySQL;DATABASE_TO_LOWER=TRUE");
                Statement sql = connection.createStatement()) {
            for (var table : schemas.entrySet()) {
                sql.execute("CREATE TABLE " + table.getKey() + "(" + table.getValue() + ")");
                JsonArray rows = snapshot.getAsJsonArray(table.getKey());
                for (JsonElement element : rows) {
                    JsonObject row = element.getAsJsonObject();
                    List<String> keys = new ArrayList<>(row.keySet());
                    for (String key : keys) if (!key.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Unexpected column");
                    String insert = "INSERT INTO " + table.getKey() + "(" + String.join(",", keys) + ") VALUES("
                            + String.join(",", Collections.nCopies(keys.size(), "?")) + ")";
                    try (PreparedStatement statement = connection.prepareStatement(insert)) {
                        for (int i = 0; i < keys.size(); i++) {
                            JsonElement value = row.get(keys.get(i));
                            statement.setString(i + 1, value.isJsonNull() ? null : value.getAsString());
                        }
                        statement.executeUpdate();
                    }
                }
                if (table.getKey().equals("img_by_name")) {
                    try (ResultSet result = sql.executeQuery("SELECT MAX(id)+1 FROM img_by_name")) {
                        result.next(); sql.execute("ALTER TABLE img_by_name ALTER COLUMN id RESTART WITH " + result.getInt(1));
                    }
                }
            }
            Path migrations = Files.isDirectory(Path.of("db/migrations")) ? Path.of("db/migrations") : Path.of("../db/migrations");
            for (String file : List.of("V48__complete_reference_aura_layers.sql", "V49__restore_unbound_reference_visuals.sql")) {
                String script = Files.readString(migrations.resolve(file)).replaceAll("(?m)^--.*$", "");
                for (String statement : script.split(";")) if (!statement.isBlank()) sql.execute(statement);
            }
            for (String table : schemas.keySet()) {
                JsonArray rows = new JsonArray();
                try (ResultSet data = sql.executeQuery("SELECT * FROM " + table + " ORDER BY id")) {
                    var fields = data.getMetaData();
                    while (data.next()) {
                        JsonObject row = new JsonObject();
                        for (int column = 1; column <= fields.getColumnCount(); column++) row.addProperty(fields.getColumnName(column), data.getString(column));
                        rows.add(row);
                    }
                }
                snapshot.add(table, rows);
            }
        }
        for (String table : List.of("part", "cai_trang", "mini_pet", "pet_follow", "head_avatar")) {
            if (!original.get(table).equals(snapshot.get(table))) throw new IllegalStateException("Unexpected change to " + table);
        }
        Files.writeString(Path.of(args[1]), new GsonBuilder().setPrettyPrinting().create().toJson(snapshot));
        System.out.println("Rehearsed in H2 memory: items=" + snapshot.getAsJsonArray("item_template").size()
                + " flags=" + snapshot.getAsJsonArray("flag_bag").size() + " names=" + snapshot.getAsJsonArray("img_by_name").size()
                + "; persistent database writes=0");
    }
}
