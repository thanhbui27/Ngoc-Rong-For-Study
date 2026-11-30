"""Small waypoint graph from the repository's clean map template seed."""

from __future__ import annotations

import re
import json
from collections import deque
from pathlib import Path
from functools import lru_cache

from protocol import Reader

SEED = Path(__file__).resolve().parent.parent / "ngocrong-clean.sql"
ROW = re.compile(r"^\((\d+), '((?:''|[^'])*)', '[^']*', \d+, \d+, '([^']*)', '([^']*)'")
MOB_ROW = re.compile(r"^\((\d+), \d+, '((?:''|[^'])*)', (\d+),")
NPC_ROW = re.compile(r"^\((\d+), '((?:''|[^'])*)',")
ITEM_ROW = re.compile(r"^\((\d+), (\d+), (\d+), '((?:''|[^'])*)', '((?:''|[^'])*)', (\d+), (-?\d+), \d+, (\d+)\)[,;]$")
PART_ROW = re.compile(r"^\((\d+), ([012]), '(\[.*\])'\)[,;]$")
SKILL_ROW = re.compile(r"^\((\d+), (\d+), '((?:''|[^'])*)', .*?, '(\[\{.*\}\])', '")
OPTION_ROW = re.compile(r"^\((\d+), '((?:''|[^'])*)', \d+\)[,;]$")
MOB_SPAWN = re.compile(r"\[(\d+),(\d+),(\d+),-?\d+,-?\d+\]")
CAPTION_ROW = re.compile(r"^\((\d+), .*, (\d+)\)[,;]$")
WAYPOINT = re.compile(r'"([^"\[\]]+)",(-?\d+),(-?\d+),(-?\d+),(-?\d+),([01]),([01]),(-?\d+),(-?\d+),(-?\d+)\]')
HEAD_AVATAR_ROW = re.compile(r"^\((\d+), (\d+)\)[,;]$")


class Routes:
    def __init__(self, seed: Path = SEED):
        self.maps: dict[int, list[dict]] = {}
        self.map_names: dict[int, str] = {}
        self.farm_maps: set[int] = set()
        self.mob_names: dict[int, str] = {}
        self.npc_names: dict[int, str] = {}
        self.npc_parts: dict[int, tuple[int, int, int]] = {}
        self.item_names: dict[int, str] = {}
        self.item_descriptions: dict[int, str] = {}
        self.item_types: dict[int, int] = {}
        self.item_genders: dict[int, int] = {}
        self.item_power_require: dict[int, int] = {}
        self.item_icon_ids: dict[int, int] = {}
        self.item_parts: dict[int, int] = {}
        self.parts: dict[int, dict] = {}
        self.option_names: dict[int, str] = {}
        self.avatar_by_head: dict[int, int] = {}
        self.mob_hp: dict[int, int] = {}
        self.skills_by_id: dict[int, dict] = {}
        self.map_mobs: dict[int, list[tuple[int, int, int]]] = {}
        self.power_thresholds: list[int] = []
        if not seed.exists():
            return
        in_maps = False
        in_mobs = False
        in_captions = False
        in_npcs = False
        in_items = False
        in_options = False
        in_head_avatars = False
        in_skills = False
        in_parts = False
        with seed.open(encoding="utf-8") as source:
            for line in source:
                if line.startswith("INSERT INTO `part`"):
                    in_parts = True
                    continue
                if in_parts:
                    match = PART_ROW.match(line)
                    if match:
                        self.parts[int(match.group(1))] = {"type": int(match.group(2)), "frames": json.loads(match.group(3))}
                    elif line.startswith("CREATE TABLE") or line.strip() == "--":
                        in_parts = False
                    continue
                if line.startswith("INSERT INTO `map_template`"):
                    in_maps = True
                    in_mobs = False
                    in_captions = False
                    continue
                if line.startswith("INSERT INTO `skill_template`"):
                    in_skills = True
                    in_maps = in_mobs = in_captions = in_npcs = in_items = in_options = False
                    continue
                if in_skills:
                    match = SKILL_ROW.match(line)
                    if match:
                        try:
                            levels = json.loads(match.group(4).replace('\\"', '"'))
                        except json.JSONDecodeError:
                            levels = []
                        for level in levels:
                            self.skills_by_id[int(level["id"])] = {
                                "id": int(level["id"]),
                                "gender": int(match.group(1)), "template_id": int(match.group(2)),
                                "name": match.group(3).replace("''", "'"),
                                "power_require": level.get("power_require", 0),
                                "point": level.get("point", 0),
                                "mana_use": level.get("mana_use", 0),
                                "cool_down": level.get("cool_down", 0),
                                "damage": level.get("damage", 0),
                            }
                    elif line.startswith("CREATE TABLE") or line.strip() == "--":
                        in_skills = False
                    continue
                if line.startswith("INSERT INTO `item_template`"):
                    in_items = True
                    in_maps = in_mobs = in_captions = in_npcs = False
                    continue
                if line.startswith("INSERT INTO `item_option_template`"):
                    in_options = True
                    in_items = in_maps = in_mobs = in_captions = in_npcs = False
                    continue
                if in_options:
                    match = OPTION_ROW.match(line.rstrip())
                    if match:
                        self.option_names[int(match.group(1))] = match.group(2).replace("''", "'")
                    elif line.startswith("CREATE TABLE") or line.strip() == "--":
                        in_options = False
                    continue
                if line.startswith("INSERT INTO `head_avatar`"):
                    in_head_avatars = True
                    in_maps = in_mobs = in_captions = in_npcs = in_items = False
                    continue
                if in_head_avatars:
                    match = HEAD_AVATAR_ROW.match(line)
                    if match:
                        self.avatar_by_head[int(match.group(1))] = int(match.group(2))
                    elif line.startswith("CREATE TABLE") or line.strip() == "--":
                        in_head_avatars = False
                    continue
                if in_items:
                    match = ITEM_ROW.match(line)
                    if match:
                        item_id, item_type = int(match.group(1)), int(match.group(2))
                        self.item_types[item_id] = item_type
                        self.item_genders[item_id] = int(match.group(3))
                        self.item_names[item_id] = match.group(4).replace("''", "'")
                        self.item_descriptions[item_id] = match.group(5).replace("''", "'")
                        self.item_icon_ids[item_id] = int(match.group(6))
                        self.item_parts[item_id] = int(match.group(7))
                        self.item_power_require[item_id] = int(match.group(8))
                    elif line.startswith("CREATE TABLE") or line.strip() == "--":
                        in_items = False
                    continue
                if line.startswith("INSERT INTO `mob_template`"):
                    in_mobs = True
                    in_maps = False
                    in_captions = False
                    continue
                if line.startswith("INSERT INTO `caption`"):
                    in_captions = True
                    in_mobs = in_maps = False
                    continue
                if line.startswith("INSERT INTO `npc_template`"):
                    in_npcs = True
                    in_maps = in_mobs = in_captions = False
                    continue
                if in_npcs:
                    match = NPC_ROW.match(line)
                    if match:
                        self.npc_names[int(match.group(1))] = match.group(2).replace("''", "'")
                        visual = re.match(r"^\(\d+, '(?:''|[^'])*', (-?\d+), (-?\d+), (-?\d+)", line)
                        if visual:
                            self.npc_parts[int(match.group(1))] = tuple(map(int, visual.groups()))
                    elif line.startswith("CREATE TABLE"):
                        in_npcs = False
                    continue
                if in_captions:
                    match = CAPTION_ROW.match(line)
                    if match:
                        self.power_thresholds.append(int(match.group(2)))
                    elif line.startswith("CREATE TABLE"):
                        in_captions = False
                    continue
                if in_mobs:
                    match = MOB_ROW.match(line)
                    if match:
                        self.mob_names[int(match.group(1))] = match.group(2).replace("''", "'")
                        self.mob_hp[int(match.group(1))] = int(match.group(3))
                    elif line.startswith("CREATE TABLE"):
                        in_mobs = False
                    continue
                if not in_maps:
                    continue
                match = ROW.match(line)
                if not match:
                    if line.strip() == "--" or line.startswith("CREATE TABLE"):
                        in_maps = False
                    continue
                map_id = int(match.group(1))
                self.map_names[map_id] = match.group(2).replace("''", "'")
                spawns = [tuple(map(int, spawn)) for spawn in MOB_SPAWN.findall(match.group(4))]
                self.map_mobs[map_id] = spawns
                if spawns:
                    self.farm_maps.add(map_id)
                self.maps[map_id] = [
                    {"name": hit[0], "bounds": tuple(int(value) for value in hit[1:5]),
                     "enter": hit[5] == "1", "offline": hit[6] == "1", "go_map": int(hit[7])}
                    for hit in WAYPOINT.findall(match.group(3))
                ]

    def character_parts(self, head: int, gender: int, worn: dict,
                        appearance: tuple[int, int, int] | None = None,
                        catalog: dict | None = None) -> list[list]:
        parts = (catalog or {}).get("parts") or self.parts
        items = (catalog or {}).get("items", {})
        shirt, pants = worn.get(0, {}).get("id"), worn.get(1, {}).get("id")
        body = items.get(shirt, {}).get("part", self.item_parts.get(shirt, -1))
        leg = items.get(pants, {}).get("part", self.item_parts.get(pants, -1))
        if parts.get(body, {}).get("type") != 1:
            body = 59 if gender == 1 else 57
        if parts.get(leg, {}).get("type") != 2:
            leg = 60 if gender == 1 else 58
        head, body, leg = appearance or (head, body, leg)
        return [parts.get(part_id, {}).get("frames", []) for part_id in (head, leg, body)]

    def character_layers(self, head: int, gender: int, worn: dict,
                         appearance: tuple[int, int, int] | None = None,
                         catalog: dict | None = None) -> list[dict]:
        # Use the same standing frames and anchors as Part Studio's preview.
        parts = self.character_parts(head, gender, worn, appearance, catalog)
        layers = []
        for frames, frame_id, x, y in zip(parts, (0, 1, 1), (-13, -8, -9), (-34, -10, -16)):
            if len(frames) <= frame_id:
                return []
            icon, dx, dy = frames[frame_id]
            if icon <= 0:
                return []
            layers.append({"icon_id": icon, "x": 96 + (x + dx) * 3, "y": 168 + (y + dy) * 3})
        return layers

    def player_level(self, power: int) -> int:
        return max((index for index, threshold in enumerate(self.power_thresholds) if power >= threshold), default=0)

    def best_farm_map(self, start: int, power: int, damage: int,
                      excluded: set[int] | None = None, target_templates: set[int] | None = None) -> int | None:
        if start not in self.maps:
            return None
        excluded = excluded or set()
        queue = deque([(start, 0)])
        seen = {start}
        best: tuple[tuple[int, int, int], int] | None = None
        level_limit = self.player_level(power) + 2
        hp_limit = max(250, damage * 25)
        while queue:
            current, distance = queue.popleft()
            if current not in excluded:
                spawns = self.map_mobs.get(current, [])
                eligible = [(template, level, reward) for template, level, reward in spawns
                            if (target_templates is not None and template in target_templates)
                            or (target_templates is None and level <= level_limit and self.mob_hp.get(template, 0) <= hp_limit)]
                if eligible:
                    score = (max(level for _, level, _ in eligible), max(reward for _, _, reward in eligible), -distance)
                    if best is None or score > best[0]:
                        best = (score, current)
            for waypoint in self.maps.get(current, []):
                destination = waypoint["go_map"]
                if destination in self.maps and destination not in seen:
                    seen.add(destination)
                    queue.append((destination, distance + 1))
        return best[1] if best else None

    def nearest_farm_map(self, start: int, excluded: set[int] | None = None) -> int | None:
        if start not in self.maps:
            return None
        excluded = excluded or set()
        queue = deque([start])
        seen = {start}
        while queue:
            current = queue.popleft()
            if current in self.farm_maps and current not in excluded:
                return current
            for waypoint in self.maps.get(current, []):
                destination = waypoint["go_map"]
                if destination not in seen and destination in self.maps:
                    seen.add(destination)
                    queue.append(destination)
        return None

    def next_hop(self, start: int, goal: int) -> dict | None:
        if start == goal or start not in self.maps or goal not in self.maps:
            return None
        queue = deque([(start, None)])
        seen = {start}
        while queue:
            current, first = queue.popleft()
            for waypoint in self.maps.get(current, []):
                destination = waypoint["go_map"]
                if destination in seen or destination not in self.maps:
                    continue
                hop = first or waypoint
                if destination == goal:
                    return hop
                seen.add(destination)
                queue.append((destination, hop))
        return None


@lru_cache(maxsize=1)
def preview_animations() -> dict:
    """Reuse the client's pose table and the server's skill/effect resources."""
    root = Path(__file__).resolve().parent.parent
    poses = json.loads((root / "tools/clone-server/char-poses.json").read_text(encoding="utf-8"))["poses"]
    base = root / "Server/resources/ThanhBN/update_data"
    effects, skills = {}, {}
    reader = Reader((base / "effect").read_bytes())
    for _ in range(reader.u16()):
        effect_id = reader.u16()
        effects[effect_id] = [[reader.u16(), reader.i8(), reader.i8()] for _ in range(reader.u8())]
    reader = Reader((base / "skill").read_bytes())
    count = reader.u16()
    for _ in range(count):
        skill_id = reader.u16()
        if skill_id == 1111:
            skill_id = count - 1
        reader.i16()
        reader.u8()
        animations = []
        for _ in range(2):
            frames = []
            for _ in range(reader.u8()):
                pose = reader.u8()
                layers = [[reader.i16(), reader.i16(), reader.i16()] for _ in range(3)]
                arrow = [reader.i16(), reader.i16(), reader.i16()]
                frames.append({"pose": pose, "effects": layers, "arrow": arrow})
            animations.append(frames)
        skills[skill_id] = animations
    named = {}
    # The seed supplies strip lengths; the existing animation manifest records repaired strips.
    in_names = False
    for line in SEED.read_text(encoding="utf-8").splitlines():
        if line.startswith("INSERT INTO `img_by_name`"):
            in_names = True
            continue
        if in_names:
            match = re.match(r"^\(\d+, '([a-z0-9_]+)', (\d+)\)", line)
            if match:
                named[match[1]] = int(match[2])
            elif line.startswith(("--", "CREATE TABLE")):
                in_names = False
    manifest = root / "tools/part-editor/full-body-animation.json"
    if manifest.is_file():
        for mount in json.loads(manifest.read_text(encoding="utf-8")).get("mounts", []):
            for name in mount["names"]:
                named[name] = 12
    reader = Reader((root / "Server/resources/ThanhBN/map/tile_set_info").read_bytes())
    collision = {}
    for tile_set in range(1, reader.u8() + 1):
        flags = {}
        for _ in range(reader.u8()):
            mask = reader.i32()
            for tile in reader.raw(reader.u8()):
                flags[tile] = flags.get(tile, 0) | mask
        collision[tile_set] = flags
    return {"poses": poses, "skills": skills, "effects": effects, "named": named, "collision": collision}
