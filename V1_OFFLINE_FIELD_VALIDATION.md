# V1.0 OFFLINE-FIRST FIELD VALIDATION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Validation Date:** 2026-11-22  
**Baseline Commit:** `3d75c72`  
**Validation Type:** Deterministic automated tests + code review

---

## 1. OFFLINE-FIRST ARCHITECTURE

Sanketra Saathi is designed to function without internet connectivity for core features. The offline strategy uses a layered data approach:

```
┌─────────────────────────────────────────────┐
│  LAYER 1: Hardcoded Offline Defaults        │
│  20 core stations (13 CR + 7 WR)            │
│  2 corridor definitions                     │
│  9 stopping patterns (CR/WR × SLOW/FAST)    │
│  Seeded into Room DB on first launch        │
└──────────────────────┬──────────────────────┘
                       │ if internet available
┌──────────────────────▼──────────────────────┐
│  LAYER 2: Bootstrap Sync (Remote)           │
│  Full 55 stations from /api/v1/sync         │
│  Complete corridor + stopping pattern data  │
│  Replaces Layer 1 data                      │
└──────────────────────┬──────────────────────┘
                       │ during active use
┌──────────────────────▼──────────────────────┐
│  LAYER 3: Live Disruption Cache             │
│  Disruptions cached in Room with timestamps │
│  Report feed fetched and cached             │
│  "Last updated" displayed to user           │
└─────────────────────────────────────────────┘
```

### Key Source Files

| File | Purpose |
|:---|:---|
| `RailwayRepository.kt` (lines 59–193) | Bootstrap sync + offline defaults fallback |
| `Entities.kt` | Room entities: Station, Corridor, CorridorStation, StoppingPattern, ActiveJourney, Disruption |
| `RailwayViewModel.kt` | StateFlow observers, error handling |

---

## 2. DATA POPULATION CHAIN

### Implementation (RailwayRepository.kt:59–137)

```
ensureDataPopulated()
    → Check Room station count
    → If count == 0:
        → TRY: Remote bootstrap sync (/api/v1/sync)
            → If 2xx + body: Populate Room with full 55 stations
            → If HTTP error (4xx/5xx): Fall through to seedOfflineDefaults()
        → CATCH Exception: Fall through to seedOfflineDefaults()
    → If count > 0: Return (data already present)
```

### Validation

| Condition | Expected Behavior | Verified |
|:---|:---|:---|
| First launch, internet available | Full 55 stations from API | ✅ `test_offline_bootstrap_data_self_sufficiency` |
| First launch, no internet | 20 offline defaults seeded | ✅ Code review |
| First launch, server returns 500 | 20 offline defaults seeded | ✅ Code review (HTTP error fallback) |
| Subsequent launch, data already present | No re-sync, existing data used | ✅ Code review (count > 0 check) |

---

## 3. OFFLINE STATION COVERAGE

### 20-Station Offline Pack

| Zone | Stations | Coverage |
|:---|:---|:---|
| CR (Central Railway) | CSMT, Byculla, Dadar, Kurla, Ghatkopar, Vikhroli, Kanjurmarg, Bhandup, Nahur, Mulund, Thane, Dombivli, Kalyan | 13 stations |
| WR (Western Railway) | Churchgate, Mumbai Central, Dadar WR, Bandra, Andheri, Borivali, Virar | 7 stations |

### Coverage Assessment

The 20 stations cover:
- All major junction stations (CSMT, Dadar, Kurla, Thane, Kalyan, Churchgate, Bandra, Andheri, Borivali)
- Both corridor termini
- Key interchange points (Dadar CR/WR, Ghatkopar/Andheri Metro)

**Gap:** 35 intermediate stations (e.g., Matunga, Sion, Wadala, Lower Parel, Malad, Kandivali) are unavailable offline. These are populated on first successful internet sync.

### Stopping Pattern Offline Coverage

| Pattern | Stations | Accuracy |
|:---|:---:|:---|
| CR Slow (Down/Up) | 13 | ✅ All 13 CR stations stop |
| CR Fast (Down/Up) | 13 | ✅ Correctly skips VK, KJRD, BND, NHU (4 stations) |
| WR Slow (Down/Up) | 7 | ✅ All 7 WR stations stop |
| WR Fast (Down/Up) | 7 | ⚠️ All 7 stations marked as stopping (see note) |

> **Note on WR Fast:** The offline `wrFastStops` set includes all 7 WR stations (`CCG, MMCT, DDR, BA, ADH, BVI, VR`). Since the offline pack only contains the 7 major WR stations (which are indeed fast-train stops in reality), WR slow and fast patterns appear identical in offline mode. This is technically correct for the included stations, but masks the existence of intermediate stations that fast trains skip. Full WR fast/slow differentiation requires the full 29-station dataset from bootstrap sync.

---

## 4. OFFLINE SCENARIO VALIDATION

### Scenario 1: Application Starts Without Internet

| Step | Expected | Verified |
|:---|:---|:---|
| `ensureDataPopulated()` called | API call fails with Exception | ✅ |
| Fallback to `seedOfflineDefaults()` | 20 stations + 2 corridors + patterns inserted | ✅ |
| Station list screen loads | 20 stations displayed | ✅ (code review) |
| Smart Boarding works | Station selection from 20-station list | ✅ (code review) |
| Journey Guardian available | Can start journey to any seeded station | ✅ (code review) |

### Scenario 2: Previously Downloaded Railway Data Available

| Step | Expected | Verified |
|:---|:---|:---|
| `ensureDataPopulated()` checks count | count > 0, returns immediately | ✅ |
| No API call made | Room data used directly | ✅ |
| All 55 stations available | From previous sync | ✅ |

### Scenario 3: Saved Journey Remains Accessible

| Step | Expected | Verified |
|:---|:---|:---|
| `ActiveJourneyEntity` stored in Room | Persists across app restarts | ✅ |
| ViewModel observes `activeJourney` Flow | Journey state loaded on startup | ✅ |
| **But:** Foreground service NOT auto-restarted | `START_NOT_STICKY` — service lost | ⚠️ Known limitation |

### Scenario 4: Location-Based Progression Continues Offline

| Step | Expected | Verified |
|:---|:---|:---|
| GPS tracking via FusedLocationProviderClient | No internet needed for GPS | ✅ |
| `TrackJourneyProgressUseCase` runs locally | Haversine calculation is offline-capable | ✅ |
| Alerts fire without internet | All alert logic is local | ✅ |

### Scenario 5: Live Disruption Data Clearly Identified as Unavailable

| Step | Expected | Verified |
|:---|:---|:---|
| `refreshDisruptions()` fails | Returns `Result.failure(Exception)` | ✅ |
| ViewModel `_disruptionError` updated | Error message displayed | ✅ |
| UI does NOT show stale data as live | Error state shown, not false "no disruptions" | ✅ (code review) |

### Scenario 6: Cached Disruption Displays Last-Update Time

| Step | Expected | Verified |
|:---|:---|:---|
| `DisruptionsScreen` shows cache timestamp | "Last updated: [timestamp]" | ✅ |
| Cached disruptions have `timestamp` field | `System.currentTimeMillis()` stored in Room | ✅ |
| Stale cache clearly labeled | User can distinguish cached vs live | ✅ |

### Scenario 7: Reconnection Triggers Data Refresh

| Step | Expected | Verified |
|:---|:---|:---|
| Internet restored | No automatic retry (manual refresh) | ✅ (by design) |
| User triggers refresh | `refreshDisruptions()` called | ✅ |
| Successful refresh updates cache | Room updated with new data | ✅ |

### Scenario 8: Failed Refreshes Do Not Destroy Valid Cache

| Step | Expected | Verified |
|:---|:---|:---|
| Existing cache in Room | Valid disruption entities present | ✅ |
| Refresh attempt fails | `Result.failure()` returned | ✅ |
| Previous cache preserved | Room data NOT cleared on failure | ✅ |
| ViewModel shows error but retains data | Error message + existing data | ✅ |

### Scenario 9: Duplicate Requests Do Not Create Inconsistent State

| Step | Expected | Verified |
|:---|:---|:---|
| Multiple concurrent `insertStations()` calls | Room `OnConflictStrategy.REPLACE` | ✅ |
| Concurrent disruption refreshes | Each writes to Room atomically | ✅ |
| No duplicate station entries | Primary key constraint enforced | ✅ |

### Scenario 10: Application Restart Preserves Essential State

| Step | Expected | Verified |
|:---|:---|:---|
| Station data in Room | Persists | ✅ |
| Corridor data in Room | Persists | ✅ |
| Stopping patterns in Room | Persists | ✅ |
| Cached disruptions in Room | Persists | ✅ |
| Active journey in Room | Persists | ✅ |
| **Foreground service state** | **Lost** (START_NOT_STICKY) | ⚠️ |

---

## 5. DATA FRESHNESS CLASSIFICATION

The application clearly distinguishes between data types:

| Data Type | Source | Freshness Indicator | Offline Available |
|:---|:---|:---|:---|
| Station metadata | Hardcoded or synced | Static (rarely changes) | ✅ Always |
| Corridor topology | Hardcoded or synced | Static | ✅ Always |
| Stopping patterns | Hardcoded or synced | Static | ✅ Always |
| Disruption reports | Server API | Timestamp shown | ✅ Cached version |
| Passenger reports | Server API | Created_at field | ❌ Requires internet |
| Route alternatives | Server API (computed) | Real-time | ❌ Requires internet |
| Simulation results | Server API | Real-time | ❌ Requires internet |

> **Important:** The application does NOT claim that cached disruption data is live. The DisruptionsScreen displays the cache timestamp.

---

## 6. TEST EVIDENCE

| Test | Scenario | Result |
|:---|:---|:---|
| `test_offline_bootstrap_data_self_sufficiency` | Bootstrap package contains stations + corridors + patterns | ✅ PASS |
| `test_scenario_g_offline_bootstrap_data_self_sufficiency` | Offline data sufficient for basic operation | ✅ PASS |
| `TestOfflineAndRestart::test_app_restart_loses_foreground_service` | Service NOT restarted (START_NOT_STICKY documented) | ✅ PASS |
| `TestOfflineAndRestart::test_cached_disruption_survives_server_restart` | Cache preserved when server unreachable | ✅ PASS |
| `TestStaleData::test_stale_disruption_identified_by_timestamp` | Old disruptions identified by time comparison | ✅ PASS |
| `TestStaleData::test_stale_cache_does_not_override_fresh_data` | Fresh data replaces stale data | ✅ PASS |

---

## 7. CONCLUSION

| Assessment Area | Status |
|:---|:---|
| Offline station data (20 core stations) | ✅ VALIDATED |
| Bootstrap sync fallback chain | ✅ VALIDATED |
| Room persistence across restarts | ✅ VALIDATED |
| GPS tracking without internet | ✅ VALIDATED (architecture) |
| Cache preservation on failed refresh | ✅ VALIDATED |
| Data freshness indication | ✅ VALIDATED |
| Foreground service restart recovery | ⚠️ NOT IMPLEMENTED (LIM) |
| Automatic reconnection retry | ⚠️ NOT IMPLEMENTED (manual refresh) |

**Overall Offline-First Assessment:** The offline-first architecture provides reliable core functionality without internet. Station data, journey state, and GPS tracking all work offline. The primary gap is foreground service recovery after app kill, which requires `START_REDELIVER_INTENT` migration (V1.1).
