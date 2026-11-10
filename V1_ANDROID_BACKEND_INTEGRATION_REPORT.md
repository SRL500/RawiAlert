# SANKETRA SAATHI — V1.0 ANDROID-BACKEND INTEGRATION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Report Date:** 2026-11-10

---

## 1. Architecture Overview

```
┌─────────────────────────────────┐
│ Compose UI Screens              │
│ (Home, SmartBoarding, Journey,  │
│  Disruptions, Community, Sim)   │
└──────────┬──────────────────────┘
           │ StateFlow
┌──────────▼──────────────────────┐
│ RailwayViewModel                │
│ (AndroidViewModel + coroutines) │
└──────────┬──────────────────────┘
           │ suspend functions
┌──────────▼──────────────────────┐
│ RailwayRepository               │
│ (Retrofit API + Room DB cache)  │
└──────┬───────────┬──────────────┘
       │           │
┌──────▼──────┐ ┌──▼──────────────┐
│ Room/SQLite │ │ Retrofit + OkHttp│
│ (Offline)   │ │ (Backend API)    │
└─────────────┘ └─────────────────┘
```

---

## 2. API Endpoints (Retrofit)

| Method | Endpoint | DTO Request | DTO Response | Module |
|:---|:---|:---|:---|:---|
| GET | `stations` | - | `List<StationDto>` | Core |
| GET | `corridors` | - | `List<CorridorDto>` | Core |
| POST | `services/verify-boarding` | `BoardingVerificationRequestDto` | `BoardingVerificationResponseDto` | Smart Boarding |
| GET | `disruptions` | - | `List<DisruptionDto>` | Disruptions |
| POST | `routes/alternatives` | `AlternativeRouteRequestDto` | `AlternativeRouteResponseDto` | Disruptions |
| POST | `passenger/reports` | `PassengerReportRequestDto` | `PassengerReportResponseDto` | Passenger Intelligence |
| GET | `passenger/reports/feed` | - | `List<PassengerReportResponseDto>` | Passenger Intelligence |
| GET | `simulation/scenarios` | - | `List<SimulationScenarioDto>` | Simulation |
| POST | `simulation/run` | `SimulationRunRequestDto` | `SimulationResultResponseDto` | Simulation |

---

## 3. BuildConfig Environment Switching

```kotlin
// build.gradle.kts
debug {
    buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8000/api/v1/\"")
}
release {
    buildConfigField("String", "API_BASE_URL", "\"https://api.sanketrasaathi.app/api/v1/\"")
}

// RailwayRepository.kt
Retrofit.Builder()
    .baseUrl(BuildConfig.API_BASE_URL)
```

- **Debug:** Points to Android emulator localhost (`10.0.2.2:8000`)
- **Release:** Points to production API endpoint (configurable)

---

## 4. Module Integration Status

### Module 1: Smart Boarding Intelligence ✅
- **API:** `POST /services/verify-boarding` → Sends origin, destination, service type
- **Response:** Whether train stops at destination, list of skipped stations, warning messages
- **ViewModel:** `verifyBoarding()` method updates `boardingResult` StateFlow
- **Screen:** `SmartBoardingScreen` — corridor selector, origin/destination dropdowns, full 55-station list
- **Offline:** `VerifyBoardingUseCase` can operate on locally cached stopping patterns

### Module 2: Offline Journey Guardian ✅
- **Service:** `JourneyGuardianForegroundService` — location tracking via foreground service
- **Use Case:** `TrackJourneyProgressUseCase` — GPS-based proximity alerts
- **GPS Filtering:** Accuracy > 50m ignored for distance tracking
- **Alerts:** NORMAL_PROGRESS → PRE_DESTINATION (2km) → ARRIVED (800m) / MISSED_STOP / ROUTE_DEVIATION
- **Screen:** `JourneyGuardianScreen` — dynamic origin/destination selectors, corridor badge
- **Offline:** Fully operational without network

### Module 3: Network Disruption Intelligence ✅
- **API:** `GET /disruptions` → Live disruptions with `source_category`
- **API:** `POST /routes/alternatives` → Alternative route calculation
- **Source Categories:** OFFICIAL, VERIFIED_FEED, PASSENGER_REPORT, HISTORICAL_SIMULATION
- **Screen:** `DisruptionsScreen` — color-coded source badges, corridor filter, alternative routing
- **Offline:** Room-cached disruptions displayed with "Offline: Showing cached data" fallback

### Module 4: Passenger Intelligence Layer ✅
- **API:** `POST /passenger/reports` — Submit reports with attestation token
- **API:** `GET /passenger/reports/feed` — Retrieve community feed
- **Security:** IP rate limiting (30/min), attestation validation, input validation
- **Screen:** `CommunityReportScreen` — category selector, station picker, description input
- **Offline:** Report queued locally, synced when online

### Module 5: Railway Network Simulation ✅
- **API:** `GET /simulation/scenarios` → Available simulation scenarios
- **API:** `POST /simulation/run` → Run simulation with results
- **Screen:** `SimulationScreen` — scenario selector, run button, impact results display
- **Scenario:** `HIST_2026_10_26_KANJURMARG_BHANDUP` (Kanjurmarg-Bhandup OHE relay)

---

## 5. Error Handling Strategy

```kotlin
// All repository methods return Result<T>
suspend fun fetchLiveDisruptions(): Result<List<DisruptionDto>> = withContext(Dispatchers.IO) {
    try {
        val response = api.getDisruptions()
        if (response.isSuccessful) {
            Result.success(response.body() ?: emptyList())
        } else {
            Result.failure(Exception("API error: ${response.code()}"))
        }
    } catch (e: Exception) {
        Result.failure(e) // Network timeout, DNS failure, etc.
    }
}
```

- **Network failures:** Caught and returned as `Result.failure()`
- **ViewModel:** Shows error message to user, falls back to cached data
- **Timeouts:** OkHttp configured with 5s connect + 5s read timeouts
- **Logging:** `HttpLoggingInterceptor` at BODY level for debug builds

---

## 6. Room Database Schema

| Entity | Key Fields | Purpose |
|:---|:---|:---|
| `StationEntity` | code, name, nameHi, nameMr, lat, lon, corridorId | Station master data |
| `CorridorEntity` | id, name, code | CR/WR corridor data |
| `StoppingPatternEntity` | serviceType, stationCode, sequenceOrder | Train stopping patterns |
| `DisruptionEntity` | id, title, description, timestamp | Cached disruptions |
| `ActiveJourneyEntity` | journeyId, origin, destination | Active journey state |

---

## 7. Data Flow: Offline-First Architecture

1. **App Start:** `ensureDataPopulated()` checks if Room has station data
2. **Empty DB:** Seeds 20 core stations (CSMT, Dadar, Thane, Andheri, etc.)
3. **Network Available:** Fetches full 55-station dataset from API, updates Room
4. **Network Unavailable:** Uses Room cache, shows "Offline" indicators
5. **Journey Tracking:** Fully local — GPS → `TrackJourneyProgressUseCase` → UI alerts
