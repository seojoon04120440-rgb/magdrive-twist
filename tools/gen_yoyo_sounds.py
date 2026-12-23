"""요요 소리. 알루미늄 몸통의 짧은 "탁", 줄이 풀리는 "촤르륵", 베어링 알이 구르는 바람 같은 결을 물리적으로 만든다. 음정으로 들리는 웅웅거림은 쓰지 않는다."""
import pathlib, subprocess, tempfile, numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, lfilter
SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/trick_yoyo/sounds"; OUT.mkdir(parents=True, exist_ok=True)
for old in OUT.glob('*.ogg'): old.unlink()
rng = np.random.default_rng(404)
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
def body(size=1.0, damp=1.0):
    """속이 파인 알루미늄 반쪽이 맞는 소리: 세라믹보다 낮고 조금 길게 운다. 어긋난 울림이라 음으로 들리지 않는다"""
    modes = [(min(SR * .45, f / size * rng.uniform(.96, 1.04)), t * size * damp * rng.uniform(.8, 1.2), g * rng.uniform(.75, 1.2)) for f, t, g in ((740, .009, .5), (1630, .013, .9), (2710, .012, 1.), (4120, .009, .75), (6050, .006, .5), (8800, .003, .35))]
    x = strike(.12, .30) * 1.3 + strike(.12, .2, 3, .003) * .4; return resonate(x, modes) * 26 + band(x, 3500, 13000) * .12
def zip_(sec, up=.3, dense=1.0):
    """줄이 틈에서 풀려 나가는 소리: 꼬인 결이 촘촘하게 스친다"""
    n = int(SR * sec); g = np.zeros(n); at = 0.; s = swell(sec, up)
    while at < n - 1: g[int(at)] += rng.normal(0, 1) * (.2 + s[int(at)]); at += SR / (700 + 5200 * s[int(at)] * dense) * rng.exponential(1.)
    return (band(g, 1400, 7800) * 2.2 + band(noise(sec), 2200, 9000) * .12) * s
def twang(sec=.16, f=210):
    """줄이 팽팽해지는 "틱": 손가락에 걸린 면실이라 울리지 않고 바로 죽는다"""
    x = strike(sec, .8); return resonate(x, [(f, .012, 1), (f * 2.31, .009, .8), (f * 4.2, .006, .6), (f * 9.1, .003, .5)]) * 18 + band(x, 1800, 6000) * .25
def smack(): return mix(.10, (0, 1., low(noise(.05), 900) * np.exp(-np.arange(int(SR * .05)) / (SR * .009)) * 2.4), (0, .5, band(noise(.03), 1200, 4200) * np.exp(-np.arange(int(SR * .03)) / (SR * .005))), (0, .5, thump(210, 110, .08, .018)))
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


for i in range(4):
    save(f'yoyo_throw_{i + 1}', room(mix(.42, (0, .8, air(.20, 500, 3200, .35)), (.03, 1.1, zip_(.26, .22)), (.02, .45, body(.9, .6)), (.29, .55, twang(.12, 190)))), .80)
    save(f'yoyo_hit_{i + 1}', room(mix(.32, (0, 1.4, body(1.1)), (.0015, .8, body(.82)), (0, 1., thump(250, 84, .13, .030)), (0, .4, air(.05, 2200, 9000, .05)), (.030, .30, body(.9, .6)), (.052, .4, zip_(.10, .3)))), .86)
    save(f'yoyo_flick_{i + 1}', room(mix(.16, (0, .8, body(.80, .35)), (.004, .5, air(.10, 2600, 8200, .15)))), .50)
for i in range(3):
    save(f'yoyo_catch_{i + 1}', room(mix(.20, (0, 1.2, smack()), (.002, .6, body(1.15, .4)), (.03, .22, body(.9, .4)))), .74)
    # 바인드: 줄이 한꺼번에 감기며 "촤르르륵-탁"
    save(f'yoyo_bind_snap_{i + 1}', room(mix(.52, (0, .9, twang(.14, 240)), (.01, 1.2, zip_(.30, .85, 1.3)), (.05, .5, air(.26, 700, 3800, .85)), (.31, 1.3, smack()), (.312, .9, body(1.1, .7)), (.33, .4, twang(.10, 170)))), .88)
    save(f'yoyo_string_{i + 1}', room(mix(.30, (0, 1.2, twang(.16, 230 + 20 * i)), (0, .5, zip_(.12, .2)), (.004, .4, body(.8, .5)))), .74)
    # 워크 더 독: 림이 바닥을 긁으며 튀는 잔 알갱이
    n = int(SR * .26); g = np.zeros(n); idx = rng.integers(0, n, 420); g[idx] = rng.normal(0, 1, 420) * rng.uniform(.2, 1, 420); rough = band(g, 900, 7000) * 2.4 + low(band(noise(.26), 120, 900), 900) * .30
    save(f'yoyo_grind_{i + 1}', room(mix(.32, (0, 1., rough[:n] * swell(.26, .35)), (.02, .35, body(1.2, .5)), (.13, .25, body(1.0, .5)))), .70)
    save(f'yoyo_part_{i + 1}', room(mix(.22, (0, .6, scrape(.05, .8)), (.05, 1., body(.85, .6)), (.056, .5, body(.7, .5)), (.10, .3, body(.7, .4)))), .66)
    save(f'yoyo_slam_{i + 1}', tail(mix(.80, (0, 1.5, thump(200, 42, .40, .095)), (0, 1.3, body(1.5)), (.002, .9, body(1.1)), (0, .9, low(noise(.35), 1100) * np.exp(-np.arange(int(SR * .35)) / (SR * .045)) * 2.), *[(.03 + rng.exponential(.10), rng.uniform(.08, .28), band(strike(.03, .6), 700, 5200) * 1.6) for _ in range(26)], (.05, .4, zip_(.25, .3))), .30, .11), .92)
for i in range(2):
    save(f'yoyo_burst_{i + 1}', tail(mix(.95, (0, 1.3, thump(220, 44, .38, .090)), (0, 1.1, twang(.16, 160)), (0, 1.0, zip_(.30, .08, 1.4)), (.004, 1.2, body(1.4)), (0, .9, air(.30, 700, 6500, .08)), *[(rng.exponential(.07), rng.uniform(.2, .6), twang(.10, rng.uniform(150, 330))) for _ in range(12)], (.10, .5, air(.55, 400, 2600, .2))), .32, .12), .92)
# 루핑: 줄이 두 바퀴 반을 돌며 귀 옆을 다섯 번 스친다
rev = mix(1.45, (0, .7, zip_(.22, .3)), (0, .5, air(.18, 500, 2600, .5)), *[(.10 + i * .245, .9 - .05 * abs(i - 2), air(.24, 420 + 60 * i, 2900 + 200 * i, .5)) for i in range(5)], *[(.16 + i * .245, .35, zip_(.14, .5)) for i in range(5)], (1.30, .8, smack()), (1.302, .4, body(1.1, .5)))
save('yoyo_looping', room(rev), .84)
# 슬립 고리: 2초. 베어링 알이 고르지 않게 구르는 바람 + 아주 가끔 튀는 알 소리. 앞뒤가 이어지게 원형으로 겹친다
sec = 2.0; n = int(SR * sec); k = int(SR * .2); m = n + k
hiss = band(rng.normal(0, 1, m), 2300, 6800) * .30 + band(rng.normal(0, 1, m), 700, 2000) * .22 + band(rng.normal(0, 1, m), 6800, 13000) * .10
slow = np.convolve(rng.normal(0, 1, m // 400 + 40), np.ones(9) / 9, 'same'); slow = np.interp(np.arange(m) / 400, np.arange(len(slow)), slow); hiss *= 1 + .55 * slow / np.max(np.abs(slow))
grit = np.zeros(m); at = 0
while at < m - 1: grit[int(at)] += rng.normal(0, 1) * rng.uniform(.2, 1); at += SR / 310 * rng.uniform(.6, 1.5)
hiss += resonate(grit, [(2900, .0012, 1), (4700, .0009, .8), (7600, .0006, .5)]) * 5
ramp = np.linspace(0, 1, k); loop = hiss[:n].copy(); loop[:k] = loop[:k] * np.sqrt(ramp) + hiss[n:n + k] * np.sqrt(1 - ramp)
x = high(loop, 60); x *= .60 / np.max(np.abs(x))
with tempfile.NamedTemporaryFile(suffix='.wav') as w: wavfile.write(w.name, SR, (x * 32767).astype(np.int16)); subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w.name, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', str(OUT / 'yoyo_sleep_loop.ogg')], check=True)
print('yoyo sounds ok', len(list(OUT.glob('*.ogg'))))
