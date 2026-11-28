# Phase specs

One spec per phase. Claim, build, and update only your own row and spec.
Shared contracts (interfaces + models) already exist in `core/domain/`, with stub implementations registered in Koin, so every phase can start now and run the app end to end. Never change a contract silently: post in the team chat, then change it in its own small commit.

| # | Phase | Owner | Log handle | Status |
|---|---|---|---|---|
| 01 | Project setup, shared contracts, deps | Atul Kumar Singh | `atul-ks` | done |
| 02 | Voice conversation (STT, TTS, LLM companion) | Charanjeet Singh | `charanjeet` | doing |
| 03 | Safety classifier + mood | Rudra Sharma | `rudra` | done |
| 04 | Escalation engine (Telegram alerts, no-response flow) | Chirag | `chirag` | todo |
| 05 | Family dashboard | Atul Raj Gautam | `atul-rg` | doing |
| 06 | Privacy, profile, storage (Room + DataStore), demo integration | Atul Kumar Singh | `atul-ks` | todo |

Status: `todo` · `doing` · `done`. Log file: `specs/logs/YYYY-MM-DD-<log handle>.md`.

## Who talks to whom (all through `core/domain` interfaces, resolved by Koin)

```
Conversation (02) ──classify(text)──▶ SafetyClassifier (03)
      │                                   
      ├──save(event)──▶ ConversationEventRepository (06) ──observeEvents──▶ Dashboard (05)
      │                                                                        ▲
      └──onEvent / onNoResponse──▶ Escalator (04) ──observeProfile──▶ ElderProfileRepository (06)
                                                                         │
                                                         Privacy screen (06) edits it
```

| Contract (`core/domain/...`) | Implemented by | Used by | Stub until then |
|---|---|---|---|
| `safety/SafetyClassifier` | 03 Rudra | 02 | `StubSafetyClassifier` (always LOW) |
| `escalation/Escalator` | 04 Chirag | 02 | `StubEscalator` (logs only) |
| `event/ConversationEventRepository` | 06 Atul KS | 02, 05 | `InMemoryConversationEventRepository` |
| `profile/ElderProfileRepository` | 06 Atul KS | 04, 05, 06 | `InMemoryElderProfileRepository` (Kamla Devi demo) |
| Shared `HttpClient` (`core/data/network`) | 01 | 02, 04 | real |

## Merge order for the demo
03 and 06 are small and unblock real data, so merge them first; 02 and 04 next; 05 last since it only reads.
