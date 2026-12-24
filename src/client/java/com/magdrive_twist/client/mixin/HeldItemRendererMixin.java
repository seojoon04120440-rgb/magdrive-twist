package com.magdrive_twist.client.mixin;

import com.cardistry_deck.client.render.DeckFirstPerson;
import com.flipping_balisong.client.render.BalisongFirstPerson;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.client.render.FirstPersonHands;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.render.ChipFirstPerson;
import com.trick_pen.client.render.PenFirstPerson;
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

/** 큐브, 카드 덱, 트릭 칩, 요요, 발리송, 펜을 들었을 때 1인칭 손을 우리 것으로 바꾼다. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
	@Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
	private void magdriveTwist$hands(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress,
			MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
		matrices.push();
		WeaponSense.shake(matrices);
		GamePainter.wear(player, player.getMainHandStack());
		boolean drawn = FirstPersonHands.render(player, hand, matrices, consumers, light) || DeckFirstPerson.render(player, hand, matrices, consumers, light)
				|| ChipFirstPerson.render(player, hand, matrices, consumers, light)
				|| YoyoFirstPerson.render(player, hand, matrices, consumers, light)
				|| BalisongFirstPerson.render(player, hand, matrices, consumers, light)
				|| PenFirstPerson.render(player, hand, matrices, consumers, light);
		GamePainter.bare();
		matrices.pop();
		if (drawn) {
			ci.cancel();
		}
	}
}
