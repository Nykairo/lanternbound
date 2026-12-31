"""Renders every sound and song, encodes them to Ogg Vorbis and writes sounds.json.

    python3 tools/audio/build.py            everything
    python3 tools/audio/build.py sfx        just the effects
    python3 tools/audio/build.py music      just the songs
    python3 tools/audio/build.py title boss only those songs or effects

Voice barks are added when their cut files exist in sounds/bark/ (see barks.py).
Needs numpy, scipy and ffmpeg with libvorbis. Output is deterministic.
"""
import json
import os
import subprocess
import sys
import tempfile
import time
import zlib

import numpy as np
from scipy.io import wavfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import ids  # noqa: E402
import music  # noqa: E402
import sfx  # noqa: E402
import synth  # noqa: E402
import tracks  # noqa: E402

ASSETS = os.path.join(ids.ROOT, "src/main/resources/assets/lanternbound")
SOUNDS = os.path.join(ASSETS, "sounds")


def encode(x, path, quality):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    x = np.clip(np.asarray(x, dtype=float), -1.0, 1.0)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wavfile.write(tmp.name, synth.RATE, (x * 32767).astype(np.int16))
        name = tmp.name
    try:
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", name, "-c:a", "libvorbis",
                        "-q:a", str(quality), "-ac", "1", "-ar", str(synth.RATE),
                        "-map_metadata", "-1", "-fflags", "+bitexact", path], check=True)
    finally:
        os.unlink(name)
    # Vorbis can overshoot a sharp click or a burst of hiss past full scale; ease it back if so
    peak = decoded_peak(path)
    if peak > 0.985:
        encode(x * 0.95 / peak, path, quality)


def decoded_peak(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "s16le", "-ac", "1", "-"],
                         capture_output=True, check=True).stdout
    return float(np.abs(np.frombuffer(raw, dtype=np.int16)).max()) / 32768.0 if raw else 0.0


def build_sfx(only):
    want = [i for i in ids.sounds() if i != "_"]
    missing = [i for i in want if i not in sfx.RECIPES]
    if missing:
        raise SystemExit("no recipe for: " + ", ".join(missing))
    for name in sorted(sfx.RECIPES):
        if only and name not in only:
            continue
        # seeded by name, so adding a sound never changes the ones already made
        synth.reseed(zlib.crc32(name.encode()) % 1_000_003)
        x = synth.trim(np.asarray(sfx.RECIPES[name](), dtype=float))
        x = synth.limit(synth.normalize(x, 0.9), 0.97, 0.85)
        encode(x, os.path.join(SOUNDS, "sfx", name + ".ogg"), 4)
    return sorted(sfx.RECIPES)


def build_music(only):
    names = []
    for n, tr in enumerate(tracks.TRACKS):
        names.append(tr.name)
        if only and tr.name not in only:
            continue
        start = time.time()
        x = music.render(tr, 500 + n)
        encode(x, os.path.join(SOUNDS, "music", tr.name + ".ogg"), 1)
        print("  %-11s %5.1fs of music in %.1fs" % (tr.name, len(x) / synth.RATE, time.time() - start))
    need = set(ids.music())
    have = set(names)
    if need - have:
        raise SystemExit("the game asks for songs that are not written: " + ", ".join(sorted(need - have)))
    return names


def bark_files():
    folder = os.path.join(SOUNDS, "bark")
    if not os.path.isdir(folder):
        return []
    return sorted(f[:-4] for f in os.listdir(folder) if f.endswith(".ogg"))


def write_index(effects, songs, barks):
    index = {}
    for name in effects:
        index[name] = {"sounds": ["lanternbound:sfx/" + name]}
    for name in songs:
        index["music." + name] = {"sounds": [{"name": "lanternbound:music/" + name, "stream": True}]}
        # and twice more at lower volumes, for the setting: Minecraft has no way to turn one song down
        for level, volume in ((2, 0.6), (1, 0.3)):
            index["music.%s.%d" % (name, level)] = {"sounds": [{"name": "lanternbound:music/" + name, "stream": True, "volume": volume}]}
    for name in barks:
        index["bark_" + name] = {"sounds": ["lanternbound:bark/" + name]}
    with open(os.path.join(ASSETS, "sounds.json"), "w", encoding="utf-8") as f:
        json.dump(index, f, indent=1, sort_keys=True)
        f.write("\n")
    return index


def main(args):
    which = set(args)
    do_sfx = not which or "sfx" in which or bool(which & set(sfx.RECIPES))
    do_music = not which or "music" in which or bool(which & {t.name for t in tracks.TRACKS})
    only = which - {"sfx", "music"}
    effects = build_sfx(only) if do_sfx else sorted(sfx.RECIPES)
    if do_sfx:
        print("effects: %d" % len(effects))
    songs = build_music(only) if do_music else [t.name for t in tracks.TRACKS]
    index = write_index(effects, songs, bark_files())
    total = 0
    for d, _, files in os.walk(SOUNDS):
        total += sum(os.path.getsize(os.path.join(d, f)) for f in files)
    print("sounds.json: %d entries, %.1f MB of audio" % (len(index), total / 1e6))


if __name__ == "__main__":
    main(sys.argv[1:])
