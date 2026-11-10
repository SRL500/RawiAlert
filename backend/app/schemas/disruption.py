from pydantic import BaseModel, Field, ConfigDict
from typing import List, Optional
from datetime import datetime

class DisruptionResponse(BaseModel):
    incident_id: str
    corridor_id: str
    from_station_code: str
    to_station_code: str
    affected_stations: List[str]
    incident_type: str
    track_affected: str
    severity: str
    status: str  # REPORTED | UNDER_VERIFICATION | CORROBORATED | CONFIRMED | RESOLVED | EXPIRED
    description: str
    source_attribution: str
    source_category: str = "OFFICIAL"  # OFFICIAL | VERIFIED_FEED | PASSENGER_REPORT | HISTORICAL_SIMULATION
    speed_restriction_kmh: int
    is_track_blocked: bool
    estimated_delay_min: int
    reported_at: datetime
    verified_at: Optional[datetime] = None
    restored_at: Optional[datetime] = None

    model_config = ConfigDict(from_attributes=True)

class RouteStep(BaseModel):
    step_sequence: int
    instruction: str
    mode: str  # TRAIN, METRO, BUS_ROAD, FOOTBRIDGE_TRANSFER
    from_node: str
    to_node: str
    line: Optional[str] = None
    estimated_time_min: int
    is_operational: bool

class AlternativeRouteOption(BaseModel):
    route_id: str
    title: str
    total_travel_time_min: int
    total_distance_km: float
    transfers_count: int
    avoids_disruption_areas: List[str]
    steps: List[RouteStep]
    risk_level: str  # LOW, MEDIUM, CAUTION
    confidence_score: float

class AlternativeRouteRequest(BaseModel):
    origin_code: str
    destination_code: str
    avoid_incident_ids: Optional[List[str]] = None
    prefer_metro_transfer: bool = True

class AlternativeRouteResponse(BaseModel):
    origin_code: str
    destination_code: str
    active_disruptions_detected: int
    direct_route_impacted: bool
    impact_summary: Optional[str] = None
    recommended_routes: List[AlternativeRouteOption]

class SimulationRunRequest(BaseModel):
    scenario_id: str
    inject_signal_failure: bool = True
    inject_ohe_failure: bool = True

class CascadingEffect(BaseModel):
    zone: str
    impact: str

class SimulationResultResponse(BaseModel):
    scenario_id: str
    name: str
    status: str
    affected_corridors: List[str]
    blocked_tracks: List[str]
    delayed_sections: List[str]
    cascading_effects: List[CascadingEffect]
    active_incidents: List[DisruptionResponse]
    verified_facts: List[str] = Field(default_factory=list)
    simulated_assumptions: List[str] = Field(default_factory=list)
    simulation_notes: str
