# PHASE 8: SECURITY, PRIVACY, AND ANTI-SPOOFING REASSESSMENT REPORT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Project:** Sanketra Saathi (RawiAlert)  
**Audit Component:** Backend API Security, Passenger Location Privacy & Crowdsourcing Integrity  
**Lead Auditor:** Backend & API Security Engineer, Privacy and Data Protection Auditor  
**Audit Date:** 2026-11-09  
**Status:** **CONDITIONAL PASS (PRIVACY CERTIFIED / PLAY INTEGRITY REQUIRED BEFORE OPEN DEPLOYMENT)**  

---

## 1. PASSENGER LOCATION PRIVACY AUDIT

### 1.1 Privacy by Architecture (Zero Server Tracking)
The audit inspected all network calls, API endpoint schemas, and data persistence models to evaluate location privacy:
- **Routing API (`/routes/alternatives`):**
  - Schema: `AlternativeRouteRequest` accepts only `origin_code` and `destination_code`.
  - Zero fields for `user_latitude`, `user_longitude`, GPS speed, or user movement trails exist in the request schema.
  - Commuter location is never sent to the routing engine.
- **Journey Guardian Geofencing:**
  - Evaluated entirely on-device in `TrackJourneyProgressUseCase.kt`.
  - GPS coordinates remain inside local device RAM and Room SQLite database.
  - No HTTP requests transmitting GPS coordinates occur during active journey tracking.
- **Incident Reporting:**
  - `PassengerReportCreate` accepts optional coordinates only for verifying physical proximity to the reported station.
  - Reports collect no commuter names, phone numbers, email addresses, IMEI, IMSI, or MAC addresses.
  - In-memory reports expire after 120 minutes and are pruned on retrieval.

---

## 2. CROWDSOURCING INTEGRITY & SYBIL RESISTANCE AUDIT

### 2.1 Deduplication Architecture (`corroboration_service.py`)
- Previous audits identified a critical defect where repeated reports from one device inflated corroboration counts.
- **Remediation Implemented:**
  ```python
  distinct_clients = set()
  for r in cluster_reports:
      if r.get("is_spatially_valid", True):
          cid = r.get("client_id")
          if cid:
              distinct_clients.add(cid)
  if is_spatially_valid and client_id:
      distinct_clients.add(client_id)
  corroboration_count = max(1, len(distinct_clients) + anonymous_valid_count)
  ```
- **Validation:** Tested 10 consecutive submissions from `SPAMMER_BOT_99`. Corroboration count remained locked at 1.

### 2.2 Spatial Outlier Rejection
- Proximity requirement: Submitted GPS coordinates must be within $2.5\text{ km}$ of the reported station.
- If $> 2.5\text{ km}$ (e.g. reporting Kalyan from Churchgate):
  - `is_spatially_valid = False`
  - 60% penalty applied to Bayesian confidence
  - Promotion to `CORROBORATED` status is blocked.

### 2.3 Residual Sybil Risk (DEF-06)
- **Vulnerability Analysis:** In the current open REST API implementation without user authentication, an adversary writing a Python script can synthesize distinct arbitrary `client_id` strings (e.g. `device_1`, `device_2`, `device_3`) from a single machine.
- **Required Production Gate:** Before deploying an open public pilot on the Internet, the backend must integrate:
  1. Google Play Integrity API hardware attestation on the Android client.
  2. Reverse proxy IP rate limiting (e.g. Nginx `limit_req_zone`, 10 reports / minute per IP).

---

## 3. API SECURITY & RESILIENCE

### 3.1 SQL Injection Sanitization
- Tested injections across station search, path variables, and boarding payloads:
  `' OR 1=1 --`, `'; DROP TABLE stations; --`, `CSMT' UNION SELECT * FROM stations --`, `../../etc/passwd`.
- **Results:** Handled cleanly with HTTP 200/400/404; zero SQL syntax errors, zero 500 crashes, zero stack trace leakages.

### 3.2 CORS & Request Handling
- `CORSMiddleware` configured in `app/main.py`.
- In development, `CORS_ORIGINS` includes `"*"`. Before public production deployment, `CORS_ORIGINS` must be locked strictly to production domains.