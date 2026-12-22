package com.magdrive_twist.cube;

import java.util.Arrays;

/**
 * 조각 26개의 실제 위치와 방향. 조각마다 정수 3x3 회전 행렬(행 우선)을 갖는다.
 * 현재 위치 = 회전 × 처음 위치 이므로 행렬 하나로 위치와 방향이 모두 정해진다.
 */
public final class CubeState {
	public static final int PIECES = 26;
	/** 조각의 처음(맞춰진) 위치. */
	public static final int[][] HOME = new int[PIECES][];

	static {
		int n = 0;
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 1; y++) {
				for (int z = -1; z <= 1; z++) {
					if (x != 0 || y != 0 || z != 0) {
						HOME[n++] = new int[] {x, y, z};
					}
				}
			}
		}
	}

	private final int[][] rotation = new int[PIECES][];

	public CubeState() {
		for (int i = 0; i < PIECES; i++) {
			rotation[i] = new int[] {1, 0, 0, 0, 1, 0, 0, 0, 1};
		}
	}

	private CubeState(CubeState other) {
		for (int i = 0; i < PIECES; i++) {
			rotation[i] = other.rotation[i].clone();
		}
	}

	public CubeState copy() {
		return new CubeState(this);
	}

	public int[] rotation(int piece) {
		return rotation[piece];
	}

	public int[] position(int piece) {
		return multiply(rotation[piece], HOME[piece]);
	}

	public CubeState apply(CubeMove move) {
		int[] turn = turnMatrix(move.axis(), Math.floorMod(move.turns(), 4));
		for (int i = 0; i < PIECES; i++) {
			if (position(i)[move.axis()] == move.layer()) {
				rotation[i] = product(turn, rotation[i]);
			}
		}
		return this;
	}

	public CubeState apply(Iterable<CubeMove> moves) {
		for (CubeMove move : moves) {
			apply(move);
		}
		return this;
	}

	/** 조각이 제자리에 제 방향으로 있는가. 가운데 조각은 제자리에서 돌아가도 겉보기가 같다. */
	public boolean solved(int piece) {
		int[] home = HOME[piece];
		if (!Arrays.equals(position(piece), home)) {
			return false;
		}
		// 바깥 면의 색이 그대로인지: 처음 위치의 축 방향들이 그대로 가는지 본다
		for (int axis = 0; axis < 3; axis++) {
			if (home[axis] != 0) {
				int[] normal = new int[3];
				normal[axis] = home[axis];
				if (!Arrays.equals(multiply(rotation[piece], normal), normal)) {
					return false;
				}
			}
		}
		return true;
	}

	public boolean solved() {
		for (int i = 0; i < PIECES; i++) {
			if (!solved(i)) {
				return false;
			}
		}
		return true;
	}

	/** 바닥 십자(가운데 + 모서리 4개)가 맞았는가. */
	public boolean crossSolved() {
		return all(home -> home[1] == -1 && (home[0] == 0 || home[2] == 0));
	}

	/** 아래 두 층이 모두 맞았는가. */
	public boolean firstTwoLayersSolved() {
		return all(home -> home[1] <= 0);
	}

	/** 윗면 색이 모두 위를 보는가 (자리는 달라도 된다). */
	public boolean lastLayerOriented() {
		for (int i = 0; i < PIECES; i++) {
			if (HOME[i][1] == 1 && multiply(rotation[i], new int[] {0, 1, 0})[1] != 1) {
				return false;
			}
		}
		return firstTwoLayersSolved();
	}

	private boolean all(java.util.function.Predicate<int[]> filter) {
		for (int i = 0; i < PIECES; i++) {
			if (filter.test(HOME[i]) && !solved(i)) {
				return false;
			}
		}
		return true;
	}

	private static int[] turnMatrix(int axis, int quarter) {
		int c = quarter == 0 ? 1 : quarter == 2 ? -1 : 0, s = quarter == 1 ? 1 : quarter == 3 ? -1 : 0;
		return switch (axis) {
			case 0 -> new int[] {1, 0, 0, 0, c, -s, 0, s, c};
			case 1 -> new int[] {c, 0, s, 0, 1, 0, -s, 0, c};
			default -> new int[] {c, -s, 0, s, c, 0, 0, 0, 1};
		};
	}

	private static int[] multiply(int[] m, int[] v) {
		return new int[] {
				m[0] * v[0] + m[1] * v[1] + m[2] * v[2],
				m[3] * v[0] + m[4] * v[1] + m[5] * v[2],
				m[6] * v[0] + m[7] * v[1] + m[8] * v[2]};
	}

	private static int[] product(int[] a, int[] b) {
		int[] out = new int[9];
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) {
				out[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
			}
		}
		return out;
	}
}
