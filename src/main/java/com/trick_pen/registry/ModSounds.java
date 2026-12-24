package com.trick_pen.registry;

import com.trick_pen.TrickPenMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class ModSounds {
	/** 펜이 바람을 가르며 계속 도는 소리, 띄운 펜을 낚아채는 소리, 채찍처럼 긋는 소리, 파고드는 소리. */
	public static final SoundEvent PEN_SPIN_LOOP = sound("pen_spin_loop"), PEN_CATCH_SNAP = sound("pen_catch_snap"), PEN_WHIP = sound("pen_whip"), PEN_DASH = sound("pen_dash");
	/** 손가락 사이로 넘어가는 톡, 맞은 소리, 무게 추를 갈아 끼우는 소리. */
	public static final SoundEvent PEN_PASS = sound("pen_pass"), PEN_HIT = sound("pen_hit"), PEN_MOD = sound("pen_mod");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		return Registry.register(Registries.SOUND_EVENT, TrickPenMod.id(name), SoundEvent.of(TrickPenMod.id(name)));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
