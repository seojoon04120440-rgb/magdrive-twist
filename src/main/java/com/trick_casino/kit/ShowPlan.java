package com.trick_casino.kit;

/** 자랑 모션의 길이(틱)와 큰 박자. 화면과 서버가 같은 표를 본다. */
public enum ShowPlan {
	/** 큐브: 머리 위로 띄워 조각을 흩었다가, 눈앞에서 맞추고, 손끝에서 돌린다. */
	CUBE(120, 14, 40, 84, 104),
	/** 카드: 팔에서 팔로 흐르는 스프링 → 등 뒤의 공작 부채 → 하늘로 뿌리고 한 장만 잡는다. */
	CARD(124, 12, 44, 82, 108),
	/** 칩: 두 손 사이의 칩 다리 → 저글링 → 이마 위에 탑 쌓기. */
	CHIP(120, 12, 46, 88, 106),
	/** 요요: 세계 일주 → 두 손의 별 → 목 뒤로 감아 받기. */
	YOYO(124, 14, 48, 84, 108),
	/** 발리송: 두 손을 오가는 롤오버 → 높이 던져 등 뒤로 받기 → 접어 넣기. */
	BALISONG(116, 10, 42, 78, 102),
	/** 펜: 손등을 타고 도는 회전 → 팔을 타고 넘기 → 허공에 서명. */
	PEN(120, 12, 40, 72, 106);

	public final int total;
	/** 소리와 빛이 커지는 순간. 마지막은 인사하며 끝맺는 순간이다. */
	public final int[] beats;

	ShowPlan(int total, int... beats) {
		this.total = total;
		this.beats = beats;
	}

	public int end() {
		return beats[beats.length - 1];
	}

	/** 무기 번호 (Weapon 의 순서, 1 부터). */
	public static ShowPlan of(int weapon) {
		return values()[Math.max(1, Math.min(6, weapon)) - 1];
	}
}
