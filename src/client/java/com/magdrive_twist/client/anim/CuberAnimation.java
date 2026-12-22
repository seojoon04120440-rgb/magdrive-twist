package com.magdrive_twist.client.anim;

import com.magdrive_twist.client.ClientCube;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.jetbrains.annotations.NotNull;

/**
 * playerAnimator 층. 키프레임 파일 대신 PoseSolver 가 매 프레임 계산한 각도를 넣는다.
 * 그래서 공격 속도, 히트스톱, 시선 높낮이, 웅크림에 자세가 그대로 따라온다.
 * 바닐라 값(value0) 위에 weight 만큼 섞으므로 걷기와 고개 움직임은 살아 있다.
 */
public final class CuberAnimation implements IAnimation {
	private final AbstractClientPlayerEntity player;

	public CuberAnimation(AbstractClientPlayerEntity player) {
		this.player = player;
	}

	private ClientCube cube() {
		return ClientCube.of(player);
	}

	@Override
	public boolean isActive() {
		ClientCube cube = cube();
		cube.update(player);
		return cube.weight > 0.001f;
	}

	@Override
	public void setupAnim(float tickDelta) {
		cube().update(player);
	}

	@Override
	public @NotNull Vec3f get3DTransform(@NotNull String part, @NotNull TransformType type, float tickDelta, @NotNull Vec3f value0) {
		ClientCube cube = cube();
		PoseSolver s = cube.solver;
		float w = cube.weight;
		boolean rotation = type == TransformType.ROTATION;
		if (!rotation && type != TransformType.POSITION) {
			return value0;
		}
		return switch (part) {
			case "body" -> rotation
					? new Vec3f(value0.getX() + s.body[3] * w, value0.getY() + s.body[4] * w, value0.getZ() + s.body[5] * w)
					: new Vec3f(value0.getX() + s.body[0] * w, value0.getY() + s.body[1] * w, value0.getZ() + s.body[2] * w);
			case "head" -> rotation ? new Vec3f(value0.getX() + cube.pose().get(Pose.HEAD_PITCH) * w, value0.getY(), value0.getZ()) : value0;
			case "torso" -> rotation ? mix(value0, s.torso, 0, w) : value0;
			case "rightArm" -> mix(value0, s.right, rotation ? 3 : 0, w);
			case "leftArm" -> mix(value0, s.left, rotation ? 3 : 0, w * cube.leftWeight);
			case "rightLeg" -> rotation ? mix(value0, s.rightLeg, 0, cube.legWeight) : value0;
			case "leftLeg" -> rotation ? mix(value0, s.leftLeg, 0, cube.legWeight) : value0;
			default -> value0;
		};
	}

	private static Vec3f mix(Vec3f from, float[] to, int at, float w) {
		return new Vec3f(from.getX() + (to[at] - from.getX()) * w, from.getY() + (to[at + 1] - from.getY()) * w, from.getZ() + (to[at + 2] - from.getZ()) * w);
	}
}
