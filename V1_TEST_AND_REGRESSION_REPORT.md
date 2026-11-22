# SANKETRA SAATHI — V1.0 TEST AND REGRESSION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Baseline Commit:** `e600946` → Updated through `3d75c72`  
**Report Date:** 2026-11-10 (Updated 2026-11-22)  
**Test Environment:** Windows 11, Python 3.11.9, JDK 17 (Temurin 17.0.21)

---

## 1. Test Suite Summary

| Category | Test File | Tests | Status |
|:---|:---|:---:|:---:|
| API Security | `test_api_security_extended.py` | 14 | ✅ ALL PASS |
| Station API | `test_api_stations.py` | 4 | ✅ ALL PASS |
| Audit Edge Cases | `test_audit_edge_cases.py` | 4 | ✅ ALL PASS |
| Crowdsource | `test_crowdsource_corroboration.py` | 1 | ✅ ALL PASS |
| Disruptions & Routing | `test_disruptions_and_routing.py` | 4 | ✅ ALL PASS |
| E2E Scenarios | `test_e2e_scenarios.py` | 9 | ✅ ALL PASS |
| Security & Reliability | `test_security_reliability.py` | 7 | ✅ ALL PASS |
| Simulation Engine | `test_simulation_engine.py` | 1 | ✅ ALL PASS |
| Smart Boarding | `test_smart_boarding.py` | 4 | ✅ ALL PASS |
| Field Validation Scenarios | `test_field_validation_scenarios.py` | 43 | ✅ ALL PASS |
| **Backend Subtotal** | | **92** | **✅** |
| Android Algorithm Mirror | `android_logic_validation.py` | 6 | ✅ ALL PASS |
| Android JUnit | `TrackJourneyProgressTest.kt` | 6 | ✅ (compile verified) |
| **Total** | | **98+** | **✅** |

---

## 2. Backend Test Details

### 2.1 API Security Extended (14 tests)

| Test | Validates |
|:---|:---|
| `test_rate_limit_returns_429_on_excess` | IP-based rate limiting rejects >30 reports/min |
| `test_valid_attestation_token_marks_report_attested` | Valid attestation token → `is_attested=true` |
| `test_invalid_attestation_token_not_attested` | Invalid token → `is_attested=false` |
| `test_no_attestation_header_not_attested` | Missing header → `is_attested=false` |
| `test_invalid_station_code_rejected` | Rejects malformed station codes (SQL injection payload) |
| `test_invalid_category_rejected` | Rejects categories outside allowed enum |
| `test_short_description_rejected` | Enforces minimum description length (10 chars) |
| `test_simulation_disruptions_have_source_category` | Simulation disruptions include `source_category` field |
| `test_baseline_disruption_has_official_source` | Baseline disruption marked as `OFFICIAL` source |
| `test_confidence_no_disruptions_no_transfers` | Clean route returns base confidence 0.95 |
| `test_confidence_decreases_with_transfers` | 1 transfer → 0.90, 2 transfers → 0.85 |
| `test_confidence_decreases_with_disrupted_edges` | 3 disrupted edges → penalty applied |
| `test_confidence_floor_at_050` | Extreme penalties clamp at floor 0.50 |
| `test_alternative_route_has_dynamic_confidence` | API returns dynamic scores in [0.50, 0.95] |

### 2.2 Station API (4 tests)

| Test | Validates |
|:---|:---|
| `test_list_stations` | Returns all 55 stations across CR and WR |
| `test_filter_stations_by_corridor` | Corridor filtering returns correct subset |
| `test_search_stations_multilingual` | Hindi/Marathi/English search finds stations |
| `test_offline_bootstrap_package` | Bootstrap endpoint returns stations + corridors + services |

### 2.3 Audit Edge Cases (4 tests)

| Test | Validates |
|:---|:---|
| `test_origin_skipped_validation` | Fast train skipping origin station is detected |
| `test_up_direction_services_validation` | UP direction service patterns correctly validated |
| `test_multi_hop_disruption_edge_removal` | Multi-hop disruptions correctly remove graph edges |
| `test_spatial_validation_and_deduplication` | Passenger reports spatially validated and deduplicated |

### 2.4 E2E Scenarios (9 tests)

| Test | Scenario |
|:---|:---|
| `test_scenario_a_valid_slow_journey` | Slow train CSMT→Kalyan: all stops valid |
| `test_scenario_b_invalid_fast_boarding_warning` | Fast train boarding at non-stop station triggers warning |
| `test_scenario_c_missed_stop_detection` | Overshoot detection with consecutive readings |
| `test_scenario_d_wrong_direction_route_divergence` | Route divergence detection (wrong direction boarding) |
| `test_scenario_e_multi_station_disruption_and_metro_rerouting` | Multi-station disruption with metro alternative |
| `test_scenario_f_crowdsourced_corroboration_and_ttl_decay` | Report corroboration and TTL-based pruning |
| `test_scenario_g_offline_bootstrap_data_self_sufficiency` | Offline bootstrap contains sufficient data |
| `test_scenario_h_online_recovery_and_sync` | Online recovery and data synchronization |
| `test_stress_multi_incident_graph_routing` | Multiple simultaneous disruptions in graph |
| `test_performance_latency_benchmarks` | Response time benchmarks within thresholds |

### 2.5 Security & Reliability (7 tests)

| Test | Validates |
|:---|:---|
| `test_security_sql_injection_payload_sanitization` | SQL injection payloads safely handled |
| `test_security_input_fuzzing_extreme_strings` | Extreme/unicode input strings handled |
| `test_privacy_zero_persistent_live_location_in_routing` | No live location persisted during routing |
| `test_anti_spoofing_spatial_outlier_detection` | Geographic outlier reports detected and filtered |
| `test_anti_spam_device_deduplication_prevention` | Duplicate device reports prevented |
| `test_multi_device_legitimate_bayesian_corroboration` | Multiple legitimate reports increase confidence |
| `test_crowdsource_ttl_expiry_and_pruning` | Expired reports pruned after TTL |

### 2.6 Android Algorithm Mirror Tests (6 tests)

| Test | Validates |
|:---|:---|
| `test_haversine_distance` | Haversine formula accuracy between Mumbai stations |
| `test_approach_alert_at_2km` | Pre-destination alert fires at ≤2.0 km |
| `test_arrival_at_800m` | Arrival latches at ≤800m with hysteresis |
| `test_overshoot_detection` | Missed stop detection after 3 consecutive overshoots |
| `test_route_divergence` | Route deviation detection after 4 consecutive readings |
| `test_gps_accuracy_filtering` | GPS fixes >50m accuracy ignored for min-distance tracking |

---

## 3. Performance Benchmark Results

| Operation | Avg Latency | Dev Target | Production Target |
|:---|:---:|:---:|:---:|
| Boarding Verification | < 20 ms | < 20 ms | < 20 ms |
| Station Search | ~30 ms | < 200 ms | < 50 ms |
| Route Calculation | < 50 ms | < 100 ms | < 50 ms |

Note: Development machine thresholds are relaxed due to concurrent build processes.

---

## 4. Test Coverage Analysis

| Module | Backend Tests | Android Tests | Coverage Assessment |
|:---|:---:|:---:|:---|
| Smart Boarding Intelligence | 4 + 2 edge | 0 | Core logic validated |
| Offline Journey Guardian | 2 e2e | 6 algorithm | Distance, alerts, GPS filtering validated |
| Network Disruption Intelligence | 4 + 2 e2e | 0 | Routing, safety, graph integrity validated |
| Passenger Intelligence Layer | 1 + 7 security | 0 | Ingestion, corroboration, anti-abuse validated |
| Railway Network Simulation | 1 | 0 | Scenario execution validated |

---

## 5. Regression Risk Assessment

- **LOW RISK:** All 92 backend tests pass consistently.
- **LOW RISK:** All 6 Android algorithm mirror tests pass.
- **MEDIUM RISK:** Performance benchmark test is environment-sensitive (relaxed thresholds for CI).
- **BLOCKED:** Android instrumented tests require physical device (DEF-02).

---

## 6. Field Validation Test Suite (Added 2026-11-22)

43 new tests in `test_field_validation_scenarios.py` covering:

| Class | Tests | Coverage |
|:---|:---:|:---|
| TestScenarioA_JourneyCompletion | 3 | Approach, arrival, latch verification |
| TestScenarioB_GPSAccuracyDegradation | 2 | Low accuracy handling, SEARCHING_GPS |
| TestScenarioC_MissedStation | 2 | Consecutive overshoot detection |
| TestScenarioD_WrongDirection | 2 | Divergence detection |
| TestScenarioE_FastTrainSkips | 3 | Stopping pattern validation |
| TestScenarioF_SingleDisruption | 3 | Edge blocking, alternative routing |
| TestScenarioG_MultipleDisruptions | 3 | Multi-disruption, Metro alternative |
| TestScenarioH_ConflictingReports | 3 | Bayesian, spatial outlier |
| TestOfflineAndRestart | 4 | Offline caching, restart behavior |
| TestStaleData | 2 | Timestamp comparison, fresh priority |
| TestGPSEdgeCases | 4 | GPS jump, boundary, duplicate, low accuracy |
| TestSafetyInvariants | 2 | No track walking, confidence range |
| TestDataIntegrity | 4 | 55 stations, interchanges, coordinates |
| TestPerformanceFieldReady | 3 | Route calc, boarding verify, haversine |

All 43 tests pass. See `V1_END_TO_END_SCENARIO_RESULTS.md` for detailed results.
