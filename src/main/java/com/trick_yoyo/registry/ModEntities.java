package com.trick_yoyo.registry;

import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.entity.TrickYoyoEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
	/** 자리는 주인의 동작이 정한다. 다른 사람 화면에서 줄 끝이 매끄럽도록 매 틱 알려 준다. */
	public static final EntityType<TrickYoyoEntity> TRICK_YOYO = Registry.register(Registries.ENTITY_TYPE, TrickYoyoMod.id("trick_yoyo"),
			FabricEntityTypeBuilder.<TrickYoyoEntity>create(SpawnGroup.MISC, TrickYoyoEntity::new).dimensions(EntityDimensions.fixed(0.34f, 0.34f))
					.trackRangeChunks(6).trackedUpdateRate(1).forceTrackedVelocityUpdates(false).disableSaving().disableSummon().fireImmune().build());

	private ModEntities() {
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
