package nro.resources;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.HashSet;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import javax.imageio.ImageIO;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.junit.Test;
import static org.junit.Assert.*;

public class Server14MapsImportTest {
    private static void apply(java.sql.Connection connection,String filename) throws Exception {
        String source=Files.readString(Path.of("../db/migrations/"+filename)).replaceAll("(?m)^--.*$","");
        try (var sql=connection.createStatement()) {
            for (String statement:source.split(";")) if (!statement.isBlank()) sql.execute(statement);
        }
    }

    @Test public void populationIsIdempotentPreservesCustomSpawnsAndRejectsOccupiedMobIds() throws Exception {
        try (var connection=DriverManager.getConnection("jdbc:h2:mem:server14population;MODE=MySQL");var sql=connection.createStatement()) {
            sql.execute("CREATE TABLE map_template(id INT PRIMARY KEY,NAME VARCHAR,data VARCHAR,zones INT,"
                    +"max_player INT,waypoints VARCHAR,mobs VARCHAR,npcs VARCHAR,effect_noel VARCHAR,eff_event VARCHAR,effect VARCHAR)");
            sql.execute("CREATE TABLE mob_template(id INT PRIMARY KEY,TYPE INT,NAME VARCHAR,hp INT,range_move INT,"
                    +"speed INT,dart_type INT,percent_dame INT,percent_tiem_nang INT)");
            apply(connection,"V60__import_remaining_server14_maps.sql");
            sql.execute("INSERT INTO mob_template(id,NAME) VALUES(82,'Mộc nhân'),(83,'Ngựa Chín Lmao'),(87,'custom mob')");
            sql.execute("UPDATE map_template SET mobs='custom spawn' WHERE id=95");
            connection.setAutoCommit(false);
            try { apply(connection,"V61__populate_imported_maps.sql");fail("Conflicting mob ID must abort"); }
            catch(SQLException expected) { connection.rollback(); }
            try(var row=sql.executeQuery("SELECT COUNT(*) FROM mob_template WHERE id=86")) { assertTrue(row.next());assertEquals(0,row.getInt(1)); }
            sql.execute("DELETE FROM mob_template WHERE id=87");connection.commit();
            for(int run=0;run<2;run++) { apply(connection,"V61__populate_imported_maps.sql");connection.commit(); }
            var manifest=(JSONObject)JSONValue.parse(Files.readString(Path.of("resources/reference/server14/maps-import.json")));
            for(Object value:(JSONArray)manifest.get("maps")) {
                var map=(JSONObject)value;int id=((Number)map.get("id")).intValue();
                try(var row=sql.executeQuery("SELECT mobs FROM map_template WHERE id="+id)) {
                    assertTrue(row.next());assertEquals(id==95 ? "custom spawn" : map.get("mobs").toString(),row.getString(1));
                }
            }
            try(var row=sql.executeQuery("SELECT NAME,hp,TYPE FROM mob_template WHERE id=87")) {
                assertTrue(row.next());assertEquals("Jinai",row.getString(1));assertEquals(6000000,row.getInt(2));assertEquals(4,row.getInt(3));
            }
            try(var row=sql.executeQuery("SELECT NAME FROM mob_template WHERE id=82")) { assertTrue(row.next());assertEquals("Mộc nhân",row.getString(1)); }
            try(var row=sql.executeQuery("SELECT NAME FROM mob_template WHERE id=83")) { assertTrue(row.next());assertEquals("Ngựa Chín Lmao",row.getString(1)); }
            try(var row=sql.executeQuery("SELECT COUNT(*) FROM mob_template WHERE id BETWEEN 86 AND 93")) { assertTrue(row.next());assertEquals(8,row.getInt(1)); }
        }
    }

    @Test public void decorationPacketsHaveValidImagesCoordinatesAndNoExtraProtocolBytes() throws Exception {
        int[] images,dx,dy;
        try(var data=new DataInputStream(Files.newInputStream(Path.of("resources/bg_data")))) {
            int count=data.readUnsignedShort();images=new int[count];dx=new int[count];dy=new int[count];
            for(int i=0;i<count;i++) {
                images[i]=data.readUnsignedShort();data.readByte();dx[i]=data.readShort();dy[i]=data.readShort();
                data.skipNBytes(data.readUnsignedByte()*2L);
            }
            assertEquals(-1,data.read());
        }
        var manifest=(JSONObject)JSONValue.parse(Files.readString(Path.of("resources/reference/server14/maps-import.json")));
        var maps=new java.util.ArrayList<>((JSONArray)manifest.get("maps"));maps.addAll((JSONArray)manifest.get("additional_decorated_maps"));
        var sizes=new java.util.HashMap<Integer,int[]>();
        for(Object value:maps) {
            var row=(JSONObject)value;int id=((Number)row.get("id")).intValue();
            int width=((Number)row.get("width")).intValue()*24,height=((Number)row.get("height")).intValue()*24;
            var expected=(JSONArray)row.get("decorations");assertTrue(expected.size()>=4);
            try(var data=new DataInputStream(Files.newInputStream(Path.of("resources/ThanhBN/map/item_bg_map_data/"+id)))) {
                assertEquals(expected.size(),data.readUnsignedShort());
                for(Object item:expected) {
                    var coordinates=(JSONArray)item;int template=data.readUnsignedShort(),x=data.readShort()*24,y=data.readShort()*24;
                    assertEquals(((Number)coordinates.get(0)).intValue(),template);
                    assertEquals(((Number)coordinates.get(1)).intValue()*24,x);assertEquals(((Number)coordinates.get(2)).intValue()*24,y);
                    assertTrue(template<images.length);int image=images[template];
                    if(!sizes.containsKey(image)) {
                        for(int zoom=1;zoom<=4;zoom++) {
                            var png=ImageIO.read(Path.of("resources/normal/image/"+zoom+"/bg/"+image+".png").toFile());
                            assertNotNull(png);assertTrue(png.getWidth()>0 && png.getHeight()>0);
                            if(zoom==4)sizes.put(image,new int[]{(png.getWidth()+3)/4,(png.getHeight()+3)/4});
                        }
                    }
                    assertTrue(x+dx[template]>=0 && y+dy[template]>=0);
                    assertTrue(x+dx[template]+sizes.get(image)[0]<=width && y+dy[template]+sizes.get(image)[1]<=height);
                }
                assertEquals(-1,data.read());
            }
        }
    }

    @Test public void monsterPacketsSupportNormalClientActionsAndInheritOrdinaryDropRates() throws Exception {
        var references=(JSONArray)JSONValue.parse(Files.readString(Path.of("resources/reference/server14/mob86-93-frames.json")));
        for(Object value:references) {
            var source=(JSONObject)value;int id=((Number)source.get("mobTemplateId")).intValue();
            for(int zoom=1;zoom<=4;zoom++) try(var packet=new DataInputStream(Files.newInputStream(Path.of("mob/x"+zoom+"/"+id)))) {
                assertEquals(2,packet.readByte());
                byte[] sprite=packet.readNBytes(packet.readInt());
                int[][] rects;
                try(var data=new DataInputStream(new ByteArrayInputStream(sprite))) {
                    rects=new int[data.readUnsignedByte()][4];assertEquals(((JSONArray)source.get("rects")).size(),rects.length);
                    for(int i=0;i<rects.length;i++) {
                        assertEquals(i,data.readUnsignedByte());rects[i]=new int[]{data.readUnsignedShort(),data.readUnsignedShort(),data.readUnsignedByte(),data.readUnsignedByte()};
                    }
                    int frames=data.readUnsignedShort();assertTrue(frames>=10);assertEquals(((JSONArray)source.get("frames")).size(),frames);
                    for(int f=0;f<frames;f++) {
                        int pieces=data.readUnsignedByte();if(f<10)assertTrue(pieces>0);
                        for(int p=0;p<pieces;p++) {data.readShort();data.readShort();assertTrue(data.readUnsignedByte()<rects.length);}
                    }
                    int count=data.readUnsignedShort();
                    for(int i=0;i<count;i++) {int frame=data.readShort();assertTrue(frame<frames);}
                    assertEquals(-1,data.read());
                }
                var image=ImageIO.read(new ByteArrayInputStream(packet.readNBytes(packet.readInt())));assertNotNull(image);
                assertEquals(((Number)source.get("sheetW")).intValue()*zoom/4,image.getWidth());
                assertEquals(((Number)source.get("sheetH")).intValue()*zoom/4,image.getHeight());
                for(int[] rect:rects) {
                    assertTrue((rect[0]+rect[2])*zoom<=image.getWidth());assertTrue((rect[1]+rect[3])*zoom<=image.getHeight());
                }
                assertEquals(0,packet.readUnsignedByte());assertEquals(-1,packet.read());
            }
        }
        for(String filename:new String[]{"spl_nr_dnc.txt","vang.txt"}) {
            var lines=Files.readAllLines(Path.of("resources/ThanhBN/data/data_mob_reward/"+filename));
            String baseline=lines.stream().filter(line->line.startsWith("{78}|")).findFirst().orElseThrow().split("\\|",2)[1];
            if(filename.equals("vang.txt"))baseline=baseline.replaceFirst("\\{\\[[^]]*\\]","{[-1]");
            for(int id:new int[]{86,87,88,89,90,91,92,93,95}) {
                var matches=lines.stream().filter(line->line.startsWith("{"+id+"}|")).toList();assertEquals(1,matches.size());
                assertEquals(baseline,matches.get(0).split("\\|",2)[1]);
            }
        }
    }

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
