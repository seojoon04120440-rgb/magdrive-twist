package com.trick_casino.block;

import com.trick_casino.registry.CasinoBlocks;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;

/** 한 블록 자리에서 크게 그리는 상징물: 룰렛 간판, 네온, 돔, 바닥, 거대한 카드, 큰 샹들리에. */
public class LandmarkBlock extends DecorBlock implements BlockEntityProvider {
	public static final IntProperty KIND = IntProperty.of("kind", 0, 15);

	public LandmarkBlock(Settings settings) {
		super("landmark", settings, List.of(), false);
		setDefaultState(getDefaultState().with(KIND, 0));
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(KIND);
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.INVISIBLE;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new Landmark(pos, state);
	}

	public static class Landmark extends BlockEntity {
		public Landmark(BlockPos pos, BlockState state) {
			super(CasinoBlocks.LANDMARK_ENTITY, pos, state);
		}
	}
}
