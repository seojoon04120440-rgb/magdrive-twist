package com.trick_yoyo.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.client.anim.YoyoPose;
import com.trick_yoyo.client.fx.YoyoFx;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.joml.Matrix4f;

/** 1인칭. 손과 쥔 요요를 그리고, 손이 그려진 좌표계를 남겨 두면 TrickYoyoRenderer 가 거기서부터 줄을 잇는다. */
public final class YoyoFirstPerson {
	private static final YoyoHands.Scene OFF = new YoyoHands.Scene();

	private YoyoFirstPerson() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		boolean main = TrickYoyoItem.isHeld(player), off = TrickYoyoItem.inOffHand(player);
		if (!main && !off) {
			return false;
		}
		ClientYoyo yoyo = ClientYoyo.of(player);
		yoyo.update(player);
		GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture());
		Matrix4f view = new Matrix4f(matrices.peek().getPositionMatrix());
		boolean slim = "slim".equals(player.getModel()), visible = !player.isInvisible();
		if (hand == Hand.OFF_HAND) {
			if (main) {
				return yoyo.bothHands();
			}
			YoyoData d = YoyoData.read(player.getOffHandStack());
			OFF.look.finish = d.finish;
			OFF.look.bearing = d.bearing;
			OFF.look.angle = ClientCube.now() * 0.02f;
			OFF.look.rpm = 0;
			YoyoHands.draw(painter, view, yoyo.offHand(), OFF, 1 - yoyo.lead(), slim, visible, -1);
			return true;
		}
		if (!main) {
			return false;
		}
		CardPose pose = yoyo.hands();
		yoyo.scene.look.glow = Math.max(0.5f * pose.get(CardPose.GLOW), WeaponSense.rim(player, yoyo.rpm()));
		int at = yoyo.lead() == 0 ? CardPose.RX : CardPose.LX;
		WeaponSense.halo(player, view, consumers, pose.v[at], pose.v[at + 1] + 0.08f, pose.v[at + 2] - 0.05f, 0.17f, YoyoFx.color(yoyo.finish));
		YoyoHands.draw(painter, view, pose, yoyo.scene, yoyo.lead(), slim, visible, -1);
		yoyo.handView.set(view);
		yoyo.fingerInHand = true;
		yoyo.fingerAt = ClientCube.now();
		return true;
	}
}
