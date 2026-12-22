package com.magdrive_twist.client.anim;

import java.util.LinkedHashMap;
import java.util.Map;

/** 동작 하나 = 채널별 곡선 묶음. 시간은 틱이 아니라 진행도 0~1 이다. */
public final class Motion {
	/** 기준 길이(틱). 공격 속도에 따라 늘고 준다. */
	public final float ticks;
	/** 타격이 일어나는 진행도. */
	public final float impact;
	private final Map<Integer, Curve> body = new LinkedHashMap<>(), hands = new LinkedHashMap<>();

	Motion(float ticks, float impact) {
		this.ticks = ticks;
		this.impact = impact;
	}

	/** 3인칭 채널 (Pose). */
	Motion body(int channel, float... keys) {
		body.put(channel, Curve.of(keys));
		return this;
	}

	/** 1인칭 채널 (HandPose). */
	Motion hands(int channel, float... keys) {
		hands.put(channel, Curve.of(keys));
		return this;
	}

	public void applyBody(Pose pose, float p) {
		body.forEach((channel, curve) -> pose.v[channel] = curve.at(p));
	}

	public void applyHands(HandPose pose, float p) {
		hands.forEach((channel, curve) -> pose.v[channel] = curve.at(p));
	}
}
