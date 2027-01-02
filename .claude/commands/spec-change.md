---
description: Carry a gameplay-rule or data-format change through spec, reference, vectors and both clients without approval gates
argument-hint: <what to change>
---

Change request: $ARGUMENTS

The implementer owns all ordinary design decisions. Do not stop to ask for a missing design choice: inspect adjacent specs and implementations, choose a consistent deterministic rule, document the rationale, and proceed.

1. Read the relevant `docs/spec/` file, matching schema, reference code, generated vectors, and both client implementations.
2. List the files to touch and state the implementation plan briefly.
3. Update the normative spec first: inputs, refusals, integer math, rounding, draw order, state persistence and migration rules.
4. Update `tools/reference/` and the relevant `tools/conformance_*.py` scenario(s); regenerate vectors using `tools/gen_conformance.py`. Never hand-edit generated vectors.
5. Update schemas and source data/generators, plus Italian and English texts; run data validation and regenerate catalog/facts/reports.
6. Implement equivalent behavior in desktop C++ and Android Kotlin and update each client's conformance harness. If genuine technical constraints prevent immediate parity, create a tracked `parity-debt` issue and a feature gate autonomously.
7. If saves change, update save version/migration and frozen fixtures in the same batch.
8. Run targeted local tests and the CI matrix required by the changed layers. Verify exact-SHA runs and inspect failures.
9. Update the changelog, roadmap, programme, relevant issue and canonical status checkpoint. Commit directly to `main` with a Conventional Commit and DCO sign-off.
