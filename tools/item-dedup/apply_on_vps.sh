#!/usr/bin/env bash
set -euo pipefail

app=/opt/apps/Ngoc-Rong-For-Study
build="$app/target/item-dedup-build"
cd "$app"
grep -q 'BUILD SUCCESS' "$build/build.log"
python3 - "$build/integration-result.json" <<'PY'
import json,sys
report=json.load(open(sys.argv[1]))
assert report['result']=='passed' and report['rollback_verified'] and report['inventory_integrity_verified']
PY
test "$(runuser -u deploy -- git rev-parse --short HEAD)" = 9d5c06d6c
runuser -u deploy -- git diff --quiet -- Server/src/main/java db/migrations
jar_path="$build/Server/target/TeaMobi-1.0-RELEASE-jar-with-dependencies.jar"
test -s "$jar_path"
test -s "$build/maintenance-agent.jar"

timestamp=$(date -u +%Y%m%d-%H%M%S)
review="/var/backups/game-nro/item-merge-$timestamp"
install -d -m 700 "$review"
printf '%s\n' "$review" > "$build/production-review-path.txt"
cp -p Server/Server.jar "$review/Server-before.jar"
sha256sum Server/Server.jar "$jar_path" > "$review/jar-checksums.txt"

override=/run/systemd/system/nro-server.service.d/item-dedup.conf
test ! -e "$override"
install -d /run/systemd/system/nro-server.service.d
printf '[Service]\nRestart=no\n' > "$override"
systemctl daemon-reload
pid=$(systemctl show -p MainPID --value nro-server)
test "$pid" -gt 1
started=$(date '+%Y-%m-%d %H:%M:%S')
echo 'Invoking game maintenance and saving all players.'
runuser -u deploy -- java --add-modules jdk.attach -cp "$build/maintenance-classes" \
    AttachMaintenance "$pid" "$build/maintenance-agent.jar"
for attempt in $(seq 1 50); do
    state=$(systemctl is-active nro-server || true)
    if [[ "$state" == inactive ]]; then break; fi
    sleep 1
done
test "$(systemctl is-active nro-server || true)" = inactive
journalctl -u nro-server --since "$started" --no-pager > "$review/maintenance.log"
grep -q 'SUCCESSFULLY MAINTENANCE' "$review/maintenance.log"
systemctl stop nro-login nro-server
echo 'Maintenance completed; creating a fresh full database backup.'
/usr/local/sbin/nro-db-backup > "$review/backup.log"
backup=$(sed -n 's/^Database backup created: //p' "$review/backup.log")
test -s "$backup"
printf '%s\n' "$backup" > "$review/database-backup-path.txt"

echo 'Applying alias schema migration.'
java -Dnro.server.config="$app/Server/resources/config/server.properties" \
    -Dnro.migrations.dir="$build/db/migrations" -cp "$jar_path" \
    nro.db.MigrationRunner --apply > "$review/migration.log"
cat "$review/migration.log"

echo 'Merging duplicate IDs and cleaning only import prefixes in descriptions.'
python3 "$build/tools/item-dedup/deduplicate_items.py" --apply --backup "$backup" --out "$review/merge"
cat "$review/merge/stats.json"

echo 'Installing the tested server and preserving the corresponding source changes.'
install -o deploy -g deploy -m 644 "$jar_path" "$app/Server/Server.jar.next"
mv -f "$app/Server/Server.jar.next" "$app/Server/Server.jar"
install -o deploy -g deploy -m 644 "$build/Server/src/main/java/nro/models/item/ItemIdAliases.java" \
    Server/src/main/java/nro/models/item/ItemIdAliases.java
python3 "$build/tools/item-dedup/patch_runtime.py" "$app"
install -o deploy -g deploy -m 644 "$build/db/migrations/V38__add_item_identity_aliases.sql" \
    db/migrations/V38__add_item_identity_aliases.sql
mkdir -p tools/item-dedup Server/src/test/java/nro/models/item
cp "$build/tools/item-dedup/"*.py "$build/tools/item-dedup/"*.java "$build/tools/item-dedup/README.md" tools/item-dedup/
cp "$build/Server/src/test/java/nro/models/item/ItemIdAliasesTest.java" Server/src/test/java/nro/models/item/
chown -R deploy:deploy tools/item-dedup
chown deploy:deploy Server/src/test/java/nro/models/item/ItemIdAliasesTest.java
rm -- "$override"
systemctl daemon-reload
systemctl start nro-login nro-server
for attempt in $(seq 1 50); do
    if ss -Hltn 'sport = :14445' | grep -q 14445; then break; fi
    sleep 1
done
systemctl is-active nro-login nro-server
ss -Hltn 'sport = :14445' | grep 14445
echo "Merge completed and services restarted. Review: $review"
