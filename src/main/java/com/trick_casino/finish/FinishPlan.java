package com.trick_casino.finish;

/** 피니시의 시간표(틱). 서버의 타격과 화면의 연출이 같은 표를 본다. */
public enum FinishPlan {
	/** 큐브: 조각이 모여들어 보스를 가두고, 스스로 맞춰지며 조인 뒤 터진다. */
	CUBE(60, 48, 14, 20, 26, 32, 38),
	/** 카드: 쉰두 장이 둘레를 돌며 꿰뚫다가 한꺼번에 꽂힌다. */
	CARD(60, 47, 14, 21, 28, 35),
	/** 칩: 칩 기둥이 층층이 조여 오고, 거대한 칩이 덮친다. */
	CHIP(58, 44, 10, 16, 22, 28),
	/** 요요: 줄로 친친 감아 올린 뒤 한 번에 당긴다. */
	YOYO(56, 45, 9, 14, 19, 24, 29, 34),
	/** 발리송: 여덟 갈래로 베고 지나간 뒤, 칼을 접는 순간 모두 벌어진다. */
	BALISONG(56, 44, 6, 9, 12, 15, 18, 21, 24, 27),
	/** 펜: 허공에 서명을 휘갈기고, 마지막 획이 터진다. */
	PEN(60, 48, 10, 16, 22, 28, 34);

	public final int total, last;
	public final int[] hits;

	FinishPlan(int total, int last, int... hits) {
		this.total = total;
		this.last = last;
		this.hits = hits;
	}

	/** 붙잡힌 동작인가. 그동안에는 맞은 표시를 짧게만 한다. */
	public static boolean held(int action, boolean mimic) {
		return action == (mimic ? 10 : com.trick_casino.boss.DealerMove.CAUGHT.ordinal());
	}

	/** 무기 번호 (Weapon 의 순서, 1 부터). */
	public static FinishPlan of(int weapon) {
		return values()[Math.max(1, Math.min(6, weapon)) - 1];
	}
}
