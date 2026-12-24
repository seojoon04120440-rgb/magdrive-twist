package com.magdrive_twist.mixin;

import com.trick_casino.gear.GearHolder;
import com.trick_casino.gear.GearInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 플레이어에게 장갑과 손목 밴드 칸을 붙이고 함께 저장한다. */
@Mixin(PlayerEntity.class)
public abstract class PlayerGearMixin implements GearHolder {
	@Unique
	private GearInventory trickCasino$inventory;

	@Override
	public GearInventory trickCasino$gear() {
		if (trickCasino$inventory == null) {
			trickCasino$inventory = new GearInventory((PlayerEntity) (Object) this);
		}
		return trickCasino$inventory;
	}

	@Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
	private void trickCasino$write(NbtCompound nbt, CallbackInfo ci) {
		trickCasino$gear().write(nbt);
	}

	@Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
	private void trickCasino$read(NbtCompound nbt, CallbackInfo ci) {
		trickCasino$gear().read(nbt);
	}
}
