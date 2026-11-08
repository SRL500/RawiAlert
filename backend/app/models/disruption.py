from sqlalchemy import Column, String, Integer, Float, Boolean, DateTime, JSON, Text
from datetime import datetime, timezone
from app.db.session import Base

class DisruptionIncident(Base):
    __tablename__ = "disruption_incidents"

    incident_id = Column(String(50), primary_key=True, index=True)
    corridor_id = Column(String(30), nullable=False, index=True)
    from_station_code = Column(String(10), nullable=False, index=True)
    to_station_code = Column(String(10), nullable=False, index=True)
    affected_stations = Column(JSON, default=list)
    incident_type = Column(String(50), nullable=False)  # SIGNAL, OHE, RELAY_ROOM, WATERLOGGING, etc.
    track_affected = Column(String(20), default="BOTH")  # SLOW, FAST, BOTH
    severity = Column(String(20), default="MODERATE")  # MINOR, MODERATE, SEVERE, CRITICAL
    status = Column(String(30), default="REPORTED")  # REPORTED, UNDER_VERIFICATION, CONFIRMED, ONGOING, PARTIALLY_RESTORED, RESTORED
    description = Column(Text, nullable=False)
    source_attribution = Column(String(50), default="OFFICIAL_RAILWAY")  # OFFICIAL_RAILWAY, CORROBORATED_COMMUTER, SIMULATED
    speed_restriction_kmh = Column(Integer, default=0)
    is_track_blocked = Column(Boolean, default=False)
    estimated_delay_min = Column(Integer, default=15)
    reported_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
    verified_at = Column(DateTime, nullable=True)
    restored_at = Column(DateTime, nullable=True)

class PassengerReport(Base):
    __tablename__ = "passenger_reports"

    report_id = Column(String(50), primary_key=True, index=True)
    station_code = Column(String(10), nullable=False, index=True)
    corridor_id = Column(String(30), nullable=False)
    incident_category = Column(String(50), nullable=False)  # OVERCROWDING, DELAY, UNANNOUNCED_HALT, TRACK_HAZARD
    user_description = Column(Text, nullable=False)
    user_latitude = Column(Float, nullable=True)
    user_longitude = Column(Float, nullable=True)
    status = Column(String(30), default="PENDING")  # PENDING, CORROBORATED, REJECTED, EXPIRED
    reliability_score = Column(Float, default=0.5)
    corroboration_count = Column(Integer, default=1)
    cluster_id = Column(String(50), nullable=True, index=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
    expires_at = Column(DateTime, nullable=False)
