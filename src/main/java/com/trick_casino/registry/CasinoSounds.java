package com.trick_casino.registry;

import com.trick_casino.CasinoMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;

public final class CasinoSounds {
	/** 카드와 칩. */
	public static final SoundEvent CARD_THROW = sound("card_throw"), CARD_LAND = sound("card_land"), CARD_STAB = sound("card_stab"), CARD_VANISH = sound("card_vanish"), CHIP_LAND = sound("chip_land"), CHIP_ROLL = sound("chip_roll"), CHIP_FALL = sound("chip_fall"), CHIP_CRASH = sound("chip_crash");
	/** 부하 몹. */
	public static final SoundEvent SOLDIER_STEP = sound("soldier_step"), SOLDIER_HURT = sound("soldier_hurt"), SOLDIER_DEATH = sound("soldier_death"), SPEAR = sound("spear"), GOLEM_STEP = sound("golem_step"), GOLEM_HURT = sound("golem_hurt"), GOLEM_DEATH = sound("golem_death"), GOLEM_RAISE = sound("golem_raise"), GOLEM_SLAM = sound("golem_slam"),
			DICE_HOP = sound("dice_hop"), DICE_FUSE = sound("dice_fuse"), DICE_BLAST = sound("dice_blast");
	/** 딜러. */
	public static final SoundEvent DEALER_BOW = sound("dealer_bow"), DEALER_WINDUP = sound("dealer_windup"), DEALER_HURT = sound("dealer_hurt"), DEALER_SHIFT = sound("dealer_shift"), DEALER_ALL_IN = sound("dealer_all_in"), DEALER_BREAK = sound("dealer_break"), DEALER_FALL = sound("dealer_fall"), FINGER_SNAP = sound("finger_snap"), KNIFE_OPEN = sound("knife_open"), BLADE_RUSH = sound("blade_rush"), CUBE_RISE = sound("cube_rise"), FLOOR_TURN = sound("floor_turn");
	/** 물건. */
	public static final SoundEvent GEAR_WEAR = sound("gear_wear"), GEAR_REROLL = sound("gear_reroll"), TABLE_SPIN = sound("table_spin"), LACQUER = sound("lacquer"), CRIT = sound("crit"), GEAR_FUSE = sound("gear_fuse");
	/** 슬롯머신과 잭팟 미믹. */
	public static final SoundEvent SLOT_SPIN = sound("slot_spin"), SLOT_STOP = sound("slot_stop"), SLOT_WIN = sound("slot_win"), MIMIC_WAKE = sound("mimic_wake"), MIMIC_TIRED = sound("mimic_tired");
	/** 피니시, 타로, 맨얼굴의 딜러. */
	public static final SoundEvent FINISH_OPEN = sound("finish_open"), FINISH_HIT = sound("finish_hit"), TAROT = sound("tarot"), MASK_CRACK = sound("mask_crack"), UNMASK = sound("unmask"), UNMASK_WIND = sound("unmask_wind"), HAND_SLAM = sound("hand_slam"), VOID_RISE = sound("void_rise");
	/** 지하 VIP층과 금고지기. */
	public static final SoundEvent LIFT = sound("lift"), GATE = sound("gate"), VAULT_OPEN = sound("vault_open"), VAULT_SUCK = sound("vault_suck"), VAULT_SHUT = sound("vault_shut"), VAULT_HURT = sound("vault_hurt"), BAR_THROW = sound("bar_throw"), BAR_FALL = sound("bar_fall");
	/** 유령 열차와 차장. */
	public static final SoundEvent TRAIN_WHISTLE = sound("train_whistle"), TRAIN_ROLL = sound("train_roll"), TRAIN_BRAKE = sound("train_brake"), LANTERN = sound("lantern"), GHOST_HURT = sound("ghost_hurt");
	/** 트릭 도구, 더미, 자랑 모션, 숙련도. */
	public static final SoundEvent SMOKE = sound("smoke"), BLINK = sound("blink"), JOKER = sound("joker"), STEP = sound("step_card"), DUMMY_HIT = sound("dummy_hit"), LEVEL = sound("level"), SHOWTIME = sound("showtime");
	/** 폐공장, 극장, 조커. */
	public static final SoundEvent GOLEM_WAKE = sound("golem_wake"), CUBE_HURT = sound("cube_hurt"), CURTAIN = sound("curtain"), PUPPET_STRING = sound("puppet_string"), PUPPET_HURT = sound("puppet_hurt"), PUPPET_FALL = sound("puppet_fall"), JOKER_LAUGH = sound("joker_laugh"), SURPRISE = sound("surprise"), RING_RISE = sound("ring_rise"), RING_COUNT = sound("ring_count"), RING_BELL = sound("ring_bell");
	/** 보스 음악. 네 번째는 맨얼굴의 딜러. */
	public static final SoundEvent[] MUSIC = {sound("music_dealer_1"), sound("music_dealer_2"), sound("music_dealer_3"), sound("music_dealer_4"), sound("music_vault"), sound("music_train"), sound("music_golem"), sound("music_puppet"), sound("music_joker"), sound("music_encore"), sound("music_ring")};

	private CasinoSounds() {
	}

	private static SoundEvent sound(String name) {
		return Registry.register(Registries.SOUND_EVENT, CasinoMod.id(name), SoundEvent.of(CasinoMod.id(name)));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
