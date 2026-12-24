package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;
import static com.trick_casino.client.render.SoldierDrawer.rad;

import com.magdrive_twist.client.render.Painter;
import com.trick_casino.boss.ConductorMove;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 유령 열차의 차장. 다리 없이 긴 외투 자락으로 떠다닌다. 해골 얼굴에 차장 모자, 왼손에 등불, 오른손에 큰 검표 가위. 키 2.7 블록. */
public final class ConductorDrawer {
	private static final float WAIST = 1.18f, ARM = .46f, FORE = .44f;
	public static final int GHOST = 0x6FF0DC;
	private static final float[] REST = rest();
	private static final Key[][] MOVES = moves();
	private static Sculpt torso, head, upper, lower, hand, lantern, flame, punch, skirt[];

	private ConductorDrawer() {
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .40f;
		p[RY] = -.44f;
		p[RZ] = -.34f;
		p[LX] = -.50f;
		p[LY] = -.18f;
		p[LZ] = -.44f;
		return p;
	}

	private static Key k(float t, boolean snap, float... c) {
		return new Key(t, of(REST, c), snap);
	}

	private static Key[][] moves() {
		Key[][] m = new Key[ConductorMove.values().length][];
		m[ConductorMove.INTRO.ordinal()] = new Key[] {k(0, false, Y, -.4f, NOD, -34f, LEAN, 20f), k(24, false, Y, -.1f, NOD, -20f, LEAN, 12f, LX, -.2f, LY, -.1f, LZ, -.6f), k(34, true, Y, .24f, LEAN, -14f, LX, -.36f, LY, .72f, LZ, -.30f, RX, .8f, RY, .1f, NOD, 16f), k(54, false, Y, .20f, LEAN, -10f, LX, -.36f, LY, .68f, LZ, -.30f, RX, .8f, RY, .06f, NOD, 10f), k(70, false)};
		m[ConductorMove.SHIFT.ordinal()] = new Key[] {k(0, false), k(20, false, LEAN, 34f, Y, -.24f, RX, .12f, RY, -.1f, RZ, -.46f, LX, -.12f, LY, -.1f, LZ, -.46f, NOD, -26f), k(30, true, LEAN, -18f, Y, .34f, RX, .84f, RY, .40f, RZ, 0f, LX, -.84f, LY, .40f, LZ, 0f, NOD, 24f), k(46, false, LEAN, -14f, Y, .30f, RX, .82f, RY, .34f, RZ, 0f, LX, -.82f, LY, .34f, LZ, 0f, NOD, 18f), k(60, false)};
		float[] down = of(REST, LEAN, 36f, Y, -.62f, RX, .50f, RY, -.86f, RZ, -.40f, LX, -.46f, LY, -.80f, LZ, -.36f, NOD, -28f, TILT, 8f);
		m[ConductorMove.STAGGER.ordinal()] = new Key[] {k(0, false), k(5, true, LEAN, -24f, RX, .8f, RY, .2f, LX, -.8f, LY, .2f, NOD, 24f), new Key(16, down, false), new Key(44, of(down, LEAN, 42f, NOD, -34f), false), new Key(76, down, false), k(90, false)};
		float[] jolt = of(down, LEAN, -16f, RX, .76f, RY, .10f, RZ, .1f, LX, -.76f, LY, .10f, LZ, .1f, NOD, 26f, Y, -.46f);
		m[ConductorMove.CAUGHT.ordinal()] = new Key[] {new Key(0, down, false), new Key(10, of(down, LEAN, 24f), false), new Key(14, jolt, true), new Key(18, down, false), new Key(20, jolt, true), new Key(24, down, false), new Key(27, jolt, true), new Key(32, down, false), new Key(35, jolt, true), new Key(43, of(down, LEAN, 44f), false), new Key(47, of(jolt, LEAN, -34f, Y, -.30f, NOD, 36f), true), new Key(58, of(jolt, LEAN, -26f), false), new Key(68, down, false)};
		m[ConductorMove.FALL.ordinal()] = new Key[] {k(0, false), k(6, true, LEAN, -30f, RX, .84f, RY, .3f, LX, -.84f, LY, .3f, NOD, 30f), new Key(30, down, false), new Key(70, of(down, LEAN, 60f, Y, -1.1f, NOD, -36f), false)};
		m[ConductorMove.SWEEP.ordinal()] = new Key[] {k(0, false), k(11, false, TWIST, 60f, LEAN, -4f, LX, -.70f, LY, .30f, LZ, .40f, RX, .30f, RY, -.30f, RZ, -.40f), k(15, false, TWIST, 66f, LEAN, -8f, LX, -.68f, LY, .36f, LZ, .46f, RX, .30f, RY, -.30f, RZ, -.40f), k(19, true, TWIST, -60f, LEAN, 20f, LX, .10f, LY, -.10f, LZ, -.82f, RX, .60f, RY, -.30f, RZ, .20f), k(27, false, TWIST, -54f, LEAN, 14f, LX, .10f, LY, -.14f, LZ, -.78f, RX, .60f, RY, -.30f, RZ, .20f), k(38, false)};
		m[ConductorMove.TICKETS.ordinal()] = new Key[] {k(0, false), k(12, false, TWIST, 56f, RX, -.30f, RY, .10f, RZ, -.46f), k(19, true, TWIST, -44f, LEAN, 8f, RX, .82f, RY, .06f, RZ, -.20f), k(25, false, TWIST, 40f, RX, -.24f, RY, .10f, RZ, -.46f), k(29, true, TWIST, -44f, LEAN, 8f, RX, .82f, RY, .10f, RZ, -.20f), k(35, false, TWIST, 40f, RX, -.24f, RY, .10f, RZ, -.46f), k(39, true, TWIST, -44f, LEAN, 8f, RX, .82f, RY, .06f, RZ, -.20f), k(52, false)};
		m[ConductorMove.RAILS.ordinal()] = new Key[] {k(0, false), k(12, true, LEAN, -10f, Y, .20f, RX, .30f, RY, .80f, RZ, -.10f, LX, -.5f, LY, .1f, LZ, -.5f, NOD, 16f), k(30, false, LEAN, -14f, Y, .30f, RX, .30f, RY, .84f, RZ, .0f, NOD, 20f), k(34, true, LEAN, 20f, Y, .10f, RX, .30f, RY, -.10f, RZ, -.80f, NOD, -8f), k(44, false, LEAN, -10f, Y, .26f, RX, .30f, RY, .80f, RZ, -.10f, NOD, 16f), k(62, false, LEAN, -12f, Y, .30f, RX, .30f, RY, .84f, RZ, .0f, NOD, 20f), k(66, true, LEAN, 20f, Y, .10f, RX, .30f, RY, -.10f, RZ, -.80f, NOD, -8f), k(96, false)};
		m[ConductorMove.BRAKE.ordinal()] = new Key[] {k(0, false), k(14, false, LEAN, -16f, RX, .24f, RY, .60f, RZ, -.40f, LX, -.24f, LY, .60f, LZ, -.40f, Y, .16f), k(26, true, LEAN, 40f, RX, .24f, RY, -.50f, RZ, -.60f, LX, -.24f, LY, -.50f, LZ, -.60f, Y, -.20f, NOD, -16f), k(52, false, LEAN, 34f, RX, .24f, RY, -.50f, RZ, -.56f, LX, -.24f, LY, -.50f, LZ, -.56f, Y, -.16f, NOD, -12f), k(70, false)};
		m[ConductorMove.WHISTLE.ordinal()] = new Key[] {k(0, false), k(12, false, LEAN, -8f, RX, .06f, RY, .26f, RZ, -.40f, NOD, 8f), k(18, true, LEAN, 14f, RX, .05f, RY, .24f, RZ, -.44f, NOD, -10f, LX, -.8f, LY, .3f, LZ, -.1f), k(34, false, LEAN, 10f, RX, .05f, RY, .24f, RZ, -.44f, NOD, -8f, LX, -.8f, LY, .3f, LZ, -.1f), k(44, false)};
		m[ConductorMove.DIVE.ordinal()] = new Key[] {k(0, false), k(7, false, LEAN, 30f, Y, -.40f, RX, .2f, RY, -.3f, RZ, -.4f), k(13, false, TWIST, -56f, LEAN, -6f, RX, .72f, RY, .44f, RZ, .30f), k(19, false, TWIST, -60f, LEAN, -10f, RX, .72f, RY, .48f, RZ, .34f), k(22, true, TWIST, 54f, LEAN, 24f, RX, -.30f, RY, -.30f, RZ, -.60f), k(32, false, TWIST, 46f, LEAN, 18f, RX, -.28f, RY, -.32f, RZ, -.58f), k(46, false)};
		return m;
	}

	public static float[] pose(float walk, float pace, int move, float time, float age) {
		float breath = (float) Math.sin(age * .08f);
		float[] p = of(REST, Y, .10f + .07f * breath, LEAN, 16f * pace + 2 * breath, TWIST, 5 * (float) Math.sin(age * .043f), RY, -.44f + .03f * breath, LY, -.18f + .04f * (float) Math.sin(age * .08f + 1), TILT, 5 * (float) Math.sin(age * .031f), NOD, -8f * pace);
		Key[] keys = move <= 0 || move >= MOVES.length ? null : MOVES[move];
		if (keys == null) {
			return p;
		}
		float end = ConductorMove.byId(move).total;
		return mix(p, sample(keys, time), Math.min(smooth(time / 4f + (move == 1 ? 1 : 0)), move == ConductorMove.FALL.ordinal() ? 1 : smooth((end - time) / 6f)));
	}

	private static float[] r(float y, float x, float z, float cz, float gap) {
		return new float[] {y, x, z, cz, 0, gap};
	}

	private static void build() {
		// 원점 = 허리. 짙은 외투, 금 단추 두 줄, 어깨 망토
		torso = new Sculpt().loft(FELT, 36, 2.3f, r(-.06f, .17f, .13f, 0, 0), r(.06f, .165f, .125f, 0, 0), r(.30f, .20f, .135f, 0, 0), r(.52f, .245f, .14f, .006f, 0), r(.64f, .235f, .125f, .012f, 0), r(.72f, .14f, .09f, .012f, 0), r(.80f, .06f, .055f, .006f, 0), r(.90f, .045f, .045f, 0, 0))
				.coat(PATENT, 40, 2.2f, r(.40f, .285f, .19f, .01f, 26), r(.48f, .300f, .19f, .01f, 20), r(.62f, .270f, .155f, .012f, 14), r(.72f, .185f, .120f, .012f, 16), r(.80f, .110f, .092f, .010f, 24))
				.tube(GOLD, 6, .009f, .009f, false, new float[] {.10f, .40f, -.176f}, new float[] {.0f, .37f, -.180f}, new float[] {-.10f, .40f, -.176f});
		for (int i = 0; i < 4; i++) {
			for (int k = -1; k <= 1; k += 2) {
				torso.reset().move(k * .055f, .02f + i * .095f, -.134f - i * .002f).ball(GOLD, .014f, .014f, .009f, 10, false);
			}
		}
		// 허리띠와 열쇠 꾸러미
		torso.reset().loft(LEATHER, 32, 2.3f, r(-.03f, .172f, .132f, 0, 0), r(-.028f, .182f, .142f, 0, 0), r(.028f, .180f, .140f, 0, 0), r(.03f, .170f, .130f, 0, 0)).move(0, 0, -.145f).box(GOLD, .035f, .028f, .010f, .006f);
		for (int i = 0; i < 3; i++) {
			torso.reset().move(.15f, -.05f, -.09f).turn(0, 0, -14 + i * 14).tube(GOLD, 5, .007f, .007f, false, new float[] {0, 0, 0}, new float[] {0, -.12f, -.01f}).move(.012f, -.11f, -.01f).box(GOLD, .014f, .012f, .004f, .002f);
		}
		torso.done();
		// 해골
		head = new Sculpt().loft(PORCELAIN, 36, 2.1f, r(-.12f, 0, 0, -.05f, 0), r(-.115f, .05f, .05f, -.05f, 0), r(-.06f, .085f, .09f, -.030f, 0), r(0, .105f, .125f, -.012f, 0), r(.08f, .125f, .145f, 0, 0), r(.16f, .120f, .140f, .006f, 0), r(.23f, .07f, .09f, .008f, 0), r(.25f, 0, 0, .008f, 0));
		for (int k = -1; k <= 1; k += 2) {
			head.reset().move(k * .048f, .050f, -.122f).turn(0, -k * 14, 0).ball(PATENT, .034f, .038f, .020f, 16, false).reset().move(k * .048f, .050f, -.140f).turn(0, -k * 14, 0).plateLit(suit(3), .017f, .004f);
		}
		head.reset().move(0, .002f, -.136f).plate(PATENT, new float[][] {{0, 1}, {.8f, -.6f}, {0, -.2f}, {-.8f, -.6f}}, .020f, .006f);
		for (int i = 0; i < 6; i++) {
			head.reset().move(-.035f + i * .014f, -.052f, -.118f + Math.abs(i - 2.5f) * .004f).box(IVORY, .0055f, .014f, .006f, .002f);
		}
		// 차장 모자: 높은 앞머리와 금띠, 챙
		head.reset().loft(CLOTH, 36, 2.1f, r(.145f, .128f, .150f, .004f, 0), r(.150f, .142f, .164f, .004f, 0), r(.215f, .146f, .168f, .002f, 0), r(.300f, .185f, .205f, -.012f, 0), r(.325f, .180f, .198f, -.010f, 0), r(.345f, 0, 0, .01f, 0)).loft(GOLD, 36, 2.1f, r(.158f, .143f, .165f, .004f, 0), r(.160f, .149f, .171f, .004f, 0), r(.200f, .150f, .172f, .003f, 0), r(.202f, .144f, .166f, .003f, 0))
				.loft(PATENT, 28, 2f, -74, 74, false, r(.158f, .140f, .160f, 0, 0), r(.138f, .165f, .235f, -.006f, 0), r(.132f, .168f, .240f, -.006f, 0), r(.152f, .140f, .160f, 0, 0)).move(0, .245f, -.186f).plate(GOLD, suit(0), .034f, .008f);
		head.reset().tube(HAIR, 8, .02f, .004f, false, new float[] {.06f, .12f, .12f}, new float[] {.09f, .02f, .18f}, new float[] {.08f, -.10f, .20f}).tube(HAIR, 8, .02f, .004f, false, new float[] {-.05f, .12f, .12f}, new float[] {-.07f, .00f, .19f}, new float[] {-.09f, -.13f, .19f}).done();
		upper = new Sculpt().loft(FELT, 20, 2f, r(-ARM - .02f, .058f, .058f, 0, 0), r(-.25f, .070f, .070f, 0, 0), r(-.02f, .088f, .086f, 0, 0), r(.06f, .05f, .05f, 0, 0), r(.08f, 0, 0, 0, 0)).done();
		lower = new Sculpt().loft(FELT, 20, 2f, r(-.36f, .080f, .080f, 0, 0), r(-.20f, .066f, .066f, 0, 0), r(0, .058f, .058f, 0, 0), r(.045f, 0, 0, 0, 0)).loft(GOLD, 20, 2f, r(-.345f, .079f, .079f, 0, 0), r(-.344f, .084f, .084f, 0, 0), r(-.315f, .082f, .082f, 0, 0), r(-.314f, .076f, .076f, 0, 0)).loft(IVORY, 10, 2f, r(-FORE, .022f, .022f, 0, 0), r(-.36f, .026f, .026f, 0, 0)).done();
		// 뼈 손
		hand = new Sculpt().move(0, -.035f, 0).box(IVORY, .034f, .034f, .013f, .010f);
		for (int i = 0; i < 4; i++) {
			float x = -.030f + i * .020f;
			hand.reset().tube(IVORY, 6, .0095f, .007f, false, new float[] {x, -.065f, 0}, new float[] {x, -.105f, -.022f}, new float[] {x, -.095f, -.052f}, new float[] {x, -.068f, -.050f});
		}
		hand.reset().tube(IVORY, 6, .0095f, .007f, false, new float[] {-.034f, -.025f, -.004f}, new float[] {-.050f, -.055f, -.034f}, new float[] {-.022f, -.078f, -.056f}).done();
		lantern = new Sculpt().tube(GOLD, 6, .010f, .010f, false, new float[] {-.07f, -.10f, 0}, new float[] {-.05f, -.01f, 0}, new float[] {.05f, -.01f, 0}, new float[] {.07f, -.10f, 0}).loft(GOLD, 20, 2f, r(-.09f, 0, 0, 0, 0), r(-.095f, .04f, .04f, 0, 0), r(-.15f, .10f, .10f, 0, 0), r(-.17f, .11f, .11f, 0, 0), r(-.175f, .07f, .07f, 0, 0)).loft(GOLD, 20, 2f, r(-.44f, 0, 0, 0, 0), r(-.44f, .10f, .10f, 0, 0), r(-.40f, .105f, .105f, 0, 0), r(-.385f, .07f, .07f, 0, 0));
		for (int i = 0; i < 6; i++) {
			lantern.reset().turn(0, i * 60, 0).tube(GOLD, 5, .008f, .008f, false, new float[] {0, -.17f, -.092f}, new float[] {0, -.28f, -.110f}, new float[] {0, -.39f, -.092f});
		}
		lantern.done();
		flame = new Sculpt().loft(EYE, 14, 2f, -180, 180, true, r(-.38f, 0, 0, 0, 0), r(-.35f, .055f, .055f, 0, 0), r(-.29f, .062f, .062f, 0, 0), r(-.23f, .032f, .032f, 0, 0), r(-.185f, 0, 0, 0, 0)).done();
		// 검표 가위: 사람 키만 한 집게
		punch = new Sculpt();
		for (int k = -1; k <= 1; k += 2) {
			punch.reset().tube(STEEL, 8, .020f, .015f, false, new float[] {k * .05f, .06f, 0}, new float[] {k * .06f, -.10f, 0}, new float[] {k * -.012f, -.26f, 0}, new float[] {k * -.050f, -.42f, 0}).move(k * -.055f, -.52f, 0).box(STEEL, .032f, .12f, .030f, .012f).move(k * .014f, -.10f, 0).box(GOLD, .020f, .024f, .024f, .008f);
		}
		punch.reset().move(0, -.255f, 0).ball(GOLD, .030f, .030f, .034f, 12, false).done();
		// 자락: 여러 겹의 천이 따로 흔들린다
		skirt = new Sculpt[2];
		float[][] strip = {{-.5f, 0}, {.5f, 0}, {.62f, -.7f}, {.50f, -1.25f}, {.16f, -1.62f}, {.05f, -1.34f}, {-.12f, -1.78f}, {-.36f, -1.30f}, {-.60f, -.8f}};
		for (int i = 0; i < 2; i++) {
			skirt[i] = new Sculpt().plate(i == 0 ? FELT : PATENT, strip, .175f, .010f).done();
		}
	}

	public static void draw(Painter painter, Matrix4f base, float[] p, float look, float nod, float age, float glow, boolean fine) {
		if (torso == null) {
			build();
		}
		int tint = 0x8FC4E8;
		Matrix4f body = new Matrix4f(base).translate(0, p[Y] + WAIST, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		torso.draw(painter, body, fine, tint, 0, 0);
		head.draw(painter, new Matrix4f(body).translate(0, 1.02f, -.012f).rotateY(rad(p[TWIST] * .8f - look)).rotateX(rad(-nod - p[NOD] + p[LEAN] * .5f)).rotateZ(rad(p[TILT])).scale(1.12f), fine, 0xFFFFFF, GHOST, glow);
		// 몸이 숙여도 자락은 아래로 늘어진다
		Matrix4f hem = new Matrix4f(base).translate(0, p[Y] + WAIST, p[Z]).rotateY(rad(-p[TWIST] * .5f)).rotateX(rad(-p[LEAN] * .25f));
		for (int layer = 0; layer < 2; layer++) {
			int n = layer == 0 ? 9 : 7;
			for (int i = 0; i < n; i++) {
				float a = 360f * i / n + layer * 22, wave = (float) Math.sin(age * .11f + i * 1.9f + layer);
				skirt[layer].draw(painter, new Matrix4f(hem).rotateY(rad(a)).translate(0, .03f, -.128f + layer * .02f).rotateX(rad(13 + 7 * wave + p[LEAN] * .2f)).rotateZ(rad(5 * (float) Math.cos(age * .09f + i))).scale(1f, layer == 0 ? 3.1f + .25f * wave : 3.6f, 1f), fine, layer == 0 ? 0x7FB4DC : 0x8FC0D0, 0, 0);
			}
		}
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int h = side == 0 ? RX : LX;
			Matrix4f[] arm = limb(new Vector3f(sx * .255f, .60f, .01f), new Vector3f(p[h], .60f + p[h + 1], p[h + 2]), new Vector3f(sx * .7f, -.75f, .45f), ARM, FORE);
			upper.draw(painter, new Matrix4f(body).mul(arm[0]), fine, tint, 0, 0);
			lower.draw(painter, new Matrix4f(body).mul(arm[1]), fine, tint, 0, 0);
			Matrix4f wrist = new Matrix4f(body).mul(arm[1]).translate(0, -FORE, 0).rotateY(rad(sx * 50));
			hand.draw(painter, wrist, fine, 0xFFFFFF, 0, 0);
			if (side == 0) {
				punch.draw(painter, new Matrix4f(wrist).translate(0, -.085f, -.035f).rotateX(rad(-72)).scale(1.15f), fine, 0xFFFFFF, 0, 0);
			} else {
				// 등불은 손에 매달려 늘 아래를 본다
				Vector3f at = new Matrix4f(base).invert().mul(wrist).transformPosition(new Vector3f(0, -.09f, -.035f));
				Matrix4f lamp = new Matrix4f(base).translate(at).rotateX(rad(8 * (float) Math.sin(age * .13f))).rotateZ(rad(p[TWIST] * .5f + 6 * (float) Math.sin(age * .1f))).scale(1.15f);
				lantern.draw(painter, lamp, fine, 0xFFFFFF, 0, 0);
				flame.draw(painter, new Matrix4f(lamp).translate(0, -.29f, 0).scale(1, 1 + .12f * (float) Math.sin(age * .9f), 1).translate(0, .29f, 0), fine, 0xFFFFFF, GHOST, 1f);
			}
		}
	}
}
