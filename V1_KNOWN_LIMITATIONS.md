# V1.0 Known Limitations

## Product: Sanketra Saathi (संकेत साथी)
## Repository: RawiAlert
## Version: V1.0 Pilot Readiness
## Date: 2026-11-10

---

## 1. DATA SOURCE LIMITATIONS

| ID | Limitation | Impact | Mitigation Path |
|----|-----------|--------|-----------------|
| LIM-01 | **No live railway data feed.** All disruption data is either static, simulation-generated, or passenger-reported. | Disruption screen may show stale or zero incidents in normal operation. | Integrate with official Indian Railways API or NTES feeds when available. |
| LIM-02 | **Simulation mode only.** The October 26 2026 scenario is a reconstruction based on verified historical facts combined with simulated propagation assumptions. Headways, delays, and travel times are mathematically modeled, not measured. | Users may misinterpret simulation telemetry as real-time data. | All simulation outputs are labeled "HISTORICAL_SIMULATION" with `source_category` field. UI displays "Simulated Mathematical Assumptions" separately from "Verified Historical Facts". |
| LIM-03 | **20-station offline subset.** Cold start without internet seeds only 20 core stations (13 CR, 7 WR) vs. the full 55-station dataset. | Some stations missing until online sync occurs. | Bootstrap sync populates all 55 stations on first internet connection. |

## 2. SECURITY AND IDENTITY LIMITATIONS

| ID | Limitation | Impact | Mitigation Path |
|----|-----------|--------|-----------------|
| LIM-04 | **No Play Integrity / App Check integration.** Attestation uses a prefix-based token (`sanketra-saathi-app-v1-`) as a placeholder. | Sophisticated attackers could forge attestation tokens. | Integrate Google Play Integrity API and Firebase App Check before public release. |
| LIM-05 | **IP-based rate limiting is in-memory.** The rate limit store does not persist across server restarts. | Server restart clears rate limit counters. | Migrate to Redis-backed sliding window in production. |
| LIM-06 | **Client ID is pseudonymous.** Each report generates a random `device_` UUID. No persistent device identity. | Sybil defense relies on IP clustering, not hardware attestation. | Bind to Android device ID hash after Play Integrity integration. |

## 3. PLATFORM AND DEVICE LIMITATIONS

| ID | Limitation | Impact | Mitigation Path |
|----|-----------|--------|-----------------|
| LIM-07 | **No physical device testing completed.** All development and testing occurred in an environment without a connected Android device. | GPS tracking, foreground service behavior, and battery consumption are unvalidated on real hardware. | Physical device test plan exists (`V1_PHYSICAL_DEVICE_TEST_PLAN.md`). Requires human tester on Mumbai local trains. |
| LIM-08 | ~~Emulator base URL is hardcoded.~~ **RESOLVED in `fc2d1da`.** BuildConfig-based environment switching implemented. Debug: `10.0.2.2:8000`, Release: configurable production URL. | ~~Won't work on physical device.~~ | ✅ Resolved. |
| LIM-09 | **minSdk 26 (Android 8.0).** Excludes ~5% of Indian Android users on older devices. | Small user base exclusion. | Android 8.0 (Oreo) is the minimum for foreground service type declarations. Acceptable trade-off. |

## 4. FUNCTIONAL LIMITATIONS

| ID | Limitation | Impact | Mitigation Path |
|----|-----------|--------|-----------------|
| LIM-10 | **No Harbour Railway coverage.** Only Central (CSMT–Kalyan) and Western (Churchgate–Virar) corridors are modeled. | Commuters on Harbour line, Trans-Harbour, or Metro lines (except Metro L1 as interchange) are not served. | Architecture supports adding corridors without code changes — data-only extension via `corridors_mumbai.json`. |
| LIM-11 | ~~GPS accuracy not filtered.~~ **RESOLVED in `fc2d1da`.** `TrackJourneyProgressUseCase.kt` filters GPS fixes with accuracy > 50m. Low-accuracy readings are excluded from minimum-distance tracking to prevent false alerts in tunnels/under bridges. | ~~Erratic GPS triggers false alerts.~~ | ✅ Resolved. |
| LIM-12 | **No route progression validation.** The Guardian checks only distance to destination, not direction of movement along the corridor. | A user walking toward the station (not on a train) could trigger proximity alerts. | Add corridor-aware route progression validation using sequential station proximity checks. |
| LIM-13 | ~~Alternative routes have static confidence.~~ **RESOLVED.** `graph_service.py` now computes confidence dynamically: base 0.95, −0.05/transfer, −0.03/disrupted edge, floor 0.50. Covered by 5 new tests. | ~~Misleading precision.~~ | ✅ Resolved. |
| LIM-16 | ~~GPS arrival latch fires without accuracy check.~~ **RESOLVED in field validation (`3d75c72`).** Arrival latch (`distKm <= 0.8`) now requires `isAccuracyAcceptable` (accuracy ≤ 50m). Prevents false arrival from GPS jumps in tunnels/under bridges. Covered by `test_location_jump_does_not_trigger_false_arrival`. | ~~False arrival in tunnel.~~ | ✅ Resolved. |
| LIM-17 | ~~No runtime permission requests.~~ **RESOLVED.** `MainActivity.kt` now implements 3-step sequential runtime permission flow using Activity Result API: (1) foreground location, (2) background location (Android 10+), (3) notifications (Android 13+). | ~~App silently fails to get GPS on Android 6.0+.~~ | ✅ Resolved. Covered by `test_mainactivity_requests_runtime_permissions`. |
| LIM-18 | ~~Journey lost on app restart (START_NOT_STICKY).~~ **RESOLVED.** `JourneyGuardianForegroundService` changed to `START_REDELIVER_INTENT`. Android re-delivers the last start intent after system kill, enabling automatic GPS tracking recovery. | ~~Active journey lost if Android kills app.~~ | ✅ Resolved. Covered by `test_foreground_service_uses_start_redeliver_intent`. |

## 5. REGULATORY AND COMPLIANCE

| ID | Limitation | Impact | Mitigation Path |
|----|-----------|--------|-----------------|
| LIM-14 | **Not an official Indian Railways application.** Sanketra Saathi is an independent research project. It does not represent, is not affiliated with, and is not endorsed by Indian Railways, Central Railway, Western Railway, or any government authority. | Must not display official railway branding or claim official status. | Disclaimer is coded into the app. All data sources are attributed. |
| LIM-15 | **No track-walking recommendations.** The routing engine never suggests walking along railway tracks. All interchange transfers use official footbridges, skywalks, or metro connections. | Safety-first design. | Enforced by test: `test_safety_never_suggests_track_walking`. |

---

## 6. TOTAL LIMITATION COUNT

- **Data:** 3
- **Security:** 3
- **Platform:** 3 (1 resolved)
- **Functional:** 7 (5 resolved)
- **Regulatory:** 2
- **Total:** 18 (6 resolved, 12 remaining)

All limitations are documented, none are hidden.

---

## 7. FIELD VALIDATION UPDATES (2026-11-22)

- **LIM-16 added and resolved:** GPS arrival accuracy guard discovered during field validation testing. Fixed in commit `3d75c72`.
- **Full triage:** See `V1_REMAINING_LIMITATIONS_TRIAGE.md` for detailed triage of all 16 limitations.

## 8. BLOCKER RESOLUTION UPDATES (2026-11-28)

- **LIM-17 added and resolved:** Runtime permission requests were missing from `MainActivity.kt`. App silently failed to receive GPS on Android 6.0+ and notifications on Android 13+. Implemented 3-step sequential permission flow: foreground location → background location → notifications using Activity Result API.
- **LIM-18 added and resolved:** Journey lost on app restart (`START_NOT_STICKY`). Changed to `START_REDELIVER_INTENT` so Android re-delivers the last intent after system kill, enabling automatic journey recovery.
