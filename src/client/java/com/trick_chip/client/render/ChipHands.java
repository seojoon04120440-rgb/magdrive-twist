package com.trick_chip.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.client.render.HandDrawer;
import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.anim.ChipPose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 칩과 두 손. 칩이 지금 어느 손가락 위에 있는지에 맞춰 손가락 하나하나가 올라가고 내려간다. */
public final class ChipHands {
	/** 손 단위 1 = 몇 블록. 손 너비가 1.6 단위다. */
	public static final float UNIT = 0.112f;
	/** 칩 반지름 (손 단위). 진짜 칩처럼 손가락 두 개 반을 덮는 너비다. */
	public static final float RADIUS = 0.56f;
	private static final HandDrawer HANDS = new HandDrawer();
	/** 너클 롤 한 바퀴: 세 박자로 손가락 셋을 넘고, 엄지가 밑으로 받아 처음으로 돌려놓는다. 숫자는 박자 단위. */
	public static final float BEATS = 5f;

	/** 오른손 기준 손끝 자리(검지·중지·약지·새끼·엄지). 왼손은 x 를 뒤집는다. */
	private static final float[][] ROLL_TIPS = {{-0.74f, -0.62f, -1.95f}, {-0.24f, -0.60f, -2.08f}, {0.26f, -0.66f, -1.98f}, {0.72f, -0.70f, -1.66f}, {-0.86f, -0.72f, -1.10f}};
	private static final float[][] PINCH_TIPS = {{-0.62f, -0.18f, -2.42f}, {0.02f, -0.30f, -2.20f}, {0.40f, -0.78f, -1.72f}, {0.72f, -0.92f, -1.32f}, {-0.98f, 0.24f, -1.72f}};
	private static final float[][] FIST_TIPS = {{-0.92f, -0.72f, -1.02f}, {-0.36f, -1.10f, -0.92f}, {0.16f, -1.12f, -0.86f}, {0.62f, -1.02f, -0.74f}, {-1.16f, -0.08f, -1.12f}};
	private static final float[][] OPEN_TIPS = {{-1.10f, 0.06f, -2.46f}, {-0.26f, 0.16f, -2.62f}, {0.52f, 0.10f, -2.46f}, {1.18f, -0.04f, -2.02f}, {-1.86f, -0.10f, -1.18f}};

	private ChipHands() {
	}

	public static Matrix4f frame(CardPose p, int at, float unit) {
		float[] v = p.v;
		return new Matrix4f().translate(v[at] / unit, v[at + 1] / unit, v[at + 2] / unit).rotateY(rad(v[at + 4])).rotateX(rad(v[at + 3])).rotateZ(rad(v[at + 5]));
	}

	/** 그립 가중치: 너클 롤, 집기, 엄지 튕기기, 펴기. */
	private static float[] grips(CardPose p, int hand) {
		int c = hand == 0 ? CardPose.RIGHT_GRIP : CardPose.LEFT_GRIP;
		float a = p.get(c + ChipPose.PINCH), b = p.get(c + ChipPose.FIST), d = p.get(c + ChipPose.OPEN);
		return new float[] {Math.max(0, 1 - a - b - d), a, b, d};
	}

	/**
	 * 손 좌표계 안의 칩 자리. 네 그립의 자리를 섞는다.
	 *
	 * @param beat 너클 롤의 박자 0~BEATS
	 */
	public static Matrix4f chip(CardPose p, int hand, float beat) {
		float side = hand == 0 ? 1 : -1;
		float[] g = grips(p, hand);
		Vector3f at = new Vector3f(), normal = new Vector3f(), along = new Vector3f();
		// 너클 롤
		float[] roll = roll(beat);
		add(at, side, g[0], roll[0], roll[1], roll[2]);
		add(normal, side, g[0], (float) Math.sin(roll[3]), (float) Math.cos(roll[3]) * 0.90f, 0.42f * Math.abs((float) Math.cos(roll[3])));
		// 집기: 엄지와 검지 사이에 눕혀 든다. 펴기: 손가락 끝에서 떠나는 자리
		add(at, side, g[1], -0.92f, 0.03f, -2.36f);
		add(normal, side, g[1], -0.10f, 1f, 0.10f);
		add(at, side, g[2], -1.30f, 0.06f, -1.16f);
		add(normal, side, g[2], -1f, 0.18f, 0f);
		add(at, side, g[3], -0.30f, 0.10f, -3.05f);
		add(normal, side, g[3], 0f, 1f, 0.2f);
		if (normal.lengthSquared() < 1e-4f) {
			normal.set(0, 1, 0);
		}
		normal.normalize();
		along.set(0, 0, -1).fma(normal.z, normal).normalize();
		Vector3f across = new Vector3f(along).cross(normal);
		float scale = RADIUS * p.get(hand == 0 ? ChipPose.CHIP_R : ChipPose.CHIP_L);
		return new Matrix4f().set(across.x, across.y, across.z, 0, along.x, along.y, along.z, 0, normal.x, normal.y, normal.z, 0, at.x, at.y, at.z, 1)
				.rotateZ(rad(p.get(ChipPose.TWIST)) + beat * 0.55f * g[0]).scale(Math.max(0.0001f, scale));
	}

	/** 너클 롤의 칩 자리: x, y, z, 넘어간 각도. 박자마다 빨리 넘고 손가락 위에서 잠깐 쉰다. */
	private static float[] roll(float beat) {
		float b = beat % BEATS;
		if (b < 3f) {
			int k = (int) b;
			float f = smooth(Math.min(1f, (b - k) / 0.72f)), x = -0.62f + 0.42f * (k + f), over = (float) Math.sin(f * Math.PI);
			return new float[] {x, 0.44f + 0.40f * over, -1.02f + 0.05f * k, -0.24f + (k + f) * (float) Math.PI};
		}
		// 새끼손가락 바깥으로 넘어가 손바닥 밑을 지나 엄지 쪽으로 올라온다
		float t = smooth((b - 3f) / 2f), a = (float) Math.PI * t;
		return new float[] {0.12f + 0.98f * (float) Math.cos(a) - 0.18f * (1 - t) * (float) Math.cos(a), 0.44f * Math.abs((float) Math.cos(a)) - 1.42f * (float) Math.sin(a), -0.86f - 0.22f * (float) Math.sin(a), -0.24f + (3f + t) * (float) Math.PI};
	}

	/** 두 손과 칩을 모두 그린다. */
	public static void draw(Painter painter, Matrix4f view, CardPose pose, int skin, float beat, float time, float glow, boolean slim, boolean showHands, int busy) {
		float unit = UNIT * pose.get(CardPose.SCALE);
		Matrix4f base = new Matrix4f(view).scale(unit);
		for (int hand = 0; hand < 2; hand++) {
			float out = pose.get(hand == 0 ? CardPose.RIGHT_OUT : CardPose.LEFT_OUT);
			if (out > 0.97f || hand == busy) {
				continue;
			}
			float side = hand == 0 ? 1 : -1;
			Matrix4f frame = new Matrix4f().translate(new Vector3f(side * out * 0.5f, -out * 0.45f, out * 0.12f).div(unit)).mul(frame(pose, hand == 0 ? CardPose.RX : CardPose.LX, unit));
			chips(painter, new Matrix4f(base).mul(frame), pose, hand, skin, beat, glow, true);
			if (showHands) {
				hand(painter, base, frame, pose, hand, beat, slim);
			}
		}
		cascade(painter, base, frame(pose, CardPose.LX, unit), frame(pose, CardPose.RX, unit), pose, skin, time, glow, true);
	}

	/** 한 손에 든 칩. 부채로 편 만큼 뒤로 네 장이 더 나온다. */
	public static void chips(Painter painter, Matrix4f hand, CardPose pose, int side, int skin, float beat, float glow, boolean fine) {
		if (pose.get(side == 0 ? ChipPose.CHIP_R : ChipPose.CHIP_L) < 0.02f) {
			return;
		}
		Matrix4f chip = chip(pose, side, beat);
		float spread = pose.get(side == 0 ? ChipPose.SPREAD_R : ChipPose.SPREAD_L);
		if (spread < 1f) {
			ChipDrawer.draw(painter, new Matrix4f(hand).mul(chip), skin, fine, glow);
			return;
		}
		// 손가락 밑동을 축으로 다섯 장이 펼쳐진다
		for (int i = 0; i < 5; i++) {
			float a = rad(spread * (i / 4f - 0.5f));
			Matrix4f m = new Matrix4f(hand).translate(0, 0.02f * i, -0.6f).rotateY(-a).translate(0, 0, 0.6f - 0.25f * Math.min(1f, spread / 60f)).mul(chip);
			ChipDrawer.draw(painter, m, skin, fine, glow);
		}
	}

	/** 두 손 사이를 흐르는 칩 줄. */
	public static void cascade(Painter painter, Matrix4f base, Matrix4f left, Matrix4f right, CardPose pose, int skin, float time, float glow, boolean fine) {
		float w = pose.get(ChipPose.CASCADE);
		if (w < 0.02f) {
			return;
		}
		Vector3f a = left.transformPosition(new Vector3f(0.3f, 0.5f, -1.6f)), b = right.transformPosition(new Vector3f(-0.3f, 0.5f, -1.6f));
		int count = 9;
		for (int i = 0; i < count; i++) {
			float t = (i + (time * 0.35f) % 1f) / count, arch = (float) Math.sin(Math.PI * t);
			Vector3f p = new Vector3f(a).lerp(b, t).add(0, arch * a.distance(b) * 0.42f * w, 0);
			Matrix4f m = new Matrix4f(base).translate(p).rotateZ((0.5f - t) * 2.2f).rotateX(-0.5f).rotateY(t * 9f + time * 0.3f).scale(RADIUS * 0.90f * w);
			ChipDrawer.draw(painter, m, skin, fine, glow);
		}
	}

	private static void hand(Painter painter, Matrix4f base, Matrix4f frame, CardPose pose, int hand, float beat, boolean slim) {
		float side = hand == 0 ? 1 : -1, width = (slim ? 3f : 4f) * 0.40f;
		float[] g = grips(pose, hand);
		Vector3f end = frame.transformPosition(new Vector3f(0, -0.15f, 0.15f)), away = frame.transformDirection(new Vector3f(0, 0, 1)), across = frame.transformDirection(new Vector3f(0, 1, 0)), thumbSide = frame.transformDirection(new Vector3f(-side, 0, 0));
		HANDS.begin();
		// 팔 상자의 폭은 손등을 따라 눕는다
		HANDS.forearm(end, away, thumbSide.negate(new Vector3f()).mul(side), across, width, hand, slim, false);
		HANDS.forearm(end, away, thumbSide.negate(new Vector3f()).mul(side), across, width, hand, slim, true);
		float b = beat % BEATS;
		for (int i = 0; i < 5; i++) {
			Vector3f tip = new Vector3f();
			add(tip, side, g[0], ROLL_TIPS[i][0], ROLL_TIPS[i][1], ROLL_TIPS[i][2]);
			add(tip, side, g[1], PINCH_TIPS[i][0], PINCH_TIPS[i][1], PINCH_TIPS[i][2]);
			add(tip, side, g[2], FIST_TIPS[i][0], FIST_TIPS[i][1], FIST_TIPS[i][2]);
			add(tip, side, g[3], OPEN_TIPS[i][0], OPEN_TIPS[i][1], OPEN_TIPS[i][2]);
			if (g[0] > 0.01f) {
				if (i < 4) {
					// 칩을 넘겨줄 손가락은 들리고, 받을 손가락은 내려가 틈을 만든다
					float near = b < 3.3f ? b - i : 9f, lift = bump((near - 0.34f) * 1.9f) * 0.30f - bump(near + 0.55f) * 0.26f;
					tip.y += lift * g[0];
					tip.z += 0.16f * lift * g[0];
				} else if (b > 3f) {
					// 엄지가 칩을 밑에서 실어 나른다
					float t = smooth((b - 3f) / 2f);
					tip.x += side * g[0] * (1.05f * (float) Math.sin(Math.PI * t));
					tip.y -= g[0] * 0.62f * (float) Math.sin(Math.PI * t);
				}
			}
			frame.transformPosition(tip);
			if (i == Fingers.THUMB) {
				Vector3f root = frame.transformPosition(new Vector3f(-side * 0.62f * width / 1.6f, -0.42f, 0.34f));
				Vector3f pole = frame.transformDirection(new Vector3f(-side, 0.25f + 0.5f * g[2], -0.1f));
				HANDS.finger(root, tip, pole, 1.10f, 0.98f, 0.250f, i, hand, slim);
			} else {
				Vector3f root = frame.transformPosition(new Vector3f(side * (-0.62f + i * 0.415f) * width / 1.6f, -0.10f, 0.08f));
				Vector3f pole = frame.transformDirection(new Vector3f(0, 1f, -0.15f));
				boolean pinky = i == Fingers.PINKY;
				HANDS.finger(root, tip, pole, pinky ? 1.12f : 1.30f, pinky ? 0.92f : 1.12f, pinky ? 0.188f : 0.215f, i, hand, slim);
			}
		}
		HANDS.end(painter, base);
	}

	private static float bump(float x) {
		return Math.abs(x) >= 0.75f ? 0f : 0.5f + 0.5f * (float) Math.cos(x / 0.75f * Math.PI);
	}

	private static void add(Vector3f to, float side, float w, float x, float y, float z) {
		to.add(side * x * w, y * w, z * w);
	}

	private static float smooth(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t * t * (3 - 2 * t);
	}

	private static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
