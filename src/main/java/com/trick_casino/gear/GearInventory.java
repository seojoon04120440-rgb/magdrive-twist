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

/** 장갑, 손목 밴드, 타로 카드 세 칸. 바뀔 때마다 옵션을 더해 두고 주변에 알린다. 죽어도 남는다. */
public final class GearInventory extends SimpleInventory {
	public static final int GLOVES = 0, BAND = 1, TAROT = 2, SLOTS = 3;
	private static final String[] NAMES = {"Gloves", "Band", "Tarot"};
	private static final UUID SPEED = UUID.fromString("5f0f4c0e-7a55-4a38-9d0a-1f6d1a1c7001"), HEALTH = UUID.fromString("5f0f4c0e-7a55-4a38-9d0a-1f6d1a1c7002"), FRAIL = UUID.fromString("5f0f4c0e-7a55-4a38-9d0a-1f6d1a1c7003");
	private final PlayerEntity owner;
	private final int[] totals = new int[Affix.values().length];
	private final java.util.EnumSet<Curse> curses = java.util.EnumSet.noneOf(Curse.class);
	private Tarot tarot;
	private boolean loading;
	/** 지하나 유령 열차에 들어오기 전의 자리. 밖에 있으면 null. */
	public NbtCompound home;
	/** 무기마다의 숙련 점수 (Weapon 순서, 큐브부터). */
	public final int[] mastery = new int[6];

	public GearInventory(PlayerEntity owner) {
		super(SLOTS);
		this.owner = owner;
	}

	public static GearInventory of(PlayerEntity player) {
		return ((GearHolder) player).trickCasino$gear();
	}

	public int total(Affix affix) {
		return totals[affix.ordinal()];
	}

	public boolean cursed(Curse curse) {
		return curses.contains(curse);
	}

	/** 낀 타로 카드. 없으면 null. */
	public Tarot tarot() {
		return tarot;
	}

	/** 화면의 겉모습 번호 (저주받은 것은 4 를 더한다). 비었으면 -1. */
	public int look(int slot) {
		return getStack(slot).isEmpty() ? -1 : GearData.read(getStack(slot)).look();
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
		return slot == TAROT ? stack.getItem() instanceof TarotItem : stack.getItem() instanceof GearItem gear && gear.slot == slot;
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
		curses.clear();
		tarot = getStack(TAROT).getItem() instanceof TarotItem card ? card.tarot : null;
		for (int slot = 0; slot < 2; slot++) {
			if (!getStack(slot).isEmpty()) {
				GearData data = GearData.read(getStack(slot));
				if (data.curse() != null) {
					curses.add(data.curse());
				}
				for (GearData.Option option : data.options()) {
					totals[option.affix().ordinal()] += option.value();
				}
			}
		}
		if (owner instanceof ServerPlayerEntity player) {
			modify(EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED, total(Affix.SPEED) / 100.0 - (cursed(Curse.HEAVY) ? 0.20 : 0), EntityAttributeModifier.Operation.MULTIPLY_BASE);
			modify(EntityAttributes.GENERIC_MAX_HEALTH, HEALTH, total(Affix.HEALTH), EntityAttributeModifier.Operation.ADDITION);
			modify(EntityAttributes.GENERIC_MAX_HEALTH, FRAIL, cursed(Curse.FRAIL) ? -0.5 : 0, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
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
		for (int slot = 0; slot < SLOTS; slot++) {
			if (!getStack(slot).isEmpty()) {
				out.put(NAMES[slot], getStack(slot).writeNbt(new NbtCompound()));
			}
		}
		nbt.put("TrickCasinoGear", out);
		nbt.putIntArray("TrickCasinoMastery", mastery);
		if (home != null) {
			nbt.put("TrickCasinoHome", home);
		}
	}

	public void read(NbtCompound nbt) {
		NbtCompound in = nbt.getCompound("TrickCasinoGear");
		home = nbt.contains("TrickCasinoHome") ? nbt.getCompound("TrickCasinoHome") : null;
		int[] points = nbt.getIntArray("TrickCasinoMastery");
		System.arraycopy(points, 0, mastery, 0, Math.min(points.length, mastery.length));
		loading = true;
		for (int slot = 0; slot < SLOTS; slot++) {
			ItemStack stack = ItemStack.fromNbt(in.getCompound(NAMES[slot]));
			setStack(slot, isValid(slot, stack) ? stack : ItemStack.EMPTY);
		}
		loading = false;
		refresh();
	}

	public void copy(GearInventory other) {
		System.arraycopy(other.mastery, 0, mastery, 0, mastery.length);
		loading = true;
		for (int slot = 0; slot < SLOTS; slot++) {
			setStack(slot, other.getStack(slot).copy());
		}
		loading = false;
		refresh();
	}
}
