package nro.models.player;

import nro.consts.ConstPlayer;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Zone;
import org.junit.Test;
import static org.junit.Assert.*;

public class EquipmentBonusesTest extends nro.support.ItemTestCase {
    private static final long NOW = 1_800_000_000_000L;

    private static Item item(int id, int type, int icon, int... options) {
        Item item = new Item();
        item.template = new ItemTemplate();
        item.template.id = (short) id; item.template.type = (byte) type; item.template.iconID = (short) icon;
        item.quantity = 1; item.createTime = NOW;
        for (int index = 0; index < options.length; index += 2) {
            ItemOption option = new ItemOption();
            option.optionTemplate = new ItemOptionTemplate(options[index], "#", 0);
            option.param = options[index + 1]; item.itemOptions.add(option);
        }
        return item;
    }

    private static Player player() {
        Player result = new Player(); result.nPoint.hp = 100;
        for (int i = 0; i < 12; i++) result.inventory.itemsBody.add(new Item());
        return result;
    }

    @Test public void collectionRequiresSevenDistinctActiveDragonIdentitiesAcrossOwnedStorage() {
        Player player = player();
        for (int index = 0; index < 7; index++) {
            Item dragon = item(1813 + index, 21, 15125 - 8 * index, 93, 7);
            (index < 3 ? player.inventory.itemsBag : player.inventory.itemsBox).add(dragon);
        }
        assertTrue(EquipmentBonuses.completeDragons(player.inventory, NOW));
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).attack());
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).hp());
        assertEquals(1, EquipmentBonuses.evaluate(player, NOW).ki());
        Item last = player.inventory.itemsBox.get(3);
        last.createTime = NOW - 7 * 86_400_000L;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.createTime = NOW;
        last.quantity = 0;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.quantity = 1;
        last.template.id = 1818;
        last.template.iconID = 15085;
        assertFalse(EquipmentBonuses.completeDragons(player.inventory, NOW));
        last.template.id = 1819; last.template.iconID = 15077;
        player.inventory.itemsBody.set(11, last);
        player.inventory.itemsBox.remove(last);
        assertTrue(EquipmentBonuses.completeDragons(player.inventory, NOW));
    }

    @Test public void panNeedsFiveActiveGohanPiecesAndStopsWhenEitherParticipantExpires() {
        Player player = player();
        for (int slot = 0; slot < 5; slot++) player.inventory.itemsBody.set(slot, item(slot, slot, 1, 263, 0));
        player.inventory.itemsBody.set(5, item(1921, 5, 16131, 93, 15));
        assertEquals(20, EquipmentBonuses.evaluate(player, NOW).attack());
        assertEquals(50, EquipmentBonuses.evaluate(player, NOW).luck());
        player.inventory.itemsBody.set(0, item(0,0,1,129,0,263,0));
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).attack());
        player.inventory.itemsBody.set(0, item(0,0,1,263,0));
        player.inventory.itemsBody.get(0).quantity = 0;
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).attack());
        player.inventory.itemsBody.get(0).quantity = 1;
        player.inventory.itemsBody.get(5).createTime = NOW - 15 * 86_400_000L;
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).luck());
        Item absoluteExpiry = item(1921, 5, 16131, 196, (int) (NOW / 1000));
        assertFalse(EquipmentBonuses.active(absoluteExpiry, NOW));
    }

    @Test public void activationSetsKeepTheirOriginalTagFamiliesAndFirstTagWins() {
        int[][] families = {{129,141}, {127,139}, {128,140}, {131,143}, {132,144}, {130,142},
                {135,138}, {133,136}, {134,137}, {251}, {255}, {259}, {263}, {265}};
        Player player = player();
        for (int family = 0; family < families.length; family++) for (int tag : families[family]) {
            for (int slot = 0; slot < 5; slot++) {
                player.inventory.itemsBody.set(slot, item(slot, slot, 1, 73,0,tag,0,263,0));
            }
            player.setClothes.setup();
            SetClothes set = player.setClothes;
            int[] counts = {set.songoku,set.thienXinHang,set.kirin,set.ocTieu,set.pikkoroDaimao,set.picolo,
                    set.nappa,set.kakarot,set.cadic,set.kaio,set.cadicM,set.nail,set.gohan,set.champa};
            for (int index = 0; index < counts.length; index++) assertEquals(index == family ? 5 : 0, counts[index]);
        }
        player.inventory.itemsBody.set(0, item(0, 0, 1, 263,0,196,1));
        player.setClothes.setup();
        assertEquals(4, player.setClothes.champa);
        assertEquals(0, player.setClothes.gohan);
    }

    @Test public void earliestExpiryWinsAndAnExpiredOrdinaryItemRefreshesCachedStatsWithoutAPairBonus() throws Exception {
        Item timed = item(1919, 5, 16102, 50,24,77,23,93,15,196,(int) (NOW / 1000 + 60));
        assertTrue(EquipmentBonuses.active(timed, NOW + 59_999));
        assertFalse(EquipmentBonuses.active(timed, NOW + 60_000));
        assertEquals(NOW + 60_000, EquipmentBonuses.expiresAt(timed));

        Player player = player();
        player.isBoss = true; // Isolate stat calculation from server-global attributes.
        player.nPoint.dameg = 1000; player.nPoint.hpg = 1000;
        timed.itemOptions.removeIf(option -> option.optionTemplate.id == 196);
        timed.createTime = System.currentTimeMillis();
        player.inventory.itemsBody.set(5, timed);
        player.nPoint.calPoint();
        assertEquals(1240, player.nPoint.dame);
        assertEquals(1230, player.nPoint.hpMax);
        timed.createTime -= 15 * 86_400_000L;
        // Represent the cached deadline reached while the player remains online.
        var deadline = NPoint.class.getDeclaredField("nextEquipmentExpiry");
        deadline.setAccessible(true); deadline.setLong(player.nPoint, 0);
        player.nPoint.refreshEquipmentBonuses();
        assertEquals(1000, player.nPoint.dame);
        assertEquals(1000, player.nPoint.hpMax);
        assertEquals(Long.MAX_VALUE, deadline.getLong(player.nPoint));
    }

    @Test public void dreamAndGiruPairsAreIndependentAndWeddingChichiDoesNotMatchArenaChichi() {
        Player player = player();
        player.inventory.itemsBody.set(5, item(1705, 5, 14149));
        player.inventory.itemsBody.set(8, item(3094, 11, 14242));
        player.inventory.itemsBody.set(9, item(3093, 24, 14203));
        player.inventory.itemsBody.set(11, item(1714, 21, 14204));
        var bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(10, bonus.reduction());
        assertEquals(15, bonus.criticalChance());
        assertEquals(15, bonus.criticalDamage());
        player.inventory.itemsBody.set(5, item(1919, 5, 16102));
        bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(5, bonus.reduction());
        assertEquals(0, bonus.criticalDamage());
        player.inventory.itemsBody.set(9, new Item());
        assertEquals(0, EquipmentBonuses.evaluate(player, NOW).reduction());
    }

    @Test public void evilPicoAndOwlReceiveBothReciprocalDescriptionBonuses() {
        Player player = player();
        player.inventory.itemsBody.set(5, item(1926, 5, 16172));
        player.inventory.itemsBody.set(8, item(32000, 11, 16137));
        var bonus = EquipmentBonuses.evaluate(player, NOW);
        assertEquals(7, bonus.attack()); assertEquals(7, bonus.hp()); assertEquals(10, bonus.criticalChance());
    }

    @Test public void ssj4PairOnlyActivatesWhileFusedAndAllowsEitherMasterPetOrientation() {
        Player master = player(); master.pet = new Pet(master);
        for (int i = 0; i < 12; i++) master.pet.inventory.itemsBody.add(new Item());
        master.inventory.itemsBody.set(5, item(1553, 5, 12898));
        master.pet.inventory.itemsBody.set(5, item(1693, 5, 13992));
        assertFalse(EquipmentBonuses.ssj4Fusion(master, NOW));
        master.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        assertTrue(EquipmentBonuses.ssj4Fusion(master, NOW));
        assertEquals(5, EquipmentBonuses.evaluate(master, NOW).hp());
        Item goku = master.inventory.itemsBody.get(5);
        master.inventory.itemsBody.set(5, master.pet.inventory.itemsBody.get(5));
        master.pet.inventory.itemsBody.set(5, goku);
        assertTrue(EquipmentBonuses.ssj4Fusion(master, NOW));
        master.pet.inventory.itemsBody.get(5).quantity = 0;
        assertFalse(EquipmentBonuses.ssj4Fusion(master, NOW));
    }

    @Test public void jokerDodgeIsLiveRangeLimitedAndDoesNotStackOrBuffTheWearer() {
        Zone zone = new Zone(null, 0, 20);
        Player recipient = player(), joker = player();
        recipient.zone = zone; joker.zone = zone;
        recipient.location.x = 0; joker.location.x = 200;
        joker.inventory.itemsBody.set(5, item(2033, 5, 17121));
        zone.getNotBosses().add(recipient); zone.getNotBosses().add(joker);
        assertEquals(5, EquipmentBonuses.nearbyDodge(recipient, NOW));
        assertEquals(0, EquipmentBonuses.nearbyDodge(joker, NOW));
        joker.location.x = 201;
        assertEquals(0, EquipmentBonuses.nearbyDodge(recipient, NOW));
        joker.location.x = 200; joker.nPoint.hp = 0;
        assertEquals(0, EquipmentBonuses.nearbyDodge(recipient, NOW));
    }
}
