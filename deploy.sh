#!/usr/bin/env bash
set -euo pipefail

APP_DIR="${NRO_APP_DIR:-/opt/apps/Ngoc-Rong-For-Study}"
cd "$APP_DIR"

# Kept for older manual callers; this test server always skips the DB backup.
if (( $# != 0 )) && [[ ${1:-} != --skip-database-backup || $# != 1 ]]; then
  echo "Usage: deploy.sh [--skip-database-backup]" >&2
  exit 1
fi

# Preserve build output created by another user instead of asking Maven to
# delete files inside directories the deployment user cannot write to.
for module in Login Server; do
  build_target="$module/target"
  if [[ -L "$build_target" ]]; then
    echo "ERROR: Refusing to clean symlinked build directory: $build_target" >&2
    exit 1
  fi
  if [[ -d "$build_target" ]]; then
    if ! blocked_dir=$(find "$build_target" -type d ! -writable -print -quit); then
      echo "ERROR: Cannot inspect build directory: $build_target" >&2
      exit 1
    fi
    if [[ -n "$blocked_dir" ]]; then
      mkdir -p .build-target-backups
      backup_dir=$(mktemp -d "$APP_DIR/.build-target-backups/$module-XXXXXX")
      mv -- "$build_target" "$backup_dir/target"
      echo "=== Preserved unwritable $build_target at $backup_dir/target ==="
    fi
  fi
done

echo "=== Build Login ==="
(cd Login && mvn clean package -DskipTests)

echo "=== Build Server ==="
(cd Server && mvn clean package -DskipTests)

shopt -s nullglob
login_jars=(Login/target/*-jar-with-dependencies.jar)
server_jars=(Server/target/*-jar-with-dependencies.jar)
if (( ${#login_jars[@]} != 1 || ${#server_jars[@]} != 1 )); then
  echo "ERROR: Expected exactly one JAR per module" >&2
  exit 1
fi

migration_status=$(java -cp "${server_jars[0]}" nro.db.MigrationRunner --dry-run)
printf '%s\n' "$migration_status"
migration_args=(--apply --skip-backup)
restart_override=/run/systemd/system/nro-server.service.d/item-id-deploy.conf

if grep -q '^Pending V40__sync_item_ids_with_reference_json.sql$' <<< "$migration_status"; then
  # Reuse the existing helper that calls Maintenance.start() and saves players.
  maintenance_dir="$APP_DIR/target/item-id-maintenance"
  mkdir -p "$maintenance_dir"
  javac --release 17 --add-modules jdk.attach -d "$maintenance_dir" tools/item-dedup/{AttachMaintenance,MaintenanceAgent}.java
  printf 'Agent-Class: MaintenanceAgent\n\n' > "$maintenance_dir/MANIFEST.MF"
  jar --create --file "$maintenance_dir/maintenance-agent.jar" --manifest "$maintenance_dir/MANIFEST.MF" \
    -C "$maintenance_dir" MaintenanceAgent.class

  # Prevent systemd from restarting the old runtime after maintenance exits.
  sudo -n mkdir -p "${restart_override%/*}"
  printf '[Service]\nRestart=no\n' | sudo -n tee "$restart_override" > /dev/null
  sudo -n systemctl daemon-reload
  sudo -n systemctl stop nro-login
  state=$(sudo -n systemctl is-active nro-server || true)
  case "$state" in
    active)
      pid=$(sudo -n systemctl show -p MainPID --value nro-server)
      [[ "$pid" =~ ^[0-9]+$ && "$pid" -gt 1 ]]
      service_user=$(sudo -n systemctl show -p User --value nro-server)
      started=$(date +%s)
      echo "=== Save players through game maintenance ==="
      sudo -n -u "${service_user:-root}" java --add-modules jdk.attach -cp "$maintenance_dir" \
        AttachMaintenance "$pid" "$maintenance_dir/maintenance-agent.jar"
      for ((attempt=0; attempt<60; attempt++)); do
        state=$(sudo -n systemctl is-active nro-server || true)
        if [[ "$state" == inactive || "$state" == failed ]]; then break; fi
        sleep 1
      done
      if [[ "$state" != inactive && "$state" != failed ]]; then
        echo "ERROR: Maintenance did not finish; migrations and JAR replacement were not started" >&2
        exit 1
      fi
      sudo -n journalctl -u nro-server "_PID=$pid" --since "@$started" --no-pager > "$maintenance_dir/maintenance.log"
      if ! grep -q 'SUCCESSFULLY MAINTENANCE' "$maintenance_dir/maintenance.log"; then
        echo "ERROR: Missing maintenance save confirmation; migrations and JAR replacement were not started" >&2
        exit 1
      fi
      ;;
    inactive|failed) ;;
    *) echo "ERROR: Cannot confirm nro-server state: $state" >&2; exit 1 ;;
  esac
  sudo -n systemctl stop nro-server
  migration_args+=(--offline-items)
fi

echo "=== Apply pending database migrations (test server, no backup) ==="
java -cp "${server_jars[0]}" nro.db.MigrationRunner "${migration_args[@]}"

echo "=== Copy JAR files ==="
cp "${login_jars[0]}" Login/Login.jar
cp "${server_jars[0]}" Server/Server.jar

# Keep Restart=no on failure; restore it only after migration and JAR installation.
if sudo -n test -e "$restart_override"; then
  sudo -n rm -- "$restart_override"
  sudo -n systemctl daemon-reload
fi

echo "=== Restart services ==="
sudo -n systemctl restart nro-login
sudo -n systemctl restart nro-server
sudo -n systemctl is-active --quiet nro-login nro-server

if sudo -n systemctl is-active --quiet nro-bot-manager; then
  echo "=== Restart running Bot Manager ==="
  sudo -n systemctl restart nro-bot-manager
  sudo -n systemctl is-active --quiet nro-bot-manager
fi

echo "=== Deploy complete ==="
