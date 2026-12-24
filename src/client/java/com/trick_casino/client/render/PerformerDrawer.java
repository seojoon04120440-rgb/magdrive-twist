package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_casino.boss.JokerMove;
import com.trick_casino.boss.PuppeteerMove;
import com.trick_chip.client.render.ChipDrawer;
import com.trick_pen.client.render.PenDrawer;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 무대에 서는 두 보스: 인형술사와 조커. 같은 뼈대에 옷과 얼굴이 다르다. 키 2.8 블록쯤. */
public final class PerformerDrawer {
	public static final int PUPPETEER = 0, JOKER = 1;
	private static final float HIP = 1.28f, CHEST = .76f, THIGH = .63f, SHIN = .58f, ARM = .45f, FORE = .43f;
	private static final float[] REST = rest();
	private static final Key[][] PUPPET = puppet(), JEST = jest();
	private static final CardMesh CARDS = new CardMesh();
	private static final Sculpt[][] PARTS = new Sculpt[2][];
	private static Sculpt eyes, tail, cross, box, lid, spring;
	private static final int TORSO = 0, HEAD = 1, UPPER = 2, LOWER = 3, HAND = 4, THIGHS = 5, SHINS = 6, SHOE = 7;

	private PerformerDrawer() {
	}

	private static float rad(float d) {
		return (float) Math.toRadians(d);
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .46f;
		p[LX] = -.46f;
		p[RY] = p[LY] = -.52f;
		p[RZ] = p[LZ] = -.36f;
		p[FRX] = .15f;
		p[FLX] = -.15f;
		p[FRZ] = -.08f;
		p[FLZ] = .10f;
		return p;
	}

	private static Key k(float t, boolean snap, float... c) {
		return new Key(t, of(REST, c), snap);
	}

	/** 두 보스가 같이 쓰는 앞의 다섯 동작. */
	private static void common(Key[][] m) {
		m[1] = new Key[] {k(0, false, LEAN, 40f, NOD, -30f, RX, .30f, RY, -.46f, RZ, -.30f, LX, -.7f, LY, .1f, LZ, .2f, FLZ, .34f), k(20, false, LEAN, 44f, NOD, -34f, RX, .10f, RY, -.50f, RZ, -.36f, LX, -.8f, LY, .1f, LZ, .24f, FLZ, .36f), k(32, true, LEAN, -10f, NOD, 14f, RX, .84f, RY, .34f, RZ, -.1f, LX, -.84f, LY, .34f, LZ, -.1f), k(52, false, LEAN, -8f, NOD, 10f, RX, .82f, RY, .28f, RZ, -.1f, LX, -.82f, LY, .28f, LZ, -.1f), k(64, false)};
		m[2] = new Key[] {k(0, false), k(20, false, LEAN, 36f, Y, -.22f, RX, .16f, RY, -.1f, RZ, -.44f, LX, -.16f, LY, -.1f, LZ, -.44f, NOD, -30f), k(30, true, LEAN, -20f, Y, .08f, RX, .84f, RY, .44f, RZ, 0f, LX, -.84f, LY, .44f, LZ, 0f, NOD, 28f), k(48, false, LEAN, -16f, RX, .82f, RY, .38f, RZ, 0f, LX, -.82f, LY, .38f, LZ, 0f, NOD, 22f), k(60, false)};
		float[] knee = of(REST, LEAN, 30f, Y, -.60f, RX, .44f, RY, -.76f, RZ, -.36f, LX, -.40f, LY, -.70f, LZ, -.30f, FRZ, .46f, FLZ, -.24f, NOD, -30f, TILT, 6f);
		m[3] = new Key[] {k(0, false), k(5, true, LEAN, -24f, RX, .8f, RY, .2f, LX, -.8f, LY, .2f, NOD, 24f), new Key(16, knee, false), new Key(44, of(knee, LEAN, 36f, NOD, -36f), false), new Key(76, knee, false), k(90, false)};
		float[] jolt = of(knee, LEAN, -14f, RX, .78f, RY, .1f, RZ, .1f, LX, -.78f, LY, .1f, LZ, .1f, NOD, 26f, Y, -.46f);
		m[4] = new Key[] {new Key(0, knee, false), new Key(10, of(knee, LEAN, 22f), false), new Key(14, jolt, true), new Key(18, knee, false), new Key(20, jolt, true), new Key(24, knee, false), new Key(27, jolt, true), new Key(32, knee, false), new Key(35, jolt, true), new Key(43, of(knee, LEAN, 40f), false), new Key(47, of(jolt, LEAN, -34f, Y, -.34f, NOD, 36f), true), new Key(58, of(jolt, LEAN, -26f), false), new Key(68, knee, false)};
		m[5] = new Key[] {k(0, false), k(6, true, LEAN, -28f, RX, .8f, RY, .3f, LX, -.8f, LY, .3f, NOD, 30f), new Key(28, knee, false), new Key(50, of(knee, LEAN, 74f, Y, -.94f, NOD, -30f), true), new Key(70, of(knee, LEAN, 78f, Y, -1.0f, NOD, -30f), false)};
	}

	private static Key[][] puppet() {
		Key[][] m = new Key[PuppeteerMove.values().length][];
		common(m);
		m[6] = new Key[] {k(0, false), k(10, false, TWIST, 50f, LEAN, -6f, RX, .3f, RY, .20f, RZ, .56f), k(14, true, TWIST, -44f, LEAN, 20f, RX, .10f, RY, .02f, RZ, -.84f, FRZ, -.40f, FLZ, .34f), k(24, false, TWIST, -50f, LX, -.3f, LY, .20f, LZ, .56f), k(30, true, TWIST, 44f, LEAN, 20f, LX, -.10f, LY, .02f, LZ, -.84f, FLZ, -.40f, FRZ, .34f), k(46, false)};
		m[7] = new Key[] {k(0, false), k(14, false, LEAN, 12f, Y, -.12f, RX, .5f, RY, -.3f, RZ, -.5f, LX, -.5f, LY, -.3f, LZ, -.5f), k(20, true, LEAN, -8f, Y, .10f, RX, .86f, RY, .12f, RZ, 0f, LX, -.86f, LY, .12f, LZ, 0f, NOD, 12f), k(60, false, LEAN, -6f, Y, .10f, RX, .86f, RY, .08f, RZ, 0f, LX, -.86f, LY, .08f, LZ, 0f, NOD, 10f), k(72, false)};
		m[8] = new Key[] {k(0, false), k(12, true, LEAN, -12f, RX, .34f, RY, .78f, RZ, -.1f, LX, -.34f, LY, .78f, LZ, -.1f, NOD, 24f), k(26, false, LEAN, -8f, RX, .50f, RY, .60f, RZ, -.3f, LX, -.24f, LY, .80f, LZ, -.1f, NOD, 20f, TWIST, 10f), k(40, false, LEAN, -8f, RX, .24f, RY, .80f, RZ, -.1f, LX, -.50f, LY, .60f, LZ, -.3f, NOD, 20f, TWIST, -10f), k(54, false, LEAN, -8f, RX, .50f, RY, .60f, RZ, -.3f, LX, -.24f, LY, .80f, LZ, -.1f, NOD, 20f, TWIST, 10f), k(66, true, LEAN, 16f, RX, .4f, RY, -.3f, RZ, -.6f, LX, -.4f, LY, -.3f, LZ, -.6f, NOD, -10f), k(80, false)};
		m[9] = new Key[] {k(0, false), k(14, false, LEAN, 24f, Y, -.14f, RX, .4f, RY, -.7f, RZ, -.5f, LX, -.4f, LY, -.7f, LZ, -.5f, NOD, -10f), k(22, true, LEAN, -10f, Y, .06f, RX, .44f, RY, .56f, RZ, -.4f, LX, -.44f, LY, .56f, LZ, -.4f, NOD, 14f), k(38, false, LEAN, -8f, RX, .44f, RY, .50f, RZ, -.4f, LX, -.44f, LY, .50f, LZ, -.4f, NOD, 10f), k(48, false)};
		m[10] = new Key[] {k(0, false), k(14, false, TWIST, 56f, RX, .2f, RY, .4f, RZ, .5f, LEAN, -10f), k(20, true, TWIST, -40f, RX, .1f, RY, .1f, RZ, -.86f, LEAN, 18f), k(28, false, TWIST, -30f, RX, .1f, RY, .1f, RZ, -.84f, LEAN, 14f), k(34, true, TWIST, 60f, RX, .5f, RY, -.1f, RZ, .4f, LEAN, -14f), k(40, false, LEAN, -16f, RX, .3f, RY, .8f, RZ, 0f, LX, -.3f, LY, .8f, LZ, 0f), k(44, true, LEAN, 36f, Y, -.2f, RX, .2f, RY, -.5f, RZ, -.6f, LX, -.2f, LY, -.5f, LZ, -.6f), k(58, false)};
		m[11] = new Key[] {k(0, false), k(12, true, RX, .2f, RY, .7f, RZ, -.3f, NOD, 10f, TWIST, 10f), k(16, true, RX, .5f, RY, .0f, RZ, -.6f), k(30, false, LEAN, -4f, RX, .8f, RY, .0f, RZ, -.2f, LX, -.8f, LY, .0f, LZ, -.2f), k(60, false, LEAN, -6f, RX, .7f, RY, .3f, RZ, -.3f, LX, -.7f, LY, -.1f, LZ, -.3f, TWIST, 14f), k(90, false, LEAN, -6f, RX, .7f, RY, -.1f, RZ, -.3f, LX, -.7f, LY, .3f, LZ, -.3f, TWIST, -14f), k(116, false)};
		return m;
	}

	private static Key[][] jest() {
		Key[][] m = new Key[JokerMove.values().length][];
		common(m);
		m[6] = new Key[] {k(0, false), k(12, false, LEAN, -8f, RX, .2f, RY, .7f, RZ, -.2f, LX, -.2f, LY, .7f, LZ, -.2f, NOD, 20f, Y, .1f), k(16, true, LEAN, 14f, RX, .6f, RY, -.1f, RZ, -.5f, LX, -.6f, LY, -.1f, LZ, -.5f, TWIST, 30f), k(34, true, LEAN, 10f, TWIST, -34f, RX, .3f, RY, .1f, RZ, -.6f, LX, -.7f, LY, .1f, LZ, -.2f), k(50, true, LEAN, 12f, TWIST, 34f, RX, .7f, RY, .1f, RZ, -.2f, LX, -.3f, LY, .1f, LZ, -.6f), k(80, false)};
		m[7] = new Key[] {k(0, false), k(11, false, TWIST, 56f, RX, -.30f, RY, .10f, RZ, -.46f), k(15, true, TWIST, -46f, LEAN, 10f, RX, .82f, RY, .06f, RZ, -.24f), k(23, false, TWIST, 40f, RX, -.24f, RY, .12f, RZ, -.46f), k(27, true, TWIST, -46f, LEAN, 10f, RX, .82f, RY, .10f, RZ, -.24f), k(38, false, LEAN, -10f, RX, .2f, RY, .8f, RZ, 0f, LX, -.2f, LY, .8f, LZ, 0f, NOD, 24f), k(44, true, LEAN, 24f, RX, .4f, RY, -.4f, RZ, -.6f, LX, -.4f, LY, -.4f, LZ, -.6f), k(66, false)};
		m[8] = new Key[] {k(0, false), k(12, false, TWIST, 40f, LEAN, 20f, Y, -.1f, RX, .5f, RY, -.6f, RZ, .3f), k(17, true, TWIST, -30f, LEAN, 30f, Y, -.2f, RX, .2f, RY, -.7f, RZ, -.7f), k(34, true, LEAN, -14f, RX, .3f, RY, .8f, RZ, 0f, NOD, 30f), k(50, false, LEAN, -16f, RX, .24f, RY, .86f, RZ, .05f, NOD, 32f), k(56, true, LEAN, 24f, RX, .3f, RY, -.5f, RZ, -.6f), k(76, false)};
		m[9] = new Key[] {k(0, false), k(12, false, LEAN, 12f, RX, .5f, RY, -.3f, RZ, .4f), k(17, true, LEAN, -8f, RX, .5f, RY, .7f, RZ, 0f, NOD, 12f), k(56, false, LEAN, -8f, RX, .46f, RY, .74f, RZ, 0f, NOD, 14f), k(61, true, LEAN, 26f, RX, .2f, RY, -.5f, RZ, -.6f), k(72, false)};
		m[10] = new Key[] {k(0, false), k(8, false, TWIST, 60f, LEAN, 20f, Y, -.16f, RX, .3f, RY, -.2f, RZ, .5f), k(12, true, TWIST, -60f, LEAN, 26f, Y, -.16f, RX, -.2f, RY, -.1f, RZ, -.7f, FRZ, -.4f, FLZ, .4f), k(26, true, TWIST, 60f, LEAN, 24f, RX, .82f, RY, .1f, RZ, -.1f, FRZ, .4f, FLZ, -.4f), k(42, true, TWIST, -60f, LEAN, 26f, RX, -.2f, RY, .1f, RZ, -.7f), k(58, true, TWIST, 60f, LEAN, 28f, RX, .8f, RY, -.2f, RZ, -.2f), k(76, false)};
		m[11] = new Key[] {k(0, false), k(10, false, RX, .1f, RY, .7f, RZ, -.3f, TWIST, -20f), k(16, true, RX, .7f, RY, -.3f, RZ, -.5f, TWIST, 24f, LEAN, 14f), k(28, true, RX, -.1f, RY, .5f, RZ, -.6f, TWIST, -34f, LEAN, 6f), k(40, true, RX, .7f, RY, -.1f, RZ, -.5f, TWIST, 30f, LEAN, 14f), k(50, true, RX, .2f, RY, .1f, RZ, -.84f, LEAN, 24f), k(72, false)};
		m[12] = new Key[] {k(0, false), k(12, false, LEAN, 22f, RX, .16f, RY, -.4f, RZ, -.3f, LX, -.16f, LY, -.4f, LZ, -.3f, NOD, -20f), k(20, true, LEAN, -26f, RX, .3f, RY, -.4f, RZ, -.2f, LX, -.3f, LY, -.4f, LZ, -.2f, NOD, 40f), k(26, false, LEAN, -20f, RX, .3f, RY, -.4f, RZ, -.2f, LX, -.3f, LY, -.4f, LZ, -.2f, NOD, 30f), k(32, false, LEAN, -26f, RX, .3f, RY, -.4f, RZ, -.2f, LX, -.3f, LY, -.4f, LZ, -.2f, NOD, 42f), k(50, false)};
		m[13] = new Key[] {k(0, false), k(12, false, LEAN, 40f, Y, -.5f, RX, .3f, RY, -.5f, LX, -.3f, LY, -.5f, NOD, -10f, FRZ, .2f), k(18, true, LEAN, 50f, Y, -.8f, NOD, -20f, FRZ, .3f), k(30, true, LEAN, -10f, Y, .2f, RX, .8f, RY, .5f, RZ, -.2f, LX, -.8f, LY, .5f, LZ, -.2f, NOD, 16f), k(60, false)};
		m[14] = new Key[] {k(0, false), k(16, false, LEAN, 30f, Y, -.2f, RX, .2f, RY, -.2f, RZ, -.4f, LX, -.2f, LY, -.2f, LZ, -.4f, NOD, -30f), k(22, true, LEAN, -14f, Y, .5f, RX, .84f, RY, .4f, RZ, 0f, LX, -.84f, LY, .4f, LZ, 0f, NOD, 24f), k(60, false, LEAN, -10f, Y, .6f, RX, .5f, RY, .7f, RZ, -.2f, LX, -.84f, LY, .0f, LZ, 0f, NOD, 16f, TWIST, 20f), k(100, false, LEAN, -10f, Y, .6f, RX, .84f, RY, .0f, RZ, 0f, LX, -.5f, LY, .7f, LZ, -.2f, NOD, 16f, TWIST, -20f), k(140, false, LEAN, -12f, Y, .6f, RX, .4f, RY, .8f, RZ, 0f, LX, -.4f, LY, .8f, LZ, 0f, NOD, 26f), k(150, true, LEAN, 20f, Y, 0f, RX, .5f, RY, -.4f, RZ, -.5f, LX, -.5f, LY, -.4f, LZ, -.5f), k(170, false)};
		return m;
	}

	public static float[] pose(int style, float walk, float pace, int move, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk), breath = (float) Math.sin(age * .07f), jig = style == JOKER ? 1 : .4f;
		float[] p = of(REST, FRZ, -.08f - .32f * s * pace, FLZ, .10f + .32f * s * pace, FRY, .14f * Math.max(0, c) * pace, FLY, .14f * Math.max(0, -c) * pace, TWIST, 12 * s * pace + 6 * jig * (float) Math.sin(age * .05f), ROLL, 4 * jig * (float) Math.sin(age * .06f), Y, .02f * breath + .03f * Math.abs(s) * pace, RY, -.52f + .03f * breath, LY, -.52f + .03f * (float) Math.sin(age * .07f + 1), RZ, -.36f + .24f * s * pace, LZ, -.36f - .24f * s * pace, TILT, 9 * jig * (float) Math.sin(age * .037f), LEAN, 6 * pace);
		Key[][] table = style == PUPPETEER ? PUPPET : JEST;
		Key[] keys = move <= 0 || move >= table.length ? null : table[move];
		if (keys == null) {
			return p;
		}
		float end = style == PUPPETEER ? PuppeteerMove.byId(move).total : JokerMove.byId(move).total;
		return mix(p, sample(keys, time), Math.min(smooth(time / 4f + (move == 1 ? 1 : 0)), move == 5 ? 1 : smooth((end - time) / 6f)));
	}

	private static float[] r(float y, float x, float z, float cz) {
		return new float[] {y, x, z, cz};
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	private static void build(int style) {
		boolean joker = style == JOKER;
		Sculpt[] s = new Sculpt[8];
		int main = joker ? VELVET : FELT, trim = GOLD, other = joker ? PATENT : VEST;
		// 원점 = 골반. 꼭 끼는 조끼와 넓은 어깨
		s[TORSO] = new Sculpt();
		if (joker) {
			// 반은 빨강, 반은 검정
			s[TORSO].loft(VELVET, 20, 2.2f, 0, 180, false, r(-.12f, .15f, .12f), r(0, .145f, .115f), r(.18f, .135f, .105f), r(.44f, .20f, .13f), r(.66f, .245f, .135f), r(.78f, .20f, .11f), r(.86f, .08f, .07f)).loft(PATENT, 20, 2.2f, 180, 360, false, r(-.12f, .15f, .12f), r(0, .145f, .115f), r(.18f, .135f, .105f), r(.44f, .20f, .13f), r(.66f, .245f, .135f), r(.78f, .20f, .11f), r(.86f, .08f, .07f));
			for (int i = 0; i < 4; i++) {
				s[TORSO].reset().move(0, .10f + i * .16f, -.122f - .006f * i).plate(GOLD, suit(i), .042f, .010f);
			}
			// 톱니 옷깃: 끝마다 방울
			for (int i = 0; i < 10; i++) {
				s[TORSO].reset().move(0, .84f, 0).turn(0, i * 36, 0).turn(-14, 0, 0).tube(i % 2 == 0 ? VELVET : PATENT, 8, .075f, .014f, false, new float[] {0, .02f, -.05f}, new float[] {0, .00f, -.18f}, new float[] {0, -.10f, -.32f}).move(0, -.12f, -.335f).ball(GOLD, .026f, .026f, .026f, 10, false);
			}
			// 허리띠의 카드
			for (int i = 0; i < 12; i++) {
				s[TORSO].reset().turn(0, i * 30, 0).move(0, -.08f, -.138f).turn(12, 0, i % 2 == 0 ? 8 : -8).box(IVORY, .040f, .062f, .004f, .003f).move(0, 0, -.006f).plate(i % 2 == 0 ? VELVET : PATENT, suit(i % 4), .022f, .003f);
			}
		} else {
			s[TORSO].loft(FELT, 36, 2.2f, r(-.12f, .15f, .12f), r(0, .145f, .115f), r(.18f, .135f, .105f), r(.44f, .20f, .13f), r(.66f, .245f, .135f), r(.78f, .19f, .11f), r(.86f, .07f, .065f), r(.98f, .05f, .05f)).loft(VEST, 24, 2.2f, -52, 52, false, r(-.05f, .152f, .122f), r(.18f, .140f, .110f), r(.44f, .205f, .135f), r(.62f, .22f, .13f)).loft(SHIRT, 16, 2.2f, -26, 26, false, r(.50f, .214f, .139f), r(.66f, .235f, .137f), r(.80f, .13f, .092f));
			// 별이 박힌 짧은 망토
			s[TORSO].reset().coat(PATENT, 40, 2.2f, new float[] {.22f, .34f, .24f, .03f, 0, 44}, new float[] {.44f, .33f, .22f, .03f, 0, 34}, new float[] {.66f, .285f, .175f, .02f, 0, 24}, new float[] {.80f, .17f, .12f, .01f, 0, 28}, new float[] {.94f, .14f, .13f, .01f, 0, 40});
			for (int i = 0; i < 9; i++) {
				s[TORSO].reset().turn(0, 60 + i * 30, 0).move(0, .36f + .12f * (i % 3), -.335f + .03f * (i % 3)).turn(-10, 0, i * 17).plate(GOLD, new float[][] {{0, 1}, {.24f, .24f}, {1, 0}, {.24f, -.24f}, {0, -1}, {-.24f, -.24f}, {-1, 0}, {-.24f, .24f}}, .034f, .006f);
			}
			// 붉은 나비넥타이
			for (int k = -1; k <= 1; k += 2) {
				s[TORSO].reset().move(k * .05f, .80f, -.125f).turn(0, 0, k * 90).loft(VELVET, 10, 2f, r(-.05f, .012f, .012f), r(.04f, .040f, .020f), r(.05f, .034f, .014f));
			}
			s[TORSO].reset().move(0, .80f, -.130f).ball(GOLD, .018f, .018f, .014f, 10, false);
		}
		s[TORSO].done();
		s[HEAD] = joker ? null : mask();
		for (int part : new int[] {UPPER, LOWER}) {
			float len = part == UPPER ? ARM : FORE;
			s[part] = new Sculpt().loft(part == UPPER ? main : other, 18, 2f, r(-len - .01f, .052f, .052f), r(-len * .5f, .062f, .062f), r(-.02f, .080f, .078f), r(.05f, .045f, .045f), r(.07f, 0, 0));
			if (part == LOWER) {
				s[part].loft(trim, 18, 2f, r(-FORE + .02f, .052f, .052f), r(-FORE + .025f, .072f, .072f), r(-FORE + .06f, .074f, .074f), r(-FORE + .065f, .056f, .056f));
			} else if (joker) {
				// 부푼 소매
				s[part].loft(PATENT, 22, 2f, r(-.28f, .062f, .062f), r(-.24f, .115f, .115f), r(-.12f, .140f, .140f), r(0, .120f, .120f), r(.07f, .05f, .05f));
			}
			s[part].done();
		}
		s[HAND] = new Sculpt().move(0, -.045f, 0).box(joker ? GLOVE : PORCELAIN, .044f, .046f, .020f, .015f);
		for (int i = 0; i < 4; i++) {
			float x = -.034f + i * .0225f;
			s[HAND].reset().tube(joker ? GLOVE : PORCELAIN, 7, .013f, .008f, false, new float[] {x, -.085f, 0}, new float[] {x * 1.1f, -.140f, -.012f}, new float[] {x * 1.2f, -.175f, -.050f}, new float[] {x * 1.1f, -.165f, -.085f});
		}
		s[HAND].reset().tube(joker ? GLOVE : PORCELAIN, 7, .013f, .009f, false, new float[] {-.040f, -.030f, -.004f}, new float[] {-.066f, -.065f, -.034f}, new float[] {-.052f, -.105f, -.060f}).done();
		s[THIGHS] = new Sculpt().loft(joker ? VELVET : CLOTH, 20, 2f, r(-THIGH - .01f, .062f, .062f), r(-.34f, .082f, .082f), r(-.04f, .105f, .100f), r(.05f, .06f, .06f), r(.07f, 0, 0)).done();
		s[SHINS] = new Sculpt().loft(joker ? PATENT : CLOTH, 20, 2f, r(-SHIN, .042f, .042f), r(-.40f, .050f, .050f), r(-.14f, .068f, .072f), r(0, .060f, .060f), r(.05f, 0, 0)).done();
		s[SHOE] = new Sculpt();
		if (joker) {
			// 코가 말린 신발과 방울
			s[SHOE].loft(VELVET, 22, 2f, r(-.07f, .055f, .10f, -.05f), r(-.05f, .065f, .13f, -.06f), r(0, .060f, .10f, -.03f), r(.06f, .058f, .062f, 0), r(.09f, .062f, .064f, 0)).tube(VELVET, 12, .058f, .016f, false, new float[] {0, -.04f, -.13f}, new float[] {0, -.045f, -.24f}, new float[] {0, .02f, -.34f}, new float[] {0, .10f, -.33f}, new float[] {0, .11f, -.27f}).move(0, .10f, -.245f).ball(GOLD, .032f, .032f, .032f, 12, false);
			for (int i = 0; i < 6; i++) {
				s[SHOE].reset().turn(0, i * 60, 0).tube(GOLD, 6, .024f, .008f, false, new float[] {0, .08f, -.045f}, new float[] {0, .05f, -.085f}, new float[] {0, .01f, -.110f});
			}
		} else {
			s[SHOE].loft(PATENT, 24, 2.3f, r(-.07f, .052f, .15f, -.08f), r(-.04f, .058f, .155f, -.08f), r(0, .054f, .12f, -.05f), r(.05f, .050f, .056f, 0), r(.08f, .046f, .050f, 0));
		}
		s[SHOE].done();
		PARTS[style] = s;
	}

	/** 인형술사의 얼굴: 반은 웃고 반은 우는 가면, 높은 비단 모자. 원점 = 목 위. */
	private static Sculpt mask() {
		Sculpt s = new Sculpt();
		s.move(0, .11f, 0).loft(PORCELAIN, 32, 2.1f, 0, 180, false, r(-.19f, 0, 0), r(-.17f, .05f, .05f), r(-.08f, .105f, .10f), r(.02f, .128f, .125f), r(.12f, .125f, .125f), r(.20f, .10f, .10f)).loft(DARK, 32, 2.1f, 180, 360, false, r(-.19f, 0, 0), r(-.17f, .05f, .05f), r(-.08f, .105f, .10f), r(.02f, .128f, .125f), r(.12f, .125f, .125f), r(.20f, .10f, .10f));
		// 가운데 금줄, 코
		s.reset().tube(GOLD, 6, .007f, .007f, false, new float[] {0, -.05f, -.060f}, new float[] {0, .02f, -.105f}, new float[] {0, .12f, -.130f}, new float[] {0, .22f, -.128f}, new float[] {0, .30f, -.105f});
		s.reset().tube(GOLD, 8, .020f, .008f, false, new float[] {0, .17f, -.120f}, new float[] {0, .11f, -.155f}, new float[] {0, .08f, -.128f});
		// 눈구멍과 입: 오른쪽은 웃고 왼쪽은 운다
		s.reset().tube(PATENT, 7, .016f, .010f, false, new float[] {.030f, .150f, -.118f}, new float[] {.062f, .172f, -.112f}, new float[] {.096f, .150f, -.086f});
		s.reset().tube(IVORY, 7, .016f, .010f, false, new float[] {-.030f, .165f, -.120f}, new float[] {-.062f, .145f, -.114f}, new float[] {-.096f, .165f, -.086f});
		s.reset().tube(VELVET, 7, .011f, .005f, false, new float[] {.004f, .022f, -.106f}, new float[] {.045f, .024f, -.098f}, new float[] {.080f, .062f, -.075f});
		s.reset().tube(VELVET, 7, .011f, .005f, false, new float[] {-.004f, .022f, -.106f}, new float[] {-.045f, .012f, -.094f}, new float[] {-.074f, -.022f, -.062f});
		s.reset().move(-.072f, .085f, -.103f).turn(0, -24, 0).plate(GOLD, new float[][] {{0, 1.4f}, {.6f, -.1f}, {.4f, -.7f}, {-.4f, -.7f}, {-.6f, -.1f}}, .018f, .005f);
		// 목과 머리카락
		s.reset().loft(PORCELAIN, 16, 2f, r(-.14f, .046f, .046f), r(0, .044f, .044f));
		for (int i = 0; i < 7; i++) {
			float a = 90 + i * 30;
			s.reset().turn(0, a, 0).tube(HAIR, 8, .034f, .006f, false, new float[] {0, .30f, -.085f}, new float[] {0, .18f, -.140f}, new float[] {0, .03f, -.150f}, new float[] {0, -.09f - .03f * (i % 2), -.185f});
		}
		// 모자
		s.reset().move(.012f, .30f, .01f).turn(-6, 0, -7).loft(PATENT, 32, 2f, r(-.005f, .19f, .21f), r(.008f, .205f, .225f), r(.022f, .185f, .205f), r(.022f, .125f, .135f), r(.20f, .118f, .126f), r(.40f, .142f, .150f), r(.415f, .130f, .140f), r(.418f, 0, 0)).loft(VELVET, 32, 2f, r(.024f, .126f, .136f), r(.028f, .133f, .143f), r(.088f, .131f, .140f), r(.092f, .122f, .131f));
		s.move(.10f, .12f, -.095f).turn(0, -40, 0).plate(GOLD, new float[][] {{0, 1}, {.24f, .24f}, {1, 0}, {.24f, -.24f}, {0, -1}, {-.24f, -.24f}, {-1, 0}, {-.24f, .24f}}, .055f, .008f);
		return s.done();
	}

	private static void extras() {
		eyes = new Sculpt();
		for (int k = -1; k <= 1; k += 2) {
			eyes.reset().move(k * .062f, .150f, -.122f).turn(0, -k * 18, 0).ball(SPOT, .020f, .014f, .010f, 10, true);
		}
		eyes.done();
		float[][] strip = {{-.5f, 0}, {.5f, 0}, {.60f, -.8f}, {.42f, -1.7f}, {0, -2.05f}, {-.42f, -1.7f}, {-.60f, -.8f}};
		tail = new Sculpt().plate(FELT, strip, .27f, .012f).reset().move(0, -.24f, -.014f).plate(VEST, strip, .22f, .004f).done();
		// 인형을 조종하는 나무 십자
		cross = new Sculpt().tube(WOOD, 8, .018f, .018f, false, new float[] {0, 0, -.24f}, new float[] {0, 0, .24f}).tube(WOOD, 8, .015f, .015f, false, new float[] {-.20f, .01f, -.08f}, new float[] {.20f, .01f, -.08f}).tube(WOOD, 8, .013f, .013f, false, new float[] {-.13f, .01f, .12f}, new float[] {.13f, .01f, .12f}).ball(GOLD, .028f, .028f, .028f, 10, false).done();
		// 깜짝 상자
		box = new Sculpt().move(0, .45f, 0).box(VELVET, .45f, .45f, .45f, .03f);
		for (int i = 0; i < 4; i++) {
			box.reset().turn(0, i * 90, 0).move(0, .45f, -.455f).plate(GOLD, suit(i), .24f, .02f).reset().turn(0, i * 90 + 45, 0).move(0, .45f, -.625f).box(BRASS, .035f, .46f, .035f, .012f);
		}
		box.reset().move(.52f, .48f, 0).turn(0, 0, 90).loft(BRASS, 14, 2f, r(-.06f, .05f, .05f), r(.05f, .05f, .05f)).reset().tube(BRASS, 8, .022f, .022f, false, new float[] {.58f, .48f, 0}, new float[] {.62f, .48f, -.10f}, new float[] {.62f, .48f, -.24f}, new float[] {.74f, .48f, -.25f}).done();
		lid = new Sculpt().move(0, .03f, -.45f).box(PATENT, .47f, .035f, .47f, .02f).move(0, .045f, 0).plateAs(GOLD, suit(2), .20f, .012f).done();
		float[][] coil = new float[49][];
		for (int i = 0; i <= 48; i++) {
			double a = i * Math.PI * 2 / 8;
			coil[i] = new float[] {(float) Math.cos(a) * .16f, i / 48f, (float) Math.sin(a) * .16f};
		}
		spring = new Sculpt().tube(CHROME, 7, .024f, .024f, false, coil).done();
	}

	/** @param held 조커: 지금 드는 무기 1~6, 인형술사: 0. ring = 둘레를 도는 여섯 무기의 크기 0~1 */
	public static void draw(Painter painter, Matrix4f base, int style, float[] p, int move, float time, int held, float ring, float look, float nod, float age, float glow, boolean fine) {
		if (PARTS[style] == null) {
			build(style);
		}
		if (eyes == null) {
			extras();
		}
		Sculpt[] s = PARTS[style];
		boolean joker = style == JOKER;
		int white = 0xFFFFFF, shade = joker ? 0xFFFFFF : 0x9A7FD0;
		Matrix4f body = new Matrix4f(base).translate(0, p[Y] + HIP, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		s[TORSO].draw(painter, body, fine, joker ? white : 0xC8B4F0, 0, 0);
		Matrix4f neck = new Matrix4f(body).translate(0, .98f, -.01f).rotateY(rad(p[TWIST] * .85f - look - p[YAW])).rotateX(rad(-nod - p[NOD] + p[LEAN] * .45f)).rotateZ(rad(p[TILT]));
		if (joker) {
			JokerDrawer.face(painter, new Matrix4f(neck).translate(0, .24f, 0).scale(.74f), glow, fine);
		} else {
			s[HEAD].draw(painter, neck, fine, white, 0, 0);
			eyes.draw(painter, neck, fine, white, 0xC890FF, glow);
			// 긴 외투 자락
			for (int i = 0; i < 7; i++) {
				float a = 62 + i * 39.3f, wave = (float) Math.sin(age * .1f + i * 1.7f);
				tail.draw(painter, new Matrix4f(body).rotateY(rad(a)).translate(0, .02f, -.125f).rotateX(rad(12 + 4 * wave + Math.max(0, p[LEAN]) * .4f)).scale(1, 1.55f + .05f * wave, 1), fine, shade, 0, 0);
			}
		}
		Matrix4f back = new Matrix4f(base).invert().mul(body);
		Matrix4f[] hands = new Matrix4f[2];
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			boolean kneel = p[Y] < -.45f && p[f + 2] > .3f;
			Vector3f hip = back.transformPosition(new Vector3f(sx * .095f, -.05f, 0)), ankle = new Vector3f(p[f], .07f + p[f + 1] + Math.max(0, p[Y] - .1f), p[f + 2]);
			Matrix4f[] leg = limb(hip, kneel ? ankle.add(0, .06f, .12f) : ankle, new Vector3f(sx * .2f, kneel ? -.6f : 0, -1), THIGH, SHIN);
			int swap = joker && side == 1 ? 0x3A3A44 : white;
			s[THIGHS].draw(painter, new Matrix4f(base).mul(leg[0]), fine, joker ? swap : shade, 0, 0);
			s[SHINS].draw(painter, new Matrix4f(base).mul(leg[1]), fine, joker ? side == 1 ? 0xFF5A5A : white : shade, 0, 0);
			s[SHOE].draw(painter, new Matrix4f(base).mul(leg[2]).rotateY(rad(-sx * 12)).rotateX(rad(kneel ? -62 : -Math.min(30, p[f + 1] * 200))), fine, white, 0, 0);
			Matrix4f[] arm = limb(new Vector3f(sx * .245f, CHEST - .06f, .01f), new Vector3f(p[h], CHEST + p[h + 1], p[h + 2]), new Vector3f(sx * .75f, -.75f, .45f), ARM, FORE);
			s[UPPER].draw(painter, new Matrix4f(body).mul(arm[0]), fine, joker ? white : 0xC8B4F0, 0, 0);
			s[LOWER].draw(painter, new Matrix4f(body).mul(arm[1]), fine, joker ? white : 0xE0D0FF, 0, 0);
			hands[side] = new Matrix4f(body).mul(arm[1]).translate(0, -FORE, 0).rotateY(rad(sx * 60 + p[side == 0 ? RT : LT]));
			s[HAND].draw(painter, hands[side], fine, white, 0, 0);
		}
		if (joker) {
			weapons(painter, base, body, hands, move, time, held, ring, age, fine);
		} else {
			strings(painter, base, hands, move, time, age, fine);
		}
	}

	private static Vector3f local(Matrix4f base, Matrix4f hand, float x, float y, float z) {
		return new Matrix4f(base).invert().mul(hand).transformPosition(new Vector3f(x, y, z));
	}

	/** 요요의 자리: 손 아래에서 흔들리다가, 기술에 따라 뻗고 돈다. */
	public static Vector3f yoyo(int move, float t, int side, float age, Vector3f hand) {
		float sx = side == 0 ? 1 : -1, idle = .30f + .22f * (float) Math.sin(age * .12f + side * 2);
		Vector3f at = new Vector3f(hand).add(.04f * sx, -idle, 0);
		switch (PuppeteerMove.byId(move)) {
			case LASH -> {
				float s = side == 0 ? t - 13 : t - 29, out = s < 0 ? 0 : s < 5 ? smooth(s / 4f) : 1 - smooth((s - 5) / 8f);
				at.lerp(new Vector3f(0, .7f, -10.5f), out);
			}
			case WHEEL -> {
				float in = smooth((t - 14) / 8f) * (1 - smooth((t - 60) / 8f)), a = -t * .42f + side * (float) Math.PI;
				at.lerp(new Vector3f((float) Math.cos(a) * 5.6f, .9f + .3f * (float) Math.sin(a * 2), (float) Math.sin(a) * 5.6f), in);
			}
			case HOOK -> {
				float out = side == 0 ? t < 18 ? 0 : t < 24 ? smooth((t - 18) / 4f) : 1 - smooth((t - 30) / 6f) : 0;
				at.lerp(new Vector3f(0, .9f, -11f), out);
			}
			default -> {
			}
		}
		return at;
	}

	private static void strings(Painter painter, Matrix4f base, Matrix4f[] hands, int move, float t, float age, boolean fine) {
		PuppeteerMove now = PuppeteerMove.byId(move);
		boolean puppets = now == PuppeteerMove.CALL || now == PuppeteerMove.STRINGS || now == PuppeteerMove.SPOT;
		for (int side = 0; side < 2; side++) {
			Vector3f hand = local(base, hands[side], 0, -.12f, -.04f);
			if (puppets) {
				Matrix4f c = new Matrix4f(base).translate(hand).rotateX(rad(20 * (float) Math.sin(age * .3f + side))).rotateZ(rad(16 * (float) Math.sin(age * .23f + side * 2)));
				cross.draw(painter, c, fine, 0xFFFFFF, 0, 0);
				for (int i = 0; i < 4; i++) {
					Vector3f from = new Vector3f(hand).add((i % 2 == 0 ? -.18f : .18f), 0, i < 2 ? -.08f : .12f);
					float up = now == PuppeteerMove.STRINGS ? 1 : -1;
					YoyoDrawer.string(painter, base, List.of(from, new Vector3f(from).add(.1f * (float) Math.sin(age * .2f + i), up * .8f, 0), new Vector3f(from).add((i - 1.5f) * .16f, up * (up > 0 ? 5 : 1.1f), -.16f * (i % 2))), fine ? .007f : .018f, 2, fine, .9f);
				}
				continue;
			}
			Vector3f at = yoyo(move, t, side, age, hand);
			YoyoDrawer.string(painter, base, List.of(hand, new Vector3f(hand).lerp(at, .5f), at), fine ? .010f : .018f, 2, fine, .9f);
			YoyoDrawer.Look look = new YoyoDrawer.Look();
			look.finish = 2;
			look.angle = age * 1.5f;
			look.rpm = .9f;
			look.glow = .8f;
			look.fine = fine;
			float big = Math.min(1, at.distance(hand) / 4f);
			YoyoDrawer.draw(painter, new Matrix4f(base).translate(at).rotateY(now == PuppeteerMove.WHEEL ? 0 : (float) Math.PI / 2).rotateX(now == PuppeteerMove.WHEEL ? (float) Math.PI / 2 : 0).scale(.16f + .34f * big), look);
		}
	}

	/** 무기 하나. 원점 = 가운데, 크기는 약 0.5 블록. */
	public static void weapon(Painter painter, Matrix4f m, int weapon, float age, float size, boolean fine) {
		switch (weapon) {
			case 1 -> {
				CubeLook look = new CubeLook().progress(SolveScript.LENGTH * (.5f + .5f * (float) Math.sin(age * .03f)));
				look.glow = .8f;
				look.highDetail = false;
				CubeDrawer.draw(painter, new Matrix4f(m).rotateY(age * .1f).rotateX(.5f).scale(.105f * size), look);
			}
			case 2 -> {
				CARDS.reset();
				for (int i = 0; i < 9; i++) {
					CARDS.card(new Matrix4f().rotateZ(rad(48 - i * 12)).translate(0, .22f, i * .004f).scale(.13f), 12 + i * 5, 4, .04f, false, 1f);
				}
				DeckDrawer.flush(painter, new Matrix4f(m).translate(0, -.1f, 0).scale(size), CARDS, 4, false, .5f);
			}
			case 3 -> {
				for (int i = 0; i < 3; i++) {
					ChipDrawer.draw(painter, new Matrix4f(m).translate((i - 1) * .11f * size, .04f * size * (i % 2), 0).rotateY(age * .12f + i).scale(.17f * size), 3 + i, fine, .5f);
				}
			}
			case 4 -> {
				YoyoDrawer.Look look = new YoyoDrawer.Look();
				look.finish = 2;
				look.angle = age * 1.6f;
				look.rpm = 1;
				look.glow = .8f;
				look.fine = fine;
				YoyoDrawer.draw(painter, new Matrix4f(m).rotateY(.8f).scale(.20f * size), look);
			}
			case 5 -> BalisongDrawer.draw(painter, new Matrix4f(m).rotateZ(age * .22f).scale(.11f * size), 1, (float) Math.PI * (.5f + .5f * (float) Math.sin(age * .2f)), 0, 1f, fine);
			case 6 -> PenDrawer.draw(painter, new Matrix4f(m).rotateZ(age * .3f).scale(.085f * size), 1, 1f, fine);
			default -> {
			}
		}
	}

	private static void weapons(Painter painter, Matrix4f base, Matrix4f body, Matrix4f[] hands, int move, float t, int held, float ring, float age, boolean fine) {
		JokerMove now = JokerMove.byId(move);
		if (held > 0 && now != JokerMove.ENCORE) {
			if (held == 5) {
				for (int side = 0; side < 2; side++) {
					BalisongDrawer.draw(painter, new Matrix4f(hands[side]).translate(0, -.11f, -.04f).rotateX(-(float) Math.PI / 2).rotateY((float) Math.PI / 2).scale(.115f), 1, 0, 0, 1f, fine);
				}
			} else if (held == 6) {
				PenDrawer.draw(painter, new Matrix4f(hands[0]).translate(0, -.11f, -.06f).rotateX(-1.9f).translate(0, .28f, 0).scale(.12f), 1, 1f, fine);
			} else {
				weapon(painter, new Matrix4f(base).translate(local(base, hands[0], 0, -.12f, -.05f).add(0, held == 1 ? .42f : .08f, 0)), held, age, held == 1 ? 1.5f : 1.1f, fine);
			}
		}
		if (ring > .02f) {
			// 등 뒤에서 도는 여섯 무기
			boolean wide = now == JokerMove.ENCORE;
			float out = wide ? smooth((t - 16) / 10f) * (1 - smooth((t - 146) / 8f)) : 0, r = 1.05f + 1.0f * out;
			for (int i = 0; i < 6; i++) {
				float a = i * 1.0472f + age * (.03f + .05f * out);
				Matrix4f m = new Matrix4f(body).translate((float) Math.cos(a) * r, .72f + (float) Math.sin(a) * r, .42f);
				weapon(painter, m, i + 1, age + i * 9, ring * (1.1f + .8f * out), fine);
			}
		}
	}

	/** 깜짝 상자. open 0~1, 용수철 끝에는 조커의 얼굴이 달렸다. */
	public static void surprise(Painter painter, Matrix4f m, float open, float age, boolean fine) {
		if (eyes == null) {
			extras();
		}
		float shiver = open <= 0 ? .04f * (float) Math.sin(age * 2.4f) : 0;
		Matrix4f b = new Matrix4f(m).rotateZ(shiver);
		box.draw(painter, b, fine, 0xFFFFFF, 0, 0);
		lid.draw(painter, new Matrix4f(b).translate(0, .90f, .45f).rotateX(2.0f * open), fine, 0xFFFFFF, 0, 0);
		if (open > .02f) {
			float bend = .14f * (float) Math.sin(age * .6f) * open;
			Matrix4f neck = new Matrix4f(b).translate(0, .5f, 0).rotateZ(bend);
			spring.draw(painter, new Matrix4f(neck).scale(1, 1.15f * open, 1), fine, 0xFFFFFF, 0, 0);
			JokerDrawer.face(painter, new Matrix4f(neck).translate(0, 1.15f * open + .30f, 0).rotateZ(bend).scale(.95f * Math.min(1, open * 1.5f)), 1f, fine);
		}
	}
}
