package nro.server;

import nro.login.LoginSession;
import nro.models.item.Item;
import nro.models.map.war.NamekBallWar;
import nro.models.player.Player;
import nro.models.pvp.PVP;
import nro.server.io.Session;
import nro.services.InventoryService;
import nro.services.ItemTimeService;
import nro.services.MapService;
import nro.services.PlayerService;
import nro.services.Service;
import nro.services.func.PVPServcice;
import nro.services.func.SummonDragon;
import nro.services.func.TransactionService;
import nro.utils.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.Getter;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class Client implements Runnable {

    private static Client i;

    @Getter
    public final List<Session> sessions = new ArrayList<>();
    private final Map<Integer, Session> sessions_id = new HashMap<Integer, Session>();
    private final Map<Long, Player> players_id = new HashMap<Long, Player>();
    private final Map<Integer, Player> players_userId = new HashMap<Integer, Player>();
    private final Map<String, Player> players_name = new HashMap<String, Player>();
    private final List<Player> players = new ArrayList<>();

    private boolean running = true;

    private Client() { this(true); }

    Client(boolean startWorker) {
        if (startWorker) new Thread(this, "Client cleanup").start();
    }

    public List<Player> getPlayers() {
        synchronized (players) {
            return this.players.stream().collect(Collectors.toList());
        }
    }

    public static synchronized Client gI() {
        if (i == null) {
            i = new Client();
        }
        return i;
    }

    public void put(Session session) {
        synchronized (sessions) {
            if (session.closing || session.logoutComplete) return;
            if (!sessions_id.containsValue(session)) {
                this.sessions_id.put(session.id, session);
            }
            if (!sessions.contains(session)) {
                this.sessions.add(session);
            }
        }
    }

    public void put(Player player) {
        synchronized (players) {
            Player existing = players_id.get(player.id);
            Player account = players_userId.get(player.getSession().userId);
            if (existing != null && existing != player || account != null && account != player)
                throw new IllegalStateException("Character already loaded for account " + player.getSession().userId);
            players_id.put(player.id, player); players_name.put(player.name, player);
            players_userId.put(player.getSession().userId, player);
            if (!players.contains(player)) players.add(player);
        }
    }

    private void remove(Player player) {
        synchronized (players) {
            players_id.remove(player.id, player); players_name.remove(player.name, player);
            players_userId.remove(player.getSession().userId, player); players.remove(player);
        }
    }

    void prepareLogout(Player player) {
        List<Runnable> cleanup = List.of(
            () -> TransactionService.gI().cancelTrade(player),
            () -> { if (player.isHoldNamecBall) NamekBallWar.gI().dropBall(player); },
            () -> MapService.gI().exitMap(player),
            () -> PVPServcice.gI().finishPVP(player, PVP.TYPE_LEAVE_MAP),
            () -> { if (player.clan != null) player.clan.removeMemberOnline(null, player); },
            () -> {
                if (player.itemTime != null && player.itemTime.isUseTDLT) {
                    Item tdlt = InventoryService.gI().findItemBagByTemp(player, 521);
                    if (tdlt != null) ItemTimeService.gI().turnOffTDLT(player, tdlt);
                }
            },
            () -> { if (SummonDragon.gI().playerSummonShenron == player) SummonDragon.gI().isPlayerDisconnect = true; },
            () -> { if (player.mobMe != null) player.mobMe.mobMeDie(); },
            () -> {
                if (player.pet != null) {
                    if (player.pet.mobMe != null) player.pet.mobMe.mobMeDie();
                    MapService.gI().exitMap(player.pet);
                }
            },
            () -> { if (player.minipet != null) MapService.gI().exitMap(player.minipet); }
        );
        for (Runnable action : cleanup) try { action.run(); } catch (RuntimeException error) { Log.error(Client.class, error); }
    }

    boolean saveLogout(Player player) { return PlayerService.gI().savePlayer(player, true); }
    boolean saveAccountLogout(Session session) { return PlayerService.gI().saveAccountLogout(session); }

    public boolean dispose(Player player) {
        if (!player.loaded) return true;
        if (!player.beforeDispose) {
            synchronized (player) {
                if (!player.beforeDispose) {
                    player.beforeDispose = true;
                    if (player.zone != null) player.mapIdBeforeLogout = player.zone.map.mapId;
                }
            }
            try { prepareLogout(player); } catch (RuntimeException error) { Log.error(Client.class, error); }
        }
        return saveLogout(player);
    }

    void releaseAccount(Session session) {
        LoginSession login = ServerManager.gI().getLogin();
        if (session.loginSuccess && session.userId > 0 && getSession(session) == null
                && login != null && login.isConnected()) login.getService().logout(session.userId);
    }

    void releaseTransport(Session session) { ServerManager.gI().disconnect(session); }

    public void kickSession(Session session) {
        if (session == null) return;
        synchronized (session) {
            if (session.logoutComplete) return;
            session.closing = true;
            try {
                Player player = session.player;
                if ((player == null || !player.loaded) && session.loginSuccess && session.userId > 0
                        && getSession(session) == null && !saveAccountLogout(session)) {
                    session.nextSaveRetry = System.currentTimeMillis() + 5000;
                    return;
                }
                if (player != null && !dispose(player)) {
                    session.nextSaveRetry = System.currentTimeMillis() + 5000;
                    return; // Retain the account and player until their final save succeeds.
                }
                if (player != null) { remove(player); player.dispose(); }
                synchronized (sessions) {
                    sessions_id.remove(session.id, session); sessions.remove(session);
                }
                try { releaseAccount(session); } catch (RuntimeException error) { Log.error(Client.class, error); }
                session.logoutComplete = true;
                session.loginSuccess = false; session.joinedGame = false; session.player = null;
                session.uu = null; session.pp = null; session.itemsReward = null;
            } finally {
                session.disconnect();
                if (!session.transportReleased) { session.transportReleased = true; releaseTransport(session); }
            }
        }
    }

    public Player getPlayer(long playerId) {
        synchronized (players) { return players_id.get(playerId); }
    }

    public Player getPlayerByUser(int userId) {
        synchronized (players) { return players_userId.get(userId); }
    }

    public Session getSession(Session session) {
        synchronized (sessions) {
            for (Session se : sessions) {
                if (session.userId > 0 && se != session && se.userId == session.userId) {
                    return se;
                }
            }
        }
        return null;
    }

    public Player getPlayer(String name) {
        synchronized (players) { return players_name.get(name); }
    }

    public Session getSessionByUser(int userId) {
        if (userId <= 0) return null;
        synchronized (sessions) {
            return sessions.stream().filter(session -> session.userId == userId).findFirst().orElse(null);
        }
    }

    public Session getSession(int sessionId) {
        synchronized (sessions) { return sessions_id.get(sessionId); }
    }

    public boolean close() {
        List<Session> snapshot;
        synchronized (sessions) { snapshot = new ArrayList<>(sessions); }
        for (Session session : snapshot) kickSession(session);
        synchronized (sessions) { return sessions.isEmpty(); }
    }

    void update() {
        List<Session> snapshot;
        synchronized (sessions) { snapshot = new ArrayList<>(sessions); }
        for (Session session : snapshot) {
            if (session.closing) {
                if (!session.logoutComplete && System.currentTimeMillis() >= session.nextSaveRetry) kickSession(session);
            } else if (session.timeWait > 0 && --session.timeWait == 0) kickSession(session);
        }
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();
                update();
                Thread.sleep(Math.max(1, 800 - (System.currentTimeMillis() - st)));
            } catch (Exception e) {
            }
        }
    }

    public void show(Player player) {
        String txt = "";
        txt += "sessions: " + sessions.size() + "\n";
        txt += "sessions_id: " + sessions_id.size() + "\n";
        txt += "players_id: " + players_id.size() + "\n";
        txt += "players_userId: " + players_userId.size() + "\n";
        txt += "players_name: " + players_name.size() + "\n";
        txt += "players: " + players.size() + "\n";
        Service.getInstance().sendThongBao(player, txt);
    }
}
