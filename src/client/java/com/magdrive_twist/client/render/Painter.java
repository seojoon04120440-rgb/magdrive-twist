package com.magdrive_twist.client.render;

import org.joml.Matrix4f;

/**
 * 메시를 그리는 창구. 게임에서는 버퍼로 보내고, tools/Preview.java 에서는 그림 파일로 그린다.
 * 같은 모델·자세 코드를 게임 밖에서 그대로 확인하기 위한 것이라 이 패키지의 *Mesh, *Drawer 는 마인크래프트 클래스를 쓰지 않는다.
 */
public interface Painter {
	enum Texture {
		CUBE, GLOSS, SKIN,
		/** 카디스트리 덱. FAR 는 멀리서 자글거리지 않는 작은 그림이다. */
		CARD_FACE, CARD_BACK, CARD_FACE_FAR, CARD_BACK_FAR,
		/** 트릭 칩. */
		CHIP, CHIP_FAR,
		/** 요요와 줄. */
		YOYO, YOYO_FAR,
		/** 발리송. */
		BALISONG, BALISONG_FAR,
		/** 펜. */
		PEN, PEN_FAR,
		/** 카지노의 몹, 보스, 가구, 장갑. */
		CASINO, CASINO_FAR,
		/** 무기 도색의 금속 반사. 빛처럼 더한다. */
		METAL,
		/** 1인칭 손 위에 덧입힌 장갑과 손목 밴드. 끼지 않았으면 그리지 않는다. */
		GLOVE, BAND,
		/** 홀로그램 무지개. 보는 각도와 표면의 자리에 따라 색이 흐른다. 빛으로 더해진다. */
		HOLO
	}

	/**
	 * @param mesh  사각형 묶음
	 * @param tint  0xRRGGBB, 정점 색에 곱한다
	 * @param power GLOSS 의 세기, 그 밖에는 빛나는 정도(0 이면 주변 빛만 받는다)
	 */
	void draw(Mesh mesh, Matrix4f matrix, Texture texture, int tint, float power);

	/** 이 자리에서 눈에 띄지 않는 어긋남 (모델 단위). 멀거나 작을수록 크다. */
	default float slack(Mesh mesh, Matrix4f matrix) {
		return 0;
	}
}
