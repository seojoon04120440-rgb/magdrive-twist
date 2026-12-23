package com.cardistry_deck.item;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.trick_chip.item.TrickChipItem;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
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

/** 카디스트리 덱. 내구도가 없고 불에 타지 않는다. 공격은 전부 FlourishHandler 가 처리한다. */
public class CardistryDeckItem extends Item {
	private static final Formatting[] COLORS = {Formatting.RED, Formatting.BLUE, Formatting.DARK_GRAY, Formatting.GOLD, Formatting.YELLOW, Formatting.LIGHT_PURPLE};
	/** 클라이언트가 채워 넣는다: 덱 화면 열기, 우클릭 스프링 시작. */
	public static Runnable openCustomizer = () -> {
	}, requestSpring = () -> {
	};

	public CardistryDeckItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof CardistryDeckItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	/**
	 * 스프링은 바닐라의 "아이템 사용 중"을 쓰지 않는다. 그러면 걸음이 느려지고 달리기가 끊기기 때문이다.
	 * 누르고 떼는 것은 클라이언트가 직접 보내고, 서버는 FlourishHandler 가 관리한다.
	 */
	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking() && TrickChipItem.inOffHand(user)) {
			// 왼손의 트릭 칩을 던진다. 덱 화면은 V 로 열 수 있다
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking()) {
			if (world.isClient) {
				openCustomizer.run();
			}
			return TypedActionResult.consume(stack);
		}
		if (!DeckData.read(stack).isSpringing && shouldEat(user)) {
			return TypedActionResult.pass(stack);
		}
		if (world.isClient) {
			requestSpring.run();
		}
		return TypedActionResult.consume(stack);
	}

	/** 왼손 음식은 버리는 양 없이 다 채울 만큼 배고플 때(황금 사과류는 체력이 60% 아래일 때) 먹는다. 그 밖에는 스프링이 먼저다. */
	public static boolean shouldEat(PlayerEntity user) {
		FoodComponent food = user.getOffHandStack().getItem().getFoodComponent();
		if (food == null) {
			return false;
		}
		return user.getHungerManager().getFoodLevel() <= 20 - Math.min(14, food.getHunger()) || food.isAlwaysEdible() && user.getHealth() < user.getMaxHealth() * 0.6f;
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		if (!stack.hasNbt()) {
			new DeckData().write(stack);
			return;
		}
		// 쏟던 중에 덱을 치우거나 접속이 끊겨도 상태가 남지 않게 한다
		DeckData d = DeckData.read(stack);
		if ((d.isSpringing || d.springTicks != 0) && !FlourishHandler.isSpringing(player, stack)) {
			d.isSpringing = false;
			d.springTicks = 0;
			d.write(stack);
		}
	}

	/** NBT 가 자주 바뀌므로 바뀔 때마다 손이 내려갔다 올라오는 것을 막는다. */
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
		DeckData d = DeckData.read(stack);
		tooltip.add(Text.translatable("deck.cardistry_deck.back." + d.backDesign).formatted(COLORS[d.backDesign]).append(Text.literal(" · ").formatted(Formatting.DARK_GRAY))
				.append(Text.translatable("tooltip.cardistry_deck.tension", d.springTension, DeckConfig.TENSION_MAX).formatted(Formatting.GRAY)));
		tooltip.add(Text.translatable("deck.cardistry_deck.back." + d.backDesign + ".desc").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("tooltip.cardistry_deck.charge", d.flourishCharge).formatted(d.flourishCharge >= 100 ? Formatting.GOLD : Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("tooltip.cardistry_deck.keys").formatted(Formatting.DARK_GRAY));
	}
}
