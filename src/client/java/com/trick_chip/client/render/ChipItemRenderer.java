package com.trick_chip.client.render;

import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.ClientChip;
import com.trick_chip.item.ChipData;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

/** 인벤토리·바닥·액자·왼손의 칩. 플레이어가 주 손에 든 것은 ChipFeature 와 ChipFirstPerson 이 그린다. */
public final class ChipItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		boolean held = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND;
		if (held && drawnByFeature(stack)) {
			return;
		}
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0.5f, 0.5f);
		boolean gui = mode == ModelTransformationMode.GUI;
		switch (mode) {
			case GUI -> m.rotateX(0.42f).rotateY(-0.46f).rotateZ(0.2f).scale(0.45f);
			case GROUND -> m.rotateX(0.35f).scale(0.26f);
			case FIXED -> m.rotateY((float) Math.PI).scale(0.42f);
			case HEAD -> m.scale(0.8f);
			default -> m.translate(0, 0.02f, 0.02f).rotateX(0.5f).scale(0.17f);
		}
		ChipDrawer.draw(new GamePainter(consumers, light, overlay, null, gui), m, ChipData.skin(stack), mode != ModelTransformationMode.GROUND && !held, 0f);
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientChip.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
