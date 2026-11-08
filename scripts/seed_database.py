import json
import os
import sys

# Ensure backend root is in PYTHONPATH
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "backend")))

from app.db.session import engine, Base, SessionLocal
from app.models.station import Station, Corridor, CorridorStation, TrainService, ServiceStoppingPattern
from app.models.disruption import DisruptionIncident
from datetime import datetime, timezone

def seed_database():
    print("[*] Creating database tables...")
    Base.metadata.create_all(bind=engine)
    db = SessionLocal()

    data_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "data"))

    # 1. Seed Stations
    stations_file = os.path.join(data_dir, "stations_mumbai.json")
    with open(stations_file, "r", encoding="utf-8") as f:
        stations_data = json.load(f)

    print(f"[*] Seeding {len(stations_data)} stations...")
    for s in stations_data:
        existing = db.query(Station).filter(Station.station_code == s["station_code"]).first()
        if not existing:
            stn = Station(
                station_code=s["station_code"],
                name_en=s["name_en"],
                name_hi=s["name_hi"],
                name_mr=s["name_mr"],
                latitude=s["latitude"],
                longitude=s["longitude"],
                platform_count=s.get("platform_count", 2),
                is_junction=s.get("is_junction", False),
                interchange_lines=s.get("interchange_lines", []),
                zone=s.get("zone", "CR")
            )
            db.add(stn)
    db.commit()

    # 2. Seed Corridors and CorridorStations
    corridors_file = os.path.join(data_dir, "corridors_mumbai.json")
    with open(corridors_file, "r", encoding="utf-8") as f:
        corridors_data = json.load(f)

    print(f"[*] Seeding {len(corridors_data)} corridors...")
    for c in corridors_data:
        existing_corr = db.query(Corridor).filter(Corridor.corridor_id == c["corridor_id"]).first()
        if not existing_corr:
            corr = Corridor(
                corridor_id=c["corridor_id"],
                name=c["name"],
                zone=c["zone"],
                origin_code=c["origin_code"],
                destination_code=c["destination_code"],
                total_length_km=c["total_length_km"],
                track_types=c.get("track_types", ["SLOW", "FAST"])
            )
            db.add(corr)
            db.commit()

            for stn_entry in c["stations"]:
                cs = CorridorStation(
                    corridor_id=c["corridor_id"],
                    station_code=stn_entry["station_code"],
                    sequence=stn_entry["sequence"],
                    distance_km=stn_entry["distance_km"]
                )
                db.add(cs)
            db.commit()

    # 3. Seed Stopping Patterns
    patterns_file = os.path.join(data_dir, "stopping_patterns.json")
    with open(patterns_file, "r", encoding="utf-8") as f:
        patterns_data = json.load(f)

    print(f"[*] Seeding {len(patterns_data)} train service stopping patterns...")
    for p in patterns_data:
        existing_srv = db.query(TrainService).filter(TrainService.service_code == p["service_code"]).first()
        if not existing_srv:
            srv = TrainService(
                service_code=p["service_code"],
                name=p["name"],
                corridor_id=p["corridor_id"],
                direction=p["direction"],
                service_type=p["service_type"]
            )
            db.add(srv)
            db.commit()

            for stp in p["stops"]:
                pat = ServiceStoppingPattern(
                    service_code=p["service_code"],
                    station_code=stp["station_code"],
                    is_stopping=stp.get("is_stopping", True)
                )
                db.add(pat)
            db.commit()

    print("[+] Database seeding completed successfully!")
    db.close()

if __name__ == "__main__":
    seed_database()
