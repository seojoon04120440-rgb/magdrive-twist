package com.trick_casino.ring;

/** 배틀 링의 숫자들. 서버와 화면이 함께 쓴다. */
public final class RingPlan {
	public static final int COUNT_TICKS = 62, SOLO_TICKS = 1800, DUEL_TICKS = 2400, OVER_TICKS = 150, COST = 2;
	public static final float RADIUS = 8.5f;
	/** 별 하나에서 다섯까지 필요한 점수. */
	public static final int[] STARS = {3000, 10000, 20000, 35000, 55000};

	private RingPlan() {
	}

	public static int stars(int score) {
		int n = 0;
		while (n < STARS.length && score >= STARS[n]) {
			n++;
		}
		return n;
	}
}
