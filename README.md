# RawiAlert — Intelligent Mumbai Local Commuter Assistance System

[![Platform: Android](https://img.shields.io/badge/Platform-Android%2014%2B%20(API%2034)-green.svg)](https://developer.android.com)
[![Backend: FastAPI](https://img.shields.io/badge/Backend-FastAPI%200.110%2B-009688.svg)](https://fastapi.tiangolo.com)
[![Engine: NetworkX](https://img.shields.io/badge/Graph%20Engine-NetworkX%203.2-blue.svg)](https://networkx.org)
[![Offline First: Room/SQLite](https://img.shields.io/badge/Offline%20First-Room%20%2F%20SQLite-orange.svg)](https://developer.android.com/training/data-storage/room)
[![License: MIT](https://img.shields.io/badge/License-MIT-purple.svg)](LICENSE)

> *"Don't just tell passengers where their train is. Help them understand what's happening, avoid travel mistakes and decide what to do next."*

---

## 1. Executive Summary & Vision

The **Intelligent Mumbai Local Commuter Assistance System (RawiAlert)** is an offline-first, passenger-centric mobility intelligence platform architected for the Mumbai suburban railway network — one of the densest and most heavily utilized public transit networks on Earth, transporting upwards of 7.5 million daily commuters.

In high-density suburban rail, existing transit utilities frequently fail because they presuppose reliable 4G/5G cell connectivity inside crowded steel rakes, depend on single-point GPS readings that confuse parallel fast/slow tracks, and present raw timetable estimates as live facts. RawiAlert bridges this critical gap through **deterministic stopping intelligence**, **autonomous offline journey monitoring**, **graph-based disruption rerouting**, and **multi-tiered incident corroboration**.

---

## 2. Core V1.0 Functional Modules

All four modules are fully defined and delivered in the initial V1.0 architecture:

### 🚆 Module 1: Smart Boarding Intelligence
- **Fast vs. Slow Service Stopping Logic:** Evaluates scheduled stopping patterns against user destination.
- **Wrong-Train Early Warning:** Displays an unambiguous alert when a passenger selects a fast or semi-fast train that skips their target station (e.g., warns passengers boarding a Fast train at CSMT for Nahur or Kanjurmarg).
- **Service Verification & Confidence Flags:** Distinctly labels timetable schedules, verified operational alerts, and unverified data.

### 🛡️ Module 2: Offline Journey Guardian
- **Zero-Connectivity Operation:** Complete station database, corridor sequence tables, and stopping patterns reside locally in an Android Room/SQLite database.
- **Adaptive Foreground GPS Geofencing:** Multi-stage proximity alerting (Pre-destination alert at ~2.0 km, Final alert at ~800 m) with sound, custom vibration sequences, and multilingual audio prompts.
- **Missed-Stop & Deviation Detection:** Detects when a passenger has overshot their destination or deviated from their scheduled corridor.
- **Battery-Conscious Polling:** Dynamically scales GPS request intervals based on distance to the upcoming checkpoint.

### ⚠️ Module 3: Network Disruption Intelligence
- **Incident Lifecycle State Machine:** Tracks incidents through a verifiable lifecycle: `Reported` ➔ `Under Verification` ➔ `Confirmed` ➔ `Ongoing` ➔ `Partially Restored` ➔ `Restored`.
- **Topological Alternative Routing:** Uses Dijkstra / A* over a railway graph model (NetworkX) to find operational alternatives around track closures, signal failures, or OHE breakdowns.
- **Passenger Safety First:** Excludes dangerous suggestions (strictly forbids track walking or crossing restricted railway zones) and incorporates approved multi-modal transfer nodes (e.g., Dadar CR/WR skywalk, Ghatkopar Metro 1).

### 👥 Module 4: Passenger Intelligence Layer
- **Crowdsourced Incident Ingestion:** Structured commuter reporting covering delays, overcrowding, unannounced track regulation, and hazards.
- **Spatial & Temporal Deduplication:** Clusters reports within geographic station radius and a 15-minute rolling window.
- **Confidence Scoring:** Elevates commuter reports to corroborated status only after minimum report thresholds ($N \ge 3$) are reached.
- **Time-to-Live (TTL) Decay:** Automatic expiry of stale reports ($120\text{ mins}$) to eliminate outdated alerts.

---

## 3. Foundational Railway Simulation

RawiAlert includes a built-in topological simulation module with an initial historical case study:
- **Case Study:** The **October 26, 2026 Kanjurmarg–Bhandup Signal & Relay Failure** (relay-room fire disrupting Vikhroli–Bhandup signalling, compounded by an OHE power trip between Thane–Mulund).
- Demonstrates upstream train bunching, down-corridor delay propagation, and dynamic alternative route generation via Road/Metro interchange points.

---

## 4. System Architecture Overview

```
                      +---------------------------------------+
                      |         Android Mobile Client         |
                      |    (Jetpack Compose + MVVM Clean)     |
                      +-------------------+-------------------+
                                          |
                      +-------------------+-------------------+
                      |      Offline Room SQLite Cache        |
                      |  Stations, Corridors, Service Pattern |
                      +-------------------+-------------------+
                                          | (HTTPS Sync)
                                          v
                      +---------------------------------------+
                      |      FastAPI Backend Gateway          |
                      |    (Python 3.11+ / RESTful API)       |
                      +-------------------+-------------------+
                                          |
                 +------------------------+------------------------+
                 |                                                 |
                 v                                                 v
  +-----------------------------+                   +-----------------------------+
  |   Railway Graph Engine      |                   | Disruption & Crowdsource    |
  | (NetworkX Dijkstra / A*)    |                   | Corroboration Engine        |
  +-----------------------------+                   +-----------------------------+
                 |                                                 |
                 +------------------------+------------------------+
                                          |
                                          v
                      +---------------------------------------+
                      |     PostgreSQL / SQLite Database      |
                      |   Stations, Services, Incidents, Logs |
                      +---------------------------------------+
```

---

## 5. Technology Stack

- **Android App:** Kotlin 2.0+, Jetpack Compose, Android Jetpack (Room, ViewModel, StateFlow, WorkManager), Google Play Services Location (FusedLocationProviderClient), Material Design 3.
- **Backend API:** Python 3.11+, FastAPI, Pydantic v2, SQLAlchemy 2.0, Uvicorn.
- **Network Intelligence:** NetworkX, SciPy, custom Dijkstra/A* graph traversal.
- **Storage:** PostgreSQL 16 (backend persistence) / SQLite (embedded development & Android Room).
- **Internationalization:** English, Hindi (हिन्दी), Marathi (मराठी).

---

## 6. Directory Structure

```
RawiAlert/
├── android/            # Native Android Jetpack Compose application
├── backend/            # FastAPI Python backend application
├── data/               # Curated Mumbai suburban railway datasets
├── database/           # Database migration scripts and schema DDL
├── docs/               # System architecture and engineering documents
├── scripts/            # Database seeding and simulation execution scripts
└── tests/              # Backend and mobile automated test suites
```

---

## 7. Quickstart Guide

### Backend Setup (Python 3.11+)

```bash
# Navigate to backend directory
cd backend

# Create and activate virtual environment
python -m venv .venv
source .venv/bin/activate  # On Windows: .venv\Scripts\activate

# Install dependencies
pip install -r requirements.txt

# Run database seed script
python ../scripts/seed_database.py

# Launch FastAPI server
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

FastAPI Interactive API Documentation will be available at:  
`http://localhost:8000/docs`

### Android App Setup (Android Studio / Gradle)

1. Open the `android` folder in Android Studio (Koala Feature Drop or newer).
2. Sync Project with Gradle Files.
3. Configure `android/app/src/main/res/values/config.xml` with your backend URL (Default: `http://10.0.2.2:8000/api/v1` for the emulator).
4. Run on an Android Emulator or physical device (Min SDK: 26, Target SDK: 35).

---

## 8. Development Roadmap

- [x] **Phase 1: Project Discovery, Architecture & Clean Repository Setup**
- [ ] **Phase 2: Comprehensive Mumbai Railway Station & Service Pattern Datasets**
- [ ] **Phase 3: Backend REST APIs & Graph-Based Routing Engine**
- [ ] **Phase 4: Android Jetpack Compose Application & Local Room Database**
- [ ] **Phase 5: Offline Journey Guardian with Foreground Location Service**
- [ ] **Phase 6: Disruption Intelligence, Crowdsourced Corroboration & Simulation**
- [ ] **Phase 7: End-to-End Validation, Test Reports & Production Readiness**

---

## 9. License

This project is licensed under the MIT License — see the LICENSE file for details.
