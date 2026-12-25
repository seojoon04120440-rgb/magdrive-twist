package com.trick_yoyo.client.render;

import com.magdrive_twist.client.render.Mesh;

/**
 * 바이메탈 요요. 진짜처럼 따로 깎은 부품으로 되어 있어 분해할 수 있다:
 * 아노다이징한 몸통 반쪽 둘, 무거운 금속 림, 가운데 축(액슬), 홈이 파인 베어링과 강철 알 열 개, 줄을 붙잡는 실리콘 패드.
 * 바깥 반지름 = 1, 회전축 = z. 반쪽은 +z 쪽만 만들고 반대쪽은 뒤집어 그린다.
 */
public final class YoyoMesh {
	public static final int FINISHES = 4, BLURS = 3;
	/** 반쪽의 두께(가운데 틈에서 바깥 면까지)와 틈의 절반. */
	public static final float WIDTH = 0.77f, GAP = 0.080f;
	private static final float ATLAS_W = 1536f, ATLAS_H = 1664f, CELL = 384f, STRIP = 1536f;
	private static final YoyoMesh[][][] CACHE = new YoyoMesh[2][FINISHES][BLURS];
	private static Parts[] parts;

	public final Mesh body = new Mesh(), rim = new Mesh();
	private final int finish;

	/** 가운데 부품. 0 = 반응형(평평한 베어링), 1 = 비반응형(오목한 세라믹 베어링). */
	public static final class Parts {
		public final Mesh race = new Mesh(), balls = new Mesh(), axle = new Mesh(), pad = new Mesh();
	}

	/** @param blur 0 = 멈춤, 1 = 도는 중, 2 = 무늬가 고리로 번질 만큼 빠름 */
	public static YoyoMesh of(int finish, int blur, boolean fine) {
		int f = Math.max(0, Math.min(FINISHES - 1, finish)), b = Math.max(0, Math.min(BLURS - 1, blur)), q = fine ? 0 : 1;
		YoyoMesh mesh = CACHE[q][f][b];
		if (mesh == null) {
			mesh = CACHE[q][f][b] = new YoyoMesh(f, b, fine);
			if (fine) {
				mesh.body.lighter(of(f, b, false).body, 0.015f);
				mesh.rim.lighter(of(f, b, false).rim, 0.015f);
			}
		}
		return mesh;
	}

	private YoyoMesh(int finish, int blur, boolean fine) {
		this.finish = finish;
		int steps = fine ? 80 : 28;
		// 단면은 가운데 구멍에서 시작해 컵 안쪽 → 림 → 줄이 닿는 벽 → 틈까지 한 바퀴 이어진다 {반지름, 높이}
		float[][] hub = {{0f, 0.600f}, {0.090f, 0.600f}, {0.100f, 0.632f}, {0.165f, 0.632f}, {0.186f, 0.612f}, {0.198f, 0.500f}, {0.205f, 0.385f}};
		float[][] cup = {{0.200f, 0.392f}, {0.230f, 0.376f}, {0.420f, 0.380f}, {0.580f, 0.402f}, {0.690f, 0.462f}, {0.780f, 0.560f}, {0.840f, 0.672f}, {0.856f, 0.716f}};
		float[][] ring = {{0.846f, 0.690f}, {0.856f, 0.742f}, {0.880f, 0.764f}, {0.930f, 0.770f}, {0.968f, 0.752f}, {0.992f, 0.716f}, {1.000f, 0.670f}, {1.000f, 0.628f}, {0.990f, 0.576f}, {0.962f, 0.530f}, {0.915f, 0.496f}, {0.886f, 0.474f}};
		float[][] wall = {{0.896f, 0.486f}, {0.860f, 0.440f}, {0.800f, 0.350f}, {0.710f, 0.246f}, {0.610f, 0.166f}, {0.510f, 0.116f}, {0.430f, 0.094f}, {0.424f, 0.080f}, {0.300f, 0.080f}, {0.292f, 0.094f}, {0.176f, 0.094f}, {0.170f, 0.160f}, {0f, 0.160f}};
		lathe(rim, thin(hub, fine), blur, steps);
		lathe(body, thin(cup, fine), blur, steps);
		lathe(rim, thin(ring, fine), blur, steps);
		lathe(body, thin(wall, fine), 3, steps);
		body.trim();
		rim.trim();
	}

	private static float[][] thin(float[][] profile, boolean fine) {
		if (fine) {
			return profile;
		}
		int n = profile.length / 2 + 1;
		float[][] out = new float[n][];
		for (int i = 0; i < n; i++) {
			out[i] = profile[Math.min(profile.length - 1, i * 2)];
		}
		out[n - 1] = profile[profile.length - 1];
		return out;
	}

	/** 단면 → 회전체. 꺾임이 큰 모서리는 각지게, 완만한 곳은 매끈하게 빛난다. */
	private void lathe(Mesh out, float[][] p, int row, int steps) {
		for (int k = 0; k + 1 < p.length; k++) {
			float[] na = normal(p, k, k), nb = normal(p, k, k + 1);
			for (int i = 0; i < steps; i++) {
				double t0 = Math.PI * 2 * i / steps, t1 = Math.PI * 2 * (i + 1) / steps;
				face(out, p[k], na, t0, row);
				face(out, p[k + 1], nb, t0, row);
				face(out, p[k + 1], nb, t1, row);
				face(out, p[k], na, t1, row);
			}
		}
	}

	/** segment 번째 면의, point 번째 점에서의 법선. 이웃 면과 각이 작으면 평균을 낸다. */
	private static float[] normal(float[][] p, int segment, int point) {
		float[] n = flat(p, segment);
		int other = point == segment ? segment - 1 : segment + 1;
		if (other >= 0 && other + 1 < p.length) {
			float[] m = flat(p, other);
			if (n[0] * m[0] + n[1] * m[1] > 0.62f) {
				float x = n[0] + m[0], y = n[1] + m[1], l = (float) Math.hypot(x, y);
				return new float[] {x / l, y / l};
			}
		}
		return n;
	}

	private static float[] flat(float[][] p, int k) {
		float dr = p[k + 1][0] - p[k][0], dz = p[k + 1][1] - p[k][1], l = Math.max(1e-6f, (float) Math.hypot(dr, dz));
		return new float[] {-dz / l, dr / l};
	}

	private void face(Mesh out, float[] p, float[] n, double t, int row) {
		float c = (float) Math.cos(t), s = (float) Math.sin(t), x = c * p[0], y = s * p[0];
		out.vertex(x, y, p[1], c * n[0], s * n[0], n[1], (finish + 0.5f + x * 0.488f) * CELL / ATLAS_W, (row + 0.5f - y * 0.488f) * CELL / ATLAS_H, 1, 1, 1);
	}

	// ---- 가운데 부품 --------------------------------------------------------

	public static Parts parts(int bearing) {
		if (parts == null) {
			parts = new Parts[] {make(0), make(1)};
		}
		return parts[bearing == 1 ? 1 : 0];
	}

	private static Parts make(int bearing) {
		Parts out = new Parts();
		float h = 0.076f, groove = bearing == 1 ? 0.140f : 0.158f;
		int metal = bearing == 1 ? 3 : 0;
		// 바깥 고리: 비반응형은 줄이 가운데 머물도록 V 자로 오목하다
		swatch(out.race, new float[][] {{0.134f, h}, {0.166f, h}, {0.168f, h * 0.8f}, {groove + 0.006f, h * 0.22f}, {groove, 0}, {groove + 0.006f, -h * 0.22f}, {0.168f, -h * 0.8f}, {0.166f, -h}, {0.134f, -h}}, 0, 40);
		swatch(out.race, new float[][] {{0.134f, -h}, {0.134f, h}}, 0, 40);
		swatch(out.race, new float[][] {{0.052f, h}, {0.082f, h}, {0.082f, -h}, {0.052f, -h}}, 0, 32);
		for (int i = 0; i < 10; i++) {
			double a = Math.PI * 2 * i / 10;
			sphere(out.balls, (float) Math.cos(a) * 0.108f, (float) Math.sin(a) * 0.108f, 0, 0.0245f, metal);
		}
		// 축: 육각이 아닌 나사산. 가는 고리가 촘촘하다
		float[][] screw = new float[42][];
		for (int i = 0; i < screw.length; i++) {
			float z = 0.36f - 0.72f * i / (screw.length - 1);
			screw[i] = new float[] {Math.abs(z) < 0.10f ? 0.046f : i % 2 == 0 ? 0.046f : 0.038f, z};
		}
		swatch(out.axle, new float[][] {{0f, 0.36f}, {0.040f, 0.36f}}, 0, 16);
		swatch(out.axle, screw, 0, 16);
		swatch(out.axle, new float[][] {{0.040f, -0.36f}, {0f, -0.36f}}, 0, 16);
		// 패드: 벽의 홈에 끼는 납작한 고리 (+z 반쪽 기준, 틈을 향해 -z 를 본다)
		swatch(out.pad, new float[][] {{0.416f, 0.100f}, {0.416f, 0.074f}, {0.408f, 0.066f}, {0.316f, 0.066f}, {0.308f, 0.074f}, {0.308f, 0.100f}, {0.416f, 0.100f}}, 1, 48);
		out.race.trim();
		out.balls.trim();
		out.axle.trim();
		out.pad.trim();
		return out;
	}

	/** 띠의 한 칸(재질)으로 칠한 회전체. */
	private static void swatch(Mesh out, float[][] p, int material, int steps) {
		for (int k = 0; k + 1 < p.length; k++) {
			float[] na = normal(p, k, k), nb = normal(p, k, k + 1);
			for (int i = 0; i < steps; i++) {
				double t0 = Math.PI * 2 * i / steps, t1 = Math.PI * 2 * (i + 1) / steps;
				strip(out, p[k], na, t0, material);
				strip(out, p[k + 1], nb, t0, material);
				strip(out, p[k + 1], nb, t1, material);
				strip(out, p[k], na, t1, material);
			}
		}
	}

	private static void strip(Mesh out, float[] p, float[] n, double t, int material) {
		float c = (float) Math.cos(t), s = (float) Math.sin(t);
		out.vertex(c * p[0], s * p[0], p[1], c * n[0], s * n[0], n[1], (material * 128f + 64 + 54 * c) / ATLAS_W, (STRIP + 64 + 54 * s) / ATLAS_H, 1, 1, 1);
	}

	private static void sphere(Mesh out, float x, float y, float z, float r, int material) {
		int rows = 6, steps = 10;
		for (int j = 0; j < rows; j++) {
			for (int i = 0; i < steps; i++) {
				ball(out, x, y, z, r, material, j, i, rows, steps);
				ball(out, x, y, z, r, material, j + 1, i, rows, steps);
				ball(out, x, y, z, r, material, j + 1, i + 1, rows, steps);
				ball(out, x, y, z, r, material, j, i + 1, rows, steps);
			}
		}
	}

	private static void ball(Mesh out, float x, float y, float z, float r, int material, int j, int i, int rows, int steps) {
		double a = Math.PI * j / rows, t = Math.PI * 2 * i / steps;
		float nx = (float) (Math.sin(a) * Math.cos(t)), ny = (float) (Math.sin(a) * Math.sin(t)), nz = (float) Math.cos(a);
		out.vertex(x + nx * r, y + ny * r, z + nz * r, nx, ny, nz, (material * 128f + 64 + 50 * nx) / ATLAS_W, (STRIP + 64 + 50 * ny) / ATLAS_H, 1, 1, 1);
	}

	/** 줄 그림이 있는 자리: u0, v0, u1, v1. 색 0~3 = 흰, 빨강, 노랑, 민트. */
	static float[] string(int color) {
		float u = 512f + (color / 2) * 128f, v = STRIP + (color % 2) * 64f;
		return new float[] {(u + 1) / ATLAS_W, (v + 1) / ATLAS_H, (u + 127) / ATLAS_W, (v + 63) / ATLAS_H};
	}
}
