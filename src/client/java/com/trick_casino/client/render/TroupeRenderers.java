package com.trick_casino.client.render;

import com.magdrive_twist.client.render.GamePainter;
import com.trick_casino.boss.GolemMove;
import com.trick_casino.boss.JokerMove;
import com.trick_casino.boss.PuppeteerMove;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.CubeGolemEntity;
import com.trick_casino.entity.CubeletEntity;
import com.trick_casino.entity.JokerEntity;
import com.trick_casino.entity.PuppetEntity;
import com.trick_casino.entity.PuppeteerEntity;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** 폐공장, 극장, 조커의 천막에 나오는 것들의 렌더러. */
public final class TroupeRenderers {
	private TroupeRenderers() {
	}

	private abstract static class Boss<T extends CasinoBoss> extends CasinoRenderers.MobRenderer<T> {
		Boss(EntityRendererFactory.Context context, float shadow) {
			super(context, shadow);
		}

		@Override
		void draw(T mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			// 쓰러지는 동작은 다섯 번째
			int action = mob.isAlive() ? mob.action() : GolemMove.FALL.ordinal();
			float time = mob.isAlive() ? mob.actionTime(delta) : mob.deathTime + delta;
			boolean down = action == GolemMove.STAGGER.ordinal() || action == GolemMove.FALL.ordinal() || action == GolemMove.CAUGHT.ordinal();
			pose(mob, painter, m, walk, pace, action, time, action == 0 ? look : look * 0.4f, nod, mob.age + delta, down ? 0.15f : 0.55f + 0.15f * mob.phase(), fine);
		}

		@Override
		protected int getBlockLight(T mob, net.minecraft.util.math.BlockPos pos) {
			return Math.max(11, super.getBlockLight(mob, pos)); // 무대 조명은 늘 주인공을 비춘다
		}

		abstract void pose(T mob, GamePainter painter, Matrix4f m, float walk, float pace, int action, float time, float look, float nod, float age, float glow, boolean fine);

		@Override
		public boolean shouldRender(T mob, Frustum frustum, double x, double y, double z) {
			return true;
		}
	}

	public static final class Golem extends Boss<CubeGolemEntity> {
		public Golem(EntityRendererFactory.Context context) {
			super(context, 1.2f);
		}

		@Override
		void pose(CubeGolemEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, int action, float time, float look, float nod, float age, float glow, boolean fine) {
			CubeGolemDrawer.draw(painter, m, CubeGolemDrawer.pose(walk * 0.7f, pace, action, time, age), action, time, look, nod, age, mob.getHealth() / mob.getMaxHealth(), glow, mob.squaredDistanceTo(dispatcher.camera.getPos()) < 256);
		}
	}

	public static final class Puppeteer extends Boss<PuppeteerEntity> {
		public Puppeteer(EntityRendererFactory.Context context) {
			super(context, 0.5f);
		}

		@Override
		void pose(PuppeteerEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, int action, float time, float look, float nod, float age, float glow, boolean fine) {
			PerformerDrawer.draw(painter, m, PerformerDrawer.PUPPETEER, PerformerDrawer.pose(PerformerDrawer.PUPPETEER, walk, pace, action, time, age), action, time, 0, 0, look, nod, age, glow, fine);
		}
	}

	public static final class Joker extends Boss<JokerEntity> {
		public Joker(EntityRendererFactory.Context context) {
			super(context, 0.5f);
		}

		@Override
		void pose(JokerEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, int action, float time, float look, float nod, float age, float glow, boolean fine) {
			JokerMove move = JokerMove.byId(action);
			if (move == JokerMove.BOX && time > 12.5f && time < move.strike + 1.5f) {
				return; // 상자 속으로 사라진 순간
			}
			boolean down = move == JokerMove.STAGGER || move == JokerMove.FALL || move == JokerMove.CAUGHT || move == JokerMove.INTRO;
			float ring = down ? 0 : mob.phase() == 4 || move == JokerMove.ENCORE ? move == JokerMove.SHIFT ? MathHelper.clamp((time - 14) / 14f, 0, 1) : 1 : 0;
			PerformerDrawer.draw(painter, m, PerformerDrawer.JOKER, PerformerDrawer.pose(PerformerDrawer.JOKER, walk, pace, action, time, age), action, time, down || move == JokerMove.SHIFT || move == JokerMove.LAUGH ? 0 : JokerEntity.held(action, mob.phase(), mob.age), ring, look, nod, age, glow, fine);
		}
	}

	public static final class Cubelet extends CasinoRenderers.MobRenderer<CubeletEntity> {
		public Cubelet(EntityRendererFactory.Context context) {
			super(context, 0.4f);
		}

		@Override
		void draw(CubeletEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			if (!collapse(mob, m, delta, 5)) {
				return;
			}
			float hop = 0, squash = 1, open = 0, t = mob.actionTime(delta);
			if (mob.action() == CubeletEntity.POUNCE) {
				// 움츠렸다가 벌어지며 뛰고, 내려앉으며 눌린다
				if (t < 6) {
					squash = 1 - 0.32f * MathHelper.sin(t / 6f * 1.57f);
				} else if (t < CubeletEntity.LAND) {
					float u = (t - 6) / (CubeletEntity.LAND - 6f);
					hop = 1.9f * 4 * u * (1 - u);
					open = MathHelper.sin(u * 3.14f) * 0.6f;
					squash = 1.08f;
				} else {
					float u = (t - CubeletEntity.LAND) / 9f;
					squash = 1 - 0.4f * (float) (Math.exp(-u * 3) * Math.cos(u * 9));
				}
			} else {
				hop = 0.10f * Math.abs(MathHelper.sin(walk * 0.9f)) * pace;
			}
			CubeGolemDrawer.cubelet(painter, m.rotateY((float) Math.toRadians(-look * 0.6f)), mob.getUuid().hashCode() & 1023, MathHelper.lerp(delta, mob.lastRoll, mob.roll), hop, squash, open, mob.age + delta, fine);
		}
	}

	public static final class Puppet extends CasinoRenderers.MobRenderer<PuppetEntity> {
		public Puppet(EntityRendererFactory.Context context) {
			super(context, 0.35f);
		}

		@Override
		void draw(PuppetEntity mob, GamePainter painter, Matrix4f m, float walk, float pace, float look, float nod, float delta, boolean fine) {
			// 죽으면 줄이 끊어져 폭삭 내려앉는다
			float slack = mob.deathTime > 0 ? Math.min(1, (mob.deathTime + delta) / 7f) : 0;
			PuppetDrawer.draw(painter, m, PuppetDrawer.pose(walk, pace, mob.isAlive() ? mob.action() : 0, mob.actionTime(delta), mob.age + delta), mob.getUuid().hashCode() & 1023, look, nod, mob.age + delta, slack, fine);
		}
	}
}
