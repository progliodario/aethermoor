#!/usr/bin/env python3
"""Writes the sound effects of the base pack (data/base/audio/sfx/*.json) and the table that says when each plays
(data/base/audio/events.json). Spec 14. Run it after changing a recipe here.

A sound is a few layers (a wave, a glide in pitch, an envelope); the families below build many sounds from a few ideas: one
footstep per ground, four voices per creature, a set of interface sounds, the ambience of each region...
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "data" / "base" / "audio"

Sound = tuple[int, int, list[dict], bool]  # duration_ms, master volume, layers, loop
SOUNDS: dict[str, Sound] = {}


def L(
    wave: str, f0: int, f1: int, vol: int, attack: int, decay: int,
    duty: int | None = None, am: tuple[int, int] | None = None,
    highpass: int | None = None, lowpass: int | None = None,
) -> dict:
    out = {"wave": wave, "freq_start": max(20, min(10000, f0)), "freq_end": max(20, min(10000, f1)),
           "volume_pm": vol, "attack_ms": attack, "decay_ms": max(1, decay)}
    if duty is not None:
        out["duty_pm"] = duty
    if am is not None:
        out["am_dhz"], out["am_depth_pm"] = am
    if highpass is not None:
        out["highpass_hz"] = highpass
    if lowpass is not None:
        out["lowpass_hz"] = lowpass
    return out


def add(name: str, duration: int, volume: int, layers: list[dict], loop: bool = False) -> None:
    assert name not in SOUNDS, name
    SOUNDS[name] = (duration, volume, layers, loop)


def shift(layers: list[dict], pct: int) -> list[dict]:
    """The same layers a few percent higher or lower in pitch: a variant."""
    out = []
    for layer in layers:
        copy = dict(layer)
        copy["freq_start"] = max(20, min(10000, layer["freq_start"] * (100 + pct) // 100))
        copy["freq_end"] = max(20, min(10000, layer["freq_end"] * (100 + pct) // 100))
        out.append(copy)
    return out


def variants(name: str, duration: int, volume: int, layers: list[dict], count: int = 3) -> None:
    for i, pct in enumerate((0, 9, -8, 14, -13)[:count]):
        add(f"{name}_{'abcde'[i]}", duration, volume, shift(layers, pct))


# ------------------------------------------------------------------------------------------------ the player
# The player sounds are restrained and tactile: air, a soft body resonance and a short decay.
add("swing_a", 132, 350, [
    L("noise", 3400, 820, 420, 0, 105, highpass=400, lowpass=3600),
    L("triangle", 320, 140, 130, 0, 120, lowpass=850),
])
add("swing_b", 150, 360, [
    L("noise", 2200, 420, 360, 0, 125, highpass=180, lowpass=2600),
    L("sine", 180, 90, 180, 0, 135, lowpass=420),
])
add("swing_c", 165, 350, [
    L("noise", 4200, 1200, 360, 0, 145, highpass=500, lowpass=4400),
    L("triangle", 440, 180, 130, 0, 150, lowpass=1100),
])
add("power", 460, 390, [
    L("sine", 55, 28, 540, 3, 420, lowpass=150),
    L("noise", 950, 75, 180, 2, 400, highpass=45, lowpass=700),
    L("triangle", 150, 48, 130, 0, 350, lowpass=500),
])
add("dodge", 185, 360, [
    L("noise", 3500, 650, 420, 3, 155, highpass=420, lowpass=3600),
    L("sine", 210, 360, 160, 8, 160, lowpass=780),
])
add("hurt_a", 230, 310, [
    L("sine", 112, 55, 360, 0, 215, lowpass=420),
    L("noise", 480, 110, 140, 0, 160, lowpass=620),
])
add("hurt_b", 245, 305, [
    L("noise", 1200, 250, 220, 0, 205, highpass=65, lowpass=1300),
    L("triangle", 138, 62, 140, 0, 225, lowpass=420),
])
add("hurt_c", 250, 300, [
    L("sine", 96, 42, 340, 0, 90, lowpass=360),
    L("sine", 86, 36, 260, 100, 140, lowpass=300),
    L("noise", 420, 70, 70, 0, 175, lowpass=520),
])
add("parry", 250, 360, [
    L("noise", 3200, 450, 230, 0, 110, highpass=450, lowpass=3400),
    L("sine", 520, 330, 210, 0, 220, lowpass=950),
    L("triangle", 780, 520, 80, 10, 200, lowpass=1600),
])
add("gather_plant", 200, 320, [
    L("noise", 2100, 700, 230, 0, 175, highpass=120, lowpass=2300),
    L("triangle", 280, 210, 100, 0, 160, lowpass=700),
])
add("gather_wood", 230, 330, [
    L("triangle", 145, 85, 280, 0, 190, lowpass=420),
    L("noise", 1000, 240, 120, 0, 150, highpass=90, lowpass=1300),
    L("sine", 240, 180, 70, 0, 190, lowpass=600),
])
add("gather_water", 260, 310, [
    L("noise", 1800, 400, 180, 0, 220, highpass=100, lowpass=2000),
    L("sine", 440, 220, 140, 0, 230, lowpass=850),
    L("noise", 900, 250, 70, 50, 180, lowpass=1100),
])
add("gather_stone", 190, 340, [
    L("sine", 110, 55, 320, 0, 165, lowpass=320),
    L("noise", 1600, 220, 160, 0, 130, highpass=100, lowpass=1800),
    L("triangle", 300, 180, 70, 0, 160, lowpass=650),
])
add("craft", 360, 280, [
    L("noise", 1600, 450, 150, 0, 150, highpass=150, lowpass=1800),
    L("sine", 220, 330, 150, 40, 280, lowpass=750),
    L("sine", 330, 440, 100, 150, 190, lowpass=1050),
])
add("death", 900, 360, [
    L("sine", 146, 34, 480, 0, 860, lowpass=420),
    L("triangle", 73, 26, 160, 0, 840, lowpass=220),
    L("noise", 420, 55, 90, 0, 720, highpass=30, lowpass=480),
])
add("crit", 240, 370, [
    L("noise", 2400, 600, 210, 0, 140, highpass=240, lowpass=2500),
    L("triangle", 620, 370, 220, 0, 210, lowpass=1500),
    L("sine", 390, 510, 90, 8, 180, lowpass=1000),
])
add("weak", 250, 260, [
    L("sine", 280, 210, 180, 0, 230, lowpass=700),
    L("triangle", 140, 90, 80, 0, 210, lowpass=400),
])
add("level_up", 660, 300, [
    L("sine", 196, 196, 180, 0, 210, lowpass=650),
    L("sine", 262, 262, 160, 130, 250, lowpass=800),
    L("sine", 330, 330, 130, 270, 260, lowpass=950),
    L("sine", 392, 392, 100, 410, 230, lowpass=1100),
])
add("heartbeat", 480, 420, [
    L("sine", 58, 46, 620, 0, 115, lowpass=180),
    L("sine", 52, 40, 440, 215, 125, lowpass=160),
])
add("death_save", 720, 290, [
    L("sine", 220, 220, 170, 0, 640, lowpass=700),
    L("sine", 262, 262, 145, 120, 560, lowpass=850),
    L("sine", 330, 330, 110, 260, 430, lowpass=1050),
])
# ------------------------------------------------------------------------------------------------ footsteps
STEPS = {
    # Low, short contact plus a restrained material signature; repeated steps stay comfortable.
    "grass": [L("noise", 1500, 360, 390, 4, 76, highpass=110, lowpass=1750), L("noise", 260, 105, 150, 0, 68, lowpass=390)],
    "dirt": [L("noise", 1050, 210, 390, 3, 70, highpass=65, lowpass=1250), L("sine", 78, 54, 170, 0, 68, lowpass=150)],
    "sand": [L("noise", 1850, 620, 340, 10, 104, highpass=180, lowpass=2200), L("noise", 430, 180, 170, 12, 88, highpass=55, lowpass=760)],
    "snow": [L("noise", 2400, 760, 350, 3, 96, highpass=260, lowpass=2850), L("noise", 920, 300, 180, 12, 105, highpass=100, lowpass=1350)],
    "stone": [L("noise", 1850, 420, 310, 0, 50, highpass=280, lowpass=2200), L("sine", 148, 92, 390, 0, 70, lowpass=360)],
    "wood": [L("sine", 172, 102, 410, 0, 78, lowpass=390), L("noise", 1250, 330, 210, 0, 58, highpass=95, lowpass=1500), L("triangle", 275, 205, 110, 0, 82, lowpass=720)],
    "water": [L("noise", 2100, 330, 330, 5, 122, highpass=75, lowpass=2250), L("sine", 520, 245, 170, 0, 115, lowpass=920)],
    "moss": [L("noise", 1250, 260, 330, 5, 92, highpass=85, lowpass=1400), L("sine", 68, 46, 155, 0, 76, lowpass=145)],
    "ash": [L("noise", 1400, 220, 320, 3, 82, highpass=110, lowpass=1550), L("sine", 62, 38, 155, 0, 66, lowpass=145)],
}
for ground, layers in STEPS.items():
    variants(f"step_{ground}", 112, 510, layers)



# ------------------------------------------------------------------------------------------------ creatures
# name -> (aggro, attack, hit, die), each a (duration, volume, layers)
# Each creature family has its own pitch region and formant band: no more shared "one synth preset per monster".
CREATURES: dict[str, list[tuple[int, int, list[dict]]]] = {
    "slime": [
        (390, 390, [L("sine", 150, 205, 430, 12, 330, lowpass=720, am=(42, 230)), L("triangle", 300, 180, 105, 18, 270, lowpass=820)]),
        (220, 420, [L("sine", 260, 115, 390, 0, 180, lowpass=650, am=(55, 180)), L("noise", 720, 210, 85, 8, 120, lowpass=900)]),
        (170, 390, [L("sine", 185, 92, 430, 0, 145, lowpass=480), L("noise", 560, 160, 70, 0, 90, lowpass=700)]),
        (520, 390, [L("sine", 170, 48, 420, 0, 480, lowpass=360, am=(18, 160)), L("triangle", 86, 42, 105, 0, 450, lowpass=210)]),
    ],
    "matron": [
        (620, 360, [L("sine", 175, 220, 320, 80, 460, am=(18, 120), lowpass=680), L("triangle", 350, 440, 120, 80, 420, lowpass=1100), L("noise", 900, 420, 75, 100, 350, highpass=220, lowpass=1200)]),
        (230, 380, [L("noise", 1850, 480, 220, 0, 190, highpass=160, lowpass=2000), L("sine", 280, 145, 260, 0, 210, lowpass=700)]),
        (190, 340, [L("triangle", 220, 125, 310, 0, 165, lowpass=620), L("noise", 950, 220, 80, 0, 110, highpass=100, lowpass=1050)]),
        (880, 350, [L("sine", 175, 55, 360, 0, 830, lowpass=500), L("triangle", 350, 110, 140, 0, 780, lowpass=900), L("noise", 700, 180, 65, 0, 540, highpass=90, lowpass=850)]),
    ],
    "king": [
        (680, 360, [L("sine", 66, 82, 400, 30, 600, am=(10, 140), lowpass=220), L("triangle", 132, 164, 180, 25, 590, lowpass=360), L("noise", 300, 80, 80, 60, 520, lowpass=420)]),
        (280, 380, [L("noise", 700, 140, 250, 0, 250, highpass=45, lowpass=760), L("triangle", 95, 42, 340, 0, 260, lowpass=260)]),
        (190, 360, [L("triangle", 105, 44, 380, 0, 170, lowpass=250), L("sine", 210, 88, 150, 0, 165, lowpass=340), L("noise", 800, 150, 70, 0, 120, lowpass=650)]),
        (1150, 370, [L("sine", 72, 24, 450, 0, 1080, lowpass=160), L("triangle", 144, 48, 180, 0, 1040, lowpass=300), L("noise", 320, 45, 90, 0, 900, lowpass=380)]),
    ],
    "wolf": [
        (410, 390, [L("triangle", 205, 148, 330, 18, 330, lowpass=980, am=(24, 140)), L("noise", 980, 150, 150, 24, 300, highpass=70, lowpass=1150)]),
        (190, 420, [L("noise", 1450, 260, 230, 0, 135, highpass=110, lowpass=1650), L("triangle", 308, 112, 230, 0, 170, lowpass=1100)]),
        (145, 390, [L("triangle", 246, 78, 340, 0, 130, lowpass=780), L("noise", 620, 100, 100, 0, 85, highpass=55, lowpass=720)]),
        (560, 390, [L("sine", 205, 72, 320, 0, 520, lowpass=500), L("triangle", 105, 48, 115, 0, 480, lowpass=260), L("noise", 520, 90, 70, 0, 260, lowpass=620)]),
    ],
    "alpha": [
        (520, 390, [L("triangle", 145, 118, 360, 40, 440, am=(25, 140), lowpass=800), L("noise", 1150, 160, 150, 55, 420, highpass=75, lowpass=1250), L("sine", 290, 236, 120, 45, 430, lowpass=620)]),
        (210, 410, [L("noise", 2100, 450, 230, 0, 175, highpass=130, lowpass=2300), L("triangle", 280, 95, 290, 0, 195, lowpass=920)]),
        (170, 390, [L("triangle", 220, 78, 310, 0, 150, lowpass=720), L("noise", 900, 180, 120, 0, 120, highpass=70, lowpass=980)]),
        (720, 370, [L("sine", 160, 58, 310, 0, 680, lowpass=460), L("triangle", 320, 100, 170, 0, 650, lowpass=850), L("noise", 720, 130, 80, 0, 460, lowpass=700)]),
    ],
    "knight": [
        (550, 340, [L("noise", 1800, 450, 190, 20, 500, highpass=250, lowpass=2500), L("triangle", 190, 160, 140, 15, 480, lowpass=1000), L("sine", 380, 320, 90, 80, 420, lowpass=1200)]),
        (220, 360, [L("noise", 4200, 750, 240, 0, 190, highpass=500, lowpass=4700), L("triangle", 460, 220, 130, 0, 205, lowpass=1400)]),
        (250, 390, [L("sine", 520, 400, 180, 0, 220, lowpass=1500), L("sine", 780, 620, 130, 8, 210, lowpass=2100), L("triangle", 260, 140, 170, 0, 220, lowpass=900), L("noise", 1800, 600, 80, 0, 110, highpass=600, lowpass=2200)]),
        (950, 350, [L("sine", 620, 150, 250, 0, 900, lowpass=1200), L("sine", 930, 220, 160, 0, 850, lowpass=1800), L("noise", 1400, 200, 75, 0, 650, highpass=200, lowpass=1700)]),
    ],
    "bat": [
        (260, 350, [L("sine", 1180, 760, 250, 0, 190, lowpass=1900, am=(48, 110)), L("noise", 2600, 1100, 75, 0, 130, highpass=700, lowpass=3000)]),
        (170, 390, [L("noise", 3200, 1450, 210, 0, 105, highpass=650, lowpass=3600), L("sine", 980, 520, 180, 0, 145, lowpass=1800)]),
        (130, 350, [L("noise", 1900, 820, 180, 0, 95, highpass=420, lowpass=2200), L("sine", 720, 390, 140, 0, 110, lowpass=1200)]),
        (420, 340, [L("sine", 920, 420, 250, 0, 380, lowpass=1450, am=(32, 140)), L("noise", 1700, 620, 65, 0, 300, highpass=280, lowpass=1800)]),
    ],
    "spider": [
        (320, 310, [L("noise", 2600, 900, 180, 0, 260, am=(90, 400), highpass=500, lowpass=3000), L("triangle", 920, 520, 150, 0, 230, lowpass=1400)]),
        (160, 340, [L("noise", 3600, 900, 250, 0, 125, highpass=700, lowpass=3800), L("triangle", 1100, 540, 120, 0, 145, lowpass=1800)]),
        (130, 300, [L("noise", 2400, 700, 220, 0, 95, highpass=450, lowpass=2600), L("triangle", 780, 350, 140, 0, 115, lowpass=1200)]),
        (440, 310, [L("noise", 3100, 350, 210, 0, 410, highpass=300, lowpass=3000), L("sine", 420, 90, 80, 0, 380, lowpass=500)]),
    ],
    "scorpion": [
        (420, 310, [L("noise", 2600, 800, 220, 0, 340, am=(140, 500), highpass=450, lowpass=2900), L("triangle", 380, 170, 120, 0, 300, lowpass=700)]),
        (180, 360, [L("noise", 4300, 350, 260, 0, 145, highpass=600, lowpass=4600), L("triangle", 480, 95, 170, 0, 165, lowpass=1200)]),
        (145, 330, [L("triangle", 190, 70, 260, 0, 125, lowpass=600), L("noise", 1500, 300, 110, 0, 105, highpass=200, lowpass=1600)]),
        (510, 310, [L("noise", 2800, 250, 180, 0, 470, highpass=300, lowpass=3000), L("sine", 200, 48, 180, 0, 480, lowpass=400)]),
    ],
    "crab": [
        (410, 320, [L("sine", 190, 270, 260, 0, 370, am=(15, 150), lowpass=650), L("noise", 880, 260, 110, 0, 320, highpass=50, lowpass=1100)]),
        (170, 350, [L("triangle", 520, 270, 240, 0, 145, lowpass=1000), L("noise", 2300, 500, 180, 0, 120, highpass=120, lowpass=2400)]),
        (150, 330, [L("sine", 240, 120, 230, 0, 130, lowpass=520), L("noise", 1700, 320, 120, 0, 110, highpass=180, lowpass=2000)]),
        (560, 320, [L("sine", 240, 55, 300, 0, 530, lowpass=430), L("noise", 1100, 100, 100, 0, 480, highpass=50, lowpass=1200)]),
    ],
    "owl": [
        (720, 330, [L("sine", 440, 392, 260, 0, 680, lowpass=780, am=(18, 90)), L("triangle", 220, 196, 70, 0, 620, lowpass=390)]),
        (210, 350, [L("noise", 1250, 460, 90, 0, 145, highpass=150, lowpass=1400), L("sine", 520, 330, 210, 0, 180, lowpass=820)]),
        (160, 320, [L("sine", 310, 245, 220, 0, 130, lowpass=600), L("noise", 850, 330, 65, 0, 100, lowpass=900)]),
        (650, 310, [L("sine", 392, 294, 250, 0, 620, lowpass=620), L("triangle", 196, 147, 65, 0, 570, lowpass=300)]),
    ],
    "myconid": [
        (560, 330, [L("noise", 1450, 280, 180, 40, 490, highpass=70, lowpass=1500), L("sine", 155, 195, 220, 25, 500, am=(20, 200), lowpass=520)]),
        (220, 340, [L("noise", 2200, 420, 190, 0, 190, highpass=150, lowpass=2400), L("triangle", 190, 92, 260, 0, 205, lowpass=500)]),
        (165, 320, [L("triangle", 155, 78, 300, 0, 145, lowpass=420), L("noise", 780, 180, 80, 0, 130, lowpass=900)]),
        (720, 330, [L("sine", 165, 42, 300, 0, 690, am=(12, 120), lowpass=380), L("noise", 920, 110, 110, 0, 650, highpass=40, lowpass=900)]),
    ],
    "golem": [
        (620, 390, [L("triangle", 58, 42, 440, 0, 570, lowpass=250), L("sine", 116, 82, 240, 14, 540, lowpass=360), L("noise", 460, 75, 110, 30, 470, lowpass=560)]),
        (300, 420, [L("noise", 760, 110, 190, 0, 210, highpass=55, lowpass=850), L("triangle", 92, 48, 390, 0, 260, lowpass=300)]),
        (210, 390, [L("triangle", 74, 38, 420, 0, 180, lowpass=220), L("noise", 520, 85, 125, 0, 125, lowpass=580)]),
        (880, 400, [L("sine", 62, 28, 430, 0, 820, lowpass=190), L("triangle", 124, 38, 160, 0, 790, lowpass=320), L("noise", 360, 55, 90, 0, 640, lowpass=430)]),
    ],
    "boar": [
        (490, 390, [L("triangle", 96, 72, 350, 20, 430, am=(28, 250), lowpass=440), L("noise", 620, 180, 160, 25, 420, highpass=40, lowpass=800)]),
        (215, 420, [L("noise", 1400, 160, 240, 0, 185, highpass=70, lowpass=1500), L("triangle", 165, 58, 360, 0, 200, lowpass=520)]),
        (175, 390, [L("triangle", 128, 52, 380, 0, 155, lowpass=380), L("noise", 520, 100, 120, 0, 130, lowpass=700)]),
        (610, 370, [L("sine", 112, 38, 360, 0, 580, lowpass=300), L("triangle", 224, 62, 130, 0, 560, lowpass=450), L("noise", 420, 75, 90, 0, 490, lowpass=550)]),
    ],
    "elk": [
        (680, 350, [L("triangle", 145, 110, 260, 0, 620, lowpass=520, am=(18, 150)), L("noise", 620, 190, 75, 30, 560, lowpass=720)]),
        (220, 370, [L("noise", 1250, 390, 170, 0, 145, highpass=140, lowpass=1450), L("triangle", 180, 105, 200, 0, 180, lowpass=560)]),
        (160, 340, [L("triangle", 130, 72, 270, 0, 135, lowpass=430), L("noise", 540, 130, 80, 0, 100, lowpass=680)]),
        (720, 330, [L("sine", 160, 82, 260, 0, 690, lowpass=360), L("triangle", 80, 42, 90, 0, 650, lowpass=180)]),
    ],
    "fox": [
        (390, 360, [L("triangle", 420, 350, 230, 0, 330, lowpass=920, am=(20, 120)), L("noise", 1100, 240, 80, 20, 260, highpass=120, lowpass=1300)]),
        (180, 360, [L("noise", 1650, 380, 160, 0, 120, highpass=180, lowpass=1900), L("triangle", 620, 260, 170, 0, 150, lowpass=1100)]),
        (135, 340, [L("triangle", 360, 185, 240, 0, 120, lowpass=760), L("noise", 900, 260, 65, 0, 90, lowpass=1100)]),
        (500, 330, [L("sine", 420, 220, 260, 0, 470, lowpass=680), L("triangle", 210, 110, 85, 0, 440, lowpass=340)]),
    ],
    "wisp": [
        (720, 300, [L("sine", 520, 760, 250, 45, 640, am=(12, 120), lowpass=1450), L("sine", 780, 1140, 90, 70, 620, lowpass=1900), L("noise", 2100, 1200, 35, 90, 520, highpass=800, lowpass=2500)]),
        (260, 310, [L("sine", 880, 300, 230, 0, 230, lowpass=1500), L("noise", 2400, 800, 90, 0, 170, highpass=500, lowpass=3000), L("triangle", 440, 180, 80, 0, 220, lowpass=850)]),
        (160, 300, [L("sine", 660, 440, 230, 0, 145, lowpass=1300), L("sine", 990, 660, 100, 0, 130, lowpass=1900), L("noise", 1700, 900, 30, 0, 110, highpass=500, lowpass=2000)]),
        (850, 300, [L("sine", 740, 120, 230, 0, 820, lowpass=1350), L("sine", 1100, 180, 95, 0, 800, lowpass=1900), L("noise", 1600, 300, 35, 0, 700, highpass=300, lowpass=1900)]),
    ],
}


for family, rows in CREATURES.items():
    for kind, (duration, volume, layers) in zip(("aggro", "attack", "hit", "die"), rows, strict=True):
        add(f"{family}_{kind}", duration, volume, layers)

# ------------------------------------------------------------------------------------------------ the bag and the shops
add("pickup", 190, 280, [
    L("sine", 392, 523, 135, 0, 170, lowpass=760),
    L("triangle", 196, 262, 75, 12, 155, lowpass=480),
    L("noise", 620, 280, 38, 0, 85, highpass=100, lowpass=680),
])
add("coin", 210, 250, [
    L("sine", 330, 392, 125, 0, 190, lowpass=780),
    L("triangle", 196, 247, 70, 5, 170, lowpass=520),
    L("noise", 1250, 520, 45, 0, 70, highpass=320, lowpass=1450),
])
add("buy", 300, 260, [
    L("sine", 220, 262, 125, 0, 250, lowpass=620),
    L("sine", 330, 392, 105, 85, 210, lowpass=850),
    L("triangle", 440, 494, 55, 170, 115, lowpass=980),
])
add("sell", 260, 245, [
    L("sine", 392, 330, 110, 0, 220, lowpass=760),
    L("sine", 294, 220, 85, 70, 180, lowpass=620),
])
add("equip_weapon", 190, 260, [
    L("noise", 2100, 620, 145, 0, 125, highpass=260, lowpass=2250),
    L("triangle", 196, 110, 130, 0, 170, lowpass=520),
    L("sine", 392, 294, 55, 8, 150, lowpass=720),
])
add("equip_armor", 220, 255, [
    L("noise", 1050, 320, 125, 0, 165, highpass=70, lowpass=1200),
    L("sine", 110, 82, 145, 0, 190, lowpass=320),
    L("triangle", 220, 165, 65, 20, 170, lowpass=520),
])
add("use_heal", 600, 300, [
    L("sine", 262, 262, 170, 0, 320, lowpass=750),
    L("sine", 330, 330, 155, 100, 320, lowpass=900),
    L("sine", 392, 392, 130, 210, 310, lowpass=1100),
    L("sine", 494, 494, 100, 320, 260, lowpass=1300),
])
add("use_mana", 420, 280, [
    L("sine", 260, 520, 210, 10, 390, am=(24, 140), lowpass=1200),
    L("triangle", 390, 660, 85, 40, 360, lowpass=1600),
])
add("use_other", 155, 240, [
    L("triangle", 250, 180, 170, 0, 145, lowpass=600),
    L("noise", 600, 180, 55, 0, 100, lowpass=750),
])
add("eat", 270, 260, [
    L("noise", 1800, 550, 240, 0, 90, highpass=140, lowpass=1800),
    L("noise", 1100, 400, 140, 100, 110, highpass=90, lowpass=1300),
])


# ------------------------------------------------------------------------------------------------ the interface
# UI feedback is deliberately quiet and short: wood/paper contact and soft tonal confirmation, never arcade beeps.
add("ui_move", 72, 270, [
    L("noise", 1450, 620, 95, 1, 58, highpass=180, lowpass=1500),
    L("sine", 410, 360, 105, 0, 64, lowpass=720),
])
add("ui_confirm", 125, 300, [
    L("triangle", 392, 440, 145, 0, 112, lowpass=850),
    L("sine", 588, 588, 65, 24, 92, lowpass=1100),
])
add("ui_back", 118, 270, [
    L("triangle", 330, 262, 135, 0, 106, lowpass=700),
    L("noise", 720, 340, 55, 0, 74, highpass=90, lowpass=820),
])
add("ui_error", 155, 260, [
    L("sine", 196, 174, 165, 0, 142, lowpass=420),
])
add("open_bag", 190, 280, [
    L("noise", 1600, 520, 200, 0, 150, highpass=100, lowpass=1700),
    L("triangle", 210, 330, 120, 0, 160, lowpass=700),
])
add("close_bag", 150, 250, [
    L("noise", 1100, 280, 180, 0, 120, highpass=65, lowpass=1200),
    L("sine", 180, 110, 110, 0, 130, lowpass=380),
])
add("open_map", 330, 290, [
    L("noise", 2100, 650, 200, 0, 290, highpass=180, lowpass=2400),
    L("triangle", 220, 392, 120, 15, 290, lowpass=800),
])
add("close_map", 245, 270, [
    L("noise", 1800, 500, 180, 0, 215, highpass=120, lowpass=2000),
    L("sine", 392, 196, 100, 0, 225, lowpass=700),
])
add("open_journal", 190, 280, [
    L("noise", 2400, 1050, 180, 0, 160, highpass=250, lowpass=2700),
    L("triangle", 320, 392, 90, 0, 170, lowpass=950),
])
add("close_journal", 155, 260, [
    L("noise", 1900, 800, 160, 0, 135, highpass=180, lowpass=2200),
    L("sine", 392, 262, 100, 0, 140, lowpass=750),
])
add("open_shop", 290, 270, [
    L("noise", 1500, 550, 120, 0, 240, highpass=120, lowpass=1800),
    L("sine", 260, 330, 110, 0, 260, lowpass=750),
    L("triangle", 392, 330, 60, 70, 190, lowpass=950),
])
add("close_shop", 220, 250, [
    L("sine", 330, 220, 180, 0, 190, lowpass=700),
    L("noise", 900, 300, 65, 0, 130, lowpass=1050),
])
add("open_board", 240, 290, [
    L("triangle", 190, 140, 240, 0, 225, lowpass=500),
    L("noise", 1000, 300, 85, 0, 150, lowpass=1200),
])
add("close_board", 180, 260, [
    L("triangle", 220, 150, 200, 0, 165, lowpass=520),
    L("noise", 850, 280, 60, 0, 110, lowpass=950),
])
add("open_travel", 420, 300, [
    L("sine", 220, 330, 170, 0, 390, lowpass=800),
    L("sine", 330, 440, 115, 70, 330, lowpass=1100),
    L("noise", 1200, 250, 45, 0, 280, lowpass=1500),
])
add("close_travel", 240, 270, [
    L("sine", 440, 220, 175, 0, 220, lowpass=850),
    L("triangle", 220, 110, 55, 0, 200, lowpass=450),
])
add("dialogue_open", 140, 250, [
    L("sine", 330, 392, 170, 0, 130, lowpass=850),
    L("triangle", 196, 220, 65, 0, 120, lowpass=420),
])
add("dialogue_close", 135, 240, [
    L("sine", 392, 330, 155, 0, 125, lowpass=820),
    L("triangle", 220, 196, 55, 0, 115, lowpass=400),
])
add("dialogue_next_a", 66, 220, [
    L("triangle", 440, 392, 135, 0, 60, lowpass=900),
])
add("dialogue_next_b", 70, 220, [
    L("noise", 1200, 500, 90, 0, 60, highpass=120, lowpass=1300),
    L("sine", 400, 360, 65, 0, 64, lowpass=700),
])
add("dialogue_next_c", 64, 220, [
    L("sine", 480, 430, 130, 0, 58, lowpass=900),
])
add("tab", 70, 210, [
    L("triangle", 360, 320, 110, 0, 65, lowpass=750),
])


# ------------------------------------------------------------------------------------------------ quests and the world
add("quest_accept", 320, 280, [
    L("sine", 262, 330, 150, 0, 280, lowpass=850),
    L("sine", 392, 392, 100, 90, 220, lowpass=1200),
])
add("quest_progress", 190, 240, [
    L("sine", 330, 392, 145, 0, 175, lowpass=950),
    L("triangle", 196, 262, 55, 0, 160, lowpass=500),
])
add("quest_complete", 580, 300, [
    L("sine", 262, 262, 150, 0, 210, lowpass=850),
    L("sine", 330, 330, 145, 120, 220, lowpass=950),
    L("sine", 392, 392, 125, 250, 230, lowpass=1050),
    L("sine", 523, 523, 95, 390, 160, lowpass=1400),
])
add("region_enter", 700, 250, [
    L("sine", 196, 196, 150, 0, 670, lowpass=550),
    L("sine", 262, 262, 110, 120, 550, lowpass=800),
    L("sine", 330, 330, 75, 280, 400, lowpass=950),
])
add("stone_wake", 900, 300, [
    L("sine", 90, 110, 250, 0, 850, lowpass=240),
    L("sine", 135, 165, 165, 100, 780, lowpass=380),
    L("triangle", 180, 220, 105, 230, 620, lowpass=580),
    L("sine", 270, 330, 65, 320, 560, lowpass=850),
])
add("stone_travel", 650, 270, [
    L("noise", 1500, 220, 170, 0, 620, highpass=70, lowpass=1700),
    L("sine", 130, 260, 180, 0, 580, lowpass=700),
    L("triangle", 260, 390, 70, 80, 500, lowpass=1100),
])
add("rain_start", 420, 220, [
    L("noise", 1500, 550, 180, 30, 380, highpass=60, lowpass=1800),
    L("noise", 650, 220, 80, 80, 310, lowpass=900),
])
add("rain_stop", 500, 200, [
    L("noise", 1200, 300, 150, 0, 470, highpass=45, lowpass=1400),
    L("noise", 500, 110, 65, 0, 450, lowpass=700),
])
add("thunder_a", 1800, 360, [
    L("noise", 480, 38, 420, 0, 1750, am=(15, 150), highpass=30, lowpass=550),
    L("sine", 55, 28, 240, 0, 1700, lowpass=130),
])
add("thunder_b", 1550, 330, [
    L("noise", 600, 50, 380, 0, 1500, am=(12, 130), highpass=35, lowpass=680),
    L("sine", 65, 33, 220, 0, 1450, lowpass=150),
])
add("dawn", 1200, 240, [
    L("sine", 330, 392, 110, 0, 350, lowpass=900),
    L("sine", 392, 494, 100, 260, 360, lowpass=1050),
    L("sine", 494, 587, 75, 540, 350, lowpass=1200),
    L("sine", 587, 659, 55, 820, 330, lowpass=1300),
])
add("nightfall", 1300, 250, [
    L("sine", 146, 146, 180, 0, 1200, lowpass=450),
    L("sine", 220, 220, 115, 0, 1120, lowpass=650),
    L("sine", 294, 294, 75, 0, 1050, lowpass=850),
])


# ------------------------------------------------------------------------------------------------ the ambience (loops)
# Soft filtered beds are authored, but regional ambience remains opt-in in events.json.
AMBIENCE = {
    "amb_wind_soft": (8000, 220, [L("noise", 650, 650, 600, 0, 1, am=(10, 180), highpass=35, lowpass=720),
                                     L("noise", 260, 260, 250, 0, 1, am=(15, 220), lowpass=420)]),
    "amb_wind_strong": (8000, 300, [L("noise", 1100, 1100, 650, 0, 1, am=(10, 260), highpass=50, lowpass=1250),
                                       L("noise", 420, 420, 320, 0, 1, am=(15, 260), lowpass=650)]),
    "amb_wind_desert": (8000, 240, [L("noise", 1700, 1700, 520, 0, 1, am=(10, 260), highpass=120, lowpass=2300),
                                       L("noise", 560, 560, 250, 0, 1, am=(15, 220), lowpass=850)]),
    "amb_wind_snow": (8000, 190, [L("noise", 900, 900, 420, 0, 1, am=(10, 180), highpass=35, lowpass=980),
                                     L("sine", 240, 260, 100, 0, 1, am=(10, 240), lowpass=700)]),
    "amb_rain_light": (4000, 180, [L("noise", 2500, 2500, 520, 0, 1, am=(10, 140), highpass=240, lowpass=5200),
                                      L("noise", 850, 850, 260, 0, 1, am=(15, 120), highpass=90, lowpass=2600)]),
    "amb_rain_heavy": (4000, 220, [L("noise", 2200, 2200, 620, 0, 1, am=(10, 160), highpass=100, lowpass=4200),
                                      L("noise", 540, 540, 340, 0, 1, am=(8, 180), highpass=40, lowpass=1200)]),
    "amb_waves": (8000, 230, [L("noise", 1500, 1500, 500, 0, 1, am=(10, 280), highpass=70, lowpass=2400),
                                 L("noise", 420, 420, 250, 0, 1, am=(10, 300), lowpass=750)]),
    "amb_crickets": (4000, 150, [L("sine", 1650, 1720, 300, 0, 1, am=(30, 520)), L("sine", 2050, 1980, 180, 0, 1, am=(25, 420))]),
    "amb_birds": (8000, 140, [L("sine", 1150, 1850, 260, 0, 1, am=(12, 650)), L("sine", 1480, 2080, 170, 0, 1, am=(16, 720))]),
    "amb_leaves": (8000, 170, [L("noise", 1800, 1800, 450, 0, 1, am=(10, 240), highpass=180, lowpass=3200),
                                  L("noise", 520, 520, 210, 0, 1, am=(15, 220), lowpass=1100)]),
    "amb_crowd": (8000, 180, [L("noise", 720, 720, 460, 0, 1, am=(10, 160), highpass=70, lowpass=1150),
                                 L("sine", 108, 108, 120, 0, 1, am=(6, 180), lowpass=280)]),
    "amb_fire": (4000, 190, [L("noise", 2200, 2200, 390, 0, 1, am=(80, 480), highpass=250, lowpass=3600),
                                L("noise", 620, 620, 200, 0, 1, am=(120, 520), lowpass=1300)]),
    "amb_ash": (8000, 160, [L("noise", 520, 520, 420, 0, 1, am=(8, 160), highpass=45, lowpass=720),
                               L("sine", 48, 48, 160, 0, 1, am=(8, 160), lowpass=160)]),
    "amb_magic": (8000, 170, [L("sine", 262, 262, 250, 0, 1, am=(6, 260)), L("sine", 392, 392, 180, 0, 1, am=(5, 220)),
                                  L("sine", 523, 523, 120, 0, 1, am=(7, 240))]),
    "amb_cave": (8000, 170, [L("noise", 260, 260, 360, 0, 1, am=(5, 130), highpass=30, lowpass=460),
                                 L("sine", 62, 62, 210, 0, 1, am=(5, 140), lowpass=120)]),
}


for name, (duration, volume, layers) in AMBIENCE.items():
    add(name, duration, volume, layers, loop=True)

# ------------------------------------------------------------------------------------------------ when each plays
FAMILIES = list(CREATURES)
EVENTS: dict[str, dict] = {
    "swing": {"sounds": ["swing_a", "swing_b", "swing_c"], "volume_pm": 900, "cooldown": 6},
    "power": {"sounds": ["power"], "volume_pm": 1000},
    "dodge": {"sounds": ["dodge"], "volume_pm": 900},
    "player.hurt": {"sounds": ["hurt_a", "hurt_b", "hurt_c"], "volume_pm": 1000, "cooldown": 8},
    "player.death": {"sounds": ["death"], "volume_pm": 1000},
    "player.parry": {"sounds": ["parry"], "volume_pm": 1000},
    "craft": {"sounds": ["craft"], "volume_pm": 900},
    "gather.plant": {"sounds": ["gather_plant"], "volume_pm": 800, "cooldown": 4},
    "gather.wood": {"sounds": ["gather_wood"], "volume_pm": 800, "cooldown": 4},
    "gather.stone": {"sounds": ["gather_stone"], "volume_pm": 800, "cooldown": 4},
    "gather.water": {"sounds": ["gather_water"], "volume_pm": 800, "cooldown": 4},
    "crit": {"sounds": ["crit"], "volume_pm": 760, "cooldown": 6},
    "weak": {"sounds": ["weak"], "volume_pm": 650, "cooldown": 6},
    "level_up": {"sounds": ["level_up"], "volume_pm": 1000},
    "heartbeat": {"sounds": ["heartbeat"], "volume_pm": 800},
    "death_save": {"sounds": ["death_save"], "volume_pm": 1000},
    "pickup": {"sounds": ["pickup"], "volume_pm": 800, "cooldown": 3},
    "coin": {"sounds": ["coin"], "volume_pm": 800, "cooldown": 3},
    "shop.buy": {"sounds": ["buy"], "volume_pm": 900},
    "shop.sell": {"sounds": ["sell"], "volume_pm": 900},
    "equip.weapon": {"sounds": ["equip_weapon"], "volume_pm": 900},
    "equip.armor": {"sounds": ["equip_armor"], "volume_pm": 900},
    "use.heal": {"sounds": ["use_heal"], "volume_pm": 900},
    "use.mana": {"sounds": ["use_mana"], "volume_pm": 900},
    "use.other": {"sounds": ["use_other"], "volume_pm": 800},
    "ui.move": {"sounds": ["ui_move"], "volume_pm": 700, "cooldown": 2},
    "dialogue.open": {"sounds": ["dialogue_open"], "volume_pm": 800},
    "dialogue.close": {"sounds": ["dialogue_close"], "volume_pm": 800},
    "dialogue.next": {"sounds": ["dialogue_next_a", "dialogue_next_b", "dialogue_next_c"], "volume_pm": 700},
    "quest.accept": {"sounds": ["quest_accept"], "volume_pm": 1000},
    "quest.complete": {"sounds": ["quest_complete"], "volume_pm": 1000},
    "stone.wake": {"sounds": ["stone_wake"], "volume_pm": 1000},
    "region.enter": {"sounds": ["region_enter"], "volume_pm": 700},
    "rain.start": {"sounds": ["rain_start"], "volume_pm": 700},
    "rain.stop": {"sounds": ["rain_stop"], "volume_pm": 700},
    "thunder": {"sounds": ["thunder_a", "thunder_b"], "volume_pm": 900},
    "dawn": {"sounds": ["dawn"], "volume_pm": 700},
    "nightfall": {"sounds": ["nightfall"], "volume_pm": 700},
}
for ground in STEPS:
    EVENTS[f"step.{ground}"] = {"sounds": [f"step_{ground}_{c}" for c in "abc"], "volume_pm": 350}
for family in FAMILIES:
    for kind in ("aggro", "attack", "hit", "die"):
        cooldown = {"aggro": 20, "attack": 4, "hit": 4, "die": 8}[kind]
        EVENTS[f"enemy.{family}.{kind}"] = {"sounds": [f"{family}_{kind}"], "volume_pm": 800, "cooldown": cooldown}
for panel, sounds in {"bag": ("open_bag", "close_bag"), "map": ("open_map", "close_map"), "journal": ("open_journal", "close_journal"),
                      "shop": ("open_shop", "close_shop"), "board": ("open_board", "close_board"), "travel": ("open_travel", "close_travel")}.items():
    EVENTS[f"ui.open.{panel}"] = {"sounds": [sounds[0]], "volume_pm": 800}
    EVENTS[f"ui.close.{panel}"] = {"sounds": [sounds[1]], "volume_pm": 800}

# What loops where. Regional beds remain deliberately unassigned until their timbres and long-duration transitions have passed
# listening review. Filtering is available in the synthesizer, but technical filtering alone does not make an ambience pleasant.
# The recipes `amb_*` stay in the pack; a region gets its air back by listing sounds here: `{"sound", "when", "gain_pm"}`.
REGIONS = ("verdalis", "whisperwood", "ironspine", "sunscar", "frostveil", "tidehaven", "ashen_wastes", "lumeria")
AMBIENCE_RULES = {
    "rain": {"light": "amb_rain_light", "heavy": "amb_rain_heavy", "silences": ["amb_birds", "amb_crickets"]},
    "regions": {region: [] for region in REGIONS},
}


def write(check: bool = False) -> None:
    sfx = OUT / "sfx"
    expected: dict[str, str] = {}
    for name, (duration, volume, layers, loop) in SOUNDS.items():
        doc = {"$schema": "../../../../schemas/sfx_recipe.schema.json", "id": f"base:audio/sfx/{name}",
               "duration_ms": duration, "volume_pm": volume}
        if loop:
            doc["loop"] = True
        doc["layers"] = layers
        expected[f"{name}.json"] = json.dumps(doc, indent=2) + "\n"

    for event, entry in EVENTS.items():
        for sound in entry["sounds"]:
            assert sound in SOUNDS, (event, sound)
    for rule in AMBIENCE_RULES["regions"].values():
        for entry in rule:
            assert entry["sound"] in SOUNDS

    table = {"$schema": "../../../schemas/audio_events.schema.json", "id": "base:audio/events",
             "events": EVENTS, "ambience": AMBIENCE_RULES}
    event_text = json.dumps(table, indent=2) + "\n"
    event_path = OUT / "events.json"

    if check:
        actual = {path.name for path in sfx.glob("*.json")} if sfx.exists() else set()
        missing = sorted(set(expected) - actual)
        extra = sorted(actual - set(expected))
        changed = sorted(name for name, text in expected.items()
                         if not (sfx / name).is_file() or (sfx / name).read_text(encoding="utf-8") != text)
        problems = [*(f"missing sound: {name}" for name in missing),
                    *(f"unexpected sound: {name}" for name in extra),
                    *(f"out-of-date sound: {name}" for name in changed)]
        if not event_path.is_file() or event_path.read_text(encoding="utf-8") != event_text:
            problems.append("out-of-date data/base/audio/events.json")
        if problems:
            raise SystemExit("sound generator output mismatch:\n  " + "\n  ".join(problems))
        print(f"checked {len(expected)} sounds and {len(EVENTS)} events")
        return

    sfx.mkdir(parents=True, exist_ok=True)
    for old in sfx.glob("*.json"):
        if old.name not in expected:
            old.unlink()
    for name, text in expected.items():
        (sfx / name).write_text(text, encoding="utf-8", newline="\n")
    event_path.write_text(event_text, encoding="utf-8", newline="\n")
    print(f"wrote {len(expected)} sounds and {len(EVENTS)} events")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Generate base sound effects and their event table.")
    parser.add_argument("--check", action="store_true", help="fail if committed generated files differ")
    write(check=parser.parse_args().check)
