package com.cardistry_deck.item;

import com.cardistry_deck.DeckConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.MathHelper;

/** 덱 ItemStack 의 NBT. 읽을 때 늘 범위를 바로잡는다. */
public final class DeckData {
	/** 0 클래식 레드, 1 클래식 블루, 2 흑호, 3 금박, 4 길디드 골드, 5 홀로. */
	public int backDesign;
	public int springTension = 3;
	public int flourishCharge;
	public int comboStep;
	public int springTicks;
	public boolean isSpringing;
	public boolean readyNotified;

	public static DeckData read(ItemStack stack) {
		DeckData d = new DeckData();
		NbtCompound nbt = stack.getNbt();
		if (nbt == null) {
			return d;
		}
		d.backDesign = nbt.getInt("backDesign");
		if (nbt.contains("springTension", NbtElement.NUMBER_TYPE)) {
			d.springTension = nbt.getInt("springTension");
		}
		d.flourishCharge = nbt.getInt("flourishCharge");
		d.comboStep = nbt.getInt("comboStep");
		d.springTicks = nbt.getInt("springTicks");
		d.isSpringing = nbt.getBoolean("isSpringing");
		d.readyNotified = nbt.getBoolean("readyNotified");
		return d.clamp();
	}

	private DeckData clamp() {
		backDesign = MathHelper.clamp(backDesign, 0, DeckConfig.SKINS - 1);
		springTension = MathHelper.clamp(springTension, DeckConfig.TENSION_MIN, DeckConfig.TENSION_MAX);
		flourishCharge = MathHelper.clamp(flourishCharge, 0, 100);
		comboStep = MathHelper.clamp(comboStep, 0, 2);
		springTicks = MathHelper.clamp(springTicks, 0, 32000);
		return this;
	}

	public void write(ItemStack stack) {
		clamp();
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putInt("backDesign", backDesign);
		nbt.putInt("springTension", springTension);
		nbt.putInt("flourishCharge", flourishCharge);
		nbt.putInt("comboStep", comboStep);
		nbt.putInt("springTicks", springTicks);
		nbt.putBoolean("isSpringing", isSpringing);
		nbt.putBoolean("readyNotified", readyNotified);
	}

	/** 화면에서 고르는 값만 (C2S). */
	public void writeSettings(PacketByteBuf buf) {
		buf.writeByte(backDesign);
		buf.writeByte(springTension);
	}

	public DeckData readSettings(PacketByteBuf buf) {
		backDesign = buf.readByte();
		springTension = buf.readByte();
		return clamp();
	}

	/** 전체 (S2C). */
	public void writeAll(PacketByteBuf buf) {
		writeSettings(buf);
		buf.writeByte(flourishCharge);
		buf.writeByte(comboStep);
		buf.writeVarInt(springTicks);
		buf.writeBoolean(isSpringing);
		buf.writeBoolean(readyNotified);
	}

	public static DeckData readAll(PacketByteBuf buf) {
		DeckData d = new DeckData();
		d.readSettings(buf);
		d.flourishCharge = buf.readByte();
		d.comboStep = buf.readByte();
		d.springTicks = buf.readVarInt();
		d.isSpringing = buf.readBoolean();
		d.readyNotified = buf.readBoolean();
		return d.clamp();
	}

	/** 쏟은 양 0~1. */
	public float springCharge() {
		return Math.min(1f, springTicks / (float) DeckConfig.SPRING_FULL);
	}
}
