package com.magdrive_twist.mixin;

import com.trick_casino.gear.GearEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 장비의 "받는 피해 감소". */
@Mixin(LivingEntity.class)
public abstract class LivingGuardMixin {
	@Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
	private void trickCasino$guard(DamageSource source, float amount, CallbackInfoReturnable<Float> info) {
		if ((Object) this instanceof PlayerEntity player && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			info.setReturnValue(info.getReturnValueF() * GearEffects.guard(player));
		}
	}
}
