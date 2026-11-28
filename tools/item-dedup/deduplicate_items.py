"""Audit and merge proven duplicate item templates on an offline MariaDB.

Uses the existing Compose DB container, Python's standard library, and MariaDB's
CLI. Never imports a seed into the live DB. See README.md before applying.
"""
from __future__ import annotations

import argparse
from collections import defaultdict
import hashlib
import json
from pathlib import Path
import re
import subprocess


VISUALS = {
    "costumes": ("cai_trang", ("head", "body", "leg", "bag")),
    "mini_pets": ("mini_pet", ("head", "body", "leg")),
    "follow_pets": ("pet_follow", ("icon", "width", "height", "frame")),
}
PLAYER_COLUMNS = ("items_body", "items_bag", "items_box", "items_box_lucky_round", "pet_body")
SCALARS = (("item_shop", "temp_id"), ("item_shop", "item_exchange"),
           ("consignment_shop", "item_id"), ("collection_book", "item_id"))
PREFIX = re.compile(r"^S14 #\d+: chưa xác minh ngoại hình\. ")


def sql_value(value):
    if value is None:
        return "NULL"
    if isinstance(value, int):
        return str(value)
    if value == "":
        return "''"
    return "CONVERT(0x" + str(value).encode("utf-8").hex() + " USING utf8mb4)"


def ident(value):
    if not re.fullmatch(r"[A-Za-z_][A-Za-z_0-9]*", value):
        raise ValueError("Invalid SQL identifier")
    return "`" + value + "`"


class Database:
    def __init__(self, container="game-nro-db-1", database=None):
        self.container = container
        if database is not None:
            ident(database)
        self.database = database

    def execute(self, sql):
        command = 'MYSQL_PWD="$MARIADB_ROOT_PASSWORD" mariadb -uroot --default-character-set=utf8mb4 --batch --raw --skip-column-names '
        command += self.database or '"$MARIADB_DATABASE"'
        result = subprocess.run(["docker", "exec", "-i", self.container, "sh", "-c", command],
                                input=sql, capture_output=True, text=True, encoding="utf-8")
        if result.returncode:
            # Do not echo a failed statement that could contain private inventory.
            errors = "\n".join(x for x in result.stderr.splitlines() if x.startswith("ERROR"))
            raise RuntimeError("Database command failed: " + errors)
        return result.stdout

    def query(self, sql):
        return [json.loads(line) for line in self.execute(sql).splitlines() if line]

    def rows(self, table, columns):
        pairs = ",".join("'" + name + "'," + ident(column) for name, column in columns.items())
        return self.query("SELECT JSON_OBJECT(" + pairs + ") FROM " + ident(table) + ";")


def snapshot(db):
    data = {"items": db.rows("item_template", dict(id="id", type="TYPE", gender="gender", name="NAME",
                description="description", icon_id="icon_id", part="part", upgradable="is_up_to_up", power="power_require")),
            "sources": db.rows("admin_catalog_item_source", dict(server="source_server", source_id="source_item_id", id="item_id")),
            "columns": db.query("SELECT JSON_OBJECT('table',TABLE_NAME,'column',COLUMN_NAME,'type',DATA_TYPE,'key',COLUMN_KEY) "
                                "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE()")}
    for kind, (table, fields) in VISUALS.items():
        data[kind] = db.rows(table, {"id": "id_temp", **{x: x for x in fields}})
    if any(x["table"] == "item_template_alias" for x in data["columns"]):
        data["aliases"] = db.rows("item_template_alias", dict(old_id="old_id", id="item_id"))
    else:
        data["aliases"] = []
    return data


def normalized_description(row):
    return PREFIX.sub("", row["description"])


def make_plan(data):
    items = {x["id"]: x for x in data["items"]}
    sources = {x["id"]: x for x in data["sources"]}
    visuals = {kind: defaultdict(list) for kind in VISUALS}
    for kind in VISUALS:
        for row in data[kind]:
            visuals[kind][row["id"]].append(row)
    groups = defaultdict(list)
    for row in items.values():
        if not row["name"].strip() or row["type"] < 0:
            continue
        # Historical imports zeroed these two fields. Use their source row only
        # when all identity fields and the description match the captured item.
        effective = row
        source = sources.get(row["id"])
        if source:
            original = items.get(source["source_id"])
            if original and all(original[k] == row[k] for k in ("type", "gender", "name", "icon_id")) \
                    and normalized_description(original) == normalized_description(row):
                effective = original
        key = (row["type"], row["gender"], row["name"], row["icon_id"],
               normalized_description(row), effective["power"], effective["upgradable"])
        groups[key].append((row, effective))
    merges, conflicts = [], []
    for candidates in groups.values():
        if len(candidates) < 2:
            continue
        rows = sorted((x[0] for x in candidates), key=lambda x: x["id"])
        target = rows[-1]["id"]
        merged_visuals = {}
        problem = None
        for kind, (_, fields) in VISUALS.items():
            result = {}
            for field in fields:
                values = {entry[field] for row in rows for entry in visuals[kind][row["id"]]
                          if entry[field] is not None and entry[field] >= 0}
                if len(values) > 1:
                    problem = kind + "." + field + " differs"
                result[field] = next(iter(values)) if values else -1
            if any(visuals[kind][row["id"]] for row in rows):
                merged_visuals[kind] = result
        parts = {r["part"] for r in rows if r["part"] >= 0}
        if len(parts) > 1:
            problem = "template part differs"
        if problem:
            conflicts.append(dict(ids=[r["id"] for r in rows], name=rows[0]["name"], reason=problem))
            continue
        merges.append(dict(target=target, old_ids=[r["id"] for r in rows[:-1]], name=rows[0]["name"],
                           type=rows[0]["type"], visuals=merged_visuals,
                           description=normalized_description(rows[-1]),
                           part=next(iter(parts)) if parts else -1,
                           power=candidates[0][1]["power"], upgradable=candidates[0][1]["upgradable"]))
    removed = {old for group in merges for old in group["old_ids"]}
    targets = {group["target"] for group in merges}
    cleanups = [dict(id=row["id"], before=row["description"], after=normalized_description(row))
                for row in items.values() if row["id"] not in removed | targets
                and row["description"] != normalized_description(row)]
    return dict(groups=sorted(merges, key=lambda x: x["target"]), conflicts=conflicts,
                description_cleanups=cleanups,
                input_items=len(items), removed=len(removed))


def transform_json(raw, aliases, key):
    """Change only a root item object's ID, never an option ID or arbitrary int."""
    if raw is None or not raw.strip() or raw.strip() == "null":
        return raw, 0
    rows = json.loads(raw)
    if not isinstance(rows, list):
        raise ValueError("Expected an item array")
    changed = 0
    for row in rows:
        if not isinstance(row, dict) or key not in row:
            raise ValueError("Unexpected item record")
        value = row[key]
        if isinstance(value, bool) or not re.fullmatch(r"-?\d+", str(value)):
            raise ValueError("Invalid item ID")
        old_id = int(value)
        if old_id in aliases:
            row[key] = str(aliases[old_id]) if isinstance(value, str) else aliases[old_id]
            changed += 1
    return (json.dumps(rows, ensure_ascii=False, separators=(",", ":")) if changed else raw), changed


def transform_rewards(raw, aliases):
    if raw is None or not raw.strip():
        return raw, 0
    changed = 0
    # Session.initItemsReward strips brackets/braces and reads the first ID of
    # each semicolon-delimited item. Preserve every other character verbatim.
    def replace(match):
        nonlocal changed
        old = int(match.group(2))
        if old not in aliases:
            return match.group(0)
        changed += 1
        return match.group(1) + str(aliases[old])
    result = re.sub(r"(^\s*[\[{]*\s*|;\s*[\[{]*\s*)(\d+)(?=\s*:)", replace, raw)
    return result, changed


def assert_sql(condition):
    # An intentional duplicate PK aborts the CLI batch before COMMIT.
    return "INSERT INTO item_merge_guard SELECT 1 WHERE NOT (" + condition + ");"


def make_sql(db, data, plan):
    aliases = {old: group["target"] for group in plan["groups"] for old in group["old_ids"]}
    statements = ["START TRANSACTION;", "CREATE TEMPORARY TABLE item_merge_guard(id INT PRIMARY KEY);",
                  "INSERT INTO item_merge_guard VALUES(1);"]
    stats = defaultdict(int)
    # Lock/check the complete identity snapshot. Apply is deliberately offline.
    columns = dict(id="id", type="TYPE", gender="gender", name="NAME", description="description", icon_id="icon_id",
                   part="part", upgradable="is_up_to_up", power="power_require")
    affected = set(aliases) | set(aliases.values()) | {row['id'] for row in plan['description_cleanups']}
    for row in data["items"]:
        if row["id"] in affected:
            where = " AND ".join(ident(col) + " <=> " + sql_value(row[name]) for name, col in columns.items())
            statements.append(assert_sql("(SELECT COUNT(*) FROM item_template WHERE " + where + ")=1"))
    for table, column in SCALARS:
        counts = {r['id']: r['n'] for r in db.query("SELECT JSON_OBJECT('id'," + ident(column)
                   + ",'n',COUNT(*)) FROM " + ident(table) + " GROUP BY " + ident(column))}
        for old, target in aliases.items():
            count = counts.get(old, 0)
            if count:
                statements.append("UPDATE " + ident(table) + " SET " + ident(column) + "=" + str(target) + " WHERE " + ident(column) + "=" + str(old) + ";")
                statements.append(assert_sql("ROW_COUNT()=" + str(count)))
                stats[table + "." + column] += count
    json_targets = [("player", x, "temp_id") for x in PLAYER_COLUMNS] + [("gift_codes", "items", "id"), ("account", "reward", None)]
    for table, column, key in json_targets:
        for row in db.rows(table, {"id": "id", "raw": column}):
            try:
                updated, count = (transform_json(row["raw"], aliases, key) if key else transform_rewards(row["raw"], aliases))
            except (ValueError, TypeError) as error:
                raise ValueError(f"Cannot safely read {table}.{column}, row {row['id']}; no changes applied") from error
            if count:
                statements.append("UPDATE " + ident(table) + " SET " + ident(column) + "=" + sql_value(updated)
                                  + " WHERE id=" + str(row["id"]) + " AND BINARY " + ident(column) + " <=> BINARY " + sql_value(row["raw"]) + ";")
                statements.append(assert_sql("ROW_COUNT()=1"))
                stats[table + "." + column + ".rows"] += 1
                stats[table + "." + column + ".items"] += count
    for group in plan["groups"]:
        target = group["target"]
        ids = ",".join(map(str, group["old_ids"] + [target]))
        for kind, values in group["visuals"].items():
            table, fields = VISUALS[kind]
            statements += ["DELETE FROM " + ident(table) + " WHERE id_temp IN (" + ids + ");",
                           "INSERT INTO " + ident(table) + " (id_temp," + ",".join(map(ident, fields)) + ") VALUES ("
                           + str(target) + "," + ",".join(str(values[k]) for k in fields) + ");"]
            stats[table + ".groups"] += 1
        statements.append("UPDATE item_template SET description=" + sql_value(group["description"])
                          + ",part=" + str(group["part"]) + ",power_require=" + str(group["power"])
                          + ",is_up_to_up=" + str(group["upgradable"]) + " WHERE id=" + str(target) + ";")
    for row in plan['description_cleanups']:
        statements.append("UPDATE item_template SET description=" + sql_value(row['after'])
                          + " WHERE id=" + str(row['id']) + " AND BINARY description <=> BINARY "
                          + sql_value(row['before']) + ";")
        statements.append(assert_sql("ROW_COUNT()=1"))
    for old, target in aliases.items():
        statements += ["UPDATE admin_catalog_item_source SET item_id=" + str(target) + " WHERE item_id=" + str(old) + ";",
                       "UPDATE item_template_alias SET item_id=" + str(target) + " WHERE item_id=" + str(old) + ";",
                       "INSERT INTO item_template_alias(old_id,item_id) VALUES(" + str(old) + "," + str(target) + ");",
                       "DELETE FROM item_template WHERE id=" + str(old) + ";", assert_sql("ROW_COUNT()=1")]
    statements += ["UPDATE admin_editor_state SET data_version=CASE WHEN data_version>=120 THEN 1 ELSE data_version+1 END,"
                   "item_version=CASE WHEN item_version>=120 THEN 1 ELSE item_version+1 END WHERE id=1;", "COMMIT;"]
    stats["template_rows_removed"] = len(aliases)
    before_items = {row['id']: row for row in data['items']}
    stats['descriptions_cleaned'] = len(plan['description_cleanups']) + sum(
        before_items[g['target']]['description'] != g['description'] for g in plan['groups'])
    return "\n".join(statements) + "\n", dict(stats)


def inventory_fingerprints(db, aliases):
    """Compare every inventory cell, including all non-ID fields and empty slots."""
    result = {}
    for table, column, key in [("player", x, "temp_id") for x in PLAYER_COLUMNS] + [("gift_codes", "items", "id"), ("account", "reward", None)]:
        cells = []
        for row in db.rows(table, {"id": "id", "raw": column}):
            raw, _ = transform_json(row["raw"], aliases, key) if key else transform_rewards(row["raw"], aliases)
            value = json.loads(raw) if key and raw and raw.strip() else raw
            cells.append((row["id"], value))
        normalized = json.dumps(sorted(cells), sort_keys=True, ensure_ascii=False, separators=(",", ":"))
        result[table + "." + column] = hashlib.sha256(normalized.encode("utf-8")).hexdigest()
    return result


def verify(db, before, plan):
    after = snapshot(db)
    expected_ids = {x["id"] for x in before["items"]} - {old for g in plan["groups"] for old in g["old_ids"]}
    if {x["id"] for x in after["items"]} != expected_ids:
        raise AssertionError("Unexpected item deletion/insertion")
    expected_items = {row['id']: dict(row) for row in before['items'] if row['id'] in expected_ids}
    for group in plan['groups']:
        expected_items[group['target']].update({key:group[key] for key in ('description','part','power','upgradable')})
    for row in plan['description_cleanups']:
        expected_items[row['id']]['description'] = row['after']
    if {row['id']:row for row in after['items']} != expected_items:
        raise AssertionError("Template fields changed beyond the plan")
    aliases = {old: g["target"] for g in plan["groups"] for old in g["old_ids"]}
    saved_aliases = {x["old_id"]: x["id"] for x in after["aliases"]}
    if any(saved_aliases.get(old) != target for old, target in aliases.items()):
        raise AssertionError("Missing persistent alias")
    for kind in VISUALS:
        for group in plan["groups"]:
            expected = group["visuals"].get(kind)
            actual = [{k: v for k, v in row.items() if k != "id"} for row in after[kind] if row["id"] == group["target"]]
            if expected is not None and actual != [expected]:
                raise AssertionError("Visual mapping did not survive: " + str(group["target"]))
        if any(row["id"] in aliases for row in after[kind]):
            raise AssertionError("Stale visual mapping")
    for table, column in SCALARS:
        remaining = db.query("SELECT JSON_OBJECT('n',COUNT(*)) FROM " + ident(table) + " WHERE " + ident(column)
                             + " IN (" + ",".join(map(str, aliases)) + ")")[0]["n"] if aliases else 0
        if remaining:
            raise AssertionError("Unconverted scalar reference: " + table + "." + column)
    for table, column, key in [("player", x, "temp_id") for x in PLAYER_COLUMNS] + [("gift_codes", "items", "id"), ("account", "reward", None)]:
        for row in db.rows(table, {"id": "id", "raw": column}):
            _, count = transform_json(row["raw"], aliases, key) if key else transform_rewards(row["raw"], aliases)
            if count:
                raise AssertionError("Unconverted inventory reference: " + table + "." + column)
    remaining_plan = make_plan(after)
    if remaining_plan["removed"] or remaining_plan['description_cleanups']:
        raise AssertionError("Duplicate candidates or import description prefixes remain")
    return after


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--container", default="game-nro-db-1")
    parser.add_argument("--database", help="Optional isolated test database")
    parser.add_argument("--snapshot", type=Path, help="Plan from a saved metadata snapshot without DB access")
    parser.add_argument("--out", required=True, type=Path)
    parser.add_argument("--apply", action="store_true")
    parser.add_argument("--backup", type=Path)
    args = parser.parse_args()
    if args.apply and args.snapshot:
        parser.error("An offline snapshot cannot be applied")
    db = Database(args.container, args.database)
    if args.apply:
        if not args.database or not args.database.startswith("nro_dedup_test_"):
            for service in ("nro-server", "nro-login"):
                state = subprocess.run(["systemctl", "is-active", service], text=True, capture_output=True).stdout.strip()
                if state not in ("inactive", "failed"):
                    raise RuntimeError("Stop and flush " + service + " before merging")
            if not args.backup or not args.backup.is_file() or args.backup.stat().st_size == 0:
                raise RuntimeError("A full database backup is required")
    data = json.loads(args.snapshot.read_text(encoding="utf-8-sig")) if args.snapshot else snapshot(db)
    plan = make_plan(data)
    args.out.mkdir(parents=True, exist_ok=True)
    (args.out / "before.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    (args.out / "plan.json").write_text(json.dumps(plan, ensure_ascii=False, indent=2), encoding="utf-8")
    if not args.snapshot and (plan["removed"] or plan['description_cleanups']):
        sql, stats = make_sql(db, data, plan)
        (args.out / "merge.sql").write_text(sql, encoding="utf-8")
        # Generated SQL contains exact private values; keep it beside the backup.
        (args.out / "merge.sql").chmod(0o600)
        (args.out / "stats.json").write_text(json.dumps(stats, indent=2), encoding="utf-8")
        if args.apply:
            expected = inventory_fingerprints(db, {old: g["target"] for g in plan["groups"] for old in g["old_ids"]})
            db.execute(sql)
            after = verify(db, data, plan)
            if inventory_fingerprints(db, {}) != expected:
                raise AssertionError("Inventory contents differ beyond the planned item ID conversion")
            stats["inventory_integrity_verified"] = True
            (args.out / "stats.json").write_text(json.dumps(stats, indent=2), encoding="utf-8")
            (args.out / "after.json").write_text(json.dumps(after, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(dict(groups=len(plan["groups"]), removed=plan["removed"], description_cleanups=len(plan['description_cleanups']),
                          conflicts=plan["conflicts"], applied=args.apply), ensure_ascii=False))


if __name__ == "__main__":
    main()
