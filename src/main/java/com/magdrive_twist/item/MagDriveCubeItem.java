package com.magdrive_twist.item;

import com.magdrive_twist.combat.TwistCombat;
import com.trick_chip.item.TrickChipItem;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** 맥드라이브 큐브. 내구도가 없고 불에 타지 않는다. 공격은 전부 TwistCombat 이 처리한다. */
public class MagDriveCubeItem extends Item {
	/** 클라이언트가 채워 넣는다: Shift+우클릭으로 튜닝 화면 열기. */
	public static Runnable openTuning = () -> {
	};

	public MagDriveCubeItem(Settings settings) {
		super(settings);
	}

	public static boolean isHeld(LivingEntity entity) {
		return entity.getMainHandStack().getItem() instanceof MagDriveCubeItem;
	}

	@Override
	public boolean isDamageable() {
		return false;
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return false;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking() && TrickChipItem.inOffHand(user)) {
			// 왼손의 트릭 칩을 던진다. 튜닝 화면은 V 로 열 수 있다
			return TypedActionResult.pass(stack);
		}
		if (user.isSneaking()) {
			if (world.isClient) {
				openTuning.run();
			}
			return TypedActionResult.consume(stack);
		}
		if (offHandFirst(user)) {
			// 왼손의 음식·방패·횃불을 쓴다. 큐브를 내려놓지 않고 먹으면서 싸울 수 있다
			return TypedActionResult.pass(stack);
		}
		// 우클릭 유지 = 인스펙션. 다 채우면 룩어헤드 보너스가 붙는다
		user.setCurrentHand(hand);
		return TypedActionResult.consume(stack);
	}

	/** 우클릭을 왼손 아이템에 양보해야 하는가. 토템처럼 쓸 수 없는 것이나 배부를 때의 음식이면 인스펙션을 한다. */
	private static boolean offHandFirst(PlayerEntity user) {
		ItemStack off = user.getOffHandStack();
		if (off.isEmpty() || off.getItem() instanceof MagDriveCubeItem || off.getItem() instanceof TrickChipItem) {
			return false;
		}
		FoodComponent food = off.getItem().getFoodComponent();
		if (food != null) {
			return user.canConsume(food.isAlwaysEdible());
		}
		if (off.getItem() instanceof BlockItem) {
			return user.raycast(5, 1f, false).getType() == HitResult.Type.BLOCK;
		}
		return off.getItem().getClass() != Item.class;
	}

	@Override
	public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
		if (user instanceof ServerPlayerEntity player) {
			TwistCombat.inspect(player, stack, getMaxUseTime(stack) - remainingUseTicks);
		}
	}

	@Override
	public int getMaxUseTime(ItemStack stack) {
		return 72000;
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.NONE;
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
		if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		if (!stack.hasNbt()) {
			new CubeData().write(stack);
			return;
		}
		// 접속이 끊기거나 큐브를 치워서 끊긴 궁극기·룩어헤드가 남지 않게 한다
		CubeData d = CubeData.read(stack);
		boolean dirty = false;
		if ((d.cfopStage != 0 || d.cfopTicks != 0) && !TwistCombat.isSolving(player, stack)) {
			d.cfopStage = 0;
			d.cfopTicks = 0;
			dirty = true;
		}
		if (d.lookAheadBonus && !TwistCombat.hasLookAhead(player, stack)) {
			d.lookAheadBonus = false;
			dirty = true;
		}
		if (dirty) {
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
		CubeData d = CubeData.read(stack);
		TuningStats s = TuningStats.of(d);
		tooltip.add(Text.translatable("tooltip.magdrive_twist.gear", d.tensionGear, d.travelGear, d.gearIndex()).formatted(Formatting.AQUA));
		tooltip.add(Text.translatable("tooltip.magdrive_twist.rods", Text.translatable("tuning.magdrive_twist.corner." + d.cornerRod),
				Text.translatable("tuning.magdrive_twist.edge." + (d.edgeRepulsion ? "on" : "off")), Text.translatable("tuning.magdrive_twist.lube." + d.lubeMode)).formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("tooltip.magdrive_twist.stats", String.format("%.1f", s.damage()), String.format("%.1f", s.attacksPerSecond()), String.format("%.1f", s.range())).formatted(Formatting.DARK_GREEN));
		tooltip.add(Text.translatable("tooltip.magdrive_twist.charge", d.cfopCharge).formatted(d.cfopCharge >= 100 ? Formatting.GOLD : Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("tooltip.magdrive_twist.keys").formatted(Formatting.DARK_GRAY));
	}
}
