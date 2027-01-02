# AGENTS.md

Instructions for AI coding assistants working in this repository.

The rules of work are in **[CLAUDE.md](CLAUDE.md)** and apply to every assistant. Read it whole before changing anything. The canonical live handoff is **[docs/plan/08-stato-e-continuazione.md](docs/plan/08-stato-e-continuazione.md)**; reconcile its recorded commit and workflow references against GitHub before each session.

## Working contract

- **Full autonomy:** all ordinary technical, architectural, creative, gameplay, narrative, content, UX, prioritization, governance and release decisions are delegated to the implementer. Do not ask the owner to choose, approve or confirm routine work. Choose, implement, verify and document.
- **Direct main:** work on `main`; no feature branches or ordinary PRs. Do not use `tools/ship.py`. Commit with Conventional Commits and DCO sign-off. Dependabot-generated PRs are separate maintenance proposals, not the project's workstream.
- **Spec-first parity:** a shared gameplay rule travels through `docs/spec/`, Python reference and scenarios, generated conformance vectors, desktop C++, Android Kotlin, source data and both languages' i18n.
- **Data-driven:** content lives in `data/base/`; visible strings use i18n keys in Italian and English.
- **Generated files:** never hand-edit vectors, catalog, facts, parity/suite reports or other generated outputs. Update their source and run the generator/check.
- **Determinism:** world generation and gameplay math follow the integer/fixed-point/RNG rules in the specs. Preserve stable IDs and save migrations.
- **Product invariants:** single-player/offline, no telemetry or network; combat remains deliberately easy and spectacular; music and regional ambience stay disabled by default.
- **Honest verification:** distinguish exact-SHA CI, headless tests, emulator lifecycle tests, physical-device performance, GUI rendering and audio listening. Never claim a test or hardware proof that was not actually obtained.
- **Execution constraints:** missing physical hardware, provider access, secrets or permissions may block only that operation. Prepare what is possible and continue all independent work.

## Start here

1. [Current status and continuation](docs/plan/08-stato-e-continuazione.md)
2. [Working rules](CLAUDE.md)
3. [Continuation handbook](docs/guides/continue-the-work.md)
4. [Operating programme](docs/plan/07-programma-operativo.md) and [roadmap](docs/plan/06-roadmap-rischi-backlog.md)
5. [Architecture](docs/dev/architecture.md), then the relevant normative spec

See the [documentation index](docs/index.md) and [tools guide](tools/README.md) for all other references.
