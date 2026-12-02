package nro.server;

import java.util.*;
import java.util.concurrent.*;
import nro.models.player.Player;
import nro.server.io.Session;
import nro.server.io.Message;
import nro.server.io.MessageSender;
import org.junit.Test;
import static org.junit.Assert.*;

public class SessionLifecycleRegressionTest extends nro.support.ItemTestCase {
    private static class TestClient extends Client {
        boolean fail, throwCleanup, throwRelease; int prepares,saves,accounts,releases,accountSaves;
        TestClient(){super(false);}
        @Override void prepareLogout(Player player){prepares++;if(throwCleanup)throw new IllegalStateException("synthetic cleanup failure");}
        @Override boolean saveLogout(Player player){saves++;return !fail;}
        @Override boolean saveAccountLogout(Session session){accountSaves++;return !fail;}
        @Override void releaseAccount(Session session){accounts++;if(throwRelease)throw new IllegalStateException("synthetic login notification failure");}
        @Override void releaseTransport(Session session){releases++;}
    }
    private static class LoadingSession extends Session {
        int loads,enters; boolean fail;
        CountDownLatch loading,continueLoading;
        LoadingSession(){super(null,null,"unused");}
        @Override protected Player loadCharacter(){loads++;if(loading!=null){loading.countDown();try{continueLoading.await(10,TimeUnit.SECONDS);}catch(InterruptedException e){throw new RuntimeException(e);}}if(fail){dataLoadFailed=true;return null;}Player p=new Player();p.id=1;p.loaded=true;p.setSession(this);return p;}
        @Override public void enter(){enters++;joinedGame=true;}
    }
    private static class FailedWriteSession extends Session {
        int disconnects;
        FailedWriteSession(){super(null,null,"unused");}
        @Override public void disconnect(){disconnects++;connected=false;}
    }
    @SuppressWarnings("unchecked") private static <T>T allocate(Class<T> type) throws Exception {
        var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);return (T)((sun.misc.Unsafe)field.get(null)).allocateInstance(type);
    }
    private Session session(TestClient client,int id,int user) throws Exception {
        Session s=allocate(Session.class);s.id=id;s.userId=user;s.connected=s.loginSuccess=s.joinedGame=true;
        Player p=new Player();p.id=id;p.name="fixture"+id;p.loaded=true;p.setSession(s);s.player=p;
        client.put(s);client.put(p);return s;
    }
    @Test public void directCatalogAndQueuedMenuWritesCannotInterleaveTheirFrames() throws Exception {
        var firstByte = new CountDownLatch(1); var release = new CountDownLatch(1);
        var secondStarted = new CountDownLatch(1);
        var secondThread = new java.util.concurrent.atomic.AtomicReference<Thread>();
        var paused = new java.util.concurrent.atomic.AtomicBoolean();
        var bytes = new java.io.ByteArrayOutputStream();
        var output = new java.io.OutputStream() {
            @Override public void write(int value) throws java.io.IOException {
                synchronized (bytes) { bytes.write(value); }
                if (paused.compareAndSet(false, true)) {
                    firstByte.countDown();
                    try { if (!release.await(5, TimeUnit.SECONDS)) throw new java.io.IOException("Timed out waiting for test writer"); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new java.io.IOException(e); }
                }
            }
        };
        Session s = allocate(Session.class); s.connected = true;
        var sender = new MessageSender(s, new java.net.Socket() {
            @Override public java.io.OutputStream getOutputStream() { return output; }
        });
        Message menu = new Message(32); menu.writer().writeShort(18); menu.writer().writeUTF("Menu");
        menu.writer().writeByte(1); menu.writer().writeUTF("Close");
        byte[] menuData = menu.getData();
        Message catalog = new Message(-87); catalog.writer().write(new byte[]{4,5,6});
        var expected = new java.io.ByteArrayOutputStream(); var frame = new java.io.DataOutputStream(expected);
        frame.writeByte(32); frame.writeShort(menuData.length); frame.write(menuData);
        frame.write(new byte[]{(byte)-87,(byte)0x83,(byte)0x80,(byte)0x80,4,5,6});
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> sender.doSendMessage(menu));
            assertTrue(firstByte.await(5, TimeUnit.SECONDS));
            var second = pool.submit(() -> {
                secondThread.set(Thread.currentThread()); secondStarted.countDown(); sender.doSendMessage(catalog);
            });
            assertTrue(secondStarted.await(5, TimeUnit.SECONDS));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while (!second.isDone() && secondThread.get().getState() != Thread.State.BLOCKED && System.nanoTime() < deadline)
                Thread.sleep(1);
            assertTrue(second.isDone() || secondThread.get().getState() == Thread.State.BLOCKED);
            release.countDown(); first.get(5, TimeUnit.SECONDS); second.get(5, TimeUnit.SECONDS);
            assertArrayEquals(expected.toByteArray(), bytes.toByteArray());
        } finally { release.countDown(); pool.shutdownNow(); assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS)); }
    }

    @Test public void writeFailureClosesTheTransportSoTheCollectorCanSaveTheCharacter() throws Exception {
        FailedWriteSession s=allocate(FailedWriteSession.class);s.connected=true;
        var sender=new MessageSender(s,new java.net.Socket(){
            @Override public java.io.OutputStream getOutputStream(){return new java.io.OutputStream(){
                @Override public void write(int b) throws java.io.IOException {throw new java.io.IOException("synthetic write failure");}
            };}
        });
        sender.doSendMessage(new Message(34));assertFalse(s.connected);assertEquals(1,s.disconnects);
    }

    @Test public void concurrentOutgoingUpdatesReachTheSocketWithoutLostFrames() throws Exception {
        Session s=allocate(Session.class);s.connected=true;
        var bytes=new java.io.ByteArrayOutputStream();
        var sender=new MessageSender(s,new java.net.Socket(){@Override public java.io.OutputStream getOutputStream(){return bytes;}});
        var worker=new Thread(sender);worker.start();var pool=Executors.newFixedThreadPool(4);
        try {
            var pending=new ArrayList<Future<?>>();
            for(int producer=0;producer<4;producer++) {
                int id=producer;
                pending.add(pool.submit(()->{for(int n=0;n<1000;n++) {
                    Message message=new Message(34);
                    try {message.writer().writeInt(id*1000+n);} catch(java.io.IOException e){throw new AssertionError(e);}
                    sender.addMessage(message);
                }}));
            }
            for(var future:pending)future.get(5,TimeUnit.SECONDS);
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while(bytes.size()<28000&&System.nanoTime()<deadline)Thread.sleep(1);
            assertEquals(28000,bytes.size());var input=new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()));
            int[] next=new int[4];
            for(int frame=0;frame<4000;frame++) {
                assertEquals(34,input.readByte());assertEquals(4,input.readUnsignedShort());
                int value=input.readInt(),producer=value/1000;assertTrue(producer>=0&&producer<4);
                assertEquals(next[producer]++,value%1000);
            }
            assertArrayEquals(new int[]{1000,1000,1000,1000},next);
        } finally {s.connected=false;worker.join(5000);pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));assertFalse(worker.isAlive());}
    }

    @Test public void failedFinalSaveRetainsTheCharacterAndAccountUntilRetrySucceeds() throws Exception {
        TestClient client=new TestClient();Session s=session(client,1,7);Player p=s.player;client.fail=true;client.kickSession(s);
        assertFalse(s.connected);assertTrue(s.closing);assertFalse(s.logoutComplete);assertFalse(p.isDisposed());
        assertSame(p,s.player);assertSame(p,client.getPlayerByUser(7));assertSame(s,client.getSession(1));assertEquals(0,client.accounts);
        client.fail=false;client.kickSession(s);assertTrue(s.logoutComplete);assertTrue(p.isDisposed());assertNull(s.player);
        assertNull(client.getPlayerByUser(7));assertNull(client.getSession(1));assertEquals(1,client.prepares);assertEquals(2,client.saves);assertEquals(1,client.accounts);assertEquals(1,client.releases);
    }
    @Test public void repeatedDisconnectCallbacksOnlySaveAndReleaseOnce() throws Exception {
        TestClient client=new TestClient();Session s=session(client,2,8);client.kickSession(s);client.kickSession(s);
        assertEquals(1,client.saves);assertEquals(1,client.accounts);assertEquals(1,client.releases);
    }
    @Test public void concurrentDisconnectsAreOneFinalSave() throws Exception {
        TestClient client=new TestClient();Session s=session(client,3,9);var executor=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{Callable<Void> action=()->{start.await();client.kickSession(s);return null;};var a=executor.submit(action);var b=executor.submit(action);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);}finally{executor.shutdownNow();}
        assertEquals(1,client.saves);assertEquals(1,client.accounts);assertEquals(1,client.prepares);
    }
    @Test public void cleanupErrorStillAttemptsAFinalSave() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("synthetic cleanup failure")) {
        TestClient client=new TestClient();Session s=session(client,4,10);client.throwCleanup=true;client.kickSession(s);
        assertEquals(1,client.saves);assertTrue(s.logoutComplete);assertEquals(1,client.releases);

        }
    }
    @Test public void failedSaveRemainsVisibleToDuplicateAccountDetection() throws Exception {
        TestClient client=new TestClient();Session s=session(client,5,11);client.fail=true;client.kickSession(s);
        Session replacement=allocate(Session.class);replacement.userId=11;assertSame(s,client.getSession(replacement));
        Player duplicate=new Player();duplicate.id=50;duplicate.name="replacement";duplicate.setSession(replacement);
        assertThrows(IllegalStateException.class,()->client.put(duplicate));assertSame(s.player,client.getPlayerByUser(11));
    }
    @Test public void expiredSessionUpdateUsesASnapshotWhileKickingMultipleSessions() throws Exception {
        TestClient client=new TestClient();Session a=session(client,6,12),b=session(client,7,13);a.timeWait=b.timeWait=1;
        client.update();assertTrue(a.logoutComplete);assertTrue(b.logoutComplete);assertTrue(client.getSessions().isEmpty());
    }
    @Test public void retryWorkerDoesNotLoseFailedSavesWhenTheSocketIsAlreadyClosed() throws Exception {
        TestClient client=new TestClient();Session s=session(client,8,14);client.fail=true;client.kickSession(s);
        client.fail=false;s.nextSaveRetry=0;client.update();assertTrue(s.logoutComplete);assertEquals(2,client.saves);
    }
    @Test public void sessionsWithoutAnAccountDoNotCountAsDuplicateLogins() throws Exception {
        TestClient client=new TestClient();Session a=allocate(Session.class),b=allocate(Session.class);a.id=1;b.id=2;client.put(a);client.put(b);
        assertNull(client.getSession(a));assertNull(client.getSession(b));
    }
    @Test public void disconnectClosesASocketBeforeHandshakeToo() throws Exception {
        Session s=allocate(Session.class);java.net.Socket socket=new java.net.Socket();var field=Session.class.getDeclaredField("socket");field.setAccessible(true);field.set(s,socket);
        s.connected=false;s.disconnect();assertTrue(socket.isClosed());
    }
    @Test public void simultaneousFinishUpdateRequestsOnlyLoadAndEnterOnce() throws Exception {
        LoadingSession s=allocate(LoadingSession.class);s.connected=s.loginSuccess=true;
        var executor=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{Callable<Void> finish=()->{start.await();s.finishUpdate();return null;};var a=executor.submit(finish);var b=executor.submit(finish);start.countDown();a.get(10,TimeUnit.SECONDS);b.get(10,TimeUnit.SECONDS);}finally{executor.shutdownNow();}
        assertEquals(1,s.loads);assertEquals(1,s.enters);assertNotNull(s.player);
    }
    @Test public void disconnectingOrFailedSessionsCannotReloadTheirCharacter() throws Exception {
        LoadingSession s=allocate(LoadingSession.class);s.connected=s.loginSuccess=true;s.closing=true;s.finishUpdate();assertEquals(0,s.loads);
        s.closing=false;s.fail=true;s.finishUpdate();s.finishUpdate();assertEquals(1,s.loads);assertEquals(0,s.enters);
    }
    @Test public void unauthenticatedSessionsCannotRequestACharacterLoad() throws Exception {
        LoadingSession s=allocate(LoadingSession.class);s.connected=true;s.finishUpdate();assertEquals(0,s.loads);
    }
    @Test public void shutdownCannotReportSuccessUntilTheFinalSaveSucceeds() throws Exception {
        TestClient client=new TestClient();Session s=session(client,9,15);client.fail=true;
        assertFalse(client.close());assertFalse(s.logoutComplete);assertNotNull(client.getPlayerByUser(15));
        client.fail=false;assertTrue(client.close());assertTrue(s.logoutComplete);
    }
    @Test public void authenticatedSessionCanBeFoundBeforeCharacterEntry() throws Exception {
        TestClient client=new TestClient();Session s=allocate(Session.class);s.id=10;s.userId=16;s.loginSuccess=true;client.put(s);
        assertSame(s,client.getSessionByUser(16));assertNull(client.getPlayerByUser(16));
    }
    @Test public void disconnectWaitsForTheCharacterLoadBeforeSavingIt() throws Exception {
        TestClient client=new TestClient();LoadingSession s=allocate(LoadingSession.class);s.id=11;s.userId=17;s.connected=s.loginSuccess=true;s.loading=new CountDownLatch(1);s.continueLoading=new CountDownLatch(1);client.put(s);
        var executor=Executors.newFixedThreadPool(2);
        try{var finish=executor.submit(s::finishUpdate);assertTrue(s.loading.await(10,TimeUnit.SECONDS));var close=executor.submit(()->client.kickSession(s));assertThrows(TimeoutException.class,()->close.get(50,TimeUnit.MILLISECONDS));s.continueLoading.countDown();finish.get(10,TimeUnit.SECONDS);close.get(10,TimeUnit.SECONDS);}finally{s.continueLoading.countDown();executor.shutdownNow();}
        assertEquals(1,s.loads);assertEquals(1,client.saves);assertTrue(s.logoutComplete);assertNull(s.player);
    }
    @Test public void unauthenticatedOrClosingSessionsCannotCreateCharacters() throws Exception {
        Session s=allocate(Session.class);s.connected=true;
        new Controller().createChar(s,new nro.server.io.Message((byte)-29,new byte[0]));assertFalse(s.joinedGame);
        s.loginSuccess=true;s.userId=1;s.closing=true;new Controller().createChar(s,new nro.server.io.Message((byte)-29,new byte[0]));assertFalse(s.joinedGame);
    }
    @Test public void closedSessionsCannotBeRegisteredAgain() throws Exception {
        TestClient client=new TestClient();Session s=session(client,12,18);client.kickSession(s);client.put(s);
        assertNull(client.getSession(12));assertTrue(client.getSessions().isEmpty());
    }
    @Test public void postSaveLoginNotificationFailureCannotRepeatFinalSave() throws Exception {
        try (var capturedErrors = new nro.support.ExpectedErrorLog("synthetic login notification failure")) {
        TestClient client=new TestClient();Session s=session(client,13,19);client.throwRelease=true;client.kickSession(s);client.kickSession(s);
        assertTrue(s.logoutComplete);assertEquals(1,client.saves);assertEquals(1,client.accounts);assertNull(s.player);

        }
    }
    @Test public void authenticatedDisconnectBeforeCharacterEntryRetriesTheAccountUnlock() throws Exception {
        TestClient client=new TestClient();Session s=allocate(Session.class);s.id=14;s.userId=20;s.loginSuccess=s.connected=true;client.put(s);
        client.fail=true;client.kickSession(s);assertFalse(s.logoutComplete);assertSame(s,client.getSessionByUser(20));assertEquals(0,client.accounts);
        client.fail=false;client.kickSession(s);assertTrue(s.logoutComplete);assertEquals(2,client.accountSaves);assertEquals(0,client.saves);assertEquals(1,client.accounts);
    }
    @Test public void rejectingAnotherSessionCannotUnlockTheActiveAccountsDatabaseRow() throws Exception {
        TestClient client=new TestClient();session(client,15,21);Session s=allocate(Session.class);s.id=16;s.userId=21;s.loginSuccess=s.connected=true;client.put(s);client.kickSession(s);
        assertEquals(0,client.accountSaves);assertNotNull(client.getPlayerByUser(21));
    }
    @Test public void duplicateLoginNeverKicksPeerWhileHoldingTheNewSessionsLock() throws Exception {
        var singleton=Client.class.getDeclaredField("i");singleton.setAccessible(true);Object previous=singleton.get(null);
        Session[] candidate={null};int[] peers={0};
        TestClient client=new TestClient() {
            @Override public void kickSession(Session target) {
                if(target!=candidate[0]) {
                    assertFalse("Cross-session kicks must not hold the current session lock",Thread.holdsLock(candidate[0]));
                    assertTrue("Remove the rejected session before releasing the authenticated account",candidate[0].logoutComplete);
                    peers[0]++;
                }
                super.kickSession(target);
            }
        };
        try {
            singleton.set(null,client);Session active=session(client,50,77);
            Session fresh=allocate(Session.class);fresh.id=51;fresh.connected=true;fresh.setLogging(true);candidate[0]=fresh;client.put(fresh);
            var request=new nro.server.io.Message();var out=request.writer();
            out.writeInt(51);out.writeByte(0);out.writeInt(77);out.writeBoolean(false);out.writeBoolean(true);
            out.writeInt(0);out.writeLong(0);out.writeLong(0);out.writeUTF("");
            for(int i=0;i<7;i++)out.writeInt(0);
            new nro.login.LoginController(null).login(new nro.server.io.Message((byte)0,request.getData()));
            assertEquals(1,peers[0]);assertTrue(active.logoutComplete);assertTrue(fresh.logoutComplete);
        } finally { singleton.set(null,previous); }
    }

    @Test public void partialIncomingPacketCannotMutateTheCharacterBeforeLogout() throws Exception {
        var singleton=Client.class.getDeclaredField("i");singleton.setAccessible(true);Object previous=singleton.get(null);
        TestClient client=new TestClient();var calls=new java.util.concurrent.atomic.AtomicInteger();
        try (var listener=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress());
             var remote=new java.net.Socket(java.net.InetAddress.getLoopbackAddress(),listener.getLocalPort());
             var socket=listener.accept()) {
            singleton.set(null,client);Session s=session(client,60,80);
            var field=Session.class.getDeclaredField("controller");field.setAccessible(true);
            field.set(s,new Controller(){@Override public void onMessage(Session session,Message message){calls.incrementAndGet();}});
            Thread receiver=new Thread(new nro.server.io.MessageCollector(s,socket));receiver.start();
            remote.getOutputStream().write(new byte[]{-7,0,5,1,2});remote.shutdownOutput();
            receiver.join(5000);assertFalse("EOF must stop the collector",receiver.isAlive());
            assertEquals("Never dispatch a zero-padded partial movement/capsule packet",0,calls.get());
            assertTrue(s.logoutComplete);assertEquals(1,client.saves);
        } finally {singleton.set(null,previous);}
    }

    @Test public void socketDisconnectWaitsForTheInFlightMapActionBeforeFinalSave() throws Exception {
        var singleton=Client.class.getDeclaredField("i");singleton.setAccessible(true);Object previous=singleton.get(null);
        TestClient client=new TestClient();var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        var pool=Executors.newFixedThreadPool(2);
        try (var listener=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress());
             var remote=new java.net.Socket(java.net.InetAddress.getLoopbackAddress(),listener.getLocalPort());
             var socket=listener.accept()) {
            singleton.set(null,client);Session s=session(client,61,81);Player p=s.player;
            var field=Session.class.getDeclaredField("controller");field.setAccessible(true);
            field.set(s,new Controller(){@Override public void onMessage(Session session,Message message){
                entered.countDown();
                try {assertTrue(release.await(5,TimeUnit.SECONDS));} catch(InterruptedException e){throw new AssertionError(e);}
                assertFalse("Logout disposed the character in the middle of map travel",p.isDisposed());
                p.mapIdBeforeLogout=19;
            }});
            var receive=pool.submit(new nro.server.io.MessageCollector(s,socket));
            remote.getOutputStream().write(new byte[]{-91,0,0});assertTrue(entered.await(5,TimeUnit.SECONDS));
            var close=pool.submit(()->client.kickSession(s));
            try {assertThrows(TimeoutException.class,()->close.get(100,TimeUnit.MILLISECONDS));}
            finally {release.countDown();remote.shutdownOutput();}
            close.get(5,TimeUnit.SECONDS);receive.get(5,TimeUnit.SECONDS);
            assertTrue(s.logoutComplete);assertEquals(1,client.saves);assertEquals(19,p.mapIdBeforeLogout);
        } finally {release.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,TimeUnit.SECONDS));singleton.set(null,previous);}
    }

}
