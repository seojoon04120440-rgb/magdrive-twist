package com.trick_pen.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;

/** 팔과 몸의 동작표. 시간은 틱이고 Spins 의 대본과 같은 시계로 흐른다. */
public final class PenMotions {
	private PenMotions() {
	}

	/** 1인칭 기본: 손바닥이 이쪽을 보게 세워 손가락 사이로 도는 펜이 다 보인다. */
	public static CardPose hands() {
		return new CardPose().right(0.325f, -0.245f, -0.55f, 24, 48, -86).left(-0.30f, -0.34f, -0.60f, 30, -24, 40).set(LEFT_OUT, 1).set(SCALE, 1f);
	}

	/** 3인칭 기본. 왼팔은 바닐라에 맡긴다. */
	public static CardPose body() {
		return new CardPose().right(4.6f, -5.6f, -9.0f, 16, 40, -82).left(-5f, -7f, -7f, 20, -20, 30).set(LEFT_OUT, 1).set(SCALE, 1f);
	}

	/** 1타 (7틱, 타격 2): 오른쪽에서 왼쪽으로 짧게 긋는다. */
	public static final CardMotion PASS_THUMB = motion(7.1f, 2)
			.hand(0.9f / 7.1f, p -> p.right(0.38f, -0.18f, -0.50f, 26, 34, -78))
			.hand(2f / 7.1f, p -> p.right(0.17f, -0.17f, -0.66f, 18, 60, -92).set(GLOW, 0.5f))
			.hand(3.6f / 7.1f, p -> p.right(0.12f, -0.20f, -0.60f, 16, 66, -96).set(GLOW, 0.2f))
			.body(0.9f / 7.1f, p -> p.right(8f, -3f, -5.5f, 12, 15, -82).torso(0.26f, -0.02f, 0.02f).set(LEAN, -1).set(STEP, -0.2f))
			.body(2f / 7.1f, p -> p.right(1.5f, -2.8f, -11.8f, 8, 60, -92).torso(-0.16f, 0.05f, -0.02f).set(LEAN, 5).set(STEP, 0.6f).set(GLOW, 0.5f))
			.body(3.6f / 7.1f, p -> p.right(-1.5f, -3.6f, -10.6f, 8, 72, -98).torso(-0.28f, 0.03f, -0.03f).set(LEAN, 4)).done();

	/** 2타 (7틱, 타격 2): 왼쪽에서 오른쪽 위로 되돌려 긋는다. */
	public static final CardMotion PASS_SONIC = motion(7.1f, 2)
			.hand(0.8f / 7.1f, p -> p.right(0.08f, -0.25f, -0.55f, 12, 70, -80))
			.hand(2f / 7.1f, p -> p.right(0.27f, -0.13f, -0.66f, 28, 42, -92).set(GLOW, 0.5f))
			.hand(3.6f / 7.1f, p -> p.right(0.37f, -0.10f, -0.58f, 34, 28, -96).set(GLOW, 0.2f))
			.body(0.8f / 7.1f, p -> p.right(-2.5f, -6f, -8.6f, 6, 78, -78).torso(-0.26f, 0.05f, -0.02f).set(LEAN, 3).set(STEP, -0.1f))
			.body(2f / 7.1f, p -> p.right(4.5f, -1.5f, -11.8f, 18, 38, -94).torso(0.10f, 0.02f, 0.02f).set(LEAN, 5).set(STEP, -0.6f).set(GLOW, 0.5f))
			.body(3.6f / 7.1f, p -> p.right(8.5f, 0.8f, -8f, 30, 18, -100).torso(0.30f, -0.03f, 0.03f).set(LEAN, 2)).done();

	/** 3타 (7.5틱, 타격 2): 도는 펜을 앞으로 콕 찌른다. */
	public static final CardMotion PASS_CHARGE = motion(7.5f, 2)
			.hand(0.8f / 7.5f, p -> p.right(0.33f, -0.17f, -0.46f, 30, 40, -84))
			.hand(2f / 7.5f, p -> p.right(0.20f, -0.14f, -0.74f, 22, 50, -88).set(GLOW, 0.7f))
			.hand(3.4f / 7.5f, p -> p.right(0.22f, -0.16f, -0.70f, 22, 50, -88).set(GLOW, 0.3f))
			.body(0.8f / 7.5f, p -> p.right(6f, -2f, -5f, 20, 25, -84).torso(0.22f, -0.05f, 0.02f).set(LEAN, -2))
			.body(2f / 7.5f, p -> p.right(2f, -2f, -13f, 10, 20, -90).torso(-0.22f, 0.10f, 0).set(LEAN, 8).set(STEP, 0.9f).set(GLOW, 0.7f))
			.body(3.4f / 7.5f, p -> p.right(2.4f, -2.4f, -12f, 10, 24, -90).set(LEAN, 6)).done();

	/** 캐치 & 윕 (15틱, 잡기 4, 발사 6): 위로 띄운 펜을 낚아채 비스듬히 내리긋는다. */
	public static final CardMotion WHIP = motion(15, 6)
			.hand(1.5f / 15, p -> p.right(0.27f, -0.23f, -0.56f, 20, 50, -88))
			.hand(4f / 15, p -> p.right(0.34f, 0.00f, -0.50f, 36, 34, -84).set(GLOW, 0.5f))
			.hand(6f / 15, p -> p.right(0.15f, -0.19f, -0.72f, 8, 62, -108).set(GLOW, 1))
			.hand(8f / 15, p -> p.right(0.12f, -0.23f, -0.70f, 4, 66, -112))
			.hand(12f / 15, p -> p.right(0.30f, -0.24f, -0.56f, 22, 50, -88).set(GLOW, 0))
			.body(1.5f / 15, p -> p.right(4f, -5f, -9.5f, 14, 45, -84).torso(0.10f, 0.04f, 0).set(LEAN, 1))
			.body(4f / 15, p -> p.right(7.5f, 7f, -4f, 40, 15, -84).torso(0.48f, -0.12f, 0.05f).set(LEAN, -6).set(LIFT, 0.05f).set(STEP, -0.4f).set(HEAD_PITCH, -0.10f).set(GLOW, 0.5f))
			.body(6f / 15, p -> p.right(-2f, -3f, -12.5f, 0, 60, -108).torso(-0.42f, 0.14f, -0.05f).set(LEAN, 11).set(LIFT, -0.04f).set(STEP, 1.2f).set(HEAD_PITCH, 0).set(GLOW, 1))
			.body(8f / 15, p -> p.right(-4.5f, -5f, -10.5f, -4, 72, -112).torso(-0.55f, 0.12f, -0.05f).set(LEAN, 9))
			.body(12f / 15, p -> p.right(4f, -5.6f, -9f, 14, 42, -84).torso(0, 0, 0).set(LEAN, 0).set(LIFT, 0).set(STEP, 0.1f).set(GLOW, 0)).done();

	/** 가벼운 캐치 (10틱, 잡기 4). */
	public static final CardMotion CATCH = motion(10, 4)
			.hand(1.4f / 10, p -> p.right(0.29f, -0.25f, -0.56f, 20, 50, -88))
			.hand(4f / 10, p -> p.right(0.30f, -0.14f, -0.56f, 30, 44, -84).set(GLOW, 0.5f))
			.hand(6f / 10, p -> p.right(0.30f, -0.21f, -0.57f, 24, 48, -86))
			.body(1.4f / 10, p -> p.right(4f, -6f, -9.5f, 14, 45, -84))
			.body(4f / 10, p -> p.right(5f, -2.5f, -9f, 24, 38, -84).torso(0.08f, -0.03f, 0).set(GLOW, 0.5f))
			.body(6f / 10, p -> p.right(4.6f, -5f, -9.2f, 16, 40, -82)).done();

	/** 블링크 스핀 (10틱): 낮게 파고들며 펜을 앞세운다. */
	public static final CardMotion DASH = motion(10, 3)
			.hand(1.2f / 10, p -> p.right(0.24f, -0.17f, -0.62f, 20, 56, -90).set(GLOW, 0.8f))
			.hand(5.5f / 10, p -> p.right(0.22f, -0.16f, -0.66f, 18, 58, -92).set(GLOW, 0.8f))
			.body(1.2f / 10, p -> p.right(2f, -2f, -12.5f, 4, 55, -92).torso(-0.38f, 0.22f, -0.04f).set(LEAN, 20).set(LIFT, -0.10f).set(STEP, 1.6f).set(HEAD_PITCH, -0.18f).set(GLOW, 0.8f))
			.body(5.5f / 10, p -> p.right(2f, -2f, -12.2f, 4, 55, -92).set(LEAN, 17).set(GLOW, 0.6f)).done();

	/** 무게 추 바꾸기 (17틱): 눈앞에 세워 들고 돌려 끼운다. */
	public static final CardMotion SWAP = motion(17, 8)
			.hand(4f / 17, p -> p.right(0.20f, -0.18f, -0.52f, 22, 52, -88))
			.hand(8f / 17, p -> p.right(0.19f, -0.17f, -0.50f, 24, 52, -80).set(GLOW, 0.8f))
			.hand(11f / 17, p -> p.right(0.21f, -0.18f, -0.52f, 22, 52, -90).set(GLOW, 0.2f))
			.body(4f / 17, p -> p.right(2.5f, -2.5f, -8.5f, 14, 50, -86).set(HEAD_PITCH, 0.14f))
			.body(8f / 17, p -> p.right(2.3f, -2.2f, -8.3f, 16, 50, -78).set(GLOW, 0.8f))
			.body(11f / 17, p -> p.right(2.7f, -2.7f, -8.6f, 14, 50, -86).set(GLOW, 0.2f)).done();

	/** 잉크 스톰 (41틱): 몸을 돌리며 펜을 돌리다가 29에 낚아채 31에 내리긋는다. */
	public static final CardMotion STORM = storm();

	private static CardMotion storm() {
		float t = 41;
		CardMotion m = motion(t, 31).hand(4f / t, p -> p.right(0.22f, -0.14f, -0.62f, 22, 54, -90).set(GLOW, 0.8f)).body(4f / t, p -> p.right(4f, 2f, -10f, 24, 35, -88).torso(0.20f, -0.08f, 0).set(LEAN, -3).set(LIFT, 0.05f).set(GLOW, 0.8f));
		for (int i = 0; i < 8; i++) {
			float at = 5 + i * 2.6f;
			int k = i;
			m.hand(at / t, p -> p.right(0.22f + 0.10f * (float) Math.cos(k * 2.1), -0.14f + 0.06f * (float) Math.sin(k * 2.1), -0.64f, 22, 54 + 12 * (float) Math.sin(k * 1.4), -90).set(GLOW, 1));
			m.body(at / t, p -> p.right(8f, -1f + 3f * (float) Math.sin(k * 1.1), -7f, 14, 20, -90).torso(0.30f, 0, 0).set(SPIN, 90f * (k + 1)).set(LEAN, 4).set(STEP, k % 2 == 0 ? 0.8f : -0.8f).set(GLOW, 1));
		}
		return m.hand(29f / t, p -> p.right(0.33f, -0.01f, -0.52f, 34, 34, -84)).hand(31f / t, p -> p.right(0.14f, -0.20f, -0.72f, 6, 64, -110)).hand(35f / t, p -> p.right(0.13f, -0.22f, -0.70f, 5, 66, -110).set(GLOW, 0.4f))
				.body(28.6f / t, p -> p.right(7f, 9f, -3f, 40, 10, -86).torso(0.45f, -0.14f, 0).set(SPIN, 720).set(LEAN, -8).set(LIFT, 0.18f)).body(31f / t, p -> p.right(-1f, -7f, -11.5f, 4, 40, -108).torso(-0.4f, 0.28f, 0).set(LEAN, 16).set(LIFT, -0.12f).set(STEP, 1.4f)).body(35f / t, p -> p.right(-1f, -7f, -11.2f, 4, 42, -108).set(GLOW, 0.4f)).done();
	}

	/** 가만히 있을 때의 숨쉬기, 걸을 때의 흔들림. 회전수가 높으면 손목이 잘게 떤다. */
	public static void idle(CardPose h, CardPose b, float now, float moving, float sprint, float strafe, float vertical, float rpm) {
		float breath = (float) Math.sin(now * 0.075f), stride = (float) Math.sin(now * (0.52f + 0.16f * sprint)), pace = moving * (0.55f + 0.45f * sprint), buzz = rpm * rpm;
		h.add(RX, 0.004f * stride * pace - 0.022f * strafe + 0.0016f * buzz * (float) Math.sin(now * 2.9f)).add(RY, 0.004f * breath - 0.008f * Math.abs(stride) * pace - 0.030f * vertical - 0.02f * sprint + 0.0016f * buzz * (float) Math.cos(now * 3.3f))
				.add(RROLL, 1.5f * breath + 3f * stride * pace + 7f * strafe).add(RYAW, 1.2f * (float) Math.sin(now * 0.048f) - 6f * strafe + 7f * sprint).add(RPITCH, 1.4f * (float) Math.cos(now * 0.06f) - 10f * vertical);
		b.set(STANCE, 1).add(RY, 0.18f * breath).add(RROLL, 2.5f * breath).set(TORSO_YAW, 0.02f * breath - 0.07f).set(HEAD_PITCH, 0.012f * breath);
	}

	private static CardMotion motion(float ticks, float hit) {
		return new CardMotion(ticks, hit / ticks, hands(), body());
	}
}
