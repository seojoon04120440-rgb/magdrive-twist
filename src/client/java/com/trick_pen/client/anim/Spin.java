package com.trick_pen.client.anim;

/**
 * 펜 스핀 대본. 펜은 "지금 닿아 있는 손가락 자리"를 축으로 돈다. 한 줄에 어디를 축으로, 어느 손가락이, 몇 바퀴 돌리는가만 적는다.
 * 발리송의 Flip 처럼 시작 자세를 정해 두지 않고 그 순간의 펜을 이어받으므로, 빠르게 끊고 들어와도 펜이 튀지 않는다.
 * <p>평면 좌표: x = 손목 쪽(+), y = 엄지 쪽(+), h = 손등 쪽(+). 각도 0 = 펜촉이 엄지 쪽, 양수 = 손가락 앞쪽으로 기운다.
 */
public final class Spin {
	/** 1 인치 = 손 단위 몇. 발리송과 같은 실물 비율이다. */
	public static final float INCH = 0.44f;
	/** 손가락 모양: 세 손가락으로 쥠, 엄지 위로 돌림, 검지와 중지 사이, 중지와 약지 사이, 주먹, 활짝 폄. */
	public static final int HOLD = 0, THUMB = 1, SLOT12 = 2, SLOT23 = 3, FIST = 4, OPEN = 5, STYLES = 6;
	/** 빠르기 곡선: 부드럽게, 점점 빨라지다 탁 멈춤, 고르게. */
	public static final int SMOOTH = 0, SNAP = 1, EVEN = 2;
	/** 엄지의 굵기 (손 단위). 엄지 위로 돌 때 펜은 이만큼 떨어져 구른다. */
	private static final float THUMB_WIDTH = 0.20f;
	/** 손가락 모양마다 축이 놓이는 자리 {x, y, h}. */
	private static final float[][] AT = {{-1.62f, 0.40f, -0.98f}, {-1.34f, 0.66f, -1.02f}, {-1.66f, 0.36f, -0.72f}, {-1.70f, -0.06f, -0.72f}, {-0.50f, 0.04f, -0.46f}, {-1.60f, 1.60f, -0.90f}};

	/** 펜의 한순간. x y h = 축, along = 축이 펜 가운데에서 몇 인치 떨어졌나, phi = 평면 위의 각도(도), elev = 손바닥 앞으로 일어선 각도(도), roll = 제 축으로 구른 각도(도). */
	public static final class Pen {
		public float x, y, h, along, phi, elev, roll;
		public final float[] style = new float[STYLES];

		public Pen copy() {
			Pen p = new Pen();
			p.x = x;
			p.y = y;
			p.h = h;
			p.along = along;
			p.phi = phi;
			p.elev = elev;
			p.roll = roll;
			System.arraycopy(style, 0, p.style, 0, STYLES);
			return p;
		}
	}

	private record Step(float ticks, int style, float x, float y, float h, float phi, int turns, float elev, float along, int curve) {
	}

	private Step[] steps = new Step[0];
	public float ticks;

	/**
	 * @param phi   끝났을 때의 각도
	 * @param turns 0 = 가까운 쪽으로, n = 그쪽 방향으로 n 바퀴째에 멈춘다
	 * @param elev  0 = 손바닥과 나란히, 90 = 이쪽을 똑바로 가리킨다. 비스듬히 세운 채 돌리면 원뿔을 그린다(차지)
	 */
	public Spin step(float ticks, int style, float phi, int turns, float elev, float along, int curve) {
		return at(ticks, style, 0, 0, 0, phi, turns, elev, along, curve);
	}

	/** 자리를 조금 옮긴 한 걸음. */
	public Spin at(float ticks, int style, float dx, float dy, float dh, float phi, int turns, float elev, float along, int curve) {
		steps = java.util.Arrays.copyOf(steps, steps.length + 1);
		steps[steps.length - 1] = new Step(ticks, style, AT[style][0] + dx, AT[style][1] + dy, AT[style][2] + dh, phi, turns, elev, along, curve);
		this.ticks += ticks;
		return this;
	}

	/** 세 손가락으로 가볍게 쥔 펜. */
	public static Pen rest() {
		Pen p = new Pen();
		p.x = AT[HOLD][0];
		p.y = AT[HOLD][1];
		p.h = AT[HOLD][2];
		p.phi = REST;
		p.along = REST_ALONG;
		p.elev = 8;
		p.style[HOLD] = 1;
		return p;
	}

	public static final float REST = 38f, REST_ALONG = 0.5f;

	/** 한 번 재생할 때마다 만드는 상태. */
	public static final class Play {
		private final Spin spin;
		private final Pen[] at;

		private Play(Spin spin, Pen from) {
			this.spin = spin;
			at = new Pen[spin.steps.length + 1];
			at[0] = from.copy();
			for (int i = 0; i < spin.steps.length; i++) {
				at[i + 1] = eval(at[i], spin.steps[i], 1f);
			}
		}

		public Pen at(float ticks) {
			float t = Math.max(0, ticks);
			for (int i = 0; i < spin.steps.length; i++) {
				if (t < spin.steps[i].ticks) {
					return eval(at[i], spin.steps[i], t / spin.steps[i].ticks);
				}
				t -= spin.steps[i].ticks;
			}
			return at[at.length - 1].copy();
		}

		public float ticks() {
			return spin.ticks;
		}
	}

	public Play from(Pen pen) {
		return new Play(this, pen);
	}

	/** 엄지 위에서 구르는 만큼 펜이 축에서 떨어진 거리. */
	public static float offset(Pen p) {
		return THUMB_WIDTH * p.style[THUMB];
	}

	private static Pen eval(Pen from, Step s, float t) {
		Pen p = from.copy();
		float delta = wrap(s.phi - from.phi);
		if (s.turns > 0) {
			delta = (delta < 20f ? delta + 360f : delta) + 360f * (s.turns - 1);
		} else if (s.turns < 0) {
			delta = (delta > -20f ? delta - 360f : delta) + 360f * (s.turns + 1);
		}
		float turn = curve(t, s.curve), move = smooth(Math.min(1f, t * 1.35f));
		p.phi = from.phi + delta * turn;
		p.roll = from.roll + 0.35f * delta * turn;
		p.elev = from.elev + (s.elev - from.elev) * move;
		p.along = from.along + (s.along - from.along) * move;
		p.x = from.x + (s.x - from.x) * move;
		p.y = from.y + (s.y - from.y) * move;
		p.h = from.h + (s.h - from.h) * move;
		float w = Math.min(1f, t * Math.max(1.8f, s.ticks / 2.2f));
		for (int i = 0; i < STYLES; i++) {
			p.style[i] = from.style[i] + ((i == s.style ? 1f : 0f) - from.style[i]) * w;
		}
		return p;
	}

	private static float curve(float t, int kind) {
		return kind == SNAP ? t < 0.8f ? 1.03f * (float) Math.pow(t / 0.8f, 1.6) : 1f + 0.03f * (float) Math.cos((t - 0.8f) / 0.2f * Math.PI / 2) : kind == EVEN ? t : smooth(t);
	}

	private static float wrap(float d) {
		d %= 360f;
		return d > 180f ? d - 360f : d < -180f ? d + 360f : d;
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}
}
