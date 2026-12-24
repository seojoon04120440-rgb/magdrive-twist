package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 카드 병정. 몸통이 진짜 카드이고, 검은 무늬는 창을, 붉은 무늬는 카드 부채를 든다. 키 1.95 블록. */
public final class SoldierDrawer {
	private static final float BODY = 0.30f, HIP = 0.60f, CHEST = 1.40f;
	private static final CardMesh CARDS = new CardMesh();
	private static final Sculpt[][] PARTS = new Sculpt[2][];
	private static final Sculpt[] SPEAR = new Sculpt[4], CREST = new Sculpt[4];
	private static final int HEAD = 0, UPPER = 1, LOWER = 2, HAND = 3, THIGH = 4, SHIN = 5, BOOT = 6, TRIM = 7;
	private static final float[] REST = rest();
	private static final Key[] THRUST = {new Key(0, REST, false), new Key(9, of(REST, TWIST, -52f, LEAN, -6f, RX, .52f, RY, -.02f, RZ, .34f, LX, .02f, LY, -.12f, LZ, -.42f, FRZ, .26f, FLZ, -.18f), false),
			new Key(12, of(REST, TWIST, -56f, LEAN, -8f, RX, .54f, RY, -.02f, RZ, .42f, LX, .02f, LY, -.12f, LZ, -.42f, FRZ, .28f, FLZ, -.18f), false),
			new Key(15, of(REST, TWIST, 34f, LEAN, 20f, Z, -.26f, RX, .20f, RY, -.10f, RZ, -.62f, LX, -.34f, LY, -.22f, LZ, -.30f, FRZ, .34f, FLZ, -.40f, Y, -.07f), true),
			new Key(20, of(REST, TWIST, 30f, LEAN, 18f, Z, -.24f, RX, .20f, RY, -.12f, RZ, -.60f, LX, -.34f, LY, -.22f, LZ, -.30f, FRZ, .32f, FLZ, -.38f, Y, -.07f), false), new Key(28, REST, false)};
	private static final Key[] TOSS = {new Key(0, REST, false), new Key(8, of(REST, TWIST, -46f, LEAN, -8f, RX, .50f, RY, .22f, RZ, .26f, LX, -.20f, LY, .02f, LZ, -.44f), false), new Key(11, of(REST, TWIST, -50f, LEAN, -10f, RX, .50f, RY, .26f, RZ, .30f, LX, -.20f, LY, .02f, LZ, -.44f), false),
			new Key(14, of(REST, TWIST, 40f, LEAN, 14f, RX, -.12f, RY, -.02f, RZ, -.56f, LX, -.42f, LY, -.20f, LZ, .06f, Z, -.12f, FRZ, .14f, FLZ, -.22f), true), new Key(18, of(REST, TWIST, 36f, LEAN, 12f, RX, -.12f, RY, -.08f, RZ, -.52f, LX, -.42f, LY, -.22f, LZ, .06f, Z, -.10f), false), new Key(26, REST, false)};
	private static final float[][] FAN = {{-34, -.02f}, {-17, .02f}, {0, .03f}, {17, .02f}, {34, -.02f}};

	private SoldierDrawer() {
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .50f;
		p[RY] = -.34f;
		p[RZ] = -.20f;
		p[LX] = -.50f;
		p[LY] = -.42f;
		p[LZ] = -.08f;
		p[RG] = p[LG] = 1;
		p[FRX] = .17f;
		p[FLX] = -.17f;
		p[FRZ] = .03f;
		p[FLZ] = -.03f;
		return p;
	}

	private static Sculpt[] parts(int red) {
		if (PARTS[red] != null) {
			return PARTS[red];
		}
		int cloth = red == 1 ? VELVET : CLOTH;
		Sculpt[] p = new Sculpt[8];
		p[HEAD] = new Sculpt()
				// 목 주름 깃
				.loft(SHIRT, 40, 2f, ruff(-.055f, .10f, 0), ruff(-.05f, .20f, 1), ruff(-.02f, .225f, 1), ruff(.005f, .20f, 1), ruff(.02f, .09f, 0))
				// 투구
				.loft(STEEL, 32, 2.2f, new float[] {.0f, .085f, .09f}, new float[] {.03f, .125f, .135f, -.005f}, new float[] {.10f, .148f, .165f, -.012f}, new float[] {.19f, .152f, .168f, -.008f}, new float[] {.27f, .132f, .145f, 0}, new float[] {.33f, .085f, .095f, .004f}, new float[] {.355f, .03f, .035f, .006f}, new float[] {.36f, 0, 0, .006f})
				// 눈구멍과 그 위아래 금테
				.loft(PATENT, 24, 2.2f, -62, 62, false, new float[] {.158f, .1545f, .1705f, -.009f}, new float[] {.202f, .1545f, .1705f, -.007f})
				.loft(EYE, 10, 2.2f, 14, 40, true, new float[] {.170f, .157f, .173f, -.009f}, new float[] {.192f, .157f, .173f, -.007f}).loft(EYE, 10, 2.2f, -40, -14, true, new float[] {.170f, .157f, .173f, -.009f}, new float[] {.192f, .157f, .173f, -.007f})
				.loft(GOLD, 32, 2.2f, new float[] {.206f, .150f, .166f, -.008f}, new float[] {.208f, .162f, .178f, -.008f}, new float[] {.224f, .161f, .177f, -.007f}, new float[] {.226f, .148f, .164f, -.006f})
				// 코 가리개와 정수리 볏
				.tube(GOLD, 8, .013f, .010f, false, new float[] {0, .06f, -.178f}, new float[] {0, .13f, -.184f}, new float[] {0, .21f, -.180f})
				.tube(GOLD, 10, .016f, .012f, false, new float[] {0, .215f, -.168f}, new float[] {0, .315f, -.115f}, new float[] {0, .372f, .005f}, new float[] {0, .315f, .125f}, new float[] {0, .20f, .172f}).done();
		p[UPPER] = new Sculpt().loft(cloth, 16, 2f, new float[] {-.30f, .040f, .042f}, new float[] {-.16f, .050f, .052f}, new float[] {-.02f, .058f, .058f}, new float[] {.04f, .03f, .03f}, new float[] {.05f, 0, 0})
				// 부푼 어깨와 금 견장
				.loft(cloth, 20, 2f, new float[] {-.125f, .045f, .045f}, new float[] {-.115f, .082f, .082f}, new float[] {-.05f, .102f, .102f}, new float[] {.02f, .088f, .088f}, new float[] {.06f, .04f, .04f}, new float[] {.066f, 0, 0})
				.loft(GOLD, 20, 2f, new float[] {.012f, .093f, .093f}, new float[] {.014f, .108f, .108f}, new float[] {.045f, .085f, .085f}, new float[] {.078f, .038f, .038f}, new float[] {.084f, 0, 0}).done();
		p[LOWER] = new Sculpt().loft(cloth, 16, 2f, new float[] {-.22f, .036f, .036f}, new float[] {-.10f, .043f, .043f}, new float[] {0, .044f, .044f}, new float[] {.03f, .02f, .02f}, new float[] {.035f, 0, 0})
				.loft(GLOVE, 20, 2f, new float[] {-.285f, .030f, .034f}, new float[] {-.24f, .044f, .048f}, new float[] {-.17f, .066f, .068f}, new float[] {-.16f, .064f, .066f}, new float[] {-.162f, .036f, .036f})
				.loft(GOLD, 20, 2f, new float[] {-.180f, .064f, .066f}, new float[] {-.178f, .072f, .074f}, new float[] {-.166f, .073f, .075f}, new float[] {-.163f, .062f, .064f}).done();
		Sculpt hand = new Sculpt().move(0, -.035f, 0).ball(GLOVE, .040f, .050f, .034f, 16, false);
		for (int i = 0; i < 4; i++) {
			float x = -.028f + i * .0187f;
			hand.reset().tube(GLOVE, 8, .0125f, .011f, false, new float[] {x, -.055f, -.022f}, new float[] {x, -.082f, -.045f}, new float[] {x * .9f, -.066f, -.070f}, new float[] {x * .8f, -.040f, -.062f});
		}
		p[HAND] = hand.tube(GLOVE, 8, .015f, .012f, false, new float[] {-.036f, -.02f, -.01f}, new float[] {-.045f, -.045f, -.045f}, new float[] {-.012f, -.052f, -.078f}).done();
		p[THIGH] = new Sculpt().loft(cloth, 18, 2f, new float[] {-.30f, .042f, .044f}, new float[] {-.17f, .062f, .064f}, new float[] {-.06f, .085f, .088f}, new float[] {.02f, .07f, .07f}, new float[] {.06f, 0, 0}).done();
		p[SHIN] = new Sculpt().loft(PATENT, 18, 2f, new float[] {-.24f, .046f, .050f}, new float[] {-.10f, .053f, .058f, .004f}, new float[] {-.015f, .060f, .064f}, new float[] {-.012f, .04f, .04f}).ball(cloth, .044f, .044f, .046f, 14, false)
				.loft(GOLD, 18, 2f, new float[] {-.03f, .058f, .062f}, new float[] {-.028f, .066f, .070f}, new float[] {-.010f, .066f, .070f}, new float[] {-.008f, .055f, .06f}).done();
		p[BOOT] = new Sculpt().loft(PATENT, 22, 2.4f, new float[] {-.05f, 0, 0, -.05f}, new float[] {-.05f, .050f, .115f, -.055f}, new float[] {-.028f, .056f, .122f, -.056f}, new float[] {.0f, .052f, .092f, -.030f}, new float[] {.045f, .046f, .054f, 0}, new float[] {.07f, .045f, .050f, 0}).done();
		// 카드 위아래의 금 띠
		p[TRIM] = new Sculpt().move(0, .505f, 0).box(GOLD, .30f, .024f, .030f, .012f).reset().move(0, -.505f, 0).box(GOLD, .30f, .024f, .030f, .012f).done();
		return PARTS[red] = p;
	}

	private static float[] ruff(float y, float r, int wave) {
		return new float[] {y, r, r};
	}

	private static Sculpt spear(int suit) {
		if (SPEAR[suit] == null) {
			SPEAR[suit] = new Sculpt().loft(WOOD, 14, 2f, new float[] {-.86f, 0, 0}, new float[] {-.86f, .019f, .019f}, new float[] {.72f, .017f, .017f})
					.loft(GOLD, 16, 2f, new float[] {-.90f, 0, 0}, new float[] {-.885f, .018f, .018f}, new float[] {-.84f, .026f, .026f}, new float[] {-.80f, .024f, .024f}, new float[] {-.79f, .017f, .017f})
					.loft(GOLD, 16, 2f, new float[] {.66f, .017f, .017f}, new float[] {.665f, .030f, .030f}, new float[] {.70f, .034f, .034f}, new float[] {.735f, .022f, .022f}, new float[] {.80f, .016f, .016f}, new float[] {.84f, .010f, .010f})
					.move(0, .915f, 0).plate(STEEL, suit(suit), .125f, .022f).plate(GOLD, suit(suit), .082f, .027f)
					// 창날
					.reset().move(0, 1.10f, 0).plate(STEEL, new float[][] {{0, 1.5f}, {.34f, .3f}, {.42f, -.2f}, {.16f, -1f}, {-.16f, -1f}, {-.42f, -.2f}, {-.34f, .3f}}, .11f, .014f).done();
		}
		return SPEAR[suit];
	}

	private static Sculpt crest(int suit) {
		if (CREST[suit] == null) {
			CREST[suit] = new Sculpt().loft(GOLD, 10, 2f, new float[] {.34f, .02f, .02f, .006f}, new float[] {.39f, .010f, .010f, .006f}).move(0, .43f, .006f).plate(suit == 1 || suit == 2 ? VELVET : PATENT, suit(suit), .062f, .017f).plate(GOLD, suit(suit), .044f, .021f).done();
		}
		return CREST[suit];
	}

	/** @return 지금 자세. walk = 걸음 위상, pace = 걷는 정도 0~1, action 0 없음 1 찌르기 2 카드 던지기 */
	public static float[] pose(float walk, float pace, int action, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk);
		float[] p = of(REST, FRZ, .03f - .24f * s * pace, FLZ, -.03f + .24f * s * pace, FRY, .13f * Math.max(0, c) * pace, FLY, .13f * Math.max(0, -c) * pace, Y, .03f * Math.abs(s) * pace + .008f * (float) Math.sin(age * .09f), TWIST, 10f * s * pace, ROLL, 3f * c * pace, LEAN, 5f * pace,
				LZ, -.08f - .22f * s * pace, RY, -.34f + .015f * (float) Math.sin(age * .09f), NOD, 2f * (float) Math.sin(age * .07f));
		if (action == 0) {
			return p;
		}
		Key[] keys = action == 1 ? THRUST : TOSS;
		float end = keys[keys.length - 1].time(), in = smooth(time / 4f), out = smooth((end - time) / 5f);
		return mix(p, sample(keys, time), Math.min(in, out));
	}

	/**
	 * @param card 0~51. 무늬가 역할을 정한다
	 * @param tint 전체 색 (맞으면 붉게)
	 * @param eyes 눈빛 0~1
	 */
	public static void draw(Painter painter, Matrix4f base, float[] p, int card, int skin, float look, float nod, float eyes, boolean fine, int tint) {
		int suit = card / 13, red = suit == 1 || suit == 2 ? 1 : 0, glow = red == 1 ? 0xFF7A5A : 0x9FD8FF;
		Sculpt[] parts = parts(red);
		Matrix4f body = new Matrix4f(base).translate(0, p[Y], p[Z]).translate(0, HIP, 0).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL])).translate(0, -HIP, 0);
		// 몸통: 살짝 휜 카드 석 장
		CARDS.reset();
		float bend = 0.05f + 0.0035f * p[LEAN];
		for (int i = 0; i < 3; i++) {
			CARDS.card(new Matrix4f().translate(0, 1.07f, (i - 1) * .018f).scale(BODY), i == 0 ? card : i, skin, bend, fine, 1f);
		}
		DeckDrawer.flush(painter, body, CARDS, skin, !fine, 0f);
		parts[TRIM].draw(painter, new Matrix4f(body).translate(0, 1.07f, 0), fine, tint, 0, 0);
		Matrix4f head = new Matrix4f(body).translate(0, 1.62f, 0).rotateY(rad(p[TWIST] * .8f - look - p[YAW])).rotateX(rad(-nod - p[NOD])).rotateZ(rad(p[TILT]));
		parts[HEAD].draw(painter, head, fine, tint, glow, eyes);
		crest(suit).draw(painter, head, fine, tint, 0, 0);
		// 다리: 발은 몸통이 비틀려도 땅에 남는다
		Matrix4f back = new Matrix4f(base).invert().mul(body);
		for (int side = 0; side < 2; side++) {
			int f = side == 0 ? FRX : FLX;
			float sx = side == 0 ? 1 : -1;
			Vector3f hip = back.transformPosition(new Vector3f(sx * .15f, HIP, 0)), foot = new Vector3f(p[f], .10f + p[f + 1], p[f + 2]);
			Matrix4f[] leg = limb(hip, foot, new Vector3f(sx * .12f, 0, -1), .29f, .25f);
			parts[THIGH].draw(painter, new Matrix4f(base).mul(leg[0]), fine, tint, 0, 0);
			parts[SHIN].draw(painter, new Matrix4f(base).mul(leg[1]), fine, tint, 0, 0);
			parts[BOOT].draw(painter, new Matrix4f(base).mul(leg[2]).translate(0, -.05f, 0).rotateY(rad(-sx * 14)).rotateX(rad(-Math.min(35, p[f + 1] * 260))), fine, tint, 0, 0);
			int h = side == 0 ? RX : LX;
			Matrix4f[] arm = limb(new Vector3f(sx * .37f, CHEST, 0), new Vector3f(p[h], CHEST + p[h + 1], p[h + 2]), new Vector3f(sx * .7f, -.5f, .9f), .30f, .28f);
			parts[UPPER].draw(painter, new Matrix4f(body).mul(arm[0]), fine, tint, 0, 0);
			parts[LOWER].draw(painter, new Matrix4f(body).mul(arm[1]), fine, tint, 0, 0);
			Matrix4f palm = new Matrix4f(body).mul(arm[1]).translate(0, -.28f, 0);
			parts[HAND].draw(painter, side == 0 ? palm : new Matrix4f(palm).scale(1, 1, 1), fine, tint, 0, 0);
			if (side == 0 && red == 0) {
				// 창: 평소에는 세우고, 찌를 때는 앞을 겨눈다
				Vector3f grip = arm[2].transformPosition(new Vector3f());
				float aim = smooth((p[TWIST] < 0 ? -p[TWIST] : p[TWIST] * 1.6f) / 42f) * (Math.abs(p[LEAN]) > 5.5f || Math.abs(p[TWIST]) > 20 ? 1 : 0);
				Matrix4f spear = new Matrix4f(body).translate(grip).translate(0, -.03f, -.05f).rotateY(rad(p[TWIST] * aim)).rotateX(rad(-84 * aim - 4)).translate(0, .22f * aim, 0);
				spear(suit).draw(painter, spear, fine, tint, 0, 0);
			} else if (side == 1 && red == 1) {
				CARDS.reset();
				for (int i = 0; i < FAN.length; i++) {
					CARDS.card(new Matrix4f().rotateZ(rad(-FAN[i][0])).translate(0, .17f, i * .004f).scale(.062f), card + i * 3 + 1, skin, .06f, false, 1f);
				}
				Matrix4f fan = new Matrix4f(body).mul(arm[2]).translate(0, -.03f, -.07f).rotateX(rad(-12)).rotateY(rad(p[TWIST] * .6f));
				DeckDrawer.flush(painter, fan, CARDS, skin, !fine, 0.2f);
			}
		}
	}

	static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
