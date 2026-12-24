"""카지노의 재질 한 장 (1024, 128 칸 8x8). 앞 두 줄 = 재질, 2~3 줄 왼쪽 = 딜러의 가면, 2 줄 오른쪽 = 주사위 눈, 3 줄 = 장갑 가죽, 아래 = 룰렛 원판과 테이블 천."""
import math, pathlib, numpy as np, cairocffi as cairo
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/assets/trick_casino/textures/entity'; OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(77); N = 128
def col(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255.
def noise(w, h, kx, ky):
    a = rng.normal(0, 1, (h, w)); f = np.fft.fft2(a); y = np.fft.fftfreq(h)[:, None]; x = np.fft.fftfreq(w)[None]; a = np.fft.ifft2(f * np.exp(-2 * (np.pi ** 2) * ((x * kx) ** 2 + (y * ky) ** 2))).real; return (a - a.mean()) / a.std()
atlas = np.zeros((1024, 1024, 3)); yy, xx = np.mgrid[0:N, 0:N]
def put(i, c): r, k = divmod(i, 8); atlas[r * N:r * N + N, k * N:k * N + N] = np.clip(c, 0, 1)
def flat(h, *layers):
    m = np.ones((N, N))
    for amp, n in layers: m = m + amp * n
    return col(h) * m[..., None]
fine = lambda: noise(N, N, .5, .5); soft = lambda: noise(N, N, 9, 9)
weave = ((xx // 2 + yy // 2) % 2) * 2. - 1
put(0, flat(0x16171B, (.10, soft()), (.05, fine())))
v = flat(0x5A1420, (.09, soft()), (.05, weave), (.04, fine())); s = (xx % 16 == 7) | (xx % 16 == 8); v[s] = v[s] * .5 + col(0xC79A4C) * .42; put(1, v)
put(2, flat(0x1D1E24, (.10, weave), (.10, noise(N, N, 14, 30)), (.05, fine())))
put(3, flat(0xECE9E2, (.045, noise(N, N, 5, 22)), (.018, weave), (.012, fine())))
put(4, flat(0xF4F1EA, (.03, soft()), (.015, fine())))
put(5, flat(0xD9A441, (.07, noise(N, N, 26, .6)), (.05, soft())))
put(6, flat(0x565C68, (.07, noise(N, N, 26, .6)), (.07, soft())))
put(7, flat(0x9C1626, (.14, noise(N, N, 5, 5)), (.08, fine())))
put(8, flat(0x146B43, (.08, fine()), (.06, soft())))
g = noise(N, N, 1.2, 26); put(9, flat(0x5B2A16, (.17, g), (.08, noise(N, N, 8, 60)), (.02, fine())))
put(10, flat(0xF3ECDF, (.014, soft())))
put(11, flat(0x121217, (.35, noise(N, N, .8, 22)), (.1, soft())))
put(12, flat(0x1E8A55, (.05, soft())))
put(13, np.ones((N, N, 3)))
put(14, flat(0xF6EFDD, (.02, soft())))
put(15, flat(0x6B4024, (.12, noise(N, N, 2, 2)), (.06, fine())))
def surface(w, h): s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w, h); return s, cairo.Context(s)
def rgb(s): a = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(s.get_height(), s.get_width(), 4)[..., [2, 1, 0]] / 255.; return a
def src(c, h, a=1.): c.set_source_rgba(*col(h), a)
def suit(c, k, x, y, r):
    c.save(); c.translate(x, y); c.scale(r, r); c.new_path()
    if k == 1 or k == 0:
        if k == 0: c.scale(1, -1)
        c.move_to(0, .95); c.curve_to(-1.25, .1, -1.05, -.95, -.5, -.92); c.curve_to(-.2, -.9, 0, -.7, 0, -.45); c.curve_to(0, -.7, .2, -.9, .5, -.92); c.curve_to(1.05, -.95, 1.25, .1, 0, .95)
        if k == 0: c.move_to(-.32, -1.05); c.line_to(.32, -1.05); c.line_to(0, -.2); c.close_path()
    elif k == 2: c.move_to(0, -1); c.curve_to(.25, -.55, .45, -.25, .75, 0); c.curve_to(.45, .25, .25, .55, 0, 1); c.curve_to(-.25, .55, -.45, .25, -.75, 0); c.curve_to(-.45, -.25, -.25, -.55, 0, -1)
    else:
        for a, b in ((0, -.45), (-.48, .22), (.48, .22)): c.new_sub_path(); c.arc(a, b, .44, 0, 7)
        c.move_to(-.32, 1); c.line_to(.32, 1); c.line_to(0, .1); c.close_path()
    c.restore()
# 가면: 도자기, 스페이드와 다이아 눈구멍, 꿰맨 듯한 웃음, 금 간 이마
s, c = surface(256, 256); src(c, 0xF3ECDF); c.paint()
for x, y, r, h, a in ((78, 150, 34, 0xE8A89A, .35), (178, 150, 34, 0xE8A89A, .35), (128, 240, 90, 0xC9BBA6, .5), (128, 0, 110, 0xD8CCB8, .5)):
    g = cairo.RadialGradient(x, y, 0, x, y, r); g.add_color_stop_rgba(0, *col(h), a); g.add_color_stop_rgba(1, *col(h), 0); c.set_source(g); c.paint()
for x, k in ((82, 0), (174, 2)):
    src(c, 0x1A1216); suit(c, k, x, 112, 30); c.fill()
    src(c, 0xB8862F); suit(c, k, x, 112, 30); c.set_line_width(.10 * 26 / 26); c.set_line_width(3); c.stroke()
src(c, 0x2A1518); c.set_line_width(7); c.set_line_cap(1); c.move_to(62, 168); c.curve_to(92, 214, 164, 214, 194, 168); c.stroke()
c.set_line_width(3.2)
for i in range(9):
    t = (i + .5) / 9; x = 62 + 132 * t; y = 168 + 34.5 * 4 * t * (1 - t) * 1.0; c.move_to(x, y - 9); c.line_to(x, y + 9); c.stroke()
for x in (62, 194): c.arc(x, 167, 5.5, 0, 7); c.fill()
src(c, 0x7A2030, .85); c.set_line_width(4); c.move_to(58, 74); c.curve_to(70, 60, 92, 60, 106, 72); c.stroke(); c.move_to(150, 72); c.curve_to(164, 60, 186, 60, 198, 74); c.stroke()
src(c, 0x5A4A40, .8); c.set_line_width(1.6); c.move_to(150, 0); c.line_to(143, 18); c.line_to(152, 32); c.line_to(141, 50); c.line_to(148, 62); c.move_to(143, 18); c.line_to(128, 27); c.move_to(141, 50); c.line_to(130, 58); c.stroke()
atlas[256:512, 0:256] = rgb(s)
# 주사위 눈 1~6: 반투명 느낌의 붉은 주사위
P = {1: [(0, 0)], 2: [(-1, -1), (1, 1)], 3: [(-1, -1), (0, 0), (1, 1)], 4: [(-1, -1), (1, -1), (-1, 1), (1, 1)], 5: [(-1, -1), (1, -1), (-1, 1), (1, 1), (0, 0)], 6: [(-1, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (1, 1)]}
for k in range(1, 7):
    s, c = surface(N, N); g = cairo.RadialGradient(64, 64, 10, 64, 64, 92); g.add_color_stop_rgb(0, *col(0xD8202E)); g.add_color_stop_rgb(1, *col(0x8E0C1A)); c.set_source(g); c.paint()
    for a, b in P[k]:
        x, y = 64 + a * 31, 64 + b * 31; r = 17 if k == 1 else 12.5
        src(c, 0x4A0610, .8); c.arc(x, y + 1.5, r + 2, 0, 7); c.fill(); src(c, 0xFFF8EC); c.arc(x, y, r, 0, 7); c.fill()
    put(17 + k, rgb(s))
# 장갑과 밴드 가죽 넷: 일반 갈색, 희귀 청록, 영웅 자주, 전설 흑금. 바느질과 무늬가 등급마다 화려해진다
for k, (h, t, m) in enumerate(((0x7A4E2E, 0xC9A06A, 0), (0x1F5C74, 0x9FE0EE, 1), (0x55257A, 0xE0A6FF, 2), (0x17151A, 0xFFC95A, 3))):
    c0 = flat(h, (.11, noise(N, N, 2.2, 2.2)), (.05, fine()), (.06, soft())); s, c = surface(N, N); src(c, t, .95); c.set_line_width(2.4)
    c.set_dash([6, 5]); [(c.move_to(0, y), c.line_to(N, y), c.stroke()) for y in (14, 114)]; c.set_dash([])
    if m >= 1: [(suit(c, i % 4, 16 + i * 32, 38, 6 if m < 3 else 8), c.fill()) for i in range(4)]
    if m >= 2:
        c.set_line_width(1.6)
        for i in range(-4, 9): c.move_to(i * 16, 54); c.line_to(i * 16 + 48, 102); c.stroke(); c.move_to(i * 16 + 48, 54); c.line_to(i * 16, 102); c.stroke()
    if m == 3:
        c.set_line_width(4); [(c.move_to(0, y), c.line_to(N, y), c.stroke()) for y in (6, 22, 106, 122)]
    a = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(N, N, 4)[..., [2, 1, 0, 3]] / 255.; put(26 + k, c0 * (1 - a[..., 3:]) + a[..., :3])
# 룰렛 원판: 37 칸
s, c = surface(512, 512); src(c, 0x3A1A0E); c.paint(); c.translate(256, 256)
g = cairo.RadialGradient(0, 0, 100, 0, 0, 256); g.add_color_stop_rgb(0, *col(0x6B3018)); g.add_color_stop_rgb(.86, *col(0x7E3C1E)); g.add_color_stop_rgb(1, *col(0x4A2010)); c.set_source(g); c.arc(0, 0, 256, 0, 7); c.fill()
order = [0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26]; red = {1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36}
for i, n in enumerate(order):
    a, b = [2 * math.pi * (i + t) / 37 - math.pi / 2 for t in (-.5, .5)]
    c.new_path(); c.arc(0, 0, 218, a, b); c.arc_negative(0, 0, 118, b, a); c.close_path(); src(c, 0x12804A if n == 0 else 0xB01522 if n in red else 0x15151A); c.fill_preserve(); src(c, 0xD9A441); c.set_line_width(2.5); c.stroke()
    c.save(); c.rotate((a + b) / 2 + math.pi / 2); c.translate(0, -192); c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(23); e = c.text_extents(str(n)); src(c, 0xFFF6E4); c.move_to(-e[2] / 2 - e[0], 9); c.show_text(str(n)); c.restore()
src(c, 0xD9A441); c.set_line_width(6)
c.new_path()
for r in (222, 160, 114): c.new_path(); c.arc(0, 0, r, 0, 7); c.stroke()
g = cairo.RadialGradient(-20, -24, 8, 0, 0, 104); g.add_color_stop_rgb(0, *col(0x8E4A26)); g.add_color_stop_rgb(1, *col(0x44200F)); c.set_source(g); c.arc(0, 0, 108, 0, 7); c.fill()
for i in range(8): c.save(); c.rotate(i * math.pi / 4); src(c, 0xD9A441, .9); c.move_to(0, -96); c.line_to(9, -20); c.line_to(-9, -20); c.close_path(); c.fill(); c.restore()
atlas[512:1024, 0:512] = rgb(s)
# 테이블 천: 카드 자리, 반원 테두리
s, c = surface(512, 512); g = cairo.RadialGradient(256, 256, 40, 256, 256, 360); g.add_color_stop_rgb(0, *col(0x1B8152)); g.add_color_stop_rgb(1, *col(0x0B4A2D)); c.set_source(g); c.paint(); src(c, 0xE8C878, .95); c.set_line_width(4); c.arc(256, 256, 236, 0, 7); c.stroke(); c.set_line_width(2); c.arc(256, 256, 226, 0, 7); c.stroke()
for i in range(8):
    c.save(); c.translate(256, 256); c.rotate(i * math.pi / 4); c.set_line_width(3); src(c, 0xF4ECD2, .85); c.rectangle(-26, -204, 52, 72); c.stroke(); src(c, 0xB01522 if i % 2 else 0x10131A, .95); suit(c, (i * 1) % 4 if i % 2 == 0 else (1 if i % 4 == 1 else 2), 0, -168, 17); c.fill(); c.restore()
c.new_path(); src(c, 0xE8C878); c.set_line_width(3); c.arc(256, 256, 104, 0, 7); c.stroke()
a = rgb(s) * (1 + .05 * noise(512, 512, .6, .6))[..., None]; atlas[512:1024, 512:1024] = np.clip(a, 0, 1)
im = Image.fromarray((atlas * 255).astype(np.uint8)).convert('RGBA'); im.save(OUT / 'casino.png'); im.resize((256, 256), Image.LANCZOS).save(OUT / 'casino_far.png')
for n in ('casino', 'casino_far'): (OUT / f'{n}.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": false}}\n')
im.convert('RGB').save('/home/claude/prev/atlas.jpg')
# 금속 반사 (도색용): 스튜디오 조명 두 줄이 비친 매끈한 금속. 어느 방향을 봐도 조금은 빛난다
S = 256; v, u = np.mgrid[0:S, 0:S] / (S - 1) * 2 - 1; r = np.minimum(1, np.hypot(u, v)); w = v + .32 * u + .10 * np.sin(u * 5)
m = .05 + .05 * (1 - r) + .85 * np.exp(-((w + .42) / .13) ** 2) + .38 * np.exp(-((w - .10) / .20) ** 2) + .55 * np.exp(-((w - .66) / .10) ** 2) + .42 * r ** 6
m = np.clip(m, 0, 1); Image.fromarray((np.dstack([m, m, m]) * 255).astype(np.uint8)).save(OUT / 'metal.png'); (OUT / 'metal.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": true}}\n')
