"""Route planning across public map waypoints and planet transport stations."""

from __future__ import annotations

from collections import deque


PLANET_STATIONS = (24, 25, 26)
STATION_NPCS = {24: 10, 25: 11, 26: 12}

# The station menus are race-relative. Each pair is (destination map, menu index).
SHIP_DESTINATIONS = {
    24: ((25, 0), (26, 1), (84, 2)),  # Dr. Brief: Namek, Xayda, supermarket
    25: ((24, 0), (26, 1), (84, 2)),  # Cargo: Earth, Xayda, supermarket
    26: ((24, 0), (25, 1), (84, 2)),  # Cui: Earth, Namek, supermarket
}

# Menus outside the planet stations depend on the current quest; match their labels.
NPC_TRANSPORTS = {
    19: ((68, 12, ("nappa",)),),
    68: ((19, 12, ("đồng ý",)),),
    27: ((102, 38, ("đi", "tương lai")), (53, 25, ("vào",))),
    28: ((102, 38, ("đi", "tương lai")),),
    29: ((102, 38, ("đi", "tương lai")),),
    102: ((24, 38, ("quay", "quá khứ")),),
    52: ((114, 44, ("ok",)),),
    114: ((115, 44, ("xuống", "tầng")),),
    115: ((117, 44, ("xuống", "tầng")),),
    117: ((118, 44, ("xuống", "tầng")),),
    118: ((119, 44, ("xuống", "tầng")),),
    119: ((120, 44, ("xuống", "tầng")),),
}


class MovementUtility:
    """Plan a legal route and expose one actionable edge at a time.

    Ground edges come from the server's map-template seed. Interplanetary edges
    are only added between the three public space stations, where the server
    exposes an NPC and a known menu choice.
    """

    def __init__(self, routes):
        self.routes = routes

    def plan(self, start: int, goal: int,
             blocked_edges: set[tuple[int, int, str]] | None = None,
             gender: int = 0,
             allow_spaceships: bool = True, task_id: int = -1) -> list[dict] | None:
        if start == goal:
            return []
        if start not in self.routes.maps or goal not in self.routes.maps:
            return None

        blocked_edges = blocked_edges or set()
        queue = deque([start])
        previous: dict[int, tuple[int, dict] | None] = {start: None}

        while queue:
            current = queue.popleft()
            edges = [
                {**waypoint, "kind": "waypoint", "from_map": current}
                for waypoint in self.routes.maps.get(current, ())
            ]
            # Zone.changeMapWaypoint allows falling down from these towers.
            # This exit is handled in Java and is absent from the map's waypoint packet.
            if current in (45, 46):
                edges.append({"kind": "drop", "from_map": current, "go_map": current + 1,
                              "bounds": (35, 550, 685, 560)})
            if allow_spaceships and current in SHIP_DESTINATIONS:
                edges.extend({
                    "kind": "spaceship", "from_map": current, "go_map": destination,
                    "npc_id": STATION_NPCS[current], "menu": menu,
                } for destination, menu in SHIP_DESTINATIONS[current])
            if allow_spaceships and current == 84:
                edges.append({
                    "kind": "spaceship", "from_map": current, "go_map": 24 + min(max(gender, 0), 2),
                    "npc_id": 10, "menu": 0,
                })
            if allow_spaceships:
                edges.extend({"kind": "spaceship", "from_map": current, "go_map": destination,
                              "npc_id": npc, "menu": -1, "labels": labels}
                             for destination, npc, labels in NPC_TRANSPORTS.get(current, ())
                             if (npc != 38 or task_id >= 24 or 92 <= start <= 103)
                             and (npc != 25 or task_id == 19)
                             and (npc != 44 or task_id == 30))

            for edge in edges:
                destination = edge["go_map"]
                edge_key = (current, destination, edge["kind"])
                if edge_key in blocked_edges or destination in previous:
                    continue
                if destination not in self.routes.maps:
                    continue
                previous[destination] = (current, edge)
                if destination == goal:
                    return self._reconstruct(previous, start, goal)
                queue.append(destination)
        return None

    @staticmethod
    def _reconstruct(previous: dict[int, tuple[int, dict] | None],
                     start: int, goal: int) -> list[dict]:
        path = []
        current = goal
        while current != start:
            parent, edge = previous[current]
            path.append(edge)
            current = parent
        path.reverse()
        return path

    def next_step(self, start: int, goal: int,
                  blocked_edges: set[tuple[int, int, str]] | None = None,
                  gender: int = 0,
                  allow_spaceships: bool = True, task_id: int = -1) -> dict | None:
        path = self.plan(start, goal, blocked_edges, gender, allow_spaceships, task_id)
        return path[0] if path else None

