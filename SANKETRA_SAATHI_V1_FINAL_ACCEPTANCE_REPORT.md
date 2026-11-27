# SANKETRA SAATHI V1.0 — FINAL INDEPENDENT ACCEPTANCE REPORT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project Name:** Sanketra Saathi (संकल्प / संकेत - संकेतसाथी)  
**Historical Codename:** RawiAlert  
**Audit Stage:** Phase 8 — Independent Verification & Final Acceptance Gate  
**Date:** 2026-11-09  
**Final Acceptance Verdict:** **VERDICT B — APPROVED FOR SUPERVISED DEMONSTRATION ONLY**  

---

## 1. PROJECT OVERVIEW & AUDIT TRAJECTORY

Sanketra Saathi is an offline-first, disruption-aware passenger assistance platform engineered for the Mumbai Suburban Railway Network. Its mission is to empower commuters with deterministic boarding verification (Fast/Slow skips), autonomous on-device geofenced journey guardian alerts, disruption-aware multi-modal rerouting, and corroborated community incident reporting.

The engineering verification trajectory spanning all eight audit phases is summarized below:

```
┌────────────────────────────────────────────────────────────────────────────────────────┐
│ Phase 1 & 2: Architectural Scaffolding & Critical Algorithmic Defect Fixes              │
│ Phase 3: Android Integration, Missing Test Catalog & Offline Seeding Fix                │
│ Phase 4: 55-Station Dataset Authenticity, Monotonicity & Zero Track-Walking Safety      │
│ Phase 5: Security, Zero Server Location Tracking & Sybil Deduplication Defense          │
│ Phase 6: 8/8 E2E Scenarios Automated, Multi-Incident Stress & Sub-15ms Latencies       │
│ Phase 7: Preliminary Feature Verification Matrix & Synthesis                           │
│ Phase 8: Independent Adversarial Reproduction, Defect Triage & Final Acceptance Gate   │
└────────────────────────────────────────────────────────────────────────────────────────┘
```

---

## 2. FINAL ACCEPTANCE GATES EVALUATION (G1 TO G10)

| Gate | Acceptance Criteria | Evidence / Empirical Result | Gate Verdict |
| :--- | :--- | :--- | :--- |
| **G1: Repository Integrity** | Clean tree, complete commit history, pinned dependencies, zero committed secrets. | Clean git working tree; all 6 historical commits verified; zero plaintext credentials found. | **PASS** |
| **G2: Android Build** | Complete Gradle project structure, AGP/Kotlin compatibility, buildable configuration. | Source architecture verified; `gradle-wrapper.properties` created; CLI build blocked by missing JDK 17 on Windows PATH. | **CONDITIONAL PASS** |
| **G3: Android Critical Functionality** | Foreground service, Room database, on-device geofencing, physical hardware verification. | Algorithmic twin 100% verified (6/6 tests); physical device testing **UNVERIFIED** (0 devices connected to `adb`). | **PARTIALLY VERIFIED** |
| **G4: Railway Data Provenance** | Authenticated station codes, coordinates, distances, stopping patterns, and simulation assumptions. | 55 stations authenticated; distances monotonic across CR (53.8 km) and WR (59.9 km); verified facts explicitly delineated. | **PASS** |
| **G5: Boarding & Journey Correctness** | Accurate Fast/Slow skip alerts, origin skip rejection, direction sequence enforcement. | Verified in `test_smart_boarding.py` and `test_e2e_scenarios.py` (Scenarios A, B, C, D). | **PASS** |
| **G6: Disruption Routing Correctness** | Directional track excision, multi-modal routing, zero unauthorized track walking. | Injected 10 simultaneous blocks; solved in 8.55 ms; 100% route directions exclude track walking. | **PASS** |
| **G7: Security & Privacy** | Zero live location tracking on server, input fuzzing resilience, Sybil defense. | Location privacy certified (zero server tracking); SQL injection sanitized; Play Integrity needed for open public release. | **CONDITIONAL PASS** |
| **G8: End-to-End Reproducibility** | Full automated reproduction of all 8 E2E scenarios and unit test suites. | 41/41 tests pass reproducibly (35 backend tests, 6 Android mirror tests); 8/8 E2E scenarios pass. | **PASS** |
| **G9: Performance & Scalability** | Boarding $< 20\text{ ms}$, search $< 50\text{ ms}$, routing $< 50\text{ ms}$, stress $< 100\text{ ms}$. | Boarding: 0.046 ms; Search: 16.69 ms; Routing: 5.68 ms; 10-incident stress: 8.55 ms. | **PASS** |
| **G10: Operational Safety & Clarity** | Clear distinction of unofficial data, no track-walking advice, trilingual localization. | Trilingual strings verified (English, Hindi, Marathi); demonstration source labels enforced; zero track walking. | **PASS** |

---

## 3. FINAL ACCEPTANCE VERDICT

### **FINAL VERDICT: VERDICT B — APPROVED FOR SUPERVISED DEMONSTRATION ONLY**

### Decisive Audit Justification:
1. **Why Not Verdict C (Not Approved)?**
   - The algorithmic foundations, railway datasets, graph routing topologies, privacy guarantees, and backend services are mathematically correct, exceptionally fast (sub-17ms), and 100% verified by reproducible automated test suites (41/41 passed).
2. **Why Not Verdict A (Approved for Controlled Field Pilot)?**
   - Under Section 15 and Rule 3 of the Master Audit Specification:
     *"A report-only verification without physical-device testing cannot receive Verdict A. If no physical device is available, mark physical-device validation UNVERIFIED."*
   - Because `adb devices` showed zero connected physical Android hardware in this session, physical-device telemetry, real-world GPS motion, and physical screen-off battery endurance could not be verified on actual hardware.
   - Additionally, the Android UI screens for Disruptions, Reports, and Simulation are currently standalone mock demonstrations in Compose and must be wired to the backend API before commuters can participate in an uncontrolled field pilot.

---

## 4. DEFECT SUMMARY & KNOWN LIMITATIONS

1. **DEF-01 (Severity P1):** OpenJDK 17 is not present in the Windows system `PATH`. Standalone `./gradlew assembleDebug` cannot be invoked from this shell; building requires opening the project in Android Studio.
2. **DEF-02 (Severity P1):** Physical Android device was unavailable during this audit session; real-device GPS field testing remains unverified.
3. **DEF-03 (Severity P2):** Android screens for Community Reports, Disruptions, and Simulation use local Compose state rather than live Retrofit API calls to the backend.
4. **DEF-05 (Severity P2):** `JourneyGuardianScreen.kt` hardcodes the journey origin to `"CSMT"`.
5. **DEF-06 (Severity P2):** Open REST reporting endpoint lacks hardware attestation (Google Play Integrity API), creating potential vulnerability to scripted bots spoofing client IDs.

---

## 5. PRACTICAL PATHWAY & IMMEDIATE NEXT STEPS

The developer should proceed along the **Supervised Commuter Demonstration** pathway:

### Step 1: Execute Supervised Demonstration (Immediate)
- Deploy backend via `uvicorn app.main:app --host 0.0.0.0 --port 8000`.
- Open Android project in Android Studio Ladybug/Koala.
- Run app on an Android Studio Emulator (API 34/35).
- Demonstrate:
  - Smart Boarding fast-train skip alert (CSMT to Nahur on `CR_FAST_DOWN`).
  - Offline Journey Guardian autonomous geofencing.
  - Multi-station disruption rerouting via Ghatkopar Metro Line 1.
  - Trilingual language switching (English, Hindi, Marathi).

### Step 2: Clear Remaining Gates for Controlled Field Pilot (Path to Verdict A)
1. **Connect Physical Hardware:** Connect a physical Android 12+ smartphone via USB debugging and execute field walks along Central and Western railway platforms.
2. **Wire Disconnected UI Screens:** Connect `CommunityReportScreen` and `DisruptionsScreen` to `RailwayViewModel` StateFlows.
3. **Add Origin Station Picker:** Update `JourneyGuardianScreen.kt` to allow commuters to select their actual departure station.
4. **Integrate Play Integrity & Rate Limiting:** Add device attestation on report submission before public release.