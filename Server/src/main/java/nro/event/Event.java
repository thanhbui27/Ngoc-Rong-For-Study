package nro.event;

import nro.models.item.Item;
import nro.models.map.ItemMap;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.player.Player;
import nro.server.Manager;
import nro.utils.Log;

import java.util.List;

/**
 * @author outcast c-cute hột me 😳
 */
public abstract class Event {

    private static Event instance;

    public static Event getInstance() {
        return instance;
    }

    public static void initEvent(String event) {
        instance = null;
        if (event == null || event.isBlank() || "null".equalsIgnoreCase(event)) {
            return;
        }
        String className = event.contains(".") ? event : "nro.event." + event;
        try {
            instance = Class.forName(className).asSubclass(Event.class)
                    .getDeclaredConstructor().newInstance();
            Log.success("Event " + className);
        } catch (ReflectiveOperationException | ClassCastException e) {
            Log.error(Event.class, e);
        }
    }

    public static boolean isEvent() {
        return instance != null;
    }

    public abstract void init();
    public abstract void initNpc();
    public abstract void initMap();
    public abstract void dropItem(Player player, Mob mob, List<ItemMap> list, int x, int yEnd);
    public abstract boolean useItem(Player player, Item item);
}
