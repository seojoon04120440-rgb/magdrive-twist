package com.magdrive_twist.registry;

import com.magdrive_twist.MagDriveTwistMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
	/** 층 하나가 돌아 자석에 붙는 소리 (여러 벌 중 무작위). */
	public static final SoundEvent TURN = sound("turn");
	/** 느슨한 텐션의 가벼운 스윙 / 강한 텐션의 묵직한 스윙. */
	public static final SoundEvent TWIST_LIGHT = sound("twist_light"), TWIST_HEAVY = sound("twist_heavy"), TWIST_FINISH = sound("twist_finish");
	public static final SoundEvent SNAP_HIT = sound("snap_hit"), PULSE = sound("pulse"), CHAIN = sound("chain");
	public static final SoundEvent GEAR_TICK = sound("gear_tick"), ROD_SWITCH = sound("rod_switch"), LUBE = sound("lube"), TUNE_OPEN = sound("tune_open");
	public static final SoundEvent LOOK_AHEAD = sound("look_ahead"), CHARGED = sound("charged");
	public static final SoundEvent CFOP_CROSS = sound("cfop_cross"), CFOP_F2L = sound("cfop_f2l"), CFOP_OLL = sound("cfop_oll"), CFOP_PLL = sound("cfop_pll"), CFOP_BURST = sound("cfop_burst");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = MagDriveTwistMod.id(name);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
