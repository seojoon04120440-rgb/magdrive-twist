package com.magdrive_twist.client.mixin;

import com.trick_casino.client.fx.FinisherFx;
import com.trick_casino.client.fx.ShowFx;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 피니시 동안 카메라가 옆으로 돌아 나와 나와 보스를 함께 비춘다. */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Vec3d pos;

	@Shadow
	private float yaw;

	@Shadow
	private float pitch;

	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	protected abstract void setPos(Vec3d pos);

	@Inject(method = "update", at = @At("TAIL"))
	private void trickCasino$finisher(BlockView area, Entity focused, boolean thirdPerson, boolean inverse, float delta, CallbackInfo ci) {
		FinisherFx.Shot shot = thirdPerson ? FinisherFx.camera(focused, pos, yaw, pitch) : null;
		if (shot == null && thirdPerson) {
			shot = ShowFx.camera(focused, pos, yaw, pitch);
		}
		if (shot != null) {
			setRotation(shot.yaw(), shot.pitch());
			setPos(shot.at());
		}
	}
}
