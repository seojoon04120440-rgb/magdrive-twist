package com.flipping_balisong.client.render;

import com.magdrive_twist.client.render.Mesh;

/**
 * 발리송. 플리핑 대회에서 가장 많이 쓰이는 래치 없는 채널 핸들형의 실제 치수(인치)를 그대로 쓴다: 칼날 4.5, 핸들 5.6, 폭 0.5.
 * 표면 무늬는 직접 만든 것이고, 구멍 없는 솔리드 실루엣이다. 원점 = 두 피벗의 가운데, y+ = 칼끝, x+ = 칼등(세이프 핸들) 쪽, z = 두께.
 * 핸들은 피벗을 원점으로 y- 로 뻗은 "펼친 자세"로 만들어 두고, 접힐 때 그대로 돌린다.
 */
public final class BalisongMesh {
	public static final int FINISHES = 4;
	/** 피벗과 가운데의 거리, 핸들 길이, 칼끝의 높이. */
	public static final float PIVOT = 0.27f, HANDLE = 5.40f, TIP = 4.80f;
	private static final float HALF = 0.232f, CHANNEL = 0.098f, BLADE = 0.060f, ROUND = 0.250f, SPINE_FROM = -0.36f;
	/** 아틀라스: 마감마다 512 폭. 핸들 192, 칼날 256, 재질 견본 64. */
	private static final float ATLAS_W = 2048f, ATLAS_H = 1536f;
	private static final BalisongMesh[][] CACHE = new BalisongMesh[2][FINISHES];

	/** 세이프 핸들과 바이트 핸들(좌우가 뒤집힌 짝), 나사와 핀, 칼날, 날 끝의 가는 빛. */
	public final Mesh safe = new Mesh(), bite = new Mesh(), hardware = new Mesh(), blade = new Mesh(), edge = new Mesh();
	private final float column;

	public static BalisongMesh of(int finish, boolean fine) {
		int f = Math.max(0, Math.min(FINISHES - 1, finish)), q = fine ? 0 : 1;
		if (CACHE[q][f] == null) {
			BalisongMesh mesh = CACHE[q][f] = new BalisongMesh(f, fine);
			if (fine) {
				BalisongMesh light = of(f, false);
				mesh.safe.lighter(light.safe, 0.02f);
				mesh.bite.lighter(light.bite, 0.02f);
				mesh.hardware.lighter(light.hardware, 0.02f);
				mesh.blade.lighter(light.blade, 0.02f);
				mesh.edge.lighter(light.edge, 0.02f);
			}
		}
		return CACHE[q][f];
	}

	private BalisongMesh(int finish, boolean fine) {
		column = finish * 512f;
		handle(safe, 1, fine);
		handle(bite, -1, fine);
		hardware(fine);
		blade(fine);
		for (Mesh mesh : new Mesh[] {safe, bite, hardware, blade, edge}) {
			mesh.trim();
		}
	}

	// ---- 핸들 --------------------------------------------------------------

	/** 등(막힌 쪽)의 x. 끝부분에는 손가락이 걸리는 물결 홈(짐핑)이 있다. */
	private static float back(float y) {
		if (y > 0) {
			return -(float) Math.sqrt(Math.max(0, ROUND * ROUND - y * y));
		}
		float x = -ROUND + 0.012f * Math.min(1, -y);
		if (y < -3.55f && y > -5.05f) {
			float k = (-y - 3.55f) / 1.5f * 6f, wave = (float) Math.sin(Math.PI * (k % 1f));
			x += 0.044f * wave * wave;
		}
		return x + tail(y);
	}

	/** 트인 쪽의 x. 끝으로 갈수록 조금 넓어져 던졌을 때 끝이 묵직하게 돈다. */
	private static float front(float y) {
		if (y > 0) {
			return (float) Math.sqrt(Math.max(0, ROUND * ROUND - y * y));
		}
		float t = Math.min(1, -y / HANDLE);
		return ROUND - 0.030f * (float) Math.sin(Math.PI * Math.min(1, t * 1.6f)) + 0.075f * t * t - tail(y);
	}

	private static float tail(float y) {
		float d = (y + HANDLE) / 0.16f;
		return d >= 1 ? 0 : 0.075f * (1 - (float) Math.sqrt(Math.max(0, 1 - (1 - d) * (1 - d))));
	}

	/** 옆면 가운데를 따라 파인 홈의 깊이 0~1. 피벗 쪽이 넓고 끝으로 가늘어진다. */
	private static float groove(float y) {
		float a = clamp((-0.86f - y) / 0.10f), b = clamp((y + 4.92f) / 0.10f);
		return (float) Math.sqrt(a * (2 - a) * b * (2 - b));
	}

	private void handle(Mesh out, int side, boolean fine) {
		float[] rows = rows(fine);
		for (int r = 0; r + 1 < rows.length; r++) {
			float y0 = rows[r], y1 = rows[r + 1];
			for (int z = -1; z <= 1; z += 2) {
				float[][] a = cheek(y0), b = cheek(y1);
				for (int c = 0; c + 1 < a.length; c++) {
					face(out, side, z, a[c], a[c + 1], b[c + 1], b[c], y0, y1);
				}
				// 볼의 트인 쪽 옆면과 채널 안쪽 면
				float inner0 = back(y0) + 0.105f, inner1 = back(y1) + 0.105f;
				boolean spine = y1 < SPINE_FROM - 1e-4f || y0 <= SPINE_FROM + 1e-4f;
				float[] w0 = {front(y0), CHANNEL + 0.012f}, w1 = {front(y1), CHANNEL + 0.012f}, i0 = {front(y0) - 0.012f, CHANNEL}, i1 = {front(y1) - 0.012f, CHANNEL};
				face(out, side, z, a[a.length - 1], w0, w1, b[b.length - 1], y0, y1);
				face(out, side, z, w0, i0, i1, w1, y0, y1);
				float[] s0 = {spine ? inner0 : back(y0), CHANNEL}, s1 = {spine ? inner1 : back(y1), CHANNEL};
				shade = 0.55f;
				face(out, side, z, i0, s0, s1, i1, y0, y1);
				if (spine) {
					shade = 0.42f;
					face(out, side, z, s0, new float[] {inner0, 0}, new float[] {inner1, 0}, s1, y0, y1);
					shade = 1f;
					// 막힌 등
					face(out, side, z, new float[] {back(y0), 0}, a[0], b[0], new float[] {back(y1), 0}, y0, y1);
				} else {
					shade = 1f;
					face(out, side, z, s0, a[0], b[0], s1, y0, y1);
				}
			}
		}
		// 끝막이: 볼 두 장과 등, 그리고 채널이 시작되는 자리의 단면
		float y = rows[rows.length - 1];
		for (int z = -1; z <= 1; z += 2) {
			cap(out, side, z, back(y), front(y), CHANNEL, HALF - 0.05f, y, -1);
			cap(out, side, z, back(y), back(y) + 0.105f, 0, CHANNEL, y, -1);
			cap(out, side, z, back(SPINE_FROM), back(SPINE_FROM) + 0.105f, 0, CHANNEL, SPINE_FROM, 1);
		}
	}

	private static float[] rows(boolean fine) {
		float[] out = new float[fine ? 118 : 26];
		int n = 0, top = fine ? 14 : 5;
		for (int i = 0; i < top; i++) {
			out[n++] = ROUND * (float) Math.cos(Math.PI / 2 * i / top) * 0.9995f;
		}
		float[] stops = fine ? new float[] {0f, SPINE_FROM, -0.80f, -1.0f, -3.55f, -5.05f, -5.24f, -HANDLE} : new float[] {0f, SPINE_FROM, -0.9f, -3.55f, -5.05f, -5.24f, -HANDLE};
		int[] steps = fine ? new int[] {4, 4, 10, 14, 48, 4, 10} : new int[] {1, 1, 3, 9, 1, 2};
		for (int s = 0; s < steps.length; s++) {
			for (int i = 0; i < steps[s]; i++) {
				out[n++] = stops[s] + (stops[s + 1] - stops[s]) * i / steps[s];
			}
		}
		out[n++] = -HANDLE;
		return java.util.Arrays.copyOf(out, n);
	}

	/** 볼 한 줄의 높이표 {x, z}: 모따기 → 평면 → 홈 → 평면 → 모따기. */
	private static float[][] cheek(float y) {
		float x0 = back(y), x1 = front(y), w = x1 - x0, mid = (x0 + x1) / 2, g = groove(y), half = (0.088f - 0.040f * Math.min(1, -y / HANDLE)) * g, bevel = Math.min(0.048f, w * 0.3f), deep = HALF - 0.036f * g;
		return new float[][] {{x0, HALF - 0.055f}, {x0 + bevel * 0.35f, HALF - 0.016f}, {x0 + bevel, HALF}, {mid - half - 0.022f * g, HALF}, {mid - half, deep}, {mid + half, deep}, {mid + half + 0.022f * g, HALF}, {x1 - bevel, HALF}, {x1 - bevel * 0.35f, HALF - 0.016f}, {x1, HALF - 0.055f}};
	}

	private float shade = 1f;

	/** 네 점 {x, z} 를 두 줄의 y 에 놓아 면을 만든다. side = -1 이면 x 를 뒤집은 짝이다. */
	private void face(Mesh out, int side, int z, float[] a, float[] b, float[] c, float[] d, float y0, float y1) {
		quad(out, side * a[0], y0, z * a[1], side * b[0], y0, z * b[1], side * c[0], y1, z * c[1], side * d[0], y1, z * d[1], side * z > 0, a[0], b[0], y0, y1, d[0], c[0]);
	}

	private void cap(Mesh out, int side, int z, float x0, float x1, float z0, float z1, float y, int facing) {
		boolean keep = side * z * facing < 0;
		quad(out, side * x0, y, z * z0, side * x1, y, z * z0, side * x1, y, z * z1, side * x0, y, z * z1, keep, x0, x1, y, y + 0.06f, x0, x1);
	}

	/** keep = 주어진 순서가 바깥에서 볼 때 시계 방향이라 뒤집어야 하는가를 정한다. */
	private void quad(Mesh out, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, boolean flip, float ua, float ub, float v0, float v1, float ud, float uc) {
		float e1x = cx - ax, e1y = cy - ay, e1z = cz - az, e2x = dx - bx, e2y = dy - by, e2z = dz - bz;
		float nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (l < 1e-8f) {
			return;
		}
		float s = flip ? -1f / l : 1f / l;
		nx *= s;
		ny *= s;
		nz *= s;
		if (flip) {
			put(out, dx, dy, dz, nx, ny, nz, ud, v1);
			put(out, cx, cy, cz, nx, ny, nz, uc, v1);
			put(out, bx, by, bz, nx, ny, nz, ub, v0);
			put(out, ax, ay, az, nx, ny, nz, ua, v0);
		} else {
			put(out, ax, ay, az, nx, ny, nz, ua, v0);
			put(out, bx, by, bz, nx, ny, nz, ub, v0);
			put(out, cx, cy, cz, nx, ny, nz, uc, v1);
			put(out, dx, dy, dz, nx, ny, nz, ud, v1);
		}
	}

	private void put(Mesh out, float x, float y, float z, float nx, float ny, float nz, float u, float v) {
		out.vertex(x, y, z, nx, ny, nz, (column + 96f + clamp(u / 0.36f * 0.5f + 0.5f) * 184f - 92f) / ATLAS_W, (4f + (0.28f - v) / 5.72f * 1528f) / ATLAS_H, shade, shade, shade);
	}

	// ---- 칼날 --------------------------------------------------------------

	private static final float SHOULDER = 0.86f, PLUNGE = 1.06f;

	private static float cutting(float y) {
		float t = clamp((y - 3.25f) / (TIP - 3.25f));
		return -0.400f + 0.345f * (float) Math.pow(t, 2.35);
	}

	private static float spine(float y) {
		float t = clamp((y - 2.95f) / (TIP - 2.95f));
		// 클립 포인트: 칼등이 살짝 오목하게 내려와 칼끝에서 만난다
		return 0.345f - 0.400f * (float) Math.pow(t, 0.92) - 0.030f * (float) Math.sin(Math.PI * t);
	}

	private void blade(boolean fine) {
		int steps = fine ? 60 : 16;
		float[] ys = new float[steps + 6];
		int n = 0;
		for (float y : fine ? new float[] {SHOULDER, 0.92f, 0.98f, 1.02f} : new float[] {SHOULDER}) {
			ys[n++] = y;
		}
		for (int i = 0; i <= steps; i++) {
			float t = i / (float) steps;
			ys[n++] = PLUNGE + (TIP - PLUNGE) * (t < 0.5f ? t * 1.16f : 0.58f + (t - 0.5f) * 0.84f);
		}
		for (int r = 0; r + 1 < n; r++) {
			float[][] a = section(ys[r]), b = section(ys[r + 1]);
			for (int z = -1; z <= 1; z += 2) {
				for (int c = 0; c + 1 < a.length; c++) {
					strip(c == 0 ? edge : blade, z, a[c], a[c + 1], b[c + 1], b[c], ys[r], ys[r + 1]);
				}
			}
			int last = a.length - 1;
			strip(blade, 1, a[last], new float[] {a[last][0], 0}, new float[] {b[last][0], 0}, b[last], ys[r], ys[r + 1]);
			strip(blade, -1, a[last], new float[] {a[last][0], 0}, new float[] {b[last][0], 0}, b[last], ys[r], ys[r + 1]);
		}
		tang(fine);
	}

	/** 단면 {x, 두께의 절반}: 날 끝 → 잔날 → 그라인드 선 → 스웨지 선 → 칼등. */
	private static float[][] section(float y) {
		float e = cutting(y), s = spine(y), w = Math.max(0.001f, s - e), thin = clamp((y - SHOULDER - 0.03f) / (PLUNGE - SHOULDER - 0.03f)), near = Math.min(1, w / 0.30f);
		float plunge = thin * thin * (3 - 2 * thin), t = BLADE * near, clip = clamp((y - 2.85f) / 0.35f);
		float grind = e + w * (0.10f + 0.46f * plunge), micro = e + Math.min(0.045f, w * 0.14f);
		return new float[][] {{e, t * (1 - plunge)}, {micro, t * (1 - plunge * 0.80f)}, {grind, t}, {s - Math.min(w * 0.30f, 0.15f * clip), t}, {s, t * (1 - 0.62f * clip)}};
	}

	private void strip(Mesh out, int z, float[] a, float[] b, float[] c, float[] d, float y0, float y1) {
		float e1x = c[0] - a[0], e1y = y1 - y0, e1z = z * (c[1] - a[1]), e2x = d[0] - b[0], e2y = y1 - y0, e2z = z * (d[1] - b[1]);
		float nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (l < 1e-9f) {
			return;
		}
		nx *= z / l;
		ny *= z / l;
		nz *= z / l;
		float[][] p = {{a[0], y0, z * a[1]}, {b[0], y0, z * b[1]}, {c[0], y1, z * c[1]}, {d[0], y1, z * d[1]}};
		for (int i = 0; i < 4; i++) {
			float[] v = p[z > 0 ? i : 3 - i];
			out.vertex(v[0], v[1], v[2], nx, ny, nz, bladeU(v[0]), bladeV(v[1]), 1, 1, 1);
		}
	}

	private float bladeU(float x) {
		return (column + 192f + 128f + clamp((x + 0.62f) / 1.24f) * 248f - 124f) / ATLAS_W;
	}

	private static float bladeV(float y) {
		return (4f + (4.84f - y) / 5.24f * 1528f) / ATLAS_H;
	}

	/** 탱: 칼날 뿌리. 양옆의 뾰족한 킥커가 핸들을 받아 멈춘다. {y, 날 쪽 x, 등 쪽 x} */
	private static final float[][] TANG = {{0.86f, -0.400f, 0.345f}, {0.80f, -0.392f, 0.350f}, {0.72f, -0.330f, 0.345f}, {0.64f, -0.318f, 0.352f}, {0.57f, -0.352f, 0.400f}, {0.49f, -0.470f, 0.505f}, {0.455f, -0.565f, 0.565f}, {0.42f, -0.545f, 0.545f}, {0.36f, -0.480f, 0.480f}, {0.26f, -0.462f, 0.462f},
			{0.14f, -0.478f, 0.478f}, {0.00f, -0.488f, 0.488f}, {-0.12f, -0.462f, 0.462f}, {-0.20f, -0.410f, 0.410f}, {-0.26f, -0.330f, 0.330f}, {-0.285f, -0.220f, 0.220f}};

	private void tang(boolean fine) {
		int skip = fine ? 1 : 2;
		for (int i = 0; i + 1 < TANG.length; i += skip) {
			float[] a = TANG[i], b = TANG[Math.min(TANG.length - 1, i + skip)];
			for (int z = -1; z <= 1; z += 2) {
				// strip 은 위로 갈수록 y 가 커지는 순서를 바란다
				float c = 0.014f;
				strip(blade, z, new float[] {b[1] + c, BLADE}, new float[] {b[2] - c, BLADE}, new float[] {a[2] - c, BLADE}, new float[] {a[1] + c, BLADE}, b[0], a[0]);
				strip(blade, z, new float[] {b[1], BLADE - c}, new float[] {b[1] + c, BLADE}, new float[] {a[1] + c, BLADE}, new float[] {a[1], BLADE - c}, b[0], a[0]);
				strip(blade, z, new float[] {b[2] - c, BLADE}, new float[] {b[2], BLADE - c}, new float[] {a[2], BLADE - c}, new float[] {a[2] - c, BLADE}, b[0], a[0]);
				strip(blade, z, new float[] {b[1], 0}, new float[] {b[1], BLADE - c}, new float[] {a[1], BLADE - c}, new float[] {a[1], 0}, b[0], a[0]);
				strip(blade, z, new float[] {b[2], BLADE - c}, new float[] {b[2], 0}, new float[] {a[2], 0}, new float[] {a[2], BLADE - c}, b[0], a[0]);
			}
		}
	}

	// ---- 나사, 와셔, 젠 핀 -----------------------------------------------------

	/** 핸들 하나 몫. 피벗이 원점이다. 양쪽 핸들에 똑같이 그린다. */
	private void hardware(boolean fine) {
		int steps = fine ? 30 : 10;
		for (int z = -1; z <= 1; z += 2) {
			// 접시형 나사 머리와 별 모양 홈
			lathe(z, new float[][] {{0.156f, HALF - 0.004f}, {0.150f, HALF + 0.012f}, {0.132f, HALF + 0.024f}, {0.086f, HALF + 0.028f}}, 0, 0, steps, 1, 0);
			star(z, 0.086f, HALF + 0.028f, HALF - 0.012f, fine ? 36 : 12);
			// 황동 와셔: 칼날과 핸들 사이
			lathe(z, new float[][] {{0.185f, BLADE + 0.004f}, {0.185f, CHANNEL - 0.004f}}, 0, 0, steps, 1, 1);
			if (fine) {
				lathe(z, new float[][] {{0.050f, HALF - 0.002f}, {0.046f, HALF + 0.008f}, {0f, HALF + 0.011f}}, 0.035f, -0.47f, 16, 1, 0);
			}
		}
		// 젠 핀은 채널을 가로질러 보인다
		lathe(1, new float[][] {{0.050f, -CHANNEL}, {0.050f, CHANNEL}}, 0.035f, -0.47f, fine ? 16 : 6, -1, 0);
	}

	private void lathe(int z, float[][] p, float cx, float cy, int steps, int dir, int material) {
		for (int k = 0; k + 1 < p.length; k++) {
			float dr = p[k + 1][0] - p[k][0], dz = (p[k + 1][1] - p[k][1]) * dir, l = (float) Math.hypot(dr, dz), nr = Math.abs(dz) / l, nz = -dr / l * z;
			for (int i = 0; i < steps; i++) {
				double t0 = Math.PI * 2 * i / steps, t1 = Math.PI * 2 * (i + 1) / steps;
				boolean ccw = z > 0;
				metal(p[k], cx, cy, ccw ? t0 : t1, z, nr, nz, material);
				metal(p[k], cx, cy, ccw ? t1 : t0, z, nr, nz, material);
				metal(p[k + 1], cx, cy, ccw ? t1 : t0, z, nr, nz, material);
				metal(p[k + 1], cx, cy, ccw ? t0 : t1, z, nr, nz, material);
			}
		}
	}

	private void metal(float[] p, float cx, float cy, double t, int z, float nr, float nz, int material) {
		float c = (float) Math.cos(t), s = (float) Math.sin(t);
		hardware.vertex(cx + c * p[0], cy + s * p[0], z * p[1], c * nr, s * nr, nz, swatchU(material, c * p[0] * 5), swatchV(material, s * p[0] * 5), 1, 1, 1);
	}

	/** 여섯 갈래 홈: 테두리 → 벽 → 바닥. */
	private void star(int z, float outer, float top, float bottom, int steps) {
		for (int i = 0; i < steps; i++) {
			int j = z > 0 ? i : steps - 1 - i;
			double t0 = Math.PI * 2 * (z > 0 ? j : j + 1) / steps, t1 = Math.PI * 2 * (z > 0 ? j + 1 : j) / steps;
			float r0 = lobe(t0), r1 = lobe(t1);
			point(t0, outer, z * top, 0, 0, z, 1f);
			point(t1, outer, z * top, 0, 0, z, 1f);
			point(t1, r1, z * top, 0, 0, z, 1f);
			point(t0, r0, z * top, 0, 0, z, 1f);
			float nx = -(float) Math.cos((t0 + t1) / 2), ny = -(float) Math.sin((t0 + t1) / 2);
			point(t0, r0, z * top, nx, ny, 0, 0.5f);
			point(t1, r1, z * top, nx, ny, 0, 0.5f);
			point(t1, r1, z * bottom, nx, ny, 0, 0.25f);
			point(t0, r0, z * bottom, nx, ny, 0, 0.25f);
			point(t0, r0, z * bottom, 0, 0, z, 0.22f);
			point(t1, r1, z * bottom, 0, 0, z, 0.22f);
			point(t1, 0, z * bottom, 0, 0, z, 0.22f);
			point(t0, 0, z * bottom, 0, 0, z, 0.22f);
		}
	}

	private static float lobe(double t) {
		return 0.055f + 0.012f * (float) Math.cos(t * 6);
	}

	private void point(double t, float r, float z, float nx, float ny, float nz, float bright) {
		float x = (float) Math.cos(t) * r, y = (float) Math.sin(t) * r;
		hardware.vertex(x, y, z, nx, ny, nz, swatchU(0, x * 5), swatchV(0, y * 5), bright, bright, bright);
	}

	private float swatchU(int material, float x) {
		return (column + 480f + 26f * Math.max(-1, Math.min(1, x))) / ATLAS_W;
	}

	private static float swatchV(int material, float y) {
		return (32f + 64f * material + 26f * Math.max(-1, Math.min(1, y))) / ATLAS_H;
	}

	private static float clamp(float v) {
		return Math.max(0f, Math.min(1f, v));
	}
}
