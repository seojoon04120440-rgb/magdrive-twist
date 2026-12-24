package com.trick_casino.item;

import com.trick_casino.entity.GhostTrainEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** 유령 승차권. 밤에 하늘이 트인 곳에서 쓰면 열차가 온다. */
public class TrainTicketItem extends NoteItem {
	public TrainTicketItem(Settings settings) {
		super("train_ticket", settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!(world instanceof ServerWorld server) || !(player instanceof ServerPlayerEntity user)) {
			return TypedActionResult.success(stack);
		}
		long time = world.getTimeOfDay() % 24000;
		if (world.getRegistryKey() != World.OVERWORLD || time < 13000 || time > 22500 || !world.isSkyVisible(player.getBlockPos().up())) {
			player.sendMessage(Text.translatable("message.trick_casino.train_night"), true);
			return TypedActionResult.fail(stack);
		}
		if (GhostTrainEntity.arrive(server, user) == null) {
			player.sendMessage(Text.translatable("message.trick_casino.train_room"), true);
			return TypedActionResult.fail(stack);
		}
		if (!player.getAbilities().creativeMode) {
			stack.decrement(1);
		}
		player.getItemCooldownManager().set(this, 100);
		return TypedActionResult.success(stack);
	}
}
