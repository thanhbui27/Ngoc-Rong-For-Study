import socket
import struct
import tempfile
import threading
import time
import unittest
import json
import os
import urllib.request
from pathlib import Path
from unittest.mock import Mock, patch

import app
import bot
from app import Handler, LocalServer, valid_batch, valid_config, valid_config_update
from bot import BotConfig, BotManager, BotRunner
from protocol import ItemMap, Mob, Reader, Wire, java_utf, parse_item_update, parse_map, parse_part_update, parse_player, parse_shop, read_items
from routes import Routes
from storage import ConfigStore


def packet(sock, command, payload, keyed=True):
    # The current Java server uses the one-byte key 0.
    sock.sendall(struct.pack(">bH", command, len(payload)) + payload)


def read_client(sock):
    head = sock.recv(3)
    while len(head) < 3:
        head += sock.recv(3 - len(head))
    command, size = struct.unpack(">bH", head)
    payload = b""
    while len(payload) < size:
        payload += sock.recv(size - len(payload))
    return command, payload


def map_payload(mob_x=120, mob_y=200):
    data = bytearray()
    data += bytes([1, 0, 0, 0, 0]) + java_utf("Test map") + bytes([0])
    data += struct.pack(">hh", 100, 200)
    data += bytes([0])  # waypoints
    data += bytes([1])  # one mob
    data += bytes([0] * 5) + bytes([1, 0])
    data += struct.pack(">iBi", 100, 1, 100)
    data += struct.pack(">hhBBB", mob_x, mob_y, 5, 0, 0)
    data += bytes([0, 0, 0])  # players, NPCs, items
    return bytes(data)


def stats_payload():
    return (struct.pack(">iiiiiii", 100, 100, 10, 100, 100, 100, 100)
            + bytes([10, 20, 20, 1]) + struct.pack(">iiBqhhB", 10, 0, 0, 0, 100, 0, 0))


class ProtocolTests(unittest.TestCase):
    @unittest.skipIf(os.name == "nt", "Windows intentionally forbids address reuse")
    def test_linux_dashboard_can_restart_without_waiting_for_tcp_timeout(self):
        server = LocalServer(("127.0.0.1", 0), Handler)
        port = server.server_port
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/api/health") as response:
                self.assertTrue(json.load(response)["ok"])
        finally:
            server.shutdown()
            server.server_close()
            thread.join(timeout=2)
        with LocalServer(("127.0.0.1", port), Handler) as restarted:
            self.assertEqual(restarted.server_port, port)

    def test_service_start_all_is_opt_in_and_always_closes_bots(self):
        for start_all in (False, True):
            with self.subTest(start_all=start_all), \
                    patch("sys.argv", ["app.py", "--no-browser"] + (["--start-all"] if start_all else [])), \
                    patch.object(app, "LocalServer") as server, \
                    patch.object(app, "MANAGER") as manager, \
                    patch.object(app.signal, "signal") as register_signal, \
                    patch("builtins.print"):
                manager.all.return_value = [{"id":"test"}]
                server.return_value.serve_forever.side_effect = KeyboardInterrupt
                app.main()
                if start_all:
                    manager.start_many.assert_called_once_with([manager.get.return_value])
                else:
                    manager.start_many.assert_not_called()
                manager.close.assert_called_once()
                server.return_value.server_close.assert_called_once()
                with self.assertRaises(KeyboardInterrupt):
                    register_signal.call_args.args[1](app.signal.SIGTERM, None)

    def test_ai_history_is_exposed_only_in_bot_detail(self):
        with tempfile.TemporaryDirectory() as directory, \
                patch.object(bot, "LOG_DIR", Path(directory)), \
                patch.object(bot.ai_memory, "ROOT", Path(directory) / "memory"):
            runner = BotRunner(BotConfig("AI", "testuser", "testpass", mode="ai"))
            try:
                bot.ai_memory.append(runner.id, "goal:farm", "Cần luyện sức mạnh", "Đã đổi mục tiêu chơi")
                self.assertNotIn("ai_history", runner.snapshot())
                history = runner.snapshot(include_logs=True)["ai_history"]
                self.assertEqual(history[0]["choice"], "goal:farm")
                self.assertEqual(history[0]["outcome"], "Đã đổi mục tiêu chơi")
                self.assertIn("at", history[0])
            finally:
                runner.close()

    def test_ai_none_response_is_saved_in_history(self):
        with tempfile.TemporaryDirectory() as directory, \
                patch.object(bot, "LOG_DIR", Path(directory) / "logs"), \
                patch.object(bot.ai_memory, "ROOT", Path(directory) / "memory"):
            runner = BotRunner(BotConfig("AI", "testuser", "testpass", mode="ai"))
            try:
                self.assertFalse(runner._ai_apply(
                    {"choice": "none", "reason": "Tiếp tục nhiệm vụ hiện tại"}, time.time()))
                history = runner.snapshot(include_logs=True)["ai_history"]
                self.assertEqual(history[-1]["choice"], "none")
                self.assertEqual(history[-1]["status"], "completed")
                self.assertEqual(history[-1]["outcome"], "Tiếp tục hành động hiện tại")
                runner.task = {"task_id": 9, "index": 2}
                runner.map_id = 47
                runner._record_death(100)
                history = runner.snapshot(include_logs=True)["ai_history"]
                self.assertEqual(history[-1]["status"], "no_change")
                self.assertIn("Nhân vật đã chết", history[-1]["outcome"])
            finally:
                runner.close()

    def test_repeated_quest_deaths_pause_ai_quest_until_stronger(self):
        with tempfile.TemporaryDirectory() as directory, \
                patch.object(bot, "LOG_DIR", Path(directory) / "logs"), \
                patch.object(bot.ai_memory, "ROOT", Path(directory) / "memory"):
            runner = BotRunner(BotConfig("AI", "testuser", "testpass", mode="ai"))
            try:
                runner.task = {"task_id": 9, "index": 2, "name": "Bỏ chạy lên tháp Karin"}
                runner.map_id = 47
                runner.power = 200_000
                for at in (100, 160, 220):
                    runner._record_death(at)
                self.assertEqual(runner._ai_goal, "quest")
                self.assertEqual(runner._ai_quest_block, (9, 2, 200_000))
                self.assertEqual(runner._ai_observation()["quest_paused_after_deaths"], True)
                self.assertEqual({choice["id"] for choice in runner._ai_choices(220)},
                                 {"goal:farm", "goal:pause"})
                runner._ai_next = 2_000
                self.assertTrue(runner._ai_tick(1_000))
                self.assertTrue(runner._ai_apply({"choice": "goal:farm", "reason": "Chết lặp lại"}, 1_000))
                self.assertEqual(runner._ai_goal, "farm")
                runner.power = 250_000
                self.assertIn("goal:quest", {choice["id"] for choice in runner._ai_choices(1_001)})
                self.assertTrue(runner._ai_apply({"choice": "goal:quest", "reason": "Đã mạnh hơn"}, 1_001))
                self.assertIsNone(runner._ai_quest_block)
                self.assertEqual(runner._ai_goal, "quest")
            finally:
                runner.close()

    def test_ai_pending_response_is_updated_with_server_outcome(self):
        with tempfile.TemporaryDirectory() as directory, \
                patch.object(bot.ai_memory, "ROOT", Path(directory) / "memory"):
            entry_id = bot.ai_memory.append("abc", "equip:8", "Mặc đồ", "Chờ", "pending")
            self.assertTrue(bot.ai_memory.update("abc", entry_id, "Đã mặc trang bị", "completed"))
            history = bot.ai_memory.recent("abc")
            self.assertEqual(len(history), 1)
            self.assertEqual(history[0]["outcome"], "Đã mặc trang bị")
            self.assertEqual(history[0]["status"], "completed")

    def test_shop_packet_with_item_options_keeps_following_items_aligned(self):
        payload = bytearray([0, 1]) + java_utf("Trang bị") + bytes([2])
        payload += struct.pack(">HiiBHHBB", 21, 700, 0, 1, 50, 5, 0, 0)
        payload += struct.pack(">HiiBBB", 212, 100, 0, 0, 0, 0)
        self.assertEqual(parse_shop(bytes(payload)), {
            21: {"gold": 700, "gems": 0, "options": [{"id": 50, "param": 5}]},
            212: {"gold": 100, "gems": 0, "options": []},
        })

    def test_first_quest_moves_opens_chest_and_harvests(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            runner._send = Mock()
            try:
                runner.map_id, runner.x, runner.y = 39, 100, 384
                runner.task = {"task_id": 0, "index": 0, "steps": [{"map_id": -1, "npc_id": -1}]}
                self.assertTrue(runner._quest(10))
                self.assertEqual(runner._send.call_args.args[0], -7)
                self.assertIn("mũi tên", runner.action)

                runner.map_id, runner.x, runner.y = 21, 100, 100
                runner.npcs = {3: (100, 100), 4: (120, 100), 0: (100, 100)}
                runner.task = {"task_id": 0, "index": 3, "steps": [{}] * 3 + [{"map_id": 21, "npc_id": 3}]}
                self.assertTrue(runner._quest(11))
                runner._send.assert_called_with(33, struct.pack(">h", 3))
                box = bytes([0, 1]) + struct.pack(">hi", 12, 1) + java_utf("") + java_utf("") + bytes([0])
                runner._packet(-35, box)
                self.assertTrue(runner._quest(15))
                runner._send.assert_called_with(-40, bytes([0, 0]))

                runner.task = {"task_id": 0, "index": 4, "steps": [{}] * 4 + [{"map_id": 21, "npc_id": 4}]}
                runner._quest_request_due = 0
                self.assertTrue(runner._quest(16))
                runner._send.assert_called_with(-34, bytes([1]))
                runner._packet(-34, bytes([1]) + java_utf("Thu\nhoạch"))
                self.assertTrue(runner._quest(17))
                runner._send.assert_called_with(22, bytes([0, 0]))

                runner.task = {"task_id": 0, "index": 5, "steps": [{}] * 5 + [{"map_id": 21, "npc_id": 0}]}
                self.assertTrue(runner._quest(18))
                runner._send.assert_called_with(33, struct.pack(">h", 0))
            finally:
                runner.close()

    def test_training_quest_targets_moc_nhan(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            try:
                runner.map_id = 21
                runner.task = {"task_id": 1, "index": 0,
                               "steps": [{"map_id": -1, "npc_id": -1, "title": "Đánh ngã 5 mộc nhân"}]}
                runner._quest(10)
                self.assertIn(0, runner._quest_target_templates)
            finally:
                runner.close()

    def test_quest_mob_search_includes_cross_planet_spaceship_route(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", gender=0))
            try:
                runner._send = Mock()
                runner.map_id = 5  # Earth Guru; the next guild quest target is Namek.
                runner.waypoints = bot.ROUTES.maps[5]
                runner.task = {"task_id": 13, "index": 1,
                               "steps": [{"map_id": -1, "npc_id": -1, "title": "Tiêu diệt Heo rừng"},
                                         {"map_id": -1, "npc_id": -1,
                                          "title": "Tiêu diệt Heo da xanh"}]}
                goal = runner._best_quest_map({17})
                self.assertEqual(goal, 31)
                self.assertEqual(runner._match_quest_mobs("tiêu diệt heo da xanh"), {17})
                self.assertIn("spaceship", {step["kind"]
                                            for step in bot.MOVEMENT.plan(5, goal, gender=0)})
                self.assertTrue(runner._quest(time.monotonic()))
                self.assertIn("Rừng xương (ID: 4)", runner.action)
            finally:
                runner.close()

    def test_quest_recognizes_defeat_objective_and_selects_target_mob(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", gender=2))
            try:
                runner.gender = 2
                runner._send = Mock()
                runner.map_id = 17
                runner.task = {"task_id": 7, "index": 1,
                               "steps": [{"map_id": -1, "npc_id": -1, "title": "power"},
                                         {"map_id": 17, "npc_id": -1,
                                          "title": "Đánh bại 20 con quỷ bay"}]}
                with patch.object(runner, "_best_quest_map", return_value=17):
                    self.assertFalse(runner._quest(time.monotonic()))
                self.assertEqual(runner._quest_target_templates, {9})
            finally:
                runner.close()

    def test_quest_map_prefers_nearby_survivable_mob(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            try:
                runner.map_id, runner.power, runner.damage = 1, 0, 10
                with patch.object(bot.ROUTES, "map_mobs", {1: [(9, 1, 50)], 17: [(9, 9, 200)]}):
                    self.assertEqual(runner._best_quest_map({9}), 1)
            finally:
                runner.close()

    def test_mentor_quest_travels_to_npc_map_before_talking(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", gender=1))
            try:
                runner.gender, runner.map_id = 1, 8
                runner.task = {"task_id": 11, "index": 0,
                               "steps": [{"map_id": -1, "npc_id": -1, "title": "Tìm trưởng lão Guru"}]}
                with patch.object(runner, "_travel_to", return_value=True) as travel:
                    self.assertTrue(runner._quest(10))
                    travel.assert_called_once_with(13, 10)
            finally:
                runner.close()

    def test_cat_quest_finds_bo_mong_then_climbs_karin_tower(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            try:
                runner._send = Mock()
                runner.task = {"task_id": 9, "index": 0,
                               "steps": [{"map_id": -1, "npc_id": -1,
                                          "title": "Nói chuyện với Bò Mộng"},
                                         {"map_id": -1, "npc_id": -1, "title": "Đụng độ Tàu Pảy Pảy"},
                                         {"map_id": -1, "npc_id": -1, "title": "Bỏ chạy lên tháp Karin"}]}
                runner.map_id = 1
                with patch.object(runner, "_travel_to", return_value=True) as travel:
                    self.assertTrue(runner._quest(10))
                    travel.assert_called_once_with(47, 10)
                runner.map_id = 47
                runner.npcs = {17: (100, 100)}
                runner.x = runner.y = 100
                self.assertTrue(runner._quest(11))
                runner._send.assert_called_with(33, struct.pack(">h", 17))
                runner.task["index"] = 2
                with patch.object(runner, "_travel_to", return_value=True) as travel:
                    self.assertTrue(runner._quest(12))
                    travel.assert_called_once_with(46, 12)
            finally:
                runner.close()

    def test_travel_status_shows_map_name_and_id(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            try:
                runner.map_id = 1
                runner.map_name = "Đồi hoa cúc"
                runner.x, runner.y = 100, 336
                runner.waypoints = bot.ROUTES.maps[1]
                runner._send = Mock()
                self.assertTrue(runner._travel_to(47, 10))
                self.assertEqual(runner.action, "Đang đi tới cổng sang Rừng Karin (ID: 47)")
                self.assertEqual(runner._map_label(46), "Tháp Karin (ID: 46)")
                self.assertEqual(runner._map_label(9999), "Map (ID: 9999)")
            finally:
                runner.close()

    def test_tower_descent_uses_server_floor_exit_without_a_live_waypoint(self):
        for source, initial_y in ((45, 408), (46, 408), (45, 399), (46, 399)):
            with self.subTest(source=source, initial_y=initial_y), tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
                runner = BotRunner(BotConfig("Tower exit", "testuser", "testpass"))
                try:
                    runner.map_id, runner.x, runner.y = source, 420, initial_y
                    runner.waypoints = []
                    runner._send = Mock()
                    for tick in range(12):
                        runner._travel_to(source + 1, 100 + tick)
                        if runner._send.call_args.args[0] == -23:
                            self.assertTrue(35 <= runner.x <= 685 and 550 <= runner.y <= 560)
                            break
                    else:
                        self.fail("Bot could not use the tower's hidden floor exit")
                finally:
                    runner.close()

    def test_quest_npc_approach_ignores_legacy_zero_map_and_reaches_server_range(self):
        for gender in range(3):
            for task_id, index, target_map, npc_id in ((9, 3, 46, 18), (10, 2, 47, 17),
                    (10, 3, 21 + gender, bot.HOME_NPC_IDS[gender]),
                    (18, 2, (5, 13, 20)[gender], 13 + gender),
                    (19, 2, (5, 13, 20)[gender], 13 + gender)):
                with self.subTest(gender=gender, task=task_id, index=index), tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
                    runner = BotRunner(BotConfig("NPC range", "testuser", "testpass", stat="off", gender=gender))
                    try:
                        runner.gender, runner.map_id = gender, target_map
                        runner.status, runner._ready = "running", True
                        runner.hp = runner.max_hp = runner.mp = runner.max_mp = 100
                        runner.x, runner.y = 200, 100
                        runner.npcs = {npc_id: (250, 280)}
                        runner.task = {"task_id": task_id, "index": index,
                            "steps": [{"map_id": 0, "npc_id": -1, "title": "Nói chuyện"}] * (index + 1)}
                        runner._send = Mock()
                        for tick in range(12):
                            with patch("bot.time.monotonic", return_value=100 + tick):
                                runner._tick()
                            calls = [call for call in runner._send.call_args_list if call.args[0] == 33]
                            if calls:
                                self.assertLessEqual((runner.x - 250) ** 2 + (runner.y - 280) ** 2, 60 ** 2)
                                self.assertEqual(calls[0].args[1], struct.pack(">h", npc_id))
                                break
                        else:
                            self.fail("Bot never reached and opened its quest NPC")
                        self.assertEqual(runner.map_id, target_map)
                    finally:
                        runner.close()

    def test_npc_shop_and_grapes_approach_vertical_and_diagonal_offsets(self):
        for method in ("_supply", "_restore_stamina"):
            for offset in ((0, 180), (54, 54)):
                with self.subTest(method=method, offset=offset), tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
                    runner = BotRunner(BotConfig("Shop range", "testuser", "testpass"))
                    try:
                        runner.map_id, runner.gender, runner.gold = 0, 0, 10000
                        runner.x = runner.y = 100
                        runner.npcs = {7: (100 + offset[0], 100 + offset[1])}
                        runner.max_stamina, runner.stamina = 100, 0
                        runner._send = Mock()
                        for tick in range(12):
                            self.assertTrue(getattr(runner, method)(100 + tick))
                            if any(call.args[0] == 33 for call in runner._send.call_args_list):
                                nx, ny = runner.npcs[7]
                                self.assertLessEqual((runner.x - nx) ** 2 + (runner.y - ny) ** 2, 60 ** 2)
                                break
                        else:
                            self.fail("Shop interaction stalled outside the server's NPC radius")
                    finally:
                        runner.close()

    def test_server_position_correction_resumes_npc_approach_during_reply_cooldown(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("NPC correction", "testuser", "testpass"))
            try:
                runner.map_id = 5; runner.npcs = {13: (300, 300)}; runner.x = runner.y = 300
                runner.task = {"task_id": 11, "index": 0, "steps": [{"map_id": -1, "npc_id": -1}]}
                runner._send = Mock()
                runner._quest(100)
                runner._send.assert_called_once_with(33, struct.pack(">h", 13))
                runner._packet(46, struct.pack(">hh", 300, 100))
                runner._quest(101)
                self.assertEqual(runner._send.call_args.args[0], -7)
                self.assertGreater(runner.y, 100)
            finally:
                runner.close()

    def test_unimplemented_objective_waits_instead_of_farming_unrelated_mobs(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Unsupported", "testuser", "testpass"))
            try:
                runner.task = {"task_id": 32, "index": 0, "steps": [
                    {"map_id": -1, "npc_id": -1, "title": "-----Nhiệm vụ đặc biệt-----"}]}
                self.assertTrue(runner._quest(100))
                self.assertIn("Chưa có luật", runner.action)
                self.assertEqual(runner._match_quest_mobs("Tiêu diệt Tamborine"), {25})
                self.assertEqual(runner._match_quest_mobs("Diệt Xên con cấp 5"), {62})
            finally:
                runner.close()

    def test_quest_bot_collects_drops_and_resumes_target_mob(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", stat="off"))
            try:
                runner._ready = True
                runner.status = "running"
                runner.map_id = 1
                runner.hp = runner.max_hp = 100
                runner.power = 3000
                runner.damage = 10
                runner.x = runner.y = 100
                runner.task = {"task_id": 13, "index": 1,
                               "steps": [{}, {"map_id": -1, "npc_id": -1,
                                              "title": "Tiêu diệt Heo da xanh"}]}
                runner.mobs = {0: Mob(0, 17, 2, 100, 100, 200, 200, 5, 0)}
                runner.items = {7: ItemMap(7, 100, 100, 100, -1)}
                sent = []
                runner._send = lambda command, payload=b"": sent.append((command, payload))
                with patch.object(runner, "_best_quest_map", return_value=1):
                    runner._tick()
                self.assertEqual(sent[-1], (-20, struct.pack(">H", 7)))

                runner._packet(-21, struct.pack(">H", 7))
                runner._next_action = 0
                with patch.object(runner, "_best_quest_map", return_value=1):
                    runner._tick()
                self.assertEqual(sent[-1], (54, b"\x00"))

                runner._next_action = 0
                runner.task = {"task_id": 2, "index": 0,
                               "steps": [{"map_id": -1, "npc_id": -1, "title": "Tìm đùi gà"}]}
                runner.mobs = {0: Mob(0, 1, 2, 100, 100, 200, 200, 5, 0)}
                runner.items[7] = ItemMap(7, 100, 100, 100, -1)
                runner.items[8] = ItemMap(8, 73, 100, 100, -1)
                runner._tick()
                self.assertEqual(sent[-1], (-20, struct.pack(">H", 8)))

                runner.items.pop(8)
                runner._next_action = 0
                runner._tick()
                self.assertEqual(sent[-1], (-20, struct.pack(">H", 7)))
            finally:
                runner.close()

    def test_skip_quest_returns_home_and_waits_for_server_task(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", stat="off"))
            try:
                runner._ready = True
                runner.status = "running"
                runner.hp = runner.max_hp = 100
                runner.map_id = 47
                runner.task = {"task_id": 9, "index": 2, "steps": [{}, {}, {}]}
                runner._send = Mock()
                runner.request_skip_quest()
                runner._tick()
                runner._send.assert_called_with(-15)
                runner.map_id = 21
                runner._next_action = 0
                runner._tick()
                runner._send.assert_called_with(126)
                runner.task = {"task_id": 10, "index": 0, "steps": [{}]}
                runner._next_action = 0
                runner._tick()
                self.assertIsNone(runner._skip_quest_id)
            finally:
                runner.close()

    def test_karin_quest_opens_duel_and_attacks_own_boss(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Karin", "testuser", "testpass"))
            runner._send = Mock()
            try:
                runner.map_id, runner.x, runner.y = 46, 100, 100
                runner.player_id = 123
                runner.npcs = {18: (100, 100)}
                runner.task = {"task_id": 10, "index": 0, "steps": [
                    {"map_id": 46, "npc_id": -1, "title": "Đánh thắng Thần mèo"}]}
                self.assertTrue(runner._quest(10))
                runner._send.assert_called_with(33, struct.pack(">h", 18))
                menu = (struct.pack(">h", 18) + java_utf("Thần Mèo") + bytes([4])
                        + b"".join(java_utf(option) for option in
                                   ("Tập tự động", "Nhiệm vụ", "Tập luyện", "Thách đấu\nThần Mèo")))
                runner._packet(32, menu)
                runner._send.assert_called_with(32, struct.pack(">hb", 18, 3))
                confirm = (struct.pack(">h", 18) + java_utf("Thách đấu") + bytes([2])
                           + java_utf("Đồng ý\ngiao đấu") + java_utf("Không đồng ý"))
                runner._packet(32, confirm)
                runner._send.assert_called_with(32, struct.pack(">hb", 18, 0))
                boss_id = -351126
                self.assertEqual(runner._karin_boss_id, boss_id)
                self.assertEqual(runner._karin_boss_pos, (420, 408))
                boss = (bytes([7]) + struct.pack(">i", boss_id) + bytes(11) + java_utf("Karin")
                        + struct.pack(">ii", 500, 500) + bytes(6) + struct.pack(">hh", 100, 100))
                runner._packet(-30, boss)
                self.assertEqual(runner._karin_boss_id, boss_id)
                self.assertTrue(runner._quest(20))
                runner._send.assert_called_with(-60, struct.pack(">i", boss_id))
            finally:
                runner.close()

    def test_tau_quest_trains_when_weak_and_attacks_when_ready(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Tau", "testuser", "testpass"))
            runner._send = Mock()
            try:
                runner.player_id = 49
                runner.task = {"task_id": 10, "index": 1, "steps": [
                    {}, {"map_id": 0, "npc_id": -1, "title": "Tiêu diệt Tàu Pảy Pảy"}]}
                runner.map_id = 46
                runner.damage, runner.max_hp = 24, 1048
                self.assertTrue(runner._quest(10))
                runner._send.assert_called_with(-15)
                runner.map_id = 21
                self.assertFalse(runner._quest(11))
                runner.map_id, runner.x, runner.y = 47, 775, 300
                runner.damage, runner.max_hp = 500, 4000
                self.assertTrue(runner._quest(12))
                runner._send.assert_called_with(-60, struct.pack(">i", -10251052))
            finally:
                runner.close()

    def test_farm_mode_does_not_follow_quest(self):
        config = valid_config({"name": "Farm", "username": "testuser", "password": "testpass",
                               "mode": "farm"})
        self.assertEqual(config.mode, "farm")
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(config)
            try:
                runner._ready = True
                runner.status = "running"
                runner.map_id = 1
                runner.hp = runner.max_hp = 100
                runner.task = {"task_id": 9, "index": 2, "steps": [{}, {}, {}]}
                runner._send = Mock()
                with patch.object(runner, "_quest") as quest:
                    runner._tick()
                    quest.assert_not_called()
            finally:
                runner.close()

    def test_farm_map_is_optional_and_validated_for_single_and_batch_bots(self):
        raw = {"name": "Farm", "username": "testuser", "password": "testpass", "mode": "farm"}
        self.assertEqual(valid_config(raw).farm_map, -1)
        self.assertEqual(valid_config(dict(raw, farm_map="")).farm_map, -1)
        self.assertEqual(valid_config(dict(raw, farm_map="0")).farm_map, 0)
        self.assertEqual(valid_config(dict(raw, farm_map="2")).farm_map, 2)
        for value in (-2, 999999, 39, "not-a-map"):
            with self.subTest(value=value), self.assertRaises(ValueError):
                valid_config(dict(raw, farm_map=value))
        batch = valid_batch(dict(raw, username_prefix="farm", start_number=1, count=2, farm_map=2))
        self.assertEqual([config.farm_map for config in batch], [2, 2])

    def test_selected_farm_map_is_reached_before_fighting_or_picking_up_items(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Farm", "testuser", "testpass", mode="farm", stat="off", farm_map=2))
            try:
                runner._ready = True; runner.status = "running"
                runner.map_id = 1; runner.hp = runner.max_hp = 100
                runner.power = 3000; runner.damage = 10
                runner.x = runner.y = 100
                runner.mobs = {0: Mob(0,1,1,100,100,100,100,5,0)}
                runner.items = {1: ItemMap(1,13,100,100,-1)}
                runner._send = Mock()
                with patch.object(runner, "_travel_to", return_value=True) as travel, \
                        patch.object(runner, "_quest") as quest:
                    runner._tick()
                    travel.assert_called_once()
                    self.assertEqual(travel.call_args.args[0], 2)
                    quest.assert_not_called()
                    runner._send.assert_not_called()
                # Arriving at the selected map must not trigger automatic relocation.
                runner.map_id = 2; runner.items.clear(); runner._next_action = 0
                runner.power = 1_000_000_000
                with patch.object(bot.ROUTES, "best_farm_map", return_value=3) as automatic:
                    runner._tick()
                    automatic.assert_not_called()
                    runner._send.assert_called_with(54, b"\x00")
                # Recovery at home finishes before returning to the configured map.
                runner.map_id = 21; runner._next_action = 0
                runner._recovering = runner._recover_hp_target = True
                with patch.object(runner, "_travel_to", return_value=True) as travel:
                    runner._tick()
                    self.assertFalse(runner._recovering)
                    self.assertEqual(travel.call_args.args[0], 2)
            finally:
                runner.close()

    def test_selected_farm_map_waits_for_mobs_without_leaving_even_when_empty(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Farm", "testuser", "testpass", mode="farm", stat="off", farm_map=2))
            try:
                runner._ready = True; runner.status = "running"
                runner.map_id = 2; runner.hp = runner.max_hp = 100
                runner._send = Mock()
                for mobs in ({}, {0: Mob(0,1,1,100,100,0,100,0,0)}):
                    with self.subTest(mobs=bool(mobs)), \
                            patch.object(bot.ROUTES, "nearest_farm_map") as nearest, \
                            patch.object(runner, "_travel_to") as travel:
                        runner.mobs = mobs; runner._next_action = 0
                        runner._tick()
                        travel.assert_not_called(); nearest.assert_not_called()
                        runner._send.assert_not_called()
                        self.assertIn("chờ", runner.action)
                        self.assertNotIn(2, runner._empty_maps)
            finally:
                runner.close()

    def test_selected_farm_map_without_route_does_not_attack_in_the_wrong_map(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Farm", "testuser", "testpass", mode="farm", stat="off", farm_map=2))
            try:
                runner._ready = True; runner.status = "running"
                runner.map_id = 1; runner.hp = runner.max_hp = 100
                runner.mobs = {0: Mob(0,1,1,0,0,100,100,5,0)}
                runner._send = Mock()
                with patch.object(bot.MOVEMENT, "next_step", return_value=None):
                    runner._tick()
                self.assertIn("Chưa có tuyến hợp lệ", runner.action)
                runner._send.assert_not_called()
            finally:
                runner.close()

    def test_selected_map_does_not_override_quest_or_ai_modes(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Auto", "testuser", "testpass", stat="off", farm_map=2))
            try:
                runner._ready = True; runner.status = "running"
                runner.map_id = 1; runner.hp = runner.max_hp = 100
                runner.mobs = {0: Mob(0,1,1,0,0,100,100,5,0)}
                runner._send = Mock()
                for mode in ("auto", "ai"):
                    with self.subTest(mode=mode), patch.object(runner, "_quest", return_value=False), \
                            patch.object(runner, "_ai_tick", return_value=False), \
                            patch.object(bot.ROUTES, "best_farm_map", return_value=1) as automatic, \
                            patch.object(runner, "_travel_to") as travel:
                        runner.config.mode = mode; runner._next_action = 0
                        runner._tick()
                        automatic.assert_called_once()
                        travel.assert_not_called()
            finally:
                runner.close()

    def test_ai_only_offers_affordable_usable_gear_and_skill_books(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("AI", "testuser", "testpass", mode="ai"))
            try:
                runner.gender = 0
                runner.power = 10000
                runner.gold = 1000
                runner.gems = 10
                runner.mp = 100
                runner.learned_skill_ids = {0}
                runner.bag_slots = {94: 2}
                runner.bag = {94: 1}
                runner.shop = {
                    21: {"gold": 700, "gems": 0, "options": []},
                    24: {"gold": 15000, "gems": 0, "options": []},
                    79: {"gold": 0, "gems": 5, "options": []},
                }
                choices = {entry["id"] for entry in runner._ai_choices(10)}
                self.assertIn("learn:94", choices)
                self.assertIn("buy:21", choices)
                self.assertNotIn("buy:24", choices)
                self.assertNotIn("buy:79", choices)
                runner._send = Mock()
                self.assertTrue(runner._ai_apply({"choice": "learn:94", "reason": "học chưởng"}, 10))
                runner._send.assert_called_with(-43, bytes([0, 1, 2]))
                runner._subcommand(bytes([23]) + struct.pack(">H", 7))
                self.assertIn(7, runner.learned_skill_ids)
                self.assertNotIn("learn:94", {entry["id"] for entry in runner._ai_choices(20)})
            finally:
                runner.close()

    def test_ai_sets_own_farming_goal_and_stat_focus(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("AI", "testuser", "testpass", mode="ai"))
            try:
                runner._ready = True
                runner.status = "running"
                runner.hp = runner.max_hp = 100
                runner.map_id = 1
                runner.power = 3000
                runner.potential = 1000
                runner.base_damage = 10
                runner.task = {"task_id": 9, "index": 2, "steps": [{}, {}, {}]}
                runner._send = Mock()
                now = time.monotonic()
                self.assertTrue(runner._ai_apply({"choice": "goal:farm", "reason": "cần luyện"}, now))
                self.assertEqual(runner._ai_goal, "farm")
                self.assertNotIn("goal:quest", {entry["id"] for entry in runner._ai_choices(now + 60)})
                self.assertTrue(runner._ai_apply({"choice": "stat:attack", "reason": "tăng sát thương"}, now))
                self.assertEqual(runner._ai_stat_focus, "attack")
                with patch.object(runner, "_ai_tick", return_value=False), patch.object(runner, "_quest") as quest:
                    runner._tick()
                    quest.assert_not_called()
                runner._send.assert_any_call(-30, bytes([16, 2]) + struct.pack(">h", 1))
                runner._ai_next = now + 999
                runner._ai_tick(now + 301)
                self.assertEqual(runner._ai_goal, "quest")
            finally:
                runner.close()

    def test_starter_gear_is_bought_and_equipped_from_own_village(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Gear", "testuser", "testpass"))
            try:
                runner._send = Mock()
                runner.map_id, runner.gender, runner.gold = 0, 0, 10000
                runner.x = runner.y = 100
                runner.npcs = {7: (100, 100)}
                self.assertTrue(runner._supply(10))
                runner._send.assert_called_with(33, struct.pack(">h", 7))
                self.assertTrue(runner._supply(11))
                runner.shop = {21: {"gold": 700, "gems": 0}}
                self.assertTrue(runner._supply(12))
                self.assertTrue(runner._supply(20))
                runner._send.assert_called_with(6, bytes([0]) + struct.pack(">h", 21))
                runner.bag, runner.bag_slots = {21: 1}, {21: 3}
                self.assertTrue(runner._equip_starter_gear(21))
                runner._send.assert_called_with(-40, bytes([4, 3]))
            finally:
                runner.close()

    def test_server_route_refusal_blocks_current_travel_edge(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass"))
            try:
                runner._travel_step = (24, 17, "spaceship")
                runner._travel_phase = "menu"
                runner._packet(-25, java_utf("Bạn không thể đến khu vực này"))
                self.assertIsNone(runner._travel_step)
                self.assertIn((24, 17, "spaceship"), runner._travel_blocked)
                self.assertIn("bị server từ chối", runner.action)
            finally:
                runner.close()

    def test_rescue_quest_uses_return_home_while_transport_is_locked(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Quest", "testuser", "testpass", gender=2))
            try:
                runner._send = Mock()
                runner.map_id = 24
                runner.task = {"task_id": 7, "index": 1,
                               "steps": [{"map_id": -1, "npc_id": -1},
                                         {"map_id": 17, "npc_id": -1,
                                          "title": "Đánh bại 20 con quỷ bay"}]}
                self.assertTrue(runner._quest(time.monotonic()))
                runner._send.assert_called_once_with(-15)
                self.assertIn("tàu", runner.action)
            finally:
                runner.close()

    def test_character_faction_is_saved_and_sent_to_server(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            for gender, hair in ((0, 64), (1, 9), (2, 6)):
                config = valid_config({"name": "Faction", "username": "testuser",
                                       "password": "testpass", "gender": gender,
                                       "auto_register": False})
                runner = BotRunner(config)
                runner._send = Mock()
                runner._auth_phase = "login"
                runner._packet(2, b"")
                command, payload = runner._send.call_args.args
                reader = Reader(payload)
                self.assertEqual((command, reader.u8()), (-28, 2))
                self.assertLessEqual(5, len(reader.utf()))
                self.assertEqual((reader.u8(), reader.u8()), (gender, hair))
                runner.close()
            self.assertEqual(valid_batch({"name_prefix": "bot", "username_prefix": "abc",
                                          "start_number": 10, "count": 2,
                                          "password": "testpass", "gender": 2})[1].gender, 2)

    def test_reconnects_after_socket_closes(self):
        listener = socket.socket()
        listener.bind(("127.0.0.1", 0))
        listener.listen(2)
        listener.settimeout(6)
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Retry", "testuser", "testpass", "127.0.0.1",
                                         listener.getsockname()[1], auto_register=False))
            try:
                runner.start()
                first, _ = listener.accept()
                self.assertEqual(read_client(first)[0], -27)
                first.close()
                second, _ = listener.accept()
                with second:
                    self.assertEqual(read_client(second)[0], -27)
                    self.assertGreaterEqual(runner._reconnect_attempt, 1)
                    self.assertTrue(any("Mất kết nối" in event["message"] for event in runner.logs))
            finally:
                runner.close()
                listener.close()

    def test_oversized_server_frame_reports_connection_error_and_restores_timeout(self):
        client, server = socket.socketpair()
        self.addCleanup(client.close)
        self.addCleanup(server.close)
        client.settimeout(0.2)
        wire = Wire(client)
        wire.key = b"\x00"
        server.sendall(bytes([(-87) & 255, 0x7f, 0x7f, 0x7f]))
        with self.assertRaisesRegex(ConnectionError, r"cmd -87.*16777215"):
            wire.read()
        self.assertEqual(client.gettimeout(), 0.2)

    def test_invalid_server_frame_reconnects_instead_of_stopping_bot(self):
        listener = socket.socket()
        listener.bind(("127.0.0.1", 0))
        listener.listen(2)
        listener.settimeout(6)
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Retry frame", "testuser", "testpass", "127.0.0.1",
                                         listener.getsockname()[1], auto_register=False))
            first = second = None
            try:
                runner.start()
                first, _ = listener.accept()
                self.assertEqual(read_client(first)[0], -27)
                packet(first, -27, bytes([1, 0]))
                first.sendall(bytes([(-87) & 255, 0x7f, 0x7f, 0x7f]))
                second, _ = listener.accept()
                self.assertEqual(read_client(second)[0], -27)
                self.assertGreaterEqual(runner._reconnect_attempt, 1)
                self.assertFalse(any("Bot dừng vì lỗi" in event["message"] for event in runner.logs))
            finally:
                runner.close()
                if first is not None:
                    first.close()
                if second is not None:
                    second.close()
                listener.close()

    def test_low_ki_returns_home_harvests_and_resumes(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Recovery", "testuser", "testpass"))
            runner._send = Mock()
            runner.max_mp, runner.mp, runner.map_id, runner.gender = 100, 0, 1, 0
            self.assertTrue(runner._recover(10))
            runner._send.assert_called_with(-15)
            self.assertIn("về nhà", runner.action)

            runner.map_id = 21
            self.assertTrue(runner._recover(15))
            runner._send.assert_called_with(-34, bytes([2]))
            tree = (bytes([0]) + struct.pack(">h", 1) + java_utf("Đậu thần")
                    + struct.pack(">hhBh", 100, 200, 1, 3)
                    + struct.pack(">h", 5) + java_utf("Cây đậu") + struct.pack(">i", 30))
            runner._packet(-34, tree)
            self.assertEqual((runner._tree_peas, runner._tree_seconds), (3, 30))
            self.assertTrue(runner._recover(18))
            runner._send.assert_called_with(-34, bytes([1]))
            runner._packet(-34, bytes([1]) + java_utf("Thu\nhoạch"))
            self.assertTrue(runner._recover(20))
            runner._send.assert_called_with(22, bytes([0, 0]))
            runner.bag, runner.bag_slots = {13: 3}, {13: 2}
            self.assertTrue(runner._recover(23))
            runner._send.assert_called_with(-43, bytes([0, 1, 2]))
            runner.mp = 80
            self.assertFalse(runner._recover(25))
            self.assertFalse(runner._recovering)
            runner.close()

    def test_batch_names_and_saved_bots_survive_restart(self):
        raw = {"name_prefix": "bot", "username_prefix": "abc", "start_number": 123,
               "count": 3, "password": "secret123", "auto_register": True, "gender": 2}
        configs = valid_batch(raw)
        self.assertEqual([config.username for config in configs], ["abc123", "abc124", "abc125"])
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory) / "logs"):
            store = ConfigStore(Path(directory) / "state" / "bots.dat")
            manager = BotManager(store)
            created = manager.create_many(configs)
            ids = [item.id for item in created]
            self.assertEqual(len(ids), 3)
            if os.name == "nt":
                self.assertNotIn(b"secret123", store.path.read_bytes())
            manager.close()
            restored = BotManager(store)
            self.assertEqual([item["id"] for item in restored.all()], ids)
            self.assertTrue(all(item["status"] == "stopped" for item in restored.all()))
            self.assertEqual(restored.get(ids[0]).config.password, "secret123")
            self.assertEqual(restored.get(ids[0]).config.gender, 2)
            self.assertEqual(restored.get(ids[0]).config.farm_map, -1)
            updated = valid_config_update(restored.get(ids[1]).config,
                                          {"stat": "attack", "gender": "1", "trade_partner": "123", "mode": "farm", "farm_map": "2",
                                           "shop_npc": "7", "shop_item": "457",
                                           "shop_min": "1", "shop_target": "10"})
            restored.update_config(ids[1], updated)
            restored.remove(ids[0])
            restored.close()
            again = BotManager(store)
            self.assertEqual(len(again.all()), 2)
            self.assertEqual(again.get(ids[1]).config.trade_partner, 123)
            self.assertEqual(again.get(ids[1]).config.stat, "attack")
            self.assertEqual(again.get(ids[1]).config.gender, 1)
            self.assertEqual(again.get(ids[1]).config.farm_map, 2)
            self.assertEqual(again.get(ids[1]).snapshot()["farm_map_name"], bot.ROUTES.map_names[2])
            again.close()

    def test_batch_http_endpoint_creates_saved_bots(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory) / "logs"):
            manager = BotManager(ConfigStore(Path(directory) / "state" / "bots.dat"))
            with patch.object(app, "MANAGER", manager):
                server = LocalServer(("127.0.0.1", 0), Handler)
                thread = threading.Thread(target=server.serve_forever, daemon=True)
                thread.start()
                try:
                    with urllib.request.urlopen(f"http://127.0.0.1:{server.server_port}/api/maps", timeout=5) as response:
                        maps = json.load(response)
                    self.assertIn({"id": 2, "name": bot.ROUTES.map_names[2]}, maps)
                    self.assertEqual({item["id"] for item in maps}, bot.ROUTES.farm_maps)
                    payload = {"name_prefix": "bot", "username_prefix": "abc", "start_number": 7,
                               "count": 2, "password": "secret123", "host": "127.0.0.1", "port": 1,
                               "auto_register": True, "mode": "farm", "farm_map": 2}
                    request = urllib.request.Request(
                        f"http://127.0.0.1:{server.server_port}/api/bots/batch",
                        data=json.dumps(payload).encode(), headers={"Content-Type": "application/json"}, method="POST")
                    with urllib.request.urlopen(request, timeout=5) as response:
                        created = json.load(response)
                    self.assertEqual([item["username"] for item in created], ["abc7", "abc8"])
                    self.assertEqual(len(manager.all()), 2)
                    self.assertEqual([item["farm_map"] for item in created], [2, 2])
                    update = urllib.request.Request(
                        f"http://127.0.0.1:{server.server_port}/api/bots/{created[0]['id']}/config",
                        data=json.dumps({"stat": "attack", "trade_partner": 123, "farm_map": 1}).encode(),
                        headers={"Content-Type": "application/json"}, method="POST")
                    with urllib.request.urlopen(update, timeout=5) as response:
                        changed = json.load(response)
                    self.assertEqual((changed["stat"], changed["trade_partner"]), ("attack", 123))
                    self.assertEqual(changed["farm_map"], 1)
                finally:
                    server.shutdown()
                    server.server_close()
                    manager.close()
                    thread.join(timeout=3)

    def test_registration_credentials_are_validated_before_start(self):
        with self.assertRaisesRegex(ValueError, "mật khẩu 5–18"):
            valid_config({"name": "Test", "username": "abc12", "password": "1234", "auto_register": True})
        config = valid_config({"name": "Test", "username": "abc12", "password": "12345", "auto_register": True})
        self.assertTrue(config.auto_register)

    def test_map_decoder_matches_server_layout(self):
        result = parse_map(map_payload())
        self.assertEqual((result["map_id"], result["x"], result["y"]), (1, 100, 200))
        self.assertEqual(result["mobs"][0].hp, 100)

    def test_session_key_and_big_packet(self):
        client, server = socket.socketpair()
        try:
            wire = Wire(client)
            packet(server, -27, bytes([1, 0]))
            command, payload = wire.read()
            self.assertEqual(command, -27)
            wire.accept_key(payload)
            wire.send(-29, b"\x02")
            self.assertEqual(read_client(server), (-29, b"\x02"))
            server.sendall(bytes([(-87) & 255, 0x84, 0x80, 0x80]) + b"test")
            self.assertEqual(wire.read(), (-87, b"test"))
        finally:
            client.close()
            server.close()

    def test_item_options_use_server_names_in_bag_box_and_worn_details(self):
        self.assertEqual(bot.ROUTES.option_names[6], "HP+#")
        item = {6: {"id": 6, "count": 1,
                    "options": [{"id": 6, "param": 33}, {"id": 263, "param": 1},
                                {"id": 264, "param": 0}, {"id": 30, "param": 0},
                                {"id": 73, "param": 0}]}}
        labels = [option["label"] for option in BotRunner._named_items(item)[6]["options"]]
        self.assertEqual(labels, ["HP+33", "Set Gohan",
                                  "(5 món +300% may mắn, +50% vàng rơi từ quái)",
                                  "Không thể giao dịch", ""])

    def test_route_graph_uses_clean_seed(self):
        routes = Routes()
        self.assertGreater(len(routes.maps), 100)
        self.assertEqual(routes.next_hop(1, 5)["go_map"], 2)
        self.assertEqual(routes.nearest_farm_map(39), 0)
        self.assertEqual(routes.mob_names[0], "Mộc nhân")
        self.assertEqual(routes.best_farm_map(39, 2000, 10), 1)
        self.assertEqual(routes.best_farm_map(0, 15000, 20), 2)

    def test_power_gain_and_target_rotation(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Auto", "testuser", "testpass", stat="off"))
            try:
                runner._ready = True
                runner.status = "running"
                runner.map_id = 1
                runner.hp = runner.max_hp = 100
                runner.power = 3000
                runner.damage = 10
                runner.x, runner.y = 100, 100
                runner.mobs = {0: Mob(0, 1, 2, 100, 100, 200, 200, 5, 0),
                               1: Mob(1, 1, 2, 110, 100, 200, 200, 5, 0)}
                sent = []
                runner._send = lambda command, payload=b"": sent.append((command, payload))
                runner._tick()
                self.assertEqual(sent[-1], (54, b"\x00"))
                runner._packet(-12, b"\x00" + bytes(5) + b"\x00")
                runner._next_action = 0
                with patch.object(bot.time, "monotonic", return_value=time.monotonic() + 0.6):
                    runner._tick()
                self.assertEqual(sent[-1], (54, b"\x01"))
                runner._packet(-3, b"\x02" + struct.pack(">i", 150))
                self.assertEqual((runner.power, runner.potential), (3150, 150))
            finally:
                runner.close()

    def test_empty_map_starts_travel_to_farm_map(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Auto", "testuser", "testpass", stat="off"))
            runner._ready = True
            runner.status = "running"
            runner.map_id = 39
            runner.hp = 100
            runner.x, runner.y = 100, 384
            runner.waypoints = bot.ROUTES.maps[39]
            sent = []
            runner._send = lambda command, payload=b"": sent.append(command)
            try:
                runner._tick()
                self.assertEqual(sent, [-7])
                self.assertEqual(runner.action, "Đang đi tới cổng sang Nhà Gôhan (ID: 21)")
            finally:
                runner.close()

    def test_headless_bot_logs_in_and_attacks(self):
        listener = socket.socket()
        listener.bind(("127.0.0.1", 0))
        listener.listen(1)
        listener.settimeout(8)
        commands = []
        attacks = []
        moves = []

        def fake_server():
            connection, _ = listener.accept()
            with connection:
                connection.settimeout(8)
                commands.append(read_client(connection)[0])
                packet(connection, -27, bytes([1, 0]) + java_utf("localhost") + struct.pack(">iB", 14445, 0), False)
                commands.append(read_client(connection)[0])
                login_command, login_payload = read_client(connection)
                commands.append(login_command)
                self.assertTrue(b"testuser" in login_payload)
                packet(connection, -28, bytes([4, 1, 1, 1, 1]))
                commands.append(read_client(connection)[0])
                packet(connection, -30, bytes([0]) + struct.pack(">iBBH", 42, 0, 0, 1) + java_utf("Tester"))
                packet(connection, -42, stats_payload())
                packet(connection, -24, map_payload(mob_x=800, mob_y=336))
                deadline = time.monotonic() + 6
                while time.monotonic() < deadline:
                    command, payload = read_client(connection)
                    commands.append(command)
                    if command == -7:
                        moves.append(struct.unpack(">Bhh", payload))
                    if command == 54:
                        attacks.append(time.monotonic())
                        if len(attacks) == 3:
                            return

        server_thread = threading.Thread(target=fake_server, daemon=True)
        server_thread.start()
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Fake", "testuser", "fakepass", "127.0.0.1", listener.getsockname()[1], stat="off", auto_register=False))
            runner.start()
            server_thread.join(timeout=8)
            runner.stop()
            self.assertFalse(server_thread.is_alive())
            self.assertIn(-27, commands)
            self.assertEqual(commands.count(-29), 2)
            self.assertIn(-38, commands)
            self.assertIn(-39, commands)
            self.assertIn(54, commands)
            self.assertEqual(moves[0], (0, 800, 336))
            self.assertLess(commands.index(-7), commands.index(54))
            self.assertEqual(len(attacks), 3)
            self.assertTrue(all(b - a >= 0.5 for a, b in zip(attacks, attacks[1:])))
            self.assertLess(attacks[-1] - attacks[0], 1.6)
            self.assertEqual(runner.player_id, 42)
            runner.close()
        listener.close()

    def test_registers_missing_account_then_creates_character(self):
        listener = socket.socket()
        listener.bind(("127.0.0.1", 0))
        listener.listen(1)
        listener.settimeout(8)
        received = []

        def fake_server():
            connection, _ = listener.accept()
            with connection:
                connection.settimeout(8)
                received.append(read_client(connection)[0])
                packet(connection, -27, bytes([1, 0]) + java_utf("localhost") + struct.pack(">iB", 14445, 0))
                received.append(read_client(connection)[0])
                command, payload = read_client(connection)
                received.append(command)
                reader = Reader(payload)
                received.append([reader.utf() for _ in range(9)])
                packet(connection, -26, java_utf("Đăng ký thành công. Hãy quay lại màn hình đăng nhập để chơi."))
                received.append(read_client(connection)[0])
                packet(connection, -28, bytes([4, 1, 1, 1, 1]))
                received.append(read_client(connection)[0])
                packet(connection, 2, b"")
                command, payload = read_client(connection)
                received.append(command)
                reader = Reader(payload)
                received.append((reader.u8(), reader.utf(), reader.u8(), reader.u8()))

        server_thread = threading.Thread(target=fake_server, daemon=True)
        server_thread.start()
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("New", "newuser", "newpass", "127.0.0.1", listener.getsockname()[1]))
            runner.start()
            server_thread.join(timeout=8)
            runner.stop()
            self.assertFalse(server_thread.is_alive())
            self.assertEqual(received[2], 42)
            self.assertEqual(received[3], [""] * 7 + ["newuser", "newpass"])
            self.assertEqual(received[4:6], [-29, -38])
            self.assertEqual(received[6], -28)
            self.assertEqual(received[7][0], 2)
            self.assertEqual(received[7][2:], (0, 64))
            self.assertLessEqual(5, len(received[7][1]))
            self.assertLessEqual(len(received[7][1]), 10)
            runner.close()
        listener.close()

    def test_existing_account_stops_after_registration_rejection(self):
        listener = socket.socket()
        listener.bind(("127.0.0.1", 0))
        listener.listen(1)
        listener.settimeout(8)
        commands = []

        def fake_server():
            connection, _ = listener.accept()
            with connection:
                connection.settimeout(8)
                commands.append(read_client(connection)[0])
                packet(connection, -27, bytes([1, 0]) + java_utf("localhost") + struct.pack(">iB", 14445, 0))
                commands.append(read_client(connection)[0])
                commands.append(read_client(connection)[0])
                packet(connection, -26, java_utf("Tài khoản đã tồn tại"))
                commands.append(read_client(connection)[0])
                packet(connection, -26, java_utf("Thông tin tài khoản hoặc mật khẩu không chính xác"))

        server_thread = threading.Thread(target=fake_server, daemon=True)
        server_thread.start()
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Existing", "olduser", "wrongpass", "127.0.0.1", listener.getsockname()[1]))
            runner.start()
            server_thread.join(timeout=8)
            deadline = time.monotonic() + 3
            while runner.status != "error" and time.monotonic() < deadline:
                time.sleep(0.02)
            self.assertEqual(runner.status, "error")
            self.assertIn("mật khẩu không đúng", runner.error)
            self.assertEqual(commands, [-27, -29, 42, -29])
            runner.close()
        listener.close()

    def test_missing_quest_npc_is_reported_instead_of_skipped(self):
        with tempfile.TemporaryDirectory() as directory, patch.object(bot, "LOG_DIR", Path(directory)):
            runner = BotRunner(BotConfig("Auto", "testuser", "testpass"))
            try:
                runner.map_id = 1
                runner.task = {"task_id": 1, "index": 0, "steps": [{"map_id": 1, "npc_id": 2}]}
                runner._quest_step_done = "1:0"
                self.assertTrue(runner._quest(time.monotonic()))
                self.assertIn("Chờ", runner.action)
                self.assertIn("nhiệm vụ", runner.action)
            finally:
                runner.close()


class StatUpgradeTests(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.logs = patch.object(bot, "LOG_DIR", Path(self.directory.name))
        self.logs.start()
        self.runner = BotRunner(BotConfig("Stats", "testuser", "testpass"))
        self.runner._send = Mock()

    def tearDown(self):
        self.runner.close()
        self.logs.stop()
        self.directory.cleanup()

    def test_batches_fit_increasing_server_costs(self):
        for mode, stat, base_name, base, potential, points in (
                ("hp", 0, "base_hp", 100, 20000, 16),
                ("hp", 0, "base_hp", 100, 19999, 15),
                ("mp", 1, "base_mp", 100, 20000, 16),
                ("attack", 2, "base_damage", 10, 14500, 10),
                ("def", 3, "base_defense", 2, 2400000, 3)):
            with self.subTest(mode=mode, potential=potential):
                self.runner._stat_batches.clear()
                setattr(self.runner, base_name, base)
                self.runner.potential = potential
                self.runner._upgrade_stat(mode=mode)
                self.runner._send.assert_called_with(-30, bytes([16, stat]) + struct.pack(">h", points))

    def test_large_reserve_is_bounded_and_insufficient_reserve_sends_nothing(self):
        self.runner.base_damage = 10
        self.runner.potential = 10**15
        self.runner._upgrade_stat(mode="attack")
        self.runner._send.assert_called_once_with(-30, bytes([16, 2]) + struct.pack(">h", 1000))
        self.runner._send.reset_mock()
        self.runner.potential = 999
        self.runner._upgrade_stat(mode="attack")
        self.runner._send.assert_not_called()

    def test_balanced_rotates_and_reserves_potential(self):
        self.runner.base_hp = self.runner.base_mp = 100
        self.runner.potential = 80000
        for stat in (0, 1):
            self.runner._upgrade_stat(mode="balanced")
            self.runner._send.assert_called_with(-30, bytes([16, stat]) + struct.pack(">h", 16))

    def test_cap_reduces_batch_then_stops_only_when_single_point_is_refused(self):
        self.runner.base_damage = 10
        self.runner.potential = 10**15
        notice = java_utf("Sức đánh của bạn đã đạt mức tối đa")
        for points in (1000, 500, 250, 125, 62, 31, 15, 7, 3, 1):
            self.runner._upgrade_stat(mode="attack")
            self.runner._send.assert_called_with(-30, bytes([16, 2]) + struct.pack(">h", points))
            self.runner._packet(-25, notice)
        self.runner._send.reset_mock()
        self.runner._upgrade_stat(mode="attack")
        self.runner._send.assert_not_called()
        self.runner.base_hp = 100
        self.runner._upgrade_stat(mode="balanced")
        self.runner._send.assert_called_once_with(-30, bytes([16, 0]) + struct.pack(">h", 1000))

    def test_successful_increase_restores_large_batches(self):
        self.runner.base_damage = 10
        self.runner.potential = 10**15
        self.runner._stat_batches[2] = (10, 2)
        self.runner._upgrade_stat(mode="attack")
        self.runner.base_damage = 11  # Server confirms the single-point increase.
        self.runner._upgrade_stat(mode="attack")
        self.runner._send.assert_called_with(-30, bytes([16, 2]) + struct.pack(">h", 1000))

    def test_forced_quest_upgrade_when_stat_off_adds_only_single_point(self):
        self.runner.config.stat = "off"
        self.runner.base_hp = 200
        self.runner.potential = 10**9
        self.runner._upgrade_stat(force=True, mode="off")
        self.runner._send.assert_called_once_with(-30, bytes([16, 0]) + struct.pack(">h", 1))

    def test_power_limit_notice_and_session_reset_resume_capped_stats(self):
        self.runner.base_damage = 10
        self.runner.potential = 10**15
        self.runner._maxed_stats.add(2)
        self.runner._stat_batches[2] = (10, 1)
        self.runner._packet(-25, java_utf("Giới hạn sức mạnh của bạn đã được tăng lên 1 bậc"))
        self.assertEqual(self.runner._maxed_stats, set())
        self.runner._upgrade_stat(mode="attack")
        self.runner._send.assert_called_once_with(-30, bytes([16, 2]) + struct.pack(">h", 1000))

        self.runner._maxed_stats.add(2)
        self.runner._reset_session()
        self.assertEqual(self.runner._maxed_stats, set())
        self.assertEqual(self.runner._stat_batches, {})
        self.assertEqual((self.runner.base_hp, self.runner.base_mp, self.runner.base_damage, self.runner.base_defense),
                         (0, 0, 0, 0))

    def test_unloaded_zero_base_stats_do_not_send_hp_or_mp_upgrades(self):
        self.runner.potential = 100000
        self.runner._upgrade_stat(mode="hp")
        self.runner._upgrade_stat(mode="mp")
        self.runner._send.assert_not_called()

    def test_ai_choices_skip_maxed_stats(self):
        self.runner.base_hp = self.runner.base_mp = 100
        self.runner.base_damage = 10
        self.runner.potential = 10**9
        self.runner._maxed_stats.add(2)
        ids = {choice["id"] for choice in self.runner._ai_choices(100)}
        self.assertNotIn("stat:attack", ids)
        self.assertIn("stat:hp", ids)
        self.assertIn("stat:balanced", ids)
        self.runner._maxed_stats.update({0, 1, 2, 3})
        ids = {choice["id"] for choice in self.runner._ai_choices(100)}
        self.assertFalse(any(choice_id.startswith("stat:") for choice_id in ids))


class InventoryTests(unittest.TestCase):
    def weaker_entries(self):
        return list({(item["location"], item["slot"]): item for group in self.runner.snapshot()["activation_sets"]
                     for item in group["weaker"]}.values())

    def setup_weaker_cleanup(self, *, home=False):
        self.runner._ready = True
        self.runner.hp = self.runner.max_hp = 100
        self.runner.map_id = 21 if home else 0
        self.runner.npcs = {3: (self.runner.x, self.runner.y)}
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, [(129, 1), (0, 4)]), (4, 21, 265)))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
        self.runner._send.reset_mock()

    def cleanup_tick(self):
        self.runner._next_action = 0
        self.runner._tick()

    def test_weaker_candidates_are_strictly_lower_and_never_include_best_equal_or_worn(self):
        self.setup_weaker_cleanup()
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 21, [(129, 1), (0, 4)]), (1, 21, [(129, 1), (0, 96)]),
            (2, 21, [(129, 1), (0, 96)]), (3, 21, [(129, 1), (0, 4), (107, 7)])))
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, 129)))
        entries = self.weaker_entries()
        self.assertEqual({(item["location"], item["slot"]) for item in entries}, {("bag", 0), ("bag", 3), ("box", 0)})
        self.runner._send.assert_not_called()

    def test_weaker_cleanup_validates_whole_selection_before_any_commands(self):
        self.setup_weaker_cleanup()
        entries = self.weaker_entries()
        entries[1] = {**entries[1], "slot": 1}
        with self.assertRaises(ValueError):
            self.runner.discard_weaker_activation_items(entries)
        self.assertFalse(self.runner._discarding)
        with self.assertRaises(ValueError):
            self.runner.discard_weaker_activation_items([self.weaker_entries()[0]] * 2)
        self.runner._send.assert_not_called()

    def test_weaker_cleanup_refreshes_box_then_discards_bag_and_box_and_returns(self):
        self.setup_weaker_cleanup()
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, [(129, 1), (0, 46)])))
        worn = dict(self.runner.worn_details)
        self.assertEqual(self.runner.discard_weaker_activation_items(self.weaker_entries()), 2)
        self.runner._send.assert_not_called()
        self.cleanup_tick()
        self.runner._send.assert_called_once_with(-15)
        self.runner.map_id = 21
        self.cleanup_tick()
        self.runner._send.assert_called_with(33, struct.pack(">h", 3))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
        with patch.object(self.runner, "_travel_to", side_effect=lambda goal, now: setattr(self.runner, "map_id", goal)):
            self.cleanup_tick()
            self.cleanup_tick()
            self.runner._send.assert_called_with(-43, bytes([1, 1, 0]))
            self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
            self.runner._packet(-36, b"\x00" + self.inventory((4, 21, 265)))
            self.runner._activation_cleanup["due"] = 0
            self.cleanup_tick()
            self.runner.map_id = 21
            self.cleanup_tick()
            self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
            self.cleanup_tick()
            self.runner._send.assert_called_with(-40, bytes([0, 0]))
            self.runner._packet(-35, b"\x00" + self.inventory((0, 21, [(129, 1), (0, 96)])))
            calls = self.runner._send.call_count
            self.cleanup_tick()
            self.assertEqual(self.runner._send.call_count, calls)
            self.runner._packet(-36, b"\x00" + self.inventory((1, 21, 129), (4, 21, 265)))
            self.cleanup_tick()
            self.cleanup_tick()
            self.cleanup_tick()
            self.runner._send.assert_called_with(-43, bytes([1, 1, 1]))
            self.runner._packet(-43, bytes([1, 1, 1]) + java_utf("Vứt?"))
            self.runner._packet(-36, b"\x00" + self.inventory((4, 21, 265)))
            self.cleanup_tick()
            self.cleanup_tick()
        self.assertFalse(self.runner._discarding)
        self.assertEqual(self.runner.map_id, 0)
        self.assertEqual(self.runner.worn_details, worn)
        self.assertEqual(self.runner.snapshot()["activation_sets"][0]["pieces"][2]["stat"], 100)
        self.assertEqual(self.runner.bag_details[4]["options"][1]["id"], 265)

    def test_weaker_cleanup_unequips_only_new_auto_equipped_box_item(self):
        self.setup_weaker_cleanup(home=True)
        self.runner._packet(-36, b"\x00" + self.inventory((4, 21, [(129, 1), (0, 96)])))
        self.runner.discard_weaker_activation_items(self.weaker_entries())
        self.cleanup_tick()
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
        self.cleanup_tick()
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, [(129, 1), (0, 96)])))
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, 129)))
        self.cleanup_tick()
        self.runner._send.assert_called_with(-40, bytes([5, 2]))
        self.assertEqual(self.runner._activation_cleanup["phase"], "unequip")
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 129), (4, 21, [(129, 1), (0, 96)])))
        self.cleanup_tick()
        self.assertEqual(self.runner._activation_cleanup["phase"], "unequip")
        self.runner._packet(-37, bytes(3) + self.inventory())
        self.cleanup_tick()
        self.assertEqual(self.runner._activation_cleanup["phase"], "next")
        self.assertEqual(self.runner._discard_queue[0]["location"], "bag")

    def test_weaker_cleanup_does_not_take_box_item_when_bag_is_full(self):
        self.setup_weaker_cleanup(home=True)
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, [(129, 1), (0, 96)])))
        self.runner.discard_weaker_activation_items(self.weaker_entries())
        self.cleanup_tick()
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
        self.cleanup_tick()
        self.assertFalse(self.runner._discarding)
        self.assertIn("ô túi trống", self.runner._item_feedback)
        self.assertFalse(any(call.args[0] in (-40, -43) for call in self.runner._send.call_args_list))

    def test_weaker_cleanup_rechecks_best_before_server_throw_confirmation(self):
        self.setup_weaker_cleanup()
        self.runner.discard_weaker_activation_items([self.weaker_entries()[0]])
        self.runner._activation_cleanup.update(phase="next", box_ready=True)
        self.cleanup_tick()
        self.runner._send.assert_called_once_with(-43, bytes([1, 1, 0]))
        self.runner._packet(-35, b"\x00\x00")
        self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
        self.assertFalse(self.runner._discarding)
        self.assertIsNone(self.runner._pending_item_action)
        self.runner._send.assert_called_once()

    def test_weaker_cleanup_stops_if_fresh_box_no_longer_contains_better_item(self):
        self.setup_weaker_cleanup(home=True)
        self.runner.discard_weaker_activation_items([self.weaker_entries()[0]])
        self.cleanup_tick()
        self.runner._packet(-35, b"\x00\x00")
        self.cleanup_tick()
        self.assertFalse(self.runner._discarding)
        self.runner._send.assert_called_once_with(33, struct.pack(">h", 3))

    def test_weaker_cleanup_timeout_death_and_reconnect_clear_queue(self):
        for condition in ("timeout", "death", "reconnect"):
            with self.subTest(condition=condition):
                self.setup_weaker_cleanup()
                self.runner.discard_weaker_activation_items(self.weaker_entries())
                if condition == "timeout":
                    self.runner._activation_cleanup["deadline"] = 0
                    self.cleanup_tick()
                elif condition == "death":
                    self.runner.hp = 0
                    self.cleanup_tick()
                else:
                    self.runner._reset_session()
                self.assertFalse(self.runner._discarding)
                self.assertIsNone(self.runner._activation_cleanup)
                self.assertFalse(self.runner._discard_queue)
                self.runner._send.assert_not_called()

    def test_weaker_cleanup_http_endpoint_rejects_changed_tokens_and_only_queues_valid_items(self):
        self.setup_weaker_cleanup()
        entries = self.weaker_entries()
        manager = Mock()
        manager.get.return_value = self.runner
        server = LocalServer(("127.0.0.1", 0), Handler)
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            endpoint = f"http://127.0.0.1:{server.server_port}/api/bots/{self.runner.id}/discard-weaker-activation"
            with patch.object(app, "MANAGER", manager):
                for payload, expected in (([{**entries[0], "token": "stale"}], 400), (entries, 200)):
                    request = urllib.request.Request(endpoint, data=json.dumps({"items": payload}).encode(),
                                                     headers={"Content-Type": "application/json"})
                    if expected == 400:
                        with self.assertRaises(urllib.error.HTTPError) as error:
                            urllib.request.urlopen(request)
                        self.assertEqual(error.exception.code, expected)
                        self.assertFalse(self.runner._discarding)
                    else:
                        with urllib.request.urlopen(request) as response:
                            self.assertTrue(json.load(response)["discarding"])
            self.assertEqual(len(self.runner._discard_queue), 2)
            self.runner._send.assert_not_called()
        finally:
            server.shutdown()
            server.server_close()
            worker.join(timeout=2)

    def test_weaker_neutral_piece_kept_for_another_race_is_never_a_discard_candidate(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 6, [(263, 1), (6, 100)]), (1, 7, [(263, 1), (6, 50)])))
        with patch.dict(self.runner._item_catalog["items"], {12: {"type": 1, "gender": 3}}):
            self.runner._packet(-35, b"\x00" + self.inventory((0, 12, [(263, 1), (6, 70)])))
            entries = self.weaker_entries()
            self.assertEqual({(item["location"], item["slot"]) for item in entries}, {("bag", 1)})

    def selected_items(self, *slots):
        return [{"slot": slot, "item_id": self.runner.bag_details[slot]["id"],
                 "token": self.runner._item_token(self.runner.bag_details[slot]),
                 "count": self.runner.bag_details[slot]["count"]} for slot in slots]

    def test_manual_discard_waits_and_relocates_selected_set_items(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.assertEqual(self.runner.discard_items(self.selected_items(2, 7)), 2)
        self.runner._tick()
        self.runner._send.assert_called_once_with(-43, bytes([1, 1, 2]))
        self.runner._next_action = 0
        self.runner._tick()
        self.assertEqual(self.runner._send.call_count, 1)
        self.runner._packet(-43, bytes([1, 1, 2]) + java_utf("Vứt?"))
        self.runner._send.assert_called_with(-43, bytes([2, 1, 2]))
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 265)))
        self.runner._next_action = 0
        self.runner._tick()
        self.runner._send.assert_called_with(-43, bytes([1, 1, 0]))
        self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
        self.runner._packet(-36, b"\x00\x00")
        self.runner._next_action = 0
        self.runner._tick()
        self.assertFalse(self.runner._discarding)
        self.assertIn("Đã bỏ xong", self.runner._item_feedback)

    def test_manual_discard_validates_all_selections_before_sending(self):
        self.runner._ready = True
        self.runner.map_id = 1
        entries = self.selected_items(2, 7)
        entries[1]["count"] = 99
        with self.assertRaises(ValueError):
            self.runner.discard_items(entries)
        self.assertFalse(self.runner._discarding)
        self.runner._send.assert_not_called()
        entries = self.selected_items(2)
        with self.assertRaises(ValueError):
            self.runner.discard_items(entries + entries)
        with self.assertRaises(ValueError):
            self.runner.discard_items(None)
        self.runner.map_id = 21
        with self.assertRaisesRegex(ValueError, "ra khỏi nhà"):
            self.runner.discard_items(entries)

    def test_manual_discard_stops_on_timeout_and_reconnect(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.runner.discard_items(self.selected_items(2, 7))
        self.runner._discard_step()
        with self.assertRaisesRegex(ValueError, "Đang bỏ"):
            self.runner.item_action("equip", "bag", 21, 7)
        self.runner._pending_item_action["deadline"] = 0
        self.runner._next_action = 0
        self.runner._tick()
        self.assertFalse(self.runner._discarding)
        self.assertFalse(self.runner._discard_queue)
        self.runner.discard_items(self.selected_items(2))
        self.runner._reset_session()
        self.assertFalse(self.runner._discarding)
        self.assertFalse(self.runner._discard_queue)

    def test_manual_discard_ignores_unrelated_bag_sort_until_confirmation(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.runner.discard_items(self.selected_items(2, 7))
        self.runner._discard_step()
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 129), (1, 21, 265)))
        self.assertIsNotNone(self.runner._pending_item_action)
        self.runner._packet(-43, bytes([1, 1, 2]) + java_utf("Vứt?"))
        self.assertFalse(self.runner._discarding)
        self.runner._send.assert_called_once()

    def test_manual_discard_stack_uses_entire_selected_quantity(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((2, 13, None)))
        self.runner.bag_details[2]["count"] = 10
        self.runner.discard_items(self.selected_items(2))
        self.runner._discard_step()
        self.runner._packet(-43, bytes([1, 1, 2]) + java_utf("Vứt?"))
        self.runner._packet(-36, b"\x00\x00")
        self.assertIsNone(self.runner._pending_item_action)
        self.runner._discard_step()
        self.assertFalse(self.runner._discarding)

    def test_discard_items_http_endpoint_queues_only_selected_slots(self):
        self.runner._ready = True
        self.runner.map_id = 1
        manager = Mock()
        manager.get.return_value = self.runner
        server = LocalServer(("127.0.0.1", 0), Handler)
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            endpoint = f"http://127.0.0.1:{server.server_port}/api/bots/{self.runner.id}/discard-items"
            with patch.object(app, "MANAGER", manager):
                request = urllib.request.Request(endpoint,
                    data=json.dumps({"items": self.selected_items(7)}).encode(),
                    headers={"Content-Type": "application/json"})
                with urllib.request.urlopen(request) as response:
                    snapshot = json.load(response)
            self.assertTrue(snapshot["discarding"])
            self.assertEqual([row["slot"] for row in self.runner._discard_queue], [7])
            self.runner._send.assert_not_called()
        finally:
            server.shutdown()
            server.server_close()
            worker.join(timeout=2)

    def test_live_parts_render_appearance_missing_from_seed(self):
        frames = [[[200, -2, 3]] * 3, [[201, 1, -1]] * 17, [[202, 0, 2]] * 14]
        block = struct.pack(">H", 3) + b"".join(bytes([kind]) + b"".join(
            struct.pack(">hbb", *frame) for frame in rows) for kind, rows in enumerate(frames))
        payload = bytes([1]) + struct.pack(">iiii", 0, 0, 0, 0) + struct.pack(">i", len(block)) + block
        parts = parse_part_update(payload)
        self.assertEqual(parts[1]["frames"], frames[1])
        with patch.dict(self.runner._item_catalog, {"parts": {}}, clear=False):
            self.runner._packet(-87, payload)
            self.runner.appearance = (0, 1, 2)
            layers = self.runner.snapshot()["character_layers"]
            self.assertEqual([layer["icon_id"] for layer in layers], [200, 202, 201])
        with self.assertRaises(ValueError):
            parse_part_update(payload[:-1])

    @staticmethod
    def catalog_item(kind, name, icon):
        return (bytes([kind, 3]) + java_utf(name) + java_utf("Live server item")
                + struct.pack(">bihhB", 0, 123, icon, -1, 0))

    def test_live_catalog_preserves_high_item_ids_and_frame_alignment(self):
        payload = (bytes([8, 1, 2]) + struct.pack(">HH", 3093, 3095)
                   + self.catalog_item(24, "Thú cưỡi", 1234)
                   + self.catalog_item(11, "Phụ kiện", 1235))
        items, options = parse_item_update(payload)
        self.assertEqual(list(items), [3093, 3094])
        self.assertEqual(items[3093]["type"], 24)
        self.assertEqual(items[3094]["icon_id"], 1235)
        self.assertEqual(options, {})
        with self.assertRaises(ValueError):
            parse_item_update(payload[:-1])

    def test_oversized_live_catalog_keeps_next_packet_aligned(self):
        client, server = socket.socketpair()
        self.addCleanup(client.close)
        self.addCleanup(server.close)
        wire = Wire(client)
        wire.key = b"\x00"
        row = (bytes([11, 3]) + java_utf("Phụ kiện") + java_utf("x" * 40000)
               + struct.pack(">bihhB", 0, 0, 1234, -1, 0))
        payload = bytes([8, 1, 2]) + struct.pack(">HH", 3093, 3095) + row + row
        self.assertGreater(len(payload), 65535)
        data = struct.pack(">bH", -28, len(payload) & 65535) + payload + struct.pack(">bHh", -69, 2, 1000)
        sender = threading.Thread(target=server.sendall, args=(data,), daemon=True)
        sender.start()
        command, received = wire.read()
        self.assertEqual(command, -28)
        self.assertEqual(received, payload)
        self.assertEqual(list(parse_item_update(received)[0]), [3093, 3094])
        self.assertEqual(wire.read(), (-69, struct.pack(">h", 1000)))
        sender.join(timeout=2)

    def test_live_catalog_supplies_unknown_equipment_names_icons_and_actions(self):
        payload = (bytes([8, 1, 2]) + struct.pack(">HH", 3094, 3095)
                   + self.catalog_item(11, "Phụ kiện mới", 1235))
        with patch.dict(self.runner._item_catalog["items"], {}, clear=True):
            self.runner._packet(-28, payload)
            self.runner._packet(-36, b"\x00" + self.inventory((8, 3094, None)))
            item = self.runner.snapshot()["bag_details"][8]
            self.assertEqual(item["name"], "Phụ kiện mới")
            self.assertEqual(item["icon_id"], 1235)
            self.assertTrue(item["equippable"])
            self.runner.item_action("equip", "bag", 3094, 8, item["token"])
            self.runner._send.assert_called_with(-40, bytes([4, 8]))

    def test_live_option_catalog_overrides_seed_labels(self):
        payload = bytes([8, 1, 0]) + struct.pack(">H", 1) + java_utf("Chỉ số mới +#") + bytes([0])
        with patch.dict(self.runner._item_catalog["options"], {}, clear=True):
            self.runner._packet(-28, payload)
            item = self.runner.snapshot()["bag_details"][2]
            self.assertEqual(item["options"][0]["label"], "Chỉ số mới +4")

    def test_item_catalog_is_shared_only_with_the_same_server(self):
        same = BotRunner(BotConfig("Same", "testuser2", "testpass"))
        other = BotRunner(BotConfig("Other", "testuser3", "testpass", port=14446))
        self.addCleanup(same.close)
        self.addCleanup(other.close)
        self.assertIs(same._item_catalog, self.runner._item_catalog)
        self.assertIsNot(other._item_catalog, self.runner._item_catalog)

    @staticmethod
    def inventory(*entries):
        data = bytes([max((slot for slot, _, _ in entries), default=-1) + 1])
        rows = {slot: (item_id, set_id) for slot, item_id, set_id in entries}
        for slot in range(data[0]):
            if slot not in rows:
                data += struct.pack(">h", -1)
                continue
            item_id, set_id = rows[slot]
            label = "Set Songoku" if set_id == 129 else "Set Champa" if set_id == 265 else ""
            options = [(0, 4)] + (set_id if isinstance(set_id, list)
                                 else [(set_id, 1)] if set_id is not None else [(73, 0)])
            data += (struct.pack(">hi", item_id, 1) + java_utf("Tấn công+4 " + label)
                     + java_utf("Trang bị") + bytes([len(options)])
                     + b"".join(struct.pack(">HH", *option) for option in options))
        return data

    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        log_patch = patch.object(bot, "LOG_DIR", Path(directory.name))
        log_patch.start()
        self.addCleanup(log_patch.stop)
        self.runner = BotRunner(BotConfig("Inventory", "testuser", "testpass", stat="off"))
        self.addCleanup(self.runner.close)
        self.runner.status = "running"
        self.runner._send = Mock()
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265)))

    def test_duplicate_templates_keep_each_slot_set_and_aggregate_count(self):
        self.assertEqual(self.runner.bag, {21: 2})
        self.assertEqual(self.runner.bag_slots, {21: 2})
        snapshot = self.runner.snapshot()
        gloves = snapshot["bag_details"]
        self.assertEqual(list(gloves), [2, 7])
        self.assertEqual([g["id"] for g in gloves.values()], [21, 21])
        self.assertEqual([g["name"] for g in gloves.values()], ["Găng vải đen"] * 2)
        self.assertEqual(gloves[2]["options"][1]["label"], "Set Songoku")
        self.assertEqual(gloves[7]["options"][1]["label"], "Set Thần Hủy Diệt Champa")
        self.assertNotEqual(gloves[2]["token"], gloves[7]["token"])

    def test_activation_sets_choose_best_five_across_worn_bag_and_box_without_actions(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 0, [(129, 1), (47, 20)]), (1, 6, [(129, 1), (6, 900)]),
            (2, 21, [(129, 1), (0, 4)])))
        self.runner._packet(-35, b"\x00" + self.inventory(
            (0, 21, [(129, 1), (0, 96)]), (1, 27, [(129, 1), (7, 500)]),
            (2, 12, [(129, 1), (14, 5)])))
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, [(129, 1), (0, 999)])))
        before = json.dumps([self.runner.bag_details, self.runner.box_details, self.runner.worn_details], sort_keys=True)
        groups = self.runner.snapshot()["activation_sets"]
        self.assertEqual(len(groups), 1)
        self.assertEqual((groups[0]["id"], groups[0]["name"], groups[0]["gender"]), (129, "Set Songoku", 0))
        self.assertEqual([piece["stat"] for piece in groups[0]["pieces"]], [20, 900, 1003, 500, 5])
        self.assertEqual(groups[0]["pieces"][2], {"location": "worn", "slot": 2, "stat": 1003})
        self.assertEqual({(item["location"], item["slot"]) for item in groups[0]["weaker"]}, {("bag", 2), ("box", 0)})
        self.assertEqual(before, json.dumps([self.runner.bag_details, self.runner.box_details, self.runner.worn_details], sort_keys=True))
        self.runner._send.assert_not_called()

    def test_activation_set_can_be_complete_using_only_worn_items(self):
        self.runner._packet(-36, b"\x00\x00")
        self.runner._packet(-35, b"\x00\x00")
        self.runner._packet(-37, bytes(3) + self.inventory(
            (0, 0, [(129, 1), (47, 20)]), (1, 6, [(129, 1), (6, 900)]),
            (2, 21, [(129, 1), (0, 96)]), (3, 27, [(129, 1), (7, 500)]),
            (4, 12, [(129, 1), (14, 5)])))
        groups = self.runner.snapshot()["activation_sets"]
        self.assertEqual(len(groups), 1)
        self.assertEqual([piece["location"] for piece in groups[0]["pieces"]], ["worn"] * 5)
        self.assertFalse(self.weaker_entries())
        self.runner._send.assert_not_called()

    def test_worn_gear_is_compared_but_never_selected_for_discard(self):
        self.setup_weaker_cleanup()
        for attack, best_location, weaker_count in ((50, "box", 2), (200, "worn", 3), (100, "worn", 2)):
            with self.subTest(attack=attack):
                self.runner._packet(-37, bytes(3) + self.inventory((2, 21, [(129, 1), (0, attack - 4)])))
                group = next(group for group in self.runner.snapshot()["activation_sets"] if group["id"] == 129)
                self.assertEqual(group["pieces"][2]["location"], best_location)
                self.assertEqual(len(group["weaker"]), weaker_count)
                self.assertTrue(all(item["location"] in ("bag", "box") for item in group["weaker"]))
        self.runner._send.assert_not_called()

    def test_worn_neutral_gear_wins_ties_and_is_shared_with_compatible_set_groups(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 21, [(263, 1)]), (1, 22, [(263, 1)]), (2, 12, [(263, 1), (14, 5)])))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 12, [(263, 1), (14, 5)])))
        self.runner._packet(-37, bytes(3) + self.inventory((4, 12, [(263, 1), (14, 5)])))
        groups = self.runner.snapshot()["activation_sets"]
        self.assertEqual({group["gender"] for group in groups}, {0, 1})
        for group in groups:
            self.assertEqual(group["pieces"][4], {"location": "worn", "slot": 4, "stat": 5})
            self.assertFalse(group["weaker"])

    def test_weaker_cleanup_cancels_confirmation_when_better_worn_item_is_removed_or_changes_set(self):
        for replacement in (None, 265):
            with self.subTest(replacement=replacement):
                self.setup_weaker_cleanup()
                self.runner._packet(-35, b"\x00\x00")
                self.runner._packet(-37, bytes(3) + self.inventory((2, 21, [(129, 1), (0, 96)])))
                self.runner.discard_weaker_activation_items(self.weaker_entries())
                self.runner._activation_cleanup.update(phase="next", box_ready=True)
                self.cleanup_tick()
                self.runner._send.assert_called_once_with(-43, bytes([1, 1, 0]))
                body = self.inventory() if replacement is None else self.inventory((2, 21, [(replacement, 1), (0, 96)]))
                self.runner._packet(-37, bytes(3) + body)
                self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
                self.assertFalse(self.runner._discarding)
                self.assertIsNone(self.runner._pending_item_action)
                self.runner._send.assert_called_once()

    def test_activation_sets_normalize_thousands_and_combined_hp_ki(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 6, [(129, 1), (6, 900)]), (1, 27, [(129, 1), (7, 1500)])))
        self.runner._packet(-35, b"\x00" + self.inventory(
            (3, 6, [(129, 1), (22, 1), (48, 100)]),
            (4, 27, [(129, 1), (23, 1), (2, 1)])))
        pieces = self.runner.snapshot()["activation_sets"][0]["pieces"]
        self.assertEqual(pieces[1], {"location": "box", "slot": 3, "stat": 1100})
        self.assertEqual(pieces[3], {"location": "box", "slot": 4, "stat": 2000})

    def test_activation_sets_ties_prefer_bag_then_lowest_slot_and_refresh_after_changes(self):
        self.runner._packet(-36, b"\x00" + self.inventory((7, 21, 129), (2, 21, 129)))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129)))
        self.assertEqual(self.runner.snapshot()["activation_sets"][0]["pieces"][2],
                         {"location": "bag", "slot": 2, "stat": 4})
        self.runner._packet(-36, b"\x00\x00")
        self.assertEqual(self.runner.snapshot()["activation_sets"][0]["pieces"][2]["location"], "box")
        self.runner._packet(-35, b"\x00\x00")
        self.assertEqual(self.runner.snapshot()["activation_sets"], [])

    def test_activation_sets_recognize_legacy_effects_new_sets_and_first_tag(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 21, [(141, 100)]), (1, 21, [(129, 1), (265, 1), (0, 96)]),
            (2, 21, [(251, 1)]), (3, 22, [(259, 1)]), (4, 23, [(255, 1)])))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, [(265, 1)])))
        groups = {group["id"]: group for group in self.runner.snapshot()["activation_sets"]}
        self.assertEqual(set(groups), {129, 251, 259, 255, 265})
        self.assertEqual(groups[129]["pieces"][2]["slot"], 1)
        self.assertEqual(groups[129]["pieces"][2]["stat"], 100)
        self.assertEqual(groups[265]["pieces"][2]["location"], "box")
        self.assertEqual(groups[129]["name"], "Set Songoku")
        self.assertEqual(sum(piece is not None for piece in groups[129]["pieces"]), 1)

    def test_activation_sets_keep_shared_sets_separate_by_race_and_include_neutral_radar(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 21, [(263, 1), (0, 4)]), (1, 22, [(263, 1), (0, 96)]),
            (2, 23, [(263, 1), (0, 46)])))
        self.runner._packet(-35, b"\x00" + self.inventory((3, 12, [(263, 1), (14, 5)])))
        groups = {group["gender"]: group for group in self.runner.snapshot()["activation_sets"]}
        self.assertEqual(set(groups), {0, 1, 2})
        for gender, stat in enumerate((8, 100, 50)):
            self.assertEqual(groups[gender]["pieces"][2]["stat"], stat)
            self.assertEqual(groups[gender]["pieces"][4], {"location": "box", "slot": 3, "stat": 5})

    def test_activation_sets_ignore_plain_items_other_types_empty_and_unknown_race(self):
        self.runner._packet(-36, b"\x00" + self.inventory(
            (0, 21, None), (1, 21, [(129, 1)]), (2, 13, [(129, 1)]),
            (3, 22, [(129, 1)]), (4, 21, [(129, 1)])))
        self.runner.bag_details[1]["count"] = 0
        with patch.dict(self.runner._item_catalog["items"], {21: {"type": 2, "gender": -1}}):
            self.assertEqual(self.runner.snapshot()["activation_sets"], [])
        self.assertEqual(self.runner.snapshot()["activation_sets"][0]["pieces"][2]["slot"], 4)

    def test_activation_sets_use_live_catalog_and_neutral_only_set_race(self):
        self.runner._packet(-36, b"\x00" + self.inventory((0, 3094, [(129, 1), (47, 50)])))
        with patch.dict(self.runner._item_catalog["items"],
                        {3094: {"type": 0, "gender": 0, "name": "Live shirt"}}):
            snapshot = self.runner.snapshot()
            self.assertEqual(snapshot["activation_sets"][0]["pieces"][0]["stat"], 50)
            self.assertEqual(snapshot["bag_details"][0]["name"], "Live shirt")
        self.runner._packet(-36, b"\x00" + self.inventory((0, 12, [(141, 100), (14, 5)])))
        self.runner.gender = 1
        group = self.runner.snapshot()["activation_sets"][0]
        self.assertEqual((group["id"], group["gender"]), (129, 0))

    def test_loot_filter_keeps_activation_sets_stars_and_unknown_options(self):
        for option_id, param in [(i, 1) for i in range(127, 145)] + [
                (210, 1), (212, 1), (218, 1), (251, 1), (255, 1), (259, 1),
                (263, 1), (265, 1), (102, 1), (107, 1), (107, 7), (999, 0)]:
            with self.subTest(option=option_id, param=param):
                self.assertTrue(self.runner._keep_picked_equipment(
                    {"options": [{"id": option_id, "param": param}]}))
        for options in ([], [{"id": 0, "param": 500}],
                        [{"id": 102, "param": 0}, {"id": 107, "param": 0}, {"id": 73, "param": 0}]):
            self.assertFalse(self.runner._keep_picked_equipment({"options": options}))

    def test_new_plain_gear_waits_for_bag_and_pickup_ack_then_throws_exact_slot(self):
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._send.assert_called_once_with(-20, struct.pack(">H", 300))
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, None)))
        self.runner._send.assert_called_once()
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.assert_called_with(-43, bytes([1, 1, 9]))
        self.assertEqual(self.runner.bag_details[2]["options"][1]["id"], 129)
        self.assertEqual(self.runner.bag_details[7]["options"][1]["id"], 265)
        self.runner._packet(-43, bytes([1, 1, 9]) + java_utf("Vứt trang bị?"))
        self.runner._send.assert_called_with(-43, bytes([2, 1, 9]))

    def test_loot_filter_also_handles_ack_before_bag(self):
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.assert_called_once()
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, None)))
        self.runner._send.assert_called_with(-43, bytes([1, 1, 9]))

    def test_picked_songoku_and_starred_gear_are_kept(self):
        initial = self.inventory((2, 21, 129), (7, 21, 265))
        for options in (129, 265, [(107, 3)], [(102, 1)], [(999, 1)]):
            with self.subTest(options=options):
                self.runner._packet(-36, b"\x00" + initial)
                self.runner._send.reset_mock()
                self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
                self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, options)))
                self.runner._packet(-20, struct.pack(">H", 300))
                self.runner._send.assert_called_once_with(-20, struct.pack(">H", 300))
                self.assertIsNone(self.runner._pending_loot)
                self.assertIsNone(self.runner._pending_item_action)

    def test_existing_items_and_unsolicited_bag_updates_are_never_auto_thrown(self):
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None), (7, 21, None)))
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.assert_not_called()

    def test_non_equipment_pickups_do_not_trigger_cleanup(self):
        for item_id in (13, 73, 212, 441, 67, 1470):
            with self.subTest(item_id=item_id):
                self.runner._pick_up_item(ItemMap(300, item_id, 0, 0, -1), time.monotonic())
                self.assertIsNone(self.runner._pending_loot)
        self.assertTrue(all(call.args[0] == -20 for call in self.runner._send.call_args_list))

    def test_missing_wrong_or_expired_pickup_ack_cannot_delete_gear(self):
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, None)))
        self.runner._packet(-21, struct.pack(">H", 300))
        self.runner._packet(-20, struct.pack(">H", 301))
        self.runner._send.assert_called_once()
        self.runner._pending_loot["deadline"] = 0
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.assert_called_once()
        self.assertIsNone(self.runner._pending_loot)

    def test_ambiguous_reordered_same_template_gear_is_kept(self):
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None), (7, 21, 129)))
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._packet(-36, b"\x00" + self.inventory((5, 21, None), (7, 21, 129), (9, 21, None)))
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.assert_called_once()
        self.assertIsNone(self.runner._pending_item_action)

    def test_auto_throw_confirmation_is_cancelled_if_slot_now_contains_songoku(self):
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, None)))
        self.runner._packet(-20, struct.pack(">H", 300))
        self.runner._send.reset_mock()
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, 129)))
        self.runner._packet(-43, bytes([1, 1, 9]) + java_utf("Vứt găng?"))
        self.runner._send.assert_not_called()

    def test_bot_does_not_auto_equip_gear_while_pickup_is_being_filtered(self):
        self.runner._ready = True
        self.runner.hp = self.runner.max_hp = 100
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        with patch.object(self.runner, "_equip_starter_gear", return_value=True) as equip:
            self.runner._tick()
            equip.assert_not_called()
        with self.assertRaisesRegex(ValueError, "Đang kiểm tra"):
            self.runner.item_action("equip", "bag", 21, 2)

    def test_reconnect_cancels_unconfirmed_loot_filter(self):
        self.runner._pick_up_item(ItemMap(300, 21, 0, 0, -1), time.monotonic())
        self.runner._reset_session()
        self.assertIsNone(self.runner._pending_loot)

    def test_filter_button_queues_only_plain_bag_equipment(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner._packet(-36, b"\x00" + self.inventory(
            (2, 21, None), (3, 21, 129), (4, 21, 265), (5, 37, [(107, 3)]),
            (7, 21, None), (8, 13, None), (9, 73, None), (10, 21, [(999, 0)])))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, None)))
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, None)))
        self.assertEqual(self.runner.filter_bag(), 2)
        self.assertTrue(self.runner.snapshot()["filtering"])
        self.runner._send.assert_not_called()
        self.assertEqual(len(self.runner.box_details), 1)
        self.assertEqual(len(self.runner.worn_details), 1)

    def test_full_bag_automatically_queues_existing_filter_rules(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        rows = ((0, 21, None), (1, 21, 129), (2, 21, 265),
                (3, 37, [(107, 3)]), (4, 13, None), (5, 73, None), (6, 21, [(999, 0)]))
        self.runner._packet(-36, b"\x00" + self.inventory(*rows))
        self.runner._tick()
        self.assertTrue(self.runner._filtering)
        self.assertEqual(len(self.runner._filter_queue), 1)
        self.assertIn("Hành trang đầy", self.runner.action)
        self.runner._next_action = 0
        self.runner._tick()
        self.runner._send.assert_called_once_with(-43, bytes([1, 1, 0]))

    def test_full_bag_filter_waits_for_capacity_and_empty_slots(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, None)))
        for capacity in (0, 60):
            self.runner.bag_capacity = capacity
            self.assertFalse(self.runner._auto_filter_full_bag(100))
        self.assertFalse(self.runner._filtering)
        self.runner._send.assert_not_called()

    def test_full_bag_with_only_protected_items_returns_home_without_rescanning(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 129), (1, 37, [(107, 1)])))
        with patch.object(self.runner, "filter_bag", wraps=self.runner.filter_bag) as filter_bag:
            self.assertTrue(self.runner._auto_filter_full_bag(100))
            self.assertFalse(self.runner._auto_filter_full_bag(101))
            self.assertFalse(self.runner._auto_filter_full_bag(131))
            filter_bag.assert_called_once()
        self.runner._send.assert_called_once_with(-15)
        self.assertEqual(self.runner._bag_storage["return_map"], 1)
        self.assertIn("về nhà", self.runner._item_feedback)

    def start_storage_at_box(self, *rows):
        self.runner._ready = True
        self.runner.hp = self.runner.max_hp = 100
        self.runner.map_id = 1
        self.runner._packet(-36, b"\x00" + self.inventory(*rows))
        self.assertTrue(self.runner._auto_filter_full_bag(100))
        self.runner.map_id = 21 + self.runner.gender
        self.runner.npcs = {3: (self.runner.x, self.runner.y)}
        self.runner._store_full_bag_step(101)
        self.runner._send.assert_called_with(33, struct.pack(">h", 3))
        self.runner._send.reset_mock()

    def test_storage_waits_for_fresh_box_and_both_updates_then_uses_sorted_slots(self):
        for first in ("bag", "box"):
            with self.subTest(first=first):
                self.runner._bag_storage = None
                self.runner._full_bag_filter_due = 0
                self.runner._full_bag_filter_state = None
                self.start_storage_at_box((0, 21, 129), (1, 37, [(107, 3)]), (2, 13, None))
                self.runner._store_full_bag_step(102)
                self.runner._send.assert_not_called()
                self.runner._packet(-35, bytes([0, 4]) + struct.pack(">h", -1) * 4)
                self.runner._store_full_bag_step(103)
                self.runner._send.assert_called_once_with(-40, bytes([1, 0]))
                updates = {
                    "bag": (-36, b"\x00" + self.inventory((0, 37, [(107, 3)]), (2, 13, None))),
                    "box": (-35, b"\x00" + self.inventory((3, 21, 129))),
                }
                self.runner._packet(*updates[first])
                self.runner._store_full_bag_step(104)
                self.runner._send.assert_called_once()
                self.runner._packet(*updates["box" if first == "bag" else "bag"])
                self.runner._store_full_bag_step(105)
                self.assertEqual(self.runner._send.call_count, 2)
                self.runner._send.assert_called_with(-40, bytes([1, 0]))
                self.runner._packet(-36, b"\x00" + self.inventory((2, 13, None)))
                self.runner._packet(-35, b"\x00" + self.inventory((0, 37, [(107, 3)]), (3, 21, 129)))
                self.runner._store_full_bag_step(106)
                self.assertEqual(self.runner._bag_storage["phase"], "return")
                with patch.object(self.runner, "_travel_to", return_value=True) as travel:
                    self.runner._store_full_bag_step(107)
                    travel.assert_called_once_with(1, 107)
                self.runner.map_id = 1
                self.runner._store_full_bag_step(108)
                self.assertIsNone(self.runner._bag_storage)
                self.assertEqual(self.runner.bag, {13: 1})

    def test_storage_with_full_box_waits_at_home_and_rechecks_after_delay(self):
        self.start_storage_at_box((0, 21, 129))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 265)))
        self.runner._store_full_bag_step(102)
        self.runner._store_full_bag_step(103)
        self.runner._send.assert_not_called()
        self.assertIn("Rương đã đầy", self.runner.action)
        self.assertEqual(self.runner.map_id, 21)
        self.runner._store_full_bag_step(132)
        self.runner._send.assert_called_once_with(33, struct.pack(">h", 3))
        self.runner._packet(-35, bytes([0, 1]) + struct.pack(">h", -1))
        self.runner._store_full_bag_step(133)
        self.runner._send.assert_called_with(-40, bytes([1, 0]))

    def test_storage_timeout_keeps_pending_identity_and_blocks_item_actions(self):
        self.start_storage_at_box((0, 21, 129))
        self.runner._packet(-35, bytes([0, 1]) + struct.pack(">h", -1))
        self.runner._store_full_bag_step(102)
        self.runner._store_full_bag_step(110)
        self.runner._store_full_bag_step(111)
        self.runner._send.assert_called_once_with(-40, bytes([1, 0]))
        self.assertIn("Chưa xác nhận", self.runner.action)
        with self.assertRaisesRegex(ValueError, "cất rương"):
            self.runner.item_action("throw", "bag", 21, 0)
        self.runner._store_full_bag_step(140)
        self.runner._send.assert_called_with(33, struct.pack(">h", 3))
        # The box response alone cannot authorize another transfer from a stale bag.
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129)))
        self.runner._store_full_bag_step(141)
        self.assertIsNotNone(self.runner._bag_storage["pending"])
        self.assertEqual(sum(call.args[0] == -40 for call in self.runner._send.call_args_list), 1)
        self.runner._packet(-36, bytes([0, 1]) + struct.pack(">h", -1))
        self.runner._store_full_bag_step(142)
        self.assertEqual(self.runner._bag_storage["phase"], "return")
        self.runner._reset_session()
        self.assertIsNone(self.runner._bag_storage)

    def test_weaker_cleanup_takes_over_full_chest_wait_and_returns_to_original_map(self):
        self.start_storage_at_box((0, 21, [(129, 1), (0, 4)]), (1, 21, 265))
        box = b"\x00" + self.inventory((0, 21, 129), (1, 21, [(129, 1), (0, 96)]))
        self.runner._packet(-35, box)
        self.runner._store_full_bag_step(102)
        self.assertIn("Rương đã đầy", self.runner.action)
        self.assertEqual(self.runner.discard_weaker_activation_items(self.weaker_entries()), 2)
        self.assertIsNone(self.runner._bag_storage)
        self.assertEqual(self.runner._activation_cleanup["return_map"], 1)
        self.runner._send.assert_not_called()

        self.cleanup_tick()
        self.runner._send.assert_called_once_with(33, struct.pack(">h", 3))
        self.runner._packet(-35, box)
        with patch.object(self.runner, "_travel_to", side_effect=lambda goal, now: setattr(self.runner, "map_id", goal)):
            self.cleanup_tick()
            self.cleanup_tick()
            self.runner._send.assert_called_with(-43, bytes([1, 1, 0]))
            self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
            self.runner._packet(-36, b"\x00" + self.inventory((1, 21, 265)))
            self.runner._activation_cleanup["due"] = 0
            self.cleanup_tick()
            self.runner.map_id = 21
            self.cleanup_tick()
            self.runner._packet(-35, box)
            self.cleanup_tick()
            self.runner._send.assert_called_with(-40, bytes([0, 0]))
            self.runner._packet(-35, b"\x00" + self.inventory((1, 21, [(129, 1), (0, 96)])))
            self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 129), (1, 21, 265)))
            self.cleanup_tick()
            self.cleanup_tick()
            self.cleanup_tick()
            self.runner._send.assert_called_with(-43, bytes([1, 1, 0]))
            self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt?"))
            self.runner._packet(-36, b"\x00" + self.inventory((1, 21, 265)))
            self.cleanup_tick()
            self.cleanup_tick()
            self.cleanup_tick()
        self.assertFalse(self.runner._discarding)
        self.assertEqual(self.runner.map_id, 1)
        self.assertEqual(self.runner.bag_details[1]["options"][1]["id"], 265)
        self.assertEqual(self.runner.box_details[1]["options"][2]["param"], 96)

    def test_weaker_cleanup_invalid_selection_preserves_storage_wait(self):
        self.start_storage_at_box((0, 21, 129))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, [(129, 1), (0, 96)])))
        self.runner._store_full_bag_step(102)
        storage = self.runner._bag_storage
        entry = {**self.weaker_entries()[0], "token": "stale"}
        with self.assertRaisesRegex(ValueError, "Danh sách đã thay đổi"):
            self.runner.discard_weaker_activation_items([entry])
        self.assertIs(self.runner._bag_storage, storage)
        self.assertFalse(self.runner._discarding)
        self.runner._send.assert_not_called()

    def test_weaker_cleanup_waits_for_both_storage_transfer_updates(self):
        self.start_storage_at_box((0, 21, 129), (1, 21, 265))
        self.runner._packet(-35, b"\x00" + self.inventory((1, 21, [(129, 1), (0, 96)])))
        self.runner._store_full_bag_step(102)
        self.runner._send.assert_called_once_with(-40, bytes([1, 0]))
        entries = self.weaker_entries()
        for box_updated in (False, True):
            with self.subTest(box_updated=box_updated):
                if box_updated:
                    self.runner._packet(-35, b"\x00" + self.inventory(
                        (0, 21, 129), (1, 21, [(129, 1), (0, 96)])))
                with self.assertRaisesRegex(ValueError, "đang xử lý vật phẩm"):
                    self.runner.discard_weaker_activation_items(entries)
                self.assertIsNotNone(self.runner._bag_storage["pending"])
                self.assertFalse(self.runner._discarding)
                self.runner._send.assert_called_once()

    def test_storage_returns_when_box_fills_after_freeing_a_bag_slot(self):
        self.start_storage_at_box((0, 21, 129), (1, 21, 265))
        self.runner._packet(-35, bytes([0, 1]) + struct.pack(">h", -1))
        self.runner._store_full_bag_step(102)
        self.runner._packet(-36, b"\x00" + self.inventory((1, 21, 265)))
        self.runner._packet(-35, b"\x00" + self.inventory((0, 21, 129)))
        self.runner._store_full_bag_step(103)
        self.assertEqual(self.runner._bag_storage["phase"], "return")
        self.runner._send.assert_called_once_with(-40, bytes([1, 0]))

    def test_failed_filter_with_full_bag_falls_back_to_storing_protected_gear(self):
        self.runner._ready = True
        self.runner.hp = self.runner.max_hp = 100
        self.runner.map_id = 1
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, None), (1, 21, 129)))
        self.assertTrue(self.runner._auto_filter_full_bag(100))
        self.runner._filter_bag_step()
        self.runner._pending_item_action["deadline"] = 0
        self.runner._next_action = 0
        self.runner._tick()
        self.assertTrue(self.runner._auto_filter_full_bag(time.monotonic() + 31))
        self.runner._send.assert_called_with(-15)
        self.assertIsNotNone(self.runner._bag_storage)

    def test_storage_walks_to_box_and_is_prioritized_over_farming(self):
        self.start_storage_at_box((0, 21, 129))
        self.runner.npcs = {3: (self.runner.x + 300, self.runner.y)}
        with patch.object(self.runner, "_move_towards") as move:
            self.runner._store_full_bag_step(102)
            move.assert_called_once_with(*self.runner.npcs[3])
        with patch.object(self.runner, "_recover") as recover:
            self.runner._next_action = 0
            self.runner._tick()
            recover.assert_not_called()

    def test_full_bag_filter_defers_while_busy_or_in_house(self):
        self.runner._ready = True
        self.runner.hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, None)))
        self.runner.map_id = 21
        self.assertFalse(self.runner._auto_filter_full_bag(100))
        self.runner.map_id = 1
        for attribute, value in (("_discarding", True), ("_filtering", True),
                                 ("_trade_phase", 1), ("_pending_item_action", {"deadline": 200}),
                                 ("_pending_loot", {"deadline": 200}), ("hp", 0)):
            previous = getattr(self.runner, attribute)
            setattr(self.runner, attribute, value)
            self.assertFalse(self.runner._auto_filter_full_bag(100), attribute)
            setattr(self.runner, attribute, previous)
        self.assertTrue(self.runner._auto_filter_full_bag(100))

    def test_full_bag_filter_timeout_does_not_restart_same_batch(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, None)))
        self.assertTrue(self.runner._auto_filter_full_bag(100))
        self.runner._filter_bag_step()
        self.runner._pending_item_action["deadline"] = 0
        self.runner._next_action = 0
        self.runner._tick()
        self.assertFalse(self.runner._filtering)
        self.assertFalse(self.runner._auto_filter_full_bag(time.monotonic() + 31))
        self.assertEqual(sum(call.args[0] == -43 for call in self.runner._send.call_args_list), 1)
        self.runner._reset_session()
        self.assertIsNone(self.runner._full_bag_filter_state)
        self.assertEqual(self.runner._full_bag_filter_due, 0)

    def test_batch_filter_waits_for_deletion_and_relocates_after_bag_sort(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None), (7, 21, None), (9, 21, 129)))
        self.assertEqual(self.runner.filter_bag(), 2)
        self.runner._tick()
        self.runner._send.assert_called_with(-43, bytes([1, 1, 2]))
        confirmation = bytes([1, 1, 2]) + java_utf("Vứt trang bị?")
        self.runner._packet(-43, confirmation)
        self.runner._packet(-43, confirmation)
        self.assertEqual(self.runner._send.call_count, 2)
        self.runner._next_action = 0
        self.runner._tick()
        self.assertEqual(self.runner._send.call_count, 2)
        # The server sorts the remaining plain glove from slot 7 into slot 0.
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, None), (1, 21, 129)))
        self.runner._next_action = 0
        self.runner._tick()
        self.runner._send.assert_called_with(-43, bytes([1, 1, 0]))
        self.runner._packet(-43, bytes([1, 1, 0]) + java_utf("Vứt trang bị?"))
        self.runner._packet(-36, b"\x00" + self.inventory((0, 21, 129)))
        self.assertFalse(self.runner._filter_bag_step())
        self.assertFalse(self.runner._filtering)
        self.assertEqual(self.runner.bag_details[0]["options"][1]["id"], 129)

    def test_batch_filter_skips_gear_that_changed_to_songoku(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None)))
        self.assertEqual(self.runner.filter_bag(), 1)
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129)))
        self.assertFalse(self.runner._filter_bag_step())
        self.runner._send.assert_not_called()

    def test_filter_button_has_nothing_to_discard_when_all_gear_is_protected(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.assertEqual(self.runner.filter_bag(), 0)
        self.assertFalse(self.runner._filtering)
        self.runner._send.assert_not_called()
        self.runner.map_id = 21
        with self.assertRaisesRegex(ValueError, "ra khỏi nhà"):
            self.runner.filter_bag()

    def test_batch_filter_cancels_remaining_work_on_server_timeout(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner.hp = self.runner.max_hp = 100
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None), (7, 21, None)))
        self.runner.filter_bag()
        self.runner._tick()
        self.runner._pending_item_action["deadline"] = 0
        self.runner._next_action = 0
        with patch.object(self.runner, "_equip_starter_gear", return_value=True):
            self.runner._tick()
        self.assertFalse(self.runner._filtering)
        self.assertFalse(self.runner._filter_queue)
        self.runner._send.assert_called_once_with(-43, bytes([1, 1, 2]))

    def test_filter_items_http_endpoint_starts_batch_without_immediate_deletion(self):
        self.runner._ready = True
        self.runner.map_id = 1
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, None), (7, 21, 129)))
        manager = Mock()
        manager.get.return_value = self.runner
        server = LocalServer(("127.0.0.1", 0), Handler)
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            endpoint = f"http://127.0.0.1:{server.server_port}/api/bots/{self.runner.id}/filter-items"
            with patch.object(app, "MANAGER", manager):
                request = urllib.request.Request(endpoint, data=b"{}",
                                                 headers={"Content-Type": "application/json"})
                with urllib.request.urlopen(request) as response:
                    snapshot = json.load(response)
            self.assertTrue(snapshot["filtering"])
            self.assertEqual(len(self.runner._filter_queue), 1)
            self.runner._send.assert_not_called()
        finally:
            server.shutdown()
            server.server_close()
            worker.join(timeout=2)

    def test_initial_player_box_and_worn_packets_keep_duplicates(self):
        items = self.inventory((2, 21, 129), (7, 21, 265))
        self.runner._packet(-35, b"\x00" + items)
        self.runner._packet(-37, bytes(3) + items)
        for location in ("box_details", "worn_details"):
            self.assertEqual(list(getattr(self.runner, location)), [2, 7])
        player = (bytes([0]) + struct.pack(">iBBH", 123, 0, 0, 64) + java_utf("superkame")
                  + bytes(2) + struct.pack(">q", 3000) + bytes(6)
                  + struct.pack(">qi", 100, 0) + bytes(4) + items + items + items)
        parsed = parse_player(player)
        self.assertEqual(list(parsed["bag_details"]), [2, 7])
        self.assertEqual(list(parsed["worn_details"]), [2, 7])
        self.assertEqual(list(parsed["box_details"]), [2, 7])
        self.assertEqual(parsed["bag_capacity"], items[0])
        self.assertEqual(parsed["box_capacity"], items[0])

    def test_inventory_capacity_includes_trailing_empty_slots(self):
        payload = bytes([40]) + struct.pack(">h", -1) * 40
        self.runner._packet(-36, b"\x00" + payload)
        self.runner._packet(-35, b"\x00" + payload)
        snapshot = self.runner.snapshot()
        self.assertEqual(snapshot["bag_capacity"], 40)
        self.assertEqual(snapshot["box_capacity"], 40)
        self.assertEqual(snapshot["bag_details"], {})
        self.assertEqual(snapshot["box_details"], {})
        self.runner._reset_session()
        self.assertEqual(self.runner.snapshot()["bag_capacity"], 0)

    def test_character_appearance_ignores_other_players(self):
        self.runner.player_id = 123
        self.runner._packet(-90, b"\x01" + struct.pack(">ihhh", 999, 64, 57, 58))
        self.assertIsNone(self.runner.appearance)
        self.runner._packet(-90, b"\x01" + struct.pack(">ihhh", 123, 64, 57, 58))
        self.assertEqual(self.runner.appearance, (64, 57, 58))
        layers = self.runner.snapshot()["character_layers"]
        self.assertEqual(len(layers), 3)
        self.assertTrue(all(layer["icon_id"] > 0 for layer in layers))
        self.runner._reset_session()
        self.assertIsNone(self.runner.appearance)

    def test_equip_and_throw_select_exact_duplicate_slot(self):
        gloves = self.runner.snapshot()["bag_details"]
        self.runner.item_action("equip", "bag", 21, 7, gloves[7]["token"])
        self.runner._send.assert_called_with(-40, bytes([4, 7]))
        self.runner.item_action("throw", "bag", 21, 2, gloves[2]["token"])
        self.runner._send.assert_called_with(-43, bytes([1, 1, 2]))
        self.runner._packet(-43, bytes([1, 1, 2]) + java_utf("Vứt găng?"))
        self.runner._send.assert_called_with(-43, bytes([2, 1, 2]))
        self.assertIn("Set Songoku", self.runner.logs[-1]["message"])

    def test_ambiguous_or_stale_item_request_sends_nothing(self):
        token = self.runner.snapshot()["bag_details"][2]["token"]
        with self.assertRaisesRegex(ValueError, "đúng ô"):
            self.runner.item_action("throw", "bag", 21)
        with self.assertRaisesRegex(ValueError, "đã thay đổi"):
            self.runner.item_action("throw", "bag", 21, 7, token)
        with self.assertRaises(ValueError):
            self.runner.item_action("equip", "bag", 147, 2)
        self.runner._send.assert_not_called()

    def test_http_item_action_uses_slot_and_rejects_stale_set(self):
        manager = Mock()
        manager.get.return_value = self.runner
        server = LocalServer(("127.0.0.1", 0), Handler)
        worker = threading.Thread(target=server.serve_forever, daemon=True)
        worker.start()
        try:
            gloves = self.runner.snapshot()["bag_details"]
            endpoint = f"http://127.0.0.1:{server.server_port}/api/bots/{self.runner.id}/item"
            with patch.object(app, "MANAGER", manager):
                for token, expected in ((gloves[7]["token"], 200), (gloves[2]["token"], 400)):
                    body = json.dumps({"action": "equip", "location": "bag", "item_id": 21,
                                       "slot": 7, "token": token}).encode()
                    request = urllib.request.Request(endpoint, data=body,
                                                     headers={"Content-Type": "application/json"})
                    try:
                        with urllib.request.urlopen(request) as response:
                            self.assertEqual(response.status, expected)
                    except urllib.error.HTTPError as exc:
                        self.assertEqual(exc.code, expected)
                        self.assertIn("đã thay đổi", json.load(exc)["error"])
            self.runner._send.assert_called_once_with(-40, bytes([4, 7]))
        finally:
            server.shutdown()
            server.server_close()
            worker.join(timeout=2)

    def test_confirmation_cannot_throw_another_set_after_slot_changes(self):
        self.runner.item_action("throw", "bag", 21, 2)
        self.runner._send.reset_mock()
        # Another bag packet replaces Songoku with a same-template Champa glove.
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 265)))
        self.runner._packet(-43, bytes([1, 1, 2]) + java_utf("Vứt găng?"))
        self.runner._send.assert_not_called()

    def test_box_transfer_waits_for_exact_new_item_and_equips_only_once(self):
        self.runner._packet(-35, b"\x00" + self.inventory((3, 21, 265)))
        self.runner.item_action("take_equip", "box", 21, 3)
        self.runner._send.assert_called_with(-40, bytes([0, 3]))
        self.runner._send.reset_mock()
        # The pre-existing Champa glove must not be mistaken for the transfer.
        self.runner._packet(-36, b"\x00" + self.inventory((2, 21, 129), (7, 21, 265)))
        self.runner._send.assert_not_called()
        moved = b"\x00" + self.inventory((2, 21, 129), (7, 21, 265), (9, 21, 265))
        self.runner._packet(-36, moved)
        self.runner._send.assert_called_once_with(-40, bytes([4, 9]))
        self.runner._packet(-36, moved)
        self.runner._send.assert_called_once_with(-40, bytes([4, 9]))
        self.assertIsNone(self.runner._pending_item_action)

    def test_transfer_auto_equipped_by_server_does_not_act_on_existing_bag_item(self):
        self.runner._packet(-35, b"\x00" + self.inventory((3, 21, 129)))
        self.runner.item_action("take_throw", "box", 21, 3)
        self.runner._send.reset_mock()
        self.runner._packet(-37, bytes(3) + self.inventory((2, 21, 129)))
        self.runner._packet(-36, b"\x00" + self.inventory((7, 21, 265)))
        self.runner._send.assert_not_called()
        self.assertIsNone(self.runner._pending_item_action)

    def test_bot_waits_during_manual_item_action_and_resumes_after_timeout(self):
        self.runner._ready = True
        self.runner.hp = self.runner.max_hp = 100
        self.runner.item_action("throw", "bag", 21, 2)
        self.runner._send.reset_mock()
        with patch.object(self.runner, "_equip_starter_gear", return_value=True) as equip:
            self.runner._tick()
            equip.assert_not_called()
            self.runner._pending_item_action["deadline"] = 0
            self.runner._next_action = 0
            self.runner._tick()
            equip.assert_called_once()
        self.runner._send.assert_not_called()


class CooperationTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        logs = patch.object(bot, "LOG_DIR", self.root)
        logs.start(); self.addCleanup(logs.stop)
        self.manager = BotManager(ConfigStore(self.root / "team.dat"))
        self.addCleanup(self.manager.close)
        self.sent = {}

    def add_bot(self, task=32, index=0, mode="auto", host="sim"):
        n = len(self.sent) + 1
        runner = self.manager.create(BotConfig("Team", f"team{n}", "fixture", host=host, mode=mode, stat="off"))
        runner.player_id = n + 1000
        runner._ready, runner.status = True, "running"
        runner.hp = runner.max_hp = runner.mp = runner.max_mp = 10000
        runner.gold, runner.power, runner.damage = 100000000, 2000000000, 100
        runner.gender, runner.map_id, runner.zone, runner.x, runner.y = 0, 0, 0, 300, 336
        runner.learned_skill_ids = {0}
        runner.task = dict(task_id=task, index=index, count=0, steps=[
            dict(title="fixture", npc_id=-1, map_id=-1) for _ in range(max(10, index+1))])
        self.sent[runner.id] = []
        runner._send = lambda command, payload=b"": self.sent[runner.id].append((command,payload))
        return runner

    def tick(self, runner, now=100):
        with patch("bot.time.monotonic", return_value=now):
            return runner._cooperate(now)

    def clan(self, members, clan_id=7, days=3, count=None):
        for index, runner in enumerate(members):
            runner.clan_id = clan_id
            runner.clan = dict(id=clan_id, role=0 if index==0 else 2, name="Guild", capacity=10,
                               count=count or len(members), members={b.player_id:dict(
                                   joined=int(time.time()-days*86400), role=0 if i==0 else 2, name=b.config.name)
                                   for i,b in enumerate(members)})

    def test_old_farming_bot_invites_new_quest_bot_without_new_clan_creation(self):
        old = self.add_bot(mode="farm"); new = self.add_bot(12)
        self.clan([old])
        self.tick(old)
        self.assertEqual(self.sent[old.id], [(-57,b"\x00"+struct.pack(">i",new.player_id))])
        self.tick(new)
        new._packet(-57,java_utf("Invite")+struct.pack(">i",7))
        self.assertEqual(self.sent[new.id], [(-57,b"\x01"+struct.pack(">i",7))])
        self.assertEqual(old.config.mode,"farm")

    def test_old_bot_without_a_clan_can_create_one_to_help_new_bot(self):
        old = self.add_bot(mode="farm"); new = self.add_bot(12)
        old._clan_flags = [dict(id=1, gold=1000000, gems=-1)]
        self.tick(old)
        self.assertEqual(self.sent[old.id][0][0], -46)
        self.assertEqual(self.sent[old.id][0][1][:2], b"\x02\x01")
        self.tick(new)
        self.assertEqual(self.sent[new.id], [])

    def test_clan_mob_helpers_rally_to_the_same_zone_before_combat(self):
        main = self.add_bot(13); helper = self.add_bot(mode="farm")
        main.task["steps"][0]["title"] = "Tiêu diệt Heo rừng"
        self.clan([main, helper])
        goal = main._best_quest_map(main._match_quest_mobs("Tiêu diệt Heo rừng"))
        main.map_id = helper.map_id = goal
        main.zone, helper.zone = 3, 1
        self.assertTrue(self.tick(helper))
        self.assertEqual(self.sent[helper.id], [(21,b"\x03")])
        helper.zone = 3
        self.assertFalse(self.tick(helper,101))
        self.assertEqual(helper._quest_target_templates, main._match_quest_mobs("Tiêu diệt Heo rừng"))

    def test_late_new_bot_joins_existing_busy_party_instead_of_creating_separate_clan(self):
        leader=self.add_bot(mode="farm");main=self.add_bot(13)
        main.task["steps"][0]["title"]="Tiêu diệt Heo rừng"
        self.clan([leader,main]);self.tick(main)
        late=self.add_bot(12)
        self.tick(leader,101)
        self.assertEqual(leader._coop_order["kind"],"clan")
        self.assertEqual(self.sent[leader.id][-1],(-57,b"\x00"+struct.pack(">i",late.player_id)))
        self.tick(late,101)
        self.assertFalse(any(c==-46 for c,_ in self.sent[late.id]))

    def test_managed_pvp_helper_accepts_after_passing_quest_and_never_attacks_winner(self):
        main = self.add_bot(16); helper = self.add_bot(mode="farm")
        self.tick(main); self.tick(helper)
        self.assertEqual(self.sent[main.id], [(-59,struct.pack(">BBi",0,0,helper.player_id))])
        with patch("bot.time.monotonic", return_value=100):
            helper._packet(-59,bytes([3])+struct.pack(">ii",main.player_id,1000000))
        self.assertEqual(self.sent[helper.id][-1],(-59,struct.pack(">BBi",1,0,main.player_id)))
        helper._pvp_ready = True
        helper._actors[main.player_id] = dict(id=main.player_id,hp=100,pk=3,x=300,y=336,name="Main")
        self.tick(helper,101)
        self.assertFalse(any(c==-60 for c,_ in self.sent[helper.id]))

    def test_managed_pvp_can_repeat_with_same_partner_and_then_reverse_roles(self):
        first = self.add_bot(16); second = self.add_bot(16)
        self.tick(first); self.tick(second)
        first._packet(43,struct.pack(">h",1))
        self.assertIn(second.player_id,first._pvp_won)
        self.tick(first,116)
        self.assertEqual(self.sent[first.id][-1],(-59,struct.pack(">BBi",0,0,second.player_id)))
        first.task["index"] = 1
        self.tick(second,117)
        self.assertEqual(second._coop_order["leader"],second.id)
        self.assertEqual(second._coop_order["opponent"],first.player_id)

    def test_early_quest_farming_bot_can_accept_and_support_pvp(self):
        main = self.add_bot(16); helper = self.add_bot(0, mode="farm")
        self.tick(main); self.tick(helper)
        self.assertEqual(main._coop_order["opponent"], helper.player_id)
        self.assertEqual(self.sent[main.id], [(-59,struct.pack(">BBi",0,0,helper.player_id))])
        with patch("bot.time.monotonic", return_value=100):
            helper._packet(-59,bytes([3])+struct.pack(">ii",main.player_id,1000000))
        self.assertEqual(self.sent[helper.id][-1],(-59,struct.pack(">BBi",1,0,main.player_id)))
        self.assertEqual(helper.config.mode,"farm")

    def test_early_quest_farming_bot_can_fund_the_minimum_pvp_wager(self):
        main = self.add_bot(16); helper = self.add_bot(0, mode="farm")
        helper.gold = 0
        self.assertFalse(self.tick(helper))
        self.assertEqual(helper._coop_order["kind"], "fund")
        helper.gold = 1000000
        self.tick(helper,101)
        self.assertEqual(helper._coop_order["kind"], "pvp")

    def test_pvp_activation_error_from_admin_announcement_is_visible_in_logs(self):
        main = self.add_bot(16)
        notice = "VUI LÒNG KÍCH HOẠT TÀI KHOẢN ĐỂ MỞ KHÓA TÍNH NĂNG THÁCH ĐẤU"
        main._packet(-70,struct.pack(">h",1139)+java_utf(notice)+b"\x00")
        self.assertIn("Server: " + notice, [line["message"] for line in main.logs])

    def test_pvp_activation_error_releases_helper_and_retries_after_a_delay(self):
        main = self.add_bot(16); helper = self.add_bot(mode="farm")
        self.tick(main); self.tick(helper)
        notice = "VUI LÒNG KÍCH HOẠT TÀI KHOẢN ĐỂ MỞ KHÓA TÍNH NĂNG THÁCH ĐẤU"
        with patch("bot.time.monotonic", return_value=100):
            main._packet(-70,struct.pack(">h",1139)+java_utf(notice)+b"\x00")
        self.tick(main,101)
        self.assertEqual(main._coop_order["kind"],"wait")
        self.assertIn("chưa kích hoạt",main.action)
        self.assertIsNone(self.manager._cooperation.order_for(helper,101))
        self.tick(main,161)
        self.assertEqual(main._coop_order["kind"],"pvp")

    def test_paid_active_pvp_keeps_its_partner_when_gold_drops_below_the_next_wager(self):
        main=self.add_bot(16);helper=self.add_bot()
        self.tick(main)
        main._pvp_ready=helper._pvp_ready=True
        main.gold=helper.gold=0
        third=self.add_bot();third.hp=1
        self.tick(main,101)
        self.assertEqual(main._coop_order["kind"],"pvp")
        self.assertEqual(main._coop_order["opponent"],helper.player_id)

    def test_pvp_partner_is_stable_while_another_weak_bot_comes_online(self):
        main=self.add_bot(16);helper=self.add_bot()
        self.tick(main)
        third=self.add_bot();third.hp=1
        self.tick(main,101)
        self.assertEqual(main._coop_order["opponent"],helper.player_id)

    def test_new_clan_request_waits_for_active_match_instead_of_interrupting_it(self):
        main=self.add_bot(16);helper=self.add_bot()
        self.clan([main,helper]);self.tick(main)
        main._pvp_ready=helper._pvp_ready=True
        late=self.add_bot(12)
        self.tick(late,101)
        self.assertEqual(late._coop_order["kind"],"wait")
        self.assertEqual(self.sent[late.id],[])
        self.assertEqual(self.manager._cooperation.order_for(main,101)["kind"],"pvp")
        main._pvp_ready=helper._pvp_ready=False
        self.tick(main,102)
        self.assertEqual(main._coop_order["kind"],"clan")
        self.assertEqual(self.sent[main.id][-1],(-57,b"\x00"+struct.pack(">i",late.player_id)))

    def test_external_invites_and_other_servers_are_not_cooperation_partners(self):
        main = self.add_bot(16); other = self.add_bot(host="other")
        self.tick(main)
        with patch("bot.time.monotonic",return_value=100):
            main._packet(-59,bytes([3])+struct.pack(">ii",other.player_id,1000000))
        main._packet(-57,java_utf("Unknown")+struct.pack(">i",123))
        self.assertEqual(self.sent[main.id],[])
        self.assertEqual(main._coop_order["kind"],"wait")

    def test_stopped_partner_is_released_immediately(self):
        main = self.add_bot(16); helper = self.add_bot()
        self.tick(main);helper.stop()
        self.sent[main.id].clear()
        self.tick(main,100.1)
        self.assertEqual(main._coop_order["kind"],"wait")
        self.assertEqual(self.sent[main.id],[])

    def test_underfunded_old_helper_farms_while_requester_waits(self):
        main = self.add_bot(16); helper = self.add_bot()
        helper.gold = 0
        self.assertFalse(self.tick(helper))
        self.assertTrue(self.tick(main))
        self.assertEqual(main._coop_order["kind"],"fund")

    def test_helpers_return_to_original_map_after_objective_finishes(self):
        main = self.add_bot(16); helper = self.add_bot(mode="farm")
        self.tick(helper)
        helper.map_id = 7;main.task["index"] = 1
        helper._travel_to = Mock(return_value=True)
        self.tick(helper,101)
        helper._travel_to.assert_called_once_with(0,101)
        self.assertEqual(helper.config.mode,"farm")

    def test_tournament_needs_four_bots_and_helpers_register_even_after_quest(self):
        main = self.add_bot(18,1)
        self.tick(main);self.assertEqual(main._coop_order["kind"],"wait")
        helpers = [self.add_bot() for _ in range(3)]
        helper = helpers[0]
        self.tick(helper,101)
        self.assertEqual(helper._coop_order["kind"],"tournament")
        helper._packet(32,struct.pack(">h",23)+java_utf("Register")+b"\x02"+java_utf("Thông tin")+java_utf("Đăng kí"))
        self.assertEqual(self.sent[helper.id][-1],(32,struct.pack(">hb",23,1)))

    def test_closed_tournament_releases_helpers_for_other_objectives(self):
        main=self.add_bot(18,1);helpers=[self.add_bot() for _ in range(3)]
        self.tick(main)
        with patch("bot.time.monotonic",return_value=100):
            main._packet(32,struct.pack(">h",23)+java_utf("Đã hết hạn đăng ký")+b"\x01"+java_utf("Đóng"))
        self.tick(main,101)
        self.assertEqual(main._coop_order["kind"],"wait")
        self.assertIsNone(self.manager._cooperation.order_for(helpers[0],101))

    def test_dungeon_keeps_all_eligible_requesters_together_for_shared_victory(self):
        members=[self.add_bot(19,1) for _ in range(4)]
        self.clan(members,count=5)
        self.tick(members[0])
        self.assertEqual(set(members[0]._coop_order["members"]),{b.player_id for b in members})

    def test_dungeon_waits_for_membership_age_without_diverting_helpers(self):
        main = self.add_bot(19,1);helpers=[self.add_bot() for _ in range(2)]
        self.clan([main,*helpers],days=1,count=5)
        self.tick(main)
        self.assertEqual(main._coop_order["kind"],"wait")
        self.assertIsNone(self.manager._cooperation.order_for(helpers[0],100))
        self.clan([main,*helpers],days=3,count=5)
        self.tick(main,101)
        self.assertEqual(main._coop_order["kind"],"dungeon")
        self.tick(helpers[0],101)
        self.assertEqual(helpers[0]._travel_task_id(),19)

    def test_clan_packet_parses_roles_and_membership_age_on_old_and_current_versions(self):
        for icons in (False,True):
            joined=int(time.time()-3*86400)
            data=struct.pack(">i",7)+java_utf("Guild")+java_utf("")+b"\x00"+java_utf("100")+java_utf("Leader")
            data+=bytes([1,10,0])+struct.pack(">iB",0,1)+struct.pack(">ih",1001,0)
            if icons:data+=b"\x00\x00"
            data+=struct.pack(">hh",0,0)+java_utf("Leader")+b"\x00"+java_utf("100")+bytes(16)+struct.pack(">i",joined)
            clan=bot.parse_clan(data)
            self.assertEqual(clan["role"],0)
            self.assertEqual(clan["members"][1001]["joined"],joined)


class CombatTests(unittest.TestCase):
    def test_preview_reads_live_mount_frame_counts_once_per_server(self):
        with patch.dict(self.runner._item_catalog, {"named": {}, "items": {3093:{"type":24, "part":44}}}):
            self.runner.worn_details = {9:{"id":3093}}
            first = self.runner.preview()
            self.assertEqual(first["named"]["mount_44_0"], 0)
            self.assertEqual([command for command, _ in self.sent], [66, 66])
            self.runner._packet(66, java_utf("mount_44_0") + bytes([4]))
            second = self.runner.preview()
            self.assertEqual(second["named"]["mount_44_0"], 4)
            self.assertEqual(len(self.sent), 2)

    def test_preview_tracks_companions_pet_follow_back_and_map_reset(self):
        self.runner.player_id = 50
        actor_id = 50 - 1000000
        actor = (struct.pack(">iiBBBBBh", actor_id, -1, 1, 0, 0, 0, 0, 64) + java_utf("# ")
                 + struct.pack(">iihhBBhh", 100, 100, 57, 58, 255, 1, 80, 100))
        self.runner._packet(-5, actor)
        self.runner._packet(-7, struct.pack(">ihh", actor_id, 90, 100))
        pet = struct.pack(">iBhBB", 50, 1, 1000, 1, 3) + bytes([0, 1, 2]) + struct.pack(">hh", 32, 32)
        self.runner._packet(31, pet)
        self.runner._packet(-64, struct.pack(">iB", 50, 125))
        self.assertIn((-63, bytes([125])), self.sent)
        self.runner._packet(-63, bytes([125, 2]) + struct.pack(">hh", 100, 101))
        scene = self.runner.preview()
        self.assertTrue(scene["actors"][0]["companion"])
        self.assertEqual(scene["actors"][0]["x"], 90)
        self.assertEqual(len(scene["actors"][0]["parts"]), 3)
        self.assertEqual(scene["pet_follow"]["frames"], [0, 1, 2])
        self.assertEqual(scene["back_frames"], [100, 101])
        self.runner._packet(-24, map_payload())
        self.assertEqual(self.runner.preview()["actors"], [])
        self.runner._reset_session()
        self.assertIsNone(self.runner.preview()["pet_follow"])
        self.assertEqual(self.runner.preview()["back"], 255)

    def test_animation_catalog_reuses_client_pose_skill_and_collision_tables(self):
        from routes import preview_animations
        data = preview_animations()
        self.assertEqual(len(data["poses"]), 33)
        self.assertNotEqual(data["poses"][0], data["poses"][3])
        self.assertTrue(data["skills"][0][0])
        self.assertTrue(data["effects"])
        self.assertTrue(data["collision"][1])
        self.assertEqual(data["named"]["mount_11_0"], 12)
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 200, 200, 5, 0)}
        self.tick(100)
        attack = self.runner.preview()["attack"]
        self.assertEqual(attack["skill"], 0)
        self.assertEqual(attack["target"], 0)
        self.assertEqual(attack["age"], 0)

    def test_preview_tracks_live_combat_without_credentials_or_logs(self):
        self.runner._packet(-24, map_payload()[:2] + bytes([3]) + map_payload()[3:])
        self.assertEqual(self.runner.preview()["tile_set"], 3)
        self.runner._focused_mob = 0
        self.runner.items[12] = ItemMap(12, 13, 120, 200, self.runner.player_id)
        scene = self.runner.preview()
        self.assertEqual(scene["target"], 0)
        self.assertEqual(scene["mobs"][0]["hp"], 100)
        self.assertEqual(scene["items"][0]["map_id"], 12)
        self.assertNotIn("password", scene)
        self.assertNotIn("logs", scene)
        self.runner._packet(-9, struct.pack(">Bi", 0, 25))
        self.assertEqual(self.runner.preview()["mobs"][0]["hp"], 25)
        self.assertEqual(scene["mobs"][0]["hp"], 100)  # Previous frame stays immutable.
        self.runner._packet(-12, bytes(7))
        self.assertIsNone(self.runner.preview()["target"])
        self.assertEqual(self.runner.preview()["mobs"][0]["hp"], 0)
        self.runner._packet(-13, struct.pack(">BBBi", 0, 1, 0, 100))
        self.assertEqual(self.runner.preview()["mobs"][0]["hp"], 100)
        self.runner._reset_session()
        self.assertEqual(self.runner.preview()["map_id"], -1)
        self.assertEqual(self.runner.preview()["mobs"], [])

    def test_preview_api_and_local_map_assets(self):
        server = LocalServer(("127.0.0.1", 0), Handler)
        self.addCleanup(server.server_close)
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        self.addCleanup(server.shutdown)
        manager = Mock()
        manager.get.return_value = self.runner
        url = f"http://127.0.0.1:{server.server_port}"
        with patch.object(app, "MANAGER", manager):
            with urllib.request.urlopen(url + "/api/bots/test/preview") as response:
                self.assertEqual(json.load(response)["id"], self.runner.id)
            with urllib.request.urlopen(url + "/assets/map/1") as response:
                terrain = json.load(response)
                self.assertEqual(len(terrain["tiles"]), terrain["width"] * terrain["height"])
            for asset in ("/assets/tile/1/1.png", "/assets/monster/1.png", "/assets/monster/1.json", "/app.js",
                          "/api/preview/animations", "/assets/named/mount_11_0.png", "/assets/background/b00.png"):
                with urllib.request.urlopen(url + asset) as response:
                    self.assertEqual(response.status, 200)
            for asset in ("/assets/map/999999", "/assets/monster/..%2Fapp.py"):
                with self.assertRaises(urllib.error.HTTPError) as error:
                    urllib.request.urlopen(url + asset)
                self.assertEqual(error.exception.code, 404)

    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        log_patch = patch.object(bot, "LOG_DIR", Path(directory.name))
        log_patch.start()
        self.addCleanup(log_patch.stop)
        self.runner = BotRunner(BotConfig("Farm", "testuser", "testpass",
                                          mode="farm", stat="off", farm_map=1))
        self.addCleanup(self.runner.close)
        self.runner._ready = True
        self.runner.status = "running"
        self.runner.map_id = 1
        self.runner.x = self.runner.y = 100
        self.runner.hp = self.runner.max_hp = 100
        self.runner.mp = self.runner.max_mp = 100
        self.runner.power, self.runner.damage = 3000, 10
        self.runner.learned_skill_ids = {0}
        self.sent = []
        self.runner._send = lambda command, payload=b"": self.sent.append((command, payload))
        clock_patch = patch.object(bot.time, "monotonic", return_value=100)
        self.clock = clock_patch.start()
        self.addCleanup(clock_patch.stop)

    def tick(self, now):
        self.clock.return_value = now
        self.runner._tick()

    def test_approaches_and_attacks_nearest_suitable_mob_in_one_tick(self):
        self.runner.mobs = {
            0: Mob(0, 1, 2, 500, 100, 200, 200, 5, 0),
            1: Mob(1, 1, 1, 200, 180, 200, 200, 5, 0),
            2: Mob(2, 1, 1, 100, 100, 0, 200, 0, 0),
            3: Mob(3, 1, 1, 100, 100, 200, 200, 5, 1),
            4: Mob(4, 1, 1, 100, 100, 5000, 5000, 5, 0),
        }
        self.tick(100)
        self.assertEqual(self.runner.preview()["attack_seq"], 1)
        self.assertEqual(self.sent, [(-7, b"\x00" + struct.pack(">hh", 200, 180)),
                                     (34, struct.pack(">h", 0)), (54, b"\x01")])
        # A newly closer mob must not steal focus during a fight.
        self.runner.mobs[0].x, self.runner.mobs[0].y = 200, 180
        self.tick(100.6)
        self.assertEqual(self.sent[-1], (54, b"\x01"))

    def test_skill_cooldown_survives_target_death(self):
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 200, 200, 5, 0),
                            1: Mob(1, 1, 1, 150, 100, 200, 200, 5, 0)}
        self.tick(100)
        self.runner._packet(-12, b"\x00" + bytes(6))
        self.tick(100.13)
        self.assertEqual((self.runner.x, self.runner.y), (150, 100))
        self.assertEqual([p for c, p in self.sent if c == 54], [b"\x00"])
        self.tick(100.53)
        self.assertEqual([p for c, p in self.sent if c == 54], [b"\x00", b"\x01"])

    def test_melee_training_uses_learned_lien_hoan_and_ready_basic(self):
        self.runner.gender = 1
        self.runner.learned_skill_ids = {14, 107}
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 200, 200, 5, 0)}
        self.tick(100)
        self.assertEqual(self.sent[:2], [(34, struct.pack(">h", 17)), (54, b"\x00")])
        self.tick(100.13)
        self.assertEqual(self.sent[-2:], [(34, struct.pack(">h", 2)), (54, b"\x00")])
        self.tick(100.26)
        self.assertEqual(len([c for c, _ in self.sent if c == 54]), 2)

    def test_ai_keeps_usable_selected_skill_and_falls_back_when_ki_is_low(self):
        self.runner.config.mode = "ai"
        self.runner.learned_skill_ids = {0, 7}
        self.runner._ai_selected_skill = 1
        self.assertEqual(self.runner._farm_skill(100)["template_id"], 1)
        self.runner.mp = 10
        self.assertEqual(self.runner._farm_skill(100)["template_id"], 0)
        self.runner.mp = 0
        self.assertIsNone(self.runner._farm_skill(100))

    def test_far_loot_waits_for_kill_and_pending_pickup_does_not_block_attacks(self):
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 200, 200, 5, 0)}
        self.tick(100)
        self.runner.items = {7: ItemMap(7, 100, 900, 100, -1),
                             8: ItemMap(8, 100, 100, 100, -1),
                             9: ItemMap(9, 100, 100, 100, 999)}
        self.tick(100.13)
        self.assertEqual(self.sent[-1], (-20, struct.pack(">H", 8)))
        self.tick(100.6)
        self.assertEqual(self.sent[-1], (54, b"\x00"))
        self.assertEqual(len([c for c, _ in self.sent if c == -20]), 1)
        self.runner._packet(-21, struct.pack(">H", 8))
        self.runner._packet(-12, b"\x00" + bytes(6))
        self.tick(100.73)
        self.assertEqual(self.sent[-1][0], -7)
        self.assertGreater(self.runner.x, 100)

    def test_quest_drop_still_interrupts_fighting_and_filters_other_mobs(self):
        self.runner.config.mode = "auto"
        self.runner.task = {"task_id": 2, "index": 0, "steps": [
            {"map_id": -1, "npc_id": -1, "title": "Tìm đùi gà"}]}
        self.runner.mobs = {0: Mob(0, 99, 1, 100, 100, 200, 200, 5, 0),
                            1: Mob(1, 1, 1, 200, 100, 200, 200, 5, 0)}
        self.tick(100)
        self.assertEqual(self.sent[-1], (54, b"\x01"))
        self.runner.items = {7: ItemMap(7, 73, 900, 100, -1)}
        self.tick(100.13)
        self.assertEqual(self.sent[-1][0], -7)
        self.assertIn("Đi nhặt", self.runner.action)

    def test_unchanged_hp_repositions_and_selects_basic_skill(self):
        self.runner.config.mode = "ai"
        self.runner.learned_skill_ids = {0, 7}
        self.runner._ai_selected_skill = 1
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 200, 200, 5, 0)}
        with patch.object(self.runner, "_ai_tick", return_value=False):
            self.tick(100)
            self.tick(102.1)
        self.assertEqual(self.sent[-3:], [(-7, b"\x00" + struct.pack(">hh", 100, 100)),
                                         (34, struct.pack(">h", 0)), (54, b"\x00")])

    def test_respawn_restores_attackable_status_and_health(self):
        self.runner.mobs = {0: Mob(0, 1, 1, 100, 100, 0, 200, 0, 0)}
        self.tick(100)
        self.assertEqual(self.sent, [])
        self.runner._packet(-13, struct.pack(">BBBi", 0, 1, 0, 250))
        self.tick(100.81)
        self.assertEqual((self.runner.mobs[0].status, self.runner.mobs[0].max_hp), (5, 250))
        self.assertEqual(self.sent[-1], (54, b"\x00"))


    def task_at(self, task_id, index):
        self.runner.task = dict(task_id=task_id, index=index, steps=[
            dict(map_id=-1, npc_id=-1, title="fixture") for _ in range(index + 1)])

    def test_other_players_revival_does_not_overwrite_own_health(self):
        self.runner.player_id = 1234
        self.runner._actors[2000] = dict(hp=0)
        self.runner._subcommand(bytes([15]) + struct.pack(">iii", 2000, 1, 1))
        self.assertEqual((self.runner.hp, self.runner.mp), (100, 100))
        self.assertEqual(self.runner._actors[2000]["hp"], 1)
        self.runner._subcommand(bytes([15]) + struct.pack(">iii", 1234, 70, 80))
        self.assertEqual((self.runner.hp, self.runner.mp), (70, 80))

    def test_clan_creation_uses_gold_flag_with_negative_gem_sentinel_and_waits(self):
        self.task_at(12, 0)
        self.runner.gold = 2000000
        self.runner._clan_flags = [dict(id=3, gold=1000000, gems=-1), dict(id=4, gold=-1, gems=20)]
        self.runner._quest(100)
        self.assertEqual(self.sent[0][0], -46)
        self.assertEqual(self.sent[0][1][:2], bytes([2, 3]))
        self.runner._quest(101)
        self.assertEqual(len(self.sent), 1)

    def test_pvp_invites_before_attacking_and_requires_both_fighters_ready(self):
        self.task_at(16, 0)
        self.runner.gold = 2000000
        self.runner._actors[2000] = dict(id=2000, name="Partner", hp=100, x=100, y=100, pk=0)
        self.runner._quest(100)
        self.assertEqual(self.sent, [(-59, struct.pack(">BBi", 0, 0, 2000))])
        self.runner._pvp_ready = True
        self.runner._quest(101)
        self.assertFalse(any(command == -60 for command, _ in self.sent))
        self.runner._actors[2000]["pk"] = 3
        self.runner._quest(102)
        self.assertEqual(self.sent[-1], (-60, struct.pack(">i", 2000)))

    def test_future_transport_sends_ack_only_after_countdown(self):
        self.runner._packet(-105, struct.pack(">hb", 3, 0))
        self.runner._ready = False
        self.tick(102)
        self.assertFalse(any(command == -105 for command, _ in self.sent))
        self.runner._ready = True
        self.tick(103)
        self.assertEqual(self.sent[0], (-105, b""))

    def test_time_ring_uses_current_bag_slot_with_retry_cooldown(self):
        self.task_at(31, 1)
        self.runner.bag_slots[992] = 7
        self.runner._quest(100)
        self.runner._quest(101)
        self.assertEqual(self.sent, [(-43, bytes([0, 1, 7]))])

    def test_mabu_menu_does_not_leave_before_current_floor_objective_is_done(self):
        self.runner.map_id = 114
        self.task_at(30, 1)
        self.runner._mabu_points = 20
        payload = struct.pack(">h", 5) + java_utf("Downstairs") + bytes([1]) + java_utf("Ok")
        self.runner._packet(32, payload)
        self.assertEqual(self.sent, [])
        self.task_at(30, 2)
        self.runner._packet(32, payload)
        self.assertEqual(self.sent, [(32, struct.pack(">hb", 5, 0))])

    def test_dungeon_clears_shielding_mobs_before_attacking_boss(self):
        self.task_at(19, 1)
        self.runner.map_id = 59
        self.runner.mobs = {0: Mob(0, 20, 1, 100, 100, 100, 100, 5, 0)}
        self.runner._actors[-10003] = dict(id=-10003, name="Trung uý Trắng", hp=100, x=100, y=100)
        self.assertFalse(self.runner._quest(100))
        self.assertEqual(self.runner._quest_target_templates, {20})
        self.assertEqual(self.sent, [])

    def test_transport_routes_keep_locked_content_out_of_early_quests(self):
        early = bot.MOVEMENT.plan(27, 92, task_id=8)
        self.assertIsNone(early)
        self.assertIsNotNone(bot.MOVEMENT.plan(27, 92, task_id=24))
        self.assertIsNone(bot.MOVEMENT.plan(52, 120, task_id=8))
        self.assertIsNotNone(bot.MOVEMENT.plan(52, 120, task_id=30))

    def test_mabu_hypnosis_waits_for_server_to_restore_osin_flag(self):
        self.task_at(30, 1)
        self.runner.player_id = 1234
        self.runner.map_id = 114
        self.runner._packet(-103, struct.pack(">BiB", 1, 1234, 10))
        self.assertTrue(self.runner._quest(100))
        self.assertEqual(self.sent, [])
        self.assertIn("thôi miên", self.runner.action)
        self.runner._packet(-103, struct.pack(">BiB", 1, 1234, 9))
        self.assertEqual(self.runner._flag, 9)

    def test_mabu_energy_fight_selects_opposing_faction_instead_of_goku_ally(self):
        self.task_at(30, 6)
        self.runner.map_id = 119
        self.runner._flag = 9
        self.runner._actors = {
            -100072: dict(id=-100072, name="Goku", hp=100, x=100, y=100, pk=0, flag=9),
            -100073: dict(id=-100073, name="Calich", hp=100, x=100, y=100, pk=0, flag=10),
        }
        self.assertTrue(self.runner._quest(100))
        self.assertEqual(self.sent[-1], (-60, struct.pack(">i", -100073)))

    def test_time_ring_countdown_is_server_driven_without_future_ack(self):
        self.runner._packet(-105, struct.pack(">hb", 6, -1))
        self.assertEqual(self.runner._transport_ack_due, 0)

    def test_real_actor_minus_one_marker_is_not_a_pet_and_trailing_flag_is_read(self):
        payload = (struct.pack(">iiBBBBBh", -100067, -1, 0, 0, 3, 0, 0, 0) + java_utf("Drabula")
                   + struct.pack(">iihhBBhh", 100, 100, 0, 0, 0, 255, 100, 100)
                   + bytes(9) + bytes([10]))
        self.runner._packet(-5, payload)
        actor = self.runner._actors[-100067]
        self.assertFalse(actor.get("pet", False))
        self.assertEqual((actor["pk"], actor["flag"]), (3, 10))

    def test_completed_instance_returns_home_before_travel_to_next_quest(self):
        self.task_at(31, 0)
        self.runner.map_id = 120
        self.runner._travel_to(92, 100)
        self.runner._travel_to(92, 101)
        self.assertEqual(self.sent, [(-15, b"")])


if __name__ == "__main__":
    unittest.main()
