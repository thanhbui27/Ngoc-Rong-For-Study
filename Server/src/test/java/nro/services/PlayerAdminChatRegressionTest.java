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
        @Override public void sendMessage(Message msg) {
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
}
