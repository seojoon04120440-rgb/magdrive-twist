package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;
import static com.trick_casino.client.render.SoldierDrawer.rad;

import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.render.ChipDrawer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 칩 골렘. 온몸이 쌓아 올린 칩이고, 칩은 끝까지 칩이다. 움직일 때마다 더미가 조금씩 어긋난다. 키 2.5 블록. */
public final class GolemDrawer {
	private static final int[] MIX = {0, 3, 1, 4, 2, 5, 0, 1, 3, 2, 4, 0, 5, 1};
	private static final float[] REST = rest();
	private static final Key[] SLAM = {new Key(0, REST, false), new Key(14, of(REST, LEAN, -22f, Y, .06f, RX, .42f, RY, 1.02f, RZ, .22f, LX, -.42f, LY, 1.02f, LZ, .22f, NOD, -16f), false), new Key(20, of(REST, LEAN, -26f, Y, .10f, RX, .40f, RY, 1.06f, RZ, .30f, LX, -.40f, LY, 1.06f, LZ, .30f, NOD, -18f), false),
			new Key(23, of(REST, LEAN, 46f, Y, -.20f, Z, -.10f, RX, .36f, RY, -.62f, RZ, -.98f, LX, -.36f, LY, -.62f, LZ, -.98f, NOD, -24f), true), new Key(34, of(REST, LEAN, 42f, Y, -.18f, Z, -.10f, RX, .36f, RY, -.64f, RZ, -.94f, LX, -.36f, LY, -.64f, LZ, -.94f, NOD, -20f), false), new Key(46, REST, false)};
	private static final Key[] HURL = {new Key(0, REST, false), new Key(12, of(REST, TWIST, -50f, LEAN, -8f, RX, .86f, RY, .50f, RZ, .42f, LX, -.55f, LY, -.10f, LZ, -.60f), false), new Key(16, of(REST, TWIST, -54f, LEAN, -10f, RX, .86f, RY, .54f, RZ, .48f, LX, -.55f, LY, -.10f, LZ, -.60f), false),
			new Key(20, of(REST, TWIST, 46f, LEAN, 20f, RX, .10f, RY, -.05f, RZ, -.98f, LX, -.80f, LY, -.40f, LZ, .30f), true), new Key(26, of(REST, TWIST, 40f, LEAN, 16f, RX, .10f, RY, -.15f, RZ, -.92f, LX, -.80f, LY, -.44f, LZ, .28f), false), new Key(36, REST, false)};
	private static Sculpt eyes;

	private GolemDrawer() {
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .82f;
		p[LX] = -.82f;
		p[RY] = p[LY] = -.72f;
		p[RZ] = p[LZ] = -.16f;
		p[FRX] = .30f;
		p[FLX] = -.30f;
		return p;
	}

	public static float[] pose(float walk, float pace, int action, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk);
		float[] p = of(REST, FRZ, -.24f * s * pace, FLZ, .24f * s * pace, FRY, .15f * Math.max(0, c) * pace, FLY, .15f * Math.max(0, -c) * pace, ROLL, 6f * c * pace, TWIST, 9f * s * pace, Y, .05f * Math.abs(s) * pace + .012f * (float) Math.sin(age * .06f), RZ, -.16f + .30f * s * pace, LZ, -.16f - .30f * s * pace, LEAN, 7f * pace);
		if (action == 0) {
			return p;
		}
		Key[] keys = action == 1 ? SLAM : HURL;
		float end = keys[keys.length - 1].time();
		return mix(p, sample(keys, time), Math.min(smooth(time / 5f), smooth((end - time) / 7f)));
	}

	private static void chip(Painter painter, Matrix4f at, float r, int skin, boolean fine, float glow) {
		ChipDrawer.draw(painter, new Matrix4f(at).rotateX((float) Math.PI / 2).scale(r), Math.floorMod(skin, 6), fine, glow);
	}

	/** @param crack 체력이 줄수록 커지는 어긋남 0~1 */
	public static void draw(Painter painter, Matrix4f base, float[] p, int seed, float look, float nod, float age, float crack, float eyeGlow, boolean fine) {
		if (eyes == null) {
			float[][] slant = {{-.9f, .55f}, {.9f, .15f}, {.75f, -.55f}, {-.55f, -.5f}}, mirror = {{.9f, .55f}, {-.9f, .15f}, {-.75f, -.55f}, {.55f, -.5f}};
			eyes = new Sculpt();
			eyes.move(.125f, .04f, 0).plateLit(mirror, .095f, .026f).reset().move(-.125f, .04f, 0).plateLit(slant, .095f, .026f).done();
		}
		float hip = .62f, chest = 1.52f, wob = .012f + .035f * crack;
		Matrix4f body = new Matrix4f(base).translate(0, p[Y], p[Z]).translate(0, hip, 0).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL])).translate(0, -hip, 0);
		// 몸통: 허리는 가늘고 가슴이 넓은 칩 여덟 장
		float[] radius = {.36f, .42f, .48f, .54f, .58f, .60f, .56f, .46f};
		float y = hip + .02f;
		for (int i = 0; i < radius.length; i++) {
			float h = radius[i] * .115f;
			y += h;
			float a = seed * 1.7f + i * 2.4f;
			Matrix4f m = new Matrix4f(body).translate(wob * (float) Math.sin(a + age * .05f), y, wob * (float) Math.cos(a * 1.3f)).rotateY(a + p[TWIST] * .01f * i).scale(1f);
			chip(painter, m, radius[i], MIX[(i + seed) % 14], fine, eyeGlow * .15f);
			y += h + .004f;
		}
		// 머리: 세워 끼운 칩 하나에 빛나는 눈
		Matrix4f head = new Matrix4f(body).translate(0, y + .24f, -.10f).rotateY(rad(p[TWIST] * .8f - look)).rotateX(rad(-nod - p[NOD]));
		ChipDrawer.draw(painter, new Matrix4f(head).rotateY((float) Math.PI).scale(.31f, .31f, .62f), Math.floorMod(seed, 6), fine, eyeGlow * .2f);
		eyes.draw(painter, new Matrix4f(head).translate(0, 0, -.078f), fine, 0xFFFFFF, Math.floorMod(seed, 6) == 1 ? 0xFFD24A : 0xFF4A24, Math.max(.2f, eyeGlow));
		Matrix4f back = new Matrix4f(base).invert().mul(body);
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			// 다리: 짧고 굵은 더미
			Vector3f top = back.transformPosition(new Vector3f(sx * .24f, hip + .02f, 0)), foot = new Vector3f(p[f], p[f + 1], p[f + 2]);
			int n = 8;
			for (int i = 0; i < n; i++) {
				float t = (i + .5f) / n, r = i == 0 ? .30f : i == 1 ? .27f : .215f;
				Vector3f c = new Vector3f(foot).lerp(top, t);
				chip(painter, new Matrix4f(base).translate(c.x + wob * .6f * (float) Math.sin(i * 2.1f + seed), c.y, c.z).rotateY(i * 1.3f + seed), r * (i > 1 ? 1.05f : 1f), MIX[(i * 3 + seed + side) % 14], fine, 0);
			}
			// 어깨: 옆으로 세운 칩 두 장
			Vector3f shoulder = new Vector3f(sx * .66f, chest, 0);
			for (int i = 0; i < 2; i++) {
				chip(painter, new Matrix4f(body).translate(shoulder.x + sx * (i * .075f - .03f), chest, 0).rotateZ((float) Math.PI / 2).rotateY(age * .01f + i), .27f - i * .04f, seed + 2 + i, fine, eyeGlow * .15f);
			}
			Matrix4f[] arm = limb(shoulder, new Vector3f(p[h], chest + p[h + 1], p[h + 2]), new Vector3f(sx * .8f, .1f, .8f), .46f, .46f);
			for (int bone = 0; bone < 2; bone++) {
				for (int i = 0; i < 7; i++) {
					float t = .05f + i * .062f, r = (bone == 0 ? .155f : .165f + i * .006f);
					chip(painter, new Matrix4f(body).mul(arm[bone]).translate(wob * .5f * (float) Math.sin(i * 1.9f + bone), -t, 0).rotateY(i * .9f), r, MIX[(i + bone * 7 + seed) % 14], fine, 0);
				}
			}
			// 주먹: 큰 칩 넉 장
			for (int i = 0; i < 4; i++) {
				chip(painter, new Matrix4f(body).mul(arm[1]).translate(0, -.475f - i * .067f, 0).rotateY(i * .7f), i == 0 || i == 3 ? .25f : .285f, seed + i * 2, fine, eyeGlow * .25f);
			}
		}
	}
}
