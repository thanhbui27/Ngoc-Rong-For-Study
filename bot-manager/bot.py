"""Headless game clients managed by the local dashboard."""

from __future__ import annotations

import logging
import hashlib
import re
import socket
import struct
import threading
import time
import uuid
from collections import Counter, deque
from concurrent.futures import Future
from dataclasses import asdict, dataclass, field
from logging.handlers import RotatingFileHandler
from pathlib import Path

from protocol import ItemMap, Reader, Wire, java_utf, parse_actor, parse_clan, parse_item_update, parse_map, parse_part_update, parse_player, parse_shop, parse_stats, parse_task, read_items
from movement import MovementUtility
from routes import Routes
from storage import ConfigStore
from ai.chatgpt_model import CHATGPT_MODEL, EXECUTOR as CHATGPT_EXECUTOR
from ai import memory as ai_memory

LOG_DIR = Path(__file__).resolve().parent / "logs"
ROUTES = Routes()
MOVEMENT = MovementUtility(ROUTES)
ITEM_CATALOGS: dict[tuple[str, int], dict] = {}
ITEM_CATALOG_LOCK = threading.Lock()
EQUIPPABLE_TYPES = frozenset((0, 1, 2, 3, 4, 5, 11, 17, 18, 21, 23, 24, 32, 35, 39, 72))
PEA_ITEMS = (13, 60, 61, 62, 63, 64, 65, 352, 523, 595)
GREEN_GRAPE_ID = 212
DEATH_LOOP_WINDOW = 600
DEATH_LOOP_LIMIT = 3
STARTER_GEAR = ((21, 6, 0, 27, 12), (22, 7, 1, 28, 12),
                (23, 8, 2, 29, 12))  # Gloves, pants, shirt, shoes, radar.
PLANET_VILLAGE_MAPS = (0, 7, 14)  # Earth, Namek, Xayda
PLANET_SHOP_NPCS = (7, 8, 9)  # Bunma, Dende, Appule
DRAGON_BALL_7_STAR_ID = 20
MOTHER_LIZARD_TEMPLATE_ID = 10
MOTHER_LIZARD_MAP_ID = 4  # Rừng Xương, Trái Đất
# Verified against Server/services/MobService.dropItemTask(): these are the
# mobs that actually produce quest drops, paired with the race-specific maps.
QUEST_ITEM_HUNT_RULES = {
    (2, 0): {"maps": (1, 8, 15), "mobs": (1, 2, 3), "item": 73, "name": "đùi gà"},
    (8, 1): {"maps": (MOTHER_LIZARD_MAP_ID,) * 3,
             "mobs": (MOTHER_LIZARD_TEMPLATE_ID,) * 3, "item": DRAGON_BALL_7_STAR_ID,
             "name": "Ngọc Rồng 7 sao"},
    (14, 1): {"maps": (5, 13, 20), "mobs": (13, 14, 15), "item": 85,
              "name": "Truyện Doremon tập 2"},
    (29, 1): {"maps": (92, 92, 92), "mobs": (58, 58, 58), "item": 380,
              "name": "Capsule kì bí"},
    (31, 7): {"maps": (161, 161, 161), "mobs": (80, 80, 80), "item": 993,
              "name": "Giỏ thức ăn cho Bardock"},
}
XAYDA_ENERGY_SKILL_IDS = frozenset(range(56, 63))
SKILL_BOOK_BASES = {66: 0, 79: 2, 87: 4, 94: 1, 101: 3,
                    108: 5, 115: 6, 122: 7, 129: 8}
HOME_NPC_IDS = (0, 2, 1)  # Gohan, Moori, Paragus
QUEST_HOME_REPORTS = frozenset(((3, 2), (8, 2), (10, 3), (11, 1), (24, 0)))
QUEST_MENTOR_REPORTS = frozenset(((11, 0), (12, 1), (13, 3), (14, 2), (15, 4),
                                  (16, 1), (17, 4), (18, 2), (19, 2), (20, 6),
                                  (21, 3), (22, 4), (23, 3)))
QUEST_NPC_TARGETS = {(9, 0): (47, 17), (9, 3): (46, 18), (10, 2): (47, 17),
                     (24, 2): (5, 13), (24, 3): (102, 37),
                     (24, 5): (102, 37), (25, 4): (102, 37), (26, 4): (102, 37),
                     (27, 5): (102, 37), (28, 5): (102, 37), (29, 5): (102, 37),
                     (30, 7): (120, 44), (31, 2): (160, 70), (31, 4): (160, 70),
                     (31, 5): (160, 71), (31, 6): (160, 70), (31, 9): (160, 70)}
QUEST_MAP_TARGETS = {(25, 0): 93, (26, 0): 104, (27, 0): 97,
                     (28, 0): 100, (29, 2): 103, (30, 0): 114}
# Quest boss actors: identity and spawn maps verified against BossFactory/BossData.
QUEST_BOSS_RULES = {
    (31, 0): (-100061, 'Black Goku', (92, 93, 94)),
    (19, 1): (-10003, 'Trung uý Trắng', (59,)),
    (21, 0): (-100023, 'Kuku', (68, 69, 70, 71, 72)),
    (21, 1): (-100024, 'Mập đầu đinh', (64, 65, 63, 66, 67)),
    (21, 2): (-100025, 'Rambo', (73, 74, 75, 76, 77)),
    (22, 0): (-100028, 'Số 4', (82, 83, 79)),
    (22, 1): (-100029, 'Số 3', (82, 83, 79)),
    (22, 2): (-100031, 'Số 1', (82, 83, 79)),
    (22, 3): (-100032, 'Tiểu đội trưởng', (82, 83, 79)),
    (23, 0): (-100033, 'Fide đại ca 1', (80,)),
    (23, 1): (-100034, 'Fide đại ca 2', (80,)),
    (23, 2): (-100035, 'Fide đại ca 3', (80,)),
    (25, 1): (-100036, 'Android 19', (93, 94, 96)),
    (25, 2): (-100037, 'Dr.Kôrê', (93, 94, 96)),
    (26, 1): (-100040, 'Android 15', (104,)),
    (26, 2): (-100039, 'Android 14', (104,)),
    (26, 3): (-100038, 'Android 13', (104,)),
    (27, 1): (-100041, 'Pic', (82, 83, 79)),
    (27, 2): (-100042, 'Poc', (82, 83, 79)),
    (27, 3): (-100043, 'King Kong', (97, 98, 99)),
    (28, 1): (-100017, 'Xên bọ hung 1', (100,)),
    (28, 2): (-100018, 'Xên bọ hung 2', (100,)),
    (28, 3): (-100019, 'Xên hoàn thiện', (100,)),
    (29, 3): (-122, 'Xên con', (103,)),
    (29, 4): (-100022, 'Siêu bọ hung', (103,)),
    (30, 1): (-100067, 'Drabula', (114,)),
    (30, 2): (-100068, 'BuiBui', (115,)),
    (30, 3): (-100069, 'BuiBui', (117,)),
    (30, 4): (-100070, 'Yacôn', (118,)),
    (30, 5): (-100071, 'Drabula', (119,)),
    (30, 6): (-100064, 'Mabư', (120,)),
}

PLANET_MAPS = (
    frozenset((*range(0, 7), 21, 24, 39, 42)),
    frozenset((*range(7, 14), 22, 25, 40, 43)),
    frozenset((*range(14, 21), 23, 26, 41, 44)),
)
NICKNAME_BASES = (
    "Bao", "Bap", "Bin", "BoSu", "CuTi", "Duc", "Goku", "Huy", "Khanh",
    "KemDau", "Kiet", "Linh", "MeoMun", "Minh", "MiuMiu", "Nam", "Ngoc",
    "Phuc", "Quang", "TuanAnh",
)


def human_nickname(seed: str) -> str:
    """Build a short, game-safe nickname that looks like a player handle."""
    digest = hashlib.sha256(seed.casefold().encode("utf-8")).digest()
    base = NICKNAME_BASES[digest[0] % len(NICKNAME_BASES)]
    suffix = 100 + int.from_bytes(digest[1:3], "big") % 900
    return f"{base}{suffix}"


def character_nickname(config: BotConfig) -> str:
    cleaned = re.sub(r"[^A-Za-z0-9]", "", config.name)
    if 5 <= len(cleaned) <= 10 and not cleaned.casefold().startswith("bot"):
        return cleaned
    return human_nickname(config.username)


class AuthenticationError(Exception):
    """A server notice that prevents this bot from entering the game."""


@dataclass
class BotConfig:
    name: str
    username: str
    password: str = field(repr=False)
    host: str = "127.0.0.1"
    port: int = 14445
    mode: str = "auto"
    stat: str = "balanced"
    heal_item: int = 0
    shop_map: int = -1
    shop_npc: int = -1
    shop_menu: int = 0
    shop_item: int = 0
    shop_min: int = 0
    shop_target: int = 0
    trade_partner: int = 0
    auto_register: bool = True
    gender: int = 0
    farm_map: int = -1


class BotRunner:
    def __init__(self, config: BotConfig, bot_id: str | None = None):
        self.id = bot_id or uuid.uuid4().hex[:10]
        self.config = config
        with ITEM_CATALOG_LOCK:
            self._item_catalog = ITEM_CATALOGS.setdefault((config.host, config.port),
                {"items": {}, "options": {}, "parts": {}, "requested_at": 0.0})
        self._lock = threading.RLock()
        self._stop = threading.Event()
        self._thread: threading.Thread | None = None
        self._socket: socket.socket | None = None
        self._wire: Wire | None = None
        self._send_lock = threading.Lock()
        self.status = "stopped"
        self.action = "Chưa chạy"
        self.error = ""
        self.logs: deque[dict] = deque(maxlen=400)
        self.log_seq = 0
        self.player_id = 0
        self.gender = 0
        self.head_id = -1
        self.appearance: tuple[int, int, int] | None = None
        self.bag_capacity = self.box_capacity = 0
        self.learned_skill_ids: set[int] = set()
        self.character = ""
        self.map_id = -1
        self.map_name = ""
        self.tile_set = 0
        self.background = 0
        self._attack_seq = 0
        self._last_attack: dict = {}
        self._actors: dict[int, dict] = {}
        self._pet_follow: dict | None = None
        self._back_id = 255
        self.aura_id = self.set_effect_id = self.hat_id = -1
        self.zone = -1
        self.home_map = -1
        self.x = self.y = 0
        self.hp = self.mp = self.max_hp = self.max_mp = 0
        self.stamina = self.max_stamina = 0
        self.gold = self.gems = self.potential = self.power = 0
        self.damage = self.defense = 0
        self.base_hp = self.base_mp = self.base_damage = self.base_defense = 0
        self.mobs: dict = {}
        self.npcs: dict = {}
        self.waypoints: list[dict] = []
        self.items: dict[int, ItemMap] = {}
        self.bag: dict[int, int] = {}
        self.bag_slots: dict[int, int] = {}
        self.box_slots: dict[int, int] = {}
        self.bag_details: dict[int, dict] = {}
        self.box_details: dict[int, dict] = {}
        self.worn_details: dict[int, dict] = {}
        self._pending_item_action: dict | None = None
        self._pending_loot: dict | None = None
        self._filter_queue: deque[str] = deque()
        self._filtering = False
        self._full_bag_filter_due = 0.0
        self._full_bag_filter_state = None
        self._bag_storage: dict | None = None
        self._discard_queue: deque[dict] = deque()
        self._discarding = False
        self._activation_cleanup: dict | None = None
        self._item_feedback = ""
        self.shop: dict = {}
        self.task: dict = {}
        self.kills = 0
        self.picks = 0
        self.purchases = 0
        self.last_packet = 0.0
        self._ready = False
        self._client_ok = False
        self._finish_sent = False
        self._next_action = 0.0
        self._next_stat = 0.0
        self._next_heal = 0.0
        self._next_shop = 0.0
        self._next_gear = 0.0
        self._shop_phase = 0
        self._shop_attempts = 0
        self._shop_before = -1
        self._shop_current_item = 0
        self._quest_step_done = ""
        self._quest_request_due = 0.0
        self.clan_id = -1
        self.clan = dict(role=-1, name="", members={}, count=0, capacity=0)
        self._cooperation = None
        self._coop_order = None
        self._coop_origin_map = -1
        self._coop_due = 0.0
        self._clan_flags: list[dict] = []
        self._quest_search = 0
        self._pvp_target: int | None = None
        self._pvp_ready = False
        self._pvp_won: set[int] = set()
        self._transport_ack_due = 0.0
        self._mabu_points = 0
        self._flag = 0
        self._karin_boss_id: int | None = None
        self._karin_boss_pos = (0, 0)
        self._karin_boss_due = 0.0
        self._tau_boss_pos = (775, 0)
        self._skip_quest_id: int | None = None
        self._skip_quest_due = 0.0
        self._skip_quest_sent = False
        self._trade_phase = 0
        self._trade_due = 0.0
        self._stat_cursor = 0
        self._stat_batches: dict[int, tuple[int, int]] = {}
        self._maxed_stats: set[int] = set()
        self._connected_at = 0.0
        self._auth_phase = ""
        self._registration_checked = False
        self._character_name = ""
        self._travel_goal = -1
        self._travel_map = -1
        self._travel_attempts = 0
        self._travel_next = 0.0
        self._travel_step: tuple[int, int, str] | None = None
        self._travel_phase = ""
        self._travel_npc = -1
        self._travel_menu = -1
        self._travel_blocked: dict[tuple[int, int, str], float] = {}
        self._travel_progress_at = 0.0
        self._travel_last_distance = 0
        self._empty_maps: set[int] = set()
        self._focused_mob: int | None = None
        self._mob_attack_watch: dict[int, tuple[int, float]] = {}
        self._skill_ready_at: dict[int, float] = {}
        self._pick_retry_at: dict[int, float] = {}
        self._quest_target_templates: set[int] = set()
        self._ai_future: Future | None = None
        self._ai_next = 0.0
        self._ai_shop_goal: tuple[int, int] | None = None
        self._ai_shop_phase = ""
        self._ai_shop_due = 0.0
        self._ai_shop_cooldown: dict[str, float] = {}
        self._ai_action_cooldown: dict[str, float] = {}
        self._ai_selected_skill = -1
        self._ai_feedback: tuple[str, str, dict, float, str] | None = None
        self._ai_last_none_entry: str | None = None
        self._ai_goal = "quest"
        self._ai_goal_until = 0.0
        self._recent_deaths: deque[tuple[float, int, int, int]] = deque(maxlen=20)
        self._ai_quest_block: tuple[int, int, int] | None = None
        self._ai_stat_focus = ""
        self._reconnect_attempt = 0
        self._recovering = False
        self._recover_hp_target = False
        self._recover_mp_target = False
        self._recover_due = 0.0
        self._pending_recovery_bean: tuple[int, int, int] | None = None
        self._stamina_recovery = False
        self._stamina_return_map = -1
        self._stamina_shop_phase = 0
        self._stamina_shop_next = 0.0
        self._stamina_shop_attempts = 0
        self._stamina_shop_before = -1
        self._stamina_shop_target = 0
        self._stamina_retry_after = 0.0
        self._tree_peas = -1
        self._tree_seconds = 0
        self._tree_menu_open = False
        self._harvest_attempts = 0
        LOG_DIR.mkdir(parents=True, exist_ok=True)
        self.log_path = LOG_DIR / f"bot-{self.id}.log"
        if self.log_path.exists():
            with self.log_path.open("rb") as history:
                history.seek(max(0, self.log_path.stat().st_size - 65536))
                recent = history.read().decode("utf-8", errors="replace")
            for line in recent.splitlines()[-400:]:
                if len(line) > 24:
                    self.logs.append({"time": line[11:19], "level": "error" if "Lỗi" in line[24:] else "info", "message": line[24:]})
        self._logger = logging.getLogger(f"nro-bot-{self.id}")
        self._logger.setLevel(logging.INFO)
        self._logger.propagate = False
        handler = RotatingFileHandler(self.log_path, maxBytes=2_000_000, backupCount=2, encoding="utf-8")
        handler.setFormatter(logging.Formatter("%(asctime)s %(message)s"))
        self._logger.addHandler(handler)

    def log(self, message: str, level: str = "info") -> None:
        event = {"time": time.strftime("%H:%M:%S"), "level": level, "message": message}
        with self._lock:
            self.logs.append(event)
            self.log_seq += 1
        self._logger.log(logging.ERROR if level == "error" else logging.INFO, message)

    def set_action(self, action: str) -> None:
        with self._lock:
            if self.action == action:
                return
            self.action = action
        self.log("Đang làm: " + action)

    def snapshot(self, include_logs: bool = False) -> dict:
        with self._lock:
            ai_status = CHATGPT_MODEL.status()
            bag_details = self._named_items(self.bag_details, self._item_catalog)
            box_details = self._named_items(self.box_details, self._item_catalog)
            worn_details = self._named_items(self.worn_details, self._item_catalog)
            result = {
                "id": self.id, "name": self.config.name, "username": self.config.username,
                "host": self.config.host, "port": self.config.port, "mode": self.config.mode,
                "stat": self.config.stat, "auto_register": self.config.auto_register,
                "farm_map": self.config.farm_map,
                "farm_map_name": ROUTES.map_names.get(self.config.farm_map, ""),
                "create_gender": self.config.gender, "gender": self.gender,
                "head_id": self.head_id, "avatar_id": ROUTES.avatar_by_head.get(self.head_id, -1),
                "character_layers": ROUTES.character_layers(self.head_id, self.gender, self.worn_details, self.appearance, self._item_catalog),
                "bag_capacity": self.bag_capacity, "box_capacity": self.box_capacity,
                "reconnect_attempt": self._reconnect_attempt,
                "status": self.status, "action": self.action,
                "cooperation": self._coop_order,
                "error": self.error, "player_id": self.player_id, "character": self.character,
                "map_id": self.map_id, "map_name": self.map_name, "zone": self.zone,
                "x": self.x, "y": self.y,
                "hp": self.hp, "max_hp": self.max_hp, "mp": self.mp, "max_mp": self.max_mp,
                "stamina": self.stamina, "max_stamina": self.max_stamina,
                "gold": self.gold, "gems": self.gems, "power": self.power, "potential": self.potential,
                "ai_provider": "chatgpt", "ai_connected": ai_status["connected"],
                "ai_goal": self._ai_goal, "ai_stat_focus": self._ai_stat_focus,
                "damage": self.damage, "defense": self.defense, "kills": self.kills,
                "picks": self.picks, "purchases": self.purchases, "mobs": len(self.mobs),
                "items": len(self.items), "task": self.task.get("name", ""),
                "task_step": self.task.get("index", -1), "last_packet": self.last_packet,
                "task_title": self._task_title(), "task_count": self.task.get("count", 0),
                "bag": dict(self.bag), "bag_details": bag_details,
                "activation_sets": self._activation_sets(bag_details, box_details, worn_details),
                "filtering": self._filtering,
                "discarding": self._discarding,
                "box_details": box_details, "worn_details": worn_details,
                "item_feedback": self._item_feedback,
                "shop_item": self.config.shop_item,
                "shop_map": self.config.shop_map, "shop_npc": self.config.shop_npc,
                "shop_menu": self.config.shop_menu, "shop_min": self.config.shop_min,
                "shop_target": self.config.shop_target, "trade_partner": self.config.trade_partner,
                "heal_item": self.config.heal_item,
                "recovering": self._recovering, "tree_peas": self._tree_peas,
                "tree_seconds": self._tree_seconds,
                "log_file": str(self.log_path),
                "log_seq": self.log_seq,
            }
            if include_logs:
                result["logs"] = list(self.logs)
                result["ai_history"] = ai_memory.recent(self.id, limit=40)
                result["ai_busy"] = self._ai_future is not None and not self._ai_future.done()
            return result

    @staticmethod
    def _named_items(items: dict[int, dict], catalog: dict | None = None) -> dict[int, dict]:
        templates, option_names = (catalog or {}).get("items", {}), (catalog or {}).get("options", {})
        result = {}
        for slot, item in items.items():
            item_id = item["id"]
            template = templates.get(item_id, {})
            item_type = template.get("type", ROUTES.item_types.get(item_id, -1))
            options = []
            for option in item.get("options", []):
                name = option_names.get(option["id"], ROUTES.option_names.get(option["id"],
                    f"Chỉ số {option['id']}: {option['param']}"))
                options.append({**option, "label": name.replace("#", str(option["param"])) if name else ""})
            result[slot] = {**item, "token": BotRunner._item_token(item),
                "name": template.get("name", ROUTES.item_names.get(item_id, f"Vật phẩm #{item_id}")),
                "description": template.get("description", ROUTES.item_descriptions.get(item_id, item.get("description", ""))),
                "type": item_type, "equippable": item_type in EQUIPPABLE_TYPES,
                "gender": template.get("gender", ROUTES.item_genders.get(item_id, -1)),
                "icon_id": template.get("icon_id", ROUTES.item_icon_ids.get(item_id, -1)), "options": options}
        return result

    def _activation_sets(self, bag: dict, box: dict, worn: dict) -> list[dict]:
        """Best main stat per slot and race; never changes items or sends game commands."""
        aliases = {136: 133, 137: 134, 138: 135, 139: 127, 140: 128,
                   141: 129, 142: 130, 143: 131, 144: 132}
        set_genders = {**dict.fromkeys((127, 128, 129, 251), 0),
                       **dict.fromkeys((130, 131, 132, 259), 1),
                       **dict.fromkeys((133, 134, 135, 255), 2)}
        stat_options = ({47: 1}, {6: 1, 22: 1000, 48: 1, 2: 1000}, {0: 1},
                        {7: 1, 23: 1000, 48: 1, 2: 1000}, {14: 1})
        groups, neutral, candidates = {}, [], []
        location_order = {"worn": 0, "bag": 1, "box": 2}
        for location, items in (("worn", worn), ("bag", bag), ("box", box)):
            for slot, item in sorted(items.items()):
                kind, gender = item["type"], item["gender"]
                if item["count"] <= 0 or kind not in range(5) or gender not in range(4):
                    continue
                if location == "worn" and slot != kind:
                    continue
                tag = next((option for option in item["options"]
                            if 127 <= option["id"] <= 144 or option["label"].strip().casefold().startswith("set ")), None)
                if tag is None:
                    continue
                set_id = aliases.get(tag["id"], tag["id"])
                if set_id in set_genders and gender not in (set_genders[set_id], 3):
                    continue
                name = self._item_catalog["options"].get(set_id, ROUTES.option_names.get(set_id, tag["label"]))
                stat = sum(option["param"] * stat_options[kind].get(option["id"], 0)
                           for option in item["options"])
                piece = {"location": location, "slot": slot, "stat": stat}
                if location != "worn" and item["count"] == 1 and any(option["id"] in stat_options[kind] for option in item["options"]):
                    candidates.append((set_id, gender, kind, piece, item))
                if gender == 3:
                    neutral.append((set_id, name, kind, piece))
                    continue
                key = (set_id, gender)
                group = groups.setdefault(key, {"id": set_id, "name": name, "gender": gender, "pieces": [None] * 5})
                current = group["pieces"][kind]
                if current is None or stat > current["stat"]:
                    group["pieces"][kind] = piece
        for set_id, name, kind, piece in neutral:
            genders = [gender for group_id, gender in groups if group_id == set_id]
            for gender in genders or [set_genders.get(set_id, self.gender)]:
                group = groups.setdefault((set_id, gender),
                    {"id": set_id, "name": name, "gender": gender, "pieces": [None] * 5})
                current = group["pieces"][kind]
                if (current is None or piece["stat"] > current["stat"]
                        or piece["stat"] == current["stat"]
                        and (location_order[piece["location"]], piece["slot"]) < (location_order[current["location"]], current["slot"])):
                    group["pieces"][kind] = piece
        kept = {(piece["location"], piece["slot"]) for group in groups.values()
                for piece in group["pieces"] if piece is not None}
        for group in groups.values():
            group["weaker"] = []
            for set_id, gender, kind, piece, item in candidates:
                best = group["pieces"][kind]
                if (set_id == group["id"] and gender in (group["gender"], 3) and best
                        and piece["stat"] < best["stat"] and (piece["location"], piece["slot"]) not in kept):
                    group["weaker"].append({**piece, "item_id": item["id"], "token": item["token"], "count": 1})
        return sorted(groups.values(), key=lambda group:
                      (-sum(piece is not None for piece in group["pieces"]), group["name"].casefold(), group["gender"]))

    def _weaker_activation_items(self) -> dict:
        groups = self._activation_sets(self._named_items(self.bag_details, self._item_catalog),
                                       self._named_items(self.box_details, self._item_catalog),
                                       self._named_items(self.worn_details, self._item_catalog))
        return {(item["location"], item["slot"]): item for group in groups for item in group["weaker"]}

    def preview(self) -> dict:
        """Small live scene, requested only for the bot being watched."""
        with self._lock:
            result = {
                "id": self.id, "status": self.status, "ready": self._ready,
                "map_id": self.map_id, "map_name": self.map_name, "zone": self.zone,
                "tile_set": self.tile_set, "background": self.background, "x": self.x, "y": self.y,
                "name": self.character or self.config.name, "action": self.action,
                "hp": self.hp, "max_hp": self.max_hp, "mp": self.mp, "max_mp": self.max_mp,
                "character_layers": ROUTES.character_layers(self.head_id, self.gender, self.worn_details,
                                                            self.appearance, self._item_catalog),
                "target": self._focused_mob, "attack_seq": self._attack_seq,
                "attack": dict(self._last_attack, age=max(0, time.monotonic() - self._last_attack.get("at", 0))),
                "parts": ROUTES.character_parts(self.head_id, self.gender, self.worn_details, self.appearance, self._item_catalog),
                "back": self._back_id, "back_frames": self._item_catalog.get("flags", {}).get(self._back_id, []),
                "aura": self.aura_id, "set_effect": self.set_effect_id, "hat": self.hat_id,
                "pet_follow": dict(self._pet_follow) if self._pet_follow else None,
                "equipment": [{"slot": slot, "id": item["id"],
                               "name": self._item_catalog["items"].get(item["id"], {}).get("name", ROUTES.item_names.get(item["id"], "")),
                               "type": self._item_catalog["items"].get(item["id"], {}).get("type", ROUTES.item_types.get(item["id"], -1)),
                               "part": self._item_catalog["items"].get(item["id"], {}).get("part", ROUTES.item_parts.get(item["id"], -1))}
                              for slot, item in self.worn_details.items()],
                "actors": [{**actor, "parts": ROUTES.character_parts(actor["head"], actor["gender"], {},
                            (actor["head"], actor["body"], actor["leg"]), self._item_catalog),
                            "companion": actor["id"] in (-self.player_id, self.player_id - 1000000)}
                           for actor in tuple(self._actors.values())],
                "mobs": [{**asdict(mob), "name": ROUTES.mob_names.get(mob.template_id, f"Quái #{mob.template_id}")}
                         for mob in self.mobs.values()],
                "npcs": [{"id": npc_id, "x": pos[0], "y": pos[1],
                          "name": ROUTES.npc_names.get(npc_id, f"NPC #{npc_id}"),
                          "parts": ROUTES.character_parts(-1, 0, {}, ROUTES.npc_parts.get(npc_id, (-1, 57, 58)), self._item_catalog)}
                         for npc_id, pos in self.npcs.items()],
                "items": [{**asdict(item), "icon_id": self._item_catalog["items"].get(item.template_id, {}).get(
                            "icon_id", ROUTES.item_icon_ids.get(item.template_id, -1))}
                          for item in tuple(self.items.values())],
                "waypoints": [dict(point, bounds=list(point["bounds"])) for point in self.waypoints],
            }
        names = []
        for item in result["equipment"]:
            if item["type"] in (23, 24) and item["part"] >= 0:
                names.extend(f"mount_{item['part']}_{layer}" for layer in (0, 1))
        for field, prefix in (("aura", "aura"), ("set_effect", "set_eff"), ("hat", "hat_sau"), ("hat", "hat_truoc")):
            if result[field] >= 0:
                names.extend([f"{prefix}_{result[field]}"] if field == "hat" else
                             [f"{prefix}_{result[field]}_{layer}" for layer in (0, 1)])
        cache = self._item_catalog.setdefault("named", {})
        for name in names:
            with ITEM_CATALOG_LOCK:
                request = name not in cache and result["ready"] and result["status"] == "running"
                if request:
                    cache[name] = 0
            if request:
                try:
                    self._send(66, java_utf(name))
                except (OSError, ConnectionError):
                    cache.pop(name, None)
        result["named"] = {name: cache.get(name, 0) for name in names}
        return result

    @staticmethod
    def _item_token(item: dict) -> str:
        identity = (item["id"], sorted((opt["id"], opt["param"]) for opt in item.get("options", [])))
        return hashlib.sha256(repr(identity).encode()).hexdigest()[:16]

    def _item_label(self, item: dict) -> str:
        name = self._item_catalog["items"].get(item["id"], {}).get("name", ROUTES.item_names.get(item["id"], "Vật phẩm"))
        return (f"{name} (ID {item['id']}, "
                f"ô {item['slot'] + 1}; {item.get('info', '')})")

    def start(self) -> bool:
        with self._lock:
            if self._thread and self._thread.is_alive():
                return False
            self._stop.clear()
            self._ready = self._client_ok = self._finish_sent = False
            self._next_action = self._next_stat = self._next_heal = 0
            self._stat_batches.clear()
            self._maxed_stats.clear()
            self._shop_phase = self._shop_attempts = 0
            self._quest_step_done = ""
            self._quest_request_due = 0
            self._karin_boss_id = None
            self._skip_quest_id = None
            self._skip_quest_due = 0
            self._skip_quest_sent = False
            self._trade_phase = 0
            self._travel_goal = self._travel_map = -1
            self._travel_attempts = 0
            self._travel_step = None
            self._travel_phase = ""
            self._travel_npc = self._travel_menu = -1
            self._travel_blocked.clear()
            self._travel_next = self._travel_progress_at = 0
            self._travel_last_distance = 0
            self._empty_maps.clear()
            self._focused_mob = None
            self._clear_preview()
            self._mob_attack_watch.clear()
            self._skill_ready_at.clear()
            self._pick_retry_at.clear()
            self._quest_target_templates.clear()
            self._ai_future = None
            self._ai_next = 0
            self._ai_shop_goal = None
            self._ai_shop_phase = ""
            self._ai_shop_cooldown.clear()
            self._ai_action_cooldown.clear()
            self._ai_selected_skill = -1
            self._ai_feedback = None
            self._ai_goal = "quest"
            self._ai_goal_until = 0
            self._ai_stat_focus = ""
            self._reconnect_attempt = 0
            self._recovering = False
            self._recover_hp_target = False
            self._recover_mp_target = False
            self._recover_due = 0
            self._pending_recovery_bean = None
            self._stamina_recovery = False
            self._stamina_return_map = -1
            self._stamina_shop_phase = 0
            self._stamina_shop_next = 0
            self._stamina_shop_attempts = 0
            self._stamina_shop_before = -1
            self._stamina_shop_target = 0
            self._stamina_retry_after = 0
            self._tree_peas = -1
            self._tree_seconds = 0
            self._tree_menu_open = False
            self._harvest_attempts = 0
            self._connected_at = 0
            self._auth_phase = ""
            self._registration_checked = False
            self._character_name = ""
            self.player_id = 0
            self.appearance = None
            self.bag_capacity = self.box_capacity = 0
            self.character = ""
            self.gender = self.config.gender
            self.learned_skill_ids.clear()
            self.power = self.potential = self.gold = self.gems = 0
            self.hp = self.mp = self.max_hp = self.max_mp = 0
            self.stamina = self.max_stamina = 0
            self.damage = self.defense = 0
            self.base_hp = self.base_mp = self.base_damage = self.base_defense = 0
            self.home_map = self.map_id = -1
            self.mobs, self.npcs, self.items, self.bag, self.bag_slots, self.box_slots = {}, {}, {}, {}, {}, {}
            self.bag_details, self.box_details, self.worn_details, self.shop, self.task = {}, {}, {}, {}, {}
            self._pending_item_action = None
            self._pending_loot = None
            self._filter_queue.clear()
            self._filtering = False
            self._full_bag_filter_due = 0.0
            self._full_bag_filter_state = None
            self._bag_storage = None
            self._discard_queue.clear()
            self._discarding = False
            self._activation_cleanup = None
            self.status = "connecting"
            self.error = ""
            self._thread = threading.Thread(target=self._run, name=f"Bot-{self.id}", daemon=True)
            self._thread.start()
        return True

    def stop(self) -> None:
        self._stop.set()
        if self._cooperation:
            self._cooperation.invalidate()
        if self._ai_future is not None:
            self._ai_future.cancel()
            self._ai_future = None
        sock = self._socket
        if sock:
            try:
                sock.shutdown(socket.SHUT_RDWR)
            except OSError:
                pass
            sock.close()
        thread = self._thread
        if thread and thread is not threading.current_thread():
            thread.join(timeout=3)

    def close(self) -> None:
        self.stop()
        for handler in list(self._logger.handlers):
            handler.close()
            self._logger.removeHandler(handler)

    def _send(self, command: int, payload: bytes = b"") -> None:
        if not self._wire:
            raise ConnectionError("No active connection")
        with self._send_lock:
            self._wire.send(command, payload)

    def invite_trade(self) -> None:
        if self.status != "running" or self.config.trade_partner <= 0:
            raise ValueError("Bot chưa chạy hoặc chưa cấu hình player giao dịch")
        self._send(-86, bytes([0]) + struct.pack(">i", self.config.trade_partner))
        self.log(f"Mời giao dịch trống với player {self.config.trade_partner}")

    def item_action(self, action: str, location: str, item_id: int,
                    slot: int | None = None, token: str | None = None, *, _batch: bool = False) -> None:
        with self._lock:
            if self._bag_storage:
                raise ValueError("Đang về nhà cất rương; hãy chờ xử lý xong")
            if self._discarding and not _batch:
                raise ValueError("Đang bỏ vật phẩm đã chọn; hãy chờ xử lý xong")
            if self.status != "running":
                raise ValueError("Bot phải đang chạy để thao tác vật phẩm")
            now = time.monotonic()
            if self._pending_loot and now < self._pending_loot["deadline"]:
                raise ValueError("Đang kiểm tra trang bị vừa nhặt; hãy chờ server phản hồi")
            if self._pending_item_action and now < self._pending_item_action["deadline"]:
                raise ValueError("Đang chờ server xử lý vật phẩm trước đó")
            self._pending_item_action = None
            inventory = {"bag": self.bag_details, "box": self.box_details,
                         "worn": self.worn_details}.get(location)
            if inventory is None:
                raise ValueError("Vị trí vật phẩm không hợp lệ")
            matches = [item for item in inventory.values() if item["id"] == item_id
                       and (slot is None or item["slot"] == slot)]
            if len(matches) != 1:
                raise ValueError("Cần chọn đúng ô vật phẩm; hãy tải lại danh sách")
            item = matches[0]
            slot = item["slot"]
            if token is not None and token != self._item_token(item):
                raise ValueError("Vật phẩm trong ô đã thay đổi; hãy tải lại danh sách")
            label = self._item_label(item)
            if location == "box":
                if action not in ("take", "take_use", "take_throw", "take_equip"):
                    raise ValueError("Thao tác vật phẩm trong rương không hợp lệ")
                if action != "take":
                    self._pending_item_action = {"action": action, "item": item,
                        "before": dict(self.bag_details), "deadline": now + 8}
                self._send(-40, bytes([0, slot]))
                self.log(f"Chuyển {label} từ rương vào túi")
                return
            if location == "worn":
                if action != "unequip":
                    raise ValueError("Trang bị này không thể tháo")
                self._send(-40, bytes([5, slot]))
                self.log(f"Tháo {label} vào túi")
                return
            if action == "equip":
                item_type = self._item_catalog["items"].get(item_id, {}).get("type", ROUTES.item_types.get(item_id, -1))
                if item_type not in EQUIPPABLE_TYPES:
                    raise ValueError("Vật phẩm này không phải trang bị")
                self._send(-40, bytes([4, slot]))
                self.log(f"Mặc {label}")
            elif action in ("use", "throw"):
                self._item_feedback = "Đã gửi yêu cầu; chờ server phản hồi."
                self._pending_item_action = {"action": action, "item": item,
                    "where": 1, "slot": slot, "deadline": now + 8}
                if _batch:
                    self._pending_item_action["batch_total"] = sum(
                        row["count"] for row in self.bag_details.values()
                        if self._item_token(row) == self._item_token(item))
                self._send(-43, bytes([0 if action == "use" else 1, 1, slot]))
                self.log(f"{'Dùng' if action == 'use' else 'Bỏ'} {label}")
            else:
                raise ValueError("Thao tác vật phẩm không hợp lệ")

    def _advance_item_transfer(self) -> None:
        pending = self._pending_item_action
        if not pending or not pending["action"].startswith("take_"):
            return
        if time.monotonic() >= pending["deadline"]:
            self._pending_item_action = None
            return
        token = self._item_token(pending["item"])
        before = pending["before"]
        matches = [item for slot, item in self.bag_details.items()
                   if self._item_token(item) == token
                   and (slot not in before or self._item_token(before[slot]) != token
                        or item["count"] > before[slot]["count"])]
        if not matches:
            return  # Unrelated bag updates can arrive before the transfer response.
        self._pending_item_action = None
        if len(matches) != 1:
            self._item_feedback = "Không xác định được ô vừa nhận; hãy chọn lại vật phẩm"
            self.log(self._item_feedback)
            return
        item = matches[0]
        action = {"take_use": "use", "take_throw": "throw", "take_equip": "equip"}[pending["action"]]
        self.item_action(action, "bag", item["id"], item["slot"], token)

    @staticmethod
    def _keep_picked_equipment(item: dict) -> bool:
        for option in item.get("options", []):
            option_id = option["id"]
            name = ROUTES.option_names.get(option_id)
            if (127 <= option_id <= 144 or (name and name.casefold().startswith("set "))
                    or option_id in (102, 107) and option["param"] > 0
                    or name is None):
                return True
        return False

    def _pick_up_item(self, item: ItemMap, now: float) -> None:
        with self._lock:
            if ROUTES.item_types.get(item.template_id) in (0, 1, 2, 3, 4):
                self._pending_loot = {"map_item_id": item.map_id, "item_id": item.template_id,
                    "before": dict(self.bag_details), "confirmed": False,
                    "bag_seen": False, "deadline": now + 4}
            self._send(-20, struct.pack(">H", item.map_id))

    def discard_items(self, selections: list[dict]) -> int:
        with self._lock:
            if self.status != "running" or not self._ready:
                raise ValueError("Bot phải vào game trước khi bỏ đồ")
            if self.map_id in (21, 22, 23):
                raise ValueError("Hãy đưa bot ra khỏi nhà trước khi bỏ đồ")
            if self._bag_storage or self._discarding or self._filtering or self._pending_item_action or self._pending_loot:
                raise ValueError("Bot đang xử lý vật phẩm; hãy chờ xong rồi bỏ đồ")
            if not isinstance(selections, list) or not 1 <= len(selections) <= 60:
                raise ValueError("Chọn từ 1 đến 60 ô trong hành trang")
            queue, slots = [], set()
            for entry in selections:
                if not isinstance(entry, dict) or type(entry.get("slot")) is not int:
                    raise ValueError("Ô vật phẩm không hợp lệ")
                slot = entry["slot"]
                item = self.bag_details.get(slot)
                if slot in slots or item is None or entry.get("item_id") != item["id"] \
                        or entry.get("token") != self._item_token(item) or entry.get("count") != item["count"]:
                    raise ValueError("Vật phẩm đã thay đổi hoặc ô bị chọn trùng; hãy chọn lại")
                slots.add(slot)
                queue.append({"token": self._item_token(item), "count": item["count"], "slot": slot})
            self._discard_queue = deque(queue)
            self._discarding = True
            self._item_feedback = f"Đang bỏ lần lượt {len(queue)} ô đã chọn (toàn bộ số lượng trong mỗi ô)"
            self.log(self._item_feedback)
            self._next_action = 0
            return len(queue)

    def _stop_discard(self, message: str) -> None:
        self._discard_queue.clear()
        self._discarding = False
        self._activation_cleanup = None
        self._item_feedback = message
        self.log(message)

    def _discard_step(self) -> None:
        with self._lock:
            if self._activation_cleanup:
                self._discard_weaker_activation_step()
                return
            if not self._discard_queue:
                self._stop_discard("Đã bỏ xong các ô đã chọn")
                return
            if self.map_id in (21, 22, 23) or self.hp <= 0:
                self._stop_discard("Đã dừng bỏ đồ: nhân vật đang ở nhà hoặc đã chết")
                return
            entry = self._discard_queue.popleft()
            matches = [item for item in self.bag_details.values()
                       if self._item_token(item) == entry["token"] and item["count"] == entry["count"]]
            # The bag may be sorted after each removal. Only continue when the
            # remaining identity is unambiguous, or its original slot still matches.
            item = next((item for item in matches if item["slot"] == entry["slot"]), None)
            if item is None and len(matches) == 1:
                item = matches[0]
            if item is None:
                self._stop_discard("Đã dừng bỏ đồ: ô đã thay đổi hoặc không xác định chắc chắn vật phẩm")
                return
            self.item_action("throw", "bag", item["id"], item["slot"], entry["token"], _batch=True)

    def discard_weaker_activation_items(self, selections: list[dict]) -> int:
        with self._lock:
            if self.status != "running" or not self._ready or self.hp <= 0 or self.map_id < 0:
                raise ValueError("Bot phải vào game và còn sống trước khi bỏ đồ")
            if ((self._bag_storage and self._bag_storage["pending"]) or self._discarding
                    or self._filtering or self._pending_item_action or self._pending_loot or self._trade_phase):
                raise ValueError("Bot đang xử lý vật phẩm hoặc giao dịch; hãy chờ xong")
            if not isinstance(selections, list) or not 1 <= len(selections) <= 120:
                raise ValueError("Chọn từ 1 đến 120 món kích hoạt yếu hơn")
            eligible, seen, queue = self._weaker_activation_items(), set(), []
            for entry in selections:
                if not isinstance(entry, dict) or type(entry.get("slot")) is not int or entry.get("location") not in ("bag", "box"):
                    raise ValueError("Ô vật phẩm không hợp lệ")
                key = (entry["location"], entry["slot"])
                current = eligible.get(key)
                if key in seen or current is None or any(entry.get(field) != current[field] for field in ("token", "count", "item_id")):
                    raise ValueError("Danh sách đã thay đổi hoặc món không còn yếu hơn; hãy tải lại")
                seen.add(key)
                queue.append(dict(current))
            # A full chest leaves auto-storage waiting at home. Let cleanup take
            # over only after any in-flight transfer has been confirmed.
            return_map = self._bag_storage["return_map"] if self._bag_storage else self.map_id
            self._bag_storage = None
            self._discard_queue = deque(sorted(queue, key=lambda item: (item["location"] != "bag", item["slot"])))
            self._discarding = True
            self._activation_cleanup = {"phase": "prepare", "return_map": return_map,
                                        "box_ready": False, "due": 0, "deadline": time.monotonic() + 90}
            self._focused_mob = None
            self._next_action = 0
            self._item_feedback = f"Đã chọn bỏ {len(queue)} món kích hoạt yếu hơn; về nhà tải lại rương"
            self.log(self._item_feedback)
            return len(queue)

    def _discard_weaker_activation_step(self) -> None:
        state, now = self._activation_cleanup, time.monotonic()
        if self.hp <= 0 or self._trade_phase or now >= state["deadline"]:
            self._stop_discard("Đã dừng bỏ đồ kích hoạt: nhân vật chết, đang giao dịch hoặc hết thời gian chờ")
            return
        if state["phase"] == "return":
            if self.map_id == state["return_map"]:
                self._stop_discard("Đã bỏ xong đồ kích hoạt yếu hơn; tiếp tục hoạt động")
            else:
                self._travel_to(state["return_map"], now)
            return
        if state["phase"] in ("transfer", "unequip"):
            pending = state["pending"]
            token = pending["token"]
            counts = [sum(item["count"] for item in items.values() if self._item_token(item) == token)
                      for items in (self.bag_details, self.box_details, self.worn_details)]
            if counts == [pending["bag"] + 1, pending["box"] - 1, pending["worn"]]:
                matches = [item for slot, item in self.bag_details.items() if self._item_token(item) == token
                           and (slot not in pending["before"] or self._item_token(pending["before"][slot]) != token)]
                if len(matches) != 1:
                    self._stop_discard("Đã dừng bỏ đồ: không xác định được ô vừa lấy từ rương")
                    return
                self._discard_queue[0].update(location="bag", slot=matches[0]["slot"])
                state.update(phase="next", deadline=now + 90)
            elif (state["phase"] == "transfer" and counts == [pending["bag"], pending["box"] - 1, pending["worn"] + 1]
                  and pending["body_empty"]):
                item = self.worn_details.get(pending["kind"])
                if item and self._item_token(item) == token:
                    self.item_action("unequip", "worn", item["id"], item["slot"], token, _batch=True)
                    state.update(phase="unequip", deadline=now + 8)
            return
        if not self._discard_queue:
            state.update(phase="return", deadline=now + 90)
            return
        entry = self._discard_queue[0]
        # Always refresh the chest before discarding anything, and after each trip home.
        if state["phase"] == "prepare" or entry["location"] == "box":
            if self.map_id != 21 + self.gender:
                if now >= state["due"]:
                    self._send(-15)
                    state["due"] = now + 5
                state["box_ready"] = False
                self.set_action("Về nhà lấy đồ kích hoạt yếu hơn trong rương")
                return
            npc = self.npcs.get(3)
            if npc is None:
                self.set_action("Chờ rương đồ trong nhà")
                return
            if not self._near_npc(npc):
                self._move_towards(*npc)
                return
            if not state["box_ready"]:
                if not state.get("box_requested"):
                    self.request_box()
                    state.update(box_requested=True, deadline=now + 8)
                return
            state.update(phase="next", deadline=now + 90)
        items = self.bag_details if entry["location"] == "bag" else self.box_details
        matches = [item for item in items.values() if self._item_token(item) == entry["token"] and item["count"] == 1]
        item = next((item for item in matches if item["slot"] == entry["slot"]), None)
        if item is None and len(matches) == 1:
            item = matches[0]
        eligible = self._weaker_activation_items().get((entry["location"], item["slot"])) if item else None
        if eligible is None or eligible["token"] != entry["token"]:
            self._stop_discard("Đã dừng bỏ đồ: món đã thay đổi hoặc không còn yếu hơn món tốt nhất")
            return
        if entry["location"] == "box":
            if self.bag_capacity <= len(self.bag_details):
                self._stop_discard("Đã dừng bỏ đồ: cần ít nhất 1 ô túi trống để lấy đồ yếu trong rương")
                return
            token = entry["token"]
            kind = self._item_catalog["items"].get(item["id"], {}).get("type", ROUTES.item_types.get(item["id"], -1))
            state["pending"] = {"token": token, "kind": kind, "before": dict(self.bag_details),
                "body_empty": kind not in self.worn_details,
                **{name: sum(row["count"] for row in inventory.values() if self._item_token(row) == token)
                   for name, inventory in (("bag", self.bag_details), ("box", self.box_details), ("worn", self.worn_details))}}
            self.item_action("take", "box", item["id"], item["slot"], token, _batch=True)
            state.update(phase="transfer", deadline=now + 8)
            return
        if self.map_id in (21, 22, 23):
            state.update(box_ready=False, box_requested=False)
            self._travel_to(PLANET_VILLAGE_MAPS[self.gender], now)
            return
        self.item_action("throw", "bag", item["id"], item["slot"], entry["token"], _batch=True)
        self._pending_item_action["activation_cleanup"] = True
        self._discard_queue.popleft()
        state["deadline"] = now + 90

    def filter_bag(self) -> int:
        with self._lock:
            if self.status != "running" or not self._ready:
                raise ValueError("Bot phải vào game trước khi lọc đồ")
            if self.map_id in (21, 22, 23):
                raise ValueError("Hãy đưa bot ra khỏi nhà trước khi lọc đồ")
            if self._bag_storage or self._discarding or self._filtering or self._pending_item_action or self._pending_loot:
                raise ValueError("Bot đang xử lý vật phẩm; hãy chờ xong rồi lọc đồ")
            self._filter_queue = deque(self._item_token(item) for item in self.bag_details.values()
                if ROUTES.item_types.get(item["id"]) in (0, 1, 2, 3, 4)
                and item["count"] == 1 and not self._keep_picked_equipment(item))
            count = len(self._filter_queue)
            self._filtering = count > 0
            self._item_feedback = (f"Đã xếp lọc {count} trang bị thường không có set/sao"
                                   if count else "Không có trang bị thường cần bỏ trong túi")
            self.log(self._item_feedback)
            self._next_action = 0
            return count

    def _auto_filter_full_bag(self, now: float) -> bool:
        with self._lock:
            if self.bag_capacity <= 0 or len(self.bag_details) < self.bag_capacity:
                self._full_bag_filter_state = None
                return False
            if (now < self._full_bag_filter_due or not self._ready or self.status != "running"
                    or self.hp <= 0 or self.map_id < 0 or self.map_id in (21, 22, 23) or self._bag_storage
                    or self._discarding or self._filtering or self._pending_item_action
                    or self._pending_loot or self._trade_phase):
                return False
            self._full_bag_filter_due = now + 30
            state = (self.bag_capacity, tuple(sorted(
                (slot, self._item_token(item), item["count"]) for slot, item in self.bag_details.items())))
            unchanged = state == self._full_bag_filter_state
            count = 0
            if not unchanged:
                count = self.filter_bag()
            self._full_bag_filter_state = state
            if count:
                self.set_action(f"Hành trang đầy: tự lọc {count} trang bị thường")
                return True
            if any(ROUTES.item_types.get(item["id"]) in (0, 1, 2, 3, 4)
                   and item["count"] == 1 and self._keep_picked_equipment(item)
                   for item in self.bag_details.values()):
                self._bag_storage = {"return_map": self.map_id, "phase": "home",
                                     "due": 0, "box_ready": False, "pending": None}
                self._focused_mob = None
                self._item_feedback = "Hành trang vẫn đầy; về nhà cất trang bị set/sao vào rương"
                self.log(self._item_feedback)
                return self._store_full_bag_step(now)
            if unchanged:
                return False
            self._item_feedback = "Hành trang đầy; không có trang bị thường để lọc, giữ đồ set/sao và vật phẩm khác"
            self.log(self._item_feedback)
            return False

    def _store_full_bag_step(self, now: float) -> bool:
        with self._lock:
            storage = self._bag_storage
            if not storage:
                return False
            if storage["phase"] == "return":
                if self.map_id != storage["return_map"]:
                    self._travel_to(storage["return_map"], now)
                    return True
                self._bag_storage = None
                self._item_feedback = "Đã cất trang bị vào rương; tiếp tục hoạt động"
                self.set_action(self._item_feedback)
                return True
            if self.map_id != 21 + self.gender:
                if now >= storage["due"]:
                    self._send(-15)
                    storage["due"] = now + 5
                storage["box_ready"] = False
                self.set_action("Hành trang đầy: về nhà cất rương")
                return True
            npc = self.npcs.get(3)
            if npc is None:
                self.set_action("Chờ rương đồ trong nhà")
                return True
            if not self._near_npc(npc):
                self._move_towards(*npc)
                self.set_action("Đi tới rương để cất trang bị set/sao")
                return True
            pending = storage["pending"]
            if pending:
                token, bag_before, box_before = pending
                bag_count = sum(item["count"] for item in self.bag_details.values()
                                if self._item_token(item) == token)
                box_count = sum(item["count"] for item in self.box_details.values()
                                if self._item_token(item) == token)
                if bag_count == bag_before - 1 and box_count == box_before + 1:
                    storage["pending"] = None
                elif now < storage["due"]:
                    return True
                else:
                    # Keep the pending identity until both inventories confirm it.
                    # Retrying a stale slot could move a different, sorted item.
                    if not storage["box_ready"]:
                        self.request_box()
                    storage.update(box_ready=False, due=now + 30)
                    self._item_feedback = "Chưa xác nhận cất đồ; chờ cập nhật túi và rương"
                    self.set_action(self._item_feedback)
                    return True
            if not storage["box_ready"]:
                if storage["phase"] != "home" and now < storage["due"]:
                    return True
                storage.update(phase="box", due=now + 8)
                self.request_box()
                self.set_action("Mở rương để cất trang bị set/sao")
                return True
            item = next((item for item in self.bag_details.values()
                         if ROUTES.item_types.get(item["id"]) in (0, 1, 2, 3, 4)
                         and item["count"] == 1 and self._keep_picked_equipment(item)), None)
            if item is None:
                storage["phase"] = "return"
                return True
            if self.box_capacity <= 0 or len(self.box_details) >= self.box_capacity:
                if self.bag_capacity > len(self.bag_details):
                    storage["phase"] = "return"
                else:
                    storage.update(box_ready=False, due=now + 30)
                    self._item_feedback = "Rương đã đầy; bot chờ ở nhà, cần dọn rương để cất đồ"
                    self.set_action(self._item_feedback)
                return True
            token = self._item_token(item)
            storage["pending"] = (token,
                sum(row["count"] for row in self.bag_details.values() if self._item_token(row) == token),
                sum(row["count"] for row in self.box_details.values() if self._item_token(row) == token))
            storage["due"] = now + 8
            self._send(-40, bytes([1, item["slot"]]))
            self.set_action("Cất vào rương: " + self._item_label(item))
            return True

    def _filter_bag_step(self) -> bool:
        with self._lock:
            while self._filter_queue:
                token = self._filter_queue.popleft()
                item = next((item for item in self.bag_details.values()
                             if self._item_token(item) == token and item["count"] == 1
                             and not self._keep_picked_equipment(item)), None)
                if item is not None:
                    self.item_action("throw", "bag", item["id"], item["slot"], token)
                    return True
            self._filtering = False
            self._item_feedback = "Đã lọc xong túi; giữ trang bị có set kích hoạt hoặc có sao"
            self.log(self._item_feedback)
            return False

    def _filter_picked_equipment(self) -> None:
        with self._lock:
            pending = self._pending_loot
            if not pending or not pending["confirmed"] or not pending["bag_seen"]:
                return
            self._pending_loot = None
            if time.monotonic() >= pending["deadline"]:
                return
            before = pending["before"]
            previous = Counter()
            current = Counter()
            for item in before.values():
                if item["id"] == pending["item_id"]:
                    previous[self._item_token(item)] += item["count"]
            for item in self.bag_details.values():
                if item["id"] == pending["item_id"]:
                    current[self._item_token(item)] += item["count"]
            added = current - previous
            candidates = [item for slot, item in self.bag_details.items()
                          if item["id"] == pending["item_id"] and self._item_token(item) in added
                          and (slot not in before
                               or self._item_token(before[slot]) != self._item_token(item))]
            if sum(added.values()) != 1 or len(candidates) != 1 or candidates[0]["count"] != 1:
                self.log("Giữ trang bị: chưa xác định chắc chắn ô của món vừa nhặt")
                return
            item = candidates[0]
            if self._keep_picked_equipment(item):
                self.log("Giữ trang bị vừa nhặt có set/sao hoặc chỉ số chưa biết: " + self._item_label(item))
                return
            if self._pending_item_action:
                self.log("Giữ trang bị vừa nhặt: đang chờ thao tác vật phẩm khác")
                return
            self.log("Tự bỏ trang bị vừa nhặt không có set kích hoạt và không có sao: " + self._item_label(item))
            self.item_action("throw", "bag", item["id"], item["slot"], self._item_token(item))

    def request_box(self) -> None:
        if self.status != "running":
            raise ValueError("Bot phải đang chạy để mở rương")
        home = 21 + self.gender
        if self.map_id != home:
            raise ValueError(f"Rương chỉ mở được ở {self._map_label(home)}; bot đang ở {self._map_label(self.map_id)}")
        npc = self.npcs.get(3)
        if npc is None or not self._near_npc(npc):
            raise ValueError("Bot cần đứng gần rương đồ trong nhà")
        self._send(33, struct.pack(">h", 3))
        self.log("Mở rương đồ để tải vật phẩm")

    def request_skip_quest(self) -> None:
        if self.status != "running" or not self._ready:
            raise ValueError("Bot cần vào game trước khi bỏ qua nhiệm vụ")
        task_id = self.task.get("task_id")
        if task_id is None:
            raise ValueError("Chưa nhận được nhiệm vụ hiện tại từ server")
        with self._lock:
            if self._skip_quest_id is not None:
                raise ValueError("Bot đang chờ bỏ qua nhiệm vụ")
            self._skip_quest_id = task_id
            self._skip_quest_due = 0
            self._skip_quest_sent = False
            self._next_action = 0
            self.error = ""
            if self.config.mode == "ai":
                self._ai_goal = "quest"
                self._ai_goal_until = 0
                self._ai_action_cooldown["goal:farm"] = time.monotonic() + 300
        self.log(f"Yêu cầu bỏ qua nhiệm vụ {task_id}; bot sẽ về nhà trước")

    def _reset_session(self) -> None:
        self._clear_preview()
        self._ready = self._client_ok = self._finish_sent = False
        self._auth_phase = ""
        self._registration_checked = False
        self._connected_at = 0
        self._next_action = self._next_stat = self._next_heal = 0
        self._stat_batches.clear()
        self._maxed_stats.clear()
        self._next_shop = 0
        self._shop_phase = self._shop_attempts = self._trade_phase = 0
        self._quest_step_done = ""
        self._quest_request_due = 0
        self._travel_goal = self._travel_map = -1
        self._travel_attempts = 0
        self._travel_next = 0
        self._travel_step = None
        self._travel_phase = ""
        self._travel_npc = self._travel_menu = -1
        self._travel_blocked.clear()
        self._travel_progress_at = self._travel_last_distance = 0
        self._empty_maps.clear()
        self._focused_mob = None
        self._mob_attack_watch.clear()
        self._skill_ready_at.clear()
        self._pick_retry_at.clear()
        self._ai_selected_skill = -1
        self._quest_target_templates.clear()
        self._recovering = False
        self._recover_hp_target = False
        self._recover_mp_target = False
        self._recover_due = 0
        self._pending_recovery_bean = None
        self._stamina_recovery = False
        self._stamina_return_map = -1
        self._stamina_shop_phase = 0
        self._stamina_shop_next = 0
        self._stamina_shop_attempts = 0
        self._stamina_shop_before = -1
        self._stamina_shop_target = 0
        self._stamina_retry_after = 0
        self._tree_peas = -1
        self._tree_seconds = 0
        self._tree_menu_open = False
        self._harvest_attempts = 0
        self.player_id = 0
        self.character = ""
        self.appearance = None
        self.bag_capacity = self.box_capacity = 0
        self.gender = self.config.gender
        self.learned_skill_ids.clear()
        self.hp = self.mp = self.max_hp = self.max_mp = 0
        self.stamina = self.max_stamina = 0
        self.gold = self.gems = self.power = self.potential = 0
        self.damage = self.defense = 0
        self.base_hp = self.base_mp = self.base_damage = self.base_defense = 0
        self.home_map = self.map_id = -1
        self.clan_id = -1
        self.clan = dict(role=-1, name="", members={}, count=0, capacity=0)
        self._coop_order = None
        self._coop_origin_map = -1
        self._coop_due = 0
        self._clan_flags.clear()
        self._pvp_target = None
        self._pvp_ready = False
        self._pvp_won.clear()
        self._transport_ack_due = 0
        self._mabu_points = 0
        self._flag = 0
        self.mobs, self.npcs, self.items, self.bag, self.bag_slots, self.box_slots, self.shop, self.task = {}, {}, {}, {}, {}, {}, {}, {}
        self.bag_details = self.box_details = self.worn_details = {}
        self._pending_item_action = None
        self._pending_loot = None
        self._filter_queue.clear()
        self._filtering = False
        self._full_bag_filter_due = 0.0
        self._full_bag_filter_state = None
        self._bag_storage = None
        self._discard_queue.clear()
        self._discarding = False
        self._activation_cleanup = None

    def _run(self) -> None:
        while not self._stop.is_set():
            self._reset_session()
            with self._lock:
                self.status = "connecting"
            self.set_action("Kết nối lại server" if self._reconnect_attempt else "Kết nối server")
            try:
                with socket.create_connection((self.config.host, self.config.port), timeout=5) as sock:
                    self._socket = sock
                    self._connected_at = time.monotonic()
                    sock.settimeout(0.4)
                    self._wire = Wire(sock)
                    self._send(-27)
                    self.log(f"Đã kết nối {self.config.host}:{self.config.port}; chờ khóa phiên")
                    while not self._stop.is_set():
                        # Wake for movement/combat deadlines even on a quiet map.
                        delay = self._next_action - time.monotonic()
                        sock.settimeout(max(0.02, min(0.4, delay)) if self._ready else 0.4)
                        try:
                            command, payload = self._wire.read()
                            self.last_packet = time.time()
                            self._packet(command, payload)
                        except socket.timeout:
                            pass
                        self._tick()
            except AuthenticationError as exc:
                if not self._stop.is_set():
                    with self._lock:
                        self.error = str(exc)
                        self.status = "error"
                    self.log("Lỗi xác thực: " + str(exc), "error")
                    self.set_action("Đăng nhập thất bại")
                break
            except (OSError, ConnectionError) as exc:
                if self._stop.is_set():
                    break
                self._reconnect_attempt += 1
                delay = min(30, 2 ** min(self._reconnect_attempt, 5))
                with self._lock:
                    self.error = str(exc)
                    self.status = "reconnecting"
                self.log(f"Mất kết nối: {exc}; sẽ thử lại sau {delay} giây (lần {self._reconnect_attempt})", "error")
                self.set_action(f"Chờ kết nối lại sau {delay} giây")
                if self._stop.wait(delay):
                    break
            except Exception as exc:
                if not self._stop.is_set():
                    with self._lock:
                        self.error = str(exc)
                        self.status = "error"
                    self.log("Bot dừng vì lỗi: " + str(exc), "error")
                    self.set_action("Lỗi bot")
                break
            finally:
                self._socket = None
                self._wire = None
                self._ready = False
        if self._stop.is_set():
            with self._lock:
                self.status = "stopped"
            self.set_action("Đã dừng")

    def _packet(self, command: int, payload: bytes) -> None:
        try:
            reader = Reader(payload)
            if command == -27:
                self._wire.accept_key(payload)
                self._send(-29, bytes([2, 1, 1, 0]) + struct.pack(">ii", 640, 360) +
                           bytes([1, 0]) + java_utf("Python|2.3.1"))
                if self.config.auto_register:
                    self._register()
                else:
                    self._login()
            elif command == -87:
                self._item_catalog["parts"] = parse_part_update(payload)
            elif command == 66:
                name, count = reader.utf(), reader.u8()
                if name in self._item_catalog.get("named", {}):
                    self._item_catalog["named"][name] = count
            elif command == -28:
                kind = reader.u8()
                if kind == 4 and not self._finish_sent:
                    self._finish_sent = True
                    self._send(-38)
                    self.set_action("Tải nhân vật")
                    self.log("Server xác nhận phiên; đã gửi FINISH_UPDATE")
                elif kind == 8:
                    items, options = parse_item_update(payload)
                    self._item_catalog["items"].update(items)
                    self._item_catalog["options"].update(options)
            elif command == -30:
                self._subcommand(payload)
            elif command == -103 and reader.u8() == 1:
                actor_id, flag = reader.i32(), reader.u8()
                if actor_id == self.player_id:
                    self._flag = flag
                elif actor_id in self._actors:
                    self._actors[actor_id]["flag"] = flag
            elif command == -115:
                reader.utf()
                self._mabu_points = reader.i16()
            elif command == -105:
                seconds, effect = reader.i16(), reader.i8()
                if effect != -1:
                    self._transport_ack_due = time.monotonic() + max(1, seconds)
                    self._travel_next = self._transport_ack_due + 10
            elif command == -53:
                self.clan = parse_clan(payload)
                self.clan_id = self.clan["id"]
            elif command == -61:
                if reader.i32() == self.player_id:
                    self.clan_id = reader.i32()
            elif command == -46 and reader.u8() == 1:
                self._clan_flags = [dict(id=reader.u8(), name=reader.utf(), gold=reader.i32(), gems=reader.i32())
                                    for _ in range(reader.u8())]
                self._quest_request_due = 0
            elif command == -57:
                reader.utf()
                clan_id = reader.i32()
                if ((self._cooperation and self._cooperation.accepts_clan(self, clan_id))
                        or (not self._cooperation and (self.task.get("task_id"), self.task.get("index")) == (12, 0))):
                    self._send(-57, b"\x01" + struct.pack(">i", clan_id))
                    self._quest_request_due = time.monotonic() + 10
            elif command == 2 and self._auth_phase == "login":
                self._character_name = character_nickname(self.config)
                self._send(-28, bytes([2]) + java_utf(self._character_name) + bytes([self.config.gender, (64, 9, 6)[self.config.gender]]))
                self.set_action("Tạo nhân vật")
                self.log(f"Tài khoản chưa có nhân vật; đã gửi tạo nhân vật {self._character_name}")
            elif command == -42:
                stats = parse_stats(payload)
                with self._lock:
                    for key, value in stats.items():
                        setattr(self, key, value)
            elif command == -68:
                stamina = reader.i16()
                previous_stamina = self.stamina
                self.stamina = stamina
                if self._stamina_recovery and stamina != previous_stamina:
                    self.log(f"Thể lực: {stamina}/{self.max_stamina}")
            elif command == -69:
                self.max_stamina = reader.i16()
            elif command == -24:
                data = parse_map(payload)
                with self._lock:
                    self.map_id, self.map_name, self.zone = data["map_id"], data["map_name"], data["zone"]
                    self.tile_set = data["tile_set"]
                    self.background = data["background"]
                    self._actors.clear()
                    self._last_attack = {}
                    if self.home_map < 0:
                        self.home_map = self.map_id
                    self.x, self.y = data["x"], data["y"]
                    self.mobs, self.npcs, self.items = data["mobs"], data["npcs"], data["items"]
                    self.shop = {}
                    self._focused_mob = None
                    self._mob_attack_watch.clear()
                    self._pick_retry_at.clear()
                    self._pending_loot = None
                    self._karin_boss_id = None
                    self.waypoints = data["waypoints"]
                    self._ready = True
                    self._auth_phase = "ready"
                    self.status = "running"
                    self.error = ""
                    self._reconnect_attempt = 0
                    self._travel_attempts = 0
                    self._travel_map = self.map_id
                    self._travel_step = None
                    self._travel_phase = ""
                    self._travel_npc = self._travel_menu = -1
                self._send(-39)
                if not self._client_ok:
                    self._client_ok = True
                    self._send(-28, bytes([13]))
                    with ITEM_CATALOG_LOCK:
                        request_catalog = time.monotonic() - self._item_catalog["requested_at"] >= 30
                        if request_catalog:
                            self._item_catalog["requested_at"] = time.monotonic()
                    if request_catalog:
                        self._send(-28, bytes([8]))
                        self._send(-87)
                self._shop_phase = 0
                self.log(f"Vào {self._map_label(self.map_id)}, khu {self.zone}; {len(self.mobs)} quái")
            elif command == 46:
                with self._lock:
                    self.x, self.y = reader.i16(), reader.i16()
            elif command == -7:
                moving_id, moving_x, moving_y = reader.i32(), reader.i16(), reader.i16()
                with self._lock:
                    if moving_id in self._actors:
                        self._actors[moving_id] = dict(self._actors[moving_id], x=moving_x, y=moving_y)
                if moving_id == self._karin_boss_id:
                    self._karin_boss_pos = (moving_x, moving_y)
                elif moving_id == -10251003 - self.player_id:
                    self._tau_boss_pos = (moving_x, moving_y)
            elif command == 32:
                npc_id, menu_text = reader.i16(), reader.utf()
                option_count = reader.u8()
                options = [reader.utf() for _ in range(option_count)]
                labels = [" ".join(option.casefold().split()) for option in options]
                if (npc_id == 5 and self.task.get("task_id") == 30 and self.map_id == 120
                        and self.task.get("index") == 6
                        and "trận chiến đã kết thúc" in menu_text.casefold() and labels == ["ok"]):
                    self._send(32, struct.pack(">hb", npc_id, 0))
                    return
                if (npc_id == 5 and self.task.get("task_id") == 30 and 114 <= self.map_id <= 119
                        and labels == ["ok"] and self._mabu_points >= 20
                        and self.map_id not in QUEST_BOSS_RULES.get(
                            (30, self.task.get("index")), (None, None, ()))[2]):
                    self._send(32, struct.pack(">hb", npc_id, 0))
                    self._mabu_points = 0
                    self._quest_request_due = 0
                    return
                if npc_id == 23 and ((self.task.get("task_id"), self.task.get("index")) == (18, 1)
                                     or self._coop_order and self._coop_order["kind"] == "tournament"):
                    selected = next((i for i, label in enumerate(labels) if label in ("đăng kí", "đăng ký")), None)
                    if selected is None:
                        selected = next((i for i, label in enumerate(labels) if label.startswith("giải ") and "(" in label), None)
                    if selected is not None:
                        self._send(32, struct.pack(">hb", npc_id, selected))
                    elif self._cooperation and self._coop_order and self._coop_order["kind"] == "tournament":
                        self._cooperation.defer(self._coop_order["leader"], time.monotonic() + 60)
                    self._quest_request_due = time.monotonic() + 60
                    self.set_action("Chờ giải đại hội bắt đầu hoặc mở đăng ký phù hợp sức mạnh")
                    return
                if (npc_id == 5 and self._pvp_target is not None
                        and (self.task.get("task_id"), self.task.get("index")) == (16, 0)
                        and options and "vàng" in labels[0] and self.gold >= 1000000):
                    self._send(32, struct.pack(">hb", npc_id, 0))
                    self.log(f"Thách đấu: chọn cược thấp nhất với ID {self._pvp_target}")
                    self._quest_request_due = time.monotonic() + 15
                    return
                if (npc_id == 18 and self.map_id == 46 and self.task.get("task_id") == 10
                        and self.task.get("index") == 0):
                    labels = [option.casefold().replace("\n", " ") for option in options]
                    selected = next((index for index, label in enumerate(labels)
                                     if "đồng ý" in label and "giao đấu" in label), None)
                    if selected is None:
                        selected = next((index for index, label in enumerate(labels)
                                         if "thách đấu" in label and "thần mèo" in label), None)
                    if selected is not None:
                        self._send(32, struct.pack(">hb", npc_id, selected))
                        self._quest_request_due = time.monotonic() + 10
                        if "đồng ý" in labels[selected] and "giao đấu" in labels[selected]:
                            signed_id = ((self.player_id + 128) % 256) - 128
                            self._karin_boss_id = -351003 - signed_id
                            self._karin_boss_pos = (420, 408)
                            self._karin_boss_due = time.monotonic() + 60
                        self.set_action("Chọn thách đấu Thần Mèo Karin")
                        return
                step = self._travel_step
                if (step and step[2] == "spaceship" and self._travel_phase == "menu"
                        and npc_id == self._travel_npc):
                    route = MOVEMENT.next_step(self.map_id, self._travel_goal, set(self._travel_blocked), self.gender,
                                               task_id=self._travel_task_id())
                    if route and route.get("labels"):
                        self._travel_menu = next((index for index, label in enumerate(labels)
                                                  if all(word in label for word in route["labels"])), -1)
                        if npc_id == 25 and self._travel_menu < 0:
                            self._travel_menu = next((i for i,label in enumerate(labels) if label == "tham gia"),-1)
                    if 0 <= self._travel_menu < option_count:
                        self._send(32, struct.pack(">hb", npc_id, self._travel_menu))
                        self._travel_phase = "wait"
                        self._travel_next = time.monotonic() + 8
                        self.set_action(f"Đã chọn tàu từ {self._map_label(step[0])} tới {self._map_label(step[1])}")
                    else:
                        self._block_travel_step(time.monotonic(), "Menu tàu không có lựa chọn đích")
            elif command == 38:
                if self._travel_step and self._travel_step[2] == "spaceship" and self._travel_phase == "menu":
                    npc_id = reader.i16()
                    notice = reader.utf() if reader.pos < len(payload) else "NPC không mở menu tàu"
                    if "cứu đứa bé" in notice.casefold():
                        reason = "Tàu liên hành tinh đang khóa trong Nhiệm vụ giải cứu"
                    else:
                        reason = f"NPC {npc_id} không mở menu tàu: {notice[:100]}"
                    self._block_travel_step(time.monotonic(), reason)
            elif command == -9:
                mob_id, hp = reader.u8(), reader.i32()
                with self._lock:
                    if mob_id in self.mobs:
                        mob = self.mobs[mob_id]
                        if mob.hp != hp:
                            self._mob_attack_watch[mob_id] = (hp, time.monotonic())
                        mob.hp = hp
            elif command == -12:
                mob_id = reader.u8()
                reader.raw(5)  # damage and critical flag
                with self._lock:
                    if mob_id in self.mobs:
                        self.mobs[mob_id].hp = 0
                    self.kills += 1
                    self._mob_attack_watch.pop(mob_id, None)
                    if self._focused_mob == mob_id:
                        self._focused_mob = None
                        self._next_action = min(self._next_action, time.monotonic() + 0.12)
                for _ in range(reader.u8()):
                    item_map_id, item_id = reader.u16(), reader.u16()
                    x, y, owner = reader.i16(), reader.i16(), reader.i32()
                    self.items[item_map_id] = ItemMap(item_map_id, item_id, x, y, owner)
                self.log(f"Quái {mob_id} chết; vật phẩm trên map: {len(self.items)}")
            elif command == -13:
                mob_id, template, level, hp = reader.u8(), reader.u8(), reader.u8(), reader.i32()
                with self._lock:
                    if mob_id in self.mobs:
                        mob = self.mobs[mob_id]
                        if mob.hp != hp:
                            self._mob_attack_watch[mob_id] = (hp, time.monotonic())
                        mob.hp = hp
                        mob.status = 5
                        mob.max_hp = hp
                        self.mobs[mob_id].template_id = template
                        self.mobs[mob_id].boss_level = level
            elif command == -5:
                self._quest_boss_player_packet(reader)
            elif command == -6:
                with self._lock:
                    self._actors.pop(reader.i32(), None)
            elif command == -8:
                actor = self._actors.get(reader.i32())
                if actor:
                    actor["hp"] = 0
            elif command == -59:
                if reader.u8() == 3:
                    challenger, gold = reader.i32(), reader.i32()
                    accepted = (self._cooperation.accepts_pvp(self, challenger) if self._cooperation else
                                (self.task.get("task_id"), self.task.get("index")) == (16, 0))
                    if accepted and 0 <= gold <= 1000000 and self.gold >= gold:
                        self._pvp_target = challenger
                        self._send(-59, struct.pack(">BBi", 1, 0, challenger))
                        self.log(f"Thách đấu: nhận lời mời từ ID {challenger}, cược {gold} vàng")
            elif command == 31:
                owner, active = reader.i32(), reader.u8()
                if owner == self.player_id:
                    pet = None
                    if active:
                        icon, mode = reader.i16(), reader.u8()
                        frames = list(reader.raw(reader.u8()))
                        width, height = reader.i16(), reader.i16()
                        if icon >= 0:
                            pet = dict(icon=icon, frames=frames, width=width, height=height)
                    with self._lock:
                        self._pet_follow = pet
            elif command == -64:
                owner, back = reader.i32(), reader.u8()
                if owner == self.player_id:
                    self._back_id = back
                flags = self._item_catalog.setdefault("flags", {})
                if back < 201 and back not in flags:
                    flags[back] = []
                    self._send(-63, bytes([back]))
            elif command == -63:
                back, count = reader.u8(), reader.u8()
                self._item_catalog.setdefault("flags", {})[back] = [reader.i16() for _ in range(count)]
            elif command == 68:
                item_map_id, item_id = reader.u16(), reader.u16()
                x, y, owner_id = reader.i16(), reader.i16(), reader.i32()
                if owner_id == -2 and reader.pos + 2 <= len(payload):
                    reader.u16()  # range for items shared with everyone
                item = ItemMap(item_map_id, item_id, x, y, owner_id)
                with self._lock:
                    self.items[item_map_id] = item
                item_name = ROUTES.item_names.get(item_id, f"vật phẩm ID {item_id}")
                self.log(f"Vật phẩm rơi: {item_name} (ID vật phẩm trên map: {item_map_id}, chủ sở hữu {owner_id})")
            elif command in (-21, -20):
                item_map_id = reader.u16()
                with self._lock:
                    self.items.pop(item_map_id, None)
                    self._pick_retry_at.pop(item_map_id, None)
                    if command == -20:
                        self.picks += 1
                        if self._pending_loot and self._pending_loot["map_item_id"] == item_map_id:
                            self._pending_loot["confirmed"] = True
                if command == -20:
                    self.log(f"Nhặt vật phẩm có ID trên map: {item_map_id}")
                    self._filter_picked_equipment()
            elif command == -36:
                if reader.u8() == 0:
                    slots: dict[int, int] = {}
                    details: dict[int, dict] = {}
                    capacity = reader.u8()
                    bag = read_items(reader, slots, details, capacity=capacity)
                    old_grapes = self.bag.get(GREEN_GRAPE_ID, 0)
                    new_grapes = bag.get(GREEN_GRAPE_ID, 0)
                    with self._lock:
                        self.bag = bag
                        self.bag_slots = slots
                        self.bag_details = details
                        self.bag_capacity = capacity
                        if self._pending_loot:
                            self._pending_loot["bag_seen"] = True
                    if self._stamina_recovery and new_grapes > old_grapes:
                        bought = new_grapes - old_grapes
                        self.purchases += bought
                        self.log(f"Mua Nho xanh thành công: +{bought}, trong túi {new_grapes}")
                    elif self._stamina_recovery and new_grapes < old_grapes:
                        self.log(f"Đã dùng Nho xanh: còn {new_grapes}")
                    recovery_bean = self._pending_recovery_bean
                    if recovery_bean:
                        item_id, count_before, level = recovery_bean
                        if bag.get(item_id, 0) < count_before:
                            self._pending_recovery_bean = None
                            self.log(f"Server xác nhận đã ăn đậu thần cấp {level}; còn {bag.get(item_id, 0)} hạt")
                    self._advance_item_transfer()
                    pending = self._pending_item_action
                    if pending and pending["action"] in ("use", "throw"):
                        current = details.get(pending["slot"])
                        if "batch_total" in pending:
                            total = sum(item["count"] for item in details.values()
                                        if self._item_token(item) == self._item_token(pending["item"]))
                            if pending.get("accepted") and total == pending["batch_total"] - pending["item"]["count"]:
                                self._pending_item_action = None
                            elif total != pending["batch_total"]:
                                self._pending_item_action = None
                                self._stop_discard("Đã dừng bỏ đồ: số lượng vật phẩm thay đổi ngoài dự kiến")
                        elif (current is None or self._item_token(current) != self._item_token(pending["item"])
                                or current["count"] < pending["item"]["count"]):
                            self._pending_item_action = None
                    self._filter_picked_equipment()
            elif command == -37:
                if reader.u8() == 0:
                    head_id = reader.i16()
                    details: dict[int, dict] = {}
                    read_items(reader, details=details)
                    with self._lock:
                        self.worn_details = details
                        self.head_id = head_id
                        self.appearance = None
                    pending = self._pending_item_action
                    if (pending and pending["action"].startswith("take_")
                            and any(self._item_token(item) == self._item_token(pending["item"])
                                    for item in details.values())):
                        self._pending_item_action = None
                        self.log("Server chuyển trang bị từ rương lên người: " + self._item_label(pending["item"]))
            elif command == -35:
                if reader.u8() == 0:
                    slots: dict[int, int] = {}
                    details: dict[int, dict] = {}
                    capacity = reader.u8()
                    read_items(reader, slots, details, capacity=capacity)
                    with self._lock:
                        self.box_slots = slots
                        self.box_details = details
                        self.box_capacity = capacity
                        if self._activation_cleanup:
                            self._activation_cleanup["box_ready"] = True
                        if self._bag_storage and self._bag_storage["phase"] == "box":
                            self._bag_storage["box_ready"] = True
            elif command == -90:
                if reader.i8() == 1 and reader.i32() == self.player_id:
                    with self._lock:
                        self.appearance = (reader.i16(), reader.i16(), reader.i16())
            elif command == -43:
                kind, where, slot = reader.u8(), reader.u8(), reader.u8()
                prompt = reader.utf() if reader.pos < len(payload) else ""
                pending = self._pending_item_action
                if (pending and pending.get("where") == where and pending.get("slot") == slot
                        and time.monotonic() < pending["deadline"]):
                    current = self.bag_details.get(slot) if where == 1 else self.worn_details.get(slot)
                    if (current is None or self._item_token(current) != self._item_token(pending["item"])
                            or "batch_total" in pending and current["count"] != pending["item"]["count"]):
                        self._pending_item_action = None
                        self._item_feedback = "Ô vật phẩm đã thay đổi; đã hủy xác nhận"
                        self.log(self._item_feedback)
                        if self._discarding:
                            self._stop_discard("Đã dừng bỏ đồ: vật phẩm thay đổi trước khi xác nhận")
                    elif (pending.get("activation_cleanup")
                          and (self._weaker_activation_items().get(("bag", slot)) or {}).get("token") != self._item_token(current)):
                        self._pending_item_action = None
                        self._stop_discard("Đã hủy bỏ đồ: không còn món tốt hơn trong đồ đang mặc, hành trang hoặc rương")
                    elif ((kind, pending["action"]) in ((1, "throw"), (0, "use"))
                          and not pending.get("accepted")):
                        pending["accepted"] = True
                        self._send(-43, bytes([2 if kind == 1 else 3, where, slot]))
                        self.log(f"Gửi xác nhận {'bỏ' if kind == 1 else 'dùng'} {self._item_label(current)}")
                elif prompt:
                    self.log("Server yêu cầu xác nhận vật phẩm: " + prompt[:160])
            elif command == -34:
                kind = reader.u8()
                if kind == 0:
                    reader.raw(2)
                    reader.utf()
                    reader.raw(5)
                    with self._lock:
                        self._tree_peas = reader.i16()
                        reader.raw(2)
                        reader.utf()
                        self._tree_seconds = reader.i32()
                    self.log(f"Cây đậu có {self._tree_peas} hạt")
                elif kind == 1:
                    with self._lock:
                        self._tree_menu_open = reader.utf().startswith("Thu")
                elif kind == 2:
                    with self._lock:
                        self._tree_peas = reader.i16()
                        self._tree_seconds = reader.i32()
                    self.log(f"Thu hoạch xong; cây còn {self._tree_peas} hạt")
            elif command == 40:
                task = parse_task(payload)
                # The server template still resolves MAP_VACH_NUI to 39–41, which
                # are dead ends without the baby item. Keep the quest on the
                # planet where this character currently is (including saved map).
                if task["task_id"] == 3 and task["index"] == 1 and task["index"] < len(task["steps"]):
                    task["steps"][task["index"]]["map_id"] = 42 + self._planet_index()
                # The server DB stores map 0 for this race-specific flying-mob
                # step, so route directly to each planet's intended hunting map.
                if task["task_id"] == 7:
                    gender = self.gender if self.gender in (0, 1, 2) else self.config.gender
                    for step_index, step in enumerate(task["steps"]):
                        if step_index == 0:
                            step["map_id"] = -1
                        elif step_index == 1:
                            step["map_id"] = (3, 11, 17)[gender]
                        elif step_index == 2:
                            step["map_id"] = (0, 7, 14)[gender]
                            step["npc_id"] = 7 + gender
                        elif step_index == 3:
                            step["map_id"] = 21 + gender
                            step["npc_id"] = HOME_NPC_IDS[gender]
                with self._lock:
                    self.task = task
                    self._quest_step_done = ""
                    self._quest_request_due = 0
                    self._quest_search = 0
                self.log(f"Nhiệm vụ {task['task_id']}: {task['name']} (bước {task['index']})")
            elif command == 41:
                with self._lock:
                    self.task["index"] = self.task.get("index", 0) + 1
                    self.task["count"] = 0
                    self._quest_step_done = ""
                    self._quest_request_due = 0
                    self._quest_search = 0
                self.log("Nhiệm vụ sang bước " + str(self.task["index"]))
            elif command == 43:
                with self._lock:
                    self.task["count"] = reader.i16()
                    if self.task.get("task_id") == 16 and self._pvp_target is not None:
                        self._pvp_won.add(self._pvp_target)
                        self._pvp_target = None
            elif command == -44:
                with self._lock:
                    self.shop = parse_shop(payload)
                    if self._ai_shop_goal:
                        self._ai_next = 0
                self.log(f"Shop mở: {len(self.shop)} món")
            elif command == -86:
                self._trade_packet(reader)
            elif command == -17:
                with self._lock:
                    self.hp = 0
                self.log("Nhân vật đã chết")
                self._record_death(time.monotonic())
            elif command == 6:
                with self._lock:
                    self.gold = reader.i64()
                    self.gems = reader.i32()
            elif command == -3:
                kind, amount = reader.u8(), reader.i32()
                with self._lock:
                    if kind in (0, 2):
                        self.power += amount
                    if kind in (1, 2):
                        self.potential += amount
            elif command in (-25, -26, -70):
                try:
                    if command == -70:
                        reader.i16()  # Announcement icon, including account activation errors.
                    notice = reader.utf()
                    self.log("Server: " + notice[:200])
                    lowered_notice = notice.casefold()
                    for stat, label in enumerate(("hp", "ki", "sức đánh", "giáp")):
                        if lowered_notice == f"{label} của bạn đã đạt mức tối đa":
                            previous = self._stat_batches.get(stat)
                            base = (self.base_hp, self.base_mp, self.base_damage, self.base_defense)[stat]
                            # A large batch can cross the cap while smaller ones
                            # still fit. Only stop after even one point is refused.
                            if previous and previous[0] == base and previous[1] == 1:
                                self._maxed_stats.add(stat)
                                self.log(f"Ngưng cộng {label}: đã đạt mức tối đa")
                    if lowered_notice == "giới hạn sức mạnh của bạn đã được tăng lên 1 bậc":
                        self._maxed_stats.clear()
                        self._stat_batches.clear()
                    if (self._cooperation and self._coop_order and self._coop_order["kind"] == "pvp"
                            and "kích hoạt" in lowered_notice
                            and ("thách đấu" in lowered_notice or "đối thủ chưa kích hoạt" in lowered_notice)):
                        self._cooperation.defer(self._coop_order["leader"], time.monotonic() + 60,
                                                "Thách đấu bị server chặn: tài khoản chưa kích hoạt")
                    if (self._travel_step and self._travel_phase in ("menu", "wait")
                            and any(message in lowered_notice for message in (
                                "không thể đến khu vực này", "từ chối vận chuyển",
                                "không thể di chuyển tới", "không thể di chuyển đến",
                            ))):
                        self._block_travel_step(
                            time.monotonic(), f"Đường tới {self._map_label(self._travel_step[1])} bị server từ chối"
                        )
                    if self._pending_item_action:
                        self._item_feedback = notice[:200]
                    self._auth_notice(notice)
                except (ValueError, UnicodeError):
                    self.log(f"Server thông báo cmd {command}")
        except (ValueError, UnicodeError) as exc:
            self.log(f"Không đọc được cmd {command} ({len(payload)} bytes, vị trí {reader.pos}): {exc}", "error")

    def _register(self) -> None:
        if not 4 <= len(self.config.username) <= 18 or not 5 <= len(self.config.password) <= 18:
            raise AuthenticationError("Đăng ký yêu cầu tài khoản 4–18 và mật khẩu 5–18 ký tự")
        self._auth_phase = "register"
        self._send(42, java_utf("") * 7 + java_utf(self.config.username) + java_utf(self.config.password))
        self.set_action("Kiểm tra tài khoản")
        self.log("Đã gửi kiểm tra/đăng ký tài khoản")

    def _login(self) -> None:
        self._auth_phase = "login"
        self._send(-29, bytes([0]) + java_utf(self.config.username) +
                   java_utf(self.config.password) + java_utf("2.3.1") + bytes([0]))
        self.set_action("Đăng nhập")
        self.log("Đã gửi đăng nhập" + (" sau khi kiểm tra tài khoản" if self._registration_checked else ""))

    def _auth_notice(self, notice: str) -> None:
        if self._auth_phase == "register":
            if "Đăng ký thành công" in notice:
                self.log("Đăng ký tài khoản mới thành công")
            elif "Tài khoản đã tồn tại" in notice:
                self.log("Tài khoản đã tồn tại; chuyển sang đăng nhập")
            else:
                raise AuthenticationError("Đăng ký thất bại: " + notice)
            self._registration_checked = True
            self._login()
        elif self._auth_phase == "login" and "Thông tin tài khoản hoặc mật khẩu không chính xác" in notice:
            raise AuthenticationError("Tài khoản đã tồn tại nhưng mật khẩu không đúng" if self._registration_checked else notice)

    def _subcommand(self, payload: bytes) -> None:
        reader = Reader(payload)
        sub = reader.i8()
        if sub == 0:
            info = parse_player(payload)
            with self._lock:
                for key, value in info.items():
                    if key == "skill_ids":
                        self.learned_skill_ids = set(value)
                    else:
                        setattr(self, key, value)
            self.log(f"Nhân vật {self.character} (ID {self.player_id}) đã vào game")
        elif sub == 4:
            with self._lock:
                self.gold = reader.i64()
                self.gems = reader.i32()
                self.hp, self.mp = reader.i32(), reader.i32()
        elif sub == 5:
            with self._lock:
                self.hp = reader.i32()
        elif sub == 6:
            with self._lock:
                self.mp = reader.i32()
        elif sub == 7:
            self._quest_boss_player_packet(reader)
        elif sub == 35:
            actor_id, pk = reader.i32(), reader.u8()
            if actor_id == self.player_id:
                self._pvp_ready = pk == 3
            elif actor_id in self._actors:
                self._actors[actor_id]["pk"] = pk
        elif sub == 15:
            actor_id, hp, mp = reader.i32(), reader.i32(), reader.i32()
            if actor_id == self.player_id:
                with self._lock:
                    self.hp, self.mp = hp, mp
            elif actor_id in self._actors:
                self._actors[actor_id]["hp"] = hp
        elif sub in (23, 62):
            skill_id = reader.u16()
            template_id = ROUTES.skills_by_id.get(skill_id, {}).get("template_id")
            with self._lock:
                if template_id is not None:
                    self.learned_skill_ids = {old for old in self.learned_skill_ids
                                              if ROUTES.skills_by_id.get(old, {}).get("template_id") != template_id}
                self.learned_skill_ids.add(skill_id)
                self._ai_next = 0
            self.log(f"Đã học kỹ năng {ROUTES.skills_by_id.get(skill_id, {}).get('name', skill_id)}")

    def _quest_boss_player_packet(self, reader: Reader) -> None:
        actor = parse_actor(reader)
        with self._lock:
            self._actors[actor["id"]] = {**self._actors.get(actor["id"], {}), **actor}
        if self.task.get("task_id") != 10 or self.task.get("index") not in (0, 1):
            return
        player_id, name, x, y = actor["id"], actor["name"], actor["x"], actor["y"]
        signed_id = ((self.player_id + 128) % 256) - 128
        if (self.map_id == 46 and self.task.get("index") == 0
                and player_id == -351003 - signed_id and name.casefold() == "karin"):
            self._karin_boss_id = player_id
            self._karin_boss_pos = (x, y)
            self._karin_boss_due = time.monotonic() + 60
            self.log("Thần Mèo Karin đã xuất hiện; bắt đầu thách đấu")
        elif (self.map_id == 47 and self.task.get("index") == 1
              and player_id == -10251003 - self.player_id
              and name.casefold() == "tàu pảy pảy"):
            self._tau_boss_pos = (x, y)
            self.log("Tàu Pảy Pảy đã xuất hiện ở Rừng Karin")

    def _clear_preview(self) -> None:
        self._actors.clear()
        self._pet_follow = None
        self._back_id = 255
        self.aura_id = self.set_effect_id = self.hat_id = -1
        self._last_attack = {}

    def _task_title(self) -> str:
        index = self.task.get("index", -1)
        steps = self.task.get("steps", [])
        return steps[index].get("title", "") if 0 <= index < len(steps) else ""

    @staticmethod
    def _npc_label(npc_id: int) -> str:
        name = ROUTES.npc_names.get(npc_id)
        return f"{name} (ID: {npc_id})" if name else f"NPC (ID: {npc_id})"

    def _map_label(self, map_id: int) -> str:
        name = self.map_name if map_id == self.map_id and self.map_name else ROUTES.map_names.get(map_id)
        return f"{name or 'Map'} (ID: {map_id})"

    def _trade_packet(self, reader: Reader) -> None:
        action = reader.u8()
        if action == 0:
            player_id = reader.i32()
            if self.config.trade_partner > 0 and player_id == self.config.trade_partner:
                self._send(-86, bytes([1]) + struct.pack(">i", player_id))
                self.log(f"Nhận lời mời giao dịch từ {player_id}")
        elif action == 1:
            player_id = reader.i32()
            if player_id == self.config.trade_partner:
                self._trade_phase = 1
                self._trade_due = time.monotonic() + 1
                self.log(f"Mở giao dịch trống với {player_id}")
        elif action == 7:
            self._trade_phase = 0
            self.log("Giao dịch đã đóng")

    def _tick(self) -> None:
        if not self._ready:
            if self._connected_at and time.monotonic() - self._connected_at > 45:
                raise ConnectionError("Đăng nhập hoặc tải map quá 45 giây")
            return
        if self.status != "running":
            return
        now = time.monotonic()
        if self._transport_ack_due and now >= self._transport_ack_due:
            self._transport_ack_due = 0
            self._send(-105)
        if now < self._next_action:
            return
        self._next_action = now + 0.8
        if self._pending_item_action:
            if now < self._pending_item_action["deadline"]:
                return
            self._pending_item_action = None
            self._filter_queue.clear()
            self._filtering = False
            self._item_feedback = "Hết thời gian chờ thao tác vật phẩm; hãy kiểm tra lại danh sách"
            self._full_bag_filter_due = now + 30
            if self._discarding:
                self._stop_discard(self._item_feedback)
        if self._pending_loot:
            if now < self._pending_loot["deadline"]:
                self._next_action = now + 0.12
                return
            self._pending_loot = None
        if self._discarding:
            self._discard_step()
            return
        if self._trade_phase:
            self.set_action("Giao dịch trống")
            if now >= self._trade_due:
                if self._trade_phase == 1:
                    self._send(-86, bytes([5]))
                    self._trade_phase = 2
                    self._trade_due = now + 1
                else:
                    self._send(-86, bytes([7]))
                    self._trade_phase = 0
            return
        if self.hp <= 0:
            self.set_action("Về làng hồi sinh")
            self._send(-15)
            self._next_action = now + 5
            return
        if self._filtering and self._filter_bag_step():
            return
        if self._store_full_bag_step(now):
            return
        if self._auto_filter_full_bag(now):
            return
        if self._skip_quest_id is not None:
            if self.task.get("task_id") != self._skip_quest_id:
                self._skip_quest_id = None
                self._skip_quest_sent = False
                self.error = ""
                self.set_action("Đã nhận nhiệm vụ tiếp theo từ server")
                return
            home_map = 21 + self.gender
            if self.map_id != home_map:
                if now >= self._skip_quest_due:
                    self._send(-15)
                    self._skip_quest_due = now + 5
                self.set_action(f"Về {self._map_label(home_map)} để bỏ qua nhiệm vụ")
                return
            if not self._skip_quest_sent:
                self._send(126)
                self._skip_quest_sent = True
                self._skip_quest_due = now + 10
                self.set_action("Đã yêu cầu server bỏ qua nhiệm vụ; chờ nhiệm vụ tiếp theo")
                return
            if now < self._skip_quest_due:
                return
            self._skip_quest_id = None
            self._skip_quest_sent = False
            self.error = "Server chưa xác nhận bỏ qua nhiệm vụ; cần cập nhật server hỗ trợ lệnh 126"
            self.log(self.error, "error")
            self.set_action(self.error)
            return
        doing_quest = self.config.mode != "farm" and not (self.config.mode == "ai" and self._ai_goal == "farm")
        needs_potential_for_quest = doing_quest and self.task.get("task_id") == 3 and self.task.get("index") == 0
        needs_attack_for_quest = (doing_quest and self.task.get("task_id") == 29
                                  and self.task.get("index") == 0 and self.base_damage < 10000)
        stat_mode = (self._ai_stat_focus or ("balanced" if needs_potential_for_quest else "off")
                     if self.config.mode == "ai" else self.config.stat)
        if needs_attack_for_quest:
            stat_mode = "attack"
        if (stat_mode != "off" or needs_potential_for_quest or needs_attack_for_quest) and now >= self._next_stat:
            self._next_stat = now + 3
            stat_limit = (max(1, 10000 - self.base_damage)
                          if needs_attack_for_quest and self.config.stat == "off" and self.config.mode != "ai"
                          else 1000)
            self._upgrade_stat(force=needs_potential_for_quest or needs_attack_for_quest,
                               mode=stat_mode, max_points=stat_limit)
        # A character with no stamina cannot keep fighting.  Let it buy/use
        # grapes before the low-KI recovery loop sends it home for beans.
        if self.max_stamina > 0 and self.stamina <= 0 and self.hp * 100 > self.max_hp * 35:
            if self._restore_stamina(now):
                return
        sparring_helper = (self._coop_order and self._coop_order["kind"] == "pvp"
                           and self._coop_order["leader"] != self.id)
        if not sparring_helper and self._recover(now):
            return
        if self._restore_stamina(now):
            return
        if self.config.heal_item > 0 and self.bag.get(self.config.heal_item, 0) > 0 and self.max_hp and self.hp * 100 < self.max_hp * 35 and now >= self._next_heal and self.config.heal_item in self.bag_slots:
            self._send(-43, bytes([0, 1, self.bag_slots[self.config.heal_item]]))
            self._next_heal = now + 10
            self.set_action(f"Dùng vật phẩm hồi phục {self.config.heal_item}")
            return
        if self._equip_starter_gear(now):
            return
        if self._supply(now):
            return
        cooperation = self._cooperate(now)
        if cooperation is True:
            return
        if cooperation is None and self.config.mode == "ai" and self._ai_tick(now):
            return
        if cooperation is None:
            self._quest_target_templates.clear()
        doing_quest = (cooperation is None and self.config.mode != "farm"
                       and not (self.config.mode == "ai" and self._ai_goal == "farm"))
        if doing_quest and self._quest(now):
            return
        fixed_farm_map = self.config.farm_map if self.config.mode == "farm" and cooperation is None else -1
        if fixed_farm_map >= 0 and self.map_id != fixed_farm_map:
            self._travel_to(fixed_farm_map, now)
            return
        focused = self.mobs.get(self._focused_mob)
        fighting = focused is not None and focused.hp > 0 and focused.status not in (0, 1)
        owned_items = [item for item in self.items.values()
                       if item.owner_id in (-1, self.player_id)
                       and now >= self._pick_retry_at.get(item.map_id, 0)]
        quest_items = []
        quest_hunt = (self.task.get("task_id"), self.task.get("index"))
        if doing_quest and quest_hunt in QUEST_ITEM_HUNT_RULES:
            quest_item_id = QUEST_ITEM_HUNT_RULES[quest_hunt]["item"]
            quest_items = [item for item in owned_items if item.template_id == quest_item_id]
            if quest_items:
                owned_items = quest_items
        if fighting and not quest_items:
            owned_items = [item for item in owned_items
                           if abs(item.x - self.x) <= 55 and abs(item.y - self.y) <= 55]
        if owned_items:
            nearest = min(owned_items, key=lambda item: (item.x - self.x) ** 2 + (item.y - self.y) ** 2)
            if abs(nearest.x - self.x) <= 55 and abs(nearest.y - self.y) <= 55:
                self._pick_up_item(nearest, now)
                self._pick_retry_at[nearest.map_id] = now + 2
                self.set_action(f"Nhặt item {nearest.template_id}")
                self._next_action = now + 0.12
            else:
                self._move_towards(nearest.x, nearest.y)
                self.set_action(f"Đi nhặt item {nearest.template_id}")
            return
        farm_map = (fixed_farm_map if fixed_farm_map >= 0 else
                    ROUTES.best_farm_map(self.map_id, self.power, self.damage, self._empty_maps))
        if not self._quest_target_templates and farm_map is not None and farm_map != self.map_id:
            if self._travel_to(farm_map, now):
                return
        living = [mob for mob in self.mobs.values() if mob.hp > 0 and mob.status not in (0, 1) and mob.boss_level == 0]
        if not living:
            if fixed_farm_map >= 0:
                self.set_action(f"Đứng yên: chờ quái hồi sinh tại {self._map_label(fixed_farm_map)}"
                                if self.mobs else f"Map up {self._map_label(fixed_farm_map)} chưa có quái; đang chờ")
                return
            if self._quest_target_templates:
                self.set_action("Đứng yên: chờ quái nhiệm vụ hồi sinh")
                return
            if not self.mobs:
                self._empty_maps.add(self.map_id)
                farm_map = ROUTES.nearest_farm_map(self.map_id, self._empty_maps)
                if farm_map is not None:
                    self._travel_to(farm_map, now)
                    return
                self.set_action("Đứng yên: map này không có quái và chưa tìm được map farm")
            else:
                self.set_action("Đứng yên: chờ quái hồi sinh")
            return
        hp_limit = max(250, self.damage * 25)
        suitable = [mob for mob in living if mob.level <= ROUTES.player_level(self.power) + 2 and mob.max_hp <= hp_limit]
        if self._quest_target_templates:
            quest_mobs = [mob for mob in living if mob.template_id in self._quest_target_templates]
            suitable = quest_mobs
        if not suitable:
            self.set_action("Đứng yên: chờ quái phù hợp hồi sinh")
            return
        focused = next((mob for mob in suitable if mob.mob_id == self._focused_mob), None)
        target = focused or min(suitable, key=lambda mob:
                                (mob.x - self.x) ** 2 + (mob.y - self.y) ** 2)
        self._focused_mob = target.mob_id
        mob_name = ROUTES.mob_names.get(target.template_id, f"loại {target.template_id}")
        self._next_action = now + 0.12
        watch = self._mob_attack_watch.get(target.mob_id)
        stalled = watch is not None and watch[0] == target.hp and now - watch[1] >= 2
        # Match GameScr.autoPlay: move onto the mob, then attack in packet order.
        # Do not spend one slow navigation tick per 42 pixels of approach.
        if stalled or (target.x - self.x) ** 2 + (target.y - self.y) ** 2 > 40 ** 2:
            self._send(-7, bytes([0]) + struct.pack(">hh", target.x, target.y))
            self.x, self.y = target.x, target.y
        skill = self._farm_skill(now, basic_only=stalled)
        if skill is None:
            return
        template = skill["template_id"]
        if self._ai_selected_skill != template:
            self._send(34, struct.pack(">h", template))
            self._ai_selected_skill = template
        if watch is None or watch[0] != target.hp or stalled:
            self._mob_attack_watch[target.mob_id] = (target.hp, now)
        self._send(54, bytes([target.mob_id]))
        self._attack_seq += 1
        self._last_attack = {"seq": self._attack_seq, "skill": skill.get("id", (0, 14, 28)[self.gender]),
                             "template": template, "target": target.mob_id, "at": now}
        self._skill_ready_at[template] = now + max(0.12, skill["cool_down"] / 1000 + 0.025)
        self.set_action(f"Đang đánh quái {mob_name} (ID {target.mob_id}, HP {target.hp})")

    def _farm_skill(self, now: float, basic_only: bool = False) -> dict | None:
        basic = (0, 2, 4)[min(max(self.gender, 0), 2)]
        allowed = {basic} if basic_only else {basic, 17}
        if not basic_only and self.config.mode == "ai" and self._ai_selected_skill in (0, 1, 2, 3, 4, 5, 9, 17):
            allowed.add(self._ai_selected_skill)
        known = [ROUTES.skills_by_id[sid] for sid in self.learned_skill_ids
                 if sid in ROUTES.skills_by_id]
        if not known:
            # The initial player packet can precede its skill list.
            known = [ROUTES.skills_by_id.get((0, 14, 28)[min(max(self.gender, 0), 2)],
                     {"gender": self.gender, "template_id": basic, "mana_use": 1,
                      "cool_down": 500, "point": 1})]
        usable = [skill for skill in known
                  if skill["gender"] == self.gender and skill["template_id"] in allowed
                  and now >= self._skill_ready_at.get(skill["template_id"], 0)
                  and (not self.max_mp or self.mp >= skill["mana_use"])]
        return max(usable, key=lambda skill: (
            self.config.mode == "ai" and skill["template_id"] == self._ai_selected_skill,
            skill["template_id"] == 17, skill["cool_down"], skill["point"]), default=None)

    def _ai_skill_levels(self) -> dict[int, int]:
        levels: dict[int, int] = {}
        for skill_id in self.learned_skill_ids:
            skill = ROUTES.skills_by_id.get(skill_id)
            if skill and skill["gender"] == self.gender:
                template = skill["template_id"]
                levels[template] = max(levels.get(template, 0), skill["point"])
        return levels

    @staticmethod
    def _ai_book(item_id: int) -> tuple[int, int] | None:
        for first, template in SKILL_BOOK_BASES.items():
            if first <= item_id <= first + 6:
                return template, item_id - first + 1
        if item_id == 86:
            return 2, 7
        return None

    def _ai_book_usable(self, book: tuple[int, int] | None, levels: dict[int, int]) -> bool:
        if book is None or levels.get(book[0], 0) != book[1] - 1:
            return False
        return any(skill["gender"] == self.gender and skill["template_id"] == book[0]
                   and skill["point"] == book[1] and skill["power_require"] <= self.power
                   for skill in ROUTES.skills_by_id.values())

    @staticmethod
    def _ai_option_labels(options: list[dict]) -> list[str]:
        return [ROUTES.option_names.get(option["id"], f"Chỉ số {option['id']}: #")
                .replace("#", str(option["param"]))
                for option in options if ROUTES.option_names.get(option["id"], "unknown")]

    def _ai_choices(self, now: float) -> list[dict]:
        if self._ai_quest_block is not None and self._ai_goal == "quest":
            return [
                {"id": "goal:farm", "description": "Luyện sức mạnh ở bản đồ an toàn trước khi thử lại nhiệm vụ"},
                {"id": "goal:pause", "description": "Tạm dừng di chuyển và chờ đánh giá lại"},
            ]
        current_goal = {"quest": "Tiếp tục nhiệm vụ hiện tại",
                        "farm": "Tiếp tục luyện sức mạnh",
                        "pause": "Tiếp tục tạm dừng"}.get(self._ai_goal, "Tiếp tục hành động hiện tại")
        choices = [{"id": "none", "description": current_goal}]
        if self._ai_quest_block is not None:
            _, _, blocked_power = self._ai_quest_block
            if self.power >= blocked_power + max(1000, blocked_power // 4):
                choices.append({"id": "goal:quest", "description":
                                "Sức mạnh đã tăng ít nhất 25%; thử lại nhiệm vụ"})
            elif self._ai_goal == "farm":
                choices.append({"id": "goal:pause", "description": "Tạm dừng để tránh rủi ro"})
            elif self._ai_goal == "pause":
                choices.append({"id": "goal:farm", "description": "Tiếp tục luyện sức mạnh"})
        if self._ai_goal == "quest":
            if now >= self._ai_action_cooldown.get("goal:farm", 0):
                choices.append({"id": "goal:farm", "description":
                                "Tạm luyện sức mạnh bằng quái phù hợp trong 5 phút, rồi quay lại nhiệm vụ"})
        stat_costs = {"hp": self.base_hp + 1000, "mp": self.base_mp + 1000,
                      "attack": self.base_damage * 100, "def": (self.base_defense + 5) * 100000}
        stat_ids = {"hp": 0, "mp": 1, "attack": 2, "def": 3}
        available_costs = {name: cost for name, cost in stat_costs.items()
                           if stat_ids[name] not in self._maxed_stats and 0 < cost <= self.potential}
        if available_costs:
            for stat in ("attack", "hp", "mp", "def", "balanced"):
                if stat == self._ai_stat_focus:
                    continue
                if stat != "balanced" and stat_ids[stat] in self._maxed_stats:
                    continue
                choices.append({"id": f"stat:{stat}", "description":
                                f"Tập trung cộng {stat} bằng tiềm năng sau mỗi 3 giây; "
                                f"chi phí kế tiếp {stat_costs.get(stat, min(available_costs.values()))}"})
        levels = self._ai_skill_levels()
        worn_power = {ROUTES.item_types.get(item["id"]): ROUTES.item_power_require.get(item["id"], 0)
                      for item in self.worn_details.values()}
        for item_id, slot in self.bag_slots.items():
            item_type = ROUTES.item_types.get(item_id, -1)
            if (item_type in (0, 1, 2, 3, 4)
                    and ROUTES.item_genders.get(item_id, 3) in (self.gender, 3)
                    and worn_power.get(item_type, -1) <= ROUTES.item_power_require.get(item_id, 0)
                    and ROUTES.item_power_require.get(item_id, 0) <= self.power
                    and now >= self._ai_action_cooldown.get(f"equip:{item_id}", 0)):
                choices.append({"id": f"equip:{item_id}", "description":
                                f"Mặc {ROUTES.item_names.get(item_id, item_id)} từ túi; loại {item_type}; "
                                f"chỉ số {self._ai_option_labels(self.bag_details.get(slot, {}).get('options', []))}"})
            book = self._ai_book(item_id)
            if (item_type == 7 and self._ai_book_usable(book, levels)
                    and ROUTES.item_genders.get(item_id, 3) in (self.gender, 3)
                    and now >= self._ai_action_cooldown.get(f"learn:{item_id}", 0)):
                choices.append({"id": f"learn:{item_id}", "description":
                                f"Dùng {ROUTES.item_names.get(item_id, item_id)} trong túi"})
        affordable_gear: dict[int, list[tuple[int, dict]]] = {}
        for item_id, price in self.shop.items():
            if (price["gold"] > self.gold or price["gems"] > self.gems
                    or not (price["gold"] > 0 or price["gems"] > 0)
                    or ROUTES.item_genders.get(item_id, 3) not in (self.gender, 3)
                    or ROUTES.item_power_require.get(item_id, 0) > self.power
                    or item_id in self.bag or any(item["id"] == item_id for item in self.worn_details.values())
                    or now < self._ai_action_cooldown.get(f"buy:{item_id}", 0)):
                continue
            item_type = ROUTES.item_types.get(item_id, -1)
            if item_type in (0, 1, 2, 3, 4):
                if ROUTES.item_power_require.get(item_id, 0) >= worn_power.get(item_type, -1):
                    affordable_gear.setdefault(item_type, []).append((item_id, price))
            elif item_type == 7:
                book = self._ai_book(item_id)
                if self._ai_book_usable(book, levels):
                    choices.append({"id": f"buy:{item_id}", "description":
                                    f"Mua {ROUTES.item_names.get(item_id, item_id)}; "
                                    f"giá {price['gold']} vàng, {price['gems']} ngọc"})
        for group in affordable_gear.values():
            group.sort(key=lambda entry: ROUTES.item_power_require.get(entry[0], 0), reverse=True)
            for item_id, price in group[:2]:
                choices.append({"id": f"buy:{item_id}", "description":
                                f"Mua {ROUTES.item_names.get(item_id, item_id)}; "
                                f"yêu cầu {ROUTES.item_power_require.get(item_id, 0)} sức mạnh; "
                                f"giá {price['gold']} vàng, {price['gems']} ngọc; "
                                f"chỉ số {self._ai_option_labels(price.get('options', []))}"})
        for template in (0, 1, 2, 3, 4, 5):
            known = [ROUTES.skills_by_id[skill_id] for skill_id in self.learned_skill_ids
                     if skill_id in ROUTES.skills_by_id
                     and ROUTES.skills_by_id[skill_id]["template_id"] == template
                     and ROUTES.skills_by_id[skill_id]["gender"] == self.gender]
            if known and template != self._ai_selected_skill:
                skill = max(known, key=lambda entry: entry["point"])
                if skill["mana_use"] <= self.mp:
                    choices.append({"id": f"skill:{template}", "description":
                                    f"Chọn {skill['name']} cấp {skill['point']} để đánh; "
                                    f"KI {skill['mana_use']}, sát thương {skill['damage']}%, "
                                    f"hồi chiêu {skill['cool_down']} ms"})
        if self._ai_shop_goal is None and not self.shop:
            if self.gold >= 500 and now >= self._ai_shop_cooldown.get("gear", 0):
                choices.append({"id": "visit:gear", "description": "Đến cửa hàng ở làng để xem trang bị theo hệ"})
            if self.gems >= 5 and now >= self._ai_shop_cooldown.get("skill", 0):
                choices.append({"id": "visit:skill", "description": "Đến Uron ở trạm tàu để xem sách kỹ năng"})
        return choices[:24]

    def _ai_observation(self) -> dict:
        recent_deaths = [death for death in self._recent_deaths
                         if time.monotonic() - death[0] <= DEATH_LOOP_WINDOW]
        return {
            "gender": self.gender, "map": self._map_label(self.map_id),
            "power": self.power, "damage": self.damage, "defense": self.defense,
            "hp": self.hp, "max_hp": self.max_hp, "mp": self.mp, "max_mp": self.max_mp,
            "gold": self.gold, "gems": self.gems,
            "potential": self.potential, "goal": self._ai_goal,
            "stat_focus": self._ai_stat_focus or "chưa chọn", "kills": self.kills,
            "quest_count": self.task.get("count", 0), "current_action": self.action,
            "worn": [{"name": ROUTES.item_names.get(item_id, str(item_id)),
                      "type": ROUTES.item_types.get(item_id, -1),
                      "options": self._ai_option_labels(info.get("options", []))}
                     for info in self.worn_details.values() for item_id in [info["id"]]],
            "skills": self._ai_skill_levels(), "task": self._task_title(),
            "recent_feedback": ai_memory.recent(self.id),
            "deaths_last_10_minutes": len(recent_deaths),
            "last_death_map": self._map_label(recent_deaths[-1][3]) if recent_deaths else "",
            "quest_paused_after_deaths": self._ai_quest_block is not None,
        }

    def _record_death(self, now: float) -> None:
        task_id = self.task.get("task_id", -1)
        index = self.task.get("index", -1)
        self._recent_deaths.append((now, task_id, index, self.map_id))
        if self._ai_last_none_entry is not None:
            ai_memory.update(self.id, self._ai_last_none_entry,
                             f"Nhân vật đã chết tại {self._map_label(self.map_id)}; nhiệm vụ chưa tiến triển",
                             "no_change")
            self._ai_last_none_entry = None
        if (self.config.mode != "ai" or self._ai_goal != "quest"
                or self._ai_quest_block is not None or task_id < 0):
            return
        deaths_on_step = sum(death_task == task_id and death_index == index
                             and now - at <= DEATH_LOOP_WINDOW
                             for at, death_task, death_index, _ in self._recent_deaths)
        if deaths_on_step >= DEATH_LOOP_LIMIT:
            self._ai_quest_block = (task_id, index, self.power)
            self._ai_next = 0
            self.log(f"Chết {deaths_on_step} lần ở bước nhiệm vụ này; chờ AI chọn cách xử lý", "error")

    def _ai_shop_step(self, now: float) -> bool:
        goal = self._ai_shop_goal
        if goal is None:
            return False
        map_id, npc_id = goal
        if self.map_id != map_id:
            return self._travel_to(map_id, now)
        npc = self.npcs.get(npc_id)
        if npc is None:
            self.set_action(f"AI chờ {self._npc_label(npc_id)} ở {self._map_label(map_id)}")
            return True
        if not self._near_npc(npc):
            self._move_towards(*npc)
            self.set_action(f"AI đi tới {self._npc_label(npc_id)}")
            return True
        if self.shop:
            self._ai_shop_phase = "ready"
            return False
        if not self._ai_shop_phase:
            self._send(33, struct.pack(">h", npc_id))
            self._ai_shop_phase = "opened"
            self._ai_shop_due = now + 1
            self.set_action(f"AI mở shop {self._npc_label(npc_id)}")
            return True
        if self._ai_shop_phase == "opened" and now >= self._ai_shop_due and npc_id != 16:
            self._send(32, struct.pack(">hb", npc_id, 0))
            self._ai_shop_phase = "waiting"
            self._ai_shop_due = now + 8
            return True
        if self._ai_shop_phase == "opened" and npc_id == 16 and now >= self._ai_shop_due:
            self._ai_shop_phase = "waiting"
            self._ai_shop_due = now + 8
        if self._ai_shop_phase == "waiting" and now >= self._ai_shop_due:
            self.log("AI không nhận được danh sách shop", "error")
            self._ai_shop_goal = None
            self._ai_shop_phase = ""
            self._ai_next = now + 120
            return False
        return True

    def _ai_tick(self, now: float) -> bool:
        if self._ai_quest_block is not None:
            task_id, index, _ = self._ai_quest_block
            if (self.task.get("task_id"), self.task.get("index")) != (task_id, index):
                self._ai_quest_block = None
                self._recent_deaths.clear()
                self._ai_goal = "quest"
                self._ai_goal_until = 0
                self.log("Nhiệm vụ đã đổi; tiếp tục mục tiêu mới")
        if self._ai_goal == "farm" and self._ai_quest_block is None and now >= self._ai_goal_until:
            self._ai_goal = "quest"
            self.log("AI kết thúc lượt luyện sức mạnh; quay lại nhiệm vụ")
        if self._ai_feedback and now - self._ai_feedback[3] >= 3:
            choice, reason, before, _, entry_id = self._ai_feedback
            outcome = "Chưa thấy thay đổi từ server"
            if choice.startswith("buy:") and self.bag.get(int(choice.split(":")[1]), 0) > before["count"]:
                outcome = "Đã mua và nhận vật phẩm"
            elif choice.startswith("equip:") and any(item["id"] == int(choice.split(":")[1]) for item in self.worn_details.values()):
                outcome = "Đã mặc trang bị"
            elif choice.startswith("learn:") and self.learned_skill_ids != before["skills"]:
                outcome = "Server đã cập nhật kỹ năng"
            elif choice.startswith("skill:"):
                outcome = "Đã gửi lệnh chọn kỹ năng; chờ hiệu quả chiến đấu"
            ai_memory.update(self.id, entry_id, outcome,
                             "completed" if outcome != "Chưa thấy thay đổi từ server" else "no_change")
            if outcome == "Chưa thấy thay đổi từ server":
                self._ai_action_cooldown[choice] = now + 300
            self._ai_feedback = None
        if self._ai_shop_goal and self._ai_shop_phase != "ready":
            if self._ai_shop_step(now):
                return True
        waiting_for_safe_choice = self._ai_quest_block is not None and self._ai_goal == "quest"
        if self._ai_future is not None:
            if not self._ai_future.done():
                if self._ai_shop_goal:
                    self.set_action("AI đang đọc dữ liệu shop và chọn hành động")
                    return True
                if waiting_for_safe_choice:
                    self.set_action("AI đang chọn cách tránh chết lặp ở nhiệm vụ")
                return waiting_for_safe_choice or self._ai_goal == "pause"
            try:
                decision = self._ai_future.result()
            except Exception as exc:
                ai_memory.append(self.id, "error", str(exc),
                                 "Không nhận được quyết định từ ChatGPT", "error")
                self.log(f"ChatGPT chưa trả quyết định: {exc}", "error")
                self._ai_next = now + 120
                self._ai_shop_goal = None
                self._ai_shop_phase = ""
                self._ai_future = None
                return waiting_for_safe_choice or self._ai_goal == "pause"
            self._ai_future = None
            self._ai_next = now + 60
            applied = self._ai_apply(decision, now)
            return applied or waiting_for_safe_choice or self._ai_goal == "pause"
        if now < self._ai_next:
            return bool(self._ai_shop_goal) or waiting_for_safe_choice or self._ai_goal == "pause"
        choices = self._ai_choices(now)
        if len(choices) <= 1:
            self._ai_next = now + 60
            return bool(self._ai_shop_goal) or waiting_for_safe_choice or self._ai_goal == "pause"
        self._ai_future = CHATGPT_EXECUTOR.submit(CHATGPT_MODEL.decide,
                                                  self._ai_observation(), choices)
        self._ai_next = now + 60
        if self._ai_shop_goal:
            self.set_action("AI đang đánh giá trang bị và sách kỹ năng trong shop")
            return True
        return waiting_for_safe_choice or self._ai_goal == "pause"

    def _ai_apply(self, decision: dict, now: float) -> bool:
        choice = decision["choice"]
        reason = str(decision.get("reason", ""))[:160]
        if choice not in {entry["id"] for entry in self._ai_choices(now)}:
            ai_memory.append(self.id, choice, reason,
                             "Bỏ qua vì hành động không còn hợp lệ", "stale")
            self.log(f"AI bỏ hành động đã lỗi thời: {choice}")
            self._ai_shop_goal = None
            self._ai_shop_phase = ""
            return False
        self._ai_last_none_entry = None
        if choice == "none":
            outcome = {"quest": "Tiếp tục hành động hiện tại",
                       "farm": "Tiếp tục luyện sức mạnh",
                       "pause": "Tiếp tục tạm dừng"}.get(self._ai_goal, "Tiếp tục hành động hiện tại")
            self._ai_last_none_entry = ai_memory.append(
                self.id, choice, reason, outcome, "completed")
            self._ai_shop_goal = None
            self._ai_shop_phase = ""
            return False
        if choice.startswith("goal:"):
            self._ai_goal = choice.split(":", 1)[1]
            self._ai_goal_until = now + 300 if self._ai_goal == "farm" and self._ai_quest_block is None else 0
            if self._ai_goal == "quest":
                self._ai_quest_block = None
                self._recent_deaths.clear()
            self.set_action(f"AI chọn mục tiêu {self._ai_goal}: {reason}")
            ai_memory.append(self.id, choice, reason, "Đã đổi mục tiêu chơi", "completed")
            return True
        if choice.startswith("stat:"):
            self._ai_stat_focus = choice.split(":", 1)[1]
            self.set_action(f"AI chọn hướng cộng chỉ số {self._ai_stat_focus}: {reason}")
            ai_memory.append(self.id, choice, reason,
                             "Đã đổi hướng xây dựng nhân vật", "completed")
            return True
        if choice.startswith("visit:"):
            kind = choice.split(":", 1)[1]
            if kind == "gear":
                self._ai_shop_goal = (PLANET_VILLAGE_MAPS[self.gender], PLANET_SHOP_NPCS[self.gender])
            elif kind == "skill":
                self._ai_shop_goal = (24 + self.gender, 16)
            else:
                return False
            self._ai_shop_phase = ""
            self._ai_shop_cooldown[kind] = now + 300
            self.shop = {}
            ai_memory.append(self.id, choice, reason,
                             "Đã bắt đầu đi tới cửa hàng", "applied")
            self.set_action(f"AI chọn đến shop {kind}: {reason}")
            return True
        action, value = choice.split(":", 1)
        item_id = int(value)
        before = {"count": self.bag.get(item_id, 0), "skills": set(self.learned_skill_ids)}
        if action == "buy" and item_id in self.shop:
            price = self.shop[item_id]
            if price["gold"] > self.gold or price["gems"] > self.gems:
                return False
            self._send(6, bytes([0]) + struct.pack(">h", item_id))
            self.purchases += 1
        elif action == "equip" and item_id in self.bag_slots:
            self._send(-40, bytes([4, self.bag_slots[item_id]]))
        elif action == "learn" and item_id in self.bag_slots:
            self._send(-43, bytes([0, 1, self.bag_slots[item_id]]))
        elif action == "skill" and item_id in {meta["template_id"] for meta in
                                             (ROUTES.skills_by_id.get(sid) for sid in self.learned_skill_ids)
                                             if meta}:
            self._send(34, struct.pack(">h", item_id))
            self._ai_selected_skill = item_id
        else:
            ai_memory.append(self.id, choice, reason,
                             "Bỏ qua vì dữ liệu hành động không còn hợp lệ", "stale")
            return False
        entry_id = ai_memory.append(self.id, choice, reason,
                                    "Đã gửi hành động; chờ server xác nhận", "pending")
        self._ai_feedback = (choice, reason, before, now, entry_id)
        self._ai_shop_goal = None
        self._ai_shop_phase = ""
        self.set_action(f"AI chọn {choice}: {reason}")
        return True

    def _recover(self, now: float) -> bool:
        low_hp = self.max_hp > 0 and self.hp * 100 <= self.max_hp * 35
        low_ki = self.max_mp > 0 and self.mp * 100 <= self.max_mp * 20
        if not self._recovering:
            if not low_hp and not low_ki:
                return False
            self._recovering = True
            self._recover_hp_target = low_hp
            self._recover_mp_target = low_ki
        if self._recover_hp_target and self.hp * 100 >= self.max_hp * 60:
            self._recover_hp_target = False
        if self._recover_mp_target and self.mp * 100 >= self.max_mp * 60:
            self._recover_mp_target = False
        if not self._recover_hp_target and not self._recover_mp_target:
            self._recovering = False
            self._harvest_attempts = 0
            self.set_action("HP/KI đã hồi; quay lại farm")
            return False
        self._focused_mob = None
        if now < self._recover_due:
            return True

        # The server consumes the first bean in bag order, so select that slot
        # and report the level that will actually be eaten.
        peas = [(slot, item_id) for item_id, slot in self.bag_slots.items()
                if item_id in PEA_ITEMS and self.bag.get(item_id, 0) > 0]
        if peas:
            slot, pea = min(peas)
            level = PEA_ITEMS.index(pea) + 1
            self._pending_recovery_bean = (pea, self.bag.get(pea, 0), level)
            self._send(-43, bytes([0, 1, slot]))
            self._recover_due = now + 2
            reason = "HP/KI thấp" if self._recover_hp_target and self._recover_mp_target else "HP thấp" if self._recover_hp_target else "KI thấp"
            self.set_action(f"Ăn đậu thần cấp {level} ({reason})")
            return True

        if self.config.heal_item > 0 and self.bag.get(self.config.heal_item, 0) > 0 and self.config.heal_item in self.bag_slots:
            self._send(-43, bytes([0, 1, self.bag_slots[self.config.heal_item]]))
            self._recover_due = now + 4
            self.set_action(f"Dùng vật phẩm hồi phục {self.config.heal_item}")
            return True

        if self.gender == 2 and self.learned_skill_ids.intersection(XAYDA_ENERGY_SKILL_IDS):
            self._send(34, struct.pack(">h", 8))
            self._send(-45, bytes([1]))
            self._recover_due = now + 8
            self.set_action("Dùng skill Tái tạo năng lượng của Xayda")
            return True

        home = 21 + self.gender
        if self.map_id != home:
            self._send(-15)
            self._recover_due = now + 5
            self.set_action("Thiếu đồ hồi phục; về nhà thu hoạch đậu")
            return True
        if self._tree_menu_open:
            self._send(22, bytes([0, 0]))
            self._tree_menu_open = False
            self._tree_peas = -1
            self._recover_due = now + 3
            self._harvest_attempts += 1
            self.set_action("Đang thu hoạch đậu thần")
            return True
        if self._tree_peas > 0 and self._harvest_attempts < 3:
            self._send(-34, bytes([1]))
            self._recover_due = now + 2
            self.set_action(f"Cây có {self._tree_peas} hạt; mở menu thu hoạch")
            return True
        if self._tree_peas == -1:
            self._send(-34, bytes([2]))
            self._recover_due = now + 3
            self.set_action("Kiểm tra cây đậu ở nhà")
            return True
        self._recover_due = now + 30
        self.set_action("Đứng ở nhà chờ cây đậu kết hạt")
        return True

    def _restore_stamina(self, now: float) -> bool:
        if self.max_stamina <= 0:
            return False
        if not self._stamina_recovery:
            if self.stamina > 0 or now < self._stamina_retry_after:
                return False
            self._stamina_recovery = True
            self._stamina_return_map = self.map_id
            self._stamina_shop_phase = 0
            self.set_action("Hết thể lực; về làng mua Nho xanh")

        if self.stamina * 100 > self.max_stamina * 50:
            if self._stamina_return_map >= 0 and self.map_id != self._stamina_return_map:
                if self._travel_to(self._stamina_return_map, now):
                    self.set_action("Thể lực đã hồi; quay lại map trước đó")
                    return True
            self._stamina_recovery = False
            self._stamina_return_map = -1
            self._stamina_shop_phase = 0
            self.set_action("Thể lực đã hồi; tiếp tục farm")
            return False

        if now < self._stamina_shop_next:
            return True

        grape_slot = self.bag_slots.get(GREEN_GRAPE_ID)
        if self.bag.get(GREEN_GRAPE_ID, 0) > 0 and grape_slot is not None:
            self._send(-43, bytes([0, 1, grape_slot]))
            self._stamina_shop_next = now + 2
            self.set_action(f"Ăn Nho xanh hồi thể lực ({self.stamina}/{self.max_stamina})")
            return True

        if self._stamina_shop_phase == 4:
            if now < self._stamina_retry_after:
                self.set_action("Chờ cửa hàng hành tinh sẵn sàng bán Nho xanh")
                return True
            self._stamina_shop_phase = 0
            self._stamina_retry_after = now + 60

        village_map = PLANET_VILLAGE_MAPS[min(max(self.gender, 0), len(PLANET_VILLAGE_MAPS) - 1)]
        if self.map_id != village_map:
            self._stamina_shop_phase = 0
            if self._travel_to(village_map, now):
                self.set_action("Đang về làng mua Nho xanh")
                return True

        npc_id = PLANET_SHOP_NPCS[min(max(self.gender, 0), len(PLANET_SHOP_NPCS) - 1)]
        npc = self.npcs.get(npc_id)
        if npc is None:
            self.set_action(f"Chờ NPC cửa hàng ở làng (NPC {npc_id})")
            return True
        if not self._near_npc(npc):
            self._move_towards(*npc)
            self.set_action(f"Đi tới cửa hàng ở làng (NPC {npc_id})")
            return True

        if self._stamina_shop_phase == 0:
            self.shop = {}
            self._send(33, struct.pack(">h", npc_id))
            self._stamina_shop_phase = 1
            self._stamina_shop_next = now + 0.8
            self.set_action("Mở cửa hàng ở làng")
            return True
        if self._stamina_shop_phase == 1:
            self._send(32, struct.pack(">hb", npc_id, 0))
            self._stamina_shop_phase = 2
            self._stamina_shop_next = now + 8
            self.set_action("Chờ shop Nho xanh")
            return True
        if self._stamina_shop_phase == 2:
            price = self.shop.get(GREEN_GRAPE_ID)
            if price and price["gold"] > 0 and price["gems"] == 0:
                target_stamina = (self.max_stamina * 60 + 99) // 100
                stamina_per_grape = max(1, self.max_stamina * 20 // 100)
                target_count = max(1, (target_stamina - self.stamina + stamina_per_grape - 1)
                                   // stamina_per_grape)
                if self.gold < price["gold"] * target_count:
                    self.set_action("Không đủ vàng mua Nho xanh hồi thể lực")
                    self._stamina_shop_phase = 4
                    self._stamina_retry_after = now + 60
                    return True
                self._stamina_shop_phase = 3
                self._stamina_shop_attempts = 0
                self._stamina_shop_before = -1
                self._stamina_shop_target = target_count
            elif now >= self._stamina_shop_next:
                self.set_action("Shop ở làng không có Nho xanh; kiểm tra dữ liệu shop")
                self._stamina_shop_phase = 4
                self._stamina_retry_after = now + 60
            return True
        if self._stamina_shop_phase == 3:
            count = self.bag.get(GREEN_GRAPE_ID, 0)
            target_count = self._stamina_shop_target or 1
            if count >= target_count:
                self._stamina_shop_phase = 0
                self.set_action(f"Đã mua {count} Nho xanh; dùng để hồi thể lực")
            elif count == self._stamina_shop_before and self._stamina_shop_attempts >= 3:
                self.set_action("Dừng mua Nho xanh: túi không tăng sau 3 lần")
                self._stamina_shop_phase = 4
                self._stamina_retry_after = now + 60
            elif now >= self._stamina_shop_next:
                self._stamina_shop_attempts = self._stamina_shop_attempts + 1 if count == self._stamina_shop_before else 1
                self._stamina_shop_before = count
                self._send(6, bytes([0]) + struct.pack(">h", GREEN_GRAPE_ID))
                self._stamina_shop_next = now + 1.3
                self.set_action(f"Mua Nho xanh ({count}/{target_count})")
            return True
        return True

    def _move_towards(self, target_x: int, target_y: int) -> None:
        dx, dy = target_x - self.x, target_y - self.y
        x = self.x + max(-42, min(42, dx))
        y = self.y + max(-24, min(24, dy))
        if y <= 0:
            y = max(1, self.y)
        self._send(-7, bytes([0]) + struct.pack(">hh", x, y))
        self.x, self.y = x, y
        self._next_action = time.monotonic() + 0.12

    def _near_npc(self, npc: tuple[int, int]) -> bool:
        # Npc.canOpenNpc checks Euclidean distance <= 60, not just the X axis.
        return (npc[0] - self.x) ** 2 + (npc[1] - self.y) ** 2 <= 55 ** 2

    def _upgrade_stat(self, force: bool = False, mode: str | None = None, max_points: int = 1000) -> None:
        choices = {"balanced": (0, 1, 2, 3), "hp": (0,), "mp": (1,), "attack": (2,), "def": (3,)}.get(mode or self.config.stat, ())
        single_point_only = False
        if force and not choices:
            choices = (0, 1, 2, 3)
            single_point_only = True
        for offset in range(len(choices)):
            stat = choices[(self._stat_cursor + offset) % len(choices)]
            if stat in self._maxed_stats:
                continue
            base = (self.base_hp, self.base_mp, self.base_damage, self.base_defense)[stat]
            if stat in (0, 1, 2) and base <= 0:
                continue
            cost = (self.base_hp + 1000, self.base_mp + 1000, self.base_damage * 100,
                    (self.base_defense + 5) * 100000)[stat]
            if 0 < cost <= self.potential:
                # Match NPoint.increasePoint's arithmetic progression. Keep a share
                # for the other stats in balanced mode instead of spending it all.
                active = sum(choice not in self._maxed_stats for choice in choices)
                budget = max(cost, self.potential // active)
                step = (20, 20, 100, 100000)[stat]
                low, high = 1, 1 if single_point_only else max(1, min(1000, max_points))
                previous = self._stat_batches.get(stat)
                if previous and previous[0] == base:
                    # No increase since our last request: a batch may exceed the
                    # server's stat cap. Retry smaller, down to a single point.
                    high = min(high, max(1, previous[1] // 2))
                while low < high:
                    middle = (low + high + 1) // 2
                    total = middle * cost + step * middle * (middle - 1) // 2
                    if total <= budget:
                        low = middle
                    else:
                        high = middle - 1
                self._stat_batches[stat] = (base, low)
                self._send(-30, bytes([16, stat]) + struct.pack(">h", low))
                self._stat_cursor = (self._stat_cursor + offset + 1) % len(choices)
                self.log(f"Cộng {low} điểm {('HP', 'KI', 'sức đánh', 'giáp')[stat]}")
                return

    def _equip_starter_gear(self, now: float) -> bool:
        if now < self._next_gear:
            return False
        worn_types = {ROUTES.item_types.get(item["id"]) for item in self.worn_details.values()}
        for item_id, slot in self.bag_slots.items():
            item_type = ROUTES.item_types.get(item_id)
            if item_type in (0, 1, 2, 3, 4) and item_type not in worn_types:
                self._send(-40, bytes([4, slot]))
                self._next_gear = now + 30
                self.set_action(f"Mặc {ROUTES.item_names.get(item_id, 'trang bị')} từ túi")
                return True
        return False

    def _supply(self, now: float) -> bool:
        cfg = self.config
        item_id, shop_map, shop_npc = cfg.shop_item, cfg.shop_map, cfg.shop_npc
        minimum, target = cfg.shop_min, cfg.shop_target
        menu = cfg.shop_menu
        if item_id <= 0:
            planet = min(max(self.gender, 0), 2)
            village = PLANET_VILLAGE_MAPS[planet]
            if self.map_id != village and self.task:
                return False
            worn_types = {ROUTES.item_types.get(item["id"]) for item in self.worn_details.values()}
            bag_types = {ROUTES.item_types.get(item) for item in self.bag if self.bag[item] > 0}
            item_id = next((item for item in STARTER_GEAR[planet]
                            if ROUTES.item_types.get(item) not in worn_types
                            and ROUTES.item_types.get(item) not in bag_types), 0)
            if item_id <= 0 or self.gold < 1500:
                self._shop_phase = 0
                self._shop_current_item = 0
                return False
            shop_map, shop_npc = village, PLANET_SHOP_NPCS[planet]
            minimum = target = 1
            menu = 0
        if item_id <= 0 or minimum <= 0 or (self._shop_phase != 3 and self.bag.get(item_id, 0) >= minimum):
            self._shop_phase = 0
            return False
        if self._shop_current_item != item_id:
            self._shop_current_item = item_id
            self._shop_phase = 0
            self._shop_attempts = 0
            self._shop_before = -1
        if self._shop_phase == 4:
            if now < self._next_shop:
                return False
            self._shop_phase = 0
        if shop_map >= 0 and shop_map != self.map_id:
            return self._travel_to(shop_map, now)
        npc = self.npcs.get(shop_npc)
        if npc is None:
            self.set_action(f"Thiếu item {item_id}; chờ NPC shop {shop_npc} ở map hiện tại")
            if cfg.shop_item <= 0:
                self._shop_phase = 4
                self._next_shop = now + 60
                return False
            return True
        if not self._near_npc(npc):
            self._move_towards(*npc)
            self.set_action(f"Đi tới NPC shop {shop_npc}")
            return True
        if self._shop_phase == 0:
            self.shop = {}
            self._send(33, struct.pack(">h", shop_npc))
            self._shop_phase = 1
            self._next_shop = now + 0.8
            self.set_action(f"Mở shop NPC {shop_npc}")
            return True
        if self._shop_phase == 1 and now >= self._next_shop:
            self._send(32, struct.pack(">hb", shop_npc, menu))
            self._shop_phase = 2
            self._next_shop = now + 8
            self.set_action("Chờ danh sách shop")
            return True
        if self._shop_phase == 2:
            price = self.shop.get(item_id)
            if price and price["gold"] > 0 and price["gems"] == 0 and self.gold >= price["gold"]:
                self._shop_phase = 3
                self._shop_attempts = 0
                self._shop_before = -1
            elif now >= self._next_shop:
                self.set_action("Không mua được: shop thiếu item hoặc thiếu vàng")
                self._shop_phase = 4
                self._next_shop = now + 60
            return True
        if self._shop_phase == 3:
            count = self.bag.get(item_id, 0)
            if count >= target:
                self._shop_phase = 0
                self.set_action("Mua tiếp tế xong")
            elif count == self._shop_before and self._shop_attempts >= 3:
                self._shop_phase = 4
                self.set_action("Dừng mua: túi không tăng sau 3 lần")
                self._next_shop = now + 60
            elif now >= self._next_shop:
                self._shop_attempts = self._shop_attempts + 1 if count == self._shop_before else 1
                self._shop_before = count
                self._send(6, bytes([0]) + struct.pack(">h", item_id))
                self.purchases += 1
                self._next_shop = now + 1.3
                self.set_action(f"Mua {ROUTES.item_names.get(item_id, 'item ' + str(item_id))} ({count}/{target})")
            return True
        return True

    def _clear_quest_dungeon(self, now: float, helper: bool = False) -> bool | None:
        living = [mob for mob in self.mobs.values() if mob.hp > 0 and mob.status not in (0, 1)]
        if living:
            self._quest_target_templates = {mob.template_id for mob in living}
            return False
        guards = [actor for actor in self._actors.values()
                  if actor["id"] in (*range(-10009, -10002), *range(-100016, -100009))
                  and actor["hp"] > 0 and not actor.get("pet")
                  and (not helper or actor["id"] != -10003)]
        if guards:
            return self._quest_attack_actor(guards[0], now)
        return None

    def _cooperate(self, now: float) -> bool | None:
        if not self._cooperation:
            return None
        order = self._cooperation.order_for(self, now)
        if order != self._coop_order:
            old = self._coop_order
            self._coop_order = order
            if not old or not order or (old["kind"], old["leader"]) != (order["kind"], order["leader"]):
                self._coop_due = self._quest_request_due = 0
                if not self._pvp_ready:
                    self._pvp_target = None
            if order and order["leader"] != self.id and self._coop_origin_map < 0:
                self._coop_origin_map = self.map_id
        if not order:
            if self._coop_origin_map >= 0:
                if self.map_id != self._coop_origin_map:
                    return self._travel_to(self._coop_origin_map, now)
                self._coop_origin_map = -1
            return None
        kind = order["kind"]
        self._quest_target_templates.clear()
        if kind == "wait":
            self.set_action(order["message"])
            return True
        if kind == "fund":
            self.set_action("Kiếm vàng cho mức cược thách đấu tối thiểu" if self.id != order["leader"]
                            else "Chờ bot đồng đội đủ vàng thách đấu")
            return True if self.id == order["leader"] else False
        if kind == "clan":
            if self.id == order["leader"]:
                if self.clan_id < 0:
                    return self._quest_join_clan(now)
                if now >= self._coop_due and order["invite"]:
                    self._send(-57, b"\x00" + struct.pack(">i", order["invite"][0]))
                    self._coop_due = now + 5
                self.set_action("Mời các bot cùng vào bang để làm nhiệm vụ")
            else:
                self.set_action("Chờ bot đồng đội mời vào bang")
            return True
        if kind == "tournament" and self.map_id == 51:
            opponents = [a for a in self._actors.values() if a["id"] > 0 and a["hp"] > 0 and a.get("pk") == 3]
            if self._pvp_ready and opponents:
                opponent = opponents[0]
                if (self.id == order["leader"] or opponent["id"] != order["winner"]
                        and self.player_id < opponent["id"]):
                    return self._quest_attack_actor(opponent, now)
            self.set_action("Phối hợp vòng đại hội; chờ trận hoặc nhường bot đang cần nhiệm vụ")
            return True
        if kind == "dungeon" and 53 <= self.map_id <= 62:
            if self.id == order["leader"]:
                if self.map_id == 59 and not order["assembled"]:
                    self.set_action("Chờ các bot nhận nhiệm vụ cùng tới Trung Úy Trắng")
                    return True
                return None
            clearing = self._clear_quest_dungeon(now, helper=True)
            if clearing is not None:
                return clearing
            if self.map_id != order["map"]:
                return self._travel_to(order["map"], now)
            self.set_action("Hỗ trợ doanh trại; để bot nhận nhiệm vụ hạ Trung Úy Trắng")
            return True
        if self.map_id != order["map"]:
            return self._travel_to(order["map"], now)
        if self.zone != order["zone"]:
            if now >= self._coop_due:
                self._send(21, bytes([order["zone"]]))
                self._coop_due = now + 12
            self.set_action("Tập hợp cùng khu với bot đồng đội")
            return True
        if kind == "dungeon":
            if not 1285 <= self.x <= 1645 or abs(self.y - order["y"]) > 40:
                self._move_towards(1450, order["y"])
                return True
            if self.id == order["leader"] and order["assembled"]:
                return None
            if order["entered"]:
                return self._travel_to(53, now)
            self.set_action("Tập hợp đồng đội trước cổng doanh trại")
            return True
        if kind == "tournament":
            if now >= self._quest_request_due:
                return self._quest_talk_to(52, 23, now)
            self.set_action("Đã tập hợp đại hội; chờ giờ đăng ký/thi đấu")
            return True
        if kind == "pvp":
            if self.id != order["leader"]:
                if (self.x - order["x"]) ** 2 + (self.y - order["y"]) ** 2 > 35 ** 2:
                    self._move_towards(order["x"], order["y"])
                self.set_action("Hỗ trợ thách đấu cho bot đồng đội")
                return True
            if not order["assembled"]:
                self.set_action("Chờ bot đồng đội tới nhận thách đấu")
                return True
            target = self._actors.get(order["opponent"])
            if target and target["hp"] > 0 and self._pvp_ready and target.get("pk") == 3:
                return self._quest_attack_actor(target, now)
            if now >= self._coop_due:
                self._pvp_target = order["opponent"]
                self._send(-59, struct.pack(">BBi", 0, 0, self._pvp_target))
                self.log(f"Thách đấu: yêu cầu menu cược với bot ID {self._pvp_target}")
                self._coop_due = now + 15
            self.set_action("Mời bot đồng đội thách đấu nhiệm vụ")
            return True
        if not order["assembled"]:
            self.set_action("Chờ đủ bot cùng bang ở map/khu nhiệm vụ")
            return True
        self._quest_target_templates = set(order["mobs"])
        self.set_action("Cùng bot đồng đội đánh quái nhiệm vụ bang hội")
        return False

    def _travel_task_id(self) -> int:
        return 19 if self._coop_order and self._coop_order["kind"] == "dungeon" else self.task.get("task_id", -1)

    def _quest(self, now: float) -> bool:
        task = self.task
        task_id = task.get("task_id", -1)
        index = task.get("index", -1)
        steps = task.get("steps", [])
        if index < 0 or index >= len(steps):
            return False
        step = steps[index]
        task_planet = min(max(self.gender, 0), 2)
        key = (task_id, index)
        if task_id == 30 and 114 <= self.map_id <= 120 and self._flag == 10:
            self.set_action("Bị Babiđây thôi miên; chờ Ôsin giải trừ để tiếp tục nhiệm vụ")
            return True
        if task_id == 19 and 53 <= self.map_id <= 62:
            clearing = self._clear_quest_dungeon(now)
            if clearing is not None:
                return clearing
        if task_id == 30 and 114 <= self.map_id <= 119:
            floor_rules = [rule for (tid, _), rule in QUEST_BOSS_RULES.items()
                           if tid == 30 and self.map_id in rule[2]]
            if floor_rules and (key not in QUEST_BOSS_RULES or self.map_id not in QUEST_BOSS_RULES[key][2]):
                if self._mabu_points >= 20:
                    return self._travel_to(115 if self.map_id == 114 else
                                           117 if self.map_id == 115 else self.map_id + 1, now)
                if self.map_id == 119:
                    opponent = next((actor for actor in self._actors.values()
                                     if actor["id"] in (-100071, -100072, -100073) and actor["hp"] > 0 and not actor.get("pet")
                                     and (actor.get("pk", 0) > 0 or actor.get("flag") != self._flag)), None)
                    if opponent:
                        return self._quest_attack_actor(opponent, now)
                return self._quest_boss(now, floor_rules[0])
        if key == (31, 0) and any(item.template_id == 992 and item.owner_id in (-1,self.player_id)
                                  for item in self.items.values()):
            return False
        if key == (31, 1):
            return self._quest_use_time_ring(now)
        if key in QUEST_BOSS_RULES:
            return self._quest_boss(now, QUEST_BOSS_RULES[key])
        if key == (29, 0):
            if self.base_damage < 10000:
                self.set_action("Luyện tiềm năng và cộng sức đánh gốc lên 10.000")
                return False
            return self._quest_talk_to(46, 18, now)
        if key == (18, 1):
            if self.map_id == 51:
                opponents = [actor for actor in self._actors.values() if actor["id"] > 0
                             and actor["hp"] > 0 and not actor.get("pet") and actor.get("pk") == 3]
                if self._pvp_ready and opponents:
                    return self._quest_attack_actor(opponents[0], now)
                self.set_action("Chờ trọng tài bắt đầu vòng đại hội")
                return True
            if self.map_id != 52:
                return self._travel_to(52, now)
            if now >= self._quest_request_due:
                return self._quest_talk_to(52, 23, now)
            return True
        target = QUEST_NPC_TARGETS.get(key)
        if key in QUEST_HOME_REPORTS:
            target = (21 + task_planet, HOME_NPC_IDS[task_planet])
        elif key in QUEST_MENTOR_REPORTS:
            target = ((5, 13, 20)[task_planet], 13 + task_planet)
        if target:
            return self._quest_talk_to(*target, now)
        if key == (24, 1):
            # Ca Lich moves between these three maps whenever someone opens his menu.
            if self.map_id in (27, 28, 29) and 38 in self.npcs:
                return self._quest_talk_to(self.map_id, 38, now)
            target_map = 27 if self.map_id not in (27, 28, 29) else 27 + (self.map_id - 26) % 3
            return self._travel_to(target_map, now)
        if key in QUEST_MAP_TARGETS:
            target_map = QUEST_MAP_TARGETS[key]
            if self.map_id != target_map:
                return self._travel_to(target_map, now)
            self.set_action("Đã tới map nhiệm vụ; chờ server xác nhận: " + step.get("title", ""))
            return True
        if (task_id == 7
                and (self.map_id in (24, 25, 26)
                     or self.map_id not in PLANET_MAPS[task_planet])):
            if now >= self._quest_request_due:
                self._send(-15)  # The server allows returning home while transport NPCs are quest-locked.
                self._quest_request_due = now + 5
            self.set_action("Nhiệm vụ giải cứu khóa tàu; đang về hành tinh gốc để đi bộ tới mục tiêu")
            return True
        if task_id == 0 and index == 0:
            training_map = 39 + self.gender
            if self.map_id != training_map:
                return self._travel_to(training_map, now)
            self._move_towards(650, self.y)
            self.set_action("Nhiệm vụ 0: đi tới mũi tên trong nhà")
            return True
        if task_id == 3 and index == 1:
            # This objective is the personal baby item on the character's own
            # planet cliff. It is not a generic farming step: don't let the
            # power-based farm planner send the bot to another planet.
            quest_map = 42 + self._planet_index()
            if self.map_id != quest_map:
                return self._travel_to(quest_map, now, allow_spaceships=False)
            quest_item = next((item for item in self.items.values()
                               if item.template_id == 78
                               and item.owner_id in (-1, self.player_id)), None)
            if quest_item:
                self.set_action("Đang tìm vật thể lạ: Đứa bé")
                return False  # Let the common item handler approach and pick it up.
            self.set_action(f"Chờ vật thể lạ xuất hiện trên hành tinh của mình ở {self._map_label(quest_map)}")
            return True
        hunt_rule = QUEST_ITEM_HUNT_RULES.get((task_id, index))
        if hunt_rule:
            planet = min(max(self.gender, 0), 2)
            target_map = hunt_rule["maps"][planet]
            target_mob = hunt_rule["mobs"][planet]
            self._quest_target_templates = {target_mob}
            mob_name = ROUTES.mob_names.get(target_mob, f"quái ID {target_mob}")
            if self.map_id != target_map:
                self.set_action(f"Đang tới {self._map_label(target_map)} săn {mob_name} lấy {hunt_rule['name']}")
                return self._travel_to(target_map, now)
            self.set_action(f"Nhiệm vụ: săn {mob_name} để nhặt {hunt_rule['name']}")
            return False  # Farm only the mob verified to drop this quest item.
        if task_id == 8 and index == 3:
            karin_forest_map = 47
            if self.map_id != karin_forest_map:
                return self._travel_to(karin_forest_map, now)
            self.set_action("Đã tới Rừng Karin; chờ server cập nhật nhiệm vụ")
            return True
        if task_id == 9:
            if index in (0, 1) and self.map_id != 47:
                return self._travel_to(47, now)
            if index == 1:
                self.set_action("Chờ Tàu Pảy Pảy xuất hiện ở Rừng Karin để hoàn thành bước đụng độ")
                return True
            if index in (2, 3) and self.map_id != 46:
                return self._travel_to(46, now)
            if index == 2:
                self.set_action("Đã lên Tháp Karin; chờ server xác nhận nhiệm vụ")
                return True
        if task_id == 10 and index == 0:
            if self.map_id != 46:
                return self._travel_to(46, now)
            if self._karin_boss_id is not None and now >= self._karin_boss_due:
                self._karin_boss_id = None
            if self._karin_boss_id is not None:
                bx, by = self._karin_boss_pos
                if (bx - self.x) ** 2 + (by - self.y) ** 2 > 40 ** 2:
                    self._move_towards(bx, by)
                    self.set_action("Áp sát Thần Mèo Karin để thách đấu")
                else:
                    self._send(-60, struct.pack(">i", self._karin_boss_id))
                    self.set_action("Đang đánh Thần Mèo Karin")
                return True
            npc = self.npcs.get(18)
            if npc is None:
                self.set_action("Chờ Thần Mèo Karin xuất hiện trên Tháp Karin")
                return True
            if not self._near_npc(npc):
                self._move_towards(*npc)
                self.set_action("Đến gặp Thần Mèo Karin để thách đấu")
                return True
            if now >= self._quest_request_due:
                self._send(33, struct.pack(">h", 18))
                self._quest_request_due = now + 8
            self.set_action("Chờ menu thách đấu Thần Mèo Karin")
            return True
        if task_id == 10 and index == 1:
            if self.damage < 500 or self.max_hp < 4000:
                if self.map_id in (46, 47):
                    self._send(-15)
                    self.set_action("Tàu Pảy Pảy quá mạnh; về nhà luyện sức mạnh trước")
                    return True
                self.set_action("Đang luyện sức mạnh để đấu Tàu Pảy Pảy")
                return False
            if self.map_id != 47:
                return self._travel_to(47, now)
            boss_id = -10251003 - self.player_id
            if self._tau_boss_pos[1] == 0:
                self._tau_boss_pos = (775, self.y)
            bx, by = self._tau_boss_pos
            if (bx - self.x) ** 2 + (by - self.y) ** 2 > 40 ** 2:
                self._move_towards(bx, by)
                self.set_action("Áp sát Tàu Pảy Pảy ở Rừng Karin")
            else:
                self._send(-60, struct.pack(">i", boss_id))
                self.set_action("Đang đánh Tàu Pảy Pảy")
            return True
        if step["map_id"] >= 0 and step["map_id"] != self.map_id:
            return self._travel_to(step["map_id"], now)
        if task_id == 0 and index == 3:
            npc = self.npcs.get(3)
            if npc is None:
                self.set_action(f"Nhiệm vụ 0: chờ {self._npc_label(3)}")
                return True
            if not self._near_npc(npc):
                self._move_towards(*npc)
                self.set_action(f"Nhiệm vụ 0: đi tới {self._npc_label(3)}")
                return True
            if not self.box_slots:
                if now >= self._quest_request_due:
                    self._send(33, struct.pack(">h", 3))
                    self._quest_request_due = now + 3
                self.set_action(f"Nhiệm vụ 0: mở {self._npc_label(3)}")
                return True
            if now >= self._quest_request_due:
                self._send(-40, bytes([0, min(self.box_slots.values())]))
                self._quest_request_due = now + 5
            self.set_action("Nhiệm vụ 0: lấy vật phẩm từ rương")
            return True
        if task_id == 0 and index == 4:
            if self._tree_menu_open:
                self._send(22, bytes([0, 0]))
                self._tree_menu_open = False
                self._quest_request_due = now + 5
                self.set_action("Nhiệm vụ 0: thu hoạch đậu thần")
                return True
            if now >= self._quest_request_due:
                self._send(-34, bytes([1]))
                self._quest_request_due = now + 3
            self.set_action("Nhiệm vụ 0: mở cây đậu")
            return True
        if task_id == 4 and index in (0, 1, 2):
            if self._quest_planet(target=index, now=now):
                return True
        npc_id = step["npc_id"]
        if npc_id >= 0:
            return self._quest_talk_to(self.map_id, npc_id, now)
        title = step.get("title", "").casefold()
        if task_id == 12 and index == 0:
            return self._quest_join_clan(now)
        if task_id == 16:
            return self._quest_pvp(now)
        if title.startswith(("tiêu diệt", "diệt ", "đánh ", "đánh bại ", "hạ ", "giết ")):
            matches = self._match_quest_mobs(title)
            if not matches:
                self.set_action(f"Chưa nhận diện được loại quái trong nhiệm vụ: {title[:80]}")
                return True
            self._quest_target_templates = matches
            goal = self._best_quest_map(matches)
            if goal is None:
                self.set_action(f"Chưa tìm được tuyến tới map có quái nhiệm vụ: {title[:80]}")
                return True
            if goal != self.map_id:
                return self._travel_to(goal, now)
            return False
        if title.startswith(("tìm ", "thu thập ")):
            self.set_action(f"Nhiệm vụ tìm kiếm chưa có luật tự động: {title[:80]}")
            return True
        if (title.startswith("đạt ") and "sức mạnh" in title) or (task_id, index) == (3, 0):
            return False  # Gain power/potential through the common farming loop.
        self.set_action("Chưa có luật tự động cho bước nhiệm vụ: " + step.get("title", "")[:100])
        return True

    def _quest_talk_to(self, map_id: int, npc_id: int, now: float) -> bool:
        if self.map_id != map_id:
            return self._travel_to(map_id, now)
        npc = self.npcs.get(npc_id)
        if npc is None:
            self.set_action(f"Chờ {self._npc_label(npc_id)} nhiệm vụ ở {self._map_label(map_id)}")
            return True
        # Recheck range before the response cooldown: the server may correct our position.
        if not self._near_npc(npc):
            self._move_towards(*npc)
            self.set_action(f"Đi tới {self._npc_label(npc_id)} nhiệm vụ")
            return True
        key = f"{self.task['task_id']}:{self.task['index']}"
        if self._quest_step_done == key and now < self._quest_request_due:
            self.set_action(f"Chờ server xác nhận nhiệm vụ NPC {npc_id}")
            return True
        self._send(33, struct.pack(">h", npc_id))
        self._quest_step_done = key
        self._quest_request_due = now + 5
        self.set_action(f"Nói chuyện với {self._npc_label(npc_id)}")
        return True

    def _quest_join_clan(self, now: float) -> bool:
        if self.clan_id >= 0:
            return self._quest_talk_to((5, 13, 20)[self.gender], 13 + self.gender, now)
        if now < self._quest_request_due:
            return True
        flags = [flag for flag in self._clan_flags if flag["gems"] <= 0 and 0 <= flag["gold"] <= self.gold]
        if flags:
            flag = min(flags, key=lambda flag: (flag["gold"], flag["id"]))
            name = "Up" + hashlib.sha256(self.config.username.encode()).hexdigest()[:12]
            self._send(-46, bytes([2, flag["id"]]) + java_utf(name))
            self.set_action("Tạo bang hội để làm nhiệm vụ; chờ server xác nhận")
        elif not self._clan_flags:
            self._send(-46, b"\x01")
            self.set_action("Tải phí tạo bang hội")
        else:
            self.set_action("Luyện quái kiếm vàng tạo bang; vẫn nhận lời mời vào bang")
            return False
        self._quest_request_due = now + 10
        return True

    def _quest_use_time_ring(self, now: float) -> bool:
        slot = self.bag_slots.get(992)
        if slot is None:
            self.set_action("Cần nhẫn thời không từ Black Goku để tới hành tinh thực vật")
            return True
        if now >= self._quest_request_due:
            self._send(-43, bytes([0,1,slot]))
            self._quest_request_due = now + 8
        self.set_action("Dùng nhẫn thời không; chờ tới rừng nguyên sinh")
        return True

    def _quest_attack_actor(self, actor: dict, now: float) -> bool:
        if (actor["x"] - self.x) ** 2 + (actor["y"] - self.y) ** 2 > 40 ** 2:
            self._move_towards(actor["x"], actor["y"])
            self.set_action("Áp sát " + actor["name"])
            return True
        skill = self._farm_skill(now)
        if skill:
            if self._ai_selected_skill != skill["template_id"]:
                self._send(34, struct.pack(">h", skill["template_id"]))
                self._ai_selected_skill = skill["template_id"]
            self._send(-60, struct.pack(">i", actor["id"]))
            self._skill_ready_at[skill["template_id"]] = now + max(0.12, skill["cool_down"] / 1000 + 0.025)
            self._next_action = now + 0.12
            self.set_action("Đang đánh " + actor["name"])
        return True

    def _quest_boss(self, now: float, rule: tuple) -> bool:
        boss_id, name, maps = rule
        targets = [actor for actor in self._actors.values() if actor["id"] < 0 and actor["hp"] > 0
                   and not actor.get("pet") and (actor["id"] == boss_id or actor["name"].casefold() == name.casefold())]
        if self.map_id in maps and targets:
            return self._quest_attack_actor(targets[0], now)
        if self.task.get("task_id") == 30 and self.map_id == 120:
            egg_guard = next((actor for actor in self._actors.values()
                              if actor["id"] < 0 and actor["hp"] > 0 and actor["name"].casefold() == "drabula"), None)
            if egg_guard:
                return self._quest_attack_actor(egg_guard, now)
        goal = maps[self._quest_search % len(maps)]
        if self.map_id != goal:
            return self._travel_to(goal, now)
        if now >= self._quest_request_due:
            self._quest_search += 1
            self._quest_request_due = now + 15
            if len(maps) > 1:
                return self._travel_to(maps[self._quest_search % len(maps)], now)
            if self.map_id not in (*range(53, 63), 120):
                self._send(21, bytes([(self.zone + 1) % 20]))
        self.set_action(f"Tìm {name}: chờ xuất hiện hoặc tìm map/khu kế tiếp")
        return True

    def _quest_pvp(self, now: float) -> bool:
        target = self._actors.get(self._pvp_target)
        if target and target["hp"] > 0 and self._pvp_ready and target.get("pk") == 3:
            return self._quest_attack_actor(target, now)
        if now < self._quest_request_due:
            return True
        candidates = [actor for actor in self._actors.values() if actor["id"] > 0
                      and actor["id"] != self.player_id and actor["hp"] > 0
                      and not actor.get("pet") and actor["id"] not in self._pvp_won]
        if self.gold < 1000000:
            self.set_action("Luyện quái kiếm mức cược thách đấu thấp nhất (1 triệu vàng)")
            return False
        if not candidates:
            village = PLANET_VILLAGE_MAPS[self.gender]
            if self.map_id != village:
                return self._travel_to(village, now)
            self.set_action("Chờ người chơi nhận thách đấu nhiệm vụ ở làng")
            return True
        target = min(candidates, key=lambda actor: (actor["x"] - self.x) ** 2 + (actor["y"] - self.y) ** 2)
        self._pvp_target = target["id"]
        self._send(-59, struct.pack(">BBi", 0, 0, target["id"]))
        self._quest_request_due = now + 15
        self.set_action("Mời thách đấu " + target["name"])
        return True

    def _best_quest_map(self, target_templates: set[int]) -> int | None:
        """Prefer a nearby, survivable quest mob over a higher-level spawn."""
        candidates: list[tuple[tuple[int, int, int, int], int]] = []
        blocked = set(self._travel_blocked)
        level_limit = ROUTES.player_level(self.power) + 2
        hp_limit = max(250, self.damage * 25)
        for map_id, spawns in ROUTES.map_mobs.items():
            matching = [(template, level) for template, level, _ in spawns
                        if template in target_templates]
            if not matching:
                continue
            path = MOVEMENT.plan(self.map_id, map_id, blocked, gender=self.gender, task_id=self._travel_task_id())
            if path is None and 156 <= map_id <= 166 and self.bag.get(992,0) > 0:
                path = MOVEMENT.plan(161,map_id,blocked,gender=self.gender,task_id=self.task.get("task_id",-1))
                if path is not None:
                    path = [{"kind":"time_ring"},*path]
            if path is None:
                continue
            viable = any(level <= level_limit and ROUTES.mob_hp.get(template, 0) <= hp_limit
                         for template, level in matching)
            score = (int(viable), -len(path), -min(level for _, level in matching), -map_id)
            candidates.append((score, map_id))
        return max(candidates, default=(None, None), key=lambda candidate: candidate[0])[1]

    @staticmethod
    def _match_quest_mobs(title: str) -> set[int]:
        # The task seed spells Tambourine as Tamborine; some mob names have double spaces.
        normalized_title = " ".join(title.casefold().split()).replace("tamborine", "tambourine")
        matches = [(template, " ".join(name.casefold().split())) for template, name in ROUTES.mob_names.items()
                   if name and " ".join(name.casefold().split()) in normalized_title]
        return {template for template, name in matches
                if not any(name != other and name in other and other in normalized_title
                           for _, other in matches)}

    def _planet_index(self) -> int:
        """Infer the active planet from the character's actual map, not race."""
        for map_id in (self.home_map, self.map_id):
            for planet, maps in enumerate(PLANET_MAPS):
                if map_id in maps:
                    return planet
        return self.gender if self.gender in (0, 1, 2) else self.config.gender

    def _quest_planet(self, target: int, now: float) -> bool:
        """Keep challenge-quest farming on its target planet."""
        if self.map_id in PLANET_MAPS[target]:
            if self._quest_step_done.startswith("planet:"):
                self._quest_step_done = ""
                self._quest_request_due = 0
            return False
        return self._travel_to(24 + target, now)

    def _block_travel_step(self, now: float, reason: str) -> None:
        edge = self._travel_step
        if edge:
            self._travel_blocked[edge] = now + 30
        self._travel_step = None
        self._travel_phase = ""
        self._travel_npc = self._travel_menu = -1
        self._travel_attempts = 0
        self.set_action(reason + "; thử tuyến khác")

    def _travel_to(self, goal: int, now: float, allow_spaceships: bool = True) -> bool:
        if ((53 <= self.map_id <= 62 and not 53 <= goal <= 62)
                or (114 <= self.map_id <= 120 and not 114 <= goal <= 120)):
            if now >= self._quest_request_due:
                self._send(-15)
                self._quest_request_due = now + 5
            self.set_action("Rời phó bản về nhà để tiếp tục tuyến nhiệm vụ")
            return True
        if 156 <= goal <= 166 and not 156 <= self.map_id <= 166:
            return self._quest_use_time_ring(now)
        if goal == self.map_id:
            self._travel_goal = goal
            self._travel_step = None
            self._travel_attempts = 0
            self._travel_phase = ""
            self._travel_npc = self._travel_menu = -1
            return False

        if self._travel_goal != goal:
            self._travel_goal = goal
            self._travel_step = None
            self._travel_attempts = 0
            self._travel_blocked.clear()
            self._travel_phase = ""
            self._travel_npc = self._travel_menu = -1
        self._travel_blocked = {edge: expiry for edge, expiry in self._travel_blocked.items()
                                if expiry > now}
        blocked = set(self._travel_blocked)
        step = MOVEMENT.next_step(self.map_id, goal, blocked, self.gender, allow_spaceships,
                                  task_id=self._travel_task_id())
        if step is None:
            self.set_action(f"Chưa có tuyến hợp lệ từ {self._map_label(self.map_id)} tới {self._map_label(goal)}; đang chờ thử lại")
            self._travel_next = now + 10
            return True

        edge = (step["from_map"], step["go_map"], step["kind"])
        if edge != self._travel_step:
            self._travel_step = edge
            self._travel_attempts = 0
            self._travel_phase = ""
            self._travel_npc = step.get("npc_id", -1)
            self._travel_menu = step.get("menu", -1)
            self._travel_progress_at = now
            self._travel_last_distance = 0

        if step["kind"] == "spaceship":
            npc_id = step["npc_id"]
            npc = self.npcs.get(npc_id)
            if npc is None:
                if npc_id == 38 and self.map_id in (27, 28, 29):
                    self._block_travel_step(now, "Ca Lích đã chuyển chỗ; tìm ở rừng kế bên")
                    return True
                self.set_action(f"Chờ {self._npc_label(npc_id)} tại trạm tàu {self._map_label(self.map_id)}")
                return True
            if not self._near_npc(npc):
                self._move_towards(*npc)
                self.set_action(f"Đi tới {self._npc_label(npc_id)} để sang {self._map_label(step['go_map'])}")
                return True
            if self._travel_phase == "menu":
                if now < self._travel_next:
                    self.set_action(f"Chờ xác nhận menu tàu tới {self._map_label(step['go_map'])}")
                    return True
                self._block_travel_step(now, f"NPC {self._npc_label(npc_id)} không mở menu tàu")
                return True
            if self._travel_phase == "wait":
                if now < self._travel_next:
                    self.set_action(f"Chờ tàu tới {self._map_label(step['go_map'])}")
                    return True
                self._travel_attempts += 1
                if self._travel_attempts >= 2:
                    self._block_travel_step(now, f"Tàu không chuyển map tới {self._map_label(step['go_map'])}")
                    return True
            self._send(33, struct.pack(">h", npc_id))
            self._travel_phase = "menu"
            self._travel_next = now + 5
            self.set_action(f"Xin menu tàu từ {self._map_label(self.map_id)} tới {self._map_label(step['go_map'])}")
            return True

        live = (step if step["kind"] == "drop" else
                next((wp for wp in self.waypoints
                      if tuple(wp["bounds"]) == tuple(step["bounds"])), None))
        if live is None:
            self._travel_blocked[edge] = now + 30
            self._travel_step = None
            self.set_action(f"Không thấy cổng từ {self._map_label(self.map_id)} → {self._map_label(step['go_map'])}; đổi tuyến")
            return True

        if self._travel_goal != goal or self._travel_map != self.map_id:
            self._travel_map = self.map_id
            self._travel_attempts = 0
            self._travel_next = 0
        x1, y1, x2, y2 = live["bounds"]
        x, y = (x1 + x2) // 2, (y1 + y2) // 2
        inside_exit = (x1 <= self.x <= x2 and y1 <= self.y <= y2 if step["kind"] == "drop"
                       else abs(x - self.x) <= 12 and abs(y - self.y) <= 12)
        if not inside_exit:
            distance = (x - self.x) ** 2 + (y - self.y) ** 2
            if distance < self._travel_last_distance:
                self._travel_last_distance = distance
                self._travel_progress_at = now
            elif now - self._travel_progress_at >= 12:
                self._travel_blocked[edge] = now + 30
                self._travel_step = None
                self.set_action(f"Không tiến được tới cổng sang {self._map_label(step['go_map'])}; thử đường khác")
                return True
            if not self._travel_last_distance:
                self._travel_last_distance = distance
            self._move_towards(x, y)
            self.set_action(f"Đang đi tới cổng sang {self._map_label(step['go_map'])}")
            return True
        if now >= self._travel_next and self._travel_attempts < 3:
            self._send(-23)
            self._travel_attempts += 1
            self._travel_next = now + 5
            self.set_action(f"Đang qua cổng tới {self._map_label(step['go_map'])} (lần {self._travel_attempts})")
        elif self._travel_attempts >= 3 and now >= self._travel_next:
            self._travel_blocked[edge] = now + 30
            self._travel_step = None
            self._travel_attempts = 0
            self.set_action(f"Cổng tới {self._map_label(step['go_map'])} không phản hồi; thử đường khác")
        return True


class BotCooperation:
    """Plan shared objectives; each client executes only its own protocol actions."""

    GROUP_KILLS = {(13, 0), (13, 1), (13, 2), (15, 1), (15, 2), (15, 3), (24, 4)}

    def __init__(self, manager):
        self.manager = manager
        self._lock = threading.RLock()
        self._next_plan = 0.0
        self._seen = {}
        self._orders = {}
        self._deferred = {}

    def _bots(self):
        with self.manager._lock:
            return list(self.manager._bots.values())

    def invalidate(self):
        with self._lock:
            self._next_plan = 0

    def defer(self, bot_id, until, message="Chờ đợt đăng ký đại hội; đồng đội tiếp tục công việc khác"):
        with self._lock:
            self._deferred[bot_id] = (until, message)
            self._next_plan = 0

    @staticmethod
    def _available(bot):
        return (bot.status == "running" and bot._ready and bot.player_id > 0
                and not bot._stop.is_set()
                and not bot._discarding and not bot._trade_phase and bot._skip_quest_id is None)

    def accepts_clan(self, bot, clan_id):
        return (bot.clan_id < 0 and bot.task.get("task_id", -1) >= 10
                and any(self._available(peer) and peer.clan_id == clan_id and peer.clan.get("role") in (0, 1)
                        and self._server(peer) == self._server(bot) for peer in self._bots()))

    def accepts_pvp(self, bot, player_id):
        order = self.order_for(bot, time.monotonic())
        return bool(order and order["kind"] == "pvp" and order["winner"] == player_id
                    and order["leader"] != bot.id)

    @staticmethod
    def _server(bot):
        return bot.config.host.casefold(), bot.config.port

    @staticmethod
    def _key(bot):
        task = bot.task
        return task.get("task_id", -1), task.get("index", -1)

    @classmethod
    def _request(cls, bot):
        return (bot.config.mode != "farm" and not (bot.config.mode == "ai" and bot._ai_goal == "farm")
                and (cls._key(bot) in cls.GROUP_KILLS or cls._key(bot) in ((12, 0), (16, 0), (18, 1), (19, 1))))

    @staticmethod
    def _orders_for(kind, leader, members, **data):
        order = dict(kind=kind, leader=leader.id, members=[b.player_id for b in members], **data)
        return {b.id: dict(order) for b in members}

    def _clan_orders(self, need, group, size):
        if need.clan_id < 0:
            leaders = [b for b in group if b.clan_id >= 0 and b.clan.get("role") in (0, 1)
                       and b.clan.get("count", 0) < b.clan.get("capacity", 0)]
            leader = max(leaders, key=lambda b: (b.clan.get("count", 0), -b.player_id), default=None)
            if not leader:
                creators = [b for b in group if b.clan_id < 0 and b.task.get("task_id", -1) >= 12]
                leader = max(creators, key=lambda b: (b.gold, b.task.get("task_id", -1), -b.player_id), default=None)
            if not leader:
                return None
            targets = [b for b in group if b.clan_id < 0 and b.task.get("task_id", -1) >= 10]
            if need not in targets:
                targets.insert(0, need)
            targets = [b for b in [need, *targets] if b != leader]
            targets = list(dict.fromkeys(targets))
            room = leader.clan["capacity"] - leader.clan["count"] if leader.clan_id >= 0 else 14
            targets = targets[:room]
            members = [leader, *targets]
            invite = [b.player_id for b in targets if b != leader and b.clan_id < 0]
            return self._orders_for("clan", leader, members, invite=invite)
        same = [b for b in group if b.clan_id == need.clan_id]
        missing = max(0, size - len(same))
        leader = next((b for b in same if b.clan.get("role") in (0, 1)), None)
        candidates = [b for b in group if b.clan_id < 0 and b.task.get("task_id", -1) >= 10]
        if missing and leader and candidates and leader.clan.get("count", 0) < leader.clan.get("capacity", 0):
            targets = candidates[:min(missing, leader.clan["capacity"] - leader.clan["count"])]
            return self._orders_for("clan", leader, [*same, *targets], invite=[b.player_id for b in targets])
        return None

    def _plan_request(self, need, group):
        task = need.task
        key = task.get("task_id", -1), task.get("index", -1)
        peers = [b for b in group if b != need
                 and (key == (16, 0) or b.task.get("task_id", -1) >= 10)]
        if key == (12, 0):
            return self._clan_orders(need, group, 3) if need.clan_id < 0 else {}
        if key == (16, 0):
            if need.gold < 1000000 and not need._pvp_ready:
                return {}  # Existing quest logic farms the minimum wager.
            previous = self._orders.get(need.id, {})
            partner = previous.get("opponent") if previous.get("kind") == "pvp" else need._pvp_target
            opponent = next((b for b in peers if b.player_id == partner
                             and (b.gold >= 1000000 or b._pvp_ready or need._pvp_ready)), None)
            if not opponent:
                opponent = min((b for b in peers if b.gold >= 1000000 or need._pvp_ready
                                and b._pvp_target == need.player_id),
                               key=lambda b: (b.hp <= 0, b.hp, b.player_id), default=None)
            if opponent:
                members = [need, opponent]
                # Keep the supporting bot near its own revival point between rounds.
                goal = PLANET_VILLAGE_MAPS[opponent.gender]
                zone = need.zone if need.map_id == goal else opponent.zone if opponent.map_id == goal else 0
                return self._orders_for("pvp", need, members, map=goal, zone=zone,
                                        winner=need.player_id, opponent=opponent.player_id,
                                        x=need.x, y=need.y, assembled=all(
                                            b.map_id == goal and b.zone == zone and b.hp > 0 for b in members))
            if peers:
                return self._orders_for("fund", need, [need, max(peers, key=lambda b: b.gold)])
            return None
        if key == (18, 1):
            # Prefer entrants in the same power bracket; elite hours accept every bracket.
            bracket = lambda b: sum(b.power >= limit for limit in (1500000, 15000000, 150000000, 1500000000))
            helpers = sorted(peers, key=lambda b: (bracket(b) != bracket(need), b.player_id))[:3]
            if len(helpers) == 3:
                return self._orders_for("tournament", need, [need, *helpers], map=52,
                                        zone=need.zone if need.map_id == 52 else 0, winner=need.player_id)
            return None
        dungeon = key == (19, 1)
        size = 5 if dungeon and need.clan.get("count", 0) < 5 else 3 if dungeon else 2
        formation = self._clan_orders(need, group, size)
        if formation:
            return formation
        if need.clan_id < 0:
            return None
        same = [b for b in peers if b.clan_id == need.clan_id]
        if dungeon:
            joined = need.clan.get("members", {}).get(need.player_id, {}).get("joined", 0)
            if not joined or time.time() - joined < 2 * 86400 or need.clan.get("count", 0) < 5:
                return None
            eligible = [b for b in same if time.time() - b.clan.get("members", {}).get(
                b.player_id, {}).get("joined", time.time()) >= 2 * 86400]
            helpers = [b for b in eligible if self._key(b) == (19, 1)]
            helpers += [b for b in eligible if b not in helpers][:max(0, 2-len(helpers))]
            if len(helpers) < 2:
                return None
            members = [need, *helpers]
            entered = 53 <= need.map_id <= 62
            goal = need.map_id if entered else 27
            zone = need.zone if need.map_id == goal else 0
            return self._orders_for("dungeon", need, members, map=goal, zone=zone, entered=entered,
                                    y=need.npcs.get(25, (1520, 336))[1] if goal == 27 else need.y,
                                    assembled=all(b.map_id == goal and b.zone == zone and b.hp > 0
                                                  and (entered or 1285 <= b.x <= 1645) for b in members))
        if not same:
            return None
        title = task["steps"][key[1]]["title"]
        mobs = need._match_quest_mobs(title)
        goal = need._best_quest_map(mobs) if mobs else None
        if goal is None:
            return None
        helper = next((b for b in same if MOVEMENT.plan(b.map_id, goal, gender=b.gender,
                                                       task_id=b.task.get("task_id", -1)) is not None), None)
        if helper:
            zone = need.zone if need.map_id == goal else helper.zone if helper.map_id == goal else 0
            members = [need, helper]
            return self._orders_for("farm", need, members, map=goal, zone=zone, mobs=sorted(mobs),
                                    assembled=all(b.map_id == goal and b.zone == zone and b.hp > 0 for b in members))
        return None

    def order_for(self, bot, now):
        registered = self._bots()
        with self._lock:
            if now >= self._next_plan:
                self._next_plan = now + 0.5
                bots = [b for b in registered if self._available(b)]
                requests = [(b, self._key(b)) for b in bots if self._request(b) and not (
                    (b._pvp_ready or b.map_id == 51) and self._orders.get(b.id, {}).get("leader", b.id) != b.id)]
                live = {(b.id, *key) for b, key in requests}
                self._seen = {k: v for k, v in self._seen.items() if k in live}
                for b, key in requests:
                    self._seen.setdefault((b.id, *key), now)
                requests.sort(key=lambda entry: (not entry[0]._pvp_ready, entry[1] != (12, 0),
                                                 self._seen[(entry[0].id, *entry[1])], entry[0].player_id))
                orders, occupied = {}, set()
                for need, key in requests:
                    if need.id in occupied or self._key(need) != key:
                        continue
                    deferred = self._deferred.get(need.id)
                    if deferred and deferred[0] > now:
                        orders[need.id] = dict(kind="wait", leader=need.id, message=deferred[1])
                        continue
                    group = [b for b in bots if self._server(b) == self._server(need) and b.id not in occupied
                             and (not (b._pvp_ready or b.map_id == 51)
                                  or self._orders.get(b.id, {}).get("leader", b.id) == need.id)]
                    busy_clan_leader = (key == (12, 0) and need.clan_id < 0 and any(
                        b not in group and self._server(b) == self._server(need) and b.clan_id >= 0
                        and b.clan.get("role") in (0, 1) and b.clan.get("count", 0) < b.clan.get("capacity", 0)
                        for b in bots))
                    plan = None if busy_clan_leader else self._plan_request(need, group)
                    if plan:
                        orders.update(plan)
                        occupied.update(plan)
                    elif plan is None:
                        message = ("Chờ bang đủ 5 thành viên, tuổi thành viên 2 ngày và 2 bot đồng đội" if self._key(need) == (19, 1)
                                   else "Chờ 3 bot đồng đội cùng đăng ký đại hội" if self._key(need) == (18, 1)
                                   else "Chờ bot đồng đội sẵn sàng cùng làm nhiệm vụ")
                        orders[need.id] = dict(kind="wait", leader=need.id, message=message)
                self._orders = orders
            return self._orders.get(bot.id) if self._available(bot) else None


class BotManager:
    MAX_BOTS = 50

    def __init__(self, store: ConfigStore | None = None):
        self._lock = threading.RLock()
        self._bots: dict[str, BotRunner] = {}
        self._store = store or ConfigStore()
        self._closing = False
        self._cooperation = BotCooperation(self)
        for record in self._store.load():
            bot_id = record["id"]
            if not isinstance(bot_id, str) or not re.fullmatch(r"[0-9a-f]{10}", bot_id):
                raise ValueError("ID bot đã lưu không hợp lệ")
            config = BotConfig(**record["config"])
            bot = BotRunner(config, bot_id)
            bot._cooperation = self._cooperation
            self._bots[bot_id] = bot

    def _save(self) -> None:
        self._store.save([{"id": bot.id, "config": asdict(bot.config)} for bot in self._bots.values()])

    def create(self, config: BotConfig) -> BotRunner:
        return self.create_many([config])[0]

    def create_many(self, configs: list[BotConfig]) -> list[BotRunner]:
        with self._lock:
            if not configs or len(self._bots) + len(configs) > self.MAX_BOTS:
                raise ValueError(f"Tối đa {self.MAX_BOTS} bot trong một ứng dụng")
            existing = {(bot.config.host, bot.config.port, bot.config.username.lower()) for bot in self._bots.values()}
            for config in configs:
                key = (config.host, config.port, config.username.lower())
                if key in existing:
                    raise ValueError(f"Tài khoản {config.username} đã có bot trên server này")
                existing.add(key)
            created = [BotRunner(config) for config in configs]
            for bot in created:
                bot._cooperation = self._cooperation
                self._bots[bot.id] = bot
            try:
                self._save()
            except Exception:
                for bot in created:
                    self._bots.pop(bot.id, None)
                    bot.close()
                raise
            return created

    def start_many(self, bots: list[BotRunner]) -> None:
        def stagger() -> None:
            for bot in bots:
                with self._lock:
                    if self._closing:
                        return
                    present = self._bots.get(bot.id) is bot
                if present:
                    bot.start()
                time.sleep(0.3)
        threading.Thread(target=stagger, name="BotBatchStart", daemon=True).start()

    def get(self, bot_id: str) -> BotRunner:
        with self._lock:
            if bot_id not in self._bots:
                raise KeyError(bot_id)
            return self._bots[bot_id]

    def all(self) -> list[dict]:
        with self._lock:
            return [bot.snapshot() for bot in self._bots.values()]

    def remove(self, bot_id: str) -> None:
        bot = self.get(bot_id)
        bot.close()
        with self._lock:
            self._bots.pop(bot_id, None)
            self._save()

    def remove_all(self) -> int:
        with self._lock:
            bots = list(self._bots.values())
            self._bots.clear()
            try:
                self._save()
            except Exception:
                self._bots.update((bot.id, bot) for bot in bots)
                raise
        for bot in bots:
            bot.close()
        return len(bots)

    def update_config(self, bot_id: str, config: BotConfig) -> BotRunner:
        with self._lock:
            bot = self.get(bot_id)
            old = bot.config
            if (config.username, config.host, config.port) != (old.username, old.host, old.port):
                raise ValueError("Không thể đổi tài khoản hoặc server của bot đã tạo")
            bot.config = config
            bot._shop_phase = 0
            try:
                self._save()
            except Exception:
                bot.config = old
                raise
            if old.mode == "ai" and config.mode != "ai":
                if bot._ai_future is not None:
                    bot._ai_future.cancel()
                    bot._ai_future = None
                bot._ai_shop_goal = None
            elif old.mode != "ai" and config.mode == "ai":
                bot._ai_next = 0
        return bot

    def close(self) -> None:
        with self._lock:
            self._closing = True
            bots = list(self._bots.values())
        for bot in bots:
            bot.close()
