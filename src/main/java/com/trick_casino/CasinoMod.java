package com.trick_casino;

import com.trick_casino.boss.Marks;
import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.finish.Finisher;
import com.trick_casino.gear.GearEffects;
import com.trick_casino.gear.TarotEffects;
import com.trick_casino.kit.Kit;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import com.trick_casino.ring.RingEntity;
import com.trick_casino.trick.Tricks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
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
		Tricks.register();
		RingEntity.register();
		GearEffects.register();
		TarotEffects.register();
		Finisher.register();
		Kit.register();
		Dungeons.register();
		Marks.register();
		if (FabricLoader.getInstance().isModLoaded("create")) {
			// Create 가 있으면 톱니벽과 황동이 들어간 카지노를 짓는다
			ResourceManagerHelper.registerBuiltinResourcePack(id("create_casino"), FabricLoader.getInstance().getModContainer("magdrive_twist").orElseThrow(), ResourcePackActivationType.ALWAYS_ENABLED);
		}
	}
}
