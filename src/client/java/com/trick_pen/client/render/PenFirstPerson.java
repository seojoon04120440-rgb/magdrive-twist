package com.trick_pen.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.render.ChipHands;
import com.trick_pen.client.ClientPen;
import com.trick_pen.client.anim.Spin;
import com.trick_pen.item.TrickPenItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 1인칭. 펜 돌리는 손과, 펜의 두 끝이 그리는 잔상을 그린다. 잔상은 회전수만큼 길고 진하지만, 고리로 닫혀 보이지 않게 반 바퀴를 넘기지 않는다. */
public final class PenFirstPerson {
	private PenFirstPerson() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (hand == Hand.OFF_HAND || !TrickPenItem.isHeld(player)) {
			return false;
		}
		ClientPen pen = ClientPen.of(player);
		pen.update(player);
		GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture());
		Matrix4f view = new Matrix4f(matrices.peek().getPositionMatrix());
		CardPose pose = pen.hands();
		float unit = PenHands.UNIT * pose.get(CardPose.SCALE);
		Vector3f center = matrix(pose, pen.pen(), pen.lead(), unit).transformPosition(new Vector3f());
		int ink = PenDrawer.INK[pen.mod];
		WeaponSense.halo(player, view, consumers, center.x, center.y, center.z, 0.20f, ink);
		PenHands.draw(painter, view, pose, pen.pen(), pen.lead(), pen.mod, pose.get(CardPose.GLOW), "slim".equals(player.getModel()), !player.isInvisible());
		trail(pen, view, consumers, unit, ink);
		return true;
	}

	private static Matrix4f matrix(CardPose pose, Spin.Pen p, int lead, float unit) {
		return new Matrix4f().scale(unit).mul(ChipHands.frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit)).mul(PenHands.pen(p, lead == 0 ? 1 : -1));
	}

	private static void trail(ClientPen pen, Matrix4f view, VertexConsumerProvider consumers, float unit, int ink) {
		float now = ClientCube.now(), spin = pen.spin(), life = 1.6f + 2.2f * spin;
		int mod = pen.mod;
		if (pen.trail.isEmpty() || pen.trail.peekFirst().at() != now) {
			pen.sweep((p, pose, at) -> {
				Matrix4f m = matrix(pose, p, pen.lead(), unit);
				pen.trail.addFirst(new ClientPen.Trail(m.transformPosition(new Vector3f(0, PenMesh.TIP[mod] - 0.10f, 0)), m.transformPosition(new Vector3f(0, PenMesh.TAIL[mod] + 0.10f, 0)), m.transformPosition(new Vector3f()), at, p.phi));
			});
		}
		while (pen.trail.size() > 170 || !pen.trail.isEmpty() && (now - pen.trail.peekLast().at() > life || now < pen.trail.peekLast().at())) {
			pen.trail.removeLast();
		}
		if (pen.trail.size() < 3) {
			return;
		}
		float strength = (pen.attacking() ? 0.42f : 0.07f) + 0.42f * spin, reach = 62f + 66f * spin, newest = pen.trail.peekFirst().phi();
		for (boolean under : new boolean[] {true, false}) {
			Glow g = new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under);
			g.rich = true;
			ClientPen.Trail before = null;
			float alphaTip = 0, alphaTail = 0;
			for (ClientPen.Trail p : pen.trail) {
				if (before != null) {
					float round = 1f - Math.abs(newest - p.phi()) / reach, fade = Math.min(1f - (now - p.at()) / life, round);
					if (fade <= 0f) {
						break;
					}
					float gap = Math.max(0.02f, before.at() - p.at());
					float tip = strength * fade * fade * speed(before.tip(), p.tip(), gap), tail = 0.45f * strength * fade * fade * speed(before.tail(), p.tail(), gap);
					arc(g, before.center(), before.tip(), p.center(), p.tip(), ink, alphaTip, tip, fade);
					arc(g, before.center(), before.tail(), p.center(), p.tail(), ink, alphaTail, tail, fade);
					alphaTip = tip;
					alphaTail = tail;
				}
				before = p;
			}
		}
	}

	private static float speed(Vector3f a, Vector3f b, float gap) {
		return MathHelper.clamp((a.distance(b) / gap - 0.04f) / 0.16f, 0f, 1f);
	}

	/** 끝에서 진하고 안쪽으로 스러지는 얇은 면 한 조각. 오래된 쪽일수록 붓끝처럼 가늘어진다. */
	private static void arc(Glow g, Vector3f c0, Vector3f e0, Vector3f c1, Vector3f e1, int color, float a0, float a1, float thick) {
		if (a0 < 0.004f && a1 < 0.004f) {
			return;
		}
		g.quad(new Vector3f(e0).lerp(c0, 0.50f * thick), e0, e1, new Vector3f(e1).lerp(c1, 0.50f * thick), color, 0f, 0.70f * a0, 0.70f * a1, 0f);
		g.ribbon(e0, e1, 0.011f * thick, color, 0.8f * a0, 0.8f * a1);
		g.ribbon(e0, e1, 0.0040f * thick, 0xFFFFFF, a0 * thick, a1 * thick);
	}
}
