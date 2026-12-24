package com.trick_pen.item;

import com.trick_pen.PenConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** 펜의 NBT. modWeight 0 = 라이트, 1 = 밸런스, 2 = 헤비 DC. rpm = 분당 회전수, spinPhase = 지금 몇 바퀴째의 어디인가(0~1), comboChain = 끊기지 않고 이어진 타격 수. */
public final class PenData {
	public int modWeight = PenConfig.BALANCED, comboChain;
	public float rpm = PenConfig.RPM_IDLE, spinPhase;

	public static PenData read(ItemStack stack) {
		PenData d = new PenData();
		NbtCompound nbt = stack.getNbt();
		if (nbt != null) {
			if (nbt.contains("modWeight")) {
				d.modWeight = MathHelper.clamp(nbt.getInt("modWeight"), 0, PenConfig.MODS - 1);
			}
			if (nbt.contains("rpm")) {
				float rpm = nbt.getFloat("rpm");
				d.rpm = Float.isFinite(rpm) ? MathHelper.clamp(rpm, 0f, PenConfig.RPM_MAX) : PenConfig.RPM_IDLE;
			}
			float phase = nbt.getFloat("spinPhase");
			d.spinPhase = Float.isFinite(phase) ? MathHelper.floorMod(phase, 1f) : 0f;
			d.comboChain = Math.max(0, nbt.getInt("comboChain"));
		}
		return d;
	}

	public void write(ItemStack stack) {
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putInt("modWeight", modWeight);
		nbt.putFloat("rpm", rpm);
		nbt.putFloat("spinPhase", spinPhase);
		nbt.putInt("comboChain", comboChain);
	}
}
