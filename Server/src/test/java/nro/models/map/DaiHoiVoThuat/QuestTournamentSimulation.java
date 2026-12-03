package nro.models.map.DaiHoiVoThuat;

import java.util.*;
import nro.models.map.Zone;
import nro.models.player.Player;

/** Fixture transport/online lookup around the production tournament scheduler. */
public final class QuestTournamentSimulation extends DaiHoiVoThuatService {
    private final Map<Long,Player> players = new HashMap<>();
    public void add(Player p) { players.put(p.id,p); }
    @Override Player findPlayer(long id) { return players.get(id); }
    @Override void move(Player p,Zone zone,int x) {
        if(p.zone!=null)p.zone.removePlayer(p);
        p.zone=zone;zone.addPlayer(p);p.location.x=x;p.location.y=312;
    }
    public boolean registerAt(Player p,long now) { return register(p,now); }
}
