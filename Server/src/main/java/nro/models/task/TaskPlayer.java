package nro.models.task;

import nro.models.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class TaskPlayer {

    public TaskMain taskMain;

    public SideTask sideTask;
    public List<Achivement> achivements;

    private Player player;

    public TaskPlayer(Player player) {
        this.player = player;
        this.sideTask = new SideTask();
        this.achivements = new ArrayList<>();
    }

    public void addAchievementProgress(int id, int amount) {
        if (player == null || amount <= 0 || player.isPet || player.isBoss || player.isMiniPet) return;
        synchronized (player) {
            for (Achivement achievement : achivements) {
                if (achievement.getId() == id) {
                    if (achievement.isReceive()) return;
                    achievement.count = (int)Math.min(Integer.MAX_VALUE, Math.max(0L, achievement.count) + amount);
                    if (achievement.isDone(player)) achievement.setFinish(true);
                    return;
                }
            }
        }
    }

    public void recordPlayerVictory(Player defeated) {
        if (player == null || defeated == null || defeated == player || defeated.id <= 0
                || defeated.isPet || defeated.isBoss || defeated.isMiniPet) return;
        synchronized (player) {
            for (Achivement achievement : achivements) {
                if (achievement.getId() == nro.consts.ConstAchive.TRAM_TRAN_TRAM_THANG) {
                    if (!achievement.isFinish() && !achievement.isReceive() && achievement.getDefeatedPlayers().add(defeated.id))
                        addAchievementProgress(achievement.getId(), 1);
                    return;
                }
            }
        }
    }

    public void dispose() {
        this.taskMain = null;
        this.sideTask = null;
        this.player = null;
    }

}
