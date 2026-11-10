# SANKETRA SAATHI — V1.0 SECURITY REMEDIATION REPORT

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Report Date:** 2026-11-10  
**Resolved Defects:** DEF-06

---

## 1. Security Threat Model

| Threat | Vector | Severity | Status |
|:---|:---|:---:|:---:|
| Forged client_id | Passenger reports with fabricated IDs | P2 | ✅ MITIGATED |
| Report flooding | Rapid-fire submissions from single IP | P2 | ✅ MITIGATED |
| Sybil attack | Multiple fake identities from same actor | P2 | ✅ MITIGATED |
| SQL injection | Malformed station codes/descriptions | P2 | ✅ VALIDATED |
| Input abuse | Extreme strings, unicode payloads | P3 | ✅ VALIDATED |
| Location spoofing | GPS-spoofed passenger reports | P2 | ✅ MITIGATED |
| Data misrepresentation | Simulated data shown as official | P1 | ✅ RESOLVED |

---

## 2. Implemented Controls

### 2.1 IP-Based Rate Limiting
**File:** `backend/app/api/v1/reports.py`

- **Mechanism:** In-memory IP tracking with sliding window
- **Limit:** 30 reports per minute per IP address
- **Response:** HTTP 429 Too Many Requests with `detail: "Rate limit exceeded"`
- **Test:** `test_rate_limit_returns_429_on_excess` ✅

### 2.2 Attestation Token Validation
**File:** `backend/app/api/v1/reports.py`, `backend/app/schemas/report.py`

- **Header:** `X-Attestation-Token` in request headers
- **Validation:** Server-side token verification
- **Response field:** `is_attested: bool` in `PassengerReportResponse`
- **Behaviour:**
  - Valid token → `is_attested = true`
  - Invalid/missing token → `is_attested = false` (report accepted but marked unattested)
- **Tests:** 3 attestation tests ✅

### 2.3 Input Validation
**File:** `backend/app/schemas/report.py`

- **Station codes:** Validated against `^[A-Z]{2,5}$` regex pattern
- **Categories:** Enum validation (OVERCROWDING, DELAY, SAFETY, etc.)
- **Description:** Minimum 10 characters, maximum 500 characters
- **Tests:** 3 input validation tests ✅

### 2.4 Sybil Defense — IP Clustering
**File:** `backend/app/services/corroboration_service.py`

- **IP Cap:** Maximum 3 distinct device IDs per IP address
- **Effect:** Reports from the same IP beyond the cap are discarded for corroboration
- **Purpose:** Prevents a single actor from creating multiple fake device identities to inflate confidence
- **Test:** `test_anti_spam_device_deduplication_prevention` ✅

### 2.5 Device Deduplication
**File:** `backend/app/services/corroboration_service.py`

- **Mechanism:** Tracks `client_id` per disruption report
- **Effect:** Same device cannot corroborate the same event multiple times
- **Test:** `test_anti_spam_device_deduplication_prevention` ✅

### 2.6 Bayesian Confidence Updates
**File:** `backend/app/services/corroboration_service.py`

- **Mechanism:** Bayesian probability update for report confidence
- **Multiple legitimate sources:** Confidence increases with corroboration
- **Single source:** Remains at baseline confidence
- **Test:** `test_multi_device_legitimate_bayesian_corroboration` ✅

### 2.7 Spatial Outlier Detection
**File:** `backend/app/services/corroboration_service.py`

- **Mechanism:** Validates report coordinates against station locations
- **Threshold:** Reports geographically far from claimed station are flagged
- **Test:** `test_anti_spoofing_spatial_outlier_detection` ✅

### 2.8 Disruption Source Categorization
**Files:** `backend/app/schemas/disruption.py`, `backend/app/api/v1/disruptions.py`

- **Categories:** OFFICIAL, VERIFIED_FEED, PASSENGER_REPORT, HISTORICAL_SIMULATION
- **UI:** Color-coded badges on disruption cards
- **Purpose:** Users can distinguish simulated/demonstration data from real reports
- **Tests:** 2 source category tests ✅

---

## 3. SQL Injection & Fuzzing Results

| Attack Vector | Input | Result |
|:---|:---|:---|
| SQL injection in station code | `'; DROP TABLE--` | 422 Validation Error ✅ |
| Unicode extreme strings | Zalgo text, emoji floods | Safely handled ✅ |
| Empty/null inputs | Missing required fields | 422 Validation Error ✅ |

---

## 4. Production Readiness Gaps

The following security enhancements are recommended for production but not implemented in V1.0 pilot:

| Enhancement | Priority | Description |
|:---|:---:|:---|
| Google Play Integrity API | P1 | Replace basic attestation with Play Integrity for device authenticity |
| HMAC Request Signing | P2 | Sign API requests to prevent tampering in transit |
| TLS Certificate Pinning | P2 | Pin backend TLS certificate in OkHttp client |
| JWT Authentication | P2 | Replace device-level attestation with proper JWT session management |
| Rate Limiting Persistence | P3 | Move IP tracking from in-memory to Redis/persistent store |
| Abuse Reporting | P3 | Allow users to flag suspicious community reports |

---

## 5. Test Evidence

**Total security-related tests:** 19/19 PASSED
- Rate limiting: 1 test
- Attestation: 3 tests
- Input validation: 3 tests
- SQL injection: 1 test
- Input fuzzing: 1 test
- Privacy: 1 test
- Anti-spoofing: 1 test
- Device deduplication: 1 test
- Bayesian corroboration: 1 test
- TTL expiry: 1 test
- Source category: 2 tests
- Safety (no track walking): 1 test
- Spatial validation: 1 test (in audit edge cases)
- Device dedup: 1 test (in audit edge cases)
