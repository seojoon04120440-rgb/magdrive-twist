package com.cardistry_deck.client.render;

import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.client.render.Painter;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.joml.Matrix4f;

/** 인벤토리·바닥·액자·몹의 손에 있는 덱. 플레이어가 주 손에 든 것은 DeckFeature 와 DeckFirstPerson 이 그린다. */
public final class DeckItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	private static final CardMesh MESH = new CardMesh();

	@Override
	public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
		if ((mode == ModelTransformationMode.THIRD_PERSON_RIGHT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND) && drawnByFeature(stack)) {
			return;
		}
		matrices.push();
		matrices.translate(0.5f, 0.5f, 0.5f);
		Matrix4f m = new Matrix4f(matrices.peek().getPositionMatrix());
		float size = switch (mode) {
			case GUI -> 0.195f;
			case GROUND -> 0.11f;
			case FIXED -> {
				m.rotateY((float) Math.PI);
				yield 0.19f;
			}
			case HEAD -> 0.34f;
			default -> 0.10f;
		};
		boolean gui = mode == ModelTransformationMode.GUI;
		icon(new GamePainter(consumers, light, overlay, null, gui), m.scale(size), DeckData.read(stack).backDesign, mode != ModelTransformationMode.FIXED);
		matrices.pop();
	}

	/** 덱 한 벌 뒤로 에이스와 킹이 부채처럼 나와 있는 모양. */
	public static void icon(Painter painter, Matrix4f m, int skin, boolean far) {
		MESH.reset();
		int[] cards = {0, 25, 37};
		for (int i = 0; i < 3; i++) {
			MESH.card(new Matrix4f().translate(-0.15f, -0.25f, -0.32f - i * 0.05f).translate(0, -1.5f, 0).rotateZ((float) Math.toRadians(-24 - i * 19)).translate(0, 1.5f, 0).rotateY((float) Math.PI), cards[i], skin, 0f, true, 1f);
		}
		MESH.packet(new Matrix4f().translate(-0.42f, -0.12f, 0).rotateZ((float) Math.toRadians(9)).rotateX(-0.32f).rotateY(-0.42f), 48, 12, skin, 0f, 0.06f, true);
		DeckDrawer.flush(painter, m, MESH, skin, far, 0f);
	}

	private static boolean drawnByFeature(ItemStack stack) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world != null) {
			for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
				if (player.getMainHandStack() == stack) {
					return ClientDeck.of(player).weight > 0.001f;
				}
			}
		}
		return false;
	}
}
