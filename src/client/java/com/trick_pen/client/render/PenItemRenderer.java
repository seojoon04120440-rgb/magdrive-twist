package com.trick_pen.client.render;

import com.magdrive_twist.client.render.GamePainter;
import com.trick_pen.client.ClientPen;
import com.trick_pen.item.PenData;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

/** 인벤토리·바닥·액자·왼손의 펜. 플레이어가 주 손에 든 것은 PenFeature 와 PenFirstPerson 이 그린다. */
public final class PenItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		boolean held = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND, gui = mode == ModelTransformationMode.GUI;
		if (held && drawnByFeature(stack)) {
			return;
		}
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0.5f, 0.5f);
		// 작은 칸에서도 펜으로 읽히도록 칸 안에서는 굵기를 키운다
		switch (mode) {
			case GUI -> m.rotateX(0.10f).rotateZ(-0.785f).rotateY(0.62f).scale(0.235f, 0.150f, 0.235f);
			case GROUND -> m.translate(0, 0.02f, 0).rotateX(0.35f).rotateZ(-0.78f).scale(0.110f, 0.092f, 0.110f);
			case FIXED -> m.rotateY((float) Math.PI).rotateZ(-0.785f).rotateY(0.62f).scale(0.200f, 0.150f, 0.200f);
			case HEAD -> m.scale(0.2f);
			default -> m.translate(0, 0.10f, 0).rotateY(1.57f).scale(0.060f, 0.050f, 0.060f);
		}
		PenDrawer.draw(new GamePainter(consumers, light, overlay, null, gui), m, PenData.read(stack).modWeight, 0f, !held && mode != ModelTransformationMode.GROUND);
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientPen.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
