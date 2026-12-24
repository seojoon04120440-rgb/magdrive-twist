package com.trick_casino;

import com.trick_casino.boss.Marks;
import com.trick_casino.gear.GearEffects;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** 버려진 카지노: 부하 몹, 보스 딜러, 랜덤 옵션 장갑과 손목 밴드. */
public class CasinoMod implements ModInitializer {
	public static final String MOD_ID = "trick_casino";

	public static Identifier id(String path) {
		return new Identifier(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		CasinoSounds.register();
		CasinoBlocks.register();
		CasinoItems.register();
		CasinoEntities.register();
		CasinoPackets.registerServer();
		GearEffects.register();
		Marks.register();
	}
}
