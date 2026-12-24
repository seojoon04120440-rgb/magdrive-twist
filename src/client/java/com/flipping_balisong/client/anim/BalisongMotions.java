package com.flipping_balisong.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;

/** 팔과 몸의 동작표. 시간은 틱이고 Flips 의 대본과 같은 시계로 흐른다. */
public final class BalisongMotions {
	private BalisongMotions() {
	}

	/** 1인칭 기본: 손바닥 쪽이 이쪽을 보고 칼이 비스듬히 위로 선다. 도는 칼이 손 앞을 지나가 가리지 않는다. */
	public static CardPose hands() {
		return new CardPose().right(0.335f, -0.235f, -0.56f, 22, 50, -92).left(-0.30f, -0.34f, -0.60f, 30, -24, 40).set(LEFT_OUT, 1).set(SCALE, 1f);
	}

	/** 3인칭 기본. 왼팔은 바닐라에 맡긴다. */
	public static CardPose body() {
		return new CardPose().right(4.8f, -6.4f, -8.6f, 14, 42, -84).left(-5f, -7f, -7f, 20, -20, 30).set(LEFT_OUT, 1).set(SCALE, 1f);
	}

	/** 1타 (10틱, 타격 3): 오른쪽 어깨 옆에서 감았다가 왼쪽으로 긋는다. */
	public static final CardMotion Y2K = motion(10, 3)
			.hand(1.7f / 10, p -> p.right(0.42f, -0.15f, -0.52f, 26, 22, -84))
			.hand(3f / 10, p -> p.right(0.17f, -0.17f, -0.68f, 16, 66, -98).set(GLOW, 0.7f))
			.hand(4.2f / 10, p -> p.right(-0.06f, -0.22f, -0.60f, 8, 96, -112))
			.hand(7f / 10, p -> p.right(0.22f, -0.25f, -0.56f, 18, 64, -96).set(GLOW, 0))
			.body(1.7f / 10, p -> p.right(9f, -2f, -4.5f, 10, 5, -84).torso(0.42f, -0.02f, 0.03f).set(LEAN, -2).set(STEP, -0.4f))
			.body(3f / 10, p -> p.right(2f, -2.5f, -12f, 6, 60, -96).torso(-0.18f, 0.06f, -0.02f).set(LEAN, 7).set(STEP, 0.8f).set(GLOW, 0.7f))
			.body(4.2f / 10, p -> p.right(-6f, -4f, -9f, 4, 95, -110).torso(-0.52f, 0.05f, -0.05f).set(LEAN, 5))
			.body(7f / 10, p -> p.right(2.5f, -6f, -9f, 12, 60, -90).torso(-0.08f, 0, 0).set(LEAN, 0).set(STEP, 0.2f).set(GLOW, 0)).done();

	/** 2타 (10틱, 타격 3): 왼쪽 아래에서 오른쪽 위로 걷어 올린다. */
	public static final CardMotion CHAPLIN = motion(10, 3)
			.hand(1.8f / 10, p -> p.right(0.02f, -0.29f, -0.54f, 4, 88, -70))
			.hand(3f / 10, p -> p.right(0.24f, -0.15f, -0.70f, 30, 44, -96).set(GLOW, 0.7f))
			.hand(4.4f / 10, p -> p.right(0.44f, -0.01f, -0.58f, 44, 16, -112))
			.hand(7f / 10, p -> p.right(0.37f, -0.19f, -0.55f, 28, 44, -96).set(GLOW, 0))
			.body(1.8f / 10, p -> p.right(-4.5f, -8.5f, -7.5f, 0, 90, -70).torso(-0.46f, 0.10f, -0.03f).set(LEAN, 4).set(STEP, -0.2f))
			.body(3f / 10, p -> p.right(4f, -1.5f, -12f, 24, 40, -96).torso(0.10f, 0.02f, 0.02f).set(LEAN, 6).set(STEP, -0.8f).set(GLOW, 0.7f))
			.body(4.4f / 10, p -> p.right(11f, 4f, -6f, 40, 5, -110).torso(0.52f, -0.06f, 0.05f).set(LEAN, 1))
			.body(7f / 10, p -> p.right(6.5f, -4.5f, -8f, 18, 36, -92).torso(0.10f, 0, 0).set(LEAN, 0).set(STEP, -0.1f).set(GLOW, 0)).done();

	/** 3타 (15틱, 타격 5): 칼을 거꾸로 쥐고 들어 올렸다가 앞으로 파고들며 꽂고, 비틀어 뽑는다. */
	public static final CardMotion ICEPICK = motion(15, 5)
			.hand(1.6f / 15, p -> p.right(0.31f, -0.18f, -0.54f, 26, 46, -92))
			.hand(3.4f / 15, p -> p.right(0.34f, 0.04f, -0.47f, 34, 24, -94))
			.hand(5f / 15, p -> p.right(0.20f, -0.07f, -0.68f, 44, 50, -84).set(GLOW, 1))
			.hand(6.2f / 15, p -> p.right(0.21f, -0.09f, -0.66f, 42, 50, -86))
			.hand(8f / 15, p -> p.right(0.21f, -0.09f, -0.65f, 40, 50, -114).set(GLOW, 0.5f))
			.hand(11f / 15, p -> p.right(0.32f, -0.18f, -0.56f, 30, 46, -94).set(GLOW, 0))
			.body(1.6f / 15, p -> p.right(6f, -4f, -7f, 14, 36, -90).torso(0.16f, 0, 0).set(STEP, -0.3f))
			.body(3.4f / 15, p -> p.right(7.5f, 8f, -3f, 40, 10, -92).torso(0.46f, -0.12f, 0.05f).set(LEAN, -6).set(LIFT, 0.06f).set(STEP, 0.2f).set(HEAD_PITCH, -0.05f))
			.body(5f / 15, p -> p.right(2f, -2.5f, -13f, 60, 6, -92).torso(-0.34f, 0.16f, -0.03f).set(LEAN, 13).set(LIFT, -0.05f).set(STEP, 1.2f).set(GLOW, 1))
			.body(8f / 15, p -> p.right(2.4f, -3f, -12.4f, 58, 8, -120).torso(-0.30f, 0.14f, -0.03f).set(LEAN, 11).set(GLOW, 0.5f))
			.body(11f / 15, p -> p.right(5f, -5f, -8.6f, 20, 38, -90).torso(0, 0, 0).set(LEAN, 1).set(LIFT, 0).set(STEP, 0.2f).set(GLOW, 0).set(HEAD_PITCH, 0)).done();

	/** 패링 (12틱): 도는 칼을 눈앞으로 밀어 올린다. */
	public static final CardMotion GUARD = motion(12, 1.6f)
			.hand(1.6f / 12, p -> p.right(0.23f, -0.12f, -0.60f, 24, 50, -92).set(GLOW, 0.35f))
			.hand(8.4f / 12, p -> p.right(0.24f, -0.125f, -0.60f, 24, 50, -92))
			.body(1.6f / 12, p -> p.right(2.5f, 0.5f, -11f, 10, 45, -86).torso(-0.14f, -0.02f, 0).set(LEAN, -2).set(STEP, -0.5f).set(GLOW, 0.35f))
			.body(8.4f / 12, p -> p.right(2.6f, 0.4f, -11f, 10, 45, -86)).done();

	/** 받아 냄 (11틱): 충격에 밀렸다가 힘으로 쳐낸다. */
	public static final CardMotion CLASH = motion(11, 0.8f)
			.hand(0.8f / 11, p -> p.right(0.19f, -0.10f, -0.50f, 30, 62, -84).set(GLOW, 1))
			.hand(2.2f / 11, p -> p.right(0.21f, -0.12f, -0.55f, 26, 58, -88))
			.hand(4.4f / 11, p -> p.right(0.12f, -0.09f, -0.72f, 24, 70, -98))
			.hand(7.5f / 11, p -> p.right(0.33f, -0.17f, -0.57f, 26, 46, -92).set(GLOW, 0.4f))
			.body(0.8f / 11, p -> p.right(2f, 0f, -8.5f, 12, 55, -80).torso(0.12f, -0.10f, 0.03f).set(LEAN, -7).set(STEP, -0.9f).set(GLOW, 1))
			.body(4.4f / 11, p -> p.right(0f, 0.5f, -12.5f, 10, 65, -96).torso(-0.32f, 0.04f, 0).set(LEAN, 4).set(STEP, 0.4f))
			.body(7.5f / 11, p -> p.right(5.5f, -4.5f, -8.6f, 14, 40, -88).torso(0.04f, 0, 0).set(LEAN, 0).set(STEP, 0).set(GLOW, 0.4f)).done();

	/** 스냅 윕 (14틱, 발사 5): 접은 칼을 뒤로 뺐다가 채찍처럼 앞으로 편다. */
	public static final CardMotion WHIP = motion(14, 5)
			.hand(3.4f / 14, p -> p.right(0.43f, -0.09f, -0.46f, 40, 58, -88))
			.hand(5f / 14, p -> p.right(0.16f, -0.16f, -0.68f, 12, 52, -96).set(GLOW, 1))
			.hand(7f / 14, p -> p.right(0.17f, -0.17f, -0.66f, 14, 52, -96))
			.hand(10.5f / 14, p -> p.right(0.33f, -0.22f, -0.57f, 22, 48, -92).set(GLOW, 0))
			.body(3.4f / 14, p -> p.right(10f, 4f, -1f, 40, 40, -88).torso(0.62f, -0.10f, 0.05f).set(LEAN, -5).set(STEP, -0.6f))
			.body(5f / 14, p -> p.right(2.5f, -1f, -13f, 4, 14, -94).torso(-0.28f, 0.10f, -0.02f).set(LEAN, 10).set(STEP, 1.1f).set(GLOW, 1))
			.body(7f / 14, p -> p.right(2.7f, -1.3f, -12.4f, 6, 16, -94))
			.body(10.5f / 14, p -> p.right(5f, -5.6f, -8.8f, 12, 40, -88).torso(0, 0, 0).set(LEAN, 0).set(STEP, 0.1f).set(GLOW, 0)).done();

	/** 마감 바꾸기 (17.5틱): 칼을 눈앞으로 가져와 들여다본다. */
	public static final CardMotion SWAP = motion(17.5f, 7)
			.hand(5f / 17.5f, p -> p.right(0.22f, -0.15f, -0.50f, 24, 52, -92))
			.hand(12f / 17.5f, p -> p.right(0.23f, -0.16f, -0.50f, 24, 50, -92))
			.body(5f / 17.5f, p -> p.right(2.5f, -2.5f, -8.5f, 14, 50, -86).set(HEAD_PITCH, 0.14f))
			.body(12f / 17.5f, p -> p.right(2.7f, -2.7f, -8.5f, 14, 50, -86)).done();

	/** 블레이드 스톰 (39틱): 채플린으로 감아올리고, 3틱마다 좌우로 여섯 번 베며 돌다가 거꾸로 꽂는다. 타격 7, 10, 13, 16, 19, 22, 꽂기 28. */
	public static final CardMotion STORM = storm();

	private static CardMotion storm() {
		float t = 39;
		CardMotion m = motion(t, 28).hand(4.5f / t, p -> p.right(0.26f, -0.08f, -0.56f, 26, 48, -92).set(GLOW, 0.6f)).body(4.5f / t, p -> p.right(4f, 4f, -9f, 30, 30, -88).torso(0.30f, -0.10f, 0).set(LEAN, -4).set(LIFT, 0.05f).set(GLOW, 0.6f));
		for (int i = 0; i < 6; i++) {
			float at = 7 + i * 3;
			boolean left = i % 2 == 0;
			int turn = i;
			m.hand((at - 1.3f) / t, p -> p.right(left ? 0.40f : 0.00f, left ? -0.08f - 0.03f * turn : -0.26f + 0.02f * turn, -0.54f, left ? 34 : 6, left ? 20 : 88, left ? -84 : -72))
					.hand((at + 0.4f) / t, p -> p.right(left ? 0.06f : 0.34f, left ? -0.22f : -0.08f, -0.68f, left ? 10 : 36, left ? 82 : 30, left ? -106 : -104).set(GLOW, 1));
			m.body((at - 1.3f) / t, p -> p.right(left ? 9f : -4f, left ? 1f : -7f, -6f, 10, left ? 5 : 88, -84).set(LEAN, 5))
					.body((at + 0.4f) / t, p -> p.right(left ? -3f : 9f, left ? -4f : 2f, -10f, 10, left ? 85 : 15, -98).torso(left ? -0.45f : 0.45f, 0.06f, 0).set(SPIN, 120f * (turn + 1)).set(STEP, left ? 1f : -1f).set(GLOW, 1));
		}
		return m.hand(26f / t, p -> p.right(0.33f, 0.05f, -0.46f, 34, 24, -94)).hand(28f / t, p -> p.right(0.19f, -0.10f, -0.66f, 34, 50, -84)).hand(33f / t, p -> p.right(0.20f, -0.12f, -0.64f, 32, 50, -88).set(GLOW, 0.4f))
				.body(26f / t, p -> p.right(7f, 9f, -3f, 40, 10, -92).torso(0.4f, -0.16f, 0).set(LEAN, -8).set(LIFT, 0.22f).set(SPIN, 720)).body(28f / t, p -> p.right(2f, -8f, -11f, 20, 6, -92).torso(-0.2f, 0.34f, 0).set(LEAN, 16).set(LIFT, -0.12f).set(STEP, 1.4f)).body(33f / t, p -> p.right(2.2f, -8f, -10.6f, 20, 8, -92).set(GLOW, 0.4f)).done();
	}

	/** 가만히 있을 때의 숨쉬기, 걸을 때의 흔들림. */
	public static void idle(CardPose h, CardPose b, float now, float moving, float sprint, float strafe, float vertical) {
		float breath = (float) Math.sin(now * 0.075f), stride = (float) Math.sin(now * (0.52f + 0.16f * sprint)), pace = moving * (0.55f + 0.45f * sprint);
		h.add(RX, 0.004f * stride * pace - 0.022f * strafe).add(RY, 0.004f * breath - 0.008f * Math.abs(stride) * pace - 0.030f * vertical - 0.02f * sprint)
				.add(RROLL, 1.5f * breath + 3f * stride * pace + 7f * strafe).add(RYAW, 1.2f * (float) Math.sin(now * 0.048f) - 6f * strafe + 7f * sprint).add(RPITCH, 1.4f * (float) Math.cos(now * 0.06f) - 10f * vertical);
		b.set(STANCE, 1).add(RY, 0.18f * breath).add(RROLL, 2.5f * breath).set(TORSO_YAW, 0.02f * breath - 0.07f).set(HEAD_PITCH, 0.012f * breath);
	}

	private static CardMotion motion(float ticks, float hit) {
		return new CardMotion(ticks, hit / ticks, hands(), body());
	}
}
