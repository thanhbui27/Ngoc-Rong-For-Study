"""Exercise deploy.sh with temporary files and mocked VPS commands; no live DB."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]
BASH = (str(Path(os.environ.get("ProgramFiles", "C:/Program Files")) / "Git/bin/bash.exe")
        if os.name == "nt" else shutil.which("bash"))
MOCK = r'''#!/usr/bin/env bash
set -eu
tool=${0##*/}
printf '%s %s\n' "$tool" "$*" >> "$NRO_APP_DIR/commands.log"
case "$tool" in
  sudo)
    shift # -n
    if [[ ${1:-} == -u ]]; then shift 2; fi
    args=()
    for arg in "$@"; do args+=("${arg/\/run\/systemd\/system/$NRO_APP_DIR/systemd}"); done
    exec "${args[@]}"
    ;;
  mvn)
    [[ ${FAIL_AT:-} != build ]] || exit 1
    mkdir -p target
    printf new > target/test-jar-with-dependencies.jar
    ;;
  find)
    [[ ${FAIL_AT:-} != inspect-target ]] || exit 1
    if [[ $1 == "${BLOCKED_TARGET:-}/target" ]]; then
      echo "$1/asset-review-20261201"
    fi
    ;;
  javac) [[ ${FAIL_AT:-} != compile-helper ]] ;;
  jar) touch "$NRO_APP_DIR/target/item-id-maintenance/maintenance-agent.jar" ;;
  java)
    case " $* " in
      *' --dry-run '*)
        [[ ${FAIL_AT:-} != preflight ]] || exit 1
        if [[ ${PENDING_V40:-yes} == yes ]]; then
          echo 'Pending V40__sync_item_ids_with_reference_json.sql'
        elif [[ ${PENDING_V40:-yes} == no ]]; then echo 'Pending V41__add_wish_flower_and_lucky_dragon_egg.sql'
        else echo 'No pending database migrations.'; fi
        ;;
      *' AttachMaintenance '*)
        [[ ${FAIL_AT:-} != attach ]] || exit 1
        if [[ ${FAIL_AT:-} != timeout ]]; then echo inactive > "$NRO_APP_DIR/game.state"; fi
        ;;
      *' --apply '*)
        if [[ ${PENDING_V40:-yes} == yes ]]; then
          [[ $(cat "$NRO_APP_DIR/game.state") != active ]]
          [[ $(cat "$NRO_APP_DIR/login.state") == inactive ]]
          [[ " $* " == *' --offline-items '* ]]
        fi
        [[ " $* " == *' --skip-backup '* ]]
        [[ ${FAIL_AT:-} != migrate ]] || exit 1
        ;;
      *) exit 1 ;;
    esac
    ;;
  systemctl)
    case "$1" in
      daemon-reload) ;;
      show) if [[ $3 == MainPID ]]; then echo 1234; else echo deploy; fi ;;
      is-active)
        if [[ ${3:-} == nro-bot-manager ]]; then
          [[ ${BOT_STATE:-inactive} == active ]]; exit
        fi
        [[ ${2:-} != --quiet ]] || exit 0
        state=$(cat "$NRO_APP_DIR/game.state"); echo "$state"
        [[ $state == active ]]
        ;;
      stop)
        if [[ $2 == nro-login ]]; then echo inactive > "$NRO_APP_DIR/login.state"
        else echo inactive > "$NRO_APP_DIR/game.state"; fi
        ;;
      restart)
        if [[ $2 == nro-bot-manager && ${FAIL_AT:-} == bot-restart ]]; then exit 1; fi
        echo active > "$NRO_APP_DIR/${2/nro-server/game}.restarted"
        ;;
      *) exit 1 ;;
    esac
    ;;
  journalctl) if [[ ${FAIL_AT:-} != save-confirmation ]]; then echo 'SUCCESSFULLY MAINTENANCE!'; fi ;;
  sleep) ;;
  *) exit 1 ;;
esac
'''


class DeployTest(unittest.TestCase):
    def run_deploy(self, **env):
        args = env.pop("deploy_args", [])
        with tempfile.TemporaryDirectory(prefix="nro-deploy-test-") as directory:
            app = Path(directory)
            for module in ("Login", "Server"):
                (app / module / "target").mkdir(parents=True)
                (app / module / "target/test-jar-with-dependencies.jar").write_text("new")
                (app / module / (module + ".jar")).write_text("old")
            if env.get("BLOCKED_TARGET"):
                report = app / env["BLOCKED_TARGET"] / "target/asset-review-20261201/be-equip-v58.json"
                report.parent.mkdir()
                report.write_text("preserved audit evidence")
            (app / "bin").mkdir()
            for command in ("sudo", "mvn", "find", "javac", "jar", "java", "systemctl", "journalctl", "sleep"):
                mock = app / "bin" / command
                mock.write_text(MOCK, encoding="utf-8", newline="\n")
                mock.chmod(0o755)
            (app / "game.state").write_text(env.pop("game_state", "active"))
            (app / "login.state").write_text("active")
            if env.pop("retained_override", False):
                override = app / "systemd/nro-server.service.d/item-id-deploy.conf"
                override.parent.mkdir(parents=True)
                override.write_text("[Service]\nRestart=no\n")
            # Set PATH inside Bash so Windows PATH conversion cannot hide mocks.
            script = 'export PATH="$NRO_APP_DIR/bin:$PATH"; exec bash "$DEPLOY_SCRIPT" "$@"'
            if os.name == "nt":
                script = 'export NRO_APP_DIR="$(cygpath -u "$NRO_APP_DIR")"; ' + script
            result = subprocess.run([BASH, "-c", script, "--", *args], capture_output=True, text=True, timeout=90,
                                    env={**os.environ, "NRO_APP_DIR": app.as_posix(),
                                         "DEPLOY_SCRIPT": (ROOT / "deploy.sh").as_posix(), **env})
            log = (app / "commands.log").read_text() if (app / "commands.log").exists() else ""
            installed = (app / "Server/Server.jar").read_text()
            override = (app / "systemd/nro-server.service.d/item-id-deploy.conf").exists()
            result.backup_reports = [p.read_text() for p in (app / ".build-target-backups").glob(
                "*/target/asset-review-20261201/be-equip-v58.json")]
            return result, log, installed, override

    def test_unwritable_target_is_preserved_and_rebuilt_without_root(self):
        for module in ("Login", "Server"):
            with self.subTest(module=module):
                result, log, installed, _ = self.run_deploy(BLOCKED_TARGET=module, PENDING_V40="none")
                self.assertEqual(0, result.returncode, result.stdout + result.stderr)
                self.assertEqual(["preserved audit evidence"], result.backup_reports)
                self.assertIn("Preserved unwritable " + module + "/target", result.stdout)
                self.assertNotIn("sudo -n chown", log)
                self.assertNotIn("chmod", log)
                self.assertEqual("new", installed)

    def test_writable_targets_do_not_need_backup(self):
        result, _, _, _ = self.run_deploy(PENDING_V40="none")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("Preserved unwritable", result.stdout)
        self.assertEqual([], result.backup_reports)

    def test_failed_target_inspection_leaves_services_and_jars_untouched(self):
        result, log, installed, _ = self.run_deploy(FAIL_AT="inspect-target")
        self.assertNotEqual(0, result.returncode)
        self.assertIn("Cannot inspect build directory", result.stderr)
        self.assertNotIn("mvn ", log)
        self.assertNotIn("systemctl", log)
        self.assertEqual("old", installed)

    def test_v40_saves_stops_migrates_and_installs_without_backup(self):
        result, log, installed, override = self.run_deploy()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertLess(log.index("systemctl stop nro-login"), log.index(" AttachMaintenance "))
        self.assertLess(log.index("journalctl "), log.index(" --apply "))
        self.assertLess(log.index(" --apply "), log.index("systemctl restart nro-login"))
        self.assertNotIn("nro-db-backup", log)
        self.assertNotIn("docker", log)
        self.assertEqual("new", installed)
        self.assertFalse(override)

    def test_stopped_game_does_not_need_attach(self):
        result, log, installed, override = self.run_deploy(game_state="inactive")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn(" AttachMaintenance ", log)
        self.assertIn(" --offline-items", log)
        self.assertEqual("new", installed)
        self.assertFalse(override)

    def test_no_v40_does_not_interrupt_players_for_maintenance(self):
        result, log, installed, override = self.run_deploy(PENDING_V40="no")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("systemctl stop", log)
        self.assertNotIn(" --offline-items", log)
        self.assertNotIn("javac ", log)
        self.assertEqual("new", installed)
        self.assertFalse(override)

    def test_retry_after_migration_completed_clears_the_retained_restart_override(self):
        result, log, installed, override = self.run_deploy(PENDING_V40="none", game_state="inactive",
                                                          retained_override=True, deploy_args=["--skip-database-backup"])
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn(" AttachMaintenance ", log)
        self.assertEqual("new", installed)
        self.assertFalse(override)

    def test_early_failures_do_not_stop_services_or_replace_jars(self):
        for failure in ("build", "preflight", "compile-helper"):
            with self.subTest(failure=failure):
                result, log, installed, override = self.run_deploy(FAIL_AT=failure)
                self.assertNotEqual(0, result.returncode)
                self.assertIn({"build": "mvn ", "preflight": " --dry-run", "compile-helper": "javac "}[failure], log)
                self.assertNotIn("systemctl stop", log)
                self.assertNotIn(" --apply ", log)
                self.assertEqual("old", installed)
                self.assertFalse(override)

    def test_failed_maintenance_never_migrates_installs_or_restarts(self):
        for failure in ("attach", "timeout", "save-confirmation"):
            with self.subTest(failure=failure):
                result, log, installed, override = self.run_deploy(FAIL_AT=failure)
                self.assertNotEqual(0, result.returncode)
                self.assertNotIn(" --apply ", log)
                self.assertNotIn("systemctl restart", log)
                self.assertEqual("old", installed)
                self.assertTrue(override)

    def test_unconfirmed_game_state_cannot_migrate_or_replace_jars(self):
        result, log, installed, override = self.run_deploy(game_state="activating")
        self.assertNotEqual(0, result.returncode)
        self.assertIn("Cannot confirm nro-server state", result.stderr)
        self.assertNotIn(" --apply ", log)
        self.assertNotIn("systemctl restart", log)
        self.assertEqual("old", installed)
        self.assertTrue(override)

    def test_failed_migration_keeps_old_jars_and_services_stopped(self):
        result, log, installed, override = self.run_deploy(FAIL_AT="migrate")
        self.assertNotEqual(0, result.returncode)
        self.assertIn(" --apply ", log)
        self.assertNotIn("systemctl restart", log)
        self.assertEqual("old", installed)
        self.assertTrue(override)

    def test_running_bot_manager_restarts_after_game_services_are_verified(self):
        result, log, _, _ = self.run_deploy(BOT_STATE="active", PENDING_V40="none")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertLess(log.index("systemctl is-active --quiet nro-login nro-server"),
                        log.index("systemctl restart nro-bot-manager"))
        self.assertEqual(2, log.splitlines().count("systemctl is-active --quiet nro-bot-manager"))

    def test_inactive_or_missing_bot_manager_is_not_started(self):
        for state in ("inactive", "missing"):
            with self.subTest(state=state):
                result, log, _, _ = self.run_deploy(BOT_STATE=state, PENDING_V40="none")
                self.assertEqual(0, result.returncode, result.stdout + result.stderr)
                self.assertNotIn("systemctl restart nro-bot-manager", log)

    def test_bot_restart_failure_fails_deployment(self):
        result, log, _, _ = self.run_deploy(BOT_STATE="active", FAIL_AT="bot-restart", PENDING_V40="none")
        self.assertNotEqual(0, result.returncode)
        self.assertIn("systemctl restart nro-bot-manager", log)
        self.assertNotIn("=== Deploy complete ===", result.stdout)


if __name__ == "__main__":
    unittest.main()
