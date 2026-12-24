package com.flipping_balisong.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 칼날에 감긴 카드 파편. 칼등에서 날까지 나선으로 돌며 감긴다. */
public final class BladeCards {
	private static final CardMesh MESH = new CardMesh();
	private static final int COUNT = 9;

	private BladeCards() {
	}

	/** @param knife 칼날 좌표계(인치). amount 0~1 = 감긴 정도 */
	public static void draw(Painter painter, Matrix4f knife, float amount, float time, boolean far) {
		if (amount < 0.02f) {
			return;
		}
		MESH.reset();
		for (int i = 0; i < COUNT; i++) {
			float t = (i + 0.5f) / COUNT, turn = i * 2.4f + time * 0.42f, out = 0.52f + 0.10f * (float) Math.sin(time * 0.3f + i) + (1f - amount) * 1.6f;
			Matrix4f m = new Matrix4f().translate(-0.03f, 1.0f + 3.9f * t, 0).rotateY(turn).translate(out, 0, 0).rotateY(1.35f).rotateZ(0.5f + 0.25f * (float) Math.sin(i * 1.7f)).rotateX(0.3f).scale(0.27f * amount);
			MESH.card(m, i * 11 + 3, 0, 0.5f, false, 1f);
		}
		DeckDrawer.flush(painter, knife, MESH, 0, far, 0.35f);
	}
}
