package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 주사위 폭탄. 붉은 주사위 꼭대기의 금 마개에서 심지가 탄다. 한 변 0.8 블록. */
public final class DiceDrawer {
	public static final float HALF = 0.40f;
	private static Sculpt die, cap;

	private DiceDrawer() {
	}

	/** 가운데가 원점인 주사위. m = 구른 자세, up = 바로 선 자세 (심지는 언제나 위에 있다). fuse = 심지가 탄 정도 0~1, heat = 터지기 직전의 달아오름 0~1 */
	public static void draw(Painter painter, Matrix4f m, Matrix4f up, float fuse, float heat, boolean fine, int tint) {
		if (die == null) {
			die = new Sculpt().die(HALF, .10f).done();
			cap = new Sculpt().move(0, HALF - .012f, 0).loft(GOLD, 24, 2f, new float[] {0, .150f, .150f}, new float[] {.02f, .155f, .155f}, new float[] {.035f, .140f, .140f}, new float[] {.04f, .10f, .10f}, new float[] {.075f, .092f, .092f}, new float[] {.095f, .080f, .080f}, new float[] {.10f, 0, 0})
					.tube(LEATHER, 8, .020f, .016f, false, new float[] {0, .09f, 0}, new float[] {.01f, .16f, .01f}, new float[] {.06f, .22f, .02f}, new float[] {.13f, .235f, -.01f}).done();
		}
		Painter.Texture texture = fine ? Painter.Texture.CASINO : Painter.Texture.CASINO_FAR;
		painter.draw(die.base, m, texture, tint, 0.75f * heat);
		painter.draw(die.shine, m, Painter.Texture.GLOSS, 0xFFF0EC, 0.55f);
		if (heat > 0.02f) {
			painter.draw(die.shine, m, Painter.Texture.GLOSS, 0xFF5A2A, 0.9f * heat);
		}
		cap.draw(painter, up, fine, tint, 0, 0);
	}
}
