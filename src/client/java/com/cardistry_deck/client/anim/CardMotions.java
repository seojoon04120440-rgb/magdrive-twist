package com.cardistry_deck.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;

/**
 * 동작표. 카디스트리 영상에서 본 원칙을 따른다.
 * <ul>
 * <li>덱은 늘 두 손 사이에 있다. 한 손이 움직이면 다른 손이 받을 준비를 한다.
 * <li>묶음은 멈추지 않고 원을 그린다. 벌어질 때 빠르고, 맞물리기 직전에 느려졌다가 딱 붙는다.
 * <li>스프링은 위 손이 덱을 활처럼 휘어 튕기고, 아래 손이 손바닥을 오목하게 해서 받는다.
 * </ul>
 */
public final class CardMotions {
	/** 1타 오버핸드 팬: 덱을 통째로 넘겨 쥐고 커다란 부채로 펼치며 오른쪽 아래에서 왼쪽 위로 벤다. */
	public static final CardMotion OVERHAND_FAN = new CardMotion(11f, 0.40f)
			.hand(0.10f, p -> p.set(SPLIT, 1))
			.hand(0.20f, p -> p.right(0.40f, -0.30f, -0.66f, -30, -34, -62).grips(BASE, FAN).fans(0, 18).set(LEFT_OUT, 0.75f))
			.hand(0.40f, p -> p.right(0.10f, -0.13f, -0.92f, -10, -4, 6).fans(0, 150).set(LEFT_OUT, 1).set(GLOW, 0.35f))
			.hand(0.56f, p -> p.right(-0.36f, 0.03f, -0.84f, -4, 30, 66).fans(0, 172))
			.hand(0.70f, p -> p.right(-0.34f, 0.00f, -0.82f, -8, 26, 60).fans(0, 150).set(GLOW, 0.1f))
			.hand(0.88f, p -> p.right(-0.03f, -0.24f, -0.80f, -40, 6, 14).fans(0, 0).grips(BASE, BASE).set(LEFT_OUT, 0.1f).set(GLOW, 0))
			.body(0.10f, p -> p.set(SPLIT, 1))
			.body(0.20f, p -> p.right(9.5f, -11f, -1.5f, -20, -60, -70).grips(BASE, FAN).fans(0, 20).left(-6, -7, -6, -50, 0, 0).torso(0.62f, 0, 0.10f).set(LEAN, -3).set(STEP, -0.5f).set(SCALE, 1.2f))
			.body(0.40f, p -> p.right(2f, -4f, -11f, -10, 0, 5).fans(0, 150).left(-7, -9, -2, -50, 0, 0).torso(-0.05f, 0, 0).set(LEAN, 6).set(STEP, 1).set(SCALE, 1.75f).set(GLOW, 0.5f))
			.body(0.56f, p -> p.right(-9f, 2.5f, -7f, 0, 50, 70).fans(0, 172).left(-8, -11, 4, -50, 0, 0).torso(-0.68f, 0, -0.10f).set(LEAN, 5))
			.body(0.70f, p -> p.right(-8.4f, 2f, -6.6f, 0, 46, 64).fans(0, 150).torso(-0.60f, 0, -0.08f).set(SCALE, 1.6f).set(GLOW, 0.2f))
			.body(0.88f, p -> p.right(0, -5.4f, -8.2f, -45, 6, 12).left(-1, -6.4f, -8, -50, 6, 8).fans(0, 0).grips(BASE, BASE).torso(-0.1f, 0, 0).set(LEAN, 1).set(STEP, 0.2f).set(SCALE, 1.05f).set(GLOW, 0)).done();

	/** 2타 패킷 크로스: 반씩 나눠 쥔 두 부채를 엇갈렸다가 X 자로 벌린다. 타격은 두 번이다. 앞면이 이쪽을 본다. */
	public static final CardMotion PACKET_CROSS = new CardMotion(13f, 0.32f)
			.hand(0.08f, p -> p.set(SPLIT, 0.5f))
			.hand(0.20f, p -> p.right(-0.26f, -0.20f, -0.70f, -14, 150, 28).left(0.24f, -0.28f, -0.76f, -14, 210, -28).grips(FACE, FACE).fans(26, 26))
			.hand(0.32f, p -> p.right(0.10f, -0.09f, -0.92f, -4, 180, -6).fans(40, 118).set(GLOW, 0.35f))
			.hand(0.44f, p -> p.right(0.46f, 0.02f, -0.82f, -4, 206, -44).fans(80, 128))
			.hand(0.54f, p -> p.left(-0.10f, -0.09f, -0.92f, -4, 180, 6).fans(118, 124))
			.hand(0.66f, p -> p.left(-0.46f, 0.02f, -0.82f, -4, 154, 44).fans(128, 120))
			.hand(0.76f, p -> p.right(0.43f, 0.00f, -0.81f, -8, 204, -40).left(-0.43f, 0.00f, -0.81f, -8, 156, 40).fans(116, 116).set(GLOW, 0.1f))
			.hand(0.92f, p -> p.right(0.03f, -0.25f, -0.80f, -40, 20, 6).left(-0.03f, -0.25f, -0.80f, -40, 0, 8).fans(0, 0).grips(BASE, BASE).set(GLOW, 0))
			.body(0.08f, p -> p.set(SPLIT, 0.5f))
			.body(0.20f, p -> p.right(-4.5f, -4f, -7f, -10, 150, 30).left(4.5f, -5.5f, -8f, -10, 210, -30).grips(FACE, FACE).fans(26, 26).torso(0, 0.10f, 0).set(LEAN, 3).set(SCALE, 1.25f))
			.body(0.32f, p -> p.right(3f, -2f, -11f, 0, 180, -6).fans(40, 118).torso(0.25f, 0.02f, 0).set(STEP, -0.8f).set(LEAN, 5).set(SCALE, 1.6f).set(GLOW, 0.5f))
			.body(0.44f, p -> p.right(12f, 0.5f, -5f, 0, 215, -50).fans(80, 128).torso(0.40f, 0, 0.05f))
			.body(0.54f, p -> p.left(-3f, -2f, -11f, 0, 180, 6).fans(118, 124).torso(-0.10f, 0, 0).set(STEP, 0.6f))
			.body(0.66f, p -> p.left(-12f, 0.5f, -5f, 0, 145, 50).fans(128, 120).torso(-0.12f, -0.06f, -0.03f).set(LEAN, 2))
			.body(0.76f, p -> p.fans(116, 116).set(GLOW, 0.2f).set(SCALE, 1.5f))
			.body(0.92f, p -> p.right(0.6f, -6f, -8.3f, -50, 15, 6).left(-0.6f, -6f, -8.3f, -50, 0, 8).fans(0, 0).grips(BASE, BASE).torso(0, 0, 0).set(LEAN, 0).set(STEP, 0).set(SCALE, 1.05f).set(GLOW, 0)).done();

	/** 3타 더블리프트 스냅: 맨 위 두 장을 겹쳐 뽑아 어깨 너머로 젖혔다가 손목으로 튕긴다. */
	public static final CardMotion DOUBLE_SNAP = new CardMotion(15f, 0.46f)
			.hand(0.10f, p -> p.set(SPLIT, 0.045f).right(0.03f, -0.21f, -0.78f, -30, 10, 0).left(-0.04f, -0.29f, -0.80f, -44, 5, 10))
			.hand(0.24f, p -> p.right(0.34f, 0.10f, -0.66f, 12, -36, -30).grips(BASE, FAN).set(BEND_R, 0.25f).left(-0.20f, -0.30f, -0.82f, -40, 12, 14))
			.hand(0.36f, p -> p.right(0.42f, 0.20f, -0.54f, 34, -44, -36).set(BEND_R, 0.42f).set(GLOW, 0.6f))
			.hand(0.46f, p -> p.right(0.04f, 0.00f, -1.00f, -58, 4, 4).set(BEND_R, -0.40f).left(-0.24f, -0.33f, -0.80f, -36, 14, 16).set(BEND_L, 0.16f))
			.hand(0.485f, p -> p.set(SPLIT, 0.0f))
			.hand(0.60f, p -> p.right(-0.14f, -0.20f, -0.92f, -84, 10, 14).set(BEND_R, 0).set(BEND_L, -0.05f).set(GLOW, 0))
			.hand(0.84f, p -> p.right(0.06f, -0.26f, -0.80f, -50, 8, 8).left(-0.05f, -0.28f, -0.80f, -42, 6, 9).grips(BASE, BASE).set(BEND_L, 0))
			.body(0.10f, p -> p.set(SPLIT, 0.045f))
			.body(0.24f, p -> p.right(9f, 4f, -2f, 10, -60, -30).grips(BASE, FAN).left(-4f, -7.5f, -8f, -50, 10, 10).torso(0.40f, -0.08f, 0.05f).set(LIFT, 0.08f).set(LEAN, -5).set(STEP, -0.4f).set(SCALE, 1.3f))
			.body(0.36f, p -> p.right(8f, 8f, 3f, 40, -50, -30).torso(0.62f, -0.14f, 0.06f).set(LIFT, 0.24f).set(LEAN, -8).set(GLOW, 0.8f))
			.body(0.46f, p -> p.right(1f, -2f, -13f, -60, 0, 0).torso(-0.32f, 0.12f, -0.05f).set(LIFT, -0.05f).set(LEAN, 10).set(STEP, 1).set(SCALE, 1.6f).left(-9f, -9f, 0f, -50, 20, 10))
			.body(0.485f, p -> p.set(SPLIT, 0))
			.body(0.62f, p -> p.right(-3f, -8f, -11f, -80, 10, 10).torso(-0.45f, 0.14f, -0.05f).set(LIFT, -0.05f).set(LEAN, 8).set(STEP, 0.9f).set(SCALE, 1.2f).set(GLOW, 0))
			.body(0.84f, p -> p.right(1f, -6.6f, -8.6f, -55, 8, 8).left(-1f, -6.4f, -8.2f, -52, 6, 8).grips(BASE, BASE).torso(-0.08f, 0.02f, 0).set(LIFT, 0).set(LEAN, 1).set(STEP, 0.2f).set(SCALE, 1.0f)).done();

	/** 컷 캔슬: 쏟아지던 카드를 손뼉 치듯 모았다가 양옆으로 펼쳐 앞을 막는 장막을 친다. */
	public static final CardMotion CUT_CANCEL = new CardMotion(13f, 0.36f)
			.hand(0.16f, p -> p.set(SPLIT, 0.5f).right(0.05f, -0.13f, -0.72f, -10, 164, -4).left(-0.05f, -0.13f, -0.72f, -10, 196, 4).grips(FACE, FACE).set(GLOW, 0.4f))
			.hand(0.36f, p -> p.right(0.36f, -0.07f, -0.88f, -4, 188, -40).left(-0.36f, -0.07f, -0.88f, -4, 172, 40).fans(150, 150))
			.hand(0.52f, p -> p.right(0.52f, -0.04f, -0.80f, -2, 200, -56).left(-0.52f, -0.04f, -0.80f, -2, 160, 56).fans(160, 160))
			.hand(0.68f, p -> p.fans(140, 140).set(GLOW, 0.1f))
			.hand(0.90f, p -> p.right(0.02f, -0.25f, -0.80f, -40, 20, 6).left(-0.02f, -0.25f, -0.80f, -40, 0, 8).fans(0, 0).grips(BASE, BASE).set(GLOW, 0))
			.body(0.16f, p -> p.set(SPLIT, 0.5f).right(1.5f, -3f, -7f, -5, 165, 0).left(-1.5f, -3f, -7f, -5, 195, 0).grips(FACE, FACE).torso(0, 0.12f, 0).set(LEAN, 5).set(SCALE, 1.3f).set(GLOW, 0.6f))
			.body(0.36f, p -> p.right(10f, -1.5f, -9f, 0, 195, -40).left(-10f, -1.5f, -9f, 0, 165, 40).fans(150, 150).torso(0, -0.06f, 0).set(LEAN, 2).set(STEP, 0.9f).set(SCALE, 1.9f))
			.body(0.52f, p -> p.right(12.5f, -0.5f, -6f, 0, 208, -56).left(-12.5f, -0.5f, -6f, 0, 152, 56).fans(160, 160).torso(0, -0.12f, 0))
			.body(0.68f, p -> p.fans(140, 140).set(GLOW, 0.2f).set(SCALE, 1.7f))
			.body(0.90f, p -> p.right(0.6f, -6f, -8.3f, -50, 15, 6).left(-0.6f, -6f, -8.3f, -50, 0, 8).fans(0, 0).grips(BASE, BASE).torso(0, 0, 0).set(LEAN, 0).set(STEP, 0.1f).set(SCALE, 1.05f).set(GLOW, 0)).done();

	/** 아나콘다: 왼쪽에 모은 덱을 오른쪽으로 뽑아 올리며 뱀처럼 풀어 던진다. */
	public static final CardMotion ANACONDA = new CardMotion(18f, 0.36f)
			.hand(0.12f, p -> p.right(-0.18f, -0.22f, -0.72f, -30, 20, 10).left(-0.22f, -0.27f, -0.74f, -46, -8, -4).set(SPLIT, 0.5f).grips(FLOW, FAN))
			.hand(0.36f, p -> p.right(0.40f, 0.12f, -0.94f, -8, -16, -26).left(-0.34f, -0.20f, -0.84f, -34, 10, 16).set(RIBBON, 1).set(GLOW, 0.4f))
			.hand(0.54f, p -> p.right(0.52f, 0.04f, -0.86f, -8, -30, -50).left(-0.44f, -0.10f, -0.84f, -24, 20, 30))
			.hand(0.70f, p -> p.right(0.40f, -0.10f, -0.84f, -20, -20, -30).left(-0.34f, -0.16f, -0.84f, -30, 14, 20).set(RIBBON, 0.7f).set(GLOW, 0.1f))
			.hand(0.90f, p -> p.right(0.02f, -0.25f, -0.80f, -40, 6, 6).left(-0.02f, -0.27f, -0.80f, -42, 4, 8).grips(BASE, BASE).set(RIBBON, 0).set(GLOW, 0))
			.body(0.12f, p -> p.right(-5f, -6f, -6f, -30, 20, 10).left(-6.5f, -7.5f, -6f, -50, 0, 0).set(SPLIT, 0.5f).grips(FLOW, FAN).torso(-0.55f, 0.05f, -0.06f).set(LEAN, 2).set(SCALE, 1.2f))
			.body(0.36f, p -> p.right(11f, 5f, -9f, 0, -20, -30).left(-7f, -5f, -9f, -30, 10, 10).torso(0.42f, -0.06f, 0.08f).set(RIBBON, 1).set(LEAN, 7).set(STEP, -1).set(SCALE, 1.5f).set(GLOW, 0.6f))
			.body(0.54f, p -> p.right(13f, 2.5f, -5f, 0, -40, -50).left(-10f, -2f, -8f, -20, 20, 25).torso(0.55f, -0.04f, 0.06f).set(LEAN, 5))
			.body(0.70f, p -> p.set(RIBBON, 0.7f).set(GLOW, 0.2f))
			.body(0.90f, p -> p.right(0.8f, -6f, -8.4f, -50, 6, 6).left(-0.5f, -6.2f, -8.4f, -52, 4, 8).grips(BASE, BASE).set(RIBBON, 0).torso(0.05f, 0, 0).set(LEAN, 0).set(STEP, -0.1f).set(SCALE, 1.05f).set(GLOW, 0)).done();

	/** 궁극기 시빌 컷 (44틱). 다섯 묶음을 갈라 별처럼 돌리다가, 폭발 때마다 한 번씩 튕기고 마지막에 손뼉 치듯 닫는다. */
	public static final CardMotion SYBIL_CUT;

	static {
		CardMotion m = new CardMotion(46f, 0.80f)
				.hand(0.05f, p -> p.set(SPLIT, 0.5f).right(0.16f, -0.20f, -0.80f, -30, -10, -14).left(-0.16f, -0.22f, -0.80f, -30, 10, 14))
				.hand(0.10f, p -> p.right(-0.02f, -0.10f, -0.78f, -20, 0, 70).left(0.02f, -0.24f, -0.80f, -30, 0, -20))
				.hand(0.14f, p -> p.right(0.17f, -0.10f, -0.84f, -14, -6, -30).left(-0.17f, -0.10f, -0.84f, -14, 6, 30).grips(FAN, FAN))
				.hand(0.20f, p -> p.right(0.30f, -0.22f, -0.86f, -10, -20, -30).left(-0.30f, -0.22f, -0.86f, -10, 20, 30).set(SYBIL, 1).set(GLOW, 0.5f).set(SCALE, 0.80f))
				.hand(0.46f, p -> p.right(0.33f, -0.21f, -0.92f, -6, -20, -38).left(-0.33f, -0.21f, -0.92f, -6, 20, 38));
		m.body(0.05f, p -> p.set(SPLIT, 0.5f).right(4f, -4f, -9f, -30, -10, -14).left(-4f, -4.5f, -9f, -30, 10, 14))
				.body(0.10f, p -> p.right(-1f, -2f, -8f, -20, 0, 70).left(1f, -6f, -8f, -30, 0, -20).torso(0.15f, 0, 0))
				.body(0.20f, p -> p.right(7f, -1f, -9.5f, -5, -8, -40).left(-7f, -1f, -9.5f, -5, 8, 40).grips(FAN, FAN).set(SYBIL, 1).set(SCALE, 1.25f).set(GLOW, 0.8f).torso(0, -0.10f, 0).set(LIFT, 0.10f))
				.body(0.46f, p -> p.right(8f, 1.5f, -10f, 0, -8, -44).left(-8f, 1.5f, -10f, 0, 8, 44).set(LIFT, 0.22f).set(LEAN, -3).set(SCALE, 1.35f));
		// 폭발 다섯 번: 손목이 짧게 꺾인다
		for (int i = 0; i < 5; i++) {
			float t = (24 + i * 3) / 46f, push = i == 4 ? 2.2f : 1f, side = i % 2 == 0 ? 1 : -1;
			m.hand(t - 0.018f, p -> p.add(RY, 0.015f * push).add(LY, 0.015f * push).add(RZ, 0.03f * push).add(LZ, 0.03f * push));
			m.hand(t + 0.012f, p -> p.add(RY, -0.030f * push).add(LY, -0.030f * push).add(RZ, -0.07f * push).add(LZ, -0.07f * push).add(RROLL, 5 * side).add(LROLL, 5 * side));
			m.hand(t + 0.040f, p -> p.add(RY, 0.015f * push).add(LY, 0.015f * push).add(RZ, 0.04f * push).add(LZ, 0.04f * push));
			m.body(t - 0.018f, p -> p.add(LEAN, -1.5f * push));
			m.body(t + 0.012f, p -> p.add(LEAN, 3f * push).add(RZ, -1.4f * push).add(LZ, -1.4f * push).torso(0.10f * side, -0.04f, 0));
			m.body(t + 0.040f, p -> p.add(LEAN, -1.5f * push).add(RZ, 1.4f * push).add(LZ, 1.4f * push).torso(0, -0.08f, 0));
		}
		SYBIL_CUT = m
				.hand(0.92f, p -> p.right(0.10f, -0.20f, -0.80f, -30, 0, -10).left(-0.10f, -0.22f, -0.80f, -34, 4, 14).set(SYBIL, 0).set(SCALE, 1).set(GLOW, 0).grips(BASE, BASE))
				.body(0.92f, p -> p.right(1f, -5.5f, -8.6f, -45, 4, 0).left(-1f, -5.8f, -8.6f, -50, 4, 8).set(SYBIL, 0).set(SCALE, 1.1f).set(GLOW, 0).set(LIFT, 0).set(LEAN, 0).torso(0, 0, 0).grips(BASE, BASE)).done();
	}

	// ---- 손장난 ------------------------------------------------------------

	/** 스윙 컷: 위 절반을 검지로 걸어 원을 그리며 밑으로 넣는다. */
	public static final CardMotion SWING_CUT = new CardMotion(26f, 0.60f)
			.hand(0.10f, p -> p.set(SPLIT, 0.5f))
			.hand(0.30f, p -> p.right(0.14f, -0.13f, -0.76f, -20, -14, -58).left(-0.05f, -0.29f, -0.81f, -44, 6, 10))
			.hand(0.46f, p -> p.right(0.27f, -0.20f, -0.82f, -14, -8, -84).left(-0.08f, -0.28f, -0.81f, -38, 8, 14))
			.hand(0.62f, p -> p.right(0.16f, -0.35f, -0.90f, -34, 0, -40).left(-0.03f, -0.22f, -0.79f, -40, 6, 12))
			.hand(0.78f, p -> p.right(0.00f, -0.29f, -0.835f, -42, 4, 4).left(-0.01f, -0.25f, -0.79f, -42, 5, 8))
			.hand(0.80f, p -> p.set(SPLIT, 0))
			.body(0.10f, p -> p.set(SPLIT, 0.5f))
			.body(0.30f, p -> p.right(4.5f, -3f, -8f, -20, -14, -58).torso(0.10f, 0, 0))
			.body(0.46f, p -> p.right(7f, -5f, -8.5f, -14, -8, -84))
			.body(0.62f, p -> p.right(3.5f, -9f, -9.5f, -34, 0, -40).torso(0, 0, 0))
			.body(0.78f, p -> p.right(0f, -7f, -9f, -50, 4, 4))
			.body(0.80f, p -> p.set(SPLIT, 0)).done();

	/** 리플 브리지: 두 묶음을 맞대어 휘었다가 와르르 풀어 놓는다. */
	public static final CardMotion RIFFLE = new CardMotion(30f, 0.55f)
			.hand(0.10f, p -> p.set(SPLIT, 0.5f))
			.hand(0.26f, p -> p.right(0.19f, -0.20f, -0.80f, -46, -10, 64).left(-0.19f, -0.20f, -0.80f, -46, 10, -64).set(BEND_L, 0.12f).set(BEND_R, 0.12f).grips(FAN, FAN))
			.hand(0.42f, p -> p.right(0.16f, -0.18f, -0.80f, -50, -14, 78).left(-0.16f, -0.18f, -0.80f, -50, 14, -78).set(BEND_L, 0.34f).set(BEND_R, 0.34f))
			.hand(0.55f, p -> p.set(BEND_L, -0.05f).set(BEND_R, -0.05f).right(0.11f, -0.23f, -0.80f, -46, -4, 84).left(-0.11f, -0.23f, -0.80f, -46, 4, -84))
			.hand(0.68f, p -> p.set(BEND_L, -0.26f).set(BEND_R, -0.26f).right(0.07f, -0.17f, -0.79f, -46, 0, 88).left(-0.07f, -0.17f, -0.79f, -46, 0, -88))
			.hand(0.82f, p -> p.set(BEND_L, 0).set(BEND_R, 0).right(0.01f, -0.25f, -0.80f, -44, 2, 40).left(-0.01f, -0.26f, -0.80f, -44, 2, -30))
			.body(0.10f, p -> p.set(SPLIT, 0.5f))
			.body(0.26f, p -> p.right(4.2f, -4.6f, -9f, -46, -10, 64).left(-4.2f, -4.6f, -9f, -46, 10, -64).set(BEND_L, 0.12f).set(BEND_R, 0.12f).set(HEAD_PITCH, 0.14f))
			.body(0.42f, p -> p.right(3.4f, -4.2f, -9f, -50, -14, 78).left(-3.4f, -4.2f, -9f, -50, 14, -78).set(BEND_L, 0.34f).set(BEND_R, 0.34f))
			.body(0.55f, p -> p.set(BEND_L, -0.05f).set(BEND_R, -0.05f))
			.body(0.68f, p -> p.set(BEND_L, -0.26f).set(BEND_R, -0.26f).right(1.8f, -3.8f, -9f, -46, 0, 88).left(-1.8f, -3.8f, -9f, -46, 0, -88))
			.body(0.82f, p -> p.set(BEND_L, 0).set(BEND_R, 0).right(0.5f, -5.8f, -8.5f, -46, 2, 40).left(-0.5f, -5.8f, -8.5f, -46, 2, -30).set(HEAD_PITCH, 0)).done();

	/** 한 손 부채: 왼손 안에서 부채를 폈다가 접는다. */
	public static final CardMotion THUMB_FAN = new CardMotion(32f, 0.45f)
			.hand(0.14f, p -> p.left(-0.03f, -0.21f, -0.82f, -20, 6, 26).right(0.02f, -0.18f, -0.80f, -20, 4, 26).grips(FAN, BASE))
			.hand(0.36f, p -> p.left(-0.05f, -0.15f, -0.86f, -8, 6, -4).right(0.30f, -0.20f, -0.80f, -14, -10, -50).fans(146, 0))
			.hand(0.62f, p -> p.left(-0.04f, -0.13f, -0.86f, -6, -6, 6).right(0.32f, -0.26f, -0.80f, -14, -10, -56).fans(152, 0))
			.hand(0.82f, p -> p.left(-0.02f, -0.23f, -0.81f, -34, 4, 12).right(0.02f, -0.25f, -0.80f, -36, 4, 6).fans(0, 0).grips(BASE, BASE))
			.body(0.14f, p -> p.left(-0.5f, -4.5f, -9f, -20, 6, 26).right(1f, -4.5f, -9f, -20, 4, 20).grips(FAN, BASE))
			.body(0.36f, p -> p.left(-1f, -2.5f, -10f, -5, 6, -4).right(5f, -5f, -8f, -14, -10, -40).fans(146, 0).set(HEAD_PITCH, 0.08f))
			.body(0.62f, p -> p.left(-0.5f, -2.2f, -10f, -5, -6, 6).right(5.4f, -6f, -8f, -14, -10, -50).fans(152, 0))
			.body(0.82f, p -> p.left(-0.3f, -5.4f, -8.6f, -40, 4, 12).right(0.5f, -5.6f, -8.4f, -40, 4, 6).fans(0, 0).grips(BASE, BASE).set(HEAD_PITCH, 0)).done();

	public static final CardMotion[] FIDGETS = {SWING_CUT, RIFFLE, THUMB_FAN};

	private CardMotions() {
	}

	/** 스프링을 쏟는 동안 유지하는 자세. 오래 쏟을수록 두 손이 벌어진다. charge = 0~1 */
	public static void springHands(CardPose p, float time, float charge, float w) {
		float shake = (float) Math.sin(time * 2.3f), sway = (float) Math.sin(time * 0.21f);
		CardPose to = CardPose.hands();
		to.right(0.22f + 0.05f * charge + sway * 0.012f, 0.10f + 0.06f * charge + shake * 0.003f, -0.86f, -30, 36, 24 + shake * 1.5f)
				.left(-0.20f - 0.04f * charge + sway * 0.016f, -0.27f - 0.02f * charge - shake * 0.003f, -0.84f, -58, -16, -8).grips(FLOW, FLOW)
				.set(SPLIT, 0.5f).set(BEND_R, 0.30f + 0.05f * shake).set(SPRING, 1).set(GLOW, 0.15f + 0.35f * charge);
		p.mix(to, w);
	}

	public static void springBody(CardPose p, float time, float charge, float w) {
		float shake = (float) Math.sin(time * 2.3f), sway = (float) Math.sin(time * 0.21f);
		CardPose to = CardPose.body();
		to.right(5.5f + 1.5f * charge, 1.5f + 2.5f * charge + shake * 0.12f, -8f, -30, 36, 24).left(-5f - charge, -8f - 0.5f * charge, -8.5f + sway * 0.3f, -58, -16, -8).grips(FLOW, FLOW)
				.set(SPLIT, 0.5f).set(BEND_R, 0.30f + 0.05f * shake).set(SPRING, 1).set(GLOW, 0.3f + 0.5f * charge).torso(0.10f + sway * 0.03f, -0.03f, 0.05f).set(LEAN, 2 + 2 * charge).set(STEP, -0.4f).set(SCALE, 1.25f + 0.25f * charge)
				.set(STANCE, p.get(STANCE));
		p.mix(to, w);
	}

	/** 덱을 고르는 화면을 볼 때: 부채를 펴서 들여다본다. */
	public static void admire(CardPose hands, CardPose body, float time, float w) {
		float tilt = (float) Math.sin(time * 0.08f);
		CardPose h = CardPose.hands().left(-0.04f, -0.15f, -0.86f, -8 + 5 * tilt, 6 + 10 * tilt, 2).right(0.30f, -0.24f, -0.80f, -14, -10, -50).grips(FAN, BASE).fans(140, 0);
		CardPose b = CardPose.body().left(-0.6f, -2.4f, -10f, -5 + 5 * tilt, 6 * tilt, 2).right(5f, -6f, -8f, -14, -10, -45).grips(FAN, BASE).fans(140, 0).set(HEAD_PITCH, 0.10f).set(SCALE, 1.2f).set(STANCE, body.get(STANCE));
		hands.mix(h, w);
		body.mix(b, w);
	}

	public static void idle(CardPose hands, CardPose body, float time, float moving) {
		float breathe = (float) Math.sin(time * 0.09f), step = (float) Math.sin(time * 0.62f);
		for (int at = 0; at <= 6; at += 6) {
			hands.add(at + 1, breathe * 0.004f).add(at + 5, (float) Math.sin(time * 0.053f) * 1.4f);
			body.add(at + 1, breathe * 0.22f + step * 0.30f * moving).add(at + 2, -breathe * 0.12f).add(at + 5, (float) Math.sin(time * 0.053f) * 3f);
		}
		body.add(TORSO_YAW, breathe * 0.012f).set(STANCE, 1 - moving);
	}
}
