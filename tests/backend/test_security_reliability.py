import pytest
import sys
import os
from datetime import datetime, timezone, timedelta

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app
from app.services.corroboration_service import PassengerCorroborationEngine

client = TestClient(app)

def test_security_sql_injection_payload_sanitization():
    """
    Security Test:
    Attempt SQL injection strings in station search, path parameters, and verification.
    System must not crash, throw unhandled 500 errors, or leak stack traces.
    """
    malicious_inputs = [
        "' OR 1=1 --",
        "'; DROP TABLE stations; --",
        "CSMT' UNION SELECT * FROM stations --",
        "../../etc/passwd",
        "<script>alert('xss')</script>"
    ]
    for payload in malicious_inputs:
        # 1. Search endpoint
        res = client.get(f"/api/v1/stations?q={payload}")
        assert res.status_code == 200
        assert isinstance(res.json(), list)

        # 2. Path parameter
        res2 = client.get(f"/api/v1/stations/{payload}")
        assert res2.status_code in (404, 400)
        assert "Internal Server Error" not in res2.text

        # 3. Verify boarding body
        res3 = client.post("/api/v1/services/verify-boarding", json={
            "service_code": payload,
            "origin_code": payload,
            "destination_code": payload
        })
        assert res3.status_code == 200
        assert res3.json()["is_valid_journey"] is False

def test_security_input_fuzzing_extreme_strings():
    """
    Reliability Test:
    Pass extremely long string payload (10,000 chars) to prevent buffer overflows or DoS.
    """
    long_str = "A" * 10000
    res = client.get(f"/api/v1/stations?q={long_str}")
    assert res.status_code == 200
    assert len(res.json()) == 0

def test_privacy_zero_persistent_live_location_in_routing():
    """
    Privacy Audit:
    Verify that the alternative route endpoint requires only station codes,
    and accepts NO continuous live user GPS tracking coordinates.
    """
    schema = app.openapi()["paths"]["/api/v1/routes/alternatives"]["post"]
    req_body_ref = schema["requestBody"]["content"]["application/json"]["schema"]["$ref"]
    component_name = req_body_ref.split("/")[-1]
    props = app.openapi()["components"]["schemas"][component_name]["properties"]

    assert "origin_code" in props
    assert "destination_code" in props
    # Verify no continuous location tracking properties exist
    assert "user_current_latitude" not in props
    assert "user_current_longitude" not in props
    assert "user_live_trail" not in props

def test_anti_spoofing_spatial_outlier_detection():
    """
    Anti-Abuse Test:
    Commuter submits report for Kalyan (KYN) but GPS coordinates are at Churchgate (~50 km away).
    System must mark report as spatially invalid and penalize reliability score.
    """
    res = client.post("/api/v1/passenger-reports", json={
        "station_code": "KYN",
        "corridor_id": "CR_MAIN",
        "incident_category": "OVERCROWDING",
        "user_description": "Massive crowd on platform 1",
        "user_latitude": 18.9322, # Churchgate GPS! (~50 km away)
        "user_longitude": 72.8264,
        "client_id": "SPOOFER_DEVICE_01"
    })
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "PENDING"
    # Even if repeated, spatially invalid reports can never corroborate the incident
    assert data["reliability_score"] < 0.35

def test_anti_spam_device_deduplication_prevention():
    """
    Anti-Spam Test:
    Single device attempts to flood 10 identical reports in rapid succession.
    The corroboration count must NOT increment beyond 1 for that single device.
    """
    engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)
    device_id = "SPAMMER_BOT_99"

    for i in range(10):
        report = engine.ingest_report(
            station_code="TNA",
            corridor_id="CR_MAIN",
            incident_category="DELAY",
            user_description=f"Train is late attempt {i}",
            user_latitude=19.1860,
            user_longitude=72.9754,
            client_id=device_id
        )

    # Corroboration count must remain 1 because all submissions came from the same device!
    assert report["corroboration_count"] == 1
    assert report["status"] == "PENDING"

def test_multi_device_legitimate_bayesian_corroboration():
    """
    Corroboration Reliability Test:
    3 distinct independent devices report the same incident at Thane within spatial threshold.
    Status must transition from PENDING to CORROBORATED and Bayesian score must exceed 0.70.
    """
    engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=60)

    # Device 1
    r1 = engine.ingest_report("TNA", "CR_MAIN", "TRACK_HAZARD", "OHE wire issue", 19.1862, 72.9755, "DEVICE_A")
    assert r1["status"] == "PENDING"
    assert r1["corroboration_count"] == 1

    # Device 2
    r2 = engine.ingest_report("TNA", "CR_MAIN", "TRACK_HAZARD", "Sparking on wire", 19.1865, 72.9750, "DEVICE_B")
    assert r2["status"] == "PENDING"
    assert r2["corroboration_count"] == 2

    # Device 3
    r3 = engine.ingest_report("TNA", "CR_MAIN", "TRACK_HAZARD", "Trains stopped at TNA", 19.1859, 72.9752, "DEVICE_C")
    assert r3["status"] == "CORROBORATED"
    assert r3["corroboration_count"] == 3
    assert r3["reliability_score"] >= 0.70

def test_crowdsource_ttl_expiry_and_pruning():
    """
    Reliability & Data Freshness Test:
    Expired reports past TTL window are automatically purged from active feed.
    """
    engine = PassengerCorroborationEngine(corroboration_threshold=3, ttl_minutes=30)
    # Inject report
    r = engine.ingest_report("DR", "CR_MAIN", "DELAY", "Delay at Dadar", 19.0183, 72.8434, "DEVICE_X")
    assert len(engine.get_active_feed()) == 1

    # Manually age the report past TTL
    engine._in_memory_reports[0]["expires_at"] = datetime.now(timezone.utc) - timedelta(minutes=5)

    # Active feed should prune expired report
    active = engine.get_active_feed()
    assert len(active) == 0
