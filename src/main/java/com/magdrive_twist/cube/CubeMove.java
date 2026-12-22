package com.magdrive_twist.cube;

import java.util.ArrayList;
import java.util.List;

/**
 * 큐브 회전 기호 하나 (R, U', M2 ...).
 *
 * @param letter 기호
 * @param axis   0 = x(오른쪽), 1 = y(위), 2 = z(앞)
 * @param layer  축 위의 층 (-1, 0, 1)
 * @param turns  축 방향에서 보았을 때 반시계 90도 단위 (-2..2). 표준 R 은 -1 이다.
 */
public record CubeMove(char letter, int axis, int layer, int turns) {
	public static CubeMove parse(String token) {
		char letter = token.charAt(0);
		int axis, layer, base;
		switch (letter) {
			case 'R' -> { axis = 0; layer = 1; base = -1; }
			case 'L' -> { axis = 0; layer = -1; base = 1; }
			case 'M' -> { axis = 0; layer = 0; base = 1; }
			case 'U' -> { axis = 1; layer = 1; base = -1; }
			case 'D' -> { axis = 1; layer = -1; base = 1; }
			case 'E' -> { axis = 1; layer = 0; base = 1; }
			case 'F' -> { axis = 2; layer = 1; base = -1; }
			case 'B' -> { axis = 2; layer = -1; base = 1; }
			case 'S' -> { axis = 2; layer = 0; base = -1; }
			default -> throw new IllegalArgumentException("unknown cube move " + token);
		}
		int turns = token.endsWith("2") ? base * 2 : token.endsWith("'") ? -base : base;
		return new CubeMove(letter, axis, layer, turns);
	}

	public static List<CubeMove> parseAll(String moves) {
		List<CubeMove> out = new ArrayList<>();
		for (String token : moves.trim().split("\\s+")) {
			out.add(parse(token));
		}
		return out;
	}

	public CubeMove inverse() {
		return new CubeMove(letter, axis, layer, -turns);
	}

	public boolean isHalfTurn() {
		return Math.abs(turns) == 2;
	}

	/** 한 층이 돌아야 하는 전체 각도 (도). */
	public float degrees() {
		return turns * 90f;
	}
}
