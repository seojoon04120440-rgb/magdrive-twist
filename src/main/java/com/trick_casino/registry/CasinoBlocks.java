package com.trick_casino.registry;

import com.trick_casino.CasinoMod;
import com.trick_casino.block.DealerTableBlock;
import com.trick_casino.block.DealerTableEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class CasinoBlocks {
	public static final Block DEALER_TABLE = Registry.register(Registries.BLOCK, CasinoMod.id("dealer_table"), new DealerTableBlock(FabricBlockSettings.create().mapColor(MapColor.DARK_GREEN).strength(2.5f, 1200f).sounds(BlockSoundGroup.WOOD).nonOpaque().luminance(state -> 7)));
	public static final BlockEntityType<DealerTableEntity> TABLE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("dealer_table"), FabricBlockEntityTypeBuilder.create(DealerTableEntity::new, DEALER_TABLE).build());

	private CasinoBlocks() {
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
