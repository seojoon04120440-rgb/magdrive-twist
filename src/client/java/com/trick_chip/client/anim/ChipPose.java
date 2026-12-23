package com.trick_chip.client.anim;

import com.cardistry_deck.client.anim.CardPose;

/**
 * 칩을 쥔 자세. 채널 묶음은 카드와 같은 CardPose 를 쓰고 뜻만 여기서 다시 정한다.
 * 손의 자리(R*, L*)는 손가락이 시작되는 손바닥 끝이고, 그 좌표계에서 z- 가 손가락 쪽, y+ 가 손등이다.
 * 1인칭은 화면 기준 블록, 3인칭은 목 기준 픽셀이며 x 오른쪽, y 위, z- 가 앞이다.
 */
public final class ChipPose {
	/** 손에 든 칩의 크기 0~1. 던진 순간 0 이 된다. */
	public static final int CHIP_R = CardPose.SPLIT, CHIP_L = CardPose.BEND_L;
	/** 손가락 사이로 부채처럼 펴진 칩들의 각도(도). */
	public static final int SPREAD_R = CardPose.FAN_R, SPREAD_L = CardPose.FAN_L;
	/** 두 손 사이를 활처럼 잇는 칩 줄 0~1. */
	public static final int CASCADE = CardPose.RIBBON;
	/** 칩이 제 축으로 도는 각도(도). */
	public static final int TWIST = CardPose.BEND_R;
	/** 그립: 아무것도 없으면 너클 롤. */
	public static final int PINCH = 0, FIST = 1, OPEN = 2, ROLL = -1;

	private ChipPose() {
	}

	/** 1인칭 기본: 오른손만 보이고 손등 위로 칩이 구른다. */
	public static CardPose hands() {
		return new CardPose().right(0.225f, -0.235f, -0.60f, 50, 26, -6).left(-0.225f, -0.235f, -0.60f, 50, -26, 6).set(CardPose.LEFT_OUT, 1).set(CHIP_R, 1).set(CardPose.SCALE, 1f);
	}

	/** 3인칭 기본. 왼팔은 바닐라에 맡긴다. */
	public static CardPose body() {
		return new CardPose().right(4.4f, -7.2f, -8.4f, 22, 26, -14).left(-5f, -7.6f, -8f, 22, -26, 14).set(CardPose.LEFT_OUT, 1).set(CHIP_R, 1).set(CardPose.SCALE, 1f);
	}

	/** 왼손잡이: 좌우 손의 역할과 좌우 방향을 통째로 바꾼다. */
	public static CardPose mirror(CardPose p) {
		CardPose out = p.copy();
		for (int i = 0; i < 6; i++) {
			float flip = i == 0 || i == 4 || i == 5 ? -1 : 1;
			out.set(CardPose.LX + i, p.get(CardPose.RX + i) * flip).set(CardPose.RX + i, p.get(CardPose.LX + i) * flip);
		}
		for (int i = 0; i < 3; i++) {
			out.set(CardPose.LEFT_GRIP + i, p.get(CardPose.RIGHT_GRIP + i)).set(CardPose.RIGHT_GRIP + i, p.get(CardPose.LEFT_GRIP + i));
		}
		return out.set(CardPose.LEFT_OUT, p.get(CardPose.RIGHT_OUT)).set(CardPose.RIGHT_OUT, p.get(CardPose.LEFT_OUT)).set(CHIP_L, p.get(CHIP_R)).set(CHIP_R, p.get(CHIP_L))
				.set(SPREAD_L, p.get(SPREAD_R)).set(SPREAD_R, p.get(SPREAD_L)).set(CardPose.TORSO_YAW, -p.get(CardPose.TORSO_YAW)).set(CardPose.TORSO_ROLL, -p.get(CardPose.TORSO_ROLL)).set(CardPose.SPIN, -p.get(CardPose.SPIN));
	}
}
