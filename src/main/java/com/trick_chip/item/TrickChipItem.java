package com.trick_chip.item;

import com.cardistry_deck.item.CardistryDeckItem;
import com.trick_chip.combat.ChipCombat;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** 트릭 칩. 내구도가 없고 불에 타지 않는다. 던져도 아이템은 줄지 않고, 동시에 세 개까지 띄울 수 있다. */
public class TrickChipItem extends Item {
	/** 클라이언트가 채워 넣는다: 던지는 동작, 회수 동작. */
	public static java.util.function.Consumer<Hand> tossed = hand -> {
	};
	public static Runnable recalled = () -> {
	};

	public TrickChipItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof TrickChipItem;
	}

	public static boolean inOffHand(LivingEntity entity) {
		return entity.getOffHandStack().getItem() instanceof TrickChipItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	/** 우클릭 = 토스, Shift+우클릭 = 회수. 왼손에 들었을 때는 큐브·덱을 쥔 채 Shift+우클릭으로 던진다. */
	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand == Hand.MAIN_HAND && user.isSneaking()) {
			if (world.isClient) {
				recalled.run();
			} else {
				ChipCombat.recall((ServerPlayerEntity) user);
			}
			return TypedActionResult.consume(stack);
		}
		if (hand == Hand.MAIN_HAND && CardistryDeckItem.shouldEat(user)) {
			return TypedActionResult.pass(stack);
		}
		if (world.isClient) {
			tossed.accept(hand);
		} else {
			ChipCombat.toss((ServerPlayerEntity) user, stack);
		}
		return TypedActionResult.consume(stack);
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (!world.isClient && entity instanceof ServerPlayerEntity player && (!stack.hasNbt() || world.getTime() % 10 == 0)) {
			int skin = ChipData.deckSkin(player);
			if (!stack.hasNbt() || ChipData.skin(stack) != skin) {
				stack.getOrCreateNbt().putInt("chipSkin", skin);
			}
		}
	}

	@Override
	public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}

	@Override
	public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
		return false;
	}

	@Override
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("tooltip.trick_chip.skin", Text.translatable("deck.cardistry_deck.back." + ChipData.skin(stack))).formatted(Formatting.GOLD));
		tooltip.add(Text.translatable("tooltip.trick_chip.sweet").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("tooltip.trick_chip.keys").formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("tooltip.trick_chip.offhand").formatted(Formatting.DARK_GRAY));
	}
}
