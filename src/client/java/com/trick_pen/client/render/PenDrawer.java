package com.trick_pen.client.render;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 펜 한 자루를 그린다. 플라스틱은 매끈하게, 고무는 거의 무광으로, 금속은 환하게 비친다. */
public final class PenDrawer {
	/** 무게 추마다의 빛: 얼음빛, 청록, 금빛. */
	public static final int[] INK = {0x86CCFF, 0x3FF0C6, 0xFFC45A};
	private static final int[] METAL = {0xF2F6FF, 0xF0F6FF, 0xFFE6B4};
	private static final float[] BODY = {0.52f, 0.30f, 0.34f};

	private PenDrawer() {
	}

	/** @param m 펜 좌표계 (단위 = 인치). glow = 고리의 빛 0~1 */
	public static void draw(Painter painter, Matrix4f m, int mod, float glow, boolean fine) {
		int k = Math.max(0, Math.min(PenMesh.MODS - 1, mod));
		PenMesh mesh = PenMesh.of(k, fine);
		Painter.Texture texture = fine ? Painter.Texture.PEN : Painter.Texture.PEN_FAR;
		painter.draw(mesh.body, m, texture, 0xFFFFFF, 0.10f * glow);
		painter.draw(mesh.rubber, m, texture, 0xFFFFFF, 0f);
		painter.draw(mesh.metal, m, texture, 0xFFFFFF, 0.10f * glow);
		painter.draw(mesh.accent, m, texture, 0xFFFFFF, 0.35f + 0.65f * glow);
		painter.draw(mesh.body, m, Painter.Texture.GLOSS, 0xFFFFFF, BODY[k]);
		painter.draw(mesh.rubber, m, Painter.Texture.GLOSS, 0xC8D0DC, 0.10f);
		painter.draw(mesh.metal, m, Painter.Texture.GLOSS, METAL[k], 0.62f);
		painter.draw(mesh.accent, m, Painter.Texture.GLOSS, INK[k], 0.5f + 1.7f * glow);
	}
}
