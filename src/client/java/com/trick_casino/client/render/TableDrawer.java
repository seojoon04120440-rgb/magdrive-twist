package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.render.ChipDrawer;
import org.joml.Matrix4f;

/** 딜러 테이블. 가운데 룰렛 원판이 천천히 돌고, 초대장을 놓으면 빨라진다. 지름 1.7, 높이 1 블록. */
public final class TableDrawer {
	private static Sculpt stand, wheel, spindle;

	private TableDrawer() {
	}

	/** 바닥 가운데가 원점. spin = 원판 각도(바퀴), glow = 빛 0~1 */
	public static void draw(Painter painter, Matrix4f m, float spin, float glow, boolean fine, int tint) {
		if (stand == null) {
			stand = new Sculpt().loft(WOOD, 48, 2f, new float[] {0, 0, 0}, new float[] {0, .46f, .46f}, new float[] {.05f, .47f, .47f}, new float[] {.09f, .40f, .40f}, new float[] {.13f, .24f, .24f}, new float[] {.22f, .15f, .15f}, new float[] {.36f, .12f, .12f}, new float[] {.50f, .17f, .17f}, new float[] {.60f, .15f, .15f}, new float[] {.70f, .26f, .26f}, new float[] {.76f, .56f, .56f}, new float[] {.79f, .82f, .82f}, new float[] {.83f, .85f, .85f})
					.loft(LEATHER, 56, 2f, new float[] {.83f, .84f, .84f}, new float[] {.87f, .872f, .872f}, new float[] {.915f, .855f, .855f}, new float[] {.93f, .81f, .81f}, new float[] {.915f, .765f, .765f}, new float[] {.89f, .755f, .755f})
					.loft(GOLD, 48, 2f, new float[] {.215f, .15f, .15f}, new float[] {.22f, .185f, .185f}, new float[] {.25f, .185f, .185f}, new float[] {.255f, .14f, .14f}).loft(GOLD, 48, 2f, new float[] {.555f, .15f, .15f}, new float[] {.56f, .195f, .195f}, new float[] {.585f, .195f, .195f}, new float[] {.59f, .14f, .14f})
					.disc(4 * 8 + 4, 4, .895f, .76f, 48)
					// 룰렛 그릇
					.loft(WOOD, 48, 2f, new float[] {.895f, .43f, .43f}, new float[] {.94f, .44f, .44f}, new float[] {.955f, .425f, .425f}, new float[] {.95f, .405f, .405f}, new float[] {.915f, .37f, .37f}).loft(GOLD, 48, 2f, new float[] {.945f, .436f, .436f}, new float[] {.962f, .432f, .432f}, new float[] {.962f, .418f, .418f}, new float[] {.95f, .41f, .41f}).done();
			for (int i = 0; i < 4; i++) {
				// 사자 발 대신 금 다리 넷
				stand.reset().turn(0, i * 90 + 45, 0).tube(GOLD, 10, .035f, .028f, false, new float[] {0, .34f, -.10f}, new float[] {0, .30f, -.26f}, new float[] {0, .12f, -.33f}, new float[] {0, .05f, -.46f});
			}
			stand.done();
			wheel = new Sculpt().disc(4 * 8, 4, .928f, .405f, 48).done();
			spindle = new Sculpt().loft(GOLD, 24, 2f, new float[] {.925f, .09f, .09f}, new float[] {.945f, .075f, .075f}, new float[] {.96f, .035f, .035f}, new float[] {1.0f, .024f, .024f}, new float[] {1.015f, .040f, .040f}, new float[] {1.04f, .040f, .040f}, new float[] {1.06f, .016f, .016f}, new float[] {1.065f, 0, 0});
			for (int i = 0; i < 4; i++) {
				spindle.reset().turn(0, i * 90, 0).tube(GOLD, 8, .011f, .009f, false, new float[] {0, .985f, 0}, new float[] {0, .985f, -.07f}, new float[] {0, .985f, -.125f}).move(0, .985f, -.13f).ball(GOLD, .02f, .02f, .02f, 12, false);
			}
			spindle.done();
		}
		stand.draw(painter, m, fine, tint, 0, 0);
		Matrix4f turn = new Matrix4f(m).rotateY(spin * (float) Math.PI * 2);
		Painter.Texture texture = fine ? Painter.Texture.CASINO : Painter.Texture.CASINO_FAR;
		painter.draw(wheel.base, turn, texture, tint, .55f * glow);
		painter.draw(wheel.base, turn, Painter.Texture.GLOSS, 0xFFFFFF, .22f);
		spindle.draw(painter, turn, fine, tint, 0, 0);
		// 구슬은 반대로 돈다
		new Sculpt().ball(IVORY, .02f, .02f, .02f, 10, false).draw(painter, new Matrix4f(m).rotateY(-spin * 9f).translate(0, .952f, -.352f), fine, tint, 0, 0);
		for (int i = 0; i < 3; i++) {
			for (int k = 0; k <= 2 + (i * 2) % 3; k++) {
				ChipDrawer.draw(painter, new Matrix4f(m).rotateY(2.3f + i * .30f).translate(.004f * k, .906f + k * .0165f, -.60f).rotateX((float) Math.PI / 2).rotateZ(k * 1.1f).scale(.072f), i * 2, fine, 0);
			}
		}
	}
}
