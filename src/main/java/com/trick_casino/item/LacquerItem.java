package com.trick_casino.item;

import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** 반대 손의 무기에 도색을 입힌다. 같은 도색을 다시 쓰면 벗겨진다. */
public class LacquerItem extends NoteItem {
	private final Finish finish;

	public LacquerItem(Finish finish, Settings settings) {
		super(finish == Finish.ALL_IN ? "all_in_lacquer" : "roulette_lacquer", settings);
		this.finish = finish;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand), weapon = player.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
		if (Weapon.of(weapon) == Weapon.NONE) {
			if (!world.isClient) {
				player.sendMessage(Text.translatable("message.trick_casino.lacquer"), true);
			}
			return TypedActionResult.fail(stack);
		}
		if (!world.isClient) {
			boolean same = Finish.of(weapon) == finish;
			(same ? Finish.NONE : finish).apply(weapon);
			world.playSound(null, player.getBlockPos(), CasinoSounds.LACQUER, SoundCategory.PLAYERS, 1f, same ? 0.85f : 1f);
			// 도색은 몇 번이고 옮겨 쓸 수 있다. 어렵게 얻은 것이니 닳지 않는다
			player.getItemCooldownManager().set(this, 10);
		}
		return TypedActionResult.success(stack, world.isClient);
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		super.appendTooltip(stack, world, tooltip, context);
		tooltip.add(Text.translatable("tooltip.trick_casino.lacquer").formatted(Formatting.DARK_GRAY));
	}
}
