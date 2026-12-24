package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 장갑과 손목 밴드. 등급이 오를수록 가죽 무늬와 금장식이 늘고, 전설은 보석이 빛난다. */
public final class GearDrawer {
	private static final Sculpt[] GLOVES = new Sculpt[4], BANDS = new Sculpt[4];
	public static final int[] GLOW = {0xD8C09A, 0x7FE6FF, 0xD08CFF, 0xFFC94A, 0xB040FF};
	/** 저주받은 것(look 4 이상)은 같은 모양에 검보랏빛이 돈다. */
	public static final int CURSED = 0x8E6CB4;

	private GearDrawer() {
	}

	/** 아이콘과 떨어진 아이템용 장갑 한 켤레 가운데 한 짝. 높이 1 쯤, 가운데가 원점. */
	public static void gloves(Painter painter, Matrix4f m, int look, float glow, boolean fine) {
		int rarity = look & 3;
		if (GLOVES[rarity] == null) {
			int skin = GEAR + rarity;
			Sculpt g = new Sculpt()
					// 손목에서 손등까지
					.loft(skin, 32, 2.5f, new float[] {-.46f, .150f, .110f}, new float[] {-.44f, .172f, .128f}, new float[] {-.30f, .150f, .108f}, new float[] {-.20f, .150f, .100f}, new float[] {-.06f, .185f, .098f}, new float[] {.06f, .196f, .088f}, new float[] {.13f, .180f, .070f}, new float[] {.16f, .12f, .045f}, new float[] {.165f, 0, 0})
					.loft(rarity == 3 ? GOLD : LEATHER, 32, 2.5f, new float[] {-.475f, .150f, .110f}, new float[] {-.478f, .180f, .136f}, new float[] {-.44f, .186f, .142f}, new float[] {-.435f, .165f, .122f});
			float[][] f = {{.138f, .12f, 5, .30f}, {.047f, .15f, 1.5f, .345f}, {-.045f, .145f, -2f, .32f}, {-.133f, .11f, -7, .25f}};
			for (float[] k : f) {
				float r = k[3] < .27f ? .038f : .044f, l = k[3];
				// 손가락 없는 장갑이 아니라 끝까지 덮인 가죽 손가락, 마디가 살짝 도톰하다
				g.reset().move(k[0], k[1] - .03f, 0).turn(-10, 0, -k[2]).loft(skin, 18, 2f, new float[] {-.04f, r * .9f, r * .9f}, new float[] {.05f, r * 1.02f, r}, new float[] {l * .45f, r * .97f, r * .95f}, new float[] {l * .52f, r * 1.05f, r * 1.02f}, new float[] {l * .6f, r * .95f, r * .93f}, new float[] {l * .88f, r * .86f, r * .84f}, new float[] {l * .97f, r * .55f, r * .52f}, new float[] {l, 0, 0});
				// 너클
				g.reset().move(k[0], k[1] - .035f, .062f).ball(rarity >= 2 ? GOLD : rarity == 1 ? STEEL : LEATHER, .034f, .028f, .026f, 16, false);
			}
			g.reset().move(.165f, -.13f, -.02f).turn(-12, 0, -38).loft(skin, 18, 2f, new float[] {-.05f, .045f, .045f}, new float[] {.06f, .056f, .052f}, new float[] {.16f, .048f, .046f}, new float[] {.25f, .040f, .038f}, new float[] {.285f, .024f, .022f}, new float[] {.295f, 0, 0});
			// 손목 끈과 버클
			g.reset().loft(rarity >= 2 ? GOLD : LEATHER, 32, 2.5f, new float[] {-.275f, .146f, .104f}, new float[] {-.272f, .162f, .120f}, new float[] {-.215f, .160f, .116f}, new float[] {-.212f, .142f, .10f}).move(0, -.243f, .122f).box(rarity >= 1 ? GOLD : STEEL, .048f, .038f, .012f, .010f);
			if (rarity >= 1) {
				// 손등의 무늬: 등급마다 다른 카드 무늬
				g.reset().move(0, -.03f, .098f).plate(rarity == 1 ? STEEL : GOLD, suit(new int[] {0, 3, 2, 0}[rarity]), rarity == 3 ? .082f : .066f, .016f);
				if (rarity == 3) {
					g.reset().move(0, -.03f, .108f).plateLit(suit(0), .045f, .014f);
				}
			}
			GLOVES[rarity] = g.done();
		}
		GLOVES[rarity].draw(painter, m, fine, look > 3 ? CURSED : 0xFFFFFF, GLOW[Math.min(4, look)], glow);
	}

	private static final Sculpt[] SLEEVES = new Sculpt[8];

	/** 3인칭 팔에 씌우는 장갑. 원점 = 팔 상자의 축에서 손끝, y+ 가 어깨 쪽, 단위 = 블록. */
	public static void sleeve(Painter painter, Matrix4f m, int look, boolean slim, boolean fine) {
		int rarity = look & 3;
		int key = rarity * 2 + (slim ? 1 : 0);
		if (SLEEVES[key] == null) {
			float x = (slim ? 1.5f : 2f) / 16f, z = 2f / 16f, t = .024f;
			SLEEVES[key] = new Sculpt().loft(GEAR + rarity, 40, 7f, new float[] {-t, 0, 0}, new float[] {-t, x - .02f, z - .02f}, new float[] {-t * .7f, x + t * .6f, z + t * .6f}, new float[] {.01f, x + t, z + t}, new float[] {.24f, x + t, z + t}, new float[] {.275f, x + t + .012f, z + t + .012f}, new float[] {.30f, x + t + .022f, z + t + .022f}, new float[] {.306f, x + t + .010f, z + t + .010f}, new float[] {.306f, x, z})
					.loft(rarity == 3 ? GOLD : LEATHER, 40, 7f, new float[] {.215f, x + t - .004f, z + t - .004f}, new float[] {.218f, x + t + .010f, z + t + .010f}, new float[] {.243f, x + t + .010f, z + t + .010f}, new float[] {.246f, x + t - .004f, z + t - .004f}).done();
		}
		SLEEVES[key].draw(painter, m, fine, look > 3 ? CURSED : 0xFFFFFF, 0, 0);
	}

	/** 손목 밴드. 고리 축이 y, 반지름 0.36. 3인칭 손목과 아이콘이 같은 모델을 쓴다. */
	public static void band(Painter painter, Matrix4f m, int look, float glow, boolean fine) {
		int rarity = look & 3;
		if (BANDS[rarity] == null) {
			int skin = GEAR + rarity;
			Sculpt b = new Sculpt().loft(skin, 48, 2.6f, new float[] {-.15f, .335f, .335f}, new float[] {-.16f, .36f, .36f}, new float[] {-.14f, .385f, .385f}, new float[] {0, .395f, .395f}, new float[] {.14f, .385f, .385f}, new float[] {.16f, .36f, .36f}, new float[] {.15f, .335f, .335f}, new float[] {0, .33f, .33f}, new float[] {-.15f, .335f, .335f});
			int metal = rarity == 0 ? STEEL : GOLD;
			for (int s = -1; s <= 1; s += 2) {
				if (rarity >= 1) {
					b.loft(metal, 48, 2.6f, new float[] {s * .125f - .022f, .378f, .378f}, new float[] {s * .125f - .018f, .412f, .412f}, new float[] {s * .125f + .018f, .412f, .412f}, new float[] {s * .125f + .022f, .378f, .378f});
				}
			}
			// 앞 장식: 판과 무늬
			b.reset().move(0, 0, -.395f).box(metal, .13f, .115f, .030f, .024f).move(0, 0, -.034f);
			if (rarity == 0) {
				b.plate(LEATHER, suit(3), .062f, .014f);
			} else {
				b.plate(rarity == 1 ? STEEL : PATENT, suit(new int[] {0, 1, 2, 0}[rarity]), .078f, .016f).move(0, 0, -.006f).plateLit(suit(new int[] {0, 1, 2, 0}[rarity]), .050f, .014f);
			}
			if (rarity >= 2) {
				for (int i = 1; i < 6; i++) {
					b.reset().turn(0, i * 60, 0).move(0, 0, -.405f).plate(GOLD, suit(i % 4), .050f, .014f);
				}
			}
			BANDS[rarity] = b.done();
		}
		BANDS[rarity].draw(painter, m, fine, look > 3 ? CURSED : 0xFFFFFF, GLOW[Math.min(4, look)], glow);
	}
}
