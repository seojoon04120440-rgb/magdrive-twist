package com.trick_casino.gear;

import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** 장갑(0번 칸)과 손목 밴드(1번 칸). 우클릭하면 바로 낀다. */
public class GearItem extends Item {
	public final int slot;

	public GearItem(int slot, Settings settings) {
		super(settings);
		this.slot = slot;
	}

	public ItemStack rolled(GearRarity rarity, Random random) {
		ItemStack stack = new ItemStack(this);
		GearData.roll(rarity, random).write(stack);
		return stack;
	}

	public ItemStack cursed(Random random) {
		ItemStack stack = new ItemStack(this);
		GearData.cursed(random).write(stack);
		return stack;
	}

	/** 저주받은 견본. 손에 들어온 순간 굴러간다. */
	public ItemStack cursedSample() {
		ItemStack stack = sample(GearRarity.LEGENDARY);
		stack.getOrCreateNbt().putString("Curse", "?");
		return stack;
	}

	/** 등급만 정해진 것. 손에 들어온 순간 옵션이 굴러간다. */
	public ItemStack sample(GearRarity rarity) {
		ItemStack stack = new ItemStack(this);
		stack.getOrCreateNbt().putInt("Rarity", rarity.ordinal());
		return stack;
	}

	@Override
	public void inventoryTick(ItemStack stack, World world, Entity entity, int index, boolean selected) {
		// 상자에서 나온 것은 등급만 정해져 있다. 손에 들어온 순간 옵션이 드러난다
		if (!world.isClient && !GearData.rolled(stack)) {
			GearRarity rarity = stack.getNbt() != null && stack.getNbt().contains("Rarity") ? GearRarity.byId(stack.getNbt().getInt("Rarity")) : GearRarity.roll(world.random, 0.1f);
			(stack.getNbt() != null && stack.getNbt().contains("Curse") ? GearData.cursed(world.random) : GearData.roll(rarity, world.random)).write(stack);
		}
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!world.isClient) {
			GearInventory gear = GearInventory.of(player);
			ItemStack old = gear.getStack(slot).copy();
			inventoryTick(stack, world, player, 0, true);
			gear.setStack(slot, stack.copy());
			world.playSound(null, player.getBlockPos(), CasinoSounds.GEAR_WEAR, SoundCategory.PLAYERS, 0.8f, slot == 0 ? 1f : 1.12f);
			player.sendMessage(Text.translatable("message.trick_casino.worn", stack.getName()), true);
			return TypedActionResult.success(old);
		}
		return TypedActionResult.success(stack);
	}

	@Override
	public Text getName(ItemStack stack) {
		GearRarity rarity = GearData.read(stack).rarity();
		if (stack.getNbt() != null && stack.getNbt().contains("Curse")) {
			return Text.translatable("item.trick_casino.cursed", Text.translatable(getTranslationKey() + "." + rarity.ordinal())).formatted(Formatting.DARK_PURPLE);
		}
		return Text.translatable(getTranslationKey() + "." + rarity.ordinal()).formatted(rarity.color);
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		return false;
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		GearData data = GearData.read(stack);
		tooltip.add(data.rarity().label());
		if (!GearData.rolled(stack)) {
			tooltip.add(Text.translatable("tooltip.trick_casino.unrolled").formatted(Formatting.GRAY, Formatting.ITALIC));
		}
		for (GearData.Option option : data.options()) {
			float q = option.quality();
			tooltip.add(Text.literal(q >= 0.999f ? " ★ " : " · ").append(option.affix().line(option.value())).formatted(q > 1.001f ? Formatting.LIGHT_PURPLE : q >= 0.999f ? Formatting.GOLD : q >= 0.66f ? Formatting.GREEN : Formatting.GRAY)
					.append(Text.literal("  " + (option.affix() == Affix.LINK ? "" : option.affix().min + "~" + option.affix().max)).formatted(Formatting.DARK_GRAY)));
		}
		if (data.curse() != null) {
			tooltip.add(Text.literal(" ☠ ").append(data.curse().line()).formatted(Formatting.RED));
		}
		if (data.rarity() == GearRarity.LEGENDARY) {
			tooltip.add(Text.translatable("tooltip.trick_casino.unique." + slot).formatted(Formatting.GOLD));
		}
		tooltip.add(Text.translatable("tooltip.trick_casino.gear").formatted(Formatting.DARK_GRAY));
	}
}
