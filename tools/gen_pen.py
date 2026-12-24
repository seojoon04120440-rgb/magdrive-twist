"""펜 무늬. 펜 3자루 × (둘레 256 + 금속 견본 64) = 960 × 2048, 세로가 8.6 인치. 실제 회사의 로고는 쓰지 않는다."""
import pathlib, numpy as np
from PIL import Image, ImageDraw, ImageFont
OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/trick_pen/textures/entity"; OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(31); W, H = 960, 2048
def col(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255.
def blur(a, k, axis):
    if k < 1: return a
    c = np.cumsum(np.concatenate([np.take(a, range(-k, 0), axis), a, np.take(a, range(0, k + 1), axis)], axis), axis); n = a.shape[axis]
    return (np.take(c, range(2 * k, 2 * k + n), axis) - np.concatenate([np.zeros_like(np.take(c, [0], axis)), np.take(c, range(0, n - 1), axis)], axis)) / (2 * k + 1)
def norm(a): return (a - a.mean()) / (a.std() + 1e-9)
def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
img = np.zeros((H, W, 3)); px, py = np.meshgrid(np.arange(256), np.arange(H)); Y = (0.5 - (py + .5) / H) * 8.6; A = (px - 4) / 248 * 360
def paint(c, a, b, rgb): m = (Y >= a) & (Y < b); c[m] = rgb
def text(c, y, deg, s, rgb, size=26, a=.9):
    """길이 방향으로 눕혀 찍은 작은 글씨"""
    f = ImageFont.load_default(size); w = int(f.getlength(s)) + 8; t = Image.new('L', (w, size + 10)); ImageDraw.Draw(t).text((4, 2), s, font=f, fill=255)
    t = np.asarray(t.rotate(90, expand=True)) / 255.; x = int(4 + deg / 360 * 248 - t.shape[1] / 2); r = int((0.5 - y / 8.6) * H - t.shape[0] / 2); k = (t * a)[..., None]; c[r:r + t.shape[0], x:x + t.shape[1]] = c[r:r + t.shape[0], x:x + t.shape[1]] * (1 - k) + rgb * k
PENS = [
    dict(cap=0x2F6FD0, barrel=0xDCE8F0, rubber=0x5AAEE8, metal=0xC4CCD6, accent=0x9ADCFF),
    dict(cap=0x23262C, barrel=0x0E8F86, rubber=0x1B1D21, metal=0xC2C9D2, accent=0x57FFD8),
    dict(cap=0x1A2140, barrel=0x232C52, rubber=0x17181C, metal=0xD2A252, accent=0xFFD98A)]
for i, P in enumerate(PENS):
    c = np.ones((H, 256, 3)) * col(P['barrel']); fine = norm(rng.normal(0, 1, (H, 256))); along = norm(blur(rng.normal(0, 1, (H, 256)), 40, 0)); around = norm(blur(rng.normal(0, 1, (H, 256)), 30, 1)); soft = norm(blur(blur(rng.normal(0, 1, (H, 256)), 12, 0), 12, 1))
    cap, rub, met, acc = col(P['cap']), col(P['rubber']), col(P['metal']), col(P['accent'])
    if i == 0:
        # 비치는 육각 배럴: 안쪽의 잉크 심과 남은 잉크
        tube = np.abs(((A % 60) - 30)) / 30; core = 1 - smooth(.30, .52, tube); ink = (Y > -1.05) & (Y < 1.52)
        c[...] = col(P['barrel']) * (1 - .10 * tube)[..., None]; k = (core * .80)[..., None]; c = c * (1 - k) + np.where(ink[..., None], col(0x1E3FA8), col(0xF2F6FA)) * k
        men = np.exp(-((Y + 1.05) / .03) ** 2)[..., None] * core[..., None]; c = c * (1 - .7 * men) + col(0x0E1E60) * .7 * men
        paint(c, -4.3, -2.27, cap); paint(c, -2.27, -2.17, acc); paint(c, 1.52, 2.62, rub); paint(c, 2.62, 2.69, acc); paint(c, 2.69, 4.3, met); paint(c, 3.38, 4.3, col(0x20305C))
        edge = (np.abs(A % 60) < 2.2) | (np.abs(A % 60 - 60) < 2.2); m = edge & (Y > -2.17) & (Y < 1.52); c[m] = c[m] * .5 + .5
        text(c, -.2, 30, '0.5', col(0x3A4C6C), 24)
        grips, metals, plastic = [(1.52, 2.62)], [(2.69, 4.3)], [(-4.3, 1.52)]
    elif i == 1:
        paint(c, -4.3, -2.62, cap); paint(c, -2.62, -2.48, met); paint(c, -2.12, -.62, rub); paint(c, -.14, .14, met); paint(c, -.04, .04, acc); paint(c, .62, 2.30, rub); paint(c, 2.56, 4.3, met); paint(c, 3.64, 4.3, col(0x15181C))
        # 뚜껑의 가는 줄 두 개, 배럴의 비스듬한 빛줄기
        for y in (-2.78, -2.86): m = np.abs(Y - y) < .014; c[m] = acc * .85
        m = ((A + Y * 90) % 120 < 9) & (np.abs(Y) > .14) & (np.abs(Y) < .62); c[m] = c[m] * .45 + acc * .5
        text(c, .38, 200, '0.5', np.ones(3), 20); text(c, -3.25, 20, 'spin', np.ones(3) * .72, 26, .8)
        grips, metals, plastic = [(-2.12, -.62), (.62, 2.30)], [(-2.62, -2.48), (-.14, -.04), (.04, .14), (2.56, 4.3)], [(-4.3, -2.62), (-2.48, -2.12), (-.62, -.14), (.14, .62), (2.30, 2.56)]
    else:
        grips, metals, plastic = [], [], []
        for s in (-1, 1):
            z = lambda a, b: (a, b) if s > 0 else (-b, -a)
            paint(c, *z(2.56, 3.56), cap); paint(c, *z(3.56, 4.3), met); paint(c, *z(2.40, 2.56), met); paint(c, *z(1.02, 2.24), rub); paint(c, *z(.74, .84), met); paint(c, *z(.66, .74), acc); paint(c, *z(0, .66), met)
            grips += [z(1.02, 2.24)]; metals += [z(3.56, 4.3), z(2.40, 2.56), z(.74, .84), z(0, .66)]; plastic += [z(2.56, 3.56), z(.84, 1.02), z(2.24, 2.40)]
        # 뚜껑: 금빛 세로줄과 얇은 마름모 무늬
        m0 = (np.abs(Y) > 2.62) & (np.abs(Y) < 3.50); u = (A / 30 + np.abs(Y) * 5) % 1; v = (A / 30 - np.abs(Y) * 5) % 1; line = m0 & ((np.abs(u - .5) > .468) | (np.abs(v - .5) > .468)); c[line] = c[line] * .35 + met * .65
        for y in (2.62, 3.50): m = np.abs(np.abs(Y) - y) < .012; c[m] = met
    def zone(L): m = np.zeros((H, 256), bool); [m.__ior__((Y >= a) & (Y < b)) for a, b in L]; return m
    g, m, p = zone(grips), zone(metals), zone(plastic)
    # 고무: 고운 알갱이와 손때, 금속: 돌려 깎은 결, 플라스틱: 아주 옅은 긁힘
    c *= (1 + g * (.11 * fine + .09 * soft) + m * (.050 * around + .03 * fine) + p * (.012 * fine + .018 * soft))[..., None]
    scratch = p & (norm(blur(rng.normal(0, 1, (H, 256)), 26, 0)) > 3.1); c[scratch] = c[scratch] * .8 + .2
    # 이음매의 그늘
    for a, b in grips + metals:
        for y in (a, b): c *= (1 - .30 * np.exp(-((Y - y) / .022) ** 2))[..., None]
    img[:, i * 320:i * 320 + 256] = c; img[:, i * 320:i * 320 + 4] = c[:, 4:8]; img[:, i * 320 + 252:i * 320 + 256] = c[:, 248:252]
    lines = norm(blur(rng.normal(0, 1, (H, 64)), 30, 0)); img[:, i * 320 + 256:i * 320 + 320] = met * (1 + .05 * lines)[..., None]
im = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8)).convert('RGBA'); im.save(OUT / 'pen.png'); im.resize((240, 512), Image.LANCZOS).save(OUT / 'pen_far.png')
for n in ('pen', 'pen_far'): (OUT / f'{n}.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": false}}\n')
print(im.size)
