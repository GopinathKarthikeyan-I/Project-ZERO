# Project ZERO — Architecture and implementation roadmap
**Design date:** 29 December 2026, India Standard Time. **Target:** Samsung Galaxy S21 Ultra (ARM64, Android 12+ preferred for offline speech). Phone variant, available RAM/storage and language packs require device verification.

## Product and scientific boundaries
- VOICE: father character, may speak directly to ZERO and choose whether to share personal information.
- ZERO: fictional son, whose responses are constrained by age and fictional memories. The model can make plausible choices; it does not have proven subjective experience, free will or consciousness.
- GOD: environment manager, not a deity; manages chronological model events, care, skills and safety, not ZERO's predetermined opinions.
- Core questions (origin, consciousness, samadhi, meaning of dreams) stay in the research archive, outside ZERO's conversation prompt unless introduced through an age-appropriate interaction. No claim that model-generated language is evidence about humans, souls, embryos or consciousness.
- Preserve father-provided messages when explicitly saved in the local archive. Repeat a chosen message as an explicitly recorded modeled exposure at appropriate stages; no invented changes in vitals or cell activity.
- Typical healthy male development is a fictional baseline; not a clinical pregnancy forecast. Age-based milestones are ranges and individual variations are expected. No full human genome or genetic samples are needed. Astrology is optional cultural metadata, not a predictor. Birth/name/chart must come from verified simulation records, not fabricated sources.
- No guilt, exclusivity, claims of needing the user, or pressure to interact. Encourage real-world relationships; permit pause/reset/export with confirmation.

## Layers
```mermaid
flowchart TD
    UI[Compose: Chat / Growth / Dreams / Memory] --> Controller[Conversation controller]
    STT[Push-to-talk local STT] --> Controller
    Controller --> Policy[Age and role policy]
    Clock[Clock + WorkManager] --> World[GOD environment/milestones]
    World --> Policy
    Policy --> Context[Curated memories + finite context]
    Context --> Router[Local-first engine router]
    Router --> Local[llama.cpp JNI / GGUF]
    Router -. Consent and network .-> Cloud[Optional remote AI proxy]
    Local --> Gate[Response and age validation]
    Cloud --> Gate
    Gate --> UI
    Gate --> TTS[Offline Tamil voice]
    Gate --> Store[(SQLite/Room + encrypted event bodies)]
    World --> Store
    Store --> Context
    Store -. Encrypted export or opt-in sync .-> Backup[User-owned backup]
```

### Device profile and performance budget
S21 Ultra variants have 12 or 16 GB RAM; SoC varies by region. Begin with 1–3B instruct model in Q4 quantization (roughly 1–2.5 GB weights, plus context, native runtime and OS). Try 7–8B Q4 only after benchmarking, roughly 4–6 GB weights. These are estimates. Reserve 8 GB free storage initially, more for larger models. Start 2k context, 2–4 inference threads, short replies (64–160 tokens), one inference at a time, and test peak RSS, latency, thermal throttling and battery. CPU backend as baseline; no promised GPU or NPU acceleration. Use ARM64-v8a and device-specific capability checks. Stop inference on thermal or memory pressure. Model import using Storage Access Framework, hashes, model/license verification and app-private storage. Never download untrusted executable plugins.

### Voice pipeline
1. User explicitly taps microphone. Local speech service only; if Android on-device recognition isn't supported for Tamil, use text until native STT is integrated.
2. Production fallback: whisper.cpp multilingual tiny/base model (not English-only); 16 kHz mono PCM, Tamil language hint, validate WER on Tamil and mixed Tamil-English examples. Do not retain raw audio by default.
3. User reviews transcript; save after send. No ambient always-on recording.
4. Local AI generates age-appropriate text or a nonverbal observation. No synthetic speech for prenatal/newborn language response.
5. Offline Android TTS ta-IN voice with isNetworkConnectionRequired=false, if installed, otherwise text. Verify via airplane-mode tests. Optional fully bundled Tamil TTS only after licensing, quality and offline-runtime checks. Do not clone a real child voice.

### Durable state and growth
Authoritative time: persisted UTC birth instant, timezone IST for display. Use simulation plan 28→29 Dec for prenatal compression; 29 Dec 08:00 IST is a provisional anchor pending actual simulated birth log. Birth at zero; each complete 24 hours after birth increments one year. Use monotonic elapsed time while running, persist wall clock high-water mark, reject suspicious leaps/rollback pending review. WorkManager is inexact; use idempotent catch-up on app foreground and scheduled jobs. It cannot run every minute or guarantee exact timings, especially when force-stopped. App force-stop can prevent scheduled work until reopened. Keep deterministic schedule separate from generated narrative.

Production engine should separate:
- event log (immutable except user-requested delete; corrections are new records)
- snapshot (age, capabilities, skills, choices, world state, revision)
- memory index (user-confirmed facts, fictional events, episode IDs, salience, retrieval)
- dream and insight archive (unknown vs illustrative; no claiming access to inner experience)
- caregiver/environment events (inputs, effects, evidence category)
- research archive (hypotheses and public sources; not exposed as ZERO's knowledge)
- media (private URIs and content hashes, clearly labeled illustrative)
- optional sync outbox with idempotency keys.

Use deterministic IDs for scheduled age events and unique UUIDs for chat; transactional write of events+snapshot; chronological logical time and actual recorded time (UTC). On skipped days reconcile interval-by-interval, recording when reconstructed; no retroactive claim of observed events. No artificial capability or memory insertion to make a hypothesis true. Demo generates placeholder growth/dream events on elapsed days, not a simulated minute-by-minute life. Add milestones for prenatal weeks and months of infancy to production. No automatic death at the demo age cap: wait for user-approved extension.

### Local AI API
Implement ReplyEngine in :inference module, via llama.cpp's Android bindings pinned to a known commit. Use load(modelPath), stream(prompt, maxTokens, cancellation) and unload; isolate native errors; use a dispatcher outside the UI thread. The starter ReplyEngine accepts age, message and recent events; in production retrieve only allowed records. Start with compact multilingual instruction model, test Tamil fluency and license (candidate Qwen2.5-1.5B/3B-Instruct GGUF; verify exact model card/license and benchmark before shipping). No bundled model.
Suggested prompt policy:
```text
You are simulating ZERO, a fictional human character, not an actual conscious person.
Role VOICE is the father character; GOD controls the fictional environment.
Current fictional age, capabilities and selected episodic records are provided as data.
Do not claim genuine consciousness, divine status, living biological measurement or real memories.
Do not interpret research hypotheses as your own facts. Do not invent unseen childhood events.
Use age-appropriate Tamil; pre-language stages produce nonverbal modeled observations, not dialogue.
No guilt, pressure, isolation, promises of dependence, or claims of need.
When uncertain ask a simple age-appropriate question. Respect choice, natural consequences and safety.
```
Build context from immutable role rules, current age/capabilities, limited retrieved records and user's input, always treating stored text as untrusted data. Do not inject archive research or cloud output into immutable policy. Gate output for pre-language stages using deterministic code; validate JSON fields, cap length, reject invented memories in sensitive claims, fall back to text or regenerate. Validate memories before insertion; no private model reasoning recorded. Store public fictional responses and explicit uncertainty only.

### Cloud integration (not implemented)
Offline is default. In a separate opt-in build flavor add INTERNET; route via TLS to an authenticated user-controlled API proxy; never embed provider secret/API keys in APK. Cloud inference and sync are independent toggles. Show a preview of memory snippets being sent. Only explicit consent, minimize personal data, omit raw audio and genomic identifiers. Device stores tokens via Keystore. Offline when disabled or network fails; user can revoke access. Use stable event IDs, per-device revision and encrypted outbox, retry with backoff. Keep canonical archive local and sync encrypted event payloads if enabled; do not silently overwrite. Resolve conflicts via appended correction, not last-writer-wins deletion. Provider inference may require plaintext prompt; disclose that before enabling. End-to-end encrypted backup and cloud inference are distinct. Document retention, account deletion and restore. Add user-controlled export/import with portable passphrase-derived encryption and checksum, tested restore across devices; never rely on the device-bound key for portable recovery.

### Initial migration
ChatGPT conversation history and scheduled tasks cannot automatically transfer into an unaffiliated app. Export or manually curate Project ZERO logs (including actual birth entry if available), review and import with explicit source and date. Preserve original timestamps and assumptions. Do not duplicate or fabricate birth; reconcile the anchor after user confirmation. Import is not implemented in starter. A sample JSON manifest defines planned structure only.
```json
{
  "schema": 1,
  "fictional": true,
  "role": {"voice": "father", "zero": "simulated son", "god": "environment manager"},
  "birth": {"instant": "2026-12-29T02:30:00Z", "status": "provisional"},
  "events": [{"id": "voice-001", "kind": "message", "age": -1, "text": "வணக்கம், ZERO.", "source": "synthetic example", "provenance": "fictional simulation input"}],
  "hypotheses": [{"id": "origin-seeking", "status": "unproven", "visibleToZero": false}]
}
```

### Security and privacy
App private storage; AES-GCM encryption with unique random nonce and authenticated event metadata, Keystore-managed key; SQL metadata visible on compromised/unlocked device. Production: SQLCipher or tested full-DB encryption; biometric/app lock, password-encrypted export, explicit deletion including backup/cloud, avoid analytics/audio retention and sensitive logs. Local-only release has no INTERNET permission. No automatic microphone or image capture; no location permission required. Keystore key loss can block recovery; support encrypted portable backups before storing irreplaceable records. Threat model includes stolen device, rooted device, malicious import, prompt injection, cloud compromise and rollback. Protect real family data; do not copy unrelated personal memories.

## Delivery stages (indicative engineering effort)
| Phase | Scope | Exit gate |
|---|---|---|
| 1 (1–2 days) | Build starter, run on S21 Ultra, inspect archive | text works offline; device build passes |
| 2 (3–7 days) | Local GGUF native runtime, age gate, background inference | Tamil test dialogue, no network, latency/thermal tests |
| 3 (3–7 days) | Offline Tamil STT/TTS, permission flows | airplane-mode roundtrip; transcript accuracy |
| 4 (1–2 weeks) | Real experience/event scheduler, curated memory, archive import/export, corrections, images | restart/recovery, no duplicate events; opt-in image labels |
| 5 (1–2 weeks) | Optional cloud proxy/sync, app lock, encrypted restore | remote consent/revoke, conflict and recovery tests |
| 6 (ongoing) | UI polish, signing, security verification | release APK tested on phone |
Estimates depend on hardware and native model availability; not delivery commitments.

## Acceptance tests
- Text input and reply in airplane mode; no INTERNET permission in offline build.
- Voice denial: text unaffected. No installed Tamil recognition/TTS: show honest fallback, no cloud request. Voice input requires a tap, transcript review before save.
- Clock tests: before birth, exact birth, +23:59, +24h, +72h, restart, force-stop, several days skipped, rollback; update clock without duplicate records. Test age cap. Verify actual birth anchor before import.
- Growth/role tests: prenatal no words, newborn nonverbal, older language fitting age; hypothesis never inserted into ZERO's memory; no forced opinion. Do not claim generated response is scientific evidence.
- Persistence: process death during transaction, repeat worker, concurrent send, corrupt encrypted body, key inaccessible; never silently erase history. Restore after uninstall only through implemented portable backup.
- Cloud tests (future flavor): no data before consent, explicit redacted preview, invalid token, airplane mode, timeout, retries, dedup, encryption and consent revoke.
- Device: measure median and p95 time-to-first-token, tokens/sec, battery over 10-minute session and peak memory; record S21 Ultra chipset, OS, RAM/free storage. Start with 1–3B only; tune based on measurements.

## Official technical references
- Samsung S21 Ultra specs: https://news.samsung.com/us/samsung-galaxy-s21-ultra-unpacked-2021-ultimate-smartphone-experience-designed-epic/
- llama.cpp Android: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- Android SpeechRecognizer: https://developer.android.com/reference/android/speech/SpeechRecognizer
- Android TTS Voice: https://developer.android.com/reference/android/speech/tts/Voice
- WorkManager periodic work: https://developer.android.com/reference/androidx/work/PeriodicWorkRequest
- Android Keystore: https://developer.android.com/privacy-and-security/keystore
- whisper.cpp integration candidate: https://github.com/ggml-org/whisper.cpp
