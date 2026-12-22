package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.entity.PlayingCardEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
	/** 날아가는 길은 처음 속도와 휨으로 양쪽이 똑같이 계산하므로 위치 패킷을 자주 보낼 필요가 없다. */
	public static final EntityType<PlayingCardEntity> PLAYING_CARD = Registry.register(Registries.ENTITY_TYPE, CardistryDeckMod.id("playing_card"),
			FabricEntityTypeBuilder.<PlayingCardEntity>create(SpawnGroup.MISC, PlayingCardEntity::new).dimensions(EntityDimensions.fixed(0.3f, 0.3f))
					.trackRangeChunks(6).trackedUpdateRate(40).forceTrackedVelocityUpdates(false).disableSaving().disableSummon().fireImmune().build());
	public static final EntityType<CardTrapEntity> CARD_TRAP = Registry.register(Registries.ENTITY_TYPE, CardistryDeckMod.id("card_trap"),
			FabricEntityTypeBuilder.<CardTrapEntity>create(SpawnGroup.MISC, CardTrapEntity::new).dimensions(EntityDimensions.fixed(1.6f, 0.4f))
					.trackRangeChunks(6).trackedUpdateRate(20).forceTrackedVelocityUpdates(false).disableSaving().disableSummon().fireImmune().build());

	private ModEntities() {
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
