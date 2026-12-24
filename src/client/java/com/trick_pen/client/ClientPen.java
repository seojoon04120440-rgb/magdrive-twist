package com.trick_pen.client;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.trick_chip.client.anim.ChipPose;
import com.trick_chip.client.anim.ChipSolver;
import com.trick_pen.PenConfig;
import com.trick_pen.client.anim.PenMotions;
import com.trick_pen.client.anim.Spin;
import com.trick_pen.client.anim.Spins;
import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_pen.item.PenData;
import com.trick_pen.item.TrickPenItem;
import com.trick_pen.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.Deque;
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
import org.joml.Vector3f;

/** 플레이어 한 사람이 든 펜의 화면 상태. 1인칭과 3인칭이 같은 시계, 같은 펜을 본다. */
public final class ClientPen {
	private static final Map<Integer, ClientPen> ALL = new HashMap<>();
	private static final Spin[] TRICKS = {Spins.THUMB_AROUND, Spins.SONIC, Spins.THUMB_AROUND, Spins.CHARGE};
	private static final CardMotion[] MOTIONS = {PenMotions.PASS_THUMB, PenMotions.PASS_SONIC, PenMotions.PASS_CHARGE, PenMotions.WHIP, PenMotions.CATCH, PenMotions.DASH, PenMotions.SWAP, PenMotions.STORM};
	private static final Spin[] SPINS = {Spins.PASS_THUMB, Spins.PASS_SONIC, Spins.PASS_CHARGE, Spins.WHIP, Spins.CATCH, Spins.DASH, Spins.SWAP, Spins.STORM};

	/** 펜의 두 끝이 지나간 자리: 1인칭 손 좌표계의 펜촉, 꼬리, 가운데와 그 시각과 각도. */
	public record Trail(Vector3f tip, Vector3f tail, Vector3f center, float at, float phi) {
	}

	public interface Sweep {
		void at(Spin.Pen pen, CardPose hands, float time);
	}

	/** 1인칭 펜 끝의 잔상. PenFirstPerson 이 채우고 그린다. */
	public final Deque<Trail> trail = new ArrayDeque<>();
	public final ChipSolver solver = new ChipSolver();
	public float weight, legWeight;
	public int mod = PenConfig.BALANCED;
	private int move = PenSpinCombatHandler.NONE, trick, finger;
	private float last = -1f, elapsed, frozen, blend = 1f, idleClock, rpm, boost;
	private float sweepFrom, sweepTo, sweepTicks;
	private Spin.Play sweepPlay;
	private CardPose sweepHands = PenMotions.hands();
	private float moving, sprint, strafe, vertical, equip, twinUntil = -1000f;
	private boolean wasHeld, mirrored;
	private CardMotion motion;
	private Spin.Pen pen = Spin.rest();
	private Spin.Play play = TRICKS[0].from(pen);
	private CardPose hands = PenMotions.hands(), body = PenMotions.body(), fromHands = hands, fromBody = body;

	public static ClientPen of(Entity entity) {
		return byId(entity.getId());
	}

	public static ClientPen byId(int id) {
		return ALL.computeIfAbsent(id, key -> new ClientPen());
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

	public void start(AbstractClientPlayerEntity player, int next) {
		if (next < 0 || next >= MOTIONS.length) {
			return;
		}
		fromHands = hands.copy();
		fromBody = body.copy();
		float spin = body.get(CardPose.SPIN) % 360f;
		fromBody.set(CardPose.SPIN, spin > 180f ? spin - 360f : spin);
		blend = 0f;
		move = next;
		motion = MOTIONS[next];
		play = SPINS[next].from(pen);
		elapsed = 0f;
		frozen = 0f;
		if (next <= PenSpinCombatHandler.CHARGE) {
			boost = 1f;
		}
		if (player != null) {
			player.bodyYaw = player.headYaw;
		}
	}

	public void hitstop(float ticks) {
		if (move != PenSpinCombatHandler.STORM) {
			frozen = Math.max(frozen, ticks);
		}
	}

	public void twin(float ticks) {
		twinUntil = ClientCube.now() + ticks;
	}

	// ---- 조회 -------------------------------------------------------------

	public boolean storming() {
		return move == PenSpinCombatHandler.STORM;
	}

	public boolean attacking() {
		return motion != null;
	}

	public CardPose hands() {
		return hands;
	}

	public CardPose body() {
		return body;
	}

	public Spin.Pen pen() {
		return pen;
	}

	/** 화면에 보이는 회전의 세기 0~1. 치는 순간에는 조금 더 센 것처럼 보인다. */
	public float spin() {
		return Math.min(1f, PenConfig.ratio(rpm) + 0.25f * boost);
	}

	/** 트윈 스핀이 남긴 빛 0~1. */
	public float twinned() {
		float left = twinUntil - ClientCube.now();
		return left <= 0f || left > 400f ? 0f : Math.min(1f, left / 14f);
	}

	/** 지난 프레임과 이번 프레임 사이의 펜을 잘게 나눠 차례로 돌려준다. */
	public void sweep(Sweep out) {
		int n = MathHelper.clamp(MathHelper.ceil((sweepTo - sweepFrom) / 0.07f), 1, 18);
		for (int i = 1; i <= n; i++) {
			float f = i / (float) n;
			out.at(i == n || sweepPlay == null ? pen : sweepPlay.at(MathHelper.lerp(f, sweepFrom, sweepTo)), sweepHands.copy().mix(hands, f), last - sweepTicks * (1f - f));
		}
	}

	/** 펜을 든 손. 0 = 오른손 */
	public int lead() {
		return mirrored ? 1 : 0;
	}

	// ---- 프레임 -------------------------------------------------------------

	public void update(AbstractClientPlayerEntity player) {
		float now = ClientCube.now();
		if (now == last) {
			return;
		}
		float dt = last < 0 || now < last || now - last > 20f ? 1f : now - last;
		last = now;
		boolean held = TrickPenItem.isHeld(player) && !player.isSpectator();
		if (held) {
			PenData d = PenData.read(player.getMainHandStack());
			mod = d.modWeight;
			rpm += (d.rpm - rpm) * (1f - (float) Math.exp(-0.30f * dt));
		}
		boost *= (float) Math.exp(-0.16f * dt);
		if (held && !wasHeld) {
			equip = 0f;
			motion = null;
			move = PenSpinCombatHandler.NONE;
			blend = 1f;
			trail.clear();
			pen = Spin.rest();
			trick = 0;
			idleClock = 0f;
			play = TRICKS[0].from(pen);
		}
		wasHeld = held;
		equip = Math.min(1f, equip + dt / 6f);
		mirrored = player.getMainArm() == Arm.LEFT;

		boolean stands = held && !player.isSleeping() && !player.isFallFlying() && !player.isSwimming() && player.getPose() != EntityPose.SWIMMING && player.getPose() != EntityPose.SPIN_ATTACK && player.isAlive();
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

		float step = dt;
		if (frozen > 0f) {
			float used = Math.min(frozen, dt);
			frozen -= used;
			step = dt - used + used * 0.05f;
		}
		blend = Math.min(1f, blend + step / 0.9f);
		sweepHands = hands;
		sweepPlay = play;
		sweepFrom = motion != null ? elapsed : idleClock;
		sweepTicks = dt;
		if (motion != null) {
			elapsed += step;
			pen = play.at(elapsed);
			sweepTo = elapsed;
			if (elapsed >= motion.ticks) {
				motion = null;
				move = PenSpinCombatHandler.NONE;
				body.set(CardPose.SPIN, 0f);
				fromHands = hands.copy();
				fromBody = body.copy();
				blend = 0f;
				trick = 0;
				idleClock = 0f;
				play = TRICKS[0].from(pen);
			}
		} else {
			// 회전수가 오르면 같은 손놀림이 그만큼 빨라진다. 눈으로 좇을 수 있는 데까지만
			idleClock += step * (0.95f + 2.9f * PenConfig.ratio(rpm));
			pen = play.at(idleClock);
			sweepTo = idleClock;
			if (idleClock >= play.ticks()) {
				idleClock = 0f;
				trick = (trick + 1) % TRICKS.length;
				play = TRICKS[trick].from(pen);
			}
		}
		if (held) {
			tap(player);
		}
		compose(player, now);
	}

	/** 펜이 다른 손가락으로 넘어갈 때마다 "톡". 가까이 있는 사람에게만 작게 들린다. */
	private void tap(AbstractClientPlayerEntity player) {
		int now = 0;
		for (int i = 1; i < Spin.STYLES; i++) {
			if (pen.style[i] > pen.style[now]) {
				now = i;
			}
		}
		if (now != finger) {
			finger = now;
			if (now != Spin.OPEN) {
				player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), ModSounds.PEN_PASS, SoundCategory.PLAYERS, 0.16f + 0.10f * spin(), 0.96f + 0.05f * now + 0.05f * player.getRandom().nextFloat(), false);
			}
		}
	}

	private void compose(AbstractClientPlayerEntity player, float now) {
		CardPose h = PenMotions.hands(), b = PenMotions.body();
		PenMotions.idle(h, b, now, moving, sprint, mirrored ? -strafe : strafe, vertical, PenConfig.ratio(rpm));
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
		float spin = spin(), sense = Math.max(Math.max(WeaponSense.glow(player), 0.55f * spin * spin), 0.8f * twinned());
		h.set(CardPose.GLOW, Math.max(h.get(CardPose.GLOW), sense));
		b.set(CardPose.GLOW, Math.max(b.get(CardPose.GLOW), sense));
		hands = h;
		body = b;
		solver.solve(body, player.isInSneakingPose() ? 1f : 0f, (float) Math.toRadians(player.getPitch(MinecraftClient.getInstance().getTickDelta())));
	}

	private static float approach(float from, float to, float step) {
		return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3f - 2f * t);
	}
}
