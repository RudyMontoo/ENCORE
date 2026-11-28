# CLAUDE.md — Saathi Care App

Native Android (Kotlin, Jetpack Compose + Material 3) hackathon app. Read this first, every session.

Saathi Care: a privacy-first Hindi/Hinglish voice companion for elderly people living alone, with a safety classifier, tiered escalation to family, and a family wellbeing dashboard.

## Where things live

| What | Where |
|---|---|
| Project documentation (problem, MVP scope) | `../research/saathi_care_project_documentation.pdf` |
| Skills (read the matching `SKILL.md` before touching that concern) | `.claude/skills/` |
| Phase specs + who owns what (read before starting work) | `specs/office/` |
| Session logs (one file per person per day) | `specs/logs/` |

## Code layout (single `:app` module, one package per feature)

```
com.example.saathi/
├── SaathiApp.kt              Koin startKoin, every feature module already registered
├── MainActivity.kt
├── navigation/SaathiNavHost.kt   all feature graphs wired here
├── core/
│   ├── domain/               Result, Error, DataError, shared models + contracts (SafetyClassifier, Escalator, repositories)
│   ├── data/                 shared HttpClient, event repository, coreModule
│   ├── presentation/         UiText, ObserveAsEvents
│   └── designsystem/         theme/, components/ (shared composables)
└── feature/<name>/           conversation, safety, escalation, dashboard, privacy
    ├── domain/               models, repository interfaces, feature errors
    ├── data/                 repository impls, DTOs, mappers
    ├── presentation/         <Name>Navigation.kt (route + graph), Screen, ViewModel, State/Action/Event
    └── di/<Name>Module.kt    register this feature's classes here, not in SaathiApp
```

Features never import each other. Cross-feature navigation goes through lambdas wired in `SaathiNavHost`; shared models go in `core/domain`. One module instead of the skills' multi-module layout, so the build stays simple for a hackathon.

## Team workflow (5 people, parallel AI sessions)

Team and log handles: Charanjeet Singh `charanjeet`, Atul Kumar Singh `atul-ks`, Rudra Sharma `rudra`, Chirag `chirag`, Atul Raj Gautam `atul-rg`. Two Atuls: always use the handle.

Git: one branch per person, `feat/<handle>-<phase>` (e.g. `feat/rudra-safety`). Pull `main` and rebase before pushing; open a PR into `main`. Atul Kumar Singh merges and keeps `main` green.

Secrets go in your own `.env` at the repo root (copy `.env.example`; gitignored), read through `BuildConfig`: `LLM_API_KEY` (Sarvam), `OPENAI_API_KEY`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`. Keys in `local.properties` still work as a fallback.

Contracts in `core/domain` connect the phases. Implement them in your feature and change the binding in your own `di/` module. Never change a contract's signature without telling the team first.

1. Ask who you are working for if the name is not known; logs and ownership use it.
2. Work only on a phase in `specs/office/README.md` that this person owns. If its spec file does not exist, write it from `_TEMPLATE.md` first.
3. Stay inside the feature's own package (`com.example.saathi.<feature>`). Shared files (navigation graph, Koin modules in `:app`, theme, `core/`, `libs.versions.toml`) change in small separate commits, and the spec lists them.
4. Before starting, read today's files in `specs/logs/` to see what others changed.
5. At end of session, append to `specs/logs/YYYY-MM-DD-<name>.md` and update this person's row in `specs/office/README.md`.

## Rules

1. Before coding on a concern, read its `SKILL.md` in `.claude/skills/`.
2. Follow the skills' architecture (feature-driven Clean Architecture, MVI, Koin, type-safe navigation). List any deviation and get approval first.
3. No commit should be co-authored with Claude.
4. Never store raw audio or full transcripts by default; privacy is a product requirement.

## Comment Style (STRICT — never violate)

- Short inline comments only. One sentence max.
- Place the comment on the same line as the code, or on the line directly above it.
- No KDoc (`/** */`) blocks unless the function is a public API consumed by other teams.
- No decorative separators (no `// ─────────`, no `// ====`, no `// ----`).
- No block-header comments explaining "WHY THIS FILE EXISTS".
- No multi-line paragraph comments.
- Good: `// popUpTo removes Splash so Back never returns here.`
- Bad: A 10-line block explaining the entire philosophy of navigation.

## UI Requirements

- Always write `@Preview` for all components, screens, and UI elements.
- Include previews for all possible states (e.g., loading, success, error, different selections).
- Elder-first UI: large text and touch targets, high contrast, Hindi/Hinglish strings in `strings.xml`.
