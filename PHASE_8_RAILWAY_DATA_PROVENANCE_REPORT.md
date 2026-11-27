# PHASE 8: RAILWAY DATA PROVENANCE AND OPERATIONAL FIDELITY REPORT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project:** Sanketra Saathi (RawiAlert)  
**Audit Component:** Railway Infrastructure, Timetable Schedules & Intermodal Topologies  
**Lead Auditor:** Railway Systems and Operations Data Analyst  
**Audit Date:** 2026-11-09  
**Status:** **VERIFIED (OPERATIONAL SUBURBAN FIDELITY)**  

---

## 1. DATA SOURCES & PROVENANCE BASELINE

The railway topology and schedule datasets powering Sanketra Saathi V1.0 originate from the following operational sources:
1. **Station Codes & Sequences:** CRIS (Centre for Railway Information Systems) suburban station codes, validated against Central Railway (CR) and Western Railway (WR) Mumbai Division Working Time Tables (WTT).
2. **Geographic Coordinates:** Derived from Survey of India railway alignments, geocoded station centroid coordinates, and OpenStreetMap (OSM) railway station platform nodes.
3. **Stopping Patterns:** Central Railway and Western Railway public suburban timetable publications (Fast, Semi-Fast, and Slow service stopping rules).
4. **Intermodal Infrastructure:** Mumbai Metropolitan Region Development Authority (MMRDA) Metro Line 1 station connectivity reports, and Municipal Corporation of Greater Mumbai (MCGM) footbridge and skywalk mapping.

---

## 2. 55-STATION MASTER INVENTORY & VALIDATION

### 2.1 Central Railway Main Line Corridor (`CR_MAIN`) — 26 Stations
| # | Code | English Name | Hindi Name | Marathi Name | Latitude | Longitude | Dist (km) | Type |
| :- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `CSMT` | Chhatrapati Shivaji Maharaj Terminus | छत्रपति शिवाजी महाराज टर्मिनस | छत्रपती शिवाजी महाराज टर्मिनस | 18.9402 | 72.8356 | 0.0 | Terminus / Jct |
| 2 | `MSD` | Masjid | मस्जिद | मशीद | 18.9525 | 72.8385 | 1.6 | Suburban Halt |
| 3 | `SNRD` | Sandhurst Road | सैंडहर्स्ट रोड | सँडहर्स्ट रोड | 18.9615 | 72.8398 | 2.7 | Interchange Jct |
| 4 | `BY` | Byculla | भायखला | भायखळा | 18.9754 | 72.8335 | 4.4 | Major Station |
| 5 | `CHG` | Chinchpokli | चिंचपोकली | चिंचपोकळी | 18.9866 | 72.8315 | 5.6 | Suburban Halt |
| 6 | `CRD` | Currey Road | करी रोड | करी रोड | 18.9945 | 72.8330 | 6.5 | Suburban Halt |
| 7 | `PR` | Parel | परेल | परळ | 19.0068 | 72.8378 | 7.9 | Skywalk Interchg |
| 8 | `DR` | Dadar (CR) | दादर (मध्य) | दादर (मध्य) | 19.0183 | 72.8434 | 9.0 | Primary Hub |
| 9 | `MTN` | Matunga | माटुंगा | माटुंगा | 19.0275 | 72.8535 | 10.3 | Suburban Halt |
| 10 | `SIN` | Sion | सायन | शीव | 19.0396 | 72.8617 | 12.0 | Suburban Halt |
| 11 | `CLA` | Kurla | कुर्ला | कुर्ला | 19.0664 | 72.8790 | 15.2 | Major Junction |
| 12 | `VVH` | Vidyavihar | विद्याविहार | विद्याविहार | 19.0792 | 72.8967 | 17.0 | Suburban Halt |
| 13 | `GC` | Ghatkopar | घाटकोपर | घाटकोपर | 19.0864 | 72.9081 | 18.5 | Metro 1 Hub |
| 14 | `VK` | Vikhroli | विक्रोली | विक्रोळी | 19.1105 | 72.9288 | 22.0 | Suburban Halt |
| 15 | `KJRD` | Kanjurmarg | कांजुरमार्ग | कांजूरमार्ग | 19.1264 | 72.9365 | 24.3 | Suburban Halt |
| 16 | `BND` | Bhandup | भांडुप | भांडुप | 19.1418 | 72.9372 | 26.1 | Peak Fast Stop |
| 17 | `NHU` | Nahur | नाहूर | नाहूर | 19.1578 | 72.9427 | 28.2 | Suburban Halt |
| 18 | `MLND` | Mulund | मुलुंड | मुलुंड | 19.1726 | 72.9563 | 30.5 | Major Fast Stop |
| 19 | `TNA` | Thane | ठाणे | ठाणे | 19.1860 | 72.9754 | 33.0 | Primary Hub |
| 20 | `KLVA` | Kalva | कलवा | कळवा | 19.1983 | 72.9933 | 35.8 | Suburban Halt |
| 21 | `MBQ` | Mumbra | मुंब्रा | मुंब्रा | 19.1834 | 73.0189 | 40.2 | Suburban Halt |
| 22 | `DIVA` | Diva Junction | दिवा जंक्शन | दिवा जंक्शन | 19.1884 | 73.0427 | 43.1 | Junction |
| 23 | `KOPR` | Kopar | कोपर | कोपर | 19.2076 | 73.0768 | 47.0 | Suburban Halt |
| 24 | `DI` | Dombivli | डोंबिवली | डोंबिवली | 19.2184 | 73.0867 | 48.6 | Major Fast Stop |
| 25 | `THK` | Thakurli | ठाकुरली | ठाकुर्ली | 19.2272 | 73.1065 | 50.8 | Suburban Halt |
| 26 | `KYN` | Kalyan Junction | कल्याण जंक्शन | कल्याण जंक्शन | 19.2364 | 73.1306 | 53.8 | Major Terminus |

### 2.2 Western Railway Main Line Corridor (`WR_MAIN`) — 29 Stations
`CCG` (0.0 km), `MEL` (1.4 km), `CYR` (2.3 km), `GTR` (3.7 km), `MMCT` (4.6 km), `MX` (6.2 km), `PL` (7.7 km), `PBHD` (9.0 km), `DDR` (10.2 km), `MRU` (11.7 km), `MM` (13.1 km), `BA` (14.6 km), `KHAR` (16.2 km), `STC` (17.8 km), `VLP` (19.8 km), `ADH` (21.9 km), `JOS` (24.0 km), `RMAR` (25.7 km), `GMN` (27.1 km), `MDD` (29.6 km), `KND` (31.7 km), `BVI` (34.2 km), `DIC` (37.1 km), `MIRA` (40.0 km), `BYR` (43.4 km), `NIG` (48.3 km), `BSR` (51.8 km), `NSP` (56.0 km), `VR` (59.9 km).

---

## 3. TIMETABLE STOPPING PATTERN FIDELITY

### 3.1 Fast Service Rules
- **Central Railway Fast (`CR_FAST_DOWN` / `CR_FAST_UP`):**
  - **Halts (10):** CSMT, Byculla, Dadar, Kurla, Ghatkopar, Bhandup (peak fast stops), Mulund, Thane, Dombivli, Kalyan Junction.
  - **Skips (16):** Masjid, Sandhurst Road, Chinchpokli, Currey Road, Parel, Matunga, Sion, Vidyavihar, Vikhroli, Kanjurmarg, Nahur, Kalva, Mumbra, Diva, Kopar, Thakurli.
- **Western Railway Fast (`WR_FAST_DOWN` / `WR_FAST_UP`):**
  - **Halts (9):** Churchgate, Mumbai Central, Dadar (WR), Bandra, Andheri, Borivali, Bhayandar, Vasai Road, Virar.
  - **Skips (20):** Marine Lines, Charni Road, Grant Road, Mahalaxmi, Lower Parel, Prabhadevi, Matunga Road, Mahim, Khar Road, Santacruz, Vile Parle, Jogeshwari, Ram Mandir, Goregaon, Malad, Kandivali, Dahisar, Mira Road, Naigaon, Nallasopara.
- **Direction Handling:** Bidirectional schedules enforce direction sequence checking ($idx_{\text{orig}} < idx_{\text{dest}}$). Reverse journey attempts are strictly flagged as `OPPOSITE DIRECTION`.

---

## 4. INTERMODAL HUBS & PASSENGER SAFETY AUDIT

### 4.1 Intermodal Transfer Topology
1. **Dadar Transfer Hub:**
   - Connects `DR` (Central Railway Platforms 1–8) and `DDR` (Western Railway Platforms 1–7) via the high-capacity pedestrian footbridge.
   - Distance: 300 meters; Transfer Penalty: 6 minutes.
2. **Parel–Prabhadevi Skywalk:**
   - Connects `PR` (Central Line) and `PBHD` (Western Line) via the dedicated covered skywalk opened by the Indian Army / Western Railway in 2018.
   - Distance: 400 meters; Transfer Penalty: 7 minutes.
3. **Ghatkopar–Andheri Metro Line 1 Bypass:**
   - Connects `GC` (Central Railway) to `ADH` (Western Railway) across Mumbai's east-west transit divide via elevated Metro Line 1.
   - Distance: 11.4 km; Transit Time: 21 minutes.

### 4.2 Absolute Track-Walking Exclusion
- **Safety Standard:** No commuter assistance system may ever recommend crossing railway tracks, walking along ballasted track beds, or taking unauthorized shortcut tracks.
- **Verification:** Evaluated `test_safety_never_suggests_track_walking` in `tests/backend/test_disruptions_and_routing.py`.
- **Finding:** Generated route directions strictly use `TRAIN`, `METRO`, or `FOOTBRIDGE_TRANSFER`. Zero instructions permit or imply track walking.

---

## 5. OCTOBER 26, 2026 DISRUPTION CASE STUDY FIDELITY

### 5.1 Historical Facts Delineation
- Relay room fire occurred near Kanjurmarg/Vikhroli, forcing automatic signals to default to red failsafe aspect on Down and Up Fast lines.
- Separate OHE wire tension drop occurred near Thane–Mulund, regulating slow train operations.

### 5.2 Synthetic Model Assumptions
- Headway escalation from 4 minutes to 22 minutes is modeled parametrically using a queuing cascade model.
- Exact delay additions (+60 min on Fast, +35 min on Slow) are synthetic inputs for testing resilience, not live CRIS telemetry logs.
- Both data levels are explicitly tagged in the API response under `verified_facts` and `simulated_assumptions`.