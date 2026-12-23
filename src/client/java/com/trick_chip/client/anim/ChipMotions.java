package com.trick_chip.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;
import static com.trick_chip.client.anim.ChipPose.*;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;

/** 칩 동작표. 손목이 먼저 가고 손가락이 뒤따라 터진다. 던지는 순간 손이 펴지고 칩은 손을 떠난다. */
public final class ChipMotions {
	/** 1타 인덱스 플릭: 왼쪽 어깨 앞에서 감아 두었다가 손목으로 튕긴다. */
	public static final CardMotion FLICK = motion(9f, 0.34f)
			.hand(0.16f, p -> p.right(0.06f, -0.20f, -0.58f, 30, 62, -20).set(RIGHT_GRIP + PINCH, 1).set(TWIST, -160))
			.hand(0.34f, p -> p.right(0.17f, -0.19f, -0.70f, 44, 10, -14).set(TWIST, 220).set(GLOW, 0.6f))
			.hand(0.37f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1))
			.hand(0.56f, p -> p.right(0.28f, -0.17f, -0.72f, 38, -20, 6).set(GLOW, 0))
			.hand(0.80f, p -> p.right(0.23f, -0.23f, -0.61f, 48, 18, -6).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(TWIST, 0))
			.body(0.16f, p -> p.right(-3f, -3.5f, -7f, 10, 70, -20).set(RIGHT_GRIP + PINCH, 1).torso(-0.40f, 0, -0.05f).set(LEAN, -2).set(STEP, -0.4f).set(SCALE, 1.3f))
			.body(0.34f, p -> p.right(5f, -1f, -11.5f, 5, 5, 0).torso(0.32f, 0.04f, 0.03f).set(LEAN, 6).set(STEP, 0.9f).set(GLOW, 0.6f))
			.body(0.37f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1))
			.body(0.56f, p -> p.right(10f, -1.5f, -8.5f, 5, -20, 10).torso(0.46f, 0.02f, 0.04f).set(LEAN, 4).set(GLOW, 0))
			.body(0.80f, p -> p.right(5.2f, -6.4f, -8.4f, 20, 20, -10).torso(0.06f, 0, 0).set(LEAN, 0).set(STEP, 0.1f).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(SCALE, 1)).done();

	/** 2타 백핸드: 오른쪽 바깥에서 가로질러 왼쪽으로 뿌린다. */
	public static final CardMotion BACKHAND = motion(9f, 0.36f)
			.hand(0.16f, p -> p.right(0.36f, -0.15f, -0.62f, 46, -20, 30).set(RIGHT_GRIP + PINCH, 1).set(TWIST, 160))
			.hand(0.36f, p -> p.right(0.14f, -0.17f, -0.72f, 40, 22, 26).set(TWIST, -260).set(GLOW, 0.6f))
			.hand(0.39f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1))
			.hand(0.58f, p -> p.right(-0.02f, -0.18f, -0.68f, 34, 50, 16).set(GLOW, 0))
			.hand(0.82f, p -> p.right(0.20f, -0.23f, -0.61f, 46, 32, -6).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(TWIST, 0))
			.body(0.16f, p -> p.right(11f, 1.5f, -3f, 15, -40, 40).set(RIGHT_GRIP + PINCH, 1).torso(0.50f, -0.05f, 0.05f).set(LEAN, -2).set(STEP, 0.3f).set(SCALE, 1.3f))
			.body(0.36f, p -> p.right(1.5f, -0.5f, -12f, 0, 25, 60).torso(-0.25f, 0.05f, -0.03f).set(LEAN, 6).set(STEP, -0.9f).set(GLOW, 0.6f))
			.body(0.39f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1))
			.body(0.58f, p -> p.right(-6f, -2f, -8.5f, 0, 60, 40).torso(-0.52f, 0.02f, -0.05f).set(LEAN, 4).set(GLOW, 0))
			.body(0.82f, p -> p.right(3.5f, -6.6f, -8.6f, 20, 30, -10).torso(-0.08f, 0, 0).set(LEAN, 0).set(STEP, -0.1f).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(SCALE, 1)).done();

	/** 3타 하이롤러 스프레드: 두 손 사이로 칩을 활처럼 넘기고, 양손 부채로 한꺼번에 뿌린다. 몸은 한 바퀴 돈다. */
	public static final CardMotion SPREAD = motion(15f, 0.50f)
			.hand(0.14f, p -> p.set(LEFT_OUT, 0).right(0.24f, -0.20f, -0.68f, 40, 30, 30).left(-0.24f, -0.24f, -0.68f, 34, -30, -30).set(RIGHT_GRIP + OPEN, 0.6f).set(LEFT_GRIP + OPEN, 0.6f).set(CHIP_R, 0).set(CASCADE, 0.7f))
			.hand(0.30f, p -> p.right(0.34f, -0.12f, -0.70f, 44, 24, 30).left(-0.34f, -0.16f, -0.70f, 40, -24, -30).set(CASCADE, 1).set(GLOW, 0.4f))
			.hand(0.40f, p -> p.right(0.17f, -0.22f, -0.56f, 50, 16, -6).left(-0.17f, -0.22f, -0.56f, 50, -16, 6).set(CASCADE, 0).set(CHIP_R, 1).set(CHIP_L, 1).fans(20, 20).set(RIGHT_GRIP + OPEN, 0).set(LEFT_GRIP + OPEN, 0).set(RIGHT_GRIP + PINCH, 1).set(LEFT_GRIP + PINCH, 1))
			.hand(0.50f, p -> p.right(0.21f, -0.20f, -0.74f, 46, -4, -4).left(-0.21f, -0.20f, -0.74f, 46, 4, 4).fans(100, 100).set(GLOW, 0.8f))
			.hand(0.53f, p -> p.set(CHIP_R, 0).set(CHIP_L, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1).set(LEFT_GRIP + OPEN, 1))
			.hand(0.68f, p -> p.right(0.38f, -0.17f, -0.72f, 38, -24, 14).left(-0.38f, -0.17f, -0.72f, 38, 24, -14).fans(0, 0).set(GLOW, 0))
			.hand(0.88f, p -> p.right(0.23f, -0.23f, -0.61f, 48, 24, -6).left(-0.28f, -0.32f, -0.60f, 44, -26, 6).set(LEFT_OUT, 0.8f).set(RIGHT_GRIP + OPEN, 0).set(LEFT_GRIP + OPEN, 0).set(CHIP_R, 1))
			.body(0.14f, p -> p.set(LEFT_OUT, 0).right(5f, -3f, -8.5f, 40, 20, 30).left(-5f, -4f, -8.5f, 40, -20, -30).set(RIGHT_GRIP + OPEN, 0.6f).set(LEFT_GRIP + OPEN, 0.6f).set(CHIP_R, 0).set(CASCADE, 0.7f).set(SCALE, 1.4f).set(LIFT, 0.05f))
			.body(0.30f, p -> p.right(8f, -3.5f, -8f, 45, 10, 30).left(-8f, -4.5f, -8f, 45, -10, -30).set(CASCADE, 1).set(LIFT, 0.22f).set(SPIN, 150).set(LEAN, -4).set(GLOW, 0.4f))
			.body(0.40f, p -> p.right(3f, -3f, -4f, 20, 20, 0).left(-3f, -3f, -4f, 20, -20, 0).set(CASCADE, 0).set(CHIP_R, 1).set(CHIP_L, 1).fans(20, 20).set(RIGHT_GRIP + OPEN, 0).set(LEFT_GRIP + OPEN, 0).set(RIGHT_GRIP + PINCH, 1).set(LEFT_GRIP + PINCH, 1).set(SPIN, 290))
			.body(0.50f, p -> p.right(5.5f, -1f, -12f, 0, -5, 0).left(-5.5f, -1f, -12f, 0, 5, 0).fans(100, 100).set(SPIN, 360).set(LIFT, 0).set(LEAN, 9).set(STEP, 1).set(GLOW, 0.8f))
			.body(0.53f, p -> p.set(CHIP_R, 0).set(CHIP_L, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1).set(LEFT_GRIP + OPEN, 1))
			.body(0.68f, p -> p.right(11f, -1f, -8f, 0, -30, 10).left(-11f, -1f, -8f, 0, 30, -10).fans(0, 0).set(LEAN, 6).set(GLOW, 0))
			.body(0.88f, p -> p.right(5f, -6.8f, -8.4f, 20, 24, -12).left(-5.5f, -8.5f, -5f, 20, -24, 12).set(LEFT_OUT, 0.8f).set(LEAN, 0).set(STEP, 0.1f).set(RIGHT_GRIP + OPEN, 0).set(LEFT_GRIP + OPEN, 0).set(CHIP_R, 1).set(SCALE, 1)).done();

	/** 토스: 주먹 위에 얹은 칩을 엄지로 튕겨 올리고 손이 따라 올라간다. */
	public static final CardMotion TOSS = motion(11f, 0.26f)
			.hand(0.14f, p -> p.right(0.20f, -0.26f, -0.66f, 14, 26, -78).set(RIGHT_GRIP + FIST, 1))
			.hand(0.26f, p -> p.right(0.19f, -0.13f, -0.70f, 24, 22, -84).set(GLOW, 0.6f).set(TWIST, 60))
			.hand(0.29f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + FIST, 0.35f).set(RIGHT_GRIP + OPEN, 0.65f))
			.hand(0.46f, p -> p.right(0.23f, -0.05f, -0.70f, 42, 24, -72).set(GLOW, 0))
			.hand(0.76f, p -> p.right(0.23f, -0.20f, -0.62f, 46, 28, -24).set(RIGHT_GRIP + FIST, 0).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(TWIST, 0))
			.body(0.14f, p -> p.right(4f, -9.5f, -8f, 10, 20, -78).set(RIGHT_GRIP + FIST, 1).torso(0.12f, 0.05f, 0).set(HEAD_PITCH, 0.08f).set(SCALE, 1.3f))
			.body(0.26f, p -> p.right(3.6f, -3f, -10f, 20, 15, -84).torso(-0.05f, -0.02f, 0).set(LIFT, 0.03f).set(GLOW, 0.6f))
			.body(0.29f, p -> p.set(CHIP_R, 0).set(RIGHT_GRIP + FIST, 0.35f).set(RIGHT_GRIP + OPEN, 0.65f))
			.body(0.46f, p -> p.right(4f, 3f, -8.5f, 40, 15, -70).torso(-0.10f, -0.05f, 0).set(HEAD_PITCH, -0.16f).set(LEAN, -2).set(GLOW, 0))
			.body(0.76f, p -> p.right(4.4f, -5f, -8.4f, 25, 25, -30).torso(0, 0, 0).set(HEAD_PITCH, -0.03f).set(LEAN, 0).set(LIFT, 0).set(RIGHT_GRIP + FIST, 0).set(RIGHT_GRIP + OPEN, 0).set(CHIP_R, 1).set(SCALE, 1)).done();

	/** 회수: 손바닥을 펴서 칩을 끌어당기고 낚아챈다. */
	public static final CardMotion RECALL = motion(13f, 0.60f)
			.hand(0.24f, p -> p.right(0.20f, -0.07f, -0.78f, 36, 10, 150).set(RIGHT_GRIP + OPEN, 1).set(CHIP_R, 0).set(GLOW, 0.5f))
			.hand(0.56f, p -> p.right(0.21f, -0.08f, -0.74f, 40, 12, 156))
			.hand(0.64f, p -> p.right(0.25f, -0.17f, -0.60f, 20, 22, 110).set(RIGHT_GRIP + OPEN, 0).set(RIGHT_GRIP + FIST, 1).set(CHIP_R, 1))
			.hand(0.84f, p -> p.right(0.24f, -0.22f, -0.61f, 44, 28, 6).set(RIGHT_GRIP + FIST, 0).set(GLOW, 0))
			.body(0.24f, p -> p.right(4f, 0.5f, -11.5f, 30, 5, 150).set(RIGHT_GRIP + OPEN, 1).set(CHIP_R, 0).torso(-0.25f, 0, 0).set(LEAN, 3).set(STEP, 0.5f).set(SCALE, 1.3f))
			.body(0.56f, p -> p.right(4.2f, 0.8f, -10.8f, 34, 5, 156))
			.body(0.64f, p -> p.right(6.5f, -4.5f, -6f, 15, 20, 110).set(RIGHT_GRIP + OPEN, 0).set(RIGHT_GRIP + FIST, 1).set(CHIP_R, 1).torso(0.28f, 0, 0).set(LEAN, -2))
			.body(0.84f, p -> p.right(4.8f, -6.8f, -8f, 20, 26, 10).set(RIGHT_GRIP + FIST, 0).torso(0.04f, 0, 0).set(LEAN, 0).set(STEP, 0).set(SCALE, 1)).done();

	/** 올인: 두 손의 칩을 전부 하늘로 밀어 올린 뒤, 앞을 가리켜 터뜨린다. */
	public static final CardMotion ALL_IN = motion(34f, 0.24f)
			.hand(0.08f, p -> p.set(LEFT_OUT, 0).right(0.13f, -0.28f, -0.62f, 30, 24, -30).left(-0.13f, -0.28f, -0.62f, 30, -24, 30).set(RIGHT_GRIP + PINCH, 1).set(LEFT_GRIP + PINCH, 1).set(CHIP_L, 1).fans(30, 30).set(GLOW, 0.5f))
			.hand(0.20f, p -> p.right(0.20f, -0.04f, -0.72f, 62, 10, 0).left(-0.20f, -0.04f, -0.72f, 62, -10, 0).fans(110, 110).set(GLOW, 1))
			.hand(0.23f, p -> p.set(CHIP_R, 0).set(CHIP_L, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1).set(LEFT_GRIP + OPEN, 1))
			.hand(0.40f, p -> p.right(0.32f, 0.00f, -0.74f, 70, -6, 10).left(-0.32f, 0.00f, -0.74f, 70, 6, -10).fans(0, 0))
			.hand(0.48f, p -> p.right(0.34f, 0.02f, -0.60f, 60, 0, 20).left(-0.32f, -0.10f, -0.66f, 50, -10, 0))
			.hand(0.54f, p -> p.right(0.13f, -0.15f, -0.84f, 32, 8, -8).left(-0.30f, -0.24f, -0.62f, 20, -20, 10).set(RIGHT_GRIP + OPEN, 0.3f).set(RIGHT_GRIP + PINCH, 0.7f))
			.hand(0.78f, p -> p.right(0.14f, -0.16f, -0.82f, 34, 10, -8).set(GLOW, 0.2f).set(LEFT_OUT, 0.5f))
			.hand(0.92f, p -> p.right(0.225f, -0.23f, -0.61f, 48, 26, -6).set(LEFT_OUT, 1).set(CHIP_R, 1).set(GLOW, 0).set(RIGHT_GRIP + OPEN, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + OPEN, 0))
			.body(0.08f, p -> p.set(LEFT_OUT, 0).right(3f, -8.5f, -7.5f, 30, 20, -30).left(-3f, -8.5f, -7.5f, 30, -20, 30).set(RIGHT_GRIP + PINCH, 1).set(LEFT_GRIP + PINCH, 1).set(CHIP_L, 1).fans(30, 30).torso(0, 0.12f, 0).set(LEAN, 5).set(SCALE, 1.4f).set(GLOW, 0.5f))
			.body(0.20f, p -> p.right(5.5f, 7f, -6f, 70, 5, 0).left(-5.5f, 7f, -6f, 70, -5, 0).fans(110, 110).torso(0, -0.14f, 0).set(LEAN, -6).set(LIFT, 0.16f).set(HEAD_PITCH, -0.25f).set(GLOW, 1))
			.body(0.23f, p -> p.set(CHIP_R, 0).set(CHIP_L, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + PINCH, 0).set(RIGHT_GRIP + OPEN, 1).set(LEFT_GRIP + OPEN, 1))
			.body(0.40f, p -> p.right(9f, 8f, -2f, 80, -10, 0).left(-9f, 8f, -2f, 80, 10, 0).fans(0, 0).set(LIFT, 0.05f))
			.body(0.48f, p -> p.right(9f, 7f, 2f, 70, -10, 0).left(-7f, -4f, -6f, 40, -10, 0).torso(0.35f, -0.05f, 0).set(LIFT, 0))
			.body(0.54f, p -> p.right(3f, 0f, -13f, 0, 0, 0).left(-6f, -8f, -5f, 20, -20, 0).torso(-0.30f, 0.08f, 0).set(LEAN, 9).set(STEP, 1).set(HEAD_PITCH, 0).set(RIGHT_GRIP + OPEN, 0.3f).set(RIGHT_GRIP + PINCH, 0.7f))
			.body(0.78f, p -> p.right(3f, -0.3f, -12.6f, 2, 0, 0).set(LEFT_OUT, 0.5f).set(GLOW, 0.2f))
			.body(0.92f, p -> p.right(4.4f, -6.6f, -8.6f, 20, 24, -12).set(LEFT_OUT, 1).torso(0, 0, 0).set(LEAN, 0).set(STEP, 0).set(CHIP_R, 1).set(SCALE, 1).set(GLOW, 0).set(RIGHT_GRIP + OPEN, 0).set(RIGHT_GRIP + PINCH, 0).set(LEFT_GRIP + OPEN, 0)).done();

	private ChipMotions() {
	}

	private static CardMotion motion(float ticks, float impact) {
		return new CardMotion(ticks, impact, ChipPose.hands(), ChipPose.body());
	}

	/** 숨쉬기와 걸음의 관성. 달리면 손이 뒤로 처지고 좌우로 흔들린다. moving·sprint = 0~1, strafe = -1~1 */
	public static void idle(CardPose hands, CardPose body, float time, float moving, float sprint, float strafe, float vertical) {
		float breathe = (float) Math.sin(time * 0.09f), step = (float) Math.sin(time * 0.62f), sway = (float) Math.cos(time * 0.31f);
		hands.add(RY, breathe * 0.004f - 0.018f * sprint - 0.05f * vertical).add(RX, -0.030f * strafe + 0.010f * sway * moving).add(RZ, 0.030f * sprint).add(RROLL, breathe * 1.6f - 9f * strafe + 3f * step * moving).add(RPITCH, -7f * sprint + 2f * breathe + 10f * vertical);
		body.add(RY, breathe * 0.25f + step * 0.5f * moving).add(RZ, 0.8f * sprint).add(RROLL, 4f * breathe).add(TORSO_YAW, breathe * 0.012f).set(STANCE, 1 - moving);
	}
}
