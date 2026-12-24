package com.magdrive_twist.client;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.client.anim.HandPose;
import com.magdrive_twist.client.anim.Motion;
import com.magdrive_twist.client.anim.Motions;
import com.magdrive_twist.client.anim.Pose;
import com.magdrive_twist.client.anim.PoseSolver;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.cube.CfopTimeline;
import com.magdrive_twist.cube.CubeMove;
import com.magdrive_twist.cube.SolveScript;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.magdrive_twist.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityPose;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

/**
 * 플레이어 한 사람이 든 큐브의 화면 상태. 자세, 층 회전, 손가락, 히트스톱이 모두 여기서 매 프레임 이어진다.
 * 3인칭(playerAnimator)과 1인칭이 같은 시계를 쓰므로 두 시점의 박자가 어긋나지 않는다.
 */
public final class ClientCube {
	private static final Map<Integer, ClientCube> ALL = new HashMap<>();

	private final int id;
	/** 마지막으로 받은 서버 값. */
	public CubeData data = new CubeData();
	public final PoseSolver solver = new PoseSolver();
	public final Fingers fingers = new Fingers();
	/** 자세가 바닐라 위에 덮이는 정도 0~1. */
	public float weight, legWeight;
	/** 왼팔만의 비율. 왼손으로 먹거나 막을 때는 바닐라 동작에 맡긴다. */
	public float leftWeight = 1f;

	private float last = -1f;
	/** 지금 보이는 풀이 진행 수. */
	private float shown = SolveScript.LENGTH;
	private boolean reverse;
	private Motion motion;
	/** 동작 안에서 흐른 틱과 재생 속도. 히트스톱 동안에는 멈춘다. */
	private float elapsed, speed = 1f, speedAfter = 1f;
	private int swing = -1;
	private float frozen;
	private float inspecting, moving, equip;
	private boolean wasHeld;
	private Pose pose = Pose.home(), fromPose = Pose.home();
	private HandPose hands = HandPose.home(), fromHands = HandPose.home();
	private float blend = 1f, blendTicks = 1f;
	/** 심심할 때 하는 손장난. */
	private float idleTime, fidgetStart = -100f;
	private int fidgetAxis = 1, fidgetLayer = 1, fidgetSign = -1, fidgetId;
	private int clickedMove = -1;

	private ClientCube(int id) {
		this.id = id;
	}

	public static ClientCube of(net.minecraft.entity.Entity entity) {
		return byId(entity.getId());
	}

	public static ClientCube byId(int id) {
		return ALL.computeIfAbsent(id, ClientCube::new);
	}

	public static void clear() {
		ALL.clear();
	}

	/** 우리만의 틱 수와, 이번 프레임에 고정된 시각. */
	private static int ticks;
	private static float frame;

	/**
	 * 지금 그리는 프레임의 시각 (틱).
	 * playerAnimator 는 틱 도중에도 우리를 부르는데, 그때 getTickDelta() 는 지난 프레임의 값이라 시각이 앞뒤로 튄다.
	 * 그래서 프레임을 그리기 시작할 때 한 번만 정하고 모두가 같은 값을 쓴다.
	 */
	public static float now() {
		return frame;
	}

	public static void beginFrame(float tickDelta) {
		frame = ticks + tickDelta;
	}

	public static void tickAll(MinecraftClient client) {
		// 한 시간마다 0 으로 돌아가 정밀도를 지킨다
		ticks = (ticks + 1) % 72000;
		if (client.world.getTime() % 100 == 0) {
			ALL.keySet().removeIf(id -> client.world.getEntityById(id) == null);
		}
	}

	// ---- 신호 ------------------------------------------------------------

	/** @param windup 서버가 정한 "입력 → 타격" 틱. 모션의 정점이 정확히 이때 온다 */
	public void swing(AbstractClientPlayerEntity player, int combo, float ticks, float windup) {
		Motion next = combo == 0 ? Motions.R_CUT : combo == 1 ? Motions.U_FLICK : Motions.DOUBLE_FLICK;
		start(next, next.ticks * next.impact / (windup + 0.4f), Math.min(1.3f, windup * 0.6f));
		// 끝 동작은 다음 공격과 살짝 겹친다 (영상의 턴 겹치기)
		speedAfter = next.ticks * (1f - next.impact) / Math.max(3f, ticks * 1.15f - windup);
		swing = combo;
		if (player != null) {
			// 몸이 시선 쪽을 바로 보게 해서 궤적과 자세가 맞는다
			player.bodyYaw = player.headYaw;
		}
	}

	public void solve() {
		start(Motions.CFOP, 1f, 1.5f);
		swing = -1;
		shown = 0f;
	}

	public void cancelSolve() {
		if (motion == Motions.CFOP) {
			motion = null;
			snapshot(4f);
		}
	}

	public void hitstop(float ticks) {
		// 궁극기는 서버 시간표와 맞물려 있어서 멈추지 않는다
		if (motion != Motions.CFOP) {
			frozen = Math.max(frozen, ticks);
		}
	}

	private void start(Motion next, float rate, float fade) {
		snapshot(fade);
		motion = next;
		speed = speedAfter = rate;
		elapsed = 0f;
		frozen = 0f;
		idleTime = 0f;
		fidgetStart = -100f;
	}

	private void snapshot(float fade) {
		fromPose = pose.copy();
		float spin = pose.get(Pose.SPIN) % 360f;
		fromPose.set(Pose.SPIN, spin > 180f ? spin - 360f : spin);
		fromHands = hands.copy();
		blend = 0f;
		blendTicks = fade;
	}

	// ---- 조회 ------------------------------------------------------------

	public boolean solving() {
		return motion == Motions.CFOP;
	}

	public boolean solvingNow() {
		return solving() && elapsed < CfopTimeline.TOTAL;
	}

	public float inspecting() {
		return inspecting;
	}

	public float progress() {
		return shown;
	}

	// ---- 프레임 ------------------------------------------------------------

	/** 프레임마다 한 번만 계산한다. 어느 렌더러가 먼저 불러도 된다. */
	public void update(AbstractClientPlayerEntity player) {
		float now = now();
		if (now == last) {
			return;
		}
		float dt = last < 0 || now < last || now - last > 20f ? 1f : now - last;
		last = now;
		boolean held = MagDriveCubeItem.isHeld(player) && !player.isSpectator();
		if (held) {
			CubeData fresh = CubeData.read(player.getMainHandStack());
			data = fresh;
		}
		if (held && !wasHeld) {
			equip = 0f;
			shown = SolveScript.progressForCharge(data.cfopCharge);
			motion = null;
			pose = Pose.home();
			hands = HandPose.home();
			blend = 1f;
		}
		wasHeld = held;
		equip = Math.min(1f, equip + dt / 6f);

		boolean stands = held && !player.isSleeping() && !player.isFallFlying() && !player.isSwimming() && player.getPose() != EntityPose.SWIMMING && player.getPose() != EntityPose.SPIN_ATTACK && player.isAlive();
		weight = approach(weight, stands ? 1f : 0f, dt * 0.28f);
		double dx = player.getX() - player.prevX, dz = player.getZ() - player.prevZ;
		moving = approach(moving, dx * dx + dz * dz > 9.0e-4 || !player.isOnGround() ? 1f : 0f, dt * 0.2f);
		legWeight = weight * (1f - moving) * (player.isInSneakingPose() || player.hasVehicle() ? 0f : 1f);
		boolean leftBusy = !player.getOffHandStack().isEmpty() && motion == null || player.isUsingItem() && player.getActiveHand() == Hand.OFF_HAND;
		leftWeight = approach(leftWeight, leftBusy ? 0f : 1f, dt * 0.25f);
		boolean inspect = held && (player.isUsingItem() && player.getActiveItem().getItem() instanceof MagDriveCubeItem || MagDriveTwistClient.isTuning(player));
		inspecting = approach(inspecting, inspect && motion == null ? 1f : 0f, dt * 0.16f);

		float flow = dt;
		if (frozen > 0f) {
			float used = Math.min(frozen, dt);
			frozen -= used;
			flow = (dt - used) + used * 0.06f;
		}
		blend = Math.min(1f, blend + flow / Math.max(0.1f, blendTicks));
		if (motion != null) {
			float peak = motion.ticks * motion.impact, step = flow * (elapsed < peak ? speed : speedAfter);
			if (elapsed < peak && elapsed + step > peak) {
				// 정점을 넘는 프레임은 남은 시간만 느린 속도로
				step = peak - elapsed + (step - (peak - elapsed)) * speedAfter / speed;
			}
			elapsed += step;
			if (elapsed >= motion.ticks) {
				motion = null;
				swing = -1;
				pose.set(Pose.SPIN, 0f).set(Pose.CUBE_YAW, pose.get(Pose.CUBE_YAW) % 360f);
			}
		}
		turnLayers(player, flow, held);

		// 자세
		Pose next = Pose.home();
		HandPose nextHands = player.getOffHandStack().isEmpty() || solving() ? HandPose.home() : HandPose.oneHanded();
		Motions.idle(next, now, moving);
		nextHands.v[HandPose.Y] += Math.sin(now * 0.09f) * 0.004f;
		nextHands.v[HandPose.ROLL] += (float) Math.sin(now * 0.053f) * 1.2f;
		if (!player.getOffHandStack().isEmpty() && !solving()) {
			next.set(Pose.LEFT_GRIP, 0f).set(Pose.CUBE_RIGHT, 3.5f);
		}
		float ease = smooth(inspecting);
		if (ease > 0f) {
			Motions.inspect(next, now, ease);
			Motions.inspect(nextHands, now, ease);
		}
		if (motion != null) {
			float p = elapsed / motion.ticks;
			boolean oneHanded = nextHands.v[HandPose.LEFT_OUT] > 0.5f;
			motion.applyBody(next, p);
			motion.applyHands(nextHands, p);
			if (oneHanded) {
				nextHands.v[HandPose.LEFT_OUT] = 1f;
				next.set(Pose.LEFT_GRIP, 0f);
			}
		}
		// 도는 층의 반대쪽으로 큐브 전체가 살짝 딸려 간다
		CubeLook look = look(false).resolve();
		if (!look.freeSpin && look.frac > 0f && look.frac < 1f) {
			float drag = (float) Math.sin(look.frac * Math.PI) * -look.sign * 3.2f;
			int channel = look.axis == 0 ? HandPose.PITCH : look.axis == 1 ? HandPose.YAW : HandPose.ROLL;
			nextHands.v[channel] += drag;
			next.add(look.axis == 0 ? Pose.CUBE_PITCH : look.axis == 1 ? Pose.CUBE_YAW : Pose.CUBE_ROLL, drag * 1.6f);
			next.add(Pose.TORSO_YAW, look.axis == 1 ? drag * 0.006f : 0f);
		}
		if (blend < 1f) {
			float w = smooth(blend);
			next = fromPose.copy().mix(next, w);
			nextHands = fromHands.copy().mix(nextHands, w);
		}
		if (held && !solving()) {
			// 찰수록 조각 틈이 벌어지며 코어의 빛이 새어 나온다
			float sense = WeaponSense.glow(player), gap = 0.075f * sense;
			next.set(Pose.GLOW, Math.max(next.get(Pose.GLOW), sense)).set(Pose.EXPLODE, Math.max(next.get(Pose.EXPLODE), gap));
			nextHands.v[HandPose.GLOW] = Math.max(nextHands.v[HandPose.GLOW], sense);
			nextHands.v[HandPose.EXPLODE] = Math.max(nextHands.v[HandPose.EXPLODE], gap);
		}
		if (equip < 1f) {
			float drop = 1f - smooth(equip);
			nextHands.v[HandPose.Y] -= drop * 0.55f;
			nextHands.v[HandPose.PITCH] += drop * 40f;
		}
		pose = next;
		hands = nextHands;
		solver.solve(pose, player.isInSneakingPose() ? 1f : 0f, (float) Math.toRadians(player.getPitch(MinecraftClient.getInstance().getTickDelta())));
		fingers.update(look, flow);
	}

	/** 층 회전: 궁극기는 시간표대로, 평소에는 충전량이 가리키는 상태로 한 수씩 따라간다. */
	private void turnLayers(AbstractClientPlayerEntity player, float dt, boolean held) {
		float before = shown;
		if (solving()) {
			reverse = false;
			shown = CfopTimeline.solveProgress(elapsed);
		} else {
			float target = SolveScript.progressForCharge(data.cfopStage > 0 ? 100 : data.cfopCharge);
			// 타격 전까지는 기다렸다가 되돌아오는 동작에서 "트르륵 딱" 돌린다
			boolean wait = motion != null && elapsed < motion.ticks * motion.impact;
			if (!wait && Math.abs(target - shown) > 1.0e-4f) {
				float rate = 0.55f + Math.abs(target - shown) * 0.12f;
				reverse = target < shown;
				shown = approach(shown, target, rate * dt);
			}
		}
		boolean still = Math.abs(shown - Math.round(shown)) < 1.0e-4f;
		if (!still || motion != null || inspecting > 0.05f || !held) {
			idleTime = 0f;
			fidgetStart = -100f;
		} else {
			idleTime += dt;
		}
		// 3~5초마다 한 번씩 돌렸다 되돌린다
		if (idleTime > 60f + (id * 31 + fidgetId * 17) % 45 && fidgetStart < 0f) {
			fidgetId++;
			fidgetStart = 0f;
			idleTime = 0f;
			int pick = Math.floorMod(id + fidgetId * 7, 5);
			fidgetAxis = pick == 0 || pick == 3 ? 0 : 1;
			fidgetLayer = pick == 3 || pick == 4 ? -1 : 1;
			fidgetSign = pick % 2 == 0 ? -1 : 1;
		}
		if (fidgetStart >= 0f) {
			fidgetStart += dt;
			if (fidgetStart > 7.4f) {
				fidgetStart = -100f;
				click(player, fidgetAxis, fidgetLayer, 0.30f, 1f);
			}
		}
		int move = (int) Math.floor(shown + 0.5f);
		if (move != clickedMove) {
			if (clickedMove >= 0 && Math.abs(before - shown) < 6f) {
				CubeMove turned = SolveScript.MOVES.get(MathHelper.clamp(Math.min(move, clickedMove), 0, SolveScript.LENGTH - 1));
				// 텐션을 조일수록 낮고 묵직하게, 궁극기에서는 뒤로 갈수록 조금씩 빨라지는 느낌으로
				float pitch = 1.10f - 0.018f * data.tensionGear + (solving() ? 0.16f * shown / SolveScript.LENGTH : 0f);
				click(player, turned.axis(), turned.layer(), solving() ? 0.75f : 0.5f, pitch);
				if (turned.isHalfTurn()) {
					// 두 번 돌리는 수는 이어 튕기는 두 번째 손가락 소리가 붙는다
					click(player, turned.axis(), turned.layer(), solving() ? 0.4f : 0.3f, pitch * 1.09f);
				}
			}
			clickedMove = move;
		}
	}

	private void click(AbstractClientPlayerEntity player, int axis, int layer, float volume, float pitch) {
		player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), ModSounds.turn(axis, layer, silk()), SoundCategory.PLAYERS, volume, pitch + player.getRandom().nextFloat() * 0.08f, false);
	}

	/** 지금 큐브의 모습. */
	public CubeLook look(boolean highDetail) {
		CubeLook look = new CubeLook().progress(shown);
		look.highDetail = highDetail;
		look.reverse = reverse;
		look.explode = pose.get(Pose.EXPLODE);
		look.glow = pose.get(Pose.GLOW);
		if (swing >= 0 && motion != null) {
			// 휘두르는 동안 한 층이 한 바퀴(3타는 두 바퀴) 돌아 칼날이 된다. 360도의 배수라 큐브 상태는 그대로다
			float p = elapsed / motion.ticks, t = MathHelper.clamp((p - 0.12f) / (motion.impact + 0.14f), 0f, 1f);
			look.spinAxis = swing == 1 ? 1 : swing == 0 ? 0 : 2;
			look.spinLayer = 1;
			look.spinDegrees = -(swing == 2 ? 720f : 360f) * smooth(t);
			look.freeSpin = true;
		} else if (fidgetStart >= 0f) {
			boolean back = fidgetStart > 4.2f;
			float t = MathHelper.clamp((fidgetStart - (back ? 4.2f : 0f)) / 3f, 0f, 1f), full = 90f * fidgetSign;
			look.spinAxis = fidgetAxis;
			look.spinLayer = fidgetLayer;
			look.spinDegrees = back ? full * (1f - CubeDrawer.snap(t)) : full * CubeDrawer.snap(t);
			look.spinStart = back ? full : 0f;
			look.spinFrac = t;
			look.spinSign = back ? -fidgetSign : fidgetSign;
			look.spinId = fidgetId * 2 + (back ? 1 : 0);
		}
		return look;
	}

	public Pose pose() {
		return pose;
	}

	public HandPose hands() {
		return hands;
	}

	public boolean silk() {
		return data.lubeMode == TwistConfig.LUBE_SILK;
	}

	private static float approach(float from, float to, float step) {
		return from < to ? Math.min(to, from + step) : Math.max(to, from - step);
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3f - 2f * t);
	}
}
