package com.magdrive_twist.client.render;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.cube.SolveScript;
import com.magdrive_twist.item.CubeData;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

/** 인벤토리·바닥·액자·몹의 손에 있는 큐브. 플레이어가 주 손에 든 것은 CubeFeature 와 FirstPersonHands 가 그린다. */
public final class CubeItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		if ((mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND) && drawnByFeature(stack)) {
			return;
		}
		matrices.push();
		matrices.translate(0.5f, 0.5f, 0.5f);
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix());
		float size = switch (mode) {
			case GUI -> {
				m.rotateX((float) Math.toRadians(30)).rotateY((float) Math.toRadians(-40));
				yield 0.205f;
			}
			case GROUND -> 0.12f;
			case FIXED -> {
				m.rotateY((float) Math.PI).rotateX((float) Math.toRadians(24)).rotateY((float) Math.toRadians(-34));
				yield 0.19f;
			}
			case HEAD -> 0.36f;
			case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
				m.translate(0f, 0.12f, 0f).rotateX((float) Math.toRadians(20)).rotateY((float) Math.toRadians(-25));
				yield 0.11f;
			}
			default -> {
				m.translate(0f, 0f, 0.06f);
				yield 0.11f;
			}
		};
		CubeLook look = new CubeLook().progress(SolveScript.progressForCharge(CubeData.read(stack).cfopCharge));
		look.highDetail = false;
		look.gloss = mode == ModelTransformationMode.GUI ? 0.8f : 1f;
		CubeDrawer.draw(new GamePainter(consumers, light, overlay, null, mode == ModelTransformationMode.GUI), m.scale(size), look);
		matrices.pop();
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientCube.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
