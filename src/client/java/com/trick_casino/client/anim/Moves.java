package com.trick_casino.client.anim;

import com.trick_casino.kit.ShowPlan;
import org.joml.Matrix4f;

/** 몸동작 키프레임 표와, 그 자세에서 손이 어디 있는지. 게임 밖에서도 쓴다. */
public final class Moves {
	/** 몸: 높이, 앞뒤, 숙임, 돌기 / 윗몸: 숙임, 비틀기 / 오른팔: 앞으로, 벌림, 비틀기 / 왼팔 / 다리: 오른쪽, 왼쪽 / 고개. 높이와 앞뒤는 블록, 나머지는 도 */
	public static final int LIFT = 0, FWD = 1, LEAN = 2, SPIN = 3, BOW = 4, TWIST = 5, RP = 6, RY = 7, RR = 8, LP = 9, LY = 10, LR = 11, RL = 12, LL = 13, HEAD = 14, SIZE = 15;
	/** 끝인사: 오른손을 배에 대고 왼손을 뒤로 뺀다. */
	private static final float[] CURTSY = {LEAN, 30, HEAD, 22, RP, -52, RY, -62, LP, 34, LY, -24, LR, -26, RL, -14, LL, 20, LIFT, -.06f};

	/** 자랑 모션 여섯 가지 (ShowPlan 순서). 큰 박자는 ShowPlan 의 beats 와 같다. */
	static final float[][][] SHOWS = {
			// 큐브: 머리 위로 던져 흩고 → 두 손으로 끌어모아 맞추고 → 손끝에서 돌린다
			{key(0), key(7, LIFT, -.10f, LEAN, 8, RP, -40, LP, -40, RY, -18, LY, 18, RL, -18, LL, 18, HEAD, 8), key(14, LIFT, .14f, RP, -168, LP, -168, RY, -14, LY, 14, HEAD, -30, LEAN, -6), key(20, RP, -150, LP, -150, RY, 34, LY, -34, HEAD, -34, LEAN, -8), key(27, RP, -156, LP, -144, RY, 40, LY, -30, HEAD, -34, LEAN, -8, TWIST, 12), key(34, RP, -146, LP, -158, RY, 34, LY, -40, HEAD, -32, LEAN, -8, TWIST, -12), key(40, RP, -84, LP, -84, RY, -26, LY, 26, LEAN, 8, RL, -14, LL, 14, HEAD, 4),
					key(48, RP, -88, LP, -74, RY, -14, LY, 34, RR, 24, TWIST, 10, HEAD, 4), key(56, RP, -74, LP, -88, RY, -34, LY, 14, LR, -24, TWIST, -10, HEAD, 4), key(64, RP, -92, LP, -76, RY, -12, LY, 36, RR, 30, TWIST, 12, HEAD, 4), key(72, RP, -76, LP, -92, RY, -36, LY, 12, LR, -30, TWIST, -12, HEAD, 4), key(80, RP, -86, LP, -86, RY, -24, LY, 24, HEAD, 2), key(86, RP, -132, RY, 10, LP, -20, LY, -30, TWIST, 16, HEAD, -14, LEAN, -4), key(98, RP, -138, RY, 16, LP, 14, LY, -34, TWIST, 20, HEAD, -16, LEAN, -5), key(104, RP, -60, RY, -44, LP, -96, LY, -30, TWIST, -24, HEAD, -4), key(109, CURTSY), key(114, CURTSY), key(120)},
			// 카드: 두 팔 사이로 쏟고 → 등 뒤에 공작 부채를 펴고 → 하늘에 뿌린 뒤 한 장만 낚아챈다
			{key(0), key(6, RP, -60, LP, -60, RY, -20, LY, 20, LEAN, 4), key(12, RP, -150, RY, 52, LP, -34, LY, -40, TWIST, 14, HEAD, -10, LL, 12), key(24, RP, -138, RY, 62, LP, -44, LY, -52, TWIST, 18, HEAD, -8, LL, 12), key(28, RP, -90, RY, 50, LP, -90, LY, -50), key(32, LP, -150, LY, -52, RP, -34, RY, 40, TWIST, -14, HEAD, -10, RL, 12), key(42, LP, -138, LY, -62, RP, -44, RY, 52, TWIST, -18, HEAD, -8, RL, 12), key(46, RP, -80, RY, -50, LP, -80, LY, 50, LEAN, 12, HEAD, 14, RL, -10, LL, 10), key(53, RP, -96, RY, 74, LP, -96, LY, -74, LEAN, -6, HEAD, -10, LIFT, .04f), key(66, RP, -104, RY, 78, LP, -104, LY, -78, LEAN, -7, HEAD, -12, TWIST, 6, LIFT, .04f), key(77, RP, -92, RY, 72, LP, -92, LY, -72, LEAN, -5, HEAD, -10, TWIST, -6),
					key(82, RP, -168, RY, -10, LP, -168, LY, 10, LEAN, -8, HEAD, -26, LIFT, .12f), key(92, RP, -128, RY, 44, LP, -128, LY, -44, HEAD, -24, LEAN, -5, SPIN, 180), key(102, RP, -120, RY, 34, LP, -60, LY, -40, HEAD, -14, SPIN, 360), key(108, RP, -98, RY, -8, LP, 26, LY, -20, HEAD, 0, TWIST, -12, SPIN, 360), key(113, turned(CURTSY)), key(118, turned(CURTSY)), key(124, SPIN, 360)},
			// 칩: 두 손 사이에 칩 다리를 놓고 → 저글링 → 손바닥 위에 탑을 쌓는다
			{key(0), key(6, RP, -58, LP, -58, RY, 10, LY, -10, LEAN, 4), key(12, RP, -84, RY, 48, LP, -84, LY, -48, HEAD, 4), key(23, RP, -100, RY, 54, LP, -70, LY, -54, TWIST, 10), key(34, RP, -70, RY, 54, LP, -100, LY, -54, TWIST, -10), key(44, RP, -84, RY, 40, LP, -84, LY, -40), key(46, RP, -62, RY, 14, LP, -62, LY, -14, HEAD, -16), key(52, RP, -78, RY, 16, LP, -56, LY, -16, HEAD, -18), key(58, RP, -56, RY, 16, LP, -78, LY, -16, HEAD, -18), key(64, RP, -78, RY, 16, LP, -56, LY, -16, HEAD, -18), key(70, RP, -56, RY, 16, LP, -78, LY, -16, HEAD, -18), key(76, RP, -78, RY, 16, LP, -56, LY, -16, HEAD, -18), key(82, RP, -60, RY, 16, LP, -70, LY, -16, HEAD, -18),
					key(86, RP, -94, RY, -4, LP, -30, LY, -34, HEAD, -8, LEAN, 2), key(100, RP, -98, RY, -2, LP, -20, LY, -46, HEAD, -8), key(106, RP, -60, RY, -36, LP, -70, LY, 40, TWIST, 10, LEAN, 8), key(110, CURTSY), key(115, CURTSY), key(120)},
			// 요요: 크게 세 바퀴 돌리고 → 두 손 사이에 별을 걸고 → 허리를 감아 돌려 받는다
			{key(0), key(6, RP, 40, RY, 6, TWIST, 18, LEAN, 4), key(14, RP, -90, RY, 6, TWIST, -8, RL, -12, LL, 14), key(22, RP, -170, RY, 6, LEAN, -4, HEAD, -8), key(26, RP, -80, RY, 6, LEAN, 2), key(33, RP, -170, RY, 6, LEAN, -4, HEAD, -8), key(37, RP, -80, RY, 6, LEAN, 2), key(43, RP, -165, RY, 6, LEAN, -4, HEAD, -6), key(48, RP, -112, LP, -112, RY, 18, LY, -18, HEAD, -6), key(56, RP, -122, LP, -106, RY, 22, LY, -20, TWIST, 6, HEAD, -8), key(66, RP, -106, LP, -122, RY, 20, LY, -22, TWIST, -6, HEAD, -8), key(76, RP, -118, LP, -118, RY, 20, LY, -20, HEAD, -8), key(84, RP, -88, RY, 60, LP, -40, LY, -40, TWIST, 16),
					key(90, RP, -96, RY, 70, LP, -50, LY, -50, SPIN, 120), key(97, RP, -90, RY, 66, LP, -50, LY, -50, SPIN, 260), key(104, RP, -96, RY, 40, LP, -30, LY, -30, SPIN, 360), key(108, RP, -72, RY, -10, LP, 10, SPIN, 360, LEAN, 6, RL, -10, LL, 12), key(113, turned(CURTSY)), key(118, turned(CURTSY)), key(124, SPIN, 360)},
			// 발리송: 두 손을 오가고 → 높이 던져 돌며 등 뒤로 받고 → 접어 넣는다
			{key(0), key(5, RP, -40, RY, -20, TWIST, -14), key(10, RP, -86, RY, 24, TWIST, 10, LP, -30, LY, -10), key(16, RP, -96, RY, -10, TWIST, -8, LP, -60, LY, -20), key(22, RP, -80, RY, 26, TWIST, 12, LP, -76, LY, -20), key(27, RP, -66, RY, 20, LP, -96, LY, -10, TWIST, -14), key(33, LP, -84, LY, 24, RP, -60, RY, 16, TWIST, -10), key(37, LP, -96, LY, -20, RP, -84, RY, 14, TWIST, 10), key(42, LIFT, -.12f, LEAN, 10, RP, -40, RY, 0, LP, -20, RL, -20, LL, 20), key(45, LIFT, .10f, RP, -172, RY, 0, HEAD, -30, LEAN, -6), key(52, RP, -130, RY, 40, LP, -60, LY, -50, HEAD, -30, SPIN, 90), key(60, RP, -60, RY, 50, LP, -60, LY, -50, HEAD, -16, SPIN, 300), key(66, LP, 44, LY, 40, RP, -80, RY, 50, SPIN, 360, LEAN, 10, HEAD, 6), key(73, LP, 40, LY, 34, RP, -70, RY, 60, SPIN, 360, LEAN, 8), key(78, RP, -100, RY, 10, LP, -20, SPIN, 360, TWIST, 10),
					key(84, RP, -90, RY, 34, SPIN, 360, TWIST, 14), key(90, RP, -104, RY, -14, SPIN, 360, TWIST, -10), key(96, RP, -84, RY, 30, SPIN, 360, TWIST, 14), key(102, RP, -66, RY, 4, SPIN, 360, HEAD, 6), key(107, turned(CURTSY)), key(111, turned(CURTSY)), key(116, SPIN, 360)},
			// 펜: 손등을 타고 돌리고 → 팔에서 팔로 굴리고 → 허공에 서명한다
			{key(0), key(6, RP, -60, RY, 4), key(12, RP, -92, RY, 20, TWIST, 8, LP, 10, LY, -16), key(22, RP, -100, RY, 6, TWIST, -4, LP, 14, LY, -20), key(32, RP, -90, RY, 26, TWIST, 10, LP, 10, LY, -16), key(40, RP, -92, RY, 78, LP, -92, LY, -78, HEAD, 4), key(50, RP, -100, RY, 82, LP, -84, LY, -82, TWIST, 3, HEAD, 0), key(60, RP, -84, RY, 82, LP, -100, LY, -82, TWIST, -3), key(70, RP, -92, RY, 78, LP, -92, LY, -78), key(74, RP, -150, RY, -34, TWIST, -20, LP, 10, LY, -20, HEAD, -8), key(80, RP, -96, RY, -20, TWIST, -14, LP, 12, LY, -22), key(85, RP, -142, RY, -8, TWIST, -6, LP, 12, LY, -22), key(90, RP, -92, RY, 6, TWIST, 2, LP, 12, LY, -22), key(95, RP, -136, RY, 22, TWIST, 10, LP, 12, LY, -22), key(100, RP, -76, RY, -28, TWIST, -14, LP, 16, LY, -26),
					key(104, RP, -100, RY, 20, TWIST, 14, LEAN, -4), key(106, RP, -92, RY, 0, TWIST, 6, LEAN, 8, RL, -14, LL, 14), key(110, CURTSY), key(115, CURTSY), key(120)},
	};

	private Moves() {
	}

	public static float[] key(float tick, float... values) {
		float[] k = new float[SIZE + 1];
		k[SIZE] = tick;
		for (int i = 0; i < values.length; i += 2) {
			k[(int) values[i]] = values[i + 1];
		}
		return k;
	}

	/** 한 바퀴 돈 뒤의 자세. */
	private static float[] turned(float[] pose) {
		float[] out = java.util.Arrays.copyOf(pose, pose.length + 2);
		out[pose.length] = SPIN;
		out[pose.length + 1] = 360;
		return out;
	}

	public static float[] sample(float[][] keys, float t) {
		int i = 1;
		while (i < keys.length - 1 && t > keys[i][SIZE]) {
			i++;
		}
		float[] a = keys[i - 1], b = keys[i], now = new float[SIZE];
		float k = Math.max(0, Math.min(1, (t - a[SIZE]) / Math.max(1, b[SIZE] - a[SIZE])));
		// 짧은 구간은 치고 들어가고, 긴 구간은 부드럽게
		k = b[SIZE] - a[SIZE] <= 3.1f ? 1 - (1 - k) * (1 - k) : k * k * (3 - 2 * k);
		for (int c = 0; c < SIZE; c++) {
			now[c] = a[c] + (b[c] - a[c]) * k;
		}
		return now;
	}

	public static float[] show(ShowPlan plan, float t) {
		return sample(SHOWS[plan.ordinal()], t);
	}

	/** 몸 전체의 자리. 원점 = 발밑, z+ 를 보고 서며 오른손은 x- 쪽. 결과는 모델 좌표계(y 아래, 1/16 칸). */
	public static Matrix4f body(float[] now) {
		float k = (float) Math.PI / 180;
		return new Matrix4f().rotateY((float) Math.PI).translate(0, now[LIFT] + .7f, -now[FWD]).rotateY(-now[SPIN] * k).rotateX(-now[LEAN] * k).translate(0, -.7f, 0).scale(-.9375f, -.9375f, .9375f).translate(0, -1.501f, 0).scale(1f / 16f);
	}

	public static Matrix4f arm(float[] now, boolean left) {
		float k = (float) Math.PI / 180;
		return body(now).translate(left ? 5 : -5, 2, 0).rotateZ(now[left ? LR : RR] * k).rotateY(now[left ? LY : RY] * k).rotateX(now[left ? LP : RP] * k);
	}

	/** 손의 좌표계. 단위 = 블록, y+ = 손끝이 가리키는 쪽, z- = 엄지 쪽. */
	public static Matrix4f hand(float[] now, boolean left) {
		return arm(now, left).translate(left ? 1 : -1, 10.6f, 0).scale(16f / .9375f);
	}
}
