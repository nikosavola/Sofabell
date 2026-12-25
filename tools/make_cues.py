# /// script
# requires-python = ">=3.12"
# dependencies = ["numpy", "soundfile"]
# ///
"""Synthesize the cue sounds into core/src/main/res/raw. Run with `just cues`."""

from pathlib import Path

import numpy as np
import soundfile as sf

RATE = 48_000
OUT = Path(__file__).parent.parent / "core/src/main/res/raw"
rng = np.random.default_rng(0)


def time(seconds: float) -> np.ndarray:
    return np.arange(int(seconds * RATE)) / RATE


def place(length: float, *hits: tuple[float, np.ndarray]) -> np.ndarray:
    out = np.zeros(int(length * RATE))
    for start, sound in hits:
        first = int(start * RATE)
        part = sound[: len(out) - first]
        out[first : first + len(part)] += part
    return out


def gate(sound: np.ndarray, attack: float = 0.004, release: float = 0.02) -> np.ndarray:
    envelope = np.ones(len(sound))
    rise, fall = int(attack * RATE), int(release * RATE)
    envelope[:rise] = np.linspace(0, 1, rise)
    envelope[-fall:] = np.linspace(1, 0, fall)
    return sound * envelope


def struck(pitch: float, partials: list[tuple[float, float, float]], seconds: float) -> np.ndarray:
    """Partials are (ratio to the pitch, level, decay time)."""
    t = time(seconds)
    return gate(
        sum(level * np.sin(2 * np.pi * pitch * ratio * t) * np.exp(-t / decay) for ratio, level, decay in partials),
        attack=0.001,
    )


def harmonics(phase: np.ndarray, count: int, rolloff: float) -> np.ndarray:
    return sum(np.sin(n * phase) / n**rolloff for n in range(1, count + 1))


def bell() -> np.ndarray:
    ring = [(1, 1, 0.5), (1.003, 0.8, 0.5), (2.0, 0.7, 0.35), (2.76, 0.8, 0.25), (4.1, 0.5, 0.12), (5.4, 0.4, 0.06)]
    strike = struck(1150, ring, 1.0)
    return place(1.4, (0, strike), (0.2, strike), (0.4, strike))


def whistle() -> np.ndarray:
    def blast(seconds: float) -> np.ndarray:
        t = time(seconds)
        # The pea makes the pitch and the level flutter together.
        pea = np.sin(2 * np.pi * 38 * t)
        phase = 2 * np.pi * np.cumsum(2850 + 130 * pea) / RATE
        tone = np.sin(phase) + 0.5 * np.sin(phase * 1.09) + 0.2 * np.sin(2 * phase)
        return gate((tone + 0.15 * rng.standard_normal(len(t))) * (0.75 + 0.25 * pea), 0.015, 0.04)

    return place(1.0, (0, blast(0.18)), (0.28, blast(0.7)))


def horn() -> np.ndarray:
    t = time(0.9)
    return gate(sum(harmonics(2 * np.pi * f * t, 14, 0.8) for f in (311, 370, 466)), 0.02, 0.08)


def beep() -> np.ndarray:
    def pip(seconds: float) -> np.ndarray:
        return gate(harmonics(2 * np.pi * 2093 * time(seconds), 3, 1.2))

    return place(0.95, (0, pip(0.1)), (0.2, pip(0.1)), (0.4, pip(0.5)))


def chime() -> np.ndarray:
    ring = [(1, 1, 0.45), (2, 0.5, 0.3), (3, 0.35, 0.15), (4.2, 0.2, 0.08)]
    return place(1.3, *((i * 0.13, struck(f, ring, 0.9)) for i, f in enumerate((1047, 1319, 1568, 2093))))


def siren() -> np.ndarray:
    t = time(1.2)
    pitch = 1100 + 500 * np.sin(2 * np.pi * 2.5 * t - np.pi / 2)
    return gate(harmonics(2 * np.pi * np.cumsum(pitch) / RATE, 4, 1.0), 0.02, 0.06)


def tick() -> np.ndarray:
    # An octave below the beeps, to tell the two apart.
    return gate(harmonics(2 * np.pi * 1046.5 * time(0.12), 5, 1.0), release=0.05)


CUES = {f"cue_{cue.__name__}": cue for cue in (bell, whistle, horn, beep, chime, siren)}

for name, make in {**CUES, "tick": tick}.items():
    sound = make()
    # Soft clipping raises the average level, so a cue cuts through music at the same peak.
    sound = np.tanh(2 * sound / np.abs(sound).max())
    sound *= 0.95 / np.abs(sound).max()
    sf.write(OUT / f"{name}.ogg", sound, RATE, format="OGG", subtype="VORBIS")
    print(f"{name:11} {len(sound) / RATE:.2f} s, RMS {20 * np.log10(np.sqrt(np.mean(sound**2))):.1f} dBFS")
