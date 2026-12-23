package com.trick_chip;

import com.trick_chip.combat.ChipCombat;
import com.trick_chip.network.ModPackets;
import com.trick_chip.registry.ModEntities;
import com.trick_chip.registry.ModItems;
import com.trick_chip.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 트릭 칩. 큐브, 카드 덱과 같은 jar 에 들어 있고 이름공간만 따로 쓴다. */
public class TrickChipMod implements ModInitializer {
	public static final String MOD_ID = "trick_chip";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModSounds.register();
		ModEntities.register();
		ModItems.register();
		ModPackets.registerServer();
		ChipCombat.register();
	}
}
