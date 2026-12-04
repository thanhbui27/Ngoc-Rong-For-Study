package nro.services;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import nro.consts.ConstPlayer;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Map;
import nro.models.map.MapTemplate;
import nro.models.map.Zone;
import nro.models.mob.Mob;
import nro.models.mob.MobMe;
import nro.models.player.NPoint;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.skill.SkillTemplate;
import nro.server.Manager;
import nro.utils.SkillUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Isolated combat: no sessions, database, timers, or live player data. */
public class CombatSkillRegressionTest extends nro.support.ItemTestCase {
    private List<Map> maps;
    private MapTemplate[] mapTemplates;
    private List<NClass> classes;
    private List<ItemTemplate> items;
    private List<ItemOptionTemplate> options;
    private Zone arena, other;
    private final SkillService skills = SkillService.gI();

    @Before public void setUp() throws Exception {
        maps = new ArrayList<>(Manager.MAPS); mapTemplates = Manager.MAP_TEMPLATES;
        classes = new ArrayList<>(Manager.NCLASS); items = new ArrayList<>(Manager.ITEM_TEMPLATES);
        options = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        Manager.MAPS.clear(); Manager.MAP_TEMPLATES = new MapTemplate[0];
        while (Manager.NCLASS.size() < 3) Manager.NCLASS.add(new NClass());
        Class.forName("nro.utils.SkillUtil");
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear();
        for (int i = 0; i < 2400; i++) {
            ItemTemplate t = new ItemTemplate(); t.id = (short)i; t.type = 27; t.name = "fixture"; t.description = "";
            Manager.ITEM_TEMPLATES.add(t);
        }
        for (int i = 0; i < 300; i++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(i, "#", 0));
        arena = map(0); other = map(1); map(21); map(39);
    }

    @After public void tearDown() {
        Manager.MAPS.clear(); Manager.MAPS.addAll(maps); Manager.MAP_TEMPLATES = mapTemplates;
        Manager.NCLASS.clear(); Manager.NCLASS.addAll(classes);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(items);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(options);
    }

    private static Zone map(int id) {
        Map m = new Map(id, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, 1, false, 256, new ArrayList<>(), new ArrayList<>());
        m.npcs = new ArrayList<>(); Manager.MAPS.add(m); return m.zones.get(0);
    }
    private static class CombatPlayer extends Player {
        int deaths;
        byte[] teleportPosition;
        @Override public void sendMessage(nro.server.io.Message message) {
            if (message.command == 123) teleportPosition = message.getData();
        }
        @Override public int version() { return 214; }
        @Override public boolean isAdmin() { return false; }
        @Override public void setDie(Player attacker) {
            deaths++; effectSkill.removeSkillEffectWhenDie(); nPoint.hp = nPoint.mp = 0;
        }
    }
    private static class FixedPoints extends NPoint {
        private final Player owner;
        int damage = 100;
        FixedPoints(Player p) { super(p); owner = p; }
        @Override public int getDameAttack(boolean mob) { return damage; }
        @Override public int getDameAttack(boolean mob, Player target) { return damage; }
        @Override public void calPoint() {
            hpMax = (int)Math.min(Integer.MAX_VALUE, (long)hpg * (100 + owner.effectSkill.tiLeHPHuytSao) / 100);
            hp = Math.min(hp, hpMax);
        }
    }
    private static void initialize(Player p, Zone z) {
        p.id = -100; p.name = "fixture"; p.zone = z; p.location.x = p.location.y = 100;
        p.nPoint = new FixedPoints(p);
        p.playerIntrinsic.intrinsic = new nro.models.intrinsic.Intrinsic();
        p.nPoint.hp = p.nPoint.hpMax = p.nPoint.hpg = 1000;
        p.nPoint.mp = p.nPoint.mpMax = p.nPoint.mpg = 1000; p.nPoint.stamina = 100;
        for (int i = 0; i < 12; i++) p.inventory.itemsBody.add(new Item());
        z.addPlayer(p);
    }
    private CombatPlayer player() { CombatPlayer p = new CombatPlayer(); initialize(p, arena); return p; }

    @Test public void leavingNpcTrainingMapClearsDuelModeBeforeEnteringAMonsterMap() {
        arena.map.isMapOffline = true;
        Player p = player();
        p.typePk = ConstPlayer.PK_PVP;
        MapService.gI().goToMap(p, other);
        assertSame(other, p.zone);
        assertEquals(ConstPlayer.NON_PK, p.typePk);
    }

    @Test public void leavingNpcTrainingMapPreservesOtherPkModes() {
        arena.map.isMapOffline = true;
        Player p = player();
        p.typePk = ConstPlayer.PK_ALL;
        MapService.gI().exitMap(p);
        assertEquals(ConstPlayer.PK_ALL, p.typePk);
    }

    @Test public void leavingAnOrdinaryMapDoesNotClearDuelMode() {
        Player p = player();
        p.typePk = ConstPlayer.PK_PVP;
        MapService.gI().goToMap(p, other);
        assertEquals(ConstPlayer.PK_PVP, p.typePk);
    }

    @Test public void criticalDodgeCancelsTheBonusButKeepsTheNormalHitForFocusAndAreaSkills() {
        Player attacker=player(), defender=player(); attacker.nPoint=new NPoint(attacker);
        attacker.nPoint.dame=10000; attacker.nPoint.crit=100; attacker.playerIntrinsic.intrinsic=new nro.models.intrinsic.Intrinsic();
        Skill skill=select(attacker,Skill.DRAGON,1); skill.damage=100;
        defender.nPoint.neChiMang=100;
        for(int i=0;i<10;i++) {
            int damage=attacker.nPoint.getDameAttack(false,defender);
            assertFalse(attacker.nPoint.isCrit); assertTrue(damage>=9500&&damage<=10500);
        }
        defender.nPoint.neChiMang=0;
        int damage=attacker.nPoint.getDameAttack(false,defender); assertTrue(attacker.nPoint.isCrit);
        assertTrue(damage>=19000&&damage<=21000);
        defender.nPoint.neChiMang=100; skill.template.id=Skill.SUPER_KAME;
        attacker.nPoint.getDameAttackSkillNotFocus(skill,defender); assertFalse(attacker.nPoint.isCrit);
    }
    @Test public void teleportIntrinsic145BoostsNextKameAndIsConsumedByTheFirstHit() {
        for (boolean punchFirst : new boolean[]{false, true}) {
            Player p = player(); p.nPoint = new NPoint(p);
            p.nPoint.dame = 63000; p.nPoint.hp = p.nPoint.hpMax = 1000;
            p.nPoint.mp = p.nPoint.mpMax = 10000; p.nPoint.stamina = 100;
            p.playerIntrinsic.intrinsic.id = 6; p.playerIntrinsic.intrinsic.param1 = 145;
            Mob target = mob(arena, 100); target.point.hp = target.point.maxHp = 100000000;
            select(p, Skill.DICH_CHUYEN_TUC_THOI, 1);
            assertTrue(skills.useSkill(p, null, target, null));
            assertEquals(145, p.nPoint.dameAfter); assertTrue(p.nPoint.isCrit100);
            if (punchFirst) {
                Skill punch = select(p, Skill.DRAGON, 1); punch.damage = 100;
                assertTrue(skills.useSkill(p, null, target, null));
                assertEquals(0, p.nPoint.dameAfter); assertFalse(p.nPoint.isCrit100);
            }
            Skill kame = select(p, Skill.KAMEJOKO, 1); kame.damage = 450;
            int before = target.point.hp;
            assertTrue(skills.useSkill(p, null, target, null));
            int damage = before - target.point.hp;
            long expected = punchFirst ? 283500L : 1389150L;
            assertTrue("Kame damage=" + damage, damage >= expected * 95 / 100 && damage <= expected * 105 / 100);
            assertEquals(0, p.nPoint.dameAfter); assertFalse(p.nPoint.isCrit100);
        }
    }

    @Test public void armorPenetrationUsesTheCorrectAttackTypeAndNeverProducesNegativeArmor() {
        Player attacker=player(), defender=player(); defender.nPoint.def=100;
        select(attacker,Skill.DRAGON,1); attacker.nPoint.xuyenGiapCanChien=25; attacker.nPoint.xuyenGiapChuong=50;
        assertEquals(125,defender.nPoint.subDameInjureWithDeff(200,attacker));
        select(attacker,Skill.KAMEJOKO,1);
        assertEquals(150,defender.nPoint.subDameInjureWithDeff(200,attacker));
        attacker.nPoint.xuyenGiapChuong=Integer.MAX_VALUE;
        assertEquals(200,defender.nPoint.subDameInjureWithDeff(200,attacker));
        assertEquals(100,defender.nPoint.subDameInjureWithDeff(200));
    }

    @Test public void finalDamageIsAppliedOnceAfterPlayerReductionWithoutBreakingShields() {
        Player attacker=player(), defender=player(); attacker.nPoint.satThuongCuoi=20;
        defender.nPoint.def=100; defender.nPoint.tlGiamst=50;
        assertEquals(120,defender.injured(attacker,300,true,false));
        defender.effectSkill.isShielding=true; attacker.nPoint.satThuongCuoi=Integer.MAX_VALUE;
        assertEquals(1,defender.injured(attacker,300,false,false));
        assertEquals(Integer.MAX_VALUE,attacker.nPoint.applyFinalDamage(Integer.MAX_VALUE));
        assertEquals(0,attacker.nPoint.applyFinalDamage(0));
    }

    @Test public void specialDamageCappedBossesApplyTheCrystalBonusBeforeTheirCaps() {
        Player attacker=player(); attacker.nPoint.satThuongCuoi=20;
        for(nro.models.boss.Boss boss : new nro.models.boss.Boss[]{new nro.models.boss.td.Fu(){@Override protected void initSkill(){}},new nro.models.boss.td.Brolykhoinguyen(){@Override protected void initSkill(){}}}) {
            try {
                initialize(boss,arena); boss.nPoint.hp=boss.nPoint.hpMax=100000000;
                assertEquals(120,boss.injured(attacker,100,true,false));
                assertEquals(boss instanceof nro.models.boss.td.Fu?200000:20000000,boss.injured(attacker,Integer.MAX_VALUE,true,false));
            } finally {arena.removePlayer(boss);nro.models.boss.BossManager.gI().removeBoss(boss);}
        }
    }

    @Test public void equippedCrystalStatsRefreshAndDisappearWhenTheGearIsRemoved() throws Exception {
        Player p=player(); p.isBoss=true; p.nPoint=new NPoint(p);
        Item gear=new Item(); gear.template=Manager.ITEM_TEMPLATES.get(0); gear.quantity=1;
        for(int[] stat : new int[][]{{98,4},{99,3},{272,2},{273,3}}) gear.itemOptions.add(new ItemOption(stat[0],stat[1]));
        p.inventory.itemsBody.set(0,gear); p.nPoint.calPoint();
        assertEquals(4,p.nPoint.xuyenGiapChuong); assertEquals(3,p.nPoint.xuyenGiapCanChien);
        assertEquals(2,p.nPoint.neChiMang); assertEquals(3,p.nPoint.satThuongCuoi);
        p.inventory.itemsBody.set(0,new Item()); p.nPoint.calPoint();
        assertEquals(0,p.nPoint.neChiMang); assertEquals(0,p.nPoint.satThuongCuoi);
        assertEquals(0,p.nPoint.xuyenGiapChuong); assertEquals(0,p.nPoint.xuyenGiapCanChien);
    }
    private Pet pet(Player master) {
        Pet p = new Pet(master); initialize(p, arena); master.pet = p;
        select(p, Skill.DRAGON, 1);
        for (byte id : new byte[]{Skill.KAMEJOKO, Skill.KAIOKEN, Skill.KHIEN_NANG_LUONG}) {
            Skill locked = select(p, id, 1); locked.skillId = -1;
        }
        p.playerSkill.skillSelect = p.playerSkill.skills.get(0); return p;
    }
    private static Skill select(Player p, int id, int type) {
        Skill s = new Skill(); s.template = new SkillTemplate(); s.template.id = (byte)id;
        s.template.type = (byte)type; s.point = 1; s.skillId = (short)id; s.coolDown = 10000; s.manaUse = 10;
        p.playerSkill.skills.add(s); p.playerSkill.skillSelect = s; return s;
    }
    private static Mob mob(Zone z, int x) {
        Mob m = new Mob() {
            @Override public synchronized void injured(Player attacker, int damage, boolean full) {
                point.hp = Math.max(0, point.hp - Math.max(0, damage));
            }
        };
        m.tempId = 1; m.zone = z; m.location.x = (short)x; m.location.y = 100;
        m.point.hp = m.point.maxHp = 1000; z.mobs.add(m); return m;
    }
    private static void field(Pet p, String name, Object value) throws Exception {
        Field f = Pet.class.getDeclaredField(name); f.setAccessible(true); f.set(p, value);
    }
    private static Object field(Pet p, String name) throws Exception {
        Field f = Pet.class.getDeclaredField(name); f.setAccessible(true); return f.get(p);
    }
    private static boolean special(Pet p) throws Exception {
        Method m = Pet.class.getDeclaredMethod("useSkill3"); m.setAccessible(true); return (boolean)m.invoke(p);
    }
    private static void tie(Player caster, Player target, long start, int duration) {
        EffectSkillService.gI().setAnTroi(target, caster, start, duration);
    }

    private static void equipActivation(Player player, int tag, int count) {
        for (int slot = 0; slot < 5; slot++) {
            Item item = new Item();
            if (slot < count) {
                item.template = Manager.ITEM_TEMPLATES.get(slot); item.template.type = (byte) slot;
                item.quantity = 1; item.itemOptions.add(new ItemOption(tag, 1));
            }
            player.inventory.itemsBody.set(slot, item);
        }
        player.setClothes.setup();
    }

    @Test public void legacySkillSetsMatchTheirAdvertisedBonusesOnlyAtFivePieces() {
        for (int[] set : new int[][]{{129,Skill.KAMEJOKO}, {131,Skill.LIEN_HOAN}, {133,Skill.GALICK},
                {128,Skill.QUA_CAU_KENH_KHI}}) for (int count = 0; count <= 5; count++) {
            Player p = player(); p.isBoss = true; p.nPoint = new NPoint(p);
            p.nPoint.dameg = set[0] == 128 ? 1 : 7;
            equipActivation(p, set[0], count); p.nPoint.calPoint();
            Skill skill = select(p, set[1], 1); skill.damage = 100;
            p.zone = null; // Isolate QCKK from unrelated HP in the zone.
            int expected = set[0] == 128 ? (count == 5 ? 25 : 10) : count == 5 ? 14 : 7;
            assertEquals(expected, p.nPoint.getDameAttack(false));
            assertEquals(expected, p.nPoint.getDameAttack(true));
            select(p, Skill.DRAGON, 1).damage = 100;
            assertEquals(set[0] == 128 ? 1 : 7, p.nPoint.getDameAttack(false));
        }
    }

    @Test public void pikkoroAddsOneHundredFiftyPercentEggDamageWithoutChangingEggHp() {
        Player p = player(); ((FixedPoints) p.nPoint).damage = 7;
        select(p, Skill.DE_TRUNG, 3).point = 7;
        for (int count = 0; count <= 5; count++) {
            equipActivation(p, 132, count);
            MobMe egg = new MobMe(p);
            assertEquals(count == 5 ? 15 : 6, egg.point.dame);
            assertEquals(900, egg.point.maxHp);
        }
        ((FixedPoints) p.nPoint).damage = Integer.MAX_VALUE;
        assertEquals(Integer.MAX_VALUE, new MobMe(p).point.dame);
    }

    @Test public void eggMobHitsUseNormalDeathAndExperienceHandlingExactlyOnce() {
        Player p = player();
        p.nPoint = new FixedPoints(p) { @Override public long getPowerLimit() { return Long.MAX_VALUE; } };
        p.nPoint.hpMax = 1000;
        select(p, Skill.DE_TRUNG, 3);
        MobMe egg = new MobMe(p);
        class EggTarget extends Mob {
            int deaths, experienceCalls;
            long creditedDamage;
            Player attacker;
            @Override public synchronized void injured(Player owner, int damage, boolean full) {
                attacker = owner; super.injured(owner, damage, full);
            }
            @Override public long getTiemNangForPlayer(Player owner, long damage) {
                assertSame(p, owner); experienceCalls++; creditedDamage = damage; return 5;
            }
            @Override public void setDie() { deaths++; super.setDie(); }
        }
        for (int hp : new int[]{10,30,40}) {
            EggTarget target = new EggTarget(); target.zone = arena; target.tempId = 1;
            target.point.hp = hp; target.point.maxHp = 1000; target.location.x = target.location.y = 100;
            long power = p.nPoint.power;
            egg.attack(null, target);
            assertEquals(Math.max(0, hp - 30), target.point.hp);
            assertSame(p, target.attacker);
            assertEquals(Math.min(hp, 30), target.creditedDamage);
            assertEquals(1, target.experienceCalls);
            assertEquals(power + 5, p.nPoint.power);
            if (hp <= 30) {
                assertEquals(1, target.deaths); assertTrue(target.lastTimeDie > 0);
                egg.attack(null, target);
                assertEquals(1, target.deaths); assertEquals(1, target.experienceCalls);
                assertEquals(power + 5, p.nPoint.power);
            }
        }
    }

    @Test public void eggCanFinishLowHpPlayersAndCreditsItsOwnerOnce() {
        Player p = player(); select(p, Skill.DE_TRUNG, 3); MobMe egg = new MobMe(p);
        class Victim extends CombatPlayer {
            Player killer;
            @Override public void setDie(Player attacker) { killer = attacker; super.setDie(attacker); }
        }
        for (int hp : new int[]{10,30,40}) {
            Victim victim = new Victim(); initialize(victim, arena); victim.nPoint.hp = hp;
            egg.attack(victim, null);
            assertEquals(Math.max(0, hp - 30), victim.nPoint.hp);
            if (hp > 30) egg.attack(victim, null);
            assertEquals(1, victim.deaths); assertSame(p, victim.killer);
            egg.attack(victim, null); assertEquals(1, victim.deaths);
        }
    }

    @Test public void meleeKeepsConfiguredCooldownAndRejectsImmediateSecondHit() {
        Player p = player(), target = player(); target.typePk = ConstPlayer.PK_ALL;
        Skill s = select(p, Skill.DRAGON, 1);
        assertTrue(skills.useSkill(p, target, null, null));
        assertEquals(900, target.nPoint.hp); assertEquals(10000, s.coolDown);
        assertFalse(skills.useSkill(p, target, null, null));
        assertEquals(900, target.nPoint.hp); assertEquals(990, p.nPoint.mp);
    }
    @Test public void attacksRequireExactlyOneTargetWithoutSpendingResources() {
        Player p = player(), target = player(); target.typePk = ConstPlayer.PK_ALL;
        Skill s = select(p, Skill.DRAGON, 1); Mob m = mob(arena, 100);
        assertFalse(skills.useSkill(p, null, null, null));
        assertFalse(skills.useSkill(p, target, m, null));
        assertEquals(1000, p.nPoint.mp); assertEquals(0, s.lastTimeUseThisSkill); assertEquals(0, p.nPoint.numAttack);
        assertEquals(1000, target.nPoint.hp); assertEquals(1000, m.point.hp);
    }
    @Test public void outOfRangeOrForeignMobCannotSpendManaStaminaOrCooldown() {
        Player p = player(); Skill s = select(p, Skill.DRAGON, 1);
        assertFalse(skills.useSkill(p, null, mob(arena, 151), null));
        assertFalse(skills.useSkill(p, null, mob(other, 100), null));
        assertEquals(1000, p.nPoint.mp); assertEquals(0, p.nPoint.numAttack); assertEquals(0, s.lastTimeUseThisSkill);
    }
    @Test public void rejectedTeleportReturnsAuthoritativePositionAndAllowsNextAttack() throws Exception {
        for (int rejection = 0; rejection < 3; rejection++) {
            CombatPlayer p = player(); Skill teleport = select(p, Skill.DICH_CHUYEN_TUC_THOI, 1);
            Mob target = mob(arena, rejection == 0 ? 301 : 100);
            if (rejection == 1) { teleport.manaUse = 100; p.nPoint.mp = 0; }
            if (rejection == 2) { teleport.coolDown = 60000; teleport.lastTimeUseThisSkill = System.currentTimeMillis(); }
            assertFalse(skills.useSkill(p, null, target, null));
            assertNotNull(p.teleportPosition);
            var position = new java.io.DataInputStream(new java.io.ByteArrayInputStream(p.teleportPosition));
            assertEquals(p.id, position.readInt());
            assertEquals(100, position.readShort()); assertEquals(100, position.readShort());
            assertEquals(1, position.readByte());
            assertEquals(1000, target.point.hp);
            target.location.x = 100; p.nPoint.mp = 1000;
            select(p, Skill.DRAGON, 1);
            assertTrue(skills.useSkill(p, null, target, null));
            assertTrue(target.point.hp < 1000);
        }
    }
    @Test public void unownedOrLockedSkillCannotBeCast() {
        Player p = player(); Skill s = select(p, Skill.DRAGON, 1); Mob m = mob(arena, 100);
        p.playerSkill.skills.clear(); assertFalse(skills.useSkill(p, null, m, null));
        p.playerSkill.skills.add(s); s.skillId = -1; assertFalse(skills.useSkill(p, null, m, null));
        assertEquals(1000, m.point.hp);
    }
    @Test public void attackLegalityRejectsSelfForeignZoneAndMasterPet() {
        Player p = player(), target = player(); p.typePk = ConstPlayer.PK_ALL;
        assertFalse(skills.canAttackPlayer(p, p)); target.zone = other;
        assertFalse(skills.canAttackPlayer(p, target));
        Pet pet = pet(p); assertFalse(skills.canAttackPlayer(p, pet)); assertFalse(skills.canAttackPlayer(pet, p));
    }
    @Test public void energyBallCannotBypassMasterProtectionWithBlackFlag() {
        Player p = player(); Pet pet = pet(p); p.cFlag = 8;
        select(pet, Skill.QUA_CAU_KENH_KHI, 1);
        assertFalse(skills.useSkill(pet, p, null, null)); assertEquals(1000, p.nPoint.hp);
    }
    @Test public void invalidHealReportsFailureWithoutSpendingMana() {
        Player p = player(), target = player(); select(p, Skill.TRI_THUONG, 2); target.zone = other;
        assertFalse(skills.useSkill(p, target, null, null)); assertEquals(1000, p.nPoint.mp);
    }
    @Test public void immuneRopeTargetDoesNotConsumeCastOrLeaveCasterBound() {
        Player p = player(), target = player(); select(p, Skill.TROI, 1); target.typePk = ConstPlayer.PK_ALL;
        target.effectSkill.mienTroi = true;
        assertFalse(skills.useSkill(p, target, null, null));
        assertFalse(p.effectSkill.useTroi); assertEquals(1000, p.nPoint.mp); assertEquals(0, p.nPoint.numAttack);
    }
    @Test public void suicideHitsOnlyLivingTargetsWithinRadiusAndDiesEvenAtMaxHp() {
        CombatPlayer p = player(); p.nPoint.hp = p.nPoint.hpMax = Integer.MAX_VALUE;
        p.nPoint.def = Integer.MAX_VALUE; p.nPoint.tlGiamst = 100; p.isBatTu = true;
        Skill s = select(p, Skill.TU_SAT, 3); p.playerSkill.prepareTuSat = true;
        Player near = player(), far = player(); near.typePk = far.typePk = ConstPlayer.PK_ALL;
        near.nPoint.hp = near.nPoint.hpMax = Integer.MAX_VALUE;
        far.location.x = (short)(p.location.x + SkillUtil.getRangeBom(1) + 1);
        Mob inside = mob(arena, 100), outside = mob(arena, far.location.x);
        skills.handleTuSat(p, s);
        assertTrue(near.nPoint.hp < Integer.MAX_VALUE); assertEquals(1000, far.nPoint.hp);
        assertEquals(0, inside.point.hp); assertEquals(1000, outside.point.hp);
        assertEquals(1, p.deaths); assertTrue(p.isDie()); assertFalse(p.playerSkill.prepareTuSat);
        skills.handleTuSat(p, s); assertEquals(1, p.deaths);
    }
    @Test public void kaiokenHighHpCostAndManaReductionDoNotOverflow() {
        Player p = player(); p.nPoint.hp = p.nPoint.hpMax = Integer.MAX_VALUE;
        p.nPoint.mp = p.nPoint.mpMax = Integer.MAX_VALUE; p.setClothes.kaio = 5;
        Skill s = select(p, Skill.KAIOKEN, 1); s.template.manaUseType = 2;
        assertTrue(skills.useSkill(p, null, mob(arena, 100), null));
        assertEquals(Integer.MAX_VALUE - (int)((long)Integer.MAX_VALUE * 10 * 75 / 10000), p.nPoint.hp);
        assertEquals((int)((long)Integer.MAX_VALUE * 25 / 100), p.nPoint.mp);
    }
    @Test public void kaiokenHpAndManaCostsUseTheFourAndFivePieceThresholds() {
        int[] hpCosts = {100,100,100,100,90,75};
        int[] manaCosts = {200,200,200,200,180,150};
        for (byte count = 0; count <= 5; count++) for (byte manaType = 0; manaType <= 2; manaType++) {
            Player p = player(); p.setClothes.kaio = count;
            Skill s = select(p, Skill.KAIOKEN, 1); s.template.manaUseType = manaType;
            s.manaUse = manaType == 0 ? 200 : 20;
            assertTrue(skills.useSkill(p, null, mob(arena, 100), null));
            assertEquals(1000 - hpCosts[count], p.nPoint.hp);
            assertEquals(manaType == 2 ? (count == 5 ? 250 : count == 4 ? 100 : 0)
                    : 1000 - manaCosts[count], p.nPoint.mp);
        }
    }

    @Test public void kaiokenCannotCastWithLessHpThanItsCost() {
        Player p = player(); p.nPoint.hpMax = Integer.MAX_VALUE; p.nPoint.hp = 100000000;
        select(p, Skill.KAIOKEN, 1); assertFalse(skills.canUseSkillWithMana(p));
    }
    @Test public void intrinsicCooldownReductionUsesLongArithmetic() {
        Player p = player(); Skill s = select(p, Skill.TRI_THUONG, 2); s.coolDown = Integer.MAX_VALUE;
        p.playerIntrinsic.intrinsic.id = 10; p.playerIntrinsic.intrinsic.param1 = 50;
        long before = System.currentTimeMillis(); skills.affterUseSkill(p, Skill.TRI_THUONG);
        long elapsed = before - s.lastTimeUseThisSkill;
        assertTrue(elapsed >= Integer.MAX_VALUE / 2L - 1000); assertTrue(elapsed <= Integer.MAX_VALUE / 2L + 1000);
        assertFalse(skills.canUseSkillWithCooldown(p));
    }
    @Test public void reflectionUsesActualLargeDamageWithoutOverflow() {
        Player p = player(), target = player(); target.typePk = ConstPlayer.PK_ALL;
        p.nPoint.hp = p.nPoint.hpMax = Integer.MAX_VALUE; target.nPoint.hp = target.nPoint.hpMax = Integer.MAX_VALUE;
        ((FixedPoints)p.nPoint).damage = 1000000000; target.nPoint.tlPST = 50;
        select(p, Skill.DRAGON, 1); assertTrue(skills.useSkill(p, target, null, null));
        assertEquals(Integer.MAX_VALUE - 500000000, p.nPoint.hp);
    }
    @Test public void shieldedDefenderTakesOneDamageButStillReflectsPreShieldDamage() {
        Player attacker = player(), defender = player(); defender.typePk = ConstPlayer.PK_ALL;
        attacker.nPoint.hp = attacker.nPoint.hpMax = 500_000;
        defender.nPoint.hp = defender.nPoint.hpMax = 200_000;
        defender.effectSkill.isShielding = true;
        defender.nPoint.tlPST = 50;
        ((FixedPoints)attacker.nPoint).damage = 100_000;
        select(attacker, Skill.DRAGON, 1);
        assertTrue(skills.useSkill(attacker, defender, null, null));
        assertEquals(199_999, defender.nPoint.hp);
        assertTrue(defender.effectSkill.isShielding);
        assertEquals(450_000, attacker.nPoint.hp);
    }
    @Test public void injuryReportsOnlyHpActuallyLostAndDeathOccursOnce() {
        CombatPlayer p = player(); assertEquals(1000, p.injured(null, Integer.MAX_VALUE, true, false));
        assertEquals(0, p.injured(null, 100, true, false)); assertEquals(1, p.deaths);
    }
    @Test public void damageReductionCannotHealOrReturnNegativeDamage() {
        Player p = player(); p.nPoint.tlGiamst = 200;
        assertEquals(0, p.injured(null, 1000, true, false)); assertEquals(1000, p.nPoint.hp);
        assertEquals(0, p.injured(null, -100, true, false)); assertEquals(1000, p.nPoint.hp);
    }
    @Test public void absorbedProjectileDoesNotLeakOneDamageThroughDefense() {
        Player p = player(), attacker = player(); p.nPoint.mstChuong = 50; p.nPoint.def = 100;
        select(attacker, Skill.KAMEJOKO, 1);
        assertEquals(0, p.injured(attacker, 100, false, false)); assertEquals(1000, p.nPoint.hp);
    }
    @Test public void overkillCannotInflateLifeStealOrReflection() {
        Player p = player(), target = player(); target.typePk = ConstPlayer.PK_ALL;
        p.nPoint.hp = 100; p.nPoint.tlHutHp = 50; target.nPoint.hp = 10; target.nPoint.tlPST = 50;
        ((FixedPoints)p.nPoint).damage = 1000000000; select(p, Skill.DRAGON, 1);
        assertTrue(skills.useSkill(p, target, null, null)); assertEquals(100, p.nPoint.hp);
    }
    @Test public void legacyBossDamageReportCannotInflateLifeStealOrReflection() {
        Player p = player(); Player target = new CombatPlayer() {
            @Override public int injured(Player attacker, int damage, boolean piercing, boolean mob) {
                super.injured(attacker, damage, piercing, mob); return damage;
            }
        };
        initialize(target, arena); target.isBoss = true; target.typePk = ConstPlayer.PK_ALL;
        target.nPoint.hp = 10; target.nPoint.tlPST = 50; p.nPoint.hp = 100; p.nPoint.tlHutHp = 50;
        ((FixedPoints)p.nPoint).damage = 1000000000; select(p, Skill.DRAGON, 1);
        assertTrue(skills.useSkill(p, target, null, null)); assertEquals(100, p.nPoint.hp);
    }
    @Test public void suicideBossUsesBossDeathLifecycle() {
        class SuicideBoss extends nro.models.boss.Boss {
            int deaths;
            SuicideBoss() {
                super(-900999, nro.models.boss.BossData.builder().name("fixture")
                        .typeHp(HP_NORMAL).typeDame(DAME_NORMAL).hp(new int[][]{{1000}}).dame(1)
                        .outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build());
            }
            @Override public void die() { deaths++; super.die(); }
            @Override public void rewards(Player attacker) { }
            @Override public void initTalk() { }
            @Override public void idle() { }
            @Override public void checkPlayerDie(Player player) { }
        }
        SuicideBoss boss = new SuicideBoss();
        try {
            initialize(boss, arena); Skill s = select(boss, Skill.TU_SAT, 3); boss.playerSkill.prepareTuSat = true;
            skills.handleTuSat(boss, s); assertEquals(1, boss.deaths); assertTrue(boss.isDie());
        } finally {
            arena.removePlayer(boss); nro.models.boss.BossManager.gI().removeBoss(boss);
        }
    }
    @Test public void whistleRefreshDoesNotStackHealOrReleaseEnemyRope() {
        Player caster = player(), ally = player(), enemy = player(), victim = player();
        caster.gender = ConstPlayer.NAMEC; caster.cFlag = ally.cFlag = 1; enemy.cFlag = 2;
        tie(enemy, victim, System.currentTimeMillis(), 10000);
        select(caster, Skill.HUYT_SAO, 3); skills.useSkillHuytSao(caster);
        assertEquals(1400, ally.nPoint.hp); assertTrue(enemy.effectSkill.useTroi); assertTrue(victim.effectSkill.anTroi);
        ally.nPoint.hp = 700; skills.useSkillHuytSao(caster);
        assertEquals(700, ally.nPoint.hp); assertEquals(1400, ally.nPoint.hpMax);
    }
    @Test public void whistleAtHighHpDoesNotOverflow() {
        Player caster = player(), ally = player(); caster.gender = ConstPlayer.NAMEC;
        ally.nPoint.hp = ally.nPoint.hpg = ally.nPoint.hpMax = 2000000000;
        select(caster, Skill.HUYT_SAO, 3); skills.useSkillHuytSao(caster);
        assertEquals(Integer.MAX_VALUE, ally.nPoint.hp); assertEquals(Integer.MAX_VALUE, ally.nPoint.hpMax);
    }
    @Test public void weakerWhistlePreservesHealthPercentageWithoutDoubleClamping() {
        Player caster = player(), ally = player(); caster.gender = ConstPlayer.NAMEC;
        Skill s = select(caster, Skill.HUYT_SAO, 3); s.point = 7;
        skills.useSkillHuytSao(caster); assertEquals(2000, ally.nPoint.hp);
        s.point = 1; skills.useSkillHuytSao(caster);
        assertEquals(1400, ally.nPoint.hp); assertEquals(1400, ally.nPoint.hpMax);
    }
    @Test public void replacingPlayerRopeCannotBeCancelledByPreviousCaster() {
        Player a = player(), b = player(), victim = player(); long now = System.currentTimeMillis();
        tie(a, victim, now, 10000); tie(b, victim, now, 10000); EffectSkillService.gI().removeUseTroi(a);
        assertTrue(victim.effectSkill.anTroi); assertSame(b, victim.effectSkill.plTroi);
        assertTrue(b.effectSkill.useTroi); assertFalse(a.effectSkill.useTroi);
    }
    @Test public void incomingRopeExpiresWithoutCasterUpdate() {
        Player caster = player(), victim = player(); tie(caster, victim, System.currentTimeMillis() - 2000, 1000);
        victim.effectSkill.update(); assertFalse(victim.effectSkill.anTroi); assertFalse(caster.effectSkill.useTroi);
    }
    @Test public void deathClearsIncomingRopeAndCharge() {
        Player caster = player(), victim = player(); tie(caster, victim, System.currentTimeMillis(), 10000);
        victim.effectSkill.isCharging = true; victim.effectSkill.removeSkillEffectWhenDie();
        assertFalse(victim.effectSkill.anTroi); assertFalse(caster.effectSkill.useTroi); assertFalse(victim.effectSkill.isCharging);
    }
    @Test public void changingMapsClearsBothSidesOfRope() {
        Player caster = player(), victim = player(); tie(caster, victim, System.currentTimeMillis(), 10000);
        MapService.gI().goToMap(victim, other);
        assertFalse(victim.effectSkill.anTroi); assertFalse(caster.effectSkill.useTroi); assertSame(other, victim.zone);
    }
    @Test public void replacingMobRopeCannotBeCancelledByPreviousCaster() {
        Player a = player(), b = player(); Mob target = mob(arena, 100); long now = System.currentTimeMillis();
        target.effectSkill.setTroi(a, now, 10000); target.effectSkill.setTroi(b, now, 10000);
        EffectSkillService.gI().removeUseTroi(a);
        assertTrue(target.effectSkill.isAnTroi); assertSame(b, target.effectSkill.plTroi);
        assertTrue(b.effectSkill.useTroi); assertFalse(a.effectSkill.useTroi);
    }
    @Test public void mafubaPreventsPlayerAndMobActions() {
        Player caster = player(), target = player(); select(target, Skill.DRAGON, 1);
        EffectSkillService.gI().setMafuba(target, System.currentTimeMillis(), 10000, caster, 1);
        assertTrue(target.effectSkill.isHaveEffectSkill()); assertFalse(skills.useSkill(target, null, mob(arena, 100), null));
        Mob m = mob(arena, 100); m.effectSkill.setMafuba(System.currentTimeMillis(), 10000, 1, caster);
        assertTrue(m.effectSkill.isHaveEffectSkill());
    }
    @Test public void mafubaStopsDamageWhenCasterLeavesTheZone() {
        Player caster = player(), target = player();
        EffectSkillService.gI().setMafuba(target, System.currentTimeMillis(), 10000, caster, 1);
        target.effectSkill.lastTimeBurn = 0; caster.zone = other; target.effectSkill.update();
        assertEquals(1000, target.nPoint.hp); assertFalse(target.effectSkill.isMafuba);
        Mob m = mob(arena, 100); m.effectSkill.setMafuba(System.currentTimeMillis(), 10000, 1, caster);
        m.effectSkill.update(); assertEquals(1000, m.point.hp); assertFalse(m.effectSkill.isMafuba);
    }
    @Test public void mafubaStillDamagesLivingTargetsInTheSameZone() {
        Player caster = player(), target = player();
        EffectSkillService.gI().setMafuba(target, System.currentTimeMillis(), 10000, caster, 1);
        target.effectSkill.lastTimeBurn = 0; target.effectSkill.update();
        assertEquals(900, target.nPoint.hp); assertTrue(target.effectSkill.isMafuba);
    }
    @Test public void stunnedPlayerCannotStartUnfocusedBeamOrSpendItsMana() {
        Player p = player(); Skill base = select(p, Skill.SUPER_KAME, 3);
        nro.models.skill.SkillNotFocus beam = new nro.models.skill.SkillNotFocus(base);
        p.playerSkill.skills.set(0, beam); p.playerSkill.skillSelect = beam; p.effectSkill.isStun = true;
        skills.useSKillNotFocus(p, Skill.SUPER_KAME, (short)100, (short)100, (byte)1, (short)100, (short)100);
        assertEquals(1000, p.nPoint.mp); assertEquals(0, beam.lastTimeUseThisSkill);
    }
    @Test public void solarFlareStunsFlaggedTargetsAndLiveMobsButNotItsMaster() {
        Player target = player(), master = player(); Pet pet = pet(master);
        pet.cFlag = 1; master.cFlag = target.cFlag = 2; select(pet, Skill.THAI_DUONG_HA_SAN, 3);
        Mob alive = mob(arena, 100), dead = mob(arena, 100); dead.point.hp = 0;
        skills.useSkillThaiDuong(pet);
        assertTrue(target.effectSkill.isStun); assertFalse(master.effectSkill.isStun);
        assertTrue(alive.effectSkill.isStun); assertFalse(dead.effectSkill.isStun); assertEquals(990, pet.nPoint.mp);
    }
    @Test public void successfulFusionExitsPetAndSetsMasterFusionState() {
        Player master = player(); Pet pet = pet(master); pet.status = Pet.ATTACK;
        pet.changeStatus(Pet.FUSION);
        assertEquals(Pet.FUSION, pet.status); assertEquals(ConstPlayer.LUONG_LONG_NHAT_THE, master.fusion.typeFusion);
        assertFalse(arena.getHumanoids().contains(pet));
    }
    @Test public void masterCannotFuseWithPetWhileDeadOrPetIsGoingHome() {
        Player master = player(); Pet pet = pet(master); master.nPoint.hp = 0;
        pet.fusion(false); assertEquals(0, master.fusion.typeFusion);
        master.nPoint.hp = 1000; pet.goHome(); pet.fusion2(true);
        assertEquals(0, master.fusion.typeFusion); assertEquals(Pet.GOHOME, pet.status);
    }
    @Test public void petAngerIsPerPetAndFollowResetsIt() throws Exception {
        Player master = player(); Pet a = pet(master), b = pet(player()); a.angry(player());
        assertEquals(true, field(a, "angry")); assertEquals(false, field(b, "angry"));
        a.changeStatus(Pet.FOLLOW); assertEquals(false, field(a, "angry"));
    }
    @Test public void failedFusionKeepsCurrentPetStatus() throws Exception {
        Player master = player(); Pet pet = pet(master); pet.status = Pet.ATTACK;
        field(pet, "lastTimeUnfusion", System.currentTimeMillis()); pet.changeStatus(Pet.FUSION);
        assertEquals(Pet.ATTACK, pet.status); assertEquals(0, master.fusion.typeFusion);
    }
    @Test public void goHomeImmediatelyStopsCombatAndCompletesFromUpdate() throws Exception {
        Player master = player(); Pet pet = pet(master); pet.status = Pet.ATTACK; Mob m = mob(arena, 100);
        pet.changeStatus(Pet.GOHOME); assertEquals(Pet.GOHOME, pet.status);
        pet.update(); assertEquals(1000, m.point.hp); assertSame(arena, pet.zone);
        pet.changeStatus(Pet.ATTACK); assertEquals(Pet.GOHOME, pet.status);
        field(pet, "timeGoHome", 0L); pet.update(); assertEquals(21, pet.zone.map.mapId);
        pet.update(); assertEquals(21, pet.zone.map.mapId); assertEquals(Pet.GOHOME, pet.status);
    }
    @Test public void parkedOrFusedPetNeverJoinsMastersRestrictedMap() {
        Player master = player(); Pet pet = pet(master); master.zone = MapService.gI().getMapById(21).zones.get(0);
        pet.status = Pet.GOHOME; pet.joinMapMaster(); assertSame(arena, pet.zone);
        pet.status = Pet.FUSION; pet.joinMapMaster(); assertSame(arena, pet.zone);
    }
    @Test public void disposedPetHasNoPendingHomeThread() {
        Pet pet = pet(player()); pet.goHome(); pet.dispose(); pet.update(); assertNull(pet.master);
    }
    @Test public void petKaiokenIgnoresStalePlayerTargetAndHitsOnlyMob() throws Exception {
        Pet pet = pet(player()); Skill kaioken = pet.playerSkill.skills.get(2); kaioken.skillId = 9;
        Player stale = player(); stale.typePk = ConstPlayer.PK_ALL; stale.zone = other;
        field(pet, "playerAttack", stale); Mob m = mob(arena, 100);
        assertTrue(special(pet)); assertEquals(900, m.point.hp); assertEquals(1000, stale.nPoint.hp);
    }
    @Test public void protectingPetWithLockedRangedSkillApproachesAndUsesMelee() {
        Pet pet = pet(player()); pet.status = Pet.PROTECT; Mob m = mob(arena, 250);
        pet.update(); assertEquals(900, m.point.hp); assertEquals(990, pet.nPoint.mp);
    }
    @Test public void simultaneousLethalBossHitsOnlyRewardOneKiller() throws Exception {
        var ready=new java.util.concurrent.CountDownLatch(2);
        class ContendedBoss extends nro.models.boss.Boss {
            final java.util.concurrent.atomic.AtomicInteger rewards=new java.util.concurrent.atomic.AtomicInteger();
            final java.util.concurrent.atomic.AtomicInteger deaths=new java.util.concurrent.atomic.AtomicInteger();
            ContendedBoss() {
                super(-900998,nro.models.boss.BossData.builder().name("fixture").typeHp(HP_NORMAL)
                        .typeDame(DAME_NORMAL).hp(new int[][]{{1000}}).dame(1)
                        .outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build());
            }
            @Override protected int methodBeforeGetDamage(int damage,Player attacker) {
                ready.countDown();try {assertTrue(ready.await(5,java.util.concurrent.TimeUnit.SECONDS));}
                catch(InterruptedException error){Thread.currentThread().interrupt();throw new AssertionError(error);}
                return damage;
            }
            @Override public void rewards(Player attacker){assertFalse(Thread.holdsLock(nPoint));rewards.incrementAndGet();}
            @Override protected void notifyPlayeKill(Player attacker){}
            @Override public void die(){deaths.incrementAndGet();super.die();}
            @Override public void initTalk(){}
            @Override public void idle(){}
            @Override public void checkPlayerDie(Player attacker){}
        }
        ContendedBoss boss=new ContendedBoss();var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            initialize(boss,arena);boss.nPoint.hp=10;Player a=player(),b=player();
            var first=pool.submit(()->boss.injured(a,100,true,false));
            var second=pool.submit(()->boss.injured(b,100,true,false));
            int damage=first.get(10,java.util.concurrent.TimeUnit.SECONDS)+second.get(10,java.util.concurrent.TimeUnit.SECONDS);
            assertEquals(1,boss.rewards.get());assertEquals(1,boss.deaths.get());assertEquals(10,damage);
        } finally {
            pool.shutdownNow();assertTrue(pool.awaitTermination(5,java.util.concurrent.TimeUnit.SECONDS));
            arena.removePlayer(boss);nro.models.boss.BossManager.gI().removeBoss(boss);
        }
    }
    @Test public void bossPhaseRewardCannotRepeatWhileTheFirstLethalHitIsStillFinishing() throws Exception {
        var rewarding=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);
        class PhaseBoss extends nro.models.boss.Boss {
            final java.util.concurrent.atomic.AtomicInteger rewards=new java.util.concurrent.atomic.AtomicInteger();
            PhaseBoss(){super(-900997,nro.models.boss.BossData.builder().name("fixture").typeHp(HP_NORMAL).typeDame(DAME_NORMAL).hp(new int[][]{{1000}}).dame(1).outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build());typeBosses=List.of(1,2);bossType=1;}
            @Override public void rewards(Player p){if(rewards.incrementAndGet()==1){rewarding.countDown();try{assertTrue(release.await(10,java.util.concurrent.TimeUnit.SECONDS));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}}}
            @Override protected void notifyPlayeKill(Player p){}
            @Override public void initTalk(){} @Override public void idle(){} @Override public void checkPlayerDie(Player p){}
        }
        PhaseBoss boss=new PhaseBoss();var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            initialize(boss,arena);Player a=player(),b=player();
            var first=pool.submit(()->boss.injured(a,10000,true,false));assertTrue(rewarding.await(5,java.util.concurrent.TimeUnit.SECONDS));
            var second=pool.submit(()->boss.injured(b,10000,true,false));assertEquals(0,(int)second.get(5,java.util.concurrent.TimeUnit.SECONDS));
            release.countDown();assertEquals(999,(int)first.get(5,java.util.concurrent.TimeUnit.SECONDS));assertEquals(1,boss.rewards.get());assertEquals(1,boss.nPoint.hp);
        } finally {release.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(5,java.util.concurrent.TimeUnit.SECONDS));arena.removePlayer(boss);nro.models.boss.BossManager.gI().removeBoss(boss);}
    }

    @Test public void simultaneousPlayerHitsOnlyRunOneDeathCallback() throws Exception {
        CombatPlayer target=player();target.nPoint.hp=10;var ready=new java.util.concurrent.CountDownLatch(2);
        target.nPoint=new FixedPoints(target){@Override public int subDameInjureWithDeff(int damage){ready.countDown();try{assertTrue(ready.await(5,java.util.concurrent.TimeUnit.SECONDS));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}return damage;}};
        target.nPoint.hp=10;var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->target.injured(null,100,true,false));var b=pool.submit(()->target.injured(null,100,true,false));
            assertEquals(10,a.get(10,java.util.concurrent.TimeUnit.SECONDS)+b.get(10,java.util.concurrent.TimeUnit.SECONDS));assertEquals(1,target.deaths);
        } finally {pool.shutdownNow();assertTrue(pool.awaitTermination(5,java.util.concurrent.TimeUnit.SECONDS));}
    }

    @Test public void pendingBossPhaseCreatesOneWorkerAndRejectsFurtherDamage() throws Exception {
        var changing=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);var announced=new java.util.concurrent.CountDownLatch(1);
        class PhaseBoss extends nro.models.boss.Boss {
            final java.util.concurrent.atomic.AtomicInteger phases=new java.util.concurrent.atomic.AtomicInteger();
            PhaseBoss(){super(-900996,nro.models.boss.BossData.builder().name("fixture").typeHp(HP_NORMAL).typeDame(DAME_NORMAL).hp(new int[][]{{1000}}).dame(1).outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build());typeBosses=List.of(1,2);bossType=1;TIME_LV_UP=1;}
            void tickPhase(){changingBoss();}
            @Override protected void changeBossAppear(){phases.incrementAndGet();changing.countDown();try{assertTrue(release.await(10,java.util.concurrent.TimeUnit.SECONDS));}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}}
            @Override protected void annouceBoss(){announced.countDown();}
            @Override public void rewards(Player p){assertFalse(Thread.holdsLock(nPoint));}
            @Override protected void notifyPlayeKill(Player p){}
            @Override public void initTalk(){} @Override public void idle(){} @Override public void checkPlayerDie(Player p){}
        }
        PhaseBoss boss=new PhaseBoss();
        try {
            initialize(boss,arena);Player attacker=player();assertEquals(999,boss.injured(attacker,10000,true,false));
            for(int attempt=0;attempt<20;attempt++)boss.tickPhase();assertTrue(changing.await(5,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(0,boss.injured(attacker,10000,true,false));assertEquals(1,boss.nPoint.hp);
            for(int attempt=0;attempt<20;attempt++)boss.tickPhase();assertEquals(1,boss.phases.get());
        } finally {release.countDown();assertTrue(announced.await(5,java.util.concurrent.TimeUnit.SECONDS));arena.removePlayer(boss);nro.models.boss.BossManager.gI().removeBoss(boss);}
    }

    @Test public void phaseRewardFailureStillAdvancesLifecycleWithoutAllowingASecondClaim() {
        class PhaseBoss extends nro.models.boss.Boss {
            int claims;
            PhaseBoss(){super(-900995,nro.models.boss.BossData.builder().name("fixture").typeHp(HP_NORMAL).typeDame(DAME_NORMAL).hp(new int[][]{{1000}}).dame(1).outfit(new short[]{0,0,0}).skillTemp(new int[][]{}).build());typeBosses=List.of(1,2);bossType=1;}
            boolean waitingForNextPhase(){return status==IDLE;}
            @Override public void rewards(Player p){assertFalse(Thread.holdsLock(nPoint));claims++;throw new IllegalStateException("Synthetic phase reward failure");}
            @Override public void initTalk(){} @Override public void idle(){} @Override public void checkPlayerDie(Player p){}
        }
        PhaseBoss boss=new PhaseBoss();
        try {
            initialize(boss,arena);Player attacker=player();
            assertThrows(IllegalStateException.class,()->boss.injured(attacker,10000,true,false));
            assertTrue(boss.waitingForNextPhase());assertEquals(1,boss.nPoint.hp);assertEquals(1,boss.claims);
            assertEquals(0,boss.injured(attacker,10000,true,false));assertEquals(1,boss.claims);
        } finally {arena.removePlayer(boss);nro.models.boss.BossManager.gI().removeBoss(boss);}
    }

}
