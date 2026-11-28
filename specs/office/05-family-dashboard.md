# 05 — Family dashboard

- **Owner:** Atul Raj Gautam
- **Status:** todo
- **Package:** `com.example.saathi.feature.dashboard`

## Goal
A family member opens one screen and understands how the elder is doing this week, without reading private conversations.

## Scope
- In: read `ConversationEventRepository.observeEvents(elderId)` + `ElderProfileRepository.observeProfile()`; compute everything in the ViewModel.
- In: cards: today's check-in (done/missed), mood trend (from `safety.mood`), talk count, concerns mentioned (count by `safety.signals`), missed-medication mentions, recent alerts (events with `actionTaken` ≠ NONE: level, reason, time), weekly insight line ("Knee pain mentioned 4 times this week"), privacy status.
- In: respect privacy: hide mood card if `!allowMoodTrends`, hide concerns if `!allowHealthConcernSummary`, never show full transcripts; snippets only on alert rows and only if `allowTranscriptSnippets`.
- In: a debug "Load demo week" button that saves ~15 fake events through the repository, so the dashboard looks real before 02 is done.
- Out: editing settings (06).

## Touches shared code?
None. Use `InMemoryElderProfileRepository.DEMO_ELDER_ID`.

## Steps
- [ ] MVI: `DashboardState/Action`, `DashboardViewModel`, `DashboardRoot` + `DashboardScreen` (keep `onBack`)
- [ ] Card composables in `presentation/components/`
- [ ] Demo data seeder
- [ ] Register ViewModel in `di/DashboardModule.kt`

## Done when
- [ ] Builds
- [ ] Previews: empty, normal week, week with a HIGH alert, privacy-restricted
- [ ] ViewModel tests for the aggregation
