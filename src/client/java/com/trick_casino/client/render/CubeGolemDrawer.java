package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_casino.boss.GolemMove;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 큐브 골렘. 온몸이 떠 있는 큐브이고, 마디마다 푸른 자석 알이 이어 준다. 몸통이 벌어지면 코어가 보인다. 키 3.6 블록. */
public final class CubeGolemDrawer {
	private static final float HIP = 1.28f, SHOULDER = 1.12f, THIGH = .56f, SHIN = .52f, ARM = .72f, FORE = .68f;
	private static final float[] REST = rest();
	private static final Key[][] MOVES = moves();
	private static final int BLUE = 0x5AC8FF, RED = 0xFF4A3A;
	private static Sculpt ball, plate, eyes, mouth, core, cage;

	private CubeGolemDrawer() {
	}

	private static float rad(float d) {
		return (float) Math.toRadians(d);
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = 1.12f;
		p[LX] = -1.12f;
		p[RY] = p[LY] = -1.00f;
		p[RZ] = p[LZ] = -.26f;
		p[FRX] = .42f;
		p[FLX] = -.42f;
		return p;
	}

	private static Key k(float t, boolean snap, float... c) {
		return new Key(t, of(REST, c), snap);
	}

	private static Key[][] moves() {
		Key[][] m = new Key[GolemMove.values().length][];
		m[1] = new Key[] {k(0, false, Y, -1.0f, LEAN, 30f, RX, .6f, RY, -1.3f, RZ, -.4f, LX, -.6f, LY, -1.3f, LZ, -.4f, NOD, -30f), k(22, false, Y, -.5f, LEAN, 20f, NOD, -20f), k(32, true, LEAN, -16f, Y, .10f, RX, 1.6f, RY, .5f, RZ, 0f, LX, -1.6f, LY, .5f, LZ, 0f, NOD, 24f), k(50, false, LEAN, -12f, Y, .08f, RX, 1.55f, RY, .4f, LX, -1.55f, LY, .4f, NOD, 18f), k(64, false)};
		m[2] = new Key[] {k(0, false), k(18, false, LEAN, 28f, Y, -.30f, RX, .3f, RY, -.4f, RZ, -1.0f, LX, -.3f, LY, -.4f, LZ, -1.0f, NOD, -20f), k(30, true, LEAN, -20f, Y, .12f, RX, 1.6f, RY, .6f, RZ, .1f, LX, -1.6f, LY, .6f, LZ, .1f, NOD, 26f), k(46, false, LEAN, -16f, RX, 1.55f, RY, .5f, LX, -1.55f, LY, .5f, NOD, 20f), k(60, false)};
		float[] knee = of(REST, LEAN, 36f, Y, -.62f, RX, .95f, RY, -1.25f, RZ, -.75f, LX, -.95f, LY, -1.12f, LZ, -.3f, FRZ, .50f, FLZ, -.28f, NOD, -24f, ROLL, -6f);
		m[3] = new Key[] {k(0, false), k(5, true, LEAN, -20f, RX, 1.4f, RY, .3f, LX, -1.4f, LY, .3f, NOD, 20f), new Key(16, knee, false), new Key(44, of(knee, LEAN, 40f, NOD, -30f), false), new Key(76, knee, false), k(90, false)};
		float[] jolt = of(knee, LEAN, -8f, RX, 1.45f, RY, -.1f, RZ, .1f, LX, -1.45f, LY, -.1f, LZ, .1f, NOD, 20f, Y, -.46f);
		m[4] = new Key[] {new Key(0, knee, false), new Key(10, of(knee, LEAN, 26f), false), new Key(14, jolt, true), new Key(18, knee, false), new Key(20, jolt, true), new Key(24, knee, false), new Key(27, jolt, true), new Key(32, knee, false), new Key(35, jolt, true), new Key(43, of(knee, LEAN, 44f), false), new Key(47, of(jolt, LEAN, -28f, Y, -.3f, NOD, 32f), true), new Key(58, of(jolt, LEAN, -20f), false), new Key(68, knee, false)};
		m[5] = new Key[] {k(0, false), k(6, true, LEAN, -24f, RX, 1.6f, RY, .5f, LX, -1.6f, LY, .5f, NOD, 28f), new Key(26, knee, false), new Key(50, of(knee, LEAN, 58f, Y, -.95f, NOD, -36f), true), new Key(70, of(knee, LEAN, 60f, Y, -1.0f, NOD, -38f), false)};
		m[6] = new Key[] {k(0, false), k(13, false, LEAN, -22f, Y, .10f, RX, .55f, RY, 1.32f, RZ, .15f, LX, -.55f, LY, 1.32f, LZ, .15f, NOD, 14f), k(17, false, LEAN, -26f, Y, .14f, RX, .5f, RY, 1.38f, RZ, .25f, LX, -.5f, LY, 1.38f, LZ, .25f, NOD, 18f), k(20, true, LEAN, 46f, Y, -.34f, RX, .5f, RY, -1.0f, RZ, -1.15f, LX, -.5f, LY, -1.0f, LZ, -1.15f, NOD, -26f), k(34, false, LEAN, 42f, Y, -.30f, RX, .5f, RY, -1.0f, RZ, -1.1f, LX, -.5f, LY, -1.0f, LZ, -1.1f, NOD, -22f), k(46, false)};
		m[7] = new Key[] {k(0, false), k(12, false, TWIST, -50f, LEAN, 8f, Y, -.14f, RX, 1.3f, RY, -.2f, RZ, .5f, LX, -.6f, LY, -.6f, LZ, -1.0f), k(18, true, TWIST, 50f, LEAN, 16f, Y, -.18f, RX, .6f, RY, -.7f, RZ, -1.0f, LX, -1.3f, LY, -.2f, LZ, .5f), k(34, true, TWIST, -50f, LEAN, 14f, Y, -.16f, RX, 1.3f, RY, -.2f, RZ, .5f, LX, -.6f, LY, -.7f, LZ, -1.0f), k(50, true, TWIST, 50f, LEAN, 16f, Y, -.18f, RX, .6f, RY, -.7f, RZ, -1.0f, LX, -1.3f, LY, -.2f, LZ, .5f), k(66, true, TWIST, -50f, LEAN, 12f, Y, -.16f, RX, 1.3f, RY, -.2f, RZ, .5f, LX, -.6f, LY, -.7f, LZ, -1.0f), k(84, false)};
		m[8] = new Key[] {k(0, false), k(12, false, LEAN, 24f, Y, -.24f, RX, .5f, RY, -1.2f, RZ, -.5f, LX, -.5f, LY, -1.2f, LZ, -.5f, NOD, -14f), k(18, true, LEAN, -20f, Y, .16f, RX, .7f, RY, 1.4f, RZ, .1f, LX, -.7f, LY, 1.4f, LZ, .1f, NOD, 34f), k(66, false, LEAN, -16f, Y, .10f, RX, .8f, RY, 1.3f, RZ, 0f, LX, -.8f, LY, 1.3f, LZ, 0f, NOD, 30f), k(80, false)};
		m[10] = new Key[] {k(0, false), k(14, true, LEAN, -16f, Y, -.10f, RX, 1.6f, RY, .1f, RZ, .3f, LX, -1.6f, LY, .1f, LZ, .3f, NOD, 10f, FRX, .6f, FLX, -.6f), k(44, false, LEAN, -20f, Y, -.12f, RX, 1.65f, RY, .2f, RZ, .4f, LX, -1.65f, LY, .2f, LZ, .4f, NOD, 12f, FRX, .62f, FLX, -.62f), k(48, true, LEAN, 26f, RX, .35f, RY, -.35f, RZ, -1.1f, LX, -.35f, LY, -.35f, LZ, -1.1f, NOD, -14f), k(62, false, LEAN, 20f, RX, .4f, RY, -.4f, RZ, -1.05f, LX, -.4f, LY, -.4f, LZ, -1.05f, NOD, -10f), k(80, false)};
		return m;
	}

	public static float[] pose(float walk, float pace, int move, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk), breath = (float) Math.sin(age * .07f);
		float[] p = of(REST, FRZ, -.34f * s * pace, FLZ, .34f * s * pace, FRY, .20f * Math.max(0, c) * pace, FLY, .20f * Math.max(0, -c) * pace, ROLL, 6f * c * pace, TWIST, 10f * s * pace, Y, .05f * Math.abs(s) * pace + .03f * breath, RY, -1.0f + .05f * breath, LY, -1.0f + .05f * (float) Math.sin(age * .07f + .8f), RZ, -.26f + .34f * s * pace, LZ, -.26f - .34f * s * pace);
		Key[] keys = move <= 0 || move >= MOVES.length ? null : MOVES[move];
		if (keys == null) {
			return p;
		}
		float end = GolemMove.byId(move).total;
		return mix(p, sample(keys, time), Math.min(smooth(time / 5f + (move == 1 ? 1 : 0)), move == 5 ? 1 : smooth((end - time) / 7f)));
	}

	/** 온몸의 조각이 흩어진 정도 0~1. */
	public static float scattered(int move, float t) {
		return switch (GolemMove.byId(move)) {
			case SCATTER -> smooth((t - 12) / 8f) * (1 - smooth((t - 74) / 26f));
			case INTRO -> 1 - smooth((t + 4) / 26f);
			case FALL -> smooth((t - 44) / 22f);
			default -> 0;
		};
	}

	/** 몸통이 벌어져 코어가 드러난 정도. */
	public static float open(int move, float t) {
		return switch (GolemMove.byId(move)) {
			case MAGNET -> smooth((t - 6) / 10f) * (1 - smooth((t - 60) / 12f));
			case SCATTER -> smooth((t - 10) / 8f) * (1 - smooth((t - 100) / 10f));
			case STAGGER -> .8f * smooth((t - 6) / 10f) * (1 - smooth((t - 78) / 8f));
			case CAUGHT -> .9f;
			case SHIFT -> smooth((t - 26) / 5f) * (1 - smooth((t - 48) / 10f));
			case FALL -> .8f;
			default -> 0;
		};
	}

	private static float[] r(float y, float radius) {
		return new float[] {y, radius, radius};
	}

	private static void build() {
		ball = new Sculpt().ball(NEON_BLUE, .085f, .085f, .085f, 16, true).loft(CHROME, 20, 2f, r(-.022f, .080f), r(-.018f, .115f), r(.018f, .115f), r(.022f, .080f)).done();
		plate = new Sculpt().loft(DARK, 28, 4f, new float[] {-.05f, 0, 0}, new float[] {-.05f, .34f, .24f}, new float[] {.04f, .38f, .27f}, new float[] {.05f, 0, 0}).loft(BRASS, 28, 4f, new float[] {-.02f, .365f, .255f}, new float[] {-.015f, .40f, .285f}, new float[] {.015f, .40f, .285f}, new float[] {.02f, .375f, .265f}).done();
		eyes = new Sculpt();
		for (int k = -1; k <= 1; k += 2) {
			eyes.reset().move(k * .165f, .05f, -.345f).turn(0, 0, k * 14).box(PATENT, .105f, .060f, .016f, .012f);
		}
		eyes.done();
		mouth = new Sculpt();
		for (int k = -1; k <= 1; k += 2) {
			mouth.reset().tube(SPOT, 7, .026f, .020f, true, new float[] {k * .085f, .035f, -.366f}, new float[] {k * .16f, .065f, -.366f}, new float[] {k * .245f, .085f, -.366f});
		}
		mouth.done();
		core = new Sculpt().ball(SPOT, .30f, .30f, .30f, 24, true).done();
		cage = new Sculpt();
		for (int i = 0; i < 3; i++) {
			cage.reset().turn(i == 1 ? 90 : 0, 0, i == 2 ? 90 : 0).loft(CHROME, 32, 2f, r(-.025f, .335f), r(-.02f, .365f), r(.02f, .365f), r(.025f, .335f));
		}
		cage.done();
	}

	private static void cube(Painter p, Matrix4f m, float piece, float progress, float explode, float glow, boolean high) {
		CubeLook look = new CubeLook().progress(Math.max(0, Math.min(SolveScript.LENGTH, progress)));
		look.explode = explode;
		look.glow = glow;
		look.highDetail = false; // 몸이 커서 보통 모양으로도 매끈하다
		CubeDrawer.draw(p, m.scale(piece), look);
	}

	/** 흩어졌을 때 조각 덩이 i 가 떠도는 자리 (골렘 기준). */
	private static Vector3f drift(int i, float age) {
		float a = i * 2.39996f + age * (.05f + .012f * (i % 3)), r = 2.2f + 1.5f * ((i * .37f) % 1f);
		return new Vector3f((float) Math.cos(a) * r, 1.3f + 1.4f * (float) Math.sin(i * 1.7f + age * .06f), (float) Math.sin(a) * r);
	}

	/** @param health 남은 체력 0~1. 다칠수록 몸이 뒤섞이고 빨리 돈다 */
	public static void draw(Painter painter, Matrix4f base, float[] p, int move, float time, float look, float nod, float age, float health, float glow, boolean fine) {
		if (ball == null) {
			build();
		}
		GolemMove now = GolemMove.byId(move);
		float solved = SolveScript.LENGTH * (.25f + .75f * health), idle = SolveScript.LENGTH * (.5f + .5f * (float) Math.sin(age * .012f));
		int light = health < .5f ? RED : BLUE;
		if (now == GolemMove.LEAP && time > 6 && time < 88) {
			// 한 덩어리의 거대한 큐브: 뛰어오르며 뒤집히고, 내려앉으며 눌린다
			float in = Math.min(smooth((time - 6) / 7f), smooth((88 - time) / 7f)), hop = (time - 18) / 24f, k = hop < 0 || hop >= 3 ? 0 : hop % 1f, up = (float) Math.sin(Math.PI * Math.min(1, k / .75f)), squash = k > .75f ? 1 - .22f * (float) Math.sin((k - .75f) / .25f * Math.PI) : 1;
			Matrix4f m = new Matrix4f(base).translate(0, 1.15f + 3.4f * (k < .75f ? up : 0), 0).scale(1, squash, 1).rotateX(-(hop < 0 ? 0 : (float) Math.floor(hop) + smooth(k / .75f)) * (float) Math.PI / 2);
			cube(painter, m, .74f * (.6f + .4f * in), solved + age % 3 * .3f, 1.4f * (1 - in), .6f * glow, fine);
			return;
		}
		float apart = scattered(move, time), chest = open(move, time);
		Matrix4f trunk = new Matrix4f(base).translate(0, p[Y] + HIP, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		float shiver = now == GolemMove.MAGNET && time < 48 ? .02f * (float) Math.sin(age * 4) : 0;
		// 코어
		if (chest > .02f || apart > .02f) {
			Matrix4f heart = new Matrix4f(trunk).translate(shiver, .70f, 0);
			float beat = 1 + .08f * (float) Math.sin(age * .5f);
			core.draw(painter, new Matrix4f(heart).scale(beat), fine, 0xFFFFFF, light, 1f);
			cage.draw(painter, new Matrix4f(heart).rotateY(age * .09f).rotateX(age * .06f), fine, 0xFFFFFF, 0, 0);
		}
		Matrix4f back = new Matrix4f(base).invert().mul(trunk);
		int n = 0;
		place(painter, base, new Matrix4f(back).translate(shiver, .70f, 0).rotateY(.04f * (float) Math.sin(age * .05f)), apart, n++, age, .40f, solved, .35f * chest + 1.3f * apart, .4f + .6f * chest, fine);
		// 어깨 판
		if (apart < .5f) {
			plate.draw(painter, new Matrix4f(trunk).translate(0, 1.42f, 0).scale(1.35f, 1, 1.35f), fine, 0xFFFFFF, 0, 0);
			plate.draw(painter, new Matrix4f(trunk).translate(0, -.02f, 0).scale(1.0f, 1, 1.0f), fine, 0xFFFFFF, 0, 0);
		}
		Matrix4f head = new Matrix4f(back).translate(0, 1.86f + .03f * (float) Math.sin(age * .09f), -.06f).rotateY(rad(p[TWIST] * .6f - look)).rotateX(rad(-nod - p[NOD] + p[LEAN] * .5f));
		place(painter, base, head, apart, n++, age, .215f, SolveScript.LENGTH, 0, .5f, fine);
		if (apart < .6f) {
			Matrix4f face = new Matrix4f(base).mul(head);
			eyes.draw(painter, face, fine, 0xFFFFFF, 0, 0);
			mouth.draw(painter, face, fine, 0xFFFFFF, light, glow);
			ball.draw(painter, new Matrix4f(trunk).translate(0, 1.52f, -.03f), fine, 0xFFFFFF, light, glow);
		}
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			Vector3f hip = back.transformPosition(new Vector3f(sx * .36f, -.05f, 0)), foot = new Vector3f(p[f], .20f + p[f + 1], p[f + 2]);
			Matrix4f[] leg = limb(hip, new Vector3f(foot).add(0, .12f, 0), new Vector3f(sx * .3f, 0, -1), THIGH, SHIN);
			place(painter, base, new Matrix4f(leg[0]).translate(0, -THIGH * .5f, 0), apart, n++, age, .135f, idle, 0, .4f, false);
			place(painter, base, new Matrix4f(leg[1]).translate(0, -SHIN * .55f, 0), apart, n++, age, .140f, SolveScript.LENGTH - idle, 0, .4f, false);
			place(painter, base, new Matrix4f().translate(foot.x, foot.y - .01f, foot.z - .06f).rotateY(rad(-sx * 10)).scale(1.15f, .82f, 1.4f), apart, n++, age, .150f, SolveScript.LENGTH, 0, .4f, fine);
			// 팔: 어깨에서 떨어져 떠 있다
			Matrix4f[] arm = limb(new Vector3f(sx * 1.00f, SHOULDER + .08f, 0), new Vector3f(p[h], SHOULDER + p[h + 1], p[h + 2]), new Vector3f(sx * .8f, -.4f, .6f), ARM, FORE);
			place(painter, base, new Matrix4f(back).translate(sx * .95f, SHOULDER + .10f, 0).rotateZ(-sx * .25f), apart, n++, age, .190f, idle, 0, .4f, fine);
			place(painter, base, new Matrix4f(back).mul(arm[0]).translate(0, -ARM * .72f, 0), apart, n++, age, .120f, solved, 0, .4f, false);
			place(painter, base, new Matrix4f(back).mul(arm[1]).translate(0, -FORE * .40f, 0), apart, n++, age, .140f, idle, 0, .4f, false);
			float spin = now == GolemMove.TURN ? age * .35f : 0;
			place(painter, base, new Matrix4f(back).mul(arm[1]).translate(0, -FORE - .10f, 0).rotateY(rad(sx * 20) + spin), apart, n++, age, .235f, solved, now == GolemMove.SLAM && time > 14 && time < 24 ? .12f : 0, .5f, fine);
			if (apart < .4f) {
				for (Matrix4f joint : new Matrix4f[] {new Matrix4f(base).mul(leg[1]), new Matrix4f(trunk).mul(arm[1]), new Matrix4f(base).translate(hip)}) {
					ball.draw(painter, joint.scale(.9f), false, 0xFFFFFF, light, glow);
				}
			}
		}
	}

	private static void place(Painter painter, Matrix4f base, Matrix4f at, float apart, int i, float age, float piece, float progress, float explode, float glow, boolean high) {
		Matrix4f m = new Matrix4f(at);
		if (apart > .01f) {
			Vector3f p = at.getTranslation(new Vector3f()).lerp(drift(i, age), apart);
			m.setTranslation(p).rotateY(apart * age * .2f).rotateX(apart * age * .13f);
		}
		cube(painter, new Matrix4f(base).mul(m), piece, progress, explode + apart * .5f, glow, high);
	}

	/** 큐브 조각 병: 눈이 달린 작은 큐브. 원점 = 바닥. */
	public static void cubelet(Painter painter, Matrix4f m, int look, float roll, float hop, float squash, float open, float age, boolean fine) {
		if (ball == null) {
			build();
		}
		Matrix4f c = new Matrix4f(m).translate(0, .33f * squash + hop, 0).scale(1 + (1 - squash) * .4f, squash, 1 + (1 - squash) * .4f).rotateX(-roll);
		cube(painter, new Matrix4f(c), .215f, SolveScript.LENGTH * ((look % 97) / 97f), open, .3f + .7f * open, fine);
		Matrix4f face = new Matrix4f(m).translate(0, .33f * squash + hop, 0).scale(1.0f, 1.0f, 1.0f);
		if (open < .3f) {
			eyes.draw(painter, face, fine, 0xFFFFFF, 0, 0);
			mouth.draw(painter, face, fine, 0xFFFFFF, look % 3 == 0 ? RED : BLUE, .9f);
		}
	}
}
