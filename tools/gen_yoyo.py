"""요요 그림. 칸 384px, 가로 = 마감 4종, 세로 = 옆면(또렷 / 돌아서 번짐 / 완전히 번짐) + 손에 닿는 안쪽 벽. 맨 아래는 부속 띠."""
import math, pathlib, cairocffi as cairo, cv2, numpy as np
from PIL import Image
S = 384; SS = 2; TAU = math.tau; R = .49 * S * SS
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/assets/trick_yoyo/textures/entity'; OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(72)
# 몸통 밝은색, 몸통 어두운색, 림 밝은색, 림 어두운색, 각인색, 포인트색 둘
FIN = [((.80, .83, .87), (.42, .46, .52), (.97, .98, 1.0), (.50, .54, .60), (.13, .30, .52), (.13, .72, 1.0), (1.0, .30, .42)),
       ((.135, .14, .155), (.045, .047, .055), (.36, .37, .40), (.10, .105, .12), (.86, .88, .92), (1.0, .26, .22), (.95, .95, .97)),
       ((.055, .13, .23), (.012, .035, .075), (1.0, .84, .44), (.60, .38, .09), (1.0, .82, .42), (1.0, .82, .42), (.35, .85, .95)),
       ((.55, .45, .85), (.10, .10, .28), (.92, .96, 1.0), (.46, .50, .64), (1.0, 1.0, 1.0), (.40, 1.0, .90), (1.0, .45, .85))]
yy, xx = np.mgrid[0:S * SS, 0:S * SS].astype(np.float32); cx = S * SS / 2; X, Y = (xx - cx) / R, (cx - yy) / R; RR = np.hypot(X, Y); AA = np.arctan2(Y, X)
def aniso(a, sharp=1.0):
    """선반으로 깎은 금속: 각도에 따라 네 갈래로 빛이 뻗고, 반지름마다 가는 결이 있다"""
    rings = rng.normal(0, 1, 2400); rings = np.convolve(rings, np.ones(3) / 3, 'same'); fine = rings[np.clip((RR * 1500).astype(int), 0, 2399)]
    return np.clip(.50 + .34 * np.cos(2 * a - .9) * np.abs(np.cos(2 * a - .9)) + .12 * np.cos(4 * a + .5) + .055 * fine * sharp, 0, 1)
def lerp(a, b, k): return np.array(a, np.float32) + (np.array(b, np.float32) - np.array(a, np.float32)) * k[..., None]
def rainbow(t): return np.stack([.5 + .5 * np.cos(TAU * (t + k)) for k in (0, -.33, -.67)], -1)
def smooth(e0, e1, x): t = np.clip((x - e0) / (e1 - e0), 0, 1); return t * t * (3 - 2 * t)

def side(i):
    body, dark, rim, rdark, ink, a1, a2 = FIN[i]; k = aniso(AA)
    img = lerp(dark, body, .30 + .70 * k)
    if i == 3: img = np.clip(rainbow(AA / TAU * 1.0 + RR * .9 + .10 * np.sin(3 * AA)) * .72 + .16, 0, 1) * (.55 + .55 * k)[..., None]   # 불꽃 산화 티타늄
    if i == 1: img = lerp(dark, body, .45 + .30 * k + .10 * rng.normal(0, 1, k.shape).astype(np.float32))  # 샌드블라스트 무광
    img *= (.62 + .38 * smooth(.16, .34, RR) * (1 - .30 * smooth(.66, .84, RR)))[..., None]
    ring = smooth(.846, .852, RR); img = img * (1 - ring[..., None]) + lerp(rdark, rim, np.clip(.15 + .95 * aniso(AA + .5), 0, 1)) * ring[..., None]
    hub = 1 - smooth(.196, .202, RR); img = img * (1 - hub[..., None]) + lerp(rdark, rim, np.clip(.10 + 1.0 * aniso(AA - .4), 0, 1)) * hub[..., None]
    base = np.clip(img, 0, 1); surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, S * SS, S * SS); c = cairo.Context(surf); c.translate(cx, cx); c.scale(R, R)
    def arc(r, a, b, w, col, al=1): c.new_path(); c.arc(0, 0, r, a, b); c.set_source_rgba(*col, al); c.set_line_width(w); c.stroke()
    # 컵 바닥: 궤도 문양. 기울어진 타원 궤도 셋이 겹쳐 돌고 행성이 하나씩 있다
    for q in range(3):
        c.save(); c.rotate(TAU * q / 6); c.save(); c.scale(1, .40); c.new_path(); c.arc(0, 0, .500, 0, TAU); c.restore(); c.set_source_rgba(*ink, .95); c.set_line_width(.011); c.stroke()
        c.save(); c.scale(1, .40); c.new_path(); c.arc(0, 0, .462, .35, 2.5); c.restore(); c.set_source_rgba(*ink, .55); c.set_line_width(.006); c.stroke()
        for s in (0, 1):
            a = .62 + q * .25 + s * math.pi; px, py = .5 * math.cos(a), .2 * math.sin(a); c.new_path(); c.arc(px, py, .036 - .010 * s, 0, TAU); c.set_source_rgb(*((a1, a2)[s] if q != 1 else (a2, a1)[s])); c.fill_preserve(); c.set_source_rgba(*dark, 1); c.set_line_width(.008); c.stroke()
        c.restore()
    arc(.225, 0, TAU, .010, ink, .9); arc(.560, 0, TAU, .008, ink, .75); arc(.585, 0, TAU, .004, ink, .6)
    # 컵 벽: 세 갈래 긴 표시 (돌 때 번지는 띠가 된다)
    for q in range(3):
        a = TAU * q / 3 + .3
        for d, w, col in ((0, .020, a1), (.10, .009, ink), (.17, .009, ink)): arc(.70 + d * .45, a + d, a + .85 - d, w, col)
        c.new_path(); c.arc(.70 * math.cos(a - .10), .70 * math.sin(a - .10), .020, 0, TAU); c.set_source_rgb(*a2); c.fill()
    # 림: 72 눈금 (회전계)
    for k2 in range(72):
        a = TAU * k2 / 72; big = k2 % 6 == 0; c.save(); c.rotate(a); c.move_to(.985, 0); c.line_to(.985 - (.075 if big else .040), 0); c.set_source_rgba(*(a1 if k2 % 24 == 0 else rdark), 1 if big else .85); c.set_line_width(.016 if big else .008); c.stroke(); c.restore()
    # 가운데 육각 구멍
    c.new_path(); [c.line_to(.085 * math.cos(TAU * n / 6), .085 * math.sin(TAU * n / 6)) for n in range(6)]; c.close_path(); c.set_source_rgb(.05, .055, .065); c.fill_preserve(); c.set_source_rgba(*rim, .8); c.set_line_width(.010); c.stroke()
    arc(.150, 0, TAU, .006, rdark, .8); surf.flush()
    a = np.frombuffer(surf.get_data(), np.uint8).reshape(S * SS, S * SS, 4).astype(np.float32) / 255; al = a[..., 3:]
    return np.clip(base * (1 - al) + a[..., 2::-1], 0, 1).astype(np.float32)

def spin(img, degrees, n):
    out = np.zeros_like(img)
    for k in range(n): out += cv2.warpAffine(img, cv2.getRotationMatrix2D((cx, cx), (k / (n - 1) - .5) * degrees, 1), (S * SS, S * SS), borderMode=cv2.BORDER_REPLICATE)
    out /= n; k = .80 + .40 * aniso(AA, .2); return np.clip(out * k[..., None] if degrees > 200 else out, 0, 1)

def wall(i):
    body, dark, rim, rdark, ink, a1, a2 = FIN[i]; k = aniso(AA + 1.1)
    img = lerp(dark, body, .25 + .75 * k)
    if i == 3: img = np.clip(rainbow(RR * 1.5 + .15 + AA / TAU * 1.0) * .72 + .16, 0, 1) * (.55 + .55 * k)[..., None]
    if i == 1: img = lerp(dark, body, .45 + .35 * k)
    ring = smooth(.888, .894, RR); img = img * (1 - ring[..., None]) + lerp(rdark, rim, np.clip(.15 + .95 * k, 0, 1)) * ring[..., None]
    for r, w, col in ((.80, .008, a1), (.62, .003, dark), (.50, .003, dark)): m = 1 - smooth(w, w + .004, np.abs(RR - r)); img = img * (1 - m[..., None]) + np.array(col, np.float32) * m[..., None]
    img *= (.45 + .55 * smooth(.16, .60, RR))[..., None]; return np.clip(img, 0, 1).astype(np.float32)

atlas = np.zeros((S * 4 + 128, S * 4, 3), np.float32); down = lambda im: cv2.resize(im, (S, S), interpolation=cv2.INTER_AREA)
for i in range(4):
    a = side(i); full = spin(a, 360, 91)
    if i == 3: m = (smooth(.21, .23, RR) * (1 - smooth(.83, .845, RR)))[..., None] * .75; full = full * (1 - m) + np.clip(rainbow(RR * 1.7) * .70 + .20, 0, 1) * full.mean(-1, keepdims=True) * 1.9 * m   # 다 번지면 반지름마다 다른 색 고리가 된다
    for row, im in enumerate((a, spin(a, 46, 24), np.clip(full, 0, 1), wall(i))): atlas[row * S:(row + 1) * S, i * S:(i + 1) * S] = down(im)
# 부속 띠: [0] 강철 128 [1] 실리콘 패드 128 [2] 놋쇠 128 [3] 세라믹 128 [4~7] 줄 네 색 128x64 씩
y0 = S * 4; n = 128; u = np.arange(n) / n; v = u[:, None]
grain = np.convolve(rng.normal(0, 1, n), np.ones(3) / 3, 'same')[:, None]
steel = np.clip(.62 + .22 * np.cos(TAU * v * 2 + .6) + .04 * grain, 0, 1) * np.ones((n, n)); atlas[y0:, 0:n] = steel[..., None] * np.array([.93, .96, 1.0])
atlas[y0:, n:2 * n] = np.array([1.0, .52, .16]) * (.88 + .05 * rng.normal(0, 1, (n, n, 1))); atlas[y0:, 2 * n:3 * n] = steel[..., None] * np.array([1.0, .80, .42]); atlas[y0:, 3 * n:4 * n] = np.array([.95, .97, .98]) * (.96 + .02 * rng.normal(0, 1, (n, n, 1)))
yy2, xx2 = np.mgrid[0:64, 0:n]
for q, col in enumerate(((.98, .98, .95), (1.0, .30, .26), (1.0, .88, .30), (.45, 1.0, .85))):
    # 두 가닥이 꼬인 줄: 비스듬한 골이 가로로 이어진다
    ply = np.abs(np.sin(math.pi * (xx2 / n * 2 + yy2 / 64))) ** .7; fuzz = .94 + .06 * rng.normal(0, 1, (64, n)); atlas[y0 + (q % 2) * 64:y0 + (q % 2 + 1) * 64, 4 * n + (q // 2) * n:5 * n + (q // 2) * n] = (np.array(col)[None, None] * (.42 + .58 * ply)[..., None] * fuzz[..., None])
im = Image.fromarray((np.clip(atlas, 0, 1) * 255).astype('uint8')).convert('RGBA'); im.save(OUT / 'yoyo.png'); im.resize((im.width // 4, im.height // 4), Image.LANCZOS).save(OUT / 'yoyo_far.png')
for name in ('yoyo', 'yoyo_far'): (OUT / f'{name}.png.mcmeta').write_text('{ "texture": { "blur": true } }\n')
print(im.size)
