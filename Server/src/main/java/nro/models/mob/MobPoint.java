package nro.models.mob;

import nro.utils.Util;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class MobPoint {

    public final Mob mob;
    public int hp;
    public int maxHp;
    public int dame;
    private int baseHp;

    public int clanMemHighestDame; // dame lớn nhất trong clan
    public int clanMemHighestHp; // hp lớn nhất trong clan

    public int xHpForDame = 50; // dame gốc = highesHp / xHpForDame;
    public int xDameForHp = 10; // hp gốc = xDameForHp * highestDame;

    public MobPoint(Mob mob) {
        this.mob = mob;
    }

    public int getHpFull() {
        return maxHp;
    }

    public void setHpFull(int hp) {
        if (baseHp == 0) baseHp = hp;
        maxHp = hp;
    }

    public int getBaseHp() {
        return baseHp;
    }

    public int getHP() {
        return hp;
    }

    public void setHP(int hp) {
        this.hp = Math.max(0, hp);
    }

    public int getDameAttack() {
        long damage = this.dame != 0 ? (long) this.dame + Util.nextInt(-(this.dame / 100), (this.dame / 100))
                : (long) this.getHpFull() * Util.nextInt(mob.pDame - 1, mob.pDame + 1) / 100
                        + Util.nextInt(-(mob.level * 10), mob.level * 10);
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, damage));
    }
}
