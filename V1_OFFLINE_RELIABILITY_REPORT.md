# SANKETRA SAATHI — V1.0 OFFLINE RELIABILITY REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Report Date:** 2026-11-10

---

## 1. Offline-First Architecture

Sanketra Saathi is designed as an **offline-first** application. Core journey assistance functionality works without internet connectivity.

### 1.1 Feature Availability Matrix

| Feature | Online | Offline | Notes |
|:---|:---:|:---:|:---|
| Station list and search | ✅ Full (55) | ✅ Seed (20) | Offline seed contains major stations |
| Smart Boarding verification | ✅ API | ✅ Local | `VerifyBoardingUseCase` operates on cached patterns |
| Journey Guardian tracking | ✅ | ✅ | Fully GPS-based, no network needed |
| Destination/approach alerts | ✅ | ✅ | `TrackJourneyProgressUseCase` is fully local |
| Disruption list | ✅ Live | ⚠️ Cached | Shows last cached data with "Offline" indicator |
| Alternative routing | ✅ API | ❌ | Requires backend graph engine |
| Submit passenger report | ✅ | ❌ | Requires network to submit |
| Community report feed | ✅ Live | ❌ | Requires network to fetch |
| Simulation engine | ✅ API | ❌ | Requires backend computation |

---

## 2. Room Database Prepopulation

### 2.1 Seed Data (20 Core Stations)

When the app starts with an empty database, `RailwayRepository.ensureDataPopulated()` seeds 20 major stations:

**Central Railway (10):** CSMT, BY, MAS, DDR, KR, GTB, VVH, TNA, DI, KYN  
**Western Railway (10):** CCG, MC, DRD, MM, ADH, JOG, GLE, BVI, BSR, VR

These stations ensure that even without any network access, users can:
- View major station names in English, Hindi, and Marathi
- Select origin/destination for journey tracking
- Get GPS-based proximity alerts for major stations

### 2.2 Full Data Sync

When online, the app fetches all 55 stations, corridor data, and stopping patterns from the backend API and caches them in Room.

---

## 3. GPS Accuracy Filtering

**File:** `TrackJourneyProgressUseCase.kt`

### 3.1 Accuracy Threshold
```kotlin
val isAccuracyAcceptable = accuracyMeters <= 50.0f
```

- GPS fixes with accuracy > 50 meters are **ignored for minimum distance tracking**
- This prevents low-accuracy indoor/tunnel readings from triggering false alerts
- Low-accuracy readings still display position but don't update the closest-approach tracker

### 3.2 Mumbai-Specific Considerations

Mumbai suburban trains operate through areas with challenging GPS conditions:
- **Tunnels:** Near CSMT/Churchgate underground approaches
- **Dense urban areas:** High-rise interference in South Mumbai
- **Station roofing:** Platform roofs degrade GPS accuracy

The 50m threshold balances:
- Rejecting indoor/tunnel noise (typical accuracy 100-300m)
- Accepting reasonable outdoor fixes (typical accuracy 3-30m)

---

## 4. Journey Progress State Machine

### 4.1 Alert Levels

```
SEARCHING_GPS → NORMAL_PROGRESS → PRE_DESTINATION_APPROACHING → DESTINATION_ARRIVED
                        ↘ ROUTE_DEVIATION (wrong direction)
                        ↘ MISSED_STOP (overshot destination)
```

| State | Trigger | Distance | Condition |
|:---|:---|:---|:---|
| `SEARCHING_GPS` | Low accuracy | Any | GPS accuracy > 50m |
| `NORMAL_PROGRESS` | En route | > 2.0 km | Standard progress |
| `PRE_DESTINATION_APPROACHING` | Approaching | ≤ 2.0 km | Prepare to detrain |
| `DESTINATION_ARRIVED` | At station | ≤ 0.8 km | Detrain safely |
| `MISSED_STOP` | Overshot | Increasing | 3+ consecutive overshoot readings |
| `ROUTE_DEVIATION` | Wrong train | Increasing | 4+ consecutive divergence readings |

### 4.2 Arrival Hysteresis (State Latching)

Once `DESTINATION_ARRIVED` is latched:
- Remains active while distance ≤ 1.2 km (wider than trigger threshold)
- Prevents flickering between ARRIVED and APPROACHING when train decelerates
- Only resets when journey is explicitly ended by user

### 4.3 Overshoot Detection

- Tracks minimum distance to destination
- If distance increases by > 0.8 km from closest approach (within 2.5 km of station)
- 3 consecutive increasing readings → `MISSED_STOP` alert
- Only counts accurate GPS readings (≤ 50m accuracy)

### 4.4 Route Divergence Detection

- Compares current distance to initial distance
- If distance exceeds initial + 1.5 km AND minimum distance > 3.0 km
- 4 consecutive divergence readings → `ROUTE_DEVIATION` alert
- Helps detect wrong-direction boarding

---

## 5. Disruption Cache Strategy

### 5.1 Room Caching
- `DisruptionEntity` stored in Room with `timestamp` field
- Disruptions fetched from API are cached locally
- On network failure, ViewModel displays cached disruptions

### 5.2 User Indication
```kotlin
_liveDisruptionsError.value = "Offline: Showing cached disruption data"
```
- Clear UI message when showing cached (potentially stale) data
- User understands data may not be current

---

## 6. Offline Reliability Assessment

| Component | Reliability | Risk |
|:---|:---:|:---|
| GPS-based journey tracking | HIGH | Core algorithm is fully offline |
| Station seed data | HIGH | 20 major stations always available |
| Arrival/approach alerts | HIGH | Deterministic, GPS-only computation |
| Overshoot detection | MEDIUM | Requires consistent GPS accuracy |
| Disruption cache | MEDIUM | Data may be stale; user is informed |
| Full station list | LOW (offline) | Only 20 of 55 stations without sync |
| Alternative routing | NONE (offline) | Requires backend graph engine |

---

## 7. Recommendations for V1.1

1. **Offline Graph Engine:** Bundle a simplified NetworkX graph in the APK for offline route calculation
2. **Queued Reports:** Store passenger reports locally and sync when online
3. **Prepopulate All 55 Stations:** Bundle full station database in APK assets
4. **Disruption Freshness:** Show "Last updated: X minutes ago" timestamp on cached data
5. **WorkManager Sync:** Schedule periodic background sync for disruptions and reports
