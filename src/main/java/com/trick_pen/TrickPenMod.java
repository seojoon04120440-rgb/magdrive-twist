package com.trick_pen;

import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_pen.network.ModPackets;
import com.trick_pen.registry.ModItems;
import com.trick_pen.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 트릭 펜. 맥드라이브 트위스트와 같은 jar 에 들어 있는 여섯 번째 무기다. */
public class TrickPenMod implements ModInitializer {
	public static final String MOD_ID = "trick_pen";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.register();
		ModSounds.register();
		ModPackets.registerServer();
		PenSpinCombatHandler.register();
	}
}
