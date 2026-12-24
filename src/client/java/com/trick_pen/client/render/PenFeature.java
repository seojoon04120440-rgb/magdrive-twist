package com.trick_pen.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.trick_pen.client.ClientPen;
import com.trick_pen.item.TrickPenItem;
import com.magdrive_twist.client.render.GamePainter;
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

/** 3인칭 펜. 손의 자리에서 1인칭과 똑같이 돈다. */
public final class PenFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public PenFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (com.trick_casino.client.fx.FinisherFx.of(player) != null) {
			return; // 피니시 동안에는 큰 것이 따로 그려진다
		}
		ClientPen pen = ClientPen.of(player);
		pen.update(player);
		if (pen.weight <= 0.001f || !TrickPenItem.isHeld(player)) {
			return;
		}
		boolean right = pen.lead() == 0;
		Matrix4f hand = right ? pen.solver.rightHand : pen.solver.leftHand, base = new Matrix4f(matrices.peek().getPositionMatrix()).scale(1f / 16f);
		if (pen.weight < 0.999f) {
			ModelPart arm = right ? getContextModel().rightArm : getContextModel().leftArm;
			Vector3f at = new Matrix4f().translate(arm.pivotX, arm.pivotY, arm.pivotZ).rotateZ(arm.roll).rotateY(arm.yaw).rotateX(arm.pitch).transformPosition(new Vector3f(right ? -1f : 1f, 10f, -2.5f));
			base.translate(at.sub(pen.solver.scene.transformPosition(hand.transformPosition(new Vector3f()))).mul(1f - pen.weight));
		}
		base.mul(pen.solver.scene).mul(hand);
		boolean fine = player.squaredDistanceTo(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 12;
		GamePainter painter = GamePainter.held(player, consumers, light, OverlayTexture.DEFAULT_UV, null);
		// 멀리서도 도는 것이 보이도록 3인칭에서는 조금 키운다
		PenDrawer.draw(painter, base.mul(PenHands.pen(pen.pen(), right ? 1 : -1)).scale(1.3f), pen.mod, pen.body().get(CardPose.GLOW), fine);
	}
}
