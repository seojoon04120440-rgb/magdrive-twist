package com.magdrive_twist.mixin;

import com.trick_casino.finish.Finisher;
import com.trick_casino.gear.GearEffects;
import com.trick_casino.gear.TarotEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 장비의 "받는 피해 감소", 회복량, 매달린 사나이의 낙하, 피니시 동안의 무적. */
@Mixin(LivingEntity.class)
public abstract class LivingGuardMixin {
	@Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
	private void trickCasino$guard(DamageSource source, float amount, CallbackInfoReturnable<Float> info) {
		if ((Object) this instanceof PlayerEntity player && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			boolean safe = Finisher.running(player) || source.isIn(DamageTypeTags.IS_FALL) && TarotEffects.noFall(player);
			info.setReturnValue(safe ? 0f : info.getReturnValueF() * GearEffects.guard(player));
		}
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	private float trickCasino$heal(float amount) {
		return (Object) this instanceof PlayerEntity player && !player.getWorld().isClient ? amount * GearEffects.heal(player) : amount;
	}
}
