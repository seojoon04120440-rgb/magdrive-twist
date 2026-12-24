package com.trick_casino.item;

import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.dungeon.Run;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** 조커의 가면. 세 보스의 조각을 맞춰 만들고, 쓰면 조커의 천막으로 간다. */
public class JokerMaskItem extends NoteItem {
	public JokerMaskItem(Settings settings) {
		super("joker_mask", settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!(player instanceof ServerPlayerEntity user)) {
			return TypedActionResult.success(stack);
		}
		if (world.getDifficulty() == Difficulty.PEACEFUL) {
			player.sendMessage(Text.translatable("message.trick_casino.peaceful"), true);
			return TypedActionResult.fail(stack);
		}
		if (Dungeons.start(Run.Kind.JOKER, user) == null) {
			player.sendMessage(Text.translatable("message.trick_casino.no_underground"), true);
			return TypedActionResult.fail(stack);
		}
		if (!player.getAbilities().creativeMode) {
			stack.decrement(1);
		}
		player.getItemCooldownManager().set(this, 100);
		return TypedActionResult.success(stack);
	}
}
