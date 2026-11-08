import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_list_stations():
    response = client.get("/api/v1/stations")
    assert response.status_code == 200
    stations = response.json()
    assert len(stations) >= 50
    codes = {s["station_code"] for s in stations}
    assert "CSMT" in codes
    assert "DR" in codes
    assert "KYN" in codes
    assert "CCG" in codes
    assert "VR" in codes

def test_filter_stations_by_corridor():
    response = client.get("/api/v1/stations?corridor_id=WR_MAIN")
    assert response.status_code == 200
    stations = response.json()
    assert len(stations) >= 28
    codes = {s["station_code"] for s in stations}
    assert "CCG" in codes
    assert "ADH" in codes
    assert "VR" in codes
    assert "CSMT" not in codes

def test_search_stations_multilingual():
    # Search in English
    res_en = client.get("/api/v1/stations?q=kurla")
    assert res_en.status_code == 200
    assert any(s["station_code"] == "CLA" for s in res_en.json())

    # Search in Marathi: कुर्ला
    res_mr = client.get("/api/v1/stations?q=कुर्ला")
    assert res_mr.status_code == 200
    assert any(s["station_code"] == "CLA" for s in res_mr.json())

def test_offline_bootstrap_package():
    """
    Module 2 Test:
    Ensures bootstrap package contains all necessary data for Android Room DB.
    """
    response = client.get("/api/v1/sync/bootstrap")
    assert response.status_code == 200
    data = response.json()
    assert "stations" in data
    assert "corridors" in data
    assert "stopping_patterns" in data
    assert data["total_stations"] >= 50
    assert data["total_corridors"] >= 2
