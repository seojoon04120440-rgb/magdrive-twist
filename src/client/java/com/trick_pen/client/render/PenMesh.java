package com.trick_pen.client.render;

import com.magdrive_twist.client.render.Mesh;

/**
 * 펜 스피닝용으로 무게를 맞춘 펜 세 자루. 단위는 인치, 원점 = 펜의 한가운데, y+ = 펜촉 쪽, z+ = 클립 쪽.
 * 0 = 라이트: 육각 배럴에 작은 뚜껑. 1 = 밸런스: 굵은 고무 그립 두 개와 가운데 금속 고리. 2 = 헤비 DC: 양쪽 뚜껑과 황동 추.
 * 회전 이름과 비율만 실제 펜 돌리기에서 따왔고, 모양과 무늬는 직접 만들었다.
 */
public final class PenMesh {
	public static final int MODS = 3;
	/** 가운데에서 펜촉 끝, 반대쪽 끝까지의 길이. */
	public static final float[] TIP = {3.46f, 3.72f, 4.20f}, TAIL = {-3.62f, -3.96f, -4.20f};
	/** 손가락이 닿는 곳의 굵기(반지름). */
	public static final float[] RADIUS = {0.150f, 0.180f, 0.200f};
	/** 아틀라스: 펜마다 320 폭 (둘레 256, 견본 64), 길이 8.6 인치가 2048. */
	private static final float ATLAS_W = 960f, SPAN = 8.6f, TAU = (float) (Math.PI * 2);
	private static final PenMesh[][] CACHE = new PenMesh[2][MODS];

	/** 플라스틱, 고무, 금속, 모멘텀이 비치는 고리. */
	public final Mesh body = new Mesh(), rubber = new Mesh(), metal = new Mesh(), accent = new Mesh();
	private final float column;
	private final int sides;
	private final boolean fine;

	public static PenMesh of(int mod, boolean fine) {
		int m = Math.max(0, Math.min(MODS - 1, mod)), q = fine ? 0 : 1;
		if (CACHE[q][m] == null) {
			PenMesh mesh = CACHE[q][m] = new PenMesh(m, fine);
			if (fine) {
				PenMesh light = of(m, false);
				mesh.body.lighter(light.body, 0.02f);
				mesh.rubber.lighter(light.rubber, 0.02f);
				mesh.metal.lighter(light.metal, 0.02f);
				mesh.accent.lighter(light.accent, 0.02f);
			}
		}
		return CACHE[q][m];
	}

	private PenMesh(int mod, boolean fine) {
		this.fine = fine;
		column = mod * 320f;
		sides = fine ? 32 : 10;
		switch (mod) {
			case 0 -> light();
			case 1 -> balanced();
			default -> heavy();
		}
		for (Mesh mesh : new Mesh[] {body, rubber, metal, accent}) {
			mesh.trim();
		}
	}

	// ---- 세 자루 -------------------------------------------------------------

	private void light() {
		dome(body, -3.42f, 0.150f, -1, 0.20f);
		turn(body, -3.42f, 0.150f, -3.34f, 0.183f, -2.30f, 0.190f, -2.27f, 0.176f);
		ring(accent, -2.27f, -2.17f, 0.172f);
		hex(body, -2.17f, 1.52f, 0.150f);
		ribs(rubber, 1.52f, 2.62f, 0.168f, 0.012f, 7);
		ring(accent, 2.62f, 2.69f, 0.160f);
		turn(metal, 2.69f, 0.152f, 2.82f, 0.140f, 3.12f, 0.066f, 3.14f, 0.048f, 3.34f, 0.040f, 3.40f, 0.026f);
		dome(metal, 3.40f, 0.026f, 1, 0.06f);
		clip(-3.40f, -2.25f, 0.186f, 0.050f);
	}

	private void balanced() {
		dome(body, -3.78f, 0.186f, -1, 0.18f);
		turn(body, -3.78f, 0.186f, -3.70f, 0.212f, -2.62f, 0.218f);
		turn(metal, -2.62f, 0.218f, -2.60f, 0.224f, -2.50f, 0.224f, -2.48f, 0.206f, -2.48f, 0.168f);
		turn(body, -2.48f, 0.165f, -2.12f, 0.165f);
		ribs(rubber, -2.12f, -0.62f, 0.198f, 0.018f, 13);
		turn(body, -0.62f, 0.165f, -0.14f, 0.165f);
		turn(metal, -0.14f, 0.165f, -0.12f, 0.182f, -0.05f, 0.182f, -0.04f, 0.172f);
		ring(accent, -0.04f, 0.04f, 0.172f);
		turn(metal, 0.04f, 0.172f, 0.05f, 0.182f, 0.12f, 0.182f, 0.14f, 0.165f);
		turn(body, 0.14f, 0.165f, 0.62f, 0.165f);
		ribs(rubber, 0.62f, 2.30f, 0.198f, 0.018f, 15);
		turn(body, 2.30f, 0.168f, 2.56f, 0.166f);
		turn(metal, 2.56f, 0.176f, 2.66f, 0.176f, 2.67f, 0.160f, 2.74f, 0.160f, 2.75f, 0.170f, 2.98f, 0.142f, 3.30f, 0.074f, 3.32f, 0.052f, 3.58f, 0.044f, 3.66f, 0.028f);
		dome(metal, 3.66f, 0.028f, 1, 0.06f);
		clip(-3.76f, -2.56f, 0.216f, 0.058f);
	}

	private void heavy() {
		for (int s = -1; s <= 1; s += 2) {
			mirror = s;
			dome(metal, 4.06f, 0.196f, 1, 0.14f);
			turn(metal, 3.74f, 0.236f, 3.76f, 0.242f, 4.00f, 0.238f, 4.06f, 0.196f);
			grooves(metal, 3.56f, 3.74f, 0.236f, 0.014f, 4);
			turn(body, 2.56f, 0.226f, 2.60f, 0.230f, 3.54f, 0.232f, 3.56f, 0.226f);
			turn(metal, 2.40f, 0.176f, 2.40f, 0.226f, 2.42f, 0.236f, 2.54f, 0.236f, 2.56f, 0.226f);
			turn(body, 2.24f, 0.170f, 2.40f, 0.170f);
			ribs(rubber, 1.02f, 2.24f, 0.204f, 0.020f, 10);
			turn(body, 0.84f, 0.170f, 1.02f, 0.170f);
			turn(metal, 0.74f, 0.178f, 0.76f, 0.192f, 0.82f, 0.192f, 0.84f, 0.176f);
			ring(accent, 0.66f, 0.74f, 0.176f);
			grooves(metal, 0f, 0.66f, 0.188f, 0.012f, 9);
		}
		mirror = 1;
		clip(-3.72f, -2.48f, 0.234f, 0.064f);
	}

	// ---- 깎기 ---------------------------------------------------------------

	private int mirror = 1;

	/** {y, 반지름, y, 반지름 …} 을 차례로 잇는다. */
	private void turn(Mesh out, float... p) {
		for (int i = 0; i + 3 < p.length; i += 2) {
			lathe(out, p[i], p[i + 1], p[i + 2], p[i + 3], 1f);
		}
	}

	private void ring(Mesh out, float y0, float y1, float r) {
		lathe(out, y0, r, y1, r, 1f);
	}

	/** 끝을 둥글게 막는다. dir = 1 이면 y+ 쪽 */
	private void dome(Mesh out, float y, float r, int dir, float height) {
		int n = fine ? 7 : 3;
		for (int i = 0; i < n; i++) {
			double a = Math.PI / 2 * i / n, b = Math.PI / 2 * (i + 1) / n;
			float y0 = y + dir * height * (float) Math.sin(a), y1 = y + dir * height * (float) Math.sin(b), r0 = r * (float) Math.cos(a), r1 = r * (float) Math.cos(b);
			if (dir > 0) {
				lathe(out, y0, r0, y1, r1, 1f);
			} else {
				lathe(out, y1, r1, y0, r0, 1f);
			}
		}
	}

	/** 고무 그립: 둥근 마디 사이에 좁은 홈이 파인다. */
	private void ribs(Mesh out, float y0, float y1, float r, float deep, int count) {
		float step = (y1 - y0) / count;
		if (!fine) {
			lathe(out, y0, r, y1, r, 0.94f);
			return;
		}
		lathe(out, y0, r - 0.034f, y0, r - deep, 0.6f);
		for (int i = 0; i < count; i++) {
			float a = y0 + step * i, g = step * 0.11f, e = step * 0.12f;
			lathe(out, a, r - deep, a + g, r - deep, 0.55f);
			lathe(out, a + g, r - deep, a + g + e, r - 0.003f, 0.9f);
			lathe(out, a + g + e, r - 0.003f, a + step / 2, r, 1f);
			lathe(out, a + step / 2, r, a + step - g - e, r - 0.003f, 1f);
			lathe(out, a + step - g - e, r - 0.003f, a + step - g, r - deep, 0.9f);
			lathe(out, a + step - g, r - deep, a + step, r - deep, 0.55f);
		}
		lathe(out, y1, r - deep, y1, r - 0.034f, 0.6f);
	}

	/** 금속에 선반으로 판 가는 홈. */
	private void grooves(Mesh out, float y0, float y1, float r, float deep, int count) {
		float step = (y1 - y0) / count;
		for (int i = 0; i < (fine ? count : 0); i++) {
			float a = y0 + step * i;
			lathe(out, a, r - deep, a + step * 0.22f, r, 0.8f);
			lathe(out, a + step * 0.22f, r, a + step * 0.78f, r, 1f);
			lathe(out, a + step * 0.78f, r, a + step, r - deep, 0.8f);
		}
		if (!fine) {
			lathe(out, y0, r, y1, r, 1f);
		}
	}

	private void lathe(Mesh out, float y0, float r0, float y1, float r1, float shade) {
		if (mirror < 0) {
			float y = -y1, r = r1;
			y1 = -y0;
			r1 = r0;
			y0 = y;
			r0 = r;
		}
		float dy = y1 - y0, dr = r1 - r0, l = (float) Math.hypot(dy, dr);
		if (l < 1e-6f) {
			return;
		}
		float nr = dy / l, ny = -dr / l;
		for (int i = 0; i < sides; i++) {
			float a = TAU * i / sides, b = TAU * (i + 1) / sides;
			put(out, b, y0, r0, b, nr, ny, shade);
			put(out, a, y0, r0, a, nr, ny, shade);
			put(out, a, y1, r1, a, nr, ny, shade);
			put(out, b, y1, r1, b, nr, ny, shade);
		}
	}

	/** 모서리를 살짝 죽인 육각 기둥. r = 가운데에서 면까지. */
	private void hex(Mesh out, float y0, float y1, float r) {
		float half = 0.44f, tight = r / (float) Math.cos(half);
		int rows = fine ? 6 : 1;
		for (int k = 0; k < rows; k++) {
			float a0 = y0 + (y1 - y0) * k / rows, a1 = y0 + (y1 - y0) * (k + 1) / rows;
			for (int i = 0; i < 6; i++) {
				float mid = TAU * (i + 0.5f) / 6, a = mid - half, b = mid + half, next = mid + TAU / 6 - half, corner = mid + TAU / 12;
				put(out, b, a0, tight, mid, 1, 0, 1f);
				put(out, a, a0, tight, mid, 1, 0, 1f);
				put(out, a, a1, tight, mid, 1, 0, 1f);
				put(out, b, a1, tight, mid, 1, 0, 1f);
				put(out, next, a0, tight, corner, 1, 0, 1f);
				put(out, b, a0, tight, corner, 1, 0, 1f);
				put(out, b, a1, tight, corner, 1, 0, 1f);
				put(out, next, a1, tight, corner, 1, 0, 1f);
			}
		}
	}

	private void put(Mesh out, float angle, float y, float r, float normal, float nr, float ny, float shade) {
		out.vertex((float) Math.cos(angle) * r, y, (float) Math.sin(angle) * r, (float) Math.cos(normal) * nr, ny, (float) Math.sin(normal) * nr, (column + 4f + angle / TAU * 248f) / ATLAS_W, 0.5f - y / SPAN, shade, shade, shade);
	}

	// ---- 클립 ---------------------------------------------------------------

	/** 뚜껑 끝에서 휘어 나와 배럴을 따라 내려오는 얇은 철판. 끝이 살짝 볼록하다. */
	private void clip(float y0, float y1, float r, float half) {
		float gap = 0.030f, thick = 0.026f;
		float[][] s = {{y0 - 0.02f, r - 0.05f, half}, {y0 + 0.02f, r + gap * 0.6f, half}, {y0 + 0.08f, r + gap, half}, {y1 - 0.30f, r + gap * 0.75f, half * 0.82f}, {y1 - 0.16f, r + 0.004f, half * 0.76f}, {y1 - 0.05f, r + gap * 0.8f, half * 0.66f}, {y1, r + gap * 1.5f, half * 0.46f}};
		for (int i = 0; i + 1 < s.length; i++) {
			float[] a = s[i], b = s[i + 1];
			float dy = b[0] - a[0], dz = b[1] - a[1], l = (float) Math.hypot(dy, dz), ny = -dz / l, nz = dy / l;
			float[][] p = {{-a[2], a[0], a[1] + thick}, {a[2], a[0], a[1] + thick}, {b[2], b[0], b[1] + thick}, {-b[2], b[0], b[1] + thick}, {-a[2], a[0], a[1]}, {a[2], a[0], a[1]}, {b[2], b[0], b[1]}, {-b[2], b[0], b[1]}};
			quad(p[0], p[1], p[2], p[3], 0, ny, nz, 1f);
			quad(p[5], p[4], p[7], p[6], 0, -ny, -nz, 0.5f);
			quad(p[1], p[5], p[6], p[2], 1, 0, 0, 0.9f);
			quad(p[4], p[0], p[3], p[7], -1, 0, 0, 0.9f);
			if (i == 0) {
				quad(p[4], p[5], p[1], p[0], 0, -1, 0, 0.9f);
			}
			if (i == s.length - 2) {
				quad(p[3], p[2], p[6], p[7], 0, 1, 0, 1f);
			}
		}
	}

	private void quad(float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, float shade) {
		for (float[] p : new float[][] {a, b, c, d}) {
			metal.vertex(p[0], p[1], p[2], nx, ny, nz, (column + 288f + p[0] * 300f) / ATLAS_W, 0.5f - p[1] / SPAN, shade, shade, shade);
		}
	}
}
