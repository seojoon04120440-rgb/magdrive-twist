package com.trick_casino.client.render;

import com.magdrive_twist.client.render.Mesh;
import com.trick_casino.CasinoMod;
import com.trick_casino.block.DecorBlock;
import com.trick_casino.registry.CasinoBlocks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.Baker;
import net.minecraft.client.render.model.ModelBakeSettings;
import net.minecraft.client.render.model.UnbakedModel;
import net.minecraft.client.render.model.json.ModelOverrideList;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Decor 가 빚은 모양을 청크에 굽는다. 매 프레임 그리지 않으므로 수백 개를 놓아도 가볍다.
 * 빛과 금속의 반사는 꼭짓점 색에 미리 칠해 두어, 다른 렌더러(소듐 등)에서도 같은 모습이다.
 */
public final class DecorModel implements UnbakedModel {
	private static final SpriteIdentifier SHEET = sprite("entity/casino");
	private static final SpriteIdentifier[] LAMPS = {sprite("block/lamp_0"), sprite("block/lamp_1"), sprite("block/lamp_2"), sprite("block/lamp_3")};
	private static final Map<String, Shape> SHAPES = new HashMap<>();
	private static final Vector3f KEY = new Vector3f(-0.35f, 0.86f, -0.38f).normalize(), FILL = new Vector3f(0.55f, 0.40f, 0.73f).normalize(), SPARK = new Vector3f(-0.45f, 0.62f, -0.64f).normalize(), SPARK2 = new Vector3f(0.62f, 0.30f, 0.72f).normalize();

	private final String name;
	private final float angle;
	private final boolean lit;

	/** 빚은 모양과 그 크기, 가운데. 아이템을 칸에 맞출 때 쓴다. */
	public record Shape(Sculpt sculpt, float size, Vector3f center) {
	}

	private DecorModel(String name, Direction facing, boolean lit) {
		this.name = name;
		this.angle = angle(facing);
		this.lit = lit;
	}

	private static SpriteIdentifier sprite(String path) {
		return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, CasinoMod.id(path));
	}

	/** 북쪽을 보는 모양을 이 방향으로 돌리는 각도 (도). */
	public static float angle(Direction facing) {
		return switch (facing) {
			case EAST -> -90;
			case SOUTH -> 180;
			case WEST -> 90;
			default -> 0;
		};
	}

	public static synchronized Shape shape(String name) {
		return SHAPES.computeIfAbsent(name, key -> {
			Sculpt sculpt = Decor.build(key);
			Vector3f min = new Vector3f(99), max = new Vector3f(-99);
			for (int i = 0; i < sculpt.base.vertices; i++) {
				Vector3f p = new Vector3f(sculpt.base.data[i * Mesh.STRIDE], sculpt.base.data[i * Mesh.STRIDE + 1], sculpt.base.data[i * Mesh.STRIDE + 2]);
				min.min(p);
				max.max(p);
			}
			return new Shape(sculpt, Math.max(0.8f, new Vector3f(max).sub(min).length() * 0.72f), new Vector3f(min).add(max).mul(0.5f));
		});
	}

	public static void register() {
		ModelLoadingPlugin.register(plugin -> CasinoBlocks.DECOR.forEach((name, block) -> {
			if (block instanceof DecorBlock) {
				plugin.registerBlockStateResolver(block, context -> {
					for (BlockState state : block.getStateManager().getStates()) {
						context.setModel(state, new DecorModel(name, state.get(DecorBlock.FACING), state.getLuminance() >= 13));
					}
				});
			}
		}));
	}

	@Override
	public Collection<Identifier> getModelDependencies() {
		return List.of();
	}

	@Override
	public void setParents(Function<Identifier, UnbakedModel> models) {
	}

	@Override
	public BakedModel bake(Baker baker, Function<SpriteIdentifier, Sprite> textures, ModelBakeSettings settings, Identifier id) {
		Sculpt sculpt = shape(name).sculpt;
		Sprite sheet = textures.apply(SHEET);
		Sprite[] lamps = {textures.apply(LAMPS[0]), textures.apply(LAMPS[1]), textures.apply(LAMPS[2]), textures.apply(LAMPS[3])};
		List<BakedQuad> quads = new ArrayList<>(sculpt.base.quads() + sculpt.glow.quads());
		Matrix4f turn = new Matrix4f().translate(0.5f, 0, 0.5f).rotateY((float) Math.toRadians(angle));
		bake(sculpt.base, turn, sheet, lamps, quads, lit);
		bake(sculpt.glow, turn, sheet, lamps, quads, true);
		return new Baked(quads, sheet);
	}

	private static void bake(Mesh mesh, Matrix4f turn, Sprite sheet, Sprite[] lamps, List<BakedQuad> out, boolean bright) {
		float[] d = mesh.data;
		for (int q = 0; q < mesh.quads(); q++) {
			int[] data = new int[32];
			Vector3f sum = new Vector3f();
			Sprite sprite = sheet;
			for (int k = 0; k < 4; k++) {
				int at = (q * 4 + k) * Mesh.STRIDE, o = k * 8;
				Vector3f p = turn.transformPosition(new Vector3f(d[at], d[at + 1], d[at + 2])), n = turn.transformDirection(new Vector3f(d[at + 3], d[at + 4], d[at + 5])).normalize();
				sum.add(n);
				float u = d[at + 6], v = d[at + 7];
				int lamp = (int) (v / 16f) - 1;
				boolean bulb = lamp >= 0;
				if (bulb) {
					sprite = lamps[lamp];
					u = 0.5f;
					v = 0.5f;
				}
				int cell = bulb ? Sculpt.BULB : (int) (v * Sculpt.ROWS) * 8 + (int) (u * 8f);
				int color = bright || bulb ? 0xFFFFFFFF : shade(n, cell, d[at + 8]);
				data[o] = Float.floatToRawIntBits(p.x);
				data[o + 1] = Float.floatToRawIntBits(p.y);
				data[o + 2] = Float.floatToRawIntBits(p.z);
				data[o + 3] = color;
				data[o + 4] = Float.floatToRawIntBits(sprite.getFrameU(u * 16f));
				data[o + 5] = Float.floatToRawIntBits(sprite.getFrameV(v * 16f));
				data[o + 6] = 0;
				data[o + 7] = (int) (n.x * 127) & 255 | ((int) (n.y * 127) & 255) << 8 | ((int) (n.z * 127) & 255) << 16;
			}
			out.add(new BakedQuad(data, -1, Direction.getFacing(sum.x, sum.y, sum.z), sprite, false));
		}
	}

	/** 미리 칠하는 빛. 금속과 광택 있는 재질은 어둡게 깔고 반짝이는 줄을 얹는다. */
	private static int shade(Vector3f n, int cell, float base) {
		float light = 0.52f + 0.40f * Math.max(0, n.dot(KEY)) + 0.18f * Math.max(0, n.dot(FILL));
		float gloss = switch (cell) {
			case Sculpt.GOLD, Sculpt.BRASS, Sculpt.CHROME -> 0.85f;
			case Sculpt.PATENT, Sculpt.LACQUER, Sculpt.DARK, Sculpt.GREEN, Sculpt.AMBER, Sculpt.CLEAR, Sculpt.STEEL -> 0.55f;
			case Sculpt.MARBLE, Sculpt.WOOD, Sculpt.TUFT, Sculpt.LEATHER, Sculpt.VISOR -> 0.22f;
			default -> 0f;
		};
		if (gloss > 0) {
			float spark = (float) (Math.pow(Math.max(0, n.dot(SPARK)), 14) + 0.7 * Math.pow(Math.max(0, n.dot(SPARK2)), 10)), rim = 0.25f * (float) Math.pow(1 - Math.abs(n.y), 3);
			light = light * (1 - 0.34f * gloss) + gloss * (0.55f * spark + 0.4f * rim);
		}
		int v = MathHelper.clamp(Math.round(255 * light * base), 0, 255);
		// 금속은 어두운 곳이 더 붉다
		boolean metal = cell == Sculpt.GOLD || cell == Sculpt.BRASS;
		int g = metal ? MathHelper.clamp(Math.round(v * (0.90f + 0.10f * light)), 0, 255) : v, b = metal ? MathHelper.clamp(Math.round(v * (0.72f + 0.28f * light)), 0, 255) : v;
		return 0xFF000000 | b << 16 | g << 8 | v;
	}

	private record Baked(List<BakedQuad> quads, Sprite particle) implements BakedModel {
		@Override
		public List<BakedQuad> getQuads(BlockState state, Direction face, Random random) {
			return face == null ? quads : List.of();
		}

		@Override
		public boolean useAmbientOcclusion() {
			return false;
		}

		@Override
		public boolean hasDepth() {
			return true;
		}

		@Override
		public boolean isSideLit() {
			return true;
		}

		@Override
		public boolean isBuiltin() {
			return false;
		}

		@Override
		public Sprite getParticleSprite() {
			return particle;
		}

		@Override
		public ModelTransformation getTransformation() {
			return ModelTransformation.NONE;
		}

		@Override
		public ModelOverrideList getOverrides() {
			return ModelOverrideList.EMPTY;
		}
	}
}
