package nro.models.player;

import nro.attr.Attribute;
import nro.card.Card;
import nro.card.CollectionBook;
import nro.consts.ConstAttribute;
import nro.consts.ConstPlayer;
import nro.consts.ConstRatio;
import nro.consts.ConstItem;
import nro.models.clan.Buff;
import nro.models.intrinsic.Intrinsic;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.skill.Skill;
import nro.power.PowerLimit;
import nro.power.PowerLimitManager;
import nro.server.Manager;
import nro.server.ServerManager;
import nro.services.*;
import nro.utils.Log;
import nro.utils.SkillUtil;
import nro.utils.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * @author 💖 YTB ThanhBN 💖
 * 
 */
public class NPoint {
    private static final long[] CRITICAL_POTENTIAL_COSTS = {
        50000000L, 250000000L, 1250000000L, 5000000000L,
        15000000000L, 30000000000L, 45000000000L, 60000000000L,
        75000000000L, 90000000000L, 110000000000L, 130000000000L,
        150000000000L, 170000000000L
    };

    public static final byte MAX_LIMIT = 11;

    private Player player;
    public boolean isCrit;
    public boolean isCrit100;

    private Intrinsic intrinsic;
    private int percentDameIntrinsic;
    public int dameAfter;

    /*-----------------------Chỉ số cơ bản------------------------------------*/
    public byte numAttack;
    public short stamina, maxStamina;

    public byte limitPower;
    public long power;
    public long tiemNang;

    public int hp, hpMax, hpg;
    public int mp, mpMax, mpg;
    public int dame, dameg;
    public int def, defg;
    public int crit, critg;
    public byte speed = 5;

    public boolean teleport;

    /**
     * Chỉ số cộng thêm
     */
    public int hpAdd, mpAdd, dameAdd, defAdd, critAdd, hpHoiAdd, mpHoiAdd;

    /**
     * //+#% sức đánh chí mạng
     */
    public List<Integer> tlDameCrit;

    public boolean buffExpSatellite, buffDefenseSatellite;

    /**
     * Tỉ lệ hp, mp cộng thêm
     */
    public List<Integer> tlHp, tlMp;

    /**
     * Tỉ lệ giáp cộng thêm
     */
    public List<Integer> tlDef;

    /**
     * Tỉ lệ sức đánh/ sức đánh khi đánh quái
     */
    public List<Integer> tlDame, tlDameAttMob;

    /**
     * Lượng hp, mp hồi mỗi 30s, mp hồi cho người khác
     */
    public int hpHoi, mpHoi, mpHoiCute;

    /**
     * Tỉ lệ hp, mp hồi cộng thêm
     */
    public short tlHpHoi, tlMpHoi;

    /**
     * Tỉ lệ hp, mp hồi bản thân và đồng đội cộng thêm
     */
    public short tlHpHoiBanThanVaDongDoi, tlMpHoiBanThanVaDongDoi;

    /**
     * Tỉ lệ hút hp, mp khi đánh, hp khi đánh quái
     */
    public short tlHutHp, tlHutMp, tlHutHpMob;

    /**
     * Tỉ lệ hút hp, mp xung quanh mỗi 5s
     */
    public short tlHutHpMpXQ;

    /**
     * Tỉ lệ phản sát thương
     */
    public short tlPST;

    /**
     * Tỉ lệ tiềm năng sức mạnh
     */
    public List<Integer> tlTNSM;
    public int tlTNSMPet;

    /**
     * Tỉ lệ vàng cộng thêm
     */
    public int tlGold;

    /**
     * Tỉ lệ may mắn cộng thêm khi nhận vật phẩm từ quái
     */
    public int tlMayMan;

    /**
     * Tỉ lệ né đòn
     */
    public short tlNeDon;

    /**
     * Tỉ lệ sức đánh đẹp cộng thêm cho bản thân và người xung quanh
     */
    public List<Integer> tlSDDep;
    public int cuteDamagePercent;
    private EquipmentBonuses.State equipmentBonuses = EquipmentBonuses.State.NONE;
    private long lastEquipmentBonusCheck;
    private long nextEquipmentExpiry = Long.MAX_VALUE;

    /**
     * Tỉ lệ giảm sức đánh
     */
    public short tlSubSD;
    private int hpKiReductionPercent;
    public List<Integer> tlSpeed;
    public int mstChuong;
    public int tlGiamst;
    public int neChiMang, xuyenGiapChuong, xuyenGiapCanChien, satThuongCuoi;

    /*------------------------Effect skin-------------------------------------*/
    public Item trainArmor;
    public boolean wornTrainArmor;
    public boolean wearingTrainArmor;

    public boolean wearingVoHinh;
    public boolean isKhongLanh;

    public short tlHpGiamODo;

    private PowerLimit powerLimit;
    public boolean wearingDrabula;
    public boolean wearingMabu;
    public boolean wearingBuiBui;

    public boolean wearingNezuko;
    public boolean wearingTanjiro;
    public boolean wearingInosuke;
    public boolean wearingInoHashi;
    public boolean wearingZenitsu;
    public int tlDameChuong;
    public boolean xDameChuong;
    public boolean wearingYacon;
    public boolean wearingRedNoelHat;
    public boolean wearingGrayNoelHat;
    public boolean wearingBlueNoelHat;
    public boolean wearingNoelHat;

    public NPoint(Player player) {
        this.player = player;
        this.tlHp = new ArrayList<>();
        this.tlMp = new ArrayList<>();
        this.tlDef = new ArrayList<>();
        this.tlDame = new ArrayList<>();
        this.tlDameAttMob = new ArrayList<>();
        this.tlSDDep = new ArrayList<>();
        this.tlTNSM = new ArrayList<>();
        this.tlDameCrit = new ArrayList<>();
        this.tlSpeed = new ArrayList<>();
    }

    public void initPowerLimit() {
        powerLimit = PowerLimitManager.getInstance().get(limitPower);
    }

    /*-------------------------------------------------------------------------*/
    private Buff appliedClanBuff = Buff.NONE;

    /** Tính toán mọi chỉ số sau khi có thay đổi. */
    public void calPoint() {
        try {
            appliedClanBuff = player.getBuff();
            if (this.player.pet != null) {
                if (this.player.pet.inventory.itemsBody != null
                        && this.player.pet.inventory.itemsBody.size() >= 6) {
                    this.player.pet.setClothes.setup();
                }
                this.player.pet.nPoint.setPointWhenWearClothes();
            }
            if (this.player.inventory.itemsBody != null && this.player.inventory.itemsBody.size() >= 6) {
                this.player.setClothes.setup();
            }
            this.setPointWhenWearClothes();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void setPoint(ItemOption io) {
        switch (io.optionTemplate.id) {
            case 0: // Tấn công +#
                this.dameAdd += io.param;
                break;
            case 2: // HP, KI+#000
                this.hpAdd += io.param * 1000;
                this.mpAdd += io.param * 1000;
                break;
            case 3: // vô hiệu vả biến st chưởng thành ki
                this.mstChuong += io.param;
                break;
            case 5: // +#% sức đánh chí mạng
                this.tlDameCrit.add(io.param);
                break;
            case 6: // HP+#
                this.hpAdd += io.param;
                break;
            case 7: // KI+#
                this.mpAdd += io.param;
                break;
            case 8: // Hút #% HP, KI xung quanh mỗi 5 giây
                this.tlHutHpMpXQ += io.param;
                break;
            case 14: // Chí mạng+#%
                this.critAdd += io.param;
                break;
            case 19: // Tấn công+#% khi đánh quái
                this.tlDameAttMob.add(io.param);
                break;
            case 22: // HP+#K
                this.hpAdd += io.param * 1000;
                break;
            case 23: // MP+#K
                this.mpAdd += io.param * 1000;
                break;
            case 24:
                this.wearingBuiBui = true;
                break;
            case 25:
                this.wearingYacon = true;
                break;
            case 26:
                this.wearingDrabula = true;
                break;
            case 29:
                this.wearingMabu = true;
                break;
            case 27: // +# HP/30s
                this.hpHoiAdd += io.param;
                break;
            case 28: // +# KI/30s
                this.mpHoiAdd += io.param;
                break;
            case 33: // dịch chuyển tức thời
                this.teleport = true;
                break;
            case 47: // Giáp+#
                this.defAdd += io.param;
                break;
            case 48: // HP/KI+#
                this.hpAdd += io.param;
                this.mpAdd += io.param;
                break;
            case 49: // Tấn công+#%
            case 50: // Sức đánh+#%
                this.tlDame.add(io.param);
                break;
            case 77: // HP+#%
                this.tlHp.add(io.param);
                break;
            case 80: // HP+#%/30s
                this.tlHpHoi += io.param;
                break;
            case 81: // MP+#%/30s
                this.tlMpHoi += io.param;
                break;
            case 88: // Cộng #% exp khi đánh quái
                this.tlTNSM.add(io.param);
                break;
            case 94: // Giáp #%
                this.tlDef.add(io.param);
                break;
            case 95: // Biến #% tấn công thành HP
                this.tlHutHp += io.param;
                break;
            case 96: // Biến #% tấn công thành MP
                this.tlHutMp += io.param;
                break;
            case 97: // Phản #% sát thương
                this.tlPST += io.param;
                break;
            case 98:
                this.xuyenGiapChuong = clampStat((long)this.xuyenGiapChuong + Math.max(0, io.param));
                break;
            case 99:
                this.xuyenGiapCanChien = clampStat((long)this.xuyenGiapCanChien + Math.max(0, io.param));
                break;
            case ConstItem.OPTION_NE_CHI_MANG:
                this.neChiMang = clampStat((long)this.neChiMang + Math.max(0, io.param));
                break;
            case ConstItem.OPTION_SAT_THUONG_CUOI:
                this.satThuongCuoi = clampStat((long)this.satThuongCuoi + Math.max(0, io.param));
                break;
            case 100: // +#% vàng từ quái
                this.tlGold = clampStat((long) this.tlGold + io.param);
                break;
            case 269: // +#% tỉ lệ nhận vật phẩm
                this.tlMayMan = clampStat((long) this.tlMayMan + io.param);
                break;
            case 101: // +#% TN,SM
                this.tlTNSM.add(io.param);
                break;
            case 103: // KI +#%
                this.tlMp.add(io.param);
                break;
            case 104: // Biến #% tấn công quái thành HP
                this.tlHutHpMob += io.param;
                break;
            // case 105: //Vô hình khi không đánh quái và boss
            // this.wearingVoHinh = true;
            // break;
            case 106: // Không ảnh hưởng bởi cái lạnh
                this.isKhongLanh = true;
                break;
            case 108: // #% Né đòn
                this.tlNeDon += io.param;
                break;
            case 109: // Hôi, giảm #% HP
                this.tlHpGiamODo += io.param;
                break;
            case 114:
                this.tlSpeed.add(io.param);
                break;
            case 117: // Đẹp +#% SĐ cho mình và người xung quanh
                this.tlSDDep.add(io.param);
                break;
            case 244: // Cute +#% SĐ cho mình và người xung quanh
                this.cuteDamagePercent = (int) Math.min(Integer.MAX_VALUE,
                        (long) this.cuteDamagePercent + Math.max(0, io.param));
                break;
            case 147: // +#% sức đánh
                this.tlDame.add(io.param);
                break;
            case 156: // Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái
                this.tlSubSD += 50;
                this.hpKiReductionPercent = clampStat((long) this.hpKiReductionPercent + 50);
                this.tlTNSM.add(io.param);
                this.tlGold = clampStat((long) this.tlGold + io.param);
                break;
            case 160:
                this.tlTNSMPet += io.param;
                break;
            case 162: // Cute hồi #% KI/s bản thân và xung quanh
                this.mpHoiCute += io.param;
                break;
            case 173: // Phục hồi #% HP và KI cho đồng đội
                this.tlHpHoiBanThanVaDongDoi += io.param;
                this.tlMpHoiBanThanVaDongDoi += io.param;
                break;
            case 189:
                this.wearingNezuko = true;
                break;
            case 190:
                this.wearingTanjiro = true;
                break;
            case 191:
                this.wearingInoHashi = true;
                break;
            case 192:
                this.wearingInosuke = true;
                break;
            case 193:
                this.wearingZenitsu = true;
                break;
            case 194:
                this.tlDameChuong = 3;
                break;
            case 195:
                this.tlDameChuong = 4;
                break;
        }
    }

    private void setPointWhenWearClothes() {
        boolean wasWearingDrabula = this.wearingDrabula;
        boolean hadChargedDameChuong = this.xDameChuong;
        resetPoint();
        long now = System.currentTimeMillis();
        nextEquipmentExpiry = Long.MAX_VALUE;
        for (Item item : this.player.inventory.itemsBody) {
            if (EquipmentBonuses.active(item, now)) {
                nextEquipmentExpiry = Math.min(nextEquipmentExpiry, EquipmentBonuses.expiresAt(item));
                int tempID = nro.models.item.ItemIdAliases.behaviorId(item.template.id);
                if (tempID >= 592 && tempID <= 594) {
                    teleport = true;
                }
                for (ItemOption io : item.itemOptions) {
                    setPoint(io);
                }
            }
        }
        List<Item> itemsBody = player.inventory.itemsBody;
        // if (!player.isBoss && !player.isMiniPet) {
        // Item pants = itemsBody.get(1);
        // if (pants.isNotNullItem() && pants.getId() >= 691 && pants.getId() >= 693) {
        // player.event.setUseQuanHoa(true);
        // }
        // }
        if (Manager.EVENT_SEVER == 3) {
            if (!this.player.isBoss && !this.player.isMiniPet) {
                if (itemsBody.get(5).isNotNullItem()) {
                    int tempID = nro.models.item.ItemIdAliases.behaviorId(itemsBody.get(5).getId());
                    switch (tempID) {
                        case 386:
                        case 389:
                        case 392:
                            wearingGrayNoelHat = true;
                            wearingNoelHat = true;
                            break;
                        case 387:
                        case 390:
                        case 393:
                            wearingRedNoelHat = true;
                            wearingNoelHat = true;
                            break;
                        case 388:
                        case 391:
                        case 394:
                            wearingBlueNoelHat = true;
                            wearingNoelHat = true;
                            break;
                        default:
                            wearingRedNoelHat = false;
                            wearingBlueNoelHat = false;
                            wearingGrayNoelHat = false;
                            wearingNoelHat = false;
                    }
                }
            }
        }
        CollectionBook book = player.getCollectionBook();

        if (book != null) {
            List<Card> cards = book.getCards();
            if (cards != null) {
                for (Card c : cards) {
                    if (c.getLevel() > 0) {
                        int index = 0;
                        for (ItemOption o : c.getCardTemplate().getOptions()) {
                            if ((index == 0 || c.isUse()) && c.getLevel() >= o.activeCard) {
                                setPoint(o);
                            }
                            index++;
                        }
                    }
                }
            }
        }

        if ((!this.player.isPet && !this.player.isMiniPet && !this.player.isBoss)
                && this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            for (Item item : this.player.inventory.itemsBag) {
                if (item.isNotNullItem() && item.template.behaviorId() == 921) {
                    for (ItemOption io : item.itemOptions) {
                        switch (io.optionTemplate.id) {
                            case 14: // Chí mạng+#%
                                this.critAdd += io.param;
                                break;
                            case 50: // Sức đánh+#%
                                this.tlDame.add(io.param);
                                break;
                            case 77: // HP+#%
                                this.tlHp.add(io.param);
                                break;
                            case 80: // HP+#%/30s
                                this.tlHpHoi += io.param;
                                break;
                            case 81: // MP+#%/30s
                                this.tlMpHoi += io.param;
                                break;
                            case 94: // Giáp #%
                                this.tlDef.add(io.param);
                                break;
                            case 103: // KI +#%
                                this.tlMp.add(io.param);
                                break;
                            case 108: // #% Né đòn
                                this.tlNeDon += io.param;
                                break;
                        }
                    }
                    break;
                }
            }
        }

        if (this.wearingDrabula && !wasWearingDrabula) {
            this.player.effectSkin.lastTimeDrabula = System.currentTimeMillis();
        }
        this.xDameChuong = this.tlDameChuong > 0 && hadChargedDameChuong;
        equipmentBonuses = EquipmentBonuses.evaluate(player, now);
        this.tlDame.add(equipmentBonuses.attack());
        this.tlHp.add(equipmentBonuses.hp());
        this.tlMp.add(equipmentBonuses.ki());
        this.tlMayMan = clampStat((long) this.tlMayMan + equipmentBonuses.luck());
        this.critAdd += equipmentBonuses.criticalChance();
        this.tlDameCrit.add(equipmentBonuses.criticalDamage());
        this.tlDef.add(equipmentBonuses.reduction());
        setDameTrainArmor();
        setBasePoint();
    }

    private void setDameTrainArmor() {
        if (!this.player.isPet && !this.player.isBoss && !this.player.isMiniPet) {
            try {
                Item gtl = this.player.inventory.itemsBody.get(6);
                if (gtl.isNotNullItem()) {
                    this.wearingTrainArmor = true;
                    this.wornTrainArmor = true;
                    this.player.inventory.trainArmor = gtl;
                    // Level 5 still reduces attack by 40%, but grants 50% after removal.
                    this.tlSubSD += Math.min(40, ItemService.gI().getPercentTrainArmor(gtl));
                } else {
                    if (this.wornTrainArmor) {
                        this.wearingTrainArmor = false;
                        for (ItemOption io : this.player.inventory.trainArmor.itemOptions) {
                            if (io.optionTemplate.id == 9 && io.param > 0) {
                                this.tlDame
                                        .add(ItemService.gI().getPercentTrainArmor(this.player.inventory.trainArmor));
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.error("Lỗi get giáp tập luyện " + this.player.name);
            }
        }
    }

    private void setNeDon() {
        // ngọc rồng đen 6 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[5] > System.currentTimeMillis()) {
            this.tlNeDon += RewardBlackBall.R6S;
        }
    }

    private void setHpHoi() {
        this.hpHoi = (int) calPercent(this.hpMax, 1);
        this.hpHoi += this.hpHoiAdd;
        this.hpHoi += calPercent(this.hpMax, this.tlHpHoi);
        this.hpHoi += calPercent(this.hpMax, this.tlHpHoiBanThanVaDongDoi);
        if (this.player.effectSkin.isNezuko) {
            this.hpHoi += calPercent(this.hpMax, 3);
        }
    }

    private void setMpHoi() {
        this.mpHoi = (int) calPercent(this.mpMax, 1);
        this.mpHoi += this.mpHoiAdd;
        this.mpHoi += calPercent(this.mpMax, this.tlMpHoi);
        this.mpHoi += calPercent(this.mpMax, this.tlMpHoiBanThanVaDongDoi);
        if (this.player.effectSkin.isNezuko) {
            this.mpHoi += calPercent(this.mpMax, 3);
        }
    }

    private void setHpMax() {
        long baseHp = (long) this.hpg + this.hpAdd;
        this.hpMax = clampStat(addOptionPercent(baseHp, sumOptionPercent(this.tlHp)));

        if (player.DH1) {
            addHpMax(calPercent(this.hpMax, player.ChiSoHP_1));
        }
        if (player.DH2) {
            addHpMax(calPercent(this.hpMax, player.ChiSoHP_2));
        }
        if (player.DH3) {
            addHpMax(calPercent(this.hpMax, player.ChiSoHP_3));
        }
        if (player.DH4) {
            addHpMax(calPercent(this.hpMax, player.ChiSoHP_4));
        }
        if (player.DH5) {
            addHpMax(calPercent(this.hpMax, player.ChiSoHP_5));
        }

        // set nappa
        if (this.player.setClothes.nappa == 5) {
            this.hpMax = clampStat((long) this.hpMax * 2L);
        }
        if (this.player.setClothes.cadicM >= 2) {
            this.hpMax = clampStat((long) this.hpMax * 110L / 100L);
        }
        // ngọc rồng đen 2 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[1] > System.currentTimeMillis()) {
            addHpMax(calPercent(this.hpMax, RewardBlackBall.R2S));
        }
        // BIẾN HÌNH
        if (this.player.effectSkill.isBienHinh) {
            if (!this.player.isPet || (this.player.isPet
                    && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(player.effectSkill.levelBienHinh);
                addHpMax(calPercent(this.hpMax, percent));
            }
        }
        // khỉ
        if (this.player.effectSkill.isMonkey) {
            if (!this.player.isPet || (this.player.isPet
                    && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(player.effectSkill.levelMonkey);
                addHpMax(calPercent(this.hpMax, percent));
            }
        }
        /// bông tai cấp 2
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addHpMax(calPercent(this.hpMax, 10));
        }
        /// Đệ vip
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addHpMax(calPercent(this.hpMax, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addHpMax(calPercent(this.hpMax, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addHpMax(calPercent(this.hpMax, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addHpMax(calPercent(this.hpMax, 30));
        }
        /// end
        // bông tai cấp 1
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addHpMax(calPercent(this.hpMax, 10));
        }
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addHpMax(calPercent(this.hpMax, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addHpMax(calPercent(this.hpMax, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addHpMax(calPercent(this.hpMax, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addHpMax(calPercent(this.hpMax, 30));
        }
        // phù
        if (this.player.zone != null && MapService.gI().isMapBlackBallWar(this.player.zone.map.mapId)) {
            this.hpMax = clampStat((long) this.hpMax * (this.player.effectSkin.xHPKI));
        }
        // +hp đệ
        if (this.player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            addHpMax(this.player.pet.nPoint.hpMax);
        }
        // huýt sáo
        if (!this.player.isPet
                || (this.player.isPet
                        && ((Pet) this.player).status != Pet.FUSION)) {
            if (this.player.effectSkill.tiLeHPHuytSao != 0) {
                addHpMax(calPercent(this.hpMax, this.player.effectSkill.tiLeHPHuytSao));
            }
        }
        // bổ huyết
        if (this.player.itemTime != null && this.player.itemTime.isUseBoHuyet) {
            this.hpMax = clampStat((long) this.hpMax * (2));
        }
        // bổ huyết 2
        if (this.player.itemTime != null && this.player.itemTime.isUseBoHuyet2) {
            addHpMax(calPercent(hpMax, 120));
        }
        addHpMax(-calPercent(this.hpMax, hpKiReductionPercent));
        if (this.player.zone != null && MapService.gI().isMapCold(this.player.zone.map)
                && !this.isKhongLanh) {
            this.hpMax /= 2;
        }
        if (!player.isBoss) {
            Attribute at = ServerManager.gI().getAttributeManager().find(ConstAttribute.HP);
            if (at != null && !at.isExpired()) {
                addHpMax(calPercent(hpMax, at.getValue()));
            }
        }
        if (this.player.itemTime != null) {
            if (this.player.itemTime.isUseBanhTet) {
                addHpMax(calPercent(hpMax, 20));
            }
        }
        if (player.getBuff() == Buff.BUFF_HP) {
            addHpMax(calPercent(hpMax, 20));
        }
    }

    private void addHpMax(long bonus) {
        this.hpMax = clampStat((long) this.hpMax + bonus);
    }

    // (hp sư phụ + hp đệ tử ) + 15%
    // (hp sư phụ + 15% +hp đệ tử)
    private void setHp() {
        if (this.hp > this.hpMax) {
            this.hp = this.hpMax;
        }
    }

    private void setMpMax() {
        long baseMp = (long) this.mpg + this.mpAdd;
        this.mpMax = clampStat(addOptionPercent(baseMp, sumOptionPercent(this.tlMp)));
        if (this.player.setClothes.picolo == 5) {
            this.mpMax = clampStat(addOptionPercent(this.mpMax, 150));
        }
        // ngọc rồng đen 3 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[2] > System.currentTimeMillis()) {
            addMpMax(calPercent(this.mpMax, RewardBlackBall.R3S));

        }
        if (player.DH1) {
            addMpMax(calPercent(this.mpMax, player.ChiSoKI_1));
        }
        // BIẾN HÌNH
        if (this.player.effectSkill.isBienHinh) {
            if (!this.player.isPet || (this.player.isPet
                    && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(player.effectSkill.levelBienHinh);
                addMpMax(calPercent(this.mpMax, percent));
            }
        }
        if (player.DH2) {
            addMpMax(calPercent(this.mpMax, player.ChiSoKI_2));
        }
        if (player.DH3) {
            addMpMax(calPercent(this.mpMax, player.ChiSoKI_3));
        }
        if (player.DH4) {
            addMpMax(calPercent(this.mpMax, player.ChiSoKI_4));
        }
        if (player.DH5) {
            addMpMax(calPercent(this.mpMax, player.ChiSoKI_5));
        }
        // pet mabư
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addMpMax(calPercent(this.mpMax, 10));
        }
        /// đệ vip
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addMpMax(calPercent(this.mpMax, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addMpMax(calPercent(this.mpMax, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addMpMax(calPercent(this.mpMax, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            addMpMax(calPercent(this.mpMax, 30));
        }
        /// end
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addMpMax(calPercent(this.mpMax, 10));
        }
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addMpMax(calPercent(this.mpMax, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addMpMax(calPercent(this.mpMax, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addMpMax(calPercent(this.mpMax, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            addMpMax(calPercent(this.mpMax, 30));
        }
        // hợp thể
        if (this.player.fusion.typeFusion != 0) {
            addMpMax(this.player.pet.nPoint.mpMax);
        }
        // bổ khí
        if (this.player.itemTime != null && this.player.itemTime.isUseBoKhi) {
            this.mpMax = clampStat((long) this.mpMax * (2));
        }
        // bổ khí 2
        if (this.player.itemTime != null && this.player.itemTime.isUseBoKhi2) {
            addMpMax(calPercent(mpMax, 120));
        }
        addMpMax(-calPercent(this.mpMax, hpKiReductionPercent));
        // phù
        if (this.player.zone != null && MapService.gI().isMapBlackBallWar(this.player.zone.map.mapId)) {
            this.mpMax = clampStat((long) this.mpMax * (this.player.effectSkin.xHPKI));
        }
        // xiên cá
        if (this.player.effectFlagBag.useXienCa) {
            addMpMax(calPercent(this.mpMax, 15));
        }
        // Kiem z
        if (this.player.effectFlagBag.useKiemz) {
            addMpMax(calPercent(this.mpMax, 20));
        }
        if (this.player.effectFlagBag.useDieuRong) {
            addMpMax(calPercent(this.mpMax, 30));
        }
        if (this.player.effectFlagBag.useHoaVang || this.player.effectFlagBag.useHoaHong) {
            addMpMax(calPercent(this.mpMax, 20));
        }
        if (!player.isBoss) {
            Attribute at = ServerManager.gI().getAttributeManager().find(ConstAttribute.KI);
            if (at != null && !at.isExpired()) {
                addMpMax(calPercent(mpMax, at.getValue()));
            }
        }
        if (this.player.itemTime != null) {
            if (this.player.itemTime.isUseBanhTet) {
                addMpMax(calPercent(mpMax, 20));
            }
        }
        if (player.getBuff() == Buff.BUFF_KI) {
            addMpMax(calPercent(mpMax, 20));
        }
    }

    private void addMpMax(long bonus) {
        this.mpMax = clampStat((long) this.mpMax + bonus);
    }

    private void setMp() {
        if (this.mp > this.mpMax) {
            this.mp = this.mpMax;
        }
    }

    private void setDame() {
        this.dame = calculateDame(cuteDamagePercent);
    }

    private int calculateDame(int auraPercent) {
        long baseDame = (long) dameg + dameAdd;
        long ordinaryDamageOptionPercent = sumOptionPercent(this.tlDame) + sumOptionPercent(this.tlSDDep);
        long optionPercent = ordinaryDamageOptionPercent + auraPercent;
        int dame = clampStat(addOptionPercent(baseDame, optionPercent));
        if (player.DH1) {
            dame = clampStat((long) dame + calPercent(dame, player.ChiSoSD_1));
        }
        if (player.DH2) {
            dame = clampStat((long) dame + calPercent(dame, player.ChiSoSD_2));
        }
        if (player.DH3) {
            dame = clampStat((long) dame + calPercent(dame, player.ChiSoSD_3));
        }
        if (player.DH4) {
            dame = clampStat((long) dame + calPercent(dame, player.ChiSoSD_4));
        }
        if (player.DH5) {
            dame = clampStat((long) dame + calPercent(dame, player.ChiSoSD_5));
        }
        // BIẾN HÌNH
        if (this.player.effectSkill.isBienHinh) {
            if (!this.player.isPet || (this.player.isPet
                    && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(player.effectSkill.levelBienHinh);
                dame = clampStat((long) dame + calPercent(dame, percent));
            }
        }
        // pet mabư
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            dame = clampStat((long) dame + calPercent(dame, 10));
        }
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            dame = clampStat((long) dame + calPercent(dame, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            dame = clampStat((long) dame + calPercent(dame, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            dame = clampStat((long) dame + calPercent(dame, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            dame = clampStat((long) dame + calPercent(dame, 30));
        }
        // end
        /// bong tai 1
        if (this.player.isPet && ((Pet) this.player).isMabu
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            dame = clampStat((long) dame + calPercent(dame, 10));
        }
        if (this.player.isPet && ((Pet) this.player).isBulo
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            dame = clampStat((long) dame + calPercent(dame, 20));
        }
        if (this.player.isPet && ((Pet) this.player).isCellBao
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            dame = clampStat((long) dame + calPercent(dame, 40));
        }
        if (this.player.isPet && ((Pet) this.player).isBillNhi
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            dame = clampStat((long) dame + calPercent(dame, 30));
        }
        if (this.player.isPet && ((Pet) this.player).isFideTrau
                && ((Pet) this.player).master.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA) {
            dame = clampStat((long) dame + calPercent(dame, 30));
        }
        // thức ăn
        if (!this.player.isPet && this.player.itemTime.isEatMeal
                || this.player.isPet && ((Pet) this.player).master.itemTime.isEatMeal) {
            dame = clampStat((long) dame + calPercent(dame, 10));
        }
        // hợp thể
        if (this.player.fusion.typeFusion != 0) {
            dame = clampStat((long) dame + this.player.pet.nPoint.dame);
        }
        // cuồng nộ
        if (this.player.itemTime != null && this.player.itemTime.isUseCuongNo) {
            dame = clampStat((long) dame * 2L);
        }
        // cuồng nộ 2
        if (this.player.itemTime != null && this.player.itemTime.isUseCuongNo2) {
            dame = clampStat((long) dame + calPercent(dame, 120));
        }
        // giảm dame
        dame = clampStat((long) dame - calPercent(dame, tlSubSD));
        // map cold
        if (this.player.zone != null && MapService.gI().isMapCold(this.player.zone.map)
                && !this.isKhongLanh) {
            dame /= 2;
        }
        // ngọc rồng đen 1 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[0] > System.currentTimeMillis()) {
            dame = clampStat((long) dame + calPercent(dame, RewardBlackBall.R1S));
        }
        if (!player.isBoss) {
            Attribute at = ServerManager.gI().getAttributeManager().find(ConstAttribute.SUC_DANH);
            if (at != null && !at.isExpired()) {
                dame = clampStat((long) dame + calPercent(dame, at.getValue()));
            }
        }
        if (this.player.itemTime != null) {
            if (this.player.itemTime.isUseBanhChung) {
                dame = clampStat((long) dame + calPercent(dame, 20));
            }
        }
        if (player.getBuff() == Buff.BUFF_ATK) {
            dame = clampStat((long) dame + calPercent(dame, 20));
        }
        return dame;
    }

    private void setDef() {
        this.def = this.defg * 4;
        this.def += this.defAdd;
        // đồ
        for (Integer tl : this.tlDef) {
            this.tlGiamst += tl;
        }
        if (tlGiamst > 60) {
            tlGiamst = 60;
        }
        // ngọc rồng đen 5 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[4] > System.currentTimeMillis()) {
            this.def += calPercent(this.def, RewardBlackBall.R5S);
        }
        if (this.player.effectSkin.isInosuke) {
            this.def += calPercent(this.def, 50);
        }
        if (this.player.effectSkin.isInoHashi) {
            this.def += calPercent(this.def, 60);
        }
    }

    private void setCrit() {
        this.crit = this.critg;
        this.crit += this.critAdd;
        // ngọc rồng đen 4 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[3] > System.currentTimeMillis()) {
            this.crit += RewardBlackBall.R4S;
        }
        // biến khỉ
        if (this.player.effectSkill.isMonkey) {
            this.crit = 110;

        }
        /// SET BIEN HINH CM VE MAT DINH
        if (this.player.effectSkill.isBienHinh) {
            this.crit = 0 + this.critg + this.critAdd;
        }
        if (player.getBuff() == Buff.BUFF_CRIT) {
            crit += 10;
        }
        crit += this.player.setClothes.getKaioCriticalBonus();
    }

    private void setSpeed() {
        this.speed = (byte) Math.min(Byte.MAX_VALUE,
                Math.max(0, addOptionPercent(this.speed, sumOptionPercent(this.tlSpeed))));
        if (this.player.effectSkin.isSlow) {
            this.speed = 1;
        }
    }

    private void resetPoint() {
        this.hpAdd = 0;
        this.mpAdd = 0;
        this.dameAdd = 0;
        this.defAdd = 0;
        this.critAdd = 0;
        this.tlHp.clear();
        this.tlMp.clear();
        this.tlDef.clear();
        this.tlDame.clear();
        this.tlDameAttMob.clear();
        this.tlDameCrit.clear();
        this.tlHpHoiBanThanVaDongDoi = 0;
        this.tlMpHoiBanThanVaDongDoi = 0;
        this.hpHoiAdd = 0;
        this.mpHoiAdd = 0;
        this.hpHoi = 0;
        this.mpHoi = 0;
        this.mpHoiCute = 0;
        this.tlHpHoi = 0;
        this.tlMpHoi = 0;
        this.tlHutHp = 0;
        this.tlHutMp = 0;
        this.tlHutHpMob = 0;
        this.tlHutHpMpXQ = 0;
        this.tlPST = 0;
        this.tlTNSM.clear();
        this.tlDameAttMob.clear();
        this.tlDameCrit.clear();
        this.tlGold = 0;
        this.tlMayMan = 0;
        this.tlNeDon = 0;
        this.tlSDDep.clear();
        this.cuteDamagePercent = 0;
        this.tlSubSD = 0;
        this.hpKiReductionPercent = 0;
        this.tlHpGiamODo = 0;
        this.teleport = false;
        this.tlSpeed.clear();
        this.speed = 5;
        this.mstChuong = 0;
        this.tlGiamst = 0;
        this.neChiMang = this.xuyenGiapChuong = this.xuyenGiapCanChien = this.satThuongCuoi = 0;
        this.tlTNSMPet = 0;
        this.tlDameChuong = 0;

        this.wearingVoHinh = false;
        this.isKhongLanh = false;
        this.wearingDrabula = false;
        this.wearingNezuko = false;
        this.wearingZenitsu = false;
        this.wearingInosuke = false;
        this.wearingInoHashi = false;
        this.wearingTanjiro = false;
        this.wearingMabu = false;
        this.wearingBuiBui = false;
        this.xDameChuong = false;
        this.wearingYacon = false;
        this.wearingRedNoelHat = false;
        this.wearingBlueNoelHat = false;
        this.wearingGrayNoelHat = false;
        this.wearingNoelHat = false;
    }

    public void addHp(long hp) {
        this.hp = (int) Math.max(0, Math.min((long) this.hpMax, (long) this.hp + hp));
    }

    public void subHp(long hp) {
        this.hp -= hp;
    }

    public void addMp(long mp) {
        this.mp = (int) Math.max(0, Math.min((long) this.mpMax, (long) this.mp + mp));
    }

    public void setHp(long hp) {
        if (hp > this.hpMax) {
            this.hp = this.hpMax;
        } else {
            this.hp = (int) hp;
        }
    }

    public void setMp(long mp) {
        if (mp > this.mpMax) {
            this.mp = this.mpMax;
        } else {
            this.mp = (int) mp;
        }
    }

    private void setIsCrit(Player target) {
        if (intrinsic != null && intrinsic.id == 25
                && this.getCurrPercentHP() <= intrinsic.param1) {
            isCrit = true;
        } else if (isCrit100) {
            isCrit100 = false;
            isCrit = true;
        } else {
            isCrit = Util.isTrue(this.crit, ConstRatio.PER100);
        }
        // Server rule: independently cancel the critical bonus, retaining the normal hit.
        if (isCrit && target != null && target.nPoint != null
                && Util.isTrue(Math.min(100, Math.max(0, target.nPoint.neChiMang)), 100)) isCrit = false;
    }

    public int getDameAttack(boolean isAttackMob) {
        return getDameAttack(isAttackMob, null);
    }

    public int getDameAttack(boolean isAttackMob, Player target) {
        setIsCrit(target);
        long dameAttack = combatDame();
        intrinsic = this.player.playerIntrinsic.intrinsic;
        percentDameIntrinsic = 0;
        int percentDameSkill = 0;
        int percentXDame = 0;
        Skill skillSelect = player.playerSkill.skillSelect;
        switch (skillSelect.template.id) {
            case Skill.DRAGON:
                if (intrinsic.id == 1) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.KAMEJOKO:
                if (intrinsic.id == 2) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.songoku == 5) {
                    percentXDame = 100;
                }
                // if (this.player.effectSkin.xDameChuong) {
                // percentXDame += tlDameChuong;
                // this.player.effectSkin.xDameChuong = false;
                // }
                break;
            case Skill.GALICK:
                if (intrinsic.id == 16) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.kakarot == 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.ANTOMIC:
                if (intrinsic.id == 17) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                // if (this.player.effectSkin.xDameChuong) {
                // percentXDame += tlDameChuong;
                // this.player.effectSkin.xDameChuong = false;
                // }
                break;
            case Skill.DEMON:
                if (intrinsic.id == 8) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.MASENKO:
                if (intrinsic.id == 9) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                percentXDame += this.player.setClothes.getNailMasenkoDamageBonus();
                // if (this.player.effectSkin.xDameChuong) {
                // percentXDame += tlDameChuong * 100;
                // this.player.effectSkin.xDameChuong = false;
                // }
                break;
            case Skill.KAIOKEN:
                percentDameSkill = skillSelect.damage;
                percentXDame += this.player.setClothes.getKaiokenDamageBonus();
                break;
            case Skill.LIEN_HOAN:
                if (intrinsic.id == 13) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.ocTieu == 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.DICH_CHUYEN_TUC_THOI:
                dameAttack *= 2;
                return rollDamage(dameAttack);
            case Skill.MAKANKOSAPPO:
                percentDameSkill = skillSelect.damage;
                return clampStat(calPercent(this.mpMax, percentDameSkill));
            case Skill.QUA_CAU_KENH_KHI:
                long totalHP = 0;
                if (player.zone != null) {
                    totalHP = player.zone.getTotalHP();
                }
                long damage = (totalHP / 10) + dameAttack * 10L;
                if (this.player.setClothes.kirin == 5) {
                    damage = addOptionPercent(damage, 150);
                }
                return clampStat(damage);
        }
        if (intrinsic.id == 18 && this.player.effectSkill.isMonkey) {
            percentDameIntrinsic = intrinsic.param1;
        }
        if (percentDameSkill != 0) {
            dameAttack = calPercent(dameAttack, percentDameSkill);
        }
        dameAttack += calPercent(dameAttack, percentDameIntrinsic);
        dameAttack += calPercent(dameAttack, dameAfter);

        if (isAttackMob) {
            dameAttack = addOptionPercent(dameAttack, sumOptionPercent(this.tlDameAttMob));
        }
        dameAfter = 0;
        if (this.player.isPet && ((Pet) this.player).master.charms.tdDeTu > System.currentTimeMillis()) {
            dameAttack *= 2;
        }
        if (isCrit) {
            dameAttack *= 2;
            dameAttack = addOptionPercent(dameAttack, sumOptionPercent(this.tlDameCrit));
            dameAttack = addCriticalEffectBonuses(dameAttack);
            dameAttack += calPercent(dameAttack, this.player.setClothes.getNailCriticalDamageBonus()
                    + this.player.setClothes.getChampaCriticalDamageBonus());
        }
        dameAttack += calPercent(dameAttack, percentXDame);
        return rollDamage(dameAttack);
    }

    public int getDameAttackSkillNotFocus(Skill skillSelect) {
        return getDameAttackSkillNotFocus(skillSelect, null);
    }

    public int getDameAttackSkillNotFocus(Skill skillSelect, Player target) {
        setIsCrit(target);
        long dameAttack = combatDame();
        intrinsic = this.player.playerIntrinsic.intrinsic;
        percentDameIntrinsic = 0;
        int percentDameSkill = 0;
        int percentXDame = 0;
        switch (skillSelect.template.id) {
            case Skill.MASENKO:
                percentDameSkill = skillSelect.damage;
                percentXDame = this.player.setClothes.getNailMasenkoDamageBonus();
                break;
            case Skill.SUPER_KAME:
            case Skill.SUPER_ANTOMIC:
                percentDameSkill = skillSelect.damage;
                break;
        }
        if (intrinsic.id == 18 && this.player.effectSkill.isMonkey) {
            percentDameIntrinsic = intrinsic.param1;
        }
        if (percentDameSkill != 0) {
            dameAttack = calPercent(dameAttack, percentDameSkill);
        }
        dameAttack += calPercent(dameAttack, percentDameIntrinsic);
        dameAttack += calPercent(dameAttack, dameAfter);
        dameAfter = 0;
        if (this.player.isPet && ((Pet) this.player).master.charms.tdDeTu > System.currentTimeMillis()) {
            dameAttack *= 2;
        }
        if (isCrit) {
            dameAttack *= 2;
            dameAttack = addOptionPercent(dameAttack, sumOptionPercent(this.tlDameCrit));
            dameAttack = addCriticalEffectBonuses(dameAttack);
            dameAttack += calPercent(dameAttack, this.player.setClothes.getNailCriticalDamageBonus()
                    + this.player.setClothes.getChampaCriticalDamageBonus());
        }
        dameAttack += calPercent(dameAttack, percentXDame);
        return rollDamage(dameAttack);
    }

    private int combatDame() {
        if (player == null || player.isBoss || player.isMiniPet) return this.dame;
        int strongest = CuteDamageAura.strongestBonus(player);
        return strongest != cuteDamagePercent ? calculateDame(strongest) : this.dame;
    }

    public int applyChampaBossDamage(int damage) {
        return clampStat(addOptionPercent(damage, this.player.setClothes.getChampaBossDamageBonus()));
    }

    public int getCurrPercentHP() {
        if (this.hpMax == 0) {
            return 100;
        }
        return (int) ((long) this.hp * 100 / this.hpMax);
    }

    public int getCurrPercentMP() {
        return (int) ((long) this.mp * 100 / this.mpMax);
    }

    public void setFullHpMp() {
        this.hp = this.hpMax;
        this.mp = this.mpMax;
    }

    public void subHP(long sub) {
        this.hp -= sub;
        if (this.hp < 0) {
            this.hp = 0;
        }
    }

    public void subMP(long sub) {
        this.mp -= sub;
        if (this.mp < 0) {
            this.mp = 0;
        }
    }

    public long calSucManhTiemNang(long tiemNang) {
        if (power < getPowerLimit()) {
            tiemNang = addOptionPercent(tiemNang, sumOptionPercent(this.tlTNSM));
            if (this.player.cFlag != 0) {
                if (this.player.cFlag == 8) {
                    tiemNang += calPercent(tiemNang, 10);
                } else {
                    tiemNang += calPercent(tiemNang, 5);
                }
            }
            if (buffExpSatellite) {
                tiemNang += calPercent(tiemNang, 20);
            }
            if (player.isPet) {
                Attribute at = ServerManager.gI().getAttributeManager().find(ConstAttribute.TNSM);
                if (at != null && !at.isExpired()) {
                    tiemNang += calPercent(tiemNang, at.getValue());
                }
            }
            if (this.player.isPet) {
                int tltnsm = ((Pet) this.player).master.nPoint.tlTNSMPet;
                if (tltnsm > 0) {
                    tiemNang += calPercent(tiemNang, tltnsm);
                }
            }
            long tn = tiemNang;
            if (this.player.charms.tdTriTue > System.currentTimeMillis()) {
                tiemNang += tn;
            }
            if (this.player.charms.tdTriTue3 > System.currentTimeMillis()) {
                tiemNang += tn * 2;
            }
            if (this.player.charms.tdTriTue4 > System.currentTimeMillis()) {
                tiemNang += tn * 3;
            }
            if (this.intrinsic != null && this.intrinsic.id == 24) {
                tiemNang += calPercent(tiemNang, this.intrinsic.param1);
            }
            if (this.power >= 40000000000L) {
                tiemNang -= calPercent(tiemNang, 90);
            }
            if (this.player.isPet) {
                if (((Pet) this.player).master.charms.tdDeTu > System.currentTimeMillis()) {
                    tiemNang += tn * 2;
                }
            }
            tiemNang *= Manager.RATE_EXP_SERVER;
            tiemNang /= 2;
            tiemNang = calSubTNSM(tiemNang);
            if (tiemNang <= 0) {
                tiemNang = 1;
            }
        } else {
            tiemNang = 10;
        }
        return tiemNang;
    }

    public long calSubTNSM(long tiemNang) {
        if (power >= 110000000000L) {
            tiemNang -= calPercent(tiemNang, 90);
        } else if (power >= 100000000000L) {
            tiemNang -= calPercent(tiemNang, 85);
        } else if (power >= 90000000000L) {
            tiemNang -= calPercent(tiemNang, 80);
        } else if (power >= 80000000000L) {
            tiemNang -= calPercent(tiemNang, 75);
        }
        return tiemNang;
    }

    public short getTileHutHp(boolean isMob) {
        if (isMob) {
            return (short) (this.tlHutHp + this.tlHutHpMob);
        } else {
            return this.tlHutHp;
        }
    }

    public short getTiLeHutMp() {
        return this.tlHutMp;
    }

    public int subDameInjureWithDeff(int dame) {
        return subDameInjureWithDeff(dame, null);
    }

    public int subDameInjureWithDeff(int dame, Player attacker) {
        boolean ranged = attacker != null && (SkillUtil.isUseSkillChuong(attacker)
                || attacker.playerSkill.skillSelect != null && (attacker.playerSkill.skillSelect.template.id == Skill.SUPER_KAME
                || attacker.playerSkill.skillSelect.template.id == Skill.SUPER_ANTOMIC));
        int penetration = attacker == null ? 0 : ranged
                ? attacker.nPoint.xuyenGiapChuong : attacker.nPoint.xuyenGiapCanChien;
        int def = this.def - (int)((long)this.def * Math.min(100, Math.max(0, penetration)) / 100);
        dame -= def;
        if (this.player.itemTime.isUseGiapXen) {
            dame /= 2;
        }
        if (this.player.itemTime.isUseGiapXen2) {
            dame -= calPercent(dame, 60);
        }
        if (dame < 0) {
            dame = 1;
        }
        return dame;
    }

    public int applyFinalDamage(int damage) {
        return clampStat(addOptionPercent(Math.max(0, damage), Math.max(0, satThuongCuoi)));
    }

    /*------------------------------------------------------------------------*/
    public boolean canOpenPower() {
        return this.power >= getPowerLimit();
    }

    public long getPowerLimit() {
        if (powerLimit != null) {
            return powerLimit.getPower();
        }
        return 0;
    }

    public long getPowerNextLimit() {
        PowerLimit powerLimit = PowerLimitManager.getInstance().get(limitPower + 1);
        if (powerLimit != null) {
            return powerLimit.getPower();
        }
        return 0;
    }

    // **************************************************************************
    // POWER - TIEM NANG
    public void powerUp(long power) {
        this.power += power;
        TaskService.gI().checkDoneTaskPower(player, this.power);
    }

    public void tiemNangUp(long tiemNang) {
        this.tiemNang += tiemNang;
    }

    private long getStatLimit(int rawLimit) {
        if (this.player instanceof Pet pet && pet.isGen2) {
            return PetService.scaleGen2Stat(rawLimit);
        }
        return rawLimit;
    }

    public void increasePoint(byte type, short point) {
        if (powerLimit == null) {
            return;
        }
        if (point <= 0) {
            return;
        }
        boolean updatePoint = false;
        long tiemNangUse = 0;
        if (type == 0) {
            long pointHp = point * 20L;
            tiemNangUse = point * (2L * (this.hpg + 1000L) + pointHp - 20L) / 2L;
            if (this.hpg + pointHp <= getStatLimit(powerLimit.getHp())) {
                if (doUseTiemNang(tiemNangUse)) {
                    hpg += (int) pointHp;
                    updatePoint = true;
                }
            } else {
                Service.getInstance().sendThongBao(player, "HP của bạn đã đạt mức tối đa");
                Service.getInstance().sendMoney(player);
                return;
            }
        }
        if (type == 1) {
            long pointMp = point * 20L;
            tiemNangUse = point * (2L * (this.mpg + 1000L) + pointMp - 20L) / 2L;
            if (this.mpg + pointMp <= getStatLimit(powerLimit.getMp())) {
                if (doUseTiemNang(tiemNangUse)) {
                    mpg += (int) pointMp;
                    updatePoint = true;
                }
            } else {
                Service.getInstance().sendThongBao(player, "KI của bạn đã đạt mức tối đa");
                Service.getInstance().sendMoney(player);
                return;
            }
        }
        if (type == 2) {
            tiemNangUse = point * (2L * this.dameg + point - 1L) / 2L * 100L;
            if ((long) this.dameg + point <= getStatLimit(powerLimit.getDamage())) {
                if (doUseTiemNang(tiemNangUse)) {
                    dameg += point;
                    updatePoint = true;
                }
            } else {
                Service.getInstance().sendThongBao(player, "Sức đánh của bạn đã đạt mức tối đa");
                Service.getInstance().sendMoney(player);
                return;
            }
        }
        if (type == 3) {
            tiemNangUse = point * (2L * (this.defg + 5L) + point - 1L) / 2L * 100000L;
            if ((long) this.defg + point <= getStatLimit(powerLimit.getDefense())) {
                if (doUseTiemNang(tiemNangUse)) {
                    defg += point;
                    updatePoint = true;
                }
            } else {
                Service.getInstance().sendThongBao(player, "Giáp của bạn đã đạt mức tối đa");
                Service.getInstance().sendMoney(player);
                return;
            }
        }
        if (type == 4) {
            if ((long) this.critg + point <= getStatLimit(powerLimit.getCritical())) {
                try {
                    for (int i = 0; i < point; i++) {
                        int costIndex = Math.min(this.critg + i, CRITICAL_POTENTIAL_COSTS.length - 1);
                        tiemNangUse = Math.addExact(tiemNangUse, CRITICAL_POTENTIAL_COSTS[costIndex]);
                    }
                } catch (ArithmeticException e) {
                    Service.getInstance().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                    return;
                }
                if (doUseTiemNang(tiemNangUse)) {
                    critg += point;
                    updatePoint = true;
                }
            } else {
                Service.getInstance().sendThongBao(player, "Chí mạng của bạn đã đạt mức tối đa");
                Service.getInstance().sendMoney(player);
                return;
            }
        }
        if (updatePoint) {
            Service.getInstance().point(player);
        }
    }

    private boolean doUseTiemNang(long tiemNang) {
        if (this.tiemNang < tiemNang) {
            Service.getInstance().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
            return false;
        }
        if (this.tiemNang >= tiemNang) {
            this.tiemNang -= tiemNang;
            TaskService.gI().checkDoneTaskUseTiemNang(player);
            return true;
        }
        return false;
    }

    // --------------------------------------------------------------------------
    private long lastTimeHoiPhuc;
    private long lastTimeHoiStamina;

    public void refreshEquipmentBonuses() {
        long now = System.currentTimeMillis();
        if (player != null && player.inventory != null && player.inventory.itemsBody.size() >= 6
                && (now >= nextEquipmentExpiry || appliedClanBuff != player.getBuff()
                    || !equipmentBonuses.equals(EquipmentBonuses.evaluate(player, now)))) {
            Service.getInstance().point(player);
        }
    }

    public void update() {
        long bonusNow = System.currentTimeMillis();
        if (bonusNow - lastEquipmentBonusCheck >= 1000) {
            lastEquipmentBonusCheck = bonusNow;
            refreshEquipmentBonuses();
        }
        if (player != null && player.effectSkill != null) {
            if (player.effectSkill.isCharging && player.effectSkill.countCharging < 10) {
                int tiLeHoiPhuc = SkillUtil.getPercentCharge(player.playerSkill.skillSelect.point);
                if (player.effectSkill.isCharging && !player.isDie() && !player.effectSkill.isHaveEffectSkill()
                        && (hp < hpMax || mp < mpMax)) {
                    PlayerService.gI().hoiPhuc(player, (int) calPercent(hpMax, tiLeHoiPhuc),
                            (int) calPercent(mpMax, tiLeHoiPhuc));
                    if (player.effectSkill.countCharging % 3 == 0) {
                        Service.getInstance().chat(player, "Phục hồi năng lượng " + getCurrPercentHP() + "%");
                    }
                } else {
                    EffectSkillService.gI().stopCharge(player);
                }
                if (++player.effectSkill.countCharging >= 10) {
                    EffectSkillService.gI().stopCharge(player);
                }
            }
            if (Util.canDoWithTime(lastTimeHoiPhuc, 30000)) {
                PlayerService.gI().hoiPhuc(this.player, hpHoi, mpHoi);
                this.lastTimeHoiPhuc = System.currentTimeMillis();
            }
            if (Util.canDoWithTime(lastTimeHoiStamina, 60000) && this.stamina < this.maxStamina) {
                this.stamina++;
                this.lastTimeHoiStamina = System.currentTimeMillis();
                if (!this.player.isBoss && !this.player.isPet) {
                    PlayerService.gI().sendCurrentStamina(this.player);
                }
            }
        }
        // hồi phục 30s
        // hồi phục thể lực
    }

    private void setBasePoint() {
        setHpMax();
        setMpMax();
        setDame();
        setDef();
        setCrit();
        setHpHoi();
        setMpHoi();
        setNeDon();
        setSpeed();
        setAttributeOverLimit();
    }

    public void setAttributeOverLimit() {
        int max = Integer.MAX_VALUE;
        int min = -100000000;
        if (this.hpMax < 0) {
            if (this.hpMax < min) {
                this.hpMax = max;
            } else {
                this.hpMax = 1;
            }
        }
        if (this.mpMax < 0) {
            if (this.mpMax < min) {
                this.mpMax = max;
            } else {
                this.mpMax = 1;
            }
        }
        if (this.dame < 0) {
            if (this.dame < min) {
                this.dame = max;
            } else {
                this.dame = 1;
            }
        }
        if (this.def < 0) {
            if (this.def < min) {
                this.def = max;
            } else {
                this.def = 1;
            }
        }
        if (this.crit < 0) {
            if (this.crit < min) {
                this.crit = max;
            } else {
                this.crit = 1;
            }
        }
        setHp();
        setMp();
    }

    private long sumOptionPercent(List<Integer> bonuses) {
        long total = 0;
        for (int bonus : bonuses) {
            total += bonus;
        }
        return total;
    }

    private long addOptionPercent(long base, long percent) {
        try {
            long bonus = Math.multiplyExact(base, percent) / 100L;
            return Math.max(0L, Math.addExact(base, bonus));
        } catch (ArithmeticException e) {
            return percent >= 0 ? Long.MAX_VALUE : 0L;
        }
    }

    private int clampStat(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, value));
    }

    private int rollDamage(long damage) {
        if (damage >= Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        int cappedDamage = clampStat(damage);
        long variance = cappedDamage * 5L / 100L;
        int minDamage = (int) Math.max(0L, cappedDamage - variance);
        int maxDamage = (int) Math.min(Integer.MAX_VALUE, cappedDamage + variance);
        return Util.nextInt(minDamage, maxDamage);
    }

    private long addCriticalEffectBonuses(long damage) {
        if (this.player.effectSkin.isTanjiro) {
            damage = addOptionPercent(damage, 30);
        }
        if (this.player.itemTime != null && this.player.itemTime.isUseBanhChung) {
            damage = addOptionPercent(damage, 15);
        }
        return damage;
    }

    public long calPercent(long param, int percent) {
        return param * percent / 100;
    }

    public void dispose() {
        this.intrinsic = null;
        this.player = null;
        this.tlHp = null;
        this.tlMp = null;
        this.tlDef = null;
        this.tlDame = null;
        this.tlDameAttMob = null;
        this.tlSDDep = null;
        this.tlTNSM = null;
        this.tlDameCrit = null;
        this.tlSpeed = null;
    }
}
