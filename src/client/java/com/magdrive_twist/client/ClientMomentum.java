package com.magdrive_twist.client;

import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.gear.GearEffects;
import com.trick_pen.PenConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** 내 모멘텀의 화면 쪽 값. 숫자로 보여 주지 않고 WeaponSense 가 빛과 소리로 바꾼다. 스왑 버퍼는 내 입력을 바로 반영하기 위한 것이다. */
public final class ClientMomentum {
	public static int momentum;
	private static Weapon last = Weapon.NONE, held = Weapon.NONE;
	private static int nextStep, swapBuffer, twin;
	private static float shown;

	private ClientMomentum() {
	}

	public static void clear() {
		momentum = nextStep = swapBuffer = twin = 0;
		last = held = Weapon.NONE;
		shown = 0f;
		WeaponSense.clear();
	}

	public static void sync(int value) {
		momentum = value;
	}

	/** 내 연계가 성공했다. */
	public static void crossed(Crossover kind) {
		if (kind == Crossover.YOYO_BALISONG) {
			ClientPlayerEntity player = MinecraftClient.getInstance().player;
			swapBuffer = MomentumCore.SWAP_BUFFER + (player == null ? 0 : GearEffects.link(player));
		} else if (kind == Crossover.PEN_BALISONG || kind == Crossover.BALISONG_PEN) {
			swapBuffer = PenConfig.TWIN_BUFFER;
			twin = PenConfig.TWIN_TICKS;
		}
	}

	/** 트윈 스핀이 이어지는 중인가. 펜과 발리송의 공격 간격이 짧아진다. */
	public static boolean twin() {
		return twin > 0;
	}

	public static void attacked(Weapon weapon, int next) {
		last = weapon;
		nextStep = next;
	}

	/** 방금 다른 무기에서 넘어왔으면 이어받을 콤보 단계, 아니면 -1. 서버의 MomentumCore.carriedStep 과 같은 규칙이다. */
	public static int carriedStep(Weapon weapon) {
		return swapBuffer > 0 && last != Weapon.NONE && last != weapon ? nextStep : -1;
	}

	/** 부드럽게 따라가는 값 0~100. */
	public static float shown() {
		return shown;
	}

	public static void tick(ClientPlayerEntity player) {
		swapBuffer = Math.max(0, swapBuffer - 1);
		twin = Math.max(0, twin - 1);
		shown = Math.abs(momentum - shown) < 0.4f ? momentum : shown + (momentum - shown) * 0.35f;
		Weapon now = Weapon.of(player.getMainHandStack());
		if (now != held) {
			if (now != Weapon.NONE && held != Weapon.NONE) {
				swapBuffer = Math.max(swapBuffer, MomentumCore.SWAP_BUFFER + GearEffects.link(player));
			}
			held = now;
		}
		WeaponSense.tick(player);
	}
}
