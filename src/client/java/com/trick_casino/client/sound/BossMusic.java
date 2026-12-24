package com.trick_casino.client.sound;

import com.trick_casino.entity.DealerEntity;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;

/** 딜러와 싸우는 동안만 흐르는 곡. 판이 오르면 더 빠른 편곡으로 넘어가고, 끝나면 잦아든다. */
public final class BossMusic extends MovingSoundInstance {
	private static final double RANGE = 52;
	private static BossMusic playing;

	private final int part;
	private boolean leaving;

	private BossMusic(int part) {
		super(CasinoSounds.MUSIC[part], SoundCategory.RECORDS, SoundInstance.createRandom());
		this.part = part;
		repeat = true;
		repeatDelay = 0;
		volume = 0.05f;
		attenuationType = AttenuationType.NONE;
		relative = true;
	}

	@Override
	public void tick() {
		volume = leaving ? volume - 0.045f : Math.min(0.85f, volume + 0.09f);
		if (volume <= 0f) {
			setDone();
		}
	}

	@Override
	public boolean shouldAlwaysPlay() {
		return true;
	}

	public static void update(MinecraftClient client) {
		int part = -1;
		if (client.world != null && client.player != null) {
			for (DealerEntity dealer : client.world.getEntitiesByClass(DealerEntity.class, client.player.getBoundingBox().expand(RANGE), DealerEntity::isAlive)) {
				part = Math.max(part, dealer.phase() - 1);
			}
			for (com.trick_casino.entity.CasinoBoss boss : client.world.getEntitiesByClass(com.trick_casino.entity.CasinoBoss.class, client.player.getBoundingBox().expand(RANGE), com.trick_casino.entity.CasinoBoss::isAlive)) {
				part = Math.max(part, boss.tune());
			}
		}
		if (part < 0 && client.world != null && client.player != null && com.trick_casino.client.render.KitRenderers.ringing(client)) {
			part = 10;
		}
		if (playing != null && (playing.part != part || playing.isDone())) {
			playing.leaving = true;
			playing = null;
		}
		if (part >= 0) {
			client.getMusicTracker().stop();
			if (playing == null) {
				playing = new BossMusic(part);
				client.getSoundManager().play(playing);
			}
		}
	}

	public static void clear() {
		playing = null;
	}
}
