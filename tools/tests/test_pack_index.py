"""The generated pack index must be deterministic and cover the same IDs as the data."""
from __future__ import annotations

import json
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[2]
PACK = ROOT / "data" / "base"
sys.path.insert(0, str(ROOT / "tools"))

from make_pack_index import build_index  # noqa: E402


def test_base_pack_index_matches_every_document_id():
    index = json.loads((PACK / "document-index.json").read_text(encoding="utf-8"))
    assert index["documents"] == build_index(PACK)
    assert len(index["documents"]) > 1000
    assert all(not path.startswith("i18n/") for path in index["documents"].values())


def test_duplicate_ids_cannot_be_indexed(tmp_path: Path):
    (tmp_path / "first.json").write_text('{"id":"base:item/example"}\n', encoding="utf-8", newline="\n")
    (tmp_path / "second.json").write_text('{"id":"base:item/example"}\n', encoding="utf-8", newline="\n")
    with pytest.raises(ValueError, match="duplicate id"):
        build_index(tmp_path)
