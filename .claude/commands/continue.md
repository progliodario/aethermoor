---
description: Resume Aethermoor from its canonical status checkpoint and continue autonomously on main
---

Follow `docs/plan/08-stato-e-continuazione.md` and `docs/guides/continue-the-work.md`.

1. **Reconcile live state first.** Fetch the current `main` HEAD, recent commits, branch list, working tree (when available), open issues, open PRs, releases/tags and recent Actions runs. The status checkpoint is dated evidence, not a live cache. Verify the SHA of every workflow before treating it as validation.
2. **Read the project context.** Read `CLAUDE.md`, the status checkpoint, section 0 of `docs/plan/07-programma-operativo.md`, section 8 of `docs/plan/06-roadmap-rischi-backlog.md`, and the relevant specs and code map.
3. **Choose autonomously.** Start from the next actionable priorities in roadmap section 8.4 and the status checkpoint. Every technical, architectural, creative, gameplay, content, UX, prioritization, governance and release decision is delegated to the implementer. Do not wait for approval or ask the owner to choose. Hardware, credentials, provider access and permissions are execution constraints only; continue all independent work.
4. **Work directly on `main`.** Do not create branches or ordinary PRs. Do not use `tools/ship.py`. If a Dependabot PR exists, do not treat it as the project's work branch and do not merge it without checking the pinned toolchain.
5. **Plan and implement a meaningful batch.** Briefly state the affected files, then implement related work together. Keep spec/reference/vectors/desktop/Android/data/i18n in parity for rule changes. Never edit generated artifacts by hand.
6. **Validate honestly.** Run available local checks and trigger the relevant CI. For Kotlin baseline work, inspect `detekt-unfiltered.txt` from the exact Android run before removing any fingerprint. A CI pass proves only what its jobs actually run; it does not prove physical-device FPS, GUI rendering, sound quality or playability.
7. **Commit with Conventional Commits and DCO**, directly to `main`, then wait for the applicable exact-SHA workflow runs and fix failures with direct follow-up commits.
8. **Synchronize the handoff.** Update `CHANGELOG.md`, the operating programme, roadmap, issue state and `docs/plan/08-stato-e-continuazione.md`. Record exact SHAs and workflow run IDs; distinguish verified code from documentation-only descendants and external hardware gaps.
