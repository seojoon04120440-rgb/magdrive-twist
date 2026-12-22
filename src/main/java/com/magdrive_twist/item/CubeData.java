package com.magdrive_twist.item;

import com.magdrive_twist.TwistConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.MathHelper;

/** 큐브 ItemStack 의 NBT. 읽을 때 늘 범위를 바로잡으므로 잘못된 값이 들어와도 안전하다. */
public final class CubeData {
	public int tensionGear = 5;
	public int travelGear = 3;
	public int cornerRod = TwistConfig.CORNER_MEDIUM;
	public boolean edgeRepulsion;
	public int lubeMode = TwistConfig.LUBE_DRY;
	public int twistCombo;
	public int cfopCharge;
	public int cfopStage;
	public int cfopTicks;
	public boolean lookAheadBonus;

	public static CubeData read(ItemStack stack) {
		CubeData d = new CubeData();
		NbtCompound nbt = stack.getNbt();
		if (nbt == null) {
			return d;
		}
		if (nbt.contains("tensionGear", NbtElement.NUMBER_TYPE)) {
			d.tensionGear = nbt.getInt("tensionGear");
		}
		if (nbt.contains("travelGear", NbtElement.NUMBER_TYPE)) {
			d.travelGear = nbt.getInt("travelGear");
		}
		if (nbt.contains("cornerRod", NbtElement.NUMBER_TYPE)) {
			d.cornerRod = nbt.getInt("cornerRod");
		}
		d.edgeRepulsion = nbt.getBoolean("edgeRepulsion");
		d.lubeMode = nbt.getInt("lubeMode");
		d.twistCombo = nbt.getInt("twistCombo");
		d.cfopCharge = nbt.getInt("cfopCharge");
		d.cfopStage = nbt.getInt("cfopStage");
		d.cfopTicks = nbt.getInt("cfopTicks");
		d.lookAheadBonus = nbt.getBoolean("lookAheadBonus");
		return d.clamp();
	}

	private CubeData clamp() {
		tensionGear = MathHelper.clamp(tensionGear, TwistConfig.TENSION_MIN, TwistConfig.TENSION_MAX);
		travelGear = MathHelper.clamp(travelGear, TwistConfig.TRAVEL_MIN, TwistConfig.TRAVEL_MAX);
		cornerRod = MathHelper.clamp(cornerRod, 0, 2);
		lubeMode = MathHelper.clamp(lubeMode, 0, 1);
		twistCombo = MathHelper.clamp(twistCombo, 0, 2);
		cfopCharge = MathHelper.clamp(cfopCharge, 0, 100);
		cfopStage = MathHelper.clamp(cfopStage, 0, 4);
		cfopTicks = Math.max(0, cfopTicks);
		return this;
	}

	public void write(ItemStack stack) {
		clamp();
		NbtCompound nbt = stack.getOrCreateNbt();
		nbt.putInt("tensionGear", tensionGear);
		nbt.putInt("travelGear", travelGear);
		nbt.putInt("cornerRod", cornerRod);
		nbt.putBoolean("edgeRepulsion", edgeRepulsion);
		nbt.putInt("lubeMode", lubeMode);
		nbt.putInt("twistCombo", twistCombo);
		nbt.putInt("cfopCharge", cfopCharge);
		nbt.putInt("cfopStage", cfopStage);
		nbt.putInt("cfopTicks", cfopTicks);
		nbt.putBoolean("lookAheadBonus", lookAheadBonus);
	}

	/** 튜닝 값만 (C2S). */
	public void writeTuning(PacketByteBuf buf) {
		buf.writeByte(tensionGear);
		buf.writeByte(travelGear);
		buf.writeByte(cornerRod);
		buf.writeBoolean(edgeRepulsion);
		buf.writeByte(lubeMode);
	}

	public void readTuning(PacketByteBuf buf) {
		tensionGear = buf.readByte();
		travelGear = buf.readByte();
		cornerRod = buf.readByte();
		edgeRepulsion = buf.readBoolean();
		lubeMode = buf.readByte();
		clamp();
	}

	/** 전체 (S2C). */
	public void writeAll(PacketByteBuf buf) {
		writeTuning(buf);
		buf.writeByte(twistCombo);
		buf.writeByte(cfopCharge);
		buf.writeByte(cfopStage);
		buf.writeVarInt(cfopTicks);
		buf.writeBoolean(lookAheadBonus);
	}

	public static CubeData readAll(PacketByteBuf buf) {
		CubeData d = new CubeData();
		d.readTuning(buf);
		d.twistCombo = buf.readByte();
		d.cfopCharge = buf.readByte();
		d.cfopStage = buf.readByte();
		d.cfopTicks = buf.readVarInt();
		d.lookAheadBonus = buf.readBoolean();
		return d.clamp();
	}

	/** 72단 중 몇 번째 기어인가 (1~72). */
	public int gearIndex() {
		return (tensionGear - 1) * TwistConfig.TRAVEL_MAX + travelGear;
	}
}
