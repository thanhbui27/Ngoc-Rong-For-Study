package nro.models.boss.broly;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import nro.consts.ConstRatio;
import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.BossFactory;
import nro.models.map.Zone;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.skill.Skill;
import nro.services.EffectSkillService;
import nro.services.MapService;
import nro.services.PetService;
import nro.services.PlayerService;
import nro.services.Service;
import nro.services.SkillService;
import nro.services.func.ChangeMapService;
import nro.utils.SkillUtil;
import nro.utils.Util;

public class Broly extends Boss {

    public static final int MIN_SUPER_HP = 1_500_000;
    public static final int MAX_HP = 16_000_000;
    public static final int SUPER_BROLY_RED_RATE_PERCENT = 20;
    public static final int SUPER_BROLY_RED_NIGHT_RATE_PERCENT = 30;
    public static final long SUPER_BROLY_PET_POWER = 1_500_000L;
    public static final long SUPER_BROLY_RED_PET_POWER = 15_000_000L;
    public static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final int NIGHT_START_HOUR = 20;
    public static final int NIGHT_END_HOUR = 6;

    private static final int SUPER_RATE_LOW_HP = 5;
    private static final int SUPER_RATE_MID_HP = 20;
    private static final int SUPER_RATE_HIGH_HP = 50;
    private static final int SUPER_RATE_LOW_HP_NIGHT = 10;
    private static final int SUPER_RATE_MID_HP_NIGHT = 40;
    private static final int SUPER_RATE_HIGH_HP_NIGHT = 80;
    private static final long ANGRY_PROXIMITY_MILLIS = 5_000L;
    private static final int ANGRY_PROXIMITY_DISTANCE = 100;

    private final Integer fixedMapId;
    private final Map<Long, Long> nearbySince;
    private final List<Player> playersAttack;
    private boolean angry;
    private boolean warningAuraActive;
    private Integer pendingRespawnRestSeconds;
    private boolean pendingSuperTransform;
    private int pendingSuperSourceHp;
    private int lastZoneId = -1;

    public Broly() {
        this(null);
    }

    public Broly(Integer fixedMapId) {
        super(BossData.BROLY, false);
        this.fixedMapId = fixedMapId;
        this.nearbySince = new ConcurrentHashMap<>();
        this.playersAttack = new CopyOnWriteArrayList<>();
        initBoss();
    }

    @Override
    protected boolean shouldAnnounceLocation() {
        return this.bossType != BossFactory.BROLY;
    }

    public static int clampSuperBrolyHp(int hp) {
        return Math.max(MIN_SUPER_HP, Math.min(MAX_HP, hp));
    }

    public static boolean isNightTime(long epochMillis) {
        int hour = Instant.ofEpochMilli(epochMillis).atZone(VIETNAM_ZONE).getHour();
        return hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR;
    }

    public static int getSuperSpawnRatePercent(int hpMax) {
        return getSuperSpawnRatePercent(hpMax, false);
    }

    public static int getSuperSpawnRatePercent(int hpMax, boolean night) {
        if (hpMax >= MIN_SUPER_HP) {
            return 100;
        }
        if (hpMax >= 1_000_000) {
            return night ? SUPER_RATE_HIGH_HP_NIGHT : SUPER_RATE_HIGH_HP;
        }
        if (hpMax >= 500_000) {
            return night ? SUPER_RATE_MID_HP_NIGHT : SUPER_RATE_MID_HP;
        }
        return night ? SUPER_RATE_LOW_HP_NIGHT : SUPER_RATE_LOW_HP;
    }

    public static int getSuperBrolyRedRatePercent(boolean night) {
        return night ? SUPER_BROLY_RED_NIGHT_RATE_PERCENT : SUPER_BROLY_RED_RATE_PERCENT;
    }

    public static long getPetPowerForBossType(int bossType) {
        if (bossType == BossFactory.SUPER_BROLY_RED) {
            return SUPER_BROLY_RED_PET_POWER;
        }
        if (bossType == BossFactory.SUPER_BROLY) {
            return SUPER_BROLY_PET_POWER;
        }
        return 0L;
    }

    protected long currentTimeMillis() {
        return currentBossTimeMillis();
    }

    protected long getTransformDelayMillis() {
        return 30_000L;
    }

    protected boolean shouldTransformToSuperOnLeave(int hpMax) {
        int rate = getSuperSpawnRatePercent(hpMax, isNightTime(currentBossTimeMillis()));
        return rate >= 100 || Util.isTrue(rate, 100);
    }

    protected int selectSuperBrolyType() {
        int redRate = getSuperBrolyRedRatePercent(isNightTime(currentBossTimeMillis()));
        return Util.isTrue(redRate, 100)
                ? BossFactory.SUPER_BROLY_RED
                : BossFactory.SUPER_BROLY;
    }

    @Override
    public void initTalk() {
        this.textTalkAfter = new String[]{"Các ngươi chờ đấy, ta sẽ quay lại sau"};
    }

    @Override
    public void attack() {
        if (!canAttackWithTime(400)) {
            return;
        }
        if (this.bossType == BossFactory.BROLY) {
            brolyAngry();
        }
        Player pl = getPlayerAttack();
        if (pl != null && pl.location != null) {
            if (useSpecialSkill()) {
                return;
            }
            byte dir = (byte) (this.location.x - pl.location.x < 0 ? 1 : -1);
            if (Util.getDistance(this, pl) <= Skill.RANGE_ATTACK_CHIEU_DAM) {
                this.playerSkill.skillSelect = this.getSkillAttack();
                if (Util.isTrue(15, ConstRatio.PER100)) {
                    int x = Util.isTrue(70, 100) ? pl.location.x + Util.nextInt(30, 40) * dir : pl.location.x + Util.nextInt(60, 70) * dir;
                    goToXY(x, Util.nextInt(6) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(20, 40), false);
                }
                SkillService.gI().useSkill(this, pl, null, null);
                checkPlayerDie(pl);
            } else if (Util.getDistance(this, pl) <= Skill.RANGE_ATTACK_CHIEU_CHUONG) {
                this.playerSkill.skillSelect = SkillUtil.getRangeSkill(this.playerSkill.skills);
                if (Util.isTrue(10, ConstRatio.PER100)) {
                    int x = Util.isTrue(70, 100) ? pl.location.x + Util.nextInt(60, 70) * dir : pl.location.x + Util.nextInt(30, 40) * -dir;
                    goToXY(x, Util.nextInt(5) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(30, 40), false);
                }
                SkillService.gI().useSkill(this, pl, null, null);
                checkPlayerDie(pl);
            } else {
                goToPlayer(pl, false);
            }
        } else {
            if (isNotFullHp()) {
                useSpecialSkill();
            }
        }
    }

    protected void brolyAngry() {
        if (this.zone == null) {
            return;
        }
        long now = currentTimeMillis();
        Set<Long> stillNearby = new HashSet<>();
        List<Player> playersInZone = new ArrayList<>(this.zone.getPlayers());
        for (Player player : playersInZone) {
            if (player == null || player == this || player == this.pet || player.isBoss || player.isMiniPet
                    || player.isDie() || player.zone != this.zone
                    || (player.effectSkin != null && player.effectSkin.isVoHinh)) {
                continue;
            }
            if (playersAttack.contains(player)) {
                continue;
            }
            if (Util.getDistance(this, player) <= ANGRY_PROXIMITY_DISTANCE) {
                if (!angry) {
                    handleNotAngryCase(player, now, stillNearby);
                } else {
                    handleAngryCase(player);
                }
            }
        }
        nearbySince.keySet().retainAll(stillNearby);
        if (warningAuraActive && (angry || nearbySince.isEmpty())) {
            warningAuraActive = false;
            EffectSkillService.gI().sendEffectStopCharge(this);
        }
        playersAttack.removeIf(target -> target == null || target.isDie() || target.zone != this.zone);
        if (playersAttack.isEmpty() && angry) {
            resetAngryState();
        }
    }

    private void handleNotAngryCase(Player player, long now, Set<Long> stillNearby) {
        Long existing = nearbySince.putIfAbsent(player.id, now);
        long firstSeen = existing != null ? existing : now;
        if (existing == null) {
            this.chat("Tránh xa ta ra đừng để ta nóng!");
            if (!warningAuraActive) {
                warningAuraActive = true;
                EffectSkillService.gI().sendEffectCharge(this);
            }
        }
        if (now - firstSeen >= ANGRY_PROXIMITY_MILLIS) {
            this.angry = true;
            this.chat("Ngươi làm ta tức giận rồi đó");
            if (!playersAttack.contains(player)) {
                playersAttack.add(player);
            }
            nearbySince.remove(player.id);
        } else {
            stillNearby.add(player.id);
        }
    }

    private void handleAngryCase(Player player) {
        this.chat("Dám lại gần ta, ta giận rồi đấy");
        if (!playersAttack.contains(player)) {
            playersAttack.add(player);
        }
        nearbySince.remove(player.id);
    }

    private void resetAngryState() {
        angry = false;
        nearbySince.clear();
        if (warningAuraActive) {
            warningAuraActive = false;
            EffectSkillService.gI().sendEffectStopCharge(this);
        }
    }

    @Override
    protected void changeBossAppear() {
        try {
            sendEffectCharge(this);
            int inheritedHp = clampSuperBrolyHp(this.nPoint.hpMax);
            int nextType = selectSuperBrolyType();
            long delay = getTransformDelayMillis();
            if (delay > 0) {
                TimeUnit.MILLISECONDS.sleep(delay);
            }
            applySuperBrolyTransform(nextType, inheritedHp);
            Service.getInstance().sendPlayerInfo(this);
            EffectSkillService.gI().sendEffectEndCharge(this);
            this.changeToAttack();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected void applySuperBrolyTransform(int nextType, int sourceHpMax) {
        this.bossType = nextType;
        this.data = nextType == BossFactory.SUPER_BROLY_RED
                ? BossData.SUPER_BROLY_RED
                : nextLevel.get(BossFactory.SUPER_BROLY);
        init();
        if (this.bossType == BossFactory.SUPER_BROLY && sourceHpMax >= MIN_SUPER_HP) {
            int superHp = clampSuperBrolyHp(sourceHpMax);
            this.nPoint.hpg = superHp;
            this.nPoint.dameg = Math.max(1, superHp / 25);
            this.nPoint.calPoint();
        }
        PlayerService.gI().hoiPhuc(this, this.nPoint.hpMax, 0);
        spawnSuperCompanionIfNeeded();
        this.lastTimeJoinMap = currentBossTimeMillis();
    }

    private void spawnSuperCompanionIfNeeded() {
        if (this.pet != null) {
            this.pet.dispose();
            this.pet = null;
        }
        long petPower = getPetPowerForBossType(this.bossType);
        if (petPower > 0) {
            PetService.gI().createNewPet(this, false, false, false, false, false, false, (byte) Util.nextInt(0, 2));
            this.pet.nPoint.power = petPower;
            this.pet.status = Pet.FOLLOW;
            this.pet.joinMapMaster();
        }
    }

    @Override
    protected boolean isNotLastTypeBoss() {
        return this.bossType == BossFactory.BROLY;
    }

    @Override
    protected boolean canAdvancePhase() {
        // Super Broly spawns in a random zone of the same map after Broly leaves/dies (1-to-1 per Broly slot).
        return false;
    }

    @Override
    protected void rewardNextPhase(Player attacker) {
        playersAttack.clear();
        nearbySince.clear();
        super.rewardNextPhase(attacker);
    }

    @Override
    protected int handleDamageForSpecialBoss(int damage, Player plAtt) {
        if (plAtt != null) {
            int skill = (plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null
                    && plAtt.playerSkill.skillSelect.template != null)
                    ? plAtt.playerSkill.skillSelect.template.id
                    : -1;
            switch (skill) {
                case Skill.KAMEJOKO, Skill.ANTOMIC, Skill.MASENKO, Skill.LIEN_HOAN -> {
                    damage = 1;
                    Service.getInstance().chat(plAtt, "Trời ơi, chưởng hoàn toàn vô hiệu lực với hắn..");
                }
                case Skill.TU_SAT, Skill.QUA_CAU_KENH_KHI, Skill.MAKANKOSAPPO -> {

                }
                default -> {
                    int maxDamage = Math.max(1, this.nPoint.hpMax / 100);
                    if (damage > maxDamage) {
                        damage = maxDamage;
                    }
                }
            }
            if (this.bossType == BossFactory.BROLY) {
                addPlayerAttack(plAtt);
            }
        }
        if (this.bossType == BossFactory.BROLY) {
            resetPoint();
        }
        return damage;
    }

    private int maxCountResetPoint = Util.nextInt(30, 35);
    private int countResetPoint;

    private synchronized void resetPoint() {
        if (this.countResetPoint++ >= maxCountResetPoint && this.nPoint.hpMax < MAX_HP && this.nPoint.getCurrPercentHP() < 80) {
            double midHpGrow = Util.nextDouble(this.nPoint.hpMax * 0.14, this.nPoint.hpMax * 0.17);
            double lowHpGrow = Util.nextDouble(this.nPoint.hpMax * 0.20, this.nPoint.hpMax * 0.30);
            int gain = Math.max(1, (int) (this.nPoint.getCurrPercentHP() < 50 ? lowHpGrow : midHpGrow));
            this.nPoint.hpMax = Math.min(MAX_HP, this.nPoint.hpMax + gain);
            this.nPoint.dame = Math.max(1, this.nPoint.hpMax / 25);
            Service.getInstance().Send_Info_NV(this);
            maxCountResetPoint = Util.nextInt(30, 35);
            countResetPoint = 0;
        }
    }
    int countChangePlayer;

    @Override
    public Player getPlayerAttack() {
        if (this.bossType == BossFactory.BROLY) {
            while (!playersAttack.isEmpty()) {
                Player pl = playersAttack.get(0);
                if (pl == null || pl.isDie() || pl.zone != this.zone) {
                    playersAttack.remove(0);
                    continue;
                }
                return pl;
            }
            this.plAttack = null;
            return null;
        }
        try {
            return super.getPlayerAttack();
        } catch (Exception e) {
            return plAttack;
        }
    }

    private void addPlayerAttack(Player plAtt) {
        boolean haveInList = false;
        for (Player pl : playersAttack) {
            if (pl.equals(plAtt)) {
                haveInList = true;
                break;
            }
        }
        if (!haveInList) {
            if (plAtt.isPet) {
                Player master = ((Pet) plAtt).master;
                if (master != null && !playersAttack.contains(master)) {
                    playersAttack.add(master);
                }
            } else {
                playersAttack.add(plAtt);
            }
            String attackerName = plAtt.name != null ? plAtt.name.replace("$", "").replace("#", "") : "";
            Service.getInstance().chat(this, "Mi làm ta nổi giận rồi " + attackerName);
        }
    }

    @Override
    protected boolean handleUseSpecialSkill(boolean allow) {
        if (Util.isTrue(70, 100)) {
            Skill skill = this.skillsSpecial.get(Util.nextInt(0, this.skillsSpecial.size() - 1));
            this.playerSkill.skillSelect = skill;
            if (SkillService.gI().canUseSkillWithCooldown(this)) {
                Service.getInstance().bossUseSkillNotFocus(this, skill);
                return true;
            }
        }
        return false;
    }

    @Override
    public void checkPlayerDie(Player pl) {
        if (pl != null && pl.isDie()) {
            Service.getInstance().chat(this, "Chừa nha " + pl.name + " động vào ta chỉ có chết.");
            this.nearbySince.remove(pl.id);
            this.playersAttack.remove(pl);
            this.plAttack = null;
        }
    }

    @Override
    public void joinMap() {
        int targetMapId = this.fixedMapId != null
                ? this.fixedMapId
                : mapJoin[Util.nextInt(0, mapJoin.length - 1)];
        this.zone = getMapCanJoin(targetMapId);
        if (this.zone == null) {
            return;
        }
        int x = Util.nextInt(50, this.zone.map.mapWidth - 50);
        ChangeMapService.gI().changeMap(this, this.zone, x, this.zone.map.yPhysicInTop(x, 0));
        if (this.bossType != BossFactory.BROLY) {
            spawnSuperCompanionIfNeeded();
            annouceBoss();
        }
    }

    private void prepareNextFormOnExit() {
        this.lastZoneId = this.zone != null ? this.zone.zoneId : -1;
        if (this.bossType == BossFactory.BROLY) {
            int hpBeforeLeave = this.nPoint.hpMax;
            if (shouldTransformToSuperOnLeave(hpBeforeLeave)) {
                this.pendingSuperTransform = true;
                this.pendingSuperSourceHp = hpBeforeLeave;
                this.pendingRespawnRestSeconds = 0;
            } else {
                this.pendingSuperTransform = false;
                this.pendingSuperSourceHp = 0;
                this.pendingRespawnRestSeconds = this.data != null ? this.data.secondsRest : 0;
            }
        } else {
            this.pendingSuperTransform = false;
            this.pendingSuperSourceHp = 0;
            this.pendingRespawnRestSeconds = this.data != null ? this.data.secondsRest : 1800;
        }
    }

    @Override
    public void die() {
        prepareNextFormOnExit();
        super.die();
    }

    @Override
    protected void expireAndDespawn() {
        prepareNextFormOnExit();
        super.expireAndDespawn();
    }

    @Override
    public void respawn() {
        Integer restAfterDie = this.pendingRespawnRestSeconds;
        boolean transformToSuper = this.pendingSuperTransform;
        int sourceHp = this.pendingSuperSourceHp;
        this.pendingRespawnRestSeconds = null;
        this.pendingSuperTransform = false;
        this.pendingSuperSourceHp = 0;
        if (this.pet != null) {
            this.pet.dispose();
            this.pet = null;
        }
        if (transformToSuper) {
            int nextType = selectSuperBrolyType();
            this.bossType = nextType;
            this.data = nextType == BossFactory.SUPER_BROLY_RED
                    ? BossData.SUPER_BROLY_RED
                    : this.nextLevel.get(BossFactory.SUPER_BROLY);
            super.respawn();
            if (this.bossType == BossFactory.SUPER_BROLY && sourceHp >= MIN_SUPER_HP) {
                int superHp = clampSuperBrolyHp(sourceHp);
                this.nPoint.hpg = superHp;
                this.nPoint.dameg = Math.max(1, superHp / 25);
                this.nPoint.calPoint();
                this.nPoint.setFullHpMp();
            }
            this.secondTimeRestToNextTimeAppear = 0;
            this.startImmediately();
        } else {
            this.bossType = this.typeBosses.get(0);
            this.data = this.nextLevel.get(this.bossType);
            super.respawn();
            if (restAfterDie != null && restAfterDie >= 0) {
                this.secondTimeRestToNextTimeAppear = restAfterDie;
            }
        }
        this.plAttack = null;
        this.angry = false;
        this.warningAuraActive = false;
        this.countResetPoint = 0;
        this.timeAppear = 0;
        this.lastTimeUpdate = System.currentTimeMillis();
        if (this.playersAttack != null) {
            this.playersAttack.clear();
        }
        if (this.nearbySince != null) {
            this.nearbySince.clear();
        }
    }

    @Override
    public void leaveMap() {
        if (this.pet != null) {
            this.pet.dispose();
            this.pet = null;
        }
        super.leaveMap();
    }

    @Override
    public void dispose() {
        leaveMap();
        super.dispose();
    }

    private boolean hasBrolyInZone(Zone zone) {
        if (zone == null) {
            return false;
        }
        List<Player> bosses = zone.getBosses();
        synchronized (bosses) {
            for (Player b : bosses) {
                if (b instanceof Broly && b != this) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Zone getMapCanJoin(int mapId) {
        nro.models.map.Map map = MapService.gI().getMapById(mapId);
        if (map != null && map.zones != null && !map.zones.isEmpty()) {
            List<Zone> preferredOtherZones = new ArrayList<>();
            List<Zone> freeZones = new ArrayList<>();
            List<Zone> eligibleZones = new ArrayList<>();
            for (Zone z : map.zones) {
                if (z != null && z.isBossCanJoin(this)) {
                    eligibleZones.add(z);
                    if (!hasBrolyInZone(z)) {
                        freeZones.add(z);
                        if (this.bossType != BossFactory.BROLY && z.zoneId != this.lastZoneId) {
                            preferredOtherZones.add(z);
                        }
                    }
                }
            }
            if (!preferredOtherZones.isEmpty()) {
                return preferredOtherZones.get(Util.nextInt(0, preferredOtherZones.size() - 1));
            }
            if (!freeZones.isEmpty()) {
                return freeZones.get(Util.nextInt(0, freeZones.size() - 1));
            }
            if (!eligibleZones.isEmpty()) {
                return eligibleZones.get(Util.nextInt(0, eligibleZones.size() - 1));
            }
            if (this.fixedMapId != null) {
                return null;
            }
        }
        return super.getMapCanJoin(mapId);
    }

    @Override
    protected void notifyPlayeKill(Player player) {
    }

    @Override
    public void rewards(Player pl) {
        if (pl instanceof Pet pet) {
            pl = pet.master;
        }
        long petPower = getPetPowerForBossType(this.bossType);
        if (petPower <= 0 || pl == null || !pl.isPl()) {
            return;
        }
        synchronized (pl) {
            if (pl.pet == null) {
                PetService.gI().createNewPet(pl, false, false, false, false, false, false, (byte) Util.nextInt(0, 2));
                pl.pet.nPoint.power = petPower;
            }
        }
    }

}
