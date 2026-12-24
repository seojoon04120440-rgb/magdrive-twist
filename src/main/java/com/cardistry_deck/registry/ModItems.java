package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.item.CardistryDeckItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item CARDISTRY_DECK = Registry.register(Registries.ITEM, CardistryDeckMod.id("cardistry_deck"),
			new CardistryDeckItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	/** 크리에이티브 탭은 com.cardistry_deck.registry.ModItemGroups 한 곳에서 만든다. */
	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 등록된다
	}
}
