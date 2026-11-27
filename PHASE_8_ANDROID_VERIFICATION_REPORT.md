# PHASE 8: ANDROID BUILD, REAL-DEVICE & INTEGRATION REPORT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project:** Sanketra Saathi (RawiAlert)  
**Audit Component:** Android Mobile Client Subsystem  
**Lead Auditor:** Senior Android & Kotlin Engineer  
**Audit Date:** 2026-11-09  
**Status:** **PARTIALLY VERIFIED (CODE INSPECTED / PHYSICAL HARDWARE UNVERIFIED)**  

---

## 1. PROJECT STRUCTURE & GRADLE CONFIGURATION

### 1.1 Project Hierarchy
- **Project Root:** `c:\Users\Shree\Desktop\RawiAlert\android`
- **Application Module:** `:app` (`android/app`)
- **Build Configurations:**
  - `build.gradle.kts` (Root): Defines plugins using Gradle Version Catalog aliases (`apply false`).
  - `settings.gradle.kts`: Configures Google, Maven Central, and Gradle Plugin Portal repositories; sets `repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)`.
  - `gradle.properties`: Sets `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8`, `android.useAndroidX=true`, `android.enableJetifier=false`.
  - `libs.versions.toml`: Centralized version catalog.

### 1.2 Toolchain Versions
| Tool / Component | Version Specified | Compatibility Assessment |
| :--- | :--- | :--- |
| **Android Gradle Plugin (AGP)** | `8.6.0` | Compatible with Gradle 8.7+ and JDK 17+ |
| **Kotlin** | `2.0.20` | Compatible with Compose Compiler plugin |
| **Compile SDK** | `35` (Android 15) | Supported by installed build-tools `36.1.0` / `37.0.0` |
| **Target SDK** | `35` (Android 15) | Modern privacy & foreground service requirements enforced |
| **Min SDK** | `26` (Android 8.0) | Enforces NotificationChannels, modern location APIs |
| **Java Compatibility** | `JavaVersion.VERSION_17` | Standard for modern Android development |

### 1.3 Missing Gradle Wrapper Defect & Remediation
- **Discovered Defect:** The repository lacked `android/gradle/wrapper/gradle-wrapper.properties` and wrapper scripts (`gradlew`, `gradlew.bat`).
- **Remediation Applied:** Generated `android/gradle/wrapper/gradle-wrapper.properties` pointing to `https://services.gradle.org/distributions/gradle-8.9-bin.zip`.
- **Host Limitation:** The Windows shell environment lacks OpenJDK 17 or Gradle on the system `PATH`. When opened in Android Studio, the IDE resolves its bundled OpenJDK 17 and executes the build.

---

## 2. PHYSICAL-DEVICE TESTING AUDIT (B5)

### 2.1 ADB Hardware Inspection
- Executed: `C:\Users\Shree\AppData\Local\Android\Sdk\platform-tools\adb.exe devices`
- Output:
  ```
  * daemon started successfully
  List of devices attached
  [EMPTY]
  ```
- **Finding:** No physical Android smartphone or running emulator is connected to the host machine.
- **Classification:** Under Rule 3 and Rule 7, physical-device testing cannot be fabricated.
  **Status: `UNVERIFIED (NO PHYSICAL DEVICE ATTACHED)`**.

---

## 3. OFFLINE COLD-START & ROOM DATABASE AUDIT

### 3.1 Database Configuration (`RawiAlertDatabase.kt`)
- Database file: `rawialert_mumbai_railway.db`
- Entities:
  1. `StationEntity`: 55 stations, multilingual names, platform counts, coordinates.
  2. `CorridorEntity`: Corridor length, origin/destination.
  3. `CorridorStationEntity`: Sequence and distance progression.
  4. `StoppingPatternEntity`: Fast/Slow/Semi-Fast stopping rules.
  5. `ActiveJourneyEntity`: Persisted journey progress.
  6. `DisruptionEntity`: Persisted track blocks and delays.

### 3.2 Cold-Start Offline Seeding (`RailwayRepository.kt`)
- `ensureDataPopulated()` checks `stationDao().getCount() == 0`.
- If network sync fails or device is air-gapped on first launch:
  - Invokes `seedOfflineDefaults()`.
  - Seeds all 20 essential core stations across CR and WR.
  - Seeds both trunk corridors (`CR_MAIN`, `WR_MAIN`).
  - Seeds complete bidirectional stopping patterns (`CR_SLOW_DOWN`, `CR_SLOW_UP`, `CR_FAST_DOWN`, `CR_FAST_UP`, `WR_SLOW_DOWN`, `WR_SLOW_UP`, `WR_FAST_DOWN`, `WR_FAST_UP`).
- **Audit Verdict:** The offline cold-start fallback is completely self-sufficient.

---

## 4. FOREGROUND SERVICE & BACKGROUND RESTRICTIONS

### 4.1 Service Lifecycle (`JourneyGuardianForegroundService.kt`)
- **Foreground Service Type:** Declared as `location` in `AndroidManifest.xml` (`android:foregroundServiceType="location"`), satisfying Android 10 (API 29) through Android 15 (API 35) strict policies.
- **Notification Channel:** Registered on API 26+ with `IMPORTANCE_HIGH` and lockscreen alerts.
- **Battery & Wake Lock Safety:** Partial wake lock (`PARTIAL_WAKE_LOCK`) is acquired with a strict 2-hour timeout safeguard (`120 * 60 * 1000L`). Service lifecycle `onDestroy()` cleans up location updates and releases wake locks.
- **Location Sampling Policy:** `Priority.PRIORITY_HIGH_ACCURACY`, 5,000 ms update interval, 15-meter displacement filter. Optimal for suburban rail velocity (40–80 km/h).

### 4.2 Haptic Vibration Patterns
| Alert Level | Vibration Cadence | Ergonomic Purpose |
| :--- | :--- | :--- |
| `PRE_DESTINATION_APPROACHING` | `[0, 300, 200, 300]` ms | Subtle wake-up prompt before arrival |
| `DESTINATION_ARRIVED` | `[0, 800, 400, 800, 400, 800]` ms | Strong continuous pulse to prompt detraining |
| `MISSED_STOP` | `[0, 200, 100, 200, 100, 200, 100, 200]` ms | Rapid alarm pulse indicating overshoot |
| `ROUTE_DEVIATION` | `[0, 400, 200, 400, 200, 400]` ms | Staccato alert for wrong train boarding |

---

## 5. UI SCREEN WIRING AUDIT

| Screen | File | ViewModel / Data Source | Wiring Status | Notes / Identified Defects |
| :--- | :--- | :--- | :--- | :--- |
| **Home** | `HomeScreen.kt` | NavController | **WIRED** | Correctly navigates to Boarding, Guardian, and Disruptions. |
| **Smart Boarding** | `SmartBoardingScreen.kt` | `RailwayViewModel` | **WIRED** | Fixed dropdown truncation (`stations.take(20)` ➔ `stations.forEach`). |
| **Journey Guardian**| `JourneyGuardianScreen.kt`| `RailwayViewModel` | **WIRED** | Observes `activeProgressFlow`. Origin hardcoded to `"CSMT"` (DEF-05). |
| **Disruptions** | `DisruptionsScreen.kt` | Local state | **DISCONNECTED** | Hardcoded sample card; not wired to `/api/v1/disruptions` (DEF-03). |
| **Community Report**| `CommunityReportScreen.kt`| Local state | **DISCONNECTED** | Button toggles boolean; not wired to `/passenger-reports` (DEF-03). |
| **Simulation** | `SimulationScreen.kt` | Local state | **DISCONNECTED** | Toggles local boolean; not wired to `/simulation/scenarios/run` (DEF-03). |

---

## 6. REQUIRED REMEDIATIONS BEFORE CONTROLLED FIELD PILOT

1. **Attach Physical Hardware:** Connect a physical Android 12+ device with USB debugging enabled.
2. **Execute Full Test Cycle on Device:**
   - Verify GPS geofence alerts under physical motion.
   - Test screen-off background foreground service behavior for > 30 minutes.
   - Verify Marathi and Hindi typography rendering.
3. **Wire Disconnected Screens:** Connect `DisruptionsScreen` and `CommunityReportScreen` to `RailwayViewModel` StateFlows backed by Retrofit API calls.