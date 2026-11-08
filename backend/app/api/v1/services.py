from fastapi import APIRouter, HTTPException, Query
from typing import List, Optional
from app.schemas.station import (
    BoardingVerificationRequest,
    BoardingVerificationResponse,
    ServiceStoppingPatternResponse
)
from app.services.stopping_service import stopping_service

router = APIRouter(prefix="/services", tags=["Smart Boarding Intelligence"])

@router.get("/patterns", response_model=List[dict])
def list_available_services():
    return [
        {
            "service_code": p["service_code"],
            "name": p["name"],
            "corridor_id": p["corridor_id"],
            "direction": p["direction"],
            "service_type": p["service_type"],
            "total_stops": sum(1 for s in p["stops"] if s["is_stopping"]),
            "skipped_stations": [s["station_code"] for s in p["stops"] if not s["is_stopping"]]
        }
        for p in stopping_service.patterns
    ]

@router.get("/stopping-pattern", response_model=ServiceStoppingPatternResponse)
def get_service_stopping_pattern(
    service_code: str = Query(..., description="Service code, e.g. CR_FAST_DOWN, CR_SLOW_DOWN, WR_FAST_DOWN")
):
    pattern = stopping_service.get_service_pattern(service_code)
    if not pattern:
        raise HTTPException(status_code=404, detail=f"Service '{service_code}' not found.")

    stops_formatted = []
    for i, s in enumerate(pattern["stops"]):
        stn_code = s["station_code"]
        stn_meta = stopping_service.stations_map.get(stn_code, {})
        stops_formatted.append({
            "station_code": stn_code,
            "station_name": stn_meta.get("name_en", stn_code),
            "sequence": i + 1,
            "is_stopping": s.get("is_stopping", True),
            "distance_km": None
        })

    return {
        "service_code": pattern["service_code"],
        "service_name": pattern["name"],
        "service_type": pattern["service_type"],
        "corridor_id": pattern["corridor_id"],
        "direction": pattern["direction"],
        "stops": stops_formatted
    }

@router.post("/verify-boarding", response_model=BoardingVerificationResponse)
def verify_boarding_decision(request: BoardingVerificationRequest):
    """
    Module 1: Smart Boarding Intelligence.
    Validates whether the train halts at commuter destination, provides early wrong-train alert,
    and returns intermediate stops with confidence and freshness metrics.
    """
    res = stopping_service.verify_boarding(
        service_code=request.service_code,
        origin_code=request.origin_code.upper(),
        destination_code=request.destination_code.upper()
    )
    return res
