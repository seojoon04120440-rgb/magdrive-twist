package com.trick_yoyo.item;

import com.cardistry_deck.item.CardistryDeckItem;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.combat.YoyoCombat;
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

/** 그래비티 요요. 내구도가 없고 불에 타지 않는다. */
public class TrickYoyoItem extends Item {
	private static final Formatting[] COLORS = {Formatting.AQUA, Formatting.RED, Formatting.GOLD, Formatting.LIGHT_PURPLE};
	/** 클라이언트가 채워 넣는다: 슬립 시작, 루핑 시작. */
	public static Runnable requestSleep = () -> {
	};
	public static Runnable looped = () -> {
	};

	public TrickYoyoItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof TrickYoyoItem;
	}

	public static boolean inOffHand(LivingEntity entity) {
		return entity.getOffHandStack().getItem() instanceof TrickYoyoItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	/** 우클릭 유지 = 슬립(누름과 뗌은 클라이언트가 직접 보낸다. 바닐라의 "사용 중"은 걸음을 늦춘다), Shift+우클릭 = 루핑. */
	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking()) {
			if (world.isClient) {
				looped.run();
			} else {
				YoyoCombat.loop((ServerPlayerEntity) user);
			}
			return TypedActionResult.consume(stack);
		}
		if (!YoyoData.read(stack).sleeping && CardistryDeckItem.shouldEat(user)) {
			return TypedActionResult.pass(stack);
		}
		if (world.isClient) {
			requestSleep.run();
		}
		return TypedActionResult.consume(stack);
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		if (!stack.hasNbt()) {
			new YoyoData().write(stack);
			return;
		}
		// 손에 들지 않은 요요는 멈춰 있다. 접속이 끊겼다 돌아와도 던져진 상태가 남지 않는다
		if (player.getMainHandStack() != stack) {
			YoyoData d = YoyoData.read(stack);
			if (d.rpm > 0 || d.sleeping || d.entity != null) {
				d.rpm = 0;
				d.sleeping = false;
				d.entity = null;
				d.write(stack);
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
		YoyoData d = YoyoData.read(stack);
		tooltip.add(Text.translatable("yoyo.trick_yoyo.finish." + d.finish).formatted(COLORS[d.finish]).append(Text.literal(" · ").formatted(Formatting.DARK_GRAY)).append(Text.translatable("yoyo.trick_yoyo.bearing." + d.bearing).formatted(Formatting.GRAY)));
		tooltip.add(Text.translatable("yoyo.trick_yoyo.bearing." + d.bearing + ".desc").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("tooltip.trick_yoyo.keys").formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("tooltip.trick_yoyo.keys2").formatted(Formatting.DARK_GRAY));
	}

	/** 이 베어링에서 화면과 서버가 함께 쓰는 진행 빠르기. */
	public static float speed(int bearing) {
		return bearing == YoyoConfig.RESPONSIVE ? 1f / YoyoConfig.RESPONSIVE_SPEED : 1f;
	}
}
