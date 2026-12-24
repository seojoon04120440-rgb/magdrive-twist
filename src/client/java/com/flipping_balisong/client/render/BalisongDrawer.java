package com.flipping_balisong.client.render;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 발리송 한 자루를 그린다. 두 핸들은 피벗에서 따로 접히고, 모멘텀이 오르면 날이 빛을 머금는다. */
public final class BalisongDrawer {
	/** 마감마다: 핸들 광택 색·세기, 칼날 광택 색·세기, 날 끝의 빛. */
	private static final int[] HANDLE_SHEEN = {0xE6EEF8, 0xA8B4C8, 0xFFE0A0, 0xF4F0FF}, BLADE_SHEEN = {0xFFFFFF, 0xB8C4D8, 0xFFF6E0, 0xFFFFFF};
	public static final int[] EDGE = {0xBFE6FF, 0xFF5A48, 0xFFC94A, 0xD8B0FF};
	private static final float[] HANDLE = {0.34f, 0.20f, 0.36f, 0.40f}, BLADE = {0.55f, 0.26f, 0.55f, 0.50f};
	private static final int HOLO = 3;

	private BalisongDrawer() {
	}

	/**
	 * @param m    칼날 좌표계 (단위 = 인치)
	 * @param safe 세이프 핸들이 접힌 각도(라디안). 0 = 펼침, π = 칼날을 덮음
	 * @param bite 바이트 핸들이 접힌 각도
	 * @param glow 날의 빛 0~1
	 */
	public static void draw(Painter painter, Matrix4f m, int finish, float safe, float bite, float glow, boolean fine) {
		int f = Math.max(0, Math.min(BalisongMesh.FINISHES - 1, finish));
		BalisongMesh mesh = BalisongMesh.of(f, fine);
		Painter.Texture texture = fine ? Painter.Texture.BALISONG : Painter.Texture.BALISONG_FAR;
		Matrix4f s = new Matrix4f(m).translate(BalisongMesh.PIVOT, 0, 0).rotateZ(safe), b = new Matrix4f(m).translate(-BalisongMesh.PIVOT, 0, 0).rotateZ(-bite);
		painter.draw(mesh.blade, m, texture, 0xFFFFFF, 0.25f * glow);
		painter.draw(mesh.edge, m, texture, 0xFFFFFF, 0.3f + 0.7f * glow);
		painter.draw(mesh.safe, s, texture, 0xFFFFFF, 0f);
		painter.draw(mesh.bite, b, texture, 0xFFFFFF, 0f);
		painter.draw(mesh.hardware, s, texture, 0xFFFFFF, 0f);
		painter.draw(mesh.hardware, b, texture, 0xFFFFFF, 0f);
		painter.draw(mesh.blade, m, Painter.Texture.GLOSS, BLADE_SHEEN[f], BLADE[f] * (1f + 0.35f * glow));
		painter.draw(mesh.edge, m, Painter.Texture.GLOSS, BLADE_SHEEN[f], 0.8f);
		painter.draw(mesh.safe, s, Painter.Texture.GLOSS, HANDLE_SHEEN[f], HANDLE[f]);
		painter.draw(mesh.bite, b, Painter.Texture.GLOSS, HANDLE_SHEEN[f], HANDLE[f]);
		painter.draw(mesh.hardware, s, Painter.Texture.GLOSS, 0xFFFFFF, 0.5f);
		painter.draw(mesh.hardware, b, Painter.Texture.GLOSS, 0xFFFFFF, 0.5f);
		if (glow > 0.02f) {
			// 날 끝을 따라 번지는 빛
			painter.draw(mesh.edge, m, Painter.Texture.GLOSS, EDGE[f], 1.6f * glow);
			painter.draw(mesh.blade, m, Painter.Texture.GLOSS, EDGE[f], 0.45f * glow * glow);
		}
		if (f == HOLO) {
			painter.draw(mesh.blade, m, Painter.Texture.HOLO, 0xFFFFFF, 0.55f + 0.3f * glow);
			painter.draw(mesh.safe, s, Painter.Texture.HOLO, 0xFFFFFF, 0.16f);
			painter.draw(mesh.bite, b, Painter.Texture.HOLO, 0xFFFFFF, 0.16f);
		}
	}
}
