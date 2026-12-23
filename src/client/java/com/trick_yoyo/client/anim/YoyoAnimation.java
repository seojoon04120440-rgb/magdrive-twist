package com.trick_yoyo.client.anim;

import com.cardistry_deck.client.anim.CardPose;
import com.trick_yoyo.client.ClientYoyo;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.jetbrains.annotations.NotNull;

/** playerAnimator 층. YoyoSolver 가 매 프레임 계산한 관절 각도를 바닐라 값 위에 섞는다. */
public final class YoyoAnimation implements IAnimation {
	private final AbstractClientPlayerEntity player;

	public YoyoAnimation(AbstractClientPlayerEntity player) {
		this.player = player;
	}

	@Override
	public boolean isActive() {
		ClientYoyo yoyo = ClientYoyo.of(player);
		yoyo.update(player);
		return yoyo.weight > 0.001f;
	}

	@Override
	public void setupAnim(float tickDelta) {
		ClientYoyo.of(player).update(player);
	}

	@Override
	public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type, float tickDelta, @NotNull Vec3f value0) {
		ClientYoyo yoyo = ClientYoyo.of(player);
		YoyoSolver s = yoyo.solver;
		CardPose pose = yoyo.body();
		float w = yoyo.weight;
		boolean rotation = type == TransformType.ROTATION;
		if (!rotation && type != TransformType.POSITION) {
			return value0;
		}
		return switch (part) {
			case "body" -> rotation ? new Vec3f(value0.getX() + s.body[3] * w, value0.getY() + s.body[4] * w, value0.getZ()) : new Vec3f(value0.getX(), value0.getY() + s.body[1] * w, value0.getZ());
			case "head" -> rotation ? new Vec3f(value0.getX() + pose.get(CardPose.HEAD_PITCH) * w, value0.getY(), value0.getZ()) : value0;
			case "torso" -> rotation ? mix(value0, s.torso, 0, w) : value0;
			case "rightArm" -> mix(value0, s.right, rotation ? 3 : 0, w * (1f - pose.get(CardPose.RIGHT_OUT)));
			case "leftArm" -> mix(value0, s.left, rotation ? 3 : 0, w * (1f - pose.get(CardPose.LEFT_OUT)));
			case "rightLeg" -> rotation ? mix(value0, s.rightLeg, 0, yoyo.legWeight) : value0;
			case "leftLeg" -> rotation ? mix(value0, s.leftLeg, 0, yoyo.legWeight) : value0;
			default -> value0;
		};
	}

	private static Vec3f mix(Vec3f from, float[] to, int at, float w) {
		return new Vec3f(from.getX() + (to[at] - from.getX()) * w, from.getY() + (to[at + 1] - from.getY()) * w, from.getZ() + (to[at + 2] - from.getZ()) * w);
	}
}
