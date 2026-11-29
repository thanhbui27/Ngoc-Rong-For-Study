package nro.models.map.war;

import lombok.Getter;
import nro.consts.ConstPlayer;
import nro.manager.NamekBallManager;
import nro.models.clan.Clan;
import nro.models.dragon.Poruga;
import nro.models.map.NamekBall;
import nro.models.npc.Npc;
import nro.models.player.Player;
import nro.services.PlayerService;
import nro.services.Service;

/**
 * @author outcast c-cute hột me 😳
 */


public class NamekBallWar {

    private static final NamekBallWar INSTANCE = new NamekBallWar();
    @Getter
    private Player[] holders = new Player[7];
    private Poruga dragon;

    public static NamekBallWar gI() {
        return INSTANCE;
    }

    public synchronized void pickBall(Player player, NamekBall item) {
        if (item.isStone()) {
            Service.getInstance().sendThongBao(player, "Chỉ là cục đá, vác chi cho nặng!");
            return;
        }
        int index = item.getIndex();
        if (player.zone == null || player.zone != item.zone || player.isDie()
                || index < 0 || index >= holders.length || item.isHolding()
                || holders[index] != null || NamekBallManager.gI().findByIndex(index) != item) {
            return;
        }
        if (player.isHoldNamecBall) {
            dropBall(player);
        }
        player.isHoldNamecBall = true;
        PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.PK_ALL);
        item.setHolding(true);
        item.isPickedUp = true;
        holders[index] = player;
        Service.getInstance().sendFlagBag(player);
        item.reAppearItem();
        item.setHolderName(player.name);
        Service.getInstance().sendThongBao(player, "Bạn đang giữ viên ngọc rồng Namek " + (item.getIndex() + 1) + " sao");
    }

    public synchronized void summonDragon(Player player, Npc npc) {
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        if (dragon != null && dragon.isAppear()) {
            return;
        }
        if (holders[0] != player) {
            npc.npcChat(player, "Hãy đem viên ngọc một sao tới gặp em để có thể triệu hồi rồng thần");
            return;
        }
        if (!hasAllBalls(clan)) {
            Service.getInstance().sendThongBao(player, "Cần tập hợp đủ 7 viên ngọc rồng mới có thể triệu hồi rồng thần");
            return;
        }
        NamekBall oneStar = NamekBallManager.gI().findByIndex(0);
        if (oneStar == null || oneStar.isStone()) return;
        if (!oneStar.isCleaning()) {
            oneStar.setCleaning(true);
            oneStar.setCleaningTime(9 * 60);
            npc.npcChat(player, "Hãy đợi 9 phút em lau sạch ngọc rồng,trong thời gian lau ngọc nếu một trong các viên ngọc bị rơi sẽ làm mới thời gian lau");
            return;
        }
        if (oneStar.isCleaning() && oneStar.getCleaningTime() == 0) {
            dragon = new Poruga(player);
            dragon.summon();
        }
    }

    public synchronized boolean hasAllBalls(Clan clan) {
        if (clan == null) return false;
        for (Player holder : holders) {
            if (holder == null || holder.clan == null || holder.clan.id != clan.id
                    || !holder.isHoldNamecBall || holder.zone == null || holder.isDie()) return false;
        }
        return true;
    }

    public synchronized void clearHolders() {
        for (int i = 0; i < holders.length; i++) {
            Player player = holders[i];
            holders[i] = null;
            if (player != null) {
                player.isHoldNamecBall = false;
                Service.getInstance().sendFlagBag(player);
                PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
            }
        }
    }

    public synchronized void dropBall(Player player) {
        for (int i = 0; i < holders.length; i++) {
            if (holders[i] != player) continue;
            holders[i] = null;
            NamekBall ball = NamekBallManager.gI().findByIndex(i);
            NamekBall oneStar = NamekBallManager.gI().findByIndex(0);
            if (oneStar != null) oneStar.setCleaning(false);
            if (ball != null && !ball.isStone()) {
                ball.setCleaning(false);
                if (player.zone != null) {
                    ball.setZone(player.zone);
                    ball.x = player.location.x;
                    ball.y = player.location.y;
                }
                ball.setHolding(false);
                ball.isPickedUp = false;
                ball.setHolderName("");
                ball.reAppearItem();
            }
        }
        player.isHoldNamecBall = false;
        Service.getInstance().sendFlagBag(player);
        PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
    }
}
