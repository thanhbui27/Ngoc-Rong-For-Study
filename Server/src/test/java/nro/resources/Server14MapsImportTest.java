package nro.resources;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.HashSet;
import javax.imageio.ImageIO;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.junit.Test;
import static org.junit.Assert.*;

public class Server14MapsImportTest {
    @Test public void allImportedTerrainsMatchTheirReferenceAndHaveValidEntryGround() throws Exception {
        var manifest=(JSONObject)JSONValue.parse(Files.readString(Path.of("resources/reference/server14/maps-import.json")));
        var maps=(JSONArray)manifest.get("maps"); assertEquals(33,maps.size());
        var ids=new HashSet<Integer>();
        for (Object value:maps) {
            JSONObject row=(JSONObject)value;
            int id=((Number)row.get("id")).intValue(),source=((Number)row.get("source_id")).intValue();
            assertTrue(ids.add(id)); assertFalse(id>=114 && id<=120); assertFalse(id==128 || id==181);
            byte[] terrain=Files.readAllBytes(Path.of("resources/map/"+id));
            byte[] packet=Files.readAllBytes(Path.of(String.format("resources/reference/server14/maps/%03d.bin",source)));
            int width=terrain[0]&255,height=terrain[1]&255;
            assertEquals(2+width*height,terrain.length);
            assertArrayEquals(terrain,Arrays.copyOfRange(packet,1,1+terrain.length));
            assertEquals(row.get("sha256"),HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(terrain)));
            int x=((Number)row.get("x")).intValue(),y=((Number)row.get("y")).intValue();
            assertTrue(x>=72 && x<(width-3)*24); assertTrue(y>=72 && y<(height-2)*24);
            assertTrue(terrain[2+(y/24)*width+x/24]>0);
            int tile=((Number)row.get("tile_id")).intValue();
            for (byte cell:Arrays.copyOfRange(terrain,2,terrain.length)) if (cell!=0) {
                assertTrue(Files.isRegularFile(Path.of("resources/normal/data/4/x4/t/"+tile+"$"+(cell&255)+".png")));
            }
        }
        assertEquals(78L,((JSONObject)((JSONArray)manifest.get("skipped")).get(0)).get("source_id"));
    }

    @Test public void newProfilesPreserveEveryExistingCollisionByteAndHaveImagesForEveryZoom() throws Exception {
        byte[] before=Files.readAllBytes(Path.of("resources/reference/server14/tile_set_info-before-map-import.bin"));
        byte[] after=Files.readAllBytes(Path.of("resources/ThanhBN/map/tile_set_info"));
        assertEquals(32,before[0]); assertEquals(36,after[0]);
        assertArrayEquals(Arrays.copyOfRange(before,1,before.length),Arrays.copyOfRange(after,1,before.length));
        for (int set=33;set<=36;set++) {
            int count=new int[]{34,42,52,50}[set-33];
            for (int tile=1;tile<=count;tile++) for (int zoom=1;zoom<=4;zoom++) {
                var image=ImageIO.read(Path.of("resources/normal/data/"+zoom+"/x"+zoom+"/t/"+set+"$"+tile+".png").toFile());
                assertNotNull(image); assertEquals(24*zoom,image.getWidth()); assertEquals(24*zoom,image.getHeight());
            }
        }
    }

    @Test public void migrationPreservesCustomMapsAndRollsBackOnAnyOccupiedTargetId() throws Exception {
        String migration=Files.readString(Path.of("../db/migrations/V60__import_remaining_server14_maps.sql"))
                .replaceAll("(?m)^--.*$","");
        try (var connection=DriverManager.getConnection("jdbc:h2:mem:server14maps;MODE=MySQL"); var sql=connection.createStatement()) {
            sql.execute("CREATE TABLE map_template(id INT PRIMARY KEY,NAME VARCHAR,data VARCHAR,zones INT,"
                    +"max_player INT,waypoints VARCHAR,mobs VARCHAR,npcs VARCHAR,effect_noel VARCHAR,eff_event VARCHAR,effect VARCHAR)");
            sql.execute("INSERT INTO map_template(id,NAME) VALUES(165,'custom map'),(199,'occupied terrain')");
            connection.setAutoCommit(false);
            try {
                for (String statement:migration.split(";")) if (!statement.isBlank()) sql.execute(statement);
                fail("Occupied remapped terrain must abort the whole import");
            } catch (SQLException expected) { connection.rollback(); }
            try (var rows=sql.executeQuery("SELECT COUNT(*) FROM map_template")) { assertTrue(rows.next()); assertEquals(2,rows.getInt(1)); }
            sql.execute("DELETE FROM map_template WHERE id=199"); connection.commit();
            for (int run=0;run<2;run++) {
                for (String statement:migration.split(";")) if (!statement.isBlank()) sql.execute(statement);
                connection.commit();
            }
            try (var rows=sql.executeQuery("SELECT COUNT(*) FROM map_template")) { assertTrue(rows.next()); assertEquals(34,rows.getInt(1)); }
            try (var rows=sql.executeQuery("SELECT NAME FROM map_template WHERE id=165")) { assertTrue(rows.next()); assertEquals("custom map",rows.getString(1)); }
            try (var rows=sql.executeQuery("SELECT NAME FROM map_template WHERE id=198")) { assertTrue(rows.next()); assertEquals("Thánh địa Kaio",rows.getString(1)); }
            try (var rows=sql.executeQuery("SELECT COUNT(*) FROM map_template WHERE mobs<>'[]' OR zones<>1")) { assertTrue(rows.next()); assertEquals(0,rows.getInt(1)); }
        }
    }
}
