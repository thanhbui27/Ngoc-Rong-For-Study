package nro.resources;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.junit.Test;
import static org.junit.Assert.*;

public class SaMacHoangVuAssetsTest {
    @Test public void terrainMatchesCapturedPacketAndSpawnGround() throws Exception {
        byte[] capture = Files.readAllBytes(Path.of("resources/reference/server14/map181.bin"));
        assertEquals("8465a31a64445777c5740be0f2703e29ad6088372b8827fcf36495179b9c538a",
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(capture)));
        byte[] terrain = Files.readAllBytes(Path.of("resources/map/181"));
        assertArrayEquals(Arrays.copyOfRange(capture, 1, 603), terrain);
        assertEquals(30, terrain[0]); assertEquals(20, terrain[1]); assertEquals(602, terrain.length);
        for (int x : new int[]{96,120,300,540}) {
            assertEquals(0, terrain[2 + 13 * 30 + x / 24]);
            assertEquals(1, terrain[2 + 14 * 30 + x / 24]);
        }
    }

    @Test public void mobPacketsHaveCompleteFramesAndValidAtlasAtEveryZoom() throws Exception {
        for (int zoom = 1; zoom <= 4; zoom++) {
            try (var packet = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(Path.of("mob/x" + zoom + "/95"))))) {
                assertEquals(2, packet.readUnsignedByte());
                byte[] sprite = packet.readNBytes(packet.readInt());
                int[][] rects;
                try (var data = new DataInputStream(new ByteArrayInputStream(sprite))) {
                    rects = new int[data.readUnsignedByte()][4]; assertEquals(23, rects.length);
                    for (int id = 0; id < rects.length; id++) {
                        assertEquals(id, data.readUnsignedByte());
                        rects[id] = new int[]{data.readShort(),data.readShort(),data.readUnsignedByte(),data.readUnsignedByte()};
                    }
                    int frames = data.readUnsignedShort(); assertEquals(15, frames);
                    for (int f = 0; f < frames; f++) {
                        int pieces = data.readUnsignedByte(); assertTrue(pieces > 0);
                        for (int p = 0; p < pieces; p++) {
                            data.readShort(); data.readShort(); assertTrue(data.readUnsignedByte() < rects.length);
                        }
                    }
                    int count = data.readUnsignedShort(); assertEquals(9, count);
                    for (int i = 0; i < count; i++) assertTrue(data.readUnsignedShort() < frames);
                    assertEquals(-1, data.read());
                }
                var image = ImageIO.read(new ByteArrayInputStream(packet.readNBytes(packet.readInt())));
                assertNotNull(image); assertEquals(123 * zoom, image.getWidth()); assertEquals(94 * zoom, image.getHeight());
                for (int[] rect : rects) {
                    assertTrue(rect[0] >= 0 && rect[1] >= 0 && rect[2] > 0 && rect[3] > 0);
                    assertTrue((rect[0] + rect[2]) * zoom <= image.getWidth());
                    assertTrue((rect[1] + rect[3]) * zoom <= image.getHeight());
                }
                assertEquals(0, packet.readUnsignedByte()); assertEquals(-1, packet.read());
            }
        }
    }
}
