"""Build a per-item native test plan from a read-only production catalog export."""
import argparse
import hashlib
import importlib.util
import json
import subprocess
import threading
from pathlib import Path


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--snapshot', type=Path, required=True)
    p.add_argument('--output', type=Path, required=True)
    p.add_argument('--hash-cache', type=Path)
    p.add_argument('--working-tree', action='store_true', help='Validate the current prepared resources rather than HEAD')
    args = p.parse_args()
    raw = json.loads(args.snapshot.read_text(encoding='utf-8'))
    data = {t: [{k.lower(): v for k, v in r.items()} for r in rows] for t, rows in raw.items()}
    spec = importlib.util.spec_from_file_location('equipment_audit', Path(__file__).with_name('audit_visual_equipment.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    audit = module.audit(raw, Path('Server'))
    categories = {i: (cat, state == 'ready') for state in ['ready', 'blocked'] for cat, ids in audit[state].items() for i in ids}
    parts = {int(r['id']): r for r in data['part']}
    maps = {t: {int(r['id_temp']): r for r in data[t]} for t in ['cai_trang', 'mini_pet', 'pet_follow']}
    flags = {int(r['id']): r for r in data['flag_bag']}
    names = {r['name']: int(r['n_frame']) for r in data['img_by_name']}
    tests, icons = [], set()
    for item in data['item_template']:
        id, kind, part = (int(item[k]) for k in ['id', 'type', 'part'])
        if not item['name'].strip():
            continue  # Reserved, unnamed item-template positions are not purchasable items.
        icon = int(item['icon_id'])
        icons.add(icon)
        category, ready = categories.get(id, ('equipment', True))
        if id not in categories and kind not in [0, 1, 2, 3, 4, 32, 35]:
            continue
        row = dict(id=id, type=kind, gender=int(item['gender']), name=item['name'], icon=icon,
                   part=part, category=category, ready=ready, slots=[-1, -1, -1], bag=-1,
                   frames=[], effect=-1, mountCounts=[], follow=[0, 0, 0, 0])
        if category in ['costumes', 'mini_pets']:
            mapping = maps['cai_trang' if kind == 5 else 'mini_pet'].get(id)
            if mapping:
                row['slots'] = [int(mapping[k]) for k in ['head', 'body', 'leg']]
                row['bag'] = int(mapping.get('bag', -1))
            if kind == 5 and part > 0 and part in parts and int(parts[part]['type']) in [0, 1, 2]:
                slot = int(parts[part]['type'])
                if row['slots'][slot] < 0:
                    row['slots'][slot] = part
        elif kind in [0, 1] and part >= 0:
            row['slots'][1 if kind == 0 else 2] = part
            row['ready'] = part in parts and int(parts[part]['type']) == (1 if kind == 0 else 2)
        elif category == 'backs':
            row['bag'] = part
        elif category == 'titles':
            row['effect'] = part
        elif category == 'mounts' and part >= 0:
            row['mountCounts'] = [names.get(f'mount_{part}_{layer}', 0) for layer in [0, 1]]
        elif category == 'follow_pets':
            pet = maps['pet_follow'].get(id)
            if pet:
                row['follow'] = [int(pet[k]) for k in ['icon', 'width', 'height', 'frame']]
                if ready:
                    icons.add(row['follow'][0])
        if ready:
            for pid in row['slots']:
                if pid >= 0 and pid in parts:
                    icons.update(int(f[0]) for f in json.loads(parts[pid]['data']) if f and int(f[0]) > 0)
            if 201 <= row['bag'] < 255:
                row['effect'] = row['bag']
            elif row['bag'] in flags:
                row['frames'] = [int(i) for i in flags[row['bag']]['icon_data'].split(',')]
                icons.update(row['frames'])
        tests.append(row)
    for pid in [0, 57, 58] + [row['slots'][0]+1 for row in tests if row['ready'] and row['slots'][0] >= 0
                              and row['slots'][0]+1 in parts and int(parts[row['slots'][0]+1]['type']) == 0]:
        if pid in parts:
            icons.update(int(f[0]) for f in json.loads(parts[pid]['data']) if f and int(f[0]) > 0)
    # The checkout contains unrelated resource edits. Compare the deployed Git
    # revision, not uncommitted working-tree PNG bytes, against the native cache.
    image_rows = []
    cached = {}
    changed = set()
    if not args.working_tree and args.hash_cache and args.hash_cache.is_file():
        previous = json.loads(args.hash_cache.read_text(encoding='utf-8'))
        revision = previous.get('resourceRevision')
        if revision:
            changed = set(subprocess.check_output(['git', 'diff', '--name-only', revision, 'HEAD', '--',
                'Server/resources/normal/image/4/icon'], text=True).splitlines())
            cached = {row['id']: row for row in previous['icons']}
    ordered = [id for id in sorted(icons) if id not in cached
               or f'Server/resources/normal/image/4/icon/{id}.png' in changed]
    image_rows.extend(cached[id] for id in sorted(icons) if id in cached and id not in ordered)
    if args.working_tree:
        for id in ordered:
            file = Path(f'Server/resources/normal/image/4/icon/{id}.png')
            image_rows.append({'id': id, 'sha256': hashlib.sha256(file.read_bytes()).hexdigest() if file.is_file() else ''})
        ordered = []
    process = subprocess.Popen(['git', 'cat-file', '--batch'], stdin=subprocess.PIPE, stdout=subprocess.PIPE)
    def feed():
        for id in ordered:
            process.stdin.write(f'HEAD:Server/resources/normal/image/4/icon/{id}.png\n'.encode())
        process.stdin.close()
    writer = threading.Thread(target=feed)
    writer.start()
    for id in ordered:
        header = process.stdout.readline().split()
        if header[-1] == b'missing':
            image_rows.append({'id': id, 'sha256': ''})
        else:
            payload = process.stdout.read(int(header[-1]))
            process.stdout.read(1)
            image_rows.append({'id': id, 'sha256': hashlib.sha256(payload).hexdigest()})
    writer.join()
    assert process.wait() == 0
    plan = {'snapshotSha256': hashlib.sha256(args.snapshot.read_bytes()).hexdigest(),
            'resourceRevision': subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip(),
            'workingTreeResources': args.working_tree,
            'inventory': [dict(id=int(r['id']), icon=int(r['icon_id']), type=int(r['type']), part=int(r['part']))
                          for r in data['item_template'] if r['name'].strip()],
            'items': tests, 'icons': image_rows, 'audit': audit['counts'],
            'scope': 'All named visual items and ordinary equipment; all named inventory icons; reserved unnamed templates excluded'}
    args.output.write_text(json.dumps(plan, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps({'items': len(tests), 'images': len(image_rows), 'missingSourceIcons': sum(not i['sha256'] for i in image_rows), 'audit': audit['counts']}))


if __name__ == '__main__':
    main()
