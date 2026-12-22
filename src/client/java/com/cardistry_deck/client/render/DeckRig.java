package com.cardistry_deck.client.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 덱 52장이 지금 어디에 어떻게 있는지. 1인칭·3인칭·GUI 가 같은 것을 채워 DeckDrawer 에 넘긴다. */
public final class DeckRig {
	/** 왼손·오른손 묶음의 자리 (카드 좌표 → 장면 좌표, 단위 인치). */
	public final Matrix4f left = new Matrix4f(), right = new Matrix4f();
	/** 오른손에 든 비율. 0 이면 전부 왼손에 있다. */
	public float split;
	/** 부채로 펼친 각도(도). */
	public float fanLeft, fanRight;
	/** 길이 방향 휨 (1/인치). */
	public float bendLeft, bendRight;
	/** 오른손 → 왼손으로 쏟아지는 스프링 0~1 과, 지금까지 지나간 장 수. */
	public float spring, flow;
	/** 두 손 사이를 잇는 카드 뱀 0~1. */
	public float ribbon;
	/** 다섯 묶음이 별처럼 벌어진 정도 0~1. */
	public float sybil;
	/** 리플: 두 묶음의 끝이 맞물려 떨어지는 정도 0~1. */
	public float riffle;
	public float glow;
	public int skin;
	/** 맨 아래 보이는 카드 번호. 컷을 할 때마다 바뀐다. */
	public int bottom = 0;
	public boolean fine = true;
	/** 멀리서는 작은 그림을 쓴다. */
	public boolean far;
	/** 부채를 칠 때의 장 수. */
	public int fanCards = 40;
	/** 장면 좌표에서 스프링이 부풀어 나가는 쪽. */
	public final Vector3f bulge = new Vector3f(0, 0.35f, -1f);
}
