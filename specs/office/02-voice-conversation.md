# 02 — Voice conversation

- **Owner:** Charanjeet Singh
- **Status:** todo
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
None. Use `InMemoryElderProfileRepository.DEMO_ELDER_ID` for the elder id.

## Steps
- [ ] MVI: `ConversationState/Action/Event`, `ConversationViewModel`, `ConversationRoot` + `ConversationScreen` (keep the Dashboard/Privacy buttons)
- [ ] Speech-to-text wrapper in `data/`
- [ ] TTS wrapper in `data/`
- [ ] `CompanionRepository` (LLM) in `domain/` + `data/`
- [ ] Wire classify → escalate → save
- [ ] No-response timer
- [ ] Register everything in `di/ConversationModule.kt`

## Done when
- [ ] Builds with `./gradlew :app:compileDebugKotlin`
- [ ] Previews: idle, listening, thinking, speaking, emergency, error
- [ ] ViewModel tests with fake classifier/escalator/repository
