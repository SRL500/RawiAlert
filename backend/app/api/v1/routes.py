from fastapi import APIRouter, HTTPException
from typing import List
from app.schemas.disruption import AlternativeRouteRequest, AlternativeRouteResponse
from app.services.graph_service import graph_engine
from app.services.simulation_service import simulation_engine
from app.api.v1.disruptions import STATIC_BASELINE_DISRUPTIONS

router = APIRouter(prefix="/routes", tags=["Alternative Route Intelligence"])

@router.post("/alternatives", response_model=AlternativeRouteResponse)
def calculate_alternative_routes(request: AlternativeRouteRequest):
    """
    Module 3: Alternative Route Recommendations.
    Calculates graph-based alternative routes avoiding active track disruptions.
    Strictly safeguards passenger safety (no track walking allowed).
    """
    orig = request.origin_code.upper()
    dest = request.destination_code.upper()

    if orig not in graph_engine.graph:
        raise HTTPException(status_code=404, detail=f"Origin station '{orig}' not found in railway network.")
    if dest not in graph_engine.graph:
        raise HTTPException(status_code=404, detail=f"Destination station '{dest}' not found in railway network.")

    # Gather active disruptions
    active_disruptions = [d for d in STATIC_BASELINE_DISRUPTIONS if d.get("is_active")] + simulation_engine.active_injected_disruptions

    # Check if direct corridor connects them and is impacted
    direct_impacted = False
    impact_summary = None

    for d in active_disruptions:
        aff = d.get("affected_stations", [])
        if orig in aff or dest in aff or (d.get("from_station_code") in aff and d.get("to_station_code") in aff):
            direct_impacted = True
            impact_summary = f"Direct route impacted by {d.get('incident_type')} between {d.get('from_station_code')} and {d.get('to_station_code')}."
            break

    # Calculate optimal alternative paths using graph engine
    alt_routes = graph_engine.find_alternative_routes(orig, dest, active_disruptions)

    return {
        "origin_code": orig,
        "destination_code": dest,
        "active_disruptions_detected": len(active_disruptions),
        "direct_route_impacted": direct_impacted,
        "impact_summary": impact_summary,
        "recommended_routes": alt_routes
    }
