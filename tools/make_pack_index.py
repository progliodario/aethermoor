#!/usr/bin/env python3
"""Write the deterministic ID-to-path index used when loading content packs."""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INDEX_NAME = "document-index.json"
SCHEMA = "../../schemas/document-index.schema.json"


def build_index(pack_dir: Path) -> dict[str, str]:
    """Return every document ID and its pack-relative path, or reject duplicate IDs."""
    documents: dict[str, str] = {}
    for path in sorted(pack_dir.rglob("*.json")):
        relative = path.relative_to(pack_dir)
        if relative.as_posix() in ("pack.json", INDEX_NAME) or "i18n" in relative.parts:
            continue
        try:
            document = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError) as exc:
            raise ValueError(f"{relative}: cannot parse JSON: {exc}") from exc
        if not isinstance(document, dict) or not isinstance(document.get("id"), str):
            continue
        document_id = document["id"]
        if document_id in documents:
            raise ValueError(f"duplicate id {document_id!r}: {relative} and {documents[document_id]}")
        documents[document_id] = relative.as_posix()
    return dict(sorted(documents.items()))


def render(pack_dir: Path) -> str:
    document_index = {
        "$schema": SCHEMA,
        "documents": build_index(pack_dir),
    }
    return json.dumps(document_index, ensure_ascii=False, indent=2) + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="fail if the committed index is stale")
    args = parser.parse_args(argv)
    pack_dir = ROOT / "data" / "base"
    target = pack_dir / INDEX_NAME
    try:
        expected = render(pack_dir)
    except ValueError as exc:
        print(f"FAILED: {exc}")
        return 1
    if args.check:
        if not target.is_file() or target.read_text(encoding="utf-8") != expected:
            print(f"FAILED: {target} is missing or stale; run python tools/make_pack_index.py")
            return 1
        print(f"OK: {target.relative_to(ROOT) if target.is_relative_to(ROOT) else target} is current")
        return 0
    target.write_text(expected, encoding="utf-8", newline="\n")
    print(f"Wrote {target.relative_to(ROOT) if target.is_relative_to(ROOT) else target}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
