import networkx as nx
from typing import List, Dict, Any, Optional, Tuple, Set
import json
import os
import math
from app.config import settings

class RailwayGraphEngine:
    """
    Graph-based railway network topology model for Mumbai Suburban Railway.
    Models stations as nodes and track sections/transfers as directed edges.
    Supports dynamic disruption injection, edge weighting, and A*/Dijkstra rerouting.
    """

    def __init__(self):
        self.graph = nx.MultiDiGraph()
        self.corridors_data: List[Dict[str, Any]] = []
        self._load_network_topology()

    def _load_network_topology(self):
        self.graph.clear()
        
        # Load stations
        stations_path = os.path.join(settings.DATA_DIR, "stations_mumbai.json")
        with open(stations_path, "r", encoding="utf-8") as f:
            stations = json.load(f)

        for s in stations:
            self.graph.add_node(
                s["station_code"],
                name_en=s["name_en"],
                name_hi=s["name_hi"],
                name_mr=s["name_mr"],
                latitude=s["latitude"],
                longitude=s["longitude"],
                is_junction=s["is_junction"],
                interchange_lines=s.get("interchange_lines", []),
                zone=s["zone"]
            )

        # Load corridors
        corridors_path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
        with open(corridors_path, "r", encoding="utf-8") as f:
            self.corridors_data = json.load(f)

        for corridor in self.corridors_data:
            stn_list = corridor["stations"]
            # Connect consecutive stations for both directions
            for i in range(len(stn_list) - 1):
                u = stn_list[i]["station_code"]
                v = stn_list[i + 1]["station_code"]
                dist = round(stn_list[i + 1]["distance_km"] - stn_list[i]["distance_km"], 2)
                if dist <= 0:
                    dist = 1.5

                slow_time = max(2, int((dist / 35.0) * 60))
                fast_time = max(2, int((dist / 55.0) * 60))

                # SLOW track Down (u -> v) and Up (v -> u)
                self.graph.add_edge(u, v, key=f"{corridor['corridor_id']}_SLOW_DOWN",
                                    corridor_id=corridor["corridor_id"], track_type="SLOW",
                                    distance_km=dist, weight=slow_time, operational=True,
                                    mode="TRAIN")
                self.graph.add_edge(v, u, key=f"{corridor['corridor_id']}_SLOW_UP",
                                    corridor_id=corridor["corridor_id"], track_type="SLOW",
                                    distance_km=dist, weight=slow_time, operational=True,
                                    mode="TRAIN")

                # FAST track connections (where applicable)
                if "FAST" in corridor.get("track_types", []):
                    self.graph.add_edge(u, v, key=f"{corridor['corridor_id']}_FAST_DOWN",
                                        corridor_id=corridor["corridor_id"], track_type="FAST",
                                        distance_km=dist, weight=fast_time, operational=True,
                                        mode="TRAIN")
                    self.graph.add_edge(v, u, key=f"{corridor['corridor_id']}_FAST_UP",
                                        corridor_id=corridor["corridor_id"], track_type="FAST",
                                        distance_km=dist, weight=fast_time, operational=True,
                                        mode="TRAIN")

        # Official Approved Intermodal & Transfer Connections (Never track walking!)
        self._add_interchange_links()

    def _add_interchange_links(self):
        # Dadar Footbridge interchange between CR and WR
        if "DR" in self.graph and "DDR" in self.graph:
            self.graph.add_edge("DR", "DDR", key="DADAR_FOOTBRIDGE_TRANSFER",
                                corridor_id="TRANSFER_HUB", track_type="FOOTBRIDGE",
                                distance_km=0.3, weight=6, operational=True, mode="FOOTBRIDGE_TRANSFER")
            self.graph.add_edge("DDR", "DR", key="DADAR_FOOTBRIDGE_TRANSFER_REV",
                                corridor_id="TRANSFER_HUB", track_type="FOOTBRIDGE",
                                distance_km=0.3, weight=6, operational=True, mode="FOOTBRIDGE_TRANSFER")

        # Parel (CR) to Prabhadevi (WR) Skywalk Transfer
        if "PR" in self.graph and "PBHD" in self.graph:
            self.graph.add_edge("PR", "PBHD", key="PAREL_PRABHADEVI_SKYWALK",
                                corridor_id="TRANSFER_HUB", track_type="SKYWALK",
                                distance_km=0.4, weight=7, operational=True, mode="FOOTBRIDGE_TRANSFER")
            self.graph.add_edge("PBHD", "PR", key="PAREL_PRABHADEVI_SKYWALK_REV",
                                corridor_id="TRANSFER_HUB", track_type="SKYWALK",
                                distance_km=0.4, weight=7, operational=True, mode="FOOTBRIDGE_TRANSFER")

        # Ghatkopar (CR) to Andheri (WR) via Mumbai Metro Line 1
        if "GC" in self.graph and "ADH" in self.graph:
            self.graph.add_edge("GC", "ADH", key="METRO_LINE_1_GC_ADH",
                                corridor_id="METRO_L1", track_type="METRO",
                                distance_km=11.4, weight=21, operational=True, mode="METRO")
            self.graph.add_edge("ADH", "GC", key="METRO_LINE_1_ADH_GC",
                                corridor_id="METRO_L1", track_type="METRO",
                                distance_km=11.4, weight=21, operational=True, mode="METRO")

    def _get_affected_consecutive_segments(self, d: Dict[str, Any]) -> List[Tuple[str, str]]:
        """
        Resolves a disruption spanning multiple stations into its constituent consecutive graph edges.
        Handles both direct pairs and intermediate stretches (e.g. VK -> KJRD -> BND).
        """
        segments = set()
        from_stn = d.get("from_station_code")
        to_stn = d.get("to_station_code")
        aff_list = d.get("affected_stations", [])
        corridor_id = d.get("corridor_id")

        # If explicit affected station sequence provided
        if len(aff_list) >= 2:
            for i in range(len(aff_list) - 1):
                segments.add((aff_list[i], aff_list[i + 1]))
                segments.add((aff_list[i + 1], aff_list[i]))
            return list(segments)

        # Otherwise resolve via corridor station sequence
        for corr in self.corridors_data:
            if corridor_id and corr["corridor_id"] != corridor_id:
                continue
            codes = [st["station_code"] for st in corr["stations"]]
            if from_stn in codes and to_stn in codes:
                idx1 = codes.index(from_stn)
                idx2 = codes.index(to_stn)
                start_i = min(idx1, idx2)
                end_i = max(idx1, idx2)
                for i in range(start_i, end_i):
                    segments.add((codes[i], codes[i + 1]))
                    segments.add((codes[i + 1], codes[i]))
                break

        # Fallback to direct pair if not found in sequence
        if not segments and from_stn and to_stn:
            segments.add((from_stn, to_stn))
            segments.add((to_stn, from_stn))

        return list(segments)

    def apply_disruptions(self, disruptions: List[Dict[str, Any]]) -> nx.MultiDiGraph:
        """Returns a working copy of the network graph with disruptions applied."""
        G = self.graph.copy()
        for d in disruptions:
            if not d.get("is_active", True):
                continue

            track_affected = d.get("track_affected", "BOTH")
            is_blocked = d.get("is_track_blocked", False)
            delay = d.get("estimated_delay_min", 20)

            # Resolve all consecutive station pairs within the disrupted section
            affected_pairs = self._get_affected_consecutive_segments(d)

            for u, v in affected_pairs:
                if G.has_edge(u, v):
                    edge_dict = G[u][v]
                    keys_to_remove = []
                    for k, attrs in list(edge_dict.items()):
                        edge_track = attrs.get("track_type")
                        if track_affected == "BOTH" or edge_track == track_affected:
                            if is_blocked:
                                keys_to_remove.append(k)
                            else:
                                attrs["weight"] = attrs.get("weight", 5) + delay
                                attrs["degraded"] = True
                    for k in keys_to_remove:
                        G.remove_edge(u, v, key=k)
        return G

    def find_alternative_routes(
        self,
        origin: str,
        destination: str,
        active_disruptions: List[Dict[str, Any]]
    ) -> List[Dict[str, Any]]:
        if origin not in self.graph or destination not in self.graph:
            return []

        # Graph with active disruptions applied
        G_disrupted = self.apply_disruptions(active_disruptions)

        # Count disrupted edges for confidence scoring
        disrupted_edges_count = 0
        for d in active_disruptions:
            if d.get("is_active", True):
                disrupted_edges_count += len(self._get_affected_consecutive_segments(d))

        routes = []

        # 1. Direct path check in disrupted graph
        try:
            primary_path = nx.shortest_path(G_disrupted, origin, destination, weight="weight")
            primary_weight = nx.path_weight(G_disrupted, primary_path, weight="weight")
            routes.append(self._format_route(G_disrupted, primary_path, primary_weight, "Primary Disruption-Adapted Route", disrupted_edges_count))
        except nx.NetworkXNoPath:
            pass

        # 2. Heuristic multi-modal rerouting via interchange junctions
        interchanges = ["DR", "DDR", "GC", "ADH", "PR", "PBHD", "CLA"]
        for hub in interchanges:
            if hub in [origin, destination]:
                continue
            if not G_disrupted.has_node(hub):
                continue
            try:
                path1 = nx.shortest_path(G_disrupted, origin, hub, weight="weight")
                path2 = nx.shortest_path(G_disrupted, hub, destination, weight="weight")
                combined_path = path1[:-1] + path2
                # Check for cycle/loops
                if len(combined_path) == len(set(combined_path)):
                    combined_weight = nx.path_weight(G_disrupted, combined_path, weight="weight")
                    route_obj = self._format_route(
                        G_disrupted, combined_path, combined_weight,
                        f"Intermodal Transfer Route via {self.graph.nodes[hub].get('name_en', hub)}",
                        disrupted_edges_count
                    )
                    # Deduplicate by weight
                    if not any(r["total_travel_time_min"] == route_obj["total_travel_time_min"] for r in routes):
                        routes.append(route_obj)
            except nx.NetworkXNoPath:
                continue

        # Sort by total travel time
        routes.sort(key=lambda r: r["total_travel_time_min"])
        return routes[:3]

    def _calculate_route_confidence(self, transfer_count: int, disrupted_edges_count: int) -> float:
        """
        Dynamically calculate route confidence score based on route complexity.
        - Base confidence: 0.95
        - Each transfer reduces confidence by 0.05
        - Each disrupted edge bypassed reduces confidence by 0.03
        - Minimum confidence: 0.50
        """
        base = 0.95
        transfer_penalty = transfer_count * 0.05
        disruption_penalty = disrupted_edges_count * 0.03
        return max(0.50, round(base - transfer_penalty - disruption_penalty, 2))

    def _format_route(self, G: nx.MultiDiGraph, path: List[str], weight: float, title: str, disrupted_edges_count: int = 0) -> Dict[str, Any]:
        steps = []
        total_dist = 0.0
        transfers = 0
        last_mode = None

        for i in range(len(path) - 1):
            u = path[i]
            v = path[i + 1]
            edges = G[u][v]
            best_key = min(edges, key=lambda k: edges[k].get("weight", 999))
            edge_attrs = edges[best_key]

            mode = edge_attrs.get("mode", "TRAIN")
            if last_mode and mode != last_mode:
                transfers += 1
            last_mode = mode

            dist = edge_attrs.get("distance_km", 1.0)
            total_dist += dist
            time_m = int(edge_attrs.get("weight", 5))

            u_name = self.graph.nodes[u].get("name_en", u)
            v_name = self.graph.nodes[v].get("name_en", v)

            if mode == "METRO":
                instr = f"Board Mumbai Metro Line 1 from {u_name} to {v_name} (approx {time_m} min)"
            elif mode == "FOOTBRIDGE_TRANSFER":
                instr = f"Walk via official station footbridge / skywalk from {u_name} to {v_name} ({time_m} min)"
            else:
                track = edge_attrs.get("track_type", "SLOW")
                instr = f"Travel via {track} line train from {u_name} to {v_name} ({time_m} min)"

            steps.append({
                "step_sequence": i + 1,
                "instruction": instr,
                "mode": mode,
                "from_node": u,
                "to_node": v,
                "line": edge_attrs.get("corridor_id"),
                "estimated_time_min": time_m,
                "is_operational": True
            })

        return {
            "route_id": f"ALT_{abs(hash(tuple(path))) % 100000}",
            "title": title,
            "total_travel_time_min": int(weight),
            "total_distance_km": round(total_dist, 2),
            "transfers_count": transfers,
            "avoids_disruption_areas": [],
            "steps": steps,
            "risk_level": "LOW" if transfers <= 1 else "MEDIUM",
            "confidence_score": self._calculate_route_confidence(transfers, disrupted_edges_count)
        }

graph_engine = RailwayGraphEngine()
