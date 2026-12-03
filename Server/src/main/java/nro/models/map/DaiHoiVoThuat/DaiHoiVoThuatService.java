package nro.models.map.DaiHoiVoThuat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.server.Client;
import nro.services.MapService;
import nro.services.PlayerService;
import nro.services.Service;
import nro.services.func.ChangeMapService;

public class DaiHoiVoThuatService {
    private static final DaiHoiVoThuatService INSTANCE = new DaiHoiVoThuatService();
    private final DaiHoiVoThuatManager state = DaiHoiVoThuatManager.gI();
    private final List<Match> matches = new ArrayList<>();
    private LocalDateTime eventHour;
    private boolean started;
    private boolean contested;

    private static class Match {
        final Player first, second;
        final Zone arena;
        final long start, end;
        boolean fighting;
        Match(Player first, Player second, Zone arena, long now) {
            this.first = first; this.second = second; this.arena = arena;
            start = now + 5000; end = now + 65000;
        }
    }

    public static DaiHoiVoThuatService gI() { return INSTANCE; }

    public void initDaiHoiVoThuat() { update(System.currentTimeMillis()); }

    public synchronized void update(long now) {
        var time = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault());
        LocalDateTime hour = time.toLocalDateTime().truncatedTo(ChronoUnit.HOURS);
        if (!hour.equals(eventHour)) {
            List<Match> previousMatches = new ArrayList<>(matches);
            // Exits trigger leaveArena. Retire the old round before moving anyone out.
            matches.clear();
            for (Match match : previousMatches) {
                resetFighter(match.first, match.arena);
                resetFighter(match.second, match.arena);
            }
            state.lstIDPlayers.clear(); state.lstIDPlayers2.clear();
            eventHour = hour; started = false; contested = false; state.roundNow = 0;
            state.typeDHVT = hourToTypeDHVT(time.getHour());
            state.hourDHVT = time.getHour();
            state.tOpenDHVT = hour.plusMinutes(30).atZone(time.getZone()).toInstant().toEpochMilli();
        }
        state.openDHVT = state.typeDHVT > 0 && !started && now < state.tOpenDHVT;
        if (state.typeDHVT == 0 || now < state.tOpenDHVT) return;
        if (!started) {
            started = true; state.openDHVT = false;
            matchRound(now);
        }
        for (Match match : new ArrayList<>(matches)) {
            boolean first = onArena(match.first, match.arena);
            boolean second = onArena(match.second, match.arena);
            if (!first || !second || now >= match.end) {
                Player winner = first && second
                        ? (match.first.nPoint.hp >= match.second.nPoint.hp ? match.first : match.second)
                        : first ? match.first : second ? match.second : null;
                resolve(match, winner);
            } else if (!match.fighting && now >= match.start) {
                match.fighting = true;
                setPk(match.first, true); setPk(match.second, true);
            }
        }
        if (matches.isEmpty() && state.roundNow > 0) {
            state.lstIDPlayers.removeIf(id -> !waiting(findPlayer(id)));
            if (state.lstIDPlayers.size() <= 1) finishTournament();
            else if (now >= state.tNextRound) matchRound(now);
        }
    }

    public boolean register(Player player) {
        return register(player, System.currentTimeMillis());
    }

    synchronized boolean register(Player player, long now) {
        update(now);
        Map map = MapService.gI().getMapById(51);
        if (!state.openDHVT || player == null || player.zone == null || player.zone.map.mapId != 52
                || player.isDie() || !canRegisDHVT(player.nPoint.power)) {
            Service.getInstance().sendThongBao(player, "Đã hết giờ đăng ký hoặc bạn không đủ điều kiện tham gia");
            return false;
        }
        if (state.lstIDPlayers.contains(player.id)) return false;
        if (map == null || state.lstIDPlayers.size() >= Math.min(256, map.zones.size() * 2)) return false;
        int cost = state.typeDHVT == 5 ? 10000 : state.typeDHVT * 2;
        if (state.typeDHVT == 5 ? player.inventory.gold < cost : player.inventory.gem < cost) return false;
        if (state.typeDHVT == 5) player.inventory.gold -= cost;
        else player.inventory.gem -= cost;
        state.lstIDPlayers.add(player.id);
        Service.getInstance().sendMoney(player);
        Service.getInstance().sendThongBao(player, "Đăng ký thành công, hãy có mặt tại đây trước giờ thi đấu");
        return true;
    }

    Player findPlayer(long id) {
        Player player = Client.gI().getPlayer(id);
        return player != null && player.getSession() != null && player.getSession().connected ? player : null;
    }

    void move(Player player, Zone zone, int x) {
        ChangeMapService.gI().changeMap(player, zone, x, 312);
    }

    private boolean waiting(Player player) {
        return player != null && player.zone != null && player.zone.map.mapId == 52 && !player.isDie();
    }

    private boolean onArena(Player player, Zone arena) {
        return findPlayer(player.id) == player && player.zone == arena && !player.isDie();
    }

    public synchronized boolean canEnterArena(Player player, Zone arena) {
        return matches.stream().anyMatch(match -> match.arena == arena
                && (match.first == player || match.second == player));
    }

    public synchronized void leaveArena(Player player, Zone arena) {
        for (Match match : new ArrayList<>(matches)) {
            if (match.arena == arena && (match.first == player || match.second == player)) {
                Player opponent = match.first == player ? match.second : match.first;
                resolve(match, onArena(opponent, arena) ? opponent : null);
                return;
            }
        }
    }

    private void setPk(Player player, boolean fighting) {
        player.lockPK = fighting;
        PlayerService.gI().changeAndSendTypePK(player, fighting ? 3 : 0);
    }

    private void resetFighter(Player player, Zone arena) {
        setPk(player, false); player._friendGiaoDich = null;
        if (player.timerDHVT != null) { player.timerDHVT.cancel(); player.timerDHVT = null; }
        if (findPlayer(player.id) == player && player.zone == arena) {
            if (player.isDie()) Service.getInstance().hsChar(player, 1, 1);
            Zone lobby = MapService.gI().getMapCanJoin(player, 52);
            if (lobby != null) move(player, lobby, 350);
        }
    }

    private void matchRound(long now) {
        state.roundNow++; state.tNextRound = now + 130000;
        state.lstIDPlayers.removeIf(id -> !waiting(findPlayer(id)));
        List<Long> entrants = new ArrayList<>(state.lstIDPlayers);
        state.lstIDPlayers.clear(); state.lstIDPlayers2.clear();
        Collections.shuffle(entrants);
        Map map = MapService.gI().getMapById(51);
        List<Zone> arenas = map == null ? List.of() : map.zones.stream()
                .filter(zone -> zone.getNumOfPlayers() == 0).toList();
        int pairCount = Math.min(entrants.size() / 2, arenas.size());
        for (int i = 0; i < pairCount; i++) {
            Player first = findPlayer(entrants.get(i * 2)), second = findPlayer(entrants.get(i * 2 + 1));
            if (!waiting(first) || !waiting(second)) {
                if (waiting(first)) state.lstIDPlayers.add(first.id);
                if (waiting(second)) state.lstIDPlayers.add(second.id);
                continue;
            }
            Zone arena = arenas.get(i);
            if (first.pet != null) first.pet.changeStatus(Pet.GOHOME);
            if (second.pet != null) second.pet.changeStatus(Pet.GOHOME);
            Match match = new Match(first, second, arena, now);
            matches.add(match);
            move(first, arena, 300); move(second, arena, 468);
            if (first.zone != arena || second.zone != arena) {
                matches.remove(match);
                resetFighter(first, arena); resetFighter(second, arena);
                if (waiting(first)) state.lstIDPlayers.add(first.id);
                if (waiting(second)) state.lstIDPlayers.add(second.id);
                continue;
            }
            contested = true;
            first._friendGiaoDich = second; second._friendGiaoDich = first;
            setPk(first, false); setPk(second, false);
            state.lstIDPlayers2.add(first.id); state.lstIDPlayers2.add(second.id);
        }
        // Carry an odd entrant (or entrants waiting for an arena) to the next round.
        state.lstIDPlayers.addAll(entrants.subList(pairCount * 2, entrants.size()));
    }

    private void resolve(Match match, Player winner) {
        if (!matches.remove(match)) return;
        resetFighter(match.first, match.arena); resetFighter(match.second, match.arena);
        state.lstIDPlayers2.remove(match.first.id); state.lstIDPlayers2.remove(match.second.id);
        if (winner != null && waiting(winner) && !state.lstIDPlayers.contains(winner.id)) {
            state.lstIDPlayers.add(winner.id);
            if (state.typeDHVT == 5) winner.inventory.addGold(10000);
            else winner.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) winner.inventory.gem + 2 * state.typeDHVT);
            Service.getInstance().sendMoney(winner);
            Service.getInstance().sendThongBao(winner, "Bạn đã thắng vòng đấu, nhận được " + state.costRoundDHVT());
            if (state.roundNow >= 2) nro.services.TaskService.gI().doneTask(winner, nro.consts.ConstTask.TASK_18_1);
        }
    }

    public synchronized void winRoundDHVT(Player winner, Player loser) {
        for (Match match : new ArrayList<>(matches)) {
            if ((match.first == winner && match.second == loser) || (match.second == winner && match.first == loser)) {
                if (onArena(winner, match.arena) && !onArena(loser, match.arena)) resolve(match, winner);
                return;
            }
        }
    }

    private void finishTournament() {
        if (state.lstIDPlayers.size() == 1) {
            Player winner = findPlayer(state.lstIDPlayers.get(0));
            if (waiting(winner)) {
                if (!contested) {
                    if (state.typeDHVT == 5) winner.inventory.addGold(10000);
                    else winner.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) winner.inventory.gem + 2 * state.typeDHVT);
                    Service.getInstance().sendMoney(winner);
                    Service.getInstance().sendThongBao(winner, "Không đủ đối thủ, bạn được hoàn lệ phí đăng ký");
                    state.lstIDPlayers.clear(); state.lstIDPlayers2.clear(); state.roundNow = 0;
                    return;
                }
                // Both final paths use the existing 100-gem champion reward.
                winner.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) winner.inventory.gem + 100);
                Service.getInstance().sendMoney(winner);
                Service.getInstance().sendThongBao(winner, "Bạn đã vô địch giải đấu và nhận được 100 ngọc");
            }
        }
        state.lstIDPlayers.clear(); state.lstIDPlayers2.clear(); state.roundNow = 0;
        state.openDHVT = false;
    }

    public byte hourToTypeDHVT(int hour) {
        // Đảm bảo giờ luôn nằm trong khoảng từ 0 đến 23
        hour = Math.floorMod(hour, 24);

//        System.out.println("Đại hội võ thuật hour: " + hour);
        if (hour == 8 || hour == 13 || hour == 18) {
            return 1;
        } else if (hour == 9 || hour == 14 || hour == 19) {
            return 2;
        } else if (hour == 10 || hour == 15 || hour == 20) {
            return 3;
        } else if (hour == 11 || hour == 16 || hour == 21) {
            return 4;
        } else if (hour == 12 || hour == 17 || hour == 22 || hour == 23 || hour == 0) {
            return 5;
        } else {
            return 0;
        }
    }

    public boolean canRegisDHVT(long sucManh) {
        if (DaiHoiVoThuatManager.gI().typeDHVT == (byte) 1 && sucManh < 1500000L) {
            return true;
        } else if (DaiHoiVoThuatManager.gI().typeDHVT == (byte) 2 && sucManh >= 1500000L && sucManh < 15000000L) {
            return true;
        } else if (DaiHoiVoThuatManager.gI().typeDHVT == (byte) 3 && sucManh >= 15000000L && sucManh < 150000000L) {
            return true;
        } else if (DaiHoiVoThuatManager.gI().typeDHVT == (byte) 4 && sucManh >= 150000000L && sucManh < 1500000000L) {
            return true;
        } else if (DaiHoiVoThuatManager.gI().typeDHVT == (byte) 5) {
            return true;
        }
        return false;
    }

    public String textDaiHoi(long sucManh) {
        if (sucManh < 1500000L) {
            return "|7|[Bạn chỉ có thể tham gia giải Ngoại hạng và Nhi đồng]";
        } else if (sucManh >= 1500000L && sucManh < 15000000L) {
            return "|7|[Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 1]";
        } else if (sucManh >= 15000000L && sucManh < 150000000L) {
            return "|7|[Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 2]";
        } else if (sucManh >= 150000000L && sucManh < 1500000000L) {
            return "|7|[Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 3]";
        } else if (sucManh >= 1500000000L) {
            return "|7|[Bạn chỉ có thể tham gia giải Ngoại hạng]";
        } else {
            return null;
        }
    }

    public String textDaiHoi2(long sucManh) {
        if (sucManh < 1500000L) {
            return "Bạn chỉ có thể tham gia giải Ngoại hạng và Nhi đồng";
        } else if (sucManh >= 1500000L && sucManh < 15000000L) {
            return "Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 1";
        } else if (sucManh >= 15000000L && sucManh < 150000000L) {
            return "Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 2";
        } else if (sucManh >= 150000000L && sucManh < 1500000000L) {
            return "Bạn chỉ có thể tham gia giải Ngoại hạng và Siêu cấp 3";
        } else if (sucManh >= 1500000000L) {
            return "Bạn chỉ có thể tham gia giải Ngoại hạng";
        } else {
            return null;
        }
    }

}
