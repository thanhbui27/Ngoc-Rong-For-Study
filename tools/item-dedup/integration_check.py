"""Exercise the merge against a task-owned copy in the existing DB engine."""
from pathlib import Path
import json
import os
import re
import subprocess
import sys

from deduplicate_items import Database, snapshot, make_plan, make_sql, verify, inventory_fingerprints, sql_value


root = Path(sys.argv[1]).resolve()
backup = Path(sys.argv[2]).resolve()
test_name = "nro_dedup_test_" + str(os.getpid())
admin, test = Database(), Database(database=test_name)
dump = backup.read_text(encoding="utf-8")
if re.search(r"(?im)^\s*(USE\s|CREATE DATABASE)", dump):
    raise ValueError("Expected a single-schema dump without database selection commands")
admin.execute("CREATE DATABASE `" + test_name + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;")
try:
    test.execute(dump)
    test.execute((root / "db/migrations/V38__add_item_identity_aliases.sql").read_text(encoding="utf-8"))
    player_id = test.query("SELECT JSON_OBJECT('id',id) FROM player ORDER BY id LIMIT 1")[0]['id']
    fixture = json.dumps([dict(temp_id=1921, quantity=2, create_time=123456789,
                              option=[[50, 20], [93, 7], [1921, 1921]]),
                          dict(temp_id=2043, quantity=1, create_time=987654321, option=[[77, 35]]),
                          dict(temp_id=-1, quantity=0, create_time=0, option=[])])
    for column in ('items_body','items_bag','items_box','items_box_lucky_round','pet_body'):
        test.execute("UPDATE player SET `" + column + "`=" + sql_value(fixture) + " WHERE id=" + str(player_id))
    account_id = test.query("SELECT JSON_OBJECT('id',id) FROM account ORDER BY id LIMIT 1")[0]['id']
    test.execute("UPDATE account SET reward=" + sql_value('{1921:2|50:1921,93:7};[2043:1|77:35]') + " WHERE id=" + str(account_id))
    gift = json.dumps([dict(id=1921,quantity=2,options=[dict(id=1921,param=1921)])])
    test.execute("INSERT INTO gift_codes(id,type,code,gold,gem,ruby,items,status,active) "
                 "SELECT COALESCE(MAX(id),0)+1,1,'dedup_fixture',0,0,0," + sql_value(gift) + ",0,0 FROM gift_codes")
    before = snapshot(test)
    plan = make_plan(before)
    if (1921,2682) not in [(old,g['target']) for g in plan['groups'] for old in g['old_ids']]:
        raise AssertionError("Pan VIP is not in the test plan")
    aliases = {old:g['target'] for g in plan['groups'] for old in g['old_ids']}
    expected = inventory_fingerprints(test, aliases)
    sql, stats = make_sql(test, before, plan)
    # A failure halfway through must leave both catalog and inventories intact.
    before_fingerprints = inventory_fingerprints(test, {})
    failed = sql.replace("COMMIT;", "INSERT INTO item_merge_guard VALUES(1);\nCOMMIT;")
    try:
        test.execute(failed)
        raise AssertionError("Expected rollback guard failure")
    except RuntimeError:
        pass
    if snapshot(test)['items'] != before['items'] or inventory_fingerprints(test, {}) != before_fingerprints:
        raise AssertionError("Failure did not roll back the merge")
    test.execute(sql)
    after = verify(test,before,plan)
    if inventory_fingerprints(test,{}) != expected:
        raise AssertionError("Quantity/options/expiry/slots changed")
    if make_plan(after)['removed'] != 0:
        raise AssertionError("Second run is not a no-op")
    print(json.dumps(dict(result="passed", database=test_name, groups=len(plan['groups']),
                          removed=plan['removed'], rollback_verified=True,
                          inventory_integrity_verified=True, repeat_run_removed=0, stats=stats)))
finally:
    # The only database removed here is the exact task-created isolated name.
    if not re.fullmatch(r"nro_dedup_test_\d+", test_name):
        raise AssertionError("Invalid test database name")
    admin.execute("DROP DATABASE `" + test_name + "`;")
