package com.magdrive_twist.client.render;

import com.magdrive_twist.cube.CubeState;
import com.magdrive_twist.cube.SolveScript;
import org.joml.Matrix4f;

/** 큐브 상태대로 조각 26개를 놓고 그린다. */
public final class CubeDrawer {
	private CubeDrawer() {
	}

	/** 한 수의 진행도(0~1)를 실제 각도 비율로 바꾼다. 천천히 떼고 → 빠르게 지나 → 자석에 살짝 지나쳤다 붙는다. */
	public static float snap(float t) {
		if (t <= 0f || t >= 1f) {
			return t <= 0f ? 0f : 1f;
		}
		if (t < 0.78f) {
			float k = t / 0.78f;
			return 1.045f * k * k * (3f - 2f * k);
		}
		float k = (t - 0.78f) / 0.22f;
		return 1f + 0.045f * (float) Math.cos(k * Math.PI / 2) * (1f - k * 1.35f);
	}

	/** @param base 단위 1 = 조각 한 칸, 원점 = 큐브 중심인 좌표계 */
	public static void draw(Painter painter, Matrix4f base, CubeLook look) {
		CubeMesh mesh = look.highDetail ? CubeMesh.HIGH : CubeMesh.LOW;
		look.resolve();
		CubeState state = SolveScript.state((int) Math.floor(Math.max(0f, Math.min(SolveScript.LENGTH, look.progress)) + 1.0e-4f));
		int axis = look.axis, layer = look.layer;
		float degrees = look.degrees;
		boolean open = look.explode > 0.004f || Math.abs(degrees) > 0.5f;
		Matrix4f turn = new Matrix4f(base).rotate((float) Math.toRadians(degrees), axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0);
		// 같은 텍스처끼리 모아 그린다. 층을 번갈아 쓰면 게임이 버퍼를 매번 비워 느려진다
		Matrix4f[] at = new Matrix4f[CubeState.PIECES];
		for (int i = 0; i < CubeState.PIECES; i++) {
			int[] r = state.rotation(i), pos = state.position(i);
			at[i] = new Matrix4f(pos[axis] == layer && degrees != 0f ? turn : base);
			if (look.explode != 0f) {
				at[i].translate(pos[0] * look.explode, pos[1] * look.explode, pos[2] * look.explode);
			}
			// JOML 은 열 우선이라 행렬을 뒤집어 넣는다
			at[i].mul(new Matrix4f(r[0], r[3], r[6], 0, r[1], r[4], r[7], 0, r[2], r[5], r[8], 0, 0, 0, 0, 1));
			painter.draw(mesh.shell[i], at[i], Painter.Texture.CUBE, 0xFFFFFF, 0f);
			if (open) {
				painter.draw(mesh.inner[i], at[i], Painter.Texture.CUBE, 0xFFFFFF, 0f);
				painter.draw(mesh.glow[i], at[i], Painter.Texture.CUBE, 0xFFFFFF, 0.35f + 0.65f * look.glow);
			}
		}
		if (open) {
			painter.draw(mesh.core, base, Painter.Texture.CUBE, 0xFFFFFF, 0f);
			painter.draw(mesh.coreGlow, base, Painter.Texture.CUBE, 0xFFFFFF, 0.35f + 0.65f * look.glow);
		}
		if (look.gloss > 0.01f) {
			for (int i = 0; i < CubeState.PIECES; i++) {
				painter.draw(mesh.shell[i], at[i], Painter.Texture.GLOSS, 0xFFFFFF, look.gloss);
			}
			if (open) {
				painter.draw(mesh.core, base, Painter.Texture.GLOSS, 0xFFFFFF, look.gloss * 0.8f);
			}
		}
	}
}
