"""카지노의 재질 한 장 (1024, 128 칸 8x8). 앞 두 줄 = 재질, 2~3 줄 왼쪽 = 딜러의 가면, 2 줄 오른쪽 = 주사위 눈, 3 줄 = 장갑 가죽, 아래 = 룰렛 원판과 테이블 천."""
import math, pathlib, numpy as np, cairocffi as cairo
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/assets/trick_casino/textures/entity'; OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(77); N = 128
def col(h): return np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255.
def noise(w, h, kx, ky):
    a = rng.normal(0, 1, (h, w)); f = np.fft.fft2(a); y = np.fft.fftfreq(h)[:, None]; x = np.fft.fftfreq(w)[None]; a = np.fft.ifft2(f * np.exp(-2 * (np.pi ** 2) * ((x * kx) ** 2 + (y * ky) ** 2))).real; return (a - a.mean()) / a.std()
atlas = np.zeros((2048, 1024, 3)); yy, xx = np.mgrid[0:N, 0:N]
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
# ---- 건축과 가구 (아래쪽 절반) -------------------------------------------------
def tex(i, draw, size=N):
    s, c = surface(size, size); draw(c); r, k = divmod(i, 8); atlas[r * N:r * N + size, k * N:k * N + size] = np.clip(rgb(s), 0, 1)
def bg(c, *stops, r=None, n=N):
    g = cairo.RadialGradient(n / 2, n / 2, 0, n / 2, n / 2, r) if r else cairo.LinearGradient(0, 0, 0, n)
    for t, h in stops: g.add_color_stop_rgb(t, *col(h))
    c.set_source(g); c.paint()
def marble(base, vein, power, seed):
    r = np.random.default_rng(seed); n1 = noise(N, N, 11, 11); n2 = noise(N, N, 5, 5); m = np.abs(np.sin((xx * .6 + yy) / 19. + n1 * 1.5 + n2 * .5)); v = np.exp(-(m / .055) ** 2) * (.45 + .55 * (noise(N, N, 14, 14) > -.2)); w = np.exp(-(np.abs(np.sin((xx - yy * .8) / 31. + n2 * 1.1)) / .03) ** 2) * .5
    return col(base) * (1 + .035 * n1 + .02 * fine())[..., None] * (1 - power * (v + w)[..., None].clip(0, 1)) + col(vein) * power * (v + w)[..., None].clip(0, 1)
put(64, flat(0xE2B04E, (.03, noise(N, N, 30, 1)), (.03, soft())))
put(65, marble(0x17171C, 0xC8A765, .55, 1)); put(66, marble(0xEFE8DC, 0xB49A78, .42, 2))
a = ((xx + yy) % 64 - 32) / 32.; b = ((xx - yy) % 64 - 32) / 32.; h = (1 - a ** 2) ** .5 * (1 - b ** 2) ** .5; t = flat(0x9A1428, (.05, fine()), (.05, soft())) * (.45 + .75 * h)[..., None]
btn = np.minimum(np.hypot(np.abs(a) - 1, np.abs(b) - 1), 9); t[btn < .16] = col(0xE0B050); put(67, t)
tex(68, lambda c: bg(c, (0, 0xFFFFFF), (.5, 0xFFF0B8), (1, 0xFFC860), r=80)); put(69, flat(0x1E5A34, (.1, soft()))); put(70, flat(0xA8571A, (.12, soft()))); put(71, flat(0xB8D4DC, (.06, soft())))
g = np.abs(np.sin(xx / N * math.pi * 6)); put(72, flat(0x2F7A3C, (.14, soft()), (.10, g - .5))); tex(73, lambda c: bg(c, (0, 0xFFFDF2), (.6, 0xFFEFC4), (1, 0xF4CF88), r=84))
put(74, np.ones((N, N, 3)) * col(0xFF5A52)); put(75, np.ones((N, N, 3)) * col(0x62E0FF)); put(86, np.ones((N, N, 3)) * col(0xFFC65A)); put(87, np.ones((N, N, 3)))
def pay(c):
    bg(c, (0, 0x2A0A14), (1, 0x12060C)); src(c, 0xE8BC58); c.set_line_width(4); c.rectangle(5, 5, 118, 118); c.stroke()
    for r in range(4):
        for k in range(3): suit(c, (r + k) % 4, 24 + k * 22, 26 + r * 25, 8); src(c, 0xF05050 if (r + k) % 4 in (1, 2) else 0xF4EEDC); c.fill()
        c.select_font_face('DejaVu Sans', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(15); src(c, 0xFFD66A); c.move_to(84, 32 + r * 25); c.show_text(('777', '100', '50', '10')[r])
tex(76, pay)
s_ = np.zeros((N, N)); 
for r in range(-1, 9):
    for k in range(-1, 9): d = np.hypot(xx - (k * 16 + (r % 2) * 8), yy - r * 16); s_ = np.where((d < 15) & (yy > r * 16 - 2), d / 15, s_)
put(77, flat(0x2E7F6C, (.10, soft())) * (.62 + .5 * s_)[..., None]); put(78, flat(0xB9C2CC, (.05, noise(N, N, 30, .7))))
def damask(c):
    bg(c, (0, 0x5E0F1E), (1, 0x5E0F1E)); src(c, 0xA8413C, .75)
    for ox, oy in ((64, 64), (0, 0), (128, 0), (0, 128), (128, 128)):
        for k in range(4): c.save(); c.translate(ox, oy); c.rotate(k * math.pi / 2); c.new_path(); c.move_to(0, -8); c.curve_to(24, -20, 20, -44, 0, -56); c.curve_to(-20, -44, -24, -20, 0, -8); c.fill(); c.restore()
        src(c, 0xD9A24C, .9); suit(c, 0 if ox == 64 else 2, ox, oy, 10); c.fill(); src(c, 0xA8413C, .75)
tex(79, damask); atlas[9 * N:10 * N, 7 * N:8 * N] *= (1 + .05 * fine())[..., None]
put(80, flat(0x0C0C10, (.05, soft())))
def keys(c):
    bg(c, (0, 0xFAF6EC), (1, 0xE8E0D0)); src(c, 0x6A6258); c.set_line_width(1.5)
    for i in range(1, 14): c.move_to(i * N / 14, 0); c.line_to(i * N / 14, N); c.stroke()
    src(c, 0x0C0C10); [(c.rectangle((i + 1) * N / 14 - 3, 0, 6, 78), c.fill()) for i in range(14) if i % 7 not in (2, 6)]
tex(81, keys); put(82, flat(0xB06A44, (.08, soft()), (.05, fine()))); put(83, flat(0xD0C2A6, (.035, soft()), (.05, fine()), (.03, noise(N, N, 3, 3))))
def fan(c):
    bg(c, (0, 0x1A1A20), (1, 0x101014))
    for i in range(9): c.new_path(); c.move_to(64, 128); a0 = math.pi + math.pi * i / 9; c.arc(64, 128, 124, a0, a0 + math.pi / 9); c.close_path(); src(c, 0xE2B04E if i % 2 == 0 else 0x17171C); c.fill_preserve(); src(c, 0xFFE6A0); c.set_line_width(2); c.stroke()
tex(84, fan); put(85, flat(0x3A2618, (.2, noise(N, N, 2, 2)), (.1, fine())))
# 릴 그림 여섯: 7, 카드, 칩, 주사위, 별, 해골
def reel(k):
    def d(c):
        bg(c, (0, 0xFFFFFF), (.5, 0xFFF9EA), (1, 0xE4DCCB)); c.translate(64, 64)
        if k == 0: c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_ITALIC, cairo.FONT_WEIGHT_BOLD); c.set_font_size(112); e = c.text_extents('7'); c.move_to(-e[2] / 2 - e[0], 40); c.text_path('7'); src(c, 0xD81828); c.fill_preserve(); src(c, 0xF0B83A); c.set_line_width(5); c.stroke()
        elif k == 1: c.rotate(-.15); c.rectangle(-30, -44, 60, 88); src(c, 0xFFFFFF); c.fill_preserve(); src(c, 0x222228); c.set_line_width(4); c.stroke(); src(c, 0x15151A); suit(c, 0, 0, 0, 24); c.fill()
        elif k == 2:
            c.arc(0, 0, 44, 0, 7); src(c, 0x1848B8); c.fill(); [(c.move_to(0, 0), c.arc(0, 0, 44, i * math.pi / 4 - .17, i * math.pi / 4 + .17), c.close_path(), src(c, 0xFFFFFF), c.fill()) for i in range(8)]; c.arc(0, 0, 29, 0, 7); src(c, 0x1848B8); c.fill_preserve(); src(c, 0xF0B83A); c.set_line_width(4); c.stroke(); src(c, 0xFFFFFF); suit(c, 2, 0, 0, 16); c.fill()
        elif k == 3: c.rotate(.2); c.rectangle(-34, -34, 68, 68); src(c, 0xD02030); c.fill(); src(c, 0xFFFFFF); [(c.arc(x, y, 8, 0, 7), c.fill()) for x, y in ((-18, -18), (18, 18), (-18, 18), (18, -18), (0, 0))]
        elif k == 4: c.new_path(); [c.line_to(math.sin(i * math.pi / 5) * (48 if i % 2 == 0 else 20), -math.cos(i * math.pi / 5) * (48 if i % 2 == 0 else 20)) for i in range(10)]; c.close_path(); src(c, 0xF4B428); c.fill_preserve(); src(c, 0x9A5A10); c.set_line_width(4); c.stroke()
        else: c.arc(0, -8, 34, 0, 7); src(c, 0x2A2A32); c.fill(); c.rectangle(-18, 18, 36, 22); c.fill(); src(c, 0xFF4030); [(c.arc(x, -8, 9, 0, 7), c.fill()) for x in (-14, 14)]; src(c, 0xFFFFFF); [(c.rectangle(x, 24, 5, 12), c.fill()) for x in (-14, -5, 4)]
    return d
for k in range(6): tex(88 + k, reel(k))
# 슬롯머신 간판 (512x512 가운데 띠)과 색유리 돔 한 조각
def topper(c):
    bg(c, (0, 0x3A0812), (.5, 0x8E1424), (1, 0x3A0812), n=512); c.translate(256, 256)
    for i in range(36): c.save(); c.rotate(i * math.pi / 18); src(c, 0xF0B83A, .30 if i % 2 else .12); c.move_to(0, 0); c.line_to(22, -400); c.line_to(-22, -400); c.close_path(); c.fill(); c.restore()
    c.select_font_face('DejaVu Serif', cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD); c.set_font_size(84); e = c.text_extents('JACKPOT'); c.move_to(-e[2] / 2 - e[0], 38); c.text_path('JACKPOT'); src(c, 0x2A0408); c.set_line_width(20); c.stroke_preserve(); src(c, 0xFFD24A); c.fill_preserve(); src(c, 0xFFF6D0); c.set_line_width(4); c.stroke()
    for x in (-190, 190):
        for y in (-150, 150): src(c, 0xFFD24A); suit(c, 0 if x * y > 0 else 2, x, y, 34); c.fill()
tex(96, topper, 512)
def stained(c):
    bg(c, (0, 0x0E3A34), (1, 0x0A2A28), n=512); P_ = (0x1F8A6A, 0xE8C45A, 0x9A1E34, 0x2A6AA8, 0xF2E6C0)
    for i in range(16):
        for j in range(8): src(c, P_[(i * 2 + j * 3) % 5] if (i + j) % 3 else P_[4]); c.rectangle(i * 32 + 2, j * 64 + 2, 28, 60); c.fill()
        c.move_to(i * 32, 0); c.line_to(i * 32 + 16, 256); c.line_to(i * 32, 512); src(c, 0xE2B04E, .9); c.set_line_width(4); c.stroke()
    src(c, 0x2A2018); c.set_line_width(4); [(c.move_to(i * 32, 0), c.line_to(i * 32, 512), c.stroke(), c.move_to(0, i * 64), c.line_to(512, i * 64), c.stroke()) for i in range(17)]
tex(100, stained, 512)
im = Image.fromarray((atlas * 255).astype(np.uint8)).convert('RGBA'); im.save(OUT / 'casino.png'); im.resize((256, 512), Image.LANCZOS).save(OUT / 'casino_far.png')
for n in ('casino', 'casino_far'): (OUT / f'{n}.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": false}}\n')
im.convert('RGB').save('/home/claude/prev/atlas.jpg')
# 금속 반사 (도색용): 스튜디오 조명 두 줄이 비친 매끈한 금속. 어느 방향을 봐도 조금은 빛난다
S = 256; v, u = np.mgrid[0:S, 0:S] / (S - 1) * 2 - 1; r = np.minimum(1, np.hypot(u, v)); w = v + .32 * u + .10 * np.sin(u * 5)
m = .05 + .05 * (1 - r) + .85 * np.exp(-((w + .42) / .13) ** 2) + .38 * np.exp(-((w - .10) / .20) ** 2) + .55 * np.exp(-((w - .66) / .10) ** 2) + .42 * r ** 6
m = np.clip(m, 0, 1); Image.fromarray((np.dstack([m, m, m]) * 255).astype(np.uint8)).save(OUT / 'metal.png'); (OUT / 'metal.png.mcmeta').write_text('{"texture": {"blur": true, "clamp": true}}\n')

# ---- 벽과 바닥 블록: 한 면이 128px 인 큐브 -------------------------------------------
BL = OUT.parent / 'block'; BL.mkdir(parents=True, exist_ok=True)
def cube(name, a): Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).save(BL / f'{name}.png')
def paint(draw, n=N): s, c = surface(n, n); draw(c); return rgb(s)
def over(base, draw, n=N): s, c = surface(n, n); draw(c); a = np.frombuffer(bytes(s.get_data()), np.uint8).reshape(n, n, 4)[..., [2, 1, 0, 3]] / 255.; return base * (1 - a[..., 3:]) + a[..., :3]
def bevel(a, w=3, k=.22):
    d = np.minimum.reduce([xx, yy]); e = np.minimum.reduce([N - 1 - xx, N - 1 - yy]); a = a.copy(); a[(d < w) & (d <= e)] *= 1 + k; a[(e < w) & (e < d)] *= 1 - k; return a
cell = lambda i: atlas[i // 8 * N:i // 8 * N + N, i % 8 * N:i % 8 * N + N].copy()
cube('dark_marble', bevel(marble(0x17171C, 0xC8A765, .5, 3), 2, .5)); cube('light_marble', bevel(marble(0xEFE8DC, 0xB49A78, .38, 4), 2, .10)); st = cell(83); cube('facade_stone', bevel(st, 3, .14))
fl = .72 + .36 * np.abs(np.sin(xx / N * math.pi * 4)) ** .6; cube('facade_flute', st * fl[..., None]); cube('damask', cell(79)); cube('copper_scale', cell(77))
def frieze(c):
    src(c, 0xE8BC58); c.rectangle(0, 4, N, 6); c.fill(); c.rectangle(0, 118, N, 6); c.fill()
    for i in range(4):
        x = 16 + i * 32
        for r, h in ((46, 0xE8BC58), (36, 0x141418), (28, 0xE8BC58), (18, 0x141418), (10, 0xFFE6A0)): c.new_path(); c.arc(x, 112, r * .62 if False else r * .34, math.pi, 0); c.close_path(); src(c, h); c.fill()
        c.new_path(); c.move_to(x - 16, 18); c.line_to(x, 88); c.line_to(x + 16, 18); src(c, 0xE8BC58); c.set_line_width(4); c.stroke(); c.move_to(x - 8, 18); c.line_to(x, 58); c.line_to(x + 8, 18); c.set_line_width(2.5); c.stroke()
cube('gold_frieze', over(cell(80) * 1.6, frieze))
w = cell(9)
def panel(c):
    for x, y, a_, b_, h, t_ in ((10, 10, 108, 108, 0x24100A, 3), (14, 14, 100, 100, 0xC79A4C, 2.5), (24, 24, 80, 80, 0x24100A, 2)): src(c, h, .9); c.set_line_width(t_); c.rectangle(x, y, a_, b_); c.stroke()
    src(c, 0xC79A4C, .9); suit(c, 2, 64, 64, 17); c.fill()
cube('walnut_panel', bevel(over(w, panel), 2, .2)); cube('walnut', w)
def coffer(c):
    for i, h in enumerate((0xD8C28E, 0x7A6238, 0xEFE6CC, 0x9A8250)): src(c, h); c.set_line_width(5); c.rectangle(8 + i * 6, 8 + i * 6, 112 - i * 12, 112 - i * 12); c.stroke()
    src(c, 0x6A1420); c.rectangle(31, 31, 66, 66); c.fill()
    for i in range(16): c.save(); c.translate(64, 64); c.rotate(i * math.pi / 8); src(c, 0xE8BC58); c.move_to(0, -30); c.line_to(4, -8); c.line_to(-4, -8); c.close_path(); c.fill(); c.restore()
    src(c, 0xE8BC58); c.arc(64, 64, 9, 0, 7); c.fill()
cube('coffer', over(flat(0xEFE6D2, (.03, soft())), coffer))
# 바닥 2x2 무늬: 검은 대리석과 크림 대리석, 금줄 별
dm, lm = marble(0x17171C, 0xC8A765, .5, 5), marble(0xEFE8DC, 0xB49A78, .38, 6); big = np.zeros((256, 256, 3))
for r in range(2):
    for k in range(2): big[r * N:r * N + N, k * N:k * N + N] = lm if (r + k) % 2 else dm
def star(c):
    for ox, oy in ((128, 128), (0, 0), (256, 0), (0, 256), (256, 256)):
        c.save(); c.translate(ox, oy)
        for i in range(8): c.save(); c.rotate(i * math.pi / 4); L = 92 if i % 2 == 0 else 54; c.new_path(); c.move_to(0, -L); c.line_to(13, -13); c.line_to(0, 0); c.close_path(); src(c, 0xE8BC58); c.fill(); c.move_to(0, -L); c.line_to(-13, -13); c.line_to(0, 0); c.close_path(); src(c, 0x9A6E24); c.fill(); c.restore()
        c.restore()
    src(c, 0xD9A850); c.set_line_width(4); [(c.move_to(p, 0), c.line_to(p, 256), c.stroke(), c.move_to(0, p), c.line_to(256, p), c.stroke()) for p in (0, 128, 256)]
big = over(big, star, 256)
for r in range(2):
    for k in range(2): cube(f'deco_floor_{r * 2 + k}', big[r * N:r * N + N, k * N:k * N + N])
# 융단 4x4 무늬 (한 칸 96px): 공작 깃과 카드 무늬
def carpet(c):
    M = 384; src(c, 0x5A0C1C); c.paint()
    for r in range(-2, 9):
        for k in range(-1, 5):
            x, y = k * 96 + (48 if r % 2 else 0), r * 48
            for R, h in ((92, 0xC48A34), (86, 0x7A1226), (68, 0xC48A34), (64, 0x1C1A3A), (46, 0xC48A34), (42, 0x0F5A50), (22, 0xE8BC58)): c.new_path(); c.arc(x, y + 48, R * .60, math.pi, 0); c.line_to(x + R * .60, y + 48); c.close_path(); src(c, h); c.fill()
            src(c, 0x5A0C1C); suit(c, r % 4, x, y + 38, 8); c.fill()
c4 = paint(carpet, 384) * (1 + .07 * np.random.default_rng(9).normal(0, 1, (384, 384)))[..., None]
for r in range(4):
    for k in range(4): cube(f'casino_carpet_{r * 4 + k}', c4[r * 96:r * 96 + 96, k * 96:k * 96 + 96])
# 지하 VIP층과 유령 열차: 검정·금 벽지, 공작석, 금 타일, 짙은 청록 옻칠판
lum = cell(79).mean(2); lum = np.clip((lum - lum.min()) / (np.ptp(lum) + 1e-6), 0, 1)[..., None]
cube('noir_damask', np.array([.055, .05, .07]) * (1 - lum ** 1.2) + np.array([.80, .60, .26]) * lum ** 1.2 * .85)
band = .5 + .5 * np.sin(np.hypot(xx - 30, yy - 70) * .32 + 2.2 * np.sin(xx * .07) + 1.6 * np.sin(yy * .09)); band = band[..., None]
cube('malachite', bevel(np.array([.02, .20, .15]) * (1 - band) + np.array([.10, .48, .34]) * band, 2, .4))
def gold_tile(c):
    bg(c, (0, 0xF6D584), (.45, 0xD9A440), (.55, 0xEEC468), (1, 0xA87420)); src(c, 0x7A5010); c.set_line_width(2.5); c.rectangle(3, 3, N - 6, N - 6); c.stroke(); src(c, 0xFFEBB0, .8); c.set_line_width(1.6)
    for r in (22, 34, 46): c.new_path(); c.move_to(64, 64 - r); c.line_to(64 + r, 64); c.line_to(64, 64 + r); c.line_to(64 - r, 64); c.close_path(); c.stroke()
cube('gold_tile', bevel(paint(gold_tile), 3, .25))
def lacquer_panel(c):
    bg(c, (0, 0x1C4650), (.5, 0x143640), (1, 0x0C242C)); src(c, 0xC89A44); c.set_line_width(2.6); c.rectangle(12, 10, N - 24, N - 20); c.stroke(); c.set_line_width(1.2); c.rectangle(18, 16, N - 36, N - 32); c.stroke()
    for x, y in ((12, 10), (N - 12, 10), (12, N - 10), (N - 12, N - 10)): c.arc(x, y, 4.5, 0, 7); c.fill()
cube('train_lacquer', paint(lacquer_panel) * (1 + .03 * np.random.default_rng(3).normal(0, 1, (N, N)))[..., None])
# 전구: 넷이 차례로 켜지는 그림 (금 띠 위의 전구 네 알)
def bulbs(k):
    def d(c):
        bg(c, (0, 0xE2B04E), (.5, 0xFFE6A0), (1, 0x9A6E24), n=64)
        src(c, 0x3A2408); c.rectangle(0, 8, 64, 48); c.fill()
        for i in range(2):
            x = 16 + i * 32; on = (i * 2 + k) % 4 < 2
            if on: g = cairo.RadialGradient(x, 32, 2, x, 32, 22); g.add_color_stop_rgba(0, 1, .95, .7, 1); g.add_color_stop_rgba(1, 1, .7, .2, 0); c.set_source(g); c.rectangle(x - 16, 8, 32, 48); c.fill()
            src(c, 0xFFFDF0 if on else 0x8A6A38); c.arc(x, 32, 9, 0, 7); c.fill()
    return d
fr = np.concatenate([paint(bulbs(k), 64) for k in range(4)]); cube('bulbs', fr); (BL / 'bulbs.png.mcmeta').write_text('{"animation": {"frametime": 5}}\n')
names = ['dark_marble', 'light_marble', 'facade_stone', 'facade_flute', 'damask', 'copper_scale', 'gold_frieze', 'walnut_panel', 'coffer']; sh = Image.new('RGB', (9 * 200, 620))
for i, n in enumerate(names): sh.paste(Image.open(BL / f'{n}.png').resize((196, 196)), (i * 200, 0))
sh.paste(Image.fromarray((np.clip(np.tile(big, (1, 1, 1)), 0, 1) * 255).astype(np.uint8)).resize((400, 400)), (0, 205)); sh.paste(Image.fromarray((np.clip(c4, 0, 1) * 255).astype(np.uint8)).resize((400, 400)), (410, 205)); sh.paste(im.crop((0, 1024, 1024, 2048)).convert('RGB').resize((400, 400)), (820, 205)); sh.paste(Image.open(BL / 'bulbs.png').resize((100, 400)), (1230, 205)); sh.save('/home/claude/prev/deco.jpg')

def window(c):
    P_ = (0x1F8A6A, 0xE8C45A, 0xB82438, 0x2A6AA8, 0xF2E6C0); src(c, 0xF2E0B0); c.paint()
    for r in range(4):
        for k in range(-1, 3):
            x, y = k * 64 + (32 if r % 2 else 0) + 32, r * 32 + 32
            for i, R_ in enumerate((44, 33, 22, 11)): c.new_path(); c.arc(x, y, R_ * .74, math.pi, 0); c.close_path(); src(c, P_[(i + r) % 5]); c.fill_preserve(); src(c, 0x3A2A14); c.set_line_width(2); c.stroke()
    src(c, 0xE2B04E); c.set_line_width(7); c.rectangle(0, 0, N, N); c.stroke()
cube('stained_window', paint(window))
for k in range(4):
    a = np.zeros((16 * 4, 16, 3))
    for f in range(4): a[f * 16:f * 16 + 16] = col(0xFFF6D8) if (f + k) % 4 < 2 else col(0x7A5A2C)
    cube(f'lamp_{k}', a); (BL / f'lamp_{k}.png.mcmeta').write_text('{"animation": {"frametime": 6}}\n')
for old in ('bulbs.png', 'bulbs.png.mcmeta', 'walnut_old.png'): (BL / old).unlink(missing_ok=True)
# ---- 폐공장, 극장, 조커의 서커스 ------------------------------------------------
rs = np.random.default_rng(12)
def brick():
    a = np.zeros((N, N, 3)); a[:] = col(0x3A322E); h = 16
    for r in range(8):
        for k in range(-1, 5):
            x0 = k * 32 + (16 if r % 2 else 0); t = col(0x7A3A2C) * (.78 + .44 * rs.random()) * (1, .96 + .08 * rs.random(), .94 + .1 * rs.random())
            ys, xs = slice(r * h + 1, r * h + h - 1), slice(max(0, x0 + 1), min(N, max(0, x0 + 31)))
            a[ys, xs] = t; a[r * h + 1, xs] = t * 1.3; a[r * h + h - 2, xs] = t * .66
    return a * (1 + .10 * fine() + .12 * noise(N, N, 3, 3))[..., None]
cube('factory_brick', brick())
def plate_(base, seed, stripes=False):
    a = flat(base, (.06, noise(N, N, 8, 8)), (.05, fine()))
    d = np.zeros((N, N))
    for y in range(0, N, 16):
        for x in range(0, N, 16):
            s = 1 if (x // 16 + y // 16) % 2 else -1; u, w = (xx - x - 8) * .707 + s * (yy - y - 8) * .707, -(xx - x - 8) * s * .707 + (yy - y - 8) * .707; d = np.maximum(d, np.exp(-(u / 5.) ** 4 - (w / 1.6) ** 4))
    a = a * (1 + .5 * d)[..., None]
    if stripes:
        m = ((xx + yy) % 64 < 32) & (yy > 40) & (yy < 88); a[(yy > 40) & (yy < 88)] = col(0x18181A) * 1.2; a[m] = col(0xE8B020) * (.86 + .2 * rs.random((N, N)))[m][:, None]
    return bevel(a, 3, .35)
cube('steel_plate', plate_(0x565C66, 1)); cube('hazard_plate', plate_(0x565C66, 2, True))
cr = np.abs(noise(N, N, 5, 5)); a = flat(0x77736C, (.10, noise(N, N, 3, 3)), (.07, fine())); a *= (1 - .55 * np.exp(-(cr / .035) ** 2) * (noise(N, N, 2, 2) > .2))[..., None]; cube('factory_floor', bevel(a, 1, .3))
cg = .70 + .5 * np.abs(np.sin(xx / N * math.pi * 8)); rust = np.clip(noise(N, N, 4, 4) * .9 - .15, 0, 1)[..., None]; cube('sheet_roof', (flat(0x4E6670, (.05, fine())) * (1 - rust) + col(0x8A4A24) * rust) * cg[..., None])
def fglass(c):
    bg(c, (0, 0xFFD890), (.5, 0xF0A850), (1, 0xC87830))
    for i in range(4):
        for j in range(4):
            if (i * 7 + j * 5) % 9 == 0: src(c, 0x2A2420); c.rectangle(i * 32, j * 32, 32, 32); c.fill()
            elif (i * 3 + j * 11) % 7 == 0: src(c, 0xFFF0C8, .8); c.rectangle(i * 32, j * 32, 32, 32); c.fill()
    src(c, 0x24282E); c.set_line_width(5); [(c.move_to(p, 0), c.line_to(p, N), c.stroke(), c.move_to(0, p), c.line_to(N, p), c.stroke()) for p in range(0, N + 1, 32)]; c.set_line_width(9); c.rectangle(0, 0, N, N); c.stroke()
cube('factory_glass', paint(fglass))
def twall(c):
    bg(c, (0, 0x6A1022), (1, 0x540A1A)); src(c, 0xD9A24C)
    for x, y in ((64, 64), (0, 0), (128, 0), (0, 128), (128, 128)):
        c.save(); c.translate(x, y)
        for k in range(8): c.save(); c.rotate(k * math.pi / 4); c.new_path(); c.move_to(0, -14); c.curve_to(10, -22, 8, -36, 0, -44); c.curve_to(-8, -36, -10, -22, 0, -14); (c.set_line_width(1.6), c.stroke()); c.restore()
        c.arc(0, 0, 9, 0, 7); c.fill(); c.restore()
    c.set_line_width(1.4); [(c.move_to(p, 0), c.line_to(p + 128, 128), c.stroke(), c.move_to(p, 128), c.line_to(p + 128, 0), c.stroke()) for p in (-64, 64)]
cube('theatre_wall', paint(twall) * (1 + .05 * fine())[..., None])
pl = cell(9) * np.array([1.5, 1.35, 1.1]); gap = np.minimum(yy % 32, 31 - yy % 32); pl = pl * (1 - .75 * np.exp(-(gap / 1.3) ** 2))[..., None]; pl *= (.82 + .30 * ((yy // 32 * 37 % 5) / 5.))[..., None]; cube('stage_planks', pl)
def cream(c):
    src(c, 0xD8A850); c.set_line_width(3); c.rectangle(9, 9, 110, 110); c.stroke(); c.set_line_width(1.4); c.rectangle(16, 16, 96, 96); c.stroke()
    for sx, sy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        c.save(); c.translate(64, 64); c.scale(sx, sy); c.new_path(); c.move_to(0, 6); c.curve_to(16, 8, 30, 14, 34, 30); c.curve_to(26, 26, 22, 34, 30, 40); c.set_line_width(4); c.stroke(); c.arc(34, 30, 4, 0, 7); c.fill(); c.restore()
    c.arc(64, 64, 8, 0, 7); c.fill()
cube('gilded_plaster', bevel(over(flat(0xEDE2CC, (.03, soft()), (.03, fine())), cream), 2, .16))
st_ = (np.floor(xx / 32) % 2 == 0); a = np.where(st_[..., None], col(0xB01A28), col(0xF2E6CC)); fold_ = .80 + .24 * np.abs(np.sin(xx / 32 * math.pi)); cube('tent_stripe', a * (fold_ * (1 + .05 * fine()))[..., None])
def sand(c):
    src(c, 0xE8C060, .8)
    for i in range(10): suit(c, i % 4, rs.integers(8, 120), rs.integers(8, 120), 4); c.fill()
cube('ring_sand', over(flat(0xB98A52, (.10, noise(N, N, 5, 5)), (.12, fine())), sand))
def night(c):
    for i in range(16):
        x, y, r_ = rs.integers(5, 123), rs.integers(5, 123), .5 + 1.5 * rs.random() ** 3; src(c, 0xFFE8B8, .55 + .45 * rs.random()); c.arc(x, y, r_, 0, 7); c.fill()
    src(c, 0xFFD27A, .95)
    for x, y, r_ in ((30, 44, 6), (96, 92, 4.4)):
        c.new_path(); [c.line_to(x + (r_ if k % 2 == 0 else r_ * .3) * math.sin(k * math.pi / 4), y - (r_ if k % 2 == 0 else r_ * .3) * math.cos(k * math.pi / 4)) for k in range(8)]; c.close_path(); c.fill()
cube('night_canvas', over(flat(0x263A78, (.06, fine())) , night))
