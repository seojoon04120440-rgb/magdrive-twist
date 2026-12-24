package com.magdrive_twist.mixin;

import com.mojang.serialization.Lifecycle;
import com.trick_casino.CasinoMod;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.dimension.DimensionOptionsRegistryHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 지하 차원을 더했다는 이유로 월드를 열 때마다 "실험적 설정" 경고가 뜨지 않게 한다. */
@Mixin(DimensionOptionsRegistryHolder.class)
public abstract class DimensionLifecycleMixin {
	@Inject(method = "getLifecycle", at = @At("HEAD"), cancellable = true, require = 0)
	private static void trickCasino$stable(RegistryKey<DimensionOptions> key, DimensionOptions options, CallbackInfoReturnable<Lifecycle> info) {
		if (key.getValue().getNamespace().equals(CasinoMod.MOD_ID)) {
			info.setReturnValue(Lifecycle.stable());
		}
	}
}
