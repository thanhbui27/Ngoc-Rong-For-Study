package nro.resources;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.List;
import nro.data.DataGame.TemplatePacket;
import nro.models.map.MapTemplate;
import nro.models.mob.MobTemplate;
import nro.models.npc.NpcTemplate;
import org.junit.Test;
import static org.junit.Assert.*;

public class TemplatePacketTest {
    @Test public void sparseUnorderedCatalogsKeepTheirRealClientIds() throws Exception {
        MapTemplate map = new MapTemplate(); map.id=181; map.name="Sa mạc hoang vu";
        MapTemplate first = new MapTemplate(); first.id=0; first.name="Làng";
        MapTemplate imported = new MapTemplate(); imported.id=199; imported.name="Bụng Mabư";
        NpcTemplate npc = new NpcTemplate(); npc.id=44; npc.name="Ôsin"; npc.head=433; npc.body=434; npc.leg=435;
        MobTemplate mob = new MobTemplate(); mob.id=95; mob.type=1; mob.name="Cađíc M";
        mob.hp=6000000; mob.rangeMove=33; mob.speed=2; mob.dartType=66;
        var bytes = new ByteArrayOutputStream();
        TemplatePacket.write(new DataOutputStream(bytes), new MapTemplate[]{map,null,first,imported}, List.of(npc), List.of(mob));
        try (var in = new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertEquals(200, in.readUnsignedByte());
            for (int i=0;i<200;i++) assertEquals(i==0 ? "Làng" : i==181 ? map.name : i==199 ? imported.name : "",in.readUTF());
            assertEquals(45,in.readUnsignedByte());
            for (int i=0;i<45;i++) {
                assertEquals(i==44 ? npc.name : "",in.readUTF());
                assertEquals(i==44 ? 433 : -1,in.readShort());
                assertEquals(i==44 ? 434 : -1,in.readShort());
                assertEquals(i==44 ? 435 : -1,in.readShort()); assertEquals(0,in.readByte());
            }
            assertEquals(96,in.readUnsignedByte());
            for (int i=0;i<96;i++) {
                assertEquals(i==95 ? 1 : 0,in.readByte()); assertEquals(i==95 ? mob.name : "",in.readUTF());
                assertEquals(i==95 ? 6000000 : 0,in.readInt()); assertEquals(i==95 ? 33 : 0,in.readByte());
                assertEquals(i==95 ? 2 : 0,in.readByte()); assertEquals(i==95 ? 66 : 0,in.readByte());
            }
            assertEquals(-1,in.read());
        }
    }

    @Test public void duplicateAndUnrepresentableIdsFailBeforeWriting() throws Exception {
        MapTemplate map = new MapTemplate(); map.id=181; map.name="map";
        var bytes = new ByteArrayOutputStream();
        assertThrows(IllegalArgumentException.class, () -> TemplatePacket.write(new DataOutputStream(bytes),
                new MapTemplate[]{map,map},List.of(),List.of()));
        assertEquals(0,bytes.size());
        map.id=255;
        assertThrows(IllegalArgumentException.class, () -> TemplatePacket.write(new DataOutputStream(bytes),
                new MapTemplate[]{map},List.of(),List.of()));
        assertEquals(0,bytes.size());
    }
}
