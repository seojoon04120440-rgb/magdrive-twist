package com.flipping_balisong.client;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;
import com.flipping_balisong.client.anim.BalisongMotions;
import com.flipping_balisong.client.anim.Flip;
import com.flipping_balisong.client.anim.Flips;
import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.item.BalisongData;
import com.flipping_balisong.item.FlippingBalisongItem;
import com.flipping_balisong.registry.ModSounds;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import com.trick_chip.client.anim.ChipPose;
import com.trick_chip.client.anim.ChipSolver;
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

/** 플레이어 한 사람이 든 발리송의 화면 상태. 1인칭과 3인칭이 같은 시계, 같은 칼을 본다. */
public final class ClientBalisong {
	private static final Map<Integer, ClientBalisong> ALL = new HashMap<>();
	/** 쥔 채로 잠깐 쉬었다가 다음 재주로 넘어간다. */
	private static final Flip SETTLE = new Flip().fist(10, Flip.REST_ANGLE, 0, Flip.SMOOTH);
	private static final Flip[] TRICKS = {SETTLE, Flips.ROLLOVER, Flips.FANNING};

	/** 칼날이 지나간 자리: 1인칭 손 좌표계의 칼끝과 칼 밑동, 그 시각. */
	public record Trail(Vector3f tip, Vector3f root, float at) {
	}

	public interface Sweep {
		void at(Flip.Knife knife, CardPose hands, float time);
	}

	/** 1인칭 칼날의 잔상. BalisongFirstPerson 이 채우고 그린다. */
	public final Deque<Trail> trail = new ArrayDeque<>();
	public final ChipSolver solver = new ChipSolver();
	public float weight, legWeight;
	public int finish;
	private int move = BalisongCombatHandler.NONE, trick;
	private float last = -1f, elapsed, frozen, blend = 1f, idleClock;
	/** 지난 프레임부터 이번 프레임까지 대본이 흐른 구간. */
	private float sweepFrom, sweepTo, sweepTicks;
	private Flip.Play sweepPlay;
	private CardPose sweepHands = BalisongMotions.hands();
	private float moving, sprint, strafe, vertical, equip, wrappedUntil = -1000f, wrapped;
	private boolean wasHeld, mirrored;
	private CardMotion motion;
	private Flip.Knife knife = Flip.rest();
	private Flip.Play play = SETTLE.from(knife);
	private CardPose hands = BalisongMotions.hands(), body = BalisongMotions.body(), fromHands = hands, fromBody = body;

	public static ClientBalisong of(Entity entity) {
		return byId(entity.getId());
	}

	public static ClientBalisong byId(int id) {
		return ALL.computeIfAbsent(id, key -> new ClientBalisong());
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
		CardMotion[] motions = {BalisongMotions.Y2K, BalisongMotions.CHAPLIN, BalisongMotions.ICEPICK, BalisongMotions.GUARD, BalisongMotions.WHIP, BalisongMotions.SWAP, BalisongMotions.STORM};
		Flip[] flips = {Flips.Y2K, Flips.CHAPLIN, Flips.ICEPICK, Flips.GUARD, Flips.WHIP, Flips.SWAP, Flips.STORM};
		if (next >= 0 && next < motions.length) {
			play(player, next, motions[next], flips[next]);
		}
	}

	/** 받아 냈다: 막던 손이 충격에 밀린다. */
	public void clash(AbstractClientPlayerEntity player) {
		play(player, BalisongCombatHandler.GUARD, BalisongMotions.CLASH, Flips.CLASH);
	}

	private void play(AbstractClientPlayerEntity player, int next, CardMotion m, Flip flip) {
		fromHands = hands.copy();
		fromBody = body.copy();
		float spin = body.get(CardPose.SPIN) % 360f;
		fromBody.set(CardPose.SPIN, spin > 180f ? spin - 360f : spin);
		blend = 0f;
		move = next;
		motion = m;
		play = flip.from(knife);
		elapsed = 0f;
		frozen = 0f;
		if (player != null) {
			player.bodyYaw = player.headYaw;
		}
	}

	public void hitstop(float ticks) {
		if (move != BalisongCombatHandler.STORM) {
			frozen = Math.max(frozen, ticks);
		}
	}

	public void wrap(float ticks) {
		wrappedUntil = ClientCube.now() + ticks;
	}

	// ---- 조회 -------------------------------------------------------------

	public boolean storming() {
		return move == BalisongCombatHandler.STORM;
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

	public Flip.Knife knife() {
		return knife;
	}

	/** 칼날에 감긴 카드의 양 0~1. */
	public float wrapped() {
		return wrapped;
	}

	/** 지난 프레임과 이번 프레임 사이의 칼을 잘게 나눠 차례로 돌려준다. */
	public void sweep(Sweep out) {
		int n = MathHelper.clamp(MathHelper.ceil((sweepTo - sweepFrom) / 0.07f), 1, 16);
		for (int i = 1; i <= n; i++) {
			float f = i / (float) n;
			out.at(i == n || sweepPlay == null ? knife : sweepPlay.at(MathHelper.lerp(f, sweepFrom, sweepTo)), sweepHands.copy().mix(hands, f), last - sweepTicks * (1f - f));
		}
	}

	/** 칼을 든 손. 0 = 오른손 */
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
		boolean held = FlippingBalisongItem.isHeld(player) && !player.isSpectator();
		if (held) {
			finish = BalisongData.read(player.getMainHandStack()).finish;
		}
		if (held && !wasHeld) {
			// 접힌 채로 뽑아 손목으로 털어 편다
			equip = 0f;
			motion = null;
			move = BalisongCombatHandler.NONE;
			blend = 1f;
			trail.clear();
			knife = Flip.rest();
			knife.a = knife.b = 180f;
			trick = 0;
			idleClock = 0f;
			play = OPEN.from(knife);
		}
		wasHeld = held;
		equip = Math.min(1f, equip + dt / 6f);
		mirrored = player.getMainArm() == Arm.LEFT;
		wrapped += ((now < wrappedUntil && wrappedUntil - now < 400f ? 1f : 0f) - wrapped) * (1f - (float) Math.exp(-0.25f * dt));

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
		blend = Math.min(1f, blend + step / 1.1f);
		float beforeA = knife.a, beforeB = knife.b;
		sweepHands = hands;
		sweepPlay = play;
		sweepFrom = motion != null ? elapsed : idleClock;
		sweepTicks = dt;
		if (motion != null) {
			elapsed += step;
			knife = play.at(elapsed);
			sweepTo = elapsed;
			if (elapsed >= motion.ticks) {
				motion = null;
				move = BalisongCombatHandler.NONE;
				body.set(CardPose.SPIN, 0f);
				fromHands = hands.copy();
				fromBody = body.copy();
				blend = 0f;
				trick = 0;
				idleClock = 0f;
				play = SETTLE.from(knife);
			}
		} else {
			// 가만히 있으면 천천히, 걷고 뛰면 빨라진다
			idleClock += step * (1f + 0.30f * moving + 0.40f * sprint);
			knife = play.at(idleClock);
			sweepTo = idleClock;
			if (idleClock >= play.ticks()) {
				idleClock = 0f;
				trick = trick >= TRICKS.length - 1 ? 1 : trick + 1;
				play = TRICKS[trick].from(knife);
			}
		}
		if (held) {
			click(player, beforeA, knife.a);
			click(player, beforeB, knife.b);
		}
		compose(player, now);
	}

	private static final Flip OPEN = new Flip().pinch(4f, Flip.SAFE, 1.2f, 0, 0, 0, 180, Flip.SNAP).pinch(3.5f, Flip.SAFE, 1.2f, 34, 0, 0, 0, Flip.SNAP).fist(3f, Flip.REST_ANGLE, 0, Flip.SNAP).fist(8f, Flip.REST_ANGLE, 0, Flip.SMOOTH);

	/** 핸들이 끝에 닿을 때마다 "찰칵". 가까이 있는 사람에게만 작게 들린다. */
	private void click(AbstractClientPlayerEntity player, float before, float after) {
		boolean shut = before < 170f && after >= 170f, open = before > 10f && after <= 10f;
		if (shut || open) {
			float volume = motion != null ? 0.22f : 0.13f + 0.05f * moving;
			player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), ModSounds.BALISONG_FLIP, SoundCategory.PLAYERS, volume, (open ? 1.18f : 1.02f) + 0.06f * player.getRandom().nextFloat(), false);
		}
	}

	private void compose(AbstractClientPlayerEntity player, float now) {
		CardPose h = BalisongMotions.hands(), b = BalisongMotions.body();
		BalisongMotions.idle(h, b, now, moving, sprint, mirrored ? -strafe : strafe, vertical);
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

	private static float approach(float from, float to, float step) {
		return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3f - 2f * t);
	}
}
