package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 꼭두각시. 줄에 매달려 덜그럭거리는 나무 인형. 키 1.7 블록, 줄은 하늘로 이어진다. */
public final class PuppetDrawer {
	private static final float HIP = .82f, CHEST = .46f, THIGH = .37f, SHIN = .36f, ARM = .28f, FORE = .27f;
	private static final int[] COATS = {0xFF6A5A, 0x5A9AFF, 0xFFC040, 0x6AD07A};
	private static final float[] REST = rest();
	private static Sculpt torso, head, hat, limb, joint, hand, shoe, sword;

	private PuppetDrawer() {
	}

	private static float rad(float d) {
		return (float) Math.toRadians(d);
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .42f;
		p[LX] = -.42f;
		p[RY] = .06f;
		p[LY] = -.02f;
		p[RZ] = -.16f;
		p[LZ] = -.10f;
		p[FRX] = .14f;
		p[FLX] = -.14f;
		return p;
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	/** @param action 0 없음, 1 칼을 휘두름, 2 줄에 채여 떠올랐다 내리찍음 */
	public static float[] pose(float walk, float pace, int action, float t, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk), bob = (float) Math.abs(Math.sin(age * .13f)), jerk = (float) Math.sin(age * .31f);
		float[] p = of(REST, Y, .06f * bob + .05f * Math.abs(s) * pace, FRZ, -.28f * s * pace, FLZ, .28f * s * pace, FRY, .16f * Math.max(0, c) * pace + .03f * bob, FLY, .16f * Math.max(0, -c) * pace, RY, .06f + .07f * jerk, LY, -.02f + .07f * (float) Math.sin(age * .27f + 2), TILT, 14 * (float) Math.sin(age * .09f), ROLL, 6 * (float) Math.sin(age * .11f), TWIST, 14 * s * pace, NOD, -6 + 6 * jerk);
		if (action == 1) {
			Key[] keys = {new Key(0, p, false), new Key(9, of(p, TWIST, 60f, RX, .2f, RY, .42f, RZ, .34f, LEAN, -10f), false), new Key(13, of(p, TWIST, 66f, RX, .2f, RY, .46f, RZ, .38f, LEAN, -14f), false), new Key(16, of(p, TWIST, -60f, RX, -.1f, RY, -.24f, RZ, -.46f, LEAN, 28f), true), new Key(28, p, false)};
			return sample(keys, t);
		}
		if (action == 2) {
			Key[] keys = {new Key(0, p, false), new Key(8, of(p, Y, -.12f, LEAN, 14f), false), new Key(16, of(p, Y, 1.5f, RY, .5f, LY, .5f, RZ, 0f, LZ, 0f, LEAN, -14f, FRY, 1.4f, FLY, 1.5f, FRZ, .2f, FLZ, .2f), false), new Key(22, of(p, Y, 1.7f, RY, .52f, LY, .52f, FRY, 1.6f, FLY, 1.7f), false), new Key(25, of(p, Y, -.30f, RY, -.4f, LY, -.4f, RZ, -.3f, LZ, -.3f, LEAN, 34f), true), new Key(40, p, false)};
			return sample(keys, t);
		}
		return p;
	}

	private static void build() {
		torso = new Sculpt().loft(SHIRT, 26, 2.2f, r(-.10f, .13f, .10f), r(-.02f, .115f, .09f), r(.10f, .105f, .085f), r(.30f, .145f, .10f), r(.42f, .155f, .095f), r(.50f, .10f, .07f), r(.54f, .04f, .04f)).loft(GOLD, 26, 2.2f, r(-.03f, .118f, .093f), r(-.025f, .126f, .100f), r(.015f, .124f, .098f), r(.02f, .114f, .088f));
		for (int i = 0; i < 3; i++) {
			torso.reset().move(0, .10f + i * .11f, -.092f - .006f * i).ball(GOLD, .018f, .018f, .012f, 10, false);
		}
		// 치마처럼 벌어진 자락
		torso.reset().loft(SHIRT, 26, 2f, r(-.20f, .20f, .17f), r(-.10f, .15f, .12f), r(-.02f, .115f, .09f)).done();
		head = new Sculpt().move(0, .15f, 0).ball(WOOD, .135f, .150f, .135f, 26, false);
		// 그려 넣은 눈과 볼, 움직이는 턱의 금
		for (int k = -1; k <= 1; k += 2) {
			head.reset().move(k * .050f, .175f, -.122f).turn(0, -k * 20, 0).ball(IVORY, .030f, .036f, .012f, 14, false).move(0, 0, -.010f).ball(PATENT, .013f, .018f, .006f, 10, false).reset().move(k * .078f, .105f, -.104f).turn(0, -k * 34, 0).ball(VELVET, .022f, .020f, .006f, 10, false);
			head.reset().tube(PATENT, 5, .005f, .005f, false, new float[] {k * .030f, .098f, -.128f}, new float[] {k * .032f, .06f, -.108f}, new float[] {k * .028f, .025f, -.070f});
		}
		head.reset().move(0, .135f, -.138f).ball(VELVET, .020f, .020f, .022f, 12, false).reset().tube(VELVET, 6, .007f, .007f, false, new float[] {-.036f, .100f, -.126f}, new float[] {0, .088f, -.132f}, new float[] {.036f, .100f, -.126f}).reset().loft(WOOD, 12, 2f, r(-.05f, .035f, .035f), r(.03f, .035f, .035f)).done();
		hat = new Sculpt().loft(SHIRT, 24, 2f, r(.235f, .135f, .135f), r(.25f, .150f, .150f), r(.33f, .10f, .10f), r(.46f, .045f, .045f), r(.56f, 0, 0)).move(0, .565f, 0).ball(GOLD, .030f, .030f, .030f, 12, false).done();
		limb = new Sculpt().loft(WOOD, 16, 2f, r(-1f, .030f, .030f), r(-.86f, .046f, .046f), r(-.14f, .052f, .052f), r(0, .032f, .032f)).done();
		joint = new Sculpt().ball(BRASS, .036f, .036f, .036f, 12, false).done();
		hand = new Sculpt().move(0, -.05f, 0).ball(WOOD, .040f, .055f, .030f, 14, false).done();
		shoe = new Sculpt().move(0, -.03f, -.05f).box(LACQUER, .052f, .038f, .10f, .022f).done();
		sword = new Sculpt().tube(WOOD, 8, .017f, .017f, false, new float[] {0, .06f, 0}, new float[] {0, -.10f, 0}).move(0, -.11f, 0).box(GOLD, .075f, .014f, .022f, .008f).reset().loft(STEEL, 14, 2.4f, r(-.72f, 0, 0), r(-.62f, .020f, .008f), r(-.13f, .030f, .012f), r(-.12f, 0, 0)).done();
	}

	public static void draw(Painter painter, Matrix4f base, float[] p, int look, float head_, float nod, float age, float slack, boolean fine) {
		if (torso == null) {
			build();
		}
		int coat = COATS[Math.floorMod(look, COATS.length)];
		Matrix4f body = new Matrix4f(base).translate(0, p[Y] + HIP, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		torso.draw(painter, body, fine, coat, 0, 0);
		Matrix4f skull = new Matrix4f(body).translate(0, .56f, 0).rotateY(rad(p[TWIST] * .8f - head_)).rotateX(rad(-nod - p[NOD])).rotateZ(rad(p[TILT]));
		head.draw(painter, skull, fine, 0xFFE2C0, 0, 0);
		hat.draw(painter, skull, fine, coat, 0, 0);
		Matrix4f back = new Matrix4f(base).invert().mul(body);
		Vector3f[] ends = new Vector3f[4];
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			Matrix4f[] leg = limb(back.transformPosition(new Vector3f(sx * .075f, -.08f, 0)), new Vector3f(p[f], .07f + p[f + 1], p[f + 2]), new Vector3f(sx * .4f, 0, -1), THIGH, SHIN), arm = limb(new Vector3f(sx * .175f, CHEST, 0), new Vector3f(p[h], CHEST + p[h + 1], p[h + 2]), new Vector3f(sx * .6f, -.8f, .3f), ARM, FORE);
			bone(painter, new Matrix4f(base).mul(leg[0]), THIGH, fine);
			bone(painter, new Matrix4f(base).mul(leg[1]), SHIN, fine);
			shoe.draw(painter, new Matrix4f(base).mul(leg[2]).rotateY(rad(-sx * 14)).rotateX(rad(-Math.min(40, p[f + 1] * 160))), fine, 0xFFFFFF, 0, 0);
			bone(painter, new Matrix4f(body).mul(arm[0]), ARM, fine);
			bone(painter, new Matrix4f(body).mul(arm[1]), FORE, fine);
			Matrix4f palm = new Matrix4f(body).mul(arm[1]).translate(0, -FORE, 0);
			hand.draw(painter, palm, fine, 0xFFE2C0, 0, 0);
			if (side == 0) {
				sword.draw(painter, new Matrix4f(palm).translate(0, -.05f, -.02f).rotateX(1.45f), fine, 0xFFFFFF, 0, 0);
			}
			ends[side] = new Matrix4f(base).invert().mul(palm).transformPosition(new Vector3f(0, -.02f, 0));
			ends[2 + side] = new Matrix4f(leg[1]).transformPosition(new Vector3f(0, 0, -.03f));
		}
		// 하늘로 이어진 줄. 죽으면 끊겨 늘어진다
		if (slack < 1) {
			Vector3f crown = new Matrix4f(base).invert().mul(skull).transformPosition(new Vector3f(0, .56f, 0));
			for (int i = 0; i < 5; i++) {
				Vector3f from = i == 4 ? crown : ends[i], to = new Vector3f(from.x * .5f, 5.2f, from.z * .5f + .1f * (i % 2));
				YoyoDrawer.string(painter, base, List.of(from, new Vector3f(from).lerp(to, .5f).add(.03f * (float) Math.sin(age * .3f + i), 0, 0), to), fine ? .0045f : .016f, 0, fine, .8f);
			}
		}
	}

	private static void bone(Painter painter, Matrix4f m, float length, boolean fine) {
		joint.draw(painter, m, fine, 0xFFFFFF, 0, 0);
		limb.draw(painter, new Matrix4f(m).scale(1, length, 1), fine, 0xFFE2C0, 0, 0);
	}
}
