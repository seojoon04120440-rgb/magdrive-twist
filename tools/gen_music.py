"""딜러의 보스 음악 네 판. 진짜 첼로(튕기기·긋기)와 드럼 녹음(CC0)을 악보대로 연주시킨 스윙이다. 곡은 이 모드를 위해 새로 썼다.

    python3 tools/gen_music.py
"""
import functools, pathlib, subprocess, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt, fftconvolve
SR = 44100; ROOT = pathlib.Path(__file__).resolve().parent; F = ROOT / 'foley'; OUT = ROOT.parent / 'src/main/resources/assets/trick_casino/sounds'
rng = np.random.default_rng(7)
@functools.lru_cache(None)
def load(p):
    x = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', str(F / p), '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], capture_output=True, check=True).stdout, np.float32).astype(float)
    k = int(np.argmax(np.abs(x) > .06 * np.abs(x).max())); x = x[max(0, k - 60):]; return x / np.abs(x).max()
CELLO = {'C2': 36, 'G2': 43, 'D3': 50, 'A3': 57}; SAX = {'sax06': 62, 'sax00': 63, 'sax08': 64, 'sax04': 66, 'sax10': 67}
def pitch(x, semis, n):
    r = 2 ** (semis / 12); m = min(n, int((len(x) - 2) / r)); t = np.arange(m) * r; i = t.astype(int); f = t - i; return x[i] * (1 - f) + x[i + 1] * f
def env(x, sec, rel=.08, att=.004):
    n = min(len(x), int((sec + rel) * SR)); x = x[:n].copy(); a = min(n, max(2, int(att * SR))); x[:a] *= np.linspace(0, 1, a); r = min(n, int(rel * SR)); x[-r:] *= np.cos(np.linspace(0, np.pi / 2, r)) ** 2; return x
def cello(kind, m, sec, take=1, rel=.12, att=.004):
    n = min(CELLO, key=lambda k: abs(CELLO[k] - m) + (3 if CELLO[k] > m + 2 else 0)); return env(pitch(load(f'novice_cello/{n} {kind} {take}.ogg'), m - CELLO[n], int((sec + rel + .1) * SR)), sec, rel, att)
def sax(m, sec): n = min(SAX, key=lambda k: abs(SAX[k] - m)); return env(pitch(load(f'kenney_sax/{n}.ogg'), m - SAX[n], int((sec + .1) * SR)), sec, .07)
def drum(n, rate=0., sec=1.2, rel=.3): return env(pitch(load(n), rate, int((sec + rel) * SR)), sec, rel, .0005)
def filt(x, kind, f): return sosfilt(butter(2, f, kind, fs=SR, output='sos'), x)
# ---- 악보: D 단조 16마디 -------------------------------------------------------
CH = [('Dm6', 38, (62, 65, 69, 71)), ('Dm6', 38, (62, 65, 69, 71)), ('Gm6', 43, (58, 62, 64, 67)), ('A7', 45, (61, 64, 67, 70)), ('Dm6', 38, (62, 65, 69, 71)), ('Bb7', 46, (58, 62, 65, 68)), ('Em7b5/A7', 40, (62, 64, 67, 70)), ('Dm', 38, (62, 65, 69, 74)),
      ('Gm', 43, (58, 62, 65, 67)), ('C7', 36, (58, 60, 64, 67)), ('F', 41, (57, 60, 65, 69)), ('Bb', 46, (58, 62, 65, 69)), ('Em7b5', 40, (58, 62, 64, 67)), ('A7', 45, (61, 64, 67, 70)), ('Dm', 38, (62, 65, 69, 74)), ('A7', 45, (61, 64, 67, 73))]
THIRD = {'Dm6': 3, 'Gm6': 3, 'A7': 4, 'Bb7': 4, 'Em7b5/A7': 3, 'Dm': 3, 'Gm': 3, 'C7': 4, 'F': 4, 'Bb': 4, 'Em7b5': 3}
MEL = [[(0, 1, 62), (1, .5, 65), (1.5, .5, 64), (2, 1, 62), (3, .5, 61), (3.5, .5, 62)], [(0, 2.5, 69), (3, .5, 68), (3.5, .5, 69)], [(0, 1, 70), (1, .5, 69), (1.5, .5, 67), (2, 1, 64), (3, 1, 67)], [(0, 2.5, 61), (3, .5, 64), (3.5, .5, 67)],
       [(0, 1, 65), (1, .5, 69), (1.5, .5, 68), (2, 1, 69), (3, .5, 74), (3.5, .5, 72)], [(0, 1.5, 70), (1.5, .5, 68), (2, 1.5, 65), (3.5, .5, 62)], [(0, 1, 64), (1, .5, 67), (1.5, .5, 70), (2, 1, 69), (3, 1, 61)], [(0, 2, 62), (2.5, .5, 57), (3, 1, 62)],
       [(0, 1.5, 70), (1.5, .5, 69), (2, 1, 70), (3, 1, 74)], [(0, 1.5, 72), (1.5, .5, 70), (2, 2, 64)], [(0, 1.5, 69), (1.5, .5, 67), (2, 1, 69), (3, 1, 72)], [(0, 1.5, 70), (1.5, .5, 69), (2, 2, 62)], [(0, 1, 67), (1, 1, 70), (2, 1, 74), (3, 1, 70)], [(0, 1.5, 73), (1.5, .5, 70), (2, 1, 67), (3, 1, 64)], [(0, 1, 65), (1, 1, 62), (2, 2, 57)], [(0, .5, 61), (.5, .5, 64), (1, .5, 67), (1.5, .5, 70), (2, 2, 73)]]
class Band:
    def __init__(s, bpm, bars, swing): s.q = 60 / bpm; s.n = int(round(bars * 4 * s.q * SR)); s.L = np.zeros(s.n); s.R = np.zeros(s.n); s.wetL = np.zeros(s.n); s.sw = swing; s.bars = bars
    def t(s, bar, beat): f = beat % 1; b = int(beat); return (bar * 4 + b + (f * 2 * s.sw if f <= .5 else s.sw + (f - .5) * 2 * (1 - s.sw))) * s.q
    def add(s, bar, beat, x, g, pan=0., wet=.2, late=0.):
        i = int((s.t(bar, beat) + late + rng.normal(0, .0035)) * SR) % s.n; a = (pan + 1) * np.pi / 4; idx = (i + np.arange(len(x))) % s.n
        # 끝을 넘긴 울림은 처음으로 돌아온다: 이음매 없는 반복
        np.add.at(s.L, idx, x * g * np.cos(a) * 1.3); np.add.at(s.R, idx, x * g * np.sin(a) * 1.3); np.add.at(s.wetL, idx, x * g * wet)
    def master(s, loud):
        out = []
        for ch, seed in ((s.L, 1), (s.R, 2)):
            r = np.random.default_rng(seed); n = int(1.5 * SR); ir = r.normal(0, 1, n) * np.exp(-np.arange(n) / (n * .20)); ir = filt(filt(ir, 'high', 250), 'low', 5200); ir[:int(.012 * SR)] = 0; ir /= np.sqrt((ir ** 2).sum())
            w = fftconvolve(np.concatenate([s.wetL[-n:], s.wetL]), ir)[n:n + s.n]; x = np.concatenate([(ch + w)[-SR:], ch + w]); x = x + .9 * filt(x, 'high', 3200); out.append(filt(x, 'high', 32)[SR:])
        x = np.stack(out, 1); e = np.sqrt((x ** 2).mean()); x *= 10 ** (loud / 20) / e; return np.tanh(x * 1.05) * .93
def walk(b, bar, i, g, busy=0):
    name, root, _ = CH[i % 16]; nxt = CH[(i + 1) % 16][1]; low = lambda m: m - 12 if m > 43 else m
    third = THIRD[name]; five = 6 if 'b5' in name else 7
    line = [root, root + third, root + five, nxt + (1 if (i % 2) else -1)] if i % 4 != 1 else [root, root + five, root + 12 if root < 40 else root + third, nxt - 1]
    if name == 'Em7b5/A7': line = [40, 46, 45, 49 - 12 + 0]
    for k, m in enumerate(line):
        m = low(m) if low(m) >= 31 else m
        b.add(bar, k, filt(cello('Pluck', m - 0, b.q * .92, 1 + (k + bar) % 2, .06), 'low', 1900), g * (1. if k % 2 == 0 else .88), -.05, .06)
        b.add(bar, k, cello('Pluck', m, b.q * .5, 1 + (k + bar) % 2, .05), g * .28, -.05, .05)
        if busy and k in (1, 3) and (bar + k) % busy == 0: b.add(bar, k + .5, filt(cello('Pluck', m, b.q * .3, 2, .04), 'low', 1700), g * .55, -.05, .05)
def tune(b, bar, i, g, octave=0, kind='Sustain', pan=.18, short=1.):
    for beat, d, m in MEL[i % 16]:
        sec = d * b.q * .96 * short; x = cello(kind, m + octave, sec, 1, .10, .035 if kind == 'Sustain' else .003)
        if kind == 'Sustain' and sec > .35:
            n = np.arange(len(x)); vib = 1 + .06 * np.sin(2 * np.pi * 5.4 * n / SR) * np.clip(n / SR / .3 - .6, 0, 1); x = x * vib
        b.add(bar, beat, x, g * (1.05 if beat == 0 else .95), pan, .34)
def chord(b, bar, beat, i, sec, g, kind='Sforzando', drop=12):
    for k, m in enumerate(CH[i % 16][2]): b.add(bar, beat, cello(kind, m - drop + (12 if drop and m - drop < 50 else 0), sec, 1 + k % 2, .09), g * (.8 if k in (1, 2) else 1), -.5 + .33 * k, .3)
def horns(b, bar, beat, i, sec, g):
    for k, m in enumerate(CH[i % 16][2][1:]): b.add(bar, beat, sax(m, sec), g, .45 - .3 * k, .3)
def ride(b, bar, g, busy=True):
    for beat in ((0, 1, 1.5, 2, 3, 3.5) if busy else (0, 1, 2, 3)): b.add(bar, beat, drum('karoryfer_drums/ride.ogg', 0, .5, .5), g * 1.6 * (.75 if beat % 1 else 1.) * (1.15 if beat in (1, 3) else 1), .4, .1)
def song(part):
    if part == 1:   # 느긋한 스윙: 손가락 튕기기, 걷는 베이스, 튕기는 선율 → 긋는 선율
        b = Band(116, 32, .64)
        for bar in range(32):
            i = bar % 16; walk(b, bar, i, .95)
            for beat in (1, 3): b.add(bar, beat, drum('toolbox/SNAP.ogg', 0, .25, .1), .42, .25, .5); b.add(bar, beat, drum('karoryfer_drums/hat_tight.ogg', 0, .12, .05), 0.48, .35, .08)
            if bar >= 8: ride(b, bar, .16)
            if bar % 2 == 0: b.add(bar, 0, drum('karoryfer_drums/kick.ogg', 0, .3, .2), .32, 0, .05)
            if bar < 8: tune(b, bar, i, .52, 0, 'Pluck', .2)
            elif bar < 16: tune(b, bar, i, .40)
            elif bar < 24: tune(b, bar, i, .36, 0); tune(b, bar, i, .22, -12, 'Pluck', -.25)
            else: tune(b, bar, i, .42)
            if bar >= 12 and bar % 2: chord(b, bar, 1.5, i, .16, .15); chord(b, bar, 3, i, .12, .11)
            if bar % 8 == 7: [b.add(bar, 2 + k * .5, drum('karoryfer_drums/snare_small.ogg', 0, .2, .1), .14 + .05 * k, -.1, .2) for k in range(4)]
            if bar % 16 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.6, 1.2), .15, -.4, .2)
        return b.master(-17.5)
    if part == 2:   # 판돈을 올린다: 드럼 전부, 브라스처럼 때리는 첼로와 색소폰
        b = Band(142, 32, .62)
        for bar in range(32):
            i = bar % 16; walk(b, bar, i, .98, 2); ride(b, bar, .20)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/hat_tight.ogg', 0, .1, .05), 0.54, .35, .06); b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 0, .25, .15), .22 if bar < 8 else .30, -.1, .16)
            for beat in (0, 2): b.add(bar, beat, drum('karoryfer_drums/kick.ogg', 0, .3, .2), .48, 0, .05)
            if bar % 4 == 3: b.add(bar, 2.5, drum('karoryfer_drums/kick.ogg', 0, .3, .2), .40, 0, .05)
            tune(b, bar, i, .40, 0)
            if bar >= 16: tune(b, bar, i, .20, 12, 'Sustain', -.3)
            for beat, g in (((0, 1.), (1.5, .9)) if bar % 2 == 0 else ((.5, .8), (2, 1.), (3.5, .85))): chord(b, bar, beat, i, .15, .20 * g); horns(b, bar, beat, i, .16, .16 * g)
            if bar % 8 == 7:
                for k, d in enumerate(('snare', 'snare', 'tom_hi', 'tom_hi', 'tom_lo', 'tom_lo')): b.add(bar, 1 + k * .5, drum(f'karoryfer_drums/{d}.ogg', 0, .3, .2), .26 + .03 * k, .3 - .12 * k, .18)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.6, 1.2), .24, -.4, .2)
        return b.master(-16.)
    if part == 4:   # 하우스: 한 음 한 음 내려앉는 저음, 반 박자 느린 선율, 가끔 멎는 숨
        b = Band(152, 32, .60); down = -3
        for bar in range(32):
            i = bar % 16; root = CH[i][1] + down; root = root if root >= 36 else root + 12
            for k in range(8):
                m = root + (0, 0, 7, 0, 1, 0, 6, 0)[k]; b.add(bar, k * .5, cello('Sforzando', m, b.q * .32, 1 + k % 2, .05), .34 * (1.3 if k in (0, 4) else .85), -.2 + .1 * (k % 2), .18)
            b.add(bar, 0, cello('Sustain', root, b.q * 3.6, 1, .3, .06), .34, .1, .3)
            for beat, g in ((0, 1.), (1.5, .8), (2.5, .9)): b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg', 0, .4, .3), .62 * g, 0, .12)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 0, .3, .2), .36, -.1, .3)
            for k, d in enumerate(('tom_lo', 'tom_lo', 'tom_hi')): b.add(bar, 3 + k / 3, drum(f'karoryfer_drums/{d}.ogg', 0, .3, .2), .22 + .05 * k, .3 - .25 * k, .2)
            if bar >= 4: tune(b, bar, i, .36, down); tune(b, bar, i, .26 if bar >= 16 else .16, down + 12, 'Sustain', -.35)
            for beat, g in (((0, 1.), (2.5, .9)) if bar % 2 == 0 else ((1.5, 1.), (3.5, .8))):
                chord(b, bar, beat, i, .14, .13 * g)
                for k, m in enumerate(CH[i][2][1:]): b.add(bar, beat, sax(m + down, .2), .20 * g, .45 - .3 * k, .4)
            if bar >= 8: ride(b, bar, .16, False)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.8, 1.4), .28, -.4, .3)
            if bar % 8 == 7: [b.add(bar, k * .5, drum('karoryfer_drums/snare.ogg', 0, .2, .15), .16 + .035 * k, -.1, .2) for k in range(8)]
        return b.master(-15.)
    if part == 'vault':   # 대금고: 느리고 무거운 행진. 쇠를 두드리는 박자 위로 낮은 금관 같은 첼로
        b = Band(104, 24, .54)
        for bar in range(24):
            i = bar % 16; root = CH[i][1]
            for beat in (0, 1, 2, 3):
                b.add(bar, beat, cello('Sforzando', root + (0 if beat % 2 == 0 else 7), b.q * .55, 1 + beat % 2, .08), .52 if beat == 0 else .38, -.15, .2); b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg', 0, .4, .3), .62 if beat % 2 == 0 else .34, 0, .12)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', -3, .3, .25), .38, -.1, .34); b.add(bar, beat, drum('karoryfer_drums/hat_tight.ogg', -5, .2, .1), .5, .3, .2)
            if bar % 2 == 1:
                for k in range(3): b.add(bar, 3 + k / 3, drum('karoryfer_drums/tom_lo.ogg', -2, .3, .25), .24 + .05 * k, .25, .25)
            b.add(bar, 0, cello('Sustain', root + 12, b.q * 3.7, 1, .3, .05), .22, .3, .35)
            if bar >= 2:
                for m in (0, 12): tune(b, bar, i, .34 if m == 0 else (.20 if bar >= 8 else .0), m, 'Sustain', .15 - .03 * m)
            for beat, g in ((0, 1.), (2.5, .7)): horns(b, bar, beat, i, .30, .18 * g); chord(b, bar, beat, i, .24, .16 * g)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', -2, 2., 1.6), .30, -.4, .35)
        return b.master(-15.5)
    if part == 'train':   # 종착역: 바퀴가 이음매를 밟는 박자(따닥-따닥)로 달리는 재즈
        b = Band(164, 32, .56)
        for bar in range(32):
            i = bar % 16; walk(b, bar, i, .92, 2)
            for beat in (0, 1, 2, 3):   # 칙칙폭폭
                for k, g in ((0, .34), (.25, .14), (.5, .24), (.75, .14)): b.add(bar, beat + k, drum('karoryfer_drums/snare_small.ogg', 2 if k else 0, .07, .05), g * (.8 if bar < 4 else 1), .25, .1)
            for beat in (0, 2): b.add(bar, beat, drum('karoryfer_drums/kick.ogg', 0, .3, .2), .5, 0, .06); b.add(bar, beat + .5, drum('karoryfer_drums/kick.ogg', 2, .2, .15), .26, 0, .06)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 0, .2, .15), .30, -.1, .18)
            for k in range(8): m = CH[i][2][(0, 2, 1, 2, 3, 2, 1, 2)[k]] - 12; b.add(bar, k * .5, cello('Pluck', m, b.q * .3, 1 + k % 2, .05), .22, -.4, .2)
            if bar >= 4: tune(b, bar, i, .38, 0); tune(b, bar, i, .22 if bar >= 16 else .10, 12, 'Sustain', -.35)
            if bar % 8 in (3, 7):
                for m, g in ((62, .22), (65, .20), (69, .18)): b.add(bar, 2, sax(m, .42), g, .4, .6); b.add(bar, 3, sax(m, .42), g, .4, .6)   # 멀리서 우는 기적
            for beat, g in (((0, 1.), (2.5, .8)) if bar % 2 == 0 else ((1.5, .9), (3.5, .7))): chord(b, bar, beat, i, .13, .15 * g)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.6, 1.2), .22, -.4, .25)
        return b.master(-15.5)
    if part == 'golem':   # 폐공장: 기계처럼 딱딱 끊는 저음과 망치질. 스윙 없이 똑바로
        b = Band(126, 32, .5); RIFF = (0, 0, 12, 0, 3, 0, 5, 6)
        for bar in range(32):
            i = bar % 16; root = CH[i][1]; root = root - 12 if root > 43 else root
            for k in range(8): b.add(bar, k * .5, cello('Sforzando', root + RIFF[k], b.q * .34, 1 + k % 2, .05), .46 * (1.25 if k % 4 == 0 else .85), -.15 + .1 * (k % 2), .12)
            for beat in (0, 1, 2, 3): b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg', 0, .3, .2), .62, 0, .08)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', -2, .3, .2), .42, -.1, .28)
            for k in range(16): b.add(bar, k * .25, drum('karoryfer_drums/hat_tight.ogg', (0, 5, 3, 7)[k % 4], .07, .04), (.50, .20, .34, .20)[k % 4], .45 if k % 2 else -.45, .08)   # 톱니가 맞물리는 소리
            for beat in ((.75, 2.75) if bar % 2 else (1.5, 3.25)): b.add(bar, beat, drum('karoryfer_drums/ride.ogg', 7, .16, .2), .42, -.5, .4)
            if bar >= 4: tune(b, bar, i, .42, 0, 'Sustain', .15)
            if bar >= 16: tune(b, bar, i, .24, 12, 'Sustain', -.35)
            for beat, g in (((0, 1.), (2.5, .8)) if bar % 2 == 0 else ((0, .8), (1.5, .9), (3, .9))): horns(b, bar, beat, i, .16, .22 * g); chord(b, bar, beat, i, .13, .17 * g)
            if bar % 4 == 3: [b.add(bar, 3 + k * .25, drum('karoryfer_drums/tom_lo.ogg', -3 + k, .2, .15), .34, .3 - .2 * k, .2) for k in range(4)]
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', -1, 1.8, 1.4), .28, -.4, .3)
        return b.master(-15.5)
    if part == 'puppet':   # 버려진 극장: 태엽 상자 같은 왈츠. 3박자라 4박 마디 48개 = 왈츠 64마디
        b = Band(168, 48, .5); P = [(0, 'Dm'), (0, 'Dm'), (5, 'Gm'), (7, 'A7'), (0, 'Dm'), (8, 'Bb'), (2, 'Em'), (7, 'A7')]; TRI = {'Dm': (62, 65, 69), 'Gm': (62, 67, 70), 'A7': (61, 64, 67), 'Bb': (62, 65, 70), 'Em': (64, 67, 70)}
        W1 = [[(0, 2, 69), (2, 1, 68)], [(0, 1, 69), (1, 1, 74), (2, 1, 77)], [(0, 2, 74), (2, 1, 70)], [(0, 3, 73)], [(0, 1, 74), (1, 1, 69), (2, 1, 65)], [(0, 2, 70), (2, 1, 74)], [(0, 1, 76), (1, 1, 74), (2, 1, 70)], [(0, 2, 69), (2, 1, 61)]]
        W2 = [[(0, 1, 62), (1, 1, 65), (2, 1, 69)], [(0, 2, 74), (2, .5, 73), (2.5, .5, 74)], [(0, 1, 79), (1, 1, 77), (2, 1, 74)], [(0, 2, 76), (2, 1, 73)], [(0, 1.5, 77), (1.5, .5, 76), (2, 1, 74)], [(0, 1, 74), (1, 1, 70), (2, 1, 65)], [(0, 1, 67), (1, 1, 70), (2, 1, 76)], [(0, 1, 74), (1, 1, 73), (2, 1, 69)]]
        for w in range(64):
            at = w * 3; deg, name = P[w % 8]; root = 38 + deg; root = root if root < 44 else root - 12; loud = 1. if w >= 8 else .7; line = (W1 if w // 8 % 2 == 0 else W2)[w % 8]
            b.add(0, at, cello('Pluck', root, b.q * .9, 1 + w % 2, .1), .75 * loud, -.05, .12); b.add(0, at, drum('karoryfer_drums/kick.ogg', 0, .3, .2), .42 * loud, 0, .1)
            for k in (1, 2):
                for q, m in enumerate(TRI[name]): b.add(0, at + k, cello('Pluck', m - 0, b.q * .4, 1 + (w + q) % 2, .05), .22 * loud, -.5 + .3 * q, .22)
                b.add(0, at + k, drum('karoryfer_drums/hat_tight.ogg', 2, .08, .05), .36 * loud, .35, .12)
            for beat, d, m in line:
                b.add(0, at + beat, cello('Pluck', m + 12, d * b.q * .8, 1, .12), .34, .35, .5)   # 태엽 상자
                if w >= 16:
                    x = cello('Sustain', m, d * b.q * .95, 1, .1, .03); b.add(0, at + beat, x, .40, .1, .34)
                if w >= 32: b.add(0, at + beat, sax(m, d * b.q * .8) if 60 <= m <= 72 else cello('Sustain', m - 12, d * b.q * .95, 1, .1, .03), .20, -.35, .34)
            if w >= 32:
                b.add(0, at, drum('karoryfer_drums/kick_big.ogg', 0, .3, .25), .40, 0, .1); [b.add(0, at + k, drum('karoryfer_drums/snare_small.ogg', 0, .12, .1), .22, -.1, .2) for k in (1, 2)]
                for k in range(6): b.add(0, at + k * .5, cello('Sforzando', TRI[name][(0, 1, 2, 1, 2, 1)[k]] - 12, b.q * .3, 1 + k % 2, .05), .16, -.4, .2)
            if w % 16 == 0: b.add(0, at, drum('karoryfer_drums/crash.ogg', 0, 1.6, 1.3), .20 if w < 32 else .28, -.4, .3)
            if w % 8 == 7: [b.add(0, at + k * .5, drum('karoryfer_drums/tom_hi.ogg', 4 - k, .2, .15), .16 + .03 * k, .3 - .12 * k, .25) for k in range(6)]
        return b.master(-16.)
    if part in ('joker', 'encore'):   # 조커: 비틀거리며 뛰는 서커스 행진. 앙코르는 한 음 높이, 더 빠르고 전부 함께
        hot = part == 'encore'; b = Band(188 if hot else 164, 32, .5); up = 2 if hot else 0
        J = [('Dm', 38), ('A7', 45), ('Dm', 38), ('Bb', 46), ('Gm', 43), ('Dm', 38), ('Em7b5', 40), ('A7', 45), ('F', 41), ('C7', 36), ('F', 41), ('Bb', 46), ('Gm', 43), ('Dm', 38), ('A7', 45), ('Dm', 38)]
        TR = {'Dm': (62, 65, 69), 'A7': (61, 64, 67), 'Bb': (62, 65, 70), 'Gm': (62, 67, 70), 'Em7b5': (64, 67, 70), 'F': (60, 65, 69), 'C7': (60, 64, 70)}
        T = [[(0, .5, 74), (.5, .5, 73), (1, .5, 74), (1.5, .5, 69), (2, 1, 65), (3, .5, 66), (3.5, .5, 67)], [(0, .5, 69), (.5, .5, 68), (1, .5, 69), (1.5, .5, 73), (2, 1.5, 76), (3.5, .5, 75)], [(0, .5, 74), (.5, .5, 77), (1, .5, 76), (1.5, .5, 74), (2, 1, 69), (3, 1, 62)], [(0, 1, 70), (1, .5, 69), (1.5, .5, 68), (2, 1.5, 65), (3.5, .5, 66)],
             [(0, .5, 67), (.5, .5, 66), (1, .5, 67), (1.5, .5, 70), (2, 1, 74), (3, 1, 70)], [(0, .5, 69), (.5, .5, 70), (1, .5, 69), (1.5, .5, 65), (2, 2, 62)], [(0, .5, 64), (.5, .5, 67), (1, .5, 70), (1.5, .5, 74), (2, .5, 76), (2.5, .5, 74), (3, .5, 70), (3.5, .5, 67)], [(0, 1, 69), (1, 1, 73), (2, 1, 69), (3, .5, 70), (3.5, .5, 71)],
             [(0, 1.5, 72), (1.5, .5, 69), (2, 1, 65), (3, 1, 69)], [(0, 1.5, 70), (1.5, .5, 67), (2, 1, 64), (3, 1, 67)], [(0, .5, 69), (.5, .5, 70), (1, .5, 71), (1.5, .5, 72), (2, 1, 77), (3, 1, 72)], [(0, 1.5, 74), (1.5, .5, 70), (2, 2, 65)],
             [(0, .5, 67), (.5, .5, 70), (1, .5, 74), (1.5, .5, 70), (2, 1, 79), (3, 1, 74)], [(0, .5, 77), (.5, .5, 76), (1, .5, 74), (1.5, .5, 69), (2, 1, 65), (3, 1, 69)], [(0, .5, 73), (.5, .5, 72), (1, .5, 71), (1.5, .5, 70), (2, .5, 69), (2.5, .5, 68), (3, .5, 67), (3.5, .5, 64)], [(0, 1, 62), (1, 1, 69), (2, 1, 74), (3, .5, 0), (3.5, .5, 0)]]
        for bar in range(32):
            i = bar % 16; name, root = J[i]; root = root - 12 if root > 43 else root; root += up
            for beat, m in ((0, root), (2, root + 7 if root < 38 else root - 5)): b.add(bar, beat, cello('Pluck', m, b.q * .8, 1 + bar % 2, .07), .8, -.05, .1); b.add(bar, beat, cello('Sforzando', m, b.q * .4, 1, .06), .30, -.05, .12); b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg' if hot else 'karoryfer_drums/kick.ogg', 0, .3, .2), .55, 0, .06)
            for beat in (1, 3):   # 쿵짝
                for q, m in enumerate(TR[name]): b.add(bar, beat, sax(m + up, .10), .20, .5 - .3 * q, .3); b.add(bar, beat, cello('Sforzando', m + up - 12, .12, 1 + q % 2, .05), .15, -.5 + .3 * q, .2)
                b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 0, .18, .12), .34 if hot else .26, -.1, .18); b.add(bar, beat, drum('karoryfer_drums/hat_tight.ogg', 0, .1, .05), .5, .35, .08)
            if hot or bar >= 16:
                for k in range(8): b.add(bar, k * .5, drum('karoryfer_drums/snare_small.ogg', 1, .08, .06), .20 if k % 2 else .28, .2, .12)
            if hot:
                for k in range(8): b.add(bar, k * .5, cello('Sforzando', TR[name][(0, 1, 2, 1, 2, 1, 0, 1)[k]] + up - 12, b.q * .32, 1 + k % 2, .05), .20, -.4, .15)
            for beat, d, m in T[i]:
                if not m: b.add(bar, beat, drum('karoryfer_drums/crash.ogg', 4, .14, .06), .22, -.3, .1); continue
                b.add(bar, beat, cello('Sustain' if d > .6 else 'Sforzando', m + up, d * b.q * .9, 1, .07, .02), .44, .12, .28)
                if hot or bar >= 16: b.add(bar, beat, cello('Pluck', m + up + 12, d * b.q * .7, 1, .08), .30, .4, .4)
                if hot: b.add(bar, beat, cello('Sustain' if d > .6 else 'Sforzando', m + up - 12, d * b.q * .9, 1, .07, .02), .26, -.35, .28)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.6, 1.2), .28, -.4, .25)
            if bar % 8 == 7: [b.add(bar, k * .5, drum('karoryfer_drums/' + ('tom_hi', 'tom_hi', 'snare', 'tom_lo', 'tom_lo', 'snare')[k - 2] + '.ogg', 0, .2, .15), .28, .3 - .1 * k, .2) for k in range(2, 8)]
        return b.master(-15.)
    if part == 'ring':   # 배틀 링: 손뼉과 킥이 끌고 가는 빠른 스윙. 한 음 높인 조
        b = Band(158, 40, .60); up = 2
        for bar in range(40):
            i = bar % 16; root = CH[i][1] + up; root = root - 12 if root > 44 else root
            for k, (beat, m) in enumerate(((0, root), (.5, root + 12), (1.5, root + 7), (2, root), (2.5, root + 12), (3.5, root + 5))): b.add(bar, beat, cello('Pluck', m, b.q * .45, 1 + k % 2, .06), .72 * (1.1 if beat in (0, 2) else .8), -.05, .08); b.add(bar, beat, cello('Sforzando', m, b.q * .25, 1 + k % 2, .05), .20, -.05, .08)
            for beat in (0, 1, 2, 3): b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg', 0, .25, .15), .52, 0, .05)
            for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 1, .2, .15), .36, -.1, .18); b.add(bar, beat, drum('toolbox/SNAP.ogg', 0, .25, .1), .50, .25, .4); b.add(bar, beat, drum('toolbox/SNAP.ogg', -3, .25, .1), .36, -.3, .4, .012)
            ride(b, bar, .18, bar >= 8)
            if bar >= 4: tune(b, bar, i, .40, up); tune(b, bar, i, .22 if bar >= 20 else .0, up + 12, 'Sustain', -.35)
            if bar < 8 or bar >= 24: tune(b, bar, i, .30, up + 12, 'Pluck', .4)
            for beat, g in (((0, 1.), (1.5, .8), (3, .9)) if bar % 2 == 0 else ((.5, .9), (2, 1.), (3.5, .8))):
                for k, m in enumerate(CH[i][2][1:]): b.add(bar, beat, sax(m + up, .13), .19 * g, .45 - .3 * k, .3)
                for k, m in enumerate(CH[i][2]): b.add(bar, beat, cello('Sforzando', m + up - 12, .13, 1 + k % 2, .06), .13 * g, -.5 + .3 * k, .25)
            if bar % 8 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.5, 1.2), .26, -.4, .2)
            if bar % 8 == 7: [b.add(bar, 2 + k * .25, drum('karoryfer_drums/' + ('snare', 'tom_hi', 'tom_lo')[k % 3] + '.ogg', 0, .15, .1), .24 + .02 * k, .3 - .08 * k, .18) for k in range(8)]
        return b.master(-15.5)
    b = Band(178, 48, .59)   # 올인: 쉬지 않는 첼로 연타 위로 선율이 옥타브로 울린다
    for bar in range(48):
        i = bar % 16; walk(b, bar, i, .90, 1); root = CH[i][1]
        for k in range(8):
            m = CH[i][2][(0, 1, 2, 1, 3, 1, 2, 1)[k]] - 12; b.add(bar, k * .5, cello('Sforzando', m, b.q * .30, 1 + k % 2, .05), .20 * (1.25 if k % 4 == 0 else 1.) * (1 if bar >= 8 or k % 2 == 0 else .6), -.35, .16)
        ride(b, bar, .22)
        for beat in (0, 1, 2, 3): b.add(bar, beat, drum('karoryfer_drums/kick_big.ogg' if beat == 0 else 'karoryfer_drums/kick.ogg', 0, .22, .15), .52 if beat % 2 == 0 else .34, 0, .05)
        for beat in (1, 3): b.add(bar, beat, drum('karoryfer_drums/snare.ogg', 0, .22, .15), .40, -.1, .16)
        if bar >= 16: b.add(bar, 3.5, drum('karoryfer_drums/snare.ogg', 0, .12, .1), .16, -.1, .12)
        if bar >= 4: tune(b, bar, i, .40, 0); tune(b, bar, i, .24 if bar < 32 else .32, 12, 'Sustain', -.3)
        for beat, g in (((0, 1.), (2.5, .9)) if bar % 2 == 0 else ((1, .9), (2.5, 1.), (3.5, .8))): chord(b, bar, beat, i, .13, .20 * g); horns(b, bar, beat, i, .15, .19 * g)
        if bar % 4 == 0: b.add(bar, 0, drum('karoryfer_drums/crash.ogg', 0, 1.4, 1.), .26 if bar % 8 == 0 else .15, -.4, .2)
        if bar % 8 == 7:
            for k, d in enumerate(('tom_hi', 'snare', 'tom_hi', 'snare', 'tom_lo', 'tom_lo', 'tom_lo', 'snare')): b.add(bar, k * .5, drum(f'karoryfer_drums/{d}.ogg', 0, .25, .2), .30 + .02 * k, .35 - .1 * k, .18)
        if bar % 16 == 15: b.add(bar, 0, drum('karoryfer_drums/kick_big.ogg', 0, .5, .4), .5, 0, .2)
    return b.master(-15.)
if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    import sys
    for part in ([int(a) if a.isdigit() else a for a in sys.argv[1:]] or (1, 2, 3, 4, 'vault', 'train', 'golem', 'puppet', 'joker', 'encore', 'ring')):
        rng = np.random.default_rng(7); x = song(part)
        with tempfile.NamedTemporaryFile(suffix='.wav') as w:
            wavfile.write(w.name, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16)); subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w.name, '-c:a', 'libvorbis', '-q:a', '4', str(OUT / (f'music_dealer_{part}.ogg' if isinstance(part, int) else f'music_{part}.ogg'))], check=True)
        print(part, f'{len(x) / SR:.1f}s peak {np.abs(x).max():.2f} seam {np.abs(x[0] - x[-1]).max():.3f}')
