package com.trick_yoyo;

import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.network.ModPackets;
import com.trick_yoyo.registry.ModEntities;
import com.trick_yoyo.registry.ModItems;
import com.trick_yoyo.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 그래비티 요요. 맥드라이브 트위스트와 같은 jar 에 들어 있는 네 번째 무기다. */
public class TrickYoyoMod implements ModInitializer {
	public static final String MOD_ID = "trick_yoyo";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.register();
		ModEntities.register();
		ModSounds.register();
		ModPackets.registerServer();
		YoyoCombat.register();
	}
}
