from pydantic import BaseModel, Field, ConfigDict
from typing import List, Optional

class StationBase(BaseModel):
    station_code: str
    name_en: str
    name_hi: str
    name_mr: str
    latitude: float
    longitude: float
    platform_count: int
    is_junction: bool
    interchange_lines: List[str] = []
    zone: str

class StationResponse(StationBase):
    model_config = ConfigDict(from_attributes=True)

class CorridorStationItem(BaseModel):
    sequence: int
    station_code: str
    distance_km: float

class CorridorResponse(BaseModel):
    corridor_id: str
    name: str
    zone: str
    origin_code: str
    destination_code: str
    total_length_km: float
    track_types: List[str]
    stations: List[CorridorStationItem] = []

    model_config = ConfigDict(from_attributes=True)

class StopPatternItem(BaseModel):
    station_code: str
    station_name: str
    sequence: int
    is_stopping: bool
    distance_km: Optional[float] = None

class ServiceStoppingPatternResponse(BaseModel):
    service_code: str
    service_name: str
    service_type: str  # SLOW, FAST, SEMI_FAST
    corridor_id: str
    direction: str
    stops: List[StopPatternItem]

class BoardingVerificationRequest(BaseModel):
    service_code: str
    origin_code: str
    destination_code: str

class BoardingVerificationResponse(BaseModel):
    service_code: str
    service_type: str
    origin_code: str
    destination_code: str
    is_valid_journey: bool
    stops_at_destination: bool
    warning_flag: bool
    warning_message: Optional[str] = None
    intermediate_stops_count: int
    intermediate_stops: List[StopPatternItem]
    data_freshness_timestamp: str
    confidence_level: str  # DETERMINISTIC_SCHEDULE, VERIFIED_ANNOUNCEMENT, ESTIMATED
