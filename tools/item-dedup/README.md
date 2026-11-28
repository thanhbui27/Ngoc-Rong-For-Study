# Merge duplicate item templates

`deduplicate_items.py` audits the existing MariaDB container without extra Python
packages or a second Docker stack. A duplicate must match type, gender, exact
name, icon, normalized description, required power and upgrade flag. Imports
whose identity matches their source recover metadata from that source. Empty
placeholder templates and distinct descriptions/visuals are kept separate.

Each group keeps its highest numeric ID. Compatible head/body/leg/bag/follow
sprite mappings are combined; conflicting mappings prevent that group from
being merged. Every description loses only the obsolete `S14 #...: chưa xác minh
ngoại hình. ` prefix, including singleton pets; its actual content is preserved.
Old IDs are recorded in `item_template_alias` for code/config rewards.

## Audit

```bash
python3 tools/item-dedup/deduplicate_items.py --out /var/backups/game-nro/item-merge-review
```

The output contains metadata snapshots, a plan, affected-reference counts, and
exact SQL. `merge.sql` can contain private inventory data: keep it with protected
backups, never commit or print it. `--snapshot PATH --out DIR` plans from saved
metadata without connecting to a DB.

## Validate and apply

1. Test with `python3 -m unittest discover -s tools/item-dedup` and run Java item
   alias, costume, and inventory tests. Apply `patch_runtime.py REPO_ROOT` only
   to the intended checkout; it preserves unrelated source changes.
2. Build the updated server before downtime. `integration_check.py REPO BACKUP`
   copies a dump into a task-owned test schema on the same engine, tests the
   entire merge (including rollback, empty slots, options and duration), and
   removes that test schema in `finally`.
3. Run the game's existing maintenance/save path, wait for successful completion,
   and keep both services stopped. A plain SIGTERM does not invoke this fork's
   save path. The included maintenance attach helper calls that existing path;
   prevent systemd from auto-restarting while the merge is in progress.
4. Take a fresh full DB backup after players have been saved. Back up the running
   JAR too. Apply V38 with the normal migration runner; do not edit old migrations.
5. Run `deduplicate_items.py --apply --backup FULL_BACKUP --out PROTECTED_DIR`.
   It refuses live services, guards expected row values, and executes all data
   changes in one transaction. Inventory JSON changes only root `temp_id` (or
   gift item `id`), preserving options, quantity, creation time, ordering and empty
   slots. Pending account rewards, shops, exchanges, consignment and collection
   card item references are converted too. Historical transaction logs and
   captured reference tables remain historical; persistent aliases resolve IDs.
6. Verify `stats.json`, the alias targets, and appearance mappings. The tool also
   hashes every inventory cell after normalizing JSON and requires the same
   content except the planned ID conversion. A repeat audit must be a no-op.
7. Install the already tested JAR, restore normal service restart policy, and
   start login/game. Confirm startup and listeners before allowing play.

Use `ItemIdAliases.resolve` for persisted/network IDs and reward lookups;
`same` for inventory searches; `behaviorId` only for old gameplay switches/ranges.
Never rewrite option IDs or part/image IDs using item aliases. Generated build
reports and private SQL belong under ignored `target/` or protected backups.
