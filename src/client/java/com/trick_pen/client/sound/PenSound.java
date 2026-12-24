package com.trick_pen.client.sound;

import com.magdrive_twist.momentum.SoundGate;
import com.trick_pen.client.ClientPen;
import com.trick_pen.item.TrickPenItem;
import com.trick_pen.registry.ModSounds;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** 펜이 바람을 가르며 도는 소리. 회전수가 오르면 빨라지고 커진다. 천천히 돌릴 때는 들리지 않는다. */
public final class PenSound extends MovingSoundInstance {
	/** 지금 울리는 수. 여럿이 함께 돌리면 한 사람 몫을 줄인다. */
	public static int playing;
	private final AbstractClientPlayerEntity player;

	public PenSound(AbstractClientPlayerEntity player) {
		super(ModSounds.PEN_SPIN_LOOP, SoundCategory.PLAYERS, SoundInstance.createRandom());
		this.player = player;
		repeat = true;
		repeatDelay = 0;
		volume = 0.03f;
		pitch = 0.8f;
		follow();
	}

	public static boolean wants(AbstractClientPlayerEntity player) {
		return player.isAlive() && TrickPenItem.isHeld(player) && ClientPen.of(player).spin() > 0.14f;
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
		x = player.getX();
		y = player.getEyeY() - 0.4;
		z = player.getZ();
	}

	@Override
	public void tick() {
		float spin = ClientPen.of(player).spin();
		boolean on = !player.isRemoved() && wants(player);
		float loud = (0.06f + 0.34f * spin) / MathHelper.sqrt(Math.max(1, playing));
		volume = on ? SoundGate.clampVolume(volume + (loud - volume) * 0.25f) : volume - 0.06f;
		if (volume <= 0.015f) {
			setDone();
			return;
		}
		follow();
		pitch = SoundGate.clampPitch(pitch + (0.72f + 0.70f * spin - pitch) * 0.2f);
	}
}
