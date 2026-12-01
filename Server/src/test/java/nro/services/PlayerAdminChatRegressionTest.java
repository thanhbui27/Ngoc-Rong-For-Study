package nro.services;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import nro.models.boss.Boss;
import nro.models.boss.boss_doanh_trai.RobotVeSi;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.server.io.Session;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises the production isAdmin method, including the exact Boss.chat call path from VPS logs. */
public class PlayerAdminChatRegressionTest {
    private static <T> T allocate(Class<T> type) throws Exception {
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); field.setAccessible(true);
        return type.cast(((sun.misc.Unsafe)field.get(null)).allocateInstance(type));
    }
    private static class Listener extends Player {
        final List<String> chats = new ArrayList<>();
        final List<String> notices = new ArrayList<>();
        @Override public void sendMessage(Message msg) {
            if (msg.command == -26) {
                try {
                    notices.add(new java.io.DataInputStream(new java.io.ByteArrayInputStream(msg.getData())).readUTF());
                } catch (java.io.IOException e) { throw new AssertionError(e); }
                return;
            }
            if (msg.command != 44) return;
            try {
                var input = new java.io.DataInputStream(new java.io.ByteArrayInputStream(msg.getData()));
                input.readInt(); chats.add(input.readUTF());
            } catch (java.io.IOException e) { throw new AssertionError(e); }
        }
    }
    private static Listener observe(Player speaker) {
        var map = new nro.models.map.Map(0, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[24][80], new int[]{0}, 1, false, 50, new ArrayList<>(), new ArrayList<>());
        Zone zone = map.zones.get(0); Listener listener = new Listener(); listener.zone = zone;
        zone.getPlayers().add(listener); speaker.zone = zone; return listener;
    }
    @Test public void playerWithoutSessionIsNotAdmin() { assertFalse(new Player().isAdmin()); }
    @Test public void realBossWithoutSessionIsNotAdmin() throws Exception { assertFalse(allocate(RobotVeSi.class).isAdmin()); }
    @Test public void attachedSessionControlsAdminPermissionAndDetachRevokesIt() throws Exception {
        Player p = new Player(); Session s = allocate(Session.class); p.setSession(s); assertFalse(p.isAdmin());
        s.isAdmin = true; assertTrue(p.isAdmin()); p.setSession(null); assertFalse(p.isAdmin());
    }
    @Test public void realBossChatBroadcastsRepeatedlyWithoutSession() throws Exception {
        Boss boss = allocate(RobotVeSi.class); boss.isBoss = true; boss.id = -123;
        Listener listener = observe(boss); Method chat = Boss.class.getDeclaredMethod("chat", String.class); chat.setAccessible(true);
        for (int i = 0; i < 20; i++) chat.invoke(boss, "Ta sẽ tiêu diệt các ngươi!");
        assertEquals(20, listener.chats.size()); assertEquals("Ta sẽ tiêu diệt các ngươi!", listener.chats.get(0));
    }
    @Test public void bossCannotExecuteQuestSkipCommandWithoutSessionOrTask() throws Exception {
        Boss boss = allocate(RobotVeSi.class); boss.isBoss = true; Listener listener = observe(boss);
        Service.gI().chat(boss, "nnvquanct"); assertEquals(List.of("nnvquanct"), listener.chats);
    }
    @Test public void sessionlessPlayerCanChatWithoutPretendingToBeAdmin() {
        Player p = new Player(); Listener listener = observe(p); Service.gI().chat(p, "hello");
        Service.gI().chat(p, "nnvquanct"); assertEquals(List.of("hello", "nnvquanct"), listener.chats);
    }
    @Test public void adminCommandWithMissingTaskDoesNotCrash() throws Exception {
        Player p = new Player(); Session s = allocate(Session.class); s.isAdmin = true; p.setSession(s);
        p.playerTask.taskMain = null; Listener listener = observe(p); Service.gI().chat(p, "nnvquanct");
        assertEquals(List.of("nnvquanct"), listener.chats);
    }

    @Test public void adminMapCommandAcceptsCompactSpacedAndUnderscoredIds() throws Exception {
        Listener admin=new Listener(); Session session=allocate(Session.class); session.isAdmin=true; admin.setSession(session);
        observe(admin);
        int[][] terrain=new int[20][30];for(int y=14;y<20;y++)java.util.Arrays.fill(terrain[y],1);
        var map=new nro.models.map.Map(181,"Sa mạc hoang vu",(byte)0,(byte)30,(byte)17,(byte)0,(byte)0,
                terrain,new int[]{1},1,false,30,new ArrayList<>(),new ArrayList<>());
        map.npcs=new ArrayList<>();var saved=new ArrayList<>(nro.server.Manager.MAPS);
        nro.server.Manager.MAPS.clear();nro.server.Manager.MAPS.add(map);
        try {
            for(String command:new String[]{"m181","m 181","m_181","m   181","m_ 181"}) {
                Service.gI().chat(admin,command);
                assertSame(command,map.zones.get(0),admin.zone);assertEquals(500,admin.location.x);assertEquals(336,admin.location.y);
                assertTrue(command,admin.notices.isEmpty());
            }
        } finally { nro.server.Manager.MAPS.clear();nro.server.Manager.MAPS.addAll(saved); }
    }

    @Test public void invalidOrUnloadedMapCommandReportsTheProblemWithoutMoving() throws Exception {
        Listener admin=new Listener();Session session=allocate(Session.class);session.isAdmin=true;admin.setSession(session);
        observe(admin);Zone original=admin.zone;
        Service.gI().chat(admin,"m_99999");assertSame(original,admin.zone);
        assertTrue(admin.notices.get(0).contains("Map #99999"));
        for(String command:new String[]{"m_","m bad","mm181","m_999999999999999"}) {
            admin.notices.clear();Service.gI().chat(admin,command);assertSame(original,admin.zone);
            assertEquals(List.of("Cú pháp: m181, m 181 hoặc m_181."),admin.notices);
        }
    }

    @Test public void nonAdminMapCommandRemainsOrdinaryChat() throws Exception {
        Listener player=new Listener();Session session=allocate(Session.class);player.setSession(session);
        Listener observer=observe(player);Zone original=player.zone;
        Service.gI().chat(player,"m_181");assertSame(original,player.zone);
        assertEquals(List.of("m_181"),observer.chats);assertTrue(player.notices.isEmpty());
    }
}
