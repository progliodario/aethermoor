---
description: Compare desktop and Android feature support and report parity debt using generated evidence
---

1. Run `python tools/make_parity.py --check`; do not hand-edit `docs/design/parity.md`.
2. Read `supported_features` from `project.json` and the feature declarations in desktop and Android. Feature gating may be unused; report that accurately rather than infer parity solely from empty feature lists.
3. Compare the normative specs, generated conformance suites, and actual test harnesses for both clients.
4. Identify every capability that differs, and inspect current GitHub issues for an existing `parity-debt` item. Do not open duplicates.
5. If a gap is real, decide and implement the best parity fix autonomously. If it cannot be completed safely in the same batch, create/update a specific `parity-debt` issue and apply an appropriate feature gate.
6. Report a table with feature, desktop evidence, Android evidence, conformance coverage, issue and next action. State any evidence that could not be collected.
