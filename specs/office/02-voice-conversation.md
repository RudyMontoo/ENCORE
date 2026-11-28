# 02 — Voice conversation

- **Owner:** Charanjeet Singh
- **Status:** doing (code, previews and tests done; needs on-phone check with real keys)
- **Package:** `com.example.saathi.feature.conversation`

## Goal
The elder taps one big button, speaks Hindi/Hinglish, and Saathi answers by voice as a warm, respectful companion.

## Scope
- In: Android `SpeechRecognizer` with `hi-IN` (ask `RECORD_AUDIO` at runtime); `TextToSpeech` in Hindi; LLM call through the shared Koin `HttpClient` with `BuildConfig.LLM_API_KEY`; companion system prompt (Hindi/Hinglish, never diagnoses, "Main AI companion hoon, insaan nahi" on first open); short chat history in the ViewModel.
- In: for every elder message: `SafetyClassifier.classify(text)` → build `ConversationEvent` (snippet max ~120 chars) → `Escalator.onEvent(event)` → save the event with the returned action via `ConversationEventRepository.save`.
- In: on HIGH/CRITICAL, reply calmly (are you safe, is someone near, alerting family) instead of normal chat.
- In: no-response timer: no speech 60s after Saathi asks → gentle retry prompt; still nothing after the 2nd retry → `Escalator.onNoResponse(elderId)`.
- Out: storing raw audio (never), long-term memory beyond the session (stretch), safety rules (03).

## Touches shared code?
- `app/build.gradle.kts`: `OPENAI_API_KEY` BuildConfig field, and secrets now read from `.env` first, `local.properties` second (approved; separate commit).
- `.gitignore` (`.env`, `.env.*`), new `.env.example` template, and the secrets line in `CLAUDE.md`.
- New resource file `res/values/strings_conversation.xml` (own file, so `strings.xml` stays conflict-free).
- Elder id comes from `ElderProfileRepository`, so no import of the privacy feature.

## Steps
- [x] MVI: `ConversationState/Action/Event`, `ConversationViewModel`, `ConversationRoot` + `ConversationScreen` (keep the Dashboard/Privacy buttons)
- [x] Speech-to-text wrapper in `data/`
- [x] TTS wrapper in `data/`
- [x] `CompanionRepository` (LLM) in `domain/` + `data/`
- [x] Wire classify → escalate → save
- [x] No-response timer
- [x] Register everything in `di/ConversationModule.kt`

## Done when
- [x] Builds with `./gradlew :app:compileDebugKotlin`
- [x] Previews: idle, listening, thinking, speaking, emergency, error
- [x] ViewModel tests with fake classifier/escalator/repository
