"""카드 소리. 코팅된 종이가 손끝에서 튕기는 짧은 "탁"을 물리적으로 만들고, 부채·스프링·폭발은 그것을 수십 장씩 겹쳐 만든다."""
import pathlib, subprocess, numpy as np
from scipy.signal import butter, sosfilt, lfilter
SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/cardistry_deck/sounds"; OUT.mkdir(parents=True, exist_ok=True)
for old in OUT.glob('*.ogg'): old.unlink()
rng = np.random.default_rng(52)
def band(x, lo, hi, order=2): return sosfilt(butter(order, [lo, min(hi, SR * .47)], 'band', fs=SR, output='sos'), x)
def low(x, f, order=2): return sosfilt(butter(order, f, 'low', fs=SR, output='sos'), x)
def noise(sec): return rng.normal(0, 1, int(SR * sec))
def env(sec, attack, tau): t = np.arange(int(SR * sec)) / SR; return np.minimum(1, t / attack) * np.exp(-np.maximum(0, t - attack) / tau)
def resonate(hit, modes):
    out = np.zeros_like(hit)
    for f, tau, g in modes:
        r = np.exp(-1 / (tau * SR)); w = 2 * np.pi * f / SR; out += g * lfilter([(1 - r) * 2 * np.sin(w)], [1, -2 * r * np.cos(w), r * r], hit)
    return out
def mix(sec, *parts):
    out = np.zeros(int(SR * sec))
    for at, g, x in parts:
        i = int(at * SR)
        if i < len(out): n = min(len(x), len(out) - i); out[i:i + n] += g * x[:n]
    return out
def room(x, wet=.10):
    y = np.concatenate([x, np.zeros(int(SR * .04))])
    for ms, g in ((1.7, .34), (3.6, .24), (6.3, .18), (10.9, .12), (17.2, .07), (24.1, .05)): k = int(SR * ms / 1000); y[k:k + len(x)] += wet * 3 * g * x
    return y
def tail(x, sec, wet):
    n = int(SR * sec); ir = low(rng.normal(0, 1, n), 5200) * np.exp(-np.arange(n) / (n * .20)); ir /= np.sqrt((ir ** 2).sum())
    y = np.concatenate([x, np.zeros(n)]); y[:len(x) + n - 1] += wet * np.convolve(x, ir); return y
def save(name, x, peak=.85):
    x = x - low(x, 25); x = np.tanh(x / np.abs(x).max() * 1.25); x = x / np.abs(x).max() * peak
    if 'loop' not in name: k = min(len(x) // 4, 400); x[-k:] *= np.linspace(1, 0, k)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '5', str(OUT / f'{name}.ogg')], input=x.astype('float32').tobytes(), check=True)

def card(size=1.0, crisp=1.0, d=.045):
    """카드 한 장. 휘었던 종이가 펴지며 공기를 때리는 넓은 "탁" + 종이의 짧은 울림. 음정이 들리지 않게 감쇠를 1~4ms 로 둔다."""
    n = int(SR * d); hit = np.zeros(n); m = int(SR * rng.uniform(.0005, .0011)); hit[:m] = rng.normal(0, 1, m) * np.linspace(1, .2, m); k = int(SR * rng.uniform(.0012, .0028)); hit[k:k + m] += rng.normal(0, .5, m)
    modes = [(f / size * rng.uniform(.88, 1.12), t * size * rng.uniform(.8, 1.2), g * rng.uniform(.6, 1.2)) for f, t, g in ((480, .0048, .85), (920, .0038, 1), (1650, .0028, 1.1), (2700, .0020, .85), (4300, .0013, .50), (6800, .0009, .28), (10000, .0006, .14))]
    return resonate(hit, modes) * 26 + band(noise(d), 2200, 9500) * env(d, .0004, .0040) * .13 * crisp

def rustle(sec, lo=1500, hi=9000):
    """종이끼리 스치는 사각거림: 고르지 않은 알갱이"""
    n = int(SR * sec); g = np.zeros(n); at = 0.0
    while at < n - 1: g[int(at)] += rng.normal(0, 1); at += rng.exponential(SR / 3200)
    return band(g, lo, hi) * .9 + band(noise(sec), lo, hi) * .10

def run(n, sec, curve=1.0, g0=.4, g1=1.0, size=1.0, jitter=.5):
    """카드 n장이 차례로 넘어간다. curve > 1 이면 뒤로 갈수록 촘촘하다"""
    out = []
    for i in range(n):
        t = (i / n) ** (1 / curve) * sec + rng.uniform(-.5, .5) * jitter * sec / n
        out.append((max(0, t), (g0 + (g1 - g0) * i / n) * rng.uniform(.6, 1.1), card(size * rng.uniform(.9, 1.12))))
    return out

def swell(sec, up=.5): t = np.linspace(0, 1, int(SR * sec)); return np.where(t < up, (t / up) ** 1.5, ((1 - t) / (1 - up)) ** 1.3)
def air(sec, lo, hi, up=.4): return band(noise(sec), lo, hi) * swell(sec, up)
def thump(f0, f1, sec, tau): t = np.arange(int(SR * sec)) / SR; f = f1 + (f0 - f1) * np.exp(-t / (tau * .5)); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.minimum(1, t / .001) * np.exp(-t / tau)

for i in range(5):
    save(f'card_snap_{i + 1}', room(mix(.12, (0, .35, card(.8)), (.004, .30, rustle(.02)), (.018, 1.0, card(1.05, 1.3)), (.0195, .5, card(.9)))), .72)
    # 베임: 카드 모서리가 스치는 날카로운 바람 + 두세 장이 맞는 "타닥"
    save(f'card_hit_{i + 1}', room(mix(.30, (0, .75, air(.085, 2600, 9500, .35)), (.022, 1.1, card(1.15)), (.027, .9, card(.95)), (.036, .55, card(1.0)), (.022, .55, thump(240, 95, .10, .024)), (.055, .35, card(.9)), (.05, .25, rustle(.10) * swell(.10, .1)))), .82)
    save(f'card_land_{i + 1}', room(mix(.14, (0, 1.0, card(1.25)), (.0015, .5, thump(330, 150, .05, .010)), (.012, .30, card(.85)), (.026, .14, card(.8)))), .66)
for i in range(4):
    save(f'card_fan_{i + 1}', room(mix(.46, (0, .30, air(.36, 900, 4200, .45)), (.01, .5, rustle(.27) * swell(.27, .65)), *run(34, .25, 1.5, .25, .85, .95), (.268, 1.2, card(1.2, 1.4)), (.272, .8, card(1.0)))), .82)
for i in range(3):
    # 리플 셔플: 두 뭉치가 맞물려 떨어지고, 브리지로 쏟아진 뒤 탁 치는 소리
    save(f'card_shuffle_{i + 1}', room(mix(.62, *run(30, .26, 1.25, .35, .8, 1.05), (.0, .28, rustle(.28) * swell(.28, .5)), *[(.29 + t, g * .55, c) for t, g, c in run(24, .16, .8, .7, .5, .9)], (.47, .8, thump(210, 110, .07, .016)), (.47, 1.3, card(1.3, .8)), (.474, .9, card(1.1)))), .80)
    save(f'card_burst_{i + 1}', tail(mix(.80, (0, 1.2, thump(190, 48, .34, .085)), (0, .8, low(noise(.4), 1300) * env(.4, .001, .055) * 2), (0, .7, air(.20, 1600, 9000, .06)), *[(rng.exponential(.045), rng.uniform(.5, 1.1), card(rng.uniform(.9, 1.3))) for _ in range(46)], *[(.10 + rng.uniform(0, .55), rng.uniform(.12, .40), card(rng.uniform(.8, 1.1))) for _ in range(26)]), .30, .10), .92)
    save(f'sybil_burst_{i + 1}', tail(mix(.62, (0, 1.4, thump(230, 52, .36, .090)), (0, .8, air(.16, 1200, 7500, .05)), *[(rng.exponential(.028), rng.uniform(.6, 1.2), card(rng.uniform(1.0, 1.4))) for _ in range(38)], *[(.10 + rng.uniform(0, .30), rng.uniform(.10, .30), card(.9)) for _ in range(12)]), .28, .11), .92)
for i in range(2):
    save(f'card_curtain_{i + 1}', room(mix(.62, (0, 1.2, card(1.4)), (.003, .9, card(1.2)), (0, .6, thump(260, 90, .12, .030)), (.03, .9, air(.34, 500, 3000, .25)), *[(.03 + t, g, c) for t, g, c in run(58, .26, .75, 1.0, .35, 1.05)], (.03, .5, rustle(.40) * swell(.40, .2)))), .90)
    save(f'card_anaconda_{i + 1}', room(mix(.72, (0, .9, air(.62, 260, 1900, .55) * (1 + .5 * np.sin(np.linspace(0, 5 * np.pi, int(SR * .62))))), *run(80, .50, 1.35, .30, .85, 1.1), (0, .45, rustle(.60) * swell(.60, .7)))), .86)

# 스프링 고리: 1.5초, 초당 40장. 앞뒤가 이어지게 원형으로 겹친다. 두 뭉치로 나뉘어 "촤라라락" 하는 물결이 생긴다
sec = 1.5; n = int(SR * sec); loop = np.zeros(n)
def around(at, g, x):
    i = int(at * SR) % n; idx = (i + np.arange(len(x))) % n; np.add.at(loop, idx, g * x)
for i in range(60):
    t = i / 60 * sec + rng.uniform(-.30, .30) * sec / 60; wave = .78 + .22 * np.sin(2 * np.pi * 3 * i / 60)
    around(t, wave * rng.uniform(.75, 1.1), card(rng.uniform(.92, 1.12), 1.1)); around(t + rng.uniform(.004, .009), .35 * wave, card(.85))
r = rustle(sec + .1); k = int(SR * .1); r[:k] = r[:k] * np.linspace(0, 1, k) + r[n:n + k] * np.linspace(1, 0, k); loop += .34 * r[:n]
a = band(noise(sec + .1), 700, 3200); a[:k] = a[:k] * np.linspace(0, 1, k) + a[n:n + k] * np.linspace(1, 0, k); loop += .10 * a[:n]
save('card_spring_loop', loop, .74)

save('card_ready', tail(mix(.95, *run(30, .34, 1.3, .2, .8, .95), (.355, 1.3, card(1.3, 1.2)), (.359, .9, card(1.1)), (.355, .5, thump(200, 105, .10, .022)), (.36, .30, air(.40, 5200, 12500, .08))), .40, .16), .80)
# 시빌: 다섯 묶음이 탁·탁·탁·탁·탁 갈라지고, 회전하는 바람이 점점 빨라진다
spin = np.arange(int(SR * 1.15)) / SR; whirl = band(noise(1.15), 380, 2400) * (.55 + .45 * np.sin(2 * np.pi * (3.2 * spin + 3.0 * spin ** 2))) * np.minimum(1, spin / .25) * np.where(spin > .95, (1.15 - spin) / .2, 1)
save('sybil_flourish', tail(mix(1.35, *[(.035 + i * .058, .8 + .1 * i, card(1.35 - .06 * i, 1.2)) for i in range(5)], *[(.039 + i * .058, .55, card(1.1)) for i in range(5)], (.14, 1.0, whirl), *[(.32 + t, g * .6, c) for t, g, c in run(70, .84, 1.7, .25, 1.0, 1.0)], (.3, .3, rustle(.85) * swell(.85, .85))), .35, .12), .90)
print('card sounds ok', len(list(OUT.glob('*.ogg'))))
