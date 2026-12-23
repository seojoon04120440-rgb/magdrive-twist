package com.magdrive_twist.client.mixin;

import com.cardistry_deck.client.render.DeckFirstPerson;
import com.magdrive_twist.client.render.FirstPersonHands;
import com.trick_chip.client.render.ChipFirstPerson;
import com.trick_yoyo.client.render.YoyoFirstPerson;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 큐브, 카드 덱, 트릭 칩, 요요를 들었을 때 1인칭 손을 우리 것으로 바꾼다. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
	private void magdriveTwist$hands(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress,
			MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
		if (FirstPersonHands.render(player, hand, matrices, consumers, light) || DeckFirstPerson.render(player, hand, matrices, consumers, light)
				|| ChipFirstPerson.render(player, hand, matrices, consumers, light)
				|| YoyoFirstPerson.render(player, hand, matrices, consumers, light)) {
			ci.cancel();
		}
	}
}
