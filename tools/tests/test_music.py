"""The composed music of the base pack (spec 14)."""
from __future__ import annotations

import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

import compose  # noqa: E402
from reference import music  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
PACK = ROOT / "data" / "base"
AUDIO = PACK / "audio"
ALLOWED_MUSIC_WAVES = {"sine", "triangle"}


def _assert_warm_palette(piece: dict, source: str) -> None:
    for track in piece["tracks"]:
        wave = track["patch"]["wave"]
        assert wave in ALLOWED_MUSIC_WAVES, (source, track["name"], wave)


def test_every_piece_has_sixteen_step_bars_known_notes_and_warm_instruments():
    files = sorted((AUDIO / "music").glob("*.json"))
    assert len(files) == 33
    for path in files:
        piece = json.loads(path.read_text(encoding="utf-8"))
        _assert_warm_palette(piece, path.name)
        layers = {t["layer"] for t in piece["tracks"]}
        assert "base" in layers, path.name
        for track in piece["tracks"]:
            assert len(track["bars"]) in (1, piece["bars"]), (path.name, track["name"])
            for bar in track["bars"]:
                tokens = bar.split()
                assert len(tokens) == 16, (path.name, track["name"], bar)
                for token in tokens:
                    if token not in (".", "-"):
                        for note in token.split("+"):
                            assert 20 < music.note_frequency(note) < 12000, (path.name, note)


def test_music_rules_and_every_destination_are_present_in_the_pack_index():
    rules_path = AUDIO / "music_rules.json"
    assert rules_path.is_file(), "the base music catalog must ship selection rules"
    rules = json.loads(rules_path.read_text(encoding="utf-8"))
    index = json.loads((PACK / "document-index.json").read_text(encoding="utf-8"))["documents"]
    wanted = {rules["title"], rules["dead"]}
    wanted |= {q["piece"] for q in rules["quests"]}
    for table in (rules["places"], rules["regions"]):
        for choice in table.values():
            wanted |= set(choice.values())
    for piece in wanted:
        assert f"base:audio/music/{piece}" in index, piece
        assert (AUDIO / "music" / f"{piece}.json").is_file(), piece
    for quest in rules["quests"]:
        assert quest["quest"] in index, quest["quest"]
    assert set(rules["regions"]) == {
        "verdalis", "whisperwood", "ironspine", "sunscar",
        "frostveil", "tidehaven", "ashen_wastes", "lumeria",
    }


def test_composer_is_deterministic_and_uses_the_warm_palette():
    for piece_id, settings in compose.PIECES.items():
        one = compose.compose(piece_id, **settings)
        two = compose.compose(piece_id, **settings)
        assert one == two, piece_id
        _assert_warm_palette(one, f"composer:{piece_id}")
