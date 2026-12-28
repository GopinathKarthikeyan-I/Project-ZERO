# Voice and memory updates (0.1.2)
Install the signed APK over 0.1.1 once. Do not uninstall; retain the same package and signing key.
- Chat: tap குரல், talk, then நிறுத்து if necessary. Review the Tamil transcript and send.
- Enable குரல் உரையாடல் to submit recognized speech automatically and hear the age-appropriate response from simulated age one, when offline Tamil TTS is installed. This is turn-based, not continuous full-duplex audio. Only transcript is stored; raw audio is not archived.
- Recognition uses Android on-device speech recognition (Android 12+); Tamil offline language packs and a local Tamil TTS voice must be available. Text is always available. Replies are a fictional rule demo, not an LLM.
- Memory tab → நினைவு புதுப்பிப்பு → choose a locally downloaded JSON patch → confirm. No APK install for new records. Imported records are append-only, deduplicated by ID, and conflicts cause atomic rejection; patches cannot advance the simulation clock.
- Memory tab → Backup → provide a strong passphrase → save a .zero file. Password-encrypted backups may be imported the same way. Keep the passphrase separately. The file contains all stored event records, not the application or signing key. Export is bounded to 20,000 events and 10 MiB.
- Plain patches are private, unencrypted, user-approved data: share only through a private channel. Delete plaintext copies after import if desired. Never publish them to the public repository.
- A code or functionality update still needs one in-place signed APK update. No automatic phone/cloud sync is implemented.

## Patch schema v1
See examples/zero-memory-update.example.json (synthetic fixture, not actual ZERO history). Each patch is UTF-8 JSON with schema integer 1, fictional true, mode patch, events array.
Each event requires unique stable id beginning remote-, age (-1 prenatal, 0 newborn, 1+ fictional years), role (VOICE/ZERO/GOD), kind (MESSAGE/RESPONSE/GROWTH/DREAM/ORIGIN), text, timestamp (Unix milliseconds), source (short provenance label). MESSAGE must be VOICE, RESPONSE ZERO, and other kinds GOD. Do not change or reuse IDs with modified records. Generated observations/dreams are fiction, not evidence of consciousness. Exported encrypted backup imports preserve all event IDs and do not replace the local archive.
