from fastapi import APIRouter, HTTPException, Query, Depends
from typing import List, Optional
import json
import os
from app.config import settings
from app.schemas.station import StationResponse, CorridorResponse

router = APIRouter(prefix="/stations", tags=["Stations & Corridors"])

def _get_stations_data() -> List[dict]:
    path = os.path.join(settings.DATA_DIR, "stations_mumbai.json")
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)

def _get_corridors_data() -> List[dict]:
    path = os.path.join(settings.DATA_DIR, "corridors_mumbai.json")
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)

@router.get("", response_model=List[StationResponse])
def list_stations(
    corridor_id: Optional[str] = Query(None, description="Filter by corridor ID, e.g. CR_MAIN, WR_MAIN"),
    zone: Optional[str] = Query(None, description="Filter by zone, e.g. CR, WR"),
    is_junction: Optional[bool] = Query(None, description="Filter junction stations only"),
    q: Optional[str] = Query(None, description="Search by name in English, Hindi, or Marathi")
):
    stations = _get_stations_data()
    
    if corridor_id:
        corridors = _get_corridors_data()
        target_corr = next((c for c in corridors if c["corridor_id"] == corridor_id), None)
        if target_corr:
            stn_codes = {s["station_code"] for s in target_corr["stations"]}
            stations = [s for s in stations if s["station_code"] in stn_codes]
        else:
            return []

    if zone:
        stations = [s for s in stations if s.get("zone") == zone.upper()]

    if is_junction is not None:
        stations = [s for s in stations if s.get("is_junction") == is_junction]

    if q:
        query_str = q.strip().lower()
        stations = [
            s for s in stations
            if query_str in s["name_en"].lower()
            or query_str in s["station_code"].lower()
            or query_str in s["name_hi"].lower()
            or query_str in s["name_mr"].lower()
        ]

    return stations

@router.get("/{station_code}", response_model=StationResponse)
def get_station_details(station_code: str):
    stations = _get_stations_data()
    stn = next((s for s in stations if s["station_code"].upper() == station_code.upper()), None)
    if not stn:
        raise HTTPException(status_code=404, detail=f"Station code '{station_code}' not found.")
    return stn
