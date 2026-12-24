package com.flipping_balisong;

import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.network.ModPackets;
import com.flipping_balisong.registry.ModItems;
import com.flipping_balisong.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 플리핑 발리송. 맥드라이브 트위스트와 같은 jar 에 들어 있는 다섯 번째 무기다. */
public class BalisongMod implements ModInitializer {
	public static final String MOD_ID = "flipping_balisong";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.register();
		ModSounds.register();
		ModPackets.registerServer();
		BalisongCombatHandler.register();
	}
}
