package nro.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import nro.consts.ConstItem;
import nro.models.item.ItemIdAliases;
import nro.models.map.Map;
import nro.models.map.NamekBall;
import nro.models.map.Zone;
import nro.models.map.war.NamekBallWar;
import nro.services.ItemMapService;
import nro.services.MapService;
import nro.services.Service;
import nro.utils.TimeUtil;
import nro.utils.Util;

public class NamekBallManager extends AbsManager<NamekBall> {
    private static final NamekBallManager INSTANCE = new NamekBallManager();
    private long respawnAt;

    public static NamekBallManager gI() {
        return INSTANCE;
    }

    public void initBall() {
        synchronized (NamekBallWar.gI()) {
            spawnBalls(false);
            respawnAt = 0;
        }
    }

    public void initFossil() {
        synchronized (NamekBallWar.gI()) {
            // A timeout and a wish can both attempt to finish the same summon.
            if (respawnAt != 0) return;
            spawnBalls(true);
            respawnAt = TimeUtil.nextDailyReset(System.currentTimeMillis(), 6);
        }
    }

    public void update(long now) {
        synchronized (NamekBallWar.gI()) {
            if (respawnAt != 0 && now >= respawnAt) initBall();
        }
    }

    private void spawnBalls(boolean stone) {
        List<Map> maps = new ArrayList<>();
        for (int id = 7; id <= 13; id++) {
            Map map = MapService.gI().getMapById(id);
            if (map != null && !map.zones.isEmpty()) maps.add(map);
        }
        if (maps.size() != 7) throw new IllegalStateException("Namek requires maps 7 through 13");
        Collections.shuffle(maps);
        NamekBallWar.gI().clearHolders();
        for (NamekBall ball : list) {
            // Send disappearance while zone and template are still available.
            ItemMapService.gI().removeItemMapAndSendClient(ball);
        }
        list.clear();
        for (int i = 0; i < 7; i++) {
            Map map = maps.get(i);
            Zone zone = map.zones.get(Util.nextInt(map.zones.size()));
            int x = map.mapWidth / 2;
            int y = map.yPhysicInTop(x, map.mapHeight / 2);
            NamekBall ball = new NamekBall(zone,
                    stone ? ConstItem.HOA_THACH_NGOC_RONG : ConstItem.NGOC_RONG_NAMEK_1_SAO + i,
                    1, x, y, -1);
            ball.setIndex(i);
            ball.setStone(stone);
            list.add(ball);
            Service.getInstance().dropItemMap(zone, ball);
        }
    }

    @Override public List<NamekBall> getList() {
        synchronized (NamekBallWar.gI()) {
            return new ArrayList<>(list);
        }
    }

    @Override public NamekBall findByID(int id) {
        return findByIndex(getIndex(id));
    }

    public NamekBall findByIndex(int index) {
        synchronized (NamekBallWar.gI()) {
            return index >= 0 && index < list.size() ? list.get(index) : null;
        }
    }

    public int getIndex(int id) {
        return ItemIdAliases.behaviorId(id) - ConstItem.NGOC_RONG_NAMEK_1_SAO;
    }
}
