package com.magdrive_twist.registry;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item MAGDRIVE_CUBE = Registry.register(Registries.ITEM, MagDriveTwistMod.id("magdrive_cube"),
			new MagDriveCubeItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
			entries.add(MAGDRIVE_CUBE);
			// 바로 궁극기를 써 볼 수 있는 100% 충전 큐브
			ItemStack charged = new ItemStack(MAGDRIVE_CUBE);
			CubeData d = new CubeData();
			d.cfopCharge = 100;
			d.write(charged);
			entries.add(charged);
		});
	}
}
