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

def clack(size=1.0, bright=1.0):
    """플라스틱 두 면이 부딪히는 소리: 짧은 공명 몇 개 + 잡음 한 톡"""
    d = 0.09; x = t(d); s = np.zeros_like(x)
    for f, a, k in ((1350, 1, .010), (2480, .8, .007), (3900, .55 * bright, .005), (6100, .35 * bright, .0035), (760, .55, .013)):
        s += a * np.sin(2 * np.pi * f / size * rng.uniform(.97, 1.03) * x + rng.uniform(0, 6)) * np.exp(-x / (k * size))
    return s * .45 + band(noise(d), 1800, 9000) * env(d, .0003, .004) * .7 * bright

def rustle(sec, lo=2200, hi=7000):
    """층이 미끄러지는 사각거림. 가운데가 가장 빠르다"""
    x = np.linspace(0, 1, int(SR * sec)); grain = band(noise(sec), lo, hi)
    grain *= .55 + .45 * np.abs(low(noise(sec), 140)) / .05 * .3
    return grain * np.sin(np.pi * x) ** 1.4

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

for i in range(4):
    save(f'turn_{i + 1}', mix(.16, (0, .22, rustle(.055)), (.040 + .004 * i, .9, clack(.92 + .05 * i)), (.062, .35, clack(.7, .7))), .7)
save('twist_light', mix(.36, (0, .8, whoosh(.26, 700, 2400, .42)), (.02, .25, rustle(.12)), (.115, .8, clack(.95)), (.15, .5, clack(.8)), (.185, .35, clack(.75))))
save('twist_heavy', mix(.46, (0, 1, whoosh(.34, 260, 1300, .45)), (.13, .9, thump(170, 62, .26, .09)), (.135, .9, clack(1.35)), (.18, .5, clack(1.2)), (.22, .35, clack(1.1))))
save('twist_finish', reverb(mix(.75, (0, .9, whoosh(.40, 300, 1700, .62)), *[(.03 + i * .028, .30 + i * .04, clack(.9 + i * .03)) for i in range(8)], (.27, 1.3, thump(210, 48, .42, .14)), (.27, 1, clack(1.7)), (.275, .4, band(noise(.3), 900, 6000) * env(.3, .001, .05))), .5, .16))
save('snap_hit', reverb(mix(.40, (0, 1, clack(1.15)), (0, 1, thump(240, 70, .22, .06)), (.012, .7, clack(.8)), (.004, .22, bell(1180, .35, .10))), .35, .12))
save('pulse', reverb(mix(.5, (0, 1.1, thump(95, 240, .30, .10)), (0, .35, bell(420, .4, .12, ((1, 1), (1.51, .6), (2.02, .3)))), (.02, .5, whoosh(.3, 900, 3600, .12))), .4, .15))
save('chain', reverb(mix(.5, *[(i * .055, .55 - i * .08, bell(880 * 2 ** (i * 5 / 12), .3, .08)) for i in range(4)], (0, .3, whoosh(.32, 1500, 4500, .3))), .5, .2))
save('gear_tick', mix(.09, (0, 1, clack(.62)), (.008, .5, clack(1.5, .4)), (0, .25, bell(3100, .06, .012))), .75)
save('rod_switch', mix(.22, (0, .8, clack(.8)), (.03, .4, rustle(.05)), (.075, 1, clack(1.25)), (.078, .35, bell(1650, .12, .03))), .8)
save('lube', mix(.42, (0, .9, band(noise(.4), 500, 2600) * np.sin(np.linspace(0, np.pi, int(SR * .4))) ** 2 * (.6 + .4 * np.sin(2 * np.pi * 9 * t(.4)))), (.27, .35, bell(740, .15, .05))), .6)
save('tune_open', reverb(mix(.40, *[(.018 * i, .5, clack(.7 + i * .05)) for i in range(6)], (.13, .8, clack(1.4)), (.13, .3, bell(620, .25, .08))), .3, .12), .7)
save('look_ahead', reverb(mix(.55, (0, .6, bell(1046, .5, .16)), (.07, .7, bell(1568, .5, .20)), (.0, .2, whoosh(.3, 2500, 6000, .6))), .5, .22), .7)
save('charged', reverb(mix(.85, *[(i * .045, .28 + i * .03, clack(1.1 - i * .05)) for i in range(9)], *[(i * .09, .45, bell(523 * 2 ** (s / 12), .6, .2)) for i, s in enumerate((0, 4, 7, 12))]), .6, .22))

def flurry(n, sec, size0, size1, g0=.35, g1=.6):
    return [(sec * i / n + rng.uniform(0, .004), g0 + (g1 - g0) * i / n, clack(size0 + (size1 - size0) * i / n)) for i in range(n)]

save('cfop_cross', reverb(mix(.60, *flurry(5, .24, 1.1, 1.0), (0, 1, thump(60, 150, .30, .16)), (.23, 1.2, thump(190, 52, .32, .11)), (.23, .5, bell(392, .35, .12))), .5, .2))
save('cfop_f2l', reverb(mix(.34, *flurry(4, .09, 1.0, .85), (.085, .9, clack(1.3)), (.085, .7, thump(230, 90, .18, .05)), (.085, .35, bell(587, .22, .07))), .35, .15))
save('cfop_oll', reverb(mix(.65, *flurry(7, .24, .95, .8), (0, .8, whoosh(.36, 1400, 4200, .75)), *[(.03 * i, .16, bell(660 * 2 ** (i / 12 * 2), .4, .12)) for i in range(7)], (.2, 1, thump(420, 80, .30, .08))), .6, .25))
save('cfop_pll', reverb(mix(.55, *flurry(8, .20, .85, .65, .35, .7), (0, .45, whoosh(.26, 1800, 5000, .85)), (.10, .5, bell(988, .3, .08)), (.16, .5, bell(1318, .3, .08))), .4, .2))
boom = mix(1.3, (0, 1.6, thump(190, 34, .95, .30)), (0, .9, low(noise(.9), 900) * env(.9, .001, .16) * 3), (0, 1.1, clack(2.2)), (0, .7, band(noise(.5), 1500, 8000) * env(.5, .0005, .05)),
           *[(.05 + rng.uniform(0, .42), rng.uniform(.10, .30), clack(rng.uniform(.7, 1.3))) for _ in range(26)],
           (.02, .55, bell(1046, .9, .30)), (.02, .45, bell(1318, .9, .30)), (.02, .40, bell(1568, .9, .30)))
save('cfop_burst', reverb(boom, .9, .22), .95)
print('sounds ok', len(list(OUT.glob('*.ogg'))))
