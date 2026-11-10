# V1.0 Physical Device Test Plan

## Product: Sanketra Saathi (संकेत साथी)
## Repository: RawiAlert
## Version: V1.0 Pilot Readiness
## Date: 2026-11-10

---

## 1. SCOPE

This document defines the empirical physical device test protocol for validating
Sanketra Saathi V1.0 on real Android hardware along Mumbai suburban railway corridors.

> [!IMPORTANT]
> This plan documents what MUST be tested on a physical device.
> Do NOT fabricate device test results.

---

## 2. DEVICE REQUIREMENTS

| Parameter | Minimum | Recommended |
|-----------|---------|-------------|
| Android Version | 8.0 (API 26) | 13+ (API 33+) |
| GPS | Required | A-GPS + GLONASS |
| RAM | 2 GB | 4 GB+ |
| Storage | 50 MB free | 100 MB+ free |
| Network | Optional (offline-first) | WiFi for initial sync |

**ADB Connection Status:** ⚠ NOT VERIFIED — no physical device connected during development.

---

## 3. TEST CORRIDORS

### Corridor A: Central Railway — CSMT to Thane
- **Distance:** ~34 km
- **Key stations:** CSMT, Dadar, Kurla, Ghatkopar, Vikhroli, Kanjurmarg, Bhandup, Mulund, Thane
- **Fast/Slow differentiation:** Critical — fast trains skip Vikhroli, Kanjurmarg, Bhandup, Nahur

### Corridor B: Western Railway — Churchgate to Andheri
- **Distance:** ~18 km
- **Key stations:** Churchgate, Mumbai Central, Dadar (WR), Bandra, Andheri
- **Fast/Slow differentiation:** All WR stations in offline set receive slow service

---

## 4. TEST SCENARIOS

### TC-01: Cold Start Without Internet
1. Enable airplane mode before launching app
2. Launch Sanketra Saathi
3. Verify: Station list populates from Room (20 offline stations)
4. Verify: Smart Boarding screen loads with station dropdowns
5. Verify: No crash, no blank screen

### TC-02: Smart Boarding — Fast Train Warning
1. Select Service: `CR_FAST_DOWN`
2. Select Origin: `CSMT`
3. Select Destination: `NHU` (Nahur — fast skip station)
4. Tap "Verify Boarding"
5. **Expected:** RED warning — "This fast service does NOT stop at Nahur"

### TC-03: Smart Boarding — Slow Train Safe
1. Select Service: `CR_SLOW_DOWN`
2. Select Origin: `CSMT`
3. Select Destination: `NHU` (Nahur)
4. Tap "Verify Boarding"
5. **Expected:** GREEN confirmation — "Service halts at Nahur"

### TC-04: Journey Guardian — GPS Tracking CSMT to Thane
1. Ensure location permissions granted
2. Set Origin: `CSMT`, Destination: `TNA` (Thane)
3. Tap "Start Journey Guardian"
4. Board CSMT-bound slow train
5. Verify: Foreground notification appears
6. Verify: Distance updates as train moves
7. Verify: PRE_DESTINATION alert at ~2 km from Thane
8. Verify: DESTINATION_ARRIVED alert within 800m of Thane
9. Verify: Notification persists with screen off

### TC-05: Journey Guardian — Missed Stop Detection
1. Set Destination: `GC` (Ghatkopar)
2. Intentionally travel past Ghatkopar toward Vikhroli
3. **Expected:** MISSED_STOP alert when distance begins increasing

### TC-06: Disruption Screen — Online Fetch
1. Connect to WiFi
2. Navigate to Disruptions tab
3. Verify: Disruptions load from backend (may be empty in normal operation)
4. Verify: "All corridors operating on schedule" message if no disruptions

### TC-07: Community Report Submission
1. Connect to WiFi
2. Navigate to Reports tab
3. Select station: `DR` (Dadar CR)
4. Select category: `OVERCROWDING`
5. Enter description: "Heavy crowd on platform 3"
6. Tap Submit
7. **Expected:** Report submitted with PENDING status
8. Verify: Report appears in feed

### TC-08: Simulation Engine
1. Navigate to Simulation tab
2. Tap "Run Simulation"
3. **Expected:** Kanjurmarg-Bhandup scenario loads
4. Verify: Blocked tracks, delayed sections, cascading effects displayed
5. Verify: Verified facts vs simulated assumptions clearly separated
6. Tap "Reset" — simulation cleared

### TC-09: Offline Resilience During Journey
1. Start journey guardian (WiFi on)
2. Turn off WiFi mid-journey
3. Verify: GPS tracking continues uninterrupted
4. Verify: Station data still accessible
5. Verify: Disruptions show "[CACHED]" badge
6. Turn WiFi back on
7. Verify: Disruptions refresh from backend

### TC-10: Battery and Performance
1. Monitor battery drain during 30-min GPS tracking session
2. **Target:** < 5% battery drain per 30 minutes
3. Monitor RAM usage in Developer Options
4. **Target:** < 150 MB resident set

---

## 5. BLOCKER STATUS

| Blocker | Status | Notes |
|---------|--------|-------|
| Physical device connected via ADB | ❌ NOT AVAILABLE | No device connected during development |
| Debug APK built | ⏳ PENDING | `assembleDebug` required after `compileDebugKotlin` |
| Backend server accessible from device | ⏳ PENDING | Need `adb reverse tcp:8000 tcp:8000` |

---

## 6. SIGN-OFF

Physical device testing MUST be performed by a human tester traveling on Mumbai local trains.
Automated emulator tests cannot validate GPS behavior in moving vehicles.

| Tester | Corridor | Date | Result |
|--------|----------|------|--------|
| _(pending)_ | CR: CSMT→Thane | _(pending)_ | _(pending)_ |
| _(pending)_ | WR: Churchgate→Andheri | _(pending)_ | _(pending)_ |
