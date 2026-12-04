package nro.services;

import nro.consts.ConstAchive;
import nro.consts.ConstPlayer;
import nro.models.intrinsic.Intrinsic;
import nro.models.mob.Mob;
import nro.models.mob.MobMe;
import nro.models.map.Zone;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.pvp.PVP;
import nro.models.skill.Skill;
import nro.models.skill.SkillNotFocus;
import nro.server.io.Message;
import nro.services.func.PVPServcice;
import nro.utils.Log;
import nro.utils.SkillUtil;
import nro.utils.Util;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import nro.models.boss.Boss;
import nro.services.func.RadaService;

public class SkillService {

    private static SkillService i;

    private SkillService() {

    }

    public static SkillService gI() {
        if (i == null) {
            i = new SkillService();
        }
        return i;
    }

    public boolean useSkill(Player player, Player plTarget, Mob mobTarget, Message message) {
        boolean teleport = player != null && player.playerSkill != null
                && player.playerSkill.skillSelect != null && player.playerSkill.skillSelect.template != null
                && player.playerSkill.skillSelect.template.id == Skill.DICH_CHUYEN_TUC_THOI;
        boolean used = useSkillInternal(player, plTarget, mobTarget, message);
        // Older clients predict DCTT and block movement until position command 123 arrives.
        if (!used && teleport && player.zone != null && !player.isDie()) {
            Service.getInstance().setPos(player, player.location.x, player.location.y);
        }
        return used;
    }

    private boolean useSkillInternal(Player player, Player plTarget, Mob mobTarget, Message message) {
        try {
            if (player == null || player.zone == null || player.isDie()
                    || player.playerSkill == null || player.playerSkill.skillSelect == null
                    || player.playerSkill.skillSelect.template == null) {
                return false;
            }
            Skill selected = player.playerSkill.skillSelect;
            if (selected.skillId == -1 || (!player.isBoss && !player.playerSkill.skills.contains(selected))
                    || player.effectSkill.isMafuba
                    || (plTarget != null && mobTarget != null)
                    || (selected.template.type == 1 && plTarget == null && mobTarget == null)) {
                return false;
            }
            if (player.playerSkill.skillSelect.template.type == 2
                    && !player.effectSkill.isHaveEffectSkill() && canUseSkillWithMana(player)
                    && canUseSkillWithCooldown(player)) {
                return useSkillBuffToPlayer(player, plTarget);
            }
            if ((player.effectSkill.isHaveEffectSkill()
                    && (player.playerSkill.skillSelect.template.id != Skill.TU_SAT
                            && player.playerSkill.skillSelect.template.id != Skill.QUA_CAU_KENH_KHI
                            && player.playerSkill.skillSelect.template.id != Skill.MAKANKOSAPPO))
                    || (plTarget != null && !(player.playerSkill.skillSelect.template.id == Skill.QUA_CAU_KENH_KHI
                            ? canQCKKAttackPlayer(player, plTarget) : canAttackPlayer(player, plTarget)))
                    || (mobTarget != null && mobTarget.isDie())
                    || !canUseSkillWithMana(player) || !canUseSkillWithCooldown(player)) {
                return false;
            }
            if (player.effectSkill.useTroi) {
                EffectSkillService.gI().removeUseTroi(player);
            }
            if (player.effectSkill.isCharging) {
                EffectSkillService.gI().stopCharge(player);
            }
            byte st = -1;
            byte skillId = -1;
            Short dx = -1;
            Short dy = -1;
            byte dir = -1;
            Short x = -1;
            Short y = -1;

            if (message != null) {
                try {
                    st = message.reader().readByte();
                    skillId = message.reader().readByte();
                    dx = message.reader().readShort();
                    dy = message.reader().readShort();
                    dir = message.reader().readByte();
                    x = message.reader().readShort();
                    y = message.reader().readShort();
                } catch (Exception ex) {
                }
            }
            if (st == 20 && skillId != player.playerSkill.skillSelect.template.id) {
                selectSkill(player, skillId);
                return false;
            }
            switch (player.playerSkill.skillSelect.template.type) {
                case 1:
                    return useSkillAttack(player, plTarget, mobTarget);
                case 3:
                    useSkillAlone(player);
                    break;
                default:
                    return false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
        return true;
    }

    private boolean useSkillAttack(Player player, Player plTarget, Mob mobTarget) {
        Skill selectedSkill = player.playerSkill.skillSelect;
        int skillId = selectedSkill.template.id;
        int range = switch (skillId) {
            case Skill.DRAGON, Skill.DEMON, Skill.GALICK, Skill.LIEN_HOAN, Skill.KAIOKEN ->
                Skill.RANGE_ATTACK_CHIEU_DAM;
            default -> Skill.RANGE_ATTACK_CHIEU_CHUONG;
        };
        if ((plTarget != null && (plTarget.zone != player.zone || Util.getDistance(player, plTarget) > range))
                || (mobTarget != null && (mobTarget.zone != player.zone
                        || Util.getDistance(player, mobTarget) > range))) {
            return false;
        }
        if (skillId == Skill.TROI && plTarget != null && (plTarget.effectSkill.mienTroi
                || plTarget.playerSkill.prepareQCKK || plTarget.playerSkill.prepareLaze
                || plTarget.playerSkill.prepareTuSat)) {
            return false;
        }
        if (!player.isBoss) {
            if (player.isPet) {
                if (player.nPoint.stamina > 0) {
                    player.nPoint.numAttack++;
                    boolean haveCharmPet = ((Pet) player).master.charms.tdDeTu > System.currentTimeMillis();
                    if (haveCharmPet ? player.nPoint.numAttack >= 5 : player.nPoint.numAttack >= 2) {
                        player.nPoint.numAttack = 0;
                        player.nPoint.stamina--;
                    }
                } else {
                    ((Pet) player).askPea();
                    return false;
                }
            } else {
                if (player.nPoint.stamina > 0) {
                    if (player.charms.tdDeoDai < System.currentTimeMillis()) {
                        player.nPoint.numAttack++;
                        if (player.nPoint.numAttack == 5) {
                            player.nPoint.numAttack = 0;
                            player.nPoint.stamina--;
                            PlayerService.gI().sendCurrentStamina(player);
                        }
                    }
                } else {
                    Service.getInstance().sendThongBao(player, "Thể lực đã cạn kiệt, hãy nghỉ ngơi để lấy lại sức");
                    return false;
                }
            }
        }

        boolean miss = false;
        switch (player.playerSkill.skillSelect.template.id) {
            case Skill.KAIOKEN: // kaioken
                int hpUse = getKaiokenHpCost(player);
                if (player.nPoint.hp <= hpUse) {
                    return false;
                } else {
                    player.nPoint.setHp(player.nPoint.hp - hpUse);
                    PlayerService.gI().sendInfoHpMpMoney(player);
                    Service.getInstance().Send_Info_NV(player);
                }
            case Skill.DRAGON:
            case Skill.DEMON:
            case Skill.GALICK:
            case Skill.LIEN_HOAN:
                if (plTarget != null && Util.getDistance(player, plTarget) > Skill.RANGE_ATTACK_CHIEU_DAM) {
                    miss = true;
                }
                if (mobTarget != null && Util.getDistance(player, mobTarget) > Skill.RANGE_ATTACK_CHIEU_DAM) {
                    miss = true;
                }
            case Skill.KAMEJOKO:
            case Skill.MASENKO:
            case Skill.ANTOMIC:
                if (plTarget != null) {
                    playerAttackPlayer(player, plTarget, miss, -1);
                }
                if (mobTarget != null) {
                    playerAttackMob(player, mobTarget, miss, false);
                }
                if (player.mobMe != null) {
                    player.mobMe.attack(plTarget, mobTarget);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            // ******************************************************************
            case Skill.QUA_CAU_KENH_KHI:
                // ném cầu
                List<Mob> mobs = new ArrayList<>();
                List<Player> players = new ArrayList<>();
                int rangeQCKK = SkillUtil.getRangeQCKK(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    playerAttackPlayer(player, plTarget, false, -1);
                    for (Mob mob : player.zone.mobs) {
                        if (!mob.isDie()
                                && Util.getDistance(plTarget, mob) <= rangeQCKK) {
                            mobs.add(mob);
                        }
                    }
                }
                if (mobTarget != null) {
                    playerAttackMob(player, mobTarget, false, true);
                    for (Mob mob : player.zone.mobs) {
                        if (!mob.equals(mobTarget) && !mob.isDie() && !mobs.contains(mob)
                                && Util.getDistance(mob, mobTarget) <= rangeQCKK) {
                            mobs.add(mob);
                        }
                    }
                }
                if (plTarget != null || mobTarget != null) {
                    for (Player target : player.zone.getHumanoids()) {
                        if (target == plTarget || !target.isPl() || target.cFlag == 0
                                || !canQCKKAttackPlayer(player, target)) {
                            continue;
                        }
                        if ((plTarget != null && Util.getDistance(plTarget, target) <= rangeQCKK)
                                || (mobTarget != null && Util.getDistance(target, mobTarget) <= rangeQCKK)) {
                            players.add(target);
                        }
                    }
                }
                for (Mob mob : mobs) {
                    mob.injured(player, player.nPoint.getDameAttack(true), true);
                }
                for (Player target : players) {
                    playerAttackPlayer(player, target, false, -1);
                }
                PlayerService.gI().sendInfoHpMpMoney(player);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.MAKANKOSAPPO:
                // bắn laze
                if (plTarget != null) {
                    playerAttackPlayer(player, plTarget, false, -1);
                }
                if (mobTarget != null) {
                    playerAttackMob(player, mobTarget, false, true);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                PlayerService.gI().sendInfoHpMpMoney(player);
                player.playerSkill.prepareLaze = false;
                break;
            case Skill.SOCOLA:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.SOCOLA);
                int timeSocola = SkillUtil.getTimeSocola();
                if (plTarget != null) {
                    EffectSkillService.gI().setSocola(plTarget, System.currentTimeMillis(), timeSocola);
                    Service.getInstance().Send_Caitrang(plTarget);
                    ItemTimeService.gI().sendItemTime(plTarget, 3780, timeSocola / 1000);
                }
                if (mobTarget != null) {
                    EffectSkillService.gI().sendMobAppearence(player, mobTarget, EffectSkillService.SOCOLA);
                    mobTarget.effectSkill.setSocola(System.currentTimeMillis(), timeSocola);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.DICH_CHUYEN_TUC_THOI:
                int timeChoangDCTT = SkillUtil.getTimeDCTT(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    Service.getInstance().setPos(player, plTarget.location.x, plTarget.location.y);
                    playerAttackPlayer(player, plTarget, miss, -1);
                    EffectSkillService.gI().setBlindDCTT(plTarget, System.currentTimeMillis(), timeChoangDCTT);
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.BLIND_EFFECT);
                    PlayerService.gI().sendInfoHpMpMoney(plTarget);
                    ItemTimeService.gI().sendItemTime(plTarget, 3779, timeChoangDCTT / 1000);
                }
                if (mobTarget != null) {
                    Service.getInstance().setPos(player, mobTarget.location.x, mobTarget.location.y);
                    playerAttackMob(player, mobTarget, false, false);
                    mobTarget.effectSkill.setStartBlindDCTT(System.currentTimeMillis(), timeChoangDCTT);
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.BLIND_EFFECT);
                }
                player.nPoint.isCrit100 = true;
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.THOI_MIEN:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.THOI_MIEN);
                int timeSleep = SkillUtil.getTimeThoiMien(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    EffectSkillService.gI().setThoiMien(plTarget, System.currentTimeMillis(), timeSleep);
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.SLEEP_EFFECT);
                    ItemTimeService.gI().sendItemTime(plTarget, 3782, timeSleep / 1000);
                }
                if (mobTarget != null) {
                    mobTarget.effectSkill.setThoiMien(System.currentTimeMillis(), timeSleep);
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.SLEEP_EFFECT);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.TROI:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.TROI);
                int timeHold = SkillUtil.getTimeTroi(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    EffectSkillService.gI().setAnTroi(plTarget, player, System.currentTimeMillis(), timeHold);
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.HOLD_EFFECT);
                }
                if (mobTarget != null) {
                    mobTarget.effectSkill.setTroi(player, System.currentTimeMillis(), timeHold);
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT,
                            EffectSkillService.HOLD_EFFECT);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            default:
                return false;
        }
        if (!player.isBoss) {
            player.effectSkin.lastTimeAttack = System.currentTimeMillis();
        }
        return true;
    }

    public void useSkillThaiDuong(Player player) {
        if (!canUseSelectedSkill(player, Skill.THAI_DUONG_HA_SAN)) {
            return;
        }
        int timeStun = SkillUtil.getTimeStun(player.playerSkill.skillSelect.point);
        if (player.setClothes.thienXinHang == 5) {
            timeStun *= 2;
        }
        if (player == null || player.zone == null) {
            return;
        }
        List<Mob> mobs = new ArrayList<>();
        List<Player> players = new ArrayList<>();
        if (!player.zone.map.isMapOffline) {
            List<Player> playersMap = new ArrayList<>(player.zone.getHumanoids());
            for (Player pl : playersMap) {
                if (pl != null && !player.equals(pl)) {
                    int distance = Util.getDistance(player, pl);
                    int rangeStun = SkillUtil.getRangeStun(player.playerSkill.skillSelect.point);
                    if (distance <= rangeStun && canAttackPlayer(player, pl)) {// && (!pl.playerSkill.prepareQCKK &&
                                                                               // !pl.playerSkill.prepareLaze &&
                                                                               // !pl.playerSkill.prepareTuSat)
                        if (player.isPet && ((Pet) player).master.equals(pl)) {
                            continue;
                        }
                        if (player.isBoss && pl.isBoss) {
                            continue;
                        }
                        EffectSkillService.gI().startStun(pl, System.currentTimeMillis(), timeStun);
                        players.add(pl);
                    }
                }
            }
        }
        for (Mob mob : new ArrayList<>(player.zone.mobs)) {
            if (!mob.isDie() && Util.getDistance(player, mob) <= SkillUtil.getRangeStun(player.playerSkill.skillSelect.point)) {
                mob.effectSkill.startStun(System.currentTimeMillis(), timeStun);
                mobs.add(mob);
            }
        }
        EffectSkillService.gI().sendEffectBlindThaiDuongHaSan(player, players, mobs, timeStun);
        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
    }

    public void useSkillTTNL(Player player) {
        EffectSkillService.gI().startCharge(player);
        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
    }

    public void useSkillBienKhi(Player player) {
        EffectSkillService.gI().sendEffectMonkey(player);
        EffectSkillService.gI().setIsMonkey(player);
        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
    }

    public void useSkillKhien(Player player) {
        if (player.effectSkill.anTroi) {
            Service.getInstance().sendThongBao(player, "đang bị tròi không thể sử dụng khiên năng lượng!");
            return;
        } else {
            EffectSkillService.gI().setStartShield(player);
            EffectSkillService.gI().sendEffectPlayer(player, player, EffectSkillService.TURN_ON_EFFECT,
                    EffectSkillService.SHIELD_EFFECT);
            ItemTimeService.gI().sendItemTime(player, 3784, player.effectSkill.timeShield / 1000);
            affterUseSkill(player, player.playerSkill.skillSelect.template.id);
        }
    }

    public void useSkillTuSat(Player player) {
        player.playerSkill.prepareTuSat = true;
        affterUseSkill(player, Skill.TU_SAT);
        sendPlayerPrepareBom(player, 2000);
    }

    public void handleTuSat(Player player, Skill skill) {
        if (player == null || player.zone == null || player.playerSkill == null
                || skill == null || skill.template.id != Skill.TU_SAT
                || !player.playerSkill.prepareTuSat || player.isDie()) {
            return;
        }
        player.playerSkill.prepareTuSat = false;
        int rangeBom = SkillUtil.getRangeBom(skill.point);
        rangeBom += (int) ((long) rangeBom * player.setClothes.getCadicMExplosionRangeBonus() / 100);
        int dame = player.nPoint.hpMax;
        if (player.effectSkill.isMonkey) {
            dame = (int) (dame / 2.4);
        } else {
            dame /= 2;
        }
        dame = (int) Math.min(Integer.MAX_VALUE,
                (long) dame * (100L + player.setClothes.getCadicMExplosionDamageBonus()) / 100L);
        for (Mob mob : new ArrayList<>(player.zone.mobs)) {
            if (mob != null && !mob.isDie() && Util.getDistance(player, mob) <= rangeBom) {
                mob.injured(player, dame, true);
            }
        }
        for (Player pl : new ArrayList<>(player.zone.getHumanoids())) {
            if (pl != null && !player.equals(pl) && pl.zone == player.zone && !pl.isDie()
                    && Util.getDistance(player, pl) <= rangeBom
                    && (canAttackPlayer(player, pl) || (player.isBoss && !pl.isBoss))) {
                int damage = pl.isBoss ? player.nPoint.applyChampaBossDamage(dame) : dame;
                pl.injured(player, damage, false, false);
                PlayerService.gI().sendInfoHpMpMoney(pl);
                Service.getInstance().Send_Info_NV(pl);
            }
        }
        if (!player.isDie()) {
            if (player instanceof Boss boss) {
                player.nPoint.setHp(0);
                boss.die();
            } else {
                player.setDie(null);
            }
        }
    }

    public void useSkillDeTrung(Player player) {
        EffectSkillService.gI().sendEffectUseSkill(player, Skill.DE_TRUNG);
        if (player.mobMe != null) {
            player.mobMe.mobMeDie();
        }
        player.mobMe = new MobMe(player);
        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
    }

    public void useSkillHuytSao(Player player) {
        int tileHP = SkillUtil.getPercentHPHuytSao(player.playerSkill.skillSelect.point);
        if (player.zone != null) {
            if (!player.zone.map.isMapOffline) {
                List<Player> playersMap = new ArrayList<>(player.zone.getHumanoids());
                for (Player pl : playersMap) {
                    if (pl != null && !pl.isDie() && !pl.isBoss && pl.gender != ConstPlayer.NAMEC
                            && player.cFlag == pl.cFlag) {
                        int previousHp = pl.nPoint.hp;
                        int previousMaxHp = pl.nPoint.hpMax;
                        EffectSkillService.gI().setStartHuytSao(pl, tileHP);
                        EffectSkillService.gI().sendEffectPlayer(pl, pl, EffectSkillService.TURN_ON_EFFECT,
                                EffectSkillService.HUYT_SAO_EFFECT);
                        pl.nPoint.calPoint();
                        pl.nPoint.setHp((long) previousHp * pl.nPoint.hpMax / Math.max(1, previousMaxHp));
                        Service.getInstance().point(pl);
                        Service.getInstance().Send_Info_NV(pl);
                        ItemTimeService.gI().sendItemTime(pl, 3781, 30);
                        PlayerService.gI().sendInfoHpMp(pl);
                    }

                }
            } else {
                int previousHp = player.nPoint.hp;
                int previousMaxHp = player.nPoint.hpMax;
                EffectSkillService.gI().setStartHuytSao(player, tileHP);
                EffectSkillService.gI().sendEffectPlayer(player, player, EffectSkillService.TURN_ON_EFFECT,
                        EffectSkillService.HUYT_SAO_EFFECT);
                player.nPoint.calPoint();
                player.nPoint.setHp((long) previousHp * player.nPoint.hpMax / Math.max(1, previousMaxHp));
                Service.getInstance().point(player);
                Service.getInstance().Send_Info_NV(player);
                ItemTimeService.gI().sendItemTime(player, 3781, 30);
                PlayerService.gI().sendInfoHpMp(player);
            }
        }
        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
    }

    private void useSkillAlone(Player player) {
        List<Mob> mobs;
        List<Player> players;
        switch (player.playerSkill.skillSelect.template.id) {
            case Skill.BIEN_HINH: {
                if (player.effectSkill.levelBienHinh < player.playerSkill.skillSelect.point) {
                    EffectSkillService.gI().sendEffectbienhinh(player);
                    EffectSkillService.gI().setBienHinh(player);
                    EffectSkillService.gI().sendEffectbienhinh(player);
                    Service.getInstance().Send_Caitrang(player);
                    Service.getInstance().point(player);
                    player.nPoint.setFullHpMp();
                    PlayerService.gI().sendInfoHpMp(player);
                    RadaService.getInstance().setIDAuraEff(player, player.getAura());
                    // ICON Ở GÓC TD / NM/XD
                    // ItemTimeService.gI().sendItemTime(player, player.gender == 0 ? 30011 :
                    // player.gender == 1 ? 30011 : 30011, player.effectSkill.timeBienHinh / 1000);
                    ItemTimeService.gI().sendItemTimeBienHinh(player, player.effectSkill.levelBienHinh);

                    affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                }
                break;
            }
        }
    }

    private boolean useSkillBuffToPlayer(Player player, Player plTarget) {
        switch (player.playerSkill.skillSelect.template.id) {
            case Skill.TRI_THUONG -> {
                List<Player> players = new ArrayList();
                int percentTriThuong = SkillUtil.getPercentTriThuong(player.playerSkill.skillSelect.point);
                if (canHsPlayer(player, plTarget)) {
                    players.add(plTarget);
                    List<Player> playersMap = player.zone.getNotBosses();
                    for (Player pl : playersMap) {
                        if (!pl.equals(plTarget)) {
                            if (canHsPlayer(player, pl) && Util.getDistance(player, pl) <= 300) {
                                players.add(pl);
                            }
                        }
                    }
                    // playerAttackPlayer(player, plTarget, false);
                    for (Player pl : players) {
                        boolean isDie = pl.isDie();
                        int hpHoi = (int) Math.min(Integer.MAX_VALUE,
                                (long) pl.nPoint.hpMax * percentTriThuong / 100L);
                        int mpHoi = (int) Math.min(Integer.MAX_VALUE,
                                (long) pl.nPoint.mpMax * percentTriThuong / 100L);
                        pl.nPoint.addHp(hpHoi);
                        pl.nPoint.addMp(mpHoi);
                        if (isDie) {
                            Service.getInstance().hsChar(pl, hpHoi, mpHoi);
                            PlayerService.gI().sendInfoHpMp(pl);
                        } else {
                            Service.getInstance().Send_Info_NV(pl);
                            PlayerService.gI().sendInfoHpMp(pl);
                        }
                    }
                    int hpHoiMe = (int) Math.min(Integer.MAX_VALUE,
                            (long) player.nPoint.hp * percentTriThuong / 100L);
                    player.nPoint.addHp(hpHoiMe);
                    PlayerService.gI().sendInfoHp(player);
                    affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                    return true;
                }

            }
        }
        return false;
    }

    private void phanSatThuong(Player plAtt, Player plTarget, int dame) {
        int percentPST = plTarget.nPoint.tlPST;
        if (percentPST > 0 && dame > 0 && !plAtt.isDie()) {
            int damePST = (int) Math.min(Integer.MAX_VALUE, (long) dame * percentPST / 100);
            if (damePST <= 0) {
                return;
            }
            Message msg;
            try {
                msg = new Message(56);
                msg.writer().writeInt((int) plAtt.id);
                if (damePST >= plAtt.nPoint.hp) {
                    damePST = plAtt.nPoint.hp - 1;
                }
                damePST = plAtt.injured(null, damePST, true, false);
                msg.writer().writeInt(plAtt.nPoint.hp);
                msg.writer().writeInt(damePST);
                msg.writer().writeBoolean(false);
                msg.writer().writeByte(36);
                Service.getInstance().sendMessAllPlayerInMap(plAtt, msg);
                msg.cleanup();
            } catch (IOException e) {
                Log.error(SkillService.class, e);
            }
        }
    }

    public void havePlayerAttack(Player plGetHit, boolean isCrit, int dame, int type) {
        try {
            Message msg = new Message(56);
            msg.writer().writeInt((int) plGetHit.id);
            msg.writer().writeInt(plGetHit.nPoint.hp);
            msg.writer().writeInt(dame);
            msg.writer().writeBoolean(isCrit);
            msg.writer().writeByte(type);
            Service.getInstance().sendMessAllPlayerInMap(plGetHit, msg);
            msg.cleanup();
        } catch (IOException e) {
            Log.error(SkillService.class, e);
        }
    }

    private void hutHPMP(Player player, int dame, boolean attackMob) {
        int tiLeHutHp = player.nPoint.getTileHutHp(attackMob);
        int tiLeHutMp = player.nPoint.getTiLeHutMp();
        int hpHoi = (int) Math.min(Integer.MAX_VALUE, (long) dame * tiLeHutHp / 100L);
        int mpHoi = (int) Math.min(Integer.MAX_VALUE, (long) dame * tiLeHutMp / 100L);
        if (hpHoi > 0 || mpHoi > 0) {
            PlayerService.gI().hoiPhuc(player, hpHoi, mpHoi);
        }
    }

    private void playerAttackPlayer(Player plAtt, Player plInjure, boolean miss, int damage) {
        playerAttackPlayer(plAtt, plInjure, miss, damage, plAtt.playerSkill.skillSelect);
    }

    private void playerAttackPlayer(Player plAtt, Player plInjure, boolean miss, int damage, Skill attackSkill) {
        if (plInjure.effectSkill.anTroi) {
            plAtt.nPoint.isCrit100 = true;
        }
        int attackDamage = miss ? 0 : damage != -1 ? damage : plAtt.nPoint.getDameAttack(false, plInjure);
        if (plInjure.isBoss && attackDamage > 0) {
            attackDamage = plAtt.nPoint.applyChampaBossDamage(attackDamage);
        }
        boolean shieldedBeforeHit = plInjure.effectSkill != null && plInjure.effectSkill.isShielding;
        int hpBefore = plInjure.nPoint.hp;
        int hpMaxBefore = plInjure.nPoint.hpMax;
        int dameHit = attackDamage > 0 ? plInjure.injured(plAtt, attackDamage, false, false) : 0;
        // Some boss overrides report requested damage rather than remaining HP.
        dameHit = Math.max(0, Math.min(hpBefore, dameHit));
        int pstDamage = dameHit;
        if (shieldedBeforeHit && dameHit > 0 && attackDamage > dameHit) {
            int rawIncoming = plInjure.isBoss ? attackDamage / 2 : attackDamage;
            int preShieldDamage = plInjure.nPoint.subDameInjureWithDeff(rawIncoming, plAtt);
            if (plInjure.nPoint.tlGiamst > 0) {
                preShieldDamage -= plInjure.nPoint.calPercent(preShieldDamage, Math.min(100, plInjure.nPoint.tlGiamst));
            }
            pstDamage = Math.max(dameHit, Math.min(Math.max(hpBefore, hpMaxBefore), preShieldDamage));
        }
        phanSatThuong(plAtt, plInjure, pstDamage);
        hutHPMP(plAtt, dameHit, false);
        Message msg;
        try {
            msg = new Message(-60);
            msg.writer().writeInt((int) plAtt.id); // id pem
            msg.writer().writeByte(attackSkill.skillId); // skill pem
            msg.writer().writeByte(1); // số người pem
            msg.writer().writeInt((int) plInjure.id); // id ăn pem
            byte typeSkill = SkillUtil.getTyleSkillAttack(attackSkill);
            msg.writer().writeByte(typeSkill == 2 ? 0 : 1); // read continue
            msg.writer().writeByte(typeSkill); // type skill
            msg.writer().writeInt(dameHit); // dame ăn
            msg.writer().writeBoolean(plInjure.isDie()); // is die
            msg.writer().writeBoolean(plAtt.nPoint.isCrit); // crit
            if (typeSkill != 1) {
                Service.getInstance().sendMessAllPlayerInMap(plAtt, msg);
                msg.cleanup();
            } else {
                plInjure.sendMessage(msg);
                msg.cleanup();
                msg = new Message(-60);
                msg.writer().writeInt((int) plAtt.id); // id pem
                msg.writer().writeByte(attackSkill.skillId); // skill pem
                msg.writer().writeByte(1); // số người pem
                msg.writer().writeInt((int) plInjure.id); // id ăn pem
                msg.writer().writeByte(typeSkill == 2 ? 0 : 1); // read continue
                msg.writer().writeByte(0); // type skill
                msg.writer().writeInt(dameHit); // dame ăn
                msg.writer().writeBoolean(plInjure.isDie()); // is die
                msg.writer().writeBoolean(plAtt.nPoint.isCrit); // crit
                Service.getInstance().sendMessAnotherNotMeInMap(plInjure, msg);
                msg.cleanup();
            }
            Service.getInstance().addSMTN(plInjure, (byte) 2, 1, false);
        } catch (IOException e) {
            Log.error(SkillService.class, e);
        }
    }

    private void playerAttackMob(Player plAtt, Mob mob, boolean miss, boolean dieWhenHpFull) {
        if (!mob.isDie()) {
            if (plAtt.effectSkin.isVoHinh) {
                plAtt.effectSkin.isVoHinh = false;
            }
            int dameHit = plAtt.nPoint.getDameAttack(true);
            if (plAtt.charms.tdBatTu > System.currentTimeMillis() && plAtt.nPoint.hp == 1) {
                dameHit = 0;
            }
            if (plAtt.charms.tdManhMe > System.currentTimeMillis()) {
                dameHit = (int) Math.min(Integer.MAX_VALUE, (long) dameHit * 250L / 100L);
            }
            if (miss) {
                dameHit = 0;
            }
            int actualDamage = mob.injuredAndGetDamage(plAtt, dameHit, dieWhenHpFull);
            hutHPMP(plAtt, actualDamage, true);
            sendPlayerAttackMob(plAtt, mob);
        }
    }

    public void sendPlayerPrepareSkill(Player player, int affterMiliseconds) {
        Message msg;
        try {
            msg = new Message(-45);
            msg.writer().writeByte(4);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(player.playerSkill.skillSelect.skillId);
            msg.writer().writeShort(affterMiliseconds);
            Service.getInstance().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendPlayerPrepareBom(Player player, int affterMiliseconds) {
        Message msg;
        try {
            msg = new Message(-45);
            msg.writer().writeByte(7);
            msg.writer().writeInt((int) player.id);
            // msg.writer().writeShort(player.playerSkill.skillSelect.skillId);
            msg.writer().writeShort(104);
            msg.writer().writeShort(affterMiliseconds);
            Service.getInstance().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public boolean canUseSkillWithMana(Player player) {
        if (player.playerSkill.skillSelect != null) {
            if (player.playerSkill.skillSelect.template.id == Skill.KAIOKEN) {
                int hpUse = getKaiokenHpCost(player);
                if (player.nPoint.hp <= hpUse) {
                    return false;
                }
            }
            switch (player.playerSkill.skillSelect.template.manaUseType) {
                case 0 -> {
                    return player.nPoint.mp >= getManaCostAfterSet(player,
                            player.playerSkill.skillSelect.manaUse);
                }
                case 1 -> {
                    long mpUse = (long) player.nPoint.mpMax * player.playerSkill.skillSelect.manaUse / 100;
                    mpUse = getManaCostAfterSet(player, mpUse);
                    return player.nPoint.mp >= mpUse;
                }
                case 2 -> {
                    return player.nPoint.mp > 0;
                }
                default -> {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    public boolean canUseSkillWithCooldown(Player player) {
        return Util.canDoWithTime(player.playerSkill.skillSelect.lastTimeUseThisSkill,
                player.playerSkill.skillSelect.coolDown);
    }

    public boolean canUseSelectedSkill(Player player, int skillId) {
        if (player == null || player.zone == null || player.isDie()
                || player.playerSkill == null || player.playerSkill.skillSelect == null
                || player.playerSkill.skillSelect.template == null
                || player.playerSkill.skillSelect.template.id != skillId
                || !player.playerSkill.skills.contains(player.playerSkill.skillSelect)
                || player.playerSkill.skillSelect.skillId == -1
                || (skillId == Skill.TU_SAT && player.playerSkill.prepareTuSat)) {
            return false;
        }
        if (player.effectSkill.isMafuba || (player.effectSkill.isHaveEffectSkill() && skillId != Skill.TU_SAT)) {
            return false;
        }
        return canUseSkillWithMana(player) && canUseSkillWithCooldown(player);
    }

    public void affterUseSkill(Player player, int skillId) {
        Intrinsic intrinsic = player.playerIntrinsic.intrinsic;
        switch (skillId) {
            case Skill.DICH_CHUYEN_TUC_THOI -> {
                if (intrinsic.id == 6) {
                    player.nPoint.dameAfter = intrinsic.param1;
                }
            }
            case Skill.THOI_MIEN -> {
                if (intrinsic.id == 7) {
                    player.nPoint.dameAfter = intrinsic.param1;
                }
            }
            case Skill.SOCOLA -> {
                if (intrinsic.id == 14) {
                    player.nPoint.dameAfter = intrinsic.param1;
                }
            }
            case Skill.TROI -> {
                if (intrinsic.id == 22) {
                    player.nPoint.dameAfter = intrinsic.param1;
                }
            }
        }
        setMpAffterUseSkill(player);
        setLastTimeUseSkill(player, skillId);
        if (skillId == Skill.KAMEJOKO || skillId == Skill.MASENKO || skillId == Skill.ANTOMIC)
            player.playerTask.addAchievementProgress(ConstAchive.NOI_CONG_CAO_CUONG, 1);
        if (skillId != Skill.DRAGON && skillId != Skill.DEMON && skillId != Skill.GALICK
                && skillId != Skill.KAMEJOKO && skillId != Skill.MASENKO && skillId != Skill.ANTOMIC && skillId != Skill.LIEN_HOAN)
            player.playerTask.addAchievementProgress(ConstAchive.KY_NANG_THANH_THAO, 1);
    }

    private void setMpAffterUseSkill(Player player) {
        if (player.playerSkill.skillSelect != null) {
            switch (player.playerSkill.skillSelect.template.manaUseType) {
                case 0 -> {
                    long mpUse = getManaCostAfterSet(player, player.playerSkill.skillSelect.manaUse);
                    if (player.nPoint.mp >= mpUse) {
                        player.nPoint.setMp(player.nPoint.mp - mpUse);
                    }
                }
                case 1 -> {
                    long mpUse = (long) player.nPoint.mpMax * player.playerSkill.skillSelect.manaUse / 100;
                    mpUse = getManaCostAfterSet(player, mpUse);
                    if (player.nPoint.mp >= mpUse) {
                        player.nPoint.setMp(player.nPoint.mp - mpUse);
                    }
                }
                case 2 -> {
                    int reduction = player.playerSkill.skillSelect.template.id == Skill.KAIOKEN
                            ? player.setClothes.getKaiokenCostReduction() : 0;
                    player.nPoint.setMp(reduction > 0
                            ? (long) player.nPoint.mp * reduction / 100
                            : 0);
                }
            }
            PlayerService.gI().sendInfoHpMpMoney(player);
        }
    }

    private long getManaCostAfterSet(Player player, long manaCost) {
        if (player.playerSkill.skillSelect.template.id != Skill.KAIOKEN) {
            return manaCost;
        }
        int reduction = player.setClothes.getKaiokenCostReduction();
        return manaCost * (100 - reduction) / 100;
    }

    private int getKaiokenHpCost(Player player) {
        int reduction = player.setClothes.getKaiokenCostReduction();
        return (int) ((long) player.nPoint.hpMax * 10 * (100 - reduction) / 10000);
    }

    private void setLastTimeUseSkill(Player player, int skillId) {
        Intrinsic intrinsic = player.playerIntrinsic.intrinsic;
        int subTimeParam = 0;
        switch (skillId) {
            case Skill.TRI_THUONG -> {
                if (intrinsic.id == 10) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.THAI_DUONG_HA_SAN -> {
                if (intrinsic.id == 3) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.QUA_CAU_KENH_KHI -> {
                if (intrinsic.id == 4) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.KHIEN_NANG_LUONG -> {
                if (intrinsic.id == 5 || intrinsic.id == 15 || intrinsic.id == 20) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.MAKANKOSAPPO -> {
                if (intrinsic.id == 11) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.MASENKO -> {
                subTimeParam = player.setClothes.getNailMasenkoCooldownReduction();
            }
            case Skill.DE_TRUNG -> {
                if (intrinsic.id == 12) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.TU_SAT -> {
                if (intrinsic.id == 19) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.HUYT_SAO -> {
                if (intrinsic.id == 21) {
                    subTimeParam = intrinsic.param1;
                }
            }
            case Skill.BIEN_HINH -> {
                subTimeParam = 1;
            }
        }
        int coolDown = player.playerSkill.skillSelect.coolDown;
        long time = (long) coolDown * Math.max(0, Math.min(100, subTimeParam)) / 100;
        player.playerSkill.skillSelect.lastTimeUseThisSkill = System.currentTimeMillis() - time;
        if (subTimeParam != 0) {
            Service.getInstance().sendTimeSkill(player);
        }
    }

    private boolean canHsPlayer(Player player, Player plTarget) {
        if (plTarget == null) {
            return false;
        }
        if (plTarget.isBoss) {
            return false;
        }
        if (plTarget.typePk == ConstPlayer.PK_ALL) {
            return false;
        }
        if (plTarget.typePk == ConstPlayer.PK_PVP) {
            return false;
        }
        if (player.cFlag != 0) {
            if (plTarget.cFlag != 0 && plTarget.cFlag != player.cFlag) {
                return false;
            }
        } else if (plTarget.cFlag != 0) {
            return false;
        }
        return player.zone != null && plTarget.zone == player.zone
                && Util.getDistance(player, plTarget) <= 300;
    }

    public boolean canAttackPlayer(Player pl1, Player pl2) {
        if (pl1 == null || pl2 == null || pl1 == pl2 || pl1.zone == null || pl1.zone != pl2.zone
                || (pl1 instanceof Pet pet && pet.master == pl2)
                || (pl2 instanceof Pet pet && pet.master == pl1)) {
            return false;
        }
        if (!pl1.isDie() && !pl2.isDie()) {
            if (pl1.typePk > 0 || pl2.typePk > 0) {
                return true;
            }
            if ((pl1.cFlag != 0 && pl2.cFlag != 0)
                    && (pl1.cFlag == 8 || pl2.cFlag == 8 || pl1.cFlag != pl2.cFlag)) {
                return true;
            }
            PVP pvp = PVPServcice.gI().findPvp(pl1);
            if (pvp != null) {
                if ((pvp.player1.equals(pl1) && pvp.player2.equals(pl2)
                        || (pvp.player1.equals(pl2) && pvp.player2.equals(pl1)))) {
                    return true;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    private boolean canQCKKAttackPlayer(Player caster, Player target) {
        return target != null && !caster.equals(target) && caster.zone != null && caster.zone == target.zone
                && !(caster instanceof Pet pet && pet.master == target)
                && !(target instanceof Pet pet && pet.master == caster) && !caster.isDie() && !target.isDie()
                && (target.cFlag == 8 || canAttackPlayer(caster, target));
    }

    private void sendPlayerAttackMob(Player plAtt, Mob mob) {
        Message msg;
        try {
            msg = new Message(54);
            msg.writer().writeInt((int) plAtt.id);
            msg.writer().writeByte(plAtt.playerSkill.skillSelect.skillId);
            msg.writer().writeByte(mob.id);
            Service.getInstance().sendMessAllPlayerInMap(plAtt, msg);
            msg.cleanup();

        } catch (IOException e) {

        }
    }

    // public void selectSkill(Player player, int skillId) {
    // Skill skillBefore = player.playerSkill.skillSelect;
    // for (Skill skill : player.playerSkill.skills) {
    // if (skill.skillId != -1 && skill.template.id == skillId) {
    // player.playerSkill.skillSelect = skill;
    // switch (skillBefore.template.id) {
    // case Skill.DRAGON, Skill.KAMEJOKO, Skill.DEMON, Skill.MASENKO,
    // Skill.LIEN_HOAN, Skill.GALICK, Skill.ANTOMIC -> {
    // switch (skill.template.id) {
    // case Skill.KAMEJOKO, Skill.DRAGON, Skill.DEMON, Skill.MASENKO,
    // Skill.LIEN_HOAN, Skill.GALICK, Skill.ANTOMIC -> {
    // }
    // }
    // }
    // }
    // break;
    // }
    // }
    // }
    public void selectSkill(Player player, int skillId) {
        for (Skill skill : player.playerSkill.skills) {
            if (skill.skillId != -1 && skill.template.id == skillId) {
                player.playerSkill.skillSelect = skill;
                break;
            }
        }
    }

    public void useSKillNotFocus(Player player, short skillID, short xPlayer, short yPlayer, byte dir, short x,
            short y) {
        try {
            if ((skillID != Skill.SUPER_KAME && skillID != Skill.SUPER_ANTOMIC && skillID != Skill.MAFUBA)
                    || player.zone == null || player.isDie()) {
                return;
            }
            Skill selectedSkill = player.playerSkill.getSkillbyId(skillID);
            if (!(selectedSkill instanceof SkillNotFocus skill)) {
                return;
            }
            player.playerSkill.skillSelect = skill;
            if (canUseSelectedSkill(player, skillID)) {
                if (player.location.x != xPlayer || player.location.y != yPlayer) {
                    return;
                }
                Zone castZone = player.zone;
                int skillRange = skill.getRange();
                int skillHeight = skill.dy;
                int range = xPlayer + (dir == 1 ? skillRange : -skillRange);
                sendEffStartSkillNotFocus(player, skillID, dir, skill.getTimePre(), (byte) player.isFly);
                affterUseSkill(player, skillID);
                if (skillID != Skill.MAFUBA) {
                    Util.setTimeout(() -> {
                        if (player.zone != castZone || player.isDie()) {
                            return;
                        }
                        long currentTime = System.currentTimeMillis();
                        skill.setTime(currentTime + skill.getTimeDame());
                        int period = skill.getTimeDame() / 15;
                        int count = 1;
                        sendEffEndUseSkillNotFocus(player, skillID, range, skill.getTimeDame(), 50, null);
                        while (!player.isDie() && player.zone == castZone
                                && currentTime < skill.getTime() && count <= 15) {
                            currentTime = System.currentTimeMillis();
                            int baseDamage = player.nPoint.getDameAttackSkillNotFocus(skill);
                            int hitMultiplier = count == 15 ? 2 : 1;
                            int dameAttack = (int) Math.min(Integer.MAX_VALUE,
                                    (long) baseDamage * hitMultiplier);
                            count++;
                            for (Mob mob : castZone.mobs) {
                                if (Math.abs(yPlayer - mob.location.y) <= skillHeight) {
                                    if (dir == 1) {// phải
                                        if (mob.location.x >= xPlayer
                                                && mob.location.x - xPlayer <= skillRange) {
                                            mob.injured(player, dameAttack, false);
                                        }
                                    } else {// trái
                                        if (mob.location.x <= xPlayer
                                                && xPlayer - mob.location.x <= skillRange) {
                                            mob.injured(player, dameAttack, false);
                                        }
                                    }
                                }
                            }

                            for (Player p : castZone.getHumanoids()) {
                                if (canAttackPlayer(player, p) && !p.equals(player)) {
                                    if (Math.abs(yPlayer - p.location.y) <= skillHeight) {
                                        if (dir == 1) {// phải
                                            if (p.location.x >= xPlayer
                                                    && p.location.x - xPlayer <= skillRange) {
                                                int targetDamage = (int)Math.min(Integer.MAX_VALUE,
                                                        (long)player.nPoint.getDameAttackSkillNotFocus(skill, p) * hitMultiplier);
                                                playerAttackPlayer(player, p, false, targetDamage, skill);
                                            }
                                        } else {// trái
                                            if (p.location.x <= xPlayer
                                                    && xPlayer - p.location.x <= skillRange) {
                                                int targetDamage = (int)Math.min(Integer.MAX_VALUE,
                                                        (long)player.nPoint.getDameAttackSkillNotFocus(skill, p) * hitMultiplier);
                                                playerAttackPlayer(player, p, false, targetDamage, skill);
                                            }
                                        }
                                    }
                                }
                            }
                            try {
                                TimeUnit.MILLISECONDS.sleep(period);
                            } catch (InterruptedException e) {
                            }
                        }
                    }, skill.getTimePre(), "Special Skill");
                } else {
                    Util.runThread(() -> {
                        try {
                            List<Object> list = new ArrayList<>();
                            TimeUnit.MILLISECONDS.sleep(skill.getTimePre());
                            if (player.zone != castZone || player.isDie()) {
                                return;
                            }
                            int point = skill.point;
                            int distanceX = player.location.x + 50 * dir;
                            List<Mob> mobs = castZone.mobs
                                    .stream()
                                    .filter(m -> !m.isDie() && Util.getDistance(distanceX, player.location.y,
                                            m.location.x, m.location.y) <= 100 + 15 * point)
                                    .sorted(Comparator.comparingInt(m -> Math.abs(distanceX - m.location.x)))
                                    .toList();
                            for (Mob mob : mobs) {
                                if (list.stream().filter(obj -> obj instanceof Mob).count() < skill.point) {
                                    list.add(mob);
                                }
                            }
                            List<Player> pls = castZone.getHumanoids()
                                    .stream()
                                    .filter(m -> !m.equals(player) && !m.isDie() && canAttackPlayer(player, m)
                                            && Util.getDistance(distanceX, player.location.y, m.location.x,
                                                    m.location.y) <= 100 + 15 * point)
                                    .sorted(Comparator.comparingInt(m -> Math.abs(distanceX - m.location.x)))
                                    .toList();
                            for (Player pl : pls) {
                                if (list.stream().filter(obj -> obj instanceof Player).count() < skill.point) {
                                    list.add(pl);
                                }
                            }
                            sendEffEndUseSkillNotFocus(player, skillID, distanceX, skill.getTimeDame(),
                                    100 + 15 * skill.point, list);
                            TimeUnit.MILLISECONDS.sleep(skill.getTimeDame());
                            if (player.zone != castZone || player.isDie()) {
                                return;
                            }
                            for (Object obj : list) {
                                if (obj instanceof Mob mob) {
                                    if (mob.isDie()) {
                                        continue;
                                    }
                                    mob.effectSkill.setMafuba(System.currentTimeMillis(), SkillUtil.getTimeMafuba(),
                                            skill.point, player);
                                    EffectSkillService.gI().sendMobAppearence(player, mob,
                                            point < 3 ? EffectSkillService.BINH_MAFUBA
                                                    : point <= 5 ? EffectSkillService.BINH_MAFUBA + 9
                                                            : EffectSkillService.BINH_MAFUBA - 9);
                                }
                                if (obj instanceof Player pl) {
                                    if (pl.zone != castZone || !canAttackPlayer(player, pl)) {
                                        continue;
                                    }
                                    EffectSkillService.gI().setMafuba(pl, System.currentTimeMillis(),
                                            SkillUtil.getTimeMafuba(), player, point);
                                    Service.getInstance().Send_Caitrang(pl);
                                    ItemTimeService.gI().sendItemTime(pl,
                                            point < 3 ? 11236 : point <= 5 ? 11235 : 11237,
                                            SkillUtil.getTimeMafuba() / 1000);
                                }
                            }
                        } catch (InterruptedException e) {
                        }
                    }, "Thread mafuba");
                }
            }
        } catch (Exception e) {
            Log.error(SkillService.class, e);
        }
    }

    private void sendEffStartSkillNotFocus(Player player, short skillID, byte dir, int timePre, byte isFly) {
        byte gender = player.gender;
        try {
            // System.out.println("Send effect");
            Message m = new Message(-45);
            DataOutputStream ds = m.writer();
            ds.writeByte(20);
            ds.writeInt((int) player.id);// player id
            ds.writeShort(skillID);// skillId
            byte typeFrame = (byte) (skillID == Skill.SUPER_KAME ? 1 : skillID == Skill.MAFUBA ? 3 : 2);
            ds.writeByte(typeFrame);// typeFrame
            ds.writeByte(dir);// huong nhin
            ds.writeShort(timePre);// time su dung
            ds.writeByte(isFly);// isfly
            // ds.writeByte(3);//typepaint
            if (!player.isPet && player.inventory.itemsBody.size() > 7
                    && player.inventory.itemsBody.get(7).isNotNullItem()) {
                for (int b = 1; b < player.inventory.itemsBody.get(7).itemOptions.size(); b++) {
                    if (player.inventory.itemsBody.get(7).itemOptions.get(b).optionTemplate.id == 231) {
                        player.inventory.itemsBody.get(7).itemOptions.get(b).param -= 1;
                        InventoryService.gI().sendItemBody(player);
                    }
                }
                if ((gender == 0 & player.inventory.itemsBody.get(7).template.behaviorId() == 1285)
                        || (gender == 1 & player.inventory.itemsBody.get(7).template.behaviorId() == 1287)
                        || (gender == 2 & player.inventory.itemsBody.get(7).template.behaviorId() == 1289)) {
                    ds.writeByte(2);// typepaint
                } else {
                    ds.writeByte(3);// typepaint
                }
            } else {
                ds.writeByte(1);// typepaint
            }
            ds.writeByte(0);// typeItem
            ds.flush();
            Service.getInstance().sendMessAllPlayerInMap(player.zone, m);
            m.cleanup();
        } catch (IOException e) {
        }
    }

    private void sendEffEndUseSkillNotFocus(Player player, short skillID, int x, int time, int range,
            List<Object> hits) {
        Message m = new Message(-45);
        DataOutputStream ds = m.writer();
        byte gender = player.gender;
        try {
            ds.writeByte(21);
            ds.writeInt((int) player.id);
            ds.writeShort(skillID);
            ds.writeShort(x);
            ds.writeShort(player.location.y);
            ds.writeShort(time);
            ds.writeShort(range);
            if (!player.isPet && player.inventory.itemsBody.size() > 7
                    && player.inventory.itemsBody.get(7).isNotNullItem()) {
                for (int a = 1; a < player.inventory.itemsBody.get(7).itemOptions.size(); a++) {
                    if (player.inventory.itemsBody.get(7).itemOptions.get(a).optionTemplate.id == 231) {
                        player.inventory.itemsBody.get(7).itemOptions.get(a).param -= 1;
                        InventoryService.gI().sendItemBody(player);
                    }
                }
                if ((gender == 0 & player.inventory.itemsBody.get(7).template.behaviorId() == 1285)
                        || (gender == 1 & player.inventory.itemsBody.get(7).template.behaviorId() == 1287)
                        || (gender == 2 & player.inventory.itemsBody.get(7).template.behaviorId() == 1289)) {
                    ds.writeByte(2);// typepaint
                } else {
                    ds.writeByte(3);// typepaint
                }
            } else {
                ds.writeByte(1);// typepaint
            }
            if (skillID == 26) {
                ds.writeByte(hits.size());
                for (Object obj : hits) {
                    if (obj instanceof Mob mob) {
                        ds.writeByte(0);
                        ds.writeByte(mob.id);
                    }
                    if (obj instanceof Player pl) {
                        ds.writeByte(1);
                        ds.writeInt((int) pl.id);
                    }
                }
            } else {
                ds.writeByte(0);
            }
            ds.writeByte(0);// type item
            ds.flush();
            Service.getInstance().sendMessAllPlayerInMap(player.zone, m);
            m.cleanup();
        } catch (IOException e) {
        }
    }

    public void useMakankosappo(Player player) {
        if (!canUseSkillWithCooldown(player)) {
            return;
        }
        player.playerSkill.prepareLaze = true;
        PlayerService.gI().hoiPhuc(player, 0, (int) (player.nPoint.mpMax / 2.5));
        sendPlayerPrepareSkill(player, 3000);
        Util.setTimeout(() -> {
            useSkill(player, ((Boss) player).plAttack, null, null);
        }, 3000, "Thread boss Use Skill Manakosappo");

    }

}
