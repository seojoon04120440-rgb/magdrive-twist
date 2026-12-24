package com.flipping_balisong.client.render;

import com.flipping_balisong.client.ClientBalisong;
import com.flipping_balisong.item.BalisongData;
import com.magdrive_twist.client.render.GamePainter;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

/** 인벤토리·바닥·액자·왼손의 발리송. 플레이어가 주 손에 든 것은 BalisongFeature 와 BalisongFirstPerson 이 그린다. */
public final class BalisongItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		boolean held = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND, gui = mode == ModelTransformationMode.GUI;
		if (held && drawnByFeature(stack)) {
			return;
		}
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0.5f, 0.5f);
		// 칸 안에서는 막 펼쳐지는 순간으로 보여 준다. 길이가 반으로 줄어 그만큼 크게 그릴 수 있다
		float spread = gui || mode == ModelTransformationMode.FIXED ? 2.55f : 0f;
		switch (mode) {
			case GUI -> m.rotateX(0.18f).rotateY(-0.34f).rotateZ(-0.62f).scale(0.172f).translate(0, -2.35f, 0);
			case GROUND -> m.translate(0, 0.02f, 0).rotateX(0.35f).rotateZ(-0.78f).scale(0.090f);
			case FIXED -> m.rotateY((float) Math.PI).rotateZ(-0.62f).scale(0.165f).translate(0, -2.35f, 0);
			case HEAD -> m.scale(0.2f);
			default -> m.translate(0, 0.10f, 0).rotateY(1.57f).scale(0.050f);
		}
		boolean fine = !held && mode != ModelTransformationMode.GROUND;
		BalisongDrawer.draw(new GamePainter(consumers, light, overlay, null, gui), m, BalisongData.read(stack).finish, spread, spread, 0f, fine);
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientBalisong.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
