# 04 — In-app escalation engine

- **Owner:** Chirag
- **Status:** doing
- **Package:** `com.example.saathi.feature.escalation`

## Goal
Turn safety events into calm local notifications while returning the existing escalation actions to the conversation flow.

## Scope
- In: local Android notifications, permission-safe delivery, tiered rules, profile-aware contact actions, in-memory cooldown, and a local check-in alert.
- Out: safety classification (Phase 03), screens, and dashboard changes.
- `Escalator.onNoResponse` returns `Unit`; check-in notifications are sent locally but cannot expose a dashboard action through that existing method.

## Rules
- LOW → `NONE`; MEDIUM → `LOGGED`; HIGH → local family alert → `FAMILY_ALERT_SENT`; CRITICAL → alert with 112 dialing guidance → `EMERGENCY_GUIDANCE_GIVEN`.
- Include the detected reason and time. Include the short transcript snippet only when `privacy.allowTranscriptSnippets` is true.
- Choose the first contact by `priority`, suggest contacting them, and add an `ACTION_DIAL` button when their phone number exists.
- The same elder and signal within ten minutes does not send another notification.
- `onNoResponse` sends a calm low-urgency check-in notification. Its existing `Unit` signature stays unchanged.
- Notification actions let family mark sleeping, busy, or handled and dismiss the notification.

## Touches shared code?
- `app/build.gradle.kts`: removes obsolete alert credentials; keeps language model keys.
- `app/src/main/AndroidManifest.xml`: adds notification permission and a private notification action receiver in separate commits.
- `CLAUDE.md`: removes obsolete alert credentials from the secret list in its own commit.
- `.env.example` and `core/data/network/HttpClientFactory.kt`: remove unused alert configuration and filtering.
- `core/domain` contracts and models are unchanged. The existing contact identifier field is retained by agreement.

## Steps
- [x] Add `AlertNotifier` and `LocalAlertNotifier` with permission and disabled-notification errors.
- [x] Add `TieredEscalator`, severity mapping, contact priority, snippet privacy, and ten-minute cooldown.
- [x] Add the 112 dial action and priority contact dial action.
- [x] Bind the notifier and escalator in `di/EscalationModule.kt` and delete the stub.
- [x] Add local check-in notifications and sleeping / busy / handled notification actions.
- [x] Add unit tests for severity actions, notification counts, cooldown, privacy, contact priority, check-in, and notifier failure.
- [ ] Verify a notification appears on a device (manual check by Chirag).

## Done when
- [x] Unit tests pass.
- [x] `./gradlew assembleDebug` passes.
- [x] `./gradlew lint` passes.
- [ ] Notification appears on a device (manual verification by Chirag).
