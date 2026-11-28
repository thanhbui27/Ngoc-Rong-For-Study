"""Convert the metadata-only DBeaver CSV export into an offline review snapshot.

No database connection, Docker, SSH, account data or inventory export is used.
Run snapshot.sql in DBeaver and export the complete query result as UTF-8 CSV.
"""
import argparse
import csv
import json
from pathlib import Path

KINDS = {"items", "aliases", "sources", "costumes", "mini_pets", "follow_pets", "columns", "migrations"}


def convert(source):
    result = {key: [] for key in sorted(KINDS)}
    with source.open(encoding="utf-8-sig", newline="") as stream:
        reader = csv.DictReader(stream)
        if reader.fieldnames != ["kind", "payload"]:
            raise ValueError("Expected the kind,payload metadata query result")
        for row in reader:
            kind = row["kind"]
            if kind not in KINDS:
                raise ValueError("Unexpected export category; do not export player/account rows")
            payload = json.loads(row["payload"])
            if not isinstance(payload, dict):
                raise ValueError("Expected a metadata object")
            result[kind].append(payload)
    if not result["items"]:
        raise ValueError("Empty catalog export")
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("csv", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    snapshot = convert(args.csv)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(snapshot, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps({key: len(rows) for key, rows in snapshot.items()}))
