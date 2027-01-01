"""The reference synthesizer (spec 14) and the sound effects of the base pack."""
from __future__ import annotations

import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

import make_sfx  # noqa: E402
from reference import audio  # noqa: E402

SFX = Path(__file__).resolve().parent.parent.parent / "data" / "base" / "audio" / "sfx"


def test_creature_sound_families_match_enemy_data_events_and_assets():
    enemies = SFX.parents[1] / "enemies"
    families = {
        json.loads(path.read_text(encoding="utf-8")).get("sound", "")
        for path in enemies.glob("*.json")
    } - {""}
    assert families == set(make_sfx.CREATURES)

    table = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))
    events = table["events"]
    aggro_signatures = []
    for family in families:
        signatures = []
        for kind in ("aggro", "attack", "hit", "die"):
            name = f"{family}_{kind}"
            path = SFX / f"{name}.json"
            assert path.is_file(), name
            assert events[f"enemy.{family}.{kind}"]["sounds"] == [name]
            recipe = json.loads(path.read_text(encoding="utf-8"))
            signatures.append(json.dumps(recipe["layers"], sort_keys=True))
        assert len(set(signatures)) == 4, f"{family} reuses a gesture"
        aggro_signatures.append(signatures[0])
    assert len(set(aggro_signatures)) == len(families), "two creature families share an aggro profile"


def test_event_table_references_valid_renderable_sounds_and_bounded_mix_controls():
    table = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))
    events = table["events"]
    assert events
    for name, event in events.items():
        assert event["sounds"], name
        assert 0 <= event["volume_pm"] <= 1000, name
        assert 0 <= event.get("cooldown", 0) <= 3600, name
        for sound in event["sounds"]:
            path = SFX / f"{sound}.json"
            assert path.is_file(), f"{name} references missing {sound}"
            recipe = json.loads(path.read_text(encoding="utf-8"))
            assert recipe["id"] == f"base:audio/sfx/{sound}", sound
            assert audio.render(recipe), sound


def test_regional_ambience_remains_disabled():
    table = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))
    assert table["ambience"]["regions"]
    assert all(not entries for entries in table["ambience"]["regions"].values())


def test_dense_event_cues_have_coalescing_cooldowns():
    events = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))["events"]
    for event in ("crit", "weak", "pickup", "coin", "swing", "power", "dodge", "player.hurt",
                  "player.parry", "craft", "heartbeat", "step.grass", "step.dirt", "step.sand",
                  "step.snow", "step.stone", "step.wood", "step.water", "step.moss", "step.ash",
                  "gather.plant", "gather.wood", "gather.stone", "gather.water"):
        assert events[event]["cooldown"] > 0
    assert events["crit"]["volume_pm"] <= 800
    assert events["weak"]["volume_pm"] <= 700
    assert events["thunder"]["volume_pm"] <= 700
    assert events["stone.wake"]["volume_pm"] <= 800
    assert events["rain.start"]["cooldown"] >= 20
    assert events["rain.stop"]["cooldown"] >= 20

    for family in make_sfx.CREATURES:
        for kind, cooldown in (("aggro", 20), ("attack", 4), ("hit", 4), ("die", 8)):
            entry = events[f"enemy.{family}.{kind}"]
            assert entry["cooldown"] >= cooldown
            assert entry["volume_pm"] <= 800


def test_sixteen_simultaneous_enemy_hits_have_headroom_at_max_user_volumes():
    events = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))["events"]
    rendered = []
    for family in sorted(make_sfx.CREATURES):
        recipe = json.loads((SFX / f"{family}_hit.json").read_text(encoding="utf-8"))
        samples = audio.render(recipe)
        gain = events[f"enemy.{family}.hit"]["volume_pm"] / 1000
        rendered.append((samples, gain))

    # Desktop allows 16 effect voices. Try every 16-of-17 combination at sample zero,
    # with all user volume buses at 100%; this is stricter than the factory mix.
    for omitted in range(len(rendered)):
        voices = [voice for i, voice in enumerate(rendered) if i != omitted]
        length = max(len(samples) for samples, _ in voices)
        mix = [0.0] * length
        for samples, gain in voices:
            for i, sample in enumerate(samples):
                mix[i] += sample * gain
        assert max(abs(sample) for sample in mix) < 32767, omitted


def test_worst_case_sfx_event_mix_has_headroom_before_output_clamp():
    table = json.loads((SFX.parent / "events.json").read_text(encoding="utf-8"))
    voices = {}
    for event, entry in table["events"].items():
        for sound in entry["sounds"]:
            recipe = json.loads((SFX / f"{sound}.json").read_text(encoding="utf-8"))
            samples = audio.render(recipe)
            gain = entry["volume_pm"] / 1000
            key = (event, sound)
            voices[key] = (samples, gain)

    # A deliberately conservative simultaneous onset: choose the 16 loudest distinct
    # event/recipe voices at their authored event gains, then sum without the output clamp.
    ranked = sorted(voices.values(), key=lambda voice: max(abs(s) for s in voice[0]) * voice[1], reverse=True)
    selected = ranked[:16]
    length = max(len(samples) for samples, _ in selected)
    peak = 0.0
    for i in range(length):
        peak = max(peak, abs(sum(samples[i] * gain if i < len(samples) else 0
                                 for samples, gain in selected)))
    assert peak < 32767, f"worst-case 16-voice authored event mix reaches {peak:.0f}"


def test_length_and_range():
    recipe = {"id": "t:audio/sfx/x", "duration_ms": 100, "volume_pm": 1000,
              "layers": [{"wave": "sine", "freq_start": 440, "freq_end": 440, "volume_pm": 1000, "attack_ms": 0, "decay_ms": 100}]}
    samples = audio.render(recipe)
    assert len(samples) == 2205
    assert max(samples) <= 32767 and min(samples) >= -32767
    assert samples[0] == 0


def test_every_pack_sound_renders_audible_and_unclipped():
    files = sorted(SFX.glob("*.json"))
    assert files
    for path in files:
        samples = audio.render(json.loads(path.read_text(encoding="utf-8")))
        peak = max(abs(s) for s in samples)
        recipe = json.loads(path.read_text(encoding="utf-8"))
        # Quiet ambience and interface cues are intentionally quieter than combat. Assert that
        # every clip is non-silent relative to its authored master gain and has no hard clipping.
        assert max(256, recipe["volume_pm"] * 2) <= peak < 32767, path.name


def test_noise_is_deterministic():
    recipe = {"id": "t:audio/sfx/n", "duration_ms": 30, "volume_pm": 1000,
              "layers": [{"wave": "noise", "freq_start": 2000, "freq_end": 2000, "volume_pm": 1000, "attack_ms": 0, "decay_ms": 30,
                          "highpass_hz": 250, "lowpass_hz": 2600}]}
    assert audio.render(recipe) == audio.render(recipe)


def test_filters_reduce_out_of_band_energy():
    source = {"id": "t:audio/sfx/filter", "duration_ms": 100, "volume_pm": 1000,
              "layers": [{"wave": "noise", "freq_start": 4800, "freq_end": 4800, "volume_pm": 1000, "attack_ms": 0, "decay_ms": 100}]}
    unfiltered = audio.render(source)
    filtered = audio.render({**source, "layers": [{**source["layers"][0], "lowpass_hz": 700}]})
    assert sum(abs(s) for s in filtered) < sum(abs(s) for s in unfiltered)
