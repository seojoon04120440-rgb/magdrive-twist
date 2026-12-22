package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class ModSounds {
	/** 카드 한 장이 손끝에서 튕기는 소리, 부채가 촤르륵 펴지는 소리, 리플·컷. */
	public static final SoundEvent CARD_SNAP = sound("card_snap"), CARD_FAN = sound("card_fan"), CARD_SHUFFLE = sound("card_shuffle");
	/** 스프링이 이어지는 동안 도는 소리. */
	public static final SoundEvent CARD_SPRING_LOOP = sound("card_spring_loop");
	public static final SoundEvent CARD_READY = sound("card_ready"), SYBIL_FLOURISH = sound("sybil_flourish"), SYBIL_BURST = sound("sybil_burst");
	public static final SoundEvent CARD_HIT = sound("card_hit"), CARD_LAND = sound("card_land"), CARD_CURTAIN = sound("card_curtain"), CARD_ANACONDA = sound("card_anaconda"), CARD_BURST = sound("card_burst");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = CardistryDeckMod.id(name);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
