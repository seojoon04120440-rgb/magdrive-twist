package com.trick_casino.item;

import com.trick_casino.boss.Stake;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** 딜러를 부르는 초대장. 허공에 우클릭하면 판돈을 고르는 화면이 열린다. */
public class InvitationItem extends NoteItem {
	/** 클라이언트가 채운다. */
	public static IntConsumer openStakes = mask -> {
	};

	public InvitationItem(String name, Settings settings) {
		super(name, settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(stack);
		}
		if (world.isClient) {
			openStakes.accept(Stake.read(stack));
		}
		return TypedActionResult.success(stack, false);
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		super.appendTooltip(stack, world, tooltip, context);
		int mask = Stake.read(stack);
		for (Stake stake : Stake.values()) {
			if (stake.in(mask)) {
				tooltip.add(Text.literal(" ♠ ").append(Text.translatable("stake.trick_casino." + stake.name().toLowerCase(Locale.ROOT))).formatted(Formatting.RED));
			}
		}
		tooltip.add(Text.translatable("tooltip.trick_casino.stakes").formatted(Formatting.DARK_GRAY));
	}
}
