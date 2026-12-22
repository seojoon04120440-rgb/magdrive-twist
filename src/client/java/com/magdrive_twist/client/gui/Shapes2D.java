package com.magdrive_twist.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** 화면용 벡터 도형. 가장자리를 0.6픽셀 흐려서 계단이 덜 보인다. 각도는 도 단위, 0 = 위, + = 시계 방향. */
public final class Shapes2D {
	private static final float SOFT = 0.6f;

	private Shapes2D() {
	}

	/** 도형들을 그리기 전후에 부른다. */
	public static void begin(DrawContext context) {
		context.draw();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorProgram);
	}

	public static void end() {
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
	}

	/** 각도와 반지름에 따라 색을 정하는 함수. */
	public interface Shade {
		int at(float degrees, boolean outer);
	}

	public static void arc(DrawContext context, float cx, float cy, float inner, float outer, float from, float to, int argb) {
		arc(context, cx, cy, inner, outer, from, to, (d, o) -> argb);
	}

	public static void arc(DrawContext context, float cx, float cy, float inner, float outer, float from, float to, Shade shade) {
		Matrix4f m = context.getMatrices().peek().getPositionMatrix();
		int steps = Math.max(2, Math.round(Math.abs(to - from) / 4f));
		float[] radius = {inner - SOFT, inner, outer, outer + SOFT};
		for (int band = 0; band < 3; band++) {
			if (band == 0 && inner <= 0.01f) {
				continue;
			}
			BufferBuilder buffer = Tessellator.getInstance().getBuffer();
			buffer.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
			for (int i = 0; i <= steps; i++) {
				float d = MathHelper.lerp(i / (float) steps, from, to);
				int a = shade.at(d, band == 2), b = shade.at(d, band >= 1);
				point(buffer, m, cx, cy, Math.max(0, radius[band]), d, band == 0 ? clear(a) : a);
				point(buffer, m, cx, cy, radius[band + 1], d, band == 2 ? clear(b) : b);
			}
			BufferRenderer.drawWithGlobalProgram(buffer.end());
		}
	}

	/** 사다리꼴 이가 달린 톱니 고리. */
	public static void gear(DrawContext context, float cx, float cy, float inner, float root, float tip, int teeth, float rotation, Shade shade) {
		arc(context, cx, cy, inner, root, 0, 360, (d, o) -> shade.at(d, o));
		Matrix4f m = context.getMatrices().peek().getPositionMatrix();
		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
		float pitch = 360f / teeth;
		for (int i = 0; i < teeth; i++) {
			float d = rotation + i * pitch, wide = pitch * 0.30f, thin = pitch * 0.17f;
			int low = shade.at(d, false), high = shade.at(d, true);
			point(buffer, m, cx, cy, root - 0.3f, d - wide, low);
			point(buffer, m, cx, cy, tip, d - thin, high);
			point(buffer, m, cx, cy, tip, d + thin, high);
			point(buffer, m, cx, cy, root - 0.3f, d + wide, low);
			// 이 옆면의 흐린 테두리
			point(buffer, m, cx, cy, tip, d + thin, high);
			point(buffer, m, cx, cy, tip, d + thin + 0.35f, clear(high));
			point(buffer, m, cx, cy, root - 0.3f, d + wide + 0.35f, clear(low));
			point(buffer, m, cx, cy, root - 0.3f, d + wide, low);
		}
		BufferRenderer.drawWithGlobalProgram(buffer.end());
	}

	/** 둥근 사각형. 위아래 색이 다를 수 있다. */
	public static void panel(DrawContext context, float x, float y, float w, float h, float r, int top, int bottom) {
		Matrix4f m = context.getMatrices().peek().getPositionMatrix();
		int n = 7;
		float[] px = new float[n * 4], py = new float[n * 4], dx = new float[n * 4], dy = new float[n * 4];
		for (int c = 0; c < 4; c++) {
			float ox = c == 0 || c == 3 ? x + w - r : x + r, oy = c < 2 ? y + r : y + h - r;
			for (int i = 0; i < n; i++) {
				// 오른쪽 위에서 시작해 반시계로 돈다
				double t = Math.toRadians(-90f * c - 90f * i / (n - 1));
				int k = c * n + i;
				dx[k] = (float) Math.cos(t);
				dy[k] = (float) Math.sin(t);
				px[k] = ox + dx[k] * r;
				py[k] = oy + dy[k] * r;
			}
		}
		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
		int middle = blend(top, bottom, 0.5f);
		for (int i = 0; i < n * 4; i++) {
			int j = (i + 1) % (n * 4);
			int a = blend(top, bottom, (py[i] - y) / h), b = blend(top, bottom, (py[j] - y) / h);
			buffer.vertex(m, x + w / 2, y + h / 2, 0).color(middle).next();
			buffer.vertex(m, px[i], py[i], 0).color(a).next();
			buffer.vertex(m, px[j], py[j], 0).color(b).next();
			buffer.vertex(m, px[i], py[i], 0).color(a).next();
			buffer.vertex(m, px[i] + dx[i] * SOFT, py[i] + dy[i] * SOFT, 0).color(clear(a)).next();
			buffer.vertex(m, px[j] + dx[j] * SOFT, py[j] + dy[j] * SOFT, 0).color(clear(b)).next();
			buffer.vertex(m, px[i], py[i], 0).color(a).next();
			buffer.vertex(m, px[j] + dx[j] * SOFT, py[j] + dy[j] * SOFT, 0).color(clear(b)).next();
			buffer.vertex(m, px[j], py[j], 0).color(b).next();
		}
		BufferRenderer.drawWithGlobalProgram(buffer.end());
	}

	public static void triangle(DrawContext context, float ax, float ay, float bx, float by, float cx, float cy, int argb) {
		Matrix4f m = context.getMatrices().peek().getPositionMatrix();
		BufferBuilder buffer = Tessellator.getInstance().getBuffer();
		buffer.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
		buffer.vertex(m, ax, ay, 0).color(argb).next();
		buffer.vertex(m, bx, by, 0).color(argb).next();
		buffer.vertex(m, cx, cy, 0).color(argb).next();
		BufferRenderer.drawWithGlobalProgram(buffer.end());
	}

	private static void point(BufferBuilder buffer, Matrix4f m, float cx, float cy, float r, float degrees, int argb) {
		float a = degrees * MathHelper.RADIANS_PER_DEGREE;
		buffer.vertex(m, cx + MathHelper.sin(a) * r, cy - MathHelper.cos(a) * r, 0).color(argb).next();
	}

	public static int clear(int argb) {
		return argb & 0xFFFFFF;
	}

	public static int alpha(int rgb, float alpha) {
		return MathHelper.clamp(Math.round(alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
	}

	public static int blend(int a, int b, float f) {
		f = MathHelper.clamp(f, 0f, 1f);
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			out |= Math.round(MathHelper.lerp(f, a >> shift & 255, b >> shift & 255)) << shift;
		}
		return out;
	}

	/** 색을 k 배 밝게 (알파는 그대로). */
	public static int light(int argb, float k) {
		int r = MathHelper.clamp(Math.round((argb >> 16 & 255) * k), 0, 255), g = MathHelper.clamp(Math.round((argb >> 8 & 255) * k), 0, 255), b = MathHelper.clamp(Math.round((argb & 255) * k), 0, 255);
		return argb & 0xFF000000 | r << 16 | g << 8 | b;
	}
}
