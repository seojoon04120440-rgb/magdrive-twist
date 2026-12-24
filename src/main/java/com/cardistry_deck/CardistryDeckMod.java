package com.cardistry_deck;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.network.ModPackets;
import com.cardistry_deck.registry.ModEntities;
import com.cardistry_deck.registry.ModItemGroups;
import com.cardistry_deck.registry.ModItems;
import com.cardistry_deck.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 카디스트리 플레잉 카드. 맥드라이브 트위스트와 같은 jar 에 들어 있고, 이름공간만 따로 쓴다. */
public class CardistryDeckMod implements ModInitializer {
	public static final String MOD_ID = "cardistry_deck";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModEntities.register();
		ModItems.register();
		ModItemGroups.register();
		ModPackets.registerServer();
		FlourishHandler.register();
	}
}
