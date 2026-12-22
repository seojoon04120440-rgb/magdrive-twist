package com.magdrive_twist.mixin;

import com.magdrive_twist.combat.Magnetics;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 자석에 고정된 몹은 AI 를 건너뛴다. 넉백과 중력은 그대로라서 끌리고 날아가는 것은 자연스럽다. */
@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
	@Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
	private void magdriveTwist$locked(CallbackInfo ci) {
		MobEntity self = (MobEntity) (Object) this;
		if (!self.getWorld().isClient && Magnetics.isLocked(self)) {
			self.setForwardSpeed(0f);
			self.setSidewaysSpeed(0f);
			self.setUpwardSpeed(0f);
			self.setJumping(false);
			ci.cancel();
		}
	}
}
