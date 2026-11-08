import time
import statistics
import os
import sys
import json

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app
from app.services.graph_service import graph_engine
from app.services.stopping_service import stopping_service

client = TestClient(app)

def run_benchmarks():
    print("=" * 70)
    print("INDEPENDENT PERFORMANCE BENCHMARK REPRODUCTION (PHASE 8)")
    print("=" * 70)


    # ---------------------------------------------------------
    # 1. Boarding Verification Benchmark
    # ---------------------------------------------------------
    print("\n[1] Benchmarking Boarding Verification (verify_boarding)...")
    # Warmup
    for _ in range(20):
        stopping_service.verify_boarding("CR_FAST_DOWN", "CSMT", "NHU")
    
    boarding_times_ms = []
    iterations = 200
    for _ in range(iterations):
        t0 = time.perf_counter()
        res = stopping_service.verify_boarding("CR_FAST_DOWN", "CSMT", "NHU")
        t1 = time.perf_counter()
        boarding_times_ms.append((t1 - t0) * 1000.0)

    boarding_times_ms.sort()
    avg_b = statistics.mean(boarding_times_ms)
    med_b = statistics.median(boarding_times_ms)
    p95_b = boarding_times_ms[int(0.95 * len(boarding_times_ms))]
    max_b = max(boarding_times_ms)
    min_b = min(boarding_times_ms)

    print(f"  Iterations: {iterations} (20 warmup)")
    print(f"  Min: {min_b:.4f} ms | Avg: {avg_b:.4f} ms | Median: {med_b:.4f} ms | P95: {p95_b:.4f} ms | Max: {max_b:.4f} ms")

    # ---------------------------------------------------------
    # 2. Multilingual Station Search Benchmark (API endpoint)
    # ---------------------------------------------------------
    print("\n[2] Benchmarking Multilingual Station Search (/stations?q=...)...")
    queries = ["Dadar", "दादर", "Thane", "अंधेरी", "Kalyan", "Borivali"]
    # Warmup
    for q in queries:
        client.get(f"/api/v1/stations?q={q}")

    search_times_ms = []
    iterations_s = 120
    for i in range(iterations_s):
        q = queries[i % len(queries)]
        t0 = time.perf_counter()
        res = client.get(f"/api/v1/stations?q={q}")
        t1 = time.perf_counter()
        assert res.status_code == 200
        search_times_ms.append((t1 - t0) * 1000.0)

    search_times_ms.sort()
    avg_s = statistics.mean(search_times_ms)
    med_s = statistics.median(search_times_ms)
    p95_s = search_times_ms[int(0.95 * len(search_times_ms))]
    max_s = max(search_times_ms)
    min_s = min(search_times_ms)

    print(f"  Iterations: {iterations_s} (6 warmup)")
    print(f"  Min: {min_s:.4f} ms | Avg: {avg_s:.4f} ms | Median: {med_s:.4f} ms | P95: {p95_s:.4f} ms | Max: {max_s:.4f} ms")

    # ---------------------------------------------------------
    # 3. Intermodal Route Calculation Benchmark
    # ---------------------------------------------------------
    print("\n[3] Benchmarking Intermodal Alternative Routing (find_alternative_routes)...")
    # Warmup
    for _ in range(10):
        graph_engine.find_alternative_routes("GC", "ADH", [])

    routing_times_ms = []
    iterations_r = 100
    for _ in range(iterations_r):
        t0 = time.perf_counter()
        routes = graph_engine.find_alternative_routes("GC", "ADH", [])
        t1 = time.perf_counter()
        routing_times_ms.append((t1 - t0) * 1000.0)

    routing_times_ms.sort()
    avg_r = statistics.mean(routing_times_ms)
    med_r = statistics.median(routing_times_ms)
    p95_r = routing_times_ms[int(0.95 * len(routing_times_ms))]
    max_r = max(routing_times_ms)
    min_r = min(routing_times_ms)

    print(f"  Iterations: {iterations_r} (10 warmup)")
    print(f"  Min: {min_r:.4f} ms | Avg: {avg_r:.4f} ms | Median: {med_r:.4f} ms | P95: {p95_r:.4f} ms | Max: {max_r:.4f} ms")

    # ---------------------------------------------------------
    # 4. Multi-Incident Graph Stress Benchmark (10 concurrent disruptions)
    # ---------------------------------------------------------
    print("\n[4] Benchmarking Multi-Incident Graph Stress (10 simultaneous blocks)...")
    disruptions = [
        {"from_station_code": "BY", "to_station_code": "CHG", "corridor_id": "CR_MAIN", "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "CLA", "to_station_code": "VVH", "corridor_id": "CR_MAIN", "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "VK", "to_station_code": "KJRD", "corridor_id": "CR_MAIN", "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "BND", "to_station_code": "NHU", "corridor_id": "CR_MAIN", "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "MLND", "to_station_code": "TNA", "corridor_id": "CR_MAIN", "track_affected": "BOTH", "is_track_blocked": False, "estimated_delay_min": 40, "is_active": True},
        {"from_station_code": "GTR", "to_station_code": "MMCT", "corridor_id": "WR_MAIN", "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "BA", "to_station_code": "KHAR", "corridor_id": "WR_MAIN", "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "ADH", "to_station_code": "JOS", "corridor_id": "WR_MAIN", "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "MDD", "to_station_code": "KNDI", "corridor_id": "WR_MAIN", "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
        {"from_station_code": "BVI", "to_station_code": "DIC", "corridor_id": "WR_MAIN", "track_affected": "BOTH", "is_track_blocked": False, "estimated_delay_min": 25, "is_active": True},
    ]

    # Warmup
    for _ in range(10):
        graph_engine.find_alternative_routes("CSMT", "KYN", disruptions)

    stress_times_ms = []
    iterations_st = 100
    for _ in range(iterations_st):
        t0 = time.perf_counter()
        routes = graph_engine.find_alternative_routes("CSMT", "KYN", disruptions)
        t1 = time.perf_counter()
        stress_times_ms.append((t1 - t0) * 1000.0)

    stress_times_ms.sort()
    avg_st = statistics.mean(stress_times_ms)
    med_st = statistics.median(stress_times_ms)
    p95_st = stress_times_ms[int(0.95 * len(stress_times_ms))]
    max_st = max(stress_times_ms)
    min_st = min(stress_times_ms)

    print(f"  Iterations: {iterations_st} (10 warmup)")
    print(f"  Min: {min_st:.4f} ms | Avg: {avg_st:.4f} ms | Median: {med_st:.4f} ms | P95: {p95_st:.4f} ms | Max: {max_st:.4f} ms")
    print("=" * 70)

if __name__ == "__main__":
    run_benchmarks()
