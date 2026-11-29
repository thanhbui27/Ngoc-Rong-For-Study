package nro.services;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import nro.consts.*;
import nro.models.clan.*;
import nro.models.item.*;
import nro.models.map.ItemMap;
import nro.models.map.Zone;
import nro.models.npc.*;
import nro.models.player.*;
import nro.models.skill.*;
import nro.models.task.TaskMain;
import nro.server.*;
import nro.server.io.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Isolated world-state regressions; no live database or network. */
public class WorldLogicRegressionTest extends nro.support.ItemTestCase {
    private List<ItemTemplate> templates;
    private List<ItemOptionTemplate> options;
    private List<nro.models.map.Map> maps;
    private List<NClass> classes;
    private List<Npc> npcs;
    private List<FlagBag> flags;
    private final List<Player> registered = new ArrayList<>();
    private Zone arena;
    private long nextId = 900000;
    private final ClanService clans = ClanService.gI();
    private static class TestPlayer extends Player {
        final List<byte[]> pickups = new ArrayList<>();
        @Override public int version() { return 214; }
        @Override public boolean isAdmin() { return false; }
        @Override public void sendMessage(Message msg) { if (msg.command == -20) pickups.add(msg.getData()); }
    }
    private static class SpyPoints extends NPoint {
        int recalculations;
        SpyPoints(Player p) { super(p); }
        @Override public void calPoint() { recalculations++; }
        @Override public void refreshEquipmentBonuses() { }
    }
    @Before public void setup() throws Exception {
        npcs = new ArrayList<>(Manager.NPCS); flags = new ArrayList<>(Manager.FLAGS_BAGS);
        templates = new ArrayList<>(Manager.ITEM_TEMPLATES); options = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        maps = new ArrayList<>(Manager.MAPS); classes = new ArrayList<>(Manager.NCLASS);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.MAPS.clear();
        while (Manager.NCLASS.size() < 3) Manager.NCLASS.add(new NClass());
        Class.forName("nro.utils.SkillUtil");
        for (int id = 0; id < 3200; id++) {
            ItemTemplate t = new ItemTemplate(); t.id = (short)id; t.type = 27; t.name = "fixture" + id; t.description = "";
            Manager.ITEM_TEMPLATES.add(t);
        }
        for (int id = 0; id < 300; id++) Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "#", 0));
        Manager.ITEM_TEMPLATES.get(13).type = 6;
        arena = map(0); map(153);
    }
    @After public void cleanup() throws Exception {
        Method remove = Client.class.getDeclaredMethod("remove", Player.class); remove.setAccessible(true);
        for (Player p : registered) remove.invoke(Client.gI(), p);
        Manager.ITEM_TEMPLATES.clear(); Manager.ITEM_TEMPLATES.addAll(templates);
        Manager.ITEM_OPTION_TEMPLATES.clear(); Manager.ITEM_OPTION_TEMPLATES.addAll(options);
        Manager.MAPS.clear(); Manager.MAPS.addAll(maps); Manager.NCLASS.clear(); Manager.NCLASS.addAll(classes);
        Manager.NPCS.clear(); Manager.NPCS.addAll(npcs); Manager.FLAGS_BAGS.clear(); Manager.FLAGS_BAGS.addAll(flags);
    }
    private static Zone map(int id) {
        var map = new nro.models.map.Map(id, "fixture", (byte)0, (byte)0, (byte)0, (byte)0, (byte)0,
                new int[60][80], new int[]{0}, 1, false, 256, new ArrayList<>(), new ArrayList<>());
        map.npcs = new ArrayList<>(); Manager.MAPS.add(map); return map.zones.get(0);
    }
    private TestPlayer player() {
        TestPlayer p = new TestPlayer(); p.id = ++nextId; p.name = "fixture" + p.id; p.loaded = true;
        p.zone = arena; p.location.x = p.location.y = 100; p.nPoint = new SpyPoints(p);
        p.nPoint.hp = p.nPoint.hpMax = p.nPoint.mp = p.nPoint.mpMax = 1000;
        for (int i = 0; i < 4; i++) p.inventory.itemsBag.add(new Item());
        for (int i = 0; i < 13; i++) p.inventory.itemsBody.add(new Item());
        TaskMain task = new TaskMain(); task.id = 31; p.playerTask.taskMain = task;
        return p;
    }
    private void register(Player p) throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        Session session = (Session)((sun.misc.Unsafe)f.get(null)).allocateInstance(Session.class);
        session.userId = (int)p.id; session.player = p; p.setSession(session);
        Client.gI().put(p); registered.add(p);
    }
    private Clan clan(Player leader, Player... members) {
        Clan c = new Clan(); c.name = "fixture"; leader.clan = c; c.addClanMember(leader, Clan.LEADER); c.addMemberOnline(leader);
        for (Player member : members) { member.clan = c; c.addClanMember(member, Clan.MEMBER); c.addMemberOnline(member); }
        return c;
    }
    private Item item(int id, int qty) { return ItemService.gI().createNewItem((short)id, qty); }
    private static int count(Player p, int id) { return p.inventory.itemsBag.stream().filter(i -> i.isNotNullItem() && i.template.behaviorId() == id).mapToInt(i -> i.quantity).sum(); }
    private void fill(Player p) { for (int i = 0; i < p.inventory.itemsBag.size(); i++) p.inventory.itemsBag.set(i, item(300 + i, 99)); }
    private static Message message(int id) throws Exception {
        Message out = new Message(); out.writer().writeInt(id); return new Message((byte)0, out.getData());
    }
    private ClanMessage request(Clan c, Player receiver, int maximum) {
        ClanMessage r = new ClanMessage(c); r.type = 1; r.playerId = (int)receiver.id; r.maxDonate = (byte)maximum;
        r.playerName = receiver.name; c.addClanMessage(r); return r;
    }
    private void donate(Player p, ClanMessage r) throws Exception { clans.clanDonate(p, message(r.id)); }
    private static void invoke(String method, Player p, int id) throws Exception {
        Method m = ClanService.class.getDeclaredMethod(method, Player.class, int.class); m.setAccessible(true); m.invoke(ClanService.gI(), p, id);
    }
    private static void race(Runnable first, Runnable second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2, task -> { Thread t = new Thread(task); t.setDaemon(true); return t; }); CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> a = pool.submit(() -> { await(start); first.run(); });
            Future<?> b = pool.submit(() -> { await(start); second.run(); }); start.countDown();
            a.get(10, TimeUnit.SECONDS); b.get(10, TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
    }
    private static void await(CountDownLatch latch) { try { latch.await(); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    private void give(Player p, ClanMessage r) { try { donate(p, r); } catch (Exception e) { throw new RuntimeException(e); } }

    @Test public void simultaneousPickupGrantsExactlyOneCopy() throws Exception {
        Player a = player(), b = player(); ItemMap drop = new ItemMap(arena, 200, 7, 100, 100, -1);
        race(() -> arena.pickItem(a, drop.itemMapId), () -> arena.pickItem(b, drop.itemMapId));
        assertEquals(7, count(a, 200) + count(b, 200)); assertNull(arena.getItemMapByItemMapId(drop.itemMapId));
    }
    @Test public void personalQuestPickupCannotBeRepeatedThroughStaleReference() throws Exception {
        Player p = player(); p.zone = map(42); p.playerTask.taskMain.id = 3; p.playerTask.taskMain.index = 1;
        ItemMap drop = new ItemMap(p.zone, 78, 1, 100, 100, p.id); Zone zone = p.zone;
        race(() -> zone.pickItem(p, drop.itemMapId), () -> zone.pickItem(p, drop.itemMapId));
        assertEquals(1, count(p, 78)); assertTrue(drop.isPickedUp);
    }
    @Test public void ownershipAndForeignZoneAreEnforced() {
        Player owner = player(), thief = player(); ItemMap drop = new ItemMap(arena, 200, 1, 100, 100, owner.id);
        arena.pickItem(thief, drop.itemMapId); assertEquals(0, count(thief, 200));
        owner.zone = map(1); arena.pickItem(owner, drop.itemMapId); assertFalse(drop.isPickedUp);
    }
    @Test public void deadAndDisposedPlayersCannotPickUp() {
        Player p = player(); ItemMap drop = new ItemMap(arena, 200, 1, 100, 100, -1);
        p.nPoint.hp = 0; arena.pickItem(p, drop.itemMapId); p.nPoint.hp = 1; p.beforeDispose = true;
        arena.pickItem(p, drop.itemMapId); assertEquals(0, count(p, 200)); assertFalse(drop.isPickedUp);
    }
    @Test public void fullBagLeavesDropOnGround() {
        Player p = player(); fill(p); ItemMap drop = new ItemMap(arena, 200, 1, 100, 100, -1);
        arena.pickItem(p, drop.itemMapId); assertSame(drop, arena.getItemMapByItemMapId(drop.itemMapId)); assertFalse(drop.isPickedUp);
    }
    @Test public void christmasPickupDoesNotConsumeSockWhenBagIsFull() {
        Player p = player(); fill(p); p.inventory.itemsBag.set(0, item(649, 2));
        ItemMap drop = new ItemMap(arena, 2149, 1, 100, 100, -1); arena.pickItem(p, drop.itemMapId);
        assertEquals(2, count(p, 649)); assertEquals(0, count(p, 2149)); assertFalse(drop.isPickedUp);
    }
    @Test public void christmasPickupCanReuseTheConsumedSockSlot() {
        Player p = player(); fill(p); p.inventory.itemsBag.set(0, item(649, 1));
        ItemMap drop = new ItemMap(arena, 2149, 1, 100, 100, -1); arena.pickItem(p, drop.itemMapId);
        assertEquals(0, count(p, 649)); assertEquals(1, count(p, 2149)); assertTrue(drop.isPickedUp);
    }
    @Test public void pickupPacketUsesOriginalStackQuantity() throws Exception {
        TestPlayer p = player(); ItemMap drop = new ItemMap(arena, 200, 7, 100, 100, -1); arena.pickItem(p, drop.itemMapId);
        var in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(p.pickups.get(0)));
        in.readShort(); in.readUTF(); assertEquals(7, in.readShort());
    }
    @Test public void droppedOptionsAndExpiryAreCopiedWithoutAliasing() {
        ItemMap drop = new ItemMap(arena, 200, 1, 100, 100, -1); drop.options.add(new ItemOption(93, 1)); drop.createTime -= 100000;
        Item copy = ItemService.gI().createItemFromItemMap(drop); copy.itemOptions.get(0).param = 9;
        assertEquals(1, drop.options.get(0).param); assertEquals(drop.createTime, copy.createTime);
        ItemMap clone = new ItemMap(drop); assertNotEquals(drop.itemMapId, clone.itemMapId);
        clone.options.get(0).param = 8; assertEquals(1, drop.options.get(0).param);
    }
    @Test public void dropIdsWrapWithinWireRangeWithoutCollision() {
        ItemMap first = new ItemMap(arena, 200, 1, 0, 0, -1); arena.countItemAppeaerd = 32768;
        ItemMap second = new ItemMap(arena, 200, 1, 0, 0, -1); assertNotEquals(first.itemMapId, second.itemMapId);
        assertTrue(second.itemMapId <= Short.MAX_VALUE); assertSame(first, arena.getItemMapByItemMapId(first.itemMapId));
    }
    @Test public void concurrentDropCreationAllocatesUniqueIds() throws Exception {
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        Runnable spawn = () -> { for (int i = 0; i < 500; i++) assertTrue(ids.add(new ItemMap(arena, 200, 1, 0, 0, -1).itemMapId)); };
        race(spawn, spawn); assertEquals(1000, ids.size());
    }
    @Test public void questBabyNeverBecomesPublicAfterFifteenSeconds() {
        Player p = player(); Zone z = map(42); ItemMap drop = new ItemMap(z, 78, 1, 0, 0, p.id); drop.createTime -= 60000;
        drop.update(); assertEquals(p.id, drop.playerId);
    }
    @Test public void ordinaryDropBecomesPublicAndExpiredDropCannotBePicked() {
        Player p = player(); ItemMap drop = new ItemMap(arena, 200, 1, 0, 0, p.id + 1); drop.createTime -= 16000;
        drop.update(); assertEquals(-1, drop.playerId); drop.createTime -= 5000; drop.update();
        arena.pickItem(p, drop.itemMapId); assertEquals(0, count(p, 200));
    }
    @Test public void chickenOutsideHomeIsConsumedOnce() {
        Player p = player(); ItemMap drop = new ItemMap(arena, 74, 1, 0, 0, -1); arena.pickItem(p, drop.itemMapId);
        assertTrue(drop.isPickedUp); assertNull(arena.getItemMapByItemMapId(drop.itemMapId));
    }
    @Test public void donationWithFullRecipientBagDoesNotLosePeasOrQuota() throws Exception {
        Player giver = player(), receiver = player(); Clan c = clan(giver, receiver); fill(receiver);
        giver.inventory.itemsBox.add(item(13, 3)); ClanMessage r = request(c, receiver, 5); donate(giver, r);
        assertEquals(3, giver.inventory.itemsBox.get(0).quantity); assertEquals(0, r.receiveDonate);
    }
    @Test public void concurrentDonationsCannotExceedRequestQuota() throws Exception {
        Player a = player(), b = player(), receiver = player(); Clan c = clan(a, b, receiver);
        a.inventory.itemsBox.add(item(13, 2)); b.inventory.itemsBox.add(item(13, 2)); ClanMessage r = request(c, receiver, 1);
        race(() -> give(a, r), () -> give(b, r)); assertEquals(1, r.receiveDonate); assertEquals(1, count(receiver, 13));
        assertEquals(3, a.inventory.itemsBox.get(0).quantity + b.inventory.itemsBox.get(0).quantity);
    }
    @Test public void opposingDonationsDoNotDeadlock() throws Exception {
        Player a = player(), b = player(); Clan c = clan(a, b); a.inventory.itemsBox.add(item(13, 2)); b.inventory.itemsBox.add(item(13, 2));
        ClanMessage ra = request(c, a, 1), rb = request(c, b, 1); race(() -> give(a, rb), () -> give(b, ra));
        assertEquals(1, count(a, 13)); assertEquals(1, count(b, 13));
    }
    @Test public void nonPeaMessagesAndSelfDonationsAreRejected() throws Exception {
        Player a = player(), b = player(); Clan c = clan(a, b); a.inventory.itemsBox.add(item(13, 2));
        ClanMessage r = request(c, b, 5); r.type = 0; donate(a, r); r.type = 1; r.playerId = (int)a.id; donate(a, r);
        assertEquals(2, a.inventory.itemsBox.get(0).quantity); assertEquals(0, r.receiveDonate);
    }
    @Test public void staleClanReceiverCannotReceiveDonation() throws Exception {
        Player a = player(), b = player(); Clan c = clan(a, b); a.inventory.itemsBox.add(item(13, 2)); ClanMessage r = request(c, b, 5);
        b.clan = null; donate(a, r); assertEquals(2, a.inventory.itemsBox.get(0).quantity); assertEquals(0, r.receiveDonate);
    }
    @Test public void donatedPeaOptionsAreIndependent() throws Exception {
        Player a = player(), b = player(); Clan c = clan(a, b); Item pea = item(13, 2); pea.itemOptions.add(new ItemOption(2, 1));
        a.inventory.itemsBox.add(pea); donate(a, request(c, b, 5)); b.inventory.itemsBag.get(0).itemOptions.get(0).param = 99;
        assertEquals(1, pea.itemOptions.get(0).param);
    }
    @Test public void leaderCannotDemoteOrKickHimself() { Player p = player(); Clan c = clan(p); clans.catChuc(p, (int)p.id); clans.kickOut(p, (int)p.id); assertTrue(c.isLeader(p)); }
    @Test public void deputyCannotCreateAnotherDeputyOrKickLeader() { Player a = player(), b = player(), d = player(); Clan c = clan(a, b, d); b.clanMember.role = Clan.DEPUTY; clans.phongPho(b, (int)d.id); clans.kickOut(b, (int)a.id); assertEquals(Clan.MEMBER, d.clanMember.role); assertTrue(c.isLeader(a)); }
    @Test public void simultaneousLeaderTransfersKeepExactlyOneLeader() throws Exception {
        Player a = player(), b = player(), d = player(); Clan c = clan(a, b, d);
        race(() -> clans.phongPc(a, (int)b.id), () -> clans.phongPc(a, (int)d.id));
        assertEquals(1, c.members.stream().filter(m -> m.role == Clan.LEADER).count()); assertFalse(c.isLeader(a));
    }
    @Test public void activeDungeonBlocksLeaveAndKick() { Player a = player(), b = player(); Clan c = clan(a, b); b.zone = map(53); clans.leaveClan(b); clans.kickOut(a, (int)b.id); assertSame(c, b.clan); assertEquals(2, c.members.size()); }
    @Test public void normalMemberCanLeaveOutsideDungeon() { Player a = player(), b = player(); Clan c = clan(a, b); clans.leaveClan(b); assertNull(b.clan); assertNull(b.clanMember); assertEquals(1, c.members.size()); assertNull(c.getPlayerOnline((int)b.id)); }
    @Test public void forgedOrExpiredInvitationCannotJoin() throws Exception { Player a = player(), b = player(); Clan c = clan(a); invoke("acceptJoinClan", b, c.id); assertNull(b.clan); b.pendingClanInvite = c; b.clanInviteExpiresAt = 1; invoke("acceptJoinClan", b, c.id); assertNull(b.clan); }
    @Test public void validInvitationIsSingleUseAndCapacityChecked() throws Exception {
        Player a = player(), b = player(); Clan c = clan(a); b.pendingClanInvite = c; b.clanInviteExpiresAt = System.currentTimeMillis() + 60000;
        c.maxMember = 1; invoke("acceptJoinClan", b, c.id); assertNull(b.clan); c.maxMember = 2;
        invoke("acceptJoinClan", b, c.id); invoke("acceptJoinClan", b, c.id); assertSame(c, b.clan); assertEquals(2, c.members.size()); assertNull(b.pendingClanInvite);
    }
    @Test public void dungeonOccupantCannotAcceptInvitation() throws Exception { Player a = player(), b = player(); Clan c = clan(a); b.pendingClanInvite = c; b.clanInviteExpiresAt = Long.MAX_VALUE; b.zone = map(135); invoke("acceptJoinClan", b, c.id); assertNull(b.clan); }
    @Test public void invalidApplicationIdIsHarmless() throws Exception { Player p = player(); clan(p); invoke("acceptAskJoinClan", p, 999); }
    @Test public void chatMessageCannotBeReusedAsJoinApplication() throws Exception { Player a = player(), b = player(); Clan c = clan(a); register(b); ClanMessage r = request(c, b, 5); r.type = 0; invoke("acceptAskJoinClan", a, r.id); assertNull(b.clan); assertEquals(1, c.members.size()); }
    @Test public void onlineMemberRegistrationIsIdempotent() { Player p = player(); Clan c = clan(p); c.addMemberOnline(p); c.addMemberOnline(p); assertEquals(1, c.membersInGame.size()); }
    @Test public void capsuleContributionIsAtomicAndCannotOverflow() throws Exception {
        Player p = player(); Clan c = clan(p); p.clanMember.memberPoint = 100;
        race(() -> clans.contributeCapsules(p), () -> clans.contributeCapsules(p)); assertEquals(100, c.clanPoint); assertEquals(100, p.clanMember.clanPoint);
        c.clanPoint = Integer.MAX_VALUE; p.clanMember.memberPoint = 1; assertFalse(clans.contributeCapsules(p)); assertEquals(1, p.clanMember.memberPoint);
    }
    @Test public void concurrentUpgradeChargesOnceAtLastLevel() throws Exception {
        Player p = player(); Clan c = clan(p); c.level = 4; c.clanPoint = 2000; int capacity = c.maxMember;
        race(() -> clans.upgradeClan(p), () -> clans.upgradeClan(p)); assertEquals(5, c.level); assertEquals(1000, c.clanPoint); assertEquals(capacity + 1, c.maxMember);
    }
    @Test public void onlyLeaderWithEnoughCapsulesCanUpgrade() { Player a = player(), b = player(); Clan c = clan(a, b); c.clanPoint = 2000; assertFalse(clans.upgradeClan(b)); c.clanPoint = 999; assertFalse(clans.upgradeClan(a)); assertEquals(0, c.level); assertEquals(999, c.clanPoint); }
    @Test public void eachExpiredArmorAndCakeBuffRecalculatesStatsOnce() {
        for (String flag : new String[]{"isUseGiapXen", "isUseGiapXen2", "isUseBanhChung", "isUseBanhTet"}) {
            Player p = player(); try { ItemTime.class.getField(flag).setBoolean(p.itemTime, true); } catch (Exception e) { throw new RuntimeException(e); }
            p.itemTime.update(); assertEquals(flag, 1, ((SpyPoints)p.nPoint).recalculations); p.itemTime.update(); assertEquals(1, ((SpyPoints)p.nPoint).recalculations);
        }
    }
    @Test public void unexpiredBuffDoesNotTriggerExpiration() { Player p = player(); p.itemTime.isUseGiapXen = true; p.itemTime.lastTimeGiapXen = System.currentTimeMillis(); p.itemTime.update(); assertTrue(p.itemTime.isUseGiapXen); assertEquals(0, ((SpyPoints)p.nPoint).recalculations); }
    @Test public void deathClearsTransformationsAndCombatBuffs() { Player p = player(); p.effectSkill.isBienHinh = true; p.effectSkill.levelBienHinh = 3; p.effectSkill.isSocola = true; p.effectSkill.tiLeHPHuytSao = 20; p.effectSkill.isMaPhongBa = true; p.effectSkill.isBiNgo = true; p.effectSkill.removeSkillEffectWhenDie(); assertFalse(p.effectSkill.isBienHinh); assertEquals(0, p.effectSkill.levelBienHinh); assertFalse(p.effectSkill.isSocola); assertEquals(0, p.effectSkill.tiLeHPHuytSao); assertFalse(p.effectSkill.isMaPhongBa); assertFalse(p.effectSkill.isBiNgo); }
    @Test public void expiredFusionWithoutPetResetsInsteadOfCrashing() { Player p = player(); p.fusion.typeFusion = ConstPlayer.LUONG_LONG_NHAT_THE; p.fusion.update(); assertEquals(0, p.fusion.typeFusion); }
    @Test public void redundantUnfusionDoesNotResetCooldownOrStatus() throws Exception { Player p = player(); Pet pet = new Pet(p); p.pet = pet; pet.status = Pet.ATTACK; Field field = Pet.class.getDeclaredField("lastTimeUnfusion"); field.setAccessible(true); field.setLong(pet, 123); pet.unFusion(); assertEquals(Pet.ATTACK, pet.status); assertEquals(123, field.getLong(pet)); }
    @Test public void foreignPetCannotFuseIntoMaster() { Player p = player(); Pet pet = new Pet(p); p.pet = new Pet(p); pet.fusion(true); pet.fusion2(true); assertEquals(0, p.fusion.typeFusion); }
    private Player realStats() {
        Player p = player(); p.isBoss = true; p.nPoint = new NPoint(p);
        p.nPoint.hpg = p.nPoint.mpg = p.nPoint.dameg = 1000; p.nPoint.defg = 100;
        p.nPoint.hp = p.nPoint.mp = 1000; return p;
    }
    @Test public void repeatedBuffRecalculationDoesNotStackAndExpiryClampsHpKi() {
        Player p = realStats(); p.itemTime.isUseBoHuyet = p.itemTime.isUseBoKhi = p.itemTime.isUseCuongNo = true;
        for (int i = 0; i < 30; i++) { p.nPoint.calPoint(); assertEquals(2000, p.nPoint.hpMax); assertEquals(2000, p.nPoint.mpMax); assertEquals(2000, p.nPoint.dame); }
        p.nPoint.hp = p.nPoint.mp = 2000; p.itemTime.update();
        assertEquals(1000, p.nPoint.hpMax); assertEquals(1000, p.nPoint.hp); assertEquals(1000, p.nPoint.mp); assertEquals(1000, p.nPoint.dame);
    }
    @Test public void cakeExpiryRemovesActualAttackHpAndKiBonuses() {
        Player p = realStats(); p.itemTime.isUseBanhChung = p.itemTime.isUseBanhTet = true; p.nPoint.calPoint();
        assertEquals(1200, p.nPoint.hpMax); assertEquals(1200, p.nPoint.mpMax); assertEquals(1200, p.nPoint.dame);
        p.itemTime.update(); assertEquals(1000, p.nPoint.hpMax); assertEquals(1000, p.nPoint.mpMax); assertEquals(1000, p.nPoint.dame);
    }
    @Test public void clanBuffExpiresAndLeavingClanRemovesActualStats() throws Exception {
        Player p = realStats(); Clan c = clan(p); c.setBuff(Buff.BUFF_HP); p.nPoint.calPoint(); assertEquals(1200, p.nPoint.hpMax);
        Field expiry = Clan.class.getDeclaredField("buffExpiresAt"); expiry.setAccessible(true); expiry.setLong(c, 1);
        p.nPoint.refreshEquipmentBonuses(); assertEquals(1000, p.nPoint.hpMax);
        c.setBuff(Buff.BUFF_HP); p.nPoint.calPoint(); p.clan = null; p.nPoint.refreshEquipmentBonuses(); assertEquals(1000, p.nPoint.hpMax);
    }
    @Test public void openingClanUpgradeMenuNeverMutatesLevelOrResources() {
        Player p = player(); Clan c = clan(p); p.zone = MapService.gI().getMapById(153).zones.get(0);
        Npc npc = NpcFactory.createNPC(153, 1, 100, 100, ConstNpc.DR_DRIEF, 0);
        for (int i = 0; i < 10; i++) npc.openBaseMenu(p);
        assertEquals(0, c.level); assertEquals(0, c.clanPoint); assertEquals(15, c.maxMember);
    }
    @Test public void delayedMonkeyCannotReturnAfterDeathRevivalOrMapExit() throws Exception {
        Player died = player(), moved = player(), valid = player();
        for (Player p : new Player[]{died, moved, valid}) { Skill skill = new Skill(); skill.point = 1; p.playerSkill.skillSelect = skill; EffectSkillService.gI().setIsMonkey(p); }
        died.effectSkill.removeSkillEffectWhenDie(); died.nPoint.hp = 1000;
        MapService.gI().exitMap(moved); moved.zone = arena;
        Thread.sleep(2300);
        assertFalse(died.effectSkill.isMonkey); assertFalse(moved.effectSkill.isMonkey); assertTrue(valid.effectSkill.isMonkey);
    }

    private java.sql.Connection clanDatabase(boolean blockDeletion) throws Exception {
        var con = java.sql.DriverManager.getConnection("jdbc:h2:mem:clan_" + UUID.randomUUID() + ";MODE=MySQL");
        try (var sql = con.createStatement()) {
            sql.execute("CREATE TABLE clan_sv" + Manager.SERVER + "(id INT PRIMARY KEY)");
            sql.execute("CREATE TABLE player(id INT PRIMARY KEY, clan_id_sv" + Manager.SERVER + " INT)");
            sql.execute("INSERT INTO clan_sv" + Manager.SERVER + " VALUES(17)");
            sql.execute("INSERT INTO player VALUES(1,17),(2,18)");
            if (blockDeletion) {
                sql.execute("CREATE TABLE blocker(clan_id INT REFERENCES clan_sv" + Manager.SERVER + "(id))");
                sql.execute("INSERT INTO blocker VALUES(17)");
            }
        }
        return con;
    }
    private int scalar(java.sql.Connection con, String sql) throws Exception {
        try (var statement = con.createStatement(); var rs = statement.executeQuery(sql)) { rs.next(); return rs.getInt(1); }
    }
    @Test public void disbandDeletesClanAndClearsOnlyItsMemberReferencesAtomically() throws Exception {
        try (var con = clanDatabase(false)) {
            clans.removeClan(con, 17);
            assertTrue(con.getAutoCommit()); assertEquals(0, scalar(con, "SELECT COUNT(*) FROM clan_sv" + Manager.SERVER));
            assertEquals(-1, scalar(con, "SELECT clan_id_sv" + Manager.SERVER + " FROM player WHERE id=1"));
            assertEquals(18, scalar(con, "SELECT clan_id_sv" + Manager.SERVER + " FROM player WHERE id=2"));
        }
    }
    @Test public void failedDisbandRollsBackAlreadyUpdatedMemberReferences() throws Exception {
        try (var con = clanDatabase(true)) {
            try { clans.removeClan(con, 17); fail("Expected deletion failure"); } catch (java.sql.SQLException expected) { }
            assertTrue(con.getAutoCommit()); assertEquals(1, scalar(con, "SELECT COUNT(*) FROM clan_sv" + Manager.SERVER));
            assertEquals(17, scalar(con, "SELECT clan_id_sv" + Manager.SERVER + " FROM player WHERE id=1"));
        }
    }
    @Test public void disbandDoesNotCommitTheCallersTransaction() throws Exception {
        try (var con = clanDatabase(false)) {
            con.setAutoCommit(false); clans.removeClan(con, 17); assertFalse(con.getAutoCommit()); con.rollback();
            assertEquals(1, scalar(con, "SELECT COUNT(*) FROM clan_sv" + Manager.SERVER));
            assertEquals(17, scalar(con, "SELECT clan_id_sv" + Manager.SERVER + " FROM player WHERE id=1"));
        }
    }
    @Test public void nonLeaderAndDungeonMembersCannotDisband() {
        Player leader = player(), member = player(); Clan c = clan(leader, member);
        clans.RemoveClanAll(member); assertEquals(2, c.members.size());
        member.zone = map(147); clans.RemoveClanAll(leader); assertSame(c, leader.clan); assertEquals(2, c.members.size());
    }
    @Test public void timedFusionExpiresAndRepeatedUnfusionKeepsStatsStable() throws Exception {
        Player master = realStats(); Pet pet = new Pet(master) { @Override public void joinMapMaster() { } };
        master.pet = pet; pet.isBoss = true; pet.nPoint.hpg = pet.nPoint.mpg = pet.nPoint.dameg = 500;
        for (int i = 0; i < 13; i++) pet.inventory.itemsBody.add(new Item());
        pet.status = Pet.FUSION; master.fusion.typeFusion = ConstPlayer.LUONG_LONG_NHAT_THE;
        master.nPoint.calPoint(); assertEquals(1500, master.nPoint.hpMax);
        master.nPoint.hp = master.nPoint.mp = 1500; master.fusion.update();
        assertEquals(0, master.fusion.typeFusion); assertEquals(Pet.PROTECT, pet.status);
        assertEquals(1000, master.nPoint.hpMax); assertEquals(1000, master.nPoint.hp); assertEquals(1000, master.nPoint.mp);
        pet.unFusion(); master.nPoint.calPoint(); assertEquals(1000, master.nPoint.hpMax);
    }

    @Test public void physicalCapsuleUpgradeUsesSamePermissionAndAtomicLevelLimit() throws Exception {
        Player leader = player(), member = player(); Clan c = clan(leader, member); c.level = 4;
        leader.inventory.itemsBag.set(0, item(2137, 200)); member.inventory.itemsBag.set(0, item(2137, 100));
        assertFalse(clans.upgradeClan(member, true)); assertEquals(100, count(member, 2137));
        race(() -> clans.upgradeClan(leader, true), () -> clans.upgradeClan(leader, true));
        assertEquals(5, c.level); assertEquals(100, count(leader, 2137)); assertEquals(0, c.clanPoint);
    }
    @Test public void missingPhysicalCapsulesNeverIncreaseClanLevel() {
        Player p = player(); Clan c = clan(p); p.inventory.itemsBag.set(0, item(2137, 99));
        assertFalse(clans.upgradeClan(p, true)); assertEquals(0, c.level); assertEquals(99, count(p, 2137));
    }

    @Test public void clanInsertWritesMembersAndPropagatesDatabaseFailure() throws Exception {
        Player p = player(); Clan c = clan(p); c.name = "Bang thử";
        Method insert = Clan.class.getDeclaredMethod("insert", java.sql.Connection.class); insert.setAccessible(true);
        try (var con = java.sql.DriverManager.getConnection("jdbc:h2:mem:clan_insert_" + UUID.randomUUID() + ";MODE=MySQL")) {
            try (var sql = con.createStatement()) {
                sql.execute("CREATE TABLE clan_sv" + Manager.SERVER + "(id INT PRIMARY KEY, name VARCHAR(100), slogan VARCHAR(100), img_id INT, power_point BIGINT, max_member INT, clan_point INT, level INT, members VARCHAR(10000), thanhTichBDKB VARCHAR(1000), thongTinLeader VARCHAR(1000))");
            }
            insert.invoke(c, con);
            assertEquals(1, scalar(con, "SELECT COUNT(*) FROM clan_sv" + Manager.SERVER));
            try (var sql = con.createStatement(); var rs = sql.executeQuery("SELECT members FROM clan_sv" + Manager.SERVER)) {
                rs.next(); var members = (org.json.simple.JSONArray)org.json.simple.JSONValue.parse(rs.getString(1));
                var leader = (org.json.simple.JSONObject)members.get(0); assertEquals(p.id, ((Number)leader.get("id")).longValue()); assertEquals(0, ((Number)leader.get("role")).intValue());
            }
            try { insert.invoke(c, con); fail("Duplicate clan must not be reported as saved"); }
            catch (InvocationTargetException expected) { assertTrue(expected.getCause() instanceof java.sql.SQLException); }
            assertEquals(1, scalar(con, "SELECT COUNT(*) FROM clan_sv" + Manager.SERVER));
        }
    }

    private void paidFlag() {
        FlagBag flag = new FlagBag(); flag.id = 50; flag.gold = 100; flag.gem = 10;
        Manager.FLAGS_BAGS.clear(); Manager.FLAGS_BAGS.add(flag);
    }
    @Test public void flagChangeCannotChargeGoldWhenGemPaymentFails() {
        Player p = player(); Clan c = clan(p); paidFlag(); p.inventory.gold = 100; p.inventory.gem = 9;
        clans.changeFlag(p, 50); assertEquals(100, p.inventory.gold); assertEquals(9, p.inventory.gem); assertEquals(0, c.imgId);
    }
    @Test public void clanCreationCannotChargeGoldWhenGemPaymentFails() throws Exception {
        Player p = player(); paidFlag(); p.inventory.gold = 100; p.inventory.gem = 9;
        Method create = ClanService.class.getDeclaredMethod("createClan", Player.class, byte.class, String.class); create.setAccessible(true);
        create.invoke(clans, p, (byte)50, "fixture"); assertNull(p.clan); assertEquals(100, p.inventory.gold); assertEquals(9, p.inventory.gem);
    }
    @Test public void concurrentValidInvitationsCannotOverfillClan() throws Exception {
        Player leader = player(), a = player(), b = player(); Clan c = clan(leader); c.maxMember = 2;
        for (Player p : new Player[]{a,b}) { p.pendingClanInvite = c; p.clanInviteExpiresAt = Long.MAX_VALUE; }
        race(() -> acceptInvitation(a, c.id), () -> acceptInvitation(b, c.id)); assertEquals(2, c.members.size());
        assertTrue((a.clan == c) ^ (b.clan == c));
    }
    private static void acceptInvitation(Player p, int id) { try { invoke("acceptJoinClan", p, id); } catch (Exception e) { throw new RuntimeException(e); } }

    @Test public void simultaneousEffectDamageCanCreditOpposingPlayersWithoutHoldingVictimLocks() throws Exception {
        CountDownLatch damageEntered = new CountDownLatch(2);
        java.util.concurrent.atomic.AtomicInteger damageCalls = new java.util.concurrent.atomic.AtomicInteger();
        TestPlayer[] players = new TestPlayer[2];
        for (int i = 0; i < 2; i++) {
            TestPlayer p = new TestPlayer() {
                @Override public int injured(Player attacker, int damage, boolean piercing, boolean mob) {
                    damageEntered.countDown(); await(damageEntered);
                    // A lethal hit records progress under the attacker's player lock in production.
                    attacker.playerTask.addAchievementProgress(ConstAchive.DANH_BAI_BOSS, 1);
                    damageCalls.incrementAndGet(); return damage;
                }
            };
            p.id = ++nextId; p.name = "effect"; p.zone = arena; p.nPoint = new SpyPoints(p);
            p.nPoint.hp = p.nPoint.hpMax = 1000; players[i] = p;
        }
        for (int i = 0; i < 2; i++) {
            players[i].effectSkill.isMafuba = true; players[i].effectSkill.timeMafuba = 60000;
            players[i].effectSkill.lastTimeMafuba = System.currentTimeMillis();
            players[i].effectSkill.plUseSkillMafuba = players[1-i];
        }
        race(() -> players[0].effectSkill.update(), () -> players[1].effectSkill.update());
        assertEquals(2, damageCalls.get());
    }

}
