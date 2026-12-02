package nro.services.func;

import nro.consts.Cmd;
import nro.consts.ConstNpc;
import nro.consts.ConstPlayer;
import nro.consts.ConstItem;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.map.Zone;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.services.*;
import nro.utils.Log;
import nro.utils.Util;
import nro.services.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 *
 *
 */
public class SummonDragon {

    public static final byte WISHED = 0;
    public static final byte TIME_UP = 1;

    public static final byte DRAGON_SHENRON = 0;
    public static final byte DRAGON_PORUNGA = 1;
    public static final byte DRAGON_BLACK_SHENRON = 2;
    public static final byte DRAGON_ICE_SHENRON = 3;

    public static final short NGOC_RONG_1_SAO = 14;
    public static final short NGOC_RONG_2_SAO = 15;
    public static final short NGOC_RONG_3_SAO = 16;
    public static final short NGOC_RONG_4_SAO = 17;
    public static final short NGOC_RONG_5_SAO = 18;
    public static final short NGOC_RONG_6_SAO = 19;
    public static final short NGOC_RONG_7_SAO = 20;

    public static final short[] NGOC_RONG_HALLOWEEN = {702, 703, 704, 705, 706, 707, 708};
    public static final short[] NGOC_RONG_DEN = {807, 808, 809, 810, 811, 812, 813};
    public static final short[] NGOC_RONG_BANG = {925, 926, 927, 928, 929, 930, 931};
    public static final short[] NGOC_RONG_NAMEK = {353, 354, 355, 356, 357, 358, 359};
    public static final short NGOC_RONG_SIEU_CAP = 1015;
    public static final String SUMMON_SHENRON_TUTORIAL = "Có 3 cách gọi rồng thần. Gọi từ ngọc 1 sao, gọi từ ngọc 2 sao, hoặc gọi từ ngọc 3 sao\n"
            + "Các ngọc 4 sao đến 7 sao không thể gọi rồng thần được\n"
            + "Để gọi rồng 1 sao cần ngọc từ 1 sao đến 7 sao\n"
            + "Để gọi rồng 2 sao cần ngọc từ 2 sao đến 7 sao\n"
            + "Để gọi rồng 3 sao cần ngọc từ 3 sao đến 7sao\n"
            + "Điều ước rồng 3 sao: Capsule 3 sao, hoặc 2 triệu sức mạnh, hoặc 200k vàng\n"
            + "Điều ước rồng 2 sao: Capsule 2 sao, hoặc 20 triệu sức mạnh, hoặc 2 triệu vàng\n"
            + "Điều ước rồng 1 sao: Capsule 1 sao, hoặc 200 triệu sức mạnh, hoặc 20 triệu vàng, hoặc đẹp trai, hoặc....\n"
            + "Ngọc rồng sẽ mất ngay khi gọi rồng dù bạn có ước hay không\n"
            + "Quá 5 phút nếu không ước rồng thần sẽ bay mất";
    public static final String SHENRON_SAY = "Ta sẽ ban cho người 1 điều ước, ngươi có 5 phút, hãy suy nghĩ thật kỹ trước khi quyết định";

    public static final String[] SHENRON_1_STAR_WISHES_1 = new String[]{"Giàu có\n+30 Tỏi\nVàng",
        "Găng tay\nđang mang\nlên 1 cấp", "Chí mạng\nGốc +2%",
        "Thay\nChiêu 2-3\nĐệ tử", "Điều ước\nkhác"};
    public static final String[] SHENRON_1_STAR_WISHES_2 = new String[]{"Đẹp trai\nnhất\nVũ trụ",
        "Giàu có\n+10K\nNgọc", "+200 Tr\nSức mạnh\nvà tiềm\nnăng",
        "Găng tay đệ\nđang mang\nlên 1 cấp",
        "Sao pha lê\n(2 viên)",
        "Điều ước\nkhác"};
    public static final String[] SHENRON_2_STARS_WHISHES = new String[]{"Giàu có\n+2K\nNgọc",
        "+20 Tr\nSức mạnh\nvà tiềm năng", "Giàu có\n+200 Tr\nVàng"};
    public static final String[] SHENRON_3_STARS_WHISHES = new String[]{"Giàu có\n+200\nNgọc",
        "+2 Tr\nSức mạnh\nvà tiềm năng", "Giàu có\n+20 Tr\nVàng"};
    // --------------------------------------------------------------------------
    public static final String BLACK_SHENRON_SAY = "Ta sẽ ban cho người 1 điều ước, ngươi có 5 phút, hãy suy nghĩ thật kỹ trước khi quyết định"
            + "\n 1) Cải trang Gohan Siêu Nhân (Chỉ số ngẫu nhiên 10 Ngày) "
            + "\n 2) Cải trang Biden Siêu Nhân (Chỉ số ngẫu nhiên 10 Ngày) "
            + "\n 3) Cải trang Cô nương Siêu Nhân (Chỉ số ngẫu nhiên 10 Ngày) "
            + "\n 4) Pet Thỏ Ốm (Chỉ số ngẫu nhiên 10 Ngày) "
            + "\n 5) Pet Thỏ Mập (Chỉ số ngẫu nhiên 10 Ngày) ";

    public static final String[] BLACK_SHENRON_WISHES = new String[]{"Điều\nước 1", "Điều\nước 2", "Điều\nước 3",
        "Điều\nước 4", "Điều\nước 5", "Rương\nSao pha lê", "Ngọc Rồng Xanh\nhoặc SPL Ánh Kim"};
    public static final String[] BLACK_SHENRON_WISHES_WITH_PET_SKILL5 = new String[]{"Điều\nước 1", "Điều\nước 2",
        "Điều\nước 3", "Điều\nước 4", "Điều\nước 5", "Rương\nSao pha lê", "Ngọc Rồng Xanh\nhoặc SPL Ánh Kim", "Nâng cấp\nchiêu 5\nđệ tử"};

    public static boolean canWishUpgradePetSkill5(Player pl) {
        return pl != null && pl.pet != null && pl.pet.isGen2
                && pl.pet.playerSkill != null && pl.pet.playerSkill.skills.size() >= 5
                && pl.pet.playerSkill.skills.get(4) != null
                && pl.pet.playerSkill.skills.get(4).skillId != -1
                && pl.pet.playerSkill.skills.get(4).point < nro.models.player.Pet.GEN2_SKILL5_MAX_LEVEL;
    }

    public static String[] getBlackShenronWishes(Player pl) {
        return canWishUpgradePetSkill5(pl) ? BLACK_SHENRON_WISHES_WITH_PET_SKILL5 : BLACK_SHENRON_WISHES;
    }

    public static String getBlackShenronSay(Player pl) {
        if (canWishUpgradePetSkill5(pl)) {
            return BLACK_SHENRON_SAY + "\n 6) Rương Sao pha lê\n 7) Ngọc Rồng Xanh hoặc SPL Ánh Kim"
                    + "\n 8) Nâng cấp chiêu 5 đệ tử (+1 cấp, tối đa cấp 3)";
        }
        return BLACK_SHENRON_SAY + "\n 6) Rương Sao pha lê\n 7) Ngọc Rồng Xanh hoặc SPL Ánh Kim";
    }
    // -----------------------------------------------------------------------------
    public static final String ICE_SHENRON_SAY = "Ta sẽ ban cho người 1 điều ước, ngươi có 5 phút, hãy suy nghĩ thật kỹ trước khi quyết định"
            + "\n 1) Cải trang chichi noel chỉ số SĐ: 20-35%, HP: 12%, KI: 25%, SĐCM: 10-35%, Kháng Lạnh."
            + "\n 2) Cải trang videl noel chỉ số SĐ: 25%, HP: 12%, KI: 30-50%, Cute hồi 2% Ki, Kháng lạnh."
            + "\n 3) Cải trang mabu noel chỉ số SĐ: 25%, HP: 1-20%. KI: 25%, HP+10%/30s, Kháng Lạnh.";

    public static final String[] ICE_SHENRON_WISHES = new String[]{"Điều\nước 1", "Điều\nước 2", "Điều\nước 3"};

    private static SummonDragon instance;
    private final Map pl_dragonStar;
    private long lastTimeShenronAppeared;
    private long lastTimeShenronWait;
    private final int timeResummonShenron = 0;
    // private final int timeResummonShenron = 0;
    private volatile boolean isShenronAppear;
    public volatile boolean isBlackShenronAppear;
    public volatile boolean isIcecShenronAppear;
    private final int timeShenronWait = 300000;

    private final Thread update;
    private boolean active;

    public boolean isPlayerDisconnect;
    public volatile Player playerSummonShenron;
    private int playerSummonShenronId;
    private Zone mapShenronAppear;
    private byte shenronStar;
    private int menuShenron;
    private byte select;

    private SummonDragon() {
        this(true);
    }

    SummonDragon(boolean startUpdater) {
        this.pl_dragonStar = new HashMap<>();
        this.update = new Thread(() -> {
            while (active) {
                try {
                    if (isShenronAppear) {
                        if (isPlayerDisconnect) {

                            List<Player> players = mapShenronAppear.getPlayers();
                            synchronized (players) {
                                for (Player plMap : players) {
                                    if (plMap.id == playerSummonShenronId) {
                                        playerSummonShenron = plMap;
                                        reSummonShenron(DRAGON_SHENRON);
                                        isPlayerDisconnect = false;
                                        break;
                                    }
                                }
                            }

                        }
                        if (Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) {
                            shenronLeave(playerSummonShenron, TIME_UP);
                        }
                    } else if (isBlackShenronAppear) {
                        if (isPlayerDisconnect) {

                            List<Player> players = mapShenronAppear.getPlayers();
                            synchronized (players) {
                                for (Player plMap : players) {
                                    if (plMap.id == playerSummonShenronId) {
                                        playerSummonShenron = plMap;
                                        reSummonShenron(DRAGON_BLACK_SHENRON);
                                        isPlayerDisconnect = false;
                                        break;
                                    }
                                }
                            }

                        }
                        if (Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) {
                            shenronLeave(playerSummonShenron, TIME_UP);
                        }
                    } else if (isIcecShenronAppear) {
                        if (isPlayerDisconnect) {

                            List<Player> players = mapShenronAppear.getPlayers();
                            synchronized (players) {
                                for (Player plMap : players) {
                                    if (plMap.id == playerSummonShenronId) {
                                        playerSummonShenron = plMap;
                                        reSummonShenron(DRAGON_ICE_SHENRON);
                                        isPlayerDisconnect = false;
                                        break;
                                    }
                                }
                            }

                        }
                        if (Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) {
                            shenronLeave(playerSummonShenron, TIME_UP);
                        }
                    }
                    Thread.sleep(1000);
                } catch (Exception e) {
                    Log.error(SummonDragon.class, e);
                }
            }
        });
        this.update.setDaemon(true);
        if (startUpdater) this.active();
    }

    private void active() {
        if (!active) {
            active = true;
            this.update.start();
        }
    }

    public static synchronized SummonDragon gI() {
        if (instance == null) {
            instance = new SummonDragon();
        }
        return instance;
    }

    public synchronized void openMenuSummonShenron(Player pl, byte dragonBallStar, byte Dragon) {
        if (pl == playerSummonShenron && dragonActive()) return;
        switch (Dragon) {
            case DRAGON_SHENRON:
                this.pl_dragonStar.put(pl, dragonBallStar);
                NpcService.gI().createMenuConMeo(pl, ConstNpc.SUMMON_SHENRON, -1, "Bạn muốn gọi rồng thần ?",
                        "Hướng\ndẫn thêm\n(mới)", "Gọi\nRồng Thần\n" + dragonBallStar + " Sao");
                break;
            case DRAGON_BLACK_SHENRON:
                this.pl_dragonStar.put(pl, dragonBallStar);
                NpcService.gI().createMenuConMeo(pl, ConstNpc.SUMMON_BLACK_SHENRON, -1, "Bạn muốn gọi Rồng Siêu Cấp ?",
                        "Đồng ý", "Chê");
                break;
            case DRAGON_ICE_SHENRON:
                this.pl_dragonStar.put(pl, dragonBallStar);
                NpcService.gI().createMenuConMeo(pl, ConstNpc.SUMMON_ICE_SHENRON, -1, "Bạn muốn gọi Rồng Băng ?",
                        "Đồng ý", "Chê");
                break;
        }

    }

    public void summonShenron(Player pl) {
        synchronized (pl) {
            synchronized (this) {
                if (pl.zone.map.mapId == 0 || pl.zone.map.mapId == 7 || pl.zone.map.mapId == 14) {
                    if (checkShenronBall(pl, DRAGON_SHENRON)) {
                        if (dragonActive()) {
                            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                            return;
                        }

                        if (Util.canDoWithTime(lastTimeShenronAppeared, timeResummonShenron)) {
                            // gọi rồng
                            playerSummonShenron = pl;
                            playerSummonShenronId = (int) pl.id;
                            mapShenronAppear = pl.zone;
                            menuShenron = select = -1;
                            shenronStar = (Byte) pl_dragonStar.get(pl);
                            byte dragonStar = (byte) pl_dragonStar.get(playerSummonShenron);
                            int begin = NGOC_RONG_1_SAO;
                            switch (dragonStar) {
                                case 2:
                                    begin = NGOC_RONG_2_SAO;
                                    break;
                                case 3:
                                    begin = NGOC_RONG_3_SAO;
                                    break;
                            }
                            for (int i = begin; i <= NGOC_RONG_7_SAO; i++) {
                                InventoryService.gI().subQuantityItemsBag(pl, InventoryService.gI().findItemBagByTemp(pl, i),
                                        1);
                            }
                            isShenronAppear = true;
                            lastTimeShenronWait = System.currentTimeMillis();
                            InventoryService.gI().sendItemBags(pl);
                            sendNotifyShenronAppear(DRAGON_SHENRON);
                            activeShenron(pl, true);
                            sendWhishesShenron(pl);
                        } else {
                            int timeLeft = (int) ((timeResummonShenron - (System.currentTimeMillis() - lastTimeShenronAppeared))
                                    / 1000);
                            Service.getInstance().sendThongBao(pl,
                                    "Vui lòng đợi " + (timeLeft < 60 ? timeLeft + " giây" : timeLeft / 60 + " phút") + " nữa");
                        }
                    }
                } else {
                    Service.getInstance().sendThongBao(pl, "Chỉ được gọi rồng thần ở ngôi làng trước nhà");
                }
            }
        }
    }

    public void summonBlackShenron(Player pl) {
        synchronized (pl) {
            synchronized (this) {
                if (pl.zone.map.mapId == 5) {
                    if (checkShenronBall(pl, DRAGON_BLACK_SHENRON)) {
                        if (dragonActive()) {
                            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                            return;
                        }
                        if (Util.canDoWithTime(lastTimeShenronAppeared, timeResummonShenron)) {
                            playerSummonShenron = pl;
                            playerSummonShenronId = (int) pl.id;
                            mapShenronAppear = pl.zone;
                            menuShenron = select = -1;
                            shenronStar = (Byte) pl_dragonStar.get(pl);
                            InventoryService.gI().subQuantityItemsBag(pl,
                                    InventoryService.gI().findItemBagByTemp(pl, NGOC_RONG_SIEU_CAP), 1);
                            isBlackShenronAppear = true;
                            lastTimeShenronWait = System.currentTimeMillis();
                            InventoryService.gI().sendItemBags(pl);
                            sendNotifyShenronAppear(DRAGON_BLACK_SHENRON);
                            activeDragonNew(pl, true, (byte) 60);
                            sendWhishesShenron(pl);
                        } else {
                            int timeLeft = (int) ((timeResummonShenron - (System.currentTimeMillis() - lastTimeShenronAppeared))
                                    / 1000);
                            Service.getInstance().sendThongBao(pl,
                                    "Vui lòng đợi " + (timeLeft < 60 ? timeLeft + " giây" : timeLeft / 60 + " phút") + " nữa");
                        }
                    }
                } else {
                    Service.getInstance().sendThongBao(pl, "Chỉ được gọi rồng siêu cấp ở Đảo Kame");
                }
            }
        }
    }

    public void summonIceShenron(Player pl) {
        synchronized (pl) {
            synchronized (this) {
                if (pl.zone.map.mapId == 5) {
                    if (checkShenronBall(pl, DRAGON_ICE_SHENRON)) {
                        if (dragonActive()) {
                            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                            return;
                        }
                        if (Util.canDoWithTime(lastTimeShenronAppeared, timeResummonShenron)) {
                            playerSummonShenron = pl;
                            playerSummonShenronId = (int) pl.id;
                            mapShenronAppear = pl.zone;
                            menuShenron = select = -1;
                            shenronStar = (Byte) pl_dragonStar.get(pl);

                            for (int i : NGOC_RONG_BANG) {
                                InventoryService.gI().subQuantityItemsBag(pl, InventoryService.gI().findItemBagByTemp(pl, i),
                                        1);
                            }
                            isIcecShenronAppear = true;
                            lastTimeShenronWait = System.currentTimeMillis();
                            InventoryService.gI().sendItemBags(pl);
                            sendNotifyShenronAppear(DRAGON_ICE_SHENRON);
                            activeDragonNew(pl, true, (byte) 59);
                            sendWhishesShenron(pl);
                        } else {
                            int timeLeft = (int) ((timeResummonShenron - (System.currentTimeMillis() - lastTimeShenronAppeared))
                                    / 1000);
                            Service.getInstance().sendThongBao(pl,
                                    "Vui lòng đợi " + (timeLeft < 60 ? timeLeft + " giây" : timeLeft / 60 + " phút") + " nữa");
                        }
                    }
                } else {
                    Service.getInstance().sendThongBao(pl, "Chỉ được gọi rồng siêu cấp ở Đảo Kame");
                }
            }
        }
    }

    private void reSummonShenron(byte Dragon) {
        switch (Dragon) {
            case DRAGON_SHENRON:
                activeShenron(playerSummonShenron, true);
                sendWhishesShenron(playerSummonShenron);
                break;
            case DRAGON_BLACK_SHENRON:
                isBlackShenronAppear = true;
                activeDragonNew(playerSummonShenron, true, (byte) 60);
                sendWhishesShenron(playerSummonShenron);
                break;
            case DRAGON_ICE_SHENRON:
                isIcecShenronAppear = true;
                activeDragonNew(playerSummonShenron, true, (byte) 59);
                sendWhishesShenron(playerSummonShenron);
                break;
        }

    }

    private void sendWhishesShenron(Player pl) {
        byte dragonStar = this.shenronStar;
        switch (dragonStar) {
            case 1:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                break;
            case 2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_2, SHENRON_SAY, SHENRON_2_STARS_WHISHES);
                break;
            case 3:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_3, SHENRON_SAY, SHENRON_3_STARS_WHISHES);
                break;
            case (byte) NGOC_RONG_SIEU_CAP:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.BLACK_SHENRON, getBlackShenronSay(pl),
                        getBlackShenronWishes(pl));
                break;
            case (byte) 925:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.ICE_SHENRON, ICE_SHENRON_SAY, ICE_SHENRON_WISHES);
                break;
        }
    }

    private void activeShenron(Player pl, boolean appear) {
        Message msg;
        try {
            msg = new Message(-83);
            msg.writer().writeByte(appear ? 0 : (byte) 1);
            if (appear) {
                msg.writer().writeShort(pl.zone.map.mapId);
                msg.writer().writeShort(pl.zone.map.bgId);
                msg.writer().writeByte(pl.zone.zoneId);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeUTF("");
                msg.writer().writeShort(pl.location.x);
                msg.writer().writeShort(pl.location.y);
                msg.writer().writeByte(DRAGON_SHENRON);
                lastTimeShenronWait = System.currentTimeMillis();
                isShenronAppear = true;
            }
            Service.getInstance().sendMessAllPlayer(msg);
        } catch (Exception e) {
        }
    }

    public void activeDragonNew(Player pl, boolean appear, byte eff) {
        Message msg;
        try {
            msg = new Message(Cmd.CALL_DRAGON);
            msg.writer().writeByte(appear ? 0 : (byte) 1);
            if (appear) {
                msg.writer().writeShort(pl.zone.map.mapId);
                msg.writer().writeShort(pl.zone.map.bgId);
                msg.writer().writeByte(pl.zone.zoneId);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeUTF("");
                msg.writer().writeShort(pl.location.x);
                msg.writer().writeShort(pl.location.y);
                msg.writer().writeByte(DRAGON_PORUNGA);
                pl.zone.effDragon = eff;
                lastTimeShenronWait = System.currentTimeMillis();
            }
            Service.getInstance().sendMessAllPlayer(msg);
        } catch (Exception e) {
        }
    }

    private boolean dragonActive() {
        return isShenronAppear || isBlackShenronAppear || isIcecShenronAppear;
    }

    private boolean checkShenronBall(Player pl, byte dragon) {
        Object selected = pl_dragonStar.get(pl);
        if (!(selected instanceof Byte)) return false;
        byte star = (Byte) selected;
        int first, last;
        if (dragon == DRAGON_SHENRON && star >= 1 && star <= 3) {
            first = NGOC_RONG_1_SAO + star - 1; last = NGOC_RONG_7_SAO;
        } else if (dragon == DRAGON_BLACK_SHENRON && star == (byte) NGOC_RONG_SIEU_CAP) {
            first = last = NGOC_RONG_SIEU_CAP;
        } else if (dragon == DRAGON_ICE_SHENRON && star == (byte) NGOC_RONG_BANG[0]) {
            first = NGOC_RONG_BANG[0]; last = NGOC_RONG_BANG[6];
        } else return false;
        for (int id = first; id <= last; id++) {
            Item ball = InventoryService.gI().findItemBagByTemp(pl, id);
            if (ball == null || ball.quantity <= 0) {
                Service.getInstance().sendThongBao(pl, "Bạn chưa có đủ bộ Ngọc Rồng để gọi");
                return false;
            }
        }
        return true;
    }

    private void sendNotifyShenronAppear(int Dragon) {
        Message msg;
        try {
            msg = new Message(-25);
            switch (Dragon) {
                case DRAGON_SHENRON:
                    msg.writer().writeUTF(playerSummonShenron.name + " vừa gọi rồng thần tại "
                            + playerSummonShenron.zone.map.mapName + " khu vực " + playerSummonShenron.zone.zoneId);
                    Service.getInstance().sendMessAllPlayerIgnoreMe(playerSummonShenron, msg);
                    break;
                case DRAGON_BLACK_SHENRON:
                    msg.writer().writeUTF(playerSummonShenron.name + " vừa gọi rồng siêu cấp tại "
                            + playerSummonShenron.zone.map.mapName + " khu vực " + playerSummonShenron.zone.zoneId);
                    Service.getInstance().sendMessAllPlayerIgnoreMe(playerSummonShenron, msg);
                    break;
                case DRAGON_ICE_SHENRON:
                    msg.writer().writeUTF(playerSummonShenron.name + " vừa gọi rồng băng tại "
                            + playerSummonShenron.zone.map.mapName + " khu vực " + playerSummonShenron.zone.zoneId);
                    Service.getInstance().sendMessAllPlayerIgnoreMe(playerSummonShenron, msg);
                    break;
            }

            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void confirmWish(Player player) {
        if (player == null) return;
        synchronized (player) {
            synchronized (this) {
                if (player != playerSummonShenron) return;
                completeWish();
            }
        }
    }

    private void completeWish() {
        if (playerSummonShenron == null || (!isShenronAppear && !isBlackShenronAppear && !isIcecShenronAppear)) return;
        String[] choices = wishes(playerSummonShenron, menuShenron);
        if (choices == null || select < 0 || select >= choices.length
                || (menuShenron == ConstNpc.SHENRON_1_1 || menuShenron == ConstNpc.SHENRON_1_2)
                    && select == choices.length - 1) return;
        boolean crystalWish = false;
        switch (this.menuShenron) {
            case ConstNpc.SHENRON_1_1:
                switch (this.select) {
                    case 0: // 30 tỷ
                        this.playerSummonShenron.inventory.addGold(30000000000L);
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;

                    case 1: // găng tay đang đeo lên 1 cấp
                        Item item = this.playerSummonShenron.inventory.itemsBody.get(2);
                        if (item.isNotNullItem()) {
                            int level = 0;
                            for (ItemOption io : item.itemOptions) {
                                if (io.optionTemplate.id == 72) {
                                    level = io.param;
                                    if (level < 7) {
                                        io.param++;
                                    }
                                    break;
                                }
                            }
                            if (level < 7) {
                                if (level == 0) {
                                    item.itemOptions.add(new ItemOption(72, 1));
                                }
                                for (ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate.id == 0) {
                                        io.param += (io.param * 10 / 100);
                                        break;
                                    }
                                }
                                InventoryService.gI().sendItemBody(playerSummonShenron);
                            } else {
                                Service.getInstance().sendThongBao(playerSummonShenron,
                                        "Găng tay của ngươi đã đạt cấp tối đa");
                                reOpenShenronWishes(playerSummonShenron);
                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Ngươi hiện tại có đeo găng đâu");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 2: // chí mạng +2%
                        if (this.playerSummonShenron.nPoint.critg < 9) {
                            this.playerSummonShenron.nPoint.critg += 2;
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Điều ước này đã quá sức với ta, ta sẽ cho ngươi chọn lại");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 3: // thay chiêu 2-3 đệ tử
                        if (playerSummonShenron.pet != null) {
                            if (playerSummonShenron.pet.playerSkill.skills.get(1).skillId != -1) {
                                playerSummonShenron.pet.openSkill2();
                                if (playerSummonShenron.pet.playerSkill.skills.get(2).skillId != -1) {
                                    playerSummonShenron.pet.openSkill3();
                                }
                            } else {
                                Service.getInstance().sendThongBao(playerSummonShenron,
                                        "Ít nhất đệ tử ngươi phải có chiêu 2 chứ!");
                                reOpenShenronWishes(playerSummonShenron);
                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Ngươi làm gì có đệ tử?");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                }
                break;
            case ConstNpc.SHENRON_1_2:
                switch (this.select) {
                    case 0: // đẹp trai nhất vũ trụ
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item avtVip = ItemService.gI().createLegacyItem((short) 2142, 1);
                            if (Util.isTrue(1, 100)) {
                                avtVip.itemOptions.add(new ItemOption(50, Util.nextInt(30, 35)));
                                avtVip.itemOptions.add(new ItemOption(77, Util.nextInt(10, 15)));
                                avtVip.itemOptions.add(new ItemOption(103, Util.nextInt(30, 35)));
                            } else {
                                avtVip.itemOptions.add(new ItemOption(50, Util.nextInt(10, 30)));
                                avtVip.itemOptions.add(new ItemOption(77, Util.nextInt(1, 9)));
                                avtVip.itemOptions.add(new ItemOption(103, Util.nextInt(10, 30)));
                            }
                            InventoryService.gI().addItemBag(playerSummonShenron, avtVip, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 1: // +1,5 ngọc
                        this.playerSummonShenron.inventory.gem += 10000;
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;
                    case 2: // +200 tr smtn
                        if (false) {
                            Service.getInstance().addSMTN(this.playerSummonShenron, (byte) 2, 200000000, false);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Xin lỗi, điều ước này khó quá, ta không thể thực hiện.");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 3: // găng tay đệ lên 1 cấp
                        if (this.playerSummonShenron != null && this.playerSummonShenron.pet != null) {
                            Item item = this.playerSummonShenron.pet.inventory.itemsBody.get(2);
                            if (item.isNotNullItem()) {
                                int level = 0;
                                for (ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate.id == 72) {
                                        level = io.param;
                                        if (level < 7) {
                                            io.param++;
                                        }
                                        break;
                                    }
                                }
                                if (level < 7) {
                                    if (level == 0) {
                                        item.itemOptions.add(new ItemOption(72, 1));
                                    }
                                    for (ItemOption io : item.itemOptions) {
                                        if (io.optionTemplate.id == 0) {
                                            io.param += (io.param * 10 / 100);
                                            break;
                                        }
                                    }
                                    Service.getInstance().point(playerSummonShenron);
                                } else {
                                    Service.getInstance().sendThongBao(playerSummonShenron,
                                            "Găng tay của đệ ngươi đã đạt cấp tối đa");
                                    reOpenShenronWishes(playerSummonShenron);
                                    return;
                                }
                            } else {
                                Service.getInstance().sendThongBao(playerSummonShenron,
                                        "Đệ ngươi hiện tại có đeo găng đâu");
                                reOpenShenronWishes(playerSummonShenron);
                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Ngươi đâu có đệ tử");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 4:
                        if (!CrystalStarService.grant(playerSummonShenron, null, CrystalStarService.ordinaryWishRewards())) {
                            reOpenShenronWishes(playerSummonShenron); return;
                        }
                        crystalWish = true;
                        break;
                }
                break;
            case ConstNpc.SHENRON_2:
                switch (this.select) {
                    case 0: // +150 ngọc
                        this.playerSummonShenron.inventory.gem += 2000;
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;
                    case 1: // +20 tr smtn
                        if (false) {
                            Service.getInstance().addSMTN(this.playerSummonShenron, (byte) 2, 20000000, false);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Xin lỗi, điều ước này khó quá, ta không thể thực hiện.");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }

                        break;
                    case 2: // 2 tr vàng
                        this.playerSummonShenron.inventory.addGold(200000000);
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;
                }
                break;
            case ConstNpc.SHENRON_3:
                switch (this.select) {
                    case 0: // +15 ngọc
                        this.playerSummonShenron.inventory.gem += 200;
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;
                    case 1: // +2 tr smtn
                        if (false) {
                            Service.getInstance().addSMTN(this.playerSummonShenron, (byte) 2, 2000000, false);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Xin lỗi, điều ước này khó quá, ta không thể thực hiện.");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 2: // 200k vàng
                        this.playerSummonShenron.inventory.addGold(20000000);
                        PlayerService.gI().sendInfoHpMpMoney(this.playerSummonShenron);
                        break;
                }
                break;
            case ConstNpc.BLACK_SHENRON:
                switch (this.select) {
                    case 0:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item ctGohan = ItemService.gI().createLegacyItem((short) 989);
                            ctGohan.itemOptions.add(new ItemOption(50, Util.nextInt(20, 30)));
                            ctGohan.itemOptions.add(new ItemOption(77, Util.nextInt(20, 30)));
                            ctGohan.itemOptions.add(new ItemOption(103, Util.nextInt(20, 30)));
                            ctGohan.itemOptions.add(new ItemOption(5, Util.nextInt(20, 30)));
                            ctGohan.itemOptions.add(new ItemOption(47, Util.nextInt(5, 15)));

                            ctGohan.itemOptions.add(new ItemOption(93, 10));
                            InventoryService.gI().addItemBag(playerSummonShenron, ctGohan, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 1:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item ctBiden = ItemService.gI().createLegacyItem((short) 990);
                            ctBiden.itemOptions.add(new ItemOption(50, Util.nextInt(20, 30)));
                            ctBiden.itemOptions.add(new ItemOption(77, Util.nextInt(20, 30)));
                            ctBiden.itemOptions.add(new ItemOption(103, Util.nextInt(20, 30)));
                            ctBiden.itemOptions.add(new ItemOption(5, Util.nextInt(20, 30)));
                            ctBiden.itemOptions.add(new ItemOption(47, Util.nextInt(5, 15)));

                            ctBiden.itemOptions.add(new ItemOption(93, 10));
                            InventoryService.gI().addItemBag(playerSummonShenron, ctBiden, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 2:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item ctConuong = ItemService.gI().createLegacyItem((short) 991);
                            ctConuong.itemOptions.add(new ItemOption(50, Util.nextInt(20, 30)));
                            ctConuong.itemOptions.add(new ItemOption(77, Util.nextInt(20, 30)));
                            ctConuong.itemOptions.add(new ItemOption(103, Util.nextInt(20, 30)));
                            ctConuong.itemOptions.add(new ItemOption(5, Util.nextInt(20, 30)));
                            ctConuong.itemOptions.add(new ItemOption(47, Util.nextInt(5, 15)));

                            ctConuong.itemOptions.add(new ItemOption(93, 10));
                            InventoryService.gI().addItemBag(playerSummonShenron, ctConuong, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 3:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item PetThoOm = ItemService.gI().createLegacyItem((short) 1039);
                            PetThoOm.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
                            PetThoOm.itemOptions.add(new ItemOption(77, Util.nextInt(5, 10)));
                            PetThoOm.itemOptions.add(new ItemOption(103, Util.nextInt(5, 10)));
                            PetThoOm.itemOptions.add(new ItemOption(93, 10));
                            InventoryService.gI().addItemBag(playerSummonShenron, PetThoOm, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 4:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item PetThoMap = ItemService.gI().createLegacyItem((short) 1040);
                            PetThoMap.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
                            PetThoMap.itemOptions.add(new ItemOption(77, Util.nextInt(5, 10)));
                            PetThoMap.itemOptions.add(new ItemOption(103, Util.nextInt(5, 10)));
                            PetThoMap.itemOptions.add(new ItemOption(93, 10));
                            InventoryService.gI().addItemBag(playerSummonShenron, PetThoMap, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 5:
                        if (!CrystalStarService.grant(playerSummonShenron, null,
                                List.of(ItemService.gI().createLegacyItem((short)ConstItem.RUONG_SAO_PHA_LE)))) {
                            reOpenShenronWishes(playerSummonShenron); return;
                        }
                        crystalWish = true;
                        break;
                    case 6:
                        if (!CrystalStarService.grant(playerSummonShenron, null, List.of(CrystalStarService.randomEndgame()))) {
                            reOpenShenronWishes(playerSummonShenron); return;
                        }
                        crystalWish = true;
                        break;
                    case 7:
                        if (canWishUpgradePetSkill5(playerSummonShenron)
                                && nro.utils.SkillUtil.upSkillPet5(playerSummonShenron.pet.playerSkill.skills)) {
                            Service.getInstance().showInfoPet(playerSummonShenron);
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Nâng cấp chiêu 5 đệ tử lên cấp "
                                            + playerSummonShenron.pet.playerSkill.skills.get(4).point
                                            + " thành công!");
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron,
                                    "Đệ tử chưa mở chiêu 5 hoặc chiêu 5 đã đạt cấp tối đa (cấp 3)");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                }
                break;
            case ConstNpc.ICE_SHENRON:
                switch (this.select) {
                    case 0:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item it = ItemService.gI().createLegacyItem((short) 827);
                            it.itemOptions.add(new ItemOption(50, Util.nextInt(20, 25)));
                            it.itemOptions.add(new ItemOption(77, 12));
                            it.itemOptions.add(new ItemOption(103, 25));
                            it.itemOptions.add(new ItemOption(5, Util.nextInt(10, 35)));
                            it.itemOptions.add(new ItemOption(106, 0));
                            InventoryService.gI().addItemBag(playerSummonShenron, it, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 1:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item it = ItemService.gI().createLegacyItem((short) 827);
                            it.itemOptions.add(new ItemOption(50, 25));
                            it.itemOptions.add(new ItemOption(77, 12));
                            it.itemOptions.add(new ItemOption(103, Util.nextInt(30, 50)));
                            it.itemOptions.add(new ItemOption(162, 2));
                            it.itemOptions.add(new ItemOption(106, 0));
                            InventoryService.gI().addItemBag(playerSummonShenron, it, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                    case 2:
                        if (InventoryService.gI().getCountEmptyBag(playerSummonShenron) > 0) {
                            Item it = ItemService.gI().createLegacyItem((short) 937);
                            it.itemOptions.add(new ItemOption(50, 25));
                            it.itemOptions.add(new ItemOption(77, Util.nextInt(1, 20)));
                            it.itemOptions.add(new ItemOption(103, 25));
                            it.itemOptions.add(new ItemOption(80, 10));
                            it.itemOptions.add(new ItemOption(106, 0));
                            InventoryService.gI().addItemBag(playerSummonShenron, it, 0);
                            InventoryService.gI().sendItemBags(playerSummonShenron);
                        } else {
                            Service.getInstance().sendThongBao(playerSummonShenron, "Hành trang đã đầy");
                            reOpenShenronWishes(playerSummonShenron);
                            return;
                        }
                        break;
                }
                break;
        }
        Player recipient = this.playerSummonShenron;
        try { shenronLeave(recipient, WISHED); }
        finally { if (crystalWish) InventoryService.gI().sendItemBags(recipient); }
    }

    private String[] wishes(Player pl, int menu) {
        if (isBlackShenronAppear && menu == ConstNpc.BLACK_SHENRON) return getBlackShenronWishes(pl);
        if (isIcecShenronAppear && menu == ConstNpc.ICE_SHENRON) return ICE_SHENRON_WISHES;
        if (!isShenronAppear) return null;
        return switch (menu) {
            case ConstNpc.SHENRON_1_1 -> shenronStar == 1 ? SHENRON_1_STAR_WISHES_1 : null;
            case ConstNpc.SHENRON_1_2 -> shenronStar == 1 ? SHENRON_1_STAR_WISHES_2 : null;
            case ConstNpc.SHENRON_2 -> shenronStar == 2 ? SHENRON_2_STARS_WHISHES : null;
            case ConstNpc.SHENRON_3 -> shenronStar == 3 ? SHENRON_3_STARS_WHISHES : null;
            default -> null;
        };
    }

    public synchronized void showConfirmShenron(Player pl, int menu, byte select) {
        if (pl != playerSummonShenron) return;
        String[] choices = wishes(pl, menu);
        if (choices == null || select < 0 || select >= choices.length
                || (menu == ConstNpc.SHENRON_1_1 || menu == ConstNpc.SHENRON_1_2) && select == choices.length - 1) return;
        this.menuShenron = menu;
        this.select = select;
        NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_CONFIRM, "Ngươi có chắc muốn ước?", choices[select], "Từ chối");
    }

    public synchronized void reOpenShenronWishes(Player pl) {
        if (pl != playerSummonShenron) return;
        switch (menuShenron) {
            case ConstNpc.SHENRON_1_1:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                break;
            case ConstNpc.SHENRON_1_2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_2, SHENRON_SAY, SHENRON_1_STAR_WISHES_2);
                break;
            case ConstNpc.SHENRON_2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_2, SHENRON_SAY, SHENRON_2_STARS_WHISHES);
                break;
            case ConstNpc.SHENRON_3:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_3, SHENRON_SAY, SHENRON_3_STARS_WHISHES);
                break;
            case ConstNpc.BLACK_SHENRON:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.BLACK_SHENRON, getBlackShenronSay(pl),
                        getBlackShenronWishes(pl));
                break;
            case ConstNpc.ICE_SHENRON:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.ICE_SHENRON, ICE_SHENRON_SAY, ICE_SHENRON_WISHES);
                break;
        }
    }

    public synchronized void shenronLeave(Player pl, byte type) {
        if (pl == null || pl != playerSummonShenron) return;
        if (type == TIME_UP && !Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) return;
        this.isPlayerDisconnect = false;
        this.isBlackShenronAppear = false;
        this.isShenronAppear = false;
        this.isIcecShenronAppear = false;
        this.menuShenron = -1;
        this.select = -1;
        this.playerSummonShenron = null;
        this.playerSummonShenronId = -1;
        this.shenronStar = -1;
        this.mapShenronAppear = null;
        lastTimeShenronAppeared = System.currentTimeMillis();

        if (type == WISHED) {
            NpcService.gI().createTutorial(pl, -1,
                    "Điều ước của ngươi đã trở thành sự thật\nHẹn gặp ngươi lần sau, ta đi ngủ đây, bái bai");
        } else {
            NpcService.gI().createMenuRongThieng(pl, ConstNpc.IGNORE_MENU,
                    "Ta buồn ngủ quá rồi\nHẹn gặp ngươi lần sau, ta đi đây, bái bai");
        }
        activeShenron(pl, false);
        if (pl.zone != null) {
            pl.zone.effDragon = -1;
        }
    }

    // --------------------------------------------------------------------------
}
