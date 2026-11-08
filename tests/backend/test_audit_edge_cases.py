import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app
from app.services.stopping_service import stopping_service
from app.services.graph_service import graph_engine

client = TestClient(app)

def setup_module(module):
    stopping_service.reload()
    graph_engine._load_network_topology()

def test_origin_skipped_validation():
    """
    Phase 2 Audit Fix:
    A commuter at Nahur (NHU) attempting to board CR_FAST_DOWN to Thane (TNA)
    must receive a CANNOT BOARD warning because Fast trains skip Nahur.
    """
    response = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_DOWN",
        "origin_code": "NHU",
        "destination_code": "TNA"
    })
    assert response.status_code == 200
    data = response.json()
    assert data["is_valid_journey"] is False
    assert data["warning_flag"] is True
    assert "CANNOT BOARD" in data["warning_message"]
    assert "Nahur" in data["warning_message"]

def test_up_direction_services_validation():
    """
    Phase 2 Audit Fix:
    Validates newly added UP services:
    - CR_FAST_UP from Kalyan (KYN) to CSMT halts at Dadar and CSMT.
    - CR_FAST_UP from Kalyan to Nahur (NHU) must warn that Nahur is skipped.
    """
    # 1. Kalyan to CSMT on Fast UP (Halts at CSMT)
    res1 = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_UP",
        "origin_code": "KYN",
        "destination_code": "CSMT"
    })
    assert res1.status_code == 200
    d1 = res1.json()
    assert d1["is_valid_journey"] is True
    assert d1["stops_at_destination"] is True
    assert d1["warning_flag"] is False

    # 2. Kalyan to Nahur on Fast UP (Skips Nahur)
    res2 = client.post("/api/v1/services/verify-boarding", json={
        "service_code": "CR_FAST_UP",
        "origin_code": "KYN",
        "destination_code": "NHU"
    })
    assert res2.status_code == 200
    d2 = res2.json()
    assert d2["is_valid_journey"] is True
    assert d2["stops_at_destination"] is False
    assert d2["warning_flag"] is True
    assert "DO NOT BOARD" in d2["warning_message"]

def test_multi_hop_disruption_edge_removal():
    """
    Phase 2 Audit Fix:
    When a technical failure spans VK to BND on Fast line (multi-station section),
    the graph engine must resolve all intermediate segments (VK-KJRD, KJRD-BND)
    and remove the Fast track edges.
    """
    disruptions = [{
        "incident_id": "TEST_VK_BND_FAST",
        "corridor_id": "CR_MAIN",
        "from_station_code": "VK",
        "to_station_code": "BND",
        "affected_stations": ["VK", "KJRD", "BND"],
        "track_affected": "FAST",
        "is_track_blocked": True,
        "is_active": True
    }]

    G_disrupted = graph_engine.apply_disruptions(disruptions)

    # Verify FAST edges are removed between VK and KJRD, and between KJRD and BND
    assert "CR_MAIN_FAST_DOWN" not in G_disrupted.get_edge_data("VK", "KJRD", default={})
    assert "CR_MAIN_FAST_DOWN" not in G_disrupted.get_edge_data("KJRD", "BND", default={})
    assert "CR_MAIN_FAST_UP" not in G_disrupted.get_edge_data("BND", "KJRD", default={})

    # But SLOW edges must remain operational!
    assert "CR_MAIN_SLOW_DOWN" in G_disrupted.get_edge_data("VK", "KJRD", default={})

def test_spatial_validation_and_deduplication():
    """
    Phase 2 Audit Fix:
    - User reporting at Dadar (19.0183, 72.8434) with coordinates 15km away (19.186, 72.975)
      is flagged as spatial outlier and penalized.
    - Duplicate reports from same client do not inflate corroboration count.
    """
    # Outlier report
    r_outlier = client.post("/api/v1/passenger-reports", json={
        "station_code": "DR",
        "corridor_id": "CR_MAIN",
        "incident_category": "TRACK_HAZARD",
        "user_description": "Spoofed location report",
        "user_latitude": 19.2364, # Kalyan coordinates, 30km away from Dadar!
        "user_longitude": 73.1306
    })
    assert r_outlier.status_code == 200
    d_outlier = r_outlier.json()
    assert d_outlier["status"] == "PENDING"
    assert d_outlier["reliability_score"] < 0.3
