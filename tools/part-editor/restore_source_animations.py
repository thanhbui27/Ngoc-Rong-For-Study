"""Restore visually reviewed accessory sequences from existing source PNGs.

No database connection. Requires the pre-V31 ReadVisualDatabase export.
The optional --animate-missing mode must be explicitly authorized: it creates
gentle motion from the same item's own icon, not recovered original animation.
"""
import argparse
import hashlib
import json
import math
from pathlib import Path
from PIL import Image


ORIGINALS = {
    1013: list(range(9642, 9649)),
    1025: list(range(20527, 20539)),
    1026: list(range(20540, 20552)),
    1027: list(range(20514, 20526)),
    1100: [10487, 10488],
    1112: [10612, 10613],
    1128: list(range(10644, 10648)),
    1129: list(range(10648, 10652)),
    1130: list(range(10652, 10656)),
    1137: [10656, 10657],
    1138: [10658, 10659],
    1139: list(range(10660, 10664)),
    1140: [10695, 10696],
    1149: [10692, 10693],
    1185: [10896, 10897, 10898],
    1186: [10900, 10901, 10902],
    1231: [11242, 11243, 11244],
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--snapshot', type=Path, required=True)
    parser.add_argument('--animate-missing', action='store_true')
    args = parser.parse_args()
    raw = json.loads(args.snapshot.read_text(encoding='utf-8'))
    data = {k: [{k.lower(): v for k, v in r.items()} for r in rows] for k, rows in raw.items()}
    items = {int(i['id']): i for i in data['item_template']}
    flags = {int(f['id']): f for f in data['flag_bag']}
    prior = json.loads(Path('tools/part-editor/remaining-visual-repairs.json').read_text(encoding='utf-8'))
    static = [r for r in prior['backs'] if r['mode'] == 'same_item_static']
    sql = ['-- Restore verified original back frames. Existing item/part IDs stay stable.']
    report = {'original_sequences': [], 'derived_motion': [], 'still_static': [], 'assets': [],
              'reviewed_sources': ['normal/image/1..4/icon', 'clone test', 'NRO-server14/15 assets',
                                   'Unity Resources', 'Mod Local.rar/resources.assets', 'NroHihi/pc.rar/resources.assets']}
    assets = set()
    old_report = Path('tools/part-editor/restored-animation-frames.json')
    prior_assets = {r['path']: r['sha256'] for r in json.loads(old_report.read_text(encoding='utf-8'))['assets']} if old_report.exists() else {}

    def quote(text):
        return "'" + str(text).replace("'", "''") + "'"

    def path(icon, zoom):
        return Path(f'Server/resources/normal/image/{zoom}/icon/{icon}.png')

    def add_frames(item, frame_ids, mode):
        i = items[item]
        f = flags[int(i['part'])]
        assert int(f['id']) == next(r['part'] for r in static if r['item'] == item)
        assert f['icon_data'].strip() == i['icon_id'], 'Current flag is no longer the known static fallback'
        frames = ','.join(map(str, frame_ids))
        sql.append(f'UPDATE `flag_bag` SET `icon_data`={quote(frames)} WHERE `id`={f["id"]}'
                   f' AND BINARY `NAME`=BINARY {quote(f["name"])} AND `icon_id`={f["icon_id"]}'
                   f' AND `icon_data`={quote(f["icon_data"])};')
        evidence = {'item': item, 'name': i['name'], 'flag': int(f['id']), 'frames': frame_ids}
        for image_id in frame_ids:
            for zoom in range(1, 5):
                image = path(image_id, zoom)
                assert image.is_file(), image
                with Image.open(image) as png:
                    png.verify()
                assets.add(image.as_posix())
        report['original_sequences' if mode == 'original' else 'derived_motion'].append(evidence)

    # These are original complete sequences, not neighboring-ID guesses: each
    # has been checked against the item's appearance frame by frame.
    for item, frames in ORIGINALS.items():
        add_frames(item, frames, 'original')

    next_icon = 32615
    used_icons = {int(i['icon_id']) for i in items.values()}
    used_icons.update(int(r['avatar_id']) for r in data['head_avatar'])
    used_icons.update(int(r['icon']) for r in data['pet_follow'])
    used_icons.update(frame[0] for part in data['part'] for frame in json.loads(part['data']) if frame)
    used_icons.update(int(v) for f in data['flag_bag'] for v in f['icon_data'].split(','))

    def motion(icon, zoom):
        # Keep the original artwork, scale and alpha. The fixed canvas provides
        # room for tiny whole-object tilts and a two-pixel float; no new anatomy.
        originals = [Image.open(path(icon, z)).convert('RGBA') for z in range(1, 5)]
        width = max(math.ceil(a.width/z) for z, a in enumerate(originals, 1)) + 8
        height = max(math.ceil(a.height/z) for z, a in enumerate(originals, 1)) + 8
        source = originals[zoom-1]
        result = []
        for bob, angle in zip([0, -1, -2, -1, 0, 1, 2, 1], [0, -2, -3, -2, 0, 2, 3, 2]):
            canvas = Image.new('RGBA', (width*zoom, height*zoom))
            canvas.alpha_composite(source, ((canvas.width-source.width)//2, (canvas.height-source.height)//2+bob*zoom))
            result.append(canvas.rotate(angle, resample=Image.Resampling.NEAREST, expand=False))
        return result

    for row in static:
        item = row['item']
        if item in ORIGINALS:
            continue
        if not args.animate_missing:
            report['still_static'].append({'item': item, 'kind': 'back', 'reason': 'No original sequence found'})
            continue
        i = items[item]
        ids = list(range(next_icon, next_icon+8))
        assert max(ids) < 32768 and not used_icons.intersection(ids)
        for zoom in range(1, 5):
            for id, frame in zip(ids, motion(int(i['icon_id']), zoom)):
                target = path(id, zoom)
                if target.exists():
                    assert prior_assets.get(target.as_posix()) == hashlib.sha256(target.read_bytes()).hexdigest(), 'Unrelated image ID already exists'
                frame.save(target)
        next_icon += 8
        add_frames(item, ids, 'derived')
        report['derived_motion'][-1]['source_icon'] = int(i['icon_id'])
        report['derived_motion'][-1]['kind'] = 'back'

    for row in prior['mounts']:
        if row['mode'] != 'same_mount_static':
            continue
        item, part = row['item'], row['part']
        if not args.animate_missing:
            report['still_static'].append({'item': item, 'kind': 'mount', 'reason': 'No original named sprite found'})
            continue
        name = f'mount_{part}_1'
        old = next(r for r in data['img_by_name'] if r['name'] == name)
        assert int(old['n_frame']) == 1
        for zoom in range(1, 5):
            frames = motion(int(items[item]['icon_id']), zoom)
            atlas = Image.new('RGBA', (frames[0].width, frames[0].height*len(frames)))
            for n, frame in enumerate(frames):
                atlas.alpha_composite(frame, (0, n*frame.height))
            file = Path(f'Server/resources/ThanhBN/img_by_name/x{zoom}/{name}.png')
            atlas.save(file)
            assets.add(file.as_posix())
        sql.append(f'UPDATE `img_by_name` SET `n_frame`=8 WHERE `name`={quote(name)} AND `n_frame`=1;')
        report['derived_motion'].append({'item': item, 'kind': 'mount', 'name': name, 'frames': 8,
                                         'source_icon': int(items[item]['icon_id'])})

    sql.append('UPDATE `admin_editor_state` SET `data_version`=32,`item_version`=30 '
               'WHERE `id`=1 AND `data_version`=31 AND `item_version`=29;')
    Path('db/migrations/V31__restore_accessory_animation_frames.sql').write_bytes(('\n'.join(sql)+'\n').encode('utf-8'))
    report['assets'] = [{'path': f, 'sha256': hashlib.sha256(Path(f).read_bytes()).hexdigest()} for f in sorted(assets)]
    Path('tools/part-editor/restored-animation-frames.json').write_bytes((json.dumps(report, ensure_ascii=False, indent=2)+'\n').encode('utf-8'))
    print(json.dumps({k: len(v) for k, v in report.items() if isinstance(v, list)}, ensure_ascii=False))


if __name__ == '__main__':
    main()
