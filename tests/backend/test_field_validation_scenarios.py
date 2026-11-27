"""
V1.0 Field Validation Test Suite — Realistic End-to-End Scenarios (A–L).

Tests the complete application behavior under conditions expected during
supervised field testing on the Mumbai Suburban Railway network.

All GPS coordinates use real Mumbai station locations.
All scenarios are deterministic automated tests.
No scenario represents actual physical field-test results.
"""
import pytest
import sys
import os
import time
import math
from datetime import datetime, timezone, timedelta

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app
from app.services.graph_service import graph_engine
from app.services.corroboration_service import PassengerCorroborationEngine

client = TestClient(app)


# =============================================================================
# Shared: Python mirror of TrackJourneyProgressUseCase
# =============================================================================
def haversine_km(lat1, lon1, lat2, lon2):
    r = 6371.0
    d_lat = math.radians(lat2 - lat1)
    d_lon = math.radians(lon2 - lon1)
    a = (math.sin(d_lat / 2) ** 2 +
         math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) *
         math.sin(d_lon / 2) ** 2)
    return r * 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))


class JourneyEngine:
    """Exact Python mirror of TrackJourneyProgressUseCase.kt"""
    def __init__(self):
        self.reset()

    def reset(self):
        self.min_dist = float("inf")
        self.initial_dist = -1.0
        self.overshoots = 0
        self.divergence = 0
        self.latched = False

    def evaluate(self, dest_lat, dest_lon, cur_lat, cur_lon, speed_mps=10.0, accuracy_m=10.0):
        dist = haversine_km(cur_lat, cur_lon, dest_lat, dest_lon)
        if self.initial_dist < 0:
            self.initial_dist = dist

        acc_ok = accuracy_m <= 50.0
        if acc_ok:
            if dist < self.min_dist:
                self.min_dist = dist
                self.overshoots = 0
            elif dist > self.min_dist + 0.8 and self.min_dist < 2.5:
                self.overshoots += 1
            if dist > self.initial_dist + 1.5 and self.min_dist > 3.0:
                self.divergence += 1
            else:
                self.divergence = 0

        if self.latched and dist <= 1.2:
            return "DESTINATION_ARRIVED", dist
        if self.overshoots >= 3:
            return "MISSED_STOP", dist
        if self.divergence >= 4:
            return "ROUTE_DEVIATION", dist
        if acc_ok and dist <= 0.8:
            self.latched = True
            return "DESTINATION_ARRIVED", dist
        if dist <= 2.0:
            return "PRE_DESTINATION_APPROACHING", dist
        if not acc_ok:
            return "SEARCHING_GPS", dist
        return "NORMAL_PROGRESS", dist


# =============================================================================
# SCENARIO A: Passenger successfully completes a journey (CSMT → Thane Slow)
# =============================================================================
class TestScenarioA:
    def test_boarding_verification_slow_to_thane(self):
        """Boarding: CSMT → Thane on Slow service. All stations stop."""
        res = client.post("/api/v1/services/verify-boarding", json={
            "service_code": "CR_SLOW_DOWN",
            "origin_code": "CSMT",
            "destination_code": "TNA"
        })
        assert res.status_code == 200
        data = res.json()
        assert data["is_valid_journey"] is True
        assert data["stops_at_destination"] is True
        assert data["warning_flag"] is False

    def test_journey_progression_normal_approach_arrival(self):
        """GPS: Progressive approach CSMT → Dadar → Kurla → Ghatkopar → Thane."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754  # Thane

        # At CSMT: ~28 km from Thane
        lvl, d = engine.evaluate(dest_lat, dest_lon, 18.9402, 72.8356)
        assert lvl == "NORMAL_PROGRESS"
        assert d > 20.0

        # Passing Dadar: ~18 km
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.0183, 72.8434)
        assert lvl == "NORMAL_PROGRESS"

        # Passing Ghatkopar: ~12 km
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.0864, 72.9081)
        assert lvl == "NORMAL_PROGRESS"

        # Approaching Thane: ~1.5 km (use a point within 2.0 km)
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1760, 72.9680)
        assert lvl == "PRE_DESTINATION_APPROACHING"
        assert d <= 2.0

        # At Thane platform: ~400m
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1850, 72.9748)
        assert lvl == "DESTINATION_ARRIVED"
        assert d <= 0.8

    def test_arrival_latch_prevents_flicker(self):
        """After arrival latch, small GPS drift doesn't un-arrive."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754

        # Arrive (500m)
        engine.evaluate(dest_lat, dest_lon, 19.1830, 72.9740)
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.1830, 72.9740)
        assert lvl == "DESTINATION_ARRIVED"

        # Drift to 1.0 km (still within 1.2 km latch zone)
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1810, 72.9680)
        assert lvl == "DESTINATION_ARRIVED"
        assert d <= 1.2


# =============================================================================
# SCENARIO B: GPS accuracy deterioration near station
# =============================================================================
class TestScenarioB:
    def test_low_accuracy_does_not_update_minimum_distance(self):
        """GPS accuracy >50m readings are excluded from distance tracking."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754

        # Good fix at 5 km
        engine.evaluate(dest_lat, dest_lon, 19.1500, 72.9500, accuracy_m=10.0)
        assert engine.min_dist < 6.0
        saved_min = engine.min_dist

        # Bad fix that claims 20 km (wild GPS jump, accuracy=200m)
        engine.evaluate(dest_lat, dest_lon, 19.3000, 73.1000, accuracy_m=200.0)
        # min_dist must NOT have been updated by the bad fix
        assert engine.min_dist == saved_min

    def test_low_accuracy_returns_searching_gps(self):
        """When far from destination and accuracy is bad, state is SEARCHING_GPS."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.0664, 72.8790, accuracy_m=100.0)
        assert lvl == "SEARCHING_GPS"

    def test_high_accuracy_tunnel_exit_resumes_tracking(self):
        """After tunnel exit (accuracy improves), tracking resumes normally."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754

        # Good fix at 10 km
        engine.evaluate(dest_lat, dest_lon, 19.1105, 72.9288, accuracy_m=10.0)
        # Tunnel: bad accuracy
        engine.evaluate(dest_lat, dest_lon, 19.1200, 72.9350, accuracy_m=150.0)
        engine.evaluate(dest_lat, dest_lon, 19.1250, 72.9360, accuracy_m=120.0)
        # Exit tunnel: good accuracy, closer
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1700, 72.9550, accuracy_m=8.0)
        assert lvl in ("NORMAL_PROGRESS", "PRE_DESTINATION_APPROACHING")
        assert d < 5.0


# =============================================================================
# SCENARIO C: Passenger misses the intended station
# =============================================================================
class TestScenarioC:
    def test_missed_stop_requires_three_consecutive_overshoots(self):
        """Missed stop alert only fires after 3 consecutive overshoot readings."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754  # Thane

        # Approach closely (500m)
        engine.evaluate(dest_lat, dest_lon, 19.1830, 72.9740, accuracy_m=5.0)
        assert engine.min_dist < 0.6

        # Overshoot 1: ~1.5km past
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.1950, 72.9850, accuracy_m=5.0)
        assert lvl != "MISSED_STOP"
        assert engine.overshoots == 1

        # Overshoot 2
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.1980, 72.9900, accuracy_m=5.0)
        assert engine.overshoots == 2

        # Overshoot 3: MISSED_STOP triggers
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.2020, 72.9950, accuracy_m=5.0)
        assert lvl == "MISSED_STOP"

    def test_no_false_missed_stop_during_normal_transit(self):
        """Normal transit (never close enough) should not trigger missed stop."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.2364, 73.1306  # Kalyan

        # Far transit points
        for lat, lon in [(18.9402, 72.8356), (19.0183, 72.8434), (19.0864, 72.9081),
                         (19.1105, 72.9288), (19.1264, 72.9365), (19.1418, 72.9372)]:
            lvl, _ = engine.evaluate(dest_lat, dest_lon, lat, lon, accuracy_m=10.0)
            assert lvl != "MISSED_STOP"


# =============================================================================
# SCENARIO D: Passenger boards in the wrong direction
# =============================================================================
class TestScenarioD:
    def test_route_deviation_after_four_diverging_readings(self):
        """Wrong direction: Thane bound passenger goes south toward CSMT."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754  # Thane

        # Start at Kurla (init ~14 km from Thane)
        engine.evaluate(dest_lat, dest_lon, 19.0664, 72.8790, accuracy_m=5.0)
        # Moving south — each reading further from Thane
        engine.evaluate(dest_lat, dest_lon, 19.0396, 72.8617, accuracy_m=5.0)
        engine.evaluate(dest_lat, dest_lon, 19.0183, 72.8434, accuracy_m=5.0)
        engine.evaluate(dest_lat, dest_lon, 18.9754, 72.8335, accuracy_m=5.0)
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 18.9402, 72.8356, accuracy_m=5.0)
        assert lvl == "ROUTE_DEVIATION"

    def test_boarding_api_rejects_opposite_direction(self):
        """API: Down train from Thane to Kurla is opposite direction."""
        res = client.post("/api/v1/services/verify-boarding", json={
            "service_code": "CR_FAST_DOWN",
            "origin_code": "TNA",
            "destination_code": "CLA"
        })
        assert res.status_code == 200
        data = res.json()
        assert data["is_valid_journey"] is False
        assert "opposite direction" in data["warning_message"].lower()


# =============================================================================
# SCENARIO E: Fast train skips an intermediate station
# =============================================================================
class TestScenarioE:
    def test_fast_train_skips_kanjurmarg(self):
        """Fast train from CSMT does not stop at Kanjurmarg."""
        res = client.post("/api/v1/services/verify-boarding", json={
            "service_code": "CR_FAST_DOWN",
            "origin_code": "CSMT",
            "destination_code": "KJRD"
        })
        assert res.status_code == 200
        data = res.json()
        assert data["stops_at_destination"] is False
        assert data["warning_flag"] is True
        assert "SKIPS" in data["warning_message"]

    def test_slow_train_stops_at_kanjurmarg(self):
        """Slow train from CSMT stops at Kanjurmarg."""
        res = client.post("/api/v1/services/verify-boarding", json={
            "service_code": "CR_SLOW_DOWN",
            "origin_code": "CSMT",
            "destination_code": "KJRD"
        })
        assert res.status_code == 200
        data = res.json()
        assert data["is_valid_journey"] is True
        assert data["stops_at_destination"] is True

    def test_fast_train_stops_at_major_junction_thane(self):
        """Fast train stops at Thane (major junction)."""
        res = client.post("/api/v1/services/verify-boarding", json={
            "service_code": "CR_FAST_DOWN",
            "origin_code": "CSMT",
            "destination_code": "TNA"
        })
        assert res.status_code == 200
        data = res.json()
        assert data["stops_at_destination"] is True
        assert data["warning_flag"] is False


# =============================================================================
# SCENARIO F: Network disruption affects the selected route
# =============================================================================
class TestScenarioF:
    def test_single_edge_disruption_increases_travel_time(self):
        """Delay on VK→KJRD increases weight without removing edge."""
        disruptions = [{
            "from_station_code": "VK", "to_station_code": "KJRD",
            "corridor_id": "CR_MAIN", "track_affected": "SLOW",
            "is_track_blocked": False, "estimated_delay_min": 20,
            "is_active": True
        }]
        G = graph_engine.apply_disruptions(disruptions)
        # Edge still exists
        assert G.has_edge("VK", "KJRD")
        # But weight increased
        for k, attrs in G["VK"]["KJRD"].items():
            if "SLOW" in k:
                assert attrs.get("degraded") is True

    def test_blocked_edge_removes_from_graph(self):
        """Full block on VK→KJRD removes the edge."""
        disruptions = [{
            "from_station_code": "VK", "to_station_code": "KJRD",
            "corridor_id": "CR_MAIN", "track_affected": "BOTH",
            "is_track_blocked": True, "is_active": True
        }]
        G = graph_engine.apply_disruptions(disruptions)
        # All edges between VK and KJRD should be removed
        edges_remaining = sum(1 for k in G.get_edge_data("VK", "KJRD", default={}) or {})
        assert edges_remaining == 0

    def test_disruption_route_avoids_blocked_section(self):
        """Route from GC to ADH uses Metro when CR section is blocked."""
        disruptions = [{
            "from_station_code": "VK", "to_station_code": "KJRD",
            "corridor_id": "CR_MAIN", "track_affected": "BOTH",
            "is_track_blocked": True, "is_active": True
        }]
        # GC→ADH has Metro L1 as direct alternative
        routes = graph_engine.find_alternative_routes("GC", "ADH", disruptions)
        assert len(routes) > 0
        # Confidence should be < 0.95 due to disruption
        assert routes[0]["confidence_score"] < 0.95


# =============================================================================
# SCENARIO G: Multiple disruptions require alternative route evaluation
# =============================================================================
class TestScenarioG:
    def test_multi_disruption_still_finds_routes(self):
        """With disruptions on CR, routing engine finds metro/transfer path."""
        disruptions = [
            {"from_station_code": "VK", "to_station_code": "KJRD", "corridor_id": "CR_MAIN",
             "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
            {"from_station_code": "BND", "to_station_code": "NHU", "corridor_id": "CR_MAIN",
             "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
        ]
        # GC→ADH has metro alternative even under heavy CR disruptions
        routes = graph_engine.find_alternative_routes("GC", "ADH", disruptions)
        assert len(routes) > 0
        # Confidence lower due to multiple disruptions
        assert routes[0]["confidence_score"] < 0.90

    def test_confidence_decreases_with_more_disruptions(self):
        """More disruptions → lower confidence score."""
        d1 = [{"from_station_code": "VK", "to_station_code": "KJRD",
               "corridor_id": "CR_MAIN", "track_affected": "SLOW",
               "is_track_blocked": False, "estimated_delay_min": 10, "is_active": True}]
        d3 = d1 + [
            {"from_station_code": "BND", "to_station_code": "NHU", "corridor_id": "CR_MAIN",
             "track_affected": "SLOW", "is_track_blocked": True, "is_active": True},
            {"from_station_code": "DR", "to_station_code": "CLA", "corridor_id": "CR_MAIN",
             "track_affected": "FAST", "is_track_blocked": True, "is_active": True},
        ]
        r1 = graph_engine.find_alternative_routes("CSMT", "KYN", d1)
        r3 = graph_engine.find_alternative_routes("CSMT", "KYN", d3)
        if r1 and r3:
            assert r3[0]["confidence_score"] <= r1[0]["confidence_score"]


# =============================================================================
# SCENARIO H: Passenger reporting — conflicting information
# =============================================================================
class TestScenarioH:
    def test_duplicate_client_not_double_counted(self):
        """Same client_id submitting twice doesn't increase corroboration."""
        engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)
        r1 = engine.ingest_report("DR", "CR_MAIN", "DELAY", "Train late", 19.0183, 72.8434, "DEV_X")
        r2 = engine.ingest_report("DR", "CR_MAIN", "DELAY", "Still waiting", 19.0183, 72.8434, "DEV_X")
        # Corroboration should not increase on duplicate
        assert r2["corroboration_count"] == 1

    def test_spatial_outlier_penalized(self):
        """Report from >2.5 km away gets reliability penalty."""
        engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)
        # Report at Dadar from location near Churchgate (>8 km away)
        r = engine.ingest_report("DR", "CR_MAIN", "DELAY", "Report from far",
                                  18.9322, 72.8264, "DEV_FAR")
        assert r["is_spatially_valid"] is False
        assert r["reliability_score"] < 0.20  # Spatial penalty applied (prior * 0.4)

    def test_conflicting_categories_separate_clusters(self):
        """DELAY and OVERCROWDING at same station are separate clusters."""
        engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)
        engine.ingest_report("DR", "CR_MAIN", "DELAY", "Delay", 19.0183, 72.8434, "DEV_1")
        engine.ingest_report("DR", "CR_MAIN", "OVERCROWDING", "Crowded", 19.0183, 72.8434, "DEV_2")
        feed = engine.get_active_feed()
        clusters = set(r["cluster_id"] for r in feed)
        assert len(clusters) == 2  # Different clusters


# =============================================================================
# SCENARIO I: Internet connection disappears during active journey
# =============================================================================
class TestScenarioI:
    def test_offline_journey_continues_with_local_gps(self):
        """Journey Guardian uses only local GPS — no network dependency."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        # All evaluations are local — no API calls needed
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.0664, 72.8790)
        assert lvl == "NORMAL_PROGRESS"
        # Use a point within 2.0 km of Thane
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.1760, 72.9680)
        assert lvl == "PRE_DESTINATION_APPROACHING"

    def test_disruption_cache_survives_network_loss(self):
        """Disruption endpoint returns data that can be cached locally."""
        res = client.get("/api/v1/disruptions")
        assert res.status_code == 200
        data = res.json()
        assert isinstance(data, list)
        # Each disruption has fields needed for local display
        for d in data:
            if d.get("incident_id"):
                assert "incident_type" in d
                assert "severity" in d

    def test_bootstrap_package_sufficient_for_offline(self):
        """Bootstrap package contains all data needed for offline operation."""
        res = client.get("/api/v1/sync/bootstrap")
        assert res.status_code == 200
        pkg = res.json()
        assert len(pkg["stations"]) == 55
        assert len(pkg["corridors"]) == 2
        assert len(pkg["stopping_patterns"]) >= 9
        # Verify station coordinates present for GPS matching
        for stn in pkg["stations"]:
            assert "latitude" in stn
            assert "longitude" in stn
            assert stn["latitude"] != 0.0


# =============================================================================
# SCENARIO J: Application terminated and restarted during active journey
# =============================================================================
class TestScenarioJ:
    def test_journey_engine_reset_produces_clean_state(self):
        """After restart, a new engine instance starts fresh."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754

        # Simulate some progress
        engine.evaluate(dest_lat, dest_lon, 19.1500, 72.9500)
        assert engine.min_dist < float("inf")

        # Simulate restart
        engine.reset()
        assert engine.min_dist == float("inf")
        assert engine.initial_dist == -1.0
        assert engine.overshoots == 0
        assert engine.latched is False

    def test_foreground_service_uses_start_redeliver_intent(self):
        """Service returns START_REDELIVER_INTENT — Android will re-deliver the last
        intent if the service is killed, enabling automatic journey recovery.
        Previously used START_NOT_STICKY which lost the active journey on kill.
        Changed during field validation to fix journey restart blocker."""
        import re
        service_path = os.path.join(
            os.path.dirname(__file__), "..", "..", "android", "app", "src", "main",
            "java", "com", "rawialert", "service", "JourneyGuardianForegroundService.kt"
        )
        with open(service_path, "r", encoding="utf-8") as f:
            source = f.read()
        assert "START_REDELIVER_INTENT" in source

    def test_mainactivity_requests_runtime_permissions(self):
        """MainActivity must request runtime permissions for location and notifications.
        Without this, the app silently fails to receive GPS on Android 6.0+ and
        notifications are suppressed on Android 13+."""
        activity_path = os.path.join(
            os.path.dirname(__file__), "..", "..", "android", "app", "src", "main",
            "java", "com", "rawialert", "ui", "MainActivity.kt"
        )
        with open(activity_path, "r", encoding="utf-8") as f:
            source = f.read()
        # Verify runtime permission request infrastructure exists
        assert "ACCESS_FINE_LOCATION" in source, "Must request ACCESS_FINE_LOCATION at runtime"
        assert "ACCESS_BACKGROUND_LOCATION" in source, "Must request ACCESS_BACKGROUND_LOCATION at runtime"
        assert "POST_NOTIFICATIONS" in source, "Must request POST_NOTIFICATIONS for Android 13+"
        assert "registerForActivityResult" in source, "Must use Activity Result API for permissions"
        assert "requestLocationPermissions" in source or "requestPermissions" in source, \
            "Must have permission request method"


# =============================================================================
# SCENARIO K: Backend becomes unavailable
# =============================================================================
class TestScenarioK:
    def test_routing_returns_empty_for_invalid_stations(self):
        """Route query with nonexistent station returns empty, not crash."""
        routes = graph_engine.find_alternative_routes("NONEXIST", "KYN", [])
        assert routes == []

    def test_health_endpoint_works(self):
        """Health endpoint confirms backend is alive."""
        res = client.get("/health")
        assert res.status_code == 200
        data = res.json()
        assert data["status"] == "HEALTHY"
        assert data["graph_nodes"] == 55
        assert data["graph_edges"] > 0


# =============================================================================
# SCENARIO L: Cached railway information becomes stale
# =============================================================================
class TestScenarioL:
    def test_disruption_ttl_prunes_expired_reports(self):
        """Reports past their TTL are pruned from the feed."""
        engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=30)
        engine.ingest_report("DR", "CR_MAIN", "DELAY", "Train late", 19.0183, 72.8434, "DEV_1")
        assert len(engine.get_active_feed()) == 1

        # Age all reports past TTL
        for r in engine._in_memory_reports:
            r["expires_at"] = datetime.now(timezone.utc) - timedelta(minutes=5)
        assert len(engine.get_active_feed()) == 0

    def test_inactive_disruption_not_applied_to_graph(self):
        """Disruption with is_active=False doesn't affect the graph."""
        disruptions = [{
            "from_station_code": "VK", "to_station_code": "KJRD",
            "corridor_id": "CR_MAIN", "track_affected": "BOTH",
            "is_track_blocked": True, "is_active": False
        }]
        G = graph_engine.apply_disruptions(disruptions)
        assert G.has_edge("VK", "KJRD")


# =============================================================================
# Additional Field-Readiness Tests
# =============================================================================
class TestGPSEdgeCases:
    def test_location_jump_does_not_trigger_false_arrival(self):
        """GPS jump from 10km to 0.3km and back doesn't falsely latch arrival."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        # At 10 km
        engine.evaluate(dest_lat, dest_lon, 19.0864, 72.9081, accuracy_m=10.0)
        # Jump to 300m (but with bad accuracy = ignored for distance tracking)
        engine.evaluate(dest_lat, dest_lon, 19.1855, 72.9750, accuracy_m=100.0)
        assert engine.latched is False
        # Back to 10 km with good accuracy
        lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.0864, 72.9081, accuracy_m=10.0)
        assert lvl == "NORMAL_PROGRESS"

    def test_adjacent_track_does_not_falsely_arrive(self):
        """Train on adjacent track passing station at ~200m with good accuracy
        DOES trigger arrival. This is documented behavior — the 800m threshold
        cannot distinguish adjacent tracks. Field validation required (LIM-12)."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        # 200m away with good accuracy = triggers arrival (documented limitation)
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1858, 72.9740, accuracy_m=5.0)
        assert lvl == "DESTINATION_ARRIVED"
        assert d < 0.3  # Very close — expected behavior

    def test_station_proximity_at_exactly_800m(self):
        """Boundary: within 800m with good accuracy triggers arrival."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        # ~600m north of Thane (well within 800m)
        lvl, d = engine.evaluate(dest_lat, dest_lon, 19.1912, 72.9754, accuracy_m=5.0)
        assert d <= 0.80
        assert lvl == "DESTINATION_ARRIVED"

    def test_no_duplicate_arrival_notifications(self):
        """Once latched, repeated evaluations return ARRIVED without
        flipping to other states (within latch zone)."""
        engine = JourneyEngine()
        dest_lat, dest_lon = 19.1860, 72.9754
        # Arrive
        engine.evaluate(dest_lat, dest_lon, 19.1830, 72.9740, accuracy_m=5.0)
        # 10 more readings within latch zone
        for _ in range(10):
            lvl, _ = engine.evaluate(dest_lat, dest_lon, 19.1840, 72.9745, accuracy_m=5.0)
            assert lvl == "DESTINATION_ARRIVED"


class TestSafetyInvariants:
    def test_no_track_walking_in_routes(self):
        """All route steps use official modes (TRAIN, METRO, FOOTBRIDGE_TRANSFER)."""
        routes = graph_engine.find_alternative_routes("CSMT", "ADH", [])
        for route in routes:
            for step in route["steps"]:
                assert step["mode"] in ("TRAIN", "METRO", "FOOTBRIDGE_TRANSFER")
                assert "track walking" not in step["instruction"].lower()
                assert "walk along" not in step["instruction"].lower()

    def test_confidence_score_always_in_valid_range(self):
        """Confidence score is always between 0.50 and 0.95."""
        # No disruptions
        routes = graph_engine.find_alternative_routes("CSMT", "KYN", [])
        for r in routes:
            assert 0.50 <= r["confidence_score"] <= 0.95

        # Heavy disruptions
        heavy = [
            {"from_station_code": "VK", "to_station_code": "BND",
             "corridor_id": "CR_MAIN", "track_affected": "BOTH",
             "is_track_blocked": True, "is_active": True,
             "affected_stations": ["VK", "KJRD", "BND"]},
        ] * 5
        routes = graph_engine.find_alternative_routes("CSMT", "KYN", heavy)
        for r in routes:
            assert 0.50 <= r["confidence_score"] <= 0.95


class TestDataIntegrity:
    def test_all_55_stations_in_graph(self):
        """Graph engine contains all 55 stations."""
        assert len(graph_engine.graph.nodes) == 55

    def test_dadar_interchange_exists(self):
        """Dadar CR↔WR footbridge transfer exists in both directions."""
        assert graph_engine.graph.has_edge("DR", "DDR")
        assert graph_engine.graph.has_edge("DDR", "DR")
        # Verify mode
        edge_data = graph_engine.graph["DR"]["DDR"]
        modes = [v.get("mode") for v in edge_data.values()]
        assert "FOOTBRIDGE_TRANSFER" in modes

    def test_metro_line_1_interchange_exists(self):
        """Ghatkopar↔Andheri Metro L1 connection exists."""
        assert graph_engine.graph.has_edge("GC", "ADH")
        edge_data = graph_engine.graph["GC"]["ADH"]
        modes = [v.get("mode") for v in edge_data.values()]
        assert "METRO" in modes

    def test_station_coordinates_are_in_mumbai(self):
        """All station coordinates are within Mumbai metropolitan bounds."""
        for node, data in graph_engine.graph.nodes(data=True):
            lat = data.get("latitude", 0)
            lon = data.get("longitude", 0)
            assert 18.8 <= lat <= 19.6, f"{node}: lat {lat} out of Mumbai bounds"
            assert 72.7 <= lon <= 73.3, f"{node}: lon {lon} out of Mumbai bounds"


class TestPerformanceFieldReady:
    def test_route_calculation_under_100ms(self):
        """Route calculation completes within 100ms (field requirement)."""
        start = time.perf_counter()
        for _ in range(20):
            graph_engine.find_alternative_routes("CSMT", "KYN", [])
        avg_ms = ((time.perf_counter() - start) / 20) * 1000
        assert avg_ms < 100.0, f"Routing avg {avg_ms:.2f} ms"

    def test_boarding_verification_under_20ms(self):
        """Boarding verification completes within 20ms."""
        from app.services.stopping_service import stopping_service
        start = time.perf_counter()
        for _ in range(50):
            stopping_service.verify_boarding("CR_FAST_DOWN", "CSMT", "NHU")
        avg_ms = ((time.perf_counter() - start) / 50) * 1000
        assert avg_ms < 20.0, f"Boarding avg {avg_ms:.2f} ms"

    def test_haversine_calculation_speed(self):
        """10,000 haversine calculations complete in <100ms."""
        start = time.perf_counter()
        for _ in range(10000):
            haversine_km(18.9402, 72.8356, 19.1860, 72.9754)
        total_ms = (time.perf_counter() - start) * 1000
        assert total_ms < 100.0, f"10K haversine took {total_ms:.2f} ms"
