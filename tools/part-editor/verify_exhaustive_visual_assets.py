"""Decode every referenced PNG at x1-x4 from the tested Git resource revision.

Unrelated working-tree PNG edits are read from Git, not treated as deployed art.
Requires Pillow. Does not modify images or connect to a database.
"""
import argparse
import io
import json
import subprocess
import threading
from pathlib import Path
from PIL import Image


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--plan', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--named-only', action='store_true')
    args = parser.parse_args()
    plan = json.loads(args.plan.read_text(encoding='utf-8'))
    revision = plan['resourceRevision']
    changed = set(subprocess.check_output(['git', 'diff', '--name-only', revision, '--',
        'Server/resources/normal/image', 'Server/resources/ThanhBN/img_by_name'], text=True).splitlines())
    paths = [] if args.named_only else [f'Server/resources/normal/image/{z}/icon/{r["id"]}.png'
             for r in plan['icons'] if r['sha256'] for z in range(1, 5)]
    named = {f'mount_{r["part"]}_{layer}' for r in plan['items'] if r['ready']
             and r['category'] == 'mounts' and r['mountCounts'] for layer in [0, 1]}
    paths.extend(f'Server/resources/ThanhBN/img_by_name/x{z}/{name}.png' for name in sorted(named) for z in range(1, 5))
    report = {'resourceRevision': revision, 'checkedPngs': 0, 'decodeErrors': [],
              'missingPngs': [], 'emptyOrSinglePixel': {}, 'knownMissingSourceIcons':
              [r['id'] for r in plan['icons'] if not r['sha256']]}

    def inspect(path, data):
        try:
            with Image.open(io.BytesIO(data)) as original:
                original.load()
                im = original.convert('RGBA')
                if max(im.size) <= 1 or not im.getchannel('A').getbbox():
                    zoom = int(Path(path).parts[-2][1:]) if '/img_by_name/' in path else int(Path(path).parts[-3])
                    report['emptyOrSinglePixel'].setdefault(Path(path).stem, []).append(zoom)
            report['checkedPngs'] += 1
        except Exception as e:
            report['decodeErrors'].append({'path': path, 'error': str(e)})

    dirty = []
    for path in paths:
        file = Path(path)
        if path in changed or not file.is_file():
            dirty.append(path)
        else:
            inspect(path, file.read_bytes())
    process = subprocess.Popen(['git', 'cat-file', '--batch'], stdin=subprocess.PIPE, stdout=subprocess.PIPE)
    def feed():
        for path in dirty:
            process.stdin.write(f'{revision}:{path}\n'.encode())
        process.stdin.close()
    writer = threading.Thread(target=feed)
    writer.start()
    for path in dirty:
        header = process.stdout.readline().split()
        if header[-1] == b'missing':
            report['missingPngs'].append(path)
        else:
            data = process.stdout.read(int(header[-1]))
            process.stdout.read(1)
            inspect(path, data)
    writer.join()
    assert process.wait() == 0
    report['passed'] = not report['decodeErrors'] and not report['missingPngs']
    args.output.write_text(json.dumps(report, indent=2)+'\n', encoding='utf-8')
    print(json.dumps({k: v if not isinstance(v, (list, dict)) else len(v) for k, v in report.items()}))
    if not report['passed']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
