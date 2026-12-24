package com.trick_casino.gear;

import com.trick_casino.network.CasinoPackets;
import java.util.UUID;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;

/** 장갑과 손목 밴드 두 칸. 바뀔 때마다 옵션을 더해 두고 주변에 알린다. 죽어도 남는다. */
public final class GearInventory extends SimpleInventory {
	public static final int GLOVES = 0, BAND = 1;
	private static final UUID SPEED = UUID.fromString("5f0f4c0e-7a55-4a38-9d0a-1f6d1a1c7001"), HEALTH = UUID.fromString("5f0f4c0e-7a55-4a38-9d0a-1f6d1a1c7002");
	private final PlayerEntity owner;
	private final int[] totals = new int[Affix.values().length];
	private boolean loading;

	public GearInventory(PlayerEntity owner) {
		super(2);
		this.owner = owner;
	}

	public static GearInventory of(PlayerEntity player) {
		return ((GearHolder) player).trickCasino$gear();
	}

	public int total(Affix affix) {
		return totals[affix.ordinal()];
	}

	/** 등급 0~3, 비었으면 -1. */
	public int rarity(int slot) {
		return getStack(slot).isEmpty() ? -1 : GearData.read(getStack(slot)).rarity().ordinal();
	}

	public boolean unique(int slot) {
		return rarity(slot) == GearRarity.LEGENDARY.ordinal();
	}

	@Override
	public boolean isValid(int slot, ItemStack stack) {
		return stack.getItem() instanceof GearItem gear && gear.slot == slot;
	}

	@Override
	public int getMaxCountPerStack() {
		return 1;
	}

	@Override
	public void markDirty() {
		super.markDirty();
		if (!loading) {
			refresh();
		}
	}

	private void refresh() {
		java.util.Arrays.fill(totals, 0);
		for (int slot = 0; slot < 2; slot++) {
			if (!getStack(slot).isEmpty()) {
				for (GearData.Option option : GearData.read(getStack(slot)).options()) {
					totals[option.affix().ordinal()] += option.value();
				}
			}
		}
		if (owner instanceof ServerPlayerEntity player) {
			modify(EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED, total(Affix.SPEED) / 100.0, EntityAttributeModifier.Operation.MULTIPLY_BASE);
			modify(EntityAttributes.GENERIC_MAX_HEALTH, HEALTH, total(Affix.HEALTH), EntityAttributeModifier.Operation.ADDITION);
			if (player.getHealth() > player.getMaxHealth()) {
				player.setHealth(player.getMaxHealth());
			}
			CasinoPackets.syncGear(player);
		}
	}

	private void modify(EntityAttribute attribute, UUID id, double value, EntityAttributeModifier.Operation operation) {
		EntityAttributeInstance instance = owner.getAttributeInstance(attribute);
		if (instance == null) {
			return;
		}
		EntityAttributeModifier old = instance.getModifier(id);
		if (old != null && old.getValue() == value) {
			return;
		}
		instance.removeModifier(id);
		if (value != 0) {
			instance.addPersistentModifier(new EntityAttributeModifier(id, "trick_casino gear", value, operation));
		}
	}

	public void write(NbtCompound nbt) {
		NbtCompound out = new NbtCompound();
		for (int slot = 0; slot < 2; slot++) {
			if (!getStack(slot).isEmpty()) {
				out.put(slot == 0 ? "Gloves" : "Band", getStack(slot).writeNbt(new NbtCompound()));
			}
		}
		nbt.put("TrickCasinoGear", out);
	}

	public void read(NbtCompound nbt) {
		NbtCompound in = nbt.getCompound("TrickCasinoGear");
		loading = true;
		for (int slot = 0; slot < 2; slot++) {
			ItemStack stack = ItemStack.fromNbt(in.getCompound(slot == 0 ? "Gloves" : "Band"));
			setStack(slot, isValid(slot, stack) ? stack : ItemStack.EMPTY);
		}
		loading = false;
		refresh();
	}

	public void copy(GearInventory other) {
		loading = true;
		for (int slot = 0; slot < 2; slot++) {
			setStack(slot, other.getStack(slot).copy());
		}
		loading = false;
		refresh();
	}
}
