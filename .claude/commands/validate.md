---
description: Validate Aethermoor data, schemas, localization, reference behavior and generated documents
---

Run the project validation and report exact results:

1. `python tools/validate_data.py`
2. `python -m ruff check tools`
3. `python -m pytest -q tools/tests`
4. `python tools/gen_conformance.py --check`
5. `python tools/make_save_fixtures.py --check`
6. `python tools/make_parity.py --check`
7. `python tools/make_suites_map.py --check`
8. `python tools/check_translations.py --check`
9. `python tools/licenses.py --check`
10. `python tools/make_facts.py --check`

Use the available project Python environment where possible. If a command cannot run in the current environment, say so and rely on the matching CI job rather than claiming success. When a check fails, inspect the exact output, fix the cause autonomously, and rerun the affected checks. Never ask the owner to decide an ordinary technical fix. Never hand-edit generated files; update their source and regenerate them.
