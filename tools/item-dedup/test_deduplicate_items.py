import copy
import json
import unittest

from deduplicate_items import make_plan, transform_json, transform_rewards, sql_value
from patch_runtime import inventory_comparisons


def item(id, **extra):
    return dict(id=id, type=5, gender=3, name="Pan VIP", description="Bonus 20%", icon_id=10,
                part=-1, power=0, upgradable=0, **extra)


def data(rows):
    return dict(items=rows, sources=[], costumes=[], mini_pets=[], follow_pets=[])


class DeduplicateTest(unittest.TestCase):
    def test_inventory_source_comparison_keeps_full_member_expressions(self):
        source = b'it.template.id == item.template.id'
        expected = b'nro.models.item.ItemIdAliases.same(it.template.id, item.template.id)'
        self.assertEqual(inventory_comparisons(source), expected)
        self.assertEqual(inventory_comparisons(expected), expected)
        self.assertEqual(inventory_comparisons(b'item.template.id == ConstItem.FOO'),
                         b'nro.models.item.ItemIdAliases.same(item.template.id, ConstItem.FOO)')

    def test_latest_id_keeps_union_of_compatible_visual_parts(self):
        before = data([item(1921), item(2682)])
        before['items'][1]['description'] = 'S14 #1921: chưa xác minh ngoại hình. Bonus 20%'
        before['costumes'] = [dict(id=1921, head=10, body=11, leg=12, bag=-1),
                              dict(id=2682, head=10, body=-1, leg=-1, bag=-1)]
        before['sources'] = [dict(id=2682, source_id=1921)]
        original = copy.deepcopy(before)
        plan = make_plan(before)
        group, = plan['groups']
        self.assertEqual((group['old_ids'], group['target']), ([1921], 2682))
        self.assertEqual(group['visuals']['costumes'], dict(head=10, body=11, leg=12, bag=-1))
        self.assertEqual(group['description'], 'Bonus 20%')
        self.assertEqual(before, original)

    def test_distinct_description_icon_gender_power_and_blank_names_stay_separate(self):
        for field, value in [('description', '7-30 days'), ('icon_id', 20), ('gender', 0), ('power', 1500000), ('name', '')]:
            before = data([item(1), item(2)])
            before['items'][1][field] = value
            self.assertEqual(make_plan(before)['removed'], 0, field)

    def test_conflicting_visuals_are_never_discarded(self):
        before = data([item(1), item(2)])
        before['costumes'] = [dict(id=1, head=10, body=11, leg=12, bag=-1),
                              dict(id=2, head=20, body=11, leg=12, bag=-1)]
        plan = make_plan(before)
        self.assertEqual(plan['removed'], 0)
        self.assertEqual(len(plan['conflicts']), 1)

    def test_imported_metadata_is_recovered_from_matching_original(self):
        before = data([item(1), item(2)])
        before['items'][0]['power'] = 1500000
        before['sources'] = [dict(id=2, source_id=1)]
        self.assertEqual(make_plan(before)['groups'][0]['power'], 1500000)

    def test_singleton_panda_loses_only_import_prefix(self):
        panda = item(2631)
        panda.update(type=21,name='Pet Panda',description='S14 #1794: chưa xác minh ngoại hình. Vật phẩm sự kiện')
        plan = make_plan(data([panda]))
        self.assertEqual(plan['removed'],0)
        self.assertEqual(plan['description_cleanups'],[dict(id=2631,before=panda['description'],after='Vật phẩm sự kiện')])

    def test_inventory_keeps_options_quantity_expiry_slots_and_string_id_type(self):
        rows = [dict(temp_id=1921, quantity=1921, create_time=999, option=[[1921, 1921], [93, 7]], extra={'id': 1921}),
                dict(temp_id=-1, quantity=0, option=[]), dict(temp_id='1921', quantity=2, option=[])]
        raw = json.dumps(rows)
        changed, count = transform_json(raw, {1921:2682}, 'temp_id')
        expected = copy.deepcopy(rows)
        expected[0]['temp_id'], expected[2]['temp_id'] = 2682, '2682'
        self.assertEqual(json.loads(changed), expected)
        self.assertEqual(count, 2)
        self.assertEqual(transform_json(changed, {1921:2682}, 'temp_id'), (changed, 0))

    def test_gift_code_option_ids_are_not_item_ids(self):
        raw = '[{"id":1921,"quantity":2,"options":[{"id":1921,"param":50}]}]'
        changed, count = transform_json(raw, {1921:2682}, 'id')
        self.assertEqual(count, 1)
        self.assertEqual(json.loads(changed)[0]['options'][0]['id'], 1921)

    def test_account_rewards_preserve_option_values_and_formatting(self):
        raw = '{1921:3|50:1921,93:7}; [1921:1|1921:20];457:4'
        changed, count = transform_rewards(raw, {1921:2682})
        self.assertEqual(changed, '{2682:3|50:1921,93:7}; [2682:1|1921:20];457:4')
        self.assertEqual(count, 2)

    def test_invalid_inventory_aborts_and_sql_literals_are_utf8_hex(self):
        for raw in ['invalid', '{}', '[4]', '[{"temp_id":true}]']:
            with self.assertRaises(ValueError): transform_json(raw, {1:2}, 'temp_id')
        self.assertNotIn("'", sql_value("Pan's \\ costume"))
        self.assertEqual(sql_value(""), "''")


if __name__ == '__main__':
    unittest.main()
