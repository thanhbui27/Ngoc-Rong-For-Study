"""Acceptance checks for the V31 catalog and its source-derived animation assets."""
import argparse
import hashlib
import json
from pathlib import Path
from PIL import Image


def read(file):
    return {k: [{k.lower(): v for k, v in r.items()} for r in rows]
            for k, rows in json.loads(file.read_text(encoding='utf-8')).items()}


def visible_hash(image):
    rgba = image.convert('RGBA')
    normalized = Image.alpha_composite(Image.new('RGBA', rgba.size), rgba)
    return hashlib.sha256(normalized.tobytes()).hexdigest()


def verify(before, after, manifest):
    for table in ['item_template', 'part', 'cai_trang', 'mini_pet', 'pet_follow', 'head_avatar']:
        canonical = lambda rows: sorted(json.dumps(r, sort_keys=True) for r in rows)
        assert canonical(before[table]) == canonical(after[table]), f'Unrelated table changed: {table}'
    flags = {int(r['id']): r for r in after['flag_bag']}
    names = {r['name']: int(r['n_frame']) for r in after['img_by_name']}
    before_names = {r['name']: int(r['n_frame']) for r in before['img_by_name']}
    assert names.keys() == before_names.keys()
    assert {name for name in names if names[name] != before_names[name]} == {
        r['name'] for r in manifest['derived_motion'] if r.get('kind') == 'mount'}
    source_count = derived_count = 0
    for row in manifest['original_sequences'] + manifest['derived_motion']:
        if row.get('kind') == 'mount':
            assert names[row['name']] == 8
            for zoom in range(1, 5):
                atlas = Image.open(f'Server/resources/ThanhBN/img_by_name/x{zoom}/{row["name"]}.png')
                assert atlas.height % 8 == 0 and atlas.height > 0
                height = atlas.height // 8
                assert len({visible_hash(atlas.crop((0, n*height, atlas.width, (n+1)*height))) for n in range(8)}) >= 5
        else:
            assert [int(v) for v in flags[row['flag']]['icon_data'].split(',')] == row['frames']
            assert max(row['frames']) < 32768 and len(row['frames']) > 1
            for zoom in range(1, 5):
                frames = [Image.open(f'Server/resources/normal/image/{zoom}/icon/{id}.png') for id in row['frames']]
                assert len({visible_hash(frame) for frame in frames}) > 1
                if row.get('kind') == 'back':
                    assert len({frame.size for frame in frames}) == 1
                    for frame in frames:
                        bounds = frame.convert('RGBA').getbbox()
                        assert bounds and bounds[0] > 0 and bounds[1] > 0 and bounds[2] < frame.width and bounds[3] < frame.height
        if row in manifest['original_sequences']:
            source_count += 1
        else:
            derived_count += 1
    changed_flags = {int(r['id']) for r in before['flag_bag'] if r != flags[int(r['id'])]}
    assert changed_flags == {r['flag'] for r in manifest['original_sequences'] + manifest['derived_motion'] if 'flag' in r}
    for old in before['flag_bag']:
        new = flags[int(old['id'])]
        assert {k: v for k, v in old.items() if k != 'icon_data'} == {k: v for k, v in new.items() if k != 'icon_data'}
    for asset in manifest['assets']:
        assert hashlib.sha256(Path(asset['path']).read_bytes()).hexdigest() == asset['sha256'], asset['path']
    state = next(r for r in after['admin_editor_state'] if r['id'] == '1')
    assert (state['data_version'], state['item_version']) == ('32', '30')
    return {'passed': True, 'originalBackAnimations': source_count, 'sourceIconAnimations': derived_count,
            'zoomsVerified': [1, 2, 3, 4], 'assetsVerified': len(manifest['assets']),
            'unchangedItemAndPartTables': True, 'clippedGeneratedFrames': 0}


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--before', type=Path, required=True)
    parser.add_argument('--after', type=Path, required=True)
    parser.add_argument('--manifest', type=Path, default=Path('tools/part-editor/restored-animation-frames.json'))
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    result = verify(read(args.before), read(args.after), json.loads(args.manifest.read_text(encoding='utf-8')))
    args.output.write_bytes((json.dumps(result, indent=2)+'\n').encode('utf-8'))
    print(json.dumps(result))
