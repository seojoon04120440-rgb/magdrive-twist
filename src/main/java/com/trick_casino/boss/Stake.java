package com.trick_casino.boss;

import net.minecraft.item.ItemStack;

/** 초대장에 거는 조건. 걸수록 딜러가 까다로워지고 전리품이 좋아진다. 순서가 곧 비트 번호. */
public enum Stake {
	/** 딜러의 쉬는 시간이 거의 없다. */
	QUICK,
	/** 내가 받는 피해 +50%. */
	GLASS,
	/** 부하가 계속 들어온다. */
	CROWD,
	/** 자세가 잘 안 무너진다. */
	POKER,
	/** 싸우는 동안 회복이 거의 안 된다. */
	DRY;

	private static final String KEY = "Stakes";
	public static final int ALL = (1 << values().length) - 1;

	public boolean in(int mask) {
		return (mask >> ordinal() & 1) != 0;
	}

	public static int read(ItemStack stack) {
		return stack.getNbt() == null ? 0 : stack.getNbt().getInt(KEY) & ALL;
	}

	public static void write(ItemStack stack, int mask) {
		if ((mask & ALL) == 0) {
			stack.removeSubNbt(KEY);
		} else {
			stack.getOrCreateNbt().putInt(KEY, mask & ALL);
		}
	}
}
