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
