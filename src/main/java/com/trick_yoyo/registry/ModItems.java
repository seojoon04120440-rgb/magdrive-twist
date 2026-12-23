package com.trick_yoyo.registry;

import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.item.TrickYoyoItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item TRICK_YOYO = Registry.register(Registries.ITEM, TrickYoyoMod.id("trick_yoyo"), new TrickYoyoItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(TRICK_YOYO));
	}
}
