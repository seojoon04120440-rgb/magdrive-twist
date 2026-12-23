package com.trick_yoyo.client.render;

import com.magdrive_twist.client.render.GamePainter;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.item.YoyoData;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 인벤토리·바닥·액자·왼손의 요요. 플레이어가 주 손에 든 것은 YoyoFeature 와 YoyoFirstPerson 이 그린다. */
public final class YoyoItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	private static final List<Vector3f> STRING = List.of(new Vector3f(0.10f, 0.18f, 0), new Vector3f(0.05f, 0.7f, 0), new Vector3f(0.12f, 1.15f, 0), new Vector3f(0.42f, 1.42f, 0), new Vector3f(0.72f, 1.24f, 0), new Vector3f(0.62f, 0.98f, 0), new Vector3f(0.36f, 1.06f, 0), new Vector3f(0.28f, 1.30f, 0));

	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		boolean held = mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND, gui = mode == ModelTransformationMode.GUI;
		if (held && drawnByFeature(stack)) {
			return;
		}
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix()).translate(0.5f, 0.5f, 0.5f);
		switch (mode) {
			case GUI -> m.translate(-0.02f, -0.05f, 0).rotateX(0.38f).rotateY(-0.72f).scale(0.37f);
			case GROUND -> m.rotateX(0.3f).scale(0.21f);
			case FIXED -> m.rotateY((float) Math.PI - 0.5f).rotateX(0.3f).scale(0.36f);
			case HEAD -> m.scale(0.6f);
			default -> m.translate(0, 0.02f, 0.02f).rotateY(1.2f).scale(0.15f);
		}
		YoyoData d = YoyoData.read(stack);
		YoyoDrawer.Look look = new YoyoDrawer.Look();
		look.finish = d.finish;
		look.bearing = d.bearing;
		look.fine = !held && mode != ModelTransformationMode.GROUND;
		GamePainter painter = new GamePainter(consumers, light, overlay, null, gui);
		YoyoDrawer.draw(painter, m, look);
		if (!held) {
			YoyoDrawer.string(painter, m, STRING, 0.045f, d.finish, look.fine, 0);
		}
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientYoyo.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
