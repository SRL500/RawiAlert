import json
import os
from typing import Dict, Any, List, Optional
from datetime import datetime, timezone
from app.config import settings

class StoppingPatternService:
    def __init__(self):
        self.reload()

    def reload(self):
        patterns_path = os.path.join(settings.DATA_DIR, "stopping_patterns.json")
        with open(patterns_path, "r", encoding="utf-8") as f:
            self.patterns: List[Dict[str, Any]] = json.load(f)

        stations_path = os.path.join(settings.DATA_DIR, "stations_mumbai.json")
        with open(stations_path, "r", encoding="utf-8") as f:
            self.stations_map = {s["station_code"]: s for s in json.load(f)}

        corridors_path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
        with open(corridors_path, "r", encoding="utf-8") as f:
            self.corridors_map = {c["corridor_id"]: c for c in json.load(f)}

    def get_service_pattern(self, service_code: str) -> Optional[Dict[str, Any]]:
        for p in self.patterns:
            if p["service_code"] == service_code:
                return p
        return None

    def verify_boarding(
        self,
        service_code: str,
        origin_code: str,
        destination_code: str
    ) -> Dict[str, Any]:
        """
        Module 1: Deterministic Smart Boarding Evaluation.
        Determines if a service stops at origin and destination, detects skips, and flags warnings.
        """
        pattern = self.get_service_pattern(service_code)
        now_iso = datetime.now(timezone.utc).isoformat()

        if not pattern:
            return {
                "service_code": service_code,
                "service_type": "UNKNOWN",
                "origin_code": origin_code,
                "destination_code": destination_code,
                "is_valid_journey": False,
                "stops_at_destination": False,
                "warning_flag": True,
                "warning_message": f"Service code '{service_code}' not recognized in official schedule database.",
                "intermediate_stops_count": 0,
                "intermediate_stops": [],
                "data_freshness_timestamp": now_iso,
                "confidence_level": "UNVERIFIED"
            }

        stops = pattern.get("stops", [])
        station_codes = [s["station_code"] for s in stops]

        if origin_code not in station_codes:
            return {
                "service_code": service_code,
                "service_type": pattern.get("service_type", "UNKNOWN"),
                "origin_code": origin_code,
                "destination_code": destination_code,
                "is_valid_journey": False,
                "stops_at_destination": False,
                "warning_flag": True,
                "warning_message": f"Origin station {origin_code} is not served by {pattern.get('name')}.",
                "intermediate_stops_count": 0,
                "intermediate_stops": [],
                "data_freshness_timestamp": now_iso,
                "confidence_level": "DETERMINISTIC_SCHEDULE"
            }

        if destination_code not in station_codes:
            return {
                "service_code": service_code,
                "service_type": pattern.get("service_type", "UNKNOWN"),
                "origin_code": origin_code,
                "destination_code": destination_code,
                "is_valid_journey": False,
                "stops_at_destination": False,
                "warning_flag": True,
                "warning_message": f"Destination station {destination_code} is not on the corridor route of {pattern.get('name')}.",
                "intermediate_stops_count": 0,
                "intermediate_stops": [],
                "data_freshness_timestamp": now_iso,
                "confidence_level": "DETERMINISTIC_SCHEDULE"
            }

        orig_idx = station_codes.index(origin_code)
        dest_idx = station_codes.index(destination_code)

        if orig_idx >= dest_idx:
            return {
                "service_code": service_code,
                "service_type": pattern.get("service_type", "UNKNOWN"),
                "origin_code": origin_code,
                "destination_code": destination_code,
                "is_valid_journey": False,
                "stops_at_destination": False,
                "warning_flag": True,
                "warning_message": f"Train is traveling in the opposite direction ({pattern.get('direction')} direction). Destination precedes origin.",
                "intermediate_stops_count": 0,
                "intermediate_stops": [],
                "data_freshness_timestamp": now_iso,
                "confidence_level": "DETERMINISTIC_SCHEDULE"
            }

        # Check if origin is marked as is_stopping = True
        orig_stop_info = stops[orig_idx]
        stops_at_orig = orig_stop_info.get("is_stopping", True)
        orig_name = self.stations_map.get(origin_code, {}).get("name_en", origin_code)

        if not stops_at_orig:
            return {
                "service_code": service_code,
                "service_type": pattern.get("service_type", "UNKNOWN"),
                "origin_code": origin_code,
                "destination_code": destination_code,
                "is_valid_journey": False,
                "stops_at_destination": False,
                "warning_flag": True,
                "warning_message": (
                    f"CANNOT BOARD: This {pattern.get('service_type')} service SKIPS your origin station {orig_name}! "
                    f"You cannot board this train at {orig_name}. Board a SLOW local train instead."
                ),
                "intermediate_stops_count": 0,
                "intermediate_stops": [],
                "data_freshness_timestamp": now_iso,
                "confidence_level": "DETERMINISTIC_SCHEDULE"
            }

        # Check if destination is marked as is_stopping = True
        dest_stop_info = stops[dest_idx]
        stops_at_dest = dest_stop_info.get("is_stopping", True)

        # Slice intermediate stops
        journey_stops = []
        for i in range(orig_idx, dest_idx + 1):
            stn_code = station_codes[i]
            stn_meta = self.stations_map.get(stn_code, {})
            stn_name = stn_meta.get("name_en", stn_code)
            is_st = stops[i].get("is_stopping", True)
            journey_stops.append({
                "station_code": stn_code,
                "station_name": stn_name,
                "sequence": i + 1,
                "is_stopping": is_st,
                "distance_km": None
            })

        warning_flag = not stops_at_dest
        warning_msg = None
        if not stops_at_dest:
            dest_name = self.stations_map.get(destination_code, {}).get("name_en", destination_code)
            warning_msg = (
                f"DO NOT BOARD: This {pattern.get('service_type')} service SKIPS {dest_name}! "
                f"Board a SLOW local or interchange at an upstream stop."
            )

        return {
            "service_code": service_code,
            "service_type": pattern.get("service_type", "UNKNOWN"),
            "origin_code": origin_code,
            "destination_code": destination_code,
            "is_valid_journey": True,
            "stops_at_destination": stops_at_dest,
            "warning_flag": warning_flag,
            "warning_message": warning_msg,
            "intermediate_stops_count": len(journey_stops),
            "intermediate_stops": journey_stops,
            "data_freshness_timestamp": now_iso,
            "confidence_level": "DETERMINISTIC_SCHEDULE"
        }

stopping_service = StoppingPatternService()
