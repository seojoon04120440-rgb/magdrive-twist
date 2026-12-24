package com.magdrive_twist.registry;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.item.MagDriveCubeItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item MAGDRIVE_CUBE = Registry.register(Registries.ITEM, MagDriveTwistMod.id("magdrive_cube"),
			new MagDriveCubeItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	/** 크리에이티브 탭은 com.cardistry_deck.registry.ModItemGroups 한 곳에서 만든다. */
	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 등록된다
	}
}
