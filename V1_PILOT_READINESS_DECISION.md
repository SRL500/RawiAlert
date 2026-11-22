# V1.0 PILOT READINESS DECISION

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Decision Date:** 2026-11-22  
**HEAD Commit:** `3d75c72`  
**Decision Authority:** Engineering Field Validation Assessment

---

## 1. DECISION OPTIONS

| Option | Meaning |
|:---|:---|
| **A — Ready for Unsupervised Pilot** | All critical systems validated on physical devices. Safe for general distribution. |
| **B — Conditionally Ready for Supervised Pilot** | Core systems validated via automated tests. Specific blockers remain for unsupervised deployment. Safe for controlled testing by informed testers. |
| **C — Not Ready** | Critical defects prevent any form of pilot testing. |

---

## 2. DECISION

## **B — CONDITIONALLY READY FOR SUPERVISED PILOT TESTING**

Sanketra Saathi V1.0 is conditionally ready for supervised pilot testing on Mumbai suburban railway with informed testers who understand the application's limitations.

---

## 3. EVIDENCE SUPPORTING THIS DECISION

### 3.1 Test Suite Results

| Suite | Count | Result |
|:---|:---:|:---:|
| Backend pytest (9 test files) | 92 | ✅ ALL PASS |
| Android algorithm mirror | 6 | ✅ ALL PASS |
| **Total** | **98** | **✅ ALL PASS** |

### 3.2 Bug Fixes Applied During Validation

| Fix | Severity | Impact |
|:---|:---|:---|
| GPS arrival accuracy guard | **CRITICAL** | Prevents false arrival latch from GPS jumps in tunnels/bridges |

### 3.3 Limitation Status

| Category | Total | Resolved | Open | Deferred/By-Design |
|:---|:---:|:---:|:---:|:---:|
| Data | 3 | 0 | 0 | 3 |
| Security | 3 | 0 | 1 | 2 |
| Platform | 3 | 1 | 2 | 0 |
| Functional | 5 | 3 | 1 | 1 |
| Regulatory | 2 | 0 | 0 | 2 |
| **Total** | **16** | **4** | **4** | **8** |

### 3.4 Module Validation Summary

| Module | Automated Tests | Code Review | Physical Device | Overall |
|:---|:---:|:---:|:---:|:---|
| Smart Boarding Intelligence | ✅ | ✅ | ❌ | Validated (automated) |
| Offline Journey Guardian | ✅ | ✅ | ❌ | Validated (automated) |
| Network Disruption Intelligence | ✅ | ✅ | N/A | Validated |
| Passenger Intelligence Layer | ✅ | ✅ | N/A | Validated |
| Railway Network Simulation | ✅ | ✅ | N/A | Validated |

### 3.5 Build Verification

| Artifact | Status |
|:---|:---|
| Debug APK (`app-debug.apk`) | ✅ BUILD SUCCESSFUL |
| Backend server | ✅ All tests pass |
| Kotlin compilation | ✅ No errors |

---

## 4. BLOCKERS PREVENTING OPTION A

The following must be resolved before unsupervised deployment:

### Blocker 1: No Physical Device Testing (LIM-07)

**Status:** No Android device connected. `adb` not on PATH.  
**Impact:** GPS behavior, foreground service lifecycle, battery consumption, notification permissions, haptic feedback are all unvalidated on real hardware.  
**Required Action:** Connect a physical Android device (Android 10+), install APK, execute the test plan in `V1_PHYSICAL_DEVICE_EXECUTION_REPORT.md`.

### Blocker 2: No Runtime Permission Requests

**Status:** `AndroidManifest.xml` declares all permissions but `MainActivity.kt` has no `ActivityCompat.requestPermissions()` calls.  
**Impact:** App will silently fail to receive GPS updates on Android 6.0+. Notifications suppressed on Android 13+.  
**Required Action:** Implement runtime permission request flow for `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, and `POST_NOTIFICATIONS`.

### Blocker 3: Journey State Not Recovered on App Restart

**Status:** Foreground service uses `START_NOT_STICKY`. Active journey stored in Room but service not auto-restarted.  
**Impact:** If Android kills the app (low memory, battery optimization), GPS tracking stops without warning. Passenger stops receiving alerts.  
**Required Action:** Migrate to `START_REDELIVER_INTENT` with journey recovery logic, or implement `BootReceiver` for restart.

---

## 5. CONDITIONS FOR SUPERVISED PILOT

A supervised pilot test is safe under these conditions:

| Condition | Rationale |
|:---|:---|
| Testers grant permissions manually via ADB | Bypasses missing runtime permission UI |
| Testers keep app in foreground during journey | Avoids service kill from battery optimization |
| Testers understand app is not official Railways product | Regulatory compliance (LIM-14) |
| Testers understand disruption data is simulated/reported | No live railway feed (LIM-01) |
| Backend server running and reachable from device | Required for route calculation, disruption data |
| Test on Mumbai suburban train (CR or WR corridor) | Real GPS conditions validate Journey Guardian |
| Testers report any unexpected behavior | Field validation feedback loop |

### Manual Permission Grant Commands

```bash
adb shell pm grant com.rawialert android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.rawialert android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant com.rawialert android.permission.ACCESS_BACKGROUND_LOCATION
adb shell pm grant com.rawialert android.permission.POST_NOTIFICATIONS
```

---

## 6. WHAT WAS VALIDATED

| Area | Method | Confidence |
|:---|:---|:---|
| GPS accuracy filtering (50m threshold) | Automated test | HIGH |
| Arrival latch with accuracy guard | Automated test + bug fix | HIGH |
| Missed stop detection (3 consecutive overshoots) | Automated test | HIGH |
| Wrong direction detection (4 divergence readings) | Automated test | HIGH |
| Haversine distance accuracy | Automated test | HIGH |
| Graph topology (55 stations, 2 corridors) | Automated test | HIGH |
| Disruption application (delay + block) | Automated test | HIGH |
| Alternative routing via interchanges | Automated test | HIGH |
| Dynamic confidence scoring | Automated test | HIGH |
| Rate limiting (30/min/IP) | Automated test | HIGH |
| Sybil defense (3 devices/IP cap) | Automated test | HIGH |
| Bayesian corroboration | Automated test | HIGH |
| Spatial validation (2.5 km) | Automated test | HIGH |
| Input validation (SQL injection, fuzzing) | Automated test | HIGH |
| Offline data seeding (20 stations) | Code review | MEDIUM |
| Data freshness indication | Code review | MEDIUM |
| Cache preservation on failure | Code review | MEDIUM |
| Safety invariant (no track walking) | Automated test | HIGH |

---

## 7. WHAT WAS NOT VALIDATED

| Area | Reason | Risk |
|:---|:---|:---|
| Physical GPS behavior on train | No device | HIGH |
| Battery consumption during journey | No device | MEDIUM |
| Foreground service under Doze/OEM killers | No device | HIGH |
| Haptic feedback in crowded train | No device | LOW |
| Android 13+ notification permission dialog | Not implemented | HIGH |
| Multi-user concurrent load | Not tested | LOW (pilot scale) |
| Live railway data integration | Not available | MEDIUM |
| Adjacent track false arrival (LIM-12) | Architecture limitation | MEDIUM |

---

## 8. RECOMMENDED NEXT STEPS

### For Supervised Pilot (Immediate)

1. Connect physical Android device (Android 10+ recommended)
2. Install APK: `adb install android/app/build/outputs/apk/debug/app-debug.apk`
3. Grant permissions via ADB commands above
4. Start backend server: `uvicorn app.main:app --host 0.0.0.0 --port 8000`
5. Execute test plan from `V1_PHYSICAL_DEVICE_EXECUTION_REPORT.md`
6. Record GPS behavior, battery consumption, and service stability

### For V1.1 (Pre-Public Release)

1. Implement runtime permission request UI in MainActivity
2. Migrate to `START_REDELIVER_INTENT` with journey recovery
3. Integrate Google Play Integrity API (replace placeholder attestation)
4. Restrict CORS origins for production
5. Add certificate pinning
6. Migrate rate limiting to Redis
7. Add corridor-aware route progression validation (LIM-12)

---

## 9. DELIVERABLE CROSS-REFERENCE

| Document | Status |
|:---|:---:|
| `V1_FIELD_VALIDATION_MASTER_REPORT.md` | ✅ Created |
| `V1_REMAINING_LIMITATIONS_TRIAGE.md` | ✅ Created |
| `V1_PHYSICAL_DEVICE_EXECUTION_REPORT.md` | ✅ Created |
| `V1_JOURNEY_GUARDIAN_VALIDATION.md` | ✅ Created |
| `V1_DISRUPTION_ENGINE_VALIDATION.md` | ✅ Created |
| `V1_OFFLINE_FIELD_VALIDATION.md` | ✅ Created |
| `V1_SECURITY_AND_PRIVACY_REVIEW.md` | ✅ Created |
| `V1_PERFORMANCE_AND_BATTERY_REPORT.md` | ✅ Created |
| `V1_END_TO_END_SCENARIO_RESULTS.md` | ✅ Created |
| `V1_PILOT_READINESS_DECISION.md` | ✅ This document |
| `V1_DEVELOPMENT_MASTER_TRACKER.md` | ✅ Updated |
| `V1_KNOWN_LIMITATIONS.md` | ✅ Updated |

---

## 10. SIGN-OFF

**Assessment:** V1.0 is conditionally ready for supervised pilot testing. Core algorithms are sound, well-tested, and a critical GPS accuracy bug was discovered and fixed during this validation. Physical device testing and runtime permission implementation are required before any unsupervised deployment.

**Recommendation:** Proceed to supervised pilot on Mumbai suburban train with informed testers, manual ADB permission grants, and backend server running on accessible network.
