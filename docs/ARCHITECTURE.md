# System Architecture and Engineering Design Document
## Intelligent Mumbai Local Commuter Assistance System (V1.0)

**Document Version:** 1.0.0  
**Project Codename:** RawiAlert (Intelligent Suburban Rail Passenger Guardian)  
**Target Network:** Mumbai Suburban Railway (Western & Central Railway Corridors)  
**Author:** Chief Software Architect & Engineering Lead  

---

## 1. Executive Project Overview

The **Intelligent Mumbai Local Commuter Assistance System** is an offline-first, passenger-centric mobility intelligence platform engineered specifically for the complexities and operational hazards of the Mumbai suburban railway network (handling over 7.5 million daily commuters across Western, Central, and Harbour lines).

Unlike traditional transit apps that rely purely on static timetables or unverified user chatter, this platform addresses the four critical failure modes commuters encounter every day:
1. **Boarding Wrong Services:** Confusion between Slow and Fast services resulting in overshooting stations.
2. **Connectivity Blackouts:** Unreliable mobile data in crowded rakes, steel coaches, and trackside dead zones rendering online-only apps unusable.
3. **Disruption Paralyzation:** Sudden signal, relay-room, or Overhead Equipment (OHE) failures leaving commuters stranded without verified impact analysis or viable alternatives.
4. **Information Asymmetry:** Rumors and crowdsourced noise without validation, corroboration, or status progression.

RawiAlert combines a deterministic railway graph topology engine, an offline-first Android journey sentinel using Room and foreground GPS geo-fencing, an intelligent graph rerouting and disruption engine, and a multi-tiered passenger report corroboration pipeline.

---

## 2. Refined Problem Statement

### Operational Reality of Mumbai Suburban Railway:
- **Parallel multi-track corridors:** Up and Down Fast (Through) lines run parallel to Up and Down Slow (Local) lines within mere meters of each other.
- **Selective Stopping Regimes:** Fast trains skip minor stations (e.g., a Fast Central train stopping at Dadar, Kurla, Ghatkopar, Bhandup, Thane, skipping Vidyavihar, Kanjurmarg, Nahur).
- **Physical Sensor Constraints:** GPS accuracy inside metal train cars degrades to $\pm 25-50\text{ meters}$, making naive single-point GPS unable to differentiate whether a train is on the Fast or Slow track.
- **Network Outages:** Cell tower saturation at junction stations (Dadar, Kurla, Kalyan, Andheri) cuts off internet connectivity exactly when commuters need disruption alerts most.
- **Cascading Disruptions:** A failure at a key bottleneck (e.g., Kanjurmarg relay room fire or Thane OHE parting) creates immediate headway bunching, train regulation, and corridor halts.

### The System's Core Mandate:
*"Don't just tell passengers where their train is. Help them understand what's happening, avoid travel mistakes and decide what to do next."*

---

## 3. Functional Requirements (V1.0 Scope)

### Module 1: Smart Boarding Intelligence
- **Station Directory:** Unified database of Mumbai suburban stations with unique CRS codes, bilingual names (English, Hindi, Marathi), platform topology, and corridor associations.
- **Service Pattern Resolution:** Accurate representation of Fast (F), Slow (S), Semi-Fast (SF), and AC local stopping patterns.
- **Stopping Verification:** Deterministic evaluation of whether a selected train service pattern halts at the commuter's selected destination.
- **Wrong-Train Early Warning:** Immediate visual and audible alert during journey setup if a selected service will skip the commuter's destination.
- **Confidence & Freshness Flagging:** Explicit categorization distinguishing scheduled timetables from live verified announcements and crowdsourced signals.

### Module 2: Offline Journey Guardian
- **Autonomous Local Execution:** 100% functional journey monitoring without active internet connection using a pre-synced Room/SQLite database.
- **Multi-Zone Geo-Fencing:** Pre-destination proximity alert (configurable at 2.0 km) and final destination alert (configurable at 800 m).
- **Station Sequence & Missed-Stop Tracking:** State machine detecting when the current location has moved beyond the destination station along the corridor vector without journey completion.
- **Deviation & Divergence Detection:** Velocity and corridor bounding checks to alert passengers if the train appears to diverge from the planned route.
- **Battery-Conscious Foreground Service:** Adaptive GPS polling interval tied to distance-to-next-checkpoint ($10\text{s}$ distant, ramping up to $3\text{s}$ within alert boundaries).
- **Multilingual Alerting:** Text, vibration sequences, and audio cues in English, Hindi, and Marathi.

### Module 3: Network Disruption Intelligence
- **Incident Categorization:** Classification of signal failures, OHE breakage, track fractures, relay-room fires, waterlogging, train bunching, and station closures.
- **Lifecycle State Machine:** Strict status transitions (`Reported` $\rightarrow$ `Under Verification` $\rightarrow$ `Confirmed` $\rightarrow$ `Ongoing` $\rightarrow$ `Partially Restored` $\rightarrow$ `Restored`).
- **Graph-Based Alternative Routing:** Dynamic Dijkstra / A* graph search over the railway topology graph with failed edges disabled or cost-weighted.
- **Passenger Safety Safeguards:** Strict refusal to recommend walking on railway tracks or traversing restricted rights-of-way; multi-modal alternatives incorporate official interchange stations (e.g., Dadar CR/WR footbridge, Ghatkopar Metro Line 1, Andheri Metro Line 1/2A).

### Module 4: Passenger Intelligence Layer
- **Crowdsourced Incident Ingestion:** Structured reporting interface with station/track context, incident type, and optional media reference.
- **Deduplication & Clustering:** Spatial (geohash / station radius) and temporal ($\Delta t \le 15\text{ mins}$) clustering of reports.
- **Corroboration & Confidence Scoring:** Bayesian-inspired credibility score that requires multiple distinct commuter reports before promoting an incident from unverified to corroborated.
- **Automatic TTL Decay:** Decay and expiry of stale incident reports ($120\text{ mins}$ default TTL) unless re-confirmed.

### Foundational Network Simulation
- **Topological Simulation Engine:** Digital twin graph representing Central Line (CSMT to Kalyan/Kasara/Karjat) and Western Line (Churchgate to Dahanu Road).
- **Disruption Injection:** Ability to simulate blockages, speed restrictions, and relay failures (including the October 26, 2026 Kanjurmarg-Bhandup case study).
- **Propagation Modeling:** Visual demonstration of upstream train bunching, headway decay, and alternative route recalculation.

---

## 4. Non-Functional Requirements

| Metric | Target | Verification Method |
| :--- | :--- | :--- |
| **Offline Reliability** | 100% of Module 1 & 2 operations succeed with zero network connectivity | Airplane mode end-to-end integration test suite |
| **Battery Consumption** | $< 4.5\%$ battery drain per 1 hour of active journey tracking | Android Battery Historian profile under foreground GPS service |
| **API Latency** | $P_{95} \le 120\text{ ms}$ for route queries and disruption status | Locust / k6 load testing on FastAPI backend |
| **Graph Query Time** | $\le 15\text{ ms}$ for full-network Dijkstra recalculation | Microbenchmarks on 150-node multi-edge railway graph |
| **Data Integrity** | Strict schema validation via Pydantic v2 and Room SQLite foreign keys | Comprehensive automated migrations and constraint checks |
| **Accessibility & Localization** | WCAG 2.1 AA compliance; full string tables for English, Hindi (hi), Marathi (mr) | Jetpack Compose semantic testing & localized string parity |

---

## 5. System Architecture Diagram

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
        Gateway["FastAPI Gateway & Auth / Rate Limiting"]
        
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

## 6. Android Architecture Diagram

```mermaid
flowchart TD
    subgraph Presentation ["Presentation Layer (Jetpack Compose + MVVM)"]
        HomeScreen["Home Dashboard Screen"]
        BoardingScreen["Smart Boarding Verification Screen"]
        JourneyScreen["Active Journey Guardian Screen"]
        DisruptionScreen["Disruption & Alerts Screen"]
        CommunityScreen["Community Incident Reporting Screen"]
        NetworkScreen["Interactive Network Graph Screen"]
        
        VM["ViewModels\n(StateFlow / MVI Events)"]
        HomeScreen --> VM
        BoardingScreen --> VM
        JourneyScreen --> VM
        DisruptionScreen --> VM
        CommunityScreen --> VM
        NetworkScreen --> VM
    end

    subgraph Domain ["Domain Layer (Business Logic & Use Cases)"]
        VerifyStopUseCase["VerifyTrainStopsAtDestinationUseCase"]
        TrackJourneyUseCase["TrackJourneyProgressUseCase"]
        DetectMissedStopUseCase["DetectMissedStopUseCase"]
        CalculateAltRouteUseCase["CalculateAlternativeRouteUseCase"]
        SubmitReportUseCase["SubmitPassengerReportUseCase"]
        
        VM --> Domain
    end

    subgraph Service ["Background Services"]
        FGService["JourneyGuardianForegroundService\n(Persistent Notification, WakeLock, Audio/Vibe Alert)"]
        FusedLoc["Google Location Services / FusedLocationProvider"]
        FusedLoc --> FGService
        FGService --> TrackJourneyUseCase
        FGService --> DetectMissedStopUseCase
    end

    subgraph Data ["Data Layer (Repository Pattern & Offline Cache)"]
        Repo["RailwayRepositoryImpl"]
        RoomLocal["Local DataSource (Room DAO)"]
        RemoteAPI["Remote DataSource (Retrofit API Service)"]
        
        Domain --> Repo
        Repo --> RoomLocal
        Repo --> RemoteAPI
    end
```

---

## 7. Backend Architecture Diagram

```mermaid
flowchart TD
    subgraph API ["FastAPI HTTP Controllers (/api/v1)"]
        StationRouter["/stations\n- List stations by corridor\n- Station detail & platforms"]
        ServiceRouter["/services\n- Stopping patterns\n- Fast/Slow compatibility check"]
        DisruptionRouter["/disruptions\n- Active verified incidents\n- Disruption timeline"]
        RoutingRouter["/routes\n- Alternative routing graph search"]
        ReportRouter["/passenger-reports\n- Ingest, corroborate, cluster"]
        SimRouter["/simulation\n- Disruption injection\n- Historical scenario replay"]
    end

    subgraph Core ["Core Intelligence Engines"]
        GraphEngine["Railway Graph Engine\n(NetworkX MultiDiGraph)"]
        Corroborator["Corroboration & Credibility Engine\n(Spatial/Temporal Clustering)"]
        PatternMatcher["Stopping Pattern Matcher\n(Bitmask / Set Intersection)"]
        SimEngine["Network Disruption Simulator\n(Propagating Delays & Bottlenecks)"]
    end

    subgraph Persistence ["Persistence Layer"]
        SQLAlchemy["SQLAlchemy 2.0 ORM + Alembic Migrations"]
        DB[(PostgreSQL / SQLite Database)]
        SeedData["Versioned Railway Topology JSONs"]
    end

    StationRouter --> GraphEngine
    ServiceRouter --> PatternMatcher
    DisruptionRouter --> GraphEngine
    RoutingRouter --> GraphEngine
    ReportRouter --> Corroborator
    SimRouter --> SimEngine

    GraphEngine --> SQLAlchemy
    Corroborator --> SQLAlchemy
    PatternMatcher --> SQLAlchemy
    SimEngine --> SQLAlchemy
    SQLAlchemy --> DB
    SQLAlchemy --> SeedData
```

---

## 8. Database Entity-Relationship (ER) Model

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
        string station_code PK "e.g. CSMT, BY, DR, CLA, TNA, KYN, CCG, BVI"
        string name_en "English Name"
        string name_hi "Hindi Name"
        string name_mr "Marathi Name"
        float latitude "WGS84 Lat"
        float longitude "WGS84 Lon"
        int platform_count "Total Platforms"
        boolean is_junction "Is Interchange Node"
        string interchange_lines "e.g. CR,WR,HARBOUR,METRO1"
    }

    CORRIDORS {
        string corridor_id PK "e.g. CR_MAIN, WR_MAIN, CR_HARBOUR"
        string name "Central Railway Main Line"
        string code "CR"
        string line_type "BROAD_GAUGE_SUBURBAN"
    }

    CORRIDOR_STATIONS {
        int id PK
        string corridor_id FK
        string station_code FK
        int sequence_order "Sequential ordering along corridor"
        float distance_from_origin_km "Cumulative km"
    }

    TRAIN_SERVICES {
        string service_code PK "e.g. CR_FAST_DOWN, WR_SLOW_UP"
        string corridor_id FK
        string origin_station FK
        string destination_station FK
        string service_type "SLOW, FAST, SEMI_FAST, AC_FAST"
        string direction "UP, DOWN"
    }

    SERVICE_STOPPING_PATTERNS {
        int id PK
        string service_code FK
        string station_code FK
        int stop_sequence "Stop order"
        boolean is_stopping "True=Halts, False=Skips (Fast skip)"
    }

    DISRUPTION_INCIDENTS {
        string incident_id PK
        string corridor_id FK
        string from_station_code FK
        string to_station_code FK
        string incident_type "SIGNAL, OHE, RELAY_ROOM, WATERLOGGING, DERAILMENT"
        string severity "MINOR, MODERATE, SEVERE, CRITICAL"
        string status "REPORTED, UNDER_VERIFICATION, CONFIRMED, ONGOING, RESTORED"
        string description "Detailed technical report"
        string source_attribution "OFFICIAL_RAILWAY, CORROBORATED_COMMUTER, SIMULATED"
        datetime reported_at
        datetime verified_at
        datetime estimated_restoration
        datetime restored_at
    }

    PASSENGER_REPORTS {
        string report_id PK
        string station_code FK
        string corridor_id FK
        string incident_category "OVERCROWDING, DELAY, UNANNOUNCED_HALT, TRACK_HAZARD"
        string user_description
        float user_latitude
        float user_longitude
        string status "PENDING, CORROBORATED, REJECTED, EXPIRED"
        float reliability_score "Bayesian 0.0 - 1.0"
        datetime created_at
        datetime expires_at
    }
```

---

## 9. Railway Network Graph Model

The railway network is modeled as an attributed Multi-Directed Graph $G = (V, E)$ where:
- **Vertices $V$:** Station nodes with geospatial attributes $(\text{lat}, \text{lon})$, platform metadata, and interchange flags.
- **Edges $E$:** Directed railway tracks connecting station $u$ to station $v$.
  - Edge attributes: `distance_km`, `travel_time_min`, `track_type` (`SLOW`, `FAST`, `HARBOUR`), `capacity_headway_min`, `operational_status` (`OPERATIONAL`, `DEGRADED`, `BLOCKED`).
- **Transfer Edges $E_{\text{transfer}}$:** Inter-line walking or skywalk transfers (e.g. Dadar CR $\leftrightarrow$ Dadar WR, Ghatkopar CR $\leftrightarrow$ Ghatkopar Metro Line 1) with fixed transfer penalties (e.g. 5–8 minutes transfer cost).

### Graph Rerouting Algorithm under Disruptions:
When an incident is confirmed between station $u$ and station $v$ on track type $T$:
1. The corresponding edge $e = (u, v, T)$ is either:
   - **Removed** (in case of total line blockage / derailment / OHE drop), or
   - **Penalized with dynamic weight multiplier** $w'(e) = w(e) \times (1 + \alpha_{\text{severity}})$ (in case of speed restriction or signal failure).
2. The alternative route calculation computes:
   $$\min_{\pi \in \Pi(S, D)} \sum_{e \in \pi} \left( \text{cost}(e) + \text{transfer\_penalty}(e) \right)$$
   subject to the constraint that no edges marked `BLOCKED` or requiring passenger track-walking are included.

---

## 10. API Specification Summary

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/stations` | Query stations filtered by corridor, search query, or junction flag |
| `GET` | `/api/v1/stations/{station_code}` | Detailed station profile, platforms, coordinates, and lines |
| `GET` | `/api/v1/corridors` | List railway corridors (Central Main, Western, Harbour) |
| `GET` | `/api/v1/services/verify-stop` | Validate if a service (or service type) stops at source and destination |
| `GET` | `/api/v1/services/stopping-pattern` | Retrieve full ordered stop-list indicating skipped vs stopping stations |
| `GET` | `/api/v1/disruptions` | Fetch active railway disruptions with severity, line, and status |
| `GET` | `/api/v1/disruptions/{incident_id}` | Detailed incident impact analysis, affected stations, and source |
| `POST` | `/api/v1/routes/alternatives` | Calculate optimal graph-based alternative routes avoiding active disruptions |
| `POST` | `/api/v1/passenger-reports` | Ingest passenger reports with rate limiting and deduplication |
| `GET` | `/api/v1/passenger-reports/feed` | Verified and corroborated passenger reports feed |
| `GET` | `/api/v1/network/topology` | Full network graph topology (nodes, edges, statuses) for visualization |
| `POST` | `/api/v1/simulation/scenarios/run` | Execute disruption scenario (e.g. Kanjurmarg-Bhandup historical case study) |
| `GET` | `/api/v1/sync/bootstrap` | Offline bootstrap payload containing all stations, corridors, and patterns |

---

## 11. Module-Wise Implementation Plan

```mermaid
gantt
    title RawiAlert V1.0 Implementation Roadmap
    dateFormat  YYYY-MM-DD
    section Phase 1: Setup & Data
    Git repo & Project Scaffolding       :done, p1, 2026-11-09, 1d
    Railway Station & Corridor Datasets   :active, p2, 2026-11-09, 1d
    Backend FastAPI & SQLAlchemy DB      :active, p3, 2026-11-09, 1d
    section Phase 2: Core Modules
    Module 1: Smart Boarding Engine      :p4, after p3, 1d
    Module 2: Offline Journey Guardian   :p5, after p4, 2d
    Module 3: Disruption & Rerouting     :p6, after p5, 1d
    Module 4: Passenger Crowdsourcing    :p7, after p6, 1d
    section Phase 3: Simulation & QA
    Simulation: Kanjurmarg Relay Case    :p8, after p7, 1d
    End-to-End Testing & Verification   :p9, after p8, 1d
```

---

## 12. Technology Justification

| Technology | Role | Justification |
| :--- | :--- | :--- |
| **Android / Kotlin** | Native Mobile App | Direct access to low-level Android Location Services, Background Services, Foreground Notifications, and Audio/Haptic drivers without cross-platform overhead. |
| **Jetpack Compose** | UI Framework | Declarative, modern UI architecture enabling responsive dark/light themes, high contrast accessibility, and reactive StateFlow integration. |
| **Room / SQLite** | Local Database | Rock-solid offline SQL database with compile-time query verification, migration paths, and zero network dependency. |
| **Python 3.11+ / FastAPI** | Backend API | High throughput, native async support, automated OpenAPI doc generation, and seamless integration with scientific Python graph libraries. |
| **NetworkX** | Graph Engine | Battle-tested graph data structures with native support for multi-directed graphs, Dijkstra, A*, and dynamic edge weight modifications. |
| **Pydantic v2** | Data Validation | High performance C-based validation ensuring zero corrupted data ingress. |

---

## 13. Technical Risks and Mitigation Strategies

| Risk | Impact | Mitigation Strategy |
| :--- | :--- | :--- |
| **GPS Inaccuracy in Parallel Tracks** | Wrong track estimation | System **never** claims track identification solely from GPS; relies on user-selected service pattern and uses GPS strictly for corridor distance progress and destination geofencing. |
| **Android Background Execution Limits** | Notification killed by OS | Implement standard Foreground Service with ongoing persistent notification (`FOREGROUND_SERVICE_TYPE_LOCATION`) and explicit battery optimization exemption guidelines. |
| **Network Data Blackouts** | Commuter stranded | All route validation, station sequence resolution, and proximity alarms run purely against local Room SQLite database with pre-downloaded packs. |
| **Spam / Fake Disruption Reports** | Panic or false alerts | Multi-tiered corroboration requiring spatial/temporal clustering ($N \ge 3$ distinct reports within 15 min window) before promoting to corroborated status; official railway feeds remain clearly segregated. |

---

## 14. Repository Structure

```
RawiAlert/
├── .gitignore                      # Comprehensive ignores for Android, Python, DB, IDE
├── .env.example                    # Template environment variables
├── README.md                       # Master product documentation
├── docs/                           # Architecture, diagrams, specifications
│   └── ARCHITECTURE.md             # This comprehensive engineering blueprint
├── data/                           # Railway datasets (GeoJSON, station profiles, timetable)
│   ├── stations_mumbai.json        # Central and Western line stations
│   ├── corridors_mumbai.json       # Line definitions and sequence orders
│   └── stopping_patterns.json      # Fast vs Slow stopping patterns
├── backend/                        # FastAPI Python Backend
│   ├── app/
│   │   ├── main.py                 # FastAPI application factory
│   │   ├── config.py               # Pydantic Settings
│   │   ├── models/                 # SQLAlchemy ORM models
│   │   ├── schemas/                # Pydantic request/response schemas
│   │   ├── api/                    # Versioned REST route controllers
│   │   │   ├── v1/
│   │   │   │   ├── stations.py     # Station endpoints
│   │   │   │   ├── services.py     # Train stopping verification
│   │   │   │   ├── disruptions.py  # Incident management
│   │   │   │   ├── routes.py       # Alternative route engine
│   │   │   │   ├── reports.py      # Crowdsourced passenger reports
│   │   │   │   └── simulation.py   # Historical & live simulation
│   │   ├── services/               # Core business logic
│   │   │   ├── graph_service.py    # NetworkX railway graph
│   │   │   ├── corroboration.py    # Incident clustering & scoring
│   │   │   └── simulation_service.py # Disruption propagation engine
│   │   └── db/                     # DB session & initialization
│   ├── requirements.txt            # Python dependencies
│   └── Dockerfile                  # Containerization specification
├── android/                        # Android Jetpack Compose Application
│   ├── app/
│   │   ├── build.gradle.kts        # Android build configuration
│   │   └── src/
│   │       └── main/
│   │           ├── AndroidManifest.xml
│   │           ├── java/com/rawialert/
│   │           │   ├── data/       # Room database, DAO, entities, repository
│   │           │   ├── domain/     # Use cases and business models
│   │           │   ├── service/    # Foreground Journey Guardian service
│   │           │   └── ui/         # Jetpack Compose UI screens and themes
│   │           └── res/            # Drawables, strings (en, hi, mr), values
│   ├── build.gradle.kts            # Project level Gradle script
│   └── settings.gradle.kts         # Gradle settings
├── scripts/                        # Development, data seeding, and validation scripts
│   ├── seed_database.py            # Populate database from static data
│   └── run_simulation_demo.py      # Run Kanjurmarg case study demonstration
└── tests/                          # Automated tests
    ├── backend/                    # Pytest backend API and engine tests
    └── android/                    # Android unit and logic tests
```
