package nro.services;

import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import nro.models.item.Item;
import nro.models.item.ItemIdAliases;
import nro.models.item.ItemOption;
import nro.models.item.ItemOptionTemplate;
import nro.models.item.ItemTemplate;
import nro.server.Manager;
import org.junit.Test;
import static org.junit.Assert.*;

public class LuckyGiftServiceTest extends nro.support.ItemTestCase {
    @Test public void insufficientEquipmentSlotsCannotFallBackToAStackedReward() {
        Item gift = item(3092, 27, 1), reward = item(1048, 0, 2);
        List<Item> bag = new ArrayList<>(List.of(gift, new Item()));
        assertFalse(LuckyGiftService.grant(bag, gift, reward));
        assertEquals(1, gift.quantity); assertEquals(2, reward.quantity);
        assertFalse(bag.get(1).isNotNullItem());
    }
    private static Item item(int id, int type, int quantity) {
        Item result = new Item();
        result.template = new ItemTemplate();
        result.template.id = (short) id;
        result.template.type = (byte) type;
        result.quantity = quantity;
        ItemOption placeholder = new ItemOption();
        placeholder.optionTemplate = new ItemOptionTemplate(73, "", 0);
        result.itemOptions.add(placeholder);
        return result;
    }

    @Test public void fullBagDoesNotConsumeAndFullStacksCannotRerollUnwantedMaterials() {
        Item gift = item(3092, 27, 2);
        Item reward = item(1813, 21, 1);
        List<Item> bag = new ArrayList<>(List.of(gift));
        assertFalse(LuckyGiftService.grant(bag, gift, reward));
        assertEquals(2, gift.quantity);
        assertEquals(1, reward.quantity);

        // A full matching stack still receives this roll in the available slot.
        bag.add(item(1066, 27, 9999));
        bag.add(new Item());
        Item material = item(1066, 27, 20);
        assertTrue(LuckyGiftService.grant(bag, gift, material));
        assertEquals(1, gift.quantity);
        assertEquals(9999, bag.get(1).quantity);
        assertEquals(1066, bag.get(2).getId());
        assertEquals(20, bag.get(2).quantity);
        assertNotSame(material, bag.get(2));
        assertEquals(0, material.quantity);
    }

    @Test public void successfulOpenConsumesOneAndCannotReplayAnEmptyOrForeignGift() {
        Item gift = item(3092, 27, 1);
        Item reward = item(1813, 21, 1);
        List<Item> bag = new ArrayList<>(List.of(gift, new Item()));
        assertTrue(LuckyGiftService.grant(bag, gift, reward));
        assertFalse(bag.get(0).isNotNullItem());
        assertEquals(1813, bag.get(1).getId());
        assertEquals(1, bag.get(1).quantity);
        assertFalse(LuckyGiftService.grant(bag, gift, item(1814, 21, 1)));
        assertFalse(LuckyGiftService.grant(bag, item(3092, 27, 1), item(1814, 21, 1)));
    }

    @Test public void dragonRewardsBypassTheConflictingLegacyNamespace() throws Exception {
        List<ItemTemplate> savedItems = new ArrayList<>(Manager.ITEM_TEMPLATES);
        List<ItemOptionTemplate> savedOptions = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try (var connection = DriverManager.getConnection("jdbc:h2:mem:lucky_dragon_namespace");
                var sql = connection.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY)");
            sql.execute("INSERT INTO item_template VALUES (1682),(1813),(3034),(3051)");
            sql.execute("CREATE TABLE item_template_alias(old_id INT PRIMARY KEY,item_id INT)");
            sql.execute("CREATE TABLE item_template_legacy_id(legacy_id INT PRIMARY KEY,item_id INT)");
            sql.execute("INSERT INTO item_template_legacy_id VALUES (1813,3051),(1682,3034)");
            sql.execute("CREATE TABLE item_template_behavior(item_id INT PRIMARY KEY,behavior_id INT)");
            ItemIdAliases.load(connection);
            try {
                assertEquals(3051, ItemIdAliases.fromLegacy(1813));
                Manager.ITEM_TEMPLATES.clear();
                for (int id = 0; id <= 3094; id++) {
                    Manager.ITEM_TEMPLATES.add(item(id, -1, 0).template);
                }
                Manager.ITEM_TEMPLATES.get(1813).type = 21;
                Manager.ITEM_TEMPLATES.get(1813).iconID = 15125;
                Manager.ITEM_TEMPLATES.get(3051).type = 27;
                Manager.ITEM_TEMPLATES.get(1682).type = 21;
                Manager.ITEM_TEMPLATES.get(1682).iconID = 13877;
                Manager.ITEM_TEMPLATES.get(3093).type = 24;
                Manager.ITEM_TEMPLATES.get(3093).iconID = 14203;
                Manager.ITEM_TEMPLATES.get(3093).part = 44;
                Manager.ITEM_TEMPLATES.get(3094).type = 11;
                Manager.ITEM_TEMPLATES.get(3094).iconID = 14242;
                Manager.ITEM_TEMPLATES.get(3094).part = 144;
                Manager.ITEM_OPTION_TEMPLATES.clear();
                for (int id = 0; id <= 269; id++) {
                    Manager.ITEM_OPTION_TEMPLATES.add(new ItemOptionTemplate(id, "option #", 0));
                }
                Item reward = LuckyGiftService.buildReward(LuckyGiftRewards.dragon(0));
                assertEquals(1813, reward.getId());
                assertEquals(21, reward.template.type);
                assertTrue(reward.itemOptions.stream().anyMatch(option -> option.optionTemplate.id == 93 && option.param == 7));
                assertTrue(reward.itemOptions.stream().anyMatch(option -> option.optionTemplate.id == 94 && option.param == 8));
                assertTrue(reward.itemOptions.stream().anyMatch(option -> option.optionTemplate.id == 106));
                assertEquals(3034, ItemIdAliases.fromLegacy(1682));
                for (int id : new int[]{1682, 3093, 3094}) {
                    Item accessory = LuckyGiftService.buildReward(LuckyGiftRewards.equipment(id, true));
                    assertEquals(id, accessory.getId());
                    assertTrue(accessory.itemOptions.stream().anyMatch(option -> option.optionTemplate.id == 93 && option.param == 15));
                }
            } finally {
                sql.execute("DELETE FROM item_template_legacy_id");
                ItemIdAliases.load(connection);
            }
        } finally {
            Manager.ITEM_TEMPLATES.clear();
            Manager.ITEM_TEMPLATES.addAll(savedItems);
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptions);
        }
    }
}
