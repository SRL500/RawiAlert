# PHASE 8: COMPREHENSIVE DEFECT REGISTER

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project:** Sanketra Saathi (RawiAlert)  
**Audit Phase:** Phase 8 — Independent Verification & Acceptance Triage  
**Date:** 2026-11-09  

---

## 1. DEFECT SEVERITY CRITERIA

- **P0 — Critical:** Could cause serious passenger harm, fundamentally incorrect route or boarding guidance, or severe security/privacy exposure.
- **P1 — High:** Critical feature fails, major railway data error, Android journey monitoring unreliable, disruption guidance materially misleading, or unverified hardware testing.
- **P2 — Medium:** Non-critical functionality failure, inconsistent UI behavior, recoverable synchronization or performance issue.
- **P3 — Low:** Minor UI defect, documentation issue, cosmetic inconsistency.

---

## 2. DEFECT LOG & TRIAGE MATRIX

| Defect ID | Severity | Category | Description & Reproduction | Component | Remediation Status | Pilot Blocker? |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | **P1** | Build | **Missing Gradle Wrapper & JDK on Host PATH:** Repository lacked `gradle-wrapper.properties` (fixed), and host Windows environment lacks OpenJDK 17 on system PATH, preventing headless `./gradlew assembleDebug`. | Build Toolchain | **MITIGATED** (Wrapper created; requires JDK on host PATH) | **YES (for CI/CD build)** |
| **DEF-02** | **P1** | Hardware | **Zero Physical Android Device Connected:** `adb devices` returns empty list. Cannot execute physical-device field testing in this session. | Mobile Client | **OPEN** (Requires physical phone connected via USB) | **YES (Blocks Verdict A)** |
| **DEF-03** | **P2** | Integration | **Android UI Screens Disconnected from REST APIs:** `CommunityReportScreen`, `DisruptionsScreen`, and `SimulationScreen` use local in-memory Compose state instead of calling backend endpoints. | Android UI / Network | **OPEN** (Requires Retrofit wiring in V1.1) | **NO (Acceptable for Demo)** |
| **DEF-04** | **P2** | UI / Data | **Dropdown Truncated at 20 Stations:** `SmartBoardingScreen.kt` had `stations.take(20)`, hiding stations 21–55 from the dropdown. | Android UI | **RESOLVED** (Changed to `stations.forEach`) | **NO (Resolved)** |
| **DEF-05** | **P2** | UX | **Journey Guardian Origin Hardcoded to CSMT:** `JourneyGuardianScreen.kt` starts tracking with origin hardcoded to `"CSMT"`, lacking an origin station picker. | Android UI | **OPEN** (Requires origin dropdown addition in V1.1) | **NO (Acceptable for Demo)** |
| **DEF-06** | **P2** | Security | **Sybil Scripting Risk on Open REST API:** In `corroboration_service.py`, `distinct_clients` prevents duplicate reports from the same ID, but scripted bots can synthesize distinct arbitrary `client_id` strings from one IP. | Backend Security | **OPEN** (Requires Google Play Integrity before public launch) | **NO (Safe for Supervised Demo)** |
| **DEF-07** | **P3** | Safety / UX | **Disruption Source Labeling Implied Live Official Telemetry:** `DisruptionsScreen.kt` labeled sample card as "Official Central Railway Operation Control". | Android UI | **RESOLVED** (Changed to "Simulated Control Room Feed") | **NO (Resolved)** |

---

## 3. DEFECT SUMMARY BY SEVERITY

- **P0 (Critical):** 0
- **P1 (High):** 2 (DEF-01, DEF-02)
- **P2 (Medium):** 4 (DEF-03, DEF-04 [Resolved], DEF-05, DEF-06)
- **P3 (Low):** 1 (DEF-07 [Resolved])

### Impact on Final Verdict
Because DEF-02 represents uncompleted physical-device validation, **VERDICT A (Controlled Field Pilot) cannot be issued**.
The platform satisfies all criteria for **VERDICT B (Approved for Supervised Demonstration Only)**.