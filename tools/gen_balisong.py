"""발리송 무늬. 마감 4종 × (핸들 192, 칼날 256, 재질 견본 64) = 2048 × 1536. 실제 회사의 로고나 각인은 쓰지 않는다."""
import pathlib, numpy as np
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/flipping_balisong/textures/entity"; OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(77); W, H = 2048, 1536
img = np.zeros((H, W, 3))
def col(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255.
def blur(a, k, axis):
    c = np.cumsum(np.concatenate([np.take(a, range(-k, 0), axis), a, np.take(a, range(0, k + 1), axis)], axis), axis); n = a.shape[axis]
    return (np.take(c, range(2 * k + 1, 2 * k + 1 + n), axis) - np.take(c, range(0, n), axis)) / (2 * k + 1)
def norm(a): return (a - a.mean()) / (a.std() + 1e-9)
def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
# 마감: 핸들 바탕, 모따기, 홈, 칼날 바탕, 날(그라인드), 날 끝, 널링 세기, 칼등 띠
FIN = [dict(h=0x8E98A6, e=0xD4DCE6, g=0x5A6472, b=0xB4BCC6, k=0xC9D0D8, c=0xF6FAFF, s=0x98A2AE),
       dict(h=0x17191E, e=0x343A44, g=0xB3261E, b=0x22252B, k=0x2C3037, c=0xD8DEE6, s=0x15171B),
       dict(h=0x14203A, e=0xE0B050, g=0xC89838, b=0xAEB6C0, k=0xC8CED6, c=0xFFE9B0, s=0xD6A444),
       dict(h=0xA9A6BC, e=0xF0ECFF, g=0x6C5C96, b=0xB9B4CC, k=0xCFC8E4, c=0xFFFFFF, s=0x8E7CC0)]
for f, F in enumerate(FIN):
    x0 = f * 512
    # ---- 핸들: u = -0.36~0.36 인치, v = 0.28 ~ -5.44 인치
    w = 192; px, py = np.meshgrid(np.arange(w), np.arange(H)); X = (px - 96) / 92 * .36; Y = .28 - (py - 4) / 1528 * 5.72
    c = np.ones((H, w, 1)) * col(F['h'])
    grain = norm(blur(rng.normal(0, 1, (H, w)), 7, 0)); c *= (1 + .035 * grain)[..., None]
    # 다이아몬드 널링: 빛이 위 왼쪽에서 오는 작은 피라미드
    p = .046; a = (X + Y * .62) / p; b = (X - Y * .62) / p; fa, fb = a % 1, b % 1
    line = np.minimum(np.minimum(fa, 1 - fa), np.minimum(fb, 1 - fb)); lit = (fa - .5) * .9 + (fb - .5) * .5
    half = np.where(Y < 0, .088 - .040 * np.clip(-Y / 5.4, 0, 1), 9); field = smooth(.30, .36, -Y) * smooth(5.30, 5.22, -Y) * (np.abs(X - .02) > half + .045) * (np.abs(X) < .205)
    # 널링 밭은 비스듬한 매끈한 띠 셋으로 나뉜다
    for y in (1.75, 3.05, 4.35): field = field * smooth(.035, .055, np.abs(-Y - y - X * 1.1))
    k = field * (.15 + .85 * smooth(0, .13, line)); c *= (1 + field * (.26 * lit) - .42 * field * (1 - smooth(0, .12, line)))[..., None]
    # 모따기와 홈
    edge = smooth(.200, .218, np.abs(X)) * (Y < 0) + smooth(.200, .218, np.hypot(X, Y)) * (Y >= 0); c = c * (1 - edge[..., None]) + col(F['e']) * edge[..., None] * (1 + .03 * grain)[..., None]
    gr = (np.abs(X - .02) < half + .006) * smooth(.84, .92, -Y) * smooth(4.96, 4.88, -Y); c = c * (1 - gr[..., None]) + col(F['g']) * gr[..., None] * (1 + .05 * grain)[..., None]
    # 홈 안의 눈금: 1/4 인치마다 얇은 선
    tick = gr * (np.abs((-Y * 4) % 1 - .5) < .035) * (np.abs(X - .02) < half * .8); c *= (1 - .30 * tick)[..., None]
    # 피벗 둘레의 고리와 닳은 자국
    r = np.hypot(X, Y); c *= (1 - .45 * np.exp(-((r - .170) / .010) ** 2) + .05 * (r < .24) * np.sin(r * 420))[..., None]
    wear = smooth(1.6, 2.6, norm(blur(blur(rng.normal(0, 1, (H, w)), 3, 0), 2, 1))) * (edge > .3); c = c * (1 - .35 * wear[..., None]) + .35 * wear[..., None] * col(0xE8ECF0)
    img[:, x0:x0 + w] = c
    # ---- 칼날: u = -0.62~0.62, v = 4.84 ~ -0.40
    w = 256; px, py = np.meshgrid(np.arange(w), np.arange(H)); X = (px - 4) / 248 * 1.24 - .62; Y = 4.84 - (py - 4) / 1528 * 5.24
    t = np.clip((Y - 3.25) / 1.55, 0, 1); e = -.40 + .345 * t ** 2.35; q = np.clip((Y - 2.95) / 1.85, 0, 1); s = .345 - .40 * q ** .92 - .03 * np.sin(np.pi * q); wd = np.maximum(s - e, .001)
    g = e + wd * .56; c = np.ones((H, w, 1)) * col(F['b'])
    brush = norm(blur(rng.normal(0, 1, (H, w)), 40, 1)); fine = norm(blur(rng.normal(0, 1, (H, w)), 9, 1)); amp = .030 if f == 1 else .050; c = c * (1 + amp * (.7 * brush + .5 * fine))[..., None]
    bev = (X < g) * (Y > 1.0) * smooth(.98, 1.06, Y); k = np.ones((H, w, 1)) * col(F['k']); long = norm(blur(rng.normal(0, 1, (H, w)), 60, 0)); shade = 1 - .16 * np.clip((X - e) / (g - e + 1e-3), 0, 1) + .10 * np.exp(-((X - g) / .02) ** 2)
    k = k * (shade * (1 + .035 * long + .03 * fine))[..., None]; c = c * (1 - bev[..., None]) + k * bev[..., None]
    lip = (X < e + .046) * (Y > .98); c = np.where(lip[..., None], col(F['c']) * (1 + .03 * fine)[..., None], c)
    top = (X > s - .05) * (Y > .86) * (1 if f in (2, 3) else .35); c = c * (1 - top[..., None]) + col(F['s']) * top[..., None]
    # 탱: 피벗 둘레의 원형 가공 자국과 점 셋 (직접 만든 표시)
    for sx in (-.27, .27): r = np.hypot(X - sx, Y); c *= (1 + (Y < .8) * (r < .30) * .06 * np.sin(r * 260) - .4 * (Y < .8) * np.exp(-((r - .19) / .008) ** 2))[..., None]
    for i in range(3): r = np.maximum(np.abs(X - (-.09 + .09 * i) - (Y - .60) * .5) * 5, np.abs(Y - .60)); c = np.where((r < .07)[..., None], col(F['c'] if f == 1 else F['g']) * .9, c)
    img[:, x0 + 192:x0 + 448] = c
    # ---- 견본: 강철, 황동
    for i, h in enumerate((0xC6CCD4 if f != 1 else 0x6A7078, 0xC89B48)):
        yy, xx = np.mgrid[0:64, 0:64]; r = np.hypot(xx - 32, yy - 32); img[64 * i:64 * i + 64, x0 + 448:x0 + 512] = col(h) * (1 + .05 * np.sin(r * 1.9))[..., None]
im = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).convert('RGBA'); im.save(OUT / 'balisong.png'); im.resize((512, 384), Image.LANCZOS).save(OUT / 'balisong_far.png')
for n in ('balisong', 'balisong_far'): (OUT / f'{n}.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": false}}\n')
print(im.size)
