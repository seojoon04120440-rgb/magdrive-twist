package com.cardistry_deck.client.sound;

import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.momentum.SoundGate;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** 스프링 소리. 쏟을수록 음높이가 올라가고, 멈추면 빠르게 잦아든다. */
public final class SpringSound extends MovingSoundInstance {
	/** 지금 울리는 스프링 소리의 수. 여럿이 함께 쏟으면 한 사람 몫을 줄인다. */
	public static int playing;
	private final AbstractClientPlayerEntity player;

	public SpringSound(AbstractClientPlayerEntity player) {
		super(ModSounds.CARD_SPRING_LOOP, SoundCategory.PLAYERS, SoundInstance.createRandom());
		this.player = player;
		repeat = true;
		repeatDelay = 0;
		volume = 0.35f;
		pitch = 0.86f;
		follow();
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
		y = player.getBodyY(0.7);
		z = player.getZ();
	}

	@Override
	public void tick() {
		ClientDeck deck = ClientDeck.of(player);
		boolean on = !player.isRemoved() && CardistryDeckItem.isHeld(player) && deck.data.isSpringing;
		volume = on ? Math.min(0.85f / MathHelper.sqrt(Math.max(1, playing)), volume + 0.25f) : volume - 0.30f;
		if (volume <= 0.02f) {
			setDone();
			return;
		}
		follow();
		float want = 0.86f + 0.72f * deck.data.springCharge();
		pitch = SoundGate.clampPitch(pitch + (want - pitch) * 0.35f);
	}
}
