package com.flipping_balisong.registry;

import com.flipping_balisong.BalisongMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class ModSounds {
	/** 핸들이 피벗에서 넘어가는 소리, 두 핸들이 맞물려 잠기는 소리, 칼로 받아 내는 소리, 채찍처럼 펴며 바람을 가르는 소리. */
	public static final SoundEvent BALISONG_FLIP = sound("balisong_flip"), BALISONG_OPEN_SNAP = sound("balisong_open_snap"), BALISONG_PARRY = sound("balisong_parry"), BALISONG_WHIP = sound("balisong_whip");
	/** 칼이 바람을 가르는 소리, 베는 소리, 깊이 꽂히는 소리. */
	public static final SoundEvent BALISONG_SLASH = sound("balisong_slash"), BALISONG_HIT = sound("balisong_hit"), BALISONG_STAB = sound("balisong_stab");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		return Registry.register(Registries.SOUND_EVENT, BalisongMod.id(name), SoundEvent.of(BalisongMod.id(name)));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
