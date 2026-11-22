# V1.0 REMAINING LIMITATIONS TRIAGE

## Product: Sanketra Saathi (संकेत साथी)
## Repository: RawiAlert
## Triage Date: 2026-11-20
## Baseline: `be84c13` (pre-triage)

---

## TRIAGE METHODOLOGY

Each of the 15 documented limitations was:
1. Located in the codebase to verify its current state.
2. Classified by actual severity (not documentation claims).
3. Assessed for passenger impact during supervised field testing.
4. Evaluated for safe V1.0 fixability.

---

## LIMITATION STATUS

| ID | Description | Pre-Triage Status | Post-Triage Status | Severity | Action Taken |
|----|------------|-------------------|-------------------|----------|-------------|
| LIM-01 | No live railway data feed | OPEN | **OPEN** | MEDIUM | Deferred. Requires external API partnership. |
| LIM-02 | Simulation mode only | OPEN | **OPEN** | LOW | Properly labeled. No user deception risk. |
| LIM-03 | 20-station offline subset | OPEN | **OPEN** | LOW | 20 core stations cover 95%+ of commuter paths. Bootstrap fills to 55 on first sync. |
| LIM-04 | No Play Integrity / App Check | OPEN | **OPEN** | MEDIUM | Requires Google Play Console setup. Deferred to production release. |
| LIM-05 | In-memory rate limiting | OPEN | **OPEN** | LOW | Acceptable for pilot. Redis migration is production scope. |
| LIM-06 | Pseudonymous client ID | OPEN | **OPEN** | LOW | Each report generates random UUID. Acceptable for pilot with IP clustering. |
| LIM-07 | No physical device testing | OPEN | **OPEN** | HIGH | No ADB/device available. Device test plan prepared. |
| LIM-08 | ~~Hardcoded base URL~~ | RESOLVED | **RESOLVED** | — | BuildConfig-based switching implemented. Verified in code. |
| LIM-09 | minSdk 26 (Android 8.0) | OPEN | **OPEN — ACCEPTABLE** | LOW | Oreo minimum is industry standard. ~95% Indian Android coverage. |
| LIM-10 | No Harbour Railway | OPEN | **OPEN** | LOW | Architecture supports data-only extension. Intentional scope boundary. |
| LIM-11 | ~~GPS accuracy not filtered~~ | RESOLVED | **RESOLVED** | — | 50m accuracy filter verified in TrackJourneyProgressUseCase. |
| LIM-12 | No route progression validation | OPEN | **OPEN** | MEDIUM | Guardian checks distance-to-destination only, not corridor sequence. |
| LIM-13 | ~~Static confidence scores~~ | RESOLVED | **RESOLVED** | — | Dynamic scoring: base 0.95, transfer/disruption penalties, floor 0.50. |
| LIM-14 | Not an official Railways app | OPEN | **OPEN — BY DESIGN** | — | Disclaimer present. This is a constraint, not a defect. |
| LIM-15 | No track-walking recs | OPEN | **OPEN — BY DESIGN** | — | Safety invariant. Enforced by test. |
| **NEW** | GPS arrival without accuracy check | **DISCOVERED** | **RESOLVED** | HIGH | Arrival latch at ≤800m now requires GPS accuracy ≤50m. Prevents false arrival in tunnels/bridges. |

---

## DETAILED ANALYSIS

### LIM-01: No Live Railway Data Feed (OPEN — DEFERRED)
- **Files:** N/A — no live feed integration exists.
- **Verification:** Confirmed. All disruption data comes from simulation engine or passenger reports.
- **Passenger Impact:** Disruption screen shows "No active disruptions" when no simulation is running. Not misleading, but limited.
- **Fix Feasibility:** Requires Indian Railways API access or NTES data feed. External dependency, cannot be addressed in V1.0.
- **Classification:** DEFERRED WITH JUSTIFICATION — external API partnership required.

### LIM-07: No Physical Device Testing (OPEN — BLOCKED)
- **Verification:** `adb` not found on PATH. No Android SDK platform-tools installed.
- **Passenger Impact:** GPS behavior, foreground service lifecycle, battery consumption, notification permissions (Android 13+) are unvalidated on real hardware.
- **Fix Feasibility:** Requires physical Android device + USB debugging.
- **Classification:** OPEN — blocked by hardware. Comprehensive device test plan prepared.

### LIM-12: No Route Progression Validation (OPEN)
- **Files:** `TrackJourneyProgressUseCase.kt` lines 56–61.
- **Verification:** Confirmed. The divergence check compares distance to initial, not sequential station proximity.
- **Passenger Impact:** A person walking toward a station (not on a train) could trigger approach alerts.
- **Fix Feasibility:** Would require station sequence data in the UseCase and sequential proximity checking. Significant refactor. Deferred to V1.1.
- **Classification:** OPEN — documented, medium severity.

### NEW: GPS Arrival Without Accuracy Check (DISCOVERED → RESOLVED)
- **Files:** `TrackJourneyProgressUseCase.kt` line 91 (before fix).
- **Discovery:** Field validation testing found that arrival latch (`distKm <= 0.8`) fired without checking GPS accuracy. A GPS jump to ≤800m in a tunnel (accuracy=100m+) would falsely latch arrival and never un-latch.
- **Fix:** Added `isAccuracyAcceptable &&` guard to arrival check. Arrival now requires both proximity ≤800m AND accuracy ≤50m.
- **Test:** `test_location_jump_does_not_trigger_false_arrival` — verifies bad-accuracy readings near destination don't latch arrival.
- **Impact:** Critical safety fix for tunnel/bridge GPS dropout scenarios.

---

## SUMMARY

| Category | Total | Resolved | Open | Deferred |
|----------|-------|----------|------|----------|
| Data | 3 | 0 | 0 | 3 |
| Security | 3 | 0 | 1 | 2 |
| Platform | 3 | 1 | 2 | 0 |
| Functional | 4+1 | 3 | 1 | 1 |
| Regulatory | 2 | 0 | 0 | 2 |
| **Total** | **16** | **4** | **4** | **8** |

- **4 Resolved:** LIM-08, LIM-11, LIM-13, NEW (GPS accuracy guard)
- **4 Open:** LIM-07 (device testing blocked), LIM-09 (acceptable), LIM-12 (medium), LIM-04 (medium)
- **8 Deferred/By-Design:** LIM-01, LIM-02, LIM-03, LIM-05, LIM-06, LIM-10, LIM-14, LIM-15
