package com.magdrive_twist.client.render;

import com.magdrive_twist.cube.CubeMove;
import com.magdrive_twist.cube.SolveScript;

/** 한 순간의 큐브 모습. */
public final class CubeLook {
	/** 풀이가 몇 수 진행된 상태인지. 소수 부분은 지금 돌고 있는 층의 진행도다. */
	public float progress;
	/** 풀이와 상관없이 잠깐 돌리는 층 (맨손 장난, 공격 연출). progress 가 정수일 때만 쓰인다. */
	public int spinAxis, spinLayer;
	public float spinDegrees, spinFrac, spinStart;
	public int spinSign = 1, spinId;
	/** 조각이 바깥으로 벌어진 정도 (칸 단위). */
	public float explode;
	/** 자석 빛 0~1. */
	public float glow;
	/** 광택 0~1. */
	public float gloss = 1f;
	public boolean highDetail = true;

	/** 지금 돌고 있는 층 하나. frac = 그 한 수의 진행도 0~1, sign = 도는 방향. resolve() 가 채운다. */
	public int axis, layer, sign;
	public float degrees, frac;
	public boolean half;

	/** 풀이를 거꾸로 돌리는 중 (= 섞는 중). 자석에 붙는 느낌이 도는 방향의 끝에 오게 한다. */
	public boolean reverse;
	/** 공격할 때처럼 손가락과 상관없이 자석으로 도는 회전. */
	public boolean freeSpin;
	/** 이 한 수가 시작될 때의 각도. 손목이 따라 돈 만큼을 잰다. */
	public float startDegrees;
	public int moveId;

	/** 지금 어느 층이 얼마나 돌아가 있는지 계산한다. 큐브와 손가락이 같은 값을 쓴다. */
	public CubeLook resolve() {
		float at = Math.max(0f, Math.min(SolveScript.LENGTH, progress));
		int whole = (int) Math.floor(at + 1.0e-4f);
		float part = at - whole;
		if (part > 1.0e-3f && whole < SolveScript.LENGTH) {
			CubeMove move = SolveScript.MOVES.get(whole);
			axis = move.axis();
			layer = move.layer();
			half = move.isHalfTurn();
			sign = Integer.signum(move.turns()) * (reverse ? -1 : 1);
			frac = reverse ? 1f - part : part;
			degrees = move.degrees() * (reverse ? 1f - CubeDrawer.snap(1f - part) : CubeDrawer.snap(part));
			startDegrees = reverse ? move.degrees() : 0f;
			moveId = whole;
		} else {
			axis = spinAxis;
			layer = spinLayer;
			degrees = spinDegrees;
			sign = spinSign;
			half = false;
			frac = spinFrac;
			startDegrees = spinStart;
			moveId = 100 + spinId;
		}
		return this;
	}

	public CubeLook progress(float value) {
		progress = value;
		return this;
	}
}
