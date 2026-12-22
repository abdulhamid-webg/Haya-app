# HAYA (حياء) — Complete Technical & User Documentation

**Created by Abdul Hamid — created to focus**

---

## 1. Overview

**Haya (حياء)** is an Islamic digital discipline and productivity Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM / Clean Architecture**, **Room**, **DataStore**, **Shizuku API**, **Android DevicePolicyManager**, and **Adhan offline astronomical calculation**.

- **Application ID:** `com.aistudio.haya.vqmzkr`
- **Minimum SDK:** Android 8.0 (API 26)
- **Target / Compile SDK:** API 37
- **Version:** `1.0.0` (`versionCode = 3`)

---

## 2. Project Directory Structure

```text
app/src/main/java/com/example/
├── core/
│   └── AppContainer.kt                # Constructor dependency container
├── data/
│   ├── local/
│   │   ├── HayaDatabase.kt            # Room v3 with non-destructive MIGRATION_1_2 & MIGRATION_2_3
│   │   ├── SelectedApp*.kt            # Phase 1 curated app list
│   │   ├── Phase2Entities.kt / Daos   # Managed apps, limits, focus, schedules, history, self-protection
│   │   └── Phase3Entities.kt / Daos   # Qur'an cache/bookmarks/logs, Hadith, Dhikr, Reminders, Salah rules, Detox
│   ├── preferences/
│   │   ├── ThemeMode.kt
│   │   └── HayaPreferencesDataSource.kt  # DataStore incl. 6-hour DO removal timestamp
│   └── repository/
│       ├── HayaRepositories.kt
│       ├── DeviceControlRepository.kt # Enforces 6-hour cooldown before Device Owner release
│       └── Phase3Repository.kt
├── domain/
│   ├── model/                         # ShizukuState, AppModels, EnforcementModels, Phase3Models
│   └── DisciplineScoreCalculator.kt   # Optional, transparent productivity indicator
├── integration/
│   ├── apps/InstalledAppsDataSource.kt
│   ├── backup/BackupRestoreManager.kt # Portable JSON export/import via SAF
│   ├── deviceowner/                   # HayaDeviceAdminReceiver, DeviceOwnerManager
│   ├── enforcement/                   # EnforcementEngine, Scheduler, Receivers, ProtectedPackagesPolicy
│   ├── islamic/                       # SalahTimesCalculator (adhan), QuranApiClient (AlQuran Cloud), IslamicContentSeed
│   ├── permissions/UsageAccessManager.kt
│   └── shizuku/ShizukuManager.kt
└── ui/
    ├── components/                    # HayaCard, HayaTopBar, HayaStatusBadge, IslamicDecor
    ├── navigation/                    # HayaDestination, HayaNavHost (5-tab bottom bar / rail)
    ├── screens/                       # Dashboard, Salah, Qur'an, Reader, Hadith, Dhikr, Reminders, Detox, Focus, Stats, Backup, Settings, DO, Self-Protection, etc.
    ├── theme/                         # Emerald, Forest Green, Warm Alabaster, Burnished Gold, Noto Naskh Arabic
    └── viewmodel/                     # MainViewModel, OnboardingViewModel, AppsViewModel, Phase2ViewModel, Phase3ViewModel
```

---

## 3. Permissions & Policy Compliance

| Permission | Type | Purpose |
|---|---|---|
| `PACKAGE_USAGE_STATS` | Special (Settings) | Optional real screen-time tracking & daily app time limits |
| `RECEIVE_BOOT_COMPLETED` | Install-time | Reconcile persisted focus sessions, schedules, Salah rules & self-protection after reboot |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Optional session start/end & limit alerts |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Install-time | Optional download of verified Uthmani Qur'an text from AlQuran Cloud API for offline reading |
| `VIBRATE` | Install-time | Optional gentle haptic feedback in Dhikr counter |
| `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` | Runtime (foreground only) | Optional automatic prayer-time location detection (manual city/coordinates always supported) |

No prohibited permissions (`QUERY_ALL_PACKAGES`, `BIND_ACCESSIBILITY_SERVICE`, `REQUEST_INSTALL_PACKAGES`, `ACCESS_BACKGROUND_LOCATION`, broad media/storage permissions, SMS, or Call Log) are requested. Backup & Restore uses the zero-permission Android Storage Access Framework (`CreateDocument` / `OpenDocument`).

---

## 4. Device Owner & Shizuku Relationship

- **Device Owner Bypasses Shizuku:** If Haya holds verified Android Device Owner privileges (`DevicePolicyManager.isDeviceOwnerApp()`), the Shizuku setup/reconnect gate is **automatically bypassed**. Shizuku remains available as an optional secondary integration.
- **Shizuku Does Not Grant Device Owner:** Shizuku provides scoped local ADB-level binder access only.
- **Provisioning Device Owner (ADB — Dev/Testing):** On an eligible device with no existing accounts (or after a fresh factory reset):
  ```bash
  adb shell dpm set-device-owner com.aistudio.haya.vqmzkr/com.example.integration.deviceowner.HayaDeviceAdminReceiver
  ```
- **6-Hour Cooling-Off Removal Procedure:** When Device Owner is active, pressing **Request Privilege Removal (6h Wait)** persists a `deviceOwnerRemovalRequestedAtMillis` timestamp in DataStore (survives app restarts and reboots). You may cancel the request at any time. After 6 hours elapse, **Confirm Remove Device Owner** unlocks. It always clears `setUninstallBlocked(false)` before invoking `clearDeviceOwnerApp()` so the owner is never locked out.
- **Safety Guarantees:** Haya never blocks emergency calling, Android Settings, launchers, or factory reset, and never claims to be impossible to uninstall.

---

## 5. Key Features & Data Integrity

- **Salah Times:** Computed offline using `com.batoulapps.adhan:adhan:1.2.1` from coordinates, calculation method, Asr madhab, and Hijri adjustment (`java.time.chrono.HijrahDate`). Never invents prayer times.
- **Qur'an Reader & Goals:** Fetches verified exact Uthmani Arabic text from `https://api.alquran.cloud/v1/...` (sourced from Tanzil Uthmani script) with full attribution and caches Surahs locally in Room for offline reading. Daily reading goals, streaks, and weekly summaries clearly label manual logs.
- **Authentic Hadith & Reminders:** Verified narrations include exact Arabic text, English translation, collection, book/hadith reference, and grading.
- **Statistics & Haya Discipline Score:** Explicitly separates measured Android stats (`UsageStatsManager`, completed focus sessions) from manual spiritual/learning logs. The optional Discipline Score is framed strictly as a customizable productivity indicator — **never** a measure of faith, piety, or standing before Allah.

---

## 6. Build & Release Notes

- **Debug build:** `./gradlew :app:assembleDebug`
- **Unit & Robolectric tests:** `./gradlew :app:testDebugUnitTest`
- **Signed Release APK:** Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (never commit keystores or passwords) and run `./gradlew :app:assembleRelease`.
