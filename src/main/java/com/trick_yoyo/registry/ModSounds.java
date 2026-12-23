package com.trick_yoyo.registry;

import com.trick_yoyo.TrickYoyoMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class ModSounds {
	public static final SoundEvent YOYO_THROW = sound("yoyo_throw"), YOYO_SLEEP_LOOP = sound("yoyo_sleep_loop"), YOYO_BIND_SNAP = sound("yoyo_bind_snap"), YOYO_LOOPING = sound("yoyo_looping");
	public static final SoundEvent YOYO_HIT = sound("yoyo_hit"), YOYO_CATCH = sound("yoyo_catch"), YOYO_GRIND = sound("yoyo_grind"), YOYO_SLAM = sound("yoyo_slam"), YOYO_BURST = sound("yoyo_burst");
	/** 손가락이 림을 튕김, 별의 한 변이 걸림, 튜닝 화면의 부품 소리. */
	public static final SoundEvent YOYO_FLICK = sound("yoyo_flick"), YOYO_STRING = sound("yoyo_string"), YOYO_PART = sound("yoyo_part");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		return Registry.register(Registries.SOUND_EVENT, TrickYoyoMod.id(name), SoundEvent.of(TrickYoyoMod.id(name)));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
