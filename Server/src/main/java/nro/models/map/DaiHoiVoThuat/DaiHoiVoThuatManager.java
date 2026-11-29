package nro.models.map.DaiHoiVoThuat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 *
 * @author louis
 */
public class DaiHoiVoThuatManager {

    private static DaiHoiVoThuatManager instance;

    public volatile boolean openDHVT = false;
    public final List<Long> lstIDPlayers = new CopyOnWriteArrayList<>();
    public final List<Long> lstIDPlayers2 = new CopyOnWriteArrayList<>();
    public volatile long tOpenDHVT = 0;
    public long tNextRound = 0;
    public byte roundNow = 0;
    public volatile byte typeDHVT = 0;

    public int hourDHVT = 0;

    public static DaiHoiVoThuatManager gI() {
        if (instance == null) {
            instance = new DaiHoiVoThuatManager();
        }
        return instance;
    }

    public String nameRoundDHVT() {
        if (typeDHVT == (byte) 1) {
            return "Nhi Đồng";
        } else if (typeDHVT == (byte) 2) {
            return "Siêu Cấp 1";
        } else if (typeDHVT == (byte) 3) {
            return "Siêu Cấp 2";
        } else if (typeDHVT == (byte) 4) {
            return "Siêu Cấp 3";
        } else if (typeDHVT == (byte) 5) {
            return "Ngoại Hạng";
        }
        return "Ngoại Hạng";
    }

    public String timeDHVTnext(int hour) {
        int next = Math.floorMod(hour + 1, 24);
        if (next > 0 && next < 8) next = 8;
        return " vào lúc " + next + "h";
    }

    public String costRoundDHVT() {
        if (typeDHVT == (byte) 1) {
            return "2 ngọc";
        } else if (typeDHVT == (byte) 2) {
            return "4 ngọc";
        } else if (typeDHVT == (byte) 3) {
            return "6 ngọc";
        } else if (typeDHVT == (byte) 4) {
            return "8 ngọc";
        } else if (typeDHVT == (byte) 5) {
            return "10000 vàng";
        }
        return "10000 vàng";
    }

    public boolean isAssignDHVT(long id) {
        for (Long lstIDPlayer : lstIDPlayers) {
            if (lstIDPlayer == id) {
                return true;
            }
        }
        return false;
    }
}
