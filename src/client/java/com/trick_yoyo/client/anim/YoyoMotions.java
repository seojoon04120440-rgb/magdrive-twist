package com.trick_yoyo.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;
import static com.trick_yoyo.client.anim.YoyoPose.*;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;

/**
 * 요요 동작표. 진짜 요요의 순서를 지킨다: 감아 쥐고 → 손목으로 뿌리고 → 줄이 끝까지 풀리면 손가락으로 당기고 → 손바닥으로 받는다.
 * 시간은 YoyoConfig 의 틱 수와 한 틱도 어긋나지 않게 맞춰 두었다. 요요가 손을 떠나는 순간이 곧 날아가기 시작하는 순간이다.
 */
public final class YoyoMotions {
	/** 1타 포워드 패스 (2 + 9 + 3틱): 어깨 옆에서 앞으로 밀어 던지고, 줄 끝에서 손목을 채어 되받는다. */
	public static final CardMotion PASS = motion(14f, 2f / 14f)
			.hand(1.5f / 14, p -> p.right(0.29f, -0.17f, -0.46f, 62, 24, 118).set(RIGHT_GRIP + PALM, 1))
			.hand(2f / 14, p -> p.right(0.19f, -0.16f, -0.66f, 34, 12, 150))
			.hand(2.4f / 14, p -> p.set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.hand(4.2f / 14, p -> p.right(0.21f, -0.23f, -0.72f, 34, 12, 40))
			.hand(6.4f / 14, p -> p.right(0.22f, -0.24f, -0.70f, 38, 12, 14))
			.hand(8f / 14, p -> p.right(0.26f, -0.18f, -0.58f, 52, 14, 30))
			.hand(10.2f / 14, p -> p.right(0.20f, -0.17f, -0.70f, 40, 12, 140).set(RIGHT_GRIP + OUT, 0.4f).set(RIGHT_GRIP + PALM, 0.6f))
			.hand(11f / 14, p -> p.right(0.23f, -0.23f, -0.58f, 28, 16, 150).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1))
			.hand(12.4f / 14, p -> p.right(0.23f, -0.28f, -0.57f, 32, 20, 154).set(RIGHT_GRIP + PALM, 0.3f))
			.body(1.5f / 14, p -> p.right(7f, -1f, -3.5f, 60, 20, 118).set(RIGHT_GRIP + PALM, 1).torso(0.42f, -0.04f, 0.04f).set(LEAN, -3).set(STEP, -0.5f))
			.body(2.4f / 14, p -> p.right(4.5f, -1.5f, -10.5f, 10, 5, 130).torso(-0.10f, 0.05f, 0).set(LEAN, 5).set(STEP, 0.7f).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.body(4.2f / 14, p -> p.right(2.5f, -0.5f, -13f, 0, 0, 40).torso(-0.38f, 0.06f, -0.03f).set(LEAN, 8).set(STEP, 1f))
			.body(8f / 14, p -> p.right(6f, 1f, -8f, 30, 10, 30).torso(0.16f, -0.02f, 0).set(LEAN, 1).set(STEP, 0.4f))
			.body(11f / 14, p -> p.right(5f, -5f, -8f, 30, 15, 150).torso(0.10f, 0.03f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEAN, -1).set(STEP, 0.1f)).done();

	/** 2타 사이드 스로우 (2 + 11 + 3틱): 오른쪽에서 팔을 크게 휘둘러 줄로 앞을 쓸어 낸다. */
	public static final CardMotion SWEEP = motion(16f, 2f / 16f)
			.hand(1.6f / 16, p -> p.right(0.36f, -0.19f, -0.52f, 40, -20, 120).set(RIGHT_GRIP + PALM, 1))
			.hand(2.4f / 16, p -> p.right(0.34f, -0.17f, -0.62f, 34, -16, 50).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.hand(6.5f / 16, p -> p.right(0.12f, -0.16f, -0.72f, 30, 14, 16))
			.hand(9.6f / 16, p -> p.right(-0.05f, -0.17f, -0.66f, 28, 48, 6))
			.hand(11.6f / 16, p -> p.right(0.08f, -0.13f, -0.64f, 30, 34, 90).set(RIGHT_GRIP + OUT, 0.5f).set(RIGHT_GRIP + PALM, 0.5f))
			.hand(13f / 16, p -> p.right(0.18f, -0.23f, -0.58f, 28, 26, 150).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1))
			.hand(14.6f / 16, p -> p.right(0.21f, -0.28f, -0.58f, 32, 22, 154).set(RIGHT_GRIP + PALM, 0.3f))
			.body(1.6f / 16, p -> p.right(12f, -2f, -1f, 10, -50, 90).set(RIGHT_GRIP + PALM, 1).torso(0.66f, -0.04f, 0.06f).set(LEAN, -2).set(STEP, 0.6f))
			.body(2.4f / 16, p -> p.right(12f, -1f, -5f, 0, -40, 50).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.body(6.5f / 16, p -> p.right(3f, -0.5f, -13f, 0, 0, 10).torso(-0.05f, 0.05f, 0).set(LEAN, 6).set(STEP, 0))
			.body(9.6f / 16, p -> p.right(-6f, -1f, -9.5f, 0, 50, 0).torso(-0.62f, 0.04f, -0.06f).set(LEAN, 4).set(STEP, -0.9f))
			.body(13f / 16, p -> p.right(3f, -5.5f, -8.5f, 30, 20, 150).torso(-0.12f, 0.02f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEAN, 0).set(STEP, -0.2f)).done();

	/** 3타 브레이크어웨이 (3 + 14 + 3틱): 등 뒤로 떨어뜨렸다가 머리 위를 넘겨 내려찍는다. 찍는 순간은 10.8틱. */
	public static final CardMotion BREAK = motion(20f, 10.8f / 20f)
			.hand(2.4f / 20, p -> p.right(0.30f, -0.24f, -0.50f, 20, 6, 90).set(RIGHT_GRIP + PALM, 1))
			.hand(3.3f / 20, p -> p.right(0.34f, -0.30f, -0.44f, 10, 0, 40).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.hand(7.4f / 20, p -> p.right(0.27f, 0.04f, -0.52f, 84, 2, 0))
			.hand(9.2f / 20, p -> p.right(0.17f, 0.09f, -0.72f, 58, 2, -6))
			.hand(10.8f / 20, p -> p.right(0.11f, -0.27f, -0.76f, 22, 8, -8).set(GLOW, 1))
			.hand(12.6f / 20, p -> p.right(0.12f, -0.26f, -0.74f, 26, 10, 0).set(GLOW, 0.3f))
			.hand(15.4f / 20, p -> p.right(0.24f, -0.10f, -0.62f, 40, 12, 80).set(RIGHT_GRIP + OUT, 0.5f).set(RIGHT_GRIP + PALM, 0.5f).set(GLOW, 0))
			.hand(17f / 20, p -> p.right(0.23f, -0.24f, -0.57f, 28, 18, 150).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1))
			.hand(18.6f / 20, p -> p.right(0.22f, -0.28f, -0.58f, 33, 20, 153).set(RIGHT_GRIP + PALM, 0.3f))
			.body(2.4f / 20, p -> p.right(8f, -11f, 1f, 0, 0, 60).set(RIGHT_GRIP + PALM, 1).torso(0.36f, 0.14f, 0.03f).set(LEAN, 6).set(STEP, -0.6f).set(LIFT, -0.03f))
			.body(3.3f / 20, p -> p.right(8f, -10f, 4f, 0, 0, 30).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.body(7.4f / 20, p -> p.right(7f, 9f, 2f, 80, 0, 0).torso(0.24f, -0.20f, 0).set(LEAN, -9).set(LIFT, 0.20f).set(HEAD_PITCH, -0.12f).set(STEP, 0.4f))
			.body(9.2f / 20, p -> p.right(4f, 9f, -7f, 50, 0, 0).torso(0, -0.08f, 0).set(LEAN, 0).set(LIFT, 0.14f))
			.body(10.8f / 20, p -> p.right(2f, -4f, -12.5f, -20, 0, 0).torso(-0.22f, 0.26f, 0).set(LEAN, 14).set(LIFT, 0).set(HEAD_PITCH, 0.12f).set(STEP, 1.1f).set(GLOW, 1))
			.body(12.6f / 20, p -> p.right(2.4f, -4.6f, -12f, -14, 0, 10).torso(-0.18f, 0.22f, 0).set(LEAN, 12).set(GLOW, 0.3f))
			.body(17f / 20, p -> p.right(5f, -5f, -8f, 30, 15, 150).torso(0.10f, 0.02f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEAN, -1).set(HEAD_PITCH, 0).set(STEP, 0.2f).set(GLOW, 0)).done();

	/** 슬립 던지기 (3틱에 손을 떠나 그대로 멈춘다): 손등을 위로 하고 아래로 뿌린다. */
	public static final CardMotion THROW = motion(8f, 3f / 8f)
			.hand(2.2f / 8, p -> p.right(0.25f, 0.00f, -0.54f, 74, 14, 150).set(RIGHT_GRIP + PALM, 1))
			.hand(3f / 8, p -> p.right(0.21f, -0.15f, -0.66f, 34, 14, 60))
			.hand(3.5f / 8, p -> p.set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.hand(5f / 8, p -> p.right(0.21f, -0.27f, -0.66f, 22, 18, 0))
			.hand(1f, p -> hold(p))
			.body(2.2f / 8, p -> p.right(6f, 5f, -5f, 70, 10, 150).set(RIGHT_GRIP + PALM, 1).torso(0.20f, -0.10f, 0).set(LEAN, -3))
			.body(3.5f / 8, p -> p.right(4f, -5f, -11f, 0, 5, 40).torso(-0.10f, 0.12f, 0).set(LEAN, 6).set(STEP, 0.6f).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.body(1f, p -> holdBody(p).torso(-0.04f, 0.03f, 0).set(LEAN, 2).set(STEP, 0.4f)).build();

	/** 바인드 (7틱에 손에 감긴다): 줄을 손가락으로 채어 올리고 손바닥으로 낚아챈다. */
	public static final CardMotion BIND = new CardMotion(11f, 7f / 11f, hold(YoyoPose.hands()), holdBody(YoyoPose.body()))
			.hand(1.4f / 11, p -> p.right(0.21f, -0.26f, -0.66f, 24, 18, -8))
			.hand(3.2f / 11, p -> p.right(0.26f, -0.02f, -0.52f, 58, 14, 10).set(GLOW, 0.5f))
			.hand(6f / 11, p -> p.right(0.20f, -0.14f, -0.70f, 40, 12, 140).set(RIGHT_GRIP + OUT, 0.4f).set(RIGHT_GRIP + PALM, 0.6f))
			.hand(7f / 11, p -> p.right(0.24f, -0.25f, -0.54f, 26, 18, 150).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1))
			.hand(8.6f / 11, p -> p.right(0.23f, -0.27f, -0.57f, 32, 20, 153).set(RIGHT_GRIP + PALM, 0.4f).set(GLOW, 0))
			.hand(1f, p -> copy(p, YoyoPose.hands()))
			.body(1.4f / 11, p -> p.right(4.6f, -4.6f, -11f, -5, 8, -10).set(LEAN, 4))
			.body(3.2f / 11, p -> p.right(7f, 4f, -4f, 55, 10, 10).torso(0.34f, -0.08f, 0.03f).set(LEAN, -5).set(STEP, 0.5f))
			.body(7f / 11, p -> p.right(5f, -5f, -7.6f, 30, 15, 150).torso(0.12f, 0.03f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEAN, 0).set(STEP, 0.1f))
			.body(1f, p -> copy(p, YoyoPose.body()).set(STANCE, 1)).build();

	/** 루핑 (3 + 26 + 3틱): 머리 위에서 줄을 돌려 둘레를 감는다. 손의 원운동은 ClientYoyo 가 얹는다. */
	public static final CardMotion LOOP = motion(32f, 3f / 32f)
			.hand(2.2f / 32, p -> p.right(0.33f, -0.24f, -0.52f, 10, -10, 80).set(RIGHT_GRIP + PALM, 1))
			.hand(3.4f / 32, p -> p.right(0.26f, -0.06f, -0.62f, 40, 4, 20).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.hand(7f / 32, p -> p.right(0.17f, 0.05f, -0.62f, 72, 8, -6).set(GLOW, 0.4f))
			.hand(24f / 32, p -> p.right(0.17f, 0.05f, -0.62f, 72, 8, -6))
			.hand(28f / 32, p -> p.right(0.22f, -0.12f, -0.64f, 40, 12, 110).set(RIGHT_GRIP + OUT, 0.4f).set(RIGHT_GRIP + PALM, 0.6f).set(GLOW, 0))
			.hand(29f / 32, p -> p.right(0.23f, -0.24f, -0.57f, 28, 18, 150).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1))
			.hand(30.8f / 32, p -> p.right(0.22f, -0.28f, -0.58f, 33, 20, 153).set(RIGHT_GRIP + PALM, 0.3f))
			.body(2.2f / 32, p -> p.right(11f, -6f, -2f, 0, -30, 80).set(RIGHT_GRIP + PALM, 1).torso(0.50f, 0.06f, 0.04f).set(LEAN, 3).set(STEP, 0.4f))
			.body(3.4f / 32, p -> p.right(9f, 0f, -6f, 20, -10, 20).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1))
			.body(7f / 32, p -> p.right(3.5f, 10f, -3f, 80, 0, 0).torso(0.05f, -0.06f, 0).set(LEAN, -2).set(LIFT, 0.04f).set(STEP, 0.7f).set(GLOW, 0.4f))
			.body(24f / 32, p -> p.right(3.5f, 10f, -3f, 80, 0, 0))
			.body(29f / 32, p -> p.right(5f, -5f, -8f, 30, 15, 150).torso(0.06f, 0.02f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEAN, 0).set(LIFT, 0).set(STEP, 0.1f).set(GLOW, 0)).done();

	/** 스트링 스타 (40틱): 두 손가락에 줄을 걸어 별을 만들고, 조였다가 양손을 벌리며 끊듯 바인드한다. */
	public static final CardMotion STAR_BIND = motion(40f, 31f / 40f)
			.hand(3f / 40, p -> p.right(0.27f, 0.00f, -0.50f, 74, 14, 150).set(RIGHT_GRIP + PALM, 1))
			.hand(5f / 40, p -> p.right(0.17f, -0.20f, -0.68f, 30, 14, 50).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1).set(LEFT_OUT, 0.6f).set(GLOW, 0.4f))
			.hand(7f / 40, p -> p.right(0.190f, -0.20f, -0.58f, 68, 0, 172).left(-0.190f, -0.20f, -0.58f, 68, 0, -172).set(LEFT_OUT, 0).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + STRING, 1).set(LEFT_GRIP + STRING, 1).set(YoyoPose.STAR, 0))
			.hand(22f / 40, p -> p.right(0.205f, -0.18f, -0.58f, 72, 0, 174).left(-0.205f, -0.18f, -0.58f, 72, 0, -174).set(YoyoPose.STAR, 5))
			.hand(29f / 40, p -> p.right(0.225f, -0.17f, -0.55f, 74, 0, 176).left(-0.225f, -0.17f, -0.55f, 74, 0, -176).set(YoyoPose.STAR, 6).set(GLOW, 1))
			.hand(31f / 40, p -> p.right(0.36f, -0.15f, -0.52f, 66, -16, 170).left(-0.36f, -0.15f, -0.52f, 66, 16, -170))
			.hand(31.4f / 40, p -> p.set(YoyoPose.STAR, 0).set(RIGHT_GRIP + STRING, 0).set(LEFT_GRIP + STRING, 0).set(RIGHT_GRIP + OUT, 1).set(LEFT_GRIP + 1, 1))
			.hand(35f / 40, p -> p.right(0.26f, -0.12f, -0.62f, 40, 12, 120).left(-0.40f, -0.34f, -0.55f, 30, -20, 30).set(LEFT_OUT, 0.5f).set(GLOW, 0.2f).set(RIGHT_GRIP + OUT, 0.3f).set(RIGHT_GRIP + PALM, 0.7f))
			.hand(37f / 40, p -> p.right(0.23f, -0.25f, -0.56f, 28, 18, 150).set(LEFT_OUT, 1).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEFT_GRIP + 1, 0).set(GLOW, 0))
			.body(3f / 40, p -> p.right(6f, 6f, -4f, 70, 10, 150).set(RIGHT_GRIP + PALM, 1).torso(0.30f, -0.12f, 0).set(LEAN, -4))
			.body(5f / 40, p -> p.right(3f, -5f, -11.5f, 0, 5, 40).torso(-0.16f, 0.16f, 0).set(LEAN, 9).set(STEP, 0.8f).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1).set(LEFT_OUT, 0.6f))
			.body(7f / 40, p -> p.right(5f, -3.5f, -8.5f, 66, 0, 172).left(-5f, -3.5f, -8.5f, 66, 0, -172).set(LEFT_OUT, 0).torso(0, -0.04f, 0).set(LEAN, -1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + STRING, 1).set(LEFT_GRIP + STRING, 1).set(YoyoPose.STAR, 0).set(LIFT, 0.03f))
			.body(22f / 40, p -> p.right(5.6f, -2.5f, -8.5f, 70, 0, 174).left(-5.6f, -2.5f, -8.5f, 70, 0, -174).set(YoyoPose.STAR, 5).set(LIFT, 0.10f))
			.body(29f / 40, p -> p.right(6.6f, -1.5f, -8f, 72, 0, 176).left(-6.6f, -1.5f, -8f, 72, 0, -176).torso(0, -0.14f, 0).set(YoyoPose.STAR, 6).set(LIFT, 0.16f).set(LEAN, -4).set(GLOW, 1))
			.body(31f / 40, p -> p.right(11f, -1.5f, -5f, 66, -16, 170).left(-11f, -1.5f, -5f, 66, 16, -170).torso(0, 0.10f, 0).set(LIFT, 0).set(LEAN, 6).set(STEP, 1))
			.body(31.4f / 40, p -> p.set(YoyoPose.STAR, 0).set(RIGHT_GRIP + STRING, 0).set(LEFT_GRIP + STRING, 0).set(RIGHT_GRIP + OUT, 1).set(LEFT_GRIP + 1, 1))
			.body(37f / 40, p -> p.right(5f, -5f, -8f, 30, 15, 150).left(-6f, -9f, -4f, 20, -20, 20).set(LEFT_OUT, 1).torso(0.06f, 0.02f, 0).set(HELD, 1).set(RIGHT_GRIP + OUT, 0).set(RIGHT_GRIP + PALM, 1).set(LEFT_GRIP + 1, 0).set(LEAN, 0).set(STEP, 0.1f).set(GLOW, 0)).done();

	private YoyoMotions() {
	}

	private static CardMotion motion(float ticks, float impact) {
		return new CardMotion(ticks, impact, YoyoPose.hands(), YoyoPose.body());
	}

	private static CardPose copy(CardPose to, CardPose from) {
		System.arraycopy(from.v, 0, to.v, 0, COUNT);
		return to;
	}

	/** 줄을 잡고 있는 동안: 요요의 떨림이 손끝까지 올라온다. prop = 왼손 검지가 줄을 받치는 정도 */
	public static void holding(CardPose hands, CardPose body, float time, float prop, float shake) {
		float sway = (float) Math.sin(time * 0.10f), buzz = (float) Math.sin(time * 5.1f) * shake;
		hands.add(RX, 0.006f * sway).add(RY, 0.006f * (float) Math.cos(time * 0.13f) + 0.0016f * buzz).add(RROLL, 2f * sway).add(RPITCH, 0.6f * buzz);
		body.add(RY, 0.3f * sway).set(STANCE, 1);
		if (prop > 0f) {
			// 왼손 검지 하나로 줄을 받쳐 삼각형을 만든다 (트래피즈의 시작 모양)
			hands.left(-0.09f, -0.225f + 0.004f * sway, -0.66f, 34, -30, 14).set(LEFT_OUT, 1 - prop).set(LEFT_GRIP + POINT, 1);
			body.left(-3f, -4.2f, -11f, 10, -30, 20).set(LEFT_OUT, 1 - prop).set(LEFT_GRIP + POINT, 1);
		}
	}

	/** 숨쉬기와 걸음의 관성. */
	public static void idle(CardPose hands, CardPose body, float time, float moving, float sprint, float strafe, float vertical) {
		float breathe = (float) Math.sin(time * 0.09f), step = (float) Math.sin(time * 0.62f);
		hands.add(RY, breathe * 0.004f - 0.018f * sprint - 0.05f * vertical).add(RX, -0.028f * strafe).add(RZ, 0.03f * sprint).add(RROLL, breathe * 1.6f - 8f * strafe + 2.4f * step * moving).add(RPITCH, -6f * sprint + 2f * breathe + 10f * vertical);
		body.add(RY, breathe * 0.25f + step * 0.5f * moving).add(RZ, 0.8f * sprint).add(RROLL, 4f * breathe).add(TORSO_YAW, breathe * 0.012f).set(STANCE, 1 - moving);
	}

	/** 가만히 서 있을 때 가끔 하는 그래비티 풀: 손을 들어 요요를 떨어뜨렸다가 되받는다. t = 0~1 */
	public static void gravityPull(CardPose hands, CardPose body, float t) {
		float in = smooth(t / 0.16f) * smooth((1 - t) / 0.12f), drop = t < 0.16f ? 0 : t < 0.42f ? (float) Math.pow((t - 0.16f) / 0.26f, 2) : t < 0.66f ? 1 - 0.05f * (float) Math.sin((t - 0.42f) / 0.24f * 9) * (0.66f - t) / 0.24f : 1 - (float) Math.pow(Math.min(1, (t - 0.66f) / 0.20f), 1.6);
		CardPose raised = hands.copy().right(0.22f, -0.035f, -0.62f, 34, 34, 10);
		raised.set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1);
		hands.mix(raised, in).set(DROP, Math.max(0, drop) * 2.7f);
		CardPose up = body.copy().right(4.6f, -2.5f, -9.5f, 15, 10, 30);
		up.set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + OUT, 1);
		body.mix(up, in).set(DROP, Math.max(0, drop) * 4.2f);
	}

	private static float smooth(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t * t * (3 - 2 * t);
	}
}
