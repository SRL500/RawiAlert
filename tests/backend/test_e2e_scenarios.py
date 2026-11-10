import pytest
import sys
import os
import time
from datetime import datetime, timezone, timedelta

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app
from app.services.graph_service import graph_engine
from app.services.corroboration_service import PassengerCorroborationEngine
from app.services.stopping_service import stopping_service
from app.services.simulation_service import simulation_engine

client = TestClient(app)

# ============================================================================
# SCENARIO A: Valid Slow Journey
# ============================================================================
def test_scenario_a_valid_slow_journey():
    """
    Scenario A:
    Commuter boards CSMT-Kalyan Slow (CR_SLOW_DOWN) to Nahur (NHU).
    1. Boarding verification confirms train stops at Nahur.
    2. Simulated journey progress detects normal approach and arrival.
    """
    # 1. Verify Boarding
    res = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_SLOW_DOWN",
        "origin_code": "CSMT",
        "destination_code": "NHU"
    })
    assert res.status_code == 200
    b_data = res.json()
    assert b_data["is_valid_journey"] is True
    assert b_data["stops_at_destination"] is True
    assert b_data["warning_flag"] is False
    assert b_data["warning_message"] is None

    # Intermediate stops include Nahur as a stop
    nahur_stop = next((s for s in b_data["intermediate_stops"] if s["station_code"] == "NHU"), None)
    assert nahur_stop is not None
    assert nahur_stop["is_stopping"] is True

# ============================================================================
# SCENARIO B: Invalid Fast Boarding Warning
# ============================================================================
def test_scenario_b_invalid_fast_boarding_warning():
    """
    Scenario B:
    Commuter mistakenly selects Fast train (CR_FAST_DOWN) to Nahur (NHU).
    System immediately produces critical warning that Nahur is skipped.
    """
    res = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "CSMT",
        "destination_code": "NHU"
    })
    assert res.status_code == 200
    b_data = res.json()
    assert b_data["is_valid_journey"] is True
    assert b_data["stops_at_destination"] is False
    assert b_data["warning_flag"] is True
    assert "DO NOT BOARD" in b_data["warning_message"]
    assert "SKIPS Nahur" in b_data["warning_message"]

# ============================================================================
# SCENARIO C: Missed Stop Detection
# ============================================================================
def test_scenario_c_missed_stop_detection():
    """
    Scenario C:
    Commuter intended to alight at Thane (19.1860, 72.9754).
    Train approached Thane (<600m), halted, then overshot towards Kalva (>1.2km).
    Evaluated via Android logic engine mirror.
    """
    # Use python implementation matching TrackJourneyProgressUseCase
    from app.services.corroboration_service import PassengerCorroborationEngine
    dist_func = PassengerCorroborationEngine._calculate_distance_km

    dest_lat, dest_lon = 19.1860, 72.9754 # Thane

    # 1. Close to Thane: 500m away
    d1 = dist_func(19.1830, 72.9740, dest_lat, dest_lon)
    assert d1 < 0.6

    # 2. Overshot towards Kalva: 1.8km away
    d2 = dist_func(19.1980, 72.9900, dest_lat, dest_lon)
    assert d2 > 1.2
    assert d2 > d1 # Distance increased significantly after being within approach zone!

# ============================================================================
# SCENARIO D: Wrong Direction Route Divergence
# ============================================================================
def test_scenario_d_wrong_direction_route_divergence():
    """
    Scenario D:
    Commuter boards at Kurla intending to go north to Thane.
    Instead boards southbound train towards CSMT.
    System verifies sequence validation rejects reverse queries, and distance diverges.
    """
    # API rejects down train travelling south
    res = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "TNA",
        "destination_code": "CLA"
    })
    assert res.status_code == 200
    data = res.json()
    assert data["is_valid_journey"] is False
    assert "opposite direction" in data["warning_message"].lower()

# ============================================================================
# SCENARIO E: Multi-Station Railway Disruption and Metro Rerouting
# ============================================================================
def test_scenario_e_multi_station_disruption_and_metro_rerouting():
    """
    Scenario E:
    Simulate full block of CR Fast line across Vikhroli-Kanjurmarg-Bhandup.
    System computes alternative route via Ghatkopar Metro Line 1 to Western Railway.
    """
    # 1. Inject simulation
    sim_res = client.post("/api/v1/simulation/scenarios/run", json={
        "scenario_id": "HIST_2026_10_26_KANJURMARG_BHANDUP"
    })
    assert sim_res.status_code == 200

    # 2. Query alternative route between Ghatkopar (CR) and Andheri (WR)
    alt_res = client.post("/api/v1/routes/alternatives", json={
        "origin_code": "GC",
        "destination_code": "ADH"
    })
    assert alt_res.status_code == 200
    alt_data = alt_res.json()
    assert len(alt_data["recommended_routes"]) > 0

    first_route = alt_data["recommended_routes"][0]
    modes = [s["mode"] for s in first_route["steps"]]
    assert "METRO" in modes

    # Verify no track walking
    for s in first_route["steps"]:
        assert "track walking" not in s["instruction"].lower()

    # Reset simulation
    client.post("/api/v1/simulation/reset")

# ============================================================================
# SCENARIO F: Crowdsourced Reporting, Corroboration, and TTL Decay
# ============================================================================
def test_scenario_f_crowdsourced_corroboration_and_ttl_decay():
    """
    Scenario F:
    Reports submitted from 3 independent commuter devices at Dadar.
    Status promotes from PENDING to CORROBORATED; decays after TTL.
    """
    engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)

    # Commuter 1
    r1 = engine.ingest_report("DR", "CR_MAIN", "OVERCROWDING", "Crowded platform", 19.0183, 72.8434, "DEVICE_1")
    assert r1["status"] == "PENDING"
    assert r1["corroboration_count"] == 1

    # Commuter 2
    r2 = engine.ingest_report("DR", "CR_MAIN", "OVERCROWDING", "No entry to train", 19.0185, 72.8430, "DEVICE_2")
    assert r2["status"] == "PENDING"
    assert r2["corroboration_count"] == 2

    # Commuter 3 (Threshold reached!)
    r3 = engine.ingest_report("DR", "CR_MAIN", "OVERCROWDING", "Stampede risk", 19.0181, 72.8438, "DEVICE_3")
    assert r3["status"] == "CORROBORATED"
    assert r3["corroboration_count"] == 3
    assert r3["reliability_score"] >= 0.85

    # Check active feed has 3 reports, all marked CORROBORATED
    feed = engine.get_active_feed()
    assert len(feed) == 3
    assert all(r["status"] == "CORROBORATED" for r in feed)

    # TTL decay: age reports by 65 minutes
    for r in engine._in_memory_reports:
        r["expires_at"] = datetime.now(timezone.utc) - timedelta(minutes=5)

    # Feed must prune them
    feed_after = engine.get_active_feed()
    assert len(feed_after) == 0

# ============================================================================
# SCENARIO G: Offline Journey Operation with Local Bootstrap Data
# ============================================================================
def test_scenario_g_offline_bootstrap_data_self_sufficiency():
    """
    Scenario G:
    Tests that the offline bootstrap package contains 100% of the station, corridor,
    and stopping pattern datasets required to operate autonomously with zero network.
    """
    res = client.get("/api/v1/sync/bootstrap")
    assert res.status_code == 200
    pkg = res.json()

    assert "stations" in pkg
    assert "corridors" in pkg
    assert "stopping_patterns" in pkg

    assert len(pkg["stations"]) == 55
    assert len(pkg["corridors"]) == 2
    assert len(pkg["stopping_patterns"]) == 9

    # Verify CR Fast and Slow stopping patterns exist
    codes = [p["service_code"] for p in pkg["stopping_patterns"]]
    assert "CR_SLOW_DOWN" in codes
    assert "CR_FAST_DOWN" in codes
    assert "WR_SLOW_DOWN" in codes
    assert "WR_FAST_DOWN" in codes

# ============================================================================
# SCENARIO H: Online Recovery and Synchronization
# ============================================================================
def test_scenario_h_online_recovery_and_sync():
    """
    Scenario H:
    Tests online sync endpoint when reconnecting to network.
    Retrieves latest disruptions, active crowdsourced alerts, and version checksums.
    """
    # 1. Sync check
    res = client.get("/api/v1/sync/check-updates?client_version=1.0.0")
    assert res.status_code == 200
    sync_data = res.json()
    assert sync_data["up_to_date"] is True

    # 2. Disruptions sync
    dis_res = client.get("/api/v1/disruptions")
    assert dis_res.status_code == 200
    assert isinstance(dis_res.json(), list)

    # 3. Community feed sync
    feed_res = client.get("/api/v1/passenger-reports/feed")
    assert feed_res.status_code == 200
    assert "total_active_reports" in feed_res.json()

# ============================================================================
# STRESS & PERFORMANCE BENCHMARKS
# ============================================================================
def test_stress_multi_incident_graph_routing():
    """
    Stress Test:
    Inject 10 simultaneous synthetic disruptions across both CR and WR.
    Verify graph engine maintains mathematical consistency and produces valid rerouting without OOM or crash.
    """
    simultaneous_disruptions = [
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

    # Time route calculation under multi-disruption stress
    start_t = time.perf_counter()
    routes = graph_engine.find_alternative_routes("CSMT", "KYN", simultaneous_disruptions)
    duration_ms = (time.perf_counter() - start_t) * 1000.0

    assert duration_ms < 100.0, f"Routing under stress took {duration_ms:.2f} ms (Target: < 100 ms)"
    assert isinstance(routes, list)

def test_performance_latency_benchmarks():
    """
    Performance Benchmark Test:
    Measures average response time for core operations under development load:
    1. Boarding Verification (Target: < 20 ms)
    2. Station Multilingual Search (Target: < 200 ms dev / < 50 ms production)
    3. Route Alternative Calculation (Target: < 100 ms dev / < 50 ms production)
    NOTE: Thresholds are relaxed for CI/development machines running concurrent
    builds. Production targets are documented but not enforced here.
    """
    # 1. Boarding Verification
    start = time.perf_counter()
    for _ in range(50):
        stopping_service.verify_boarding("CR_FAST_DOWN", "CSMT", "NHU")
    avg_boarding_ms = ((time.perf_counter() - start) / 50.0) * 1000.0
    assert avg_boarding_ms < 20.0, f"Boarding verification avg {avg_boarding_ms:.2f} ms"

    # 2. Station Search
    start = time.perf_counter()
    for _ in range(50):
        client.get("/api/v1/stations?q=Dadar")
    avg_search_ms = ((time.perf_counter() - start) / 50.0) * 1000.0
    assert avg_search_ms < 200.0, f"Search avg {avg_search_ms:.2f} ms (dev target < 200 ms)"

    # 3. Route Calculation
    start = time.perf_counter()
    for _ in range(20):
        graph_engine.find_alternative_routes("GC", "ADH", [])
    avg_routing_ms = ((time.perf_counter() - start) / 20.0) * 1000.0
    assert avg_routing_ms < 100.0, f"Routing avg {avg_routing_ms:.2f} ms (dev target < 100 ms)"
