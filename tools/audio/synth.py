"""A small synthesis kit for Lanternbound's sounds and music.

Everything is mono float arrays at RATE samples per second. Oscillators take either a
plain frequency or an array of frequencies (one per sample), so glides and vibrato come
for free. Nothing here is clever; it is just enough to make warm, clean game audio
without shipping samples we did not make ourselves.
"""
import numpy as np
from scipy import signal

RATE = 32000
_rng = np.random.default_rng(1207)


def reseed(n):
    """Every sound and track reseeds, so rebuilding one never changes another."""
    global _rng
    _rng = np.random.default_rng(n)


def rng():
    return _rng


def n_of(seconds):
    return max(1, int(round(seconds * RATE)))


def axis(seconds):
    return np.arange(n_of(seconds)) / RATE


def hz(midi):
    return 440.0 * 2.0 ** ((np.asarray(midi, dtype=float) - 69.0) / 12.0)


def silence(seconds):
    return np.zeros(n_of(seconds))


# ---------------------------------------------------------------- oscillators

def _freq(freq, seconds):
    n = n_of(seconds)
    f = np.asarray(freq, dtype=float)
    if f.ndim == 0:
        return np.full(n, float(f))
    if len(f) >= n:
        return f[:n]
    return np.concatenate([f, np.full(n - len(f), f[-1])])


def _phase(freq, seconds, start=0.0):
    f = _freq(freq, seconds)
    return (start + np.cumsum(f) / RATE) % 1.0, f / RATE


def sine(freq, seconds, start=0.0):
    p, _ = _phase(freq, seconds, start)
    return np.sin(2 * np.pi * p)


def triangle(freq, seconds):
    p, _ = _phase(freq, seconds)
    return 2.0 * np.abs(2.0 * p - 1.0) - 1.0


def _blep(p, dt):
    out = np.zeros_like(p)
    low = p < dt
    x = p[low] / dt[low]
    out[low] = x + x - x * x - 1.0
    high = p > 1.0 - dt
    x = (p[high] - 1.0) / dt[high]
    out[high] = x * x + x + x + 1.0
    return out


def saw(freq, seconds):
    p, dt = _phase(freq, seconds, start=_rng.random())
    dt = np.clip(dt, 1e-6, 0.5)
    return 2.0 * p - 1.0 - _blep(p, dt)


def pulse(freq, seconds, width=0.5):
    p, dt = _phase(freq, seconds, start=_rng.random())
    dt = np.clip(dt, 1e-6, 0.5)
    out = np.where(p < width, 1.0, -1.0)
    out += _blep(p, dt)
    out -= _blep((p - width) % 1.0, dt)
    return out


def noise(seconds):
    return _rng.uniform(-1.0, 1.0, n_of(seconds))


def glide(f0, f1, seconds, curve=1.0):
    """Frequency array moving from f0 to f1; curve > 1 holds near f0 longer."""
    x = np.linspace(0.0, 1.0, n_of(seconds)) ** curve
    return f0 * (f1 / f0) ** x


def vibrato(freq, seconds, rate=5.0, depth=0.006, delay=0.15):
    t = axis(seconds)
    ramp = np.clip((t - delay) / 0.25, 0.0, 1.0)
    return _freq(freq, seconds) * (1.0 + depth * ramp * np.sin(2 * np.pi * rate * t))


def fm(freq, seconds, ratio, index, index_decay=0.5, feedback_phase=0.0):
    """Two-operator FM; the index fades with index_decay (seconds, e-folding)."""
    t = axis(seconds)
    f = _freq(freq, seconds)
    mod_phase = np.cumsum(f * ratio) / RATE
    idx = index * np.exp(-t / max(index_decay, 1e-4))
    car_phase = np.cumsum(f) / RATE
    return np.sin(2 * np.pi * car_phase + idx * np.sin(2 * np.pi * mod_phase + feedback_phase))


# ---------------------------------------------------------------- envelopes

def env(seconds, points):
    """Piecewise linear envelope through (time, level) points, held after the last."""
    t = axis(seconds)
    ts = [p[0] for p in points]
    vs = [p[1] for p in points]
    return np.interp(t, ts, vs)


def adsr(seconds, a=0.01, d=0.1, s=0.7, r=0.1, hold=None):
    """hold is when the key lets go (defaults to seconds - r)."""
    hold = seconds - r if hold is None else hold
    hold = max(hold, a)
    return env(seconds, [(0, 0), (a, 1), (a + d, s), (hold, s), (hold + r, 0)])


def decay(seconds, tau, attack=0.002):
    t = axis(seconds)
    out = np.exp(-t / tau)
    if attack > 0:
        out *= np.clip(t / attack, 0.0, 1.0)
    return out


def fade_out(x, seconds):
    n = min(len(x), n_of(seconds))
    if n > 1:
        x = x.copy()
        x[-n:] *= np.linspace(1.0, 0.0, n) ** 1.5
    return x


# ---------------------------------------------------------------- filters

def _sos(kind, cutoff, order=2):
    nyq = RATE / 2.0
    if kind == "band":
        lo, hi = cutoff
        lo = np.clip(lo / nyq, 1e-4, 0.98)
        hi = np.clip(hi / nyq, lo + 1e-3, 0.99)
        return signal.butter(order, [lo, hi], btype="bandpass", output="sos")
    c = np.clip(cutoff / nyq, 1e-4, 0.99)
    return signal.butter(order, c, btype=kind, output="sos")


def lowpass(x, cutoff, order=2):
    return signal.sosfilt(_sos("low", cutoff, order), x)


def highpass(x, cutoff, order=2):
    return signal.sosfilt(_sos("high", cutoff, order), x)


def bandpass(x, lo, hi, order=2):
    return signal.sosfilt(_sos("band", (lo, hi), order), x)


def peak(x, freq, q=4.0, gain=1.0):
    """Adds a resonant bump at freq (a body or formant)."""
    width = freq / q
    return x + gain * bandpass(x, max(20.0, freq - width / 2), freq + width / 2)


def sweep_filter(x, env_curve, dark=500.0, bright=6000.0):
    """A cheap moving lowpass: blend a dark and a bright copy by the envelope."""
    lo = lowpass(x, dark)
    hi = lowpass(x, bright)
    e = np.clip(env_curve[: len(x)], 0.0, 1.0)
    if len(e) < len(x):
        e = np.concatenate([e, np.full(len(x) - len(e), e[-1] if len(e) else 0.0)])
    return lo + e * (hi - lo)


# ---------------------------------------------------------------- effects

def drive(x, amount=2.0):
    return np.tanh(amount * x) / np.tanh(amount)


def echo(x, delay, feedback=0.35, repeats=4, tone=3000.0):
    d = n_of(delay)
    out = np.concatenate([x, np.zeros(d * repeats)])
    tap = x
    for i in range(1, repeats + 1):
        tap = lowpass(tap, tone) * feedback
        out[d * i: d * i + len(tap)] += tap
    return out


def chorus(x, depth=0.004, rate=0.7, mix=0.5):
    n = len(x)
    t = np.arange(n) / RATE
    delay = (0.012 + depth * (1 + np.sin(2 * np.pi * rate * t)) / 2) * RATE
    idx = np.arange(n) - delay
    wet = np.interp(idx, np.arange(n), x, left=0.0)
    return (1 - mix) * x + mix * wet


_ir_cache = {}


def reverb_ir(length=2.2, brightness=0.5, seed=5):
    key = (round(length, 3), round(brightness, 3), seed)
    if key in _ir_cache:
        return _ir_cache[key]
    local = np.random.default_rng(seed)
    n = n_of(length)
    t = np.arange(n) / RATE
    tail = local.standard_normal(n)
    dark = lowpass(tail, 1800.0)
    bright = highpass(tail, 1800.0)
    ir = dark * np.exp(-t / (length / 6.9)) + brightness * bright * np.exp(-t / (length / 14.0))
    # a few early reflections so small rooms still sound like rooms
    for ms, g in ((11, 0.5), (19, 0.35), (29, 0.28), (41, 0.2)):
        i = int(ms * RATE / 1000)
        if i < n:
            ir[i] += g * 4.0
    ir *= np.clip(t / 0.004, 0.0, 1.0)
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    _ir_cache[key] = ir
    return ir


def reverb(x, length=2.2, mix=0.25, brightness=0.5):
    ir = reverb_ir(length, brightness)
    wet = signal.fftconvolve(x, ir)[: len(x) + len(ir)]
    out = np.concatenate([x, np.zeros(len(wet) - len(x))])
    return (1 - mix) * out + mix * wet * 0.9


def trim(x, threshold=1e-4, pad=0.02):
    """Cuts trailing near-silence so short sounds stay short on disk."""
    a = np.abs(x)
    above = np.nonzero(a > threshold * max(a.max(), 1e-9))[0]
    if len(above) == 0:
        return x[:1]
    end = min(len(x), above[-1] + n_of(pad))
    return fade_out(x[:end], min(0.02, end / RATE / 4))


def normalize(x, peak_level=0.89):
    m = np.max(np.abs(x))
    if m < 1e-9:
        return x
    return x * (peak_level / m)


def limit(x, ceiling=0.95, knee=0.7):
    """Soft limiter: untouched below knee, smoothly squashed toward the ceiling above."""
    a = np.abs(x)
    over = a > knee
    y = x.copy()
    span = ceiling - knee
    y[over] = np.sign(x[over]) * (knee + span * np.tanh((a[over] - knee) / span))
    return y


def mix_into(buf, x, at, gain=1.0):
    """Adds x into buf starting at sample `at`, growing buf if it has to."""
    end = at + len(x)
    if end > len(buf):
        buf = np.concatenate([buf, np.zeros(end - len(buf))])
    buf[at:end] += gain * x
    return buf


def concat(*parts, gap=0.0):
    out = []
    for p in parts:
        out.append(p)
        if gap:
            out.append(silence(gap))
    return np.concatenate(out)


def layer(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[: len(p)] += p
    return out


def at(x, seconds):
    """Delays x by seconds (pads the front)."""
    return np.concatenate([np.zeros(n_of(seconds)), x])
