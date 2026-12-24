package com.flipping_balisong.client.anim;

import com.flipping_balisong.client.render.BalisongMesh;

/**
 * 플립 대본. 칼은 손이 만드는 평면 위에서 돌고, 두 핸들은 피벗에서 0~180도만 접힌다 (진짜 발리송과 같은 제약).
 * 대본은 "어느 핸들의 어디를, 어느 손가락 모양으로, 어디에 두고, 몇 도로 돌리는가" 만 적는다. 칼날과 나머지 핸들의 자리는 거기서 계산된다.
 * 시작 자세는 정해 두지 않고 그 순간의 칼을 이어받으므로, 어떤 동작 중에 끊고 들어와도 칼이 튀지 않는다.
 * <p>평면 좌표: x = 손목 쪽, y = 엄지 쪽 (손 단위). 각도 0 = 칼끝이 엄지 쪽, 양수 = 손가락 앞쪽으로 기운다.
 */
public final class Flip {
	/** 1 인치 = 손 단위 몇. 손 너비(1.6)를 실제 어른 손 3.4 인치로 본 값이다. */
	public static final float INCH = 0.44f;
	/** 잡는 곳: 세이프 핸들, 바이트 핸들, 피벗 사이(손가락에 걸어 돌릴 때). */
	public static final int SAFE = 0, BITE = 1, TANG = 2;
	/** 손가락 모양: 주먹, 집기, 검지에 걸기, 엄지 위로 굴리기. */
	public static final int FIST = 0, PINCH = 1, INDEX = 2, ROLL = 3, STYLES = 4;
	/** 빠르기 곡선: 부드럽게, 점점 빨라지다 탁 멈춤, 고르게. */
	public static final int SMOOTH = 0, SNAP = 1, SPIN = 2;

	/** 칼의 한순간. x y = 피벗 가운데의 평면 좌표, h = 손바닥 쪽 깊이, phi = 칼날 각도, a b = 세이프·바이트 핸들이 접힌 각도(도). */
	public static final class Knife {
		public float x, y, h, phi, a, b;
		public final float[] style = new float[STYLES];
		/** 지금 잡고 있는 점. 손가락이 여기로 온다. */
		public float gripX, gripY;

		public Knife copy() {
			Knife k = new Knife();
			k.x = x;
			k.y = y;
			k.h = h;
			k.phi = phi;
			k.a = a;
			k.b = b;
			k.gripX = gripX;
			k.gripY = gripY;
			System.arraycopy(style, 0, k.style, 0, STYLES);
			return k;
		}
	}

	private record Step(float ticks, int hold, float along, float x, float y, float h, float theta, int turns, float a, float b, int style, int curve) {
	}

	private Step[] steps = new Step[0];
	public float ticks;

	/** 평소 쥔 자리. */
	public static final float REST_X = -0.46f, REST_Y = 0.02f, REST_H = -0.44f, REST_ANGLE = 30f, REST_ALONG = 2.1f;
	/** 엄지와 검지로 집어 손바닥 앞에서 돌리는 자리. */
	public static final float PINCH_X = -1.62f, PINCH_Y = 0.42f, PINCH_H = -1.02f;

	/**
	 * @param along 잡는 점이 피벗에서 핸들을 따라 몇 인치 내려간 곳인가
	 * @param theta 끝났을 때 잡은 핸들의 각도(도)
	 * @param turns 0 = 가까운 쪽으로, n = 그쪽 방향으로 n 바퀴째에 멈춘다
	 */
	public Flip step(float ticks, int hold, float along, float x, float y, float h, float theta, int turns, float a, float b, int style, int curve) {
		steps = java.util.Arrays.copyOf(steps, steps.length + 1);
		steps[steps.length - 1] = new Step(ticks, hold, along, x, y, h, theta, turns, a, b, style, curve);
		this.ticks += ticks;
		return this;
	}

	/** 손가락 앞에서 집고 돌린다. */
	public Flip pinch(float ticks, int hold, float along, float theta, int turns, float a, float b, int curve) {
		return step(ticks, hold, along, PINCH_X, PINCH_Y, PINCH_H, theta, turns, a, b, PINCH, curve);
	}

	/** 두 핸들을 모아 주먹으로 쥔다. */
	public Flip fist(float ticks, float theta, int turns, int curve) {
		return step(ticks, SAFE, REST_ALONG, REST_X, REST_Y, REST_H, theta, turns, 0, 0, FIST, curve);
	}

	/** 손에 막 쥔 칼. */
	public static Knife rest() {
		Knife k = new Knife();
		k.h = REST_H;
		k.style[FIST] = 1;
		k.phi = REST_ANGLE;
		place(k, SAFE, REST_ALONG, REST_X, REST_Y, REST_ANGLE);
		return k;
	}

	/** 한 번 돌릴 때마다 만드는 재생 상태. */
	public static final class Play {
		private final Flip flip;
		private final Knife[] at;

		private Play(Flip flip, Knife from) {
			this.flip = flip;
			at = new Knife[flip.steps.length + 1];
			at[0] = from.copy();
			for (int i = 0; i < flip.steps.length; i++) {
				at[i + 1] = eval(at[i], flip.steps[i], 1f);
			}
		}

		public Knife at(float ticks) {
			float t = Math.max(0, ticks);
			for (int i = 0; i < flip.steps.length; i++) {
				if (t < flip.steps[i].ticks) {
					return eval(at[i], flip.steps[i], t / flip.steps[i].ticks);
				}
				t -= flip.steps[i].ticks;
			}
			return at[at.length - 1].copy();
		}

		public float ticks() {
			return flip.ticks;
		}
	}

	public Play from(Knife knife) {
		return new Play(this, knife);
	}

	// ---- 계산 --------------------------------------------------------------

	private static Knife eval(Knife from, Step s, float t) {
		Knife k = from.copy();
		float held = angle(from, s.hold), delta = wrap(s.theta - held);
		if (s.turns > 0) {
			delta = (delta < 20f ? delta + 360f : delta) + 360f * (s.turns - 1);
		} else if (s.turns < 0) {
			delta = (delta > -20f ? delta - 360f : delta) + 360f * (s.turns + 1);
		}
		float turn = curve(t, s.curve), move = smooth(Math.min(1f, t * 1.5f)), swing = s.curve == SMOOTH ? smooth(t) : t * t * (1.7f - 0.7f * t);
		k.a = joint(from.a, s.a, swing, t);
		k.b = joint(from.b, s.b, swing, t);
		k.h = from.h + (s.h - from.h) * move;
		// 지금 잡을 점이 있는 자리에서 목표 자리로 옮긴다
		float p = BalisongMesh.PIVOT * INCH, side = s.hold == SAFE ? p : s.hold == BITE ? -p : 0, g = s.along * INCH;
		float gx = from.x + cos(from.phi) * side + sin(held) * g, gy = from.y + sin(from.phi) * side - cos(held) * g;
		place(k, s.hold, s.along, gx + (s.x - gx) * move, gy + (s.y - gy) * move, held + delta * turn);
		float w = Math.min(1f, t * Math.max(2.2f, s.ticks / 2.2f));
		for (int i = 0; i < STYLES; i++) {
			k.style[i] = from.style[i] + ((i == s.style ? 1f : 0f) - from.style[i]) * w;
		}
		return k;
	}

	/** 접히는 각은 0~180 을 넘지 않고, 끝에 부딪히면 살짝 튄다. */
	private static float joint(float from, float to, float swing, float t) {
		float v = from + (to - from) * Math.min(1f, swing * 1.12f);
		if (Math.abs(to - from) > 100f && t > 0.88f) {
			v += (from - to) * 0.035f * (float) Math.sin((t - 0.88f) / 0.12f * Math.PI);
		}
		return Math.max(0f, Math.min(180f, v));
	}

	private static float angle(Knife k, int hold) {
		return hold == SAFE ? k.phi + k.a : hold == BITE ? k.phi - k.b : k.phi;
	}

	/** 잡은 점을 (x, y) 에, 잡은 핸들을 theta 로 놓았을 때 칼날의 자리. */
	private static void place(Knife k, int hold, float along, float x, float y, float theta) {
		float p = BalisongMesh.PIVOT * INCH, side = hold == SAFE ? p : hold == BITE ? -p : 0, g = along * INCH;
		k.phi = hold == SAFE ? theta - k.a : hold == BITE ? theta + k.b : theta;
		k.x = x - sin(theta) * g - cos(k.phi) * side;
		k.y = y + cos(theta) * g - sin(k.phi) * side;
		k.gripX = x;
		k.gripY = y;
	}

	private static float curve(float t, int kind) {
		return kind == SNAP ? t < 0.8f ? 1.03f * (float) Math.pow(t / 0.8f, 1.9) : 1f + 0.03f * (float) Math.cos((t - 0.8f) / 0.2f * Math.PI / 2) : kind == SPIN ? t + 0.10f * (float) Math.sin(Math.PI * t) * t : smooth(t);
	}

	private static float wrap(float d) {
		d %= 360f;
		return d > 180f ? d - 360f : d < -180f ? d + 360f : d;
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}

	private static float cos(float d) {
		return (float) Math.cos(Math.toRadians(d));
	}

	private static float sin(float d) {
		return (float) Math.sin(Math.toRadians(d));
	}
}
