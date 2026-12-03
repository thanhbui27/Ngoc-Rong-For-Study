"""Run the production bot tick/packet loop against the real Java TaskService.

World geometry/NPCs/mobs/tasks come from the clean SQL seed. The driver models
travel, respawns, quest drops and resource-rich combat, not the full game server.
No task completion is inferred from bot.action, and no skip-task packet is allowed.
Each independent step probe is explicitly labelled; the continuous run stops at
its first blocked objective. Results are evidence about this model, not live play.
"""
from __future__ import annotations

import argparse
import base64
from collections import Counter, deque
import csv
from functools import lru_cache
import json
from pathlib import Path
import re
import struct
import subprocess
import sys
import tempfile
import uuid
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import bot
from bot import BotConfig, BotRunner, BotManager, ROUTES
from storage import ConfigStore
from movement import SHIP_DESTINATIONS, STATION_NPCS
from protocol import ItemMap, java_utf

ROOT = Path(__file__).resolve().parents[2]


@lru_cache(maxsize=1)
def seed_text():
    return (ROOT / "ngocrong-clean.sql").read_text(encoding="utf-8")


def seed_rows(table):
    source = seed_text()
    for block in re.finditer(r"INSERT INTO `" + table + r"`[^\n]*\n(.*?);\n", source, re.S):
        for row in re.finditer(r"(?ms)^\((.*?)\)(?:,|;)?(?=\s*(?:\n\(|\Z))", block[1]):
            yield next(csv.reader([row[1]], quotechar="'", skipinitialspace=True, escapechar="\\"))


@lru_cache(maxsize=1)
def templates():
    tasks = {int(row[0]): dict(id=int(row[0]), name=row[1], steps=[])
             for row in seed_rows("task_main_template")}
    for row in seed_rows("task_sub_template"):
        tasks[int(row[0])]["steps"].append(dict(title=row[1], max_count=int(row[2]),
                                             npc_id=int(row[4]), map_id=int(row[5])))
    return tasks


@lru_cache(maxsize=1)
def geometry():
    result = {}
    for row in seed_rows("map_template"):
        # Same nested-array repair used by Manager when loading the SQL template.
        arrays = [json.loads(row[5].replace('["[', '[[').replace(']"]', ']]').replace('","', ','))]
        arrays.extend([[int(n) for n in entry.split(",")]
                       for entry in re.findall(r"\[(-?\d+(?:\s*,\s*-?\d+)+)\]", row[i])]
                      for i in (6, 7))
        result[int(row[0])] = dict(name=row[1], waypoints=arrays[0], mobs=arrays[1], npcs=arrays[2])
    return result


class JavaTasks:
    def __init__(self, classpath, log):
        self.errors = log.open("w", encoding="utf-8")
        self.process = subprocess.Popen(["java", "-Xmx256m", "-cp", classpath,
                                         "nro.services.QuestSimulationBridge"],
                                        stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=self.errors, text=True, encoding="utf-8", cwd=ROOT / "Server")
        task_source = (ROOT / "Server/src/main/java/nro/services/TaskService.java").read_text(encoding="utf-8")
        kill_source = task_source.split("void checkDoneTaskKillBoss",1)[1].split("void checkDoneTaskKillMob",1)[0]
        boss_types = re.findall(r"case BossFactory\.(\w+):",kill_source)
        boss_types.append("BLACKGOKU")  # Spawned by BossFactory.initBoss; its quest objective is the ring drop.
        self.call(op="load", tasks=list(templates().values()), skills=list(ROUTES.skills_by_id.values()),
                  world_maps=[dict(id=id,mobs=data["mobs"]) for id,data in geometry().items()],
                  boss_types=boss_types, flags=[dict(id=int(row[0]),name=row[2],gold=int(row[3]),gems=int(row[4]))
                                               for row in seed_rows("flag_bag")], items=[
            dict(id=id, name=name, type=ROUTES.item_types[id])
            for id, name in ROUTES.item_names.items() if id < 3200])

    def call(self, **event):
        self.process.stdin.write(json.dumps(event, ensure_ascii=True) + "\n")
        self.process.stdin.flush()
        line = self.process.stdout.readline()
        if not line:
            raise RuntimeError("Java simulation exited; inspect the server log")
        response = json.loads(line)
        if "error" in response:
            raise RuntimeError(response["error"])
        return response

    def close(self):
        self.process.stdin.close()
        try:
            self.process.wait(timeout=5)
        except subprocess.TimeoutExpired:
            self.process.kill()
            self.process.wait()
        self.process.stdout.close()
        self.errors.close()


def prepare_runner(r, gender, send):
    r._send = send
    r.gender = gender
    r.hp = r.max_hp = r.mp = r.max_mp = 10000
    r.damage = 2000000
    r.base_damage = 10000
    r.power = 2000000000
    r.potential = 100000
    r.stamina = r.max_stamina = 100
    r.bag_capacity = 40
    r.learned_skill_ids = {(0, 14, 28)[gender]}


class Simulation:
    def __init__(self, java, gender, task=0, index=0, prerequisites=False, cooperative=False):
        self.java, self.maps = java, geometry()
        self.now = 1000.0
        self.queue = deque()
        self.trace = deque(maxlen=25)
        self.commands = Counter()
        self.karin_confirmed = False
        self.runner = BotRunner(BotConfig("Quest audit", "audit-only", "unused", gender=gender, stat="off"))
        r = self.runner
        prepare_runner(r, gender, lambda command, payload=b"": self.queue.append((command, payload)))
        r.player_id = 1234
        try:
            self.server = java.call(op="reset", gender=gender, task=task, index=index,
                                    map=39 + gender if task == 0 and index == 0 else 21 + gender,
                                    power=r.power, prerequisites=prerequisites,cooperative=cooperative)
        except BaseException:
            r.close()
            raise
        self.deliver(self.server)
        title = r.task["steps"][index]["title"]
        self.map_packet(39 + gender if task == 0 and index == 0 else 21 + gender, 100, 300)
        self.entry_progress = (task, index, title) if (self.server["task"], self.server["index"]) != (task, index) else None

    def deliver(self, response):
        self.server = response
        for packet in response.get("packets", []):
            self.runner._packet(packet["command"], base64.b64decode(packet["payload"]))
        if "power" in response:
            self.runner.power = response["power"]
        if "drops" in response:
            self.runner.items = {row["map_id"]: ItemMap(**row) for row in response["drops"]}
        if "bosses" in response:
            self.runner._actors.clear()
            for row in response["bosses"] + response.get("players",[]):
                data = (struct.pack(">iiBBBBBh",row["id"],-1,0,0,row.get("pk",3),0,0,0) + java_utf(row["name"])
                        + struct.pack(">iihhBBhh",row["hp"],row["max_hp"],0,0,0,255,row["x"],row["y"]))
                self.runner._packet(-5,data)
                self.runner._packet(-103,struct.pack(">BiB",1,row["id"],row.get("flag",0)))
        if "flag" in response:
            self.runner._packet(-103,struct.pack(">BiB",1,self.runner.player_id,response["flag"]))

    def event(self, **event):
        self.deliver(self.java.call(**event))

    def map_packet(self, id, x, y, zone=0):
        r, data = self.runner, self.maps[id]
        payload = bytes([id, 0, 0, 0, 0]) + java_utf(data["name"]) + bytes([zone]) + struct.pack(">hh", x, y)
        payload += bytes([len(data["waypoints"])])
        for wp in data["waypoints"]:
            payload += struct.pack(">hhhhBB", *wp[1:7]) + java_utf(wp[0])
        payload += bytes([len(data["mobs"])])
        for template, level, hp, mx, my in data["mobs"]:
            payload += bytes(5) + bytes([template, 0]) + struct.pack(">iBi", hp, level, hp)
            payload += struct.pack(">hhBBB", mx, my, 5, 0, 0)
        payload += b"\x00" + bytes([len(data["npcs"])])
        for npc, nx, ny, avatar in data["npcs"]:
            payload += struct.pack(">BhhBh", 1, nx, ny, npc, avatar)
        payload += b"\x00"
        r._packet(-24, payload)
        self.event(op="location", map=id, x=x, y=y)

    def menu(self, npc, options):
        self.runner._packet(32, struct.pack(">h", npc) + java_utf("Menu")
                            + bytes([len(options)]) + b"".join(java_utf(x) for x in options))

    def handle(self, command, payload):
        r = self.runner
        self.commands[command] += 1
        self.trace.append(dict(at=round(self.now, 1), command=command, payload=payload.hex(),
                               map=r.map_id, x=r.x, y=r.y))
        if command == 126:
            raise AssertionError("Quest simulation must never skip a mission")
        if command == -7:
            x, y = struct.unpack(">hh", payload[1:5])
            self.event(op="location", map=r.map_id, x=x, y=y)
        elif command == -23:
            if r.map_id in (45, 46) and 35 <= r.x <= 685 and 550 <= r.y <= 560:
                self.map_packet(r.map_id + 1, 420 if r.map_id == 45 else 636, 150)
                return
            wp = next((wp for wp in self.maps[r.map_id]["waypoints"]
                       if wp[1] - 12 <= r.x <= wp[3] + 12 and wp[2] - 12 <= r.y <= wp[4] + 12), None)
            if wp:
                if 53 <= r.map_id <= 62:
                    self.event(op="dungeon_waypoint",map=wp[7],x=wp[8],y=wp[9])
                    if self.server["map"] != r.map_id:
                        self.map_packet(self.server["map"],self.server["x"],self.server["y"],self.server["zone"])
                    return
                self.map_packet(wp[7], wp[8], wp[9])
        elif command == -15:
            r.hp = r.max_hp
            self.map_packet(21 + r.gender, 200, 336)
        elif command == 33:
            id = struct.unpack(">h", payload)[0]
            npc = r.npcs.get(id)
            if not npc:
                return
            self.event(op="npc", id=id, x=npc[0], y=npc[1])
            if (r.x - npc[0]) ** 2 + (r.y - npc[1]) ** 2 > 60 ** 2:
                return
            if id in (25,44):
                pass  # Production NPC menus and admission checks run in Java.
            elif id in STATION_NPCS.values():
                if r.map_id == 19:
                    self.menu(id,["Đến chỗ Kuku (20 triệu vàng)","Đến Cold","Đến Nappa","Từ chối"])
                elif r.map_id == 68:
                    self.menu(id,["Đồng ý","Từ chối"])
                else:
                    self.menu(id, ["Tàu", "Tàu", "Tàu"])
            elif id == 38:
                self.menu(id,["Kể chuyện","Quay về quá khứ"] if r.map_id == 102
                          else ["Kể chuyện","Đi đến tương lai","Từ chối"])
            elif id == 23 and ((self.server["task"],self.server["index"]) == (18,1)
                               or r._coop_order and r._coop_order["kind"] == "tournament"):
                self.menu(id,["Thông tin Chi tiết","Đăng kí","Giải Siêu Hạng"])
            elif id == 5:
                pass
            elif id == 3:
                self.event(op="open_box")
            elif id == 18 and self.server["task"] == 10 and self.server["index"] == 0:
                self.menu(18, ["Thách đấu Thần Mèo"])
        elif command == 32:
            id, choice = struct.unpack(">hb", payload)
            if id in (25,44):
                self.event(op="client",command=32,payload=base64.b64encode(payload).decode())
            elif (r.map_id,id) == (19,12) and choice == 2:
                self.map_packet(68,90,408)
            elif (r.map_id,id) == (68,12) and choice == 0:
                self.map_packet(19,1140,360)
            elif id == 38 and r.map_id in (27,28,29) and choice == 1 and self.server["task"] >= 20:
                self.event(op="future_start")
            elif (r.map_id,id) == (102,38) and choice == 1:
                self.map_packet(24,200,300)
            elif (r.map_id,id) == (84,10) and choice == 0:
                self.map_packet(24+r.gender,200,300)
            elif id == STATION_NPCS.get(r.map_id):
                destinations = SHIP_DESTINATIONS[r.map_id]
                destination = next((dest for dest, menu in destinations if menu == choice), None)
                if destination is not None and self.server["task"] != 7:
                    self.map_packet(destination, 200, 300)
            elif id == 18 and r.map_id == 46:
                if not self.karin_confirmed:
                    self.karin_confirmed = True
                    self.menu(18, ["Đồng ý giao đấu"])
            elif id == 5:
                self.event(op="client",command=32,payload=base64.b64encode(payload).decode())
            elif id == 23 and choice == 1:
                self.menu(23,["Giải Ngoại hạng (10.000 vàng)","Từ chối"])
            elif id == 23 and choice == 0:
                self.event(op="client",command=32,payload=base64.b64encode(payload).decode())
        elif command in (-46,-57,-43,-59,34,21):
            self.event(op="client",command=command,payload=base64.b64encode(payload).decode())
        elif command == -105:
            self.event(op="transport_ack")
            if self.server.get("map") != r.map_id:
                self.map_packet(self.server["map"],self.server["x"],self.server["y"],self.server["zone"])
        elif command == -40:
            if payload[0] == 0 and r.map_id == 21 + r.gender:
                self.event(op="box")
        elif command == -34:
            r._packet(-34, b"\x01" + java_utf("Thu hoạch"))
        elif command == 22:
            self.event(op="harvest")
        elif command == -30 and payload[:1] == b"\x10":
            self.event(op="potential")
        elif command == 54:
            mob = r.mobs.get(payload[0])
            if mob and mob.hp > 0 and (mob.x - r.x) ** 2 + (mob.y - r.y) ** 2 <= 80 ** 2:
                self.event(op="kill", id=mob.template_id,index=payload[0])
                mob.hp = 0
                # A normal server respawn; do not alter the bot's target selection.
                if not 53 <= r.map_id <= 62:
                    mob.hp = mob.max_hp
        elif command == -20:
            id = struct.unpack(">H", payload)[0]
            item = r.items.get(id)
            if item and (item.x - r.x) ** 2 + (item.y - r.y) ** 2 <= 80 ** 2:
                self.event(op="pickup", map_item_id=id)
                r.items.pop(id, None)
                r._packet(-20, payload)
        elif command == -60:
            id = struct.unpack(">i", payload)[0]
            if id > 0:
                self.event(op="pvp_attack",id=id)
                return
            if id in r._actors and id < 0:
                self.event(op="boss_attack",id=id)
                return
            expected = (-351003 - ((r.player_id + 128) % 256 - 128) if r.map_id == 46
                        else -10251003 - r.player_id)
            if id == expected and (self.server["task"], self.server["index"]) in ((10, 0), (10, 1)):
                self.event(op="duel")

    def run_step(self, limit=None):
        if self.entry_progress:
            task, index, title = self.entry_progress
            self.entry_progress = None
            return dict(task=task, index=index, title=title, status="progressed", ticks=0,
                        seconds=0, next=[self.server["task"], self.server["index"]])
        initial = (self.server["task"], self.server["index"])
        title = self.runner.task["steps"][initial[1]]["title"]
        if limit is None:
            limit=max(3000,templates()[initial[0]]["steps"][initial[1]]["max_count"]*4+500)
            if initial[0] == 30:
                limit = max(limit, 60000 if initial[1] == 6 else 15000)
        self.trace.clear()
        start, progress_at, previous = self.now, self.now, None
        for tick in range(limit):
            self.now += 0.8
            with patch("bot.time.monotonic", return_value=self.now):
                self.runner._tick()
                for _ in range(100):
                    if not self.queue:
                        break
                    self.handle(*self.queue.popleft())
                else:
                    raise AssertionError("More than 100 packets in one tick: protocol response loop")
                self.event(op="world_tick",now=self.now)
                if (self.server.get("map"),self.server.get("zone")) != (self.runner.map_id,self.runner.zone):
                    self.map_packet(self.server["map"],self.server["x"],self.server["y"],self.server["zone"])
                # The private Tau encounter triggers from a server-world callback.
                if (self.server["task"], self.server["index"]) == (9, 1) and self.runner.map_id == 47:
                    self.event(op="encounter")
            current = (self.server["task"], self.server["index"])
            if current != initial:
                return dict(task=initial[0], index=initial[1], title=title, status="progressed",
                            ticks=tick + 1, seconds=round(self.now - start, 1), next=list(current))
            r = self.runner
            signature = (current, self.server["count"], r.map_id, r.zone, r.x, r.y,
                         self.commands[54],self.commands[-60])
            if signature != previous:
                progress_at, previous = self.now, signature
            if self.now - progress_at >= 45:
                break
        return dict(task=initial[0], index=initial[1], title=title, status="blocked",
                    map=self.runner.map_id, position=[self.runner.x, self.runner.y],
                    count=self.server["count"], action=self.runner.action, trace=list(self.trace))

    def close(self):
        self.runner.close()


class TeamBot(Simulation):
    def __init__(self, team, player_id, gender, mode):
        self.team = team
        self.maps, self.now, self.karin_confirmed = geometry(), team.now, False
        self.queue, self.trace, self.commands = deque(), deque(maxlen=25), Counter()
        self.runner = team.manager.create(BotConfig("Team", f"fixture{player_id}", "fixture", gender=gender,
                                                    mode=mode, stat="off", auto_register=False))
        self.runner.player_id = player_id
        prepare_runner(self.runner, gender, lambda command, payload=b"": self.queue.append((command, payload)))
        node = self
        class ActorTasks:
            def call(self, **event):
                response = team.java.call(actor=player_id, **event)
                return team.route(response, node)
        self.java = ActorTasks()

    def event(self, **event):
        super().event(**event)
        if (self.server["map"],self.server["zone"]) != (self.runner.map_id,self.runner.zone):
            self.map_packet(self.server["map"],self.server["x"],self.server["y"],self.server["zone"])

    def handle(self, command, payload):
        if command == -15:
            self.commands[command] += 1
            self.event(op="home")
        else:
            super().handle(command,payload)


class TeamSimulation:
    def __init__(self, java, directory, task, index, helpers):
        self.java, self.now = java, 1000.0
        self.manager = BotManager(ConfigStore(Path(directory)/f"team-{uuid.uuid4().hex}.dat"))
        self.nodes = {}
        try:
            self.setup(task,index,helpers)
        except BaseException:
            self.close()
            raise

    def setup(self,task,index,helpers):
        main = TeamBot(self,1234,0,"auto");self.nodes[1234]=main
        main.deliver(self.route(self.java.call(op="reset",gender=0,task=task,index=index,map=21,
                                          power=2000000000,multi=True),main))
        main.map_packet(21,100,300)
        for helper_task, helper_index in helpers:
            self.add(helper_task,helper_index,"auto" if helper_task==16 else "farm")
        for node in self.nodes.values():node.event(op="supplies")

    def add(self,task,index,mode="auto"):
        player_id=2000+len(self.nodes)-1
        node=TeamBot(self,player_id,len(self.nodes)%3,mode);self.nodes[player_id]=node
        response=self.java.call(actor=1234,op="adopt_peer",id=player_id,gender=node.runner.gender,
                                task=task,index=index,map=21+node.runner.gender)
        node.deliver(self.route(response,node));node.map_packet(21+node.runner.gender,100,300)
        return node

    def route(self,response,selected):
        own=[]
        for packet in response.get("packets",[]):
            target=packet.get("player_id",selected.runner.player_id)
            if target==selected.runner.player_id:own.append(packet)
            elif target in self.nodes:
                self.nodes[target].runner._packet(packet["command"],base64.b64decode(packet["payload"]))
        return {**response,"packets":own}

    def run(self,done,limit=5000):
        for tick in range(limit):
            self.now+=0.8
            with patch("bot.time.monotonic",return_value=self.now):
                for node in self.nodes.values():
                    node.now=self.now;node.event(op="state");node.runner._tick()
                for _ in range(100):
                    queued=False
                    for node in self.nodes.values():
                        if node.queue:node.handle(*node.queue.popleft());queued=True
                    if not queued:break
                else:raise AssertionError("Team packet loop")
                self.nodes[1234].event(op="world_tick",now=self.now)
                for node in self.nodes.values():node.event(op="state")
            if done():return tick+1
        raise AssertionError(json.dumps([{k:getattr(n.runner,k) for k in ("player_id","action","map_id","zone","hp","gold","clan_id","task","_coop_order")}
                                         for n in self.nodes.values()],ensure_ascii=False))

    def close(self):
        self.manager.close()


def replay_teams(java,directory):
    results=[]
    cases=[("new_and_old",12,0,[(32,0)]),("clan_combat",13,0,[(32,0)]),
           ("clan_both_directions",13,0,[(13,0)]),
           *[(f"clan_{t}_{i}",t,i,[(32,0)]) for t,i in ((13,1),(13,2),(15,1),(15,2),(15,3),(24,4))],
           ("pvp_both_directions",16,0,[(16,0)]),("pvp_early_quest_helper",16,0,[(0,0)]),
           ("tournament",18,1,[(32,0)]*3),
           ("dungeon",19,1,[(32,0)]*4),("dungeon_both_directions",19,1,[(19,1),(32,0),(32,0),(32,0)])]
    for name,task,index,helpers in cases:
        team=TeamSimulation(java,directory,task,index,helpers)
        try:
            main=team.nodes[1234]
            if name=="tournament":
                for node in team.nodes.values():node.map_packet(52,536,336)
            if name=="new_and_old":
                ticks=team.run(lambda:main.runner.clan_id>=0 and main.runner.task.get("task_id")>=13)
                late=team.add(12,0)
                ticks+=team.run(lambda:late.runner.clan_id==main.runner.clan_id and late.runner.task.get("task_id")>=13)
            elif name in ("pvp_both_directions","clan_both_directions"):
                ticks=team.run(lambda:all((n.server['task'],n.server['index'])!=(task,index) for n in team.nodes.values()))
            elif name.startswith("dungeon"):
                ticks=team.run(lambda:len({n.runner.clan_id for n in team.nodes.values()})==1 and main.runner.clan_id>=0)
                assert not any(n.commands[33] for n in team.nodes.values()),"Entered dungeon before membership age"
                main.event(op="establish_clan_age")
                ticks+=team.run(lambda:all((n.server['task'],n.server['index'])!=(19,1) for n in team.nodes.values()))
            else:
                ticks=team.run(lambda:(main.server['task'],main.server['index'])!=(task,index))
            row=dict(scenario=name,status="progressed",ticks=ticks,bots=len(team.nodes),
                     final=[dict(player=n.runner.player_id,task=n.server['task'],index=n.server['index'],
                                 clan=n.runner.clan_id,commands=dict(n.commands)) for n in team.nodes.values()])
            results.append(row);print(json.dumps(row),flush=True)
        finally:team.close()
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--classpath", required=True, help="Compiled Server test/runtime dependencies")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--tasks", help="Comma-separated task IDs; default is every seeded task")
    parser.add_argument("--cooperative", action="store_true", help="Start in an established clan with four fixture teammates")
    parser.add_argument("--continuous-only", action="store_true")
    parser.add_argument("--team", action="store_true", help="Run multiple real BotRunners through managed cooperation")
    args = parser.parse_args()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    if args.team:
        with tempfile.TemporaryDirectory() as logs,patch.object(bot,"LOG_DIR",Path(logs)):
            java=JavaTasks(args.classpath,args.output.with_suffix('.server.log'))
            try:results=replay_teams(java,logs)
            finally:java.close()
        args.output.write_text(json.dumps(results,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
        return
    tasks = templates()
    selected = {int(id) for id in args.tasks.split(",")} if args.tasks else set(tasks)
    if args.continuous_only:
        selected = set()
    report = dict(model="real BotRunner tick/packets + real Java TaskService; simulated world/combat",
                  seed_tasks=len(tasks), seed_steps=sum(len(t["steps"]) for t in tasks.values()),
                  assumptions=["resource-rich character, basic skill, no latency or combat deaths",
                               "real Java quest drops and immediate simulated mob respawns",
                               "NPC proximity and quest acceptance use server Java code",
                               "NPC menus/combat damage are fixtures; Karin/Tau reward callbacks are real Java",
                               "independent probes after task 12 have a prerequisite clan",
                               "consenting fixture peers use real PvP handshakes; four-player tournament uses virtual time",
                               "event hours are open in this model; boss availability and respawn times are modeled",
                               "dungeon probes (and --cooperative runs) have an established five-member clan and nearby teammates"],
                  cooperative=args.cooperative,
                  continuous=[], independent=[])
    with tempfile.TemporaryDirectory() as logs, patch.object(bot, "LOG_DIR", Path(logs)):
        java = JavaTasks(args.classpath, args.output.with_suffix(".server.log"))
        try:
            for gender in range(3):
                sim = Simulation(java, gender,cooperative=args.cooperative)
                try:
                    for _ in range(report["seed_steps"]):
                        result = sim.run_step()
                        report["continuous"].append(dict(gender=gender, **result))
                        print(f"continuous gender={gender} task={result['task']}.{result['index']}: {result['status']}",flush=True)
                        if result["status"] != "progressed":
                            break
                finally:
                    sim.close()
                for id in sorted(selected):
                    for index in range(len(tasks[id]["steps"])):
                        sim = Simulation(java, gender, id, index, prerequisites=True)
                        try:
                            result = sim.run_step()
                            report["independent"].append(dict(gender=gender, **result))
                        finally:
                            sim.close()
                    print(f"gender={gender} task={id}: " + ", ".join(
                        f"{r['index']}={r['status']}" for r in report["independent"]
                        if r["gender"] == gender and r["task"] == id), flush=True)
        finally:
            java.close()
    report["totals"] = dict(Counter(row["status"] for row in report["independent"]))
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report["totals"]), flush=True)


if __name__ == "__main__":
    main()
