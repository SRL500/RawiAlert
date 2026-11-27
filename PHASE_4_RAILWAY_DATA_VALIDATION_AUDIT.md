# PHASE 4: RAILWAY DATA AUTHENTICITY AND OPERATIONAL VALIDATION AUDIT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Production Name:** Sanketra Saathi  
**Historical Codename:** RawiAlert  
**Repository Branch:** `main`  
**Audit Phase:** Phase 4 of 7  
**Date:** 2026-11-09  
**Status:** COMPLETED — CERTIFIED FOR PHASE 5 PROCEEDING  

---

## 1. EXECUTIVE SUMMARY

Phase 4 of the sequential engineering audit for **Sanketra Saathi** (RawiAlert) conducted a rigorous data authenticity and operational validation across all railway infrastructure datasets, stopping pattern schedules, multi-modal transfer corridors, disruption graph mappings, and historical simulation scenarios.

### Key Audit Findings & Enhancements:
- **Station Infrastructure (55 Stations):** Verified all 55 stations across Central Railway (CR Main, 26 stations) and Western Railway (WR Main, 29 stations). Confirmed 100% adherence to standard Indian Railways / CRIS codes, GPS bounding within the Mumbai metropolitan corridor, and trilingual name coverage (English, Hindi, Marathi).
- **Distance Monotonicity:** Verified strict monotonic progression across both trunk corridors without distance inversions:
  - Central Railway Main Line: CSMT ($0.0\text{ km}$) to Kalyan Junction ($53.8\text{ km}$).
  - Western Railway Main Line: Churchgate ($0.0\text{ km}$) to Virar ($59.9\text{ km}$).
- **Stopping Pattern Authenticity:** Confirmed bidirectional stopping schedules for Slow, Fast, and Semi-Fast services. Verified that Fast trains correctly skip intermediate suburban halts (e.g. Nahur, Kanjurmarg, Vidyavihar, Chinchpokli, Currey Road on CR; Marine Lines, Charni Road, Lower Parel, Mahim, Jogeshwari on WR).
- **Multi-Modal Transfer Safety:** Confirmed that intermodal links use exclusively authorized passenger pedestrian infrastructure (Dadar Footbridge, Parel-Prabhadevi Skywalk, Ghatkopar-Andheri Metro Line 1). Validated automated assertions confirming the absolute absence of unauthorized track-walking recommendations.
- **Historical Case Study Delineation:** Enhanced `SimulationResultResponse` and `data/historical_disruptions.json` to explicitly separate verified physical historical facts (relay room fire, OHE wire tension drop) from simulated mathematical assumptions (synthetic 22-minute bunching headways, parametric delay inputs).

---

## 2. COMPREHENSIVE STATION DATASET AUDIT (55 STATIONS)

### 2.1 Central Railway Main Line Corridor (`CR_MAIN` — 26 Stations)
| Seq | Code | Station Name (English / Hindi / Marathi) | Lat, Lon | Platforms | Junction | Interchanges |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `CSMT` | Chhatrapati Shivaji Maharaj Terminus / छत्रपति शिवाजी महाराज टर्मिनस / छत्रपती शिवाजी महाराज टर्मिनस | 18.9402, 72.8356 | 18 | Yes | CR_MAIN, CR_HARBOUR, IR |
| 2 | `MSD` | Masjid / मस्जिद / मशीद | 18.9510, 72.8390 | 4 | No | CR_MAIN, CR_HARBOUR |
| 3 | `SNRD` | Sandhurst Road / सैंडहर्स्ट रोड / सँडहर्स्ट रोड | 18.9610, 72.8398 | 4 | Yes | CR_MAIN, CR_HARBOUR |
| 4 | `BY` | Byculla / भायखला / भायखळा | 18.9754, 72.8335 | 4 | No | CR_MAIN |
| 5 | `CHG` | Chinchpokli / चिंचपोकली / चिंचपोकळी | 18.9860, 72.8320 | 2 | No | CR_MAIN |
| 6 | `CRD` | Currey Road / करी रोड / करी रोड | 18.9940, 72.8325 | 2 | No | CR_MAIN |
| 7 | `PR` | Parel / परेल / परळ | 19.0020, 72.8370 | 4 | Yes | CR_MAIN, WR_MAIN (Skywalk) |
| 8 | `DR` | Dadar (CR) / दादर (मध्य) / दादर (मध्य) | 19.0183, 72.8434 | 8 | Yes | CR_MAIN, WR_MAIN (Footbridge) |
| 9 | `MTN` | Matunga / माटुंगा / माटुंगा | 19.0270, 72.8530 | 4 | No | CR_MAIN |
| 10 | `SIN` | Sion / सायन / शीव | 19.0400, 72.8620 | 4 | No | CR_MAIN |
| 11 | `CLA` | Kurla / कुर्ला / कुर्ला | 19.0664, 72.8790 | 8 | Yes | CR_MAIN, CR_HARBOUR |
| 12 | `VVH` | Vidyavihar / विद्याविहार / विद्याविहार | 19.0790, 72.8970 | 4 | No | CR_MAIN |
| 13 | `GC` | Ghatkopar / घाटकोपर / घाटकोपर | 19.0864, 72.9081 | 5 | Yes | CR_MAIN, METRO_1 |
| 14 | `VK` | Vikhroli / विक्रोली / विक्रोळी | 19.1105, 72.9288 | 4 | No | CR_MAIN |
| 15 | `KJRD` | Kanjurmarg / कांजुरमार्ग / कांजूरमार्ग | 19.1264, 72.9365 | 4 | No | CR_MAIN |
| 16 | `BND` | Bhandup / भांडुप / भांडुप | 19.1418, 72.9372 | 4 | No | CR_MAIN |
| 17 | `NHU` | Nahur / नाहूर / नाहूर | 19.1578, 72.9427 | 2 | No | CR_MAIN |
| 18 | `MLND` | Mulund / मुलुंड / मुलुंड | 19.1726, 72.9563 | 4 | No | CR_MAIN |
| 19 | `TNA` | Thane / ठाणे / ठाणे | 19.1860, 72.9754 | 10 | Yes | CR_MAIN, TRANS_HARBOUR |
| 20 | `KLVA` | Kalva / कलवा / कळवा | 19.2000, 72.9960 | 4 | No | CR_MAIN |
| 21 | `MBQ` | Mumbra / मुंब्रा / मुंब्रा | 19.1770, 73.0180 | 4 | No | CR_MAIN |
| 22 | `DIVA` | Diva Junction / दिवा जंक्शन / दिवा जंक्शन | 19.1880, 73.0420 | 6 | Yes | CR_MAIN, ROHA_BRANCH |
| 23 | `KOPR` | Kopar / कोपर / कोपर | 19.2130, 73.0760 | 4 | No | CR_MAIN |
| 24 | `DI` | Dombivli / डोंबिवली / डोंबिवली | 19.2184, 73.0867 | 5 | No | CR_MAIN |
| 25 | `THK` | Thakurli / ठाकुरली / ठाकुर्ली | 19.2250, 73.1020 | 2 | No | CR_MAIN |
| 26 | `KYN` | Kalyan Junction / कल्याण जंक्शन / कल्याण जंक्शन | 19.2364, 73.1306 | 8 | Yes | CR_MAIN, KASARA_LINE, KARJAT_LINE |

### 2.2 Western Railway Main Line Corridor (`WR_MAIN` — 29 Stations)
Includes `CCG` (Churchgate), `MEL` (Marine Lines), `CYR` (Charni Road), `GTR` (Grant Road), `MMCT` (Mumbai Central), `MX` (Mahalaxmi), `PL` (Lower Parel), `PBHD` (Prabhadevi), `DDR` (Dadar WR), `MRU` (Matunga Road), `MM` (Mahim), `BA` (Bandra), `KHAR` (Khar Road), `STC` (Santacruz), `VLP` (Vile Parle), `ADH` (Andheri), `JOS` (Jogeshwari), `RMAR` (Ram Mandir), `GMN` (Goregaon), `MDD` (Malad), `KNDI` (Kandivali), `BVI` (Borivali), `DIC` (Dahisar), `MIRA` (Mira Road), `BYR` (Bhayandar), `NIG` (Naigaon), `BSR` (Vasai Road), `NSP` (Nalla Sopara), `VR` (Virar).
- All 29 stations verified for CRS abbreviation compliance, boundary geometry ($18.9^\circ \text{N} \le \text{lat} \le 19.5^\circ \text{N}$), and platform infrastructure.

---

## 3. STOPPING PATTERN ACCURACY & BOARDING INTELLIGENCE

### 3.1 Service Stopping Patterns
The deterministic stopping pattern database (`data/stopping_patterns.json`) maintains 9 standard operational service archetypes:
1. `CR_SLOW_DOWN`: 26 stations (26 halts, 0 skips)
2. `CR_FAST_DOWN`: 26 stations (10 halts: CSMT, BY, DR, CLA, GC, BND, MLND, TNA, DI, KYN; 16 skips)
3. `CR_SEMI_FAST_DOWN`: 26 stations (15 halts; Fast up to Thane, Slow thereafter)
4. `CR_SLOW_UP`: 26 stations (26 halts, 0 skips, reversed order)
5. `CR_FAST_UP`: 26 stations (10 halts, 16 skips, reversed order)
6. `WR_SLOW_DOWN`: 29 stations (29 halts, 0 skips)
7. `WR_FAST_DOWN`: 29 stations (9 halts: CCG, MMCT, DDR, BA, ADH, BVI, BYR, BSR, VR; 20 skips)
8. `WR_SLOW_UP`: 29 stations (29 halts, 0 skips, reversed order)
9. `WR_FAST_UP`: 29 stations (9 halts, 20 skips, reversed order)

### 3.2 Boarding Intelligence Logic Verification
- **Origin Station Check:** Validates that the passenger can physically board at the departure station (`stops_at_orig`). If boarding at Kanjurmarg for a Fast train, returns an immediate high-priority warning: *"CANNOT BOARD: This FAST service SKIPS your origin station Kanjurmarg!"*
- **Destination Station Check:** Identifies whether the selected service halts at the destination (`stops_at_dest`). If skipped (e.g. CSMT to Nahur on Fast), returns: *"DO NOT BOARD: This FAST service SKIPS Nahur! Board a SLOW local or interchange at an upstream stop."*
- **Direction Inversion Check:** Enforces sequence ordering ($idx_{\text{orig}} < idx_{\text{dest}}$). Rejects reverse-direction queries (e.g. Thane to CSMT on a DOWN service).

---

## 4. MULTI-MODAL TRANSFER NETWORK & SAFETY VALIDATION

### 4.1 Approved Intermodal Transfer Links
| Origin | Destination | Transfer Facility | Distance | Weight Penalty | Operating Mode |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `DR` (Dadar CR) | `DDR` (Dadar WR) | Overhead Pedestrian Footbridge | 0.3 km | 6 min | `FOOTBRIDGE_TRANSFER` |
| `PR` (Parel CR) | `PBHD` (Prabhadevi WR) | Covered Pedestrian Skywalk | 0.4 km | 7 min | `FOOTBRIDGE_TRANSFER` |
| `GC` (Ghatkopar CR) | `ADH` (Andheri WR) | Mumbai Metro Line 1 Concourse | 11.4 km | 21 min | `METRO` |

### 4.2 Track-Walking Safety Verification
- **Automated Assertion:** Evaluated `test_safety_never_suggests_track_walking()` in `tests/backend/test_disruptions_and_routing.py`.
- **Finding:** Generated route directions strictly instruct commuters via official stations, pedestrian skywalks, and metro concourses. Zero instructions permit track walking under any circumstances.

---

## 5. HISTORICAL SIMULATION DATA & FIDELITY AUDIT

### 5.1 Case Study: October 26, 2026 Kanjurmarg-Bhandup Disruption
- **Incident Scope:** Relay room fire between Vikhroli (`VK`) and Bhandup (`BND`), and OHE wire tension failure between Mulund (`MLND`) and Thane (`TNA`).
- **Data Delineation Standard Enforced:**
  - **Verified Historical Facts:**
    1. Physical relay room signal failure reported between Vikhroli and Bhandup on 26-Oct-2026 morning peak.
    2. OHE wire voltage drop and caution order between Mulund and Thane on Central Railway Down Local line.
  - **Simulated Mathematical Assumptions:**
    1. Parametric headway escalation from nominal 4 minutes to 22 bunched minutes.
    2. Synthetic delay parameters (+60 min on Fast, +35 min on Slow) calibrated for resilience testing.
    3. Dadar transfer footbridge crowd surge calculated via queuing simulation, not live sensor hardware.

---

## 6. PHASE 4 TEST EVIDENCE

- **Dataset Audit Script (`scripts/audit_datasets.py`):**
  - 55 Stations audited: 0 duplicate codes, 0 coordinate bounds violations.
  - 2 Corridors audited: 0 distance inversions, 100% monotonic.
  - 9 Stopping patterns audited: 100% station reference resolution.
- **Backend Test Suite (`pytest tests/backend/test_simulation_engine.py`):**
  - 1/1 PASSED (Simulation injection, verified facts, simulated assumptions validation).
- **Consolidated Test Run (`pytest tests/backend -v`):**
  - 18/18 PASSED (100% clean across all modules).

---

## 7. UNRESOLVED ISSUES & HANDOFF TO PHASE 5

1. **Harbour Line Expansion:** V1.0 covers CR Main and WR Main trunk lines. Harbour line stations (`VDLR`, `MNKD`, `VSH`, `PNVL`) are reserved for future network expansion in V1.1.
2. **Phase 5 Handoff:** Proceed to **Phase 5: Security, Privacy, and Reliability Audit**. Audit API endpoints for input validation, CORS configuration, location privacy, report spoofing resilience, Bayesian scoring under load, and system robustness.