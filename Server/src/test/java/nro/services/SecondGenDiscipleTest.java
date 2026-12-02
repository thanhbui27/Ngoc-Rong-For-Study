package nro.services;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import nro.consts.ConstItem;
import nro.consts.ConstMap;
import nro.consts.ConstMob;
import nro.consts.ConstPlayer;
import nro.jdbc.daos.PlayerDAO;
import nro.manager.MiniPetManager;
import nro.manager.PetFollowManager;
import nro.models.intrinsic.Intrinsic;
import nro.models.item.FlagBag;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.item.ItemTime;
import nro.models.item.MinipetTemplate;
import nro.models.map.ItemMap;
import nro.models.map.Map;
import nro.models.map.Zone;
import nro.models.mob.Hirudegarn;
import nro.models.mob.Mob;
import nro.models.npc.specialnpc.MabuEgg;
import nro.models.npc.specialnpc.MagicTree;
import nro.models.player.MiniPet;
import nro.models.player.NPoint;
import nro.models.player.Pet;
import nro.models.player.PetFollow;
import nro.models.player.Player;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.skill.SkillNotFocus;
import nro.models.skill.SkillTemplate;
import nro.models.task.SubTaskMain;
import nro.models.task.TaskMain;
import nro.power.PowerLimit;
import nro.power.PowerLimitManager;
import nro.server.Manager;
import nro.server.io.Message;
import nro.server.io.Session;
import nro.services.func.SummonDragon;
import nro.services.func.UseItem;
import nro.utils.SkillUtil;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

public class SecondGenDiscipleTest extends nro.support.ItemTestCase {

    private List<ItemTemplate> savedTemplates;
    private List<ItemOptionTemplate> savedOptions;
    private List<NClass> savedNClasses;
    private List<PowerLimit> savedLimits;
    private List<FlagBag> savedFlags;
    private List<PetFollow> savedPetFollows;
    private MinipetTemplate addedMiniPet;
    private nro.server.ServerManager savedServer;

    private static class QuietPlayer extends Player {
        final List<Message> sent = new ArrayList<>();

        @Override
        public int version() {
            return 239;
        }

        @Override
        public boolean isAdmin() {
            return false;
        }

        @Override
        public void sendMessage(Message message) {
            if (message != null) {
                sent.add(message);
            }
        }
    }

    @Before
    public void setup() throws Exception {
        savedTemplates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        savedNClasses = new ArrayList<>(Manager.NCLASS);
        savedLimits = new ArrayList<>(PowerLimitManager.getInstance().getPowers());
        savedFlags = new ArrayList<>(Manager.FLAGS_BAGS);
        savedPetFollows = new ArrayList<>(PetFollowManager.gI().getList());

        var serverField = nro.server.ServerManager.class.getDeclaredField("instance");
        serverField.setAccessible(true);
        savedServer = (nro.server.ServerManager) serverField.get(null);
        nro.server.ServerManager offlineServer = new nro.server.ServerManager();
        offlineServer.setAttributeManager(new nro.attr.AttributeManager());
        serverField.set(null, offlineServer);

        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_OPTION_TEMPLATES.clear();
        for (int id = 0; id <= 3200; id++) {
            ItemTemplate t = new ItemTemplate();
            t.id = (short) id;
            t.type = 27;
            t.gender = 3;
            t.name = "item" + id;
            t.description = "";
            t.iconID = 15359;
            t.part = -1;
            Manager.ITEM_TEMPLATES.add(t);
        }
        Manager.ITEM_TEMPLATES.get(ConstItem.BINH_HUT_NANG_LUONG).name = "Bình hút năng lượng";
        Manager.ITEM_TEMPLATES.get(ConstItem.DOI_DE_TU_2).name = "Đổi đệ tử 2";
        Manager.ITEM_TEMPLATES.get(759).name = "Nâng kỹ năng 4 đệ tử";

        // Equipment fixtures: armor (type 0), back (type 11), pet follow (type 72), mount (type 23)
        ItemTemplate armor = Manager.ITEM_TEMPLATES.get(0);
        armor.type = 0;
        armor.gender = 3;
        armor.part = 10;

        ItemTemplate back = Manager.ITEM_TEMPLATES.get(1000);
        back.type = 11;
        back.gender = 3;
        back.part = 99;

        ItemTemplate petFollowItem = Manager.ITEM_TEMPLATES.get(1001);
        petFollowItem.type = 72;
        petFollowItem.gender = 3;

        ItemTemplate mountItem = Manager.ITEM_TEMPLATES.get(349);
        mountItem.type = 23;
        mountItem.gender = 3;
        mountItem.part = -1;
        mountItem.iconID = 15360;

        ItemTemplate miniPetItem = Manager.ITEM_TEMPLATES.get(1003);
        miniPetItem.type = 21;
        miniPetItem.gender = 3;
        miniPetItem.part = -1;
        miniPetItem.iconID = 15359;

        for (int id = 0; id <= 300; id++) {
            Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "#", 0));
        }
        Manager.ITEM_OPTION_TEMPLATES.get(ConstItem.OPTION_KILIS).name = "# Kilis";

        Manager.FLAGS_BAGS.clear();
        FlagBag fb = new FlagBag();
        fb.id = 99;
        fb.iconId = 15359;
        fb.iconEffect = new short[] { 15359 };
        Manager.FLAGS_BAGS.add(fb);

        PetFollowManager.gI().getList().clear();
        PetFollow pf = new PetFollow(1001, 15359, 32, 32, (byte) 2);
        PetFollowManager.gI().getList().add(pf);

        addedMiniPet = new MinipetTemplate(1003, (short) 946, (short) 947, (short) 948);
        MiniPetManager.gI().add(addedMiniPet);

        PowerLimitManager.getInstance().getPowers().clear();
        for (int i = 0; i <= 10; i++) {
            PowerLimitManager.getInstance().add(PowerLimit.builder()
                    .id(i)
                    .power(100_000_000_000L)
                    .hp(575_000)
                    .mp(575_000)
                    .damage(26_000)
                    .defense(2_600)
                    .critical(10)
                    .build());
        }

        ensureSkillsInitialized();
    }

    private final List<SkillTemplate[]> addedSkillTemplates = new ArrayList<>();

    private void ensureSkillsInitialized() throws Exception {
        if (Manager.NCLASS.size() < 3) {
            Manager.NCLASS.clear();
            for (int c = 0; c < 3; c++) {
                NClass nc = new NClass();
                nc.classId = (byte) c;
                nc.name = "Class" + c;
                Manager.NCLASS.add(nc);
            }
        }
        // Trigger SkillUtil class init so its static NClass references exist, then populate missing templates on those exact NClass objects.
        var fTD = SkillUtil.class.getDeclaredField("nClassTD");
        var fNM = SkillUtil.class.getDeclaredField("nClassNM");
        var fXD = SkillUtil.class.getDeclaredField("nClassXD");
        fTD.setAccessible(true);
        fNM.setAccessible(true);
        fXD.setAccessible(true);
        NClass[] classes = { (NClass) fTD.get(null), (NClass) fNM.get(null), (NClass) fXD.get(null) };
        int[][] classSkillIds = {
                { Skill.DRAGON, Skill.KAMEJOKO, Skill.THAI_DUONG_HA_SAN, Skill.KAIOKEN, Skill.KHIEN_NANG_LUONG, Skill.SUPER_KAME },
                { Skill.DEMON, Skill.MASENKO, Skill.DE_TRUNG, Skill.MAFUBA },
                { Skill.GALICK, Skill.ANTOMIC, Skill.TAI_TAO_NANG_LUONG, Skill.BIEN_KHI, Skill.SUPER_ANTOMIC }
        };
        short nextSkillId = 900;
        for (int c = 0; c < 3; c++) {
            NClass nc = classes[c];
            for (int sid : classSkillIds[c]) {
                if (nc.getSkillTemplate(sid) == null) {
                    SkillTemplate st = new SkillTemplate();
                    st.id = (byte) sid;
                    st.classId = (byte) c;
                    st.name = "Skill" + sid;
                    st.maxPoint = 7;
                    st.manaUseType = (byte) (sid >= 24 ? 1 : 0);
                    for (int lv = 1; lv <= 7; lv++) {
                        Skill s = new Skill();
                        s.template = st;
                        s.skillId = nextSkillId++;
                        s.point = lv;
                        s.manaUse = 10;
                        s.coolDown = 1000;
                        s.damage = (short) (100 * lv);
                        s.dx = 150;
                        s.dy = 80;
                        st.skillss.add(s);
                    }
                    nc.skillTemplatess.add(st);
                }
            }
        }
    }

    @After
    public void cleanup() {
        Manager.ITEM_TEMPLATES.clear();
        Manager.ITEM_TEMPLATES.addAll(savedTemplates);
        Manager.ITEM_OPTION_TEMPLATES.clear();
        Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        if (!savedNClasses.isEmpty()) {
            Manager.NCLASS.clear();
            Manager.NCLASS.addAll(savedNClasses);
        }
        PowerLimitManager.getInstance().getPowers().clear();
        PowerLimitManager.getInstance().getPowers().addAll(savedLimits);
        Manager.FLAGS_BAGS.clear();
        Manager.FLAGS_BAGS.addAll(savedFlags);
        PetFollowManager.gI().getList().clear();
        PetFollowManager.gI().getList().addAll(savedPetFollows);
        if (addedMiniPet != null) {
            MiniPetManager.gI().remove(addedMiniPet);
        }
        try {
            var serverField = nro.server.ServerManager.class.getDeclaredField("instance");
            serverField.setAccessible(true);
            serverField.set(null, savedServer);
        } catch (Exception ignored) {
        }
    }

    private Zone createZone(int mapId) {
        Map map = new Map(mapId, "Map" + mapId, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, new int[20][30], new int[] { 1 }, 1, false, 30,
                new ArrayList<>(), new ArrayList<>());
        return map.zones.get(0);
    }

    private QuietPlayer createPlayer(long id, Zone zone) {
        QuietPlayer p = new QuietPlayer();
        p.id = id;
        p.name = "player" + id;
        p.gender = ConstPlayer.TRAI_DAT;
        p.loaded = true;
        p.zone = zone;
        zone.addPlayer(p);
        p.nPoint.power = 50_000_000_000L;
        p.nPoint.hpg = 100_000;
        p.nPoint.mpg = 100_000;
        p.nPoint.dameg = 10_000;
        p.nPoint.limitPower = 7;
        p.nPoint.initPowerLimit();
        p.nPoint.calPoint();
        p.nPoint.setFullHpMp();
        for (int i = 0; i < 13; i++) {
            p.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
        for (int i = 0; i < 20; i++) {
            p.inventory.itemsBag.add(ItemService.gI().createItemNull());
            p.inventory.itemsBox.add(ItemService.gI().createItemNull());
        }
        return p;
    }

    private Pet createMabuPet(Player master, long power) {
        Pet pet = new Pet(master);
        pet.id = -master.id;
        pet.name = "$Mabư";
        pet.gender = ConstPlayer.XAYDA;
        pet.isMabu = true;
        pet.nPoint.power = power;
        pet.nPoint.tiemNang = 987_654_321L;
        pet.nPoint.limitPower = 7;
        pet.nPoint.initPowerLimit();
        pet.nPoint.hpg = 575_000;
        pet.nPoint.mpg = 575_000;
        pet.nPoint.dameg = 26_000;
        pet.nPoint.defg = 2_504;
        pet.nPoint.critg = 3;
        pet.nPoint.stamina = 1000;
        pet.nPoint.maxStamina = 1000;
        for (int i = 0; i < 6; i++) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
        pet.playerSkill.skills.add(SkillUtil.createSkill(Skill.DRAGON, 1));
        pet.playerSkill.skills.add(SkillUtil.createSkill(Skill.KAMEJOKO, 1));
        pet.playerSkill.skills.add(SkillUtil.createSkill(Skill.KAIOKEN, 1));
        pet.playerSkill.skills.add(SkillUtil.createSkill(Skill.BIEN_KHI, 1));
        pet.nPoint.calPoint();
        pet.nPoint.setFullHpMp();
        master.pet = pet;
        return pet;
    }

    private Item bottleWithKilis(int kilis) {
        Item b = PetService.gI().createKilisBottle();
        for (ItemOption io : b.itemOptions) {
            if (io.optionTemplate.id == ConstItem.OPTION_KILIS) {
                io.param = kilis;
            }
        }
        return b;
    }

    @Test
    public void bottleIsNonTradableAndNeverStacksAcrossBagOrBox() {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(10, zone);
        Item b1 = bottleWithKilis(0);
        Item b2 = bottleWithKilis(0);
        Item b3 = bottleWithKilis(1500);

        assertFalse("Bottle must not be consignable", b1.canConsign());
        assertTrue(b1.itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 30));

        assertTrue(InventoryService.gI().addItemBag(p, b1, 99));
        assertTrue(InventoryService.gI().addItemBag(p, b2, 99));
        assertTrue(InventoryService.gI().addItemBag(p, b3, 99));

        long bottleSlots = p.inventory.itemsBag.stream().filter(PetService.gI()::isKilisBottle).count();
        assertEquals("Bottles must never stack even with identical progress", 3, bottleSlots);
        p.inventory.itemsBag.stream().filter(PetService.gI()::isKilisBottle)
                .forEach(item -> assertEquals(1, item.quantity));

        // Move one to box and back: progress preserved and never merged
        InventoryService.gI().itemBagToBox(p, 2);
        Item boxed = p.inventory.itemsBox.get(0);
        assertTrue(PetService.gI().isKilisBottle(boxed));
        assertEquals(1500, PetService.gI().getBottleKilis(boxed));
        InventoryService.gI().itemBoxToBodyOrBag(p, 0);
        assertEquals(3, p.inventory.itemsBag.stream().filter(PetService.gI()::isKilisBottle).count());
        assertEquals(1500, PetService.gI().getBottleKilis(p.inventory.itemsBag.get(2)));
    }

    @Test
    public void hirudegarnEligibilityBoundaryAndFinalPhaseParticipantDrops() {
        Zone zone = createZone(126);
        QuietPlayer mabuUnder = createPlayer(1, zone);
        createMabuPet(mabuUnder, 39_999_999_999L);

        QuietPlayer mabuExact = createPlayer(2, zone);
        createMabuPet(mabuExact, 40_000_000_000L);

        QuietPlayer normalNoEgg = createPlayer(3, zone);
        Pet p3 = createMabuPet(normalNoEgg, 40_000_000_000L);
        p3.isMabu = false;

        QuietPlayer normalUnreadyEgg = createPlayer(4, zone);
        Pet p4 = createMabuPet(normalUnreadyEgg, 40_000_000_000L);
        p4.isMabu = false;
        normalUnreadyEgg.mabuEgg = new MabuEgg(normalUnreadyEgg, System.currentTimeMillis(), 60_000L);

        QuietPlayer normalReadyEgg = createPlayer(5, zone);
        Pet p5 = createMabuPet(normalReadyEgg, 40_000_000_000L);
        p5.isMabu = false;
        normalReadyEgg.mabuEgg = new MabuEgg(normalReadyEgg, System.currentTimeMillis() - 10_000L, 1_000L);

        QuietPlayer customBill = createPlayer(6, zone);
        Pet p6 = createMabuPet(customBill, 40_000_000_000L);
        p6.isMabu = false;
        p6.isBillNhi = true;
        customBill.mabuEgg = new MabuEgg(customBill, System.currentTimeMillis() - 10_000L, 1_000L);

        assertFalse(PetService.gI().isEligibleForDisciple2(mabuUnder));
        assertTrue(PetService.gI().isEligibleForDisciple2(mabuExact));
        assertFalse(PetService.gI().isEligibleForDisciple2(normalNoEgg));
        assertFalse(PetService.gI().isEligibleForDisciple2(normalUnreadyEgg));
        assertTrue(PetService.gI().isEligibleForDisciple2(normalReadyEgg));
        assertFalse(PetService.gI().isEligibleForDisciple2(customBill));

        Mob base = new Mob();
        base.tempId = ConstMob.HIRUDEGARN;
        base.point.setHpFull(10_000_000);
        base.point.setHP(10_000_000);
        Hirudegarn boss = new Hirudegarn(base);
        boss.zone = zone;
        boss.injured(mabuUnder, 1000, false);
        boss.injured(mabuExact, 1000, false);
        boss.injured(normalReadyEgg.pet, 1000, false); // pet hit attributes to master
        boss.injured(customBill, 1000, false);

        // Phases 0 and 1 must NOT drop bottles
        boss.setSysForTest((byte) 0);
        assertTrue(RewardService.gI().rollHirudegarnBottleRewards(boss, mabuExact, 300, 336, 1, 1).isEmpty());
        boss.setSysForTest((byte) 1);
        assertTrue(RewardService.gI().rollHirudegarnBottleRewards(boss, mabuExact, 300, 336, 1, 1).isEmpty());

        // Final phase (2): both eligible participants receive bottles, not only killer
        boss.setSysForTest((byte) 2);
        List<ItemMap> drops = RewardService.gI().rollHirudegarnBottleRewards(boss, mabuUnder, 300, 336, 1, 1);
        assertEquals(2, drops.size());
        assertTrue(drops.stream().anyMatch(d -> d.playerId == mabuExact.id
                && d.itemTemplate.id == ConstItem.BINH_HUT_NANG_LUONG));
        assertTrue(drops.stream().anyMatch(d -> d.playerId == normalReadyEgg.id
                && d.itemTemplate.id == ConstItem.BINH_HUT_NANG_LUONG));
        for (ItemMap drop : drops) {
            assertTrue(drop.options.stream().anyMatch(o -> o.optionTemplate.id == ConstItem.OPTION_KILIS && o.param == 0));
            assertTrue(drop.options.stream().anyMatch(o -> o.optionTemplate.id == 30));
        }

        boss.resetFight();
        assertTrue(boss.getParticipantIds().isEmpty());
        assertEquals(0, boss.getSys());
    }

    @Test
    public void kilisAbsorptionRulesCharmCapAnd3000Cap() {
        Zone map181 = createZone(ConstMap.SA_MAC_HOANG_VU);
        Zone wrongMap = createZone(52);
        QuietPlayer p = createPlayer(20, map181);
        Pet pet = createMabuPet(p, 40_000_000_000L);
        p.inventory.itemsBag.set(0, bottleWithKilis(2998));

        Mob cadicM = new Mob();
        cadicM.tempId = ConstMob.CADIC_M;
        cadicM.zone = map181;

        Mob wrongMob = new Mob();
        wrongMob.tempId = 1;
        wrongMob.zone = map181;

        Mob cadicInWrongMap = new Mob();
        cadicInWrongMap.tempId = ConstMob.CADIC_M;
        cadicInWrongMap.zone = wrongMap;

        long now = System.currentTimeMillis();
        // TDLT off -> no Kilis
        assertEquals(0, PetService.gI().tryAbsorbKilisOnKill(p, cadicM, 1, 1, now));
        assertEquals(2998, PetService.gI().getBottleKilis(p.inventory.itemsBag.get(0)));

        // TDLT expired -> no Kilis
        p.itemTime.isUseTDLT = true;
        p.itemTime.lastTimeUseTDLT = now - 120_000L;
        p.itemTime.timeTDLT = 60_000;
        assertEquals(0, PetService.gI().tryAbsorbKilisOnKill(p, cadicM, 1, 1, now));

        // TDLT active, wrong mob / wrong map -> no Kilis
        p.itemTime.lastTimeUseTDLT = now;
        p.itemTime.timeTDLT = 600_000;
        assertEquals(0, PetService.gI().tryAbsorbKilisOnKill(p, wrongMob, 1, 1, now));
        assertEquals(0, PetService.gI().tryAbsorbKilisOnKill(p, cadicInWrongMap, 1, 1, now));

        // Charm purchase: 5 gems / 10 min, max 60 min (6 buys = 30 gems, 7th rejected)
        p.inventory.gem = 35;
        for (int i = 0; i < 6; i++) {
            assertTrue(ItemTimeService.gI().buyKilisBoost(p));
        }
        assertEquals(5, p.inventory.gem);
        assertTrue(p.itemTime.timeKilisBoost >= ItemTime.TIME_KILIS_BOOST_MAX - 1000
                && p.itemTime.timeKilisBoost <= ItemTime.TIME_KILIS_BOOST_MAX);
        assertFalse("7th buy beyond 60m cap must fail without charging gems", ItemTimeService.gI().buyKilisBoost(p));
        assertEquals(5, p.inventory.gem);

        // Charm doubles probability (50/100 -> 100/100), NEVER doubles Kilis gained (+1 only)
        assertEquals(1, PetService.gI().tryAbsorbKilisOnKill(p, cadicM, 50, 100, System.currentTimeMillis()));
        assertEquals(2999, PetService.gI().getBottleKilis(p.inventory.itemsBag.get(0)));

        // Pet kill also credits master's bottle, up to 3000 max
        assertEquals(1, PetService.gI().tryAbsorbKilisOnKill(pet, cadicM, 1, 1, System.currentTimeMillis()));
        assertEquals(3000, PetService.gI().getBottleKilis(p.inventory.itemsBag.get(0)));

        // Never exceeds 3000
        assertEquals(0, PetService.gI().tryAbsorbKilisOnKill(p, cadicM, 1, 1, System.currentTimeMillis()));
        assertEquals(3000, PetService.gI().getBottleKilis(p.inventory.itemsBag.get(0)));
    }

    @Test
    public void exchangeValidatesConditionsScalesStatsAndPreventsDoubleConsumption() throws Exception {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(30, zone);
        Pet oldPet = createMabuPet(p, 55_000_000_000L);
        oldPet.nPoint.hpg = 575_000;
        oldPet.nPoint.mpg = 575_000;
        oldPet.nPoint.dameg = 26_000;
        oldPet.nPoint.defg = 2_504;
        oldPet.nPoint.critg = 3;
        oldPet.nPoint.tiemNang = 12_345_678_900L;

        // Unfinished bottle fails without consuming
        Item partial = bottleWithKilis(2999);
        p.inventory.itemsBag.set(0, partial);
        assertFalse(PetService.gI().exchangeToGen2Pet(p, partial, ConstPlayer.NAMEC));
        assertEquals(1, p.inventory.itemsBag.get(0).quantity);
        assertSame(oldPet, p.pet);

        // Equipped pet fails without consuming full bottle
        Item fullBottle = bottleWithKilis(3000);
        p.inventory.itemsBag.set(0, fullBottle);
        oldPet.inventory.itemsBody.set(0, ItemService.gI().createNewItem((short) 0, 1));
        assertFalse(PetService.gI().exchangeToGen2Pet(p, fullBottle, ConstPlayer.NAMEC));
        assertEquals(1, p.inventory.itemsBag.get(0).quantity);
        assertSame(oldPet, p.pet);

        // Unequip and fuse -> exchange safely unfuses and succeeds
        oldPet.inventory.itemsBody.set(0, ItemService.gI().createItemNull());
        p.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        oldPet.status = Pet.FUSION;

        // Concurrent attempts on same bottle: only one succeeds
        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch ready = new CountDownLatch(4);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger wins = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (PetService.gI().exchangeToGen2Pet(p, fullBottle, ConstPlayer.NAMEC)) {
                    wins.incrementAndGet();
                }
            }));
        }
        ready.await();
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, wins.get());
        assertEquals(ConstPlayer.NON_FUSION, p.fusion.typeFusion);
        assertFalse(p.inventory.itemsBag.get(0).isNotNullItem());
        assertNotNull(p.pet);
        assertTrue(p.pet.isGen2);
        assertFalse(p.pet.isBillNhi);
        assertFalse(p.pet.isMabu);
        assertEquals(ConstPlayer.NAMEC, p.pet.gender);
        assertEquals("$Kid Jiren", p.pet.name);
        assertEquals(876, p.pet.getHead());
        assertEquals(877, p.pet.getBody());
        assertEquals(878, p.pet.getLeg());
        assertEquals(40_000_000_000L, p.pet.nPoint.power);
        assertEquals(12_345_678_900L, p.pet.nPoint.tiemNang);
        assertEquals(747_500, p.pet.nPoint.hpg);
        assertEquals(747_500, p.pet.nPoint.mpg);
        assertEquals(33_800, p.pet.nPoint.dameg);
        assertEquals(3_255, p.pet.nPoint.defg);
        assertEquals(4, p.pet.nPoint.critg);
        assertEquals(Pet.GEN2_BODY_SLOTS, p.pet.inventory.itemsBody.size());
        assertEquals(5, p.pet.playerSkill.skills.size());
        assertEquals(-1, p.pet.playerSkill.skills.get(4).skillId);

        // Undertrained Gen2 pet can increasePoint up to 1.3x limit
        p.pet.nPoint.dameg = 28_000; // > old 26_000 cap, < new 33_800 cap
        p.pet.nPoint.increasePoint((byte) 2, (short) 10);
        assertEquals(28_010, p.pet.nPoint.dameg);

        // Fusion must NOT add an unverified +30% fusion bonus
        p.pet.nPoint.calPoint();
        int petHpNoFusion = p.pet.nPoint.hpMax;
        int petDameNoFusion = p.pet.nPoint.dame;
        p.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA2;
        p.pet.status = Pet.FUSION;
        p.nPoint.calPoint();
        assertEquals(petHpNoFusion, p.pet.nPoint.hpMax);
        assertEquals(petDameNoFusion, p.pet.nPoint.dame);
    }

    @Test
    public void skill5UnlockSuperDragonUpgradeAndSantaReroll() throws Exception {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(40, zone);
        createMabuPet(p, 40_000_000_000L);
        p.inventory.itemsBag.set(0, bottleWithKilis(3000));
        assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(0), ConstPlayer.XAYDA));
        assertEquals(1378, p.pet.getHead());
        assertEquals(1379, p.pet.getBody());
        assertEquals(1380, p.pet.getLeg());

        // Normal pet at 60B must NEVER unlock skill 5
        QuietPlayer normalOwner = createPlayer(41, zone);
        Pet normalPet = createMabuPet(normalOwner, 60_000_000_000L);
        normalPet.isMabu = false;
        normalPet.updatePower();
        assertEquals(4, normalPet.playerSkill.skills.size());

        // Gen2 pet below 60B stays locked
        p.pet.nPoint.power = 59_999_999_999L;
        p.pet.updatePower();
        assertEquals(-1, p.pet.playerSkill.skills.get(4).skillId);
        assertFalse(SummonDragon.canWishUpgradePetSkill5(p));
        assertEquals(7, SummonDragon.getBlackShenronWishes(p).length);

        // Gen2 pet at 60B unlocks skill 5 as SkillNotFocus
        p.pet.nPoint.power = 60_000_000_000L;
        p.pet.updatePower();
        Skill s5 = p.pet.playerSkill.skills.get(4);
        assertTrue(s5 instanceof SkillNotFocus);
        assertEquals(1, s5.point);
        assertTrue(s5.template.id == Skill.SUPER_KAME
                || s5.template.id == Skill.SUPER_ANTOMIC
                || s5.template.id == Skill.MAFUBA);

        // Book 759 (skill 4) must NOT touch skill 5
        Item book4 = ItemService.gI().createNewItem((short) 759, 1);
        p.inventory.itemsBag.set(1, book4);
        UseItem.gI().doItem(p, new Message((byte) -43, new byte[] { 0, 1, 1 }));
        assertEquals(2, p.pet.playerSkill.skills.get(3).point);
        assertEquals(1, p.pet.playerSkill.skills.get(4).point);

        // Super Dragon offers wish 8 and upgrades 1 -> 2 -> 3, then hides wish.
        assertTrue(SummonDragon.canWishUpgradePetSkill5(p));
        assertEquals(8, SummonDragon.getBlackShenronWishes(p).length);
        assertTrue(SummonDragon.getBlackShenronWishes(p)[7].contains("chiêu 5"));
        assertTrue(SkillUtil.upSkillPet5(p.pet.playerSkill.skills));
        assertTrue(p.pet.playerSkill.skills.get(4) instanceof SkillNotFocus);
        assertEquals(2, p.pet.playerSkill.skills.get(4).point);
        assertTrue(SkillUtil.upSkillPet5(p.pet.playerSkill.skills));
        assertEquals(3, p.pet.playerSkill.skills.get(4).point);
        assertFalse(SkillUtil.upSkillPet5(p.pet.playerSkill.skills));
        assertFalse(SummonDragon.canWishUpgradePetSkill5(p));
        assertEquals(7, SummonDragon.getBlackShenronWishes(p).length);

        // Santa reroll item (3119): keeps stats WITHOUT re-multiplying x1.3, resets skills to lv 1
        int hpgBefore = p.pet.nPoint.hpg;
        int dameBefore = p.pet.nPoint.dameg;
        Item reroll = ItemService.gI().createNewItem((short) ConstItem.DOI_DE_TU_2, 1);
        p.inventory.itemsBag.set(2, reroll);
        // Same planet allowed (Xayda -> Xayda)
        assertTrue(PetService.gI().rerollGen2Pet(p, reroll, ConstPlayer.XAYDA));
        assertFalse(p.inventory.itemsBag.get(2).isNotNullItem());
        assertEquals(hpgBefore, p.pet.nPoint.hpg);
        assertEquals(dameBefore, p.pet.nPoint.dameg);
        assertEquals(40_000_000_000L, p.pet.nPoint.power);
        assertEquals(1, p.pet.playerSkill.skills.get(3).point);
        assertEquals(-1, p.pet.playerSkill.skills.get(4).skillId);

        // Santa reroll rejected on non-Gen2 pet
        Item reroll2 = ItemService.gI().createNewItem((short) ConstItem.DOI_DE_TU_2, 1);
        normalOwner.inventory.itemsBag.set(0, reroll2);
        assertFalse(PetService.gI().rerollGen2Pet(normalOwner, reroll2, ConstPlayer.TRAI_DAT));
        assertEquals(1, normalOwner.inventory.itemsBag.get(0).quantity);

        // UseItem confirmation flow: stale / duplicate ACCEPT_USE_ITEM cannot execute twice
        p.inventory.itemsBag.set(0, ItemService.gI().createNewItem((short) ConstItem.DOI_DE_TU_2, 2));
        UseItem.gI().doItem(p, new Message((byte) -43, new byte[] { 0, 1, 0 })); // DO_USE_ITEM -> opens confirm
        assertEquals(2, p.inventory.itemsBag.get(0).quantity);
        UseItem.gI().doItem(p, new Message((byte) -43, new byte[] { 3, 1, 0 })); // ACCEPT_USE_ITEM -> executes once
        assertEquals(1, p.inventory.itemsBag.get(0).quantity);
        UseItem.gI().doItem(p, new Message((byte) -43, new byte[] { 3, 1, 0 })); // Duplicate ACCEPT -> ignored
        assertEquals(1, p.inventory.itemsBag.get(0).quantity);
    }

    @Test
    public void gen2PetEquipsBackPetAndMountSlotsWhileNormalPetRejectsThem() {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(50, zone);
        createMabuPet(p, 40_000_000_000L);
        Item back = ItemService.gI().createNewItem((short) 1000, 1);
        back.itemOptions.add(new ItemOption(50, 10)); // +10% dame
        Item petFollow = ItemService.gI().createNewItem((short) 1001, 1);
        petFollow.itemOptions.add(new ItemOption(77, 10)); // +10% hp
        Item mount = ItemService.gI().createNewItem((short) 349, 1);
        mount.itemOptions.add(new ItemOption(103, 10)); // +10% mp

        // Normal/Mabu pet must reject back, pet follow, and mount items
        p.inventory.itemsBag.set(0, back);
        p.inventory.itemsBag.set(1, petFollow);
        p.inventory.itemsBag.set(2, mount);
        InventoryService.gI().itemBagToPetBody(p, 0);
        InventoryService.gI().itemBagToPetBody(p, 1);
        InventoryService.gI().itemBagToPetBody(p, 2);
        assertSame(back, p.inventory.itemsBag.get(0));
        assertSame(petFollow, p.inventory.itemsBag.get(1));
        assertSame(mount, p.inventory.itemsBag.get(2));

        // Convert to Gen2 pet -> back (slot 6), pet follow (slot 7), and mount (slot 8) equip cleanly
        p.inventory.itemsBag.set(3, bottleWithKilis(3000));
        assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(3), ConstPlayer.TRAI_DAT));
        assertEquals(946, p.pet.getHead());
        assertEquals(947, p.pet.getBody());
        assertEquals(948, p.pet.getLeg());

        int baseHp = p.pet.nPoint.hpMax;
        int baseMp = p.pet.nPoint.mpMax;
        int baseDame = p.pet.nPoint.dame;
        // sendItemBags compacts bag slots after each equip, so the next item moves to index 0
        InventoryService.gI().itemBagToPetBody(p, 0); // back
        InventoryService.gI().itemBagToPetBody(p, 0); // petFollow
        InventoryService.gI().itemBagToPetBody(p, 0); // mount
        assertSame(back, p.pet.inventory.itemsBody.get(Pet.GEN2_SLOT_BACK));
        assertSame(petFollow, p.pet.inventory.itemsBody.get(Pet.GEN2_SLOT_PET));
        assertSame(mount, p.pet.inventory.itemsBody.get(Pet.GEN2_SLOT_MOUNT));
        assertEquals(99, p.pet.getFlagBag());
        assertNotNull(p.pet.getPetFollow());
        assertEquals(349, p.pet.getMount());
        assertTrue(p.pet.nPoint.dame > baseDame);
        assertTrue(p.pet.nPoint.hpMax > baseHp);
        assertTrue(p.pet.nPoint.mpMax > baseMp);

        // Unequip all three back to bag restores bag and clears visuals
        InventoryService.gI().itemPetBodyToBag(p, Pet.GEN2_SLOT_BACK);
        InventoryService.gI().itemPetBodyToBag(p, Pet.GEN2_SLOT_PET);
        InventoryService.gI().itemPetBodyToBag(p, Pet.GEN2_SLOT_MOUNT);
        assertEquals(-1, p.pet.getFlagBag());
        assertNull(p.pet.getPetFollow());
        assertEquals(-1, p.pet.getMount());
    }

    @Test
    public void mafubaAiMovesIntoCaptureRadiusWhenMobIsAt200Px() {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(51, zone);
        createMabuPet(p, 40_000_000_000L);
        p.inventory.itemsBag.set(0, bottleWithKilis(3000));
        assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(0), ConstPlayer.NAMEC));

        Skill mafuba = SkillUtil.createSkill(Skill.MAFUBA, 1);
        mafuba.lastTimeUseThisSkill = 0;
        p.pet.playerSkill.skills.set(4, mafuba);
        p.pet.zone = zone;
        p.pet.location.x = 100;
        p.pet.location.y = 336;
        p.pet.nPoint.mp = p.pet.nPoint.mpMax;

        Mob mob = new Mob();
        mob.zone = zone;
        mob.tempId = ConstMob.CADIC_M;
        mob.point.setHpFull(6_000_000);
        mob.point.setHP(6_000_000);
        mob.location.x = 300; // 200px away (> 50 + 115 = 165px Mafuba lv1 capture reach)
        mob.location.y = 336;
        zone.mobs.add(mob);

        assertTrue(p.pet.useSkill5());
        byte dir = (byte) (mob.location.x >= p.pet.location.x ? 1 : -1);
        int captureCenterX = p.pet.location.x + 50 * dir;
        int captureRadius = 100 + 15 * mafuba.point;
        assertTrue("Pet must move into Mafuba capture radius before casting (x=" + p.pet.location.x + ")",
                nro.utils.Util.getDistance(captureCenterX, p.pet.location.y, mob.location.x, mob.location.y) <= captureRadius);
    }

    @Test
    public void gen2PetMiniPetSpawnsSurvivesUpdateSwapsAndDismissesCleanly() {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(52, zone);
        createMabuPet(p, 40_000_000_000L);

        Item miniPetItem = ItemService.gI().createNewItem((short) 1003, 1);
        Item petFollowItem = ItemService.gI().createNewItem((short) 1001, 1);

        // Normal/Mabu pet must reject type 21 mini pet
        p.inventory.itemsBag.set(0, miniPetItem);
        InventoryService.gI().itemBagToPetBody(p, 0);
        assertSame(miniPetItem, p.inventory.itemsBag.get(0));
        assertNull(p.pet.minipet);

        // Convert to Gen2 and equip type 21 mini pet -> spawns immediately and survives MiniPet.update()
        p.inventory.itemsBag.set(1, petFollowItem);
        p.inventory.itemsBag.set(2, bottleWithKilis(3000));
        assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(2), ConstPlayer.TRAI_DAT));
        assertEquals(zone, p.pet.zone);

        InventoryService.gI().itemBagToPetBody(p, 0); // miniPetItem at compacted index 0
        assertSame(miniPetItem, p.pet.inventory.itemsBody.get(Pet.GEN2_SLOT_PET));
        assertNotNull("Gen2 pet minipet must spawn when type 18/21 is equipped", p.pet.minipet);
        assertSame(zone, p.pet.minipet.zone);
        assertEquals(946, p.pet.minipet.getHead());

        // update() must check GEN2_SLOT_PET (7), not slot 11
        p.pet.minipet.update();
        assertNotNull("Gen2 pet minipet must stay active after update()", p.pet.minipet);
        assertSame(zone, p.pet.minipet.zone);

        // Swapping to type 72 petFollow dismisses minipet and sets petFollow
        InventoryService.gI().itemBagToPetBody(p, 0); // petFollowItem now at index 0
        assertNull(p.pet.minipet);
        assertNotNull(p.pet.getPetFollow());

        // Swapping back to type 21 clears petFollow and re-spawns minipet
        InventoryService.gI().itemBagToPetBody(p, 0); // miniPetItem swapped back into index 0
        assertNull(p.pet.getPetFollow());
        assertNotNull(p.pet.minipet);

        // Unequipping type 21 dismisses minipet immediately
        InventoryService.gI().itemPetBodyToBag(p, Pet.GEN2_SLOT_PET);
        assertNull(p.pet.minipet);
    }

    @Test
    public void disposedMiniPetCannotRejoinZoneDuringConcurrentSwapToType72() throws Exception {
        Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
        QuietPlayer p = createPlayer(53, zone);
        createMabuPet(p, 40_000_000_000L);
        p.inventory.itemsBag.set(0, bottleWithKilis(3000));
        assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(0), ConstPlayer.TRAI_DAT));

        Item miniPetItem = ItemService.gI().createNewItem((short) 1003, 1);
        Item petFollowItem = ItemService.gI().createNewItem((short) 1001, 1);
        p.inventory.itemsBag.set(0, miniPetItem);
        p.inventory.itemsBag.set(1, petFollowItem);

        // Equip type 21 mini pet
        InventoryService.gI().itemBagToPetBody(p, 0);
        MiniPet oldMini = p.pet.minipet;
        assertNotNull(oldMini);
        assertSame(zone, oldMini.zone);

        // Swap to type 72 while oldMini receives update/joinMapMaster calls
        InventoryService.gI().itemBagToPetBody(p, 0);
        assertTrue(oldMini.isDisposed());
        assertNull(p.pet.minipet);
        assertNull(oldMini.zone);

        // Late joinMapMaster / update on the disposed instance must never re-add it to the zone
        oldMini.joinMapMaster();
        oldMini.update();
        assertNull(oldMini.zone);
        assertFalse(zone.getHumanoids().contains(oldMini));

        // Even if somehow still attached to zone when disposed, update() must self-detach it
        zone.addPlayer(oldMini);
        oldMini.zone = zone;
        oldMini.update();
        assertNull(oldMini.zone);
        assertFalse(zone.getHumanoids().contains(oldMini));

        // Stress concurrent update() vs rapid 21 <-> 72 swaps: no disposed MiniPet ever lingers in zone
        p.inventory.itemsBag.set(0, miniPetItem);
        InventoryService.gI().itemBagToPetBody(p, 0); // equip 21, 72 goes to slot 0
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<MiniPet> seen = java.util.Collections.synchronizedList(new ArrayList<>());
        CountDownLatch start = new CountDownLatch(1);
        Future<?> updater = pool.submit(() -> {
            try {
                start.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            for (int i = 0; i < 200; i++) {
                MiniPet m = p.pet.minipet;
                if (m != null) {
                    seen.add(m);
                    m.update();
                }
            }
        });
        Future<?> swapper = pool.submit(() -> {
            try {
                start.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            for (int i = 0; i < 100; i++) {
                InventoryService.gI().itemBagToPetBody(p, 0);
            }
        });
        start.countDown();
        updater.get();
        swapper.get();
        pool.shutdown();

        // End on type 72 -> no disposed or stale MiniPet left in zone
        if (p.pet.minipet != null) {
            InventoryService.gI().itemBagToPetBody(p, 0);
        }
        assertNull(p.pet.minipet);
        for (MiniPet m : seen) {
            if (m.isDisposed()) {
                assertNull("Disposed MiniPet must not remain in zone", m.zone);
            }
        }
        for (Player pl : zone.getHumanoids()) {
            assertFalse("Zone must not contain any disposed player/minipet", pl.isDisposed());
        }
    }

    @Test
    public void savePersistsGen2FlagBodySlotsSkillsBottleProgressAndCharmTimer() throws Exception {
        Connection db = DriverManager.getConnection("jdbc:h2:mem:gen2_save_" + UUID.randomUUID() + ";MODE=MySQL");
        try {
            Zone zone = createZone(ConstMap.SA_MAC_HOANG_VU);
            QuietPlayer p = createPlayer(60, zone);
            p.firstTimeLogin = new java.util.Date();
            p.setRewardLimit(new byte[1]);
            p.magicTree = new MagicTree(p, (byte) 1, (byte) 0, 0, false, 0);
            p.playerIntrinsic.intrinsic = new Intrinsic();
            p.setCollectionBook(new nro.card.CollectionBook(p));
            p.getCollectionBook().setCards(new ArrayList<>());
            p.playerTask.taskMain = new TaskMain();
            p.playerTask.taskMain.subTasks.add(new SubTaskMain());
            p.mapIdBeforeLogout = ConstMap.SA_MAC_HOANG_VU;

            var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            Session session = (Session) ((sun.misc.Unsafe) f.get(null)).allocateInstance(Session.class);
            session.userId = 60;
            p.setSession(session);

            String columns = "head,have_tennis_space_ship,clan_id_sv" + Manager.SERVER
                    + ",data_inventory,data_location,data_point,data_magic_tree,"
                    + "items_body,items_bag,items_box,items_box_lucky_round,friends,enemies,data_intrinsic,"
                    + "data_item_time,data_task,data_mabu_egg,pet_info,pet_point,pet_body,pet_skill,power,"
                    + "pet_power,data_black_ball,data_side_task,data_charm,skills,skills_shortcut,"
                    + "thoi_vang,1sao,2sao,3sao,collection_book,event_point,firstTimeLogin,challenge,sk_tet,"
                    + "buy_limit,moc_nap,achivements,reward_limit,dhtime,dhtime2,dhtime3,dhtime4,dhtime5,"
                    + "killWhis,MaBaoVe,levelKillWhis,timeKillWhis,checkNhanQua";
            try (var st = db.createStatement()) {
                StringBuilder ddl = new StringBuilder("CREATE TABLE player(id INT PRIMARY KEY");
                for (String c : columns.split(",")) {
                    ddl.append(",`").append(c).append("` VARCHAR");
                }
                st.execute(ddl.append(')').toString());
                st.execute("INSERT INTO player(id) VALUES(60)");
                st.execute("CREATE TABLE account(id INT PRIMARY KEY,last_time_logout TIMESTAMP)");
                st.execute("INSERT INTO account(id,last_time_logout) VALUES(60,'2000-01-01 00:00:00')");
            }

            createMabuPet(p, 40_000_000_000L);
            p.inventory.itemsBag.set(0, bottleWithKilis(3000));
            assertTrue(PetService.gI().exchangeToGen2Pet(p, p.inventory.itemsBag.get(0), ConstPlayer.NAMEC));
            p.pet.nPoint.power = 60_000_000_000L;
            p.pet.updatePower();
            assertTrue(SkillUtil.upSkillPet5(p.pet.playerSkill.skills)); // lv 2
            p.inventory.itemsBag.set(0, bottleWithKilis(1234));
            p.inventory.gem = 10;
            assertTrue(ItemTimeService.gI().buyKilisBoost(p));

            assertTrue(PlayerDAO.updatePlayer(p, db));

            try (var st = db.createStatement();
                    var rs = st.executeQuery("SELECT pet_info,pet_body,pet_skill,items_bag,data_item_time FROM player WHERE id=60")) {
                assertTrue(rs.next());
                JSONObject petInfo = new JSONObject(rs.getString(1));
                assertEquals(1, petInfo.getInt("is_gen2"));
                assertEquals(ConstPlayer.NAMEC, petInfo.getInt("gender"));
                assertEquals("$Kid Jiren", petInfo.getString("name"));

                JSONArray petBody = new JSONArray(rs.getString(2));
                assertEquals(Pet.GEN2_BODY_SLOTS, petBody.length());

                JSONArray petSkills = new JSONArray(rs.getString(3));
                assertEquals(5, petSkills.length());
                assertEquals(2, petSkills.getJSONArray(4).getInt(1));

                JSONArray bag = new JSONArray(rs.getString(4));
                JSONObject savedBottle = bag.getJSONObject(0);
                assertEquals(ConstItem.BINH_HUT_NANG_LUONG, savedBottle.getInt("temp_id"));
                assertEquals(ConstItem.OPTION_KILIS, savedBottle.getJSONArray("option").getJSONArray(0).getInt(0));
                assertEquals(1234, savedBottle.getJSONArray("option").getJSONArray(0).getInt(1));

                JSONArray itemTime = new JSONArray(rs.getString(5));
                assertEquals(17, itemTime.length());
                assertTrue(itemTime.getLong(16) > 500_000L);
            }
        } finally {
            db.close();
        }
    }
}
