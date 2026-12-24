package com.trick_yoyo.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.item.TrickYoyoItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 3인칭: 손에 쥔 요요와, 줄이 시작되는 손끝의 자리. */
public final class YoyoFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public YoyoFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (com.trick_casino.client.fx.FinisherFx.of(player) != null) {
			return; // 피니시 동안에는 큰 것이 따로 그려진다
		}
		ClientYoyo yoyo = ClientYoyo.of(player);
		yoyo.update(player);
		Matrix4f model = new Matrix4f(matrices.peek().getPositionMatrix()).scale(1f / 16f);
		// 팔 상자의 끝 한가운데. 다른 무기로 바꿔 든 뒤에도 줄은 손에 이어져 있다
		ModelPart arm = yoyo.lead() == 0 ? getContextModel().rightArm : getContextModel().leftArm;
		Matrix4f tip = new Matrix4f().translate(arm.pivotX, arm.pivotY, arm.pivotZ).rotateZ(arm.roll).rotateY(arm.yaw).rotateX(arm.pitch);
		model.transformPosition(tip.transformPosition(new Vector3f(yoyo.lead() == 0 ? -1f : 1f, 9.6f, 0f)), yoyo.finger);
		yoyo.fingerInHand = false;
		yoyo.fingerAt = ClientCube.now();
		if (yoyo.weight <= 0.001f || !TrickYoyoItem.isHeld(player)) {
			return;
		}
		if (yoyo.weight < 0.999f) {
			Vector3f hand = tip.transformPosition(new Vector3f(yoyo.lead() == 0 ? -1f : 1f, 10f, -2f));
			model.translate(hand.sub(yoyo.solver.center).mul(1f - yoyo.weight));
		}
		model.mul(yoyo.solver.scene);
		CardPose pose = yoyo.body();
		yoyo.scene.look.glow = Math.max(0.5f * pose.get(CardPose.GLOW), WeaponSense.rim(player, yoyo.rpm()));
		boolean fine = player.squaredDistanceTo(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 12;
		YoyoHands.yoyo(GamePainter.held(player, consumers, light, OverlayTexture.DEFAULT_UV, null), model, pose, yoyo.scene, yoyo.lead(), yoyo.solver.unit, fine);
	}
}
