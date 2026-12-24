package com.magdrive_twist.mixin;

import com.mojang.serialization.Lifecycle;
import com.trick_casino.CasinoMod;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.dimension.DimensionOptions;
import net.minecraft.world.dimension.DimensionOptionsRegistryHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 지하 차원을 더했다는 이유로 월드를 열 때마다 "실험적 설정" 경고가 뜨지 않게 한다. */
@Mixin(DimensionOptionsRegistryHolder.class)
public abstract class DimensionLifecycleMixin {
	/** 차원이 셋보다 많으면 통째로 실험적이라고 보는 대신, 아래처럼 차원마다 따진다 (남의 차원은 원래대로). */
	@ModifyArg(method = "toConfig", at = @At(value = "INVOKE", target = "Lnet/minecraft/registry/SimpleRegistry;<init>(Lnet/minecraft/registry/RegistryKey;Lcom/mojang/serialization/Lifecycle;)V"), index = 1, require = 0)
	private Lifecycle trickCasino$each(Lifecycle all) {
		return Lifecycle.stable();
	}

	@Inject(method = "getLifecycle", at = @At("HEAD"), cancellable = true, require = 0)
	private static void trickCasino$stable(RegistryKey<DimensionOptions> key, DimensionOptions options, CallbackInfoReturnable<Lifecycle> info) {
		if (key.getValue().getNamespace().equals(CasinoMod.MOD_ID)) {
			info.setReturnValue(Lifecycle.stable());
		}
	}
}
