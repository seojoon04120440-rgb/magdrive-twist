package com.flipping_balisong.registry;

import com.flipping_balisong.BalisongMod;
import com.flipping_balisong.item.FlippingBalisongItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item FLIPPING_BALISONG = Registry.register(Registries.ITEM, BalisongMod.id("flipping_balisong"), new FlippingBalisongItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(FLIPPING_BALISONG));
	}
}
