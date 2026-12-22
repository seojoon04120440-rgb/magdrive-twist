package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
	public static final Item CARDISTRY_DECK = Registry.register(Registries.ITEM, CardistryDeckMod.id("cardistry_deck"),
			new CardistryDeckItem(new FabricItemSettings().maxCount(1).fireproof().rarity(Rarity.EPIC)));

	private ModItems() {
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
			// 뒷면 네 종류. 금박은 바로 궁극기를 써 볼 수 있게 가득 채워 둔다
			for (int back = 0; back < DeckConfig.SKINS; back++) {
				ItemStack stack = new ItemStack(CARDISTRY_DECK);
				DeckData d = new DeckData();
				d.backDesign = back;
				d.flourishCharge = back == DeckConfig.GOLD ? 100 : 0;
				d.readyNotified = back == DeckConfig.GOLD;
				d.write(stack);
				entries.add(stack);
			}
		});
	}
}
