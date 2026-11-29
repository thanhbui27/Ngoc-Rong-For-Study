/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package nro.models.map.dungeon;

import nro.consts.Cmd;
import nro.models.map.dungeon.zones.ZDungeon;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.services.Service;
import nro.utils.Log;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 */
@Getter
@Setter
public abstract class Dungeon {

    public static final int SNAKE_ROAD = 2;

    protected final List<ZDungeon> zones = new ArrayList<>();
    protected int id;
    protected int type;
    protected int level;
    protected String name;
    protected long createdAt;
    protected int countDown;
    protected String title;
    protected volatile boolean closed;
    protected boolean finish;
    private long expiresAt;

    public Dungeon(int level) {
        if (level < 1 || level > 110) throw new IllegalArgumentException("Dungeon level must be 1-110");
        createdAt = System.currentTimeMillis();
        setLevel(level);
        init();
    }

    protected abstract void init();

    public void addZone(ZDungeon zone) {
        synchronized (zones) {
            zones.add(zone);
        }
    }

    public void removeZone(ZDungeon zone) {
        synchronized (zones) {
            zones.remove(zone);
        }
    }

    public ZDungeon find(int mapID) {
        synchronized (zones) {
            for (ZDungeon zone : zones) {
                if (zone.map.mapId == mapID) {
                    return zone;
                }
            }
        }
        return null;
    }

    public void update() {
        update(System.currentTimeMillis());
    }

    public void update(long now) {
        if (closed || expiresAt == 0) return;
        countDown = (int) Math.max(0, (expiresAt - now + 999) / 1000);
        if (now >= expiresAt) close();
    }

    public void setCountDown(int seconds) {
        countDown = Math.max(0, seconds);
        expiresAt = System.currentTimeMillis() + countDown * 1000L;
    }

    public abstract void finish();

    public abstract void join(Player player);

    protected void setTime(int countDown) {
        setCountDown(countDown);
        synchronized (zones) {
            zones.forEach((z) -> {
                z.setTextTime();
            });
        }
    }

    public void close() {
        if (!closed) {
            closed = true;
            synchronized (zones) {
                zones.forEach((z) -> {
                    z.close();
                });
                zones.clear();
            }
        }
    }

    public void sendNotification(String text) {
        try {
            Message ms = new Message(Cmd.SERVER_MESSAGE);
            DataOutputStream ds = ms.writer();
            ds.writeUTF(text);
            ds.flush();
            sendMessage(ms);
            ms.cleanup();
        } catch (IOException ex) {
            Log.error(Dungeon.class, ex);
        }
    }

    public void sendMessage(Message ms) {
        synchronized (zones) {
            zones.forEach((zone) -> {
                Service.getInstance().sendMessAllPlayerInMap(zone, ms);
            });
        }
    }
}
