package com.trick_yoyo.client.sound;

import com.magdrive_twist.momentum.SoundGate;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.registry.ModSounds;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** 베어링이 도는 소리. 요요를 따라다니고, 회전수가 줄면 낮고 작아진다. */
public final class YoyoSound extends MovingSoundInstance {
	/** 지금 울리는 수. 여럿이 함께 돌리면 한 사람 몫을 줄인다. */
	public static int playing;
	private final AbstractClientPlayerEntity player;

	public YoyoSound(AbstractClientPlayerEntity player) {
		super(ModSounds.YOYO_SLEEP_LOOP, SoundCategory.PLAYERS, SoundInstance.createRandom());
		this.player = player;
		repeat = true;
		repeatDelay = 0;
		volume = 0.05f;
		pitch = 0.9f;
		follow();
	}

	public static boolean wants(ClientYoyo yoyo) {
		return yoyo.out() && (yoyo.move == YoyoCombat.SLEEP || yoyo.move == YoyoCombat.LOOP || yoyo.move == YoyoCombat.STAR);
	}

	@Override
	public boolean canPlay() {
		return !player.isSilent();
	}

	@Override
	public boolean shouldAlwaysPlay() {
		return true;
	}

	private void follow() {
		Vec3d at = ClientYoyo.of(player).position(player, 1f);
		x = at.x;
		y = at.y;
		z = at.z;
	}

	@Override
	public void tick() {
		ClientYoyo yoyo = ClientYoyo.of(player);
		boolean on = !player.isRemoved() && wants(yoyo);
		float loud = (0.22f + 0.38f * yoyo.rpm()) / MathHelper.sqrt(Math.max(1, playing));
		volume = on ? SoundGate.clampVolume(volume + (loud - volume) * 0.3f) : volume - 0.12f;
		if (volume <= 0.02f) {
			setDone();
			return;
		}
		follow();
		pitch = SoundGate.clampPitch(pitch + (0.78f + 0.62f * yoyo.rpm() - pitch) * 0.2f);
	}
}
