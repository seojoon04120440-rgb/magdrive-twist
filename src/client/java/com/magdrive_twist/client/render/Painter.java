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
		CARD_FACE, CARD_BACK, CARD_FACE_FAR, CARD_BACK_FAR
	}

	/**
	 * @param mesh  사각형 묶음
	 * @param tint  0xRRGGBB, 정점 색에 곱한다
	 * @param power GLOSS 의 세기, 그 밖에는 빛나는 정도(0 이면 주변 빛만 받는다)
	 */
	void draw(Mesh mesh, Matrix4f matrix, Texture texture, int tint, float power);
}
