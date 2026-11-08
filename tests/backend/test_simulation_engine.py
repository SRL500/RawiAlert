import pytest
import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "backend")))

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_simulation_kanjurmarg_bhandup_scenario():
    """
    Simulation Test:
    Historical Case Study (October 26, 2026 Kanjurmarg-Bhandup Relay Room Fire & Thane OHE Failure).
    Verifies that running the scenario injects the signal failure and OHE breakdown incidents.
    """
    # 1. Check scenarios list
    scen_res = client.get("/api/v1/simulation/scenarios")
    assert scen_res.status_code == 200
    scenarios = scen_res.json()
    assert len(scenarios) > 0
    hist_id = scenarios[0]["scenario_id"]
    assert "KANJURMARG" in hist_id

    # 2. Run simulation scenario
    run_res = client.post("/api/v1/simulation/scenarios/run", json={
        "scenario_id": hist_id
    })
    assert run_res.status_code == 200
    sim_data = run_res.json()
    assert sim_data["status"] == "SIMULATION_ACTIVE"
    assert len(sim_data["active_incidents"]) >= 2
    assert any("RELAY_ROOM" in inc["incident_type"] for inc in sim_data["active_incidents"])
    assert any("OHE" in inc["incident_type"] for inc in sim_data["active_incidents"])
    assert len(sim_data["verified_facts"]) >= 2
    assert len(sim_data["simulated_assumptions"]) >= 2
    assert any("relay room" in f.lower() for f in sim_data["verified_facts"])
    assert any("synthetic" in a.lower() or "parametrically" in a.lower() for a in sim_data["simulated_assumptions"])

    # 3. Check disruptions endpoint now lists these active incidents
    dis_res = client.get("/api/v1/disruptions")
    assert dis_res.status_code == 200
    active_disruptions = dis_res.json()
    assert len(active_disruptions) >= 2
    inc_types = [d["incident_type"] for d in active_disruptions]
    assert "RELAY_ROOM_FIRE_SIGNAL_FAILURE" in inc_types

    # 4. Check alternative route recalculation adapts to the simulated failure
    alt_res = client.post("/api/v1/routes/alternatives", json={
        "origin_code": "CLA",
        "destination_code": "TNA"
    })
    assert alt_res.status_code == 200
    alt_data = alt_res.json()
    assert alt_data["active_disruptions_detected"] >= 2
    assert alt_data["direct_route_impacted"] is True

    # 5. Reset simulation
    reset_res = client.post("/api/v1/simulation/reset")
    assert reset_res.status_code == 200
    assert reset_res.json()["status"] == "RESET"
