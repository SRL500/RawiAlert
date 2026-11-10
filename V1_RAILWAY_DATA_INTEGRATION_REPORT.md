# SANKETRA SAATHI — V1.0 RAILWAY DATA INTEGRATION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Report Date:** 2026-11-10

---

## 1. Railway Network Scope

| Corridor | Stations | Terminus A | Terminus B | Code Prefix |
|:---|:---:|:---|:---|:---|
| Central Railway (CR) | 26 | CSMT | Kalyan (KYN) | CR_ |
| Western Railway (WR) | 29 | Churchgate (CCG) | Virar (VR) | WR_ |
| **Total** | **55** | | | |

> [!IMPORTANT]
> Harbour Railway, Trans-Harbour, and other corridors are explicitly excluded from V1.0 scope.

---

## 2. Station Data

### 2.1 Data Fields Per Station
- `code`: Unique uppercase station code (e.g., CSMT, DDR, BVI)
- `name`: English name
- `name_hi`: Hindi name (हिंदी)
- `name_mr`: Marathi name (मराठी)
- `latitude`: Decimal latitude coordinate
- `longitude`: Decimal longitude coordinate
- `corridor_id`: CR or WR assignment
- `sequence_order`: Linear sequence along corridor

### 2.2 Data Source Classification

| Data Element | Source | Classification |
|:---|:---|:---|
| Station names (English) | Indian Railways official nomenclature | VERIFIED |
| Station names (Hindi/Marathi) | Standard transliterations | VERIFIED |
| Station coordinates (lat/lon) | Approximate GPS coordinates | APPROXIMATE |
| Station sequence (order) | Official CR/WR line maps | VERIFIED |
| Stopping patterns | Derived from published timetables | SYNTHETIC (representative) |

> [!WARNING]
> Station coordinates are approximate and intended for proximity-based alerts, not precision navigation. GPS-based journey tracking uses a 800m arrival radius to account for coordinate approximation.

---

## 3. Service Patterns

| Service Type | Direction | Corridor | Stopping Behaviour |
|:---|:---|:---|:---|
| `CR_FAST_DOWN` | Down (CSMT → Kalyan) | CR | Stops at major stations only |
| `CR_SLOW_DOWN` | Down (CSMT → Kalyan) | CR | Stops at all stations |
| `CR_FAST_UP` | Up (Kalyan → CSMT) | CR | Stops at major stations only |
| `CR_SLOW_UP` | Up (Kalyan → CSMT) | CR | Stops at all stations |
| `WR_FAST_DOWN` | Down (CCG → Virar) | WR | Stops at major stations only |
| `WR_SLOW_DOWN` | Down (CCG → Virar) | WR | Stops at all stations |
| `WR_FAST_UP` | Up (Virar → CCG) | WR | Stops at major stations only |
| `WR_SLOW_UP` | Up (Virar → CCG) | WR | Stops at all stations |
| `WR_SEMI_FAST_DOWN` | Down (CCG → Virar) | WR | Semi-fast pattern |

**Total: 9 service patterns**

### 3.1 Stopping Pattern Accuracy Disclaimer

> [!NOTE]
> Stopping patterns are representative of typical Mumbai suburban service categories. Actual train stopping patterns vary by individual service number. V1.0 uses service-type-level patterns (FAST/SLOW/SEMI-FAST) rather than individual train-level timetables. This provides useful boarding guidance but may not match every specific train service.

---

## 4. Disruption Data

### 4.1 Source Categories

| Category | Label | UI Colour | Description |
|:---|:---|:---|:---|
| `OFFICIAL` | Official | Green | Sourced from official railway communications |
| `VERIFIED_FEED` | Verified Feed | Blue | From verified third-party feeds |
| `PASSENGER_REPORT` | Passenger Report | Amber | From community passenger reports |
| `HISTORICAL_SIMULATION` | Simulation | Grey | From railway network simulation engine |

### 4.2 Baseline Disruptions
Static baseline disruptions are included for demonstration and testing purposes. These are clearly labelled with their `source_category` and are NOT presented as live official data.

### 4.3 Simulation Scenarios

| Scenario ID | Description | Type |
|:---|:---|:---|
| `HIST_2026_10_26_KANJURMARG_BHANDUP` | Kanjurmarg-Bhandup OHE relay block | Historical simulation |

---

## 5. Graph-Based Network Model

- **Engine:** NetworkX (Python)
- **Nodes:** 55 stations
- **Edges:** Sequential station connections within each corridor
- **Cross-corridor:** Dadar footbridge transfer (CR ↔ WR)
- **Disruption modelling:** Affected edges removed from graph, Dijkstra recalculates alternatives
- **Safety constraint:** Never suggests track walking — only platform-accessible alternatives

---

## 6. Data Authenticity Summary

| Aspect | Rating | Notes |
|:---|:---:|:---|
| Station existence and names | ✅ Authentic | Based on real Mumbai suburban stations |
| Station sequence/order | ✅ Authentic | Matches real CR/WR line geography |
| Station coordinates | ⚠️ Approximate | Suitable for proximity alerts, not surveying |
| Stopping patterns | ⚠️ Representative | Service-type level, not individual train timetables |
| Disruption data | ⚠️ Synthetic | Demonstration data, clearly labelled |
| Simulation scenarios | ⚠️ Synthetic | Based on historically plausible events |

> [!IMPORTANT]
> Sanketra Saathi is **NOT** an official Indian Railways application. It does not source live data from Indian Railways systems. All data marked as OFFICIAL or VERIFIED_FEED in V1.0 is demonstration data. This distinction must be maintained in all user-facing communications.
