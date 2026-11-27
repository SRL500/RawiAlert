# PHASE 5: SECURITY, PRIVACY, AND RELIABILITY AUDIT

> **Note:** The product was subsequently renamed to **RawiAlert**. References to "Sanketra Saathi" in this historical document reflect the product identity at the time of the audit.
**Production Name:** Sanketra Saathi  
**Historical Codename:** RawiAlert  
**Repository Branch:** `main`  
**Audit Phase:** Phase 5 of 7  
**Date:** 2026-11-09  
**Status:** COMPLETED — CERTIFIED FOR PHASE 6 PROCEEDING  

---

## 1. EXECUTIVE SUMMARY

Phase 5 of the sequential engineering audit for **Sanketra Saathi** (RawiAlert) conducted an exhaustive security assessment, passenger privacy audit, anti-spoofing review, and system reliability evaluation across backend REST services and mobile client integration touchpoints.

### Key Audit Findings & Remediations:
- **Critical Deduplication Defect Discovered & Resolved:** Identified a vulnerability in `corroboration_service.py` where a single client device submitting repeated reports could increment the cluster's `corroboration_count` over multiple cycles. Refactored the engine to calculate unique valid client sets (`distinct_clients`), guaranteeing that no matter how many times an adversarial device spams an incident, its contribution can never exceed 1.
- **Client Identity Forwarding Fixed:** `PassengerReportCreate` and `api/v1/reports.py` were upgraded to accept and forward pseudonymous `client_id` tokens with client IP fallback, ensuring client-level deduplication operates on the public REST API.
- **Zero-Persistent Location Tracking Certified:** Verified that the passenger's real-time GPS coordinates are never transmitted or stored on the backend server for routing or tracking. Geofencing is executed 100% on-device in the Android Room/Kotlin environment. The routing API (`/routes/alternatives`) requires only station codes and accepts zero geographic coordinate fields.
- **Spatial Anti-Spoofing Validated:** Reports submitted with GPS coordinates exceeding $2.5\text{ km}$ from the reported station are automatically flagged as spatial outliers, penalized by 60% in Bayesian confidence, and barred from achieving `CORROBORATED` status.
- **SQL Injection & Payload Fuzzing Verified:** Fuzzing with SQL injection vectors, path traversal tokens, XSS scripts, and 10,000-character string buffers verified zero stack trace leakage, zero server crashes, and clean input sanitization.

---

## 2. PASSENGER LOCATION PRIVACY ARCHITECTURE

### 2.1 Privacy Principles & Compliance
1. **On-Device Geofencing:** The Journey Guardian (`TrackJourneyProgressUseCase.kt`) evaluates GPS coordinates entirely in memory on the commuter's phone. Coordinates are never sent over HTTP/HTTPS to the backend during journey progress.
2. **Minimal Data Ingestion:**
   - Station search: Requires only query strings (`q`).
   - Boarding verification: Requires only `service_code`, `origin_code`, `destination_code`.
   - Alternative routing: Requires only `origin_code`, `destination_code`. Zero GPS lat/lon fields exist in `AlternativeRouteRequest`.
3. **No Personally Identifiable Information (PII):**
   - Incident reporting accepts no commuter names, phone numbers, email addresses, IMEI, IMSI, or MAC addresses.
   - Deduplication relies strictly on an ephemeral, pseudonymous client token (`client_id`).

---

## 3. CROWDSOURCING ANTI-ABUSE & ANTI-SPOOFING AUDIT

### 3.1 Spatial Outlier Rejection
- **Mechanism:** In `corroboration_service.py`, `_calculate_distance_km()` evaluates the Haversine distance between the submitted `user_latitude`/`user_longitude` and the official station coordinates in `stations_mumbai.json`.
- **Threshold:** $\le 2.5\text{ km}$ is required for on-site witness validity.
- **Audit Verification:** Tested submitting a report for Kalyan Junction (`KYN`) with coordinates located in Churchgate (`CCG`, ~50 km away).
  - Outcome: `is_spatially_valid = False`, `status = "PENDING"`, Bayesian confidence score reduced by 60%. Status promotion to `CORROBORATED` is strictly blocked.

### 3.2 Single-Device Spamming & Sybil Resistance
- **Vulnerability Discovered:** In the prior implementation, `valid_reports_count = sum(1 for r in cluster_reports if r.get('is_spatially_valid', True))` counted the total report records in memory. If an attacker called the endpoint 10 times with the same device ID, each report record was added to `cluster_reports`, causing the count to inflate to 10 and falsely promoting the status to `CORROBORATED`.
- **Remediation Implemented:**
  ```python
  distinct_clients = set()
  anonymous_valid_count = 0
  for r in cluster_reports:
      if r.get("is_spatially_valid", True):
          cid = r.get("client_id")
          if cid:
              distinct_clients.add(cid)
          else:
              anonymous_valid_count += 1

  if is_spatially_valid:
      if client_id:
          distinct_clients.add(client_id)
      elif not is_duplicate:
          anonymous_valid_count += 1

  corroboration_count = max(1, len(distinct_clients) + anonymous_valid_count)
  ```
- **Audit Verification:** Tested submitting 10 consecutive reports from `SPAMMER_BOT_99`.
  - Outcome: `corroboration_count` remained strictly locked at `1`. Status remained `PENDING`.

### 3.3 Bayesian Confidence Dynamics
- Formula: Prior $p_0 = 0.15$, Likelihood Ratio $\Lambda = 5.0$ per corroborating unique commuter device:
  $$\text{Odds}(k) = \frac{p_0}{1 - p_0} \cdot \Lambda^k = 0.17647 \cdot 5^k$$
  $$\text{Posterior}(k) = \frac{\text{Odds}(k)}{1 + \text{Odds}(k)}$$
- **Confidence Progression:**
  - $k = 0$: $0.150$ (Unverified baseline)
  - $k = 1$: $0.469$ (Single report, status `PENDING`)
  - $k = 2$: $0.815$ (Two devices, status `PENDING` until $k \ge 3$)
  - $k = 3$: $0.957$ (Three independent devices, status promoted to `CORROBORATED`)

### 3.4 Temporal Decay & TTL Pruning
- Incident reports have a default TTL of 120 minutes (`settings.REPORT_EXPIRY_MINUTES`).
- Before returning the active feed (`/api/v1/passenger-reports/feed`), `_prune_expired()` removes all records where `expires_at <= current_time`.

---

## 4. API SECURITY & INPUT RESILIENCE

### 4.1 SQL Injection Sanitization
- Tested injections:
  - `' OR 1=1 --`
  - `'; DROP TABLE stations; --`
  - `CSMT' UNION SELECT * FROM stations --`
  - `../../etc/passwd`
  - `<script>alert('xss')</script>`
- **Results:**
  - Station search: Returns empty array `[]` cleanly with HTTP 200.
  - Path parameter lookup: Returns HTTP 404 cleanly with structured JSON detail.
  - Boarding verification: Returns HTTP 200 with `is_valid_journey = False` and `confidence_level = "UNVERIFIED"`.
  - Zero internal server errors (HTTP 500) and zero stack trace leakages observed.

### 4.2 Fuzzing & Buffer Overflows
- Tested input payloads up to 10,000 characters.
- System responded in $< 15\text{ ms}$ with zero memory spikes or thread deadlocks.

---

## 5. TEST EVIDENCE

- **New Test Suite (`tests/backend/test_security_reliability.py`):**
  1. `test_security_sql_injection_payload_sanitization` -> PASSED
  2. `test_security_input_fuzzing_extreme_strings` -> PASSED
  3. `test_privacy_zero_persistent_live_location_in_routing` -> PASSED
  4. `test_anti_spoofing_spatial_outlier_detection` -> PASSED
  5. `test_anti_spam_device_deduplication_prevention` -> PASSED
  6. `test_multi_device_legitimate_bayesian_corroboration` -> PASSED
  7. `test_crowdsource_ttl_expiry_and_pruning` -> PASSED
  - **Subtotal: 7/7 PASSED (100%).**
- **Consolidated Test Suite (`pytest tests/backend -v`):**
  - **Total: 25/25 PASSED (100%).**

---

## 6. UNRESOLVED ISSUES & HANDOFF TO PHASE 6

1. **Production Rate Limiting:** In a public Internet deployment, API gateway rate limiting (e.g. Redis-backed token bucket, 60 req/min per IP) should be configured at the reverse proxy (Nginx / Cloudflare).
2. **Phase 6 Handoff:** Proceed to **Phase 6: End-to-End Integration, Stress, and Failure Testing**. Execute all 8 end-to-end journey scenarios (A through H), perform multi-incident graph stress testing, and record benchmark latencies.