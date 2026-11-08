import pytest
import sys
import os

# Add backend to path
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_smart_boarding_fast_train_skips_destination_warning():
    """
    Module 1 Test:
    Central Railway Fast local (CR_FAST_DOWN) from CSMT to Nahur (NHU) should produce
    an explicit warning that Nahur is skipped.
    """
    response = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "CSMT",
        "destination_code": "NHU"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["is_valid_journey"] is True
    assert data["stops_at_destination"] is False
    assert data["warning_flag"] is True
    assert "DO NOT BOARD" in data["warning_message"]
    assert "NHU" in [s["station_code"] for s in data["intermediate_stops"]]
    # Verify Nahur is marked as NOT stopping
    nahur_stop = next(s for s in data["intermediate_stops"] if s["station_code"] == "NHU")
    assert nahur_stop["is_stopping"] is False

def test_smart_boarding_slow_train_stops_at_destination():
    """
    Module 1 Test:
    Central Railway Slow local (CR_SLOW_DOWN) from CSMT to Nahur (NHU) should halt at Nahur.
    """
    response = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_SLOW_DOWN",
        "origin_code": "CSMT",
        "destination_code": "NHU"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["is_valid_journey"] is True
    assert data["stops_at_destination"] is True
    assert data["warning_flag"] is False
    assert data["warning_message"] is None

def test_smart_boarding_kanjurmarg_fast_skip():
    """
    Module 1 Test:
    Kanjurmarg (KJRD) is skipped by CR Fast.
    """
    response = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "DR",
        "destination_code": "KJRD"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["stops_at_destination"] is False
    assert data["warning_flag"] is True

def test_smart_boarding_reverse_direction_invalid():
    """
    Module 1 Test:
    A Down train cannot travel from Thane to CSMT (Up direction).
    """
    response = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "TNA",
        "destination_code": "CSMT"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["is_valid_journey"] is False
    assert data["warning_flag"] is True
    assert "opposite direction" in data["warning_message"].lower()
