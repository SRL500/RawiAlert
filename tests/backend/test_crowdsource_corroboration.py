import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_passenger_report_ingestion_and_corroboration():
    """
    Module 4 Test:
    When a single report is submitted, status is PENDING and score is moderate (~0.35).
    When 3 reports are submitted for the same station and category, status is promoted to CORROBORATED.
    """
    # 1. First report
    r1 = client.post("/api/v1/passenger-reports", json={
        "station_code": "DR",
        "corridor_id": "CR_MAIN",
        "incident_category": "OVERCROWDING",
        "user_description": "Excessive crowd on platform 1 due to 15 min train delay.",
        "client_id": "COMMUTER_DEVICE_1"
    })
    assert r1.status_code == 200
    d1 = r1.json()
    assert d1["status"] == "PENDING"
    assert d1["corroboration_count"] == 1
    assert d1["reliability_score"] <= 0.5

    # 2. Second report
    r2 = client.post("/api/v1/passenger-reports", json={
        "station_code": "DR",
        "corridor_id": "CR_MAIN",
        "incident_category": "OVERCROWDING",
        "user_description": "Platform 1 packed, slow local running late.",
        "client_id": "COMMUTER_DEVICE_2"
    })
    assert r2.status_code == 200
    d2 = r2.json()
    assert d2["corroboration_count"] == 2

    # 3. Third report (Threshold reached!)
    r3 = client.post("/api/v1/passenger-reports", json={
        "station_code": "DR",
        "corridor_id": "CR_MAIN",
        "incident_category": "OVERCROWDING",
        "user_description": "No space to stand, huge crowd.",
        "client_id": "COMMUTER_DEVICE_3"
    })
    assert r3.status_code == 200
    d3 = r3.json()
    assert d3["status"] == "CORROBORATED"
    assert d3["corroboration_count"] == 3
    assert d3["reliability_score"] >= 0.85

    # Check feed
    feed_res = client.get("/api/v1/passenger-reports/feed")
    assert feed_res.status_code == 200
    feed = feed_res.json()
    assert feed["total_active_reports"] >= 3
    assert feed["corroborated_count"] >= 3
