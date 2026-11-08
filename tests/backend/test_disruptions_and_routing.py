import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_list_disruptions_nominal():
    response = client.get("/api/v1/disruptions")
    assert response.status_code == 200
    assert isinstance(response.json(), list)

def test_alternative_route_calculation():
    """
    Module 3 Test:
    Calculate alternative route between Ghatkopar (CR) and Andheri (WR).
    Should recognize Mumbai Metro Line 1 as an intermodal direct route!
    """
    response = client.post("/api/v1/routes/alternatives", json={
        "origin_code": "GC",
        "destination_code": "ADH"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["origin_code"] == "GC"
    assert data["destination_code"] == "ADH"
    assert len(data["recommended_routes"]) > 0
    # Check that Metro Line 1 step is included
    first_route = data["recommended_routes"][0]
    modes = [s["mode"] for s in first_route["steps"]]
    assert "METRO" in modes

def test_dadar_footbridge_transfer():
    """
    Module 3 Test:
    Transfer from Central Dadar (DR) to Western Dadar (DDR) via footbridge.
    """
    response = client.post("/api/v1/routes/alternatives", json={
        "origin_code": "DR",
        "destination_code": "DDR"
    })
    assert response.status_code == 200
    data = response.json()
    assert len(data["recommended_routes"]) > 0
    modes = [s["mode"] for s in data["recommended_routes"][0]["steps"]]
    assert "FOOTBRIDGE_TRANSFER" in modes

def test_safety_never_suggests_track_walking():
    """
    Module 3 Critical Safety Requirement:
    System must never output instructions suggesting walking along tracks.
    """
    response = client.post("/api/v1/routes/alternatives", json={
        "origin_code": "CSMT",
        "destination_code": "TNA"
    })
    assert response.status_code == 200
    data = response.json()
    for route in data["recommended_routes"]:
        for step in route["steps"]:
            instr = step["instruction"].lower()
            assert "track walking" not in instr
            assert "walk along track" not in instr
            assert "cross track" not in instr
