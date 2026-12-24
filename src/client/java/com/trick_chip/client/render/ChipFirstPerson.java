package com.trick_chip.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.cardistry_deck.client.fx.CardFx;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.ClientChip;
import com.trick_chip.item.ChipData;
import com.trick_chip.item.TrickChipItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import org.joml.Matrix4f;

/** 1인칭. 너클 롤과 던지는 손을 그린다. 왼손에 들었을 때는 바깥으로 비켜서 굴린다. */
public final class ChipFirstPerson {
	private ChipFirstPerson() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		boolean main = TrickChipItem.isHeld(player), off = TrickChipItem.inOffHand(player);
		if (!main && !off) {
			return false;
		}
		ClientChip chip = ClientChip.of(player);
		chip.update(player);
		if (hand == Hand.OFF_HAND) {
			if (main && chip.bothHands()) {
				return true;
			}
			if (off) {
				draw(player, matrices, consumers, light, chip.offHand(), ChipData.skin(player.getOffHandStack()), chip.beat() + 2.5f, 0f);
			}
			return off;
		}
		if (main) {
			CardPose p = chip.hands();
			boolean left = p.get(CardPose.RIGHT_OUT) > p.get(CardPose.LEFT_OUT);
			WeaponSense.halo(player, matrices.peek().getPositionMatrix(), consumers, p.get(left ? CardPose.LX : CardPose.RX), p.get(left ? CardPose.LY : CardPose.RY) + 0.07f, p.get(left ? CardPose.LZ : CardPose.RZ) - 0.08f, 0.15f, CardFx.color(chip.skin));
			draw(player, matrices, consumers, light, chip.hands(), chip.skin, chip.beat(), chip.hands().get(CardPose.GLOW));
		}
		return main;
	}

	private static void draw(AbstractClientPlayerEntity player, MatrixStack matrices, VertexConsumerProvider consumers, int light, CardPose pose, int skin, float beat, float glow) {
		ChipHands.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture()), new Matrix4f(matrices.peek().getPositionMatrix()), pose, skin, beat, ClientCube.now(), glow,
				"slim".equals(player.getModel()), !player.isInvisible(), -1);
	}
}
