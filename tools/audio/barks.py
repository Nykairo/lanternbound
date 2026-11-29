"""Cuts the ElevenLabs voice takes into the little barks people say when a talk starts.

Each person was recorded as one take holding all their barks in order, with a long
pause between them (neutral first, then happy, then upset). Put the takes in a folder
named after the people (odile.mp3, brakka.mp3, ...) and run:

    python3 tools/audio/barks.py path/to/takes

The cuts land in sounds/bark/<person>_<n>.ogg; run build.py afterwards so sounds.json
lists them. A take that does not split into the expected number of barks is reported
and skipped instead of guessed at.
"""
import os
import subprocess
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import build  # noqa: E402
import ids  # noqa: E402
import synth  # noqa: E402

FRAME = 0.02


def load(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "s16le", "-ac", "1",
                          "-ar", str(synth.RATE), "-"], check=True, capture_output=True).stdout
    return np.frombuffer(raw, dtype=np.int16).astype(float) / 32768.0


def speech_spans(x, floor_db=-42.0, min_gap=0.35, min_len=0.12):
    """Where someone is talking, as (start, end) samples, merging short gaps."""
    hop = synth.n_of(FRAME)
    frames = len(x) // hop
    if frames == 0:
        return []
    rms = np.sqrt(np.mean(x[: frames * hop].reshape(frames, hop) ** 2, axis=1) + 1e-12)
    loud = 20 * np.log10(rms / (rms.max() + 1e-12)) > floor_db
    spans, start = [], None
    for i, on in enumerate(loud):
        if on and start is None:
            start = i
        elif not on and start is not None:
            spans.append([start, i])
            start = None
    if start is not None:
        spans.append([start, frames])
    merged = []
    for s in spans:
        if merged and (s[0] - merged[-1][1]) * FRAME < min_gap:
            merged[-1][1] = s[1]
        else:
            merged.append(s)
    return [(s * hop, e * hop) for s, e in merged if (e - s) * FRAME >= min_len]


def split(x, count):
    spans = speech_spans(x)
    # too many pieces: join across the smallest pauses until the count fits
    while len(spans) > count:
        gaps = [spans[i + 1][0] - spans[i][1] for i in range(len(spans) - 1)]
        i = int(np.argmin(gaps))
        spans[i: i + 2] = [(spans[i][0], spans[i + 1][1])]
    if len(spans) != count:
        return None
    pad = synth.n_of(0.04)
    cuts = []
    for s, e in spans:
        piece = x[max(0, s - pad): min(len(x), e + pad * 3)].copy()
        fade = synth.n_of(0.015)
        piece[:fade] *= np.linspace(0, 1, fade)
        piece = synth.fade_out(piece, 0.06)
        cuts.append(synth.normalize(piece, 0.85))
    return cuts


def main(folder):
    wanted = dict(ids.barks())
    out = os.path.join(build.SOUNDS, "bark")
    done, problems = 0, []
    for name in sorted(os.listdir(folder)):
        person, ext = os.path.splitext(name)
        if person not in wanted or ext.lower() not in (".mp3", ".wav", ".ogg", ".m4a", ".flac"):
            continue
        cuts = split(load(os.path.join(folder, name)), wanted[person])
        if cuts is None:
            problems.append(person)
            continue
        for n, piece in enumerate(cuts, 1):
            build.encode(piece, os.path.join(out, "%s_%d.ogg" % (person, n)), 4)
        done += 1
    print("cut %d of %d people" % (done, len(wanted)))
    if problems:
        print("could not split cleanly, check by ear: " + ", ".join(problems))
    missing = sorted(set(wanted) - {os.path.splitext(n)[0] for n in os.listdir(folder)})
    if missing:
        print("no take found for: " + ", ".join(missing))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    main(sys.argv[1])
