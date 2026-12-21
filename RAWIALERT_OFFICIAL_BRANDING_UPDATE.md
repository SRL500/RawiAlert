# RAWIALERT — Official Branding Update Report

**Date:** 2026-11-28
**Previous Identity:** Sanketra Saathi (संकेत साथी)
**Official Product Name:** RawiAlert
**Version:** V1.0 Pre-Pilot
**Category:** Intelligent Mumbai Local Railway Passenger Assistance System

---

## 1. Official Product Identity

| Field | Value |
|---|---|
| **Product Name** | RawiAlert |
| **Spelling** | Exact: `RawiAlert` (capital R, capital A) |
| **Network** | Mumbai Central Railway and Western Railway suburban corridors |
| **Version** | V1.0 Pre-Pilot |
| **Purpose** | Offline-first, disruption-aware passenger assistance |

This naming decision is **final** unless explicitly changed by the project owner.

---

## 2. Branding References Discovered

A comprehensive audit was performed across the entire repository. The following categories of old branding references were found:

| Category | Count | Action |
|---|---|---|
| Android string resources (3 locale files) | 3 | Updated to "RawiAlert" |
| Android HomeScreen.kt UI text | 2 | Updated to "RawiAlert" |
| Active V1 development documents | 23 files | Full rebrand to "RawiAlert" |
| Historical Phase 2–8 audit reports | 14 files | Note added (content preserved) |
| Attestation token (`sanketra-saathi-app-v1-`) | 4 references | **Deliberately preserved** |
| Documentation placeholder URL (`api.sanketrasaathi.app`) | 1 | Updated to `api.rawialert.app` |

**Total files modified:** 41

---

## 3. Files Modified — Android Application

| File | Change |
|---|---|
| `android/app/src/main/res/values/strings.xml` | `app_name`: "Sanketra Saathi" → "RawiAlert" |
| `android/app/src/main/res/values-hi/strings.xml` | `app_name`: "संकेत साथी (Sanketra Saathi)" → "RawiAlert" |
| `android/app/src/main/res/values-mr/strings.xml` | `app_name`: "संकेत साथी (Sanketra Saathi)" → "RawiAlert" |
| `android/app/src/main/java/com/rawialert/ui/screens/HomeScreen.kt` | Dashboard title: "Sanketra Saathi" → "RawiAlert"; Hindi subtitle "संकेत साथी" → "Mumbai Local Passenger Assistant" |

---

## 4. Files Modified — Active V1 Development Documents (Full Rebrand)

All headers, product name fields, and body text updated from "Sanketra Saathi" / "संकेत साथी" / "SANKETRA SAATHI" to "RawiAlert" / "RAWIALERT":

| # | File |
|---|---|
| 1 | `V1_DEVELOPMENT_MASTER_TRACKER.md` |
| 2 | `V1_KNOWN_LIMITATIONS.md` |
| 3 | `V1_REMAINING_LIMITATIONS_TRIAGE.md` |
| 4 | `V1_FIELD_VALIDATION_MASTER_REPORT.md` |
| 5 | `V1_JOURNEY_GUARDIAN_VALIDATION.md` |
| 6 | `V1_DISRUPTION_ENGINE_VALIDATION.md` |
| 7 | `V1_OFFLINE_FIELD_VALIDATION.md` |
| 8 | `V1_SECURITY_AND_PRIVACY_REVIEW.md` |
| 9 | `V1_PERFORMANCE_AND_BATTERY_REPORT.md` |
| 10 | `V1_PILOT_READINESS_DECISION.md` |
| 11 | `V1_END_TO_END_SCENARIO_RESULTS.md` |
| 12 | `V1_PHYSICAL_DEVICE_EXECUTION_REPORT.md` |
| 13 | `V1_TEST_AND_REGRESSION_REPORT.md` |
| 14 | `V1_BUILD_AND_ENVIRONMENT_REPORT.md` |
| 15 | `V1_ANDROID_BACKEND_INTEGRATION_REPORT.md` |
| 16 | `V1_IMPLEMENTATION_ROADMAP.md` |
| 17 | `V1_OFFLINE_RELIABILITY_REPORT.md` |
| 18 | `V1_RAILWAY_DATA_INTEGRATION_REPORT.md` |
| 19 | `V1_RELEASE_PREPARATION_REPORT.md` |
| 20 | `V1_SECURITY_REMEDIATION_REPORT.md` |
| 21 | `V1_PHYSICAL_DEVICE_TEST_PLAN.md` |
| 22 | `DEVELOPMENT_SETUP.md` |
| 23 | `BUILD_VERIFICATION_REPORT.md` |

`README.md` was inspected and already used "RawiAlert" — no changes needed.

---

## 5. Historical Phase 2–8 Reports (Note Added, Content Preserved)

The following historical audit documents had a branding note inserted after the first heading. **No body content was altered.**

> **Note added:** "The product was subsequently renamed to **RawiAlert**. References to 'Sanketra Saathi' in this historical document reflect the product identity at the time of the audit."

| # | File |
|---|---|
| 1 | `AUDIT_MASTER_TRACKER.md` |
| 2 | `PHASE_3_ANDROID_INTEGRATION_AUDIT.md` |
| 3 | `PHASE_4_RAILWAY_DATA_VALIDATION_AUDIT.md` |
| 4 | `PHASE_5_SECURITY_PRIVACY_RELIABILITY_AUDIT.md` |
| 5 | `PHASE_6_END_TO_END_STRESS_AUDIT.md` |
| 6 | `PHASE_7_FINAL_RELEASE_READINESS_AUDIT.md` |
| 7 | `PHASE_8_ANDROID_VERIFICATION_REPORT.md` |
| 8 | `PHASE_8_DEFECT_REGISTER.md` |
| 9 | `PHASE_8_INDEPENDENT_VERIFICATION_AUDIT.md` |
| 10 | `PHASE_8_RAILWAY_DATA_PROVENANCE_REPORT.md` |
| 11 | `PHASE_8_SECURITY_PRIVACY_REASSESSMENT.md` |
| 12 | `PHASE_8_TEST_REPRODUCTION_REPORT.md` |
| 13 | `SANKETRA_SAATHI_V1_FINAL_AUDIT.md` |
| 14 | `SANKETRA_SAATHI_V1_FINAL_ACCEPTANCE_REPORT.md` |

---

## 6. Technical Identifiers Deliberately Preserved

The following technical identifiers were **intentionally NOT changed** to avoid breaking existing functionality, upgrades, databases, or integrations:

| Identifier | Location | Reason |
|---|---|---|
| `com.rawialert` | Android package namespace | Already matches new brand; changing would break installs |
| `RawiAlertApplication` | Kotlin Application class | Already matches; renaming breaks manifest |
| `RawiAlertDatabase` | Room database class | Already matches; renaming breaks migrations |
| `sanketra-saathi-app-v1-` | `backend/app/api/v1/reports.py` line 51 | Attestation token prefix — technical identifier, not user-facing |
| `sanketra-saathi-app-v1-` | `tests/backend/test_api_security_extended.py` | Test must match backend token |
| `sanketra-saathi-app-v1-` | `V1_KNOWN_LIMITATIONS.md` (LIM-04) | Documents the technical token |
| `sanketra-saathi-app-v1-` | `V1_SECURITY_AND_PRIVACY_REVIEW.md` | Documents the token in code excerpt |
| API endpoint paths | `backend/app/api/v1/` | No old branding in paths |
| Database table names | Room / SQLite schema | No old branding in table names |
| Git history | All commits | Historical commits preserved as-is |
| Historical audit filenames | `SANKETRA_SAATHI_V1_FINAL_*.md` | Filenames reflect historical identity |

---

## 7. Test Results

All tests executed **after** branding changes were applied:

| Test Suite | Count | Result |
|---|---|---|
| Backend pytest (API, routing, security, simulation, field validation) | 93 | ✅ ALL PASSED |
| Android logic validation (Journey Guardian algorithms) | 6 | ✅ ALL PASSED |
| **Total** | **99** | **✅ ALL PASSED** |

No regressions detected.

---

## 8. Build Status

| Build | Result | Duration |
|---|---|---|
| Android debug APK (`assembleDebug`) | ✅ BUILD SUCCESSFUL | 5m 13s |
| APK Location | `android/app/build/outputs/apk/debug/app-debug.apk` | — |
| JDK | Temurin 17.0.21 | — |
| Gradle tasks | 38 actionable (11 executed, 27 up-to-date) | — |

---

## 9. Remaining Old Branding References

After the update, a final audit confirms old branding references exist **only** in:

| Location | Reference | Justification |
|---|---|---|
| Historical Phase 2–8 reports (14 files) | "Sanketra Saathi" in body text | Preserved as historical record; note added at top |
| `backend/app/api/v1/reports.py` | `sanketra-saathi-app-v1-` token | Technical attestation identifier |
| `tests/backend/test_api_security_extended.py` | `sanketra-saathi-app-v1-` token | Must match backend |
| `V1_KNOWN_LIMITATIONS.md` (LIM-04) | `sanketra-saathi-app-v1-` token | Documents the technical limitation |
| `V1_SECURITY_AND_PRIVACY_REVIEW.md` | `sanketra-saathi-app-v1-` token | Code excerpt documentation |

**Zero** unintended old branding references remain in user-facing code or active documents.

---

## 10. Pre-Change Baseline

| Field | Value |
|---|---|
| **Git HEAD before changes** | `be93610` |
| **Branch** | `main` |
| **Working tree status** | Clean (only `RawiAlert_logo.png` untracked) |

---

## 11. Final Git Commit

**Commit hash:** `a4c8532`

```
brand: finalize official product name as RawiAlert

- Updated Android app name in all 3 locale string resources
- Updated HomeScreen dashboard branding
- Updated 23 active V1 development documents (headers + body text)
- Added historical note to 14 Phase 2-8 audit reports
- Updated documentation placeholder URL
- Preserved technical identifiers: com.rawialert, attestation token, DB names
- Created RAWIALERT_OFFICIAL_BRANDING_UPDATE.md
- All 99 tests pass, APK BUILD SUCCESSFUL
```
