package com.trick_casino.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_casino.block.DealerTableEntity;
import com.trick_casino.block.DecorBlock;
import com.trick_casino.block.LandmarkBlock;
import com.trick_casino.block.SlotMachineEntity;
import com.trick_casino.boss.ConductorMove;
import com.trick_casino.boss.DealerMove;
import com.trick_casino.boss.VaultMove;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.CasinoShot;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.ConductorEntity;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.entity.GhostTrainEntity;
import com.trick_casino.entity.VaultKeeperEntity;
import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.gear.GearData;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearItem;
import com.trick_chip.client.render.ChipDrawer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** 카지노의 몹, 던진 것, 테이블, 장비를 그리는 렌더러들. */
public final class CasinoRenderers {
	private CasinoRenderers() {
	}

	/** 몸 방향, 걸음, 맞은 색을 준비해 주는 공통 부분. 모델은 z- 를 보고 선다. */
	abstract static class MobRenderer<T extends CasinoMob> extends EntityRenderer<T> {
		MobRenderer(EntityRendererFactory.Context context, float shadow) {
			super(context);
			shadowRadius = shadow;
		}

		@Override
		public void render(T mob, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			if (!mob.isInvisible()) {
				float body = MathHelper.lerpAngleDegrees(delta, mob.prevBodyYaw, mob.bodyYaw), look = MathHelper.clamp(MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(delta, mob.prevHeadYaw, mob.headYaw) - body), -60, 60), nod = -MathHelper.lerp(delta, mob.prevPitch, mob.getPitch());
				float pace = Math.min(1f, mob.limbAnimator.getSpeed(delta)), walk = mob.limbAnimator.getPos(delta) * 0.75f;
				Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).rotateY((float) Math.toRadians(180 - body));
				boolean fine = mob.squaredDistanceTo(dispatcher.camera.getPos()) < 100;
				draw(mob, new GamePainter(consumers, light, OverlayTexture.packUv(0, OverlayTexture.getV(mob.hurtTime > (com.trick_casino.finish.FinishPlan.held(mob.action(), mob instanceof JackpotMimicEntity ? 10 : mob instanceof com.trick_casino.entity.CasinoBoss ? com.trick_casino.entity.CasinoBoss.CAUGHT : mob instanceof DealerEntity ? DealerMove.CAUGHT.ordinal() : -1) ? 7 : 0) && mob.deathTime == 0)), null), m, walk, pace, look, nod, delta, fine);
			}
			super.render(mob, yaw, delta, matrices, consumers, light);
		}

		@Override
		public boolean shouldRender(T mob, net.minecraft.client.render.Frustum frustum, double x, double y, double z) {
			return super.shouldRender(mob, frustum, x, y, z) && Sight.seen(mob);
		}

		abstract void draw(T mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine);

		/** 죽으면 제자리에 폭삭 주저앉는다. */
		static boolean collapse(CasinoMob mob, Matrix4f m, float delta, float ticks) {
			if (mob.deathTime <= 0) {
				return true;
			}
			float t = (mob.deathTime + delta) / ticks;
			if (t >= 1f) {
				return false;
			}
			m.scale(1f - 0.35f * t);
			return true;
		}

		@Override
		public Identifier getTexture(T entity) {
			return GamePainter.CASINO;
		}
	}

	public static final class Soldier extends MobRenderer<CardSoldierEntity> {
		public Soldier(EntityRendererFactory.Context context) {
			super(context, 0.4f);
		}

		@Override
		void draw(CardSoldierEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			if (collapse(mob, m, delta, 4)) {
				SoldierDrawer.draw(painter, m, SoldierDrawer.pose(walk, pace, mob.action(), mob.actionTime(delta), mob.age + delta), mob.card(), mob.skin(), look, nod, mob.isAlive() ? 0.9f : 0f, fine, 0xFFFFFF);
			}
		}
	}

	public static final class Golem extends MobRenderer<ChipGolemEntity> {
		public Golem(EntityRendererFactory.Context context) {
			super(context, 0.8f);
		}

		@Override
		void draw(ChipGolemEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			if (collapse(mob, m, delta, 4)) {
				float crack = 1f - mob.getHealth() / mob.getMaxHealth();
				GolemDrawer.draw(painter, m, GolemDrawer.pose(walk * 0.8f, pace, mob.action(), mob.actionTime(delta), mob.age + delta), mob.look(), look, nod, mob.age + delta, crack, mob.action() != 0 ? 1f : 0.7f, fine);
			}
		}
	}

	public static final class Dice extends MobRenderer<DiceBombEntity> {
		public Dice(EntityRendererFactory.Context context) {
			super(context, 0.45f);
		}

		@Override
		void draw(DiceBombEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			if (!collapse(mob, m, delta, 5)) {
				return;
			}
			// 몸 방향과 상관없이 구른 자세 그대로
			m.rotateY((float) Math.toRadians(MathHelper.lerpAngleDegrees(delta, mob.prevBodyYaw, mob.bodyYaw) - 180));
			float fuse = mob.action() == DiceBombEntity.FUSE ? mob.actionTime(delta) / DiceBombEntity.FUSE_TICKS : 0f;
			// 끝이 다가올수록 빠르게 깜빡이며 부푼다
			float beat = fuse <= 0 ? 0 : 0.5f - 0.5f * (float) Math.cos(fuse * fuse * 34), swell = 1f + 0.16f * fuse * fuse + 0.05f * beat;
			m.translate(0, DiceDrawer.HALF * swell, 0).scale(swell);
			Matrix4f up = new Matrix4f(m);
			m.rotate(new org.joml.Quaternionf(mob.lastRoll).slerp(mob.roll, delta));
			DiceDrawer.draw(painter, m, up, fuse, fuse * (0.35f + 0.65f * beat), fine, 0xFFFFFF);
		}
	}

	public static final class Dealer extends MobRenderer<DealerEntity> {
		public Dealer(EntityRendererFactory.Context context) {
			super(context, 0.5f);
		}

		@Override
		void draw(DealerEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			int action = mob.isAlive() ? mob.action() : DealerMove.FALL.ordinal();
			float time = mob.isAlive() ? mob.actionTime(delta) : mob.deathTime + delta, age = mob.age + delta;
			DealerMove move = DealerMove.byId(action);
			if (move == DealerMove.VANISH && Math.abs(time - move.strike) < 1.6f) {
				return; // 카드로 흩어진 순간
			}
			boolean down = move == DealerMove.STAGGER || move == DealerMove.FALL || move == DealerMove.CAUGHT;
			// 가면은 벗는 동작의 한가운데에서 깨진다
			int face = mob.phase() == 4 && !(move == DealerMove.UNMASK && time < move.strike) ? 2 : mob.phase() == 4 || mob.cracked() ? 1 : 0;
			int held = action == 0 || move == DealerMove.SHIFT ? face == 2 ? DealerDrawer.EMPTY : Math.min(2, mob.phase() - 1) : DealerDrawer.held(action);
			float power = down ? 0.12f : 0.35f + 0.2f * mob.phase() + (move != DealerMove.NONE && time < move.strike ? 0.2f : 0f);
			DealerDrawer.draw(painter, m, DealerDrawer.pose(walk, pace, action, time, age), held, action == 0 ? look : look * 0.4f, nod, age, Math.min(1.1f, power), fine, face == 2 ? 0xC4B4E0 : 0xFFFFFF, face);
		}

		@Override
		public boolean shouldRender(DealerEntity mob, net.minecraft.client.render.Frustum frustum, double x, double y, double z) {
			return true;
		}
	}

	public static final class Mimic extends MobRenderer<JackpotMimicEntity> {
		public Mimic(EntityRendererFactory.Context context) {
			super(context, 0.6f);
		}

		@Override
		void draw(JackpotMimicEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			if (collapse(mob, m, delta, 5)) {
				MimicDrawer.draw(painter, m, mob.action(), mob.actionTime(delta), walk, pace, mob.age + delta, new int[] {mob.reel(0), mob.reel(1), mob.reel(2)}, mob.step(), mob.isOnGround(), fine);
			}
		}
	}

	public static final class Keeper extends MobRenderer<VaultKeeperEntity> {
		public Keeper(EntityRendererFactory.Context context) {
			super(context, 1.1f);
		}

		@Override
		void draw(VaultKeeperEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			int action = mob.isAlive() ? mob.action() : VaultMove.FALL.ordinal();
			float time = mob.isAlive() ? mob.actionTime(delta) : mob.deathTime + delta, age = mob.age + delta;
			VaultDrawer.draw(painter, m, VaultDrawer.pose(walk * 0.8f, pace, action, time, age), action, time, action == 0 ? look : look * 0.4f, nod, age, action == VaultMove.STAGGER.ordinal() || !mob.isAlive() ? 0.15f : 1f, fine);
		}
	}

	public static final class Conductor extends MobRenderer<ConductorEntity> {
		public Conductor(EntityRendererFactory.Context context) {
			super(context, 0.5f);
		}

		@Override
		void draw(ConductorEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			int action = mob.isAlive() ? mob.action() : ConductorMove.FALL.ordinal();
			float time = mob.isAlive() ? mob.actionTime(delta) : mob.deathTime + delta, age = mob.age + delta;
			if (action == ConductorMove.DIVE.ordinal() && Math.abs(time - 8) < 1.6f) {
				return; // 흩어진 순간
			}
			ConductorDrawer.draw(painter, m, ConductorDrawer.pose(walk, pace, action, time, age), action == 0 ? look : look * 0.4f, nod, age, 1f, fine);
		}

		@Override
		protected int getBlockLight(ConductorEntity mob, net.minecraft.util.math.BlockPos pos) {
			return Math.max(12, super.getBlockLight(mob, pos)); // 제 등불에 비친다
		}
	}

	/** 유령 열차. 하늘에서 내려와 서고, 다시 하늘로 떠난다. 바퀴 밑에는 빛으로 된 레일이 깔린다. */
	public static final class Train extends EntityRenderer<GhostTrainEntity> {
		public Train(EntityRendererFactory.Context context) {
			super(context);
		}

		@Override
		public void render(GhostTrainEntity train, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			float t = train.shown + delta;
			float[] at = GhostTrainEntity.offset(t), next = GhostTrainEntity.offset(t + 1);
			float speed = next[0] - at[0], slope = speed < 0.01f ? 0 : (float) Math.atan2(next[1] - at[1], speed), sway = Math.min(1, speed) * 0.012f * (float) Math.sin(t * 0.6f);
			Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).rotateY((float) Math.toRadians(180 - train.getYaw())).translate(0, at[1] + 0.03f * (float) Math.sin(t * 0.05f), -at[0]).rotateX(slope).rotateZ(sway);
			float fade = Math.min(1, Math.min(t / 30f, (GhostTrainEntity.ARRIVE + GhostTrainEntity.WAIT + GhostTrainEntity.LEAVE - t) / 30f));
			if (fade <= 0.02f) {
				return;
			}
			TrainDrawer.draw(new GamePainter(consumers, 0xF000F0, OverlayTexture.DEFAULT_UV, null), m, at[0], 0.8f + 0.2f * (float) Math.sin(t * 0.2f), true, true);
			for (int pass = 0; pass < 2; pass++) {
				com.magdrive_twist.client.fx.Glow g = new com.magdrive_twist.client.fx.Glow(consumers.getBuffer(pass == 0 ? com.magdrive_twist.client.fx.FxLayers.COLOR : com.magdrive_twist.client.fx.FxLayers.GLOW), m, pass == 0);
				for (int k = -1; k <= 1; k += 2) {
					for (int i = -9; i < 9; i++) {
						float a = 1 - Math.abs(i + 0.5f) / 9f;
						org.joml.Vector3f p = new org.joml.Vector3f(k * 0.95f - 0.09f, 0.02f, i * 3f), q = new org.joml.Vector3f(k * 0.95f + 0.09f, 0.02f, i * 3f), p2 = new org.joml.Vector3f(k * 0.95f - 0.09f, 0.02f, i * 3f + 3), q2 = new org.joml.Vector3f(k * 0.95f + 0.09f, 0.02f, i * 3f + 3);
						g.quad(p, q, q2, p2, TrainDrawer.LIGHT, 0.8f * a * fade, 0.8f * a * fade, 0.8f * a * fade, 0.8f * a * fade);
					}
				}
				for (int i = -26; i <= 26; i += 2) {
					float a = (1 - Math.abs(i) / 27f) * 0.35f * fade;
					g.quad(new org.joml.Vector3f(-1.5f, 0, i - 0.15f), new org.joml.Vector3f(1.5f, 0, i - 0.15f), new org.joml.Vector3f(1.5f, 0, i + 0.15f), new org.joml.Vector3f(-1.5f, 0, i + 0.15f), 0x3FC8C0, a, a, a, a);
				}
				if (t >= GhostTrainEntity.ARRIVE && t < GhostTrainEntity.ARRIVE + GhostTrainEntity.WAIT) {
					// 열린 문에서 새어 나오는 빛이 땅에 깔린다
					float beat = 0.45f + 0.15f * (float) Math.sin(t * 0.15f);
					for (int k = -1; k <= 1; k += 2) {
						g.quad(new org.joml.Vector3f(k * 1.5f, 0.12f, -0.6f), new org.joml.Vector3f(k * 1.5f, 0.12f, 0.6f), new org.joml.Vector3f(k * 5f, 0.0f, 1.8f), new org.joml.Vector3f(k * 5f, 0.0f, -1.8f), TrainDrawer.LIGHT, beat, beat, 0, 0);
					}
				}
			}
		}

		@Override
		public boolean shouldRender(GhostTrainEntity train, net.minecraft.client.render.Frustum frustum, double x, double y, double z) {
			return true;
		}

		@Override
		public Identifier getTexture(GhostTrainEntity entity) {
			return GamePainter.CASINO;
		}
	}

	/** 크게 그리는 상징물. */
	public static final class Landmarks implements BlockEntityRenderer<LandmarkBlock.Landmark> {
		@Override
		public void render(LandmarkBlock.Landmark entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
			int kind = entity.getCachedState().get(LandmarkBlock.KIND);
			Matrix4f m = facing(matrices, entity.getCachedState());
			boolean near = entity.getPos().getSquaredDistance(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 1600;
			float time = entity.getWorld() == null ? 0 : (entity.getWorld().getTime() % 240000L) + delta;
			LandmarkDrawer.draw(new GamePainter(consumers, light, overlay, null), m, kind, time, near);
			if (kind == LandmarkDrawer.NEON) {
				// 네온이 벽에 번지는 빛
				com.magdrive_twist.client.fx.Glow glow = new com.magdrive_twist.client.fx.Glow(consumers.getBuffer(com.magdrive_twist.client.fx.FxLayers.GLOW), m, false);
				float y = 1.25f, z = -0.42f;
				for (int side = -1; side <= 1; side += 2) {
					org.joml.Vector3f a = new org.joml.Vector3f(-5.5f, y, z), b = new org.joml.Vector3f(5.5f, y, z), c = new org.joml.Vector3f(6.5f, y + side * 2.6f, z), d = new org.joml.Vector3f(-6.5f, y + side * 2.6f, z);
					glow.quad(a, b, c, d, 0xFF3A28, 0.42f, 0.42f, 0f, 0f);
					glow.quad(new org.joml.Vector3f(side * 5.5f, y, z), new org.joml.Vector3f(side * 8.6f, y, z), new org.joml.Vector3f(side * 8.4f, y + 2.2f, z), new org.joml.Vector3f(side * 6.5f, y + 2.6f, z), 0xFF3A28, 0.42f, 0f, 0f, 0f);
					glow.quad(new org.joml.Vector3f(side * 5.5f, y, z), new org.joml.Vector3f(side * 8.6f, y, z), new org.joml.Vector3f(side * 8.4f, y - 2.2f, z), new org.joml.Vector3f(side * 6.5f, y - 2.6f, z), 0xFF3A28, 0.42f, 0f, 0f, 0f);
				}
			}
		}

		@Override
		public boolean rendersOutsideBoundingBox(LandmarkBlock.Landmark entity) {
			return true;
		}

		/** 건물 바깥에 달린 것은 건물이 보이는 만큼 멀리서도 그린다. 안 그리면 그 자리가 까만 벽으로 보인다. */
		@Override
		public boolean isInRenderDistance(LandmarkBlock.Landmark entity, net.minecraft.util.math.Vec3d camera) {
			int far = switch (entity.getCachedState().get(LandmarkBlock.KIND)) {
				case LandmarkDrawer.WHEEL, LandmarkDrawer.NEON, LandmarkDrawer.DOME, LandmarkDrawer.MASKS, LandmarkDrawer.BIG_CUBE -> 640;
				default -> 128;
			};
			return net.minecraft.util.math.Vec3d.ofCenter(entity.getPos()).isInRange(camera, far);
		}
	}

	private static Matrix4f facing(MatrixStack matrices, net.minecraft.block.BlockState state) {
		return new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0f, 0.5f).rotateY((float) Math.toRadians(DecorModel.angle(state.get(DecorBlock.FACING))));
	}

	/** 슬롯머신의 릴과 손잡이. 몸은 청크에 구워져 있다. */
	public static final class Slot implements BlockEntityRenderer<SlotMachineEntity> {
		@Override
		public void render(SlotMachineEntity slot, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
			float[] reels = new float[3];
			for (int i = 0; i < 3; i++) {
				reels[i] = MathHelper.lerp(delta, slot.last[i], slot.reel[i]);
			}
			float pull = slot.spin < 0 ? 0 : slot.spin + delta < 6 ? (slot.spin + delta) / 6f : Math.max(0, 1 - (slot.spin + delta - 6) / 10f);
			int bright = net.minecraft.client.render.LightmapTextureManager.pack(Math.max(13, net.minecraft.client.render.LightmapTextureManager.getBlockLightCoordinates(light)), net.minecraft.client.render.LightmapTextureManager.getSkyLightCoordinates(light));
			MimicDrawer.reels(new GamePainter(consumers, bright, overlay, null), facing(matrices, slot.getCachedState()), reels, pull, true);
		}
	}

	private static Sculpt gold, bag;

	/** 금괴 하나. 가운데가 원점, 길이 0.5. */
	public static void bar(GamePainter painter, Matrix4f m) {
		if (gold == null) {
			gold = new Sculpt().loft(Sculpt.GOLD, 4, 9f, new float[] {-0.075f, 0, 0}, new float[] {-0.075f, 0.25f, 0.115f}, new float[] {-0.055f, 0.26f, 0.125f}, new float[] {0.060f, 0.225f, 0.090f}, new float[] {0.075f, 0.21f, 0.078f}, new float[] {0.075f, 0, 0}).done();
		}
		gold.draw(painter, m, true, 0xFFFFFF, 0, 0);
	}

	public static void bag(GamePainter painter, Matrix4f m) {
		if (bag == null) {
			bag = Decor.build("luggage").done();
		}
		bag.draw(painter, m, true, 0xFFFFFF, 0, 0);
	}

	/** 던진 카드, 칩, 금괴, 굴러가는 큰 칩. */
	public static final class Shot extends EntityRenderer<CasinoShot> {
		private static final CardMesh CARDS = new CardMesh();

		public Shot(EntityRendererFactory.Context context) {
			super(context);
		}

		@Override
		public void render(CasinoShot shot, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
			Vec3d v = shot.getVelocity();
			float heading = (float) Math.atan2(v.x, v.z), age = shot.age + delta;
			Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix());
			GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null);
			if (shot.kind() == CasinoShot.BAR) {
				bar(painter, m.translate(0, 0.2f, 0).rotateY(heading).rotateX(age * 0.7f).rotateZ(shot.look() * 0.8f));
			} else if (shot.kind() == CasinoShot.CARD) {
				Matrix4f base = new Matrix4f(m);
				CARDS.reset();
				for (int ghost = 0; ghost < 3; ghost++) {
					Matrix4f c = new Matrix4f().translate((float) -v.x * ghost * 0.35f, 0.2f - (float) v.y * ghost * 0.35f, (float) -v.z * ghost * 0.35f).rotateY(heading).rotateZ((shot.look() * 37 % 100) / 100f * 1.6f - 0.8f).rotateX((float) Math.PI / 2 - 0.2f).rotateZ((age - ghost * 0.35f) * 1.7f).scale(0.135f * (1 - 0.22f * ghost));
					CARDS.card(c, shot.look(), 4, 0.1f, false, 1f - 0.2f * ghost);
				}
				DeckDrawer.flush(painter, base, CARDS, 4, true, 0.7f);
			} else if (shot.kind() == CasinoShot.ROLLER) {
				// 옆으로 선 채 구른다
				ChipDrawer.draw(painter, m.translate(0, 0.18f, 0).rotateY(heading + (float) Math.PI / 2).rotateZ(-age * (float) v.length() / 0.62f).scale(0.72f, 0.72f, 1.1f), Math.floorMod(shot.look(), 6), true, 0.5f);
			} else {
				ChipDrawer.draw(painter, m.translate(0, 0.2f, 0).rotateY(heading).rotateX(age * 1.3f).scale(0.22f), Math.floorMod(shot.look(), 6), true, 0.5f);
			}
		}

		@Override
		public Identifier getTexture(CasinoShot entity) {
			return GamePainter.CASINO;
		}
	}

	public static final class Table implements BlockEntityRenderer<DealerTableEntity> {
		@Override
		public void render(DealerTableEntity table, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
			Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0f, 0.5f);
			boolean fine = table.getPos().getSquaredDistance(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 150;
			TableDrawer.draw(new GamePainter(consumers, light, overlay, null), m, MathHelper.lerp(delta, table.lastSpin, table.spin), MathHelper.lerp(delta, table.lastGlow, table.glow), fine, 0xFFFFFF);
		}
	}

	// ---- 아이템 -----------------------------------------------------------------

	public static void item(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0.5f, 0.5f);
		boolean gui = mode == ModelTransformationMode.GUI;
		GamePainter painter = new GamePainter(consumers, light, overlay, null, gui);
		if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof DecorBlock decor) {
			decor(decor.name, mode, m, painter);
			return;
		}
		if (!(stack.getItem() instanceof GearItem gear)) {
			// 테이블
			switch (mode) {
				case GUI -> m.translate(0, -0.27f, 0).rotateX(0.52f).rotateY(0.6f).scale(0.52f);
				case GROUND -> m.translate(0, -0.2f, 0).scale(0.28f);
				case FIXED -> m.translate(0, -0.3f, 0).scale(0.6f);
				default -> m.translate(0, -0.1f, 0).rotateX(0.2f).scale(0.30f);
			}
			TableDrawer.draw(painter, m, MinecraftClient.getInstance().world == null ? 0 : (MinecraftClient.getInstance().world.getTime() % 1000) * 0.002f, 0f, mode != ModelTransformationMode.GROUND, 0xFFFFFF);
			return;
		}
		int rarity = GearData.read(stack).look();
		switch (mode) {
			case GUI -> m.rotateX(0.22f).rotateY(gear.slot == 0 ? 0.35f : 3.5f).scale(gear.slot == 0 ? 0.95f : 1.02f);
			case GROUND -> m.translate(0, 0.05f, 0).scale(0.55f);
			case FIXED -> m.rotateY((float) Math.PI).scale(0.9f);
			default -> m.translate(0, 0.05f, -0.05f).rotateY(0.5f).scale(0.45f);
		}
		if (gear.slot == 0) {
			GearDrawer.gloves(painter, m.translate(gui ? -0.02f : 0, gui ? 0.0f : 0, 0), rarity, 0.8f, mode != ModelTransformationMode.GROUND);
		} else {
			GearDrawer.band(painter, m.rotateX(gui ? -0.35f : 0), rarity, 0.8f, mode != ModelTransformationMode.GROUND);
		}
	}

	/** 가구 아이템: 크기가 제각각이라 칸에 맞춰 줄인다. */
	private static void decor(String name, ModelTransformationMode mode, Matrix4f m, GamePainter painter) {
		DecorModel.Shape shape = DecorModel.shape(name);
		float fit = 1f / shape.size();
		switch (mode) {
			case GUI -> m.rotateX(0.40f).rotateY(2.55f).scale(0.86f * fit);
			case GROUND -> m.translate(0, -0.05f, 0).scale(0.42f * fit);
			case FIXED -> m.scale(0.8f * fit);
			default -> m.translate(0, 0.05f, 0).rotateX(0.2f).rotateY(2.4f).scale(0.42f * fit);
		}
		shape.sculpt().draw(painter, m.translate(shape.center().negate(new org.joml.Vector3f())), true, 0xFFFFFF, 0xFFFFFF, 1f);
		if (name.equals("slot_machine")) {
			MimicDrawer.reels(painter, m, new float[] {0, 0, 0}, 0, true);
		}
	}

	public static BuiltinItemRendererRegistry.DynamicItemRenderer item() {
		return CasinoRenderers::item;
	}

	/** 3인칭 팔의 장갑과 손목 밴드. */
	public static final class GearFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
		public GearFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
			super(context);
		}

		@Override
		public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
			com.trick_casino.client.fx.FinisherFx.Run finish = com.trick_casino.client.fx.FinisherFx.of(player);
			if (finish != null && finish.plan == com.trick_casino.finish.FinishPlan.BALISONG) {
				// 등을 돌리고 칼을 접는다. 다 접히는 순간이 마지막 한 대다
				matrices.push();
				getContextModel().rightArm.rotate(matrices);
				float t = finish.time(), fold = MathHelper.clamp((t - 33) / 11f, 0, 1), flick = (float) Math.sin(fold * Math.PI * 3) * (1 - fold);
				Matrix4f knife = new Matrix4f(matrices.peek().getPositionMatrix()).translate(-1f / 16f, 10.5f / 16f, -0.05f).rotateX(-(float) Math.PI / 2).rotateY((float) Math.PI / 2).scale(0.085f);
				com.flipping_balisong.client.render.BalisongDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), knife, com.flipping_balisong.item.BalisongData.read(player.getMainHandStack()).finish, 0.6f * flick, fold * fold * (float) Math.PI + 0.8f * flick, 0.8f, true);
				matrices.pop();
			}
			GearInventory gear = GearInventory.of(player);
			int gloves = gear.look(GearInventory.GLOVES), band = gear.look(GearInventory.BAND);
			if (gloves < 0 && band < 0 || player.isInvisible()) {
				return;
			}
			boolean slim = "slim".equals(player.getModel()), fine = player.squaredDistanceTo(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 100;
			GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null);
			for (int side = 0; side < 2; side++) {
				ModelPart arm = side == 0 ? getContextModel().rightArm : getContextModel().leftArm;
				if (!arm.visible) {
					continue;
				}
				matrices.push();
				arm.rotate(matrices);
				float x = (side == 0 ? -1 : 1) * (slim ? 0.5f : 1f) / 16f;
				// 모델 좌표는 y 가 아래다. 손끝(y = 10)에서 어깨 쪽을 위로 삼는다
				Matrix4f hand = new Matrix4f(matrices.peek().getPositionMatrix()).translate(x, 10f / 16f, 0).rotateX((float) Math.PI);
				if (gloves >= 0) {
					GearDrawer.sleeve(painter, hand, gloves, slim, fine);
				}
				if (band >= 0) {
					GearDrawer.band(painter, new Matrix4f(hand).translate(0, 0.375f, 0).rotateY(side == 0 ? -(float) Math.PI / 2 : (float) Math.PI / 2).scale(0.47f), band, 0.8f, fine);
				}
				matrices.pop();
			}
		}
	}
}
