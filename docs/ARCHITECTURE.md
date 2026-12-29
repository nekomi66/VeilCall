# VeilCall (隐铃) Architecture Guide

This document provides a concise technical overview of **VeilCall (`com.nekomi66.veilcall`)** for contributors and maintainers.

## 1. Core Design Philosophy

VeilCall does **not** render a simulated in-app call screen. Instead, it registers a real `PhoneAccount` (`CAPABILITY_CALL_PROVIDER`, `tel:` scheme) via Android's `TelecomManager` and invokes `addNewIncomingCall(...)`. The device's native dialer handles ringing, answer/reject UI, audio routing, and call log integration.

### End-to-End Call Pipeline

```text
User / Scenario / Shake / Widget / Tile / Shortcut / Accessibility / External Broadcast
        │
        ├─ Immediate (delay == 0) ──► TelecomHelper.triggerIncomingCall()
        │
        └─ Delayed / Scheduled    ──► AlarmManager (exact)
                                         ├── FakeCallAlarmReceiver (one-off / quick trigger)
                                         └── AlarmModeAlarmReceiver (recurring / alarm calls)
                                                 │
                                                 ▼
                                      TelecomHelper.triggerIncomingCall()
                                                 │
                                                 ▼
                                      FakeCallConnectionService.onCreateIncomingConnection()
                                                 │
                                                 ▼
                                           FakeConnection
                               (ring timeout, answer/reject, audio/TTS/IVR,
                                DTMF broadcasts, snooze, mic recording, cleanup)
```

## 2. Build & Platform Summary

- **Namespace / Application ID**: `com.nekomi66.veilcall`
- **Min / Target / Compile SDK**: `23` / `36` / `36`
- **Stack**: Kotlin, Jetpack Compose, Material 3 (with Monet dynamic color), Navigation Compose, ViewModel + `StateFlow`, core library desugaring (`Java 11`).
- **Module Layout**: Single `:app` module under `app/src/main/java/com/nekomi66/veilcall/`.

## 3. Package & Component Map

### Core Telecom & Scheduling
- `TelecomHelper.kt`: Registers/checks the `PhoneAccount` (`ACCOUNT_ID = "fake_call_provider_account"`) and triggers incoming calls with caller extras and ring timeout.
- `FakeCallConnectionService.kt`: Exported `ConnectionService` protected by `BIND_TELECOM_CONNECTION_SERVICE`; instantiates `FakeConnection`.
- `FakeConnection.kt`: Manages the active call lifecycle (`onAnswer`, `onReject`, `onDisconnect`, `onAbort`, `onCallAudioStateChanged`, `onPlayDtmfTone`), ring timeout, playback priority, IVR/TTS engines, snooze, and microphone recording.
- `FakeCallAlarmScheduler.kt` / `FakeCallAlarmReceiver.kt`: Exact-alarm scheduling and trigger handling for delayed calls.
- `FakeCallSchedulerService.kt`: Foreground short-service countdown fallback.

### Quick Triggers, Automation & System Integration
- `QuickTriggerManager.kt`: Central coordinator for quick-trigger defaults, up to 5 positional presets, dynamic launcher shortcuts (`N_MR1+`), Quick Settings tile refreshes, and unified execution (`executePreset`, `executeFromDefaults`, `executeFromInputs`).
- `QuickTriggerTileServices.kt`: Five `TileService` subclasses (`QuickTriggerTile1Service`..`5`) mapped to preset slots.
- `QuickTriggerAccessibilityService.kt`: Accessibility button trigger (no window/event inspection).
- `ShortcutTriggerActivity.kt`: Exported, no-history trampoline for dynamic launcher shortcuts.
- `ExternalTriggerReceiver.kt`: Exported broadcast receiver for `com.nekomi66.veilcall.TRIGGER` (`caller_name`, `caller_number`, `delay`).
- `IvrKeyPressBroadcastSettings.kt`: Stores keypad keys (`0`-`9`, `*`, `#`) enabled for `com.nekomi66.veilcall.KEY_PRESSED` (`key_value`) broadcasts.

### Alarm Mode
- `AlarmModeModels.kt`: `AlarmModeItem`, `AlarmModeDraft`, message mode (`APP_VOICE_TTS` / `CUSTOM_AUDIO`), and audio route (`EARPIECE` / `SPEAKER`) enums.
- `AlarmModeRepository.kt`: Defensive JSON persistence under `alarm_mode_items`.
- `AlarmModeScheduler.kt`: Next-trigger calculation (one-time and `DayOfWeek` repeating) and exact alarm / snooze scheduling.
- `AlarmModeAlarmReceiver.kt` & `AlarmModeRescheduleReceiver.kt`: Triggers alarm calls, writes transient runtime overrides, reschedules repeating alarms, and restores schedules on `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`.

### IVR & Recording
- `ivr/IvrModels.kt`, `ivr/IvrConfigStore.kt`, `ivr/IvrStateMachine.kt`: XML-backed custom IVR node graph and DTMF routing (`0` returns to root).
- `CallRecordingForegroundService.kt`: `microphone`-typed foreground service active while `FakeConnection` records answered-call audio (`AAC` `.m4a` via `MediaRecorder`), exporting to SAF tree URI, `MediaStore.Downloads`, or internal app storage.

### UI, State & Utilities
- `MainActivity.kt` & `ui/FakeCallApp.kt`: Edge-to-edge Compose host, runtime permission bootstrapping, update banner, and `NavHost` routes (`onboarding`, `dashboard`, `alarm`, `alarm_create`, `alarm_edit/{alarmId}`, `settings`).
- `FakeCallViewModel.kt`: `AndroidViewModel` exposing `StateFlow<FakeCallUiState>`, managing preferences, contacts, presets, alarms, IVR config, and periodic state sync.
- `ui/screens/`: `DashboardScreen.kt`, `AlarmModeScreen.kt`, `SettingsScreen.kt`, `OnboardingScreen.kt`, `SimProviderPickerDialog.kt`.
- `ui/components/Components.kt` & `ui/theme/`: Shared Material 3 UI primitives and Monet theme tokens.
- `BatterySetupNavigator.kt`: OEM-aware battery/autostart settings launcher (HyperOS/MIUI, ColorOS, OxygenOS, OriginOS, One UI, Generic).
- `Android6Dialog.kt`, `DelayFormatter.kt`, `UpdateChecker.kt`: API 23 setup dialog, localized duration formatting, and GitHub release checker.

## 4. Persistence & Cross-Component Handoff

VeilCall uses `SharedPreferences` rather than Room:
- **`fake_call_prefs`**: Main app configuration, caller/contact data, timing presets, answer-audio mode (`answer_audio_mode`), quick-trigger presets (`quick_trigger_presets_v1`), alarm list (`alarm_mode_items`), recording settings, and keypress broadcast config (`ivr_key_press_broadcast_keys`).
- **`fake_call_ivr`**: Serialized XML (`ivr_config_xml`) for custom IVR trees.

### Transient Runtime Overrides
Receivers (`FakeCallAlarmReceiver`, `AlarmModeAlarmReceiver`, `QuickTriggerManager`) pass per-call metadata (custom audio override, TTS text/repeat, speaker default, snooze config) via `runtime_*` keys in `fake_call_prefs` immediately before calling `TelecomHelper.triggerIncomingCall()`. `FakeConnection` consumes and clears these keys upon construction.

> **Maintainer Note**: Because `runtime_*` keys are global and transient, avoid overlapping concurrent triggers when extending per-call metadata; prefer Telecom `Bundle` extras whenever data is purely connection-scoped.

## 5. Answer-Time Playback Priority

When a simulated call is answered, `FakeConnection` selects playback in this strict order:
1. Runtime TTS override (e.g., Alarm Mode TTS or scenario TTS script).
2. Runtime custom audio override (e.g., Alarm Mode or preset custom audio).
3. Configured `answer_audio_mode`:
   - `SILENT` — no playback
   - `AUDIO_FILE` — global selected audio URI
   - `CUSTOM_IVR` — root node audio + custom DTMF state machine
   - `MP3_IVR` — SAF folder menu with TTS narration (`1`-`9` select, `#`/`*` page, `0` parent folder)

## 6. Key Development & Testing Guidelines

- **Treat preference keys as internal API**: Keys are read across receivers, services, and `FakeConnection`. Audit all usages before renaming.
- **Preserve SAF URI permissions**: Always take persistable read/write URI permissions when storing user-picked audio files or folders.
- **Respect target SDK 36 & Android 12+ rules**: Preserve exact-alarm checks (`SCHEDULE_EXACT_ALARM`) and foreground service type declarations (`microphone`, `shortService`).
- **Test on physical devices**: Telecom `PhoneAccount` registration, dialer UI, DTMF handling, and OEM background limits vary significantly across manufacturers and cannot be fully validated on emulators alone.
