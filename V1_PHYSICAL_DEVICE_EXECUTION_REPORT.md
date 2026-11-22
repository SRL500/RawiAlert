# V1.0 PHYSICAL DEVICE EXECUTION REPORT

## Product: Sanketra Saathi (संकेत साथी)
## Date: 2026-11-20
## ADB Status: NOT AVAILABLE
## Connected Devices: NONE

---

## DEVICE ENVIRONMENT CHECK

| Check | Status | Detail |
|-------|--------|--------|
| ADB on PATH | ❌ NOT FOUND | `adb` command not recognized |
| Android SDK platform-tools | ❌ NOT INSTALLED | No SDK platform-tools directory found |
| Physical device connected | ❌ NONE | Cannot enumerate devices |
| Emulator available | ❌ NONE | No emulator binaries found |

---

## APK READINESS

| Artifact | Status | Path |
|----------|--------|------|
| Debug APK | ✅ BUILT | `android/app/build/outputs/apk/debug/app-debug.apk` |
| Kotlin compilation | ✅ CLEAN | No warnings/errors |
| minSdk | 26 (Android 8.0 Oreo) | Covers ~95% Indian Android |
| targetSdk | 36 | Compliant with latest Play Store requirements |

---

## MANIFEST PERMISSIONS AUDIT

| Permission | Declared | Required For | Android 13+ Notes |
|-----------|----------|-------------|-------------------|
| `ACCESS_FINE_LOCATION` | ✅ | GPS tracking | Runtime permission required |
| `ACCESS_COARSE_LOCATION` | ✅ | Fallback location | Runtime permission required |
| `ACCESS_BACKGROUND_LOCATION` | ✅ | Background GPS in service | Separate runtime prompt on Android 10+ |
| `FOREGROUND_SERVICE` | ✅ | Journey Guardian service | Automatic on API 28+ |
| `FOREGROUND_SERVICE_LOCATION` | ✅ | Location foreground type | Required on API 34+ |
| `POST_NOTIFICATIONS` | ✅ | Alert notifications | Runtime permission on Android 13+ |
| `VIBRATE` | ✅ | Haptic alerts | Automatic |
| `WAKE_LOCK` | ✅ | Prevent sleep during monitoring | Automatic |
| `INTERNET` | ✅ | Backend sync | Automatic |
| `ACCESS_NETWORK_STATE` | ✅ | Connectivity check | Automatic |

### Missing Runtime Permission Handling
> [!WARNING]
> The application declares all necessary permissions in the manifest but **does not implement runtime permission request dialogs** in `MainActivity.kt` or `JourneyGuardianScreen.kt`. On Android 6.0+, the app will crash or silently fail when attempting to access location without prior runtime permission grant. This MUST be tested on a physical device.

---

## DEVICE INSTALLATION COMMANDS (PREPARED)

When a physical device becomes available:

```bash
# 1. Verify device connection
adb devices

# 2. Check device Android version
adb shell getprop ro.build.version.release

# 3. Install APK
adb install -r android/app/build/outputs/apk/debug/app-debug.apk

# 4. Launch application
adb shell am start -n com.rawialert/.ui.MainActivity

# 5. Grant location permissions (bypass runtime dialog for testing)
adb shell pm grant com.rawialert android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.rawialert android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant com.rawialert android.permission.ACCESS_BACKGROUND_LOCATION

# 6. Grant notification permission (Android 13+)
adb shell pm grant com.rawialert android.permission.POST_NOTIFICATIONS

# 7. Monitor logs
adb logcat -s "RawiAlert" "JourneyGuardian" "LocationCallback"

# 8. Watch for crashes
adb logcat *:E | grep -i "rawialert\|fatal\|crash"
```

---

## DEVICE TESTING CHECKLIST

### Phase 1: Installation & Launch
- [ ] APK installs without error
- [ ] App launches without crash
- [ ] Home screen renders correctly
- [ ] All 5 screens navigable (Home, Smart Boarding, Journey Guardian, Disruptions, Community Reports)

### Phase 2: Permission Flow
- [ ] Location permission dialog appears on first Guardian start
- [ ] Background location permission requested separately
- [ ] Notification permission requested on Android 13+
- [ ] Denial of permissions shows appropriate fallback

### Phase 3: Backend Connectivity
- [ ] Start backend: `cd backend && python -m uvicorn app.main:app --host 0.0.0.0 --port 8000`
- [ ] Configure device to connect to development machine IP
- [ ] Stations list populates from API
- [ ] Disruptions screen loads
- [ ] Bootstrap sync completes

### Phase 4: Journey Guardian (Stationary Test)
- [ ] Select origin and destination
- [ ] Start Guardian → foreground notification appears
- [ ] GPS fix obtained → distance displayed
- [ ] Stop Guardian → notification removed

### Phase 5: Journey Guardian (Moving Test — Mumbai Local)
- [ ] Start Guardian before boarding train
- [ ] Distance decreases as train approaches destination
- [ ] PRE_DESTINATION_APPROACHING alert at ≤2 km
- [ ] DESTINATION_ARRIVED alert at ≤800m
- [ ] Haptic vibration fires on alert transitions
- [ ] No false alerts from GPS jitter in tunnels
- [ ] Stop Guardian after detraining

### Phase 6: Battery & Background
- [ ] Record battery % before and after 30-min Guardian session
- [ ] Verify foreground service persists when screen off
- [ ] Verify wake lock does not prevent device sleep indefinitely
- [ ] Check 2-hour wake lock timeout releases correctly

---

## STATUS

**Physical device testing: NOT EXECUTED — no device available.**

All automated testing (92 backend + 6 Android logic = 98 tests) completed successfully.
The APK is built and ready for installation when a device becomes available.
