package com.trick_yoyo.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.client.render.HandDrawer;
import com.magdrive_twist.client.render.Painter;
import com.trick_yoyo.client.anim.YoyoPose;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 요요와 두 손과 줄. 줄은 언제나 가운뎃손가락의 고리에 매여 있다. */
public final class YoyoHands {
	/** 손 단위 1 = 몇 블록. 손 너비가 1.6 단위다. */
	public static final float UNIT = 0.112f;
	/** 요요 반지름(손 단위). 진짜 요요처럼 손바닥에 쏙 들어온다. */
	public static final float RADIUS = 0.68f;
	/** 줄 굵기(손 단위). */
	public static final float LINE = 0.030f;
	private static final HandDrawer HANDS = new HandDrawer();

	/** 오른손 기준 손끝 자리(검지·중지·약지·새끼·엄지). 왼손은 x 를 뒤집는다. */
	private static final float[][] HUB_TIPS = {{-0.62f, -0.82f, -2.20f}, {0.12f, -1.06f, -1.78f}, {0.46f, -1.02f, -1.52f}, {0.76f, -0.90f, -1.18f}, {-1.28f, -0.98f, -1.10f}};
	private static final float[][] PALM_TIPS = {{-0.42f, -1.20f, -1.80f}, {-0.04f, -1.36f, -1.66f}, {0.34f, -1.26f, -1.70f}, {0.72f, -1.02f, -1.42f}, {-0.98f, -0.98f, -0.96f}};
	private static final float[][] OUT_TIPS = {{-0.74f, -0.30f, -2.24f}, {-0.22f, -0.86f, -1.92f}, {0.30f, -0.50f, -2.02f}, {0.76f, -0.52f, -1.66f}, {-1.14f, -0.52f, -1.06f}};
	private static final float[][] STRING_TIPS = {{-0.46f, -0.04f, -2.46f}, {-0.06f, -1.02f, -1.06f}, {0.32f, -1.04f, -0.96f}, {0.66f, -0.96f, -0.80f}, {-1.92f, -0.26f, -0.66f}};
	private static final float[][] POINT_TIPS = {{-0.62f, -0.02f, -2.44f}, {-0.16f, -1.06f, -1.02f}, {0.24f, -1.10f, -0.92f}, {0.60f, -1.02f, -0.78f}, {-0.86f, -0.78f, -1.12f}};

	private YoyoHands() {
	}

	/** 한 프레임에 필요한 바깥 상태. */
	public static final class Scene {
		public final YoyoDrawer.Look look = new YoyoDrawer.Look();
		/** 검지가 림을 튕기는 동작 0~1. */
		public float flick;
		/** 요요가 나가 있는 동안, 줄이 뻗어 나가는 쪽(화면 좌표계 방향)과 팽팽한 정도. */
		public final Vector3f pull = new Vector3f(0, -0.2f, -1);
		public float taut;
		public float time;
	}

	public static Matrix4f frame(CardPose p, int at, float unit) {
		float[] v = p.v;
		return new Matrix4f().translate(v[at] / unit, v[at + 1] / unit, v[at + 2] / unit).rotateY(rad(v[at + 4])).rotateX(rad(v[at + 3])).rotateZ(rad(v[at + 5]));
	}

	private static float[] grips(CardPose p, int hand) {
		int c = hand == 0 ? CardPose.RIGHT_GRIP : CardPose.LEFT_GRIP;
		float a = p.get(c), b = p.get(c + 1), d = p.get(c + 2);
		return new float[] {Math.max(0, 1 - a - b - d), a, b, d};
	}

	/** lead = 줄을 맨 손(0 오른손, 1 왼손). 그 손만 요요를 쥔다. */
	private static Vector3f tip(CardPose p, int hand, int lead, int finger, float flick) {
		float side = hand == 0 ? 1 : -1;
		float[] g = grips(p, hand);
		Vector3f out = new Vector3f();
		add(out, side, g[0], hand == lead ? HUB_TIPS[finger] : OUT_TIPS[finger]);
		add(out, side, g[1], hand == lead ? PALM_TIPS[finger] : POINT_TIPS[finger]);
		add(out, side, g[2], OUT_TIPS[finger]);
		add(out, side, g[3], STRING_TIPS[finger]);
		if (hand == lead && finger == Fingers.INDEX && flick > 0f) {
			// 림을 앞으로 쓸어 내리고 돌아온다
			float k = (float) Math.sin(Math.PI * flick) * g[0];
			out.add(side * 0.10f * k, 0.52f * k, -0.34f * k);
		}
		return out;
	}

	private static Vector3f root(int hand, int finger, float width) {
		float side = hand == 0 ? 1 : -1;
		return finger == Fingers.THUMB ? new Vector3f(-side * 0.62f * width / 1.6f, -0.42f, 0.34f) : new Vector3f(side * (-0.62f + finger * 0.415f) * width / 1.6f, -0.10f, 0.08f);
	}

	/** 손 좌표계에서 줄 고리의 자리: 가운뎃손가락 끝마디. */
	private static Vector3f loop(CardPose p, int lead) {
		return root(lead, Fingers.MIDDLE, 1.6f).lerp(tip(p, lead, lead, Fingers.MIDDLE, 0), 0.80f).add(0, -0.12f, 0);
	}

	/** 화면(또는 모델) 좌표계에서 줄이 시작되는 자리. 단위는 손 단위. */
	public static Vector3f anchor(CardPose pose, int lead, float unit) {
		return frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit).transformPosition(loop(pose, lead));
	}

	/** 왼손 검지 끝: 줄을 받치는 자리. */
	public static Vector3f prop(CardPose pose, int lead, float unit) {
		int hand = 1 - lead;
		return frame(pose, hand == 0 ? CardPose.RX : CardPose.LX, unit).transformPosition(tip(pose, hand, lead, Fingers.INDEX, 0).add(0, 0.16f, 0.12f));
	}

	/** 손에 쥔 요요의 자리(손 단위 장면 좌표). */
	public static Matrix4f held(CardPose pose, int lead, float unit) {
		float side = lead == 0 ? 1 : -1;
		float[] g = grips(pose, lead);
		Vector3f at = new Vector3f(), axis = new Vector3f();
		add(at, side, g[0], new float[] {-0.58f, -1.12f, -1.46f});
		add(axis, side, g[0], new float[] {0.90f, -0.02f, -0.44f});
		add(at, side, g[1], new float[] {-0.03f, -0.86f, -1.16f});
		add(axis, side, g[1], new float[] {1f, 0.05f, -0.10f});
		add(at, side, g[2] + g[3], new float[] {-0.22f, -1.30f, -2.10f});
		add(axis, side, g[2] + g[3], new float[] {1f, 0f, 0f});
		axis.normalize();
		Matrix4f frame = frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit);
		frame.transformPosition(at);
		frame.transformDirection(axis);
		float drop = pose.get(YoyoPose.DROP);
		if (drop > 0.01f) {
			// 늘어뜨리면 손의 방향과 상관없이 아래로 매달린다
			float w = Math.min(1f, drop / 0.7f);
			Vector3f hang = anchor(pose, lead, unit).add(0, -drop, 0);
			at.lerp(hang, w);
			axis.lerp(new Vector3f(side * 0.80f, 0.04f, 0.60f), w).normalize();
		}
		return basis(at, axis, rad(pose.get(YoyoPose.TILT))).scale(Math.max(1e-4f, RADIUS * pose.get(YoyoPose.HELD)));
	}

	/** 축 방향이 z 가 되는 자리. */
	public static Matrix4f basis(Vector3f at, Vector3f axis, float tilt) {
		Vector3f up = Math.abs(axis.y) < 0.95f ? new Vector3f(0, 1, 0) : new Vector3f(0, 0, 1);
		up.fma(-up.dot(axis), axis).normalize();
		Vector3f x = new Vector3f(up).cross(axis);
		return new Matrix4f().set(x.x, x.y, x.z, 0, up.x, up.y, up.z, 0, axis.x, axis.y, axis.z, 0, at.x, at.y, at.z, 1).rotateY(tilt);
	}

	/** 두 손, 요요, 줄을 모두 그린다. @param busy 다른 물건을 든 손(그리지 않는다), 없으면 -1 */
	public static void draw(Painter painter, Matrix4f view, CardPose pose, Scene scene, int lead, boolean slim, boolean showHands, int busy) {
		float unit = UNIT * pose.get(CardPose.SCALE);
		Matrix4f base = new Matrix4f(view).scale(unit);
		CardPose shown = pose;
		for (int hand = 0; hand < 2; hand++) {
			float out = pose.get(hand == 0 ? CardPose.RIGHT_OUT : CardPose.LEFT_OUT);
			if (out > 0.97f || hand == busy) {
				continue;
			}
			float side = hand == 0 ? 1 : -1;
			Matrix4f frame = new Matrix4f().translate(new Vector3f(side * out * 0.45f, -out * 0.42f, out * 0.10f).div(unit)).mul(frame(pose, hand == 0 ? CardPose.RX : CardPose.LX, unit));
			if (showHands) {
				hand(painter, base, frame, shown, hand, lead, scene.flick, slim);
			}
		}
		ring(painter, base, frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit), pose, lead, scene.look.finish, true);
		yoyo(painter, base, pose, scene, lead, unit, true);
	}

	/** 손에 쥔 요요와 손 안의 줄. 3인칭도 같은 것을 쓴다. */
	public static void yoyo(Painter painter, Matrix4f base, CardPose pose, Scene scene, int lead, float unit, boolean fine) {
		Vector3f from = anchor(pose, lead, unit);
		if (pose.get(YoyoPose.HELD) > 0.03f) {
			Matrix4f at = held(pose, lead, unit);
			scene.look.fine = fine;
			YoyoDrawer.draw(painter, new Matrix4f(base).mul(at), scene.look);
			Vector3f center = at.transformPosition(new Vector3f()), up = new Vector3f(from).sub(center);
			// 줄은 틈으로 들어간다: 축에 수직인 쪽 가장자리를 지난다
			Vector3f axis = at.transformDirection(new Vector3f(0, 0, 1)).normalize();
			up.fma(-up.dot(axis), axis);
			if (up.lengthSquared() > 1e-5f) {
				up.normalize();
			}
			Vector3f entry = new Vector3f(center).fma(RADIUS * 0.22f, up), edge = new Vector3f(center).fma(RADIUS * 1.05f, up);
			float slack = Math.max(0f, 1f - pose.get(YoyoPose.DROP)) * 0.35f;
			YoyoDrawer.string(painter, base, curve(from, new Vector3f(from).lerp(edge, 0.5f).add(0.10f * slack, -0.6f * slack, 0.5f * slack), edge, entry, 12), LINE, scene.look.finish, fine, 0);
		}
		star(painter, base, pose, scene, lead, unit, fine);
	}

	/** 손가락에 걸린 고리. */
	private static void ring(Painter painter, Matrix4f base, Matrix4f frame, CardPose pose, int lead, int finish, boolean fine) {
		if (!fine) {
			return;
		}
		Vector3f a = root(lead, Fingers.MIDDLE, 1.6f), b = tip(pose, lead, lead, Fingers.MIDDLE, 0), c = new Vector3f(a).lerp(b, 0.80f), dir = b.sub(a).normalize();
		// 굽은 관절 때문에 끝마디는 뿌리-끝 직선보다 손등 쪽에 있다
		Vector3f x = new Vector3f(1, 0, 0).fma(-dir.x, dir).normalize(), y = new Vector3f(dir).cross(x);
		c.fma(0.16f, new Vector3f(0, 1, 0));
		List<Vector3f> points = new ArrayList<>();
		for (int i = 0; i <= 14; i++) {
			double t = Math.PI * 2 * i / 14;
			points.add(frame.transformPosition(new Vector3f(c).fma((float) Math.cos(t) * 0.245f, x).fma((float) Math.sin(t) * 0.245f, y)));
		}
		YoyoDrawer.string(painter, base, points, LINE * 1.15f, finish, true, 0);
	}

	/** 두 손가락 네 개와 매달린 요요로 만드는 별. 한 변씩 이어진다. */
	private static void star(Painter painter, Matrix4f base, CardPose pose, Scene scene, int lead, float unit, boolean fine) {
		float legs = pose.get(YoyoPose.STAR);
		if (legs < 0.02f) {
			return;
		}
		Matrix4f r = frame(pose, CardPose.RX, unit), l = frame(pose, CardPose.LX, unit);
		Vector3f ri = r.transformPosition(tip(pose, 0, lead, Fingers.INDEX, 0)), rt = r.transformPosition(tip(pose, 0, lead, Fingers.THUMB, 0)), li = l.transformPosition(tip(pose, 1, lead, Fingers.INDEX, 0)), lt = l.transformPosition(tip(pose, 1, lead, Fingers.THUMB, 0));
		float pull = Math.max(0f, legs - 5f);
		Vector3f middle = new Vector3f(ri).add(rt).add(li).add(lt).mul(0.25f), low = new Vector3f(middle).add(0, -2.15f - 0.35f * pull, 0.2f);
		// 아래(요요) → 오른 검지 → 왼 엄지 → 오른 엄지 → 왼 검지 → 아래
		Vector3f[] order = {low, ri, lt, rt, li, low};
		List<Vector3f> points = new ArrayList<>();
		for (int i = 0; i < 5 && i < legs; i++) {
			float to = Math.min(1f, legs - i);
			int n = 8;
			for (int k = i == 0 ? 0 : 1; k <= n; k++) {
				float t = to * k / n;
				// 조이면 줄이 떤다
				float shake = pull * 0.05f * (float) (Math.sin(Math.PI * t) * Math.sin(scene.time * 9f + i * 2f));
				points.add(new Vector3f(order[i]).lerp(order[i + 1], t).add(0, shake, shake));
			}
		}
		YoyoDrawer.string(painter, base, points, LINE, scene.look.finish, fine, 0.6f);
		Vector3f at = legs >= 5f ? low : points.get(points.size() - 1);
		scene.look.fine = fine;
		YoyoDrawer.draw(painter, new Matrix4f(base).mul(basis(new Vector3f(at), new Vector3f(0.25f, 0.05f, 0.97f).normalize(), 0f)).scale(RADIUS * 0.78f), scene.look);
	}

	/** 세 점을 지나는 매끈한 곡선 + 끝의 곧은 토막. */
	public static List<Vector3f> curve(Vector3f a, Vector3f control, Vector3f b, Vector3f end, int n) {
		List<Vector3f> out = new ArrayList<>();
		for (int i = 0; i <= n; i++) {
			float t = i / (float) n, u = 1 - t;
			out.add(new Vector3f(a).mul(u * u).fma(2 * u * t, control).fma(t * t, b));
		}
		if (end != null) {
			out.add(new Vector3f(end));
		}
		return out;
	}

	private static void hand(Painter painter, Matrix4f base, Matrix4f frame, CardPose pose, int hand, int lead, float flick, boolean slim) {
		float side = hand == 0 ? 1 : -1, width = (slim ? 3f : 4f) * 0.40f;
		float[] g = grips(pose, hand);
		Vector3f end = frame.transformPosition(new Vector3f(0, -0.15f, 0.15f)), away = frame.transformDirection(new Vector3f(0, 0, 1)), up = frame.transformDirection(new Vector3f(0, 1, 0)), across = frame.transformDirection(new Vector3f(1, 0, 0));
		HANDS.begin();
		HANDS.forearm(end, away, across, up, width, hand, slim, false);
		HANDS.forearm(end, away, across, up, width, hand, slim, true);
		for (int i = 0; i < 5; i++) {
			Vector3f tip = frame.transformPosition(tip(pose, hand, lead, i, flick)), root = frame.transformPosition(root(hand, i, width));
			if (i == Fingers.THUMB) {
				Vector3f pole = frame.transformDirection(new Vector3f(-side, 0.35f, -0.1f));
				HANDS.finger(root, tip, pole, 1.10f, 0.98f, 0.250f, i, hand, slim);
			} else {
				Vector3f pole = frame.transformDirection(new Vector3f(0, 1f, -0.15f));
				boolean pinky = i == Fingers.PINKY;
				HANDS.finger(root, tip, pole, pinky ? 1.12f : 1.30f, pinky ? 0.92f : 1.12f, pinky ? 0.188f : 0.215f, i, hand, slim);
			}
		}
		HANDS.end(painter, base);
	}

	private static void add(Vector3f to, float side, float w, float[] v) {
		to.add(side * v[0] * w, v[1] * w, v[2] * w);
	}

	private static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
