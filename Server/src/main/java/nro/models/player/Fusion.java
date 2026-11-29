package nro.models.player;

import nro.consts.ConstPlayer;
import nro.utils.Util;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class Fusion {

    public static final int TIME_FUSION = 600000;

    private Player player;
    public byte typeFusion;
    public long lastTimeFusion;

    public Fusion(Player player) {
        this.player = player;
    }

    public void update() {
        synchronized (player) {
            if (typeFusion != ConstPlayer.NON_FUSION && player.pet == null) {
                typeFusion = ConstPlayer.NON_FUSION;
                nro.services.Service.gI().point(player);
            } else if (typeFusion == ConstPlayer.LUONG_LONG_NHAT_THE && Util.canDoWithTime(lastTimeFusion, TIME_FUSION)) {
                player.pet.unFusion();
            }
        }
    }

    public void dispose() {
        this.player = null;
    }

}
