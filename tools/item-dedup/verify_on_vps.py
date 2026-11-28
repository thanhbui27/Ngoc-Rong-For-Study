"""Read-only post-deployment verification; emits no player/account data."""
import json
from pathlib import Path
import subprocess

from deduplicate_items import Database, snapshot, make_plan


db = Database()
data = snapshot(db)
remaining = make_plan(data)
assert remaining['removed'] == 0 and not remaining['description_cleanups']
items = {row['id']: row for row in data['items']}
aliases = {row['old_id']: row['id'] for row in data['aliases']}
assert aliases[1921] == 2682 and aliases[2043] == 2726
assert 1921 not in items and 2043 not in items
assert items[2682]['description'] == 'Đi chung với SKH Gohan Tăng 20% sức Đánh 50% may mắn.'
assert items[2726]['description'] == items[2631]['description'] == 'Vật phẩm sự kiện'
assert all(old not in items and target in items for old, target in aliases.items())
costumes = {row['id']: row for row in data['costumes']}
for id in (2682,2726):
    assert all(costumes[id][field] >= 0 for field in ('head','body','leg'))
states = {name:subprocess.check_output(['systemctl','is-active',name], text=True).strip()
          for name in ('nro-login','nro-server')}
assert set(states.values()) == {'active'}
review = Path('/opt/apps/Ngoc-Rong-For-Study/target/item-dedup-build/production-review-path.txt').read_text().strip()
stats = json.loads((Path(review)/'merge/stats.json').read_text())
assert stats['inventory_integrity_verified']
report = dict(result='passed', states=states, remaining_duplicate_ids=remaining['removed'],
              remaining_import_prefixes=len(remaining['description_cleanups']), aliases=len(aliases),
              item_rows=len(items), stats=stats, review=review,
              database_backup=(Path(review)/'database-backup-path.txt').read_text().strip(),
              examples=[dict(id=id,name=items[id]['name'],description=items[id]['description'],
                             appearance=costumes.get(id) or next((r for r in data['mini_pets'] if r['id']==id),None))
                        for id in (2682,2726,2631)])
output = Path('/opt/apps/Ngoc-Rong-For-Study/target/item-dedup-build/postcheck.json')
output.write_text(json.dumps(report, ensure_ascii=False, indent=2),encoding='utf-8')
print(json.dumps(report,ensure_ascii=False))
