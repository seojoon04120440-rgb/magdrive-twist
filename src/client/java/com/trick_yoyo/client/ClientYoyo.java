package com.trick_yoyo.client;

import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.ClientCube;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.anim.YoyoMotions;
import com.trick_yoyo.client.anim.YoyoPose;
import com.trick_yoyo.client.anim.YoyoSolver;
import com.trick_yoyo.client.render.YoyoHands;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.combat.YoyoPath;
import com.trick_yoyo.entity.TrickYoyoEntity;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 플레이어 한 사람의 요요. 손동작과 날아가는 요요가 시계 하나를 함께 쓴다. */
public final class ClientYoyo {
	private static final Map<Integer, ClientYoyo> ALL = new HashMap<>();
	private static final CardMotion[] MOTIONS = {YoyoMotions.PASS, YoyoMotions.SWEEP, YoyoMotions.BREAK, YoyoMotions.LOOP, YoyoMotions.THROW, YoyoMotions.BIND, null, YoyoMotions.STAR_BIND};

	public final YoyoSolver solver = new YoyoSolver();
	public final YoyoHands.Scene scene = new YoyoHands.Scene();
	public float weight, legWeight;
	public int finish, bearing;
	/** 지금 동작과 그 동작이 시작된 뒤의 틱. */
	public int move = YoyoCombat.NONE;
	public float clock, speed = 1f;
	/** 별의 중심이나 칩(중계점). */
	public Vec3d center = Vec3d.ZERO;
	public float starYaw;
	public List<Vec3d> relay = List.of();
	private double reach = -1;
	private Vec3d bindFrom = Vec3d.ZERO, sleepAt, sleepBefore;
	/** 카드 커튼이 끝나는 시각. */
	public float curtainFrom = -1000f, curtainUntil = -1000f;
	/** 3인칭에서 줄이 시작되는 손끝 (카메라 회전까지 끝난 화면 좌표). */
	public final Vector3f finger = new Vector3f();
	/** 1인칭 손이 그려진 좌표계. 손 전용 시야각으로 잰 화면 좌표다. */
	public final Matrix4f handView = new Matrix4f();
	public boolean fingerInHand;
	public float fingerAt = -1000f, propWeight;
	/** 회전축 (부드럽게 따라간다). */
	public final Vector3f axis = new Vector3f(1, 0, 0);
	/** 지나온 자리와 시각. */
	public final Deque<Object[]> trail = new ArrayDeque<>();
	public float spin;
	private float last = -1f, blend = 1f, blendTicks = 1f, moving, sprint, strafe, vertical, equip, still, flickAt = -1000f, shownRpm;
	private boolean wasHeld;
	private int lead;
	private CardPose hands = YoyoPose.hands(), body = YoyoPose.body(), fromHands = hands, fromBody = body;

	public static ClientYoyo of(Entity entity) {
		return byId(entity.getId());
	}

	public static ClientYoyo byId(int id) {
		return ALL.computeIfAbsent(id, key -> new ClientYoyo());
	}

	public static void clear() {
		ALL.clear();
	}

	public static void prune(MinecraftClient client) {
		if (client.world.getTime() % 100 == 0) {
			ALL.keySet().removeIf(id -> client.world.getEntityById(id) == null);
		}
	}

	// ---- 신호 ---------------------------------------------------------------

	public void start(AbstractClientPlayerEntity player, int next, float rate) {
		fromHands = hands.copy();
		fromBody = body.copy();
		fromBody.set(CardPose.SPIN, 0);
		blend = 0f;
		blendTicks = next == YoyoCombat.BIND ? 0.8f : 1.3f;
		move = next;
		clock = 0f;
		reach = -1;
		speed = rate;
		relay = List.of();
		still = 0f;
		if (next != YoyoCombat.BIND) {
			trail.clear();
			sleepAt = sleepBefore = null;
		}
		if (player != null) {
			player.bodyYaw = player.headYaw;
			starYaw = player.getYaw();
		}
		spin = Math.max(spin, 1.4f);
	}

	public void bind(AbstractClientPlayerEntity player, Vec3d from, float rate) {
		start(player, YoyoCombat.BIND, rate);
		bindFrom = from;
		curtainUntil = Math.min(curtainUntil, ClientCube.now() + 4f);
	}

	public void relay(Vec3d chip, List<Vec3d> points) {
		move = YoyoCombat.RELAY;
		clock = 0f;
		speed = 1f;
		center = chip;
		relay = points;
	}

	public void curtain(Vec3d at, float ticks) {
		curtainFrom = ClientCube.now();
		curtainUntil = curtainFrom + ticks;
		sleepAt = sleepBefore = at;
	}

	/** 서버가 손에 돌아왔다고 알렸다. 받는 동작은 끝까지 이어 간다. */
	public void caught() {
		if (move == YoyoCombat.SLEEP || move == YoyoCombat.RELAY) {
			move = YoyoCombat.NONE;
		}
	}

	// ---- 조회 ---------------------------------------------------------------

	public boolean starring() {
		return move == YoyoCombat.STAR;
	}

	public boolean busy() {
		return move == YoyoCombat.STAR || move == YoyoCombat.LOOP || move == YoyoCombat.RELAY;
	}

	/** 요요가 줄 끝에 나가 있는가. */
	public boolean out() {
		return switch (move) {
			case YoyoCombat.PASS, YoyoCombat.SWEEP, YoyoCombat.BREAK -> clock >= YoyoConfig.WINDUP[move] && clock < YoyoConfig.WINDUP[move] + YoyoConfig.FLIGHT[move];
			case YoyoCombat.LOOP -> clock >= YoyoConfig.LOOP_WINDUP && clock < YoyoConfig.LOOP_WINDUP + YoyoConfig.LOOP_TICKS;
			case YoyoCombat.SLEEP -> clock >= 3f;
			case YoyoCombat.BIND -> clock < YoyoConfig.BIND_TICKS;
			case YoyoCombat.RELAY -> true;
			case YoyoCombat.STAR -> clock >= 4f && clock < YoyoConfig.STAR_BIND + 6f;
			default -> false;
		};
	}

	public CardPose hands() {
		return hands;
	}

	public CardPose body() {
		return body;
	}

	/** 줄을 맨 손. 0 = 오른손 */
	public int lead() {
		return lead;
	}

	/** 전방 던지기가 무언가에 막혀 그 앞에서 갈리는 중인가. */
	public boolean grinding() {
		float t = (clock - YoyoConfig.WINDUP[YoyoCombat.PASS]) / YoyoConfig.FLIGHT[YoyoCombat.PASS];
		return move == YoyoCombat.PASS && reach > 0 && reach < YoyoConfig.PASS_REACH - 0.1 && t > 0.24f && t < 0.62f;
	}

	public float rpm() {
		return shownRpm;
	}

	/** 왼손 물건을 잠깐 내려야 하는가. */
	public boolean bothHands() {
		return hands.get(lead == 0 ? CardPose.LEFT_OUT : CardPose.RIGHT_OUT) < 0.9f;
	}

	/** 지금 프레임의 요요 자리. */
	public Vec3d position(AbstractClientPlayerEntity player, float delta) {
		Vec3d eye = player.getCameraPosVec(delta), hand = YoyoPath.hand(eye, player.getYaw(delta), player.getPitch(delta), side());
		return switch (move) {
			case YoyoCombat.PASS, YoyoCombat.SWEEP, YoyoCombat.BREAK, YoyoCombat.LOOP -> {
				boolean loop = move == YoyoCombat.LOOP;
				float t = (clock - (loop ? YoyoConfig.LOOP_WINDUP : YoyoConfig.WINDUP[move])) / (loop ? YoyoConfig.LOOP_TICKS : YoyoConfig.FLIGHT[move]);
				double want = YoyoPath.reach(player, move, delta);
				// 맞은 적이 쓰러지거나 밀려나도 요요가 순간이동하지 않는다
				reach = reach < 0 || t <= 0 ? want : reach + MathHelper.clamp(want - reach, -0.45, 0.05);
				yield YoyoPath.at(move, t, eye, player.getYaw(delta), player.getPitch(delta), side(), reach);
			}
			case YoyoCombat.SLEEP -> {
				if (player != MinecraftClient.getInstance().player) {
					for (TrickYoyoEntity entity : player.getWorld().getEntitiesByClass(TrickYoyoEntity.class, player.getBoundingBox().expand(16), e -> e.ownerId() == player.getId())) {
						yield entity.getLerpedPos(delta);
					}
				}
				yield sleepAt == null ? hand : sleepBefore.lerp(sleepAt, delta);
			}
			case YoyoCombat.BIND -> YoyoPath.back(bindFrom, hand, clock / YoyoConfig.BIND_TICKS);
			case YoyoCombat.RELAY -> {
				int leg = Math.min(relay.size() - 1, (int) (clock / YoyoConfig.RELAY_LEG));
				yield relay.isEmpty() ? center : (leg == 0 ? center : relay.get(leg - 1)).lerp(relay.get(leg), Math.min(1f, clock / YoyoConfig.RELAY_LEG - leg));
			}
			case YoyoCombat.STAR -> {
				if (clock < YoyoConfig.STAR_FROM) {
					yield hand.lerp(YoyoPath.star(center, starYaw, 0, 0), MathHelper.clamp((clock - 4) / (YoyoConfig.STAR_FROM - 4), 0f, 1f));
				}
				if (clock < YoyoConfig.STAR_BIND) {
					yield YoyoPath.onStar(center, starYaw, Math.min(5f, (clock - YoyoConfig.STAR_FROM) / YoyoConfig.STAR_LEG), starPull());
				}
				yield YoyoPath.back(center, hand, (clock - YoyoConfig.STAR_BIND) / 6f);
			}
			default -> hand;
		};
	}

	public float starPull() {
		return MathHelper.clamp((clock - YoyoConfig.STAR_PULL) / (YoyoConfig.STAR_BIND - YoyoConfig.STAR_PULL), 0f, 1f);
	}

	public int side() {
		return lead == 0 ? 1 : -1;
	}

	// ---- 진행 ---------------------------------------------------------------

	/** 한 틱에 한 번: 내 요요의 슬립 조종. 서버와 같은 식을 쓴다. */
	public void tick(AbstractClientPlayerEntity player) {
		if (move != YoyoCombat.SLEEP || clock < 2.5f) {
			return;
		}
		if (sleepAt == null) {
			sleepAt = sleepBefore = YoyoPath.hand(player.getEyePos(), player.getYaw(), player.getPitch(), side());
		}
		sleepBefore = sleepAt;
		if (TrickYoyoItem.isHeld(player)) {
			sleepAt = YoyoPath.steer(player, sleepAt);
		}
	}

	public void update(AbstractClientPlayerEntity player) {
		float now = ClientCube.now();
		if (now == last) {
			return;
		}
		float dt = last < 0 || now < last || now - last > 20f ? 1f : now - last;
		last = now;
		boolean main = TrickYoyoItem.isHeld(player) && !player.isSpectator(), self = player == MinecraftClient.getInstance().player;
		if (main || TrickYoyoItem.inOffHand(player)) {
			YoyoData d = YoyoData.read(main ? player.getMainHandStack() : player.getOffHandStack());
			finish = d.finish;
			bearing = d.bearing;
			if (main && move == YoyoCombat.SLEEP && clock > 16f && !d.sleeping) {
				move = YoyoCombat.NONE; // 서버가 받아 주지 않은 슬립
			}
			shownRpm += (d.rpm / YoyoConfig.MAX_RPM - shownRpm) * (1f - (float) Math.exp(-0.3f * dt));
		}
		lead = player.getMainArm() == Arm.LEFT ? 1 : 0;
		if (main && !wasHeld) {
			equip = 0f;
			if (move != YoyoCombat.SLEEP) {
				move = YoyoCombat.NONE;
			}
			blend = 1f;
			still = 60f;
		}
		wasHeld = main;
		equip = Math.min(1f, equip + dt / 6f);

		boolean stands = main && !player.isSleeping() && !player.isFallFlying() && !player.isSwimming() && player.getPose() != EntityPose.SWIMMING && player.getPose() != EntityPose.SPIN_ATTACK && player.isAlive();
		weight = approach(weight, stands ? 1f : 0f, dt * 0.28f);
		Vec3d moved = new Vec3d(player.getX() - player.prevX, player.getY() - player.prevY, player.getZ() - player.prevZ);
		boolean walking = moved.horizontalLengthSquared() > 9.0e-4 || !player.isOnGround();
		moving = approach(moving, walking ? 1f : 0f, dt * 0.2f);
		sprint = approach(sprint, player.isSprinting() && walking ? 1f : 0f, dt * 0.12f);
		Vec3d flat = Vec3d.fromPolar(0, player.getYaw());
		strafe += (MathHelper.clamp((float) (moved.x * -flat.z + moved.z * flat.x) / 0.22f, -1f, 1f) - strafe) * (1f - (float) Math.exp(-0.28f * dt));
		vertical += (MathHelper.clamp((float) moved.y / 0.6f, -0.7f, 0.7f) - vertical) * (1f - (float) Math.exp(-0.30f * dt));
		legWeight = weight * (1f - moving) * (player.isInSneakingPose() || player.hasVehicle() ? 0f : 1f);

		blend = Math.min(1f, blend + dt / Math.max(0.1f, blendTicks));
		if (move != YoyoCombat.NONE) {
			clock += dt * speed;
			CardMotion motion = MOTIONS[move];
			if (move == YoyoCombat.RELAY ? clock > relay.size() * YoyoConfig.RELAY_LEG + 12f : move != YoyoCombat.SLEEP && clock >= motion.ticks) {
				move = YoyoCombat.NONE;
				still = 0f;
			} else if (move == YoyoCombat.SLEEP && clock > YoyoConfig.SLEEP_MAX_TICKS + 40) {
				move = YoyoCombat.NONE;
			}
		}
		still = move == YoyoCombat.NONE && moving < 0.05f && main ? still + dt : move == YoyoCombat.NONE ? Math.min(still, 30f) : 0f;
		spinning(player, now, dt, main, self);
		compose(player, now, dt);
		if (out()) {
			trail.addFirst(new Object[] {position(player, MinecraftClient.getInstance().getTickDelta()), now});
		}
		while (!trail.isEmpty() && (now - (float) trail.peekLast()[1] > 5f || trail.size() > 160)) {
			trail.removeLast();
		}
	}

	/** 손 안에서는 검지가 가끔 림을 튕겨 돌리고, 나가면 회전수만큼 빠르게 돈다. */
	private void spinning(AbstractClientPlayerEntity player, float now, float dt, boolean main, boolean self) {
		if (out()) {
			float want = 0.9f + 2.2f * Math.max(shownRpm, 0.35f);
			spin += (want - spin) * (1f - (float) Math.exp(-0.5f * dt));
		} else {
			spin *= (float) Math.exp(-0.035f * dt);
			if (main && move == YoyoCombat.NONE && now - flickAt > 46f - 14f * sprint && pull() < 0f) {
				flickAt = now;
			}
			float f = now - flickAt;
			if (f > 2.2f && f - dt <= 2.2f && main) {
				spin = 0.95f;
				if (self) {
					player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), ModSounds.YOYO_FLICK, SoundCategory.PLAYERS, 0.16f, 0.95f + 0.1f * player.getRandom().nextFloat(), false);
				}
			}
		}
		scene.look.finish = finish;
		scene.look.bearing = bearing;
		scene.look.angle = (scene.look.angle + spin * dt) % ((float) Math.PI * 20f);
		scene.look.rpm = Math.min(1f, spin / 2.4f);
		scene.time = now;
		float f = (now - flickAt) / 5f;
		scene.flick = move == YoyoCombat.NONE && f >= 0f && f <= 1f ? f : 0f;
	}

	/** 그래비티 풀(혼자 떨어뜨렸다 받기)의 진행 0~1. 하고 있지 않으면 -1. */
	private float pull() {
		float t = (still - 130f) % 210f;
		return still > 130f && t < 40f ? t / 40f : -1f;
	}

	private void compose(AbstractClientPlayerEntity player, float now, float dt) {
		CardPose h = YoyoPose.hands(), b = YoyoPose.body();
		YoyoMotions.idle(h, b, now, moving, sprint, lead == 1 ? -strafe : strafe, vertical);
		float stance = b.get(CardPose.STANCE);
		boolean freeHand = player.getOffHandStack().isEmpty();
		propWeight = approach(propWeight, move == YoyoCombat.SLEEP && clock > 12f && freeHand && moving < 0.6f ? 1f : 0f, dt * 0.14f);
		if (move == YoyoCombat.SLEEP && clock >= YoyoMotions.THROW.ticks || move == YoyoCombat.RELAY) {
			YoyoPose.hold(h);
			YoyoPose.holdBody(b).torso(-0.04f, 0.03f, 0).set(CardPose.LEAN, 2).set(CardPose.STEP, 0.4f);
			YoyoMotions.holding(h, b, now, smooth(propWeight), 0.4f + shownRpm);
		} else if (move != YoyoCombat.NONE) {
			float p = clock / MOTIONS[move].ticks;
			h = MOTIONS[move].hands(p);
			b = MOTIONS[move].body(p);
			if (move == YoyoCombat.LOOP) {
				// 줄 끝의 원과 같은 각도로 손목이 작은 원을 그린다
				float t = MathHelper.clamp((clock - YoyoConfig.LOOP_WINDUP) / YoyoConfig.LOOP_TICKS, 0f, 1f), open = Math.min(1f, Math.min(t / 0.2f, (1 - t) / 0.2f)), a = (float) Math.toRadians(70 - 360 * YoyoConfig.LOOP_TURNS * t);
				h.add(CardPose.RX, 0.055f * open * MathHelper.sin(a)).add(CardPose.RZ, -0.055f * open * MathHelper.cos(a)).add(CardPose.RROLL, 22f * open * MathHelper.sin(a)).add(CardPose.RPITCH, -12f * open * MathHelper.cos(a));
				b.add(CardPose.RX, 3f * open * MathHelper.sin(a)).add(CardPose.RZ, -3f * open * MathHelper.cos(a)).add(CardPose.TORSO_ROLL, 0.05f * open * MathHelper.sin(a));
			}
			if (!freeHand && move != YoyoCombat.STAR) {
				h.set(CardPose.LEFT_OUT, 1);
				b.set(CardPose.LEFT_OUT, 1);
			}
		} else if (pull() >= 0f) {
			YoyoMotions.gravityPull(h, b, pull());
		}
		b.set(CardPose.STANCE, stance);
		if (lead == 1) {
			h = YoyoPose.mirror(h);
			b = YoyoPose.mirror(b);
		}
		if (blend < 1f) {
			float w = smooth(blend);
			// 손에 쥔 요요와 별은 섞지 않는다: 떠나는 순간이 흐려지면 날아가는 요요와 겹쳐 보인다
			float held = h.get(YoyoPose.HELD), star = h.get(YoyoPose.STAR);
			h = fromHands.copy().mix(h, w).set(YoyoPose.HELD, held).set(YoyoPose.STAR, star);
			held = b.get(YoyoPose.HELD);
			star = b.get(YoyoPose.STAR);
			b = fromBody.copy().mix(b, w).set(YoyoPose.HELD, held).set(YoyoPose.STAR, star);
		}
		if (equip < 1f) {
			float drop = 1f - smooth(equip);
			h.add(CardPose.LY, -0.4f * drop).add(CardPose.RY, -0.4f * drop);
		}
		// 요요가 나가 있으면 손에는 없다 (별을 만드는 동안의 작은 요요는 STAR 채널이 그린다)
		float in = out() ? 0f : Math.max(h.get(YoyoPose.HELD), move == YoyoCombat.NONE ? 1f : 0f);
		hands = h.set(YoyoPose.HELD, in > 0.5f ? 1f : 0f);
		body = b.set(YoyoPose.HELD, in > 0.5f ? 1f : 0f);
		solver.solve(body, lead, player.isInSneakingPose() ? 1f : 0f, (float) Math.toRadians(player.getPitch(MinecraftClient.getInstance().getTickDelta())));
	}

	/** 왼손에 들었을 때: 바깥으로 비켜 서서 쥐고만 있는다. */
	public CardPose offHand() {
		CardPose p = YoyoPose.hands();
		YoyoMotions.idle(p, YoyoPose.body(), ClientCube.now(), moving, sprint, lead == 1 ? strafe : -strafe, vertical);
		p.add(CardPose.RX, 0.12f).add(CardPose.RY, -0.05f);
		return lead == 1 ? p : YoyoPose.mirror(p);
	}

	private static float approach(float from, float to, float step) {
		return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3f - 2f * t);
	}
}
