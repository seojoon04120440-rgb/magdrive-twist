package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

/** 여섯 무기가 함께 들어가는 단 하나의 크리에이티브 탭. 다른 탭에는 넣지 않는다. */
public final class ModItemGroups {
	public static final RegistryKey<ItemGroup> MAIN = RegistryKey.of(RegistryKeys.ITEM_GROUP, CardistryDeckMod.id("main"));

	private ModItemGroups() {
	}

	/** 탭에 놓이는 순서. 무기 하나에 한 칸씩이다. */
	public static List<Item> order() {
		return List.of(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE, ModItems.CARDISTRY_DECK, com.trick_chip.registry.ModItems.TRICK_CHIP, com.trick_yoyo.registry.ModItems.TRICK_YOYO,
				com.flipping_balisong.registry.ModItems.FLIPPING_BALISONG, com.trick_pen.registry.ModItems.TRICK_PEN);
	}

	public static void register() {
		Registry.register(Registries.ITEM_GROUP, MAIN, FabricItemGroup.builder().icon(() -> new ItemStack(ModItems.CARDISTRY_DECK)).displayName(Text.translatable("itemGroup.cardistry_deck.main"))
				.entries((context, entries) -> order().forEach(entries::add)).build());
	}
}
