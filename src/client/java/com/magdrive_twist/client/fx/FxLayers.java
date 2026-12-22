package com.magdrive_twist.client.fx;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;

/** 빛 효과 전용 층: 더하기 합성, 양면, 깊이는 읽기만 한다. 겹친 빛끼리 서로를 가리지 않는다. */
public final class FxLayers extends RenderLayer {
	public static final RenderLayer GLOW = RenderLayer.of("magdrive_twist_glow", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 262144, false, false,
			MultiPhaseParameters.builder().program(LIGHTNING_PROGRAM).transparency(LIGHTNING_TRANSPARENCY).cull(DISABLE_CULLING).writeMaskState(COLOR_MASK).build(false));

	/** 밝은 하늘 앞에서도 색이 살아 있게 하는 반투명 밑칠. */
	public static final RenderLayer COLOR = RenderLayer.of("magdrive_twist_color", VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS, 262144, false, false,
			MultiPhaseParameters.builder().program(LIGHTNING_PROGRAM).transparency(TRANSLUCENT_TRANSPARENCY).cull(DISABLE_CULLING).writeMaskState(COLOR_MASK).build(false));

	private FxLayers(String name, VertexFormat format, VertexFormat.DrawMode mode, int size, boolean crumbling, boolean translucent, Runnable begin, Runnable end) {
		super(name, format, mode, size, crumbling, translucent, begin, end);
	}
}
