package com.flipping_balisong.item;

import com.cardistry_deck.item.CardistryDeckItem;
import com.flipping_balisong.combat.BalisongCombatHandler;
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

/** 플리핑 발리송. 내구도가 없고 불에 타지 않는다. */
public class FlippingBalisongItem extends Item {
	private static final Formatting[] COLORS = {Formatting.AQUA, Formatting.RED, Formatting.GOLD, Formatting.LIGHT_PURPLE};
	/** 클라이언트가 채워 넣는다: 패링과 스냅 윕의 동작 시작. */
	public static Runnable guarded = () -> {
	};
	public static Runnable whipped = () -> {
	};

	public FlippingBalisongItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof FlippingBalisongItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	/** 우클릭 = 패링, Shift+우클릭 = 스냅 윕. 배가 고프고 왼손에 음식이 있으면 먹기가 먼저다. */
	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND || !user.isSneaking() && CardistryDeckItem.shouldEat(user)) {
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking()) {
			if (world.isClient) {
				whipped.run();
			} else {
				BalisongCombatHandler.whip((ServerPlayerEntity) user);
			}
		} else if (world.isClient) {
			guarded.run();
		} else {
			BalisongCombatHandler.guard((ServerPlayerEntity) user);
		}
		return TypedActionResult.consume(stack);
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		if (!stack.hasNbt()) {
			new BalisongData().write(stack);
		} else if (player.getMainHandStack() != stack && stack.getNbt().getInt("parryWindowTicks") > 0) {
			// 손에 들지 않은 칼은 막지 않는다
			stack.getNbt().putInt("parryWindowTicks", 0);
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
		int finish = BalisongData.read(stack).finish;
		tooltip.add(Text.translatable("balisong.flipping_balisong.finish." + finish).formatted(COLORS[finish]));
		for (int i = 1; i <= 3; i++) {
			tooltip.add(Text.translatable("tooltip.flipping_balisong.keys" + i).formatted(Formatting.DARK_GRAY));
		}
	}
}
