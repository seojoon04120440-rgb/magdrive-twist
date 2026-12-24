package com.flipping_balisong.item;

import com.flipping_balisong.BalisongConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** 발리송의 NBT. bladeFinish 0 = 새틴 스틸, 1 = 옵시디언, 2 = 길디드 엣지, 3 = 홀로. */
public final class BalisongData {
	public int finish, combo, parry;
	public float flipAngle;

	public static BalisongData read(ItemStack stack) {
		BalisongData d = new BalisongData();
		NbtCompound nbt = stack.getNbt();
		if (nbt != null) {
			d.finish = MathHelper.clamp(nbt.getInt("bladeFinish"), 0, BalisongConfig.FINISHES - 1);
			d.combo = MathHelper.clamp(nbt.getInt("comboStep"), 0, 2);
			d.parry = MathHelper.clamp(nbt.getInt("parryWindowTicks"), 0, BalisongConfig.PARRY_WINDOW);
			d.flipAngle = nbt.getFloat("flipAngle");
		}
		return d;
	}

	public void write(ItemStack stack) {
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putInt("bladeFinish", finish);
		nbt.putInt("comboStep", combo);
		nbt.putInt("parryWindowTicks", parry);
		nbt.putFloat("flipAngle", flipAngle);
	}
}
