package com.trick_chip.client.render;

import com.magdrive_twist.client.render.Mesh;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 카지노 칩. 선반으로 깎듯 단면을 한 바퀴 돌려 만든다: 오목한 가운데 판, 솟은 금속 고리, 바깥 띠, 둥글린 모서리.
 * 여덟 개의 금속 조각과 고리는 몸통 위로 살짝 솟은 따로 된 모델이라 빛을 다르게 받는다.
 * 반지름 = 1, 두께 방향 = z, +z 가 앞면이다.
 */
public final class ChipMesh {
	public static final float HALF = 0.115f;
	private static final int SKINS = 6;
	/** 그림판: 앞면 6개가 3 × 2 로 있고 아래에 옆면 띠 여섯 줄이 있다. */
	private static final float TEX_H = 1120f;
	private static final float INSERT = (float) Math.toRadians(9.6);
	private static final ChipMesh[][] CACHE = new ChipMesh[2][SKINS];

	public final Mesh body = new Mesh(), metal = new Mesh();
	private final int skin;

	public static ChipMesh of(int skin, boolean fine) {
		int s = Math.max(0, Math.min(SKINS - 1, skin));
		ChipMesh mesh = CACHE[fine ? 0 : 1][s];
		if (mesh == null) {
			mesh = CACHE[fine ? 0 : 1][s] = new ChipMesh(s, fine ? 0 : 1);
			float[] error = {0, 0.012f, 0.022f, 0.06f};
			for (int level = fine ? 1 : 2; level < 4; level++) {
				ChipMesh light = new ChipMesh(s, level);
				mesh.body.lighter(light.body, error[level]);
				mesh.metal.lighter(light.metal, error[level]);
			}
		}
		return mesh;
	}

	/** @param level 0 = 손에 들고 보는 칩, 1 = 보통, 2 와 3 = 멀리 있는 칩 */
	private ChipMesh(int skin, int level) {
		this.skin = skin;
		boolean fine = level == 0;
		int steps = new int[] {72, 24, 14, 8}[level];
		// 단면: 반지름, 높이, 법선(반지름 쪽), 법선(z 쪽)
		float h = HALF;
		float[][] profile = fine
				? new float[][] {{0f, h - 0.030f, 0, 1}, {0.545f, h - 0.030f, 0, 1}, {0.56f, h - 0.012f, -0.7f, 0.7f}, {0.615f, h - 0.012f, 0, 1}, {0.66f, h, 0, 1}, {0.915f, h, 0, 1}, {0.960f, h - 0.010f, 0.38f, 0.92f}, {0.988f, h - 0.034f, 0.80f, 0.60f}, {1f, h - 0.068f, 1, 0}}
				: level == 1 ? new float[][] {{0f, h - 0.02f, 0, 1}, {0.60f, h - 0.01f, 0, 1}, {0.93f, h, 0, 1}, {1f, h - 0.06f, 0.9f, 0.45f}} : level == 2 ? new float[][] {{0f, h - 0.01f, 0, 1}, {0.94f, h, 0.2f, 1}, {1f, h - 0.06f, 0.9f, 0.45f}} : new float[][] {{0f, h - 0.01f, 0, 1}, {1f, h - 0.068f, 0.5f, 0.9f}};
		for (int side = 1; side >= -1; side -= 2) {
			for (int p = 0; p + 1 < profile.length; p++) {
				lathe(body, profile[p], profile[p + 1], side, 0, (float) (Math.PI * 2), steps);
			}
			// 솟은 고리
			float[][] ring = {{0.552f, h - 0.026f, -1, 0.1f}, {0.560f, h + 0.010f, -0.6f, 0.8f}, {0.582f, h + 0.017f, 0, 1}, {0.604f, h + 0.010f, 0.6f, 0.8f}, {0.612f, h - 0.012f, 1, 0.1f}};
			for (int p = 0; level < 2 && p + 1 < ring.length; p += fine ? 1 : 2) {
				lathe(metal, ring[p], ring[Math.min(ring.length - 1, p + (fine ? 1 : 2))], side, 0, (float) (Math.PI * 2), steps);
			}
			// 여덟 조각: 앞면에서 옆면까지 감싼다
			float up = 0.011f;
			float[][] insert = {{0.700f, h + up, 0, 1}, {0.915f, h + up, 0, 1}, {0.968f, h + up - 0.012f, 0.40f, 0.91f}, {0.998f, h + up - 0.040f, 0.82f, 0.56f}, {1.010f, h - 0.068f, 1, 0}};
			if (level == 2) {
				insert = new float[][] {insert[0], insert[2], insert[4]};
			}
			for (int k = 0; level < 3 && k < 8; k++) {
				float a = (float) (Math.PI / 4 * k);
				for (int p = 0; p + 1 < insert.length; p++) {
					lathe(metal, insert[p], insert[p + 1], side, a - INSERT, a + INSERT, fine ? 4 : 1);
				}
				if (fine) {
					cap(a, side, h, up);
				}
			}
		}
		float z = h - 0.068f;
		rim(body, 1f, z, 0, (float) (Math.PI * 2), steps * (fine ? 2 : 1), fine);
		for (int k = 0; level < 3 && k < 8; k++) {
			float a = (float) (Math.PI / 4 * k);
			rim(metal, 1.010f, z, a - INSERT, a + INSERT, fine ? 4 : 1, false);
		}
		body.trim();
		metal.trim();
	}

	private void face(Mesh out, float x, float y, float z, float nx, float ny, float nz, float shade) {
		// 뒷면은 좌우를 뒤집어 읽어서 뒤에서 봐도 바로 보인다
		float u = (skin % 3 + 0.5f + x * (nzSide > 0 ? 1 : -1) * 0.4902f) / 3f, v = (512f * (skin / 3 + 0.5f - y * 0.4902f)) / TEX_H;
		out.vertex(x, y, z, nx, ny, nz, u, v, shade, shade, shade);
	}

	private int nzSide = 1;

	private void lathe(Mesh out, float[] a, float[] b, int side, float from, float to, int steps) {
		nzSide = side;
		for (int i = 0; i < steps; i++) {
			float t0 = from + (to - from) * i / steps, t1 = from + (to - from) * (i + 1) / steps;
			float shade = a[0] < 0.55f && b[0] > 0.55f ? 0.82f : 1f;
			if (side > 0) {
				point(out, a, side, t0, shade);
				point(out, b, side, t0, shade);
				point(out, b, side, t1, shade);
				point(out, a, side, t1, shade);
			} else {
				point(out, a, side, t1, shade);
				point(out, b, side, t1, shade);
				point(out, b, side, t0, shade);
				point(out, a, side, t0, shade);
			}
		}
	}

	private void point(Mesh out, float[] p, int side, float t, float shade) {
		float c = (float) Math.cos(t), s = (float) Math.sin(t), l = 1f / (float) Math.hypot(p[2], p[3]);
		face(out, c * p[0], s * p[0], p[1] * side, c * p[2] * l, s * p[2] * l, p[3] * side * l, shade);
	}

	/** 금속 조각이 몸통에서 솟은 옆면. */
	private void cap(float a, int side, float h, float up) {
		nzSide = side;
		for (int e = -1; e <= 1; e += 2) {
			float t = a + INSERT * e, c = (float) Math.cos(t), s = (float) Math.sin(t), nx = -s * e, ny = c * e;
			float[][] q = {{0.70f, h - 0.004f}, {0.96f, h - 0.012f}, {0.96f, h + up - 0.010f}, {0.70f, h + up}};
			boolean flip = e * side > 0;
			for (int i = 0; i < 4; i++) {
				float[] p = q[flip ? 3 - i : i];
				face(metal, c * p[0], s * p[0], p[1] * side, nx, ny, 0, 0.8f);
			}
		}
	}

	private void rim(Mesh out, float r, float z, float from, float to, int steps, boolean knurl) {
		float v0 = (1024f + skin * 16 + 1) / TEX_H, v1 = (1024f + skin * 16 + 15) / TEX_H;
		for (int i = 0; i < steps; i++) {
			float t0 = from + (to - from) * i / steps, t1 = from + (to - from) * (i + 1) / steps, tm = (t0 + t1) / 2;
			float r0 = knurl && i % 2 == 0 ? r - 0.006f : r, r1 = knurl && i % 2 == 1 ? r - 0.006f : r;
			float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
			float u0 = t0 / (float) (Math.PI * 2), u1 = t1 / (float) (Math.PI * 2);
			if (u0 < 0) {
				u0 += 1;
				u1 += 1;
			}
			float n0 = knurl ? tm : t0, n1 = knurl ? tm : t1;
			out.vertex(c0 * r0, s0 * r0, -z, (float) Math.cos(n0), (float) Math.sin(n0), 0, u0, v1, 1, 1, 1);
			out.vertex(c1 * r1, s1 * r1, -z, (float) Math.cos(n1), (float) Math.sin(n1), 0, u1, v1, 1, 1, 1);
			out.vertex(c1 * r1, s1 * r1, z, (float) Math.cos(n1), (float) Math.sin(n1), 0, u1, v0, 1, 1, 1);
			out.vertex(c0 * r0, s0 * r0, z, (float) Math.cos(n0), (float) Math.sin(n0), 0, u0, v0, 1, 1, 1);
		}
	}

	/** 옆면 위의 한 점 (불꽃이 튀는 자리). */
	public static Vector3f rimPoint(Matrix4f m, float angle) {
		return m.transformPosition(new Vector3f((float) Math.cos(angle), (float) Math.sin(angle), 0));
	}
}
