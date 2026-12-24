package com.trick_casino.client.render;

/** 사람 모양 몹의 자세. 숫자 배열 하나이고, 키프레임 사이를 부드럽게 잇는다. */
public final class Figure {
	/** 몸통: 높이, 앞뒤, 숙임, 비틀기, 기울기 / 머리: 좌우, 끄덕, 갸웃 / 손: 오른손 xyz, 왼손 xyz (어깨 높이 몸통 좌표), 비틀기, 쥔 정도 / 발: 오른발 xyz, 왼발 xyz */
	public static final int Y = 0, Z = 1, LEAN = 2, TWIST = 3, ROLL = 4, YAW = 5, NOD = 6, TILT = 7, RX = 8, RY = 9, RZ = 10, LX = 11, LY = 12, LZ = 13, RT = 14, LT = 15, RG = 16, LG = 17, FRX = 18, FRY = 19, FRZ = 20, FLX = 21, FLY = 22, FLZ = 23, SIZE = 24;

	private Figure() {
	}

	public static float[] mix(float[] a, float[] b, float t) {
		float[] out = new float[SIZE];
		for (int i = 0; i < SIZE; i++) {
			out[i] = a[i] + (b[i] - a[i]) * t;
		}
		return out;
	}

	public static float smooth(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	/** base 에서 몇 값만 바꾼 자세. */
	public static float[] of(float[] base, float... changes) {
		float[] out = base.clone();
		for (int i = 0; i < changes.length; i += 2) {
			out[(int) changes[i]] = changes[i + 1];
		}
		return out;
	}

	/** 시각 순서의 키프레임. 마지막 뒤에는 그 자세로 머문다. snap = 그 키로 갈 때 빠르게 치고 들어간다 */
	public record Key(float time, float[] pose, boolean snap) {
	}

	public static float[] sample(Key[] keys, float time) {
		if (time <= keys[0].time) {
			return keys[0].pose;
		}
		for (int i = 1; i < keys.length; i++) {
			if (time < keys[i].time) {
				float t = (time - keys[i - 1].time) / (keys[i].time - keys[i - 1].time);
				return mix(keys[i - 1].pose, keys[i].pose, keys[i].snap ? 1 - (1 - t) * (1 - t) * (1 - t) : smooth(t));
			}
		}
		return keys[keys.length - 1].pose;
	}
}
