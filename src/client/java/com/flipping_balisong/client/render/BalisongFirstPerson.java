package com.flipping_balisong.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.flipping_balisong.client.ClientBalisong;
import com.flipping_balisong.client.anim.Flip;
import com.flipping_balisong.client.fx.BalisongFx;
import com.flipping_balisong.item.FlippingBalisongItem;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.render.ChipHands;
import java.util.Iterator;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 1인칭. 칼 든 손과, 칼날이 지나간 자리의 잔상을 그린다. */
public final class BalisongFirstPerson {
	private static final float TRAIL_TICKS = 3.2f;

	private BalisongFirstPerson() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (hand == Hand.OFF_HAND || !FlippingBalisongItem.isHeld(player)) {
			return false;
		}
		ClientBalisong balisong = ClientBalisong.of(player);
		balisong.update(player);
		GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture());
		Matrix4f view = new Matrix4f(matrices.peek().getPositionMatrix());
		CardPose pose = balisong.hands();
		float glow = pose.get(CardPose.GLOW), unit = BalisongHands.UNIT * pose.get(CardPose.SCALE);
		Matrix4f knife = knife(pose, balisong.knife(), balisong.lead(), unit);
		Vector3f center = knife.transformPosition(new Vector3f(0, 0.4f, 0));
		WeaponSense.halo(player, view, consumers, center.x, center.y, center.z, 0.20f, BalisongFx.color(balisong.finish));
		BalisongHands.draw(painter, view, pose, balisong.knife(), balisong.lead(), balisong.finish, glow, "slim".equals(player.getModel()), !player.isInvisible());
		BladeCards.draw(painter, new Matrix4f(view).mul(knife), balisong.wrapped(), ClientCube.now(), false);
		trail(balisong, view, consumers, glow, unit);
		edge(knife, view, consumers, BalisongFx.color(balisong.finish), glow);
		return true;
	}

	private static Matrix4f knife(CardPose pose, Flip.Knife k, int lead, float unit) {
		return new Matrix4f().scale(unit).mul(ChipHands.frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit)).mul(BalisongHands.knife(k, lead == 0 ? 1 : -1));
	}

	/** 모멘텀이 오를수록 날을 따라 빛줄기가 맺힌다. */
	private static void edge(Matrix4f knife, Matrix4f view, VertexConsumerProvider consumers, int color, float glow) {
		if (glow < 0.08f) {
			return;
		}
		float[][] line = {{-0.40f, 1.10f}, {-0.40f, 2.2f}, {-0.40f, 3.25f}, {-0.36f, 3.85f}, {-0.25f, 4.35f}, {-0.05f, BalisongMesh.TIP}};
		for (boolean under : new boolean[] {true, false}) {
			Glow g = new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under);
			g.rich = true;
			for (int i = 0; i + 1 < line.length; i++) {
				Vector3f a = knife.transformPosition(new Vector3f(line[i][0], line[i][1], 0)), b = knife.transformPosition(new Vector3f(line[i + 1][0], line[i + 1][1], 0));
				g.ribbon(a, b, 0.016f, color, 0.9f * glow, 0.9f * glow);
				g.ribbon(a, b, 0.0035f, 0xFFFFFF, glow, glow);
			}
		}
	}

	/** 빠르게 지나갈수록 진하게 남는다. 모멘텀이 높으면 더 오래, 더 밝게. */
	private static void trail(ClientBalisong balisong, Matrix4f view, VertexConsumerProvider consumers, float glow, float unit) {
		float now = ClientCube.now(), life = TRAIL_TICKS * (0.7f + 0.6f * glow);
		if (balisong.trail.isEmpty() || balisong.trail.peekFirst().at() != now) {
			// 한 프레임에 반 바퀴를 돌 수도 있어서, 그 사이를 잘게 나눠 다시 계산해야 둥글게 이어진다
			balisong.sweep((k, pose, at) -> {
				Matrix4f knife = knife(pose, k, balisong.lead(), unit);
				balisong.trail.addFirst(new ClientBalisong.Trail(knife.transformPosition(new Vector3f(-0.10f, BalisongMesh.TIP - 0.08f, 0)), knife.transformPosition(new Vector3f(-0.36f, 1.5f, 0)), at));
			});
		}
		while (balisong.trail.size() > 160 || !balisong.trail.isEmpty() && (now - balisong.trail.peekLast().at() > life || now < balisong.trail.peekLast().at())) {
			balisong.trail.removeLast();
		}
		if (balisong.trail.size() < 3) {
			return;
		}
		int color = BalisongFx.color(balisong.finish);
		float strength = balisong.attacking() ? 0.75f : 0.10f + 0.50f * glow;
		for (boolean under : new boolean[] {true, false}) {
			Glow g = new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under);
			g.rich = true;
			ClientBalisong.Trail before = null;
			float alphaBefore = 0;
			for (Iterator<ClientBalisong.Trail> it = balisong.trail.iterator(); it.hasNext(); ) {
				ClientBalisong.Trail p = it.next();
				float fade = 1f - (now - p.at()) / life;
				if (before != null) {
					float speed = before.tip().distance(p.tip()) / Math.max(0.02f, before.at() - p.at()), alpha = strength * fade * fade * MathHelper.clamp((speed - 0.05f) / 0.22f, 0f, 1f);
					g.quad(before.root(), before.tip(), p.tip(), p.root(), color, 0f, 0.75f * alphaBefore, 0.75f * alpha, 0f);
					g.ribbon(before.tip(), p.tip(), 0.006f, 0xFFFFFF, alphaBefore, alpha);
					alphaBefore = alpha;
				} else {
					alphaBefore = 0;
				}
				before = p;
			}
		}
	}
}
