package com.magdrive_twist.momentum;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** 같은 소리가 한꺼번에 겹쳐 찢어지지 않게 하는 문. 겹칠수록 작아지고, 짧은 사이에 네 번을 넘으면 내지 않는다. */
public final class SoundGate {
	private static final int WINDOW = 3, LIMIT = 4;
	private static final Map<SoundEvent, float[]> RECENT = new HashMap<>();

	private SoundGate() {
	}

	static void tick() {
		RECENT.values().removeIf(r -> --r[0] <= 0);
	}

	public static void play(ServerWorld world, Vec3d at, SoundEvent sound, SoundCategory category, float volume, float pitch) {
		float[] recent = RECENT.computeIfAbsent(sound, key -> new float[2]);
		if (recent[1] >= LIMIT) {
			return;
		}
		recent[0] = WINDOW;
		float quiet = 1f / MathHelper.sqrt(1f + recent[1]++);
		world.playSound(null, at.x, at.y, at.z, sound, category, clampVolume(volume * quiet), clampPitch(pitch));
	}

	public static float clampVolume(float volume) {
		return MathHelper.clamp(volume, 0f, 1.4f);
	}

	/** 이보다 높으면 소리가 얇게 찢어지고, 낮으면 늘어진다. */
	public static float clampPitch(float pitch) {
		return MathHelper.clamp(pitch, 0.6f, 1.7f);
	}
}
