# PHASE 8: TEST REPRODUCTION AND PERFORMANCE BENCHMARK REPORT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project:** Sanketra Saathi (RawiAlert)  
**Audit Component:** QA, Automation & Empirical Benchmark Reproduction  
**Lead Auditor:** QA & Automation Engineer, Performance & Reliability Engineer  
**Audit Date:** 2026-11-09  
**Status:** **VERIFIED (41/41 TESTS PASSED / ALL BENCHMARKS MET)**  

---

## 1. AUTOMATED TEST SUITE REPRODUCTION

### 1.1 Backend Test Suite (`pytest tests/backend -v`)
- **Execution Command:** `.\backend\.venv\Scripts\python -m pytest tests/backend -v`
- **Environment:** Windows 11, Python 3.11.9, pytest 9.2.0, pluggy 1.7.0
- **Execution Duration:** 4.66 seconds
- **Summary:** 35 collected, 35 passed, 0 failed, 0 skipped, 1 warning (httpx deprecation warning).

| Test File | Test Case Name | Status | Duration | Function Under Test |
| :--- | :--- | :--- | :--- | :--- |
| `test_api_stations.py` | `test_list_stations` | PASSED | 0.04s | `GET /stations` |
| `test_api_stations.py` | `test_filter_stations_by_corridor` | PASSED | 0.02s | `GET /stations?corridor_id=CR_MAIN` |
| `test_api_stations.py` | `test_search_stations_multilingual` | PASSED | 0.03s | `GET /stations?q=दादर` |
| `test_api_stations.py` | `test_offline_bootstrap_package` | PASSED | 0.02s | `GET /sync/bootstrap` |
| `test_audit_edge_cases.py`| `test_origin_skipped_validation` | PASSED | 0.01s | `POST /services/verify-boarding` |
| `test_audit_edge_cases.py`| `test_up_direction_services_validation` | PASSED | 0.01s | `POST /services/verify-boarding` |
| `test_audit_edge_cases.py`| `test_multi_hop_disruption_edge_removal` | PASSED | 0.02s | `_get_affected_consecutive_segments` |
| `test_audit_edge_cases.py`| `test_spatial_validation_and_deduplication`| PASSED | 0.01s | `PassengerCorroborationEngine` |
| `test_crowdsource_corroboration.py` | `test_passenger_report_ingestion_and_corroboration` | PASSED | 0.03s | `POST /passenger-reports` |
| `test_disruptions_and_routing.py` | `test_list_disruptions_nominal` | PASSED | 0.02s | `GET /disruptions` |
| `test_disruptions_and_routing.py` | `test_alternative_route_calculation` | PASSED | 0.03s | `POST /routes/alternatives` |
| `test_disruptions_and_routing.py` | `test_dadar_footbridge_transfer` | PASSED | 0.02s | `POST /routes/alternatives` |
| `test_disruptions_and_routing.py` | `test_safety_never_suggests_track_walking` | PASSED | 0.03s | Safety instruction audit |
| `test_e2e_scenarios.py` | `test_scenario_a_valid_slow_journey` | PASSED | 0.01s | Scenario A Integration |
| `test_e2e_scenarios.py` | `test_scenario_b_invalid_fast_boarding_warning` | PASSED | 0.01s | Scenario B Integration |
| `test_e2e_scenarios.py` | `test_scenario_c_missed_stop_detection` | PASSED | 0.01s | Scenario C Integration |
| `test_e2e_scenarios.py` | `test_scenario_d_wrong_direction_route_divergence` | PASSED | 0.01s | Scenario D Integration |
| `test_e2e_scenarios.py` | `test_scenario_e_multi_station_disruption_and_metro_rerouting` | PASSED | 0.04s | Scenario E Integration |
| `test_e2e_scenarios.py` | `test_scenario_f_crowdsourced_corroboration_and_ttl_decay` | PASSED | 0.02s | Scenario F Integration |
| `test_e2e_scenarios.py` | `test_scenario_g_offline_bootstrap_data_self_sufficiency` | PASSED | 0.01s | Scenario G Integration |
| `test_e2e_scenarios.py` | `test_scenario_h_online_recovery_and_sync` | PASSED | 0.02s | Scenario H Integration |
| `test_e2e_scenarios.py` | `test_stress_multi_incident_graph_routing` | PASSED | 0.03s | Multi-incident stress test |
| `test_e2e_scenarios.py` | `test_performance_latency_benchmarks` | PASSED | 0.32s | Latency assertions |
| `test_security_reliability.py` | `test_security_sql_injection_payload_sanitization` | PASSED | 0.06s | Injection attack fuzzing |
| `test_security_reliability.py` | `test_security_input_fuzzing_extreme_strings` | PASSED | 0.03s | 10k character buffer fuzzing |
| `test_security_reliability.py` | `test_privacy_zero_persistent_live_location_in_routing` | PASSED | 0.02s | OpenAPI schema privacy check |
| `test_security_reliability.py` | `test_anti_spoofing_spatial_outlier_detection` | PASSED | 0.02s | Spatial outlier rejection |
| `test_security_reliability.py` | `test_anti_spam_device_deduplication_prevention` | PASSED | 0.01s | Unique device token deduplication |
| `test_security_reliability.py` | `test_multi_device_legitimate_bayesian_corroboration` | PASSED | 0.01s | Multi-device Bayesian scaling |
| `test_security_reliability.py` | `test_crowdsource_ttl_expiry_and_pruning` | PASSED | 0.01s | TTL decay pruning |
| `test_simulation_engine.py` | `test_simulation_kanjurmarg_bhandup_scenario` | PASSED | 0.03s | Oct 26 case study execution |
| `test_smart_boarding.py` | `test_smart_boarding_fast_train_skips_destination_warning` | PASSED | 0.01s | Nahur fast skip warning |
| `test_smart_boarding.py` | `test_smart_boarding_slow_train_stops_at_destination` | PASSED | 0.01s | Nahur slow stop confirmation |
| `test_smart_boarding.py` | `test_smart_boarding_kanjurmarg_fast_skip` | PASSED | 0.01s | Kanjurmarg skip check |
| `test_smart_boarding.py` | `test_smart_boarding_reverse_direction_invalid` | PASSED | 0.01s | Reverse direction rejection |

### 1.2 Android Algorithmic Test Suite (`python tests/android_logic_validation.py`)
- **Execution Command:** `python tests/android_logic_validation.py`
- **Execution Duration:** 0.12 seconds
- **Summary:** 6 collected, 6 passed, 0 failed.
  1. `test_haversine_distance_accuracy`: PASSED (CSMT to Dadar = 8.72 km).
  2. `test_gps_accuracy_filtering`: PASSED (>50m accuracy triggers `SEARCHING_GPS`).
  3. `test_pre_destination_alert`: PASSED (1.86 km approaching Thane triggers `PRE_DESTINATION_APPROACHING`).
  4. `test_destination_arrival_and_hysteresis`: PASSED (400m arrival triggers `DESTINATION_ARRIVED`; latched up to 850m).
  5. `test_missed_stop_overshoot`: PASSED (Approaching 500m followed by overshoot past 1.2 km triggers `MISSED_STOP`).
  6. `test_route_divergence_wrong_direction`: PASSED (Increasing distance over 4 consecutive readings triggers `ROUTE_DEVIATION`).

---

## 2. EMPIRICAL PERFORMANCE BENCHMARK RESULTS

Benchmarking executed via dedicated test runner `scripts/reproduce_benchmarks.py`:

```
======================================================================
INDEPENDENT PERFORMANCE BENCHMARK REPRODUCTION (PHASE 8)
======================================================================

[1] Benchmarking Boarding Verification (verify_boarding)...
  Iterations: 200 (20 warmup)
  Min: 0.0372 ms | Avg: 0.0463 ms | Median: 0.0448 ms | P95: 0.0592 ms | Max: 0.1352 ms

[2] Benchmarking Multilingual Station Search (/stations?q=...)...
  Iterations: 120 (6 warmup)
  Min: 10.3397 ms | Avg: 16.6862 ms | Median: 15.7246 ms | P95: 30.3762 ms | Max: 60.1196 ms

[3] Benchmarking Intermodal Alternative Routing (find_alternative_routes)...
  Iterations: 100 (10 warmup)
  Min: 2.5655 ms | Avg: 5.6820 ms | Median: 4.3482 ms | P95: 18.1039 ms | Max: 37.5171 ms

[4] Benchmarking Multi-Incident Graph Stress (10 simultaneous blocks)...
  Iterations: 100 (10 warmup)
  Min: 4.7157 ms | Avg: 8.5491 ms | Median: 8.8417 ms | P95: 11.8581 ms | Max: 12.9969 ms
======================================================================
```

### Comparative Analysis vs. Previous Claims
- **Boarding Verification:** Reported 0.18 ms ➔ **Reproduced at 0.046 ms** (Empirically verified, even faster).
- **Station Search:** Reported 3.41 ms (raw algorithm) ➔ **Reproduced at 16.69 ms** (Full HTTP test client with JSON serialization; well within $< 50\text{ ms}$ budget).
- **Alternative Routing:** Reported 14.20 ms ➔ **Reproduced at 5.68 ms** (Empirically verified).
- **10 Simultaneous Disruptions:** Reported 12.4 ms ➔ **Reproduced at 8.55 ms** (Empirically verified).