package com.trick_casino.gear;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/** 장비의 등급과 옵션. NBT: Rarity, Options[{id, v}]. 옵션이 없으면 손에 들어온 순간 굴린다. */
public record GearData(GearRarity rarity, List<Option> options) {
	private static final String RARITY = "Rarity", OPTIONS = "Options";

	public record Option(Affix affix, int value) {
		/** 범위 안에서 얼마나 높은가 0~1. */
		public float quality() {
			return (value - affix.min) / (float) (affix.max - affix.min);
		}
	}

	public static GearData read(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		if (nbt == null) {
			return new GearData(GearRarity.COMMON, List.of());
		}
		List<Option> out = new ArrayList<>();
		for (NbtElement element : nbt.getList(OPTIONS, NbtElement.COMPOUND_TYPE)) {
			NbtCompound entry = (NbtCompound) element;
			Affix affix = Affix.byName(entry.getString("id"));
			// 같은 옵션이 겹치거나 범위를 벗어난 값은 받지 않는다
			if (affix != null && out.size() < 4 && out.stream().noneMatch(o -> o.affix == affix)) {
				out.add(new Option(affix, MathHelper.clamp(entry.getInt("v"), affix.min, affix.max)));
			}
		}
		return new GearData(GearRarity.byId(nbt.getInt(RARITY)), out);
	}

	public static boolean rolled(ItemStack stack) {
		return stack.getNbt() != null && stack.getNbt().contains(OPTIONS);
	}

	public void write(ItemStack stack) {
		NbtList list = new NbtList();
		for (Option option : options) {
			NbtCompound entry = new NbtCompound();
			entry.putString("id", option.affix.name());
			entry.putInt("v", option.value);
			list.add(entry);
		}
		stack.getOrCreateNbt().putInt(RARITY, rarity.ordinal());
		stack.getOrCreateNbt().put(OPTIONS, list);
	}

	public static GearData roll(GearRarity rarity, Random random) {
		List<Affix> pool = new ArrayList<>(List.of(Affix.values()));
		Collections.shuffle(pool, new java.util.Random(random.nextLong()));
		List<Option> out = new ArrayList<>();
		for (int i = 0; i < rarity.options; i++) {
			Affix affix = pool.get(i);
			// 높은 값일수록 드물다
			float t = rarity.floor + (1 - rarity.floor) * (float) Math.pow(random.nextFloat(), 1.5);
			out.add(new Option(affix, affix.min + Math.round((affix.max - affix.min) * t)));
		}
		out.sort(java.util.Comparator.comparingInt(o -> o.affix.ordinal()));
		return new GearData(rarity, List.copyOf(out));
	}
}
