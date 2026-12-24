package com.trick_casino.boss;

/** 유령 열차 차장의 시간표(틱). */
public enum ConductorMove {
	NONE(0, 0), INTRO(34, 70), SHIFT(30, 60), STAGGER(0, 90), CAUGHT(0, 90), FALL(0, 70),
	/** 등불을 크게 휘두른다. */
	SWEEP(16, 38),
	/** 구멍 뚫린 차표를 부채로 던진다. */
	TICKETS(18, 52),
	/** 유령 기관차가 세 줄 가운데 두 줄을 달려 지나간다. */
	RAILS(34, 96),
	/** 비상 제동: 모두 앞으로 쏠리고 짐이 쏟아진다. */
	BRAKE(26, 70),
	/** 호루라기로 승객을 부른다. */
	WHISTLE(18, 44),
	/** 사라졌다가 등 뒤에서 나타나 벤다. */
	DIVE(20, 46);

	public final int strike, total;

	ConductorMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final ConductorMove[] ALL = values();

	public static ConductorMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
