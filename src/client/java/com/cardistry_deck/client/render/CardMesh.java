package com.cardistry_deck.client.render;

import com.magdrive_twist.client.render.Mesh;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 휘는 카드 한 장과 카드 묶음. 단위는 인치이고 실제 포커 카드 크기(2.5 × 3.5)다.
 * 카드 좌표: x 오른쪽, y 위(긴 쪽), +z 가 뒷면(그림 무늬) 쪽이다.
 */
public final class CardMesh {
	public static final float W = 1.25f, H = 1.75f, THICK = 0.0150f;
	private static final float R = 0.17f;
	/** 뒷면 그림 아래에 붙은 옆면 띠의 비율. */
	private static final float BACK_H = 582f / 630f;
	/** 뒷면 그림에 나란히 놓인 디자인 수. */
	private static final float SKINS = 6f;
	/** 둥근 모서리의 줄: 끝에서 안쪽으로 들어온 거리와 그 자리의 반너비 손해. */
	private static final float[][] CORNER = {{0f, R * 0.90f}, {R * 0.12f, R * 0.52f}, {R * 0.42f, R * 0.16f}, {R, 0f}};
	private static final float[][] CORNER_LOW = {{0f, R * 0.75f}, {R * 0.75f, 0f}};

	public final Mesh faces = new Mesh(), backs = new Mesh();
	private final Matrix4f at = new Matrix4f();
	private final Vector3f p = new Vector3f(), n = new Vector3f();
	private float scale;
	/** 원점(카메라)에서 이만큼 안에 있는 카드는 작아지다 사라진다. 월드 효과가 1인칭 시야를 가리지 않게 한다. 0 = 끔. */
	public float clear;

	public void reset() {
		faces.vertices = 0;
		backs.vertices = 0;
	}

	/** 행렬이 균일 배율이라고 보고 법선 길이만 맞춘다. */
	private boolean frame(Matrix4f m) {
		at.set(m);
		if (clear > 0f) {
			float size = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
			// 큰 카드일수록 멀리서부터 비킨다
			float from = clear + size * 3f, d = (float) Math.sqrt(m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32());
			if (d <= from) {
				return false;
			}
			at.scale(Math.min(1f, (d - from) / 0.7f));
			m = at;
		}
		scale = 1f / (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
		return true;
	}

	private static float[][] rows(boolean fine, float bend) {
		float[][] corner = fine ? CORNER : CORNER_LOW;
		int middle = Math.abs(bend) < 0.02f ? 0 : fine ? 5 : 2;
		float[][] rows = new float[corner.length * 2 + middle][];
		float inset = corner[corner.length - 1][0];
		int k = 0;
		for (float[] c : corner) {
			rows[k++] = new float[] {-H + c[0], W - c[1]};
		}
		for (int i = 1; i <= middle; i++) {
			rows[k++] = new float[] {-(H - inset) + 2 * (H - inset) * i / (middle + 1), W};
		}
		for (int i = corner.length - 1; i >= 0; i--) {
			rows[k++] = new float[] {H - corner[i][0], W - corner[i][1]};
		}
		return rows;
	}

	/** 길이 방향으로 bend(1/인치) 만큼 원통처럼 휜 점. bend > 0 이면 양 끝이 뒷면 쪽으로 말린다. */
	private void put(Mesh out, float x, float y, float z, float nx, float ny, float nz, float bend, float shear, float u, float v, float r, float g, float b) {
		x += shear * z;
		float py = y, pz = z, my = ny, mz = nz;
		if (Math.abs(bend) >= 0.02f) {
			float a = bend * y, s = (float) Math.sin(a), c = (float) Math.cos(a);
			py = s / bend - s * z;
			pz = (1 - c) / bend + c * z;
			my = ny * c - nz * s;
			mz = ny * s + nz * c;
		}
		at.transformPosition(p.set(x, py, pz));
		at.transformDirection(n.set(nx, my, mz)).mul(scale);
		out.vertex(p.x, p.y, p.z, n.x, n.y, n.z, u, v, r, g, b);
	}

	private void sheet(boolean back, int id, float z, float bend, float shear, boolean fine, float shade) {
		Mesh out = back ? backs : faces;
		float[][] rows = rows(fine, bend);
		for (int i = 0; i + 1 < rows.length; i++) {
			float y0 = rows[i][0], w0 = rows[i][1], y1 = rows[i + 1][0], w1 = rows[i + 1][1];
			if (back) {
				corner(out, true, id, -w0, y0, z, bend, shear, shade);
				corner(out, true, id, w0, y0, z, bend, shear, shade);
				corner(out, true, id, w1, y1, z, bend, shear, shade);
				corner(out, true, id, -w1, y1, z, bend, shear, shade);
			} else {
				corner(out, false, id, w0, y0, z, bend, shear, shade);
				corner(out, false, id, -w0, y0, z, bend, shear, shade);
				corner(out, false, id, -w1, y1, z, bend, shear, shade);
				corner(out, false, id, w1, y1, z, bend, shear, shade);
			}
		}
	}

	private void corner(Mesh out, boolean back, int id, float x, float y, float z, float bend, float shear, float shade) {
		float tx = x / (2 * W) * 0.985f, ty = y / (2 * H) * 0.99f;
		float u = back ? (id + 0.5f + tx) / SKINS : (id % 13 + 0.5f - tx) / 13f, v = back ? (0.5f - ty) * BACK_H : (id / 13 + 0.5f - ty) / 4f;
		put(out, x, y, z, 0, 0, back ? 1 : -1, bend, shear, u, v, shade, shade, shade);
	}

	/** 카드 한 장. id = 0~51 (무늬 × 13 + 숫자). */
	public void card(Matrix4f m, int id, int skin, float bend, boolean fine, float shade) {
		if (!frame(m)) {
			return;
		}
		sheet(false, Math.floorMod(id, 52), 0f, bend, 0f, fine, shade);
		sheet(true, skin, 0f, bend, 0f, fine, shade);
	}

	/**
	 * 가지런한 카드 묶음. 가운데가 z = 0 이고, 옆면에는 카드 결이 보이는 도금이 입혀진다.
	 *
	 * @param shear 비스듬히 밀린 정도. 손에 쥔 덱은 딱 직육면체가 아니다
	 */
	public void packet(Matrix4f m, int count, int bottom, int skin, float bend, float shear, boolean fine) {
		if (count <= 0) {
			return;
		}
		if (!frame(m)) {
			return;
		}
		float half = count * THICK / 2;
		sheet(true, skin, half, bend, shear, fine, 1f);
		sheet(false, Math.floorMod(bottom, 52), -half, bend, shear, fine, 1f);
		// 옆면: 윤곽을 한 바퀴 돈다
		float[][] rows = rows(fine, bend);
		int c = rows.length, total = c * 2;
		float[] x = new float[total], y = new float[total], len = new float[total + 1];
		for (int i = 0; i < c; i++) {
			x[i] = rows[i][1];
			y[i] = rows[i][0];
			x[total - 1 - i] = -rows[i][1];
			y[total - 1 - i] = rows[i][0];
		}
		for (int i = 0; i < total; i++) {
			int j = (i + 1) % total;
			len[i + 1] = len[i] + (float) Math.hypot(x[j] - x[i], y[j] - y[i]);
		}
		float v0 = BACK_H + 0.003f, v1 = BACK_H + (1 - BACK_H) * Math.min(1f, count / 40f) - 0.003f;
		for (int i = 0; i < total; i++) {
			int j = (i + 1) % total;
			float ex = x[j] - x[i], ey = y[j] - y[i], l = Math.max(1e-4f, (float) Math.hypot(ex, ey));
			float nx = ey / l, ny = -ex / l;
			// 둥근 모서리는 이웃 면과 법선을 나눠 가진다
			float[] a = smooth(x, y, i, nx, ny, total), b = smooth(x, y, j, nx, ny, total);
			float ua = (skin + 0.02f + 0.96f * Math.abs(1 - 2 * len[i] / len[total])) / SKINS, ub = (skin + 0.02f + 0.96f * Math.abs(1 - 2 * len[i + 1] / len[total])) / SKINS;
			put(backs, x[i], y[i], -half, a[0], a[1], 0, bend, shear, ua, v1, 1, 1, 1);
			put(backs, x[j], y[j], -half, b[0], b[1], 0, bend, shear, ub, v1, 1, 1, 1);
			put(backs, x[j], y[j], half, b[0], b[1], 0, bend, shear, ub, v0, 1, 1, 1);
			put(backs, x[i], y[i], half, a[0], a[1], 0, bend, shear, ua, v0, 1, 1, 1);
		}
	}

	private static float[] smooth(float[] x, float[] y, int i, float nx, float ny, int total) {
		int a = Math.floorMod(i - 1, total), b = (i + 1) % total;
		float ax = y[i] - y[a], ay = x[a] - x[i], bx = y[b] - y[i], by = x[i] - x[b];
		float la = (float) Math.hypot(ax, ay), lb = (float) Math.hypot(bx, by);
		if (la > 0.25f && lb > 0.25f || la < 1e-4f || lb < 1e-4f) {
			return new float[] {nx, ny};
		}
		float sx = ax / la + bx / lb, sy = ay / la + by / lb, l = Math.max(1e-4f, (float) Math.hypot(sx, sy));
		return new float[] {sx / l, sy / l};
	}
}
