from sqlalchemy import Column, String, Integer, Float, Boolean, ForeignKey, JSON
from sqlalchemy.orm import relationship
from app.db.session import Base

class Station(Base):
    __tablename__ = "stations"

    station_code = Column(String(10), primary_key=True, index=True)
    name_en = Column(String(100), nullable=False, index=True)
    name_hi = Column(String(100), nullable=False)
    name_mr = Column(String(100), nullable=False)
    latitude = Column(Float, nullable=False)
    longitude = Column(Float, nullable=False)
    platform_count = Column(Integer, default=2)
    is_junction = Column(Boolean, default=False)
    interchange_lines = Column(JSON, default=list)
    zone = Column(String(10), default="CR")

    corridor_stations = relationship("CorridorStation", back_populates="station")
    stopping_patterns = relationship("ServiceStoppingPattern", back_populates="station")

class Corridor(Base):
    __tablename__ = "corridors"

    corridor_id = Column(String(30), primary_key=True, index=True)
    name = Column(String(100), nullable=False)
    zone = Column(String(10), nullable=False)
    origin_code = Column(String(10), ForeignKey("stations.station_code"))
    destination_code = Column(String(10), ForeignKey("stations.station_code"))
    total_length_km = Column(Float, nullable=False)
    track_types = Column(JSON, default=list)

    stations = relationship("CorridorStation", back_populates="corridor", order_by="CorridorStation.sequence")
    services = relationship("TrainService", back_populates="corridor")

class CorridorStation(Base):
    __tablename__ = "corridor_stations"

    id = Column(Integer, primary_key=True, autoincrement=True)
    corridor_id = Column(String(30), ForeignKey("corridors.corridor_id"), nullable=False)
    station_code = Column(String(10), ForeignKey("stations.station_code"), nullable=False)
    sequence = Column(Integer, nullable=False)
    distance_km = Column(Float, nullable=False)

    corridor = relationship("Corridor", back_populates="stations")
    station = relationship("Station", back_populates="corridor_stations")

class TrainService(Base):
    __tablename__ = "train_services"

    service_code = Column(String(50), primary_key=True, index=True)
    name = Column(String(120), nullable=False)
    corridor_id = Column(String(30), ForeignKey("corridors.corridor_id"), nullable=False)
    direction = Column(String(10), nullable=False)  # UP, DOWN
    service_type = Column(String(20), nullable=False)  # SLOW, FAST, SEMI_FAST, AC_FAST

    corridor = relationship("Corridor", back_populates="services")
    stopping_patterns = relationship("ServiceStoppingPattern", back_populates="service", order_by="ServiceStoppingPattern.id")

class ServiceStoppingPattern(Base):
    __tablename__ = "service_stopping_patterns"

    id = Column(Integer, primary_key=True, autoincrement=True)
    service_code = Column(String(50), ForeignKey("train_services.service_code"), nullable=False)
    station_code = Column(String(10), ForeignKey("stations.station_code"), nullable=False)
    is_stopping = Column(Boolean, default=True)

    service = relationship("TrainService", back_populates="stopping_patterns")
    station = relationship("Station", back_populates="stopping_patterns")
