package com.trick_casino.boss;

/** 딜러의 기술과 시간표(틱). 서버의 판정과 화면의 동작이 같은 표를 본다. */
public enum DealerMove {
	NONE(0, 0),
	/** 등장 인사. */
	BOW(0, 70),
	/** 부채꼴로 카드 던지기. */
	FAN(22, 44),
	/** 발밑에 표식이 뜨고 큰 카드가 내리꽂힌다. */
	RAIN(26, 62),
	/** 카드로 흩어졌다가 다른 자리에서 나타난다. */
	VANISH(8, 22),
	/** 거대한 칩이 떨어진다. */
	DROP(32, 62),
	/** 세 줄로 칩을 굴린다. */
	ROLL(26, 58),
	/** 손가락을 튕겨 부하를 부른다. */
	CALL(22, 46),
	/** 발리송 돌진 베기. 세 번 이어진다. */
	DASH(16, 32),
	/** 큐브를 띄워 바닥 네 칸을 번갈아 돌린다. */
	SPIN(30, 112),
	/** 가까이 붙은 상대를 밀어내는 베기. */
	SLASH(13, 30),
	/** 판이 바뀐다. 이때는 다치지 않는다. */
	SHIFT(30, 62),
	/** 자세가 무너졌다. 이때 더 아프다. */
	STAGGER(0, 84),
	/** 카드 더미로 무너진다. */
	FALL(0, 60),
	/** 플레이어의 피니시에 붙잡혔다. 피니시가 끝나면 풀린다. */
	CAUGHT(0, 90),
	/** 가면이 깨지고 맨얼굴이 드러난다. */
	UNMASK(44, 92),
	/** 떠 있는 큰 손이 다섯 번 내리친다. */
	HANDS(10, 96),
	/** 바닥 전체가 룰렛이 된다. 빛나지 않는 칸이 안전하다. */
	TABLE(24, 132),
	/** 보랏빛 줄이 격자로 지나간다. */
	WIRE(16, 84);

	public final int strike, total;

	DealerMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final DealerMove[] ALL = values();

	public static DealerMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
