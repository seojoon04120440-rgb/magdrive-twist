package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;
import static com.trick_casino.client.render.SoldierDrawer.rad;

import com.magdrive_twist.client.render.Painter;
import com.trick_casino.boss.VaultMove;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 금고지기. 몸통이 통째로 금고이고, 가슴의 둥근 문이 열리면 속의 금이 이글거린다. 키 3.3 블록. */
public final class VaultDrawer {
	private static final float HIP = .98f, THIGH = .46f, SHIN = .46f, ARM = .66f, FORE = .62f;
	private static final float[] REST = rest();
	private static final Key[][] MOVES = moves();
	private static Sculpt body, inside, door, head, upper, lower, fist, thigh, shin, foot;

	private VaultDrawer() {
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = 1.02f;
		p[LX] = -1.02f;
		p[RY] = p[LY] = -.86f;
		p[RZ] = p[LZ] = -.22f;
		p[FRX] = .40f;
		p[FLX] = -.40f;
		return p;
	}

	private static Key k(float t, boolean snap, float... c) {
		return new Key(t, of(REST, c), snap);
	}

	private static Key[][] moves() {
		Key[][] m = new Key[VaultMove.values().length][];
		m[VaultMove.INTRO.ordinal()] = new Key[] {k(0, false, Y, -.62f, LEAN, 0f, RX, .72f, RY, -1.0f, RZ, -.30f, LX, -.72f, LY, -1.0f, LZ, -.30f, NOD, -30f), k(20, false, Y, -.50f, LEAN, 14f, NOD, -20f), k(30, true, LEAN, -14f, Y, .06f, RX, 1.4f, RY, .30f, RZ, .1f, LX, -1.4f, LY, .30f, LZ, .1f, NOD, 20f), k(48, false, LEAN, -10f, RX, 1.35f, RY, .20f, LX, -1.35f, LY, .20f, NOD, 14f), k(64, false)};
		m[VaultMove.SHIFT.ordinal()] = new Key[] {k(0, false), k(16, false, LEAN, 26f, Y, -.16f, RX, .30f, RY, -.30f, RZ, -.90f, LX, -.30f, LY, -.30f, LZ, -.90f, NOD, -20f), k(30, true, LEAN, -20f, RX, 1.42f, RY, .40f, RZ, .1f, LX, -1.42f, LY, .40f, LZ, .1f, NOD, 24f), k(48, false, LEAN, -16f, RX, 1.38f, RY, .32f, LX, -1.38f, LY, .32f, NOD, 20f), k(60, false)};
		float[] knee = of(REST, LEAN, 34f, Y, -.44f, RX, .86f, RY, -1.08f, RZ, -.72f, LX, -.90f, LY, -.96f, LZ, -.30f, FRZ, .46f, FLZ, -.26f, NOD, -24f, ROLL, -5f);
		m[VaultMove.STAGGER.ordinal()] = new Key[] {k(0, false), k(5, true, LEAN, -18f, RX, 1.3f, RY, .2f, LX, -1.3f, LY, .2f, NOD, 20f), new Key(16, knee, false), new Key(44, of(knee, LEAN, 38f, NOD, -30f), false), new Key(76, knee, false), k(90, false)};
		float[] jolt = of(knee, LEAN, -6f, RX, 1.30f, RY, -.10f, RZ, .1f, LX, -1.30f, LY, -.10f, LZ, .1f, NOD, 20f, Y, -.34f);
		m[VaultMove.CAUGHT.ordinal()] = new Key[] {new Key(0, knee, false), new Key(10, of(knee, LEAN, 24f), false), new Key(14, jolt, true), new Key(18, of(knee, LEAN, 28f), false), new Key(20, jolt, true), new Key(24, knee, false), new Key(27, jolt, true), new Key(32, knee, false), new Key(35, jolt, true), new Key(43, of(knee, LEAN, 42f), false), new Key(47, of(jolt, LEAN, -26f, Y, -.24f, NOD, 32f), true), new Key(58, of(jolt, LEAN, -18f), false), new Key(68, knee, false)};
		m[VaultMove.FALL.ordinal()] = new Key[] {k(0, false), k(6, true, LEAN, -22f, RX, 1.4f, RY, .3f, LX, -1.4f, LY, .3f, NOD, 26f), new Key(26, knee, false), new Key(46, of(knee, LEAN, 62f, Y, -.70f, NOD, -36f), true), new Key(70, of(knee, LEAN, 64f, Y, -.74f, NOD, -38f), false)};
		m[VaultMove.SLAM.ordinal()] = new Key[] {k(0, false), k(14, false, LEAN, -20f, Y, .06f, RX, .50f, RY, 1.18f, RZ, .20f, LX, -.50f, LY, 1.18f, LZ, .20f, NOD, 14f), k(19, false, LEAN, -26f, Y, .12f, RX, .46f, RY, 1.24f, RZ, .30f, LX, -.46f, LY, 1.24f, LZ, .30f, NOD, 18f), k(22, true, LEAN, 44f, Y, -.22f, RX, .44f, RY, -.90f, RZ, -.98f, LX, -.44f, LY, -.90f, LZ, -.98f, NOD, -26f, FRZ, -.20f, FLZ, .20f), k(36, false, LEAN, 40f, Y, -.20f, RX, .44f, RY, -.92f, RZ, -.94f, LX, -.44f, LY, -.92f, LZ, -.94f, NOD, -22f, FRZ, -.20f, FLZ, .20f), k(48, false)};
		m[VaultMove.BARS.ordinal()] = new Key[] {k(0, false), k(14, false, TWIST, -46f, LEAN, -6f, RX, 1.05f, RY, .30f, RZ, .60f, LX, -.60f, LY, -.20f, LZ, -.80f), k(20, true, TWIST, 34f, LEAN, 18f, RX, .40f, RY, -.10f, RZ, -1.10f, LX, -1.1f, LY, -.5f, LZ, .2f), k(26, false, TWIST, 40f, LEAN, 6f, LX, -1.05f, LY, .30f, LZ, .60f), k(29, true, TWIST, -34f, LEAN, 18f, LX, -.40f, LY, -.10f, LZ, -1.10f), k(35, false, TWIST, -40f, LEAN, 4f, RX, 1.05f, RY, .30f, RZ, .60f), k(38, true, TWIST, 34f, LEAN, 18f, RX, .40f, RY, -.10f, RZ, -1.10f), k(56, false)};
		m[VaultMove.RAIN.ordinal()] = new Key[] {k(0, false), k(12, false, LEAN, 20f, Y, -.18f, RX, .8f, RY, -1.0f, RZ, -.6f, LX, -.8f, LY, -1.0f, LZ, -.6f), k(18, true, LEAN, -16f, RX, .80f, RY, 1.20f, RZ, .0f, LX, -.80f, LY, 1.20f, LZ, .0f, NOD, 26f), k(62, false, LEAN, -14f, RX, .86f, RY, 1.14f, RZ, -.1f, LX, -.86f, LY, 1.14f, LZ, -.1f, NOD, 26f), k(76, false)};
		m[VaultMove.VACUUM.ordinal()] = new Key[] {k(0, false), k(12, true, LEAN, -14f, RX, 1.30f, RY, -.10f, RZ, .20f, LX, -1.30f, LY, -.10f, LZ, .20f, NOD, 8f, FRX, .52f, FLX, -.52f, Y, -.10f), k(52, false, LEAN, -18f, RX, 1.36f, RY, .0f, RZ, .30f, LX, -1.36f, LY, .0f, LZ, .30f, NOD, 10f, FRX, .54f, FLX, -.54f, Y, -.12f), k(58, true, LEAN, 30f, RX, .30f, RY, -.30f, RZ, -1.0f, LX, -.30f, LY, -.30f, LZ, -1.0f, NOD, -14f, Y, -.10f), k(74, false, LEAN, 24f, RX, .34f, RY, -.36f, RZ, -.94f, LX, -.34f, LY, -.36f, LZ, -.94f, NOD, -10f, Y, -.08f), k(88, false)};
		m[VaultMove.CHARGE.ordinal()] = new Key[] {k(0, false), k(18, false, TWIST, -30f, LEAN, 26f, Y, -.18f, RX, .9f, RY, -.7f, RZ, .3f, LX, -.5f, LY, -.2f, LZ, -.7f, FRZ, .36f, FLZ, -.30f), k(23, false, TWIST, -36f, LEAN, 20f, Y, -.22f, RX, .9f, RY, -.7f, RZ, .4f, LX, -.5f, LY, -.2f, LZ, -.7f, FRZ, .40f, FLZ, -.34f), k(26, true, TWIST, 40f, LEAN, 40f, Y, -.10f, RX, .7f, RY, -.5f, RZ, -.7f, LX, -.9f, LY, -.6f, LZ, .4f, FRZ, -.40f, FLZ, .44f), k(38, false, TWIST, 34f, LEAN, 30f, Y, -.10f, FRZ, -.3f, FLZ, .3f), k(54, false)};
		return m;
	}

	public static float[] pose(float walk, float pace, int move, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk), breath = (float) Math.sin(age * .06f);
		float[] p = of(REST, FRZ, -.30f * s * pace, FLZ, .30f * s * pace, FRY, .16f * Math.max(0, c) * pace, FLY, .16f * Math.max(0, -c) * pace, ROLL, 7f * c * pace, TWIST, 10f * s * pace, Y, .05f * Math.abs(s) * pace + .014f * breath, RY, -.86f + .03f * breath, LY, -.86f + .03f * breath, RZ, -.22f + .30f * s * pace, LZ, -.22f - .30f * s * pace);
		Key[] keys = move <= 0 || move >= MOVES.length ? null : MOVES[move];
		if (keys == null) {
			return p;
		}
		float end = VaultMove.byId(move).total;
		return mix(p, sample(keys, time), Math.min(smooth(time / 5f + (move == 1 ? 1 : 0)), move == VaultMove.FALL.ordinal() ? 1 : smooth((end - time) / 7f)));
	}

	/** 가슴 문이 열린 각도(도). */
	public static float open(int move, float t) {
		return switch (VaultMove.byId(move)) {
			case VACUUM -> 118 * smooth((t - 6) / 7f) * (1 - smooth((t - 56) / 2.5f));
			case STAGGER -> 62 * smooth((t - 6) / 10f) * (1 - smooth((t - 78) / 8f));
			case CAUGHT -> 62 + 14 * (float) Math.sin(t * .8f);
			case FALL -> 62 + 80 * smooth((t - 30) / 16f);
			case RAIN -> 34 * smooth((t - 10) / 6f) * (1 - smooth((t - 62) / 8f));
			case INTRO -> 100 * smooth((t - 26) / 6f) * (1 - smooth((t - 50) / 6f));
			default -> 0;
		};
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	private static void build() {
		// 원점 = 골반. 금고 몸통은 모서리가 둥근 상자
		body = new Sculpt().loft(STEEL, 48, 6f, r(-.06f, 0, 0), r(-.05f, .66f, .46f), r(.02f, .76f, .55f), r(1.42f, .80f, .58f), r(1.50f, .72f, .50f), r(1.51f, 0, 0))
				.loft(BRASS, 48, 6f, r(.06f, .765f, .555f), r(.07f, .79f, .58f), r(.17f, .795f, .585f), r(.18f, .77f, .56f)).loft(BRASS, 48, 6f, r(1.28f, .79f, .57f), r(1.29f, .82f, .60f), r(1.39f, .82f, .60f), r(1.40f, .79f, .57f));
		for (int i = 0; i < 4; i++) {
			for (int k = -1; k <= 1; k += 2) {
				body.reset().move(k * .69f, .30f + i * .27f, -.575f).ball(BRASS, .036f, .036f, .024f, 10, false).reset().move(k * .80f, .36f + i * .25f, 0).ball(BRASS, .022f, .036f, .036f, 10, false);
			}
		}
		// 문이 들어앉는 둥근 테
		body.reset().move(0, .72f, -.56f).turn(-90, 0, 0).loft(BRASS, 48, 2f, r(-.02f, .60f, .60f), r(.06f, .62f, .62f), r(.10f, .59f, .59f), r(.08f, .54f, .54f), r(-.02f, .53f, .53f)).done();
		inside = new Sculpt().move(0, .72f, -.575f).turn(-90, 0, 0).loft(AMBER, 40, 2f, r(0, .535f, .535f), r(.004f, 0, 0));
		int n = 0;
		for (int row = 0; row < 4; row++) {
			for (int i = 0; i < 3 - row / 2; i++) {
				inside.reset().move(-.27f + i * .27f + (row % 2) * .10f, .38f + row * .13f, -.60f).turn(0, (n++ * 37 % 16) - 8, 0).box(GOLD, .125f, .055f, .05f, .02f);
			}
		}
		inside.done();
		// 문짝. 원점 = 왼쪽 경첩
		door = new Sculpt().move(.60f, 0, 0).turn(-90, 0, 0).loft(STEEL, 48, 2f, r(-.04f, 0, 0), r(-.04f, .50f, .50f), r(.02f, .555f, .555f), r(.10f, .555f, .555f), r(.15f, .50f, .50f), r(.16f, .46f, .46f), r(.20f, .42f, .42f), r(.20f, 0, 0)).loft(BRASS, 48, 2f, r(.145f, .50f, .50f), r(.18f, .485f, .485f), r(.18f, .445f, .445f), r(.15f, .44f, .44f));
		door.loft(CHROME, 32, 2f, r(.27f, .27f, .27f), r(.30f, .29f, .29f), r(.33f, .27f, .27f), r(.30f, .245f, .245f), r(.27f, .27f, .27f)).loft(BRASS, 20, 2f, r(.20f, .10f, .10f), r(.32f, .085f, .085f), r(.36f, 0, 0));
		for (int i = 0; i < 5; i++) {
			door.reset().move(.60f, 0, 0).turn(0, 0, i * 72).tube(CHROME, 8, .020f, .017f, false, new float[] {0, .05f, -.30f}, new float[] {0, .34f, -.30f}).move(0, .355f, -.30f).ball(BRASS, .036f, .042f, .036f, 10, false);
		}
		for (int k = -1; k <= 1; k += 2) {
			door.reset().move(.03f, k * .20f, -.02f).loft(BRASS, 12, 2f, r(-.08f, .05f, .05f), r(.08f, .05f, .05f)).move(.10f, 0, -.03f).box(BRASS, .10f, .05f, .03f, .012f);
		}
		door.done();
		// 잠수 투구 같은 머리: 빗살 사이로 눈이 탄다
		head = new Sculpt().loft(BRASS, 32, 2.2f, r(-.10f, .30f, .28f), r(-.04f, .34f, .32f), r(0, .30f, .28f)).loft(STEEL, 36, 2.2f, r(-.02f, .26f, .25f), r(.10f, .29f, .28f), r(.24f, .28f, .27f), r(.36f, .20f, .19f), r(.41f, .08f, .08f), r(.42f, 0, 0)).loft(BRASS, 32, 2.2f, r(.235f, .285f, .275f), r(.24f, .305f, .295f), r(.27f, .305f, .295f), r(.275f, .28f, .27f));
		head.reset().move(0, .13f, -.255f).box(PATENT, .19f, .085f, .05f, .03f);
		head.reset().move(.085f, .135f, -.312f).plateLit(suit(2), .055f, .008f).reset().move(-.085f, .135f, -.312f).plateLit(suit(2), .055f, .008f);
		for (int i = 0; i < 5; i++) {
			head.reset().move(-.16f + i * .08f, .13f, -.325f).box(BRASS, .012f, .10f, .012f, .004f);
		}
		// 작은 중산모
		head.reset().move(.05f, .38f, 0).turn(0, 0, -10).loft(PATENT, 28, 2f, r(0, .21f, .23f), r(.015f, .22f, .24f), r(.03f, .20f, .22f), r(.03f, .135f, .145f), r(.15f, .135f, .145f), r(.20f, .10f, .11f), r(.215f, 0, 0)).loft(VELVET, 24, 2f, r(.032f, .137f, .147f), r(.035f, .143f, .153f), r(.065f, .143f, .153f), r(.068f, .137f, .147f)).done();

		upper = new Sculpt().ball(BRASS, .23f, .23f, .23f, 24, false).loft(STEEL, 24, 2f, r(-ARM + .02f, .135f, .135f), r(-.40f, .155f, .155f), r(-.10f, .165f, .165f)).loft(BRASS, 24, 2f, r(-.44f, .16f, .16f), r(-.43f, .18f, .18f), r(-.35f, .18f, .18f), r(-.34f, .16f, .16f)).done();
		lower = new Sculpt().ball(BRASS, .165f, .165f, .165f, 20, false).loft(STEEL, 28, 3f, r(-FORE + .02f, .21f, .21f), r(-FORE + .10f, .23f, .23f), r(-.18f, .20f, .20f), r(-.06f, .13f, .13f)).loft(BRASS, 28, 3f, r(-.52f, .225f, .225f), r(-.51f, .245f, .245f), r(-.44f, .245f, .245f), r(-.43f, .22f, .22f)).done();
		// 주먹: 금괴로 된 너클
		fist = new Sculpt().move(0, -.13f, 0).box(STEEL, .22f, .17f, .20f, .07f);
		for (int i = 0; i < 4; i++) {
			fist.reset().move(-.165f + i * .11f, -.27f, -.03f).box(GOLD, .046f, .075f, .16f, .022f).reset().move(-.165f + i * .11f, -.16f, -.205f).box(GOLD, .046f, .11f, .035f, .018f);
		}
		fist.reset().move(-.24f, -.12f, -.10f).turn(0, 0, 14).box(GOLD, .045f, .11f, .06f, .02f).done();
		thigh = new Sculpt().ball(BRASS, .20f, .20f, .20f, 20, false).loft(STEEL, 20, 2f, r(-THIGH, .13f, .13f), r(-.06f, .16f, .16f)).done();
		shin = new Sculpt().ball(BRASS, .155f, .155f, .155f, 18, false).loft(STEEL, 24, 3f, r(-SHIN + .02f, .20f, .22f), r(-.20f, .17f, .18f), r(-.04f, .12f, .12f)).done();
		foot = new Sculpt().move(0, -.02f, -.08f).box(STEEL, .235f, .10f, .33f, .05f).reset().move(0, -.03f, -.36f).box(BRASS, .20f, .075f, .07f, .035f).done();
	}

	/** @param glow 눈빛과 속불 0~1 */
	public static void draw(Painter painter, Matrix4f base, float[] p, int move, float time, float look, float nod, float age, float glow, boolean fine) {
		if (body == null) {
			build();
		}
		int eyes = 0xFFC23A;
		boolean ball = VaultMove.byId(move) == VaultMove.SPIN && time > 6 && time < 86;
		if (ball) {
			// 팔다리를 넣고 금고째 구른다
			float in = Math.min(smooth((time - 6) / 5f), smooth((86 - time) / 6f)), rolls = 0;
			for (int i = 0; i < 3; i++) {
				rolls += smooth((time - 21 - i * 26) / 10f);
			}
			Matrix4f m = new Matrix4f(base).translate(0, .82f + (1 - in) * .16f, 0).rotateX(-rolls * 6.2832f).scale(1.0f, 1f, 1.0f).translate(0, -.72f, 0);
			body.draw(painter, m, fine, 0xFFFFFF, 0, 0);
			door.draw(painter, new Matrix4f(m).translate(-.60f, .72f, -.60f), fine, 0xFFFFFF, 0, 0);
			for (int side = -1; side <= 1; side += 2) {
				fist.draw(painter, new Matrix4f(m).translate(side * .92f, .84f, 0).rotateZ(side * 1.57f).scale(.9f), fine, 0xFFFFFF, 0, 0);
			}
			return;
		}
		Matrix4f trunk = new Matrix4f(base).translate(0, p[Y] + HIP, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		body.draw(painter, trunk, fine, 0xFFFFFF, 0, 0);
		float open = open(move, time);
		if (open > 1) {
			inside.draw(painter, trunk, fine, 0xFFFFFF, 0xFFB52E, 1f);
		}
		door.draw(painter, new Matrix4f(trunk).translate(-.60f, .72f, -.60f).rotateY(rad(open)), fine, 0xFFFFFF, 0, 0);
		head.draw(painter, new Matrix4f(trunk).translate(0, 1.58f, -.04f).rotateY(rad(p[TWIST] * .6f - look)).rotateX(rad(-nod - p[NOD] + p[LEAN] * .5f)), fine, 0xFFFFFF, eyes, glow);
		Matrix4f back = new Matrix4f(base).invert().mul(trunk);
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			Matrix4f[] leg = limb(back.transformPosition(new Vector3f(sx * .36f, .02f, 0)), new Vector3f(p[f], .13f + p[f + 1], p[f + 2]), new Vector3f(sx * .3f, 0, -1), THIGH, SHIN);
			thigh.draw(painter, new Matrix4f(base).mul(leg[0]), fine, 0xFFFFFF, 0, 0);
			shin.draw(painter, new Matrix4f(base).mul(leg[1]), fine, 0xFFFFFF, 0, 0);
			foot.draw(painter, new Matrix4f(base).translate(p[f], .12f + p[f + 1], p[f + 2]).rotateY(rad(-sx * 10)), fine, 0xFFFFFF, 0, 0);
			Matrix4f[] arm = limb(new Vector3f(sx * .94f, 1.22f, 0), new Vector3f(p[h], 1.22f + p[h + 1], p[h + 2]), new Vector3f(sx * .8f, -.4f, .6f), ARM, FORE);
			upper.draw(painter, new Matrix4f(trunk).mul(arm[0]), fine, 0xFFFFFF, 0, 0);
			lower.draw(painter, new Matrix4f(trunk).mul(arm[1]), fine, 0xFFFFFF, 0, 0);
			fist.draw(painter, new Matrix4f(trunk).mul(arm[1]).translate(0, -FORE, 0).rotateY(rad(sx * 20)).scale(sx > 0 ? 1 : 1, 1, 1), fine, 0xFFFFFF, 0, 0);
		}
	}
}
