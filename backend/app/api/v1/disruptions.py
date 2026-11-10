from fastapi import APIRouter, HTTPException, Query
from typing import List, Optional
from datetime import datetime, timezone
from app.schemas.disruption import DisruptionResponse
from app.services.simulation_service import simulation_engine

router = APIRouter(prefix="/disruptions", tags=["Disruption Intelligence"])

# In-memory incident list (combines baseline verified announcements + simulation-injected incidents)
STATIC_BASELINE_DISRUPTIONS = [
    {
        "incident_id": "CR_MAINT_BLOCK_01",
        "corridor_id": "CR_MAIN",
        "from_station_code": "BY",
        "to_station_code": "DR",
        "affected_stations": ["BY", "CHG", "CRD", "PR", "DR"],
        "incident_type": "SCHEDULED_MEGA_BLOCK",
        "track_affected": "FAST",
        "severity": "MINOR",
        "status": "PARTIALLY_RESTORED",
        "description": "Routine track renewal work completed on Up Fast line; 20 km/h caution order active between Byculla and Parel.",
        "source_attribution": "OFFICIAL_CENTRAL_RAILWAY",
        "source_category": "OFFICIAL",
        "speed_restriction_kmh": 20,
        "is_track_blocked": False,
        "estimated_delay_min": 10,
        "reported_at": datetime.now(timezone.utc),
        "is_active": False  # Inactive by default unless enabled
    }
]

@router.get("", response_model=List[DisruptionResponse])
def list_active_disruptions(
    corridor_id: Optional[str] = Query(None, description="Filter by corridor ID")
):
    # Combine active simulation incidents and any live incidents
    all_active = [d for d in STATIC_BASELINE_DISRUPTIONS if d.get("is_active")] + simulation_engine.active_injected_disruptions
    if corridor_id:
        all_active = [d for d in all_active if d.get("corridor_id") == corridor_id.upper()]
    return all_active

@router.get("/{incident_id}", response_model=DisruptionResponse)
def get_disruption(incident_id: str):
    all_active = STATIC_BASELINE_DISRUPTIONS + simulation_engine.active_injected_disruptions
    incident = next((d for d in all_active if d.get("incident_id") == incident_id), None)
    if not incident:
        raise HTTPException(status_code=404, detail=f"Incident '{incident_id}' not found.")
    return incident
