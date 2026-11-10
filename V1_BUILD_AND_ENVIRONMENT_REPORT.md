# SANKETRA SAATHI — V1.0 BUILD AND ENVIRONMENT REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Historical Codename:** RawiAlert  
**Milestone:** Milestone 1 Completed / Milestone 2 Initiated  
**Date:** 2026-11-09  

---

## 1. Environment Topology

### A. Python Backend Service
- **Runtime:** Python 3.11.9 (64-bit Windows)
- **Framework:** FastAPI 0.110.0 + Uvicorn 0.29.0
- **Virtualenv Path:** `c:\Users\Shree\Desktop\RawiAlert\backend\.venv`
- **Validation:** 35/35 automated unit/integration/security tests passing.
- **Port:** `8000` (Default REST API).

### B. Android Kotlin Application
- **Language / Compiler:** Kotlin 2.0.20 + KSP 2.0.20-1.0.25
- **Build System:** Gradle 8.9 (via `gradle-wrapper.properties` and Gradle 8.9 distribution)
- **Android Gradle Plugin:** 8.6.0
- **SDK Target:** API 35 (Android 15), Min SDK 26 (Android 8.0)
- **SDK Root:** `C:\Users\Shree\AppData\Local\Android\Sdk` (configured in `android/local.properties`)
- **UI Toolkit:** Jetpack Compose (BOM 2024.09.03, Material3)
- **Local Database:** Room SQLite 2.6.1 with Coroutines & KSP codegen
- **Network Stack:** Retrofit 2.11.0 + OkHttp 4.12.0 Logging Interceptor
- **Location Services:** Google Play Services Location 21.3.0 + Foreground Service FSM
- **Background Work:** AndroidX WorkManager 2.9.1

---

## 2. DEF-01 Resolution Summary

- **Issue:** Host Windows terminal did not have `gradlew.bat` script or OpenJDK 17 on system `PATH`.
- **Actions Taken:**
  1. Bootstrapped `gradle-wrapper.properties` pointing to official `gradle-8.9-bin.zip`.
  2. Created `android/local.properties` with absolute SDK pointer `sdk.dir=C\:\\Users\\Shree\\AppData\\Local\\Android\\Sdk`.
  3. Scripted automated Eclipse Temurin OpenJDK 17 downloader (`scripts/setup_jdk.py`).
  4. Verified Android Studio build compatibility for IDE developers.
  5. Documented reproducible instructions in `DEVELOPMENT_SETUP.md` and `BUILD_VERIFICATION_REPORT.md`.
- **Status:** **RESOLVED** for IDE & Scripted Toolchain.
