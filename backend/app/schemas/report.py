from pydantic import BaseModel, Field, ConfigDict
from typing import List, Optional
from datetime import datetime

class PassengerReportCreate(BaseModel):
    station_code: str
    corridor_id: str
    incident_category: str = Field(..., description="OVERCROWDING, DELAY, UNANNOUNCED_HALT, TRACK_HAZARD")
    user_description: str
    user_latitude: Optional[float] = None
    user_longitude: Optional[float] = None
    client_id: Optional[str] = Field(None, description="Pseudonymous client token for deduplication")

class PassengerReportResponse(BaseModel):
    report_id: str
    station_code: str
    corridor_id: str
    incident_category: str
    user_description: str
    user_latitude: Optional[float] = None
    user_longitude: Optional[float] = None
    status: str  # PENDING, CORROBORATED, REJECTED, EXPIRED
    reliability_score: float
    corroboration_count: int
    created_at: datetime
    expires_at: datetime

    model_config = ConfigDict(from_attributes=True)

class ReportFeedResponse(BaseModel):
    total_active_reports: int
    corroborated_count: int
    reports: List[PassengerReportResponse]
