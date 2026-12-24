package com.cardistry_deck.client.render;

import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.item.CardistryDeckItem;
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

/** 3인칭 덱. CardSolver 가 정한 자리에 그리고, 두 팔이 그 자리로 온다. */
public final class DeckFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	public DeckFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance,
			float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (com.trick_casino.client.fx.FinisherFx.of(player) != null) {
			return; // 피니시 동안에는 큰 것이 따로 그려진다
		}
		ClientDeck deck = ClientDeck.of(player);
		deck.update(player);
		if (deck.weight <= 0.001f || !CardistryDeckItem.isHeld(player)) {
			return;
		}
		Matrix4f base = new Matrix4f(matrices.peek().getPositionMatrix()).scale(1f / 16f);
		if (deck.weight < 0.999f) {
			// 자세가 풀리는 동안에는 오른손 쪽으로 옮겨 간다
			ModelPart arm = getContextModel().rightArm;
			Vector3f hand = new Matrix4f().translate(arm.pivotX, arm.pivotY, arm.pivotZ).rotateZ(arm.roll).rotateY(arm.yaw).rotateX(arm.pitch).transformPosition(new Vector3f(-1f, 10f, -2.5f));
			base.translate(hand.sub(deck.solver.center).mul(1f - deck.weight));
		}
		double distance = player.squaredDistanceTo(MinecraftClient.getInstance().gameRenderer.getCamera().getPos());
		DeckRig rig = deck.solver.rig;
		rig.fine = distance < 25;
		rig.far = distance > 49;
		rig.fanCards = distance < 100 ? 30 : 16;
		DeckDrawer.draw(GamePainter.held(player, consumers, light, OverlayTexture.DEFAULT_UV, null), base.mul(deck.solver.scene), rig);
	}
}
