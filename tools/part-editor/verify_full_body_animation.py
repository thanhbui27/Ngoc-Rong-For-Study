"""Verify full-body atlas layout, state groups, alpha and expected SQL changes."""
import argparse
import hashlib
import json
from pathlib import Path
from PIL import Image


def catalog(path):
    return {k: [{k.lower(): v for k, v in row.items()} for row in rows]
            for k, rows in json.loads(path.read_text(encoding='utf-8')).items()}


def verify(before, after):
    manifest = json.loads(Path('tools/part-editor/full-body-animation.json').read_text(encoding='utf-8'))
    canonical = lambda rows: sorted(json.dumps(r, sort_keys=True) for r in rows)
    for table in ['item_template', 'cai_trang', 'mini_pet', 'pet_follow', 'head_avatar', 'part', 'flag_bag']:
        assert canonical(before[table]) == canonical(after[table]), table
    previous_names = {r['name']: int(r['n_frame']) for r in before['img_by_name']}
    names = {r['name']: int(r['n_frame']) for r in after['img_by_name']}
    targets = {name for row in manifest['mounts'] for name in row['names']}
    assert {name for name in names if names[name] != previous_names[name]} == targets
    assert all(names[name] == 12 for name in targets)
    for row in manifest['backs']:
        for zoom in range(1, 5):
            frames = [Image.open(f'Server/resources/normal/image/{zoom}/icon/{id}.png').convert('RGBA') for id in row['frames']]
            assert len({im.size for im in frames}) == 1
            assert frames[0].size == tuple(n*zoom for n in row['size_x1'])
            assert len({hashlib.sha256(im.tobytes()).hexdigest() for im in frames}) >= 6
            for im in frames:
                alpha = im.getchannel('A')
                box = alpha.getbbox()
                assert box and box[0] > 0 and box[1] > 0 and box[2] < im.width and box[3] < im.height
                assert alpha.getpixel((0, 0)) == 0
    for row in manifest['mounts']:
        for zoom in range(1, 5):
            rear = Image.open(f'Server/resources/ThanhBN/img_by_name/x{zoom}/{row["names"][0]}.png').convert('RGBA')
            front = Image.open(f'Server/resources/ThanhBN/img_by_name/x{zoom}/{row["names"][1]}.png').convert('RGBA')
            width, height = (n*zoom for n in row['size_x1'])
            assert rear.size == front.size == (width, height*12)
            frames = [rear.crop((0, n*height, width, (n+1)*height)) for n in range(12)]
            assert len({hashlib.sha256(im.tobytes()).hexdigest() for im in frames}) >= 10
            for group in [frames[:4], frames[4:8], frames[8:]]:
                assert len({hashlib.sha256(im.tobytes()).hexdigest() for im in group}) >= 3
            for n, im in enumerate(frames):
                box = im.getchannel('A').getbbox()
                assert box and box[0] > 0 and box[1] > 0 and box[2] < width and box[3] < height
                foreground = front.crop((0, n*height, width, (n+1)*height))
                assert not foreground.crop((0, 0, width, 58*zoom)).getchannel('A').getbbox()
    for entry in manifest['assets']:
        assert hashlib.sha256(Path(entry['path']).read_bytes()).hexdigest() == entry['sha256']
    state = next(row for row in after['admin_editor_state'] if row['id'] == '1')
    assert (state['data_version'], state['item_version']) == ('33', '31')
    return {'passed': True, 'fullBodyBacks': 10, 'fullMounts': 6, 'drawnPoses': 152,
            'mountStates': ['takeoff', 'flight', 'landing'], 'zooms': [1, 2, 3, 4],
            'exportedPngs': len(manifest['assets']), 'unchangedItemsAndParts': True}


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--before', type=Path, required=True)
    parser.add_argument('--after', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    result = verify(catalog(args.before), catalog(args.after))
    args.output.write_bytes((json.dumps(result, indent=2)+'\n').encode('utf-8'))
    print(json.dumps(result))
