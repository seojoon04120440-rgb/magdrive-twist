package com.magdrive_twist.client.render;

import com.cardistry_deck.CardistryDeckMod;
import com.flipping_balisong.BalisongMod;
import com.magdrive_twist.MagDriveTwistMod;
import com.trick_chip.TrickChipMod;
import com.trick_pen.TrickPenMod;
import com.trick_yoyo.TrickYoyoMod;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/** 메시를 게임 버퍼로 보낸다. 정점이 많아서 행렬 곱을 직접 풀어 쓴다. */
public final class GamePainter implements Painter {
	public static final Identifier CUBE = MagDriveTwistMod.id("textures/entity/cube.png"), GLOSS = MagDriveTwistMod.id("textures/entity/gloss.png");
	private static final Identifier CARD_FACE = card("cards_face"), CARD_BACK = card("cards_back"), CARD_FACE_FAR = card("cards_face_far"), CARD_BACK_FAR = card("cards_back_far");
	public static final Identifier CHIP = TrickChipMod.id("textures/entity/chips.png");
	private static final Identifier CHIP_FAR = TrickChipMod.id("textures/entity/chips_far.png"), HOLO = TrickChipMod.id("textures/entity/holo.png");
	public static final Identifier YOYO = TrickYoyoMod.id("textures/entity/yoyo.png");
	private static final Identifier YOYO_FAR = TrickYoyoMod.id("textures/entity/yoyo_far.png");
	private static final Identifier BALISONG = BalisongMod.id("textures/entity/balisong.png"), BALISONG_FAR = BalisongMod.id("textures/entity/balisong_far.png");
	private static final Identifier PEN = TrickPenMod.id("textures/entity/pen.png"), PEN_FAR = TrickPenMod.id("textures/entity/pen_far.png");
	private final VertexConsumerProvider consumers;
	private final int light, overlay;
	private final Identifier skin;
	private final float shine;
	/** 화면 좌표는 y 가 아래로 자란다. 바닐라처럼 조명 계산에서는 뒤집지 않은 법선을 쓴다. */
	private final float normalY;

	public GamePainter(VertexConsumerProvider consumers, int light, int overlay, Identifier skin) {
		this(consumers, light, overlay, skin, false);
	}

	public GamePainter(VertexConsumerProvider consumers, int light, int overlay, Identifier skin, boolean gui) {
		this.normalY = gui ? -1f : 1f;
		this.consumers = consumers;
		this.light = light;
		this.overlay = overlay;
		this.skin = skin;
		// 어두운 곳에서는 반사광도 약해진다
		float level = Math.max(LightmapTextureManager.getBlockLightCoordinates(light), LightmapTextureManager.getSkyLightCoordinates(light)) / 15f;
		this.shine = 0.12f + 0.88f * level * level;
	}

	private static Identifier card(String name) {
		return CardistryDeckMod.id("textures/entity/" + name + ".png");
	}

	/** 카드는 앞뒤가 같은 자리에 겹쳐 있으므로 뒷면을 그리지 않는 층을 써야 서로 싸우지 않는다. */
	private RenderLayer layer(Texture texture) {
		return switch (texture) {
			case GLOSS -> RenderLayer.getEyes(GLOSS);
			case SKIN -> RenderLayer.getEntityCutoutNoCull(skin);
			case CUBE -> RenderLayer.getEntityCutoutNoCull(CUBE);
			case CARD_FACE -> RenderLayer.getEntityCutout(CARD_FACE);
			case CARD_BACK -> RenderLayer.getEntityCutout(CARD_BACK);
			case CARD_FACE_FAR -> RenderLayer.getEntityCutout(CARD_FACE_FAR);
			case CARD_BACK_FAR -> RenderLayer.getEntityCutout(CARD_BACK_FAR);
			case CHIP -> RenderLayer.getEntityCutout(CHIP);
			case CHIP_FAR -> RenderLayer.getEntityCutout(CHIP_FAR);
			case YOYO -> RenderLayer.getEntityCutout(YOYO);
			case YOYO_FAR -> RenderLayer.getEntityCutout(YOYO_FAR);
			case BALISONG -> RenderLayer.getEntityCutout(BALISONG);
			case BALISONG_FAR -> RenderLayer.getEntityCutout(BALISONG_FAR);
			case PEN -> RenderLayer.getEntityCutout(PEN);
			case PEN_FAR -> RenderLayer.getEntityCutout(PEN_FAR);
			case HOLO -> RenderLayer.getEyes(HOLO);
		};
	}

	@Override
	public void draw(Mesh mesh, Matrix4f m, Texture texture, int tint, float power) {
		if (mesh.isEmpty()) {
			return;
		}
		boolean holo = texture == Texture.HOLO, gloss = texture == Texture.GLOSS || holo, glow = texture == Texture.CUBE && power > 0f;
		boolean card = !gloss && texture != Texture.CUBE && texture != Texture.SKIN;
		VertexConsumer out = consumers.getBuffer(layer(texture));
		float scale = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
		if (scale < 1.0e-6f) {
			return;
		}
		float inv = 1f / scale;
		float a00 = m.m00(), a01 = m.m01(), a02 = m.m02(), a10 = m.m10(), a11 = m.m11(), a12 = m.m12(), a20 = m.m20(), a21 = m.m21(), a22 = m.m22(), a30 = m.m30(), a31 = m.m31(), a32 = m.m32();
		int at = glow ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
		if (card && power > 0f) {
			// 카드는 색을 지키고 받는 빛만 올린다
			at = LightmapTextureManager.pack(Math.max(LightmapTextureManager.getBlockLightCoordinates(light), Math.min(15, Math.round(power * 20))), LightmapTextureManager.getSkyLightCoordinates(light));
		}
		float strength = gloss ? power * shine : glow ? 0.45f + 0.55f * power : 1f;
		float r = (tint >> 16 & 255) / 255f * strength, g = (tint >> 8 & 255) / 255f * strength, b = (tint & 255) / 255f * strength;
		float[] d = mesh.data;
		for (int i = 0, k = 0; i < mesh.vertices; i++, k += Mesh.STRIDE) {
			float x = d[k], y = d[k + 1], z = d[k + 2], nx = d[k + 3], ny = d[k + 4], nz = d[k + 5];
			float vx = (a00 * nx + a10 * ny + a20 * nz) * inv, vy = (a01 * nx + a11 * ny + a21 * nz) * inv * normalY, vz = (a02 * nx + a12 * ny + a22 * nz) * inv;
			out.vertex(a00 * x + a10 * y + a20 * z + a30, a01 * x + a11 * y + a21 * z + a31, a02 * x + a12 * y + a22 * z + a32,
					gloss ? r : r * d[k + 8], gloss ? g : g * d[k + 9], gloss ? b : b * d[k + 10], 1f,
					holo ? 1.7f * vx + 3.1f * d[k + 6] : gloss ? 0.5f + 0.49f * vx : d[k + 6], holo ? 1.3f * vy + 0.6f * d[k + 7] : gloss ? 0.5f - 0.49f * vy : d[k + 7], overlay, at, vx, vy, vz);
		}
	}
}
