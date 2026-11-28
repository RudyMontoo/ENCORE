# 04 — Escalation engine

- **Owner:** Chirag
- **Status:** todo
- **Package:** `com.example.saathi.feature.escalation`

## Goal
Turn a classified event into the right human action, without panic alerts.

## Scope
- In: `TelegramAlertSender` — POST `https://api.telegram.org/bot<token>/sendMessage` with the shared Koin `HttpClient`, token/chat id from `BuildConfig.TELEGRAM_BOT_TOKEN` / `TELEGRAM_CHAT_ID` (fallback when a contact has no `telegramChatId`).
- In: `onEvent` rules:
  - LOW → `NONE`
  - MEDIUM → `LOGGED`
  - HIGH → send family alert → `FAMILY_ALERT_SENT`
  - CRITICAL → send alert with emergency guidance (call 112) → `EMERGENCY_GUIDANCE_GIVEN`
- In: alert text: what was detected (`safety.reason`), time, snippet only if `privacy.allowTranscriptSnippets`, suggested action. Contacts in `priority` order from `ElderProfileRepository.observeProfile()`.
- In: false-alarm control: same signal within 10 min → no second alert.
- In: `onNoResponse` → low-urgency check-in alert → `CHECK_IN_ALERT_SENT`. Stretch: if family doesn't respond, alert `trustedNeighbor`.
- Stretch: Telegram inline buttons "sleeping / busy / handled".
- Out: deciding severity (03), UI.

## Touches shared code?
None. Replace `StubEscalator` and change the binding in `di/EscalationModule.kt`. Put your bot token and chat id in your own `local.properties` (gitignored), never in code.

## Steps
- [ ] Create a Telegram bot with @BotFather, get chat id
- [ ] `TelegramAlertSender` in `data/`
- [ ] `TieredEscalator : Escalator` with cooldown
- [ ] Bind in `di/EscalationModule.kt`, delete the stub

## Done when
- [ ] Builds
- [ ] Unit tests with a fake sender: each level, cooldown, snippet hidden when privacy says no
- [ ] Real alert arrives on a phone
