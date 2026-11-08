from fastapi import APIRouter, HTTPException
from typing import List
from app.schemas.disruption import SimulationRunRequest, SimulationResultResponse
from app.services.simulation_service import simulation_engine

router = APIRouter(prefix="/simulation", tags=["Railway Network Simulation"])

@router.get("/scenarios", response_model=List[dict])
def list_simulation_scenarios():
    return simulation_engine.get_available_scenarios()

@router.post("/scenarios/run", response_model=SimulationResultResponse)
def run_simulation_scenario(request: SimulationRunRequest):
    """
    Executes a disruption simulation scenario, such as the October 26, 2026 Kanjurmarg-Bhandup
    Relay Room Fire & Thane OHE Failure case study.
    Demonstrates disruption propagation and enables dynamic alternative route calculations.
    """
    try:
        res = simulation_engine.run_scenario(request.scenario_id)
        return res
    except ValueError as e:
        raise HTTPException(status_code=404, detail=str(e))

@router.post("/reset", response_model=dict)
def reset_simulation():
    return simulation_engine.reset_simulation()
