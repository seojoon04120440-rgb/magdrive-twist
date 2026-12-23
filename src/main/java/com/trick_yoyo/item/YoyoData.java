package com.trick_yoyo.item;

import com.trick_yoyo.YoyoConfig;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

/** 요요의 NBT. */
public final class YoyoData {
	public int bearing = YoyoConfig.UNRESPONSIVE, finish, combo;
	public float rpm;
	public boolean sleeping;
	/** 지금 던져진 요요 엔티티. 손에 있으면 null. */
	@Nullable
	public UUID entity;

	public static YoyoData read(ItemStack stack) {
		YoyoData d = new YoyoData();
		NbtCompound nbt = stack.getNbt();
		if (nbt != null && nbt.contains("bearingMode")) {
			d.bearing = nbt.getInt("bearingMode") == YoyoConfig.RESPONSIVE ? YoyoConfig.RESPONSIVE : YoyoConfig.UNRESPONSIVE;
			d.finish = MathHelper.clamp(nbt.getInt("bodyFinish"), 0, YoyoConfig.FINISHES - 1);
			d.combo = MathHelper.clamp(nbt.getInt("yoyoCombo"), 0, 2);
			d.rpm = MathHelper.clamp(nbt.getFloat("rpm"), 0f, YoyoConfig.MAX_RPM);
			d.sleeping = nbt.getBoolean("isSleeping");
			d.entity = nbt.containsUuid("yoyoEntityUuid") ? nbt.getUuid("yoyoEntityUuid") : null;
		}
		return d;
	}

	public void write(ItemStack stack) {
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putInt("bearingMode", bearing);
		nbt.putInt("bodyFinish", finish);
		nbt.putInt("yoyoCombo", combo);
		nbt.putFloat("rpm", rpm);
		nbt.putBoolean("isSleeping", sleeping);
		if (entity == null) {
			nbt.remove("yoyoEntityUuid");
		} else {
			nbt.putUuid("yoyoEntityUuid", entity);
		}
	}
}
