package nro.services;

import java.util.HashMap;
import java.util.Map;
import nro.consts.ConstNpc;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.models.shop.ItemShop;
import nro.models.shop.Shop;
import nro.models.shop.TabShop;
import org.junit.Test;
import static org.junit.Assert.*;

public class GiftShopServiceTest extends nro.support.ItemTestCase {
    private static final long NOW = 1_800_000_000_000L;
    private static Item item(int id, int type, int icon, int... pairs) {
        Item result = new Item(); result.quantity = 1; result.createTime = NOW;
        result.template = new ItemTemplate(); result.template.id = (short) id;
        result.template.type = (byte) type; result.template.iconID = (short) icon;
        for (int i = 0; i < pairs.length; i += 2) add(result, pairs[i], pairs[i + 1]);
        return result;
    }
    private static void add(Item item, int id, int value) {
        ItemOption option = new ItemOption(); option.optionTemplate = new ItemOptionTemplate(id, "#", 0);
        option.param = value; item.itemOptions.add(option);
    }
    private static Map<Integer, Integer> stats(Item item) {
        Map<Integer, Integer> result = new HashMap<>();
        item.itemOptions.forEach(option -> result.put(option.optionTemplate.id, option.param));
        return result;
    }
    private static Player player() {
        Player player = new Player(); player.inventory.gem = 1000; player.inventory.ruby = 100_000;
        player.iDMark.setShopId(ConstNpc.SHOP_SANTA_0);
        for (int slot = 0; slot < 12; slot++) player.inventory.itemsBody.add(new Item());
        for (int slot = 0; slot < 6; slot++) { player.inventory.itemsBag.add(new Item()); player.inventory.itemsBox.add(new Item()); }
        player.inventory.itemsBody.set(5, item(1553, 5, 12898, 50,31,77,33,103,30,5,17,0,23000,93,15,30,0,21,999));
        player.inventory.itemsBox.set(0, item(1693, 5, 13992, 50,34,77,45,103,32,22,450,93,15));
        return player;
    }
    private static ItemShop listing(int id, int type, int icon, int cost) {
        ItemShop listing = new ItemShop(); listing.temp = item(id, type, icon).template;
        listing.gem = cost; listing.gold = 0; listing.itemExchange = -1;
        listing.tabShop = new TabShop(); listing.tabShop.shop = new Shop();
        listing.tabShop.shop.npcId = ConstNpc.SANTA; listing.tabShop.shop.shopOrder = 0;
        return listing;
    }
    private static Item fromSpec(LuckyGiftRewards.Reward spec, ItemTemplate template) {
        Item result = item(spec.templateId(), template.type, template.iconID);
        spec.bonuses().forEach(bonus -> add(result, bonus.optionId(), bonus.value()));
        if (result.itemOptions.isEmpty()) add(result, 73, 0);
        return result;
    }

    @Test public void gogetaInheritsMaximaAcrossOwnedCopiesAndKeepsSourcesWhileChargingExactly999GreenGems() {
        Player player = player();
        Item goku = player.inventory.itemsBody.get(5), cadic = player.inventory.itemsBox.get(0);
        Map<Integer, Integer> beforeGoku = stats(goku), beforeCadic = stats(cadic);
        player.inventory.itemsBag.set(2, item(1553,5,12898,103,34,0,10000,93,15));
        ItemShop listing = listing(1697,5,14047,999);
        assertEquals(GiftShopService.Result.SUCCESS, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        assertEquals(1, player.inventory.gem);
        assertEquals(100_000, player.inventory.ruby);
        assertSame(goku, player.inventory.itemsBody.get(5)); assertSame(cadic, player.inventory.itemsBox.get(0));
        assertEquals(1, goku.quantity); assertEquals(1, cadic.quantity);
        assertEquals(NOW, goku.createTime); assertEquals(NOW, cadic.createTime);
        assertEquals(beforeGoku, stats(goku)); assertEquals(beforeCadic, stats(cadic));
        Item gogeta = player.inventory.itemsBag.get(0);
        assertEquals(1697, gogeta.getId());
        assertEquals(Map.of(50,34,77,45,103,34,5,17,0,23000,22,450,30,0), stats(gogeta));
        assertFalse(stats(gogeta).containsKey(93)); assertFalse(stats(gogeta).containsKey(21));
    }

    @Test public void insufficientGreenGemsExpiredSourcesFullBagsAndMissingRewardsNeverCharge() {
        Player player = player(); ItemShop listing = listing(1697,5,14047,999);
        player.inventory.gem = 998;
        assertEquals(GiftShopService.Result.NO_GEMS, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        assertEquals(998, player.inventory.gem);
        player.inventory.gem = 1000;
        player.inventory.itemsBody.get(5).createTime = NOW - 15 * 86_400_000L;
        assertEquals(GiftShopService.Result.NEED_SSJ4, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        assertEquals(1000, player.inventory.gem);
        player.inventory.itemsBody.get(5).createTime = NOW;
        assertEquals(GiftShopService.Result.NOT_READY, GiftShopService.purchase(player, listing, NOW, spec -> null));
        assertEquals(1000, player.inventory.gem);
        for (int slot = 0; slot < player.inventory.itemsBag.size(); slot++) player.inventory.itemsBag.set(slot, item(555,0,1,73,0));
        assertEquals(GiftShopService.Result.FULL, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        assertEquals(1000, player.inventory.gem);
    }

    @Test public void listingPriceCurrencyNpcAndContextCannotBypassTheEventGate() {
        Player player = player(); ItemShop listing = listing(1697,5,14047,998);
        assertEquals(GiftShopService.Result.INVALID_LISTING, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        listing.gem = 999; listing.gold = -1;
        assertEquals(GiftShopService.Result.INVALID_LISTING, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        listing.gold = 0; listing.tabShop.shop.npcId = 1;
        assertEquals(GiftShopService.Result.INVALID_LISTING, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        listing.tabShop.shop.npcId = ConstNpc.SANTA; player.iDMark.setShopId(ConstNpc.SHOP_SANTA_1);
        assertEquals(GiftShopService.Result.INVALID_LISTING, GiftShopService.purchase(player, listing, NOW, spec -> fromSpec(spec, listing.temp)));
        assertEquals(1000, player.inventory.gem);
    }

    @Test public void ownedCostumesOnTheDiscipleAlsoUnlockPurchaseAndExpiredBetterCopiesDoNotImproveStats() {
        Player player = player(); player.pet = new Pet(player);
        for (int slot = 0; slot < 6; slot++) player.pet.inventory.itemsBody.add(new Item());
        player.pet.inventory.itemsBody.set(5, player.inventory.itemsBody.get(5));
        player.inventory.itemsBody.set(5, new Item());
        Item expired = item(1553,5,12898,0,25000,103,34,93,1);
        expired.createTime = NOW - 86_400_000L;
        player.inventory.itemsBag.set(0, expired);
        var inherited = GogetaRewards.inherit(player, NOW).orElseThrow();
        Map<Integer,Integer> stats = new HashMap<>(); inherited.bonuses().forEach(bonus -> stats.put(bonus.optionId(),bonus.value()));
        assertEquals(Integer.valueOf(23000), stats.get(0)); assertEquals(Integer.valueOf(32), stats.get(103));
    }

    @Test public void allGiftPricesAreValidatedAndNormalPurchasesChargeOnlyAfterGrant() {
        Player player = player();
        for (int id : new int[]{3000,3001,3002,3003,3004,3091,3092}) {
            int icon = id <= 3004 ? 14518 + id - 3000 : id == 3091 ? 16144 : 15127;
            int cost = id == 3000 || id == 3002 ? 50 : id == 3004 ? 500 : 100;
            ItemShop listing = listing(id,27,icon,cost);
            player.inventory.gem = cost;
            for (int slot = 0; slot < player.inventory.itemsBag.size(); slot++) player.inventory.itemsBag.set(slot, new Item());
            assertEquals(cost, GiftShopService.price(listing.temp));
            assertEquals(GiftShopService.Result.SUCCESS, GiftShopService.purchase(player,listing,NOW,spec -> fromSpec(spec,listing.temp)));
            assertEquals(0, player.inventory.gem); assertEquals(id, player.inventory.itemsBag.get(0).getId());
        }
    }

    @Test public void gogetaComparesFlatStatsInTheSameUnitsAndNormalizesAttackAliasesWithoutAddingCopies() {
        Player player = player();
        player.inventory.itemsBag.set(0, item(1553,5,12898,49,35,6,499999,7,21000));
        player.inventory.itemsBag.set(1, item(1693,5,13992,147,36,22,500,23,22));
        var reward = GogetaRewards.inherit(player, NOW).orElseThrow();
        Map<Integer,Integer> stats = new HashMap<>();
        reward.bonuses().forEach(bonus -> stats.put(bonus.optionId(), bonus.value()));
        assertEquals(Integer.valueOf(36), stats.get(50));
        assertEquals(Integer.valueOf(500), stats.get(22));
        assertEquals(Integer.valueOf(22), stats.get(23));
        assertFalse(stats.containsKey(49)); assertFalse(stats.containsKey(147));
        assertFalse(stats.containsKey(6)); assertFalse(stats.containsKey(7));
        assertEquals(Integer.valueOf(499999), stats(player.inventory.itemsBag.get(0)).get(6));
    }
}
