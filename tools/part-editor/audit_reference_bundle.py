"""Trace a captured bundle's binary records, frame PNGs and project mappings.

Only --apply changes files: it fills the verified dart/effect placeholders and
appends missing records. It never overwrites colliding part or image IDs.
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
import re
from pathlib import Path
import struct
import sys

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/clone-server'))
from decode_game_data import DECODERS, NAMES, Reader, decode_blob, referenced_image_ids
from sql_seed import rows, values


def digest(data):
    return hashlib.sha256(data).hexdigest()


class SingleRecord(Reader):
    def count(self, label, maximum=32767):
        if not hasattr(self, 'started'):
            self.started = True
            return 1
        return super().count(label, maximum)


def record_bytes(name, data):
    count = struct.unpack_from('>h', data)[0]
    offset, result = 2, []
    for _ in range(count):
        reader = SingleRecord(data)
        reader.pos = offset
        DECODERS[name](reader)
        result.append(data[offset:reader.pos])
        offset = reader.pos
    if offset != len(data):
        raise ValueError(f'Unparsed bytes in {name}')
    return result


def merge(name, current, reference):
    before, source = decode_blob(name, current), decode_blob(name, reference)
    chunks, incoming = record_bytes(name, current), record_bytes(name, reference)
    changes = []
    for index, wanted in enumerate(source):
        if index >= len(before):
            chunks.append(incoming[index])
            changes.append({'index': index, 'id': wanted['id'], 'action': 'append',
                            'empty': name == 'effect' and not wanted['frames']})
        elif before[index] != wanted:
            old = before[index]
            empty_dart = (name == 'dart' and old['id'] == 63
                          and all(not old[k] for k in ('tail', 'tail_border', 'xd1', 'xd2', 'head', 'head_border')))
            placeholder_effect = (name == 'effect' and old['id'] == 173 and old['frames'] == [
                {'image_id': 20, 'dx': -1, 'dy': -25},
                {'image_id': 16, 'dx': -3, 'dy': -16},
                {'image_id': 34, 'dx': 0, 'dy': -8}])
            if empty_dart or placeholder_effect:
                chunks[index] = incoming[index]
                changes.append({'index': index, 'id': wanted['id'], 'action': 'fill_placeholder', 'empty': False})
    result = struct.pack('>h', len(chunks)) + b''.join(chunks)
    decode_blob(name, result)
    return result, changes


def audit(reference, output, apply=False, snapshot_path=None):
    reference = reference.resolve()
    tables = defaultdict(list)
    for table, row in rows(ROOT / 'ngocrong-clean.sql', {'flag_bag', 'pet_follow', 'img_by_name'}):
        tables[table].append(row)
    flags = {int(row['id']): row for row in tables['flag_bag']}
    pets = {int(row['id_temp']): row for row in tables['pet_follow']}
    names = {row['NAME']: int(row['n_frame']) for row in tables['img_by_name']}
    report = {'scope': 'Local source files, seed and migrations; not the live database',
              'reference': str(reference), 'binary': {}, 'asset_files': {}, 'flags': [],
              'unresolved_image_ids': {}, 'repairs': [], 'apply_requested': apply}
    for name in NAMES:
        source = (reference / f'game-data/{name}.bin').read_bytes()
        path = ROOT / f'Server/resources/ThanhBN/update_data/{name}'
        current = path.read_bytes()
        wanted, present = decode_blob(name, source), decode_blob(name, current)
        decoded_path = reference / f'decoded/{name}.json'
        if json.loads(decoded_path.read_text(encoding='utf-8')) != wanted:
            raise ValueError(f'{name}: decoded cache differs from the supplied binary; decode it first')
        row = {'source_records': len(wanted), 'project_records_before': len(present),
               'source_sha256': digest(source), 'project_sha256_before': digest(current),
               'missing_indexes_before': list(range(len(present), len(wanted))),
               'different_indexes_before': [i for i in range(min(len(wanted), len(present))) if wanted[i] != present[i]]}
        if name in ('dart', 'effect'):
            updated, changes = merge(name, current, source)
            # Every imported small image must have matching native art at all zooms.
            for change in changes:
                record = wanted[change['index']]
                if name == 'effect':
                    ids = {f['image_id'] for f in record['frames']}
                else:
                    ids = {i for key in ('tail', 'tail_border', 'xd1', 'xd2', 'head', 'head_border')
                           for group in record[key] for i in (group if isinstance(group, list) else [group])}
                for zoom in range(1, 5):
                    for image_id in ids:
                        source_png = reference / f'icons/zoom{zoom}/{image_id}.png'
                        target_png = ROOT / f'Server/resources/normal/image/{zoom}/icon/{image_id}.png'
                        if source_png.read_bytes() != target_png.read_bytes():
                            raise ValueError(f'Conflicting art for {name} {record["id"]}, image {image_id} x{zoom}')
            if apply and updated != current:
                backup = ROOT.parent / '.codex-backups/reference-game-data-20261130' / name
                backup.parent.mkdir(parents=True, exist_ok=True)
                if not backup.exists():
                    backup.write_bytes(current)
                path.write_bytes(updated)
            row['planned_repairs'] = changes
            row['project_records_after'] = len(decode_blob(name, path.read_bytes()))
            row['project_sha256_after'] = digest(path.read_bytes())
            report['repairs'].extend({'kind': name, **change} for change in changes)
        report['binary'][name] = row
    report['binary']['part']['served_source'] = 'PartManager serializes SQL part rows; update_data/part is an inactive historical file'
    report['binary']['part']['already_staged_in_reference_namespace'] = (
        (reference / 'game-data/part.bin').read_bytes()
        == (ROOT / 'Server/resources/reference/server14/part.bin').read_bytes())

    counts, missing, different = Counter(), [], []
    for zoom in range(1, 5):
        folder = reference / f'assets/zoom{zoom}/reference'
        for source in folder.glob('*.png'):
            kind = source.stem.split('-')[0]
            counts[kind] += 1
            if kind == 'dynamic':
                target = ROOT / f'Server/Eff/effect/x{zoom}/img/ImgEffect_{source.stem[8:]}.png'
            elif kind == 'sprite':
                target = ROOT / f'Server/resources/ThanhBN/img_by_name/x{zoom}/{source.stem[7:]}.png'
            elif kind == 'mob':
                target = ROOT / f'Server/resources/normal/image/{zoom}/monster/{source.stem[4:]}.png'
                if not (ROOT / f'Server/mob/x{zoom}/{source.stem[4:]}').is_file():
                    missing.append(f'mob packet {source.stem[4:]} x{zoom}')
            elif kind == 'pet':
                target = ROOT / f'Server/resources/normal/image/{zoom}/icon/{pets[int(source.stem[4:])]["icon"]}.png'
            elif kind == 'flag':
                asset_id, frame = map(int, source.stem[5:].split('-'))
                icons = [int(i.strip()) for i in flags[asset_id]['icon_data'].split(',')]
                target = ROOT / f'Server/resources/normal/image/{zoom}/icon/{icons[frame]}.png'
            else:
                raise ValueError(f'Unknown asset {source}')
            if not target.is_file():
                missing.append(str(target.relative_to(ROOT)))
            elif target.read_bytes() != source.read_bytes():
                different.append({'source': str(source.relative_to(reference)), 'target': str(target.relative_to(ROOT))})
        # Keep xN in resource paths: it is part of the client's cache key.
        for source in (reference / f'resources/zoom{zoom}').rglob('*.png'):
            counts['resource'] += 1
            target = ROOT / f'Server/resources/normal/data/{zoom}' / source.relative_to(reference / f'resources/zoom{zoom}')
            if not target.is_file():
                missing.append(str(target.relative_to(ROOT)))
        for source in (reference / f'icons/zoom{zoom}').glob('*.png'):
            counts['icon'] += 1
            if not (ROOT / f'Server/resources/normal/image/{zoom}/icon/{source.name}').is_file():
                missing.append(f'icon {source.stem} x{zoom}')
        referenced = referenced_image_ids(reference / 'decoded')
        report['unresolved_image_ids'][str(zoom)] = sorted(i for i in referenced
            if not (reference / f'icons/zoom{zoom}/{i}.png').is_file()
            and not (ROOT / f'Server/resources/normal/image/{zoom}/icon/{i}.png').is_file())
    report['asset_files'] = {'checked_by_kind': dict(counts), 'missing': missing, 'different_existing_art': different}

    snapshot_path = snapshot_path or ROOT / 'target/item-sync-reviewed-export.json'
    live_catalog = None
    if snapshot_path.is_file():
        snapshot = json.loads(snapshot_path.read_text(encoding='utf-8'))
        if 'item_template' in snapshot:
            live_catalog = snapshot
            items = []
            for source in snapshot['item_template']:
                item = {k.lower(): v for k, v in source.items()}
                for key in ('id', 'type', 'part', 'icon_id'):
                    item[key] = int(item[key])
                items.append(item)
            report['scope'] = 'Local source files and supplied database catalog export; native rendering reported separately'
        else:
            items = snapshot['items']
        mapping_source = str(snapshot_path)
    else:
        items = [{'id': int(v['id']), 'type': int(v['TYPE']), 'name': v['NAME'], 'part': int(v['part']), 'icon_id': int(v['icon_id'])}
                 for _, v in rows(ROOT / 'ngocrong-clean.sql', {'item_template'})]
        mapping_source = 'SQL seed only (a current catalog export was not supplied)'
    # V30/V31 preserve artwork under new flag IDs. Compare the ordered frames
    # as well as IDs, so e.g. original flag 85 remains covered through flag 110.
    effective_flags = {i: dict(v) for i, v in flags.items()}
    repair = (ROOT / 'db/migrations/V30__repair_remaining_visual_equipment.sql').read_text(encoding='utf-8')
    for match in re.finditer(r'INSERT INTO `flag_bag` .*? SELECT (.*?) WHERE', repair):
        v = values('(' + match[1] + ')')
        effective_flags[int(v[0])] = {'icon_data': v[3]}
    repair = (ROOT / 'db/migrations/V31__restore_accessory_animation_frames.sql').read_text(encoding='utf-8')
    for match in re.finditer(r"UPDATE `flag_bag` SET `icon_data`='([^']*)' WHERE `id`=(\d+)", repair):
        effective_flags[int(match[2])]['icon_data'] = match[1]
    if live_catalog is not None:
        effective_flags = {int(row['id']): row for row in live_catalog['flag_bag']}
    before_items = list(items)
    items = [dict(i) for i in items]
    for item in items if live_catalog is None else []:
        if item['type'] in (11,17) and ((item['part'] in (77,83) and item.get('icon_id') == 14048)
                or (item['part'] == 78 and item.get('icon_id') == 14055)
                or (item['part'] == 79 and item.get('icon_id') == 14062)):
            item['part'] = 220
    for item_id, name, part in ([] if live_catalog is not None else [(3114, 'Con tím', 59), (3115, 'Thổ Thần Lasuna', 220), (3116, 'Nguyện thần', 97)]):
        if not any(i['type'] in (11,17) and i['part'] == part
                   and (part != 220 or i.get('icon_id') == 14048) for i in items):
            items.append({'id': item_id, 'name': name, 'type': 11, 'part': part})
    for path in sorted((reference / 'decoded/animations/zoom4/reference').glob('flag-*.json'), key=lambda p: int(p.stem[5:])):
        value = json.loads(path.read_text(encoding='utf-8'))
        asset_id = int(path.stem[5:])
        linked = [{'catalog_item_id': item['id'], 'name': item['name'], 'type': item['type']}
                  for item in before_items if item['type'] in (11, 17, 39) and item['part'] == asset_id]
        sequence = tuple(int(i.strip()) for i in flags[asset_id]['icon_data'].split(','))
        equivalent_flags = {i for i, v in effective_flags.items()
                            if tuple(int(n.strip()) for n in v['icon_data'].split(',')) == sequence}
        resolved = [{'catalog_item_id': item['id'], 'name': item['name'], 'flag_id': item['part']}
                    for item in items if item['type'] in (11,17) and item['part'] in equivalent_flags]
        if asset_id == 210:
            resolved = ([{'catalog_item_id': i['id'], 'name': i['name'], 'dynamic_effect_id': 219}
                         for i in items if i['type'] == 39 and i['part'] == 219]
                        if live_catalog is not None else
                        [{'catalog_item_id': 3117, 'name': 'Danh Hiệu Bất Bại', 'dynamic_effect_id': 219}])
        if asset_id in (77,78,79,83):
            resolved = [{'catalog_item_id': i['id'], 'name': i['name'], 'dynamic_effect_id': 220,
                         'source_parts': [1583,1584,1585]} for i in items if i['type'] in (11,17) and i['part'] == 220]
        report['flags'].append({'id': asset_id, 'name': value['name'], 'frames': len(value['frame_paths']),
                                'image_ids': [int(i.strip()) for i in flags[asset_id]['icon_data'].split(',')],
                                'existing_item_links_in_catalog': linked,
                                'item_links_after_V49_including_identical_frame_sequences': resolved,
                                'special_use': {28: 'task baby', 30: 'Namek ball', 31: 'black ball'}.get(asset_id)})
    report['mapping_evidence'] = {'catalog': mapping_source, 'snapshot_sha256': digest(snapshot_path.read_bytes()) if snapshot_path.is_file() else None,
        'note': ('Item IDs and ordered flag frames read from the supplied database export; no planned item links synthesized.'
                 if live_catalog is not None else
                 'Names/frame sequences from seed and V30/V31/V49. Catalog IDs precede V40 except new IDs 3114..3117; V40 preserves visual mappings. V49 links are planned until migration is applied.')}
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps({'binary_repairs': len(report['repairs']), 'files_checked': dict(counts),
                      'missing_files': len(missing), 'flag_sets': len(report['flags']),
                      'unresolved_image_ids_per_zoom': {z: len(v) for z, v in report['unresolved_image_ids'].items()}}))
    return report


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--reference', type=Path, default=ROOT.parent / 'clone test')
    parser.add_argument('--out', type=Path, default=ROOT / 'tools/part-editor/reference-bundle-audit.json')
    parser.add_argument('--apply', action='store_true')
    parser.add_argument('--snapshot', type=Path, help='Catalog JSON export containing items with id/type/name/part')
    args = parser.parse_args()
    audit(args.reference, args.out, args.apply, args.snapshot)
