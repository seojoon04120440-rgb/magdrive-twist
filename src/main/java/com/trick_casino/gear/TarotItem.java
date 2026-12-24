package com.trick_casino.gear;

import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** 타로 칸에 한 장만 끼는 카드. */
public class TarotItem extends Item {
	public final Tarot tarot;

	public TarotItem(Tarot tarot, Settings settings) {
		super(settings);
		this.tarot = tarot;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient) {
			GearInventory gear = GearInventory.of(player);
			ItemStack old = gear.getStack(GearInventory.TAROT).copy();
			gear.setStack(GearInventory.TAROT, stack.copy());
			world.playSound(null, player.getBlockPos(), CasinoSounds.TAROT, SoundCategory.PLAYERS, 0.9f, 1f);
			player.sendMessage(Text.translatable("message.trick_casino.worn", stack.getName()), true);
			return TypedActionResult.success(old);
		}
		return TypedActionResult.success(stack);
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.literal("＋ ").append(tarot.line(true)).formatted(Formatting.GREEN));
		tooltip.add(Text.literal("－ ").append(tarot.line(false)).formatted(Formatting.RED));
		tooltip.add(Text.translatable("tooltip.trick_casino.tarot").formatted(Formatting.DARK_GRAY));
	}
}
