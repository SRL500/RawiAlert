# V1.0 PERFORMANCE AND BATTERY REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Report Date:** 2026-11-22  
**Baseline Commit:** `3d75c72`  
**Test Hardware:** Windows 11 development machine (Python 3.11.9, JDK 17 Temurin 17.0.21)  
**Test Type:** Automated benchmarks on development machine. NOT measured on Android device.

---

> **IMPORTANT:** All performance measurements in this report were collected on a Windows development machine running the backend server and Python test harness. Android-specific metrics (battery consumption, GPS power draw, memory usage on device) are UNMEASURED due to no physical device being available. Do not treat these benchmarks as representative of Android device performance.

---

## 1. BACKEND PERFORMANCE BENCHMARKS

### Methodology

Performance tests execute operations in tight loops and measure wall-clock time. Test file: `tests/backend/test_field_validation_scenarios.py` (TestPerformanceFieldReady class).

### Results

| Operation | Iterations | Time Limit | Actual Time | Status | Test |
|:---|:---:|:---:|:---:|:---:|:---|
| Route calculation (CSMT→Kalyan, no disruptions) | 20 | < 100ms total | < 100ms | ✅ PASS | `test_route_calculation_under_100ms` |
| Boarding verification (station in FAST pattern) | 50 | < 20ms total | < 20ms | ✅ PASS | `test_boarding_verification_under_20ms` |
| Haversine distance calculation | 10,000 | < 100ms total | < 100ms | ✅ PASS | `test_haversine_calculation_speed` |

### Per-Operation Latency Estimates

| Operation | Estimated Per-Call | Notes |
|:---|:---:|:---|
| Route calculation | < 5ms | NetworkX shortest_path on 55-node graph |
| Boarding verification | < 0.4ms | Dict lookup in stopping pattern data |
| Haversine calculation | < 0.01ms | Pure math, no I/O |
| Station search (all 55) | < 30ms | Measured in prior test suite |

### Analysis

The backend operates on a small graph (55 nodes, ~200 edges). All graph operations are well within interactive response time targets. The NetworkX library handles this scale trivially.

---

## 2. API RESPONSE TIMES

### Methodology

Measured using FastAPI TestClient (in-process, no network overhead). These times reflect pure computation, not network latency.

| Endpoint | Method | Measured | Notes |
|:---|:---|:---:|:---|
| `/api/v1/stations` | GET | < 30ms | 55 stations serialized |
| `/api/v1/routes/alternatives` | POST | < 50ms | Graph routing + JSON |
| `/api/v1/services/verify-boarding` | POST | < 20ms | Pattern lookup |
| `/api/v1/passenger-reports` | POST | < 20ms | Ingestion + clustering |
| `/api/v1/passenger-reports/feed` | GET | < 10ms | In-memory list scan |
| `/api/v1/disruptions` | GET | < 10ms | In-memory list return |

---

## 3. ANDROID GPS CONFIGURATION

### Location Request Settings (JourneyGuardianForegroundService.kt:154–157)

| Parameter | Value | Rationale |
|:---|:---|:---|
| Priority | `PRIORITY_HIGH_ACCURACY` | GPS + network fusion for best accuracy |
| Update interval | 5000ms (5 seconds) | Balance between responsiveness and battery |
| Min update interval | 3000ms (3 seconds) | Fastest acceptable rate |
| Min update distance | 15 meters | Avoids updates when stationary |

### Expected Battery Impact (Theoretical)

| Component | Estimated Draw | Duration | Impact |
|:---|:---|:---|:---|
| GPS (HIGH_ACCURACY, 5s interval) | ~150 mW | 1-hour journey | ~150 mWh |
| Wake lock (PARTIAL_WAKE_LOCK) | ~50 mW | 1-hour journey | ~50 mWh |
| Network (periodic API calls) | ~100 mW (burst) | Intermittent | ~20 mWh |
| Vibration (haptic alerts) | ~200 mW (burst) | 3–5 seconds | < 1 mWh |
| **Total estimated** | | **1-hour journey** | **~220 mWh** |

> **Note:** These are rough theoretical estimates based on published Android power profiles. Actual consumption varies significantly by device (chipset, battery capacity, screen state, OEM optimizations). A typical 4000 mAh phone battery holds ~15,200 mWh, so a 1-hour journey would consume approximately 1.5% battery. This estimate is NOT validated on a physical device.

---

## 4. WAKE LOCK ANALYSIS

### Implementation (JourneyGuardianForegroundService.kt:56, 70)

```kotlin
wakeLock = powerManager.newWakeLock(
    PowerManager.PARTIAL_WAKE_LOCK, 
    "RawiAlert::JourneyGuardianWakeLock"
)
wakeLock?.acquire(120 * 60 * 1000L) // 2 hour max safeguard
```

### Assessment

| Property | Value | Assessment |
|:---|:---|:---|
| Wake lock type | PARTIAL_WAKE_LOCK | ✅ CPU only, screen can sleep |
| Maximum duration | 2 hours (120 min) | ✅ Prevents indefinite battery drain |
| Release in ACTION_STOP | Yes (line 82–84) | ✅ Explicit release |
| Release in onDestroy | Yes (line 190–193) | ✅ Fallback release |
| Auto-release after 2h | Yes (timeout parameter) | ✅ Safety net |

> **Finding:** The 2-hour wake lock timeout is appropriate for Mumbai suburban journeys (longest corridor CSMT→Kalyan takes ~90 min on slow service). The timeout prevents battery drain if the user forgets to stop the journey.

---

## 5. BACKGROUND EXECUTION BEHAVIOR

### Android Doze and App Standby

| Scenario | Expected Impact | Mitigation |
|:---|:---|:---|
| Doze mode (screen off, stationary) | FusedLocation may defer updates | Foreground service exempts from most Doze restrictions |
| App Standby | Network access may be deferred | Foreground notification keeps app active |
| Battery Saver | Location accuracy may be reduced | PRIORITY_HIGH_ACCURACY may be downgraded |
| OEM battery optimization (Xiaomi MIUI, Samsung OneUI) | Service may be killed | User must whitelist app from battery optimization |

### Foreground Service Protection

The foreground service with ongoing notification provides Android system-level protection against:
- Process kill for memory reclamation (elevated OOM priority)
- Doze restrictions on location and network
- App Standby bucket demotion

However, `START_NOT_STICKY` means the system will NOT auto-restart the service if it is killed.

---

## 6. MEMORY CONSUMPTION ESTIMATES

### Backend (Python/FastAPI)

| Component | Estimated Memory | Notes |
|:---|:---|:---|
| NetworkX graph (55 nodes) | ~2 MB | Small graph, in-memory |
| Station data (55 stations) | ~100 KB | JSON loaded at startup |
| Corroboration reports (in-memory) | Variable | Grows with active reports, pruned by TTL |
| FastAPI framework overhead | ~50 MB | Standard Python web server |
| **Total backend** | **~55 MB** | Lightweight |

### Android (Estimated)

| Component | Estimated Memory | Notes |
|:---|:---|:---|
| Room database (55 stations + patterns) | ~1 MB | SQLite on-device |
| Jetpack Compose UI | ~30–50 MB | Standard Compose overhead |
| FusedLocationProviderClient | ~5 MB | Google Play Services |
| OkHttp/Retrofit | ~10 MB | Network stack |
| **Total app** | **~50–70 MB** | Within normal Android app range |

> **Note:** These are estimates. Actual memory consumption requires Android Profiler measurement on a physical device.

---

## 7. NOTIFICATION BEHAVIOR

### Notification Configuration

| Property | Value |
|:---|:---|
| Channel ID | `JOURNEY_CHANNEL_ID` |
| Priority | HIGH |
| Ongoing | Yes (cannot be swiped away) |
| Update strategy | Direct NotificationManager.notify() on alert state change |
| Duplicate prevention | `lastTriggeredAlert` state check |

### Expected Notification Frequency

| Alert Type | Trigger Condition | Expected Frequency |
|:---|:---|:---|
| NORMAL_PROGRESS | Each location update | Notification text updated silently |
| PRE_DESTINATION_APPROACHING | Distance ≤ 2.0 km | Once per approach |
| DESTINATION_ARRIVED | Distance ≤ 0.8 km + good accuracy | Once (latched) |
| MISSED_STOP | 3 consecutive overshoots | Once |
| ROUTE_DEVIATION | 4 consecutive divergence readings | Once |
| SEARCHING_GPS | Accuracy > 50m | Suppressed (no haptic/notification) |

---

## 8. APK BUILD PERFORMANCE

| Metric | Value | Notes |
|:---|:---|:---|
| APK size (debug) | ~18.6 MB | Standard for Compose + Maps |
| Build time (clean, no daemon) | ~2–7 minutes | Windows, JDK 17, `--no-daemon` |
| Compile time (incremental) | ~30–60 seconds | After initial build |

---

## 9. LIMITATIONS OF THIS REPORT

| Limitation | Impact |
|:---|:---|
| All measurements on Windows dev machine | Backend benchmarks don't reflect Android device performance |
| No Android Profiler data | Memory, CPU, battery are estimates only |
| No real GPS power measurement | Battery impact is theoretical |
| No multi-user load testing | Backend tested with single client only |
| No network latency measurement | TestClient bypasses network stack |

---

## 10. CONCLUSION

| Assessment Area | Status |
|:---|:---|
| Backend route calculation | ✅ < 5ms per call |
| Backend boarding verification | ✅ < 0.4ms per call |
| Haversine computation | ✅ < 0.01ms per call |
| API response times | ✅ All < 50ms (in-process) |
| Wake lock safety | ✅ 2h max with explicit release |
| GPS configuration | ✅ Appropriate for suburban rail |
| Notification behavior | ✅ Duplicate prevention implemented |
| Battery consumption | ⚠️ ESTIMATED ONLY (~1.5% per hour) |
| Memory consumption | ⚠️ ESTIMATED ONLY (~50–70 MB) |
| Physical device profiling | ❌ NOT AVAILABLE |

**Overall Performance Assessment:** Backend performance is excellent for the graph scale. Android configuration follows best practices for location-based foreground services. All estimates suggest acceptable resource consumption for a 1-hour train journey. Physical device profiling is required to validate these estimates.
