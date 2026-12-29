<div align="center">

# VeilCall (隐铃)

**Native Android Telecom Simulated Calls — Escape Awkward Moments Gracefully**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-6.0%2B%20(API%2023%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Material 3](https://img.shields.io/badge/Material%203-Monet%20Dynamic%20Color-0061A4?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io/)

[简体中文](README.md) · [English](README_EN.md) · [Architecture](docs/ARCHITECTURE.md) · [Notice](NOTICE)

</div>

---

**VeilCall (隐铃)** is an open-source Android app that triggers authentic incoming calls through the **Android Telecom Framework**. Instead of drawing a fake overlay, VeilCall registers a real `PhoneAccount` so your phone's native dialer handles ringing, audio routing, and call log entries seamlessly.

## ✨ Key Features

- **System-Native Incoming Calls**: Integrates directly with `TelecomManager` to launch your device's built-in dialer, ringtone, and call history, with customizable carrier/provider labels.
- **One-Tap Escape Scenarios**: Ships with 8+ curated everyday scenarios (urgent boss call, delivery arrival, family emergency, car relocation notice, meeting reminder, etc.), custom script creation, and **automatic post-answer TTS voice playback**.
- **Discreet Shake-to-Trigger**: Low-power accelerometer detection lets you quietly trigger an escape call from a pocket or under a table, with 3 sensitivity levels, anti-misfire cooldown, and haptic feedback.
- **Material 3 Home Screen Widget**: Trigger an immediate call, 10-second delay, or 30-second delay straight from your home screen.
- **Simulated Call History & Quick Redial**: Automatically logs recent simulated calls for one-tap redial from the main screen.
- **Alarm Call Mode**: Schedule recurring weekday wake-up or reminder calls with snooze (reject or press `1`), automatic speakerphone routing, and custom TTS or local audio playback.
- **Custom Audio, IVR & Recording**: Play imported audio on answer, build interactive keypad menus (`0`-`9`, `*`, `#`) or navigable MP3-folder voice trees, and optionally record answered calls.
- **Quick Triggers & Automation API**: Save up to 5 presets exposed as launcher shortcuts and Quick Settings tiles, use the Accessibility shortcut button, or integrate with Tasker, MacroDroid, and ADB.
- **Material 3 + Monet Dynamic Color**: Built with Jetpack Compose, supporting dark/light themes, dynamic system colors, and tactile micro-interactions.

## ⚡ Automation API

### Trigger Broadcast

- **Action**: `com.nekomi66.veilcall.TRIGGER`
- **Package**: `com.nekomi66.veilcall`
- **Optional Extras**: `caller_name` (`String`), `caller_number` (`String`), `delay` (`Int`, seconds)

Omitted extras fall back to the saved quick-trigger defaults in Settings.

```bash
adb shell am broadcast \
  -a com.nekomi66.veilcall.TRIGGER \
  -p com.nekomi66.veilcall \
  --es caller_name "Boss" \
  --es caller_number "+15550199" \
  --ei delay 15
```

Explicit component fallback:

```bash
adb shell am broadcast \
  -n com.nekomi66.veilcall/.ExternalTriggerReceiver \
  -a com.nekomi66.veilcall.TRIGGER \
  --es caller_name "Boss" \
  --es caller_number "+15550199" \
  --ei delay 15
```

### Keypress Broadcast

Enable individual keypad keys (`0`-`9`, `*`, `#`) under **Settings → Custom keybinds (IVR) → Keypress broadcasts**. Pressing a configured key during an answered call emits:

- **Action**: `com.nekomi66.veilcall.KEY_PRESSED`
- **Extra**: `key_value` (`String`, e.g. `"1"`, `"*"`, `"#"`)

## 🔋 Background Keep-Alive Tips

For reliable scheduled calls, alarm calls, and shake detection on OEM ROMs:

- **Xiaomi / Redmi (HyperOS / MIUI)**: Enable Autostart, set Battery Saver to *No restrictions*, and lock VeilCall in Recents.
- **OPPO / Realme (ColorOS)**: Allow background activity and auto-launch under App Management → Battery.
- **OnePlus (OxygenOS)**: Allow foreground activity, background activity, and auto-launch in Battery settings.
- **vivo / iQOO (OriginOS)**: Allow high background power consumption and enable Autostart.
- **Samsung (One UI)**: Set Battery to *Unrestricted* and add VeilCall to *Never auto sleeping apps*.
- **Android 12+**: Grant the *Alarms & reminders* (exact alarm) permission.

## 📱 Android 6 (API 23) Calling Account Setup

Android 6.0 requires manually enabling the calling account once (experimental support; Quick Settings tiles and dynamic launcher shortcuts require Android 7.0+ / 7.1+):

1. Open **VeilCall** once to register the calling account.
2. Enable **VeilCall** under **Phone → Settings → Calling accounts** — or, if hidden by the OEM, enable it via ADB:

```bash
adb shell telecom set-phone-account-enabled com.nekomi66.veilcall/com.nekomi66.veilcall.FakeCallConnectionService fake_call_provider_account 0
```

Verify with `adb shell dumpsys telecom | grep "com.nekomi66.veilcall"` (`[[X]` indicates enabled).

## 🛠️ Build from Source

```bash
git clone https://github.com/nekomi66/VeilCall.git
cd VeilCall
./gradlew assembleDebug
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for architecture and developer notes.

## 📄 License & Attribution

VeilCall is licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE](LICENSE).

In accordance with GPLv3 Section 5: **VeilCall (隐铃)** is a heavily modified and rebranded derivative work based on the open-source GPLv3 project **Phony** (originally created by DDOneApps), modified and maintained by **nekomi66** in **2026**. The full GPLv3 license is retained; see [NOTICE](NOTICE) for details.
