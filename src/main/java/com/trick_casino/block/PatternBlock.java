package com.trick_casino.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;

/** 여러 칸이 모여 큰 무늬가 되는 바닥. 놓인 자리에 따라 조각이 정해진다. */
public class PatternBlock extends Block {
	private static final IntProperty FOUR = IntProperty.of("part", 0, 3), SIXTEEN = IntProperty.of("part", 0, 15);
	/** 블록이 만들어지는 동안 appendProperties 가 볼 값. 생성자보다 먼저 불리기 때문이다. */
	private static int building;
	private final int size;
	private final IntProperty part;

	private PatternBlock(Settings settings, int size) {
		super(settings);
		this.size = size;
		this.part = size == 2 ? FOUR : SIXTEEN;
	}

	public static PatternBlock of(Settings settings, int size) {
		building = size;
		return new PatternBlock(settings, size);
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(building == 2 ? FOUR : SIXTEEN);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext context) {
		return getDefaultState().with(part, Math.floorMod(context.getBlockPos().getZ(), size) * size + Math.floorMod(context.getBlockPos().getX(), size));
	}
}
