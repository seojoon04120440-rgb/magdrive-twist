package com.magdrive_twist.client;

import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import net.minecraft.client.network.ClientPlayerEntity;

/** 내 모멘텀의 화면 쪽 값. 서버가 보낸 값과, 내 입력을 바로 반영하기 위한 스왑 버퍼. */
public final class ClientMomentum {
	public static int momentum, pulseTicks;
	/** 마지막 연계와 그 시각. */
	public static Crossover crossover;
	public static float crossoverAt = -1000f;
	private static Weapon last = Weapon.NONE, held = Weapon.NONE;
	private static int nextStep, swapBuffer;
	private static float shown;

	private ClientMomentum() {
	}

	public static void clear() {
		momentum = pulseTicks = nextStep = swapBuffer = 0;
		last = held = Weapon.NONE;
		crossover = null;
		shown = 0f;
	}

	public static void sync(int value, int pulse) {
		momentum = value;
		pulseTicks = pulse;
	}

	public static void crossed(Crossover kind) {
		crossover = kind;
		crossoverAt = ClientCube.now();
	}

	public static void attacked(Weapon weapon, int next) {
		last = weapon;
		nextStep = next;
	}

	/** 방금 다른 무기에서 넘어왔으면 이어받을 콤보 단계, 아니면 -1. 서버의 MomentumCore.carriedStep 과 같은 규칙이다. */
	public static int carriedStep(Weapon weapon) {
		return swapBuffer > 0 && last != Weapon.NONE && last != weapon ? nextStep : -1;
	}

	public static float shown() {
		return shown;
	}

	public static void tick(ClientPlayerEntity player) {
		swapBuffer = Math.max(0, swapBuffer - 1);
		pulseTicks = Math.max(0, pulseTicks - 1);
		shown += (momentum - shown) * 0.35f;
		Weapon now = Weapon.of(player.getMainHandStack());
		if (now != held) {
			if (now != Weapon.NONE && held != Weapon.NONE) {
				swapBuffer = MomentumCore.SWAP_BUFFER;
			}
			held = now;
		}
	}
}
