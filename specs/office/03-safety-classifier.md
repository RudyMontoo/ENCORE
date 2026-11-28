# 03 — Safety classifier + mood

- **Owner:** Rudra Sharma
- **Status:** done
- **Package:** `com.example.saathi.feature.safety`

## Goal
Given one elder message, return `SafetyAssessment(level, signals, reason, mood)` fast and offline-first.

## Scope
- In: rule-based keyword classifier for Hindi (Devanagari), Hinglish (Roman) and common Haryanvi spellings. Severity table from the project doc:
  - LOW: normal chat, mild tiredness
  - MEDIUM: repeated pain, sadness, loneliness, missed medicine ("dawai nahi li", "bhool gayi")
  - HIGH: chest pain ("seene mein dard"), dizziness ("chakkar"), fall ("gir gaya/gayi"), breathing ("saans nahi aa rahi")
  - CRITICAL: suicidal intent ("mar jaana chahta", "jeena nahi"), severe emergency
- In: signals as short tags (`chest_pain`, `dizziness`, `fall`, `breathing`, `missed_medication`, `pain`, `loneliness`, `self_harm`); `reason` one plain line for family.
- In: `mood` estimate from keywords (CALM default).
- In: handle negation where cheap ("chakkar nahi aa raha" ≠ dizziness).
- Stretch: LLM second opinion for messages rules can't decide, via the shared `HttpClient`.
- Out: alerting (04), UI.

## Touches shared code?
`gradle/libs.versions.toml` and `app/build.gradle.kts` only to add JUnit5 + AssertK test deps (no test framework beyond JUnit4 existed yet) — landed as its own small commit, not mixed with feature code. No other shared files touched; `StubSafetyClassifier` was replaced with `KeywordSafetyClassifier`, bound in `di/SafetyModule.kt`.

Stretch goal (LLM second opinion via shared `HttpClient`) was explicitly deferred — not implemented in this pass.

## Steps
- [x] Keyword tables in `data/`
- [x] `KeywordSafetyClassifier : SafetyClassifier`
- [x] Bind it in `di/SafetyModule.kt`, delete the stub

## Done when
- [x] Builds
- [x] Unit tests: every example phrase above, Devanagari + Roman, negation, mixed-case — this is the demo's money moment, test it hard
