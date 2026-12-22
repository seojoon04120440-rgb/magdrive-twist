package com.cardistry_deck.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.client.render.HandDrawer;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 1인칭 화면 한 장: 덱과 두 손. 손은 묶음의 좌표에 맞춘 그립표로 손가락 하나하나를 카드에 붙인다. */
public final class CardHands {
	/** 카드 1인치 = 몇 블록, 손 크기 배율. */
	private static final float INCH = 0.104f, HAND = 1.22f;
	private static final HandDrawer HANDS = new HandDrawer();

	/** 손목 끝, 손등이 보는 쪽, 손가락 끝 다섯(검지·중지·약지·새끼·엄지), 손가락이 굽는 쪽. 오른손 기준이며 카드 좌표(인치)다. */
	private record Grip(float[] end, float[] back, float[][] tips, float[] pole, float[] thumbPole) {
	}

	/** 오른손 기본: 덱 오른쪽 아래 모서리를 위에서 집는다. */
	private static final Grip PINCH = new Grip(new float[] {2.15f, -1.60f, 0.95f}, new float[] {0.45f, 0.1f, 0.9f},
			new float[][] {{1.34f, -0.55f, 0.05f}, {1.38f, -0.02f, 0.00f}, {1.38f, 0.50f, -0.05f}, {1.62f, 0.86f, 0.10f}, {0.80f, -1.84f, 0.12f}}, new float[] {0.5f, 0.6f, 1f}, new float[] {0.2f, -1f, 0.7f});
	/** 왼손 기본: 딜러 그립. 손바닥이 밑에서 받치고 세 손가락이 오른쪽 모서리를 감싼다. x 는 이미 왼손 자리다. */
	private static final Grip DEALER = new Grip(new float[] {-0.35f, -1.45f, -1.15f}, new float[] {-0.2f, -0.1f, -1f},
			new float[][] {{1.12f, 1.62f, 0.12f}, {1.36f, 0.92f, 0.22f}, {1.36f, 0.34f, 0.22f}, {1.34f, -0.22f, 0.18f}, {-0.98f, 0.40f, 0.52f}}, new float[] {0.8f, 0.2f, -1f}, new float[] {-1f, 0.1f, 0.5f});
	/** 부채: 밑동을 엄지(뒷면 쪽)와 네 손가락(앞면 쪽)으로 누른다. */
	private static final Grip FAN = new Grip(new float[] {0.95f, -3.15f, -0.35f}, new float[] {0.25f, 0.1f, -1f},
			new float[][] {{0.45f, -0.62f, -0.50f}, {0.02f, -0.60f, -0.52f}, {-0.36f, -0.86f, -0.50f}, {-0.66f, -1.26f, -0.46f}, {0.12f, -1.05f, 0.58f}}, new float[] {0.3f, 0f, -1f}, new float[] {0.8f, 0.2f, 0.9f});
	/** 스프링 위 손: 양 끝을 잡고 덱을 활처럼 휜다. */
	private static final Grip SQUEEZE = new Grip(new float[] {0.85f, -0.10f, 2.15f}, new float[] {0.15f, 0f, 1f},
			new float[][] {{-0.62f, 1.62f, 0.30f}, {-0.14f, 1.66f, 0.28f}, {0.34f, 1.64f, 0.28f}, {0.80f, 1.56f, 0.34f}, {0.05f, -1.62f, 0.30f}}, new float[] {0f, 0.8f, 1f}, new float[] {0.3f, -0.8f, 1f});
	/** 받는 손: 손바닥을 오목하게 벌린다. x 는 이미 왼손 자리다. */
	private static final Grip CATCH = new Grip(new float[] {-1.75f, -0.35f, -1.05f}, new float[] {0f, 0f, -1f},
			new float[][] {{1.30f, 1.25f, 0.20f}, {1.55f, 0.48f, 0.42f}, {1.50f, -0.26f, 0.42f}, {1.30f, -0.95f, 0.30f}, {-0.70f, 1.95f, 0.35f}}, new float[] {0f, 0f, -1f}, new float[] {-0.6f, 0.4f, -0.8f});

	private CardHands() {
	}

	/** 화면 좌표계의 묶음 행렬 (인치 단위). */
	public static Matrix4f frame(CardPose p, int at, float inch) {
		float[] v = p.v;
		return new Matrix4f().translate(v[at] / inch, v[at + 1] / inch, v[at + 2] / inch).rotateY(rad(v[at + 4])).rotateX(rad(v[at + 3])).rotateZ(rad(v[at + 5]));
	}

	public static void rig(CardPose p, DeckRig rig, float inch) {
		float[] v = p.v;
		rig.left.set(frame(p, CardPose.LX, inch));
		rig.right.set(frame(p, CardPose.RX, inch));
		rig.split = v[CardPose.SPLIT];
		rig.fanLeft = v[CardPose.FAN_L];
		rig.fanRight = v[CardPose.FAN_R];
		rig.bendLeft = v[CardPose.BEND_L];
		rig.bendRight = v[CardPose.BEND_R];
		rig.spring = v[CardPose.SPRING];
		rig.ribbon = v[CardPose.RIBBON];
		rig.sybil = v[CardPose.SYBIL];
		rig.glow = v[CardPose.GLOW];
	}

	/**
	 * @param view      화면 좌표계
	 * @param busy      다른 물건을 들고 있어 그리지 않을 손. 0 = 오른손, 1 = 왼손, -1 = 없음
	 */
	public static void draw(Painter painter, Matrix4f view, CardPose pose, DeckRig rig, boolean slim, boolean showHands, int busy) {
		float inch = INCH * pose.get(CardPose.SCALE);
		rig(pose, rig, inch);
		Matrix4f base = new Matrix4f(view).scale(inch);
		DeckDrawer.draw(painter, base, rig);
		if (!showHands) {
			return;
		}
		float grow = HAND / pose.get(CardPose.SCALE);
		Matrix4f handBase = new Matrix4f(base).scale(grow);
		for (int hand = 0; hand < 2; hand++) {
			float out = pose.get(hand == 0 ? CardPose.RIGHT_OUT : CardPose.LEFT_OUT);
			if (out > 0.97f || hand == busy) {
				continue;
			}
			hand(painter, handBase, hand, hand == 0 ? rig.right : rig.left, pose, inch, grow, out, slim);
		}
	}

	private static void hand(Painter painter, Matrix4f base, int hand, Matrix4f frame, CardPose pose, float inch, float grow, float out, boolean slim) {
		int channel = hand == 0 ? CardPose.RIGHT_GRIP : CardPose.LEFT_GRIP;
		float fan = pose.get(channel + CardPose.FAN), flow = pose.get(channel + CardPose.FLOW), face = pose.get(channel + CardPose.FACE), rest = Math.max(0, 1 - fan - flow - face);
		Grip home = hand == 0 ? PINCH : DEALER, spring = hand == 0 ? SQUEEZE : CATCH;
		float side = hand == 0 ? 1 : -1;
		Vector3f end = new Vector3f(), back = new Vector3f(), pole = new Vector3f(), thumbPole = new Vector3f();
		Vector3f[] tips = new Vector3f[5];
		add(end, home.end, rest, 1, 1);
		add(end, spring.end, flow, 1, 1);
		add(end, FAN.end, fan, side, 1);
		add(end, FAN.end, face, -side, -1);
		add(back, home.back, rest, 1, 1);
		add(back, spring.back, flow, 1, 1);
		add(back, FAN.back, fan, side, 1);
		add(back, FAN.back, face, -side, -1);
		add(pole, home.pole, rest, 1, 1);
		add(pole, spring.pole, flow, 1, 1);
		add(pole, FAN.pole, fan, side, 1);
		add(pole, FAN.pole, face, -side, -1);
		add(thumbPole, home.thumbPole, rest, 1, 1);
		add(thumbPole, spring.thumbPole, flow, 1, 1);
		add(thumbPole, FAN.thumbPole, fan, side, 1);
		add(thumbPole, FAN.thumbPole, face, -side, -1);
		for (int i = 0; i < 5; i++) {
			tips[i] = new Vector3f();
			add(tips[i], home.tips[i], rest, 1, 1);
			add(tips[i], spring.tips[i], flow, 1, 1);
			add(tips[i], FAN.tips[i], fan, side, 1);
			add(tips[i], FAN.tips[i], face, -side, -1);
			frame.transformPosition(tips[i]).div(grow);
		}
		frame.transformPosition(end).div(grow);
		frame.transformDirection(back).normalize();
		frame.transformDirection(pole);
		frame.transformDirection(thumbPole);
		if (out > 0) {
			// 화면 밖으로 물러나는 손
			Vector3f shift = new Vector3f(side * out * 0.45f, -out * 0.42f, out * 0.12f).div(inch * grow);
			end.add(shift);
			for (Vector3f tip : tips) {
				tip.add(shift);
			}
		}
		// 팔꿈치는 화면 아래 바깥쪽에 있고 손을 절반쯤 따라간다
		float[] v = pose.v;
		int at = hand == 0 ? CardPose.RX : CardPose.LX;
		Vector3f elbow = new Vector3f(side * 0.50f + v[at] * 0.55f, -1.00f + (v[at + 1] + 0.28f) * 0.45f, -0.34f + (v[at + 2] + 0.8f) * 0.5f).div(inch * grow);
		Vector3f away = new Vector3f(elbow).sub(end).normalize();
		Vector3f across = new Vector3f(back).fma(-back.dot(away), away);
		if (across.lengthSquared() < 1e-3f) {
			across.set(side, 0, 0).fma(-side * away.x, away);
		}
		across.normalize();
		Vector3f thumbSide = new Vector3f(away).cross(across).mul(side).normalize();
		float width = (slim ? 3f : 4f) * 0.40f;
		HANDS.begin();
		HANDS.forearm(end, away, across, thumbSide, width, hand, slim, false);
		HANDS.forearm(end, away, across, thumbSide, width, hand, slim, true);
		for (int i = 0; i < 5; i++) {
			if (i == Fingers.THUMB) {
				Vector3f root = new Vector3f(end).fma(-0.35f, across).fma(0.58f, thumbSide).fma(0.45f, away);
				HANDS.finger(root, tips[i], thumbPole, 1.20f, 1.05f, 0.255f, i, hand, slim);
			} else {
				Vector3f root = new Vector3f(end).fma(-0.20f, across).fma((0.60f - i * 0.40f) * width / 1.6f * 1.1f, thumbSide).fma(-0.05f, away);
				boolean pinky = i == Fingers.PINKY;
				HANDS.finger(root, tips[i], pole, pinky ? 1.10f : 1.36f, pinky ? 0.96f : 1.18f, pinky ? 0.195f : 0.225f, i, hand, slim);
			}
		}
		HANDS.end(painter, base);
	}

	private static void add(Vector3f to, float[] from, float w, float sx, float sz) {
		to.add(from[0] * w * sx, from[1] * w, from[2] * w * sz);
	}

	private static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
