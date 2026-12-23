"""효과음 합성. 플라스틱 층이 돌아 자석에 붙는 "트륵-딱" 을 뼈대로 삼는다."""
import pathlib, subprocess, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 44100
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/magdrive_twist/sounds"
OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(17)

def t(sec): return np.arange(int(SR * sec)) / SR
def noise(sec): return rng.normal(0, 1, int(SR * sec))
def band(x, lo, hi, order=2): return sosfilt(butter(order, [lo, min(hi, SR * .47)], 'band', fs=SR, output='sos'), x)
def low(x, f, order=2): return sosfilt(butter(order, f, 'low', fs=SR, output='sos'), x)
def high(x, f, order=2): return sosfilt(butter(order, f, 'high', fs=SR, output='sos'), x)
def env(sec, attack, decay): x = t(sec); return np.minimum(1, x / max(attack, 1e-4)) * np.exp(-x / decay)

def mix(length, *parts):
    out = np.zeros(int(SR * length))
    for at, gain, x in parts:
        i = int(SR * at); n = min(len(x), len(out) - i)
        if n > 0: out[i:i + n] += gain * x[:n]
    return out

def resonate(hit, modes):
    """충격 신호를 감쇠 공진기 묶음에 통과시킨다. modes = (주파수, 감쇠 초, 세기). 음정이 느껴지지 않게 감쇠를 아주 짧게 둔다."""
    from scipy.signal import lfilter
    out = np.zeros_like(hit)
    for f, tau, g in modes:
        r = np.exp(-1 / (tau * SR)); w = 2 * np.pi * f / SR
        out += g * lfilter([(1 - r) * 2 * np.sin(w)], [1, -2 * r * np.cos(w), r * r], hit)
    return out

def strike(d, ms=.35, n=1, spread=0.0):
    """아주 짧은 잡음 충격 n개"""
    x = np.zeros(int(SR * d))
    for _ in range(n):
        at = int(rng.uniform(0, spread) * SR); m = max(4, int(SR * ms / 1000 * rng.uniform(.7, 1.4)))
        x[at:at + m] += rng.normal(0, 1, m) * np.hanning(m * 2)[m:] * rng.uniform(.6, 1)
    return x

def shell(size, damp=1.0):
    """속이 빈 ABS 조각의 몸통 울림. 조각마다 조금씩 다르다"""
    base = ((620, .0060, .55), (1040, .0050, .8), (1730, .0040, 1.0), (2650, .0030, .9), (3900, .0022, .7), (5400, .0016, .55), (7600, .0011, .4), (10200, .0008, .25))
    return [(min(SR * .45, f / size * rng.uniform(.94, 1.06)), t * size * damp * rng.uniform(.85, 1.15), g * rng.uniform(.75, 1.2)) for f, t, g in base]

def clack(size=1.0, bright=1.0, damp=1.0):
    """조각끼리 부딪혀 멈추는 소리: 본 충격 + 1~3ms 뒤의 잔 충돌 여럿 (조각 여덟 개가 동시에 닿지 않는다)"""
    d = .07; main = strike(d, .45) * 1.3 + strike(d, .25, 5, .0045) * .55
    y = resonate(main, shell(size, damp)) * 30
    return y + band(main, 3000, 11000) * .16 * bright

def slide(sec, rough=1.0, lo=1800, hi=8000):
    """층이 미끄러지는 마찰: 촘촘한 알갱이가 가운데에서 가장 빠르게 이어진다"""
    n = int(SR * sec); x = np.linspace(0, 1, n); speed = np.sin(np.pi * x) ** .8
    grains = np.zeros(n); at = 0.0
    while at < n - 1:
        i = int(at); grains[i] += rng.normal(0, 1) * (.4 + speed[i]); at += SR / (900 + 5200 * speed[i]) * rng.exponential(1.0)
    body = resonate(grains, [(f, t * .6, g) for f, t, g in shell(.9)]) * 6
    return (body * rough + band(noise(sec), lo, hi) * .10 * speed) * (.25 + .75 * speed)

def turn(kind, silk):
    """한 수. 자석이 떨어지는 "틱" → 미끄러짐 → 붙는 "딱". wrist 는 묵직하고 flick 은 짧고 slice 는 두 겹이다"""
    size, length = {'wrist': (1.12, .052), 'flick': (.92, .036), 'slice': (1.22, .058)}[kind]
    damp, bright, rough = (.62, .35, .35) if silk else (1.0, 1.0, 1.0)
    length *= rng.uniform(.92, 1.08)
    parts = [(0, .34, clack(size * .62, bright * .6, damp)), (.003, .55 if not silk else .40, slide(length, rough, 1200 if silk else 2200, 4200 if silk else 9000)), (length, 1.0, clack(size, bright, damp))]
    # 자석이 정렬되며 한 번 더 잘게 떠는 소리
    parts += [(length + rng.uniform(.007, .012), .30, clack(size * .8, bright, damp)), (length + rng.uniform(.017, .026), .13, clack(size * .7, bright, damp))]
    if kind == 'slice': parts.append((length + .004, .75, clack(size * 1.15, bright, damp)))
    y = mix(length + .12, *parts)
    if silk: y = low(y, 5200) + .25 * y
    return room(y)

def room(x, wet=.10):
    """손 안에서 울리는 아주 짧은 근거리 반사"""
    y = np.concatenate([x, np.zeros(int(SR * .03))])
    for ms, g in ((1.3, .30), (2.9, .22), (5.1, .16), (8.7, .10), (13.4, .06)):
        k = int(SR * ms / 1000); y[k:k + len(x)] += wet * 3 * g * x
    return y

def flurry(n, sec, silk=False, g0=.5, g1=.9):
    """빠르게 이어지는 턴 n번. 간격이 일정하지 않고 앞 턴이 끝나기 전에 다음 턴이 겹친다"""
    kinds = ['wrist', 'flick', 'wrist', 'flick', 'slice']; return [(sec * (i + rng.uniform(-.18, .18) * (i > 0)) / n, g0 + (g1 - g0) * i / max(1, n - 1), turn(kinds[i % 5], silk)) for i in range(n)]

def thump(f0, f1, sec, decay):
    x = t(sec); f = f1 + (f0 - f1) * np.exp(-x / (sec * .16)); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-x / decay)

def whoosh(sec, lo, hi, peak=.45):
    n = int(SR * sec); x = np.linspace(0, 1, n); shape = np.where(x < peak, (x / peak) ** 2, ((1 - x) / (1 - peak)) ** 1.6)
    a, b = band(noise(sec), lo, lo * 2.6), band(noise(sec), hi, hi * 2.2); return (a * (1 - x * .5) + b * shape * .7) * shape

def bell(f, sec, decay, partials=((1, 1), (2.76, .45), (5.4, .2))):
    x = t(sec); return sum(a * np.sin(2 * np.pi * f * r * x) * np.exp(-x / (decay / r ** .6)) for r, a in partials)

def reverb(x, sec=.6, wet=.25):
    tail = noise(sec) * np.exp(-t(sec) / (sec * .22)); tail = band(tail, 300, 7000); tail /= np.sqrt(np.sum(tail ** 2))
    y = np.concatenate([x, np.zeros(len(tail))]); w = np.convolve(x, tail)[:len(y)]; y[:len(w)] += wet * w; return y

def save(name, x, peak=.85):
    x = high(np.asarray(x, float), 35); x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 1.25); x *= peak / np.max(np.abs(x))
    fade = min(len(x), 600); x[-fade:] *= np.linspace(1, 0, fade)
    with tempfile.NamedTemporaryFile(suffix='.wav') as f:
        wavfile.write(f.name, SR, (x * 32767).astype(np.int16))
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', f.name, '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', str(OUT / f'{name}.ogg')], check=True)

for old in OUT.glob('turn_*.ogg'): old.unlink()
for kind in ('wrist', 'flick', 'slice'):
    for lube in ('dry', 'silk'):
        for i in range(5): save(f'turn_{kind}_{lube}_{i + 1}', turn(kind, lube == 'silk'), .72)

# 휘두르기: 바람 + 층이 자석으로 도는 소리 + 조각이 벌어졌다 닫히는 "철컥". 음정 있는 소리는 쓰지 않는다
for i in range(3):
    save(f'twist_light_{i + 1}', room(mix(.42, (0, .55, whoosh(.24, 900, 3200, .40)), (.012, .55, slide(.10)), *[(.10 + at, g * .9, c) for at, g, c in flurry(3, .10)])), .8)
    save(f'twist_heavy_{i + 1}', room(mix(.55, (0, .8, whoosh(.34, 260, 1500, .46)), (.03, .6, slide(.13, 1.3, 1200, 6000)), (.150, .8, thump(150, 58, .22, .07)), (.150, 1.2, clack(1.65)), (.156, .8, clack(1.3)), *[(.20 + at, g * .6, c) for at, g, c in flurry(3, .13)])), .88)
    save(f'twist_finish_{i + 1}', reverb(mix(.80, (0, .8, whoosh(.40, 320, 2100, .60)), *[(.02 + at, g * .55, c) for at, g, c in flurry(6, .22)], (.27, 1.2, thump(190, 46, .40, .12)), (.27, 1.3, clack(2.0)), (.274, 1.0, clack(1.5)), (.279, .8, clack(1.2)), *[(.30 + rng.uniform(0, .09), rng.uniform(.15, .4), clack(rng.uniform(.8, 1.2))) for _ in range(9)]), .4, .10), .92)
    # 자석이 맞물림: 두 덩어리가 끌려와 붙는 "쯔-탁"
    save(f'snap_hit_{i + 1}', room(mix(.30, (0, .30, slide(.028, .8)), (.026, 1.2, clack(1.45)), (.029, .9, clack(1.05)), (.026, .85, thump(230, 78, .16, .038)), (.046, .35, clack(.9)), (.062, .16, clack(.8)))), .85)
save('pulse', reverb(mix(.5, (0, 1.2, thump(70, 165, .26, .075)), (0, .8, clack(1.8)), (.004, .7, whoosh(.26, 500, 2600, .10)), *[(.02 + i * .013, .5 - i * .045, clack(1 + i * .05)) for i in range(8)]), .35, .10))
save('chain', room(mix(.42, *[(i * .048, .75 - i * .12, turn('flick', True)) for i in range(4)], (0, .35, whoosh(.32, 1200, 4200, .35)))), .7)
for i in range(3):
    # 다이얼: 볼 디텐트가 홈을 타고 넘어가 떨어지는 두 박 + 톱니 몸통의 울림
    save(f'gear_tick_{i + 1}', room(mix(.10, (0, .45, resonate(strike(.05, .3), [(2900, .0022, 1), (4700, .0016, .8), (8200, .0009, .5)]) * 34), (.011, 1.0, resonate(strike(.06, .4, 2, .001), [(1450, .0040, 1), (2300, .0034, .9), (3650, .0026, .8), (6100, .0015, .6)]) * 34), (.013, .35, clack(1.6, .5)))), .72)
save('rod_switch', room(mix(.24, (0, .55, slide(.06, 1.1)), (.058, 1.0, clack(.85)), (.064, .8, resonate(strike(.08, .5), [(1900, .009, 1), (3170, .007, .7), (5230, .004, .5)]) * 26), (.085, .35, clack(1.3)))), .78)
squish = band(noise(.40), 380, 2300) * np.sin(np.linspace(0, np.pi, int(SR * .40))) ** 1.6
bubble = np.zeros(int(SR * .40))
for _ in range(26):
    at = int(rng.uniform(.03, .33) * SR); m = int(SR * .012); f = rng.uniform(500, 1500); k = np.arange(m) / SR
    bubble[at:at + m] += np.sin(2 * np.pi * (f * k + f * 14 * k * k)) * np.hanning(m) * rng.uniform(.2, .7)
save('lube', room(mix(.62, (0, .7, squish), (0, .5, bubble), (.36, .7, turn('wrist', True)), (.46, .8, turn('flick', True)))), .62)
save('tune_open', room(mix(.46, *[(.021 * i + rng.uniform(0, .004), .4 + .05 * i, clack(.75 + i * .06)) for i in range(7)], (.165, .4, slide(.05)), (.21, 1.1, clack(1.7)), (.215, .7, clack(1.2)))), .72)
# 룩어헤드: 큐브를 눈앞에서 살피는 동안의 숨죽인 두 번 돌림 + 아주 옅은 공기
save('look_ahead', reverb(mix(.55, (0, .6, turn('flick', True)), (.10, .8, turn('wrist', True)), (.0, .22, whoosh(.40, 1800, 5200, .7)), (.17, .10, bell(1568, .3, .10))), .4, .14), .66)
save('charged', reverb(mix(.95, *flurry(9, .52, False, .35, .9), (.55, 1.2, clack(1.9)), (.555, .9, clack(1.4)), (.55, .6, thump(170, 62, .24, .08)), (.55, .10, bell(784, .4, .14)), (.56, .08, bell(1175, .4, .14))), .5, .14), .85)

# 궁극기의 층 소리는 화면의 큐브가 한 수 돌 때마다 turn_* 이 따로 난다. 아래는 단계가 완성될 때의 무게만 맡는다
save('cfop_cross', reverb(mix(.60, (0, .9, thump(48, 120, .26, .12)), (0, .5, whoosh(.24, 300, 1500, .9)), (.225, 1.3, thump(170, 46, .34, .11)), (.225, 1.4, clack(2.1)), (.229, 1.0, clack(1.6)), (.236, .7, clack(1.2))), .5, .15))
for i in range(4):
    save(f'cfop_f2l_{i + 1}', reverb(mix(.30, (0, .4, slide(.03)), (.028, 1.2, clack(1.5)), (.032, 1.0, clack(1.1)), (.028, .8, thump(210, 78, .16, .045)), (.05, .4, clack(.9))), .3, .10))
save('cfop_oll', reverb(mix(.62, (0, .9, whoosh(.36, 900, 3600, .72)), *[(.014 * i, .10 + .012 * i, clack(.8)) for i in range(14)], (.2, 1.2, thump(330, 62, .30, .08)), (.2, 1.2, clack(1.7)), (.206, .8, clack(1.2))), .5, .16))
save('cfop_pll', reverb(mix(.50, (0, .7, whoosh(.24, 1400, 4600, .85)), (.09, .9, clack(1.4)), (.15, 1.0, clack(1.2)), (.20, 1.1, clack(1.5)), (.20, .6, thump(180, 80, .16, .05))), .4, .12))
# 완성: 손바닥이 타이머 패드를 치는 소리 + 큐브가 한 번에 맞물림 + 조각이 바닥에 쏟아짐
pad = resonate(strike(.3, 1.6, 3, .004), [(92, .060, 1.5), (168, .040, 1.2), (310, .022, .8), (620, .010, .5)]) * 26
scatter = [(.10 + rng.uniform(0, 1) ** 1.4 * .85, rng.uniform(.10, .42) * (1 - i / 60), clack(rng.uniform(.8, 1.6))) for i in range(44)]
save('cfop_burst', reverb(mix(1.5, (0, 1.5, pad), (0, 1.3, thump(165, 32, .95, .26)), (0, .9, low(noise(.9), 800) * env(.9, .001, .13) * 3), (0, 1.7, clack(2.6)), (.004, 1.3, clack(1.9)), (.009, 1.0, clack(1.4)), (0, .5, band(noise(.5), 1200, 7000) * env(.5, .0005, .04)), *scatter), .8, .16), .95)
# 단계가 넘어갈 때: 패널 하나가 홈에 끼워지는 소리. 게임에서 단계마다 음높이를 올린다
for i in range(2):
    save(f'cfop_solve_{i + 1}', room(mix(.24, (0, .35, slide(.030, .9)), (.028, 1.2, clack(1.35)), (.032, .9, clack(1.0)), (.028, .9, resonate(strike(.18, .5, 2, .001), [(1180, .016, 1), (2210, .012, .8), (3480, .008, .7), (5900, .004, .5)]) * 26), (.028, .6, thump(190, 84, .14, .036)))), .78)
# 무기 연계: 세 박자로 맞물리고 바람이 모였다 터진다
save('crossover', reverb(mix(.70, (0, .5, whoosh(.20, 900, 4200, .85)), (.06, .5, clack(.9)), (.11, .7, clack(1.1)), (.17, 1.5, clack(1.9)), (.174, 1.0, clack(1.3)), (.17, 1.1, thump(210, 58, .32, .09)), (.17, .6, band(noise(.3), 2500, 10000) * env(.3, .0005, .030)), (.19, .35, whoosh(.36, 700, 3000, .10))), .5, .16), .9)
# 자석 말뚝: 바닥에 박히는 소리들 뒤로 무거운 것이 끌려온다
save('anchor', reverb(mix(1.05, *[(.022 * i + rng.uniform(0, .006), .75, clack(rng.uniform(1.2, 1.8))) for i in range(6)], (0, .9, thump(140, 52, .34, .10)), (.10, .9, low(noise(.80), 420) * np.linspace(.2, 1, int(SR * .80)) ** 1.6 * 2.2), (.12, .55, whoosh(.78, 260, 1300, .92)), (.90, .9, clack(2.1)), (.90, .8, thump(170, 60, .14, .05))), .5, .14), .88)
print('sounds ok', len(list(OUT.glob('*.ogg'))))
