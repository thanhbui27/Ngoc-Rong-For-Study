package nro.db;

import com.google.gson.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class InventoryAssetIdentityTest {
    private final JsonObject plan = JsonParser.parseString(Files.readString(
            Path.of("../tools/part-editor/item-icon-identity-repairs.json"))).getAsJsonObject();
    public InventoryAssetIdentityTest() throws Exception { }

    private Connection fixture() throws Exception {
        Connection c = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL");
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,NAME VARCHAR,icon_id INT,part INT)");
            s.execute("CREATE TABLE part(id INT PRIMARY KEY,TYPE INT,DATA VARCHAR)");
            s.execute("CREATE TABLE flag_bag(id INT PRIMARY KEY,NAME VARCHAR,icon_id INT,icon_data VARCHAR,gold INT,gem INT)");
            s.execute("CREATE TABLE cai_trang(id_temp INT PRIMARY KEY,head INT,body INT,leg INT,bag INT)");
            s.execute("CREATE TABLE mini_pet(id_temp INT PRIMARY KEY,head INT,body INT,leg INT)");
            s.execute("CREATE TABLE head_avatar(head_id INT PRIMARY KEY,avatar_id INT)");
            s.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            s.execute("INSERT INTO admin_editor_state VALUES(1,42,40)");
            s.execute("INSERT INTO item_template VALUES(42,27,'Unrelated user item',15012,-1)");
        }
        for (JsonElement e : plan.getAsJsonArray("item_repairs")) {
            JsonObject r=e.getAsJsonObject(), b=r.getAsJsonObject("before");
            try (PreparedStatement s=c.prepareStatement("INSERT INTO item_template VALUES(?,?,?,?,?)")) {
                s.setInt(1,r.get("item_id").getAsInt());s.setInt(2,r.get("type").getAsInt());
                s.setString(3,r.get("name").getAsString());s.setInt(4,b.get("icon_id").getAsInt());
                s.setInt(5,b.has("part")?b.get("part").getAsInt():-1);s.executeUpdate();
            }
        }
        for (JsonElement e:plan.getAsJsonArray("appearance_repairs")) {
            JsonObject r=e.getAsJsonObject();if(r.get("before").isJsonNull())continue;
            JsonObject b=r.getAsJsonObject("before");List<String> keys=new ArrayList<>(b.keySet());
            try(PreparedStatement s=c.prepareStatement("INSERT INTO "+r.get("table").getAsString()+"("+String.join(",",keys)+") VALUES("+String.join(",",Collections.nCopies(keys.size(),"?"))+")")) {
                for(int i=0;i<keys.size();i++)s.setString(i+1,b.get(keys.get(i)).getAsString());s.executeUpdate();
            }
        }
        return c;
    }
    private void apply(Connection c) throws Exception {
        String script=Files.readString(Path.of("../db/migrations/V50__restore_custom_inventory_icon_identities.sql")).replaceAll("(?m)^--.*$","");
        c.setAutoCommit(false);
        try(Statement s=c.createStatement()) {
            for(String sql:script.split(";"))if(!sql.isBlank())s.execute(sql);
            c.commit();
        } catch(Exception e) {c.rollback();throw e;}
    }
    private int scalar(Connection c,String query)throws Exception {
        try(Statement s=c.createStatement();ResultSet r=s.executeQuery(query)){assertTrue(r.next());return r.getInt(1);}
    }
    @Test public void migrationPreservesItemIdsAndUpdatesMatchingIdentitiesOnly()throws Exception {
        try(Connection c=fixture()) {
            for(int run=0;run<2;run++) {
                apply(c);
                assertEquals(plan.getAsJsonArray("item_repairs").size()+1,scalar(c,"SELECT COUNT(*) FROM item_template"));
                assertEquals(15012,scalar(c,"SELECT icon_id FROM item_template WHERE id=42"));
                for(JsonElement e:plan.getAsJsonArray("item_repairs")) {
                    JsonObject row=e.getAsJsonObject();int id=row.get("item_id").getAsInt();
                    try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM item_template WHERE id="+id)) {
                        assertTrue(r.next());assertEquals(row.get("name").getAsString(),r.getString("NAME"));
                        assertEquals(row.get("type").getAsInt(),r.getInt("TYPE"));
                        for(var a:row.getAsJsonObject("after").entrySet())assertEquals(a.getValue().getAsInt(),r.getInt(a.getKey()));
                    }
                }
                assertEquals(plan.getAsJsonArray("parts").size(),scalar(c,"SELECT COUNT(*) FROM part"));
                assertEquals(4,scalar(c,"SELECT COUNT(*) FROM flag_bag"));
                assertEquals(5,scalar(c,"SELECT COUNT(*) FROM head_avatar"));
                assertEquals(1448,scalar(c,"SELECT head FROM mini_pet WHERE id_temp=1044"));
                assertEquals(1445,scalar(c,"SELECT head FROM mini_pet WHERE id_temp=1047"));
            }
        }
    }
    @Test public void editedItemOrOccupiedPartAbortsWithoutPartialWrites()throws Exception {
        for(boolean occupied:new boolean[]{false,true})try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute(occupied?"INSERT INTO part VALUES(2688,0,'user part')":"UPDATE item_template SET NAME='User rename' WHERE id=2001");
            try {apply(c);fail("Conflicting metadata must abort");}catch(SQLException expected) { }
            assertEquals(15019,scalar(c,"SELECT icon_id FROM item_template WHERE id=2011"));
            assertEquals(0,scalar(c,"SELECT COUNT(*) FROM flag_bag"));
            assertEquals(42,scalar(c,"SELECT data_version FROM admin_editor_state WHERE id=1"));
            assertEquals(occupied?1:0,scalar(c,"SELECT COUNT(*) FROM part"));
        }
    }
    @Test public void importedImagesMatchReviewedBytesAtEveryZoom()throws Exception {
        Set<Integer> ids=new HashSet<>();
        for(String group:List.of("aliases","recovered_images"))for(JsonElement e:plan.getAsJsonArray(group)) {
            JsonObject row=e.getAsJsonObject();int id=row.get("icon_id").getAsInt();
            assertTrue(id>=0 && id<Short.MAX_VALUE);assertTrue("Duplicate image namespace",ids.add(id));
            assertEquals(4,row.getAsJsonArray("files").size());
            for(JsonElement entry:row.getAsJsonArray("files")) {
                JsonObject file=entry.getAsJsonObject();Path path=Path.of("..").resolve(file.get("path").getAsString());
                assertEquals(file.get("sha256").getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))));
                var image=ImageIO.read(path.toFile());assertNotNull(image);assertTrue(image.getWidth()>0 && image.getHeight()>0);
            }
        }
        for(JsonElement e:plan.getAsJsonArray("flags")) {
            String[] frames=e.getAsJsonObject().get("icon_data").getAsString().split(",");assertEquals(6,frames.length);
            for(String frame:frames)assertTrue(ids.contains(Integer.parseInt(frame)));
        }
    }

    @Test public void correctedZoomsHaveLogicalDimensionsAndInvalidateClientCache()throws Exception {
        JsonArray repairs=JsonParser.parseString(Files.readString(Path.of("../tools/part-editor/icon-zoom-identity-repairs.json"))).getAsJsonArray();
        for(JsonElement e:repairs) {
            JsonObject row=e.getAsJsonObject();String sourcePath=row.get("source").getAsString();
            assertFalse("Manifest source paths must also resolve on Linux: "+sourcePath,sourcePath.contains("\\"));
            Path source=Path.of("..").resolve(sourcePath);
            assertEquals(row.get("source_sha256").getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source))));
            var master=ImageIO.read(source.toFile());int masterZoom=row.get("master_zoom").getAsInt();
            for(JsonElement f:row.getAsJsonArray("files")) {
                JsonObject file=f.getAsJsonObject();Path path=Path.of("..").resolve(file.get("path").getAsString());byte[] png=Files.readAllBytes(path);var image=ImageIO.read(path.toFile());
                assertEquals(file.get("sha256").getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png)));
                assertEquals(file.get("width").getAsInt(),image.getWidth());assertEquals(file.get("height").getAsInt(),image.getHeight());
                int zoom=Integer.parseInt(path.getParent().getParent().getFileName().toString());
                assertEquals(Math.round(master.getWidth()*zoom/(double)masterZoom),image.getWidth());
                assertEquals(Math.round(master.getHeight()*zoom/(double)masterZoom),image.getHeight());
                assertNotEquals(file.get("old_cache_version").getAsInt(),png.length%127);
            }
        }
    }

    @Test public void duplicateWitchBroomReusesExistingAnimationWithoutChangingItsItemId()throws Exception {
        try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute("INSERT INTO item_template VALUES(1263,11,'Chổi Phù Thủy',20039,-1)");
            s.execute("INSERT INTO flag_bag VALUES(115,'Chổi phù thủy',10601,'32615,32616,32617,32618,32619,32620,32621,32622',-1,-1)");
            String migration=Files.readString(Path.of("../db/migrations/V51__reuse_verified_witch_broom_animation.sql")).replaceAll("(?m)^--.*$","");
            for(int run=0;run<2;run++) {
                for(String sql:migration.split(";"))if(!sql.isBlank())s.execute(sql);
                assertEquals(10601,scalar(c,"SELECT icon_id FROM item_template WHERE id=1263"));
                assertEquals(115,scalar(c,"SELECT part FROM item_template WHERE id=1263"));
                assertEquals(1,scalar(c,"SELECT COUNT(*) FROM flag_bag"));
            }
        }
    }

    @Test public void namedReaperRestoresOnlyItsIconAndEightFrameAtlas()throws Exception {
        String script=Files.readString(Path.of("../db/migrations/V54__restore_verified_reaper_pet_animation.sql"))
                .replaceAll("(?m)^--.*$","");
        for(boolean conflict:new boolean[]{false,true})try(Connection c=fixture();Statement s=c.createStatement()) {
            s.execute("CREATE TABLE pet_follow(id_temp INT PRIMARY KEY,icon INT,width INT,height INT,frame INT)");
            s.execute("INSERT INTO item_template VALUES(2054,72,'Tử Thần 2',18293,-1),(1849,5,'Cải trang Test',15327,-1)");
            s.execute("INSERT INTO pet_follow VALUES(2054,18292,75,75,"+(conflict?9:8)+"),(42,18292,75,75,8)");
            c.setAutoCommit(false);
            if(conflict) {
                try {for(String sql:script.split(";"))if(!sql.isBlank())s.execute(sql);fail("Changed animation contract must abort");}
                catch(SQLException expected) {c.rollback();}
                assertEquals(18293,scalar(c,"SELECT icon_id FROM item_template WHERE id=2054"));
                assertEquals(18292,scalar(c,"SELECT icon FROM pet_follow WHERE id_temp=2054"));
            } else for(int run=0;run<2;run++) {
                for(String sql:script.split(";"))if(!sql.isBlank())s.execute(sql);
                c.commit();
                assertEquals(32372,scalar(c,"SELECT icon_id FROM item_template WHERE id=2054"));
                assertEquals(32371,scalar(c,"SELECT icon FROM pet_follow WHERE id_temp=2054"));
                assertEquals(8,scalar(c,"SELECT frame FROM pet_follow WHERE id_temp=2054"));
                assertEquals(18292,scalar(c,"SELECT icon FROM pet_follow WHERE id_temp=42"));
                assertEquals(15327,scalar(c,"SELECT icon_id FROM item_template WHERE id=1849"));
            }
        }
        JsonObject manifest=JsonParser.parseString(Files.readString(Path.of("../tools/part-editor/item-asset-identity-followups.json"))).getAsJsonObject();
        int checked=0;
        for(JsonElement entry:manifest.getAsJsonArray("aliases")) {
            JsonObject alias=entry.getAsJsonObject();if(alias.get("item_id").getAsInt()!=2054)continue;
            for(JsonElement e:alias.getAsJsonArray("files")) {
                JsonObject file=e.getAsJsonObject();Path path=Path.of("..").resolve(file.get("path").getAsString());
                assertEquals(file.get("sha256").getAsString(),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))));
                var image=ImageIO.read(path.toFile());assertNotNull(image);
                if(alias.get("role").getAsString().equals("sprite")) {
                    int zoom=Integer.parseInt(path.getParent().getParent().getFileName().toString());
                    assertEquals(75*zoom,image.getWidth());assertEquals(75*zoom*8,image.getHeight());
                    Set<Integer> frames=new HashSet<>();
                    for(int f=0;f<8;f++) {
                        int[] pixels=image.getRGB(0,f*75*zoom,75*zoom,75*zoom,null,0,75*zoom);
                        assertTrue(Arrays.stream(pixels).anyMatch(pixel -> (pixel>>>24)>0));
                        frames.add(Arrays.hashCode(pixels));
                    }
                    assertEquals(8,frames.size());
                }
                checked++;
            }
        }
        assertEquals(8,checked);
    }
}
