"""트릭 칩 소리. 세라믹 칩 두 장이 부딪히는 단단하고 짧은 "딱"을 뼈대로 삼고, 여러 장이 겹치는 소리는 그것을 겹쳐 만든다."""
import pathlib, subprocess, tempfile, numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, lfilter
SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/trick_chip/sounds"; OUT.mkdir(parents=True, exist_ok=True)
for old in OUT.glob('*.ogg'): old.unlink()
rng = np.random.default_rng(777)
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
MODES = ((980, .0050, .45), (2150, .0062, 1.0), (3420, .0058, .95), (4870, .0046, .8), (6750, .0032, .6), (9300, .0020, .42), (12400, .0012, .25))
def chip(size=1.0, damp=1.0):
    """칩 두 장이 맞는 소리. 장마다 울림이 조금씩 다르고, 아주 짧은 두 번째 닿음이 따라온다"""
    modes = [(min(SR * .45, f / size * rng.uniform(.95, 1.05)), t * size * damp * rng.uniform(.8, 1.2), g * rng.uniform(.7, 1.25)) for f, t, g in MODES]
    x = strike(.09, .28) * 1.3 + strike(.09, .2, 3, .0035) * .4; return resonate(x, modes) * 30 + band(x, 4000, 14000) * .12
def swell(sec, up=.5): t = np.linspace(0, 1, int(SR * sec)); return np.where(t < up, (t / up) ** 1.5, ((1 - t) / (1 - up)) ** 1.4)
def air(sec, lo, hi, up=.4): return band(noise(sec), lo, hi) * swell(sec, up)
def thump(f0, f1, sec, tau): t = np.arange(int(SR * sec)) / SR; f = f1 + (f0 - f1) * np.exp(-t / (tau * .5)); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.minimum(1, t / .001) * np.exp(-t / tau)
def scrape(sec, rough=1.0):
    """옆면 홈이 손끝과 다른 칩을 긁고 지나가는 소리"""
    n = int(SR * sec); g = np.zeros(n); at = 0.; s = np.sin(np.pi * np.linspace(0, 1, n)) ** .7
    while at < n - 1: g[int(at)] += rng.normal(0, 1) * (.3 + s[int(at)]); at += SR / (500 + 3200 * s[int(at)]) * rng.exponential(1.)
    return resonate(g, [(f, t * .5, a) for f, t, a in MODES]) * 5 * rough * s
def ripple(n, sec, curve=1.0, g0=.4, g1=1.0, size=1.0): return [(max(0, (i / n) ** (1 / curve) * sec + rng.uniform(-.25, .25) * sec / n), (g0 + (g1 - g0) * i / n) * rng.uniform(.65, 1.1), chip(size * rng.uniform(.9, 1.12))) for i in range(n)]
def flips(n, sec, f=1.0): return [(sec * (i / n) ** .92, .34 * (1 - .55 * i / n), air(.022, 1500 * f, 6500 * f, .4)) for i in range(n)]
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

for i in range(6): save(f'chip_roll_{i + 1}', room(mix(.09, (0, .45, scrape(.024, .8)), (.018, .8, chip(.92, .7)))), .55)       # 손가락 마디를 넘을 때마다
for i in range(5):
    save(f'chip_snap_{i + 1}', room(mix(.24, (0, .7, scrape(.030)), (.026, 1.3, chip(1.0)), (.029, .7, chip(.86)), (.026, .45, thump(420, 180, .05, .011)), (.028, .6, air(.13, 1300, 6200, .12)), *flips(5, .11))), .8)
    save(f'chip_hit_{i + 1}', room(mix(.30, (0, 1.5, chip(1.12)), (.002, .9, chip(.92)), (0, .9, thump(260, 88, .13, .030)), (0, .45, air(.05, 2200, 9000, .05)), (.034, .32, chip(.9)), (.061, .16, chip(.85)))), .86)
    save(f'chip_ricochet_{i + 1}', room(mix(.32, (0, 1.5, chip(.86, 1.25)), (.0015, .7, chip(1.1)), (0, .5, thump(330, 120, .09, .020)), (.006, .75, air(.16, 1700, 7600, .08)), *[(.012 + t, g, x) for t, g, x in flips(8, .16, 1.15)])), .84)
    save(f'chip_catch_{i + 1}', room(mix(.18, (0, .9, chip(1.05, .6)), (.0015, .7, low(noise(.03), 1100) * np.exp(-np.arange(int(SR * .03)) / (SR * .006)) * 2.2), (.024, .35, chip(.95, .7)))), .66)
for i in range(4):
    save(f'chip_toss_{i + 1}', room(mix(.40, (0, .5, scrape(.018)), (.014, 1.1, chip(.9)), (.016, .4, air(.09, 900, 4200, .15)), *[(.02 + t, g, x) for t, g, x in flips(11, .32)])), .72)
    # 구르다 눕는 소리: 닿는 간격이 점점 짧아진다
    at, gap, spin = .0, .085, []
    for k in range(16): spin.append((at, .95 * .84 ** k, chip(1.05 * rng.uniform(.95, 1.05), .85))); at += gap; gap *= .80
    save(f'chip_land_{i + 1}', room(mix(.60, (0, .5, thump(300, 140, .05, .010)), *spin)), .74)
for i in range(3):
    # 정점: 칩이 공중에서 한 번 맑게 반짝인다. 음정이 되지 않게 어긋난 울림을 아주 짧고 작게
    ping = [(2790 * rng.uniform(.98, 1.02), .050, .8), (4310 * rng.uniform(.98, 1.02), .042, 1.), (6680, .030, .7), (9120, .020, .5), (11900, .012, .35)]
    save(f'chip_ping_{i + 1}', tail(mix(.30, (0, 1., resonate(strike(.3, .25), ping) * 30), (0, .5, chip(.8)), (0, .14, air(.20, 5200, 12500, .10))), .25, .12), .52)
    # 부채: 칩 더미를 손에서 손으로 쏟았다가 펼쳐 치는 소리
    save(f'chip_spread_{i + 1}', room(mix(.62, (0, .30, air(.34, 700, 3600, .7)), *ripple(26, .30, 1.35, .30, .95), (.315, 1.6, chip(1.25)), (.319, 1., chip(1.0)), (.315, .8, thump(250, 90, .14, .032)), (.318, .6, air(.18, 1200, 6000, .08)), *[(.33 + t, g * .4, x) for t, g, x in ripple(9, .14, 1, 1., .3, .9)])), .88)
    # 스윗스팟이나 카드에 맞아 터짐: 단단한 한 방 + 갈라진 칩들이 바닥과 벽을 튀는 소리
    save(f'chip_burst_{i + 1}', tail(mix(.95, (0, 1.4, thump(230, 46, .36, .085)), (0, 1.5, chip(1.5)), (.002, 1.1, chip(1.1)), (0, .8, low(noise(.3), 1500) * np.exp(-np.arange(int(SR * .3)) / (SR * .035)) * 1.8), (0, .7, air(.20, 1500, 9000, .05)), *[(rng.exponential(.06) + .01, rng.uniform(.3, .8), chip(rng.uniform(.85, 1.2))) for _ in range(16)], *[(.12 + rng.uniform(0, .6), rng.uniform(.08, .25), chip(rng.uniform(.85, 1.1), .8)) for _ in range(12)]), .30, .12), .92)
# 올인: 칩 탑을 두 손으로 밀어 넣고, 와르르 무너지며 위로 던져진다
save('chip_all_in', tail(mix(1.35, (0, .8, scrape(.30, 1.1)), *ripple(30, .30, 1.2, .25, .8, 1.1), (.32, 1.4, chip(1.7)), (.324, 1.1, chip(1.3)), (.32, 1.4, thump(180, 50, .36, .10)), (.32, .9, air(.42, 500, 3400, .30)), *[(.34 + rng.exponential(.11), rng.uniform(.3, .85), chip(rng.uniform(.85, 1.2))) for _ in range(42)], *[(.40 + t, g, x) for t, g, x in flips(16, .5)]), .45, .15), .92)
print('chip sounds ok', len(list(OUT.glob('*.ogg'))))
