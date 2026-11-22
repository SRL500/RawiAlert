# V1.0 SECURITY AND PRIVACY REVIEW

**Product:** Sanketra Saathi (संकेत साथी)  
**Repository Codename:** RawiAlert  
**Review Date:** 2026-11-22  
**Baseline Commit:** `3d75c72`  
**Review Type:** Code review + automated test validation

---

## 1. SCOPE

This review covers:
- Backend API security (rate limiting, input validation, attestation)
- Passenger report privacy (data collection, retention, transmission)
- Identity and anti-abuse (Sybil defense, deduplication, trust model)
- Network security (CORS, transport)
- Android client security (permissions, storage)

---

## 2. API SECURITY

### 2.1 Rate Limiting

**Implementation:** `reports.py:13–21`

```python
def check_ip_rate_limit(client_ip: str, max_per_min: int = 30):
    now = datetime.now(timezone.utc)
    cutoff = now - timedelta(seconds=60)
    history = _RATE_LIMIT_STORE.get(client_ip, [])
    valid = [t for t in history if t >= cutoff]
    if len(valid) >= max_per_min:
        raise HTTPException(status_code=429, ...)
```

| Property | Implementation | Assessment |
|:---|:---|:---|
| Algorithm | Sliding window (60s) | ✅ Appropriate |
| Limit | 30 reports per minute per IP | ✅ Reasonable for pilot |
| Storage | In-memory dict | ⚠️ Lost on restart (LIM-05) |
| Bypass risk | Proxy rotation | ⚠️ Acceptable for pilot |

**Test:** `test_rate_limit_returns_429_on_excess` ✅ PASS

### 2.2 Input Validation

| Input | Validation | Evidence |
|:---|:---|:---|
| `station_code` | Checked against `graph_engine.graph` nodes | `reports.py:35–36` |
| `incident_category` | Checked against `VALID_CATEGORIES` enum | `reports.py:38–42` |
| `user_description` | Pydantic schema validation (min length 10) | Schema definition |
| `corridor_id` | Uppercased, passed through | No explicit validation |
| `user_latitude/longitude` | Optional float, used in spatial validation | No range validation |

**Tests:**
- `test_invalid_station_code_rejected` ✅ PASS
- `test_invalid_category_rejected` ✅ PASS
- `test_short_description_rejected` ✅ PASS
- `test_security_sql_injection_payload_sanitization` ✅ PASS
- `test_security_input_fuzzing_extreme_strings` ✅ PASS

### 2.3 App Attestation

**Implementation:** `reports.py:49–52`

```python
attestation = report.attestation_token or x_app_attestation_token
is_attested = False
if attestation and attestation.startswith("sanketra-saathi-app-v1-"):
    is_attested = True
```

| Property | Assessment |
|:---|:---|
| Mechanism | Prefix-based string check | 
| Security level | ⚠️ **PLACEHOLDER** — trivially forgeable |
| Effect | Attested reports bypass IP-based Sybil caps |
| Mitigation path | Google Play Integrity API + Firebase App Check (LIM-04) |

**Tests:**
- `test_valid_attestation_token_marks_report_attested` ✅ PASS
- `test_invalid_attestation_token_not_attested` ✅ PASS
- `test_no_attestation_header_not_attested` ✅ PASS

> **Finding:** The attestation token is a known placeholder. It provides a framework for future integration but does NOT provide real security against determined attackers. Any client can forge the prefix string.

---

## 3. IDENTITY AND ANTI-ABUSE

### 3.1 Client Identity Model

| Property | Implementation | Assessment |
|:---|:---|:---|
| Client ID source | Random UUID per report (`device_` prefix) | ✅ Pseudonymous |
| Persistence | None — new UUID each report | ✅ No tracking |
| IP address | Extracted from request (`request.client.host`) | Used for rate limiting |
| Identity proof | **None** | ⚠️ Client IDs are NOT trustworthy |

> **Critical principle:** A client-provided identifier or IP address is NOT proof of a unique human passenger. The system treats client IDs as advisory input for clustering, not as verified identity.

### 3.2 Sybil Defense

**Implementation:** `corroboration_service.py:112–143`

```python
# Anti-Sybil: cap unattested reports from same IP to 3 devices
if att or not cip:
    distinct_clients.add(cid)
else:
    cnt = ip_device_counts.get(cip, 0)
    if cnt < 3 or cid in distinct_clients:
        distinct_clients.add(cid)
        ip_device_counts[cip] = cnt + 1
```

| Defense Layer | Mechanism | Effectiveness |
|:---|:---|:---|
| IP clustering | Max 3 unattested devices per IP | ✅ Limits single-IP flooding |
| Client deduplication | Same `client_id` counted once per cluster | ✅ Prevents exact duplicates |
| Spatial validation | Reports > 2.5 km from station penalized (×0.4) | ✅ Filters geographic outliers |
| Temporal clustering | 15-minute window for incident matching | ✅ Time-bounded |
| TTL expiry | Reports expire after 120 minutes | ✅ Prevents stale accumulation |

**Tests:**
- `test_anti_spoofing_spatial_outlier_detection` ✅ PASS
- `test_anti_spam_device_deduplication_prevention` ✅ PASS
- `test_multi_device_legitimate_bayesian_corroboration` ✅ PASS
- `test_crowdsource_ttl_expiry_and_pruning` ✅ PASS

### 3.3 Bayesian Confidence

**Implementation:** `corroboration_service.py:39–52`

```python
def _bayesian_confidence(self, k_reports):
    p0 = 0.15  # Prior: 15% baseline incident probability
    lambda_val = 5.0  # Likelihood ratio per corroborating report
    odds = (p0 / (1.0 - p0)) * (lambda_val ** k_reports)
    posterior = odds / (1.0 + odds)
    return round(min(0.99, posterior), 3)
```

| k (reports) | Bayesian Score | Assessment |
|:---:|:---:|:---|
| 0 | 0.150 | Baseline prior |
| 1 | 0.469 | Single report — moderate |
| 2 | 0.839 | Two corroborating — high |
| 3 | 0.963 | Three corroborating — very high (threshold for CORROBORATED) |
| 5+ | 0.990 | Cap at 0.99 |

> **Finding:** The Bayesian model appropriately requires 3+ spatially valid reports to reach CORROBORATED status. Single reports remain at moderate confidence, preventing manipulation by individual actors.

---

## 4. DATA PRIVACY

### 4.1 Data Collected

| Data Element | Collected | Stored | Transmitted | Retention |
|:---|:---:|:---:|:---:|:---|
| GPS latitude/longitude | Optional | In-memory only | To backend API | Until TTL expiry (120 min) |
| Client IP address | Automatic | In-memory only | Not forwarded | Until rate limit window (60s) |
| Client-generated UUID | Optional | In-memory only | To backend API | Until TTL expiry (120 min) |
| Incident description | Required | In-memory only | To backend API | Until TTL expiry (120 min) |
| Station code | Required | In-memory only | To backend API | Until TTL expiry (120 min) |
| Device model/OS | No | — | — | — |
| Phone number | No | — | — | — |
| Name / email | No | — | — | — |
| Persistent device ID | No | — | — | — |

### 4.2 Privacy Assessment

| Principle | Status | Detail |
|:---|:---|:---|
| Data minimization | ✅ | Only station, category, description collected. Location optional. |
| No persistent identity | ✅ | Random UUID per report, no account system |
| No location logging | ✅ | GPS coordinates used for spatial validation only, not stored persistently |
| No PII collection | ✅ | No name, email, phone, or device ID |
| In-memory only | ✅ | All report data in `_in_memory_reports` list, lost on restart |
| TTL expiry | ✅ | Reports auto-pruned after 120 minutes |

**Test:** `test_privacy_zero_persistent_live_location_in_routing` ✅ PASS

> **Finding:** The system collects minimal data. No PII is gathered. Location data is optional and ephemeral. The in-memory storage means no persistent data survives server restarts, which is a privacy benefit but an operational limitation.

---

## 5. NETWORK SECURITY

### 5.1 CORS Configuration

**Implementation:** `config.py`

```python
CORS_ORIGINS: str = os.getenv("CORS_ORIGINS", "*")
```

**Assessment:** Default `*` allows all origins. This is acceptable for development/pilot but must be restricted for production deployment.

### 5.2 Transport Security

| Property | Status |
|:---|:---|
| HTTPS enforcement | ⚠️ Not enforced (development mode) |
| Certificate pinning | ❌ Not implemented |
| API authentication | Attestation token only (placeholder) |

### 5.3 Android Client Security

| Property | Status | Detail |
|:---|:---|:---|
| OkHttp logging | ⚠️ BODY level in debug | Logs full request/response bodies |
| BuildConfig API URL | ✅ | Debug vs Release URL separation |
| Room database encryption | ❌ | Local database not encrypted |
| ProGuard/R8 | Not verified | Standard debug build |

---

## 6. ANDROID PERMISSIONS AUDIT

### Declared in AndroidManifest.xml

| Permission | Purpose | Runtime Required | Implemented |
|:---|:---|:---:|:---:|
| `ACCESS_FINE_LOCATION` | GPS tracking | Yes (API 23+) | ⚠️ No runtime request |
| `ACCESS_COARSE_LOCATION` | Fallback location | Yes (API 23+) | ⚠️ No runtime request |
| `ACCESS_BACKGROUND_LOCATION` | Background GPS | Yes (API 29+) | ⚠️ No runtime request |
| `FOREGROUND_SERVICE` | Foreground service | No | ✅ Automatic |
| `FOREGROUND_SERVICE_LOCATION` | Location service type | No | ✅ Automatic |
| `POST_NOTIFICATIONS` | Notifications (API 33+) | Yes (API 33+) | ⚠️ No runtime request |
| `INTERNET` | Network access | No | ✅ Automatic |
| `VIBRATE` | Haptic feedback | No | ✅ Automatic |
| `WAKE_LOCK` | Prevent CPU sleep | No | ✅ Automatic |

> **Critical Gap:** Runtime permission requests for `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, and `POST_NOTIFICATIONS` are NOT implemented in `MainActivity.kt`. The app will fail to receive GPS updates on Android 6.0+ without manual `adb shell pm grant` commands. This is a **blocker for unsupervised deployment**.

---

## 7. THREAT MODEL

| Threat | Mitigation | Residual Risk |
|:---|:---|:---|
| Spam/flood reports | IP rate limiting (30/min) | LOW — effective for casual abuse |
| Sybil attack (fake corroboration) | IP clustering (3 devices/IP) + spatial validation | MEDIUM — proxy rotation bypasses |
| Forged attestation | Prefix check only | HIGH — trivially forgeable (LIM-04) |
| GPS spoofing | Spatial validation (2.5 km radius) | MEDIUM — spoofed GPS within radius passes |
| Data scraping | No sensitive data exposed | LOW |
| Man-in-the-middle | No certificate pinning | MEDIUM — development mode |
| SQL injection | Pydantic validation, no raw SQL | LOW |
| XSS / template injection | JSON API only, no HTML rendering | LOW |

---

## 8. RECOMMENDATIONS

| Priority | Recommendation | Target |
|:---|:---|:---|
| **P0** | Implement runtime permission requests in MainActivity | V1.0 device testing |
| **P1** | Integrate Google Play Integrity API | Pre-public release |
| **P1** | Restrict CORS origins for production | Pre-public release |
| **P2** | Add certificate pinning for production API | Pre-public release |
| **P2** | Migrate rate limiting to Redis | Pre-public release |
| **P3** | Encrypt Room database | Future |
| **P3** | Disable OkHttp body logging in release builds | Pre-public release |

---

## 9. CONCLUSION

| Assessment Area | Status |
|:---|:---|
| Input validation | ✅ VALIDATED |
| Rate limiting | ✅ VALIDATED (in-memory) |
| Sybil defense | ✅ VALIDATED |
| Bayesian corroboration | ✅ VALIDATED |
| Spatial validation | ✅ VALIDATED |
| Data minimization | ✅ VALIDATED |
| No PII collection | ✅ VALIDATED |
| TTL expiry | ✅ VALIDATED |
| App attestation | ⚠️ PLACEHOLDER ONLY |
| Runtime permissions | ❌ NOT IMPLEMENTED |
| CORS restriction | ⚠️ DEFAULT OPEN |
| Transport security | ⚠️ DEVELOPMENT MODE |

**Overall Security Assessment:** The backend implements defense-in-depth for crowdsourced data integrity (rate limiting, spatial validation, Sybil defense, Bayesian confidence). Data privacy is strong — minimal collection, no PII, ephemeral storage. The primary gaps are placeholder attestation (LIM-04), missing Android runtime permissions, and development-mode network configuration. These must be addressed before public release but are acceptable for supervised pilot testing with informed testers.
