"""큐브 텍스처(256), 광택 matcap(128), 모드 아이콘용 재료를 만든다."""
import math, pathlib
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/magdrive_twist"
rng = np.random.default_rng(17)

def grid(n):
    c = (np.arange(n) + 0.5) / n * 2 - 1
    return np.meshgrid(c, c)

def cube_texture():
    img = np.zeros((256, 256, 3))
    # 색 판: 거의 흰색. 가장자리가 아주 조금 어둡고 표면에 미세한 결
    x, y = grid(128)
    edge = np.clip((np.maximum(abs(x), abs(y)) - 0.62) / 0.38, 0, 1) ** 2
    base = 1.0 - 0.10 * edge + rng.normal(0, 0.006, (128, 128))
    img[0:128, 0:128] = base[..., None]
    # 어두운 몸통: 고운 사출 결
    n = rng.normal(0, 1, (64, 64)); n = np.array(Image.fromarray(((n - n.min()) / np.ptp(n) * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(0.8))) / 255.0
    img[0:64, 128:192] = (0.86 + 0.28 * (n - 0.5))[..., None]
    # 강철: 원을 따라 결이 난 면
    x, y = grid(64); r = np.hypot(x, y); a = np.arctan2(y, x)
    steel = 0.80 + 0.12 * np.cos(a * 2 + 0.6) + 0.05 * np.sin(r * 60) - 0.25 * np.clip((r - 0.80) / 0.2, 0, 1)
    img[0:64, 192:256] = steel[..., None]
    img[64:128, 128:256] = 0.9
    # 코어: 위도 홈 + 72눈금
    core = Image.new("RGB", (512, 512), (225, 228, 233)); d = ImageDraw.Draw(core)
    for i in range(72):
        px = i * 512 / 72
        d.rectangle([px, 236, px + (3 if i % 6 else 5), 276 if i % 6 else 286], fill=(40, 44, 52))
    for yy in (120, 392):
        d.rectangle([0, yy, 512, yy + 8], fill=(70, 76, 86))
    img[128:256, 0:128] = np.asarray(core.resize((128, 128), Image.LANCZOS)) / 255.0
    # 하얀 가운데 조각의 문양: 톱니 고리 + 두 극으로 나뉜 심 (직접 디자인)
    s = 1024; em = Image.new("L", (s, s), 0); d = ImageDraw.Draw(em); c = s / 2
    pts = []
    for i in range(12 * 4):
        k = i % 4; t = 2 * math.pi * (i + 0.5) / 48; rr = 300 if k in (0, 1) else 255
        pts.append((c + rr * math.cos(t), c + rr * math.sin(t)))
    d.polygon(pts, fill=255); d.ellipse([c - 205, c - 205, c + 205, c + 205], fill=0)
    d.pieslice([c - 165, c - 165, c + 165, c + 165], 100, 260, fill=255)
    d.pieslice([c - 165, c - 165, c + 165, c + 165], -80, 80, fill=150)
    d.ellipse([c - 60, c - 60, c + 60, c + 60], fill=0)
    m = np.asarray(em.resize((128, 128), Image.LANCZOS)) / 255.0
    ink = np.array([0.10, 0.12, 0.17])
    img[128:256, 128:256] = base[..., None] * (1 - m[..., None]) + ink * m[..., None]
    out = np.dstack([np.clip(img, 0, 1), np.ones((256, 256))])
    Image.fromarray((out * 255).round().astype('uint8')).save(ROOT / "textures/entity/cube.png")

def gloss():
    """시선 기준 법선 → 반사광. 스튜디오 조명 상자 두 개와 테두리 빛."""
    x, y = grid(128); r2 = x * x + y * y; z = np.sqrt(np.clip(1 - r2, 0, 1))
    # 반사 방향
    rx, ry, rz = 2 * z * x, -2 * z * y, 2 * z * z - 1
    def box(cx, cy, w, h, soft):
        ax, ay = np.arctan2(rx, np.maximum(rz, -0.999) + 1.0) * 2, np.arcsin(np.clip(ry, -1, 1))
        dx, dy = np.clip((abs(ax - cx) - w) / soft, 0, 1), np.clip((abs(ay - cy) - h) / soft, 0, 1)
        return (1 - dx) ** 2 * (1 - dy) ** 2
    key = box(-0.75, 0.95, 0.42, 0.20, 0.40); fill = box(1.25, 0.35, 0.16, 0.42, 0.35)
    fres = np.clip(1 - z, 0, 1) ** 3
    col = np.stack([key * 0.40 + fill * 0.30 + fres * 0.18, key * 0.42 + fill * 0.35 + fres * 0.24, key * 0.45 + fill * 0.46 + fres * 0.34], -1)
    col[r2 > 1] = col[63, 0] * 0 + np.array([0.20, 0.26, 0.36]) * 0.8
    out = np.dstack([np.clip(col, 0, 1), np.ones((128, 128))])
    Image.fromarray((out * 255).round().astype('uint8')).filter(ImageFilter.GaussianBlur(0.7)).save(ROOT / "textures/entity/gloss.png")

cube_texture(); gloss()
print("textures ok")
