# Project ZERO — Android companion 0.1.4

VOICE is the father character, ZERO is a fictional simulated son, and GOD is the environment manager. ZERO is not a conscious child or a medical simulator.

## Current native Android build
- Tamil text chat, growth, dream and memory archives.
- Tap the microphone to start/stop on-device Tamil speech input; review the transcript or enable turn-based voice conversation to send automatically and hear eligible replies. Requires device support and offline Tamil speech models; no automatic online fallback. Optional system Tamil/English recognition requires explicit session consent; the service may send audio to its servers.
- An offline age-aware rule demo, not an LLM. Birth anchor is provisional (2026-12-29 08:00 IST); each elapsed 24 hours represents one fictional year. JobScheduler and foreground reconciliation catch up growth; no continuously running AI.
- App-private SQLite archive with Android Keystore AES-GCM encrypted event bodies; timestamps, IDs, roles and age remain local metadata.
- Current dashboard shows age-stage schematic, imported illustrations and dated logs; optional trusted local update folder scans while app is open.
- Memory update: import a private JSON patch without updating the APK. Export/import password-encrypted .zero backups. Append-only merge, duplicate/conflict handling and confirmation. See [memory update instructions](docs/MEMORY_UPDATE.md).
- No automatic cloud sync, raw audio retention, live full-duplex conversation, or actual consciousness observations.

## Install and build
Use the signed APK in recovery/ to update an existing installation in place, only if package and signing identity match. Do not uninstall an old version: it may erase local records. Back up once the new version is installed. Test offline Tamil voice in airplane mode on your phone.

Native build using official Android SDK 35/build-tools 35.0.0, Gradle 8.9 distribution, Java, zip and keytool:
```sh
export ANDROID_HOME=/path/to/android/sdk
export GRADLE_HOME=/path/to/unpacked/gradle-8.9
./scripts/build-native.sh
```
The signing key must be kept private and reused for compatible upgrades. A new debug key or CI signing identity can produce an incompatible APK. Never commit signing keys or personal records. Android Studio/Gradle builds are also supported in principle, but dependency resolution is environment dependent.

Read ARCHITECTURE.md for the original architecture and future roadmap. Source comments and this README describe the current implementation; some historical design features are still planned. Review recovery build validation for the tests actually executed.
