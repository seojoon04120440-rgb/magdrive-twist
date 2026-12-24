package com.magdrive_twist.mixin;

import net.fabricmc.fabric.api.resource.ModResourcePack;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourcePack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 이 모드가 넣은 건물·차원 자료는 안정된 것으로 친다. 다른 모드의 자료는 건드리지 않는다. */
@Mixin(Resource.class)
public abstract class OwnDataMixin {
	@Shadow
	@Final
	private ResourcePack pack;

	@Inject(method = "isAlwaysStable", at = @At("HEAD"), cancellable = true, require = 0)
	private void trickCasino$own(CallbackInfoReturnable<Boolean> info) {
		if (pack instanceof ModResourcePack mod && mod.getFabricModMetadata().getId().equals("magdrive_twist")) {
			info.setReturnValue(true);
		}
	}
}
