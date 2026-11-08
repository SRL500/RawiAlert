#!/usr/bin/env python3
"""
Interactive Simulation Demonstration:
October 26, 2026 Kanjurmarg-Bhandup Relay Room Fire & Thane OHE Failure Case Study.
Demonstrates disruption propagation, bunching effects, and graph-based rerouting.
"""
import sys
import os

# Add backend to path
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "backend")))

from app.services.simulation_service import simulation_engine
from app.services.graph_service import graph_engine
from app.services.stopping_service import stopping_service

def main():
    print("=" * 80)
    print("RAWIALERT - MUMBAI LOCAL RAILWAY SIMULATION ENGINE")
    print("Case Study: Oct 26, 2026 Kanjurmarg-Bhandup Relay Fire & Thane OHE Breakdown")
    print("=" * 80)

    # 1. Available Scenarios
    scenarios = simulation_engine.get_available_scenarios()
    print(f"\n[+] Loaded {len(scenarios)} historical/simulation scenario(s).")
    scen = scenarios[0]
    print(f"    Scenario ID: {scen['scenario_id']}")
    print(f"    Title: {scen['name']}")
    print(f"    Corridor: {scen['corridor_id']} | Severity: {scen['severity']}")

    # 2. Inject Disruptions
    print("\n[*] INJECTING TECHNICAL FAILURES INTO RAILWAY TOPOLOGY GRAPH...")
    sim_result = simulation_engine.run_scenario(scen['scenario_id'])
    print(f"    Status: {sim_result['status']}")
    print("    Active Incidents Injected:")
    for inc in sim_result["active_incidents"]:
        track_status = "BLOCKED" if inc['is_track_blocked'] else f"Speed restricted to {inc['speed_restriction_kmh']} km/h"
        print(f"      - [{inc['track_affected']} TRACK] {inc['from_station_code']} <-> {inc['to_station_code']}: {inc['incident_type']} ({track_status}, +{inc['estimated_delay_min']}m delay)")

    print("\n[*] CASCADING NETWORK PROPAGATION:")
    for effect in sim_result.get("cascading_effects", []):
        print(f"      - {effect['zone']}: {effect['impact']}")

    # 3. Smart Boarding Evaluation under Disruption
    print("\n[*] MODULE 1: PASSENGER BOARDING TEST AT CSMT:")
    test_fast = stopping_service.verify_boarding("CR_FAST_DOWN", "CSMT", "KJRD")
    print(f"    Passenger boards CR Fast at CSMT for Kanjurmarg (KJRD):")
    print(f"    Warning Flag: {test_fast['warning_flag']}")
    print(f"    Alert: {test_fast['warning_message']}")

    # 4. Graph Alternative Rerouting
    print("\n[*] MODULE 3: GRAPH-BASED ALTERNATIVE REROUTING (Kurla -> Thane):")
    alt_routes = graph_engine.find_alternative_routes("CLA", "TNA", sim_result["active_incidents"])
    for i, r in enumerate(alt_routes):
        print(f"\n    Option {i+1}: {r['title']} (Est. {r['total_travel_time_min']} mins, Risk: {r['risk_level']})")
        for step in r["steps"]:
            print(f"      Step {step['step_sequence']}: [{step['mode']}] {step['instruction']}")

    print("\n" + "=" * 80)
    print("Simulation Demo Completed Successfully.")
    print("=" * 80)

if __name__ == "__main__":
    main()
