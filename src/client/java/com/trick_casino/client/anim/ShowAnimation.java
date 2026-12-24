package com.trick_casino.client.anim;

import com.trick_casino.client.fx.ShowFx;
import net.minecraft.client.network.AbstractClientPlayerEntity;

/** 자랑 모션 동안의 몸동작. */
public final class ShowAnimation extends ChoreoAnimation {
	private final AbstractClientPlayerEntity player;

	public ShowAnimation(AbstractClientPlayerEntity player) {
		this.player = player;
	}

	@Override
	public boolean isActive() {
		ShowFx.Run run = ShowFx.of(player);
		if (run == null) {
			weight = 0;
			return false;
		}
		float t = run.time();
		weight = Math.max(0, Math.min(1, Math.min(t / 4f, (run.plan.total - t) / 5f)));
		now = Moves.show(run.plan, t);
		return weight > 0.001f;
	}
}
