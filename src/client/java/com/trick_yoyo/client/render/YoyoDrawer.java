package com.trick_yoyo.client.render;

import com.magdrive_twist.client.render.Mesh;
import com.magdrive_twist.client.render.Painter;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 요요 하나와 줄을 그린다. 회전이 빨라지면 옆면의 무늬가 고리로 번지고 림이 스스로 빛난다. */
public final class YoyoDrawer {
	/** 마감마다: 몸통 광택 색·세기, 림 광택 색·세기, 줄 색 번호. */
	private static final int[] BODY_SHEEN = {0xF0F6FF, 0xC8D0E0, 0xBFD6FF, 0xFFFFFF}, RIM_SHEEN = {0xFFFFFF, 0xDDE4F0, 0xFFE2A0, 0xF4F8FF}, STRING = {0, 1, 2, 3};
	private static final float[] BODY = {0.42f, 0.16f, 0.36f, 0.40f}, RIM = {0.62f, 0.46f, 0.66f, 0.62f};
	private static final int HOLO = 3;
	private static final Mesh LINE = new Mesh();

	private YoyoDrawer() {
	}

	/** 이 요요의 상태. rpm 0~1 = 화면에서 느끼는 빠르기. */
	public static final class Look {
		public int finish, bearing;
		public float angle, rpm, glow, explode;
		public boolean fine = true;
	}

	public static void draw(Painter painter, Matrix4f m, Look look) {
		int f = Math.max(0, Math.min(YoyoMesh.FINISHES - 1, look.finish)), blur = look.rpm < 0.16f ? 0 : look.rpm < 0.46f ? 1 : 2;
		Painter.Texture texture = look.fine ? Painter.Texture.YOYO : Painter.Texture.YOYO_FAR;
		YoyoMesh mesh = YoyoMesh.of(f, blur, look.fine);
		YoyoMesh.Parts parts = YoyoMesh.parts(look.bearing);
		float e = look.explode;
		for (int side = 1; side >= -1; side -= 2) {
			Matrix4f half = new Matrix4f(m);
			if (side < 0) {
				half.rotateY((float) Math.PI);
			}
			// 나사를 풀듯 돌면서 벌어진다
			half.translate(0, 0, e * 0.95f).rotateZ((look.angle + e * 5f) * side);
			painter.draw(mesh.body, half, texture, 0xFFFFFF, look.glow * 0.5f);
			painter.draw(mesh.rim, half, texture, 0xFFFFFF, look.glow);
			painter.draw(mesh.body, half, Painter.Texture.GLOSS, BODY_SHEEN[f], BODY[f]);
			painter.draw(mesh.rim, half, Painter.Texture.GLOSS, RIM_SHEEN[f], RIM[f] * (1f + 0.5f * look.glow));
			if (f == HOLO) {
				painter.draw(mesh.body, half, Painter.Texture.HOLO, 0xFFFFFF, 0.30f + 0.3f * look.glow);
				painter.draw(mesh.rim, half, Painter.Texture.HOLO, 0xFFFFFF, 0.35f + 0.4f * look.glow);
			}
			if (look.fine) {
				Matrix4f pad = new Matrix4f(m);
				if (side < 0) {
					pad.rotateY((float) Math.PI);
				}
				painter.draw(parts.pad, pad.translate(0, 0, e * 0.46f), texture, look.bearing == 1 ? 0xE8F4FF : 0xFFFFFF, 0f);
			}
		}
		if (look.fine) {
			// 베어링은 줄을 따라 가만히 있고 알만 절반 빠르기로 돈다
			painter.draw(parts.axle, m, texture, 0xFFFFFF, 0f);
			painter.draw(parts.race, m, texture, look.bearing == 1 ? 0xCFE2F2 : 0xFFFFFF, 0f);
			painter.draw(parts.race, m, Painter.Texture.GLOSS, 0xFFFFFF, 0.5f);
			Matrix4f balls = new Matrix4f(m).rotateZ(look.angle * 0.4f);
			painter.draw(parts.balls, balls, texture, 0xFFFFFF, 0f);
			painter.draw(parts.balls, balls, Painter.Texture.GLOSS, 0xFFFFFF, 0.7f);
		}
	}

	/** 두 가닥 꼬인 줄. 점들을 매끈하게 잇는 가는 대롱이다. radius 가 음수면 점마다 (원점까지의 거리 × -radius) 라서 멀거나 가깝거나 화면에서 비슷한 굵기로 보인다. */
	public static void string(Painter painter, Matrix4f m, List<Vector3f> points, float radius, int finish, boolean fine, float glow) {
		if (points.size() < 2) {
			return;
		}
		LINE.vertices = 0;
		float[] uv = YoyoMesh.string(STRING[Math.max(0, Math.min(3, finish))]);
		int sides = 6;
		Vector3f up = null;
		Vector3f[] before = null;
		for (int i = 0; i < points.size(); i++) {
			Vector3f p = points.get(i), dir = new Vector3f(points.get(Math.min(points.size() - 1, i + 1))).sub(points.get(Math.max(0, i - 1)));
			if (dir.lengthSquared() < 1e-10f) {
				dir.set(0, 1, 0);
			}
			dir.normalize();
			if (up == null) {
				up = Math.abs(dir.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
			}
			// 앞 마디의 방향을 이어받아 꼬임이 갑자기 뒤집히지 않게 한다
			up.fma(-up.dot(dir), dir);
			if (up.lengthSquared() < 1e-8f) {
				up.set(dir.y, dir.z, dir.x).fma(-up.dot(dir), dir);
			}
			up.normalize();
			Vector3f side = new Vector3f(dir).cross(up);
			Vector3f[] ring = new Vector3f[sides];
			for (int k = 0; k < sides; k++) {
				double a = Math.PI * 2 * k / sides;
				ring[k] = new Vector3f(up).mul((float) Math.cos(a)).fma((float) Math.sin(a), side);
			}
			if (before != null) {
				Vector3f q = points.get(i - 1);
				float rq = thick(q, radius), rp = thick(p, radius);
				for (int k = 0; k < sides; k++) {
					int n = (k + 1) % sides;
					float v0 = uv[1] + (uv[3] - uv[1]) * k / sides, v1 = uv[1] + (uv[3] - uv[1]) * (k + 1) / sides;
					put(q, before[k], rq, uv[0], v0);
					put(q, before[n], rq, uv[0], v1);
					put(p, ring[n], rp, uv[2], v1);
					put(p, ring[k], rp, uv[2], v0);
				}
			}
			before = ring;
		}
		painter.draw(LINE, m, fine ? Painter.Texture.YOYO : Painter.Texture.YOYO_FAR, 0xFFFFFF, glow);
	}

	private static float thick(Vector3f p, float radius) {
		return radius >= 0f ? radius : Math.max(0.0016f, Math.min(0.020f, -radius * p.length()));
	}

	private static void put(Vector3f p, Vector3f n, float r, float u, float v) {
		LINE.vertex(p.x + n.x * r, p.y + n.y * r, p.z + n.z * r, n.x, n.y, n.z, u, v, 1, 1, 1);
	}
}
