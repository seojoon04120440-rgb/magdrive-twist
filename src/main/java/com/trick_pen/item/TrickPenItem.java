package com.trick_pen.item;

import com.cardistry_deck.item.CardistryDeckItem;
import com.trick_pen.PenConfig;
import com.trick_pen.combat.PenSpinCombatHandler;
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

/** 트릭 펜. 내구도가 없고 불에 타지 않는다. */
public class TrickPenItem extends Item {
	private static final Formatting[] COLORS = {Formatting.AQUA, Formatting.GREEN, Formatting.GOLD};
	/** 클라이언트가 채워 넣는다: 캐치 & 윕, 블링크 스핀의 동작 시작. */
	public static Runnable whipped = () -> {
	};
	public static Runnable dashed = () -> {
	};

	public TrickPenItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof TrickPenItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	/** 우클릭 = 캐치 & 윕, Shift+우클릭 = 블링크 스핀. 배가 고프고 왼손에 음식이 있으면 먹기가 먼저다. */
	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND || !user.isSneaking() && CardistryDeckItem.shouldEat(user)) {
			return TypedActionResult.pass(stack);
		}
		if (world.isClient) {
			(user.isSneaking() ? dashed : whipped).run();
		} else if (user.isSneaking()) {
			PenSpinCombatHandler.dash((ServerPlayerEntity) user);
		} else {
			PenSpinCombatHandler.whip((ServerPlayerEntity) user);
		}
		return TypedActionResult.consume(stack);
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		if (!stack.hasNbt()) {
			new PenData().write(stack);
		} else if (player.getMainHandStack() != stack && stack.getNbt().getInt("comboChain") > 0) {
			// 손에서 놓은 펜은 멈춘다
			PenData d = PenData.read(stack);
			d.comboChain = 0;
			d.rpm = PenConfig.RPM_IDLE;
			d.write(stack);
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
		int mod = PenData.read(stack).modWeight;
		tooltip.add(Text.translatable("pen.trick_pen.mod." + mod).formatted(COLORS[mod]));
		for (int i = 1; i <= 3; i++) {
			tooltip.add(Text.translatable("tooltip.trick_pen.keys" + i).formatted(Formatting.DARK_GRAY));
		}
	}
}
