package nro.db;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.HashMap;
import javax.imageio.ImageIO;
import nro.models.item.VisualEquipment;
import nro.resources.EffectAssetResolver;
import nro.server.Manager;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReferenceEffectAssetsTest {
    private static final int[] AURAS = {2, 6, 7, 8, 31};

    @Test public void titleLoopsContainDrawableFramesAtEveryZoom() throws Exception {
        // Type-4 titles use the flat sequence; action terminators become blank ticks.
        for (int id : new int[] {84, 215, 219}) for (int zoom = 1; zoom <= 4; zoom++) {
            try (var input = new DataInputStream(Files.newInputStream(
                    Path.of("Eff/effect/x" + zoom + "/data/DataEffect_" + id)))) {
                input.skipNBytes(input.readUnsignedByte() * 5L);
                int frames = input.readUnsignedShort();
                for (int frame = 0; frame < frames; frame++) {
                    input.skipNBytes(input.readUnsignedByte() * 5L);
                }
                int length = input.readUnsignedShort();
                assertTrue(length > frames);
                var seen = new java.util.HashSet<Integer>();
                for (int tick = 0; tick < length; tick++) {
                    int frame = input.readShort();
                    assertTrue("title " + id + " x" + zoom + " tick " + tick,
                            frame >= 0 && frame < frames);
                    seen.add(frame);
                }
                assertEquals(frames, seen.size());
            }
        }
    }

    @Test public void migrationEnablesCapturedAurasAndPreservesCustomLayers() throws Exception {
        String migration = Files.readString(Path.of("../db/migrations/V48__complete_reference_aura_layers.sql"))
                .replaceAll("(?m)^--.*$", "");
        var previous = new HashMap<>(Manager.IMAGES_BY_NAME);
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:reference_auras;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE img_by_name(id INT AUTO_INCREMENT PRIMARY KEY,NAME VARCHAR UNIQUE,n_frame INT)");
            for (int aura : AURAS) {
                sql.execute("INSERT INTO img_by_name(NAME,n_frame) VALUES('aura_" + aura + "_0',4)");
            }
            for (int run = 0; run < 2; run++) {
                for (String statement : migration.split(";")) {
                    if (!statement.isBlank()) sql.execute(statement);
                }
                Manager.IMAGES_BY_NAME.clear();
                try (var rows = sql.executeQuery("SELECT NAME,n_frame FROM img_by_name")) {
                    while (rows.next()) Manager.IMAGES_BY_NAME.put(rows.getString(1), rows.getByte(2));
                }
                assertEquals(10, Manager.IMAGES_BY_NAME.size());
                for (int aura : AURAS) assertTrue("aura " + aura, VisualEquipment.namedPair("aura_", aura));
                assertFalse(VisualEquipment.namedPair("aura_", 11));
                assertFalse(VisualEquipment.namedPair("aura_", 12));
            }
            sql.execute("UPDATE img_by_name SET n_frame=6 WHERE NAME='aura_6_1'");
            sql.execute("DELETE FROM img_by_name WHERE NAME IN('aura_7_0','aura_7_1','aura_8_1')");
            sql.execute("UPDATE img_by_name SET n_frame=2 WHERE NAME='aura_8_0'");
            for (String statement : migration.split(";")) {
                if (!statement.isBlank()) sql.execute(statement);
            }
            try (var rows = sql.executeQuery("SELECT n_frame FROM img_by_name WHERE NAME='aura_6_1'")) {
                assertTrue(rows.next());
                assertEquals(6, rows.getInt(1));
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM img_by_name WHERE NAME IN('aura_7_1','aura_8_1')")) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        } finally {
            Manager.IMAGES_BY_NAME.clear();
            Manager.IMAGES_BY_NAME.putAll(previous);
        }
    }

    @Test public void singleLayerAurasKeepVisibleArtworkAndAnEmptyFrontAtEveryZoom() throws Exception {
        for (int aura : AURAS) for (int zoom = 1; zoom <= 4; zoom++) {
            Path folder = Path.of("resources/ThanhBN/img_by_name/x" + zoom);
            var base = ImageIO.read(folder.resolve("aura_" + aura + "_0.png").toFile());
            assertNotNull(base);
            assertEquals(0, base.getHeight() % 4);
            assertTrue(base.getColorModel().hasAlpha());
            boolean visible = false;
            for (int y = 0; y < base.getHeight() && !visible; y++) {
                for (int x = 0; x < base.getWidth(); x++) {
                    if ((base.getRGB(x, y) >>> 24) != 0) { visible = true; break; }
                }
            }
            assertTrue("Missing artwork: " + aura + " x" + zoom, visible);
            var front = ImageIO.read(folder.resolve("aura_" + aura + "_1.png").toFile());
            assertNotNull(front);
            for (int y = 0; y < front.getHeight(); y++) for (int x = 0; x < front.getWidth(); x++) {
                assertEquals(0, front.getRGB(x, y) >>> 24);
            }
        }
    }

    @Test public void effect59HasNativeMatchingDataAndAtlasAtAllZooms() throws Exception {
        byte[] definition = Files.readAllBytes(Path.of("Eff/effect/x1/data/DataEffect_59"));
        for (int zoom = 1; zoom <= 4; zoom++) {
            var asset = EffectAssetResolver.load(Path.of("Eff/effect"), 59, zoom);
            assertEquals(zoom, asset.sourceZoom);
            assertArrayEquals(definition, asset.data);
            assertArrayEquals(Files.readAllBytes(Path.of("resources/normal/image/" + zoom + "/effect/59.png")), asset.png);
            var image = ImageIO.read(new ByteArrayInputStream(asset.png));
            assertTrue(image.getWidth() >= 167 * zoom);
            assertTrue(image.getHeight() >= 168 * zoom);
        }
    }

    @Test public void unboundFlagTemplatesAreRestoredWithoutChangingCostumeIdentities() throws Exception {
        String migration = Files.readString(Path.of("../db/migrations/V49__restore_unbound_reference_visuals.sql"))
                .replaceAll("(?m)^--.*$", "");
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:reference_flags;MODE=MySQL");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,gender INT,NAME VARCHAR,description VARCHAR,icon_id INT,part INT,is_up_to_up INT,power_require INT)");
            sql.execute("CREATE TABLE flag_bag(id INT PRIMARY KEY,NAME VARCHAR,icon_id INT,icon_data VARCHAR,gold INT,gem INT)");
            sql.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            sql.execute("INSERT INTO admin_editor_state VALUES(1,119,120)");
            sql.execute("INSERT INTO flag_bag(id,icon_data) VALUES(59,'9487, 9488'),(83,'14049, 14050, 14051, 14052, 14053, 14054'),"
                    + "(97,'20467,20468,20469,20470,20471,20472,20473,20474,20475'),(210,'30502,30503,30504,30505,30506,30507')");
            sql.execute("INSERT INTO item_template VALUES(1277,5,3,'existing costume','',1,-1,0,0),(2104,5,3,'other costume','',2,-1,0,0),"
                    + "(1278,11,3,'Thổ thần Hinatu','',14055,78,0,0),(1279,11,3,'Thổ thần Kamatsu','',14062,79,0,0)");
            for (int run = 0; run < 2; run++) {
                for (String statement : migration.split(";")) if (!statement.isBlank()) sql.execute(statement);
                try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template")) {
                    assertTrue(rows.next());
                    assertEquals(8, rows.getInt(1));
                }
                try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id IN(1277,2104) AND TYPE=5 AND part=-1")) {
                    assertTrue(rows.next());
                    assertEquals(2, rows.getInt(1));
                }
                try (var rows = sql.executeQuery("SELECT id,TYPE,icon_id,part FROM item_template WHERE id>=3114 ORDER BY id")) {
                    for (int[] expected : new int[][]{{3114,11,9487,59},{3115,11,14048,220},{3116,11,20489,97},{3117,39,30508,219}}) {
                        assertTrue(rows.next());
                        for (int column = 0; column < 4; column++) assertEquals(expected[column], rows.getInt(column + 1));
                    }
                    assertFalse(rows.next());
                }
                try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id IN(1278,1279) AND TYPE=11 AND part=220")) {
                    assertTrue(rows.next());
                    assertEquals(2, rows.getInt(1));
                }
            }
            // Equivalent visuals owned under another ID must be reused.
            sql.execute("DELETE FROM item_template WHERE id=3115");
            sql.execute("INSERT INTO item_template VALUES(32000,11,3,'custom same visual','',14048,77,0,0)");
            for (String statement : migration.split(";")) if (!statement.isBlank()) sql.execute(statement);
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM item_template WHERE id=3115")) {
                assertTrue(rows.next());
                assertEquals(0, rows.getInt(1));
            }
        }
    }

    @Test public void title219ContainsEveryOriginalTitlePixelAtNativeZooms() throws Exception {
        assertCompositeDefinition(219, 6, 52, 20, 1, -26, -85);
        for (int zoom = 1; zoom <= 4; zoom++) {
            var asset = EffectAssetResolver.load(Path.of("Eff/effect"), 219, zoom);
            assertEquals(zoom, asset.sourceZoom);
            var atlas = ImageIO.read(new ByteArrayInputStream(asset.png));
            assertEquals(52 * zoom, atlas.getWidth());
            assertEquals(120 * zoom, atlas.getHeight());
            for (int frame = 0; frame < 6; frame++) {
                var original = ImageIO.read(Path.of("resources/normal/image/" + zoom + "/icon/" + (30502 + frame) + ".png").toFile());
                for (int y = 0; y < original.getHeight(); y++) for (int x = 0; x < original.getWidth(); x++) {
                    int pixel = original.getRGB(x, y);
                    if (x >= 16 * zoom && x < 68 * zoom && y >= 4 * zoom && y < 24 * zoom) {
                        assertEquals(pixel, atlas.getRGB(x - 16 * zoom, frame * 20 * zoom + y - 4 * zoom));
                    } else assertEquals(0, pixel >>> 24);
                }
            }
        }
    }

    private void assertCompositeDefinition(int id, int frames, int width, int height, int columns, int dx, int dy) throws Exception {
        try (var data = new java.io.DataInputStream(Files.newInputStream(Path.of("Eff/effect/x1/data/DataEffect_" + id)))) {
            assertEquals(frames, data.readUnsignedByte());
            for (int i = 0; i < frames; i++) {
                assertEquals(i, data.readUnsignedByte());
                assertEquals(i % columns * width, data.readUnsignedByte());
                assertEquals(i / columns * height, data.readUnsignedByte());
                assertEquals(width, data.readUnsignedByte());
                assertEquals(height, data.readUnsignedByte());
            }
            assertEquals(frames, data.readShort());
            for (int i = 0; i < frames; i++) {
                assertEquals(1, data.readUnsignedByte());
                assertEquals(dx, data.readShort());
                assertEquals(dy, data.readShort());
                assertEquals(i, data.readUnsignedByte());
            }
            int count = data.readShort();
            if (id == 220) {
                var actions = new HashMap<Integer, java.util.List<Integer>>();
                var pending = new java.util.ArrayList<Integer>();
                for (int i = 0; i < count; i++) {
                    int value = data.readShort();
                    if (value < 0) { actions.put(-500-value, new java.util.ArrayList<>(pending)); pending.clear(); }
                    else { assertTrue(value < frames); pending.add(value); }
                }
                assertTrue(pending.isEmpty());
                assertEquals(java.util.Set.of(0,1), new java.util.HashSet<>(actions.get(1)));
                assertEquals(java.util.Set.of(2,3,4,5,6), new java.util.HashSet<>(actions.get(2)));
                assertEquals(java.util.Set.of(7), new java.util.HashSet<>(actions.get(3)));
            } else {
                assertEquals(frames * 4, count);
                for (int i = 0; i < count; i++) assertEquals(i / 4, data.readShort());
            }
            assertEquals(-1, data.read());
        }
    }

    @Test public void character220UsesCompleteOriginalPartsAndCanonicalPosesAtEveryZoom() throws Exception {
        assertCompositeDefinition(220, 8, 64, 72, 4, -64, -64);
        var parts = new HashMap<Integer, int[][]>();
        try (var data = new java.io.DataInputStream(Files.newInputStream(Path.of("resources/reference/server14/part.bin")))) {
            int count = data.readShort();
            for (int id = 0; id < count; id++) {
                int type = data.readUnsignedByte();
                int[][] frames = new int[new int[]{3,17,14,2}[type]][3];
                for (int[] frame : frames) {
                    frame[0] = data.readShort(); frame[1] = data.readByte(); frame[2] = data.readByte();
                }
                if (id >= 1583 && id <= 1585) parts.put(id, frames);
            }
        }
        var poses = com.google.gson.JsonParser.parseString(Files.readString(Path.of("../tools/part-editor/char-info.json")))
                .getAsJsonObject().getAsJsonArray("frames");
        for (int zoom = 1; zoom <= 4; zoom++) {
            var asset = EffectAssetResolver.load(Path.of("Eff/effect"), 220, zoom);
            assertEquals(zoom, asset.sourceZoom);
            var atlas = ImageIO.read(new ByteArrayInputStream(asset.png));
            assertEquals(256 * zoom, atlas.getWidth()); assertEquals(144 * zoom, atlas.getHeight());
            for (int pose = 0; pose < 8; pose++) {
                var expected = new java.awt.image.BufferedImage(64 * zoom, 72 * zoom, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                var graphics = expected.createGraphics();
                for (int slot : new int[]{0,2,1}) {
                    int poseSlot = slot == 1 ? 2 : slot == 2 ? 1 : 0;
                    var position = poses.get(pose).getAsJsonArray().get(poseSlot).getAsJsonArray();
                    int[] frame = parts.get(1583 + slot)[position.get(0).getAsInt()];
                    var image = ImageIO.read(Path.of("resources/normal/image/" + zoom + "/icon/" + frame[0] + ".png").toFile());
                    int x = (32 + position.get(1).getAsInt() + frame[1]) * zoom;
                    int y = (64 - position.get(2).getAsInt() + frame[2]) * zoom;
                    assertTrue(x >= 0 && y >= 0 && x + image.getWidth() <= expected.getWidth() && y + image.getHeight() <= expected.getHeight());
                    graphics.drawImage(image, x, y, null);
                }
                graphics.dispose();
                assertArrayEquals(expected.getRGB(0,0,64*zoom,72*zoom,null,0,64*zoom),
                        atlas.getRGB(pose%4*64*zoom,pose/4*72*zoom,64*zoom,72*zoom,null,0,64*zoom));
            }
        }
    }
}
