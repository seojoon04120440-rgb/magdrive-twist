package com.trick_yoyo.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.client.anim.YoyoPose;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.joml.Matrix4f;

/** 1인칭. 손과 쥔 요요를 그리고, 줄이 시작되는 손가락 자리를 남겨 두면 TrickYoyoRenderer 가 거기서부터 줄을 잇는다. */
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
		yoyo.scene.look.glow = 0.5f * pose.get(CardPose.GLOW);
		YoyoHands.draw(painter, view, pose, yoyo.scene, yoyo.lead(), slim, visible, -1);
		float unit = YoyoHands.UNIT * pose.get(CardPose.SCALE);
		view.transformPosition(YoyoHands.anchor(pose, yoyo.lead(), unit).mul(unit), yoyo.finger);
		view.transformPosition(YoyoHands.prop(pose, yoyo.lead(), unit).mul(unit), yoyo.prop);
		yoyo.fingerInHand = true;
		yoyo.fingerAt = ClientCube.now();
		return true;
	}
}
