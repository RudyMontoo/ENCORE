## 03:30 — Phase 02 Voice conversation
- Did: full voice loop. Tap the big mic → Hindi greeting with AI disclosure → hands-free listening (`hi-IN`) → `SafetyClassifier.classify` → `Escalator.onEvent` → `ConversationEventRepository.save` (snippet ≤120 chars) → AI reply spoken in Hindi. HIGH/CRITICAL skips the AI and speaks a fixed calm line naming the first emergency contact, with an alert banner. No-response flow: timeout → 2 gentle retries → `Escalator.onNoResponse`. Live "agent steps" panel (heard → safety → alert → reply) on screen. Previews for every state; 16 ViewModel tests + 5 fallback tests pass; debug APK builds.
- AI: Sarvam `sarvam-105b-conversations` first (`LLM_API_KEY`), OpenAI `gpt-4.1-mini` fallback (`OPENAI_API_KEY`), 12 s timeout each. Blank key = skipped instantly.
- Files touched (shared ones in bold): **app/build.gradle.kts** (one `OPENAI_API_KEY` line), new `res/values/strings_conversation.xml`, everything else inside `feature/conversation/` and its tests.
- Decisions / gotchas others should know:
  - Chirag (04): an alert counts as sent only if `onEvent` returns `FAMILY_ALERT_SENT` or `EMERGENCY_GUIDANCE_GIVEN`; with the stub (`NONE`) the banner says "not sent". Exceptions from `onEvent`/`onNoResponse` are caught and treated as not sent.
  - Rudra (03): `classify` runs on every final transcript (mostly Devanagari from `hi-IN`). If it throws, the message is treated as LOW, so please keep it exception-free.
  - Atul RG (05): events are saved after escalation, so `actionTaken` is already filled. No-response check-ins are not saved as events (contract has no "missed check-in" type); tell me if the dashboard needs one.
  - No-response timeout is 15 s in debug builds (demo) and 60 s in release, set in `ConversationModule`.
  - Mic errors (no recognizer, no Hindi pack, no permission) cancel the timer so family is never alerted for a broken mic.
  - Leaving the screen (ON_STOP) stops mic, voice and timer.
  - Tests use JUnit4 + coroutines-test (already in the build) instead of the skill's JUnit5/AssertK/Turbine, to avoid touching shared build files.
- Next: run on a real phone with real keys (Hindi speech pack + Hindi TTS voice installed), tune phrases, then PR into `main`.

## 03:55 — Phase 02 Sarvam Bulbul voice
- Did: Saathi now speaks with Sarvam Bulbul (`bulbul:v4-flash`, voice `roopa_hi_companion`, pace 0.9) using the same `LLM_API_KEY`; falls back to the phone's Hindi TTS if Bulbul fails, takes >6 s, or no key is set. Sarvam chat now sends only the `api-subscription-key` header (Sarvam returns 403 for bad keys). 27 unit tests pass.
- Files touched: only `feature/conversation/` and its tests.
- Gotchas: reply audio is written to a temp file only while playing, then deleted; elder audio is never stored. OpenAI fallback `gpt-4.1-mini` shuts down 2027-01-14.
- Next: on-phone test with the real Sarvam key.

## 04:05 — Secrets in .env
- Did: build now reads keys from `.env` at the repo root (gitignored), falling back to `local.properties`, so nobody's existing setup breaks. Added `.env.example` as the shared template.
- Files touched: **app/build.gradle.kts**, **.gitignore**, **CLAUDE.md** (secrets line), new **.env.example**.
- Everyone: `cp .env.example .env`, fill your keys, rebuild. Never commit `.env`.

## 04:20 — Real Sarvam key tested
- Did: verified the Sarvam key live. Chat (`sarvam-105b-conversations`) answers in ~0.3 s; Bulbul voice in ~1.4 s (valid WAV). Tuned the companion prompt: always Devanagari, feminine voice ("रही हूँ"), at most one question, no invented family facts, name kept as written. Greeting, retry, emergency and fallback lines are now prefetched with Bulbul when the profile loads, so the emergency reply plays instantly. 29 unit tests pass.
- Files touched: only `feature/conversation/` and its tests.
- Next: on-phone test (speech recognition), then commits.

## 04:35 — OpenAI key verified, renamed to Aashray, emulator run
- Did: OpenAI fallback verified live (`gpt-4.1-mini`, ~2 s, good Hindi). Renamed everything users see/hear to **Aashray (आश्रय)**: screen title, greeting ("मैं आश्रय हूँ"), status lines, error texts, AI prompt ("You are Aashray"), and `app_name` (launcher label). "AI साथी" stays where it means "AI companion". Code package `com.example.saathi` and class names unchanged so no branch breaks.
- Emulator (API 36.1): app launches, greeting shows and speaks, then auto-listens (red pulsing mic). No crashes.
- Files touched: **app/src/main/res/values/strings.xml** (`app_name`), `strings_conversation.xml`, `CompanionPrompt.kt`.
- Gotcha for the demo phone: install Google's offline Hindi speech pack (emulator logged "language pack error 13"; online recognition still works).
- Next: real phone test (speech in Hindi), then commits.

## 04:55 — UI pass, rebase on main, JUnit5
- Did: UI review on the emulator. Listening mic now uses the theme's calm tertiary colour (red stays for emergencies only); dialogue text is centred in the free space; agent steps are compact chips instead of up to 5 full lines. Rebased on `main` (Rudra's classifier + JUnit5/AssertK). Moved my tests to JUnit5 + AssertK because `useJUnitPlatform()` now skips JUnit4 tests silently. 51 tests pass (28 conversation + 23 safety).
- For Atul KS (theme, shared): `SaathiTheme` still has `dynamicColor = true` and the template purple palette, so colours change with each phone's wallpaper; a fixed high-contrast palette would suit elders. `ExampleUnitTest` (JUnit4) no longer runs under `useJUnitPlatform()`.
- Next: Atul KS validates on a real phone via the PR.
