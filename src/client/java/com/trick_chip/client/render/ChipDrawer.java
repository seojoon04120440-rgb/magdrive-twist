package com.trick_chip.client.render;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 칩 하나를 몸통, 금속, 광택 순서로 그린다. */
public final class ChipDrawer {
	/** 스킨마다 금속 광택 색, 몸통 광택 세기, 금속 광택 세기. 순서는 덱 뒷면 번호와 같다. */
	private static final int[] SHEEN = {0xFFD98A, 0xEAF2FF, 0xFF9A88, 0xFFF0C0, 0xFFD27A, 0xF4F8FF};
	private static final float[] BODY = {0.17f, 0.17f, 0.22f, 0.50f, 0.24f, 0.24f}, METAL = {0.62f, 0.60f, 0.42f, 0.40f, 0.72f, 0.45f};
	private static final int HOLO = 5;

	private ChipDrawer() {
	}

	/** 많이 쌓인 칩: 서로 가려지는 몸통의 광택은 빼고 금속만 반짝인다. */
	public static void stacked(Painter painter, Matrix4f m, int skin, float glow) {
		int s = Math.max(0, Math.min(5, skin));
		ChipMesh mesh = ChipMesh.of(s, false);
		painter.draw(mesh.body, m, Painter.Texture.CHIP_FAR, 0xFFFFFF, glow);
		painter.draw(mesh.metal, m, Painter.Texture.CHIP_FAR, 0xFFFFFF, glow);
		painter.draw(mesh.metal, m, Painter.Texture.GLOSS, SHEEN[s], METAL[s] * (1f + 0.6f * glow));
	}

	/** @param glow 0 = 주변 빛만, 1 = 스스로 빛남 */
	public static void draw(Painter painter, Matrix4f m, int skin, boolean fine, float glow) {
		int s = Math.max(0, Math.min(5, skin));
		ChipMesh mesh = ChipMesh.of(s, fine);
		Painter.Texture texture = fine ? Painter.Texture.CHIP : Painter.Texture.CHIP_FAR;
		painter.draw(mesh.body, m, texture, 0xFFFFFF, glow);
		painter.draw(mesh.metal, m, texture, 0xFFFFFF, glow);
		painter.draw(mesh.body, m, Painter.Texture.GLOSS, 0xFFF6EA, BODY[s]);
		painter.draw(mesh.metal, m, Painter.Texture.GLOSS, SHEEN[s], METAL[s] * (1f + 0.6f * glow));
		if (s == HOLO) {
			painter.draw(mesh.body, m, Painter.Texture.HOLO, 0xFFFFFF, 0.38f + 0.3f * glow);
			painter.draw(mesh.metal, m, Painter.Texture.HOLO, 0xFFFFFF, 0.55f + 0.3f * glow);
		}
	}
}
