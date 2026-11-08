import json
import os

data_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "data"))

def inspect():
    with open(os.path.join(data_dir, "stations_mumbai.json"), "r", encoding="utf-8") as f:
        stations = json.load(f)

    with open(os.path.join(data_dir, "corridors_mumbai.json"), "r", encoding="utf-8") as f:
        corridors = json.load(f)

    with open(os.path.join(data_dir, "stopping_patterns.json"), "r", encoding="utf-8") as f:
        patterns = json.load(f)

    print(f"Total Stations: {len(stations)}")
    for i, s in enumerate(stations, 1):
        print(f"{i:2d}. [{s['station_code']:5s}] {s['name_en']:35s} | Zone: {s['zone']:2s} | ({s['latitude']:.4f}, {s['longitude']:.4f}) | Plats: {s['platform_count']:2d} | Junction: {str(s['is_junction']):5s} | Interchanges: {s.get('interchange_lines', [])}")

if __name__ == "__main__":
    inspect()
