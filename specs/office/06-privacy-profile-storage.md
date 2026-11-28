# 06 — Privacy, profile, storage, demo integration

- **Owner:** Atul Kumar Singh
- **Status:** todo
- **Package:** `com.example.saathi.feature.privacy` + `com.example.saathi.core.data`

## Goal
Data survives app restart, the elder controls what family sees, and the full demo flow works on one phone.

## Scope
- In: Room database in `core/data/database/` (`ConversationEventEntity`, DAO, mapper); `RoomConversationEventRepository` replaces the in-memory one in `core/data/di/CoreModule.kt`.
- In: DataStore-backed `ElderProfileRepository` replacing `InMemoryElderProfileRepository` (keep Kamla Devi as default).
- In: privacy screen: big switches for mood trends, health summary, transcript snippets; raw audio shown as always off; AI-companion disclosure text; edit emergency contacts.
- In: integration owner: review merges into `main`, keep the build green, write `docs/demo_script.md`.
- Out: dashboard UI (05).

## Touches shared code?
Yes: `core/data/` (database, `CoreModule.kt`). Nobody else edits these.

## Steps
- [ ] Room DB + repository, swap binding
- [ ] DataStore profile repository, swap binding
- [ ] Privacy MVI screen
- [ ] Demo script

## Done when
- [ ] Builds
- [ ] Events and settings survive app restart
- [ ] Previews for every privacy screen state
