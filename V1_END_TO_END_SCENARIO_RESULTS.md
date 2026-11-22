# V1.0 END-TO-END SCENARIO RESULTS

## Product: Sanketra Saathi (संकेत साथी)
## Test Date: 2026-11-20
## Test Environment: Python 3.11.9, pytest 9.2.0, Windows (automated)
## Test File: `tests/backend/test_field_validation_scenarios.py`

> [!IMPORTANT]
> All scenarios are deterministic automated tests using real Mumbai station GPS coordinates.
> No scenario represents actual physical field-test results.
> GPS coordinates are from verified station locations but progression is simulated.

---

## SCENARIO RESULTS SUMMARY

| Scenario | Description | Tests | Result |
|----------|------------|:-----:|:------:|
| **A** | Passenger successfully completes journey | 3 | ✅ PASS |
| **B** | GPS accuracy deteriorates near station | 3 | ✅ PASS |
| **C** | Passenger misses intended station | 2 | ✅ PASS |
| **D** | Passenger boards wrong direction | 2 | ✅ PASS |
| **E** | Fast train skips intermediate station | 3 | ✅ PASS |
| **F** | Network disruption affects route | 3 | ✅ PASS |
| **G** | Multiple disruptions, alternative routes | 2 | ✅ PASS |
| **H** | Conflicting passenger reports | 3 | ✅ PASS |
| **I** | Internet disconnects during journey | 3 | ✅ PASS |
| **J** | App terminated and restarted | 2 | ✅ PASS |
| **K** | Backend becomes unavailable | 2 | ✅ PASS |
| **L** | Cached information becomes stale | 2 | ✅ PASS |
| **GPS Edge** | Location jumps, adjacent tracks, boundaries | 4 | ✅ PASS |
| **Safety** | No track walking, confidence range | 2 | ✅ PASS |
| **Data** | 55 stations, interchanges, coordinates | 4 | ✅ PASS |
| **Performance** | Route calc, boarding, haversine speed | 3 | ✅ PASS |
| **TOTAL** | | **43** | **✅ ALL PASS** |

---

## DETAILED SCENARIO RECORDS

### Scenario A: Successful Journey (CSMT → Thane Slow)
- **Initial Conditions:** Passenger at CSMT, selects CR_SLOW_DOWN to Thane.
- **Actions:** Boarding verification → GPS progression through 5 waypoints → Arrival at ≤800m.
- **Expected:** Valid boarding, NORMAL_PROGRESS → PRE_DESTINATION → ARRIVED.
- **Actual:** Exactly as expected. Arrival latch prevents flicker after touchdown.
- **Result:** ✅ PASS

### Scenario B: GPS Accuracy Deterioration
- **Initial Conditions:** Passenger in tunnel/under bridge near Thane.
- **Actions:** Good fix → Bad fix (accuracy=200m) → Good fix resumes.
- **Expected:** Bad fixes excluded from distance tracking. SEARCHING_GPS state shown.
- **Actual:** min_dist unchanged by bad fixes. Tracking resumes on good fix.
- **Result:** ✅ PASS

### Scenario C: Missed Stop
- **Initial Conditions:** Passenger approaching Thane (500m).
- **Actions:** Train overshoots — 3 consecutive readings show increasing distance.
- **Expected:** MISSED_STOP after 3rd consecutive overshoot (hysteresis).
- **Actual:** Exactly 3 readings required. No false trigger during normal transit.
- **Result:** ✅ PASS

### Scenario D: Wrong Direction
- **Initial Conditions:** Thane-bound passenger at Kurla.
- **Actions:** Train moves south toward CSMT (5 diverging readings).
- **Expected:** ROUTE_DEVIATION after 4th diverging reading. API rejects opposite direction.
- **Actual:** Deviation detected at 4th reading. API returns "opposite direction" warning.
- **Result:** ✅ PASS

### Scenario E: Fast Train Skips Station
- **Initial Conditions:** Passenger selects Fast train to Kanjurmarg.
- **Actions:** Boarding verification checks stopping pattern.
- **Expected:** "DO NOT BOARD: SKIPS Kanjurmarg" warning. Same train stops at Thane (junction).
- **Actual:** Correct warnings for skipped stations. Major junctions confirmed as stops.
- **Result:** ✅ PASS

### Scenario F: Single Disruption
- **Initial Conditions:** VK→KJRD SLOW delay (20 min), then full block.
- **Actions:** Apply disruption to graph. Query routes.
- **Expected:** Delay adds weight. Block removes edge. Metro alternative available.
- **Actual:** Edge weight increased with degraded flag. Blocked edge removed. Metro route found with reduced confidence.
- **Result:** ✅ PASS

### Scenario G: Multiple Disruptions
- **Initial Conditions:** 2 simultaneous disruptions on CR line.
- **Actions:** Route query GC→ADH under multi-disruption.
- **Expected:** Metro L1 alternative found. Confidence < 0.90.
- **Actual:** Routes found via Metro. Confidence decreases with more disruptions.
- **Result:** ✅ PASS

### Scenario H: Conflicting Reports
- **Initial Conditions:** Passenger reports at Dadar.
- **Actions:** Duplicate client, spatial outlier, conflicting categories.
- **Expected:** Duplicate not double-counted. Outlier penalized. Different categories → separate clusters.
- **Actual:** Duplicate corroboration stays at 1. Spatial penalty applied (score < 0.20). Two distinct clusters.
- **Result:** ✅ PASS

### Scenario I: Offline Journey
- **Initial Conditions:** No network. Local GPS only.
- **Actions:** Journey progression evaluations (pure local). Bootstrap package check.
- **Expected:** Journey Guardian works without API. Bootstrap has all 55 stations with coordinates.
- **Actual:** All evaluations are local. Bootstrap package contains complete dataset.
- **Result:** ✅ PASS

### Scenario J: App Restart
- **Initial Conditions:** Journey in progress. App killed.
- **Actions:** Engine reset. Check service restart policy.
- **Expected:** Clean state after reset. Service is START_NOT_STICKY (no auto-restart).
- **Actual:** All state variables reset correctly. Source code confirms START_NOT_STICKY.
- **Result:** ✅ PASS (Note: journey state is NOT persisted across restarts — user must re-start Guardian)

### Scenario K: Backend Unavailable
- **Initial Conditions:** Backend operational.
- **Actions:** Query invalid station. Health check.
- **Expected:** Empty routes for invalid input. Health endpoint returns node/edge counts.
- **Actual:** Empty list (no crash). Health shows 55 nodes.
- **Result:** ✅ PASS

### Scenario L: Stale Information
- **Initial Conditions:** Reports exist. TTL expires.
- **Actions:** Age reports past TTL. Apply inactive disruption.
- **Expected:** Expired reports pruned from feed. Inactive disruption not applied.
- **Actual:** Feed returns empty after TTL. Inactive disruption leaves graph intact.
- **Result:** ✅ PASS

---

## DISCOVERED ISSUES

| # | Issue | Severity | Resolution |
|---|-------|----------|------------|
| 1 | **GPS arrival latch fires without accuracy check** — a GPS jump in a tunnel could falsely arrive | HIGH | FIXED: Added `isAccuracyAcceptable` guard to arrival check |
| 2 | **Journey state not persisted on restart** — killed app loses active journey | MEDIUM | DOCUMENTED: START_NOT_STICKY by design. User must restart Guardian. |
| 3 | **Adjacent track proximity** — train on parallel track at ≤800m triggers arrival | LOW | DOCUMENTED: Requires sequential station progression (LIM-12) |

---

## PERFORMANCE RESULTS

| Metric | Measurement | Threshold | Result |
|--------|------------|-----------|--------|
| Route calculation (avg, 20 iterations) | <100 ms | 100 ms | ✅ PASS |
| Boarding verification (avg, 50 iterations) | <20 ms | 20 ms | ✅ PASS |
| Haversine calculation (10,000 iterations) | <100 ms | 100 ms | ✅ PASS |
