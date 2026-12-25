package com.magdrive_twist.client.render;

import com.cardistry_deck.CardistryDeckMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import com.flipping_balisong.BalisongMod;
import com.magdrive_twist.MagDriveTwistMod;
import com.trick_casino.CasinoMod;
import com.trick_casino.client.render.Sculpt;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.item.Finish;
import com.trick_chip.TrickChipMod;
import com.trick_pen.TrickPenMod;
import com.trick_yoyo.TrickYoyoMod;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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
	private static final Identifier METAL = CasinoMod.id("textures/entity/metal.png");
	public static final Identifier CASINO = CasinoMod.id("textures/entity/casino.png");
	private static final Identifier CASINO_FAR = CasinoMod.id("textures/entity/casino_far.png");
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
		Matrix4f view = RenderSystem.getProjectionMatrix();
		this.wide = view.m00();
		this.tall = view.m11();
		this.flat = view.m33() != 0f;
		// 화면 한 점의 0.8 배까지는 어긋나도 보이지 않는다
		this.dot = 1.6f / (Math.abs(tall) * Math.min(1200, Math.max(480, MinecraftClient.getInstance().getWindow().getFramebufferHeight())));
	}

	/** 화면의 넓이와 높이, 원근이 없는 화면(인벤토리)인지, 거리 1 에서 봐줄 수 있는 어긋남. */
	private final float wide, tall, dot;
	private final boolean flat;

	@Override
	public float slack(Mesh mesh, Matrix4f m) {
		float scale = Mesh.scale(m);
		return scale < 1.0e-6f ? 1f : flat ? dot / scale : Math.max(dot * mesh.distance(m, scale), 0.0008f * mesh.radius); // 큰 것은 멀찍이서 보게 된다
	}

	/** 화면 밖에 있는가. 흔들림과 기울어짐을 생각해 넉넉히 잡는다. */
	private boolean outside(Mesh mesh, Matrix4f m, float scale) {
		if (flat || mesh.radius < 0) {
			return false;
		}
		float x = m.m00() * mesh.cx + m.m10() * mesh.cy + m.m20() * mesh.cz + m.m30(), y = m.m01() * mesh.cx + m.m11() * mesh.cy + m.m21() * mesh.cz + m.m31(), z = m.m02() * mesh.cx + m.m12() * mesh.cy + m.m22() * mesh.cz + m.m32();
		float r = mesh.radius * scale + 0.3f + 0.2f * Math.abs(z);
		return z > r || Math.abs(x) * wide + z > r * (float) Math.sqrt(wide * wide + 1) || Math.abs(y) * tall + z > r * (float) Math.sqrt(tall * tall + 1);
	}

	/** 지금 그리는 무기의 도색, 1인칭 손에 낀 장갑과 밴드의 등급 (-1 = 없음). HeldItemRendererMixin 과 아이템 렌더러가 정한다. */
	private static Finish current = Finish.NONE;
	private static int gloves = -1, band = -1;
	private Finish finish = current;

	/** 1인칭을 그리기 전에 부른다. */
	public static void wear(PlayerEntity player, ItemStack weapon) {
		current = Finish.of(weapon);
		gloves = GearInventory.of(player).look(GearInventory.GLOVES);
		band = GearInventory.of(player).look(GearInventory.BAND);
	}

	public static void bare() {
		current = Finish.NONE;
		gloves = band = -1;
	}

	/** 3인칭에서 손에 든 무기를 그릴 붓. */
	public static GamePainter held(PlayerEntity player, VertexConsumerProvider consumers, int light, int overlay, Identifier skin) {
		GamePainter painter = new GamePainter(consumers, light, overlay, skin);
		painter.finish = Finish.of(player.getMainHandStack());
		return painter;
	}

	/** 진열대에 올린 무기를 그릴 붓. */
	public static GamePainter of(net.minecraft.item.ItemStack stack, VertexConsumerProvider consumers, int light, int overlay) {
		GamePainter painter = new GamePainter(consumers, light, overlay, null);
		painter.finish = Finish.of(stack);
		return painter;
	}

	/** 아이템 렌더러에 도색을 입힌다. */
	public static BuiltinItemRendererRegistry.DynamicItemRenderer finished(BuiltinItemRendererRegistry.DynamicItemRenderer renderer) {
		return (stack, mode, matrices, consumers, light, overlay) -> {
			Finish before = current;
			current = Finish.of(stack);
			renderer.render(stack, mode, matrices, consumers, light, overlay);
			current = before;
		};
	}

	private static Identifier card(String name) {
		return CardistryDeckMod.id("textures/entity/" + name + ".png");
	}

	/** 카드는 앞뒤가 같은 자리에 겹쳐 있으므로 뒷면을 그리지 않는 층을 써야 서로 싸우지 않는다. */
	private static RenderLayer layer(Texture texture, Identifier skin) {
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
			case CASINO -> RenderLayer.getEntityCutout(CASINO);
			case CASINO_FAR -> RenderLayer.getEntityCutout(CASINO_FAR);
			case GLOVE, BAND -> RenderLayer.getEntityCutoutNoCull(CASINO);
			case METAL -> RenderLayer.getEyes(METAL);
			case HOLO -> RenderLayer.getEyes(HOLO);
		};
	}

	@Override
	public void draw(Mesh mesh, Matrix4f m, Texture texture, int tint, float power) {
		if (mesh.isEmpty()) {
			return;
		}
		if (texture == Texture.GLOVE || texture == Texture.BAND) {
			int look = texture == Texture.GLOVE ? gloves : band, rarity = look & 3;
			if (look > 3) {
				tint = com.trick_casino.client.render.GearDrawer.CURSED;
			}
			if (look < 0) {
				return;
			}
			cell = Sculpt.GEAR + rarity;
			put(mesh, m, texture, tint, power);
			cell = -1;
			put(mesh, m, Texture.GLOSS, rarity == 3 ? 0xFFD88A : 0xE4E8F0, rarity == 3 ? 0.30f : 0.14f);
			return;
		}
		if (finish != Finish.NONE && texture != Texture.SKIN && texture != Texture.CASINO && texture != Texture.CASINO_FAR) {
			if (texture == Texture.GLOSS) {
				tint = finish.sheen();
				power = Math.min(1.1f, power * finish.gloss + 0.05f);
			} else {
				tint = multiply(tint, finish.tint());
				if (texture != Texture.HOLO) {
					// 무늬 위로 금속빛 한 겹
					put(mesh, m, texture, tint, power);
					put(mesh, m, Texture.METAL, finish.sheen(), finish.metal);
					return;
				}
			}
		}
		put(mesh, m, texture, tint, power);
	}

	/**
	 * 우리 층마다 버퍼를 따로 준다. 없으면 층이 바뀔 때마다 게임이 그때까지 모은 것을 그려 버려서,
	 * 몹 하나에 그리기 명령이 수십 번씩 나간다. 넣은 순서대로 그려지므로 겉면이 먼저, 반짝임과 빛이 나중이다.
	 */
	public static void batch(java.util.Map<RenderLayer, net.minecraft.client.render.BufferBuilder> buffers) {
		for (Texture texture : new Texture[] {Texture.CUBE, Texture.CARD_FACE, Texture.CARD_BACK, Texture.CARD_FACE_FAR, Texture.CARD_BACK_FAR, Texture.CHIP, Texture.CHIP_FAR, Texture.YOYO, Texture.YOYO_FAR, Texture.BALISONG, Texture.BALISONG_FAR, Texture.PEN, Texture.PEN_FAR, Texture.CASINO, Texture.CASINO_FAR, Texture.GLOVE, Texture.METAL, Texture.GLOSS, Texture.HOLO}) {
			buffers.computeIfAbsent(layer(texture, CUBE), layer -> new net.minecraft.client.render.BufferBuilder(32768));
		}
		for (RenderLayer glow : new RenderLayer[] {com.magdrive_twist.client.fx.FxLayers.COLOR, com.magdrive_twist.client.fx.FxLayers.GLOW}) {
			buffers.computeIfAbsent(glow, layer -> new net.minecraft.client.render.BufferBuilder(32768));
		}
	}

	private static int multiply(int a, int b) {
		return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
	}

	/** 장갑 무늬 칸. -1 이면 좌표를 그대로 쓴다. */
	private int cell = -1;

	private void put(Mesh mesh, Matrix4f m, Texture texture, int tint, float power) {
		boolean holo = texture == Texture.HOLO, gloss = texture == Texture.GLOSS || texture == Texture.METAL || holo, glow = texture == Texture.CUBE && power > 0f;
		boolean card = !gloss && texture != Texture.CUBE && texture != Texture.SKIN;
		float scale = Mesh.scale(m);
		if (scale < 1.0e-6f || outside(mesh, m, scale)) {
			return;
		}
		if (mesh.next != null) {
			mesh = mesh.pick(slack(mesh, m));
			if (mesh.isEmpty()) {
				return;
			}
		}
		VertexConsumer out = consumers.getBuffer(layer(texture, skin));
		float inv = 1f / scale;
		float a00 = m.m00(), a01 = m.m01(), a02 = m.m02(), a10 = m.m10(), a11 = m.m11(), a12 = m.m12(), a20 = m.m20(), a21 = m.m21(), a22 = m.m22(), a30 = m.m30(), a31 = m.m31(), a32 = m.m32();
		int at = glow ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
		if (card && power > 0f) {
			// 카드는 색을 지키고 받는 빛만 올린다
			at = LightmapTextureManager.pack(Math.max(LightmapTextureManager.getBlockLightCoordinates(light), Math.min(15, Math.round(power * 20))), LightmapTextureManager.getSkyLightCoordinates(light));
		}
		float strength = gloss ? power * shine : glow ? 0.45f + 0.55f * power : 1f;
		// 1 을 넘는 색은 바이트로 바뀌며 0 으로 돌아가 엉뚱한 색이 된다
		float r = Math.min(1f, (tint >> 16 & 255) / 255f * strength), g = Math.min(1f, (tint >> 8 & 255) / 255f * strength), b = Math.min(1f, (tint & 255) / 255f * strength);
		float[] d = mesh.data;
		for (int i = 0, k = 0; i < mesh.vertices; i++, k += Mesh.STRIDE) {
			float x = d[k], y = d[k + 1], z = d[k + 2], nx = d[k + 3], ny = d[k + 4], nz = d[k + 5];
			float vx = (a00 * nx + a10 * ny + a20 * nz) * inv, vy = (a01 * nx + a11 * ny + a21 * nz) * inv * normalY, vz = (a02 * nx + a12 * ny + a22 * nz) * inv;
			out.vertex(a00 * x + a10 * y + a20 * z + a30, a01 * x + a11 * y + a21 * z + a31, a02 * x + a12 * y + a22 * z + a32,
					gloss ? r : r * d[k + 8], gloss ? g : g * d[k + 9], gloss ? b : b * d[k + 10], 1f,
					holo ? 1.7f * vx + 3.1f * d[k + 6] : gloss ? 0.5f + 0.49f * vx : cell >= 0 ? (cell % 8 + d[k + 6]) / 8f : d[k + 6], holo ? 1.3f * vy + 0.6f * d[k + 7] : gloss ? 0.5f - 0.49f * vy : cell >= 0 ? (cell / 8 + d[k + 7]) / Sculpt.ROWS : d[k + 7], overlay, at, vx, vy, vz);
		}
	}
}
