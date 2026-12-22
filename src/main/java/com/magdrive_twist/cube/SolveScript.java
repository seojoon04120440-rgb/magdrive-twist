package com.magdrive_twist.cube;

import java.util.ArrayList;
import java.util.List;

/**
 * 실제로 성립하는 CFOP 풀이 한 벌.
 * <p>
 * 맞춰진 큐브에서 이 풀이를 거꾸로 돌리면 "섞인 정도"가 되고, 앞으로 돌리면 Cross → F2L → OLL → PLL 순서로 맞춰진다.
 * 그래서 섞인 정도(= cfopCharge) 숫자 하나만 동기화하면 모든 클라이언트가 똑같은 큐브 상태를 그릴 수 있다.
 */
public final class SolveScript {
	/** 단계별 풀이. F2L 은 네 쌍을 차례로 넣는다. */
	public static final String CROSS = "F' D R' D2 L";
	public static final String[] F2L = {"R U' R'", "U L' U L", "U R' U R", "U' L U' L'"};
	public static final String OLL = "R U R' U R U2 R'";
	public static final String PLL = "M2 U M U2 M' U M2 U'";

	public static final List<CubeMove> MOVES = new ArrayList<>();
	/** 단계가 끝나는 수 (누적). 0 = 시작, 1 = Cross 끝, 2 = F2L 끝, 3 = OLL 끝, 4 = PLL 끝. */
	public static final int[] STAGE_END = new int[5];
	public static final int LENGTH;
	/** STATES[k] = 풀이를 k 수 진행한 상태. STATES[LENGTH] 이 맞춰진 큐브다. */
	private static final CubeState[] STATES;

	static {
		MOVES.addAll(CubeMove.parseAll(CROSS));
		STAGE_END[1] = MOVES.size();
		for (String pair : F2L) {
			MOVES.addAll(CubeMove.parseAll(pair));
		}
		STAGE_END[2] = MOVES.size();
		MOVES.addAll(CubeMove.parseAll(OLL));
		STAGE_END[3] = MOVES.size();
		MOVES.addAll(CubeMove.parseAll(PLL));
		STAGE_END[4] = MOVES.size();
		LENGTH = MOVES.size();
		STATES = new CubeState[LENGTH + 1];
		CubeState state = new CubeState();
		STATES[LENGTH] = state.copy();
		for (int i = LENGTH - 1; i >= 0; i--) {
			state.apply(MOVES.get(i).inverse());
			STATES[i] = state.copy();
		}
	}

	private SolveScript() {
	}

	public static CubeState state(int solvedMoves) {
		return STATES[Math.max(0, Math.min(LENGTH, solvedMoves))];
	}

	/** 충전량(0~100)에 해당하는 풀이 진행 수. 0 이면 다 맞춘 상태, 100 이면 완전히 섞인 상태다. */
	public static int progressForCharge(int charge) {
		return LENGTH - Math.round(LENGTH * Math.max(0, Math.min(100, charge)) / 100f);
	}

	/** 풀이 진행 수가 속한 단계 (1~4). */
	public static int stageOf(float progress) {
		for (int stage = 1; stage < 4; stage++) {
			if (progress < STAGE_END[stage]) {
				return stage;
			}
		}
		return 4;
	}
}
