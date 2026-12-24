package com.cardistry_deck.client.render;

import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.client.anim.CardPose;
import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.item.CardistryDeckItem;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.render.GamePainter;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** 1인칭. 바닐라의 "손에 든 아이템" 대신 두 손과 덱을 통째로 그린다. */
public final class DeckFirstPerson {
	private static final DeckRig RIG = new DeckRig();

	private DeckFirstPerson() {
	}

	/** @return true 면 바닐라가 그 손을 그리지 않는다 */
	public static boolean render(AbstractClientPlayerEntity player, Hand hand, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (!CardistryDeckItem.isHeld(player)) {
			return false;
		}
		ClientDeck deck = ClientDeck.of(player);
		deck.update(player);
		if (hand == Hand.OFF_HAND) {
			// 두 손을 다 쓰는 동안에는 왼손 물건을 잠깐 내린다
			return deck.busy() < 0;
		}
		RIG.skin = deck.data.backDesign;
		RIG.flow = deck.flow();
		RIG.bottom = deck.bottom();
		CardPose p = deck.hands();
		float share = MathHelper.clamp(p.get(CardPose.SPLIT), 0f, 1f);
		WeaponSense.halo(player, matrices.peek().getPositionMatrix(), consumers, MathHelper.lerp(share, p.get(CardPose.LX), p.get(CardPose.RX)), MathHelper.lerp(share, p.get(CardPose.LY), p.get(CardPose.RY)), MathHelper.lerp(share, p.get(CardPose.LZ), p.get(CardPose.RZ)), 0.21f, CardFx.color(deck.data.backDesign));
		CardHands.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, player.getSkinTexture()), new Matrix4f(matrices.peek().getPositionMatrix()), deck.hands(), RIG,
				"slim".equals(player.getModel()), !player.isInvisible(), deck.busy());
		return true;
	}
}
