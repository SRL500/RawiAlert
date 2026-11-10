# SANKETRA SAATHI (संकेत साथी) — V1.0 IMPLEMENTATION ROADMAP

**Product Name:** Sanketra Saathi (संकेत साथी)  
**Historical Repository Codename:** RawiAlert  
**Target Milestone:** V1.0 Pilot Readiness  
**Lead Architecture Team:** Senior Product Engineering Team  

---

## 1. Roadmap Architecture

The implementation follows a strictly phased engineering methodology to transition the Sanketra Saathi system from an audited engineering prototype to a fully integrated, physically testable, reliable product.

```mermaid
flowchart TD
    M1["Milestone 1: Build Pipeline & Environment (DEF-01)"] --> M2["Milestone 2: Android-Backend Integration (DEF-03)"]
    M2 --> M3["Milestone 3: Journey Guardian Improvements (DEF-05)"]
    M3 --> M4["Milestone 4: Passenger Report Security (DEF-06)"]
    M4 --> M5["Milestone 5: Railway Data & Disruption Lifecycle"]
    M5 --> M6["Milestone 6: UI/UX Product Refinement (DEF-04, DEF-07)"]
    M6 --> M7["Milestone 7: Offline-First Reliability Verification"]
    M7 --> M8["Milestone 8: Automated Regression Suite (41 Tests + Additions)"]
    M8 --> M9["Milestone 9: Physical & Supervised Device Validation (DEF-02)"]
    M9 --> M10["Milestone 10: Release & Deployment Preparation"]
```

---

## 2. Milestone Detailed Specifications

### Milestone 1: Development Environment and Build Pipeline (DEF-01)
- Install Eclipse Temurin OpenJDK 17 in user environment.
- Bootstrap `gradlew.bat` and `gradle-wrapper.jar` for Gradle 8.9.
- Verify Android SDK (`platforms/android-36.1` and `build-tools/36.1.0`).
- Execute Gradle configuration check, clean assemble or compile check.
- Deliver `DEVELOPMENT_SETUP.md` and `BUILD_VERIFICATION_REPORT.md`.

### Milestone 2: Complete Android-Backend Integration (DEF-03)
- Create or complete ViewModels for `CommunityReportScreen`, `DisruptionsScreen`, and `SimulationScreen`.
- Wire `RetrofitRailwayApi` calls through `RailwayRepository` to Room caching.
- Implement loading states, error dialogs, empty states, and offline fallbacks.
- Deliver `V1_ANDROID_BACKEND_INTEGRATION_REPORT.md`.

### Milestone 3: Journey Guardian Improvements (DEF-05)
- Replace hardcoded CSMT origin in `JourneyGuardianScreen.kt` with dynamic origin selector.
- Enforce origin != destination validation, corridor assignment, and service pattern compatibility.
- Harden GPS geofencing state machine with hysteresis, accuracy thresholding (60m), and state persistence.

### Milestone 4: Passenger Report Security (DEF-06)
- Implement server-side client rate-limiting and duplicate submission guards in FastAPI.
- Add app attestation token verification schema (simulated/Play Integrity header).
- Enforce spatial bounding and timestamp plausibility checks in Bayesian corroboration.
- Deliver `V1_SECURITY_REMEDIATION_REPORT.md`.

### Milestone 5: Railway Data and Disruption Integration
- Maintain 55-station V1.0 scope with verified provenance.
- Ingest and classify disruptions: Official Announcements, Corroborated Reports, Unverified Reports, and Historical Simulations.
- Multi-modal transfer verification (zero unauthorized track walking).
- Deliver `V1_RAILWAY_DATA_INTEGRATION_REPORT.md`.

### Milestone 6: UI/UX Product Refinement
- Ensure one-handed commuter ergonomics.
- Ensure trilingual parity across English, Hindi, and Marathi.
- Clearly badge information provenance (Live, Cached, Simulated).

### Milestone 7: Offline-First Reliability
- Validate complete cold-start launch without internet.
- Prepopulate Room database with all 55 stations, 2 corridors, and 9 service patterns.
- Deliver `V1_OFFLINE_RELIABILITY_REPORT.md`.

### Milestone 8: Automated Testing and Regression
- Run all 35 backend tests and 6 Android algorithmic tests.
- Add new tests for ViewModels, rate-limiting, and UI integration.
- Deliver `V1_TEST_AND_REGRESSION_REPORT.md`.

### Milestone 9: Physical and Supervised Device Validation (DEF-02)
- Re-check ADB connection for real hardware or emulator.
- Document real device test protocol along CSMT–Thane and Churchgate–Andheri lines.
- Deliver `V1_PHYSICAL_DEVICE_TEST_PLAN.md`.

### Milestone 10: Release and Deployment Preparation
- Finalize production server configurations, Docker/systemd configs, and health checks.
- Audit privacy disclosures, permissions, and create `V1_KNOWN_LIMITATIONS.md`.
- Deliver `V1_RELEASE_PREPARATION_REPORT.md`.
