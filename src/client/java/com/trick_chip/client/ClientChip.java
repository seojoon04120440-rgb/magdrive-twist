package com.trick_chip.client;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.trick_chip.ChipConfig;
import com.trick_chip.client.anim.ChipMotions;
import com.trick_chip.client.anim.ChipPose;
import com.trick_chip.client.anim.ChipSolver;
import com.trick_chip.client.render.ChipHands;
import com.trick_chip.item.ChipData;
import com.trick_chip.item.TrickChipItem;
import com.trick_chip.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** 플레이어 한 사람이 든 칩의 화면 상태. 1인칭과 3인칭이 같은 시계와 같은 동작을 쓴다. */
public final class ClientChip {
	private static final Map<Integer, ClientChip> ALL = new HashMap<>();

	public final ChipSolver solver = new ChipSolver();
	public float weight, legWeight;
	public int skin;
	/** 너클 롤의 박자와, 스냅할 때 확 빨라졌다가 풀리는 회전. */
	private float beat, knuckleSpin;
	private float last = -1f, elapsed, speed = 1f, speedAfter = 1f, frozen, blend = 1f, blendTicks = 1f;
	private float moving, sprint, strafe, vertical, equip;
	private boolean wasHeld, mirrored;
	private CardMotion motion;
	private CardPose hands = ChipPose.hands(), body = ChipPose.body(), fromHands = hands, fromBody = body;

	public static ClientChip of(Entity entity) {
		return byId(entity.getId());
	}

	public static ClientChip byId(int id) {
		return ALL.computeIfAbsent(id, key -> new ClientChip());
	}

	public static void clear() {
		ALL.clear();
	}

	public static void prune(MinecraftClient client) {
		if (client.world.getTime() % 100 == 0) {
			ALL.keySet().removeIf(id -> client.world.getEntityById(id) == null);
		}
	}

	// ---- 신호 -------------------------------------------------------------

	public void snap(AbstractClientPlayerEntity player, int combo, float ticks) {
		play(player, combo == 0 ? ChipMotions.FLICK : combo == 1 ? ChipMotions.BACKHAND : ChipMotions.SPREAD, ChipConfig.SNAP_WINDUP[combo], ticks);
		knuckleSpin = 1.3f;
	}

	public void toss(AbstractClientPlayerEntity player) {
		play(player, ChipMotions.TOSS, 1.4f, 7f);
		knuckleSpin = Math.max(knuckleSpin, 0.5f);
	}

	public void recall(AbstractClientPlayerEntity player) {
		play(player, ChipMotions.RECALL, 7f, 12f);
	}

	/** 돌아온 칩을 받으면 롤이 잠깐 빨라진다. */
	public void caught() {
		knuckleSpin = Math.max(knuckleSpin, 0.8f);
	}

	public void allIn() {
		start(ChipMotions.ALL_IN, 1f, 1.5f);
	}

	private void play(AbstractClientPlayerEntity player, CardMotion next, float windup, float ticks) {
		start(next, next.ticks * next.impact / (windup + 0.4f), Math.min(1.2f, windup * 0.6f));
		speedAfter = next.ticks * (1f - next.impact) / Math.max(3f, ticks * 1.15f - windup);
		if (player != null) {
			player.bodyYaw = player.headYaw;
		}
	}

	public void hitstop(float ticks) {
		if (motion != ChipMotions.ALL_IN) {
			frozen = Math.max(frozen, ticks);
		}
	}

	private void start(CardMotion next, float rate, float fade) {
		fromHands = hands.copy();
		fromBody = body.copy();
		float spin = body.get(CardPose.SPIN) % 360f;
		fromBody.set(CardPose.SPIN, spin > 180f ? spin - 360f : spin);
		blend = 0f;
		blendTicks = fade;
		motion = next;
		speed = speedAfter = rate;
		elapsed = 0f;
		frozen = 0f;
	}

	// ---- 조회 -------------------------------------------------------------

	public boolean goingAllIn() {
		return motion == ChipMotions.ALL_IN;
	}

	public CardPose hands() {
		return hands;
	}

	public CardPose body() {
		return body;
	}

	public float beat() {
		return beat;
	}

	/** 두 손을 다 쓰는 중이라 왼손 물건을 잠깐 내려야 하는가. */
	public boolean bothHands() {
		return hands.get(mirrored ? CardPose.RIGHT_OUT : CardPose.LEFT_OUT) < 0.9f;
	}

	// ---- 프레임 -------------------------------------------------------------

	public void update(AbstractClientPlayerEntity player) {
		float now = ClientCube.now();
		if (now == last) {
			return;
		}
		float dt = last < 0 || now < last || now - last > 20f ? 1f : now - last;
		last = now;
		boolean main = TrickChipItem.isHeld(player) && !player.isSpectator(), any = main || TrickChipItem.inOffHand(player);
		if (any) {
			skin = ChipData.skin(main ? player.getMainHandStack() : player.getOffHandStack());
		}
		if (main && !wasHeld) {
			equip = 0f;
			motion = null;
			blend = 1f;
		}
		wasHeld = main;
		equip = Math.min(1f, equip + dt / 6f);
		mirrored = player.getMainArm() == Arm.LEFT;

		boolean stands = main && !player.isSleeping() && !player.isFallFlying() && !player.isSwimming() && player.getPose() != EntityPose.SWIMMING && player.getPose() != EntityPose.SPIN_ATTACK && player.isAlive();
		weight = approach(weight, stands ? 1f : 0f, dt * 0.28f);
		Vec3d moved = new Vec3d(player.getX() - player.prevX, player.getY() - player.prevY, player.getZ() - player.prevZ);
		boolean walking = moved.horizontalLengthSquared() > 9.0e-4 || !player.isOnGround();
		moving = approach(moving, walking ? 1f : 0f, dt * 0.2f);
		sprint = approach(sprint, player.isSprinting() && walking ? 1f : 0f, dt * 0.12f);
		Vec3d flat = Vec3d.fromPolar(0, player.getYaw());
		float side = MathHelper.clamp((float) (moved.x * -flat.z + moved.z * flat.x) / 0.22f, -1f, 1f);
		strafe += (side - strafe) * (1f - (float) Math.exp(-0.28f * dt));
		vertical += (MathHelper.clamp((float) moved.y / 0.6f, -0.7f, 0.7f) - vertical) * (1f - (float) Math.exp(-0.30f * dt));
		legWeight = weight * (1f - moving) * (player.isInSneakingPose() || player.hasVehicle() ? 0f : 1f);

		// 가만히 있으면 세 박자, 걷고 뛰면 빨라진다
		float before = beat;
		knuckleSpin *= (float) Math.exp(-0.17f * dt);
		beat += dt * (0.20f + 0.07f * moving + 0.13f * sprint + knuckleSpin);
		if (any && motion == null && player == MinecraftClient.getInstance().player && (int) before != (int) beat && (int) (beat % ChipHands.BEATS) < 4) {
			player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), ModSounds.CHIP_ROLL, SoundCategory.PLAYERS, 0.10f + 0.10f * Math.min(1f, knuckleSpin), 0.94f + 0.05f * ((int) beat % 3), false);
		}
		if (beat > 5000f) {
			beat -= 5000f;
		}

		float step = dt;
		if (frozen > 0f) {
			float used = Math.min(frozen, dt);
			frozen -= used;
			step = dt - used + used * 0.06f;
		}
		blend = Math.min(1f, blend + step / Math.max(0.1f, blendTicks));
		if (motion != null) {
			float peak = motion.ticks * motion.impact, move = step * (elapsed < peak ? speed : speedAfter);
			if (elapsed < peak && elapsed + move > peak) {
				move = peak - elapsed + (move - (peak - elapsed)) * speedAfter / speed;
			}
			elapsed += move;
			if (elapsed >= motion.ticks) {
				motion = null;
				body.set(CardPose.SPIN, 0f);
				// 칩이 엄지 쪽에서 다시 구르기 시작한다
				beat = (float) Math.ceil(beat / ChipHands.BEATS) * ChipHands.BEATS;
			}
		}
		compose(player, now);
	}

	private void compose(AbstractClientPlayerEntity player, float now) {
		CardPose h = ChipPose.hands(), b = ChipPose.body();
		ChipMotions.idle(h, b, now, moving, sprint, mirrored ? -strafe : strafe, vertical);
		if (motion != null) {
			float p = elapsed / motion.ticks, stance = b.get(CardPose.STANCE);
			h = motion.hands(p);
			b = motion.body(p).set(CardPose.STANCE, stance);
		}
		if (mirrored) {
			h = ChipPose.mirror(h);
			b = ChipPose.mirror(b);
		}
		if (blend < 1f) {
			float w = smooth(blend);
			h = fromHands.copy().mix(h, w);
			b = fromBody.copy().mix(b, w);
		}
		if (equip < 1f) {
			float drop = 1f - smooth(equip);
			h.add(CardPose.LY, -0.4f * drop).add(CardPose.RY, -0.4f * drop);
		}
		float sense = WeaponSense.glow(player);
		h.set(CardPose.GLOW, Math.max(h.get(CardPose.GLOW), sense));
		b.set(CardPose.GLOW, Math.max(b.get(CardPose.GLOW), sense));
		hands = h;
		body = b;
		solver.solve(body, player.isInSneakingPose() ? 1f : 0f, (float) Math.toRadians(player.getPitch(MinecraftClient.getInstance().getTickDelta())));
	}

	/** 왼손에 든 칩의 자세. 주 손의 무기와 겹치지 않게 바깥으로 비켜 선다. */
	public CardPose offHand() {
		CardPose p = ChipPose.hands();
		ChipMotions.idle(p, ChipPose.body(), ClientCube.now(), moving, sprint, mirrored ? strafe : -strafe, vertical);
		p.add(CardPose.RX, 0.13f).add(CardPose.RY, -0.045f).add(CardPose.RYAW, -10f);
		return mirrored ? p : ChipPose.mirror(p);
	}

	private static float approach(float from, float to, float step) {
		return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3f - 2f * t);
	}
}
