package com.magdrive_twist.client.render;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.anim.HandPose;
import com.magdrive_twist.item.MagDriveCubeItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.joml.Matrix4f;

/** 1인칭. 바닐라의 "손에 든 아이템" 대신 두 손과 큐브를 통째로 그린다. */
public final class FirstPersonHands {
	private FirstPersonHands() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (!MagDriveCubeItem.isHeld(player)) {
			return false;
		}
		ClientCube cube = ClientCube.of(player);
		cube.update(player);
		if (hand == Hand.OFF_HAND) {
			// 궁극기는 늘 두 손으로 푼다. 평소에 왼손에 든 것이 있으면 한 손 솔빙이라 그대로 보인다
			return cube.solving() || player.getOffHandStack().isEmpty();
		}
		boolean bothHands = player.getOffHandStack().isEmpty() || cube.solving();
		Matrix4f view = matrices.peek().getPositionMatrix();
		float[] at = cube.hands().v;
		WeaponSense.halo(player, view, consumers, at[HandPose.X] * (player.getMainArm() == Arm.LEFT ? -1f : 1f), at[HandPose.Y], at[HandPose.Z], 0.30f, cube.silk() ? 0xB48CFF : 0xFFB84A);
		FirstPersonDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture()), new Matrix4f(view), cube.hands(), cube.look(true), cube.fingers,
				"slim".equals(player.getModel()), !player.isInvisible(), bothHands, player.getMainArm() == Arm.LEFT);
		return true;
	}
}
