# RawiAlert Master Technical Architecture & Engineering Handbook
## Intelligent Mumbai Local Commuter Assistance System (V1.0)

**Engineering Organization:** Core Rail Systems Architecture Group  
**Target Rail Network:** Mumbai Suburban Railway (Central and Western Railway Corridors)  
**Document Classification:** Master Production Architecture & System Defense  

---

## 1. Executive Project Overview

The **Intelligent Mumbai Local Commuter Assistance System (RawiAlert)** is an offline-first, passenger-centric mobility intelligence platform engineered specifically for the operational challenges of the Mumbai suburban railway network (handling over 7.5 million daily commuters across Western, Central, and Harbour lines).

The fundamental engineering philosophy:
> *"Don't just tell passengers where their train is. Help them understand what's happening, avoid travel mistakes and decide what to do next."*

RawiAlert combines:
1. **Deterministic Stopping Intelligence:** Evaluates scheduled stopping patterns against user destination, eliminating Fast/Slow boarding mistakes.
2. **Autonomous Offline Journey Guardian:** 100% functional journey monitoring without active internet connection using Android Room SQLite and foreground GPS geofencing.
3. **Graph-Based Disruption Rerouting:** Topological Dijkstra / A* graph search over the railway topology graph with failed edges disabled or cost-weighted, incorporating multi-modal transfer nodes (Metro Line 1, Dadar skywalk) without suggesting dangerous track-walking.
4. **Passenger Intelligence Layer:** Spatial and temporal clustering of crowdsourced disruption reports with Bayesian confidence scoring and automatic TTL decay.
5. **Digital Twin Railway Simulation:** Validates propagation of delays and bunches during incidents, verified using the October 26, 2026 Kanjurmarg-Bhandup historical case study.

---

## 2. Refined Problem Statement

### Physical & Environmental Constraints
- **Multi-Track Parallelism:** Fast and Slow tracks run side-by-side within 4 meters. Single-point GPS ($\pm 25-50\text{ m}$ in steel rakes) cannot identify whether an arriving train is on Fast or Slow tracks without deterministic schedule mapping.
- **Selective Halts:** A Fast Central train stops at Byculla, Dadar, Kurla, Ghatkopar, Bhandup, Thane, skipping Vidyavihar, Kanjurmarg, and Nahur. Commuters boarding in heavy rush hours frequently overshoot their stations.
- **Connectivity Dead Zones & Saturation:** Cellular modems fail in crowded coaches and bottleneck junctions (Dadar, Kurla), crippling online-only transit apps.
- **Failure Cascades:** An electrical or signal fault at Kanjurmarg immediately creates 20+ minute headways across upstream sections.

---

## 3. System Architecture

```mermaid
flowchart TB
    subgraph Client ["Android Client (Offline-First / Jetpack Compose)"]
        UI["UI Layer\n(Compose Screens & ViewModels)"]
        JM["Journey Guardian Engine\n(Foreground Service + GeoFencing)"]
        SyncMgr["Offline Sync Manager\n(WorkManager)"]
        RoomDB[("Room Local DB\n- Stations & Corridors\n- Stopping Patterns\n- Active Journey State\n- Cached Disruptions")]
        
        UI --> JM
        UI --> RoomDB
        JM --> RoomDB
        SyncMgr --> RoomDB
    end

    subgraph Transport ["Network Layer (Resilient HTTPS / JSON)"]
        REST["REST API Client\n(Retrofit / OkHttp)"]
        SyncMgr --> REST
        UI -.-> REST
    end

    subgraph Backend ["Backend Platform (Python 3.11+ / FastAPI)"]
        Gateway["FastAPI Gateway & Rate Limiter"]
        
        subgraph Services ["Domain Services"]
            StationSvc["Station & Topology Service"]
            PatternSvc["Stopping Pattern Engine"]
            DisruptSvc["Disruption Intelligence Service"]
            RouteSvc["Graph Alternative Routing Engine (NetworkX)"]
            ReportSvc["Passenger Crowdsource & Corroboration Engine"]
            SimSvc["Railway Network Simulation Engine"]
        end
        
        Gateway --> Services
        REST --> Gateway
    end

    subgraph Storage ["Persistent Storage & Datasets"]
        PG[("PostgreSQL 16 / SQLite Engine\n- Station Master\n- Service Schedules\n- Incident Master\n- Crowdsourced Audit Trail")]
        StaticData["Static Railway Datasets (GeoJSON & GTFS-like JSON)"]
        
        Services --> PG
        Services --> StaticData
    end
```

---

## 4. Database Entity-Relationship Model

```mermaid
erDiagram
    STATIONS ||--o{ CORRIDOR_STATIONS : contains
    CORRIDORS ||--o{ CORRIDOR_STATIONS : defines
    CORRIDORS ||--o{ TRAIN_SERVICES : hosts
    TRAIN_SERVICES ||--o{ SERVICE_STOPPING_PATTERNS : dictates
    STATIONS ||--o{ SERVICE_STOPPING_PATTERNS : serves
    STATIONS ||--o{ DISRUPTION_INCIDENTS : affected_at
    CORRIDORS ||--o{ DISRUPTION_INCIDENTS : occurs_on
    DISRUPTION_INCIDENTS ||--o{ PASSENGER_REPORTS : corroborates
    STATIONS ||--o{ PASSENGER_REPORTS : located_at

    STATIONS {
        string station_code PK
        string name_en
        string name_hi
        string name_mr
        float latitude
        float longitude
        int platform_count
        boolean is_junction
        string interchange_lines
    }

    CORRIDORS {
        string corridor_id PK
        string name
        string zone
        string origin_code
        string destination_code
        float total_length_km
    }

    CORRIDOR_STATIONS {
        int id PK
        string corridor_id FK
        string station_code FK
        int sequence
        float distance_km
    }

    TRAIN_SERVICES {
        string service_code PK
        string name
        string corridor_id FK
        string direction
        string service_type
    }

    SERVICE_STOPPING_PATTERNS {
        int id PK
        string service_code FK
        string station_code FK
        boolean is_stopping
    }

    DISRUPTION_INCIDENTS {
        string incident_id PK
        string corridor_id FK
        string from_station_code FK
        string to_station_code FK
        string incident_type
        string track_affected
        string severity
        string status
        string description
        string source_attribution
        int speed_restriction_kmh
        boolean is_track_blocked
        int estimated_delay_min
        datetime reported_at
    }

    PASSENGER_REPORTS {
        string report_id PK
        string station_code FK
        string corridor_id FK
        string incident_category
        string user_description
        string status
        float reliability_score
        int corroboration_count
        datetime created_at
        datetime expires_at
    }
```

---

## 5. Mathematical Formulations & Algorithms

### 5.1 Haversine Distance Metric
For coordinate pairs $(\phi_1, \lambda_1)$ and $(\phi_2, \lambda_2)$ in radians:
$$a = \sin^2\left(\frac{\Delta\phi}{2}\right) + \cos(\phi_1)\cos(\phi_2)\sin^2\left(\frac{\Delta\lambda}{2}\right)$$
$$c = 2 \cdot \text{atan2}\left(\sqrt{a}, \sqrt{1-a}\right)$$
$$d = R \cdot c \quad (R = 6371.0\text{ km})$$

### 5.2 Multi-Zone Geofencing State Transitions
$$\text{Alert}(d) = \begin{cases} 
\text{DESTINATION\_ARRIVED} & \text{if } d \le 0.8\text{ km} \\
\text{PRE\_DESTINATION\_APPROACHING} & \text{if } 0.8\text{ km} < d \le 2.0\text{ km} \\
\text{NORMAL\_PROGRESS} & \text{if } d > 2.0\text{ km}
\end{cases}$$

Overshoot / Missed Stop Condition:
$$\text{MissedStop} = \left( d_{\text{current}} > d_{\text{min\_recorded}} + 0.8\text{ km} \right) \land \left( d_{\text{min\_recorded}} < 2.5\text{ km} \right) \land (\text{consecutive} \ge 3)$$

### 5.3 Graph-Based Rerouting Under Disruption
Let $G = (V, E, w)$ be the railway network graph where $V$ represents stations and $E$ represents track connections or official skywalk/metro transfers.
When an incident blocks an edge $(u, v)$ on track $T$, edge weight is transformed:
$$w'(e) = \begin{cases} 
\infty \text{ (edge removed)} & \text{if } \text{is\_track\_blocked} = \text{true} \\
w(e) + \text{delay\_penalty} & \text{if speed restricted}
\end{cases}$$
The alternative route engine computes:
$$\mathcal{P}^* = \arg\min_{\mathcal{P} \in \Pi(S, D)} \sum_{e \in \mathcal{P}} w'(e) + \sum_{\tau \in \text{Transfers}(\mathcal{P})} \text{cost}(\tau)$$
subject to the invariant:
$$\forall e \in \mathcal{P}, \quad \text{mode}(e) \neq \text{UNAUTHORIZED\_TRACK\_WALKING}$$
