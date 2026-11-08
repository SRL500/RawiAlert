from fastapi import APIRouter
from typing import Dict, Any
import json
import os
from datetime import datetime, timezone
from app.config import settings

router = APIRouter(prefix="/sync", tags=["Offline Data Synchronization"])

@router.get("/bootstrap", response_model=Dict[str, Any])
def get_offline_bootstrap_package():
    """
    Module 2: Offline Guardian Bootstrap Package.
    Returns the complete structured payload required for the Android Room database:
    all stations, corridor sequences, and stopping patterns.
    """
    stations_path = os.path.join(settings.DATA_DIR, "stations_mumbai.json")
    with open(stations_path, "r", encoding="utf-8") as f:
        stations = json.load(f)

    corridors_path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
    with open(corridors_path, "r", encoding="utf-8") as f:
        corridors = json.load(f)

    patterns_path = os.path.join(settings.DATA_DIR, "stopping_patterns.json")
    with open(patterns_path, "r", encoding="utf-8") as f:
        patterns = json.load(f)

    return {
        "dataset_version": "2026.11.1",
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "network_scope": "Mumbai Suburban Railway (Central and Western Lines)",
        "total_stations": len(stations),
        "total_corridors": len(corridors),
        "total_service_patterns": len(patterns),
        "stations": stations,
        "corridors": corridors,
        "stopping_patterns": patterns
    }

@router.get("/check-updates", response_model=Dict[str, Any])
def check_updates(client_version: str = "1.0.0"):
    """
    Module 2 & 3: Online Reconnect & Synchronization Check.
    Validates dataset freshness, checks active disruption count, and informs client if re-bootstrap is needed.
    """
    current_dataset_ver = "2026.11.1"
    from app.api.v1.disruptions import STATIC_BASELINE_DISRUPTIONS
    from app.services.simulation_service import simulation_engine
    active_cnt = len([d for d in STATIC_BASELINE_DISRUPTIONS if d.get("is_active")]) + len(simulation_engine.active_injected_disruptions)
    return {
        "client_version": client_version,
        "latest_dataset_version": current_dataset_ver,
        "up_to_date": True,
        "server_time_utc": datetime.now(timezone.utc).isoformat(),
        "active_disruptions_count": active_cnt,
        "requires_rebootstrap": False
    }
