package com.trick_casino.block;

import com.trick_casino.dungeon.Dungeons;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 승강기 단추. 지하에서 누르면 밖으로 나간다. 집에 놓으면 장식이다. */
public class LiftPanelBlock extends DecorBlock {
	public LiftPanelBlock(Settings settings) {
		super("lift_panel", settings, List.of(new double[] {4, 2, 13, 12, 15, 16}), true);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (!Dungeons.inside(world) && Dungeons.of(player) == null) {
			return ActionResult.PASS;
		}
		if (player instanceof ServerPlayerEntity user) {
			Dungeons.panel(user);
		}
		return ActionResult.success(world.isClient);
	}
}
