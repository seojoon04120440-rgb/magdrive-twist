package com.trick_casino.boss;

/** 인형술사의 시간표(틱). 앞의 여섯은 모든 보스가 같은 번호를 쓴다. */
public enum PuppeteerMove {
	NONE(0, 0), INTRO(30, 64), SHIFT(30, 60), STAGGER(0, 90), CAUGHT(0, 90), FALL(0, 70),
	/** 요요로 앞을 곧게 내지른다. 두 번. */
	LASH(14, 46),
	/** 두 요요를 크게 돌려 둘레를 휩쓴다. */
	WHEEL(18, 72),
	/** 하늘에서 줄이 내려와 꽂힌다. */
	STRINGS(16, 80),
	/** 꼭두각시를 부른다. */
	CALL(22, 48),
	/** 줄을 걸어 끌어온 뒤 내리친다. */
	HOOK(20, 58),
	/** 조명이 꺼지고 스포트라이트 셋이 쫓아온다. */
	SPOT(16, 116);

	public final int strike, total;

	PuppeteerMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final PuppeteerMove[] ALL = values();

	public static PuppeteerMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
