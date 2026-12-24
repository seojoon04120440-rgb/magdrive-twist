package com.trick_chip.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.ClientChip;
import com.trick_chip.item.TrickChipItem;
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

/** 3인칭 칩. ChipSolver 가 정한 손의 자리에 그린다. */
public final class ChipFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public ChipFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (com.trick_casino.client.fx.FinisherFx.of(player) != null) {
			return; // 피니시 동안에는 큰 것이 따로 그려진다
		}
		ClientChip chip = ClientChip.of(player);
		chip.update(player);
		if (chip.weight <= 0.001f || !TrickChipItem.isHeld(player)) {
			return;
		}
		Matrix4f base = new Matrix4f(matrices.peek().getPositionMatrix()).scale(1f / 16f);
		if (chip.weight < 0.999f) {
			ModelPart arm = getContextModel().rightArm;
			Vector3f hand = new Matrix4f().translate(arm.pivotX, arm.pivotY, arm.pivotZ).rotateZ(arm.roll).rotateY(arm.yaw).rotateX(arm.pitch).transformPosition(new Vector3f(-1f, 10f, -2.5f));
			base.translate(hand.sub(chip.solver.center).mul(1f - chip.weight));
		}
		base.mul(chip.solver.scene);
		CardPose pose = chip.body();
		boolean fine = player.squaredDistanceTo(MinecraftClient.getInstance().gameRenderer.getCamera().getPos()) < 6;
		GamePainter painter = GamePainter.held(player, consumers, light, OverlayTexture.DEFAULT_UV, null);
		float glow = pose.get(CardPose.GLOW);
		if (pose.get(CardPose.RIGHT_OUT) < 0.95f) {
			ChipHands.chips(painter, new Matrix4f(base).mul(chip.solver.rightHand), pose, 0, chip.skin, chip.beat(), glow, fine);
		}
		if (pose.get(CardPose.LEFT_OUT) < 0.95f) {
			ChipHands.chips(painter, new Matrix4f(base).mul(chip.solver.leftHand), pose, 1, chip.skin, chip.beat(), glow, fine);
		}
		ChipHands.cascade(painter, base, chip.solver.leftHand, chip.solver.rightHand, pose, chip.skin, ClientCube.now(), glow, fine);
	}
}
