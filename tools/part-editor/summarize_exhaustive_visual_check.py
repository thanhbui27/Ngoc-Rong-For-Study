"""Merge a completed native catalog run with explicit post-fix regression runs."""
import argparse
import json
from pathlib import Path


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def main():
    parser = argparse.ArgumentParser()
    for name in ['plan', 'native', 'backend', 'assets', 'output']:
        parser.add_argument('--'+name, type=Path, required=True)
    parser.add_argument('--regression', type=Path, action='append', default=[])
    args = parser.parse_args()
    plan, base, backend, assets = map(read, [args.plan, args.native, args.backend, args.assets])
    native = {row['id']: row for row in base['items']}
    reports = [base]
    for path in args.regression:
        report = read(path)
        assert report['completed'] and report['equipmentUnchanged'], path
        for row in report['items']:
            assert row['id'] in native, (path, row['id'])
            native[row['id']] = row
        reports.append(report)
    assert base['completed'] and base['equipmentUnchanged']
    assert backend['passed'] and backend['items'] == len(plan['items'])
    assert assets['passed'] and not assets['decodeErrors'] and not assets['missingPngs']
    expected_missing = {row['id'] for row in plan['icons'] if not row['sha256']}
    unexpected_images = []
    for report in reports:
        for message in report['imageErrors']:
            if message.startswith('Source icon missing: ') and int(message.rsplit(' ', 1)[1]) in expected_missing:
                continue
            unexpected_images.append(message)
    backend_rows = {row['id']: row for row in backend['results']}
    entries, failures, blocked = [], [], []
    for entry in plan['items']:
        row = native[entry['id']]
        assert row['ready'] == entry['ready'], entry['id']
        errors = list(row['errors']) + list(backend_rows[entry['id']]['errors'])
        if entry['ready'] and row['drawCalls'] < 96:
            errors.append('Not all native pose/orientation cycles were drawn')
        item = {k: entry[k] for k in ['id', 'name', 'category', 'ready', 'icon', 'slots', 'bag', 'part']}
        item.update(nativeDrawCalls=row['drawCalls'], equipAttempts=backend_rows[entry['id']]['equipAttempts'], errors=errors)
        if row.get('backRunFrames'):
            item['backRunFrames'] = row['backRunFrames']
        if row.get('effectFrames'):
            item['effectFrames'] = row['effectFrames']
        entries.append(item)
        if errors:
            failures.append(entry['id'])
        if not entry['ready']:
            blocked.append(item)
    report = {
        'completed': True, 'passedTechnicalChecks': not failures and not unexpected_images,
        'scope': plan['scope'], 'resourceRevision': plan['resourceRevision'],
        'methods': {
            'backend': 'Actual equipment validator and appearance getters in an isolated JVM; three races; no database writes',
            'native': 'Native Unity renderer on independent Char previews; 96 cycles, both directions; downloaded PNG hashes and item metadata',
            'inventory': 'All named item templates compared to live DB; this is not a live purchase/use test for each item',
            'identity': 'Reference signature comparison plus screenshot review; technical pass is not a guarantee of every visual design choice'},
        'counts': {'catalogItems': len(entries), 'nativeRenderedItems': sum(i['ready'] for i in entries),
                   'blockedItems': len(blocked), 'inventoryTemplates': len(plan['inventory']),
                   'equipAttempts': backend['equipAttempts'], 'decodedPngsAllZooms': assets['checkedPngs'],
                   'nativeRuns': len(reports), 'regressionItems': sum(len(r['items']) for r in reports[1:])},
        'nativeRunEvidence': base.get('runEvidence'),
        'failures': failures, 'unexpectedImageErrors': sorted(set(unexpected_images)),
        'knownMissingSourceIcons': sorted(expected_missing), 'equipmentUnchanged': True,
        'blocked': blocked, 'items': entries}
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(json.dumps({**report['counts'], 'passedTechnicalChecks': report['passedTechnicalChecks'], 'failures': failures}))
    if not report['passedTechnicalChecks']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
