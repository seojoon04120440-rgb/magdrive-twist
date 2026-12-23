"""카드 그림: 앞면 52장과 뒷면 4종. 모두 직접 디자인한 벡터 그림이다 (실제 카드 회사의 도안·로고를 쓰지 않는다)."""
import math, pathlib
import cairocffi as cairo
import numpy as np
from PIL import Image, ImageFilter

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/cardistry_deck/textures/entity"
OUT.mkdir(parents=True, exist_ok=True)
W, H = 208, 291            # 앞면 한 장
BW, BH = 416, 582          # 뒷면 한 장
SS = 2
RED, BLACK, GOLD, GOLD2, NAVY, IVORY = (.76, .07, .12), (.07, .07, .09), (.80, .60, .20), (.96, .83, .47), (.10, .17, .38), (.985, .975, .95)
TAU = 2 * math.pi

def surface(w, h):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, w * SS, h * SS); c = cairo.Context(s); c.scale(SS, SS); c.set_line_join(cairo.LINE_JOIN_ROUND); c.set_line_cap(cairo.LINE_CAP_ROUND); return s, c

def image(s):
    a = np.ndarray((s.get_height(), s.get_width(), 4), np.uint8, bytes(s.get_data())).copy(); a = a[..., [2, 1, 0, 3]]
    return Image.fromarray(a).resize((s.get_width() // SS, s.get_height() // SS), Image.LANCZOS)

def gold(c, x0, y0, x1, y1):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    for t, col in ((0, (.62, .43, .12)), (.22, (.95, .80, .42)), (.45, (.74, .53, .16)), (.68, (1, .92, .62)), (1, (.60, .41, .11))): g.add_color_stop_rgb(t, *col)
    c.set_source(g)

def rounded(c, x, y, w, h, r):
    c.new_path(); c.arc(x + w - r, y + r, r, -TAU / 4, 0); c.arc(x + w - r, y + h - r, r, 0, TAU / 4); c.arc(x + r, y + h - r, r, TAU / 4, TAU / 2); c.arc(x + r, y + r, r, TAU / 2, 3 * TAU / 4); c.close_path()

def suit(c, kind, x, y, s, flip=False):
    """s = 높이의 절반쯤. kind: 0 스페이드 1 하트 2 클럽 3 다이아"""
    c.save(); c.translate(x, y); c.scale(s, -s if flip else s); c.new_path()
    if kind == 3:
        c.move_to(0, -1); c.curve_to(.22, -.55, .45, -.25, .74, 0); c.curve_to(.45, .25, .22, .55, 0, 1); c.curve_to(-.22, .55, -.45, .25, -.74, 0); c.curve_to(-.45, -.25, -.22, -.55, 0, -1)
    elif kind == 1:
        c.move_to(0, 1); c.curve_to(-.18, .55, -.92, .15, -.92, -.38); c.curve_to(-.92, -.80, -.60, -.95, -.44, -.95); c.curve_to(-.20, -.95, -.04, -.78, 0, -.52); c.curve_to(.04, -.78, .20, -.95, .44, -.95); c.curve_to(.60, -.95, .92, -.80, .92, -.38); c.curve_to(.92, .15, .18, .55, 0, 1)
    elif kind == 0:
        c.move_to(0, -1); c.curve_to(.18, -.62, .90, -.20, .90, .28); c.curve_to(.90, .62, .62, .74, .44, .74); c.curve_to(.26, .74, .12, .64, .06, .50); c.curve_to(.08, .74, .16, .90, .34, 1); c.line_to(-.34, 1); c.curve_to(-.16, .90, -.08, .74, -.06, .50); c.curve_to(-.12, .64, -.26, .74, -.44, .74); c.curve_to(-.62, .74, -.90, .62, -.90, .28); c.curve_to(-.90, -.20, -.18, -.62, 0, -1)
    else:
        for cx, cy in ((0, -.52), (-.47, .20), (.47, .20)): c.new_sub_path(); c.arc(cx, cy, .44, 0, TAU)
        c.move_to(-.12, -.2); c.line_to(.12, -.2); c.line_to(.09, .30); c.curve_to(.10, .72, .20, .90, .36, 1); c.line_to(-.36, 1); c.curve_to(-.20, .90, -.10, .72, -.09, .30); c.close_path()
    c.restore()

def color(kind): return RED if kind in (1, 3) else BLACK

def text(c, s, x, y, size, face="DejaVu Serif Condensed", bold=True):
    c.select_font_face(face, cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_BOLD if bold else cairo.FONT_WEIGHT_NORMAL); c.set_font_size(size)
    xb, yb, w, h, *_ = c.text_extents(s); c.move_to(x - w / 2 - xb, y - h / 2 - yb); c.show_text(s)

PIPS = {2: [(0, -1), (0, 1)], 3: [(0, -1), (0, 0), (0, 1)], 4: [(-1, -1), (1, -1), (-1, 1), (1, 1)], 5: [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)], 6: [(-1, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (1, 1)],
        7: [(-1, -1), (1, -1), (0, -.5), (-1, 0), (1, 0), (-1, 1), (1, 1)], 8: [(-1, -1), (1, -1), (0, -.5), (-1, 0), (1, 0), (0, .5), (-1, 1), (1, 1)],
        9: [(x, y) for y in (-1, -1 / 3, 1 / 3, 1) for x in (-1, 1)] + [(0, 0)], 10: [(x, y) for y in (-1, -1 / 3, 1 / 3, 1) for x in (-1, 1)] + [(0, -2 / 3), (0, 2 / 3)]}

def court_half(c, rank, kind, seed):
    """인물 위쪽 절반. 좌표 원점은 카드 가운데, 위가 -y"""
    main = color(kind); second = NAVY if kind in (1, 3) else RED; ink = (.09, .07, .08)
    def fill(col, line=1.0):
        c.set_source_rgb(*col) if col != 'gold' else gold(c, -50, -100, 50, 0); c.fill_preserve(); c.set_source_rgb(*ink); c.set_line_width(line); c.stroke()
    # 망토
    c.move_to(-58, 6); c.line_to(-55, -28); c.curve_to(-48, -46, -30, -50, -17, -53); c.line_to(17, -53); c.curve_to(30, -50, 48, -46, 55, -28); c.line_to(58, 6); c.close_path(); fill(main)
    for i in range(-5, 6):
        for j in range(4):
            x, y = i * 10.5 + (5 if j % 2 else 0), -40 + j * 12
            if abs(x) < 52 - max(0, (-32 - y)) * 1.2 and abs(x) > 17: suit(c, 3, x, y, 3.1); c.set_source_rgb(*GOLD2); c.fill()
    # 가운데 띠와 단추
    c.move_to(-15, -53); c.line_to(15, -53); c.line_to(20, 6); c.line_to(-20, 6); c.close_path(); fill('gold')
    c.move_to(-9, -53); c.line_to(9, -53); c.line_to(12, 6); c.line_to(-12, 6); c.close_path(); fill(second)
    for y in (-42, -30, -18, -6): c.new_path(); c.arc(0, y, 2.7, 0, TAU); fill(GOLD2, .7)
    # 어깨 장식
    for s in (-1, 1):
        for k in range(4): c.new_path(); c.arc(s * (26 + k * 8.2), -46 + k * 4.4 + k * k * .6, 4.2, 0, TAU); fill('gold' if k % 2 == 0 else IVORY, .7)
    # 목과 깃
    c.move_to(-9, -56); c.line_to(9, -56); c.line_to(8, -66); c.line_to(-8, -66); c.close_path(); fill((.95, .84, .74))
    c.move_to(-20, -50); c.curve_to(-12, -60, 12, -60, 20, -50); c.curve_to(10, -53, -10, -53, -20, -50); fill(IVORY)
    # 머리카락
    hair = {'K': (.36, .22, .12), 'Q': (.62, .38, .12), 'J': (.22, .15, .11)}[rank]
    if rank == 'Q':
        c.move_to(-16, -88); c.curve_to(-29, -76, -27, -54, -21, -46); c.curve_to(-17, -52, -13, -58, -13, -70); c.line_to(13, -70); c.curve_to(13, -58, 17, -52, 21, -46); c.curve_to(27, -54, 29, -76, 16, -88); c.close_path(); fill(hair)
    else:
        c.move_to(-15, -88); c.curve_to(-22, -78, -20, -66, -17, -61); c.line_to(17, -61); c.curve_to(20, -66, 22, -78, 15, -88); c.close_path(); fill(hair)
    # 얼굴
    c.move_to(-12, -90); c.line_to(12, -90); c.curve_to(13, -78, 11, -66, 0, -61); c.curve_to(-11, -66, -13, -78, -12, -90); fill((.97, .88, .79))
    c.set_source_rgb(*ink); c.set_line_width(1.1)
    for s in (-1, 1):
        c.move_to(s * 2.6, -80.5); c.curve_to(s * 4.5, -82.5, s * 7, -82, s * 8.4, -80.5); c.stroke(); c.arc(s * 5.4, -78, 1.25, 0, TAU); c.fill()
    c.move_to(0, -79); c.line_to(-1.6, -72.5); c.line_to(1, -72.3); c.stroke()
    c.set_source_rgb(*RED); c.move_to(-3, -68.6); c.curve_to(-1, -67, 1, -67, 3, -68.6); c.stroke()
    if rank == 'K':
        c.move_to(-12, -76); c.curve_to(-12, -58, -6, -50, 0, -47); c.curve_to(6, -50, 12, -58, 12, -76); c.curve_to(9, -68, 6, -71, 0, -71); c.curve_to(-6, -71, -9, -68, -12, -76); fill(hair)
    # 관
    if rank == 'K':
        c.move_to(-16, -88); c.line_to(-19, -108); c.line_to(-9, -99); c.line_to(0, -112); c.line_to(9, -99); c.line_to(19, -108); c.line_to(16, -88); c.close_path(); fill('gold')
        for x, y in ((-19, -109), (0, -113), (19, -109)): c.new_path(); c.arc(x, y, 2.6, 0, TAU); fill(main, .7)
        c.rectangle(-16, -92, 32, 5); fill(second, .8)
    elif rank == 'Q':
        c.move_to(-15, -89); c.curve_to(-14, -98, -8, -101, -8, -101); c.curve_to(-5, -97, -3, -98, 0, -109); c.curve_to(3, -98, 5, -97, 8, -101); c.curve_to(8, -101, 14, -98, 15, -89); c.close_path(); fill('gold')
        suit(c, kind, 0, -95, 3.4); c.set_source_rgb(*main); c.fill()
    else:
        c.move_to(-17, -87); c.curve_to(-18, -101, 14, -106, 18, -92); c.line_to(16, -87); c.close_path(); fill(second)
        c.move_to(-17, -88); c.line_to(17, -88); c.line_to(16, -84); c.line_to(-16, -84); c.close_path(); fill('gold')
        c.move_to(12, -95); c.curve_to(28, -112, 40, -104, 44, -88); c.curve_to(34, -96, 24, -96, 13, -91); c.close_path(); fill(main)
    # 손에 든 것: 왕 = 검, 여왕 = 장미, 시종 = 창
    if rank == 'K':
        c.move_to(38, 6); c.line_to(38, -96); c.line_to(41, -104); c.line_to(44, -96); c.line_to(44, 6); c.close_path(); fill((.86, .89, .93))
        c.rectangle(31, -36, 20, 4.5); fill('gold')
    elif rank == 'Q':
        c.set_source_rgb(.12, .42, .20); c.set_line_width(2.2); c.move_to(38, -20); c.curve_to(42, -45, 36, -60, 40, -74); c.stroke()
        for k in range(5): c.new_path(); c.arc(40 + 5.2 * math.cos(TAU * k / 5), -80 + 5.2 * math.sin(TAU * k / 5), 5, 0, TAU); fill(main, .7)
        c.new_path(); c.arc(40, -80, 3.4, 0, TAU); fill(GOLD2, .7)
    else:
        c.rectangle(-42, -100, 3.6, 106); fill((.45, .29, .14))
        c.move_to(-40.2, -118); c.line_to(-33, -100); c.line_to(-40.2, -94); c.line_to(-47.4, -100); c.close_path(); fill((.86, .89, .93))

def face(rank, kind):
    s, c = surface(W, H); name = {1: 'A', 11: 'J', 12: 'Q', 13: 'K'}.get(rank, str(rank))
    c.set_source_rgb(*IVORY); c.paint()
    # 얇은 금박 테두리
    rounded(c, 6, 6, W - 12, H - 12, 9); gold(c, 0, 0, W, H); c.set_line_width(1.5); c.stroke()
    for flip in (0, 1):
        c.save()
        if flip: c.translate(W, H); c.rotate(math.pi)
        c.set_source_rgb(*color(kind)); text(c, name, 25, 31, 33 if name != '10' else 28); suit(c, kind, 25, 59, 10); c.fill(); c.restore()
    cx, cy = W / 2, H / 2
    if rank in PIPS:
        for x, y in PIPS[rank]:
            suit(c, kind, cx + x * 37, cy + y * 92, 17, y > .01); c.set_source_rgb(*color(kind)); c.fill_preserve(); gold(c, cx - 60, cy - 100, cx + 60, cy + 100); c.set_line_width(.9); c.stroke()
    elif rank == 1:
        big = 50 if kind == 0 else 36
        if kind == 0:
            for k in range(48):
                a = TAU * k / 48; gold(c, 0, 0, W, H); c.set_line_width(.8); c.move_to(cx + 58 * math.cos(a), cy + 58 * math.sin(a)); c.line_to(cx + (68 + 5 * (k % 2)) * math.cos(a), cy + (68 + 5 * (k % 2)) * math.sin(a)); c.stroke()
        suit(c, kind, cx, cy, big); c.set_source_rgb(*color(kind)); c.fill_preserve(); gold(c, cx - 50, cy - 50, cx + 50, cy + 50); c.set_line_width(2.4); c.stroke()
        suit(c, kind, cx, cy, big * .52); gold(c, cx - 30, cy - 30, cx + 30, cy + 30); c.set_line_width(1.6); c.stroke()
        suit(c, kind, cx, cy + (1 if kind == 0 else 0), big * .26); gold(c, cx - 15, cy - 15, cx + 15, cy + 15); c.fill()
    else:
        rounded(c, cx - 61, cy - 121, 122, 242, 5); c.set_source_rgb(.99, .965, .90); c.fill_preserve(); gold(c, 0, 0, W, H); c.set_line_width(1.6); c.stroke()
        c.save(); rounded(c, cx - 60, cy - 120, 120, 240, 4); c.clip()
        for flip in (0, 1):
            c.save(); c.translate(cx, cy)
            if flip: c.rotate(math.pi)
            c.rectangle(-70, -130, 140, 130); c.clip(); court_half(c, name, kind, 0); c.restore()
        c.rectangle(cx - 61, cy - 5, 122, 10); gold(c, cx - 60, cy, cx + 60, cy); c.fill_preserve(); c.set_source_rgb(.09, .07, .08); c.set_line_width(1); c.stroke()
        for i in range(-5, 6): suit(c, 3, cx + i * 11, cy, 3.4); c.set_source_rgb(*color(kind)); c.fill()
        c.restore()
        for flip in (0, 1):
            c.save()
            if flip: c.translate(W, H); c.rotate(math.pi)
            suit(c, kind, cx - 46, cy - 104, 9.5); c.set_source_rgb(*color(kind)); c.fill(); c.restore()
    return image(s)

def guilloche(c, cx, cy, r0, amp, petals, turns, width, phase=0.0, squash=1.0):
    c.new_path(); n = 1400
    for i in range(n + 1):
        a = TAU * turns * i / n; r = r0 + amp * math.cos(petals * a / turns + phase); x, y = cx + r * math.cos(a), cy + r * math.sin(a) * squash
        c.line_to(x, y) if i else c.move_to(x, y)
    c.set_line_width(width); c.stroke()

def ornate(base, deep, foil, waves):
    """빨강·파랑 클래식: 흰 여백 안의 돋을새김 틀 + 기요셰 무늬 + 가운데 메달"""
    s, c = surface(BW, BH); c.set_source_rgb(*IVORY); c.paint(); cx, cy = BW / 2, BH / 2
    def metal():
        if foil == 'gold': gold(c, 0, 0, BW, BH)
        else:
            g = cairo.LinearGradient(0, 0, BW, BH)
            for t, v in ((0, .60), (.25, .95), (.5, .66), (.72, 1), (1, .58)): g.add_color_stop_rgb(t, v * .93, v * .97, v)
            c.set_source(g)
    rounded(c, 25, 25, BW - 50, BH - 50, 15); g = cairo.RadialGradient(cx, cy, 20, cx, cy, 340); g.add_color_stop_rgb(0, *base); g.add_color_stop_rgb(1, *deep); c.set_source(g); c.fill()
    c.save(); rounded(c, 25, 25, BW - 50, BH - 50, 15); c.clip()
    c.set_source_rgba(1, 1, 1, .17)
    for i in range(-30, 60):
        for d in (-1, 1): c.move_to(i * 15, -10); c.line_to(i * 15 + d * (BH + 20) * .62, BH + 10)
    c.set_line_width(.9); c.stroke()
    for qx, qy in ((.5, .19), (.5, .81)):
        for k in range(5): c.set_source_rgba(1, 1, 1, .55 - .07 * k); guilloche(c, BW * qx, BH * qy, 52 - k * 7, 12 - k, 18 if not waves else 12, 1, 1.1, k * .5)
    for sx in (54, BW - 54):
        for y in np.arange(60, BH - 40, 23.1): suit(c, 0 if waves else 3, sx, y, 6.5); c.set_source_rgba(1, 1, 1, .75); c.fill()
    c.restore()
    for k in range(7):
        c.set_source_rgba(1, 1, 1, .80 - .06 * k); guilloche(c, cx, cy, 108 - k * 11, 17 - k * 1.6, (24, 16)[waves], 1, 1.25, k * (.42 if waves else 0) * math.pi)
    c.new_path(); c.arc(cx, cy, 47, 0, TAU); c.set_source_rgb(*deep); c.fill_preserve(); metal(); c.set_line_width(4); c.stroke()
    for k in range(4):
        c.save(); c.translate(cx, cy); c.rotate(TAU * k / 4); suit(c, k if waves else (0, 3, 0, 3)[k], 0, -22, 13); metal(); c.fill(); c.restore()
    c.new_path(); c.arc(cx, cy, 5, 0, TAU); metal(); c.fill()
    for ins, wid in ((25, 3.4), (36, 1.4), (73, 1.8)):
        rounded(c, ins, ins, BW - 2 * ins, BH - 2 * ins, max(6, 16 - ins * .12)); metal(); c.set_line_width(wid); c.stroke()
    return image(s)

def tiger():
    """흑호: 뒤틀린 줄무늬를 점대칭으로 놓고, 가운데에 할퀸 자국 셋"""
    rng = np.random.default_rng(8); h, w = BH * SS, BW * SS
    y, x = np.mgrid[0:h, 0:w].astype(float); x = x / w * 2 - 1; y = (y / h * 2 - 1) * BH / BW
    def noise(sc, seed):
        r = np.random.default_rng(seed); g = r.normal(0, 1, (int(h / sc) + 3, int(w / sc) + 3)); im = Image.fromarray(g.astype('float32')).resize((w, h), Image.BICUBIC); return np.asarray(im)
    warp = noise(150, 3) * .16 + noise(60, 4) * .055; edge = np.abs(x)
    v = np.sin((y + warp + .55 * edge ** 1.5 * np.sign(y)) * 13.5 + noise(190, 6) * .7); taper = .12 + 1.05 * (1 - edge) ** 1.25 - .2 * np.exp(-(edge / .1) ** 2)
    stripe = 1 / (1 + np.exp(-(v - taper + noise(26, 9) * .10) * 26)); stripe = np.where(y < 0, stripe, stripe[::-1, ::-1])
    base = np.array([.045, .045, .055]) * (1 + .5 * noise(3, 2)[..., None] * .12); sheen = .55 + .45 * np.sin(x * 2.2 + y * 1.3 + .6)
    silver = np.array([.70, .73, .80])[None, None] * sheen[..., None] * .92; ember = np.clip(noise(120, 12) * .5 - .1, 0, 1)[..., None] * np.array([.85, .10, .06])
    rgb = base * (1 - stripe[..., None]) + (silver * (1 - ember.max(-1, keepdims=True)) + ember) * stripe[..., None]
    im = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).convert('RGBA'); s, c = surface(BW, BH); cx, cy = BW / 2, BH / 2
    c.save(); c.translate(cx, cy); c.rotate(.42)
    for i in (-1, 0, 1):
        L = 118 - abs(i) * 24; c.new_path(); c.move_to(i * 36 - 3, -L); c.curve_to(i * 36 + 15, -L * .3, i * 36 + 13, L * .4, i * 36 + 2, L); c.curve_to(i * 36 - 13, L * .4, i * 36 - 15, -L * .3, i * 36 - 3, -L); c.set_source_rgb(.02, .02, .025); c.fill_preserve(); c.set_source_rgb(.86, .12, .10); c.set_line_width(3.2); c.stroke()
    c.restore()
    for ins, wid, col in ((20, 5, (.86, .12, .10)), (31, 1.6, (.75, .78, .84))): rounded(c, ins, ins, BW - 2 * ins, BH - 2 * ins, 14); c.set_source_rgb(*col); c.set_line_width(wid); c.stroke()
    top = image(s); im = im.resize((BW, BH), Image.LANCZOS); im.alpha_composite(top); return im

def foil():
    """금박: 구겨진 금속 결 + 돋을새김 다마스크 + 왕관 문장"""
    h, w = BH * SS, BW * SS; s, c = surface(BW, BH); cx, cy = BW / 2, BH / 2; c.set_source_rgb(0, 0, 0); c.paint(); c.set_source_rgb(1, 1, 1)
    for gy in range(-1, 9):
        for gx in range(-1, 6):
            x, y = 30 + gx * 78 + (39 if gy % 2 else 0), 34 + gy * 74
            for k in range(8):
                c.save(); c.translate(x, y); c.rotate(TAU * k / 8); c.new_path(); c.move_to(0, -5); c.curve_to(9, -14, 7, -26, 0, -34 if k % 2 == 0 else -25); c.curve_to(-7, -26, -9, -14, 0, -5); c.set_line_width(1.7); c.stroke(); c.restore()
            c.new_path(); c.arc(x, y, 4, 0, TAU); c.fill()
    c.new_path(); c.save(); c.translate(cx, cy); c.scale(1, 1.18); c.arc(0, 0, 100, 0, TAU); c.restore(); c.set_source_rgb(0, 0, 0); c.fill_preserve(); c.set_source_rgb(1, 1, 1); c.set_line_width(5); c.stroke()
    for k in range(40):
        a = TAU * k / 40; c.move_to(cx + 86 * math.cos(a), cy + 101 * math.sin(a)); c.line_to(cx + 93 * math.cos(a), cy + 110 * math.sin(a))
    c.set_line_width(2); c.stroke()
    for flip in (0, 1):
        c.save(); c.translate(cx, cy); c.rotate(math.pi * flip); c.move_to(-46, -16); c.line_to(-56, -66); c.line_to(-26, -42); c.line_to(0, -80); c.line_to(26, -42); c.line_to(56, -66); c.line_to(46, -16); c.close_path(); c.fill()
        c.set_source_rgb(0, 0, 0); suit(c, (0, 1)[flip], 0, -36, 12); c.fill(); c.set_source_rgb(1, 1, 1); c.restore()
    c.rectangle(cx - 58, cy - 7, 116, 14); c.fill()
    for ins, wid in ((20, 7), (36, 2.5)): rounded(c, ins, ins, BW - 2 * ins, BH - 2 * ins, 14); c.set_line_width(wid); c.stroke()
    m = np.asarray(image(s).convert('L').resize((w, h), Image.LANCZOS)).astype(float) / 255; soft = np.asarray(Image.fromarray((m * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(2.2))).astype(float) / 255
    gy, gx = np.gradient(soft); relief = (-gx - gy) * 7.5
    def noise(sc, seed):
        g = np.random.default_rng(seed).normal(0, 1, (int(h / sc) + 3, int(w / sc) + 3)).astype('float32'); return np.asarray(Image.fromarray(g).resize((w, h), Image.BICUBIC))
    y, x = np.mgrid[0:h, 0:w].astype(float); band = .5 + .5 * np.sin((x / w * 1.5 + y / h * 2.4) * 3.1 + noise(260, 1) * .5); v = np.clip(.44 + .34 * band + .035 * noise(50, 2) + .015 * noise(4, 3) + relief + .13 * m, 0, 1.15)
    lo, mid, hi = np.array([.36, .22, .04]), np.array([.86, .63, .20]), np.array([1, .95, .70]); t = v[..., None]; rgb = np.where(t < .55, lo + (mid - lo) * t / .55, mid + (hi - mid) * (t - .55) / .5)
    return Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).convert('RGBA').resize((BW, BH), Image.LANCZOS)

def gilded():
    """길디드 골드: 검은 옻칠 위에 금 세공. 옆면 도금이 주인공이라 바탕은 어둡게 눌러 둔다"""
    s, c = surface(BW, BH); cx, cy = BW / 2, BH / 2; g = cairo.RadialGradient(cx, cy, 30, cx, cy, 360); g.add_color_stop_rgb(0, .13, .10, .12); g.add_color_stop_rgb(1, .035, .03, .045); c.set_source(g); c.paint()
    def metal(): gold(c, 0, 0, BW, BH)
    for ins, wid in ((14, 9), (30, 2.2), (37, 1.0)): rounded(c, ins, ins, BW - 2 * ins, BH - 2 * ins, max(6, 20 - ins * .3)); metal(); c.set_line_width(wid); c.stroke()
    c.save(); rounded(c, 38, 38, BW - 76, BH - 76, 8); c.clip()
    # 부채 비늘 (아르데코)
    R = 34
    for row in range(-1, 20):
        for col in range(-1, 9):
            x, y = 38 + col * R * 2 * .82 + (R * .82 if row % 2 else 0), 30 + row * R * .86
            for k in range(4): c.new_path(); c.arc(x, y + R, R - k * 7.5, math.pi, TAU); metal(); c.set_line_width(1.5 - .25 * k); c.stroke()
    c.restore()
    c.new_path(); c.save(); c.translate(cx, cy); c.scale(1, 1.22); c.arc(0, 0, 112, 0, TAU); c.restore(); c.set_source_rgb(.05, .04, .055); c.fill_preserve(); metal(); c.set_line_width(5); c.stroke()
    for k in range(64):
        a = TAU * k / 64; r0, r1 = 78, 100 if k % 2 else 93; metal(); c.set_line_width(1.6); c.move_to(cx + r0 * math.cos(a), cy + r0 * 1.22 * math.sin(a)); c.line_to(cx + r1 * math.cos(a), cy + r1 * 1.22 * math.sin(a)); c.stroke()
    for k in range(4): metal(); guilloche(c, cx, cy, 62 - k * 9, 12 - 2 * k, 12, 1, 1.4, k * .6, 1.22)
    for flip in (0, 1):
        c.save(); c.translate(cx, cy); c.rotate(math.pi * flip); suit(c, 0, 0, -34, 24); metal(); c.fill(); c.restore()
    suit(c, 3, cx, cy, 9); c.set_source_rgb(1, .95, .75); c.fill()
    for x in (62, BW - 62):
        for y in (64, BH - 64): suit(c, 3, x, y, 15); c.set_source_rgb(.05, .04, .055); c.fill_preserve(); metal(); c.set_line_width(2.4); c.stroke()
    return image(s)

def rainbow(t):
    t = np.asarray(t) % 1.0; return np.stack([.5 + .5 * np.cos(TAU * (t + p)) for p in (0, .67, .33)], -1)

def holo():
    """홀로: 은빛 판을 깎은 면으로 채운다. 무지개는 게임에서 보는 각도에 따라 덧입혀지므로 여기서는 옅게만 넣는다"""
    h, w = BH * SS, BW * SS; y, x = np.mgrid[0:h, 0:w].astype(float); u, v = x / w, y / h; cell = 9.0
    a, b = u * cell + v * cell * BH / BW, u * cell - v * cell * BH / BW; fa, fb = a % 1, b % 1; facet = np.where(fa > fb, 1.0, .0) * .5 + np.where(fa + fb > 1, 1.0, .0) * .5
    base = .60 + .26 * facet + .06 * np.sin(6 * (u + v)); rgb = base[..., None] * np.array([.93, .95, 1.0]) * .86 + .20 * rainbow((np.floor(a) * .13 + np.floor(b) * .21 + facet * .18)) - .02
    im = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).convert('RGBA').resize((BW, BH), Image.LANCZOS); s, c = surface(BW, BH); cx, cy = BW / 2, BH / 2
    for ins, wid, col in ((16, 12, (.98, .99, 1)), (29, 2.4, (.20, .22, .34)), (35, 1.2, (.20, .22, .34))): rounded(c, ins, ins, BW - 2 * ins, BH - 2 * ins, 14); c.set_source_rgb(*col); c.set_line_width(wid); c.stroke()
    pts = [(cx + r * math.cos(TAU * k / 12 - TAU / 4), cy + 1.15 * r * math.sin(TAU * k / 12 - TAU / 4)) for k, r in enumerate([122, 78] * 6)]
    c.new_path(); [c.line_to(*p) for p in pts]; c.close_path(); c.set_source_rgba(.10, .11, .20, .90); c.fill_preserve(); c.set_source_rgb(1, 1, 1); c.set_line_width(4); c.stroke()
    for k in range(12): c.move_to(cx, cy); c.line_to(*pts[k]); c.set_source_rgba(1, 1, 1, .55); c.set_line_width(1.3); c.stroke()
    for q in range(3): c.new_path(); [c.line_to(cx + (px - cx) * (.78 - .22 * q), cy + (py - cy) * (.78 - .22 * q)) for px, py in pts]; c.close_path(); c.set_source_rgba(1, 1, 1, .7); c.set_line_width(1.6); c.stroke()
    suit(c, 3, cx, cy, 26); c.set_source_rgb(1, 1, 1); c.fill_preserve(); c.set_source_rgb(.10, .11, .20); c.set_line_width(3); c.stroke()
    im.alpha_composite(image(s)); return im

# ---- 트릭 칩 -------------------------------------------------------------
CHIP = 512
# 몸통, 어두운 몸통, 금속 두 색, 가운데 판
CHIPS = [((.74, .09, .12), (.42, .03, .06), (.99, .83, .45), (.66, .44, .12), (.50, .04, .07)), ((.10, .25, .66), (.03, .09, .32), (.93, .96, 1), (.52, .58, .68), (.05, .13, .40)),
         ((.10, .10, .12), (.03, .03, .04), (.86, .16, .12), (.45, .04, .04), (.05, .05, .065)), ((.90, .68, .25), (.55, .36, .09), (1, .98, .90), (.80, .70, .48), (.70, .48, .14)),
         ((.075, .06, .08), (.02, .02, .03), (1, .84, .42), (.62, .40, .10), (.04, .03, .045)), ((.84, .87, .95), (.52, .56, .70), (.98, .99, 1), (.60, .64, .78), (.13, .14, .24))]

def chip_face(i):
    """칩 앞면 512px. 반지름 1 = 251px. 금속 조각 자리(8개, 폭 18도, 반지름 .70 이상)는 ChipMesh 의 금속 모델과 맞물린다"""
    body, dark, metal1, metal2, inlay = CHIPS[i]; s, c = surface(CHIP, CHIP); cc = CHIP / 2; R = 251
    def metal(a=0.0):
        g = cairo.LinearGradient(cc - R * math.cos(a), cc - R * math.sin(a), cc + R * math.cos(a), cc + R * math.sin(a))
        for t, k in ((0, .25), (.18, 1), (.38, .35), (.6, .95), (.8, .3), (1, .8)): g.add_color_stop_rgb(t, *[m2 + (m1 - m2) * k for m1, m2 in zip(metal1, metal2)])
        c.set_source(g)
    g = cairo.RadialGradient(cc, cc, R * .5, cc, cc, R * 1.02); g.add_color_stop_rgb(0, *body); g.add_color_stop_rgb(.8, *body); g.add_color_stop_rgb(1, *dark); c.set_source(g); c.paint()
    for k in range(72): c.save(); c.translate(cc, cc); c.rotate(TAU * k / 72); c.move_to(R * .935, 0); c.line_to(R * .995, 0); c.set_source_rgba(0, 0, 0, .16); c.set_line_width(3); c.stroke(); c.restore()
    for r, w in ((.905, 2.2), (.675, 2.2)): c.new_path(); c.arc(cc, cc, R * r, 0, TAU); metal(.5); c.set_line_width(w); c.stroke()
    for k in range(8):
        a = TAU * k / 8; c.save(); c.translate(cc, cc); c.rotate(a)
        c.new_path(); c.arc(0, 0, R * 1.02, -math.radians(9.6), math.radians(9.6)); c.arc_negative(0, 0, R * .695, math.radians(9.6), -math.radians(9.6)); c.close_path(); metal(.9 - a); c.fill_preserve(); c.set_source_rgba(*metal2, 1); c.set_line_width(2.5); c.stroke()
        c.new_path(); c.arc(0, 0, R * .965, -math.radians(7.4), math.radians(7.4)); c.arc_negative(0, 0, R * .735, math.radians(6.6), -math.radians(6.6)); c.close_path(); c.set_source_rgba(*metal2, .8); c.set_line_width(1.6); c.stroke()
        c.translate(R * .85, 0); c.rotate(TAU / 4); suit(c, k % 4, 0, 0, 15); c.set_source_rgb(*dark); c.fill(); c.restore()
        # 조각 사이: 주사위 눈처럼 박힌 점과 문양
        c.save(); c.translate(cc, cc); c.rotate(a + TAU / 16); c.translate(R * .79, 0); c.rotate(TAU / 4); rounded(c, -21, -21, 42, 42, 9); c.set_source_rgba(*dark, .8); c.fill_preserve(); metal(1.2); c.set_line_width(2.4); c.stroke()
        n = k % 6 + 1; spots = {1: [(0, 0)], 2: [(-1, -1), (1, 1)], 3: [(-1, -1), (0, 0), (1, 1)], 4: [(-1, -1), (1, -1), (-1, 1), (1, 1)], 5: [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)], 6: [(-1, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (1, 1)]}[n]
        for px, py in spots: c.new_path(); c.arc(px * 9.5, py * 9.5, 4, 0, TAU); metal(.3); c.fill()
        c.restore()
    c.new_path(); c.arc(cc, cc, R * .60, 0, TAU); metal(1.1); c.fill()
    g = cairo.RadialGradient(cc, cc - 30, 10, cc, cc, R * .56); g.add_color_stop_rgb(0, *[min(1, v * 1.5 + .03) for v in inlay]); g.add_color_stop_rgb(1, *inlay); c.new_path(); c.arc(cc, cc, R * .555, 0, TAU); c.set_source(g); c.fill()
    for k in range(24): c.save(); c.translate(cc, cc); c.rotate(TAU * k / 24); rounded(c, R * .485, -5.5, 10, 11, 2.5); metal(.7); c.fill(); c.restore()
    for k in range(5): metal(.4 + k); guilloche(c, cc, cc, R * (.40 - .055 * k), 9 - k, 16, 1, 1.5, k * .5)
    c.new_path(); c.arc(cc, cc, R * .205, 0, TAU); c.set_source_rgb(*inlay); c.fill_preserve(); metal(.2); c.set_line_width(4.5); c.stroke()
    suit(c, (0, 0, 0, 3, 0, 3)[i], cc, cc, 31); metal(.95); c.fill()
    return image(s)

def chip_edge(i):
    """옆면 띠 (가로 한 바퀴)"""
    body, dark, m1, m2, _ = CHIPS[i]; w = CHIP * 3; x = np.arange(w) / w * 8; near = np.abs((x + .5) % 1 - .5) * 45; ins = near < 9.6; y = np.linspace(-1, 1, 16)[:, None]
    knurl = .84 + .16 * np.cos(x * TAU * 9); col = np.where(ins[:, None], np.array(m1) * (.70 + .30 * np.cos(near / 9.6 * 2.2))[:, None], np.array(body) * knurl[:, None]); a = col[None] * (1 - .28 * y[..., None] ** 2)
    a[7:9, ~ins] = np.array(m1) * .8; return Image.fromarray((np.clip(a, 0, 1) * 255).astype('uint8')).convert('RGBA')

faces = Image.new('RGBA', (W * 13, H * 4))
for kind in range(4):
    for rank in range(1, 14): faces.paste(face(rank, kind), ((rank - 1) * W, kind * H))
backs = Image.new('RGBA', (BW * 6, BH + 48), (255, 255, 255, 255))
for i, im in enumerate((ornate((.80, .08, .13), (.47, .02, .07), 'gold', 0), ornate((.11, .26, .66), (.03, .09, .33), 'silver', 1), tiger(), foil(), gilded(), holo())): backs.paste(im.convert('RGBA'), (i * BW, 0))
# 옆면: 카드 52장이 겹친 결. 덱마다 도금 색이 다르다 (금 / 은 / 흑 / 금)
rng = np.random.default_rng(5); lines = np.repeat(rng.uniform(.70, 1.0, (24, 1)), 2, 0)[:48] * np.where(np.arange(48)[:, None] % 2 == 0, .82, 1.0)
for i, col in enumerate(((.93, .74, .34), (.84, .88, .95), (.17, .17, .20), (1.0, .82, .36), (1.0, .86, .42), (.86, .92, 1.0))):
    x = np.linspace(0, 1, BW); shine = .74 + .26 * np.sin(x * 9 + i) ** 2; e = np.clip(lines * shine[None, :], 0, 1)[..., None] * np.array(col) * 255
    backs.paste(Image.fromarray(e.astype('uint8')).convert('RGBA'), (i * BW, BH))
def save(im, name):
    im = im.convert('RGBA'); im.save(OUT / f'{name}.png'); small = im.resize((im.width // 4, im.height // 4), Image.LANCZOS); small.save(OUT / f'{name}_far.png')
    for n in (name, name + '_far'): (OUT / f'{n}.png.mcmeta').write_text('{ "texture": { "blur": true } }\n')
save(faces, 'cards_face'); save(backs, 'cards_back')
OUT = OUT.parents[2] / 'trick_chip/textures/entity'; OUT.mkdir(parents=True, exist_ok=True)
chips = Image.new('RGBA', (CHIP * 3, CHIP * 2 + 96))
for i in range(6): chips.paste(chip_face(i), (i % 3 * CHIP, i // 3 * CHIP)); chips.paste(chip_edge(i), (0, CHIP * 2 + i * 16))
save(chips, 'chips')
# 무지개 반사판: 보는 각도와 카드 위 자리에 따라 읽는 자리가 달라진다. 상하좌우로 이어진다
n = 128; y, x = np.mgrid[0:n, 0:n] / n; t = x + y; band = np.clip(np.cos(TAU * (x * 2 - y)) * .5 + .5, 0, 1) ** 2; h = rainbow(t) * (.35 + .65 * band)[..., None]
save(Image.fromarray((h * 255).astype('uint8')), 'holo'); print(faces.size, backs.size, chips.size)
