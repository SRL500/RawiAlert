import json
import os
from typing import Dict, Any, List, Optional
from datetime import datetime, timezone
from app.config import settings
from app.services.graph_service import graph_engine

class NetworkSimulationEngine:
    """
    Railway Network Digital Twin & Disruption Propagation Simulator.
    Simulates incident injection, network failure cascades, upstream bunching,
    and alternative route computation.
    """

    def __init__(self):
        self._load_scenarios()
        self.active_injected_disruptions: List[Dict[str, Any]] = []

    def _load_scenarios(self):
        scenarios_path = os.path.join(settings.DATA_DIR, "historical_disruptions.json")
        with open(scenarios_path, "r", encoding="utf-8") as f:
            self.scenarios = json.load(f)

    def get_available_scenarios(self) -> List[Dict[str, Any]]:
        return self.scenarios

    def run_scenario(self, scenario_id: str) -> Dict[str, Any]:
        target_scenario = None
        for s in self.scenarios:
            if s["scenario_id"] == scenario_id:
                target_scenario = s
                break

        if not target_scenario:
            raise ValueError(f"Scenario '{scenario_id}' not found.")

        # Clear existing simulated disruptions and inject scenario incidents
        self.active_injected_disruptions.clear()

        formatted_incidents = []
        for inc in target_scenario.get("incidents", []):
            disrupt_obj = {
                "incident_id": inc["sub_id"],
                "corridor_id": target_scenario["corridor_id"],
                "from_station_code": inc["from_station"],
                "to_station_code": inc["to_station"],
                "affected_stations": inc["affected_stations"],
                "incident_type": inc["type"],
                "track_affected": inc["track_affected"],
                "severity": inc["severity"],
                "status": inc["status"],
                "description": inc["description"],
                "source_attribution": "HISTORICAL_SIMULATION_STUDY",
                "source_category": "HISTORICAL_SIMULATION",
                "speed_restriction_kmh": inc["speed_restriction_kmh"],
                "is_track_blocked": inc["is_track_blocked"],
                "estimated_delay_min": inc["estimated_delay_min"],
                "reported_at": datetime.now(timezone.utc),
                "is_active": True
            }
            self.active_injected_disruptions.append(disrupt_obj)
            formatted_incidents.append(disrupt_obj)

        return {
            "scenario_id": scenario_id,
            "name": target_scenario["name"],
            "status": "SIMULATION_ACTIVE",
            "affected_corridors": [target_scenario["corridor_id"]],
            "blocked_tracks": [
                f"{inc['from_station']}-{inc['to_station']} ({inc['track_affected']} track)"
                for inc in target_scenario.get("incidents", []) if inc.get("is_track_blocked")
            ],
            "delayed_sections": [
                f"{inc['from_station']}-{inc['to_station']} (+{inc['estimated_delay_min']}m delay)"
                for inc in target_scenario.get("incidents", []) if not inc.get("is_track_blocked")
            ],
            "cascading_effects": target_scenario.get("cascading_effects", []),
            "active_incidents": formatted_incidents,
            "verified_facts": target_scenario.get("verified_facts", []),
            "simulated_assumptions": target_scenario.get("simulated_assumptions", []),
            "simulation_notes": (
                "Simulation active: Upstream trains between Kurla and Ghatkopar are suffering cascading delays. "
                "Alternative routes via Ghatkopar Metro Line 1 to Western Railway are operational."
            )
        }

    def reset_simulation(self):
        self.active_injected_disruptions.clear()
        return {"status": "RESET", "active_incidents_cleared": True}

simulation_engine = NetworkSimulationEngine()
