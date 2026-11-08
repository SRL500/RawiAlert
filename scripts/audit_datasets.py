import json
import os

data_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "data"))

def audit():
    print("=" * 60)
    print("AUDITING RAILWAY DATASETS INTEGRITY")
    print("=" * 60)

    # 1. Stations
    with open(os.path.join(data_dir, "stations_mumbai.json"), "r", encoding="utf-8") as f:
        stations = json.load(f)

    stn_codes = [s["station_code"] for s in stations]
    unique_codes = set(stn_codes)
    print(f"[+] Total Stations: {len(stations)}")
    print(f"[+] Unique Station Codes: {len(unique_codes)}")
    assert len(stations) == len(unique_codes), f"Duplicate codes found: {len(stations) - len(unique_codes)}"

    # Check bounds
    coord_issues = []
    for s in stations:
        lat = s.get("latitude", 0.0)
        lon = s.get("longitude", 0.0)
        if not (18.8 <= lat <= 19.6 and 72.7 <= lon <= 73.3):
            coord_issues.append((s["station_code"], lat, lon))
        # Check bilingual names
        if not s.get("name_en") or not s.get("name_hi") or not s.get("name_mr"):
            print(f"[!] Warning: Missing localized name in station {s['station_code']}")

    print(f"[+] Coordinate Bounds Check (18.8 <= lat <= 19.6, 72.7 <= lon <= 73.3): {len(coord_issues)} issues found.")

    # 2. Corridors
    with open(os.path.join(data_dir, "corridors_mumbai.json"), "r", encoding="utf-8") as f:
        corridors = json.load(f)

    print(f"[+] Total Corridors: {len(corridors)}")
    for c in corridors:
        c_id = c["corridor_id"]
        c_stations = c["stations"]
        missing = [st["station_code"] for st in c_stations if st["station_code"] not in unique_codes]
        print(f"  - Corridor '{c_id}': {len(c_stations)} stations, missing from master: {missing}")

        prev_d = -1.0
        dist_inversions = []
        for st in c_stations:
            d = st["distance_km"]
            if d < prev_d:
                dist_inversions.append((st["station_code"], d, prev_d))
            prev_d = d
        if dist_inversions:
            print(f"    [!] Distance Inversions: {dist_inversions}")
        else:
            print(f"    [OK] Distance Monotonicity Verified (0.0 km -> {prev_d} km)")

    # 3. Stopping Patterns
    with open(os.path.join(data_dir, "stopping_patterns.json"), "r", encoding="utf-8") as f:
        patterns = json.load(f)

    print(f"[+] Total Stopping Patterns: {len(patterns)}")
    for p in patterns:
        p_code = p["service_code"]
        p_dir = p.get("direction", "UNKNOWN")
        stops = p["stops"]
        missing = [s["station_code"] for s in stops if s["station_code"] not in unique_codes]
        halts = sum(1 for s in stops if s.get("is_stopping"))
        skips = sum(1 for s in stops if not s.get("is_stopping"))
        print(f"  - Pattern '{p_code}' ({p_dir}): {len(stops)} stations ({halts} halts, {skips} skips), missing: {missing}")

    print("=" * 60)
    print("AUDIT COMPLETE")
    print("=" * 60)

if __name__ == "__main__":
    audit()
