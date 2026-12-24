package com.trick_casino.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.cardistry_deck.item.DeckData;
import com.flipping_balisong.item.BalisongData;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.kit.DecoyEntity;
import com.trick_casino.kit.DummyEntity;
import com.trick_casino.kit.MarkCardEntity;
import com.trick_casino.kit.StandBlock;
import com.trick_chip.item.ChipData;
import com.trick_pen.item.PenData;
import com.trick_yoyo.item.YoyoData;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 트릭 도구의 렌더러들: 표식 카드, 가짜 나, 연습용 더미, 무기 진열대. */
public final class KitRenderers {
	private static final CardMesh CARDS = new CardMesh();

	private KitRenderers() {
	}

	/** 날아갈 때는 도는 칼날, 꽂히면 비스듬히 서서 빛을 머금는다. */
	public static final class Marked extends EntityRenderer<MarkCardEntity> {
		public Marked(EntityRendererFactory.Context context) {
			super(context);
		}

		@Override
		public void render(MarkCardEntity card, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			float t = card.age + delta, beat = .5f + .5f * (float) Math.sin(t * .16f);
			Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).rotateY((float) Math.toRadians(180 - card.getYaw())), at = new Matrix4f(m);
			if (card.stuck()) {
				at.rotateY(t * .05f).rotateZ(.22f).translate(0, .03f * beat, 0).scale(.24f);
			} else {
				at.rotateX((float) Math.PI / 2 + (float) Math.toRadians(card.getPitch())).rotateZ(t * 1.6f).scale(.24f);
			}
			CARDS.reset();
			CARDS.card(new Matrix4f(), 0, card.skin(), 0, true, 1f);
			DeckDrawer.flush(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), at, CARDS, card.skin(), false, .7f + .3f * beat);
			if (card.stuck()) {
				// 멀리서도 보이는 가는 빛줄기
				for (int pass = 0; pass < 2; pass++) {
					Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), new Matrix4f(matrices.peek().getPositionMatrix()), pass == 0);
					for (int k = 0; k < 4; k++) {
						float a = k * (float) Math.PI / 2 + t * .05f, r = .20f + .05f * beat;
						Vector3f p = new Vector3f((float) Math.cos(a) * r, -.25f, (float) Math.sin(a) * r), q = new Vector3f((float) Math.cos(a + .8f) * r * .5f, .85f + .15f * beat, (float) Math.sin(a + .8f) * r * .5f);
						Vector3f side = new Vector3f((float) -Math.sin(a), 0, (float) Math.cos(a)).mul(.035f);
						g.quad(new Vector3f(p).sub(side), new Vector3f(p).add(side), q, q, 0xB070FF, .8f, .8f, 0, 0);
					}
				}
			}
		}

		@Override
		public Identifier getTexture(MarkCardEntity entity) {
			return GamePainter.CASINO;
		}
	}

	/** 주인의 얼굴을 한 가짜. */
	public static final class Decoy extends LivingEntityRenderer<DecoyEntity, PlayerEntityModel<DecoyEntity>> {
		private final PlayerEntityModel<DecoyEntity> wide, slim;

		public Decoy(EntityRendererFactory.Context context) {
			super(context, new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER), false), .5f);
			wide = model;
			slim = new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER_SLIM), true);
			addFeature(new HeldItemFeatureRenderer<>(this, context.getHeldItemRenderer()));
		}

		private static PlayerListEntry entry(DecoyEntity decoy) {
			MinecraftClient client = MinecraftClient.getInstance();
			return decoy.owner() == null || client.getNetworkHandler() == null ? null : client.getNetworkHandler().getPlayerListEntry(decoy.owner());
		}

		@Override
		public void render(DecoyEntity decoy, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			if (dispatcher.camera.getPos().squaredDistanceTo(decoy.getEyePos()) < 1.1) {
				return; // 막 생겨난 순간에는 내 눈과 겹친다
			}
			PlayerListEntry entry = entry(decoy);
			model = entry != null && "slim".equals(entry.getModel()) ? slim : wide;
			model.rightArmPose = net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose.ITEM;
			super.render(decoy, yaw, delta, matrices, consumers, light);
		}

		@Override
		protected void scale(DecoyEntity decoy, MatrixStack matrices, float delta) {
			matrices.scale(.9375f, .9375f, .9375f);
		}

		@Override
		protected boolean hasLabel(DecoyEntity decoy) {
			return false;
		}

		@Override
		public Identifier getTexture(DecoyEntity decoy) {
			PlayerListEntry entry = entry(decoy);
			UUID owner = decoy.owner();
			return entry != null ? entry.getSkinTexture() : owner != null ? DefaultSkinHelper.getTexture(owner) : DefaultSkinHelper.getTexture();
		}
	}

	public static final class Dummy extends EntityRenderer<DummyEntity> {
		public Dummy(EntityRendererFactory.Context context) {
			super(context);
			shadowRadius = .45f;
		}

		@Override
		public void render(DummyEntity dummy, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			float tx = MathHelper.lerp(delta, dummy.lastTilt[0], dummy.tilt[0]), tz = MathHelper.lerp(delta, dummy.lastTilt[1], dummy.tilt[1]);
			boolean fine = dummy.squaredDistanceTo(dispatcher.camera.getPos()) < 144;
			// 맞은 방향은 앞 = z+ 기준, 모델은 앞 = z-
			DummyDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), new Matrix4f(matrices.peek().getPositionMatrix()).rotateY((float) Math.toRadians(180 - dummy.bodyYaw)), -tx, -tz, MathHelper.lerp(delta, dummy.lastSpin, dummy.spin), MathHelper.lerp(delta, dummy.lastFlash, dummy.flash), dummy.number(), dummy.combo(), dummy.summing(), fine);
			super.render(dummy, yaw, delta, matrices, consumers, light);
		}

		@Override
		public Identifier getTexture(DummyEntity entity) {
			return GamePainter.CASINO;
		}
	}

	private static int skin(Weapon weapon, ItemStack stack) {
		return switch (weapon) {
			case CARD -> DeckData.read(stack).backDesign;
			case CHIP -> ChipData.skin(stack);
			case YOYO -> YoyoData.read(stack).finish;
			case BALISONG -> BalisongData.read(stack).finish;
			case PEN -> PenData.read(stack).modWeight;
			default -> 0;
		};
	}

	/** 진열대에 올린 것. 받침은 청크에 구워져 있다. */
	public static final class Stand implements BlockEntityRenderer<StandBlock.Stand> {
		@Override
		public void render(StandBlock.Stand stand, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
			if (stand.stack.isEmpty() || stand.getWorld() == null) {
				return;
			}
			// 자리마다 박자가 달라서 나란히 두어도 따로 논다
			float t = (stand.getWorld().getTime() % 720000L) + delta + (stand.getPos().hashCode() & 255);
			int bright = LightmapTextureManager.pack(Math.max(12, LightmapTextureManager.getBlockLightCoordinates(light)), LightmapTextureManager.getSkyLightCoordinates(light));
			Weapon weapon = Weapon.of(stand.stack);
			if (weapon == Weapon.NONE) {
				matrices.push();
				matrices.translate(.5f, 1.45f + .04f * Math.sin(t * .06f), .5f);
				matrices.multiply(RotationAxis.POSITIVE_Y.rotation(t * .035f));
				matrices.scale(.85f, .85f, .85f);
				MinecraftClient.getInstance().getItemRenderer().renderItem(stand.stack, ModelTransformationMode.FIXED, bright, overlay, matrices, consumers, stand.getWorld(), 0);
				matrices.pop();
				return;
			}
			boolean fine = stand.getPos().getSquaredDistance(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 100;
			Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(.5f, 0, .5f).rotateY((float) Math.toRadians(DecorModel.angle(stand.getCachedState().get(StandBlock.FACING))));
			StandDrawer.draw(GamePainter.of(stand.stack, consumers, bright, overlay), m, weapon.ordinal(), skin(weapon, stand.stack), t, fine);
		}

		@Override
		public boolean rendersOutsideBoundingBox(StandBlock.Stand entity) {
			return true;
		}

		@Override
		public int getRenderDistance() {
			return 48;
		}
	}
}
