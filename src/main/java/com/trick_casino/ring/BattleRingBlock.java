package com.trick_casino.ring;

import com.trick_casino.block.DecorBlock;
import com.trick_casino.registry.CasinoBlocks;
import java.util.List;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 트릭 배틀 링의 종. 우클릭하면 둘레에 링이 솟고 겨루기가 시작된다. 둘이면 1:1, 혼자면 콤보 점수. */
public class BattleRingBlock extends DecorBlock implements BlockEntityProvider {
	public BattleRingBlock(Settings settings) {
		super("battle_ring", settings, List.of(new double[] {1, 0, 1, 15, 4, 15}, new double[] {5, 4, 5, 11, 22, 11}), true);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new RingEntity(pos, state);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		BlockEntityTicker<RingEntity> ticker = world.isClient ? RingEntity::clientTick : RingEntity::serverTick;
		return type == CasinoBlocks.RING_ENTITY ? (BlockEntityTicker<T>) ticker : null;
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (hand != Hand.MAIN_HAND || !(world.getBlockEntity(pos) instanceof RingEntity ring)) {
			return ActionResult.PASS;
		}
		if (player instanceof ServerPlayerEntity user) {
			ring.use(user);
		}
		return ActionResult.success(world.isClient);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
		if (!state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof RingEntity ring) {
			ring.call(false);
		}
		super.onStateReplaced(state, world, pos, next, moved);
	}
}
