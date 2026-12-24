package com.trick_casino.client.anim;

import static com.trick_casino.client.anim.Moves.*;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import org.jetbrains.annotations.NotNull;

/** Moves 의 표 하나를 플레이어 몸에 입힌다. 다른 무기 동작 위에 덮인다. */
abstract class ChoreoAnimation implements IAnimation {
	protected float[] now = new float[SIZE];
	protected float weight;

	@Override
	public void setupAnim(float tickDelta) {
	}

	@Override
	public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type, float tickDelta, @NotNull Vec3f value0) {
		float w = weight;
		if (type == TransformType.POSITION) {
			return part.equals("body") ? new Vec3f(value0.getX(), value0.getY() * (1 - w) + now[LIFT] * w, value0.getZ() * (1 - w) - now[FWD] * w) : value0;
		}
		if (type != TransformType.ROTATION) {
			return value0;
		}
		return switch (part) {
			case "body" -> mix(value0, -now[LEAN], -now[SPIN], 0, w);
			case "torso" -> mix(value0, now[BOW], now[TWIST], 0, w);
			case "head" -> mix(value0, now[HEAD], 0, 0, w);
			case "rightArm" -> mix(value0, now[RP], now[RY], now[RR], w);
			case "leftArm" -> mix(value0, now[LP], now[LY], now[LR], w);
			case "rightLeg" -> mix(value0, now[RL], 6, 2, w);
			case "leftLeg" -> mix(value0, now[LL], -6, -2, w);
			default -> value0;
		};
	}

	private static Vec3f mix(Vec3f from, float x, float y, float z, float w) {
		float k = (float) Math.PI / 180;
		return new Vec3f(from.getX() + (x * k - from.getX()) * w, from.getY() + (y * k - from.getY()) * w, from.getZ() + (z * k - from.getZ()) * w);
	}
}
