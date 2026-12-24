package com.trick_casino.finish;

import net.minecraft.server.network.ServerPlayerEntity;

/** 피니시로 마무리할 수 있는 보스. */
public interface Finishable {
	/** 지금 무릎을 꿇고 있어서 붙잡을 수 있는가. 양쪽에서 부른다. */
	boolean kneeling();

	/** 붙잡혔다. ticks 동안 꼼짝 못 한다. */
	void caught(int ticks);

	/** 피니시의 한 대. share = 최대 체력 가운데 얼마를 깎는가. */
	void finished(ServerPlayerEntity player, float share, boolean last);
}
