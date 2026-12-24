"""발리송 소리. 강철 핸들이 피벗 핀에 부딪히는 짧은 "찰칵", 칼날이 받아 내는 "카앙", 바람을 가르는 결을 물리적으로 만든다. 한 음으로 들리는 삐 소리는 쓰지 않는다."""
import pathlib, subprocess, tempfile, numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, lfilter
SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/flipping_balisong/sounds"; OUT.mkdir(parents=True, exist_ok=True)
for old in OUT.glob('*.ogg'): old.unlink()
rng = np.random.default_rng(909)
def band(x, lo, hi, order=2): return sosfilt(butter(order, [lo, min(hi, SR * .47)], 'band', fs=SR, output='sos'), x)
def low(x, f, order=2): return sosfilt(butter(order, f, 'low', fs=SR, output='sos'), x)
def high(x, f): return sosfilt(butter(2, f, 'high', fs=SR, output='sos'), x)
def noise(sec): return rng.normal(0, 1, int(SR * sec))
def mix(sec, *parts):
    out = np.zeros(int(SR * sec))
    for at, g, x in parts:
        i = int(at * SR)
        if 0 <= i < len(out): n = min(len(x), len(out) - i); out[i:i + n] += g * x[:n]
    return out
def resonate(hit, modes):
    out = np.zeros_like(hit)
    for f, tau, g in modes:
        r = np.exp(-1 / (tau * SR)); w = 2 * np.pi * f / SR; out += g * lfilter([(1 - r) * 2 * np.sin(w)], [1, -2 * r * np.cos(w), r * r], hit)
    return out
def strike(d, ms=.3, n=1, spread=0.):
    x = np.zeros(int(SR * d))
    for _ in range(n):
        at = int(rng.uniform(0, spread) * SR); m = max(4, int(SR * ms / 1000 * rng.uniform(.7, 1.4))); x[at:at + m] += rng.normal(0, 1, m) * np.hanning(m * 2)[m:] * rng.uniform(.6, 1)
    return x
def swell(sec, up=.5): t = np.linspace(0, 1, int(SR * sec)); return np.where(t < up, (t / up) ** 1.5, ((1 - t) / (1 - up)) ** 1.4)
def air(sec, lo, hi, up=.4): return band(noise(sec), lo, hi) * swell(sec, up)
def thump(f0, f1, sec, tau): t = np.arange(int(SR * sec)) / SR; f = f1 + (f0 - f1) * np.exp(-t / (tau * .5)); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.minimum(1, t / .001) * np.exp(-t / tau)
def room(x, wet=.10):
    y = np.concatenate([x, np.zeros(int(SR * .04))])
    for ms, g in ((1.5, .32), (3.3, .24), (5.9, .17), (9.7, .11), (15.8, .07)): k = int(SR * ms / 1000); y[k:k + len(x)] += wet * 3 * g * x
    return y
def tail(x, sec, wet):
    n = int(SR * sec); ir = band(rng.normal(0, 1, n), 250, 6500) * np.exp(-np.arange(n) / (n * .20)); ir /= np.sqrt((ir ** 2).sum()); y = np.concatenate([x, np.zeros(n)]); y[:len(x) + n - 1] += wet * np.convolve(x, ir); return y
def save(name, x, peak=.85):
    x = high(np.asarray(x, float), 35); x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 1.25); x *= peak / np.max(np.abs(x)); f = min(len(x), 600); x[-f:] *= np.linspace(1, 0, f)
    with tempfile.NamedTemporaryFile(suffix='.wav') as w:
        wavfile.write(w.name, SR, (x * 32767).astype(np.int16)); subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w.name, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', str(OUT / f'{name}.ogg')], check=True)
def steel(size=1.0, ring=1.0, bright=1.0):
    """속이 빈 강철 채널이 핀에 닿는 소리: 어긋난 울림 여덟 개가 빨리 죽는다"""
    modes = [(min(SR * .45, f / size * rng.uniform(.96, 1.04)), t * ring * rng.uniform(.8, 1.2), g * rng.uniform(.7, 1.2) * (bright if f > 5000 else 1)) for f, t, g in ((1180, .006, .5), (2240, .008, .9), (3370, .009, 1.), (4710, .008, .9), (6230, .006, .7), (8040, .004, .5), (10300, .003, .35), (13100, .002, .2))]
    d = .10 + .12 * ring; x = strike(d, .22) * 1.3 + strike(d, .15, 3, .002) * .4; return resonate(x, modes) * 28 + band(x, 4500, 15000) * .10
def clang(size=1.0, sec=.7):
    """칼날끼리 부딪힘: 두 날의 울림이 서로 맥놀이하며 길게 남는다. 배음 비율을 어긋나게 해서 음으로 들리지 않는다"""
    x = strike(sec, .35) * 1.5 + strike(sec, .2, 6, .006) * .5; out = np.zeros(int(SR * sec))
    for _ in range(2):
        s = size * rng.uniform(.94, 1.07)
        out += resonate(x, [(min(SR * .45, f / s), t * rng.uniform(.8, 1.25), g * rng.uniform(.6, 1.2)) for f, t, g in ((640, .020, .35), (1490, .045, .6), (2570, .070, .8), (3890, .080, .9), (5230, .070, .8), (7110, .050, .6), (9370, .030, .45), (12200, .018, .3))])
    return out * 22 + band(x, 3000, 15000) * .25
def slip(sec, up=.5):
    """날이 핸들 홈을 스치는 소리"""
    n = int(SR * sec); g = np.zeros(n); at = 0.; s = swell(sec, up)
    while at < n - 1: g[int(at)] += rng.normal(0, 1) * (.2 + s[int(at)]); at += SR / (900 + 5200 * s[int(at)]) * rng.exponential(1.)
    return (band(g, 3200, 12000) * 2.0 + band(noise(sec), 4200, 13000) * .16) * s
def flesh(): return mix(.16, (0, 1., low(noise(.09), 1300) * np.exp(-np.arange(int(SR * .09)) / (SR * .016)) * 2.2), (0, .8, thump(190, 78, .12, .026)))


for i in range(5):
    save(f'balisong_flip_{i + 1}', room(mix(.24, (0, .5, slip(.045, .7)), (.036, 1.1, steel(1.0 + .05 * i, .7)), (.039, .5, steel(.8, .5)), (.060 + .006 * i, .30, steel(1.1, .4)), (.092 + .008 * i, .13, steel(.95, .3))), .08), .66)
for i in range(3):
    # 두 핸들이 차례로 맞물려 잠긴다: 찰-칵
    save(f'balisong_open_snap_{i + 1}', room(mix(.42, (0, .7, slip(.05, .8)), (.045, .9, steel(1.05, .8)), (.092, 1.5, steel(1.25, 1.3, 1.2)), (.094, 1., steel(.85, 1.)), (.092, .8, thump(260, 120, .08, .016)), (.128, .22, steel(1.1, .5))), .11), .84)
    save(f'balisong_whip_{i + 1}', tail(mix(.62, (0, .8, air(.13, 500, 3600, .8)), (.085, 1.2, steel(1.1, 1.1, 1.2)), (.090, .9, steel(.8, .9)), (.088, 1.5, air(.34, 900, 8200, .10)), (.10, .8, slip(.26, .12)), (.088, .8, thump(300, 90, .12, .024))), .22, .08), .88)
    save(f'balisong_stab_{i + 1}', room(mix(.55, (0, 1.4, flesh()), (0, 1.1, thump(210, 56, .24, .052)), (.002, .7, slip(.09, .15)), (.004, .55, steel(1.35, .9)), (.075, .35, steel(1.0, .6)), (.05, .35, air(.18, 600, 3000, .2))), .12), .90)
for i in range(4):
    save(f'balisong_parry_{i + 1}', tail(mix(.95, (0, 1.5, clang(1.0 + .07 * i, .85)), (0, 1.0, steel(1.2, 1.4, 1.3)), (0, .9, thump(240, 95, .14, .030)), (.012, .6, slip(.16, .08)), (.03, .35, clang(.8, .5)), *[(.02 + rng.exponential(.05), rng.uniform(.05, .16), band(strike(.02, .2), 5000, 15000) * 2) for _ in range(14)]), .30, .10), .92)
    save(f'balisong_slash_{i + 1}', room(mix(.30, (0, 1., air(.17, 900 + 80 * i, 7600, .42)), (.02, .55, air(.13, 3800, 13000, .45)), (.03, .35, slip(.11, .5))), .07), .62)
    save(f'balisong_hit_{i + 1}', room(mix(.30, (0, 1.2, flesh()), (0, .9, slip(.075, .12)), (.001, .45, steel(.95, .5)), (.02, .35, air(.12, 2400, 9000, .2))), .09), .82)
print('balisong sounds ok', len(list(OUT.glob('*.ogg'))))
