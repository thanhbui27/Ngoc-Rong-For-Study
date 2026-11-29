package nro.models.player;

import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.map.Zone;
import org.junit.Test;
import static org.junit.Assert.*;

public class CuteDamageAuraTest extends nro.support.ItemTestCase {
    private static Player wearer(Zone zone, int x, int percent) {
        Player player = new Player();
        player.zone = zone;
        player.location.x = (short) x;
        player.location.y = 0;
        player.nPoint.hp = 100;
        for (int slot = 0; slot < 6; slot++) player.inventory.itemsBody.add(new Item());
        if (percent > 0) {
            Item costume = new Item();
            costume.template = new ItemTemplate();
            costume.template.type = 5;
            costume.quantity = 1;
            ItemOption option = new ItemOption();
            option.optionTemplate = new ItemOptionTemplate(244, "Cute +#%", 0);
            option.param = percent;
            costume.itemOptions.add(option);
            player.inventory.itemsBody.set(5, costume);
        }
        if (zone != null) zone.getNotBosses().add(player);
        return player;
    }

    @Test public void liveAuraStopsOnLeavingRangeRemovingCostumeDeathOrChangingZone() {
        Zone zone = new Zone(null, 0, 10);
        Player recipient = wearer(zone, 0, 0);
        Player source = wearer(zone, 200, 21);
        assertEquals(21, CuteDamageAura.strongestBonus(recipient));
        source.location.x = 201;
        assertEquals(0, CuteDamageAura.strongestBonus(recipient));
        source.location.x = 200;
        source.nPoint.hp = 0;
        assertEquals(0, CuteDamageAura.strongestBonus(recipient));
        source.nPoint.hp = 100;
        source.zone = new Zone(null, 1, 10);
        assertEquals(0, CuteDamageAura.strongestBonus(recipient));
        source.zone = zone;
        source.inventory.itemsBody.set(5, new Item());
        assertEquals(0, CuteDamageAura.strongestBonus(recipient));
        Player timed = wearer(zone, 10, 21);
        Item costume = timed.inventory.itemsBody.get(5);
        ItemOption expiry = new ItemOption();
        expiry.optionTemplate = new ItemOptionTemplate(93, "HSD # ngày", 0); expiry.param = 1;
        costume.itemOptions.add(expiry); costume.createTime = System.currentTimeMillis() - 86_400_000L;
        assertEquals(0, CuteDamageAura.strongestBonus(timed));
        assertEquals(0, CuteDamageAura.strongestBonus(recipient));
    }

    @Test public void multipleAurasUseTheStrongestAndDoNotDoubleTheWearersBonus() {
        Zone zone = new Zone(null, 0, 10);
        Player wearer = wearer(zone, 0, 21);
        wearer(zone, 10, 21);
        assertEquals(21, CuteDamageAura.strongestBonus(wearer));
        wearer(zone, 10, 30);
        assertEquals(30, CuteDamageAura.strongestBonus(wearer));
    }

    @Test public void liveDamageRecalculationPreservesOtherModifiersAndCachedStats() throws Exception {
        Player player = wearer(null, 0, 21);
        player.isBoss = true; // Skip server-global attributes in this isolated calculation.
        player.nPoint.dameg = 1000;
        player.nPoint.dameAdd = 100;
        player.nPoint.dame = 9000;
        player.nPoint.tlDame.add(24);
        var calculate = NPoint.class.getDeclaredMethod("calculateDame", int.class);
        calculate.setAccessible(true);
        assertEquals(1595, calculate.invoke(player.nPoint, 21));
        assertEquals(1694, calculate.invoke(player.nPoint, 30));
        assertEquals(9000, player.nPoint.dame);
        player.itemTime.isUseCuongNo = true;
        assertEquals(3190, calculate.invoke(player.nPoint, 21));
        assertEquals(3388, calculate.invoke(player.nPoint, 30));
        assertEquals(9000, player.nPoint.dame);
    }

    @Test public void backAccessoriesMountsAndMiniPetsCanProvideTheAura() {
        Zone zone = new Zone(null, 0, 10);
        Player recipient = wearer(zone, 0, 0);
        Player source = wearer(zone, 10, 5);
        Item auraItem = source.inventory.itemsBody.get(5);
        source.inventory.itemsBody.set(5, new Item());
        while (source.inventory.itemsBody.size() < 12) source.inventory.itemsBody.add(new Item());
        for (int slot : new int[]{8, 9, 11}) {
            auraItem.template.type = (byte) (slot == 8 ? 11 : slot == 9 ? 24 : 21);
            source.inventory.itemsBody.set(slot, auraItem);
            assertEquals(5, CuteDamageAura.strongestBonus(recipient));
            source.inventory.itemsBody.set(slot, new Item());
            assertEquals(0, CuteDamageAura.strongestBonus(recipient));
        }
    }

    @Test public void equippedCuteOptionsAddTogetherButDifferentPeopleDoNotStack() {
        Zone zone = new Zone(null, 0, 10);
        Player recipient = wearer(zone, 0, 0);
        Player source = wearer(zone, 10, 21);
        while (source.inventory.itemsBody.size() < 12) source.inventory.itemsBody.add(new Item());
        for (int slot : new int[]{8, 9}) {
            Item accessory = new Item();
            accessory.template = new ItemTemplate();
            accessory.template.type = (byte) (slot == 8 ? 11 : 24);
            accessory.quantity = 1;
            ItemOption option = new ItemOption();
            option.optionTemplate = new ItemOptionTemplate(244, "Cute +#%", 0);
            option.param = slot == 8 ? 3 : 5;
            accessory.itemOptions.add(option);
            source.inventory.itemsBody.set(slot, accessory);
        }
        wearer(zone, 20, 21);
        assertEquals(29, CuteDamageAura.strongestBonus(source));
        assertEquals(29, CuteDamageAura.strongestBonus(recipient));
        NPoint points = new NPoint(null);
        for (Item item : source.inventory.itemsBody) for (ItemOption option : item.itemOptions) points.setPoint(option);
        assertEquals(29, points.cuteDamagePercent);
    }
}
