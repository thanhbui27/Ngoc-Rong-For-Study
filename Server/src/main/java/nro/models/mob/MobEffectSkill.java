package nro.models.mob;

import java.io.IOException;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.services.Service;
import nro.utils.Util;

public class MobEffectSkill {

    private final Mob mob;
    private int pointMafuba;
    private Player plUseMafuba;

    public MobEffectSkill(Mob mob) {
        this.mob = mob;
    }

    public long lastTimeStun;
    public int timeStun;
    public boolean isStun;

    public boolean isMafuba;
    public long lastTimeMafuba;
    public int timeMafuba;

    public void update() {
        if (isStun && (Util.canDoWithTime(lastTimeStun, timeStun))) {
            removeStun();
        }
        if (isThoiMien && (Util.canDoWithTime(lastTimeThoiMien, timeThoiMien))) {
            removeThoiMien();
        }
        if (isBlindDCTT && (Util.canDoWithTime(lastTimeBlindDCTT, timeBlindDCTT))) {
            removeBlindDCTT();
        }
        if (isSocola && (Util.canDoWithTime(lastTimeSocola, timeSocola))) {
            removeSocola();
        }
        if (isAnTroi && (Util.canDoWithTime(lastTimeAnTroi, timeAnTroi) || mob.isDie()
                || plTroi != null && (plTroi.isDie() || plTroi.zone != mob.zone))) {
            removeAnTroi();
        }
        if (isMafuba && (Util.canDoWithTime(lastTimeMafuba, timeMafuba))) {
            removeMafuba();
        }
        handleDmgEffectSkill();
    }
    private long lastTimeBurn;

    private void handleDmgEffectSkill() {
        if (isMafuba && Util.canDoWithTime(lastTimeBurn, 1000) && !mob.isDie()) {
            lastTimeBurn = System.currentTimeMillis();
            if (plUseMafuba == null || plUseMafuba.nPoint == null || plUseMafuba.isDie()
                    || mob.zone == null || plUseMafuba.zone != mob.zone) {
                removeMafuba();
                return;
            }
            int damage = (int) Math.min(Integer.MAX_VALUE,
                    Math.max(0L, (long) plUseMafuba.nPoint.hpMax / 10L));
            this.mob.injured(plUseMafuba, damage, false);
        }
    }

    public boolean isHaveEffectSkill() {
        return isAnTroi || isBlindDCTT || isStun || isThoiMien || isMafuba;
    }

    public void startStun(long lastTimeStartBlind, int timeBlind) {
        this.lastTimeStun = lastTimeStartBlind;
        this.timeStun = timeBlind;
        isStun = true;
    }

    private void removeStun() {
        isStun = false;
        Message msg;
        try {
            msg = new Message(-124);
            msg.writer().writeByte(0);
            msg.writer().writeByte(1);
            msg.writer().writeByte(40);
            msg.writer().writeByte(mob.id);
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }
    public boolean isThoiMien;
    public long lastTimeThoiMien;
    public int timeThoiMien;

    public void setThoiMien(long lastTimeThoiMien, int timeThoiMien) {
        this.isThoiMien = true;
        this.lastTimeThoiMien = lastTimeThoiMien;
        this.timeThoiMien = timeThoiMien;
    }

    public void removeThoiMien() {
        this.isThoiMien = false;
        Message msg;
        try {
            msg = new Message(-124);
            msg.writer().writeByte(0); //b5
            msg.writer().writeByte(1); //b6
            msg.writer().writeByte(41); //num6
            msg.writer().writeByte(mob.id); //b7
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public boolean isBlindDCTT;
    public long lastTimeBlindDCTT;
    public int timeBlindDCTT;

    public void setStartBlindDCTT(long lastTimeBlindDCTT, int timeBlindDCTT) {
        this.isBlindDCTT = true;
        this.lastTimeBlindDCTT = lastTimeBlindDCTT;
        this.timeBlindDCTT = timeBlindDCTT;
    }

    public void removeBlindDCTT() {
        this.isBlindDCTT = false;
        Message msg;
        try {
            msg = new Message(-124);
            msg.writer().writeByte(0);
            msg.writer().writeByte(1);
            msg.writer().writeByte(40);
            msg.writer().writeByte(mob.id);
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public boolean isAnTroi;
    public long lastTimeAnTroi;
    public int timeAnTroi;
    public Player plTroi;

    public void setTroi(Player caster, long lastTimeAnTroi, int timeAnTroi) {
        if (isAnTroi) removeAnTroi();
        this.lastTimeAnTroi = lastTimeAnTroi;
        this.timeAnTroi = timeAnTroi;
        this.isAnTroi = true;
        this.plTroi = caster;
        caster.effectSkill.mobAnTroi = mob;
        nro.services.EffectSkillService.gI().setUseTroi(caster, lastTimeAnTroi, timeAnTroi);
    }

    public void removeAnTroi() {
        isAnTroi = false;
        if (plTroi != null && plTroi.effectSkill != null && plTroi.effectSkill.mobAnTroi == mob) {
            plTroi.effectSkill.mobAnTroi = null;
            nro.services.EffectSkillService.gI().removeUseTroi(plTroi);
        }
        plTroi = null;
        Message msg;
        try {
            msg = new Message(-124);
            msg.writer().writeByte(0); //b4
            msg.writer().writeByte(1);//b5
            msg.writer().writeByte(32);//num8
            msg.writer().writeByte(mob.id);//b6
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {

        }
    }

    public boolean isSocola;
    private long lastTimeSocola;
    private int timeSocola;

    public void removeSocola() {
        Message msg;
        this.isSocola = false;
        try {
            msg = new Message(-112);
            msg.writer().writeByte(0);
            msg.writer().writeByte(mob.id);
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {

        }
    }

    public void removeMafuba() {
        Message msg;
        this.isMafuba = false;
        this.pointMafuba = 0;
        this.plUseMafuba = null;
        try {
            msg = new Message(-112);
            msg.writer().writeByte(0);
            msg.writer().writeByte(mob.id);
            Service.getInstance().sendMessAllPlayerInMap(mob.zone, msg);
            msg.cleanup();
        } catch (IOException e) {

        }
    }

    public void setSocola(long lastTimeSocola, int timeSocola) {
        this.lastTimeSocola = lastTimeSocola;
        this.timeSocola = timeSocola;
        this.isSocola = true;
    }

    public void setMafuba(long currentTimeMillis, int timeMafuba, int point, Player plUseSkill) {
        this.lastTimeMafuba = currentTimeMillis;
        this.timeMafuba = timeMafuba;
        this.plUseMafuba = plUseSkill;
        this.pointMafuba = point;
        this.isMafuba = true;
    }

    void removeEffect() {
        removeStun();
        removeAnTroi();
        removeBlindDCTT();
        removeSocola();
        removeThoiMien();
        removeMafuba();
    }

    public void clearOnDeath() {
        isStun = false;
        isThoiMien = false;
        isBlindDCTT = false;
        isSocola = false;
        isAnTroi = false;
        isMafuba = false;
        pointMafuba = 0;
        plUseMafuba = null;
    }

}
