"""Export image_gen full-body sprite sheets to native NRO x1–x4 resources.

Raw image_gen artwork/prompts are retained alongside this reproducible atlas export.
This replaces V31's icon bobbing; it does not alter its 17 recovered source sets.
"""
import argparse
import hashlib
import json
from pathlib import Path
from PIL import Image, ImageOps

ART = Path('tools/part-editor/artwork/full-animation')
BACKS = [1109, 1158, 1159, 1160, 1161, 1162, 1163, 1164, 1197, 2106]


def cells(file, rows):
    sheet = Image.open(file).convert('RGBA')
    result = []
    for row in range(rows):
        for col in range(4):
            cell = sheet.crop((round(col*sheet.width/4), round(row*sheet.height/rows),
                               round((col+1)*sheet.width/4), round((row+1)*sheet.height/rows)))
            # The generated PNGs contain nearly invisible alpha=1/2 RGB noise.
            # Drop only that export noise; retain real alpha and artwork edges.
            alpha = cell.getchannel('A').point(lambda value: 0 if value <= 8 else value)
            cell.putalpha(alpha)
            box = alpha.point(lambda value: 255 if value > 16 else 0).getbbox()
            assert box, f'Empty cell: {file} {row}/{col}'
            cell = cell.crop(box)
            result.append(cell)
    return result


def fitted(sequence, size, limit, bottom, flip=False):
    scale = min(limit[0]/max(im.width for im in sequence), limit[1]/max(im.height for im in sequence))
    frames = []
    for n, source in enumerate(sequence):
        width, height = max(1, round(source.width*scale)), max(1, round(source.height*scale))
        sprite = source.resize((width, height), Image.Resampling.LANCZOS)
        if flip:
            sprite = ImageOps.mirror(sprite)
        frame = Image.new('RGBA', size)
        frame.alpha_composite(sprite, ((size[0]-width)//2, bottom-height))
        assert frame.getchannel('A').getbbox()
        frames.append(frame)
    return frames


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--snapshot', type=Path, required=True)
    args = parser.parse_args()
    data = json.loads(args.snapshot.read_text(encoding='utf-8'))
    data = {k: [{k.lower(): v for k, v in r.items()} for r in rows] for k, rows in data.items()}
    flags = {int(row['id']): row for row in data['flag_bag']}
    old = json.loads(Path('tools/part-editor/restored-animation-frames.json').read_text(encoding='utf-8'))
    sets = {row['item']: row for row in old['derived_motion'] if row.get('kind') == 'back'}
    report = {'mode': 'built-in image_gen; full bodies and articulated action drawings',
              'backs': [], 'mounts': [], 'assets': [], 'raw_artwork': []}
    files = set()
    for item in BACKS:
        file = ART / f'back-{item}.png'
        raw = cells(file, 2)
        dwarf = 1158 <= item <= 1164
        # Idle actions in rows 0..3; walking in 4..7, selected by client status.
        if dwarf:
            raw = raw[4:] + raw[:4]
        size = (40, 48) if dwarf else (44, 48)
        limit = (32, 40) if dwarf else (36, 40)
        frames = fitted(raw, (size[0]*4, size[1]*4), (limit[0]*4, limit[1]*4), (size[1]-4)*4)
        ids = sets[item]['frames']
        assert len(ids) == 8 and max(ids) < 32768
        flag = flags[sets[item]['flag']]
        assert [int(v) for v in flag['icon_data'].split(',')] == ids
        for zoom in range(1, 5):
            for id, frame in zip(ids, frames):
                path = Path(f'Server/resources/normal/image/{zoom}/icon/{id}.png')
                frame.resize((size[0]*zoom, size[1]*zoom), Image.Resampling.NEAREST).save(path)
                files.add(path.as_posix())
        report['backs'].append({'item': item, 'flag': int(flag['id']), 'frames': ids, 'size_x1': size,
                                'actions': {'idle': [0, 1, 2, 3], 'walk': [4, 5, 6, 7]} if dwarf else {'loop': list(range(8))}})
        report['raw_artwork'].append(file.as_posix())

    sql = ['-- Full-body hand-drawn action atlases replace the V31 icon-motion atlases.',
           '-- 17 recovered source sequences and all existing item/part IDs stay unchanged.']
    for part in range(11, 17):
        file = ART / f'mount-{part}.png'
        sequence = cells(file, 3)
        size = (112, 96)
        # Native mount images face left; transMount flips them for rightward travel.
        frames = fitted(sequence, (448, 384), (400, 280), 340, flip=True)
        for layer in [0, 1]:
            name = f'mount_{part}_{layer}'
            previous = next(row for row in data['img_by_name'] if row['name'] == name)
            assert int(previous['n_frame']) == (1 if layer == 0 else 8)
            for zoom in range(1, 5):
                atlas = Image.new('RGBA', (size[0]*zoom, size[1]*zoom*12))
                for n, frame in enumerate(frames):
                    resized = frame.resize((size[0]*zoom, size[1]*zoom), Image.Resampling.NEAREST)
                    # Rear layer carries the complete creature. Its lower third is
                    # duplicated on the front layer to occlude the rider's feet,
                    # while the head/upper wings stay behind the rider's body.
                    if layer == 1:
                        cut = 58*zoom
                        resized.paste((0, 0, 0, 0), (0, 0, resized.width, cut))
                    atlas.alpha_composite(resized, (0, n*resized.height))
                path = Path(f'Server/resources/ThanhBN/img_by_name/x{zoom}/{name}.png')
                atlas.save(path)
                files.add(path.as_posix())
            sql.append(f"UPDATE `img_by_name` SET `n_frame`=12 WHERE `name`='{name}' AND `n_frame`={previous['n_frame']};")
        report['mounts'].append({'part': part, 'names': [f'mount_{part}_0', f'mount_{part}_1'], 'size_x1': size,
                                  'frames': 12, 'actions': {'takeoff': [0, 1, 2, 3], 'flight': [4, 5, 6, 7], 'landing': [8, 9, 10, 11]}})
        report['raw_artwork'].append(file.as_posix())
    sql.append('UPDATE `admin_editor_state` SET `data_version`=33,`item_version`=31 '
               'WHERE `id`=1 AND `data_version`=32 AND `item_version`=30;')
    Path('db/migrations/V32__install_full_body_mount_and_back_animation.sql').write_bytes(('\n'.join(sql)+'\n').encode('utf-8'))
    report['assets'] = [{'path': path, 'sha256': hashlib.sha256(Path(path).read_bytes()).hexdigest()} for path in sorted(files)]
    Path('tools/part-editor/full-body-animation.json').write_bytes((json.dumps(report, ensure_ascii=False, indent=2)+'\n').encode('utf-8'))
    print(json.dumps({'fullBodyBacks': len(report['backs']), 'fullMounts': len(report['mounts']), 'exportedPngs': len(files)}))


if __name__ == '__main__':
    main()
