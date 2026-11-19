"""
Milestone 8: Extended API Security Tests
Tests rate limiting (429), attestation headers, input validation, and source_category.
"""
import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from datetime import datetime, timezone
from app.main import app

client = TestClient(app)


class TestRateLimiting:
    """Verify IP-based sliding window rate limiting on passenger reports."""

    def test_rate_limit_returns_429_on_excess(self):
        """Submit >30 reports within 60s from same IP to trigger 429."""
        # Clear any existing rate limit state
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "DR",
            "corridor_id": "CR_MAIN",
            "incident_category": "DELAY",
            "user_description": "Rate limit test report with enough characters"
        }

        # Submit 30 valid reports (should all succeed)
        for i in range(30):
            payload["client_id"] = f"rate_device_{i}"
            resp = client.post("/api/v1/passenger-reports", json=payload)
            assert resp.status_code in (200, 201), \
                f"Report {i+1} should succeed, got {resp.status_code}: {resp.text}"

        # 31st request should be rate-limited
        payload["client_id"] = "rate_device_overflow"
        resp = client.post("/api/v1/passenger-reports", json=payload)
        assert resp.status_code == 429, \
            f"Expected 429 rate limit, got {resp.status_code}: {resp.text}"
        assert "Rate limit exceeded" in resp.json()["detail"]

        # Cleanup
        _RATE_LIMIT_STORE.clear()


class TestAttestationValidation:
    """Verify X-App-Attestation-Token header processing."""

    def test_valid_attestation_token_marks_report_attested(self):
        """Reports with valid attestation prefix should be marked as attested."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "CSMT",
            "corridor_id": "CR_MAIN",
            "incident_category": "OVERCROWDING",
            "user_description": "Heavy crowd on platform 3 during evening rush",
            "client_id": "attested_device_001"
        }
        resp = client.post(
            "/api/v1/passenger-reports",
            json=payload,
            headers={"X-App-Attestation-Token": "sanketra-saathi-app-v1-abc123xyz"}
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["is_attested"] is True

    def test_invalid_attestation_token_not_attested(self):
        """Reports with wrong attestation prefix should NOT be attested."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "CSMT",
            "corridor_id": "CR_MAIN",
            "incident_category": "DELAY",
            "user_description": "Train delayed by 10 minutes on slow line",
            "client_id": "unattested_device_002"
        }
        resp = client.post(
            "/api/v1/passenger-reports",
            json=payload,
            headers={"X-App-Attestation-Token": "wrong-prefix-token"}
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["is_attested"] is False

    def test_no_attestation_header_not_attested(self):
        """Reports without attestation header should NOT be attested."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "TNA",
            "corridor_id": "CR_MAIN",
            "incident_category": "OVERCROWDING",
            "user_description": "Platform crowded beyond capacity at Thane",
            "client_id": "bare_device_003"
        }
        resp = client.post("/api/v1/passenger-reports", json=payload)
        assert resp.status_code == 200
        data = resp.json()
        assert data["is_attested"] is False


class TestInputValidation:
    """Verify input validation on passenger report submissions."""

    def test_invalid_station_code_rejected(self):
        """Unknown station codes should be rejected with 400."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "INVALID_XYZ",
            "corridor_id": "CR_MAIN",
            "incident_category": "DELAY",
            "user_description": "This should fail on station validation",
            "client_id": "val_device_001"
        }
        resp = client.post("/api/v1/passenger-reports", json=payload)
        assert resp.status_code == 400
        assert "invalid" in resp.json()["detail"].lower()

    def test_invalid_category_rejected(self):
        """Invalid incident categories should be rejected with 400."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "DR",
            "corridor_id": "CR_MAIN",
            "incident_category": "FAKE_CATEGORY",
            "user_description": "This should fail on category validation",
            "client_id": "val_device_002"
        }
        resp = client.post("/api/v1/passenger-reports", json=payload)
        assert resp.status_code == 400
        assert "Invalid incident category" in resp.json()["detail"]

    def test_short_description_rejected(self):
        """Descriptions shorter than min_length should be rejected."""
        from app.api.v1.reports import _RATE_LIMIT_STORE
        _RATE_LIMIT_STORE.clear()

        payload = {
            "station_code": "DR",
            "corridor_id": "CR_MAIN",
            "incident_category": "DELAY",
            "user_description": "ab",  # Too short (min_length=5)
            "client_id": "val_device_003"
        }
        resp = client.post("/api/v1/passenger-reports", json=payload)
        assert resp.status_code == 422  # Pydantic validation error


class TestSourceCategoryField:
    """Verify that disruption responses include the source_category field."""

    def test_simulation_disruptions_have_source_category(self):
        """After running a simulation, disruptions should have source_category."""
        # Run simulation
        resp = client.post(
            "/api/v1/simulation/scenarios/run",
            json={"scenario_id": "HIST_2026_10_26_KANJURMARG_BHANDUP"}
        )
        assert resp.status_code == 200

        # Fetch disruptions
        resp = client.get("/api/v1/disruptions")
        assert resp.status_code == 200
        disruptions = resp.json()

        for d in disruptions:
            assert "source_category" in d, \
                f"Disruption {d.get('incident_id')} missing source_category field"
            assert d["source_category"] in (
                "OFFICIAL", "VERIFIED_FEED", "PASSENGER_REPORT", "HISTORICAL_SIMULATION"
            ), f"Invalid source_category: {d['source_category']}"

        # Reset simulation
        client.post("/api/v1/simulation/reset")

    def test_baseline_disruption_has_official_source(self):
        """Static baseline disruptions should have OFFICIAL source_category."""
        from app.api.v1.disruptions import STATIC_BASELINE_DISRUPTIONS
        for d in STATIC_BASELINE_DISRUPTIONS:
            assert d.get("source_category") == "OFFICIAL", \
                f"Baseline disruption {d.get('incident_id')} should be OFFICIAL"



class TestDynamicConfidenceScore:
    """Verify dynamic confidence scoring replaces hardcoded 0.92 (LIM-13 resolution)."""

    def test_confidence_no_disruptions_no_transfers(self):
        """Direct route with no disruptions should have high confidence (0.95)."""
        from app.services.graph_service import graph_engine
        score = graph_engine._calculate_route_confidence(transfer_count=0, disrupted_edges_count=0)
        assert score == 0.95, f"Expected 0.95 for clean direct route, got {score}"

    def test_confidence_decreases_with_transfers(self):
        """Each transfer should reduce confidence by 0.05."""
        from app.services.graph_service import graph_engine
        score_1 = graph_engine._calculate_route_confidence(transfer_count=1, disrupted_edges_count=0)
        score_2 = graph_engine._calculate_route_confidence(transfer_count=2, disrupted_edges_count=0)
        assert score_1 == 0.90, f"Expected 0.90 with 1 transfer, got {score_1}"
        assert score_2 == 0.85, f"Expected 0.85 with 2 transfers, got {score_2}"

    def test_confidence_decreases_with_disrupted_edges(self):
        """Each disrupted edge should reduce confidence by 0.03."""
        from app.services.graph_service import graph_engine
        score = graph_engine._calculate_route_confidence(transfer_count=0, disrupted_edges_count=3)
        assert score == 0.86, f"Expected 0.86 with 3 disrupted edges, got {score}"

    def test_confidence_floor_at_050(self):
        """Confidence should never go below 0.50 regardless of penalties."""
        from app.services.graph_service import graph_engine
        score = graph_engine._calculate_route_confidence(transfer_count=10, disrupted_edges_count=10)
        assert score == 0.50, f"Expected 0.50 floor, got {score}"

    def test_alternative_route_has_dynamic_confidence(self):
        """Alternative route API should return non-hardcoded confidence scores."""
        resp = client.post("/api/v1/routes/alternatives", json={
            "origin_code": "GC",
            "destination_code": "ADH",
            "disrupted_stations": []
        })
        assert resp.status_code == 200
        data = resp.json()
        if data.get("alternative_routes"):
            for route in data["alternative_routes"]:
                score = route.get("confidence_score")
                assert score is not None, "Route missing confidence_score"
                assert 0.50 <= score <= 0.95, f"Confidence {score} outside valid range [0.50, 0.95]"
