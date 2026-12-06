"""Cuts the ElevenLabs voice takes into the little barks people say when a talk starts.

Each person was recorded as one take holding all their barks in order, with a long
pause between them (neutral first, then happy, then upset); voices.py lists the lines.
Download the takes into one folder and run:

    python3 tools/audio/barks.py path/to/takes

A take is recognised by its file name: either the person (odile.mp3, sun_2.mp3) or the
name ElevenLabs gives a download, which starts with the first words of the line. When a
person has several takes, the first one that splits cleanly is used. The cuts land in
sounds/bark/<person>_<n>.ogg; run build.py afterwards so sounds.json lists them. A take
that does not split into the expected number of barks is reported, never guessed at.

    python3 tools/audio/barks.py --check   only checks voices.py against the people table
"""
import os
import re
import subprocess
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import build  # noqa: E402
import ids  # noqa: E402
import synth  # noqa: E402
import voices  # noqa: E402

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


AUDIO = (".mp3", ".wav", ".ogg", ".m4a", ".flac", ".opus")
STAMP = re.compile(r"[ _-]\d{4}-\d{2}-\d{2}T\d{2}\D\d{2}\D\d{2}.*$")


def _letters(text):
    return re.sub(r"[^a-z0-9]", "", text.lower())


def person_of(filename, wanted):
    """Whose take a file is, from its name, or None."""
    stem = os.path.splitext(os.path.basename(filename))[0]
    low = stem.lower()
    for person in wanted:
        if low == person or re.match(re.escape(person) + r"[ _.(-]", low):
            return person
    # ElevenLabs names downloads ElevenLabs_audio_<model>_<start of the line>_<time>
    words = re.sub(r"^elevenlabs_audio_[^_]*_", "", stem, flags=re.IGNORECASE)
    words = _letters(STAMP.sub("", words))
    if len(words) < 6:
        return None
    hits = [p for p in wanted if p in voices.VOICES and _letters(voices.VOICES[p][2]).startswith(words)]
    return hits[0] if len(hits) == 1 else None


def repitch(x, factor):
    """Plays the clip a little faster or slower, like a tape, to lift or lower a voice."""
    if abs(factor - 1.0) < 1e-3:
        return x
    if factor > 1.0:
        x = synth.lowpass(x, 0.45 * synth.RATE / factor, order=4)
    where = np.arange(0.0, len(x) - 1, factor)
    return np.interp(where, np.arange(len(x)), x)


def check():
    wanted = dict(ids.barks())
    problems = []
    for person, count in sorted(wanted.items()):
        if person not in voices.VOICES:
            problems.append("%s has %d barks but no line in voices.py" % (person, count))
        elif voices.barks_in(person) != count:
            problems.append("%s: the people table says %d barks, the line holds %d"
                            % (person, count, voices.barks_in(person)))
    for person in sorted(set(voices.VOICES) - set(wanted)):
        problems.append("%s has a line in voices.py but no barks in the people table" % person)
    for line in problems:
        print(line)
    print("%d people with voices, %d problems" % (len(wanted), len(problems)))
    return not problems


def main(folder):
    wanted = dict(ids.barks())
    out = os.path.join(build.SOUNDS, "bark")
    takes, strangers = {}, []
    for name in sorted(os.listdir(folder)):
        if not name.lower().endswith(AUDIO):
            continue
        person = person_of(name, wanted)
        if person is None:
            strangers.append(name)
        else:
            takes.setdefault(person, []).append(name)
    done, problems = 0, []
    for person in sorted(takes):
        for name in takes[person]:
            cuts = split(load(os.path.join(folder, name)), wanted[person])
            if cuts is not None:
                break
        if cuts is None:
            problems.append(person)
            continue
        for n, piece in enumerate(cuts, 1):
            piece = synth.normalize(repitch(piece, voices.pitch(person)), 0.85)
            build.encode(piece, os.path.join(out, "%s_%d.ogg" % (person, n)), 4)
        done += 1
    print("cut %d of %d people" % (done, len(wanted)))
    if problems:
        print("could not split cleanly, check by ear: " + ", ".join(problems))
    missing = sorted(set(wanted) - set(takes))
    if missing:
        print("no take found for: " + ", ".join(missing))
    if strangers:
        print("not sure whose these are (rename them to the person): " + ", ".join(strangers))


if __name__ == "__main__":
    if len(sys.argv) == 2 and sys.argv[1] == "--check":
        sys.exit(0 if check() else 1)
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    main(sys.argv[1])
