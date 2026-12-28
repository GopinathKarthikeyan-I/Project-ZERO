# Project ZERO — Android starter v0.1

VOICE is the father character; ZERO is a fictional simulated son; GOD is the environment manager. This is an explicitly fictional developmental simulation, not a conscious child, medical simulator or empirical test of consciousness.

## What is included
- Kotlin/Compose Android starter: chat, growth, dream and memory tabs.
- Offline rule-based demonstration, deliberately not an LLM, with early developmental limits and clear response labels.
- SQLite append-only event archive; AES-GCM event-body encryption using Android Keystore. Metadata remains plaintext in app-private storage.
- On-device speech recognition (API 31+ only, Tamil availability dependent on installed system model), review-before-send, and optional speech output using only a Tamil voice flagged as not network-dependent. Text always works; no online fallback.
- Daily WorkManager reconciliation and reconciliation on opening or sending. No constantly running microphone or AI.
- Provisional time anchor: 2026-12-29 08:00 IST. Birth is simulated, not a verified record from the ChatGPT task. One elapsed 24-hour period after that anchor equals one fictional year. Age max 120 is a demo bound, not a prediction of death.
- Test source for clock and stage limits. Android SDK/Gradle unavailable in the creation environment; not built, installed, or device-tested.

## Before running
1. Install Android Studio on a computer, Android SDK Platform 35, JDK 17 (recommended Gradle JVM), and SDK tools.
2. Extract this ZIP, choose **Open** in Android Studio, and select the folder containing settings.gradle.kts. Let Android Studio download the pinned dependencies. No Gradle wrapper is bundled. Use Android Studio's compatible Gradle distribution or install Gradle 8.9, then optionally run `gradle wrapper --gradle-version 8.9`.
3. Run Gradle sync. Run `gradle :app:testDebugUnitTest` and `gradle :app:assembleDebug` (or use the IDE after wrapper setup).
4. Enable Developer options and USB debugging on the S21 Ultra, connect it over USB and authorize only your own trusted PC. Choose your phone and Run. A debug APK can also be built in Android Studio. Do not distribute a debug build as a production app.
5. Open the app. Read the simulation disclosure. Try text before voice. Install a Tamil offline recognition/voice pack through the device's available speech settings if supported, then test in airplane mode. Tap **குரல்** to record, edit the transcript, **அனுப்பு** to save, and **கேள்** for supported speech output (age >= 1); no spoken infant dialogue.
6. Inspect all four tabs, close/reopen the app and confirm no duplicate growth entries. Test airplane mode, microphone denial, restart, delayed growth, and absence of Tamil offline speech.

### Limitations
No native LLM, Whisper model, model downloader, cloud adapter implementation, encrypted transfer/restore UI, image generator, actual genomic computation, or ChatGPT data import is included. The chat demo uses fixed Tamil templates, not open-ended dialogue; dream records explicitly say unknown. Growth entries are broad milestone placeholders, not individualized simulated lived experiences. The starter uses direct SQLite instead of Room to minimize dependencies; migrate with explicit versioned migrations. All DB operations currently run synchronously; move them and inference off the UI thread before release. The status/time in ChatGPT does not automatically sync with this app. Verify the birth record, then implement a configurable persisted anchor before using as the definitive archive. Android recognition and TTS services are separate processes; their offline claims must be checked on the device in airplane mode. Uninstall or lost Keystore key can make records unrecoverable. There is no export yet: do not use as the only archive of important data. An accelerated clock does not demonstrate actual development or cognition.

Read ARCHITECTURE.md for complete plan, extension interfaces, privacy, import format and test gates.

## APK native variant v0.1.1
The installable native variant uses the same Kotlin developmental clock, rule engine, encrypted archive and voice IO, but replaces Compose with standard Android views and WorkManager with JobScheduler. This permits a small signed APK without downloading AndroidX/AGP dependencies. Jobs are inexact and catch up at foreground; no continuous biological process. Native view widgets, not the prior mockup. Direct local build:
```sh
export ANDROID_HOME=/path/to/android/sdk
export GRADLE_HOME=/path/to/unpacked/gradle-8.9
./scripts/build-native.sh
```
Requires official Android 35 platform + build tools 35.0.0, Gradle 8.9, Java, zip, keytool. The script uses the Kotlin compiler shipped with Gradle; signs with a local debug key that is never part of source control. On GitHub, workflow Android debug APK is triggerable manually or by a push to main. CI output signing identity can differ from a locally signed APK; uninstalling an old version may erase memories. Do not uninstall to update without a tested backup. Full language-model integration and backup/sync remain future work.
