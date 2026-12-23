package com.trick_chip.registry;

import com.trick_chip.TrickChipMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
	/** 손가락 위를 구르는 소리, 정점에서 맑게 우는 소리, 엄지로 튕기는 소리. */
	public static final SoundEvent CHIP_ROLL = sound("chip_roll"), CHIP_PING = sound("chip_ping"), CHIP_TOSS = sound("chip_toss");
	/** 손목 스냅, 여러 개를 뿌리는 소리, 맞는 소리. */
	public static final SoundEvent CHIP_SNAP = sound("chip_snap"), CHIP_SPREAD = sound("chip_spread"), CHIP_HIT = sound("chip_hit");
	public static final SoundEvent CHIP_RICOCHET = sound("chip_ricochet"), CHIP_BURST = sound("chip_burst"), CHIP_LAND = sound("chip_land"), CHIP_CATCH = sound("chip_catch"), CHIP_ALL_IN = sound("chip_all_in");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = TrickChipMod.id(name);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
