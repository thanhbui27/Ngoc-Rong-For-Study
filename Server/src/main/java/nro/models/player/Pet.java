package nro.models.player;

import nro.consts.ConstPlayer;
import nro.models.item.CaiTrang;
import nro.models.item.FlagBag;
import nro.models.item.Item;
import nro.models.item.VisualEquipment;
import nro.models.mob.Mob;
import nro.models.skill.Skill;
import nro.models.skill.SkillNotFocus;
import nro.server.Manager;
import nro.server.io.Message;
import nro.services.*;
import nro.utils.SkillUtil;
import nro.utils.TimeUtil;
import nro.utils.Util;

/**
 * @author 💖 YTB ThanhBN 💖
 *
 */
public class Pet extends Player {

    private static final short ARANGE_CAN_ATTACK = 200;
    private static final short ARANGE_ATT_SKILL1 = 50;

    private static final short[][] PET_ID = { { 285, 286, 287 }, { 288, 289, 290 }, { 282, 283, 284 },
            { 304, 305, 303 } };

    public static final int GEN2_BODY_SLOTS = 9;
    public static final int GEN2_SLOT_BACK = 6;
    public static final int GEN2_SLOT_PET = 7;
    public static final int GEN2_SLOT_MOUNT = 8;
    public static final long GEN2_EXCHANGE_POWER = 40_000_000_000L;
    public static final long GEN2_SKILL5_POWER = 60_000_000_000L;
    public static final int GEN2_SKILL5_MAX_LEVEL = 3;
    private static final short[][] GEN2_PARTS = {
            { 946, 947, 948 }, // Earth: Uub
            { 876, 877, 878 }, // Namek: Kid Jiren
            { 1378, 1379, 1380 } // Saiyan: Kid Beer
    };

    public static final byte FOLLOW = 0;
    public static final byte PROTECT = 1;
    public static final byte ATTACK = 2;
    public static final byte GOHOME = 3;
    public static final byte FUSION = 4;
    private boolean angry;

    public Player master;
    public byte status = 0;

    public boolean isMabu;

    public boolean isBulo;

    public boolean isCellBao;

    public boolean isBillNhi;

    public boolean isFideTrau;

    public boolean isSuperPicolo;

    public boolean isGen2;

    public boolean isTransform;

    public boolean isNormalPet() {
        return !isMabu && !isBulo && !isCellBao && !isBillNhi && !isFideTrau && !isSuperPicolo && !isGen2;
    }

    public long lastTimeDie;

    private boolean goingHome;
    private long timeGoHome;

    private Mob mobAttack;
    private Player playerAttack;

    private static final int TIME_WAIT_AFTER_UNFUSION = 5000;
    private long lastTimeUnfusion;

    public byte getStatus() {
        return this.status;
    }

    @Override
    public int version() {
        return 214;
    }

    public Pet(Player master) {
        this.master = master;
        this.isPet = true;
    }

    public void changeStatus(byte status) {
        if (master == null || status < FOLLOW || status > FUSION) {
            return;
        }
        if (goingHome || master.fusion.typeFusion != 0 || (this.isDie() && status == FUSION)) {
            Service.getInstance().sendThongBao(master, "Không thể thực hiện");
            return;
        }
        Service.getInstance().chatJustForMe(master, this, getTextStatus(status));
        if (status == GOHOME) {
            goHome();
            return;
        } else if (status == FUSION) {
            fusion(false);
            return;
        }
        angry = false;
        playerAttack = null;
        mobAttack = null;
        this.status = status;
    }

    public void joinMapMaster() {
        if (master == null || master.zone == null || status == GOHOME || status == FUSION || isDie()) {
            return;
        }
        if (!MapService.gI().isMapVS(master.zone.map.mapId) && !MapService.gI().isMapOfflineNe(master.zone.map.mapId)
                && !MapService.gI().isMapOffline(master.zone.map.mapId)) {
            if (status != GOHOME && status != FUSION && !isDie()) {
                this.location.x = master.location.x + Util.nextInt(-10, 10);
                this.location.y = master.location.y;
                MapService.gI().goToMap(this, master.zone);
                this.zone.load_Me_To_Another(this);
                if (this.minipet != null) {
                    this.minipet.joinMapMaster();
                }
            }
        } else {
            MapService.gI().goToMap(this, MapService.gI().getMapCanJoin(this, master.gender + 39));
            this.zone.load_Me_To_Another(this);
            if (this.minipet != null) {
                this.minipet.joinMapMaster();
            }
        }
    }

    public void goHome() {
        if (this.status == GOHOME) {
            return;
        }
        if (master == null || master.fusion.typeFusion != 0) {
            return;
        }
        goingHome = true;
        timeGoHome = System.currentTimeMillis() + 2000;
        status = GOHOME;
        mobAttack = null;
        playerAttack = null;
        angry = false;
        if (effectSkill.useTroi) EffectSkillService.gI().removeUseTroi(this);
        if (effectSkill.isCharging) EffectSkillService.gI().stopCharge(this);
    }

    private String getTextStatus(byte status) {
        switch (status) {
            case FOLLOW:
                return "Ok con theo sư phụ";
            case PROTECT:
                return "Ok con sẽ bảo vệ sư phụ";
            case ATTACK:
                return "Ok sư phụ để con lo cho";
            case GOHOME:
                return "Ok con về, bibi sư phụ";
            default:
                return "";
        }
    }

    public void fusion(boolean porata) {
        if (master == null) return;
        synchronized (master) {
            if (master.pet != this || master.beforeDispose || master.isDisposed() || master.isDie() || goingHome || master.fusion.typeFusion != 0 || this.isDie()) {
                Service.getInstance().sendThongBao(master, "Không thể thực hiện");
                return;
            }
            if (Util.canDoWithTime(lastTimeUnfusion, TIME_WAIT_AFTER_UNFUSION)) {
                if (porata) {
                    master.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
                } else {
                    master.fusion.lastTimeFusion = System.currentTimeMillis();
                    master.fusion.typeFusion = ConstPlayer.LUONG_LONG_NHAT_THE;
                    ItemTimeService.gI().sendItemTime(master, master.gender == ConstPlayer.NAMEC ? 3901 : 3790,
                    Fusion.TIME_FUSION / 1000);
                }
                this.status = FUSION;
                exitMapFusion();
                fusionEffect(master.fusion.typeFusion);
                // Service.getInstance().player(master);
                Service.getInstance().Send_Caitrang(master);
                master.nPoint.calPoint();
                master.nPoint.setFullHpMp();
                Service.getInstance().point(master);
            } else {
                Service.getInstance().sendThongBao(this.master, "Vui lòng đợi "
                        + TimeUtil.getTimeLeft(lastTimeUnfusion, TIME_WAIT_AFTER_UNFUSION / 1000) + " nữa");
            }

        }
    }

    public void fusion2(boolean porata2) {
        if (master == null) return;
        synchronized (master) {
            if (master.pet != this || master.beforeDispose || master.isDisposed() || master.isDie() || goingHome || master.fusion.typeFusion != 0 || this.isDie()) {
                Service.getInstance().sendThongBao(master, "Không thể thực hiện");
                return;
            }
            if (Util.canDoWithTime(lastTimeUnfusion, TIME_WAIT_AFTER_UNFUSION)) {
                if (porata2) {
                    master.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA2;
                } else {
                    master.fusion.lastTimeFusion = System.currentTimeMillis();
                    master.fusion.typeFusion = ConstPlayer.LUONG_LONG_NHAT_THE;
                    ItemTimeService.gI().sendItemTime(master, master.gender == ConstPlayer.NAMEC ? 3901 : 3790,
                    Fusion.TIME_FUSION / 1000);
                }
                this.status = FUSION;
                exitMapFusion();
                fusionEffect(master.fusion.typeFusion);
                // Service.getInstance().player(master);
                Service.getInstance().Send_Caitrang(master);
                master.nPoint.calPoint();
                master.nPoint.setFullHpMp();
                Service.getInstance().point(master);
            } else {
                Service.getInstance().sendThongBao(this.master, "Vui lòng đợi "
                        + TimeUtil.getTimeLeft(lastTimeUnfusion, TIME_WAIT_AFTER_UNFUSION / 1000) + " nữa");
            }

        }
    }

    public void unFusion() {
        if (master == null) return;
        synchronized (master) {
            if (master.pet != this || master.fusion.typeFusion == 0) return;
            master.fusion.typeFusion = 0;
            this.status = PROTECT;
            Service.getInstance().point(master);
            joinMapMaster();
            fusionEffect(master.fusion.typeFusion);
            Service.getInstance().Send_Caitrang(master);
            this.lastTimeUnfusion = System.currentTimeMillis();

        }
    }

    private void fusionEffect(int type) {
        Message msg;
        try {
            msg = new Message(125);
            msg.writer().writeByte(type);
            msg.writer().writeInt((int) master.id);
            Service.getInstance().sendMessAllPlayerInMap(master, msg);
            msg.cleanup();
        } catch (Exception e) {

        }
    }

    private void exitMapFusion() {
        if (this.minipet != null && this.minipet.zone != null) {
            MapService.gI().exitMap(this.minipet);
        }
        if (this.zone != null) {
            MapService.gI().exitMap(this);
        }
    }

    public long lastTimeMoveIdle;
    private int timeMoveIdle;
    public boolean idle;

    private void moveIdle() {
        if (status == GOHOME || status == FUSION) {
            return;
        }
        if (idle && Util.canDoWithTime(lastTimeMoveIdle, timeMoveIdle)) {
            int dir = this.location.x - master.location.x <= 0 ? -1 : 1;
            PlayerService.gI().playerMove(this, master.location.x
                    + Util.nextInt(dir == -1 ? 30 : -50, dir == -1 ? 50 : 30), master.location.y);
            lastTimeMoveIdle = System.currentTimeMillis();
            timeMoveIdle = Util.nextInt(5000, 8000);
        }
    }

    private long lastTimeMoveAtHome;
    private byte directAtHome = -1;

    @Override
    public void update() {
        try {
            if (master == null) return;
            if (goingHome) {
                if (System.currentTimeMillis() >= timeGoHome) {
                    nro.models.map.Zone home = MapService.gI().getMapCanJoin(this, master.gender + 21);
                    if (home != null) {
                        MapService.gI().goToMap(this, home);
                        this.zone.load_Me_To_Another(this);
                        goingHome = false;
                    }
                }
                return;
            }
            super.update();
            increasePoint(); // cộng chỉ số
            updatePower(); // check mở skill...
            if (isDie()) {
                if (System.currentTimeMillis() - lastTimeDie > 50000) {
                    Service.getInstance().hsChar(this, nPoint.hpMax, nPoint.mpMax);
                } else {
                    return;
                }
            }
            if (justRevived && this.zone == master.zone) {
                Service.getInstance().chatJustForMe(master, this, "Sư phụ ơi, con đây nè!");
                justRevived = false;
            }
            if (this.zone == null || this.zone != master.zone) {
                joinMapMaster();
            }
            if (master.isDie() || this.isDie() || effectSkill.isHaveEffectSkill()) {
                return;
            }
            moveIdle();
            switch (status) {
                case FOLLOW -> {
                }
                case PROTECT, ATTACK -> {
                    if (useSkill3() || useSkill4() || useSkill5()) {
                        break;
                    }
                    mobAttack = findMobAttack();
                    if (mobAttack != null) {
                        int disToMob = Util.getDistance(this, mobAttack);
                        if (disToMob <= ARANGE_ATT_SKILL1) {
                            this.playerSkill.skillSelect = getSkill(1);
                            if (SkillService.gI().canUseSkillWithCooldown(this)) {
                                if (SkillService.gI().canUseSkillWithMana(this)) {
                                    PlayerService.gI().playerMove(this, mobAttack.location.x + Util.nextInt(-20, 20),
                                            mobAttack.location.y);
                                    SkillService.gI().useSkill(this, null, mobAttack, null);
                                } else {
                                    askPea();
                                }
                            }
                        } else {
                            this.playerSkill.skillSelect = getSkill(2);
                            if (this.playerSkill.skillSelect.skillId != -1) {
                                if (SkillService.gI().canUseSkillWithMana(this)) {
                                    SkillService.gI().useSkill(this, null, mobAttack, null);
                                } else {
                                    askPea();
                                }
                            } else {
                                this.playerSkill.skillSelect = getSkill(1);
                                if (SkillService.gI().canUseSkillWithCooldown(this)) {
                                    if (SkillService.gI().canUseSkillWithMana(this)) {
                                        PlayerService.gI().playerMove(this,
                                                mobAttack.location.x + Util.nextInt(-20, 20), mobAttack.location.y);
                                        SkillService.gI().useSkill(this, null, mobAttack, null);
                                    } else {
                                        askPea();
                                    }
                                }
                            }
                        }

                    } else {
                        idle = true;
                    }
                }

                case GOHOME -> {
                    if (this.zone != null
                            && (this.zone.map.mapId == 21 || this.zone.map.mapId == 22 || this.zone.map.mapId == 23)) {
                        if (System.currentTimeMillis() - lastTimeMoveAtHome <= 5000) {
                            return;
                        } else {
                            switch (this.zone.map.mapId) {
                                case 21 -> {
                                    if (directAtHome == -1) {
                                        PlayerService.gI().playerMove(this, 250, 336);
                                        directAtHome = 1;
                                    } else {
                                        PlayerService.gI().playerMove(this, 200, 336);
                                        directAtHome = -1;
                                    }
                                }
                                case 22 -> {
                                    if (directAtHome == -1) {
                                        PlayerService.gI().playerMove(this, 500, 336);
                                        directAtHome = 1;
                                    } else {
                                        PlayerService.gI().playerMove(this, 452, 336);
                                        directAtHome = -1;
                                    }
                                }
                                case 23 -> {
                                    if (directAtHome == -1) {
                                        PlayerService.gI().playerMove(this, 250, 336);
                                        directAtHome = 1;
                                    } else {
                                        PlayerService.gI().playerMove(this, 200, 336);
                                        directAtHome = -1;
                                    }
                                }
                                default -> {
                                }
                            }
                            Service.getInstance().chatJustForMe(master, this, "Hello sư phụ!");
                            lastTimeMoveAtHome = System.currentTimeMillis();
                        }
                    }
                }
            }
            // followMaster(60);
            // }
        } catch (Exception e) {
            // Logger.logException(Pet.class, e);
        }
    }

    @Override
    public void dispose() {
        MiniPet.dismissMiniPet(this);
        if (zone != null) {
            MapService.gI().exitMap(this);
        }
        this.mobAttack = null;
        this.master = null;
        super.dispose();
    }

    private long lastTimeAskPea;

    public void askPea() {
        if (this.isMabu && master.charms.tdDeTuMabu > System.currentTimeMillis()) {
            InventoryService.gI().eatPea(master);
        } else if (Util.canDoWithTime(lastTimeAskPea, 10000)) {
            if (!this.isBoss) {
                Service.getInstance().chatJustForMe(master, this, "Sư phụ ơi cho con đậu thần");
                InventoryService.gI().eatPea(master);
            }
            lastTimeAskPea = System.currentTimeMillis();
        }
    }

    private int countTTNL;

    private boolean useSkill3() {
        try {
            playerSkill.skillSelect = getSkill(3);
            if (playerSkill.skillSelect.skillId == -1) {
                return false;
            }
            switch (this.playerSkill.skillSelect.template.id) {
                case Skill.THAI_DUONG_HA_SAN -> {
                    if (SkillService.gI().canUseSkillWithCooldown(this)
                            && SkillService.gI().canUseSkillWithMana(this)) {
                        SkillService.gI().useSkillThaiDuong(this);
                        Service.getInstance().chatJustForMe(master, this, "Thái dương hạ san");
                        return true;
                    }
                    return false;
                }
                case Skill.TAI_TAO_NANG_LUONG -> {
                    if (this.effectSkill.isCharging && this.countTTNL < Util.nextInt(3, 5)) {
                        this.countTTNL++;
                        return true;
                    }
                    if (SkillService.gI().canUseSkillWithCooldown(this) && SkillService.gI().canUseSkillWithMana(this)
                            && (this.nPoint.getCurrPercentHP() <= 20 || this.nPoint.getCurrPercentMP() <= 20)) {
                        SkillService.gI().useSkillTTNL(this);
                        this.countTTNL = 0;
                        return true;
                    }
                    return false;
                }
                case Skill.KAIOKEN -> {
                    if (SkillService.gI().canUseSkillWithCooldown(this)
                            && SkillService.gI().canUseSkillWithMana(this)) {
                        mobAttack = this.findMobAttack();
                        if (mobAttack == null) {
                            return false;
                        }
                        int dis = Util.getDistance(this, mobAttack);
                        if (dis > ARANGE_ATT_SKILL1) {
                            PlayerService.gI().playerMove(this, mobAttack.location.x, mobAttack.location.y);
                        } else {
                            if (SkillService.gI().canUseSkillWithCooldown(this)
                                    && SkillService.gI().canUseSkillWithMana(this)) {
                                PlayerService.gI().playerMove(this, mobAttack.location.x + Util.nextInt(-20, 20),
                                        mobAttack.location.y);
                            }
                        }
                        SkillService.gI().useSkill(this, null, mobAttack, null);
                        getSkill(1).lastTimeUseThisSkill = System.currentTimeMillis();
                        return true;
                    }
                    return false;
                }
                default -> {
                    return false;
                }
            }
        } catch (Exception e) {
            return false;
        }
    }

    private boolean useSkill4() {
        try {
            this.playerSkill.skillSelect = getSkill(4);
            if (this.playerSkill.skillSelect.skillId == -1) {
                return false;
            }
            switch (this.playerSkill.skillSelect.template.id) {
                case Skill.BIEN_KHI -> {
                    if (!this.effectSkill.isMonkey && SkillService.gI().canUseSkillWithCooldown(this)
                            && SkillService.gI().canUseSkillWithMana(this)) {
                        SkillService.gI().useSkillBienKhi(this);
                        return true;
                    }
                    return false;
                }
                case Skill.KHIEN_NANG_LUONG -> {
                    if (!this.effectSkill.isShielding && SkillService.gI().canUseSkillWithCooldown(this)
                            && SkillService.gI().canUseSkillWithMana(this)) {
                        SkillService.gI().useSkillKhien(this);
                        return true;
                    }
                    return false;
                }
                case Skill.DE_TRUNG -> {
                    if (this.mobMe == null && SkillService.gI().canUseSkillWithCooldown(this)
                            && SkillService.gI().canUseSkillWithMana(this)) {
                        SkillService.gI().useSkillDeTrung(this);
                        return true;
                    }
                    return false;
                }
                default -> {
                    return false;
                }
            }
        } catch (Exception e) {
            return false;
        }
    }

    public boolean useSkill5() {
        try {
            if (!this.isGen2 || this.playerSkill == null || this.playerSkill.skills.size() < 5) {
                return false;
            }
            Skill skill5 = getSkill(5);
            if (!(skill5 instanceof SkillNotFocus snf) || skill5.skillId == -1 || skill5.template == null) {
                return false;
            }
            this.playerSkill.skillSelect = skill5;
            if (!SkillService.gI().canUseSkillWithCooldown(this)) {
                return false;
            }
            mobAttack = findMobAttack();
            int targetX;
            int targetY;
            if (mobAttack != null && !mobAttack.isDie()) {
                targetX = mobAttack.location.x;
                targetY = mobAttack.location.y;
            } else if (angry && playerAttack != null && !playerAttack.isDie()
                    && SkillService.gI().canAttackPlayer(this, playerAttack)
                    && Util.getDistance(this, playerAttack) <= ARANGE_CAN_ATTACK) {
                targetX = playerAttack.location.x;
                targetY = playerAttack.location.y;
            } else {
                return false;
            }
            if (!SkillService.gI().canUseSkillWithMana(this)) {
                askPea();
                return false;
            }
            byte dir = (byte) (targetX >= this.location.x ? 1 : -1);
            if (skill5.template.id == Skill.MAFUBA) {
                // SkillService captures targets within radius (100 + 15 * point) of (x + 50 * dir, y).
                int captureRadius = 100 + 15 * skill5.point;
                int captureCenterX = this.location.x + 50 * dir;
                if (Util.getDistance(captureCenterX, this.location.y, targetX, targetY) > captureRadius) {
                    int standX = targetX + (this.location.x <= targetX ? -50 : 50);
                    PlayerService.gI().playerMove(this, Math.max(0, standX), targetY);
                    dir = (byte) (targetX >= this.location.x ? 1 : -1);
                }
            } else {
                int skillRange = snf.getRange() > 0 ? snf.getRange() : 80;
                int allowedDy = snf.dy > 0 ? snf.dy : 25;
                int dx = Math.abs(targetX - this.location.x);
                int dy = Math.abs(targetY - this.location.y);
                if (dx > skillRange || dy > allowedDy) {
                    int offset = Math.min(60, Math.max(20, skillRange / 2));
                    int standX = targetX + (this.location.x <= targetX ? -offset : offset);
                    PlayerService.gI().playerMove(this, Math.max(0, standX), targetY);
                    dir = (byte) (targetX >= this.location.x ? 1 : -1);
                }
            }
            SkillService.gI().useSKillNotFocus(this, skill5.template.id,
                    (short) this.location.x, (short) this.location.y, dir,
                    (short) targetX, (short) targetY);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private long lastTimeIncreasePoint;

    private void increasePoint() {
        if (this.nPoint != null && Util.canDoWithTime(lastTimeIncreasePoint, 500)) {
            if (status != FUSION) {
                long def = nPoint.defg;
                if (Util.isTrue(1, 30)) {
                    if (def >= 3500) {
                        this.nPoint.increasePoint((byte) 4, (short) 1);
                    } else {
                        this.nPoint.increasePoint((byte) Util.nextInt(3, 4), (short) 1);
                    }
                } else {
                    this.nPoint.increasePoint((byte) Util.nextInt(0, 2), (short) 3);
                }
                lastTimeIncreasePoint = System.currentTimeMillis();
            }
        }
    }

    public void followMaster() {
        if (master == null || zone == null || zone != master.zone || this.isDie() || effectSkill.isHaveEffectSkill()) {
            return;
        }
        switch (this.status) {
            case ATTACK:
                if (angry) {
                    followMaster(80);
                } else {
                    if ((mobAttack != null && Util.getDistance(this, master) <= 500)) {
                        break;
                    }
                }
            case FOLLOW:
            case PROTECT:
                followMaster(60);
                break;
        }
    }

    private void followMaster(int dis) {
        int mX = master.location.x;
        int mY = master.location.y;
        int disX = this.location.x - mX;
        if (Math.sqrt(Math.pow(mX - this.location.x, 2) + Math.pow(mY - this.location.y, 2)) >= dis) {
            if (disX < 0) {
                this.location.x = mX - Util.nextInt(0, dis);
            } else {
                this.location.x = mX + Util.nextInt(0, dis);
            }
            this.location.y = mY;
            PlayerService.gI().playerMove(this, this.location.x, this.location.y);
        }
    }

    public short getAvatar() {
        if (this.isMabu) {
            return 297;
        }
        if (this.isBulo) {
            return 1441;
        }
        if (this.isCellBao) {
            return 1434;
        }
        if (this.isBillNhi) {
            return 1378;
        }
        if (this.isFideTrau) {
            return 1381;
        }
        if (this.isGen2) {
            return GEN2_PARTS[Math.max(0, Math.min(2, this.gender))][0];
        } else {
            return PET_ID[3][this.gender];
        }
    }

    @Override
    public short getHead() {
        if (effectSkill.isMonkey) {
            return (short) ConstPlayer.HEADMONKEY[effectSkill.levelMonkey - 1];
        } else if (effectSkill.isSocola || effectSkin.isSocola) {
            return 412;
        } else if (effectSkin != null && effectSkin.isHoaDa) {
            return 454;
        } else if (this.isMabu && !this.isTransform) {
            return 297;
        } else if (this.isBulo) {
            return 1441;
        } else if (this.isCellBao) {
            return 1434;
        } else if (this.isBillNhi) {
            return 1378;
        } else if (this.isFideTrau) {
            return 1381;
        } else if (inventory.itemsBody.get(5).isNotNullItem()) {
            CaiTrang ct = Manager.gI().getCaiTrangByItemId(inventory.itemsBody.get(5).template.id);
            if (ct != null) {
                return (short) ((short) ct.getID()[0] != -1 ? ct.getID()[0] : inventory.itemsBody.get(5).template.part);
            }
        }
        if (this.isGen2) {
            return GEN2_PARTS[Math.max(0, Math.min(2, this.gender))][0];
        }
        if (this.nPoint.power < 1500000) {
            return PET_ID[this.gender][0];
        } else {
            return PET_ID[3][this.gender];
        }
    }

    @Override
    public short getBody() {
        if (effectSkill.isMonkey) {
            return 193;
        } else if (effectSkill.isSocola || effectSkin.isSocola) {
            return 413;
        } else if (effectSkin != null && effectSkin.isHoaDa) {
            return 455;
        } else if (this.isMabu && !this.isTransform) {
            return 298;
        } else if (this.isBulo) {
            return 1438;
        } else if (this.isCellBao) {
            return 1435;
        } else if (this.isBillNhi) {
            return 1379;
        } else if (this.isFideTrau) {
            return 1382;
        } else if (inventory.itemsBody.get(5).isNotNullItem()) {
            CaiTrang ct = Manager.gI().getCaiTrangByItemId(inventory.itemsBody.get(5).template.id);
            if (ct != null && ct.getID()[1] != -1) {
                return (short) ct.getID()[1];
            }
        }
        if (this.isGen2) {
            return GEN2_PARTS[Math.max(0, Math.min(2, this.gender))][1];
        }
        if (inventory.itemsBody.get(0).isNotNullItem()) {
            return inventory.itemsBody.get(0).template.part;
        }
        if (this.nPoint.power < 1500000) {
            return PET_ID[this.gender][1];
        } else {
            return (short) (gender == ConstPlayer.NAMEC ? 59 : 57);
        }
    }

    @Override
    public short getLeg() {
        if (effectSkill.isMonkey) {
            return 194;
        } else if (effectSkill.isSocola || effectSkin.isSocola) {
            return 414;
        } else if (effectSkin != null && effectSkin.isHoaDa) {
            return 456;
        } else if (this.isMabu && !this.isTransform) {
            return 299;
        } else if (this.isBulo) {
            return 1439;
        } else if (this.isCellBao) {
            return 1436;
        } else if (this.isBillNhi) {
            return 1380;
        } else if (this.isFideTrau) {
            return 1383;
        } else if (inventory.itemsBody.get(5).isNotNullItem()) {
            CaiTrang ct = Manager.gI().getCaiTrangByItemId(inventory.itemsBody.get(5).template.id);
            if (ct != null && ct.getID()[2] != -1) {
                return (short) ct.getID()[2];
            }
        }
        if (this.isGen2) {
            return GEN2_PARTS[Math.max(0, Math.min(2, this.gender))][2];
        }
        if (inventory.itemsBody.get(1).isNotNullItem()) {
            return inventory.itemsBody.get(1).template.part;
        }

        if (this.nPoint.power < 1500000) {
            return PET_ID[this.gender][2];
        } else {
            return (short) (gender == ConstPlayer.NAMEC ? 60 : 58);
        }
    }

    @Override
    public short getFlagBag() {
        if (this.isGen2 && inventory != null && inventory.itemsBody.size() > GEN2_SLOT_BACK) {
            Item item = inventory.itemsBody.get(GEN2_SLOT_BACK);
            if (item != null && item.isNotNullItem()) {
                FlagBag flag = FlagBagService.gI().forItem(item.template);
                if (flag != null) {
                    return (short) flag.id;
                }
            }
        }
        return -1;
    }

    @Override
    public short getMount() {
        if (this.isGen2 && inventory != null && inventory.itemsBody.size() > GEN2_SLOT_MOUNT) {
            Item item = inventory.itemsBody.get(GEN2_SLOT_MOUNT);
            if (item != null && item.isNotNullItem()) {
                short mount = VisualEquipment.mount(item.template, gender, VisualEquipment::mountImages);
                if (mount >= 0) {
                    return mount;
                }
            }
        }
        return -1;
    }

    private Mob findMobAttack() {
        int dis = ARANGE_CAN_ATTACK;
        Mob mobAtt = null;
        for (Mob mob : zone.mobs) {
            if (mob.isDie()) {
                continue;
            }
            int d = Util.getDistance(this, mob);
            if (d <= dis) {
                dis = d;
                mobAtt = mob;
            }
        }
        return mobAtt;
    }

    public void updatePower() {
        if (this.playerSkill != null) {
            switch (this.playerSkill.getSizeSkill()) {
                case 1:
                    if (this.nPoint.power >= 150000000) {
                        openSkill2();
                    }
                    break;
                case 2:
                    if (this.nPoint.power >= 1500000000) {
                        openSkill3();
                    }
                    break;
                case 3:
                    if (this.nPoint.power >= 20000000000L) {
                        openSkill4();
                    }
                    break;
                case 4:
                    if (this.isGen2 && this.playerSkill.skills.size() >= 5
                            && this.nPoint.power >= GEN2_SKILL5_POWER) {
                        openSkill5();
                    }
                    break;
            }
        }
    }

    public void openSkill2() {
        Skill skill = null;
        int tiLeKame = 40;
        int tiLeMasenko = 20;
        int tiLeAntomic = 40;

        int rd = Util.nextInt(1, 100);
        if (rd <= tiLeKame) {
            skill = SkillUtil.createSkill(Skill.KAMEJOKO, 1);
        } else if (rd <= tiLeKame + tiLeMasenko) {
            skill = SkillUtil.createSkill(Skill.MASENKO, 1);
        } else if (rd <= tiLeKame + tiLeMasenko + tiLeAntomic) {
            skill = SkillUtil.createSkill(Skill.ANTOMIC, 1);
        }
        skill.coolDown = 1000;
        this.playerSkill.skills.set(1, skill);
    }

    public void openSkill3() {
        Skill skill = null;
        int tiLeTDHS = 30;
        int tiLeTTNL = 40;
        int tiLeKOK = 30;

        int rd = Util.nextInt(1, 100);
        if (rd <= tiLeTDHS) {
            skill = SkillUtil.createSkill(Skill.THAI_DUONG_HA_SAN, 1);
        } else if (rd <= tiLeTDHS + tiLeTTNL) {
            skill = SkillUtil.createSkill(Skill.TAI_TAO_NANG_LUONG, 1);
        } else if (rd <= tiLeTDHS + tiLeTTNL + tiLeKOK) {
            skill = SkillUtil.createSkill(Skill.KAIOKEN, 1);
        }
        this.playerSkill.skills.set(2, skill);
    }

    public void openSkill4() {
        Skill skill = null;
        int tiLeBienKhi = 30;
        int tiLeDeTrung = 60;
        int tiLeKNL = 10;

        int rd = Util.nextInt(1, 100);
        if (rd <= tiLeBienKhi) {
            skill = SkillUtil.createSkill(Skill.BIEN_KHI, 1);
        } else if (rd <= tiLeBienKhi + tiLeDeTrung) {
            skill = SkillUtil.createSkill(Skill.DE_TRUNG, 1);
        } else if (rd <= tiLeBienKhi + tiLeDeTrung + tiLeKNL) {
            skill = SkillUtil.createSkill(Skill.KHIEN_NANG_LUONG, 1);
        }
        this.playerSkill.skills.set(3, skill);
    }

    public void openSkill5() {
        if (!this.isGen2 || this.playerSkill == null || this.playerSkill.skills.size() < 5) {
            return;
        }
        // Observed TeaMobi skill-5 pool; exact per-skill probabilities are unverified
        // so uniform selection is used as a temporary default.
        byte[] pool = { Skill.SUPER_KAME, Skill.SUPER_ANTOMIC, Skill.MAFUBA };
        byte chosen = pool[Util.nextInt(0, pool.length - 1)];
        Skill skill = SkillUtil.createSkill(chosen, 1);
        this.playerSkill.skills.set(4, skill);
        if (this.master != null) {
            Service.getInstance().showInfoPet(this.master);
            Service.getInstance().chatJustForMe(this.master, this,
                    "Con đã học được kỹ năng " + skill.template.name + "!");
        }
    }

    private Skill getSkill(int indexSkill) {
        return this.playerSkill.skills.get(indexSkill - 1);
    }

    public void transform() {
        if (this.isMabu) {
            this.isTransform = !this.isTransform;
            Service.getInstance().Send_Caitrang(this);
            Service.getInstance().chat(this, "Bư bư bư....");
        }
    }

    public void angry(Player plAtt) {
        angry = true;
        if (plAtt != null) {
            this.playerAttack = plAtt;
            Service.getInstance().chatJustForMe(master, this, "Mi làm ta nổi giận rồi " + playerAttack.name
                    .replace("$", ""));
        }
    }
}
