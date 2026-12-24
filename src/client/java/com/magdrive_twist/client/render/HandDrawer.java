package com.magdrive_twist.client.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 플레이어 스킨으로 만든 1인칭 팔과 손가락. 좌표는 큐브 기준(조각 한 칸 = 1)이고 화면 방향과 큐브 방향이 섞이지 않게 팔꿈치는 따로 받는다. */
public final class HandDrawer {
	/** 스킨 1픽셀의 크기. */
	private static final float PX = 0.40f;
	private static final int SIDES = 8;
	private final Mesh mesh = new Mesh();
	/** 살 위에 덧입히는 장갑과 손목 밴드. */
	private final Mesh glove = new Mesh(), band = new Mesh();

	/**
	 * @param base  큐브 좌표계 (단위 = 조각 한 칸)
	 * @param hand  0 = 오른손, 1 = 왼손
	 * @param elbow 큐브 좌표계로 바꾼 팔꿈치 쪽 끝. 화면 밖에 있다
	 * @param out   손이 큐브에서 떨어진 정도 0~1
	 * @param palm  0 = 옆을 잡음, 1 = 위로 들어 올림, 2 = 손바닥으로 윗면을 내려침
	 */
	public void draw(Painter painter, Matrix4f base, Fingers fingers, int hand, Vector3f elbow, float out, float palm, boolean slim) {
		float side = hand == 0 ? 1f : -1f;
		Matrix4f grip = new Matrix4f();
		if (palm > 0f) {
			float up = Math.min(1f, palm), down = Math.max(0f, palm - 1f);
			grip.translate(side * (0.9f * up - 1.9f * down), 4.4f * up - 3.3f * down, 0.7f * up - 0.4f * down).rotateZ(side * (float) Math.toRadians(70f * up)).rotateX((float) Math.toRadians(-10f * up));
		}
		grip.translate(side * out * 5.5f, -out * 3.4f, out * 1.4f);
		grip.rotateX((float) Math.toRadians(fingers.wrist[hand] * 0.92f));

		Vector3f end = grip.transformPosition(new Vector3f(side * 2.62f, -0.55f, 0.30f));
		Vector3f away = new Vector3f(elbow).sub(end).normalize();
		// 손등이 바깥을 보게 팔 상자의 좌우축을 잡는다
		Vector3f across = grip.transformDirection(new Vector3f(side, 0.18f, 0.12f));
		across.sub(new Vector3f(away).mul(across.dot(away))).normalize();
		Vector3f thumbSide = new Vector3f(away).cross(across).mul(-side).normalize();
		if (thumbSide.y < 0) {
			thumbSide.negate();
		}

		begin();
		float width = (slim ? 3f : 4f) * PX;
		forearm(end, away, across, thumbSide, width, hand, slim, false);
		forearm(end, away, across, thumbSide, width, hand, slim, true);

		// 손가락 뿌리: 팔 끝의 앞 모서리를 따라 늘어선다
		for (int i = 0; i < 5; i++) {
			Vector3f tip = grip.transformPosition(new Vector3f(fingers.tips[hand][i]));
			Vector3f root, pole;
			float l1, l2, r;
			if (i == Fingers.THUMB) {
				root = new Vector3f(end).fma(-0.42f, across).fma(0.55f, thumbSide).fma(0.55f, away);
				pole = grip.transformDirection(new Vector3f(side * 0.4f, 0.55f, 0.8f));
				l1 = 1.12f;
				l2 = 0.98f;
				r = 0.255f;
			} else {
				root = new Vector3f(end).fma(-0.10f, across).fma((0.60f - i * 0.40f) * width / (4 * PX) * 1.12f, thumbSide).fma(-0.05f, away);
				pole = grip.transformDirection(new Vector3f(side * 1f, 0.12f, -0.75f));
				l1 = i == Fingers.PINKY ? 1.02f : 1.28f;
				l2 = i == Fingers.PINKY ? 0.88f : 1.10f;
				r = i == Fingers.PINKY ? 0.195f : 0.225f;
			}
			finger(root, tip, pole, l1, l2, r, i, hand, slim);
		}
		end(painter, base);
	}

	/** 다른 무기(카드 덱)의 손도 같은 팔과 손가락으로 그린다. begin → forearm, finger → end 순서로 부른다. */
	public void begin() {
		mesh.vertices = glove.vertices = band.vertices = 0;
	}

	public void end(Painter painter, Matrix4f base) {
		painter.draw(mesh, base, Painter.Texture.SKIN, 0xFFFFFF, 0f);
		painter.draw(glove, base, Painter.Texture.GLOVE, 0xFFFFFF, 0f);
		painter.draw(band, base, Painter.Texture.BAND, 0xFFFFFF, 0f);
	}

	/** 손목을 두르는 둥근 천. ring = {팔 방향 거리, 두께, 무늬 세로 좌표} */
	private static void wrap(Mesh out, Vector3f end, Vector3f away, Vector3f across, Vector3f up, float w, float d, float[]... rings) {
		int n = 28;
		for (int j = 0; j + 1 < rings.length; j++) {
			for (int i = 0; i < n; i++) {
				for (int[] k : new int[][] {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}}) {
					float[] r = rings[k[1]], before = rings[Math.max(0, k[1] - 1)], after = rings[Math.min(rings.length - 1, k[1] + 1)];
					double t = Math.PI * 2 * k[0] / n, p = 5;
					float c = (float) Math.cos(t), s = (float) Math.sin(t), f = (float) Math.pow(Math.pow(Math.abs(c), p) + Math.pow(Math.abs(s), p), -1 / p);
					Vector3f normal = new Vector3f().fma((float) (Math.signum(c) * Math.pow(Math.abs(c), 1.6)), across).fma((float) (Math.signum(s) * Math.pow(Math.abs(s), 1.6)), up).normalize();
					normal.fma((before[1] - after[1]) / Math.max(0.05f, after[0] - before[0]), away).normalize();
					Vector3f q = new Vector3f(end).fma(r[0], away).fma(c * f * (w + r[1]), across).fma(s * f * (d + r[1]), up);
					float u = 2f * k[0] / n % 1f;
					out.vertex(q.x, q.y, q.z, normal.x, normal.y, normal.z, 0.04f + 0.92f * (k[0] % n == 0 && k[0] > 0 || u == 0 && i == n / 2 - 1 && k[0] == n / 2 ? 1f : u), r[2], 1f, 1f, 1f);
				}
			}
		}
	}

	public void forearm(Vector3f end, Vector3f away, Vector3f across, Vector3f up, float width, int hand, boolean slim, boolean sleeve) {
		float w = width / 2 + (sleeve ? 0.09f : 0f), d = 2 * PX + (sleeve ? 0.09f : 0f), front = sleeve ? -0.09f : 0f;
		if (sleeve) {
			// 장갑의 손바닥부터 손목 단까지, 그 위에 손목 밴드
			wrap(glove, end, away, across, up, width / 2, 2 * PX, new float[] {-0.17f, -2 * PX, 0.5f}, new float[] {-0.17f, -0.16f, 0.45f}, new float[] {-0.11f, 0.06f, 0.42f}, new float[] {0.05f, 0.13f, 0.36f}, new float[] {4.2f * PX, 0.13f, 0.12f}, new float[] {4.9f * PX, 0.17f, 0.07f}, new float[] {5.4f * PX, 0.24f, 0.04f}, new float[] {5.6f * PX, 0.20f, 0.03f}, new float[] {5.6f * PX, 0.05f, 0.03f});
			wrap(band, end, away, across, up, width / 2, 2 * PX, new float[] {6.0f * PX, 0.05f, 0.95f}, new float[] {6.0f * PX, 0.19f, 0.95f}, new float[] {6.15f * PX, 0.26f, 0.90f}, new float[] {7.2f * PX, 0.28f, 0.50f}, new float[] {8.25f * PX, 0.26f, 0.10f}, new float[] {8.4f * PX, 0.19f, 0.05f}, new float[] {8.4f * PX, 0.05f, 0.05f});
		}
		int px = slim ? 3 : 4, u0 = hand == 0 ? 40 : sleeve ? 48 : 32, v0 = hand == 0 ? (sleeve ? 32 : 16) : 48;
		// 몸쪽으로 두 번째 토막을 거꾸로 이어 화면 끝까지 닿게 한다
		for (int part = 0; part < 2; part++) {
			float from = part == 0 ? front : 12 * PX, to = part == 0 ? 12 * PX : 24 * PX;
			float va = v0 + (part == 0 ? 16 : 4), vb = v0 + (part == 0 ? 4 : 12);
			Vector3f[] ring = {corner(end, across, up, w, d), corner(end, across, up, -w, d), corner(end, across, up, -w, -d), corner(end, across, up, w, -d)};
			// 스킨 상자의 옆면 네 장: 오른쪽 4, 앞 px, 왼쪽 4, 뒤 px
			float[] us = {u0 + 4, u0 + 4 + px, u0 + 8 + px, u0 + 8 + 2 * px};
			float[] ends = {us[1], us[2], us[3], u0 + 4};
			Vector3f[] normals = {new Vector3f(up), new Vector3f(across).negate(), new Vector3f(up).negate(), new Vector3f(across)};
			for (int i = 0; i < 4; i++) {
				float ua = i == 3 ? u0 : us[i], ub = i == 3 ? u0 + 4 : ends[i];
				Vector3f a = ring[i], b = ring[(i + 1) % 4];
				quad(at(a, away, from), at(a, away, to), at(b, away, to), at(b, away, from), normals[i], ua, va, ub, vb);
			}
			if (part == 0) {
				quad(at(ring[0], away, from), at(ring[1], away, from), at(ring[2], away, from), at(ring[3], away, from), new Vector3f(away).negate(), u0 + 4 + px, v0, u0 + 4 + 2 * px, v0 + 4);
			}
		}
	}

	private static Vector3f corner(Vector3f c, Vector3f a, Vector3f b, float x, float y) {
		return new Vector3f(c).fma(x, a).fma(y, b);
	}

	private static Vector3f at(Vector3f p, Vector3f dir, float t) {
		return new Vector3f(p).fma(t, dir);
	}

	private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f n, float u0, float v0, float u1, float v1) {
		// 바깥에서 볼 때 반시계가 되게 감는 방향을 맞춘다
		Vector3f face = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
		if (face.dot(n) >= 0) {
			put(a, n, u0, v0);
			put(b, n, u0, v1);
			put(c, n, u1, v1);
			put(d, n, u1, v0);
		} else {
			put(d, n, u1, v0);
			put(c, n, u1, v1);
			put(b, n, u0, v1);
			put(a, n, u0, v0);
		}
	}

	private void put(Vector3f p, Vector3f n, float u, float v) {
		mesh.vertex(p.x, p.y, p.z, n.x, n.y, n.z, u / 64f, v / 64f, 1f, 1f, 1f);
	}

	/** 두 마디 손가락. 뿌리와 끝이 정해지면 가운데 관절을 pole 쪽으로 굽힌다. */
	public void finger(Vector3f root, Vector3f tip, Vector3f pole, float l1, float l2, float r, int index, int hand, boolean slim) {
		Vector3f line = new Vector3f(tip).sub(root);
		float dist = Math.max(0.2f, line.length());
		line.div(dist);
		float reach = Math.min(dist, (l1 + l2) * 0.995f);
		float stretch = dist / reach;
		float along = (l1 * l1 - l2 * l2 + reach * reach) / (2 * reach);
		float bend = (float) Math.sqrt(Math.max(0f, l1 * l1 - along * along));
		Vector3f out = new Vector3f(pole).fma(-pole.dot(line), line);
		if (out.lengthSquared() < 1.0e-4f) {
			out.set(line.y, line.z, line.x);
		}
		out.normalize();
		Vector3f joint = new Vector3f(root).fma(along * stretch, line).fma(bend, out);
		float u = (hand == 0 ? 44 : 36) + Math.min(index, slim ? 2 : 3) + 0.5f, v = (hand == 0 ? 16 : 48) + 14.1f;
		if (index == Fingers.THUMB) {
			u = (hand == 0 ? 44 : 36) + 1.5f;
			v += 0.6f;
		}
		segment(root, joint, r * 1.12f, r * 1.02f, u, v - 1.5f, v, true);
		segment(joint, tip, r * 1.02f, r * 0.86f, u, v, v + 1.0f, true);
	}

	private void segment(Vector3f a, Vector3f b, float ra, float rb, float u, float va, float vb, boolean cap) {
		Vector3f d = new Vector3f(b).sub(a).normalize();
		Vector3f x = Math.abs(d.y) < 0.9f ? new Vector3f(0, 1, 0).cross(d).normalize() : new Vector3f(1, 0, 0).cross(d).normalize();
		Vector3f y = new Vector3f(d).cross(x);
		int rings = cap ? 4 : 2;
		cover(a, b, d, x, y, ra, rb, cap);
		for (int k = 0; k < rings; k++) {
			float[] r0 = profile(k, rings, ra, rb, cap), r1 = profile(k + 1, rings, ra, rb, cap);
			for (int i = 0; i < SIDES; i++) {
				double t0 = Math.PI * 2 * i / SIDES, t1 = Math.PI * 2 * (i + 1) / SIDES;
				Vector3f n0 = new Vector3f(x).mul((float) Math.cos(t0)).fma((float) Math.sin(t0), y), n1 = new Vector3f(x).mul((float) Math.cos(t1)).fma((float) Math.sin(t1), y);
				float shade0 = va + (vb - va) * r0[2], shade1 = va + (vb - va) * r1[2];
				float du = 0.42f * (float) Math.cos(t0), dv = 0.42f * (float) Math.cos(t1);
				ringVertex(a, b, d, n0, r0, u + du, shade0);
				ringVertex(a, b, d, n1, r0, u + dv, shade0);
				ringVertex(a, b, d, n1, r1, u + dv, shade1);
				ringVertex(a, b, d, n0, r1, u + du, shade1);
			}
		}
	}

	/** 손가락을 감싸는 장갑 가죽. 살보다 조금 두껍다. */
	private void cover(Vector3f a, Vector3f b, Vector3f d, Vector3f x, Vector3f y, float ra, float rb, boolean cap) {
		float thick = 0.034f;
		int rings = cap ? 4 : 2;
		for (int k = 0; k < rings; k++) {
			float[] r0 = profile(k, rings, ra + thick, rb + thick, cap), r1 = profile(k + 1, rings, ra + thick, rb + thick, cap);
			for (int i = 0; i < SIDES; i++) {
				for (int[] c : new int[][] {{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
					double t = Math.PI * 2 * (i + c[0]) / SIDES;
					float[] r = c[1] == 0 ? r0 : r1;
					Vector3f n = new Vector3f(x).mul((float) Math.cos(t)).fma((float) Math.sin(t), y), p = new Vector3f(a).lerp(b, r[2]).fma(r[3], d).fma(r[0], n);
					n.fma(r[1] * 1.6f, d).normalize();
					glove.vertex(p.x, p.y, p.z, n.x, n.y, n.z, 0.1f + 0.35f * (float) Math.abs(Math.cos(t)), 0.88f - 0.10f * r[2], 1f, 1f, 1f);
				}
			}
		}
	}

	/** 반지름, 끝으로 갈수록 눕는 법선, 길이 비율. 마지막 두 고리가 둥근 손끝이다. */
	private static float[] profile(int k, int rings, float ra, float rb, boolean cap) {
		if (!cap) {
			float t = k / (float) rings;
			return new float[] {ra + (rb - ra) * t + 0.02f * (float) Math.sin(t * Math.PI), 0f, t, 0f};
		}
		return switch (k) {
			case 0 -> new float[] {ra, 0f, 0f, 0f};
			case 1 -> new float[] {ra + (rb - ra) * 0.5f, 0f, 0.5f, 0f};
			case 2 -> new float[] {rb, 0.15f, 1f, -rb * 0.35f};
			case 3 -> new float[] {rb * 0.72f, 0.75f, 1f, rb * 0.30f};
			default -> new float[] {0f, 1.5f, 1f, rb * 0.55f};
		};
	}

	private void ringVertex(Vector3f a, Vector3f b, Vector3f d, Vector3f n, float[] r, float u, float v) {
		Vector3f p = new Vector3f(a).lerp(b, r[2]).fma(r[3], d).fma(r[0], n);
		Vector3f normal = new Vector3f(n).fma(r[1] * 1.6f, d).normalize();
		mesh.vertex(p.x, p.y, p.z, normal.x, normal.y, normal.z, u / 64f, v / 64f, 1f, 1f, 1f);
	}
}
