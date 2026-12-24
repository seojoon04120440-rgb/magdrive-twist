"""여섯 무기의 소리를 실제 녹음으로 만든다.

원본은 모두 CC0(퍼블릭 도메인) 녹음이고 tools/foley/ 에 들어 있다. 출처는 SOUNDS.md 참고.
여기서 하는 일은 자르기·음높이·겹치기·공간감뿐이고, 새로 합성하는 파형은 없다.

    python3 tools/gen_sounds.py [무기 이름]     # 인자가 없으면 전부
"""
import functools, pathlib, subprocess, sys, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.ndimage import maximum_filter1d, uniform_filter1d
from scipy.signal import butter, sosfiltfilt

SR = 44100
ROOT = pathlib.Path(__file__).resolve().parent
FOLEY = ROOT / 'foley'
ASSETS = ROOT.parent / 'src/main/resources/assets'
PACK = dict(K='kitchen_knives', W='organic_wooshes', M='smol_mechanisms', R='rubiks_cube', B='books_paper_writing', T='toolbox', C='kenney_casino', I='kenney_impact',
            G='kenney_rpg', P='cc0_rpg', S='cc0_sfx', N='cc0_wood_metal', L='cc0_slime', X='paper_cutter', D='karoryfer_drums', V='sgossner_percussion', H='kenney_sax')
USED = set()
rng = np.random.default_rng(160)
only = next((a for a in sys.argv[1:] if not a.startswith('-')), None)


# ------------------------------------------------------------------ 도구

@functools.lru_cache(None)
def load(name):
    pack, file = name.split(':')
    path = next((FOLEY / PACK[pack]).glob(file + '.*'))
    USED.add(path)
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', str(path), '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(float)

def filt(x, kind, f): return sosfiltfilt(butter(2, f, kind, fs=SR, output='sos'), x, padlen=min(len(x) - 1, 200))

def quiet(x, floor=-34):
    """녹음실 잡음을 눌러 준다: 기준보다 작은 부분만 더 작게"""
    e = np.sqrt(np.maximum(0, uniform_filter1d(maximum_filter1d(x * x, 260), 500))); t = e.max() * 10 ** (floor / 20)
    return x * np.minimum(1, e / (t + 1e-12)) ** 1.6

def clip(name, at=0., d=.2, rate=1., hp=70, lp=None, tail=.45, soft=0., gate=True):
    """녹음 한 토막. at/d 는 원본 시각(초), rate 는 재생 속도(음높이), tail 은 끝에서 사라지는 비율, soft 는 앞을 부드럽게 여는 시간"""
    x = load(name); a = max(0, int((at - .002) * SR)); x = x[a:a + int(d * SR)].copy()
    if gate: x = quiet(x)
    if hp: x = filt(x, 'high', hp)
    if lp: x = filt(x, 'low', min(lp, SR * .45))
    n = max(8, int(len(x) / rate)); x = np.interp(np.linspace(0, len(x) - 1, n), np.arange(len(x)), x)
    k = max(2, int(max(.0008, soft) * SR)); x[:k] *= np.linspace(0, 1, k) ** (1 if soft else .5)
    k = max(2, int(n * tail)); x[-k:] *= np.cos(np.linspace(0, np.pi / 2, k)) ** 2
    return x / (np.abs(x).max() + 1e-9)

def mix(*parts):
    n = max(int(at * SR) + len(x) for at, g, x in parts); out = np.zeros(n)
    for at, g, x in parts: i = int(at * SR); out[i:i + len(x)] += g * x
    return out

def room(x, sec=.12, wet=.10):
    """작은 방의 반사. 소리가 마른 스튜디오가 아니라 옆에서 나는 것처럼 들린다"""
    n = int(SR * sec); ir = rng.normal(0, 1, n) * np.exp(-np.arange(n) / (n * .19)); ir = filt(filt(ir, 'high', 300), 'low', 6000); ir[:int(SR * .004)] = 0
    ir /= np.sqrt((ir ** 2).sum()); y = np.concatenate([x, np.zeros(n)]); m = len(x) + n - 1
    size = 1 << (m - 1).bit_length(); y[:m] += wet * np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:m]; return y

def loudness(x): w = min(len(x), int(SR * .035)); return np.sqrt(uniform_filter1d(x * x, w).max())

def hold(name, a, b, sec, rate):
    """한 음의 고른 부분을 겹쳐 이어 길게 분다. 앞은 밀어 올리고 끝은 처진다 (기적 소리)"""
    x = load(name)[int(a * SR):int(b * SR)]; x = x / np.abs(x).max(); n = len(x); f = n // 3; w = np.linspace(0, 1, f); y = x.copy()
    while len(y) < sec * SR * rate * 1.1 + n: y[-f:] = y[-f:] * np.sqrt(1 - w) + x[:f] * np.sqrt(w); y = np.concatenate([y, x[f:]])
    m = int(sec * SR); t = np.arange(m) / SR; v = rate * (1 - .10 * np.exp(-t / .07) - .13 * np.clip((t - sec + .28) / .28, 0, 1) ** 2 + .004 * np.sin(2 * np.pi * 5.5 * t)); y = np.interp(np.cumsum(v), np.arange(len(y)), y)
    y *= np.clip(t / .05, 0, 1) * np.clip((sec - t) / .22, 0, 1) ** .7; return y

def whistle():
    def blow(sec): return mix((0, .8, hold('H:sax13', .16, .62, sec, 1.5)), (.01, .7, hold('H:sax13', .16, .62, sec, 1.79)), (.02, .6, hold('H:sax13', .16, .62, sec, 2.24)), (0, .35, clip('V:susCymb1-cresc-Long', 1.6, sec, 1., hp=1800, soft=.05, tail=.3, gate=False)))
    x = mix((0, .9, blow(.42)), (.62, 1., blow(1.35))); n = int(SR * 1.1); far = rng.normal(0, 1, n) * np.exp(-np.arange(n) / (n * .24)); far = filt(filt(far, 'high', 300), 'low', 3800); far /= np.sqrt((far ** 2).sum())
    y = np.concatenate([x, np.zeros(n)]); m = len(y) + n; return y + .45 * np.fft.irfft(np.fft.rfft(y, m) * np.fft.rfft(far, m), m)[:len(y)]

rows = []
def save(ns, name, x, loud=-13., peak=.93, loop=False):
    """loud: 가장 큰 35ms 구간의 크기(dB). 넘치는 봉우리는 부드럽게 눌러 찢어지지 않게 한다"""
    x = np.asarray(x, float)
    if not loop: x = filt(np.concatenate([x, np.zeros(200)]), 'high', 38)
    g = 10 ** (loud / 20) / loudness(x); g = min(g, 2.4 * peak / np.abs(x).max()); x = x * g
    over = np.abs(x) > peak * .7; x[over] = np.sign(x[over]) * peak * (.7 + .3 * np.tanh((np.abs(x[over]) / peak - .7) / .3))
    if not loop:
        live = np.nonzero(np.abs(x) > .0012)[0]; x = x[:live[-1] + 1]; k = min(len(x), 500); x[-k:] *= np.linspace(1, 0, k)
    out = ASSETS / ns / 'sounds' / f'{name}.ogg'; out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav') as w:
        wavfile.write(w.name, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w.name, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '6', str(out)], check=True)
    rows.append((ns, name, len(x) / SR, 20 * np.log10(loudness(x)), np.abs(x).max()))

def weave(x, n):
    """이음매 없는 반복: 끝과 처음을 같은 힘으로 겹친다"""
    k = len(x) - n; t = np.linspace(0, np.pi / 2, k); y = x[:n].copy(); y[:k] = y[:k] * np.sin(t) + x[n:n + k] * np.cos(t); return y

def grains(x, sec, size=.07):
    """고른 질감: 녹음 여기저기서 짧은 조각을 떼어 겹겹이 이어 한결같은 소리로 만든다. 처음과 끝은 저절로 이어진다"""
    n = int(sec * SR); m = int(size * SR); out = np.zeros(n); w = np.hanning(m); hop = m // 4
    for k in range(n // hop):
        a = rng.integers(0, len(x) - m); g = x[a:a + m]; g = g / (np.sqrt((g ** 2).mean()) + 1e-6) * w; i = (k * hop + rng.integers(0, hop)) % n; e = min(m, n - i); out[i:i + e] += g[:e]; out[:m - e] += g[e:]
    return out

def turns(x, count, lo=.06, hi=.2):
    """돌아가는 녹음에서 한 바퀴 길이를 재어 딱 count 바퀴만큼만 이음매 없이 자른다"""
    e = uniform_filter1d(np.abs(x), 400); e = e - e.mean(); a = [float((e[:-k] * e[k:]).mean()) for k in range(int(lo * SR), int(hi * SR), 40)]; period = int(lo * SR) + 40 * int(np.argmax(a)); n = period * count
    return weave(x[:min(len(x), n + period // 2)], n)

def clean(ns):
    if only and only != ns: return False
    for old in (ASSETS / ns / 'sounds').glob('*.ogg'):
        if not old.name.startswith('music_'): old.unlink()
    return True

def j(a, b): return rng.uniform(a, b)


# ------------------------------------------------------------------ 발리송: 진짜 칼날과 스프링 칼, 가위, 걸쇠

BLADE = [('M:Spring Loaded Blade 1', .026), ('M:Spring Loaded Blade 2', .012), ('M:Spring Loaded Blade 3', .002), ('M:Spring Loaded Blade 5', .004), ('M:Spring Loaded Blade 4', .136)]
def handle(i, d=.11, rate=1., **k): n, at = BLADE[i % 5]; return clip(n, at, d, rate, hp=160, **k)          # 강철 핸들이 핀을 때림
def ring(i, d=.10, rate=1., **k): return clip(('K:Big Knife - Tap 2', 'K:Big Knife - Tap 1')[i % 2], 0, d, rate, hp=900, tail=.85, **k)   # 칼날이 짧게 운다
def latch(i, rate=1.): n, at = (('N:keys_01', .110), ('N:keys_04', .080), ('N:metal_spring_01', .048), ('N:keys_02', .068))[i % 4]; return clip(n, at, .06, rate, hp=1500, lp=12000)
def body(i, d=.09, rate=1.): n, at = (('G:metalLatch', .040), ('P:lock_02', .056), ('N:hammer_04', .006), ('S:hit_02', .026))[i % 4]; return clip(n, at, d, rate, hp=130)
def swish(i, rate=1., d=.24, **k): n = ('W:Swish 1', 'W:Swish 4', 'W:Swish 6', 'W:Classic Swish 2', 'W:Swish 2', 'W:Classic Swish 1')[i % 6]; return clip(n, 0, d, rate, hp=k.pop('hp', 250), **k)
def shing(rate=1., d=.22): return clip('K:Small Knife - Unsheath 2', .365, d, rate, hp=1400, tail=.8)

if clean('flipping_balisong'):
    ns = 'flipping_balisong'
    for i in range(5):
        # 찰-칵: 핸들이 떠나며 스치고, 핀을 때리고, 반대쪽 핸들이 따라 닿고, 걸쇠가 달그락
        gap = .052 + .007 * i
        save(ns, f'balisong_flip_{i + 1}', room(mix((0, .22, clip('M:Jagged Scissors 2', .068, .035, 1.1, hp=900)), (.014, 1., handle(i, .10, 1.02 + .03 * (i % 3))), (.014, .42, ring(i, .085, 1.05 - .03 * i)), (.015, .35, body(0, .05, 1.15)),
            (.014 + gap, .46, handle(i + 2, .08, 1.14)), (.016 + gap, .16, ring(i + 1, .06, 1.12)), (.034 + gap, .13, latch(i, 1.05))), .10, .08), -14.5)
    for i in range(3):
        # 두 핸들이 차례로 맞물리고 걸쇠가 잠긴다
        save(ns, f'balisong_open_snap_{i + 1}', room(mix((0, .30, clip('M:Jagged Scissors 1', .110, .05, 1.05, hp=700)), (.032, .62, handle(i + 1, .09, 1.06)), (.078, 1., handle(i + 3, .16, .93)), (.078, .75, body(i % 2, .11, .92)), (.079, .55, ring(i, .16, .94)), (.079, .5, clip('T:Click 1', .004, .06, .9, hp=140)),
            (.118 + .006 * i, .30, clip('G:metalClick', .267, .05, 1.1, hp=600)), (.135, .14, latch(i + 1))), .14, .10), -12.)
        # 채찍처럼 뿌리며 연다
        save(ns, f'balisong_whip_{i + 1}', room(mix((0, .8, swish(i, .92, .30)), (.050, 1., handle(i, .12, .98)), (.050, .6, body(1, .10, .95)), (.052, .55, shing(1. + .05 * i, .30)), (.060, .9, clip(('W:Slash', 'W:Classic Swish 3', 'W:Swish 3')[i], 0, .32, .95, hp=300)), (.052, .4, ring(i, .20, .9)), (.135, .22, handle(i + 1, .08, 1.15))), .22, .12), -11.5)
        # 역수로 내리찍는다: 살에 박히는 둔탁함 + 날이 스치는 결
        save(ns, f'balisong_stab_{i + 1}', room(mix((0, 1., clip(f'I:impactPunch_heavy_00{i}', .014, .24, .92, hp=45)), (0, .85, clip('G:knifeSlice2', .014, .20, .84, hp=300)), (.002, .5, handle(i, .10, .86)), (.004, .45, clip('L:slime_12', .066, .10, .9, hp=300, lp=7000)), (.010, .22, shing(.9, .16)), (.070, .25, handle(i + 2, .07, 1.0))), .14, .10), -11.)
    for i in range(4):
        # 칼날로 받아 낸다: 두 날이 부딪히고 끝까지 갈리며 떨어진다
        hit = (('N:metal_hit_02', .006), ('N:metal_hit_05', .016), ('N:metal_hit_04', .020), ('N:hammer_01', .022))[i]
        save(ns, f'balisong_parry_{i + 1}', room(mix((0, .8, clip('K:Big Knife - Tap 1', 0, .42, 1. - .04 * i, hp=1500, tail=.97)), (.001, 1., clip('K:Big Knife - Tap 2', 0, .46, .90 + .05 * i, hp=500, tail=.95)), (0, .85, clip(hit[0], hit[1], .26, 1., hp=200, tail=.8)), (0, .55, clip(f'I:impactPlate_heavy_00{i}', 0, .16, 1.05, hp=80)),
            (.012, .50, clip(('K:Big Knife - Scrape 6', 'K:Big Knife - Scrape 7')[i % 2], .004, .34, 1.04 + .05 * i, hp=1200, tail=.85)), (.004, .35, handle(i, .10, .95)), (.16, .10, clip('N:metal_falling_02', .21, .20, 1.2, hp=2500))), .34, .16), -11.)
        # 칼날이 공기를 가른다
        save(ns, f'balisong_slash_{i + 1}', room(mix((0, 1., swish(i, 1.22 + .05 * i, .26)), (.008, .55, clip('W:Slash', 0, .15, 1.35 + .06 * i, hp=900)), (.020, .16, shing(1.2 + .06 * i, .15))), .10, .07), -17.)
        # 베인다: 사각 + 짧은 타격
        save(ns, f'balisong_hit_{i + 1}', room(mix((0, 1., clip(('G:knifeSlice2', 'G:knifeSlice')[i % 2], (.014, .080)[i % 2], .17, 1.12 - .04 * i, hp=350)), (0, .75, clip(f'I:impactPunch_medium_00{i}', .016, .13, 1.15, hp=60)), (.004, .35, clip(('X:Cut Paper 2', 'X:Dry Cut 3')[i % 2], (.030, .245)[i % 2], .10, .95, hp=700)), (.002, .25, handle(i, .06, 1.12)), (.002, .25, clip('L:slime_07', .046, .06, 1.1, hp=500, lp=8000))), .11, .08), -12.5)


# ------------------------------------------------------------------ 큐브: 진짜 큐브 돌리는 소리 (작은 큐브 + 큰 큐브)

TURN = [('R:Small Cube - Twist 1', .000, .13), ('R:Small Cube - Twist 12', 0, .11), ('R:Big Cube - Twist 11', .488, .12), ('R:Small Cube - Twist 13', .040, .12), ('R:Big Cube - Twist 12', .526, .13),
        ('R:Big Cube - Twist 9', .030, .12), ('R:Small Cube - Twist 9', 0, .13), ('R:Small Cube - Twist 14', .022, .12), ('R:Big Cube - Twist 5', .058, .12), ('R:Small Cube - Twist 5', .002, .12), ('R:Small Cube - Twist 11', .003, .12)]
def turn(i, rate=1., **k): n, a, d = TURN[i % len(TURN)]; return clip(n, a, d, rate, hp=k.pop('hp', 170), **k)
def lock(i, rate=1.): n, a = (('R:Big Cube - Click 1', 0), ('R:Big Cube - Drop 1', 0), ('R:Small Cube - Drop 3', .046), ('R:Small Cube - Drop 1', .026), ('R:Small Cube - Drop 2', .020))[i % 5]; return clip(n, a, .12, rate, hp=120)   # 조각이 자석으로 딱 맞물림
def flurry(n, sec, g0=.4, g1=.8, start=0, rate=1.05): return [(sec * (k / n) ** .85, g0 + (g1 - g0) * k / n, turn(start + k * 3, rate * j(.95, 1.12))) for k in range(n)]
def thud(i=0, rate=1., d=.40): return clip(f'I:impactSoft_heavy_00{i % 5}', 0, d, rate, hp=36, tail=.7)
def boom(rate=.8): return clip('T:Big Thump', .470, .42, rate, hp=36, tail=.7)
def rattle(i=0, d=.45, rate=1.): return clip(('R:Small Cube - Squeeze 2', 'R:Small Cube - Squeeze 1')[i % 2], .29 + .2 * i, d, rate, hp=300)

if clean('magdrive_twist'):
    ns = 'magdrive_twist'
    for kind, rate, tune in (('wrist', .98, 0), ('flick', 1.16, 1), ('slice', .88, 3)):
        for i in range(5):
            dry = mix((0, 1., turn(tune + i * 2, rate * (1 + .025 * (i - 2)))), (.040, .45, lock(i, rate * 1.05)), (.008, .30, clip('R:Small Cube - Squeeze 1', .19 + .11 * i, .07, rate, hp=900)))
            silk = mix((0, .9, turn(tune + i * 2, rate * (.97 + .02 * (i - 2)), lp=4600, soft=.004)), (.042, .55, lock(i, rate, )), (0, .16, clip('X:Caress Paper', .10 + .06 * i, .09, 1., hp=900, lp=6000, soft=.02)))
            save(ns, f'turn_{kind}_dry_{i + 1}', room(dry, .08, .06), -16.); save(ns, f'turn_{kind}_silk_{i + 1}', room(silk, .08, .06), -17.5)
    for i in range(3):
        save(ns, f'twist_light_{i + 1}', room(mix((0, .55, swish(i, 1.05, .30)), (.010, .55, turn(i, 1.1)), (.085, .75, turn(i + 4, 1.05)), (.135, 1., lock(i + 1, 1.05))), .12, .08), -14.)
        save(ns, f'twist_heavy_{i + 1}', room(mix((0, .85, swish(i + 3, .78, .42, hp=140)), (.030, .6, turn(i + 2, .85)), (.150, 1., lock(1 + i, .82)), (.150, .75, thud(i, 1.05, .28)), (.205, .45, turn(i + 6, .95))), .16, .10), -12.5)
        save(ns, f'twist_finish_{i + 1}', room(mix((0, .8, clip('W:Combo 1', 0, .60, .92, hp=150)), *flurry(6, .24, .3, .6, i), (.270, 1., thud(i, .82)), (.270, .8, boom(.95)), (.270, .95, lock(1, .78)), (.274, .7, lock(2, .9)), (.310, .40, rattle(i % 2, .32, 1.05))), .30, .13), -10.5)
        save(ns, f'snap_hit_{i + 1}', room(mix((0, 1., lock(i + 1, .92)), (0, .7, clip(f'I:impactPunch_medium_00{i}', .016, .15, 1.05, hp=55)), (.006, .5, turn(i + 5, 1.05)), (.052, .25, lock(i + 3, 1.15))), .11, .09), -12.5)
        save(ns, f'gear_tick_{i + 1}', room(mix((0, 1., clip(('M:Click Button 1', 'M:Click Button 2', 'M:Click Button 3')[i], (.170, .152, .000)[i], .05, .95, hp=250)), (0, .35, lock(0, 1.1))), .05, .05), -18.)
    for i in range(4):
        save(ns, f'cfop_f2l_{i + 1}', room(mix((0, .7, turn(i * 2, 1.05)), (.030, 1., lock(1 + i % 4, .88)), (.030, .7, thud(i, 1.15, .30)), (.080, .45, turn(i * 2 + 1, 1.12))), .28, .13), -11.5)
    for i in range(2): save(ns, f'cfop_solve_{i + 1}', room(mix((0, .8, turn(4 + i, 1.0)), (.028, 1., lock(1 + i * 2, .95)), (.030, .4, clip('N:lock_open_01', .479, .10, 1., hp=300)), (.030, .5, clip('B:Hardcover Tap 2', 0, .10, 1., hp=60))), .14, .10), -13.)
    save(ns, 'pulse', room(mix((0, 1., thud(2, .75)), (.010, .6, swish(2, .72, .42, hp=120)), *[(.02 + k * .017, .55 - .05 * k, turn(k * 2, 1.05 + .03 * k)) for k in range(7)]), .26, .12), -13.)
    save(ns, 'chain', room(mix((0, .5, swish(0, 1.1, .30)), *[(k * .055, .85 - .13 * k, turn(k * 3 + 1, 1.15 + .04 * k)) for k in range(4)]), .14, .09), -15.)
    save(ns, 'rod_switch', room(mix((0, .7, clip('T:Metal Hinge 2', .036, .07, 1.05, hp=400)), (.055, 1., clip('T:Click 2', .004, .06, 1., hp=200)), (.058, .5, lock(0, .95))), .08, .07), -15.5)
    save(ns, 'lube', room(mix((0, 1., clip('L:slime_05', .020, .34, 1.02, hp=150, lp=6500)), (.10, .5, clip('L:slime_02', .032, .20, 1.1, hp=200, lp=6000)), (.34, .55, turn(6, .95, lp=4500)), (.44, .6, turn(3, 1.0, lp=4500)), (.475, .5, lock(2))), .10, .07), -17.)
    save(ns, 'tune_open', room(mix(*[(.024 * k + j(0, .005), .35 + .06 * k, turn(k * 3, 1.05 + .03 * k)) for k in range(7)], (.205, 1., lock(1, .85)), (.207, .5, clip('T:Click 1', .004, .06, .85, hp=150))), .12, .08), -15.)
    save(ns, 'look_ahead', room(mix((0, .5, clip('W:Swish 5', 0, .32, 1.0, hp=300)), (0, .55, turn(1, 1.2)), (.095, .8, turn(6, 1.05)), (.150, .6, lock(3, 1.1))), .30, .14), -15.)
    save(ns, 'charged', room(mix(*flurry(12, .55, .25, .85, 2, 1.0), (.560, 1., lock(1, .76)), (.560, .75, thud(1, .95)), (.562, .6, clip('N:lock_open_01', .479, .14, .9, hp=250))), .32, .13), -12.5)
    save(ns, 'cfop_cross', room(mix((0, .75, clip('W:Swish 3', 0, .45, .72, hp=120)), (.225, 1., thud(3, .74)), (.225, .8, boom(.85)), (.225, .9, lock(1, .72)), (.232, .7, lock(4, .85)), (.260, .35, rattle(0, .30))), .40, .15), -10.5)
    save(ns, 'cfop_oll', room(mix((0, .85, clip('W:Combo 1', .02, .56, 1.0, hp=180)), *flurry(9, .20, .25, .55, 1, 1.15), (.205, 1., lock(1, .84)), (.205, .75, thud(4, .92)), (.215, .5, lock(3))), .38, .15), -11.)
    save(ns, 'cfop_pll', room(mix((0, .8, clip('W:Swish 1', 0, .34, .95, hp=200)), (.080, .7, turn(2, 1.05)), (.140, .8, turn(7, 1.0)), (.200, 1., lock(1, .9)), (.200, .55, thud(0, 1.1, .25))), .30, .13), -12.)
    # 큐브가 통째로 터진다: 낮은 쿵, 조각이 사방으로 튀며 굴러 떨어짐
    save(ns, 'cfop_burst', room(mix((0, 1.2, thud(0, .55, .5)), (0, 1., boom(.62)), (0, .7, clip('S:slam_02', .040, .55, .7, hp=40)), (0, 1., lock(1, .66)), (.004, .8, lock(2, .78)), (.010, .7, rattle(1, .5, .95)), (.0, .5, clip('W:Swish 3', 0, .6, .6, hp=100)),
        *[(.06 + .75 * k / 22 + j(0, .03), .60 * (1 - k / 26) * j(.5, 1), (lock if k % 2 else turn)(k, j(.9, 1.3))) for k in range(22)]), .70, .20), -9.5)
    save(ns, 'crossover', room(mix((0, .8, clip('W:Swish 6', 0, .30, 1.05, hp=250)), (.055, .45, turn(2, 1.15)), (.105, .65, turn(5, 1.05)), (.165, 1., clip('T:Good Thunk', 0, .30, .95, hp=60)), (.165, .75, lock(1, .85)), (.167, .5, clip('G:metalLatch', .040, .10, .95, hp=200)), (.190, .35, swish(1, .9))), .34, .14), -11.5)
    save(ns, 'anchor', room(mix(*[(.024 * k + j(0, .008), .6, turn(k, j(.8, .95))) for k in range(7)], (0, .9, thud(1, .8)), (.10, .55, clip('W:Swish 3', 0, .60, .55, hp=90, soft=.12)), (.42, .5, clip('W:Classic Swish 3', 0, .48, .62, hp=90, soft=.1)), (.86, 1., lock(1, .75)), (.86, .7, thud(2, 1.0, .3))), .36, .14), -12.)


# ------------------------------------------------------------------ 카드: 진짜 카드 넘기고 펴고 섞는 소리

PLACE = [('C:cardPlace1', .156), ('C:cardPlace2', .194), ('C:cardPlace3', .451), ('C:cardPlace4', .315)]
SLIDE = [('C:cardSlide1', .150), ('C:cardSlide2', .062), ('C:cardSlide3', .074), ('C:cardSlide4', .100), ('C:cardSlide5', .120), ('C:cardSlide7', .333), ('C:cardSlide8', .255)]
def card(i, rate=1., d=.10): n, a = PLACE[i % 4]; return clip(n, a, d, rate, hp=130)
def slide(i, rate=1., d=.14): n, a = SLIDE[i % 7]; return clip(n, a - .02, d, rate, hp=160)
def shove(i, rate=1., d=.30): n, a = (('C:cardShove1', .118), ('C:cardShove2', .200), ('C:cardShove3', .115), ('C:cardShove4', .180))[i % 4]; return clip(n, a, d, rate, hp=160)
def fan(i, rate=1.): return clip('C:cardFan1', .14, .42, rate, hp=160, tail=.25) if i % 2 == 0 else clip('C:cardFan2', .68, .50, rate, hp=160, tail=.25)
def riffle(i, rate=1., d=.45): n, a = (('C:cardShuffle', .515), ('C:cardShuffle', .940), ('C:cardShuffle', 1.38))[i % 3]; return clip(n, a, d, rate, hp=160, tail=.25)

if clean('cardistry_deck'):
    ns = 'cardistry_deck'
    for i in range(5):
        save(ns, f'card_snap_{i + 1}', room(mix((0, .5, slide(i, 1.25, .08)), (.018, 1., card(i, 1.08 + .03 * i))), .07, .06), -16.5)
        save(ns, f'card_hit_{i + 1}', room(mix((0, 1., card(i, .98)), (0, .65, clip(f'I:impactPunch_medium_00{i}', .016, .12, 1.25, hp=80)), (.002, .7, clip(('X:Cut Paper 2', 'X:Dry Cut 3')[i % 2], (.030, .245)[i % 2], .14, 1.1, hp=500)), (.004, .45, slide(i + 2, 1.2))), .11, .08), -13.)
        save(ns, f'card_land_{i + 1}', room(mix((0, .6, slide(i + 1, 1.15, .09)), (.022, 1., card(i + 1, .95, .09))), .08, .07), -17.)
    for i in range(4): save(ns, f'card_fan_{i + 1}', room(mix((0, 1., fan(i, (1.05, 1.12, .95, 1.0)[i])), (.37, .6, card(i, 1.05))), .10, .07), -15.)
    for i in range(3):
        save(ns, f'card_shuffle_{i + 1}', room(mix((0, 1., riffle(i, 1.02)), (.44, .75, slide(i, .95)), (.48, .7, card(i, .9))), .10, .07), -14.5)
        save(ns, f'sybil_burst_{i + 1}', room(mix((0, .9, swish(i, .88, .34)), (.020, 1., shove(i, 1.05)), (.022, .8, clip(f'I:impactPunch_heavy_00{i}', .014, .24, 1.05, hp=50)), (.025, .7, card(i, .9)), (.090, .55, fan(i, 1.25))), .26, .12), -11.5)
        save(ns, f'card_burst_{i + 1}', room(mix((0, 1., thud(i, .82)), (0, .6, boom(.95)), (0, .9, shove(i, .9)), (.02, .8, riffle(i, 1.1)), (.10, .5, fan(i + 1, 1.15)), *[(.16 + .40 * k / 12 + j(0, .03), .42 * (1 - k / 15), slide(k, j(1., 1.35), .10)) for k in range(12)]), .34, .13), -10.5)
    for i in range(2):
        save(ns, f'card_curtain_{i + 1}', room(mix((0, .75, clip('W:Swish 3', 0, .5, .95, hp=200)), (.015, 1., fan(i, 1.18)), (.16, .5, clip('X:Paper Flutter', .04, .40, 1.05, hp=200))), .16, .09), -13.5)
        save(ns, f'card_anaconda_{i + 1}', room(mix((0, .95, clip('W:Combo 1', .02, .55, .95, hp=180)), (0, .9, riffle(i, 1.25, .40)), (.18, .7, fan(i, 1.3)), (.02, .6, shove(i + 1, 1.0))), .22, .11), -12.5)
    # 카드 스프링: 한 장씩 손을 떠나는 소리를 촘촘히 이어 붙인다
    n = int(1.5 * SR); base = np.zeros(int(1.75 * SR)); at = 0.; k = 0
    while at < 1.6: x = (slide if k % 3 else card)(k * 2 + 1, j(1.15, 1.5), .06) * j(.45, 1.); i = int(at * SR); m = min(len(x), len(base) - i); base[i:i + m] += x[:m]; at += j(.017, .027); k += 1
    r = clip('B:Riffle Turn Page 1', 2.05, 1.75, 1., hp=250, tail=.01, gate=False); base[:min(len(r), len(base))] += .5 * r[:len(base)]
    save(ns, 'card_spring_loop', weave(base, n), -17.5, loop=True)
    save(ns, 'card_ready', room(mix((0, .8, riffle(0, 1.2, .40)), (.30, .5, fan(0, 1.35)), (.50, 1., card(2, .85)), (.50, .55, clip('B:Hardcover Tap 2', 0, .10, 1.05, hp=80))), .30, .13), -14.)
    save(ns, 'sybil_flourish', room(mix((0, .8, riffle(0, 1.05)), (.30, .6, fan(0, 1.15)), (.42, .5, swish(4, .9, .4)), (.62, .8, shove(1)), (.74, .85, riffle(1, 1.18)), (1.02, .7, fan(1, 1.25)), (1.10, .5, swish(0, 1.05)), (1.36, 1., card(2, .82)), (1.36, .5, clip('B:Hardcover Tap 1', .002, .12, 1., hp=70))), .24, .11), -13.)


# ------------------------------------------------------------------ 칩: 진짜 카지노 칩

CHIP = [('C:chipLay1', .046), ('C:chipsCollide1', .080), ('C:chipLay2', .080), ('C:chipsCollide3', .124), ('C:chipsStack2', .010), ('C:chipsCollide4', .046), ('C:chipsStack6', .062), ('C:chipsCollide2', .030)]
def chip(i, rate=1., d=.12): n, a = CHIP[i % 8]; return clip(n, a, d, rate, hp=250)
def stack(i, rate=1.): n, a, d = (('C:chipsHandle1', .040, .40), ('C:chipsHandle6', .05, .38), ('C:chipsHandle4', .06, .28), ('C:chipsStack3', .020, .33), ('C:chipsHandle3', .028, .19))[i % 5]; return clip(n, a, d, rate, hp=200, tail=.3)

if clean('trick_chip'):
    ns = 'trick_chip'
    for i in range(6): save(ns, f'chip_roll_{i + 1}', room(mix((0, 1., chip(i, .92 + .04 * i, .07)), (.004, .4, clip('W:Thunk 1', .038, .04, 1.6, hp=300))), .05, .05), -18.)
    for i in range(5):
        save(ns, f'chip_snap_{i + 1}', room(mix((0, .5, swish(i, 1.35, .22)), (.012, 1., chip(i + 1, 1.04)), (.046, .5, chip(i + 3, 1.15))), .09, .07), -15.)
        save(ns, f'chip_catch_{i + 1}', room(mix((0, 1., clip(('W:Thunk 1', 'W:Thunk 2')[i % 2], (.036, .048)[i % 2], .10, 1.1, hp=90)), (.004, .75, chip(i, .95, .09))), .07, .06), -16.)
        save(ns, f'chip_hit_{i + 1}', room(mix((0, 1., chip(i + 1, .80)), (0, .8, clip(f'I:impactPunch_medium_00{i}', .016, .14, 1.1, hp=55)), (.001, .55, clip('S:hit_02', .026, .08, 1.05, hp=200)), (.055, .3, chip(i + 4, 1.1))), .12, .09), -12.5)
        save(ns, f'chip_ricochet_{i + 1}', room(mix((0, 1., chip(i + 1, .92 + .05 * i)), (0, .22, clip('K:Big Knife - Tap 1', 0, .10, 1.1 + .05 * i, hp=1500, tail=.95)), (.004, .6, swish(i, 1.4, .24)), (0, .4, clip('N:hammer_04', .006, .07, 1.15, hp=300))), .16, .11), -13.5)
    for i in range(4):
        save(ns, f'chip_land_{i + 1}', room(mix((0, 1., chip(i, .96)), (.085, .60, chip(i + 2, 1.02)), (.150, .42, chip(i + 4, 1.06)), (.200, .30, chip(i + 6, 1.1)), (.236, .22, chip(i + 1, 1.14)), (.264, .15, chip(i + 3, 1.18)), (0, .35, clip('I:impactWood_light_000', 0, .10, .9, hp=80))), .14, .09), -15.)
        save(ns, f'chip_toss_{i + 1}', room(mix((0, .6, chip(i, 1.15, .07)), (.006, 1., swish(i, 1.12, .32)), (.030, .3, clip('W:Twirl Smol 5', .32, .28, 1.8, hp=400))), .10, .07), -16.)
    for i in range(3):
        save(ns, f'chip_ping_{i + 1}', room(mix((0, 1., clip(('P:item_coins_03', 'N:metal_hit_05', 'P:item_coins_03')[i], (.010, .016, .082)[i], .16, .95, hp=600, tail=.8)), (0, .7, chip(i, 1.2)), (.020, .35, clip('W:Twirl Smol 5', .32, .26, 2., hp=500))), .18, .11), -15.5)
        save(ns, f'chip_spread_{i + 1}', room(mix((0, .7, swish(i, .95, .34)), (.010, 1., stack(i, 1.02)), (.17, .7, stack(i + 2, 1.1)), *[(.05 * k + .03, .4, chip(k + i, j(.95, 1.2))) for k in range(6)]), .13, .08), -14.)
        save(ns, f'chip_burst_{i + 1}', room(mix((0, 1., thud(i, .82)), (0, .7, boom(1.0)), (0, 1., stack(1, .85)), (.01, .7, chip(1, .7)), *[(.05 + .55 * k / 16 + j(0, .03), .55 * (1 - k / 19), chip(k * 3 + i, j(.85, 1.25))) for k in range(16)]), .32, .13), -10.5)
    save(ns, 'chip_all_in', room(mix((0, 1., stack(0, .85)), (.16, .9, stack(3, .8)), (.10, .8, clip('W:Swish 3', 0, .6, .7, hp=120)), (.42, 1., thud(2, .7)), (.42, .9, boom(.8)), (.42, .9, stack(1, .8)), *[(.46 + .75 * k / 22 + j(0, .03), .6 * (1 - k / 26), chip(k * 3, j(.85, 1.2))) for k in range(22)]), .44, .15), -10.)


# ------------------------------------------------------------------ 요요: 금속 몸통, 베어링, 줄

def reel(i, d=.2, rate=1., **k): return clip(('M:Cable Coiler 2', 'M:Cable Coiler 1', 'M:Cable Coiler 3', 'M:Cable Coiler 5')[i % 4], (.10, .22, .30, .18)[i % 4], d, rate, hp=500, **k)
def palm(i, rate=1.): return clip(('W:Thunk 1', 'W:Thunk 2')[i % 2], (.036, .048)[i % 2], .14, rate, hp=60)
def alu(i, rate=1., d=.10): n, a = (('N:metal_hit_03', .024), ('N:hammer_03', .006), ('S:hit_01', .004), ('N:hammer_02', .002))[i % 4]; return clip(n, a, d, rate, hp=250)

if clean('trick_yoyo'):
    ns = 'trick_yoyo'
    for i in range(4):
        save(ns, f'yoyo_throw_{i + 1}', room(mix((0, .55, clip('W:Thunk 2', .048, .06, 1.2, hp=200)), (.004, 1., swish(i, .95 + .04 * i, .36)), (.020, .42, reel(i, .30, 1.3, lp=9000))), .11, .07), -14.5)
        save(ns, f'yoyo_flick_{i + 1}', room(mix((0, 1., reel(i, .10, 1.15)), (.010, .5, clip('G:cloth1', .05, .12, 1.4, hp=300))), .06, .05), -19.)
        save(ns, f'yoyo_hit_{i + 1}', room(mix((0, 1., alu(i, .92)), (0, .85, clip(f'I:impactPunch_medium_00{i}', .016, .16, 1., hp=50)), (.004, .3, reel(i, .16, 1.3))), .13, .09), -12.)
    for i in range(3):
        save(ns, f'yoyo_catch_{i + 1}', room(mix((0, 1., palm(i, .95)), (.002, .40, alu(i, 1.1, .06)), (.012, .25, reel(i, .08, 1.2))), .08, .07), -15.)
        save(ns, f'yoyo_string_{i + 1}', room(mix((0, 1., swish(i + 1, 1.45, .28)), (0, .6, clip('G:beltHandle1', .04, .16, 1.5, hp=250)), (.012, .3, reel(i, .10, 1.4))), .12, .08), -15.)
        save(ns, f'yoyo_bind_snap_{i + 1}', room(mix((0, .75, clip(('M:Ratchet Muted 2', 'M:Ratchet Muted 3', 'M:Ratchet Muted 2')[i], (.008, .112, .060)[i], .24, 1.5, hp=400, tail=.2)), (0, .5, swish(i, 1.15, .26)), (.170, 1., palm(i, .9)), (.172, .6, alu(i, .95)), (.172, .35, clip('G:metalClick', .267, .06, 1., hp=400))), .15, .10), -13.)
        save(ns, f'yoyo_grind_{i + 1}', room(mix((0, .8, clip('M:Ratchet Muted 3', .20 + .16 * i, .40, 1.9, hp=500, tail=.4)), (0, .8, clip(f'K:Big Knife - Scrape {5 + i}', .15, .28, 1.1, hp=900, soft=.02))), .10, .07), -15.)
        save(ns, f'yoyo_part_{i + 1}', room(mix((0, 1., clip(('T:Click 1', 'T:Click 2', 'M:Pipe Wrench 1')[i], (.706, 1.099, .361)[i], .10, .95, hp=200)), (.030, .45, reel(i, .10, 1.))), .09, .07), -15.5)
        save(ns, f'yoyo_slam_{i + 1}', room(mix((0, 1., thud(i, .8)), (0, .8, clip(f'I:impactPlate_heavy_00{i}', 0, .34, .85, hp=60)), (0, .7, alu(i, .75, .2)), (.01, .6, clip('I:impactMining_000', 0, .60, .9, hp=60)), (.02, .35, reel(i, .4, 1.1))), .28, .12), -10.5)
    for i in range(2): save(ns, f'yoyo_burst_{i + 1}', room(mix((0, 1., thud(i, .68, .5)), (0, .8, boom(.8)), (0, .8, alu(i, .8, .2)), (0, .8, clip('W:Swish 3', 0, .6, .75, hp=120)), (.03, .45, reel(i, .6, 1.4)), (.05, .35, clip('N:metal_falling_02', .21, .5, .95, hp=500))), .36, .14), -10.5)
    # 몸 옆에서 여섯 바퀴 도는 동안의 바람: 진짜 막대 돌리는 녹음
    save(ns, 'yoyo_looping', room(mix((0, 1., clip('W:Twirl 4', .30, 1.55, 1.18, hp=150, tail=.2)), (0, .30, clip('M:Cable Coiler 4', .02, 1.3, 1.0, hp=500, tail=.3))), .14, .09), -14.)
    # 잠든 요요: 베어링이 사르르 도는 소리. 잡음 결만 남기고 음으로 들리는 울림은 뺀다
    a = grains(clip('K:Big Knife - Scrape 8', .20, 1.2, .80, hp=1300, lp=3600, tail=.01, gate=False), 2.0); b = grains(clip('X:Cut Paper 8', .12, .75, .8, hp=700, lp=5000, tail=.01, gate=False), 2.0)
    t = np.arange(len(a)) / SR; save(ns, 'yoyo_sleep_loop', (a * .8 + b) * (1 + .18 * np.sin(2 * np.pi * 9 * t)), -25., loop=True)


# ------------------------------------------------------------------ 펜: 진짜 펜 뚜껑과 펜촉, 돌아가는 막대

TICK = [('B:Pen Cap Clicks 2', .020), ('B:Pen Cap Clicks 2', .172), ('B:Pen Cap Clicks 1', .892), ('B:Pen Cap Clicks 2', .928), ('B:Mech Pencil Click 1', .0), ('B:Mech Pencil Click 2', .447)]
def tick(i, rate=1., d=.05): n, a = TICK[i % 6]; return clip(n, a, d, rate, hp=300)

if clean('trick_pen'):
    ns = 'trick_pen'
    # 한 바퀴가 0.1초쯤 되게 빨리 감은 막대 돌리기
    save(ns, 'pen_spin_loop', turns(clip('W:Twirl 4', .44, 1.35, 1.55, hp=220, tail=.01), 6), -19., loop=True)
    for i in range(6): save(ns, f'pen_pass_{i + 1}', room(mix((0, 1., tick(i, .92 + .03 * i)), (0, .6, clip('W:Thunk 1', .038, .05, 1.5, hp=200))), .05, .05), -20.)
    for i in range(3):
        save(ns, f'pen_catch_snap_{i + 1}', room(mix((0, 1., palm(i, 1.15)), (.003, .85, tick(2 + i, .9, .06)), (.003, .4, clip('B:Thicc Tip Cap 1', 1.028, .06, .9, hp=250)), (.040, .25, tick(i + 1, 1.1))), .09, .08), -13.5)
        save(ns, f'pen_whip_{i + 1}', room(mix((0, 1., clip(('W:Slash', 'W:Swish 1', 'W:Swish 6')[i], 0, .34, 1.0, hp=200)), (.004, .6, clip('W:Whistle 2', .03, .20, 1.05, hp=300)), (.020, .55, clip('B:Thicc Tip Scribbles 1', 1.145, .22, .8, hp=900, tail=.7)), (.010, .5, clip('L:splash_05', .02, .30, 1.1, hp=250, lp=8000)), (0, .45, tick(2, .85))), .18, .11), -12.5)
        save(ns, f'pen_dash_{i + 1}', room(mix((0, 1., clip(('W:Swish 3', 'W:Classic Swish 3', 'W:Swish 2')[i], 0, .50, .82, hp=120)), (.03, .6, clip('W:Twirl 2', .44, .60, 1.7, hp=300)), (0, .4, clip('G:cloth2', .04, .25, 1.1, hp=200))), .16, .09), -13.5)
        save(ns, f'pen_mod_{i + 1}', room(mix((0, .8, clip('B:Thicc Tip Cap 2', .914, .08, 1.0 - .08 * i, hp=150)), (.10, .5, reel(i, .10, .9)), (.19, 1., clip('B:Thicc Tip Cap 1', 1.028, .08, .95 - .08 * i, hp=150)), (.19, .5, tick(3, .85))), .08, .07), -15.)
    for i in range(5): save(ns, f'pen_hit_{i + 1}', room(mix((0, 1., clip(f'I:impactPunch_medium_00{i}', .016, .11, 1.35, hp=80)), (0, .85, tick(i, .8, .06)), (0, .5, palm(i, 1.3)), (.002, .4, swish(i, 1.5, .18))), .08, .07), -14.)

# ------------------------------------------------------------------ 버려진 카지노: 카드 병정, 칩 골렘, 주사위 폭탄, 딜러 (보스 음악은 gen_music.py)

SNAP_AT = 0.014
def glass(i, rate=1., d=.35): return clip(f"I:impactGlass_{('heavy', 'medium')[i % 2]}_00{i // 2 % 3}", 0, d, rate, hp=200, tail=.6)
def plate(i, rate=1., d=.20): return clip(f'I:impactPlate_light_00{i % 3}', 0, d, rate, hp=250, tail=.6)
def wood(i, rate=1., d=.18): return clip(f'I:impactWood_medium_00{i % 3}', 0, d, rate, hp=110, tail=.6)
def spill(n, sec, i=0, rate=1.): return [(sec * (k / n) ** 1.35, .9 - .55 * k / n, chip(i + k * 3, rate * j(.86, 1.12))) for k in range(n)]

if clean('trick_casino'):
    ns = 'trick_casino'
    for i in range(3):
        save(ns, f'card_throw_{i + 1}', room(mix((0, 1., fan(i, 1.25)), (0, .7, swish(i, 1.1, .3)), (.03, .5, slide(i, 1.1)), (.07, .4, slide(i + 2, 1.2))), .12, .08), -13.5)
        save(ns, f'card_land_{i + 1}', room(mix((0, 1., card(i, .85)), (0, .45, wood(i, 1.5, .08))), .08, .06), -17.)
        save(ns, f'card_stab_{i + 1}', room(mix((0, .55, swish(i + 1, .8, .22)), (.10, 1., wood(i, .72, .24)), (.10, .8, thud(i, 1.2, .25)), (.105, .7, card(i, .6, .14)), (.16, .3, riffle(i, .8, .25))), .2, .13), -12.5)
        save(ns, f'chip_land_{i + 1}', room(mix((0, 1., chip(i, .95)), (.06, .4, chip(i + 3, 1.05))), .08, .07), -17.)
        save(ns, f'soldier_step_{i + 1}', room(mix((0, 1., slide(i + 1, .8, .18)), (.10, .5, card(i, .9)), (.02, .25, clip('G:cloth1', .04, .22, 1., hp=200))), .1, .08), -20.)
        save(ns, f'soldier_hurt_{i + 1}', room(mix((0, 1., shove(i, 1.15, .2)), (0, .7, plate(i, 1.1)), (.02, .4, card(i, .8))), .1, .08), -14.5)
        save(ns, f'golem_step_{i + 1}', room(mix((0, 1., thud(i, .8, .30)), (.012, .7, stack(i, .75)), (.05, .3, chip(i, .8))), .16, .10), -15.)
        save(ns, f'golem_hurt_{i + 1}', room(mix((0, 1., stack(i, .85)), (0, .7, chip(i, .7, .16)), (0, .4, plate(i, .8))), .1, .08), -14.)
        save(ns, f'dice_hop_{i + 1}', room(mix((0, 1., wood(i, 1.25, .12)), (0, .5, chip(i + 2, .8)), (.05, .45, wood(i + 1, 1.4, .09))), .08, .07), -15.)
        save(ns, f'dealer_hurt_{i + 1}', room(mix((0, 1., glass(i * 2, 1.3, .16)), (0, .6, clip('G:cloth2', .04, .2, 1.1, hp=200)), (0, .5, palm(i, 1.1))), .1, .08), -15.)
        save(ns, f'crit_{i + 1}', room(mix((0, 1., glass(i * 2 + 1, 1.05, .28)), (0, .8, clip(f'I:impactPunch_heavy_00{i}', 0, .2, 1.1, hp=60)), (.004, .5, ring(i, .16, 1.2))), .16, .12), -12.5)
        save(ns, f'blade_rush_{i + 1}', room(mix((0, 1., clip(('W:Slash', 'W:Swish 1', 'W:Combo 1')[i], 0, .36, .9, hp=140)), (.02, .55, shing(.95, .26)), (.05, .4, swish(i, .8, .3))), .2, .13), -12.)
        save(ns, f'floor_turn_{i + 1}', room(mix((0, .8, turn(i, .55)), (.05, .7, turn(i + 3, .62)), (.14, 1., lock(i, .55)), (.14, .8, thud(i, 1., .3)), (.18, .4, rattle(i, .3, .8))), .22, .14), -12.5)
        save(ns, f'chip_crash_{i + 1}', room(mix((0, 1., boom(.75)), (0, .8, clip(f'I:impactPlate_heavy_00{i}', 0, .5, .7, hp=60)), (.01, .8, stack(i, .6)), *[(.08 + t, g * .5, x) for t, g, x in spill(9, .6, i, .9)]), .3, .16), -10.5)
        save(ns, f'golem_slam_{i + 1}', room(mix((0, 1., boom(.9)), (0, .7, thud(i, .8)), (.01, .8, stack(i + 1, .7)), *[(.05 + t, g * .5, x) for t, g, x in spill(8, .5, i + 2, .85)]), .26, .14), -11.)
        save(ns, f'dice_blast_{i + 1}', room(mix((0, 1., clip('S:explosion', 0, 1.2, 1.15 - .08 * i, hp=38, tail=.7)), (0, .6, boom(1.)), (.02, .5, wood(i, .8, .3)), *[(.14 + t, g * .35, wood(k, j(1.2, 1.7), .1)) for k, (t, g, _) in enumerate(spill(6, .5))]), .3, .14), -10.5)
    save(ns, 'card_vanish', room(mix((0, 1., riffle(0, 1.3, .5)), (.05, .8, fan(1, 1.3)), (.0, .7, clip('W:Swish 3', 0, .5, 1., hp=150)), (.22, .5, riffle(1, 1.5, .4))), .18, .12), -12.5)
    save(ns, 'chip_roll', room(mix(*[(k * .085, .85 - .05 * k, chip(k * 3, .62 + .015 * k, .16)) for k in range(12)], (0, .6, clip('W:Swish 5', 0, .9, .7, hp=90)), (0, .7, thud(1, .9))), .2, .11), -13.)
    save(ns, 'chip_fall', room(clip('W:Swish 5', 0, 1.0, .55, hp=90, soft=.35, tail=.2), .3, .16), -15.)
    save(ns, 'soldier_death', room(mix((0, 1., riffle(1, 1., .5)), (.02, .8, fan(0, 1.05)), (0, .6, thud(2, 1.2)), *[(.25 + .09 * k, .45 - .05 * k, card(k, 1. + .05 * k)) for k in range(6)]), .16, .11), -13.)
    save(ns, 'spear', room(mix((0, .8, swish(2, .8, .3)), (.10, .6, ring(1, .3, .8)), (0, .5, clip('G:cloth1', .04, .22, 1., hp=200))), .14, .09), -16.)
    save(ns, 'golem_death', room(mix((0, .9, thud(0, .8)), *spill(26, 1.3, 0, .85), *[(.1 + .22 * k, .7, stack(k, .8 + .05 * k)) for k in range(5)]), .24, .13), -12.)
    save(ns, 'golem_raise', room(mix(*[(.09 * k, .5 + .1 * k, stack(k, .8 + .08 * k)) for k in range(5)], (0, .4, clip('W:Swish 5', 0, .7, .8, hp=100))), .16, .10), -16.)
    save(ns, 'dice_fuse', room(mix((0, 1., grains(clip('X:' + next((FOLEY / PACK['X']).glob('*')).stem, 0, .8, 1.6, hp=2500, tail=.05), 1.6, .05) * np.linspace(.45, 1., int(1.6 * SR))), *[(.10 + 1.5 * (1 - .82 ** k), .5, tick(k, 1.2 + .03 * k)) for k in range(12)]), .08, .06), -17.)
    save(ns, 'dealer_bow', room(mix((0, .9, riffle(0, 1., .5)), (.40, .9, fan(1, 1.)), (.85, .6, clip('G:cloth2', .04, .3, .9, hp=160)), (1.0, .45, clip('V:BellTree_Stroke1', 0, 2.4, 1., hp=400, tail=.6, gate=False))), .3, .16), -14.)
    for i in range(3): save(ns, f'dealer_windup_{i + 1}', room(mix((0, 1., riffle(i, 1.15, .4)), (.22, .5, slide(i, 1.))), .1, .08), -17.)
    save(ns, 'dealer_shift', room(mix((0, .9, clip('V:susCymb1-cresc-Long', 1.6, 1.5, 1., hp=200, soft=.6, tail=.05, gate=False)), (1.48, 1., clip('V:gongHit_f', 0, 3.2, .9, hp=45, tail=.7, gate=False)), (1.48, .7, boom(.7)), (1.50, .6, fan(0, 1.)), (1.6, .5, riffle(1, 1.2))), .3, .15), -11.)
    save(ns, 'dealer_all_in', room(mix((0, 1., stack(0, .8)), (.12, .9, stack(1, .75)), *[(.2 + t, g * .8, x) for t, g, x in spill(20, 1.0, 4, .9)], (.05, .8, thud(0, .9)), (.10, .5, handle(0, .14, .9)), (.25, .5, shing())), .22, .13), -12.)
    save(ns, 'dealer_break', room(mix((0, 1., glass(0, .8, .7)), (.05, .8, glass(2, .9, .6)), (.12, .6, glass(3, 1.1, .5)), (0, .8, thud(0, .9)), (.02, .5, clip('V:Snare4_Xstick', 0, .3, .8, hp=100)), *[(.2 + .1 * k, .3, card(k, 1.)) for k in range(5)]), .26, .15), -11.5)
    save(ns, 'dealer_fall', room(mix((0, .8, glass(0, .7, .8)), (.35, .8, thud(1, .8)), (.9, .9, riffle(0, .9, .5)), (1.3, .9, riffle(1, .95, .5)), (1.7, .9, fan(1, .9)), *[(2.0 + t, g * .7, x) for t, g, x in spill(18, 1.1, 1, .9)]), .3, .16), -12.)
    save(ns, 'finger_snap', room(mix((0, 1., clip('T:SNAP', SNAP_AT, .5, 1., hp=300, tail=.5))), .35, .24), -13.)
    save(ns, 'knife_open', room(mix((0, .8, latch(0)), (.03, .9, handle(1)), (.10, 1., handle(2)), (.12, .5, ring(0, .2))), .1, .08), -14.)
    save(ns, 'cube_rise', room(mix(*flurry(10, .95, .4, .9, 2, .8), (.98, .9, lock(1, .7)), (0, .45, clip('W:Swish 5', 0, .9, .7, hp=90, soft=.2))), .24, .14), -13.5)
    save(ns, 'gear_wear', room(mix((0, 1., clip('G:cloth2', .04, .32, .95, hp=140)), (.16, .7, clip('G:beltHandle1', .04, .28, 1.1, hp=200)), (.30, .5, body(0, .08, 1.2))), .08, .07), -16.)
    save(ns, 'gear_reroll', room(mix((0, .7, clip('V:Ratchet1-Fast', .02, .7, 1.3, hp=300, tail=.5)), *[(.35 + .5 * (1 - .75 ** k), .55, chip(k, 1.3)) for k in range(8)], (.86, .8, wood(0, 1.6, .1)), (.88, .35, clip('V:Triangle3-Hit', 0, 1.2, 1., hp=600, tail=.7, gate=False))), .16, .11), -15.)
    save(ns, 'table_spin', room(mix(*[(2.0 * (1 - (1 - k / 34) ** .55), .75 - .012 * k, tick(k, 1.25 - .012 * k)) for k in range(34)], (0, .5, clip('W:Twirl 2', .44, 1.2, .9, hp=200)), (2.02, .8, chip(2, 1.2)), (0, .8, fan(0, 1.))), .2, .12), -15.)
    save(ns, 'slot_spin', room(mix((0, .8, clip('V:Ratchet1-Crank', .02, .5, 1.1, hp=250, tail=.5)), (.10, .7, thud(1, 1.3, .2)), *[(.22 + k * .062, .55 - .012 * k, tick(k, 1.15 + .02 * (k % 3))) for k in range(24)], (.2, .35, clip('W:Twirl 2', .44, 1.0, 1.2, hp=300))), .16, .10), -14.5)
    save(ns, 'slot_stop', room(mix((0, 1., body(0, .09, .9)), (0, .6, chip(2, .8)), (.05, .3, body(1, .08, 1.1))), .12, .09), -14.)
    save(ns, 'slot_win', room(mix(*[(k * .11, .75, clip('V:Triangle3-Hit', 0, .5, r, hp=700, tail=.8, gate=False)) for k, r in enumerate((1., 1.26, 1.5, 2., 1.5, 2.))], (0, .5, clip('V:BellTree_Stroke1', 0, 1.8, 1., hp=500, tail=.6, gate=False)), *[(.15 + t, g * .9, x) for t, g, x in spill(30, 1.6, 2, 1.05)], (.1, .6, stack(1, .9)), (.8, .5, stack(2, .9))), .24, .13), -12.5)
    save(ns, 'mimic_wake', room(mix((0, .7, rattle(0, .4, .7)), (.30, .8, rattle(1, .4, .8)), (.62, 1., thud(0, .8)), (.62, .8, clip('I:impactPlate_heavy_001', 0, .5, .8, hp=60)), (.70, .7, clip('V:Ratchet1-Fast', .02, .7, .8, hp=200, tail=.4)), (.85, .8, stack(0, .7)), (1.0, .5, clip('V:Cowbell1_Hit', 0, .5, .6, hp=150, tail=.7))), .24, .14), -11.5)
    save(ns, 'mimic_tired', room(mix((0, 1., thud(2, 1., .3)), (.05, .6, clip('W:Swish 5', 0, .6, .6, hp=90, soft=.1)), (.45, .4, clip('W:Swish 5', 0, .5, .7, hp=90, soft=.1)), (.1, .4, chip(1, .8)), (.25, .3, chip(4, .9)), (.42, .25, chip(2, .85))), .16, .10), -15.)
    save(ns, 'gear_fuse', room(mix((0, .8, clip('V:Ratchet1-Fast', .02, .9, 1.1, hp=300, tail=.4)), (.75, 1., clip('I:impactPlate_heavy_000', 0, .4, 1.2, hp=90)), (.75, .7, ring(0, .3, .9)), (.80, .5, clip('V:BellTree_Stroke1', 0, 1.6, 1.2, hp=500, tail=.6, gate=False)), (.78, .6, stack(1, 1.))), .2, .12), -13.5)
    save(ns, 'finish_open', room(mix((0, .9, clip('V:susCymb1-cresc-Long', 2.0, 1.1, 1.2, hp=300, soft=.5, tail=.05, gate=False)), (.02, .8, clip('W:Swish 5', 0, .5, .7, hp=120, soft=.1)), (.10, .7, boom(.8)), (.12, .5, shing())), .24, .14), -13.)
    save(ns, 'finish_hit', room(mix((0, 1.1, boom(.6)), (0, 1., thud(1, .7, .4)), (0, .9, clip('V:gongHit_f', 0, 2.6, 1.1, hp=60, tail=.7, gate=False)), (.02, .7, clip('I:impactPlate_heavy_001', 0, .5, .8, hp=60)), (.03, .5, glass(1, .8, .5))), .30, .16), -10.5)
    save(ns, 'tarot', room(mix((0, .9, fan(0, 1.1)), (.18, .8, card(2, .9)), (.24, .45, clip('V:BellTree_Stroke1', 0, 1.6, .9, hp=500, tail=.6, gate=False))), .24, .14), -15.)
    save(ns, 'mask_crack', room(mix((0, 1., glass(1, 1.3, .3)), (.06, .7, glass(3, 1.5, .25)), (.0, .5, clip('V:Snare4_Xstick', 0, .2, 1.4, hp=300))), .24, .14), -14.)
    save(ns, 'unmask', room(mix((0, 1.1, boom(.55)), (0, 1., glass(0, .6, .9)), (.04, .9, glass(2, .8, .8)), (.10, .8, glass(3, 1., .7)), (0, .9, clip('V:gongHit_f', 0, 3.6, .7, hp=40, tail=.7, gate=False)), (.25, .5, riffle(0, .8, .5)), *[(.3 + .13 * k, .3, card(k, .9)) for k in range(6)]), .32, .18), -10.)
    save(ns, 'unmask_wind', room(mix((0, 1., clip('W:Swish 5', 0, .7, .45, hp=60, soft=.2)), (.18, .8, clip('W:Twirl 2', .1, 1., .6, hp=80, soft=.2)), (.1, .5, clip('V:susCymb1-cresc-Long', 1.4, 1.6, .7, hp=200, soft=.5, tail=.05, gate=False))), .34, .2), -15.)
    save(ns, 'hand_slam', room(mix((0, 1.1, thud(1, .75, .4)), (0, .8, boom(.8)), (.01, .6, clip('G:cloth2', .04, .2, .7, hp=100)), (.03, .4, thud(2, 1.1, .2))), .2, .12), -12.)
    save(ns, 'void_rise', room(mix((0, .9, clip('W:Swish 5', 0, .5, .6, hp=80, soft=.05)), (0, .8, boom(1.)), (.04, .4, clip('V:susCymb1-cresc-Long', 2.2, .8, .9, hp=300, soft=.3, tail=.05, gate=False))), .26, .16), -15.5)
    save(ns, 'lift', room(mix((0, .8, clip('V:Ratchet1-Crank', .02, 1.4, .7, hp=90, tail=.4)), (.1, .7, clip('W:Twirl 2', .1, 1.2, .5, hp=70, soft=.3)), (1.3, .9, thud(1, .8, .3)), (1.45, .6, clip('V:BellTree_Stroke1', 0, 1.6, .8, hp=500, tail=.6, gate=False))), .30, .18), -14.)
    save(ns, 'gate', room(mix((0, .9, clip('V:Ratchet1-Fast', .02, .6, .9, hp=300, tail=.3)), *[(.05 * k, .4, handle(k, .08, 1.1)) for k in range(8)], (.45, .9, clip('I:impactPlate_heavy_000', 0, .3, 1., hp=120))), .24, .14), -15.)
    save(ns, 'vault_open', room(mix((0, .8, clip('V:Ratchet1-Crank', .02, .7, .8, hp=120, tail=.4)), (.45, 1., clip('I:impactPlate_heavy_001', 0, .5, .6, hp=50)), (.5, .7, clip('W:Swish 5', 0, .6, .5, hp=70, soft=.1)), (.5, .5, ring(0, .5, .6))), .30, .18), -12.5)
    save(ns, 'vault_suck', room(mix((0, 1., clip('V:susCymb1-cresc-Long', .6, 2.2, .6, hp=120, soft=.5, tail=.05, gate=False)), (0, .9, clip('W:Twirl 2', .1, 1.2, .45, hp=60, soft=.3)), (.7, .9, clip('W:Twirl 2', .1, 1.2, .55, hp=60, soft=.3)), *[(.2 + .22 * k, .25, chip(k % 5, 1.1)) for k in range(8)]), .24, .16), -13.)
    save(ns, 'vault_shut', room(mix((0, 1.1, boom(.5)), (0, 1., clip('I:impactPlate_heavy_000', 0, .6, .5, hp=40)), (.01, .8, clip('V:gongHit_f', 0, 1.8, .8, hp=60, tail=.5, gate=False)), (.10, .5, clip('V:Ratchet1-Fast', .02, .3, 1.1, hp=300, tail=.3))), .30, .18), -10.5)
    for k in range(3): save(ns, f'vault_hurt_{k + 1}', room(mix((0, 1., clip('I:impactPlate_heavy_00%d' % (k % 2), 0, .3, .9 + .08 * k, hp=100)), (.01, .5, ring(k % 3, .2, .8))), .14, .10), -15.)
    save(ns, 'bar_throw', room(mix((0, .8, clip('W:Swish 5', 0, .4, .9, hp=160, soft=.05)), (.06, .6, ring(0, .15, 1.2)), (.12, .5, ring(1, .15, 1.3))), .14, .10), -15.)
    for k in range(3): save(ns, f'bar_fall_{k + 1}', room(mix((0, 1., clip('I:impactPlate_heavy_00%d' % (k % 2), 0, .25, 1.3 + .1 * k, hp=140)), (.04, .6, ring(k % 3, .25, 1.1)), (.11, .4, ring((k + 1) % 3, .2, 1.25)), (0, .5, thud(k % 3, 1.1, .2))), .16, .11), -14.)
    save(ns, 'train_roll', room(mix(*[(.30 * k + d, .9 - .03 * k, clip('I:impactPlate_heavy_00%d' % (k % 2), 0, .18, .55 + .03 * (k % 3), hp=50)) for k in range(9) for d in (0, .10)], *[(.30 * k, .6, clip('W:Swish 5', 0, .3, .6 + .02 * k, hp=120, soft=.05)) for k in range(9)]), .28, .2), -13.)
    save(ns, 'train_brake', room(mix((0, .9, clip('V:susCymb1-cresc-Long', 1.2, 1.8, 1.6, hp=900, soft=.3, tail=.1, gate=False)), (.2, .7, clip('V:Ratchet1-Crank', .02, 1.4, 1.2, hp=300, tail=.4)), (1.5, 1., boom(.7)), (1.5, .8, clip('I:impactPlate_heavy_001', 0, .5, .6, hp=60)), (1.7, .7, clip('W:Swish 5', 0, .9, .4, hp=200, soft=.1))), .28, .2), -13.)
    save(ns, 'lantern', room(mix((0, .9, clip('W:Swish 5', 0, .5, .7, hp=100, soft=.05)), (.08, .4, ring(1, .2, 1.4)), (.2, .3, ring(2, .2, 1.5))), .20, .13), -15.)
    for k in range(3): save(ns, f'ghost_hurt_{k + 1}', room(mix((0, .9, clip('G:cloth2', .04, .25, .8 + .06 * k, hp=140)), (.0, .5, clip('W:Swish 5', 0, .3, 1.2 + .1 * k, hp=300, soft=.02)), (.02, .4, glass(k, 1.4, .15))), .24, .16), -15.5)
    save(ns, 'train_whistle', whistle(), -13.)
    # ---- 트릭 도구, 더미, 자랑 모션, 숙련도
    save(ns, 'smoke', room(mix((0, 1., clip('S:explosion', 0, .5, 1.7, hp=120, lp=2600, tail=.7)), (.0, .9, clip('W:Swish 5', 0, .9, .55, hp=90, soft=.02)), (.05, .7, clip('W:Twirl 2', .1, 1., .7, hp=120, soft=.1)), (.12, .5, riffle(0, 1.1, .5))), .26, .16), -13.)
    save(ns, 'blink', room(mix((0, .9, clip('W:Swish 3', 0, .4, 1.3, hp=200)), (.03, .8, fan(1, 1.35)), (.08, .6, shing(1.2, .22)), (.10, .5, riffle(1, 1.6, .3))), .20, .13), -13.5)
    save(ns, 'joker', room(mix((0, 1., boom(.65)), (0, .8, clip('V:gongHit_f', 0, 2.8, 1.2, hp=70, tail=.7, gate=False)), (.02, .9, riffle(0, .9, .5)), (.05, .9, fan(0, .9)), *[(.18 + .13 * k, .55 - .05 * k, clip('V:BellTree_Stroke1', 0, .9, 1. + .16 * (k % 3), hp=700, tail=.8, gate=False)) for k in range(5)], (.3, .6, riffle(1, 1.2, .5))), .30, .17), -11.)
    save(ns, 'step_card', room(mix((0, 1., card(2, .8)), (0, .7, swish(1, 1.2, .2)), (.02, .35, clip('V:Triangle3-Hit', 0, .5, 1.3, hp=900, tail=.8, gate=False))), .14, .10), -16.)
    for i in range(3): save(ns, f'dummy_hit_{i + 1}', room(mix((0, 1., clip(f'I:impactPunch_heavy_00{i}', 0, .2, .95, hp=60)), (0, .6, clip('G:cloth2', .04, .2, .9, hp=120)), (.03, .30, ring(i, .18, .75))), .12, .09), -15.)
    save(ns, 'level', room(mix(*[(k * .10, .7, clip('V:Triangle3-Hit', 0, .8, r, hp=700, tail=.8, gate=False)) for k, r in enumerate((1., 1.26, 1.5, 2.))], (0, .6, fan(0, 1.2)), (.32, .6, clip('V:BellTree_Stroke1', 0, 1.8, 1.1, hp=500, tail=.6, gate=False)), (.30, .5, boom(1.1))), .28, .16), -13.5)
    save(ns, 'showtime', room(mix((0, .9, clip('V:susCymb1-cresc-Long', 2.0, 1.2, 1.2, hp=250, soft=.5, tail=.05, gate=False)), (.10, .8, boom(.9)), (.10, .7, fan(1, 1.)), (.16, .7, clip('V:BellTree_Stroke1', 0, 2.2, 1., hp=450, tail=.6, gate=False)), *[(.2 + t, g * .6, x) for t, g, x in spill(12, 1.0, 3, 1.)]), .30, .17), -12.5)
    # 폐공장, 극장, 조커
    save(ns, 'golem_wake', room(mix((0, .8, boom(.6)), *flurry(18, 1.7, .4, 1., 1, .62), (1.75, 1., lock(1, .5)), (1.76, 1., thud(0, .55, .7)), (1.78, .7, clip('I:impactPlate_heavy_001', 0, .6, .6, hp=50)), (.1, .4, clip('W:Swish 5', 0, .9, .5, hp=70, soft=.3))), .36, .2), -11.)
    for i in range(3): save(ns, f'cube_hurt_{i + 1}', room(mix((0, 1., lock(i, .85)), (0, .6, clip(f'I:impactPunch_medium_00{i}', .016, .16, 1.1, hp=60)), (.03, .6, turn(i * 2, 1.1)), (.05, .3, rattle(i % 2, .25, 1.2))), .12, .08), -13.)
    save(ns, 'curtain', room(mix((0, .9, clip('V:Ratchet1-Crank', .02, 1.3, .9, hp=150, tail=.4)), (.1, 1., clip('W:Twirl 2', .1, 1.2, .5, hp=90, soft=.4)), (.2, .7, clip('G:cloth1', .05, .4, .6, hp=120)), (.6, .7, clip('G:cloth1', .05, .4, .5, hp=120)), (1.35, 1., thud(1, .7, .5)), (1.4, .5, clip('V:BellTree_Stroke1', 0, 1.8, .7, hp=400, tail=.7, gate=False))), .34, .22), -12.)
    for i in range(2): save(ns, f'puppet_string_{i + 1}', room(mix((0, .9, reel(i, .35, 1.5)), (0, .8, swish(i + 1, 1.5, .3)), (.20, .8, wood(i, 1.4, .1)), (.27, .6, wood(i + 1, 1.7, .1)), (.33, .5, wood(i, 1.55, .1))), .16, .12), -15.)
    for i in range(3): save(ns, f'puppet_hurt_{i + 1}', room(mix((0, 1., wood(i, 1.1)), (.045, .7, wood(i + 1, 1.5, .1)), (.10, .5, wood(i + 2, 1.8, .1)), (0, .5, clip(f'I:impactPunch_medium_00{i}', .016, .14, 1.2, hp=80))), .10, .08), -14.)
    save(ns, 'puppet_fall', room(mix((0, .8, swish(0, 1.8, .2)), *[(.10 + .07 * k * (1 + .12 * k), .9 - .08 * k, wood(k, 1.0 + .16 * (k * 3 % 5), .14)) for k in range(8)], (.12, .7, thud(2, 1.2, .2))), .16, .11), -13.)
    save(ns, 'joker_laugh', room(mix(*[(t, g, hold('H:sax13', .16, .62, d, r_)) for t, g, d, r_ in ((0, .8, .09, 1.68), (.15, .9, .09, 1.50), (.30, .9, .09, 1.68), (.45, .9, .09, 1.41), (.60, .9, .09, 1.50), (.75, .8, .09, 1.26), (.92, 1., .42, 1.06))], *[(.05 + .15 * k, .35, clip('V:BellTree_Stroke1', 0, .5, 1.3 - .06 * k, hp=900, tail=.8, gate=False)) for k in range(7)], (.92, .6, boom(.8))), .30, .2), -12.)
    save(ns, 'surprise', room(mix((0, .8, clip('V:Ratchet1-Fast', .02, .5, 1.3, hp=300, tail=.3)), *[(.5 + .11 * k, .5, tick(k, 1.3)) for k in range(6)], (1.25, 1., clip('N:metal_spring_01', .048, .5, .7, hp=200)), (1.26, .8, clip('N:metal_spring_01', .048, .4, 1.0, hp=300)), (1.25, .7, swish(2, 1.2, .3)), (1.3, .6, clip('V:BellTree_Stroke1', 0, 1., 1.2, hp=700, tail=.8, gate=False))), .2, .14), -13.)
    # 배틀 링
    bell = lambda r_, d: clip('V:BellTree_Stroke1', 0, d, r_, hp=300, tail=.75, gate=False)
    save(ns, 'ring_rise', room(mix((0, .8, clip('V:Ratchet1-Crank', .02, 1.2, .8, hp=100, tail=.4)), (0, .7, clip('W:Twirl 2', .1, 1.2, .6, hp=80, soft=.3)), *[(.25 + .13 * k, .7, plate(k, .8 + .05 * k, .18)) for k in range(8)], (1.3, .9, thud(1, .9, .4))), .28, .18), -13.)
    save(ns, 'ring_count', room(mix((0, 1., wood(0, 1.3, .12)), (0, .7, alu(1, 1.3, .12)), (0, .4, bell(1.6, .4))), .12, .1), -15.)
    save(ns, 'ring_bell', room(mix(*[(t, g, mix((0, 1., alu(0, 1.05, .3)), (0, .9, clip('V:gongHit_f', 0, 1.2, 2.6, hp=350, tail=.8, gate=False)), (0, .5, bell(1.0, 1.2)))) for t, g in ((0, 1.), (.22, .9), (.44, 1.))]), .3, .16), -11.5)
    save(ns, 'lacquer', room(mix((0, .8, grains(clip('W:Slash', .02, .3, 1.5, hp=2500, tail=.05), .75, .06) * np.hanning(int(.75 * SR)) ** .4), (0, .4, tick(1, 1.1)), (.72, .4, tick(2, 1.))), .1, .07), -18.)

for ns, name, sec, loud, peak in rows: print(f'{ns[:12]:12} {name:22} {sec:5.2f}s {loud:6.1f}dB peak {peak:.2f}')
if '--list' in sys.argv: print('\n'.join('USED ' + str(p.relative_to(FOLEY)) for p in sorted(USED)))
print(len(rows), 'sounds;', len(USED), 'recordings used')
if not only:
    for path in FOLEY.rglob('*'):
        if path.is_file() and path not in USED and path.parent.name not in ('novice_cello', 'kenney_sax', 'karoryfer_drums', 'sgossner_percussion'): print('unused', path.relative_to(FOLEY))
