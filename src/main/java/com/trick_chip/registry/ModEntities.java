package com.trick_chip.registry;

import com.trick_chip.TrickChipMod;
import com.trick_chip.entity.TrickChipEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
	/** 포물선은 양쪽이 똑같이 계산한다. 땅에 닿거나 돌아올 때만 서버가 자리를 다시 알려 준다. */
	public static final EntityType<TrickChipEntity> TRICK_CHIP = Registry.register(Registries.ENTITY_TYPE, TrickChipMod.id("trick_chip"),
			FabricEntityTypeBuilder.<TrickChipEntity>create(SpawnGroup.MISC, TrickChipEntity::new).dimensions(EntityDimensions.fixed(0.35f, 0.35f))
					.trackRangeChunks(6).trackedUpdateRate(20).forceTrackedVelocityUpdates(false).disableSaving().disableSummon().fireImmune().build());

	private ModEntities() {
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
