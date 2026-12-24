package com.magdrive_twist.momentum;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.registry.ModSounds;
import com.trick_casino.gear.GearEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 여섯 무기가 함께 쓰는 모멘텀(0~100)과 무기 스왑 버퍼. 피해가 최대 20% 오르고, 100이면 트릭 칩의 올인을 쓸 수 있다. */
public final class MomentumCore {
	/** S2C. 모멘텀은 본인에게만, 크로스오버는 주변 모두에게. */
	public static final Identifier SYNC = MagDriveTwistMod.id("momentum"), CROSS = MagDriveTwistMod.id("crossover");
	public static final int SWAP_BUFFER = 15;
	/** 엣지 반발 펄스 뒤 이 안에 칩을 던지면 CUBE → CHIP. 무기를 바꿀 시간을 준다. */
	public static final int PULSE_WINDOW = 30;
	private static final float MAX_POWER = 0.20f, HIT_GAIN = 1.1f, HIT_GAIN_PER_TICK = 3.3f, CROSS_GAIN = 14f;
	private static final int DECAY_DELAY = 80;
	private static final float DECAY = 0.4f;
	private static final Map<UUID, State> STATES = new HashMap<>();

	private MomentumCore() {
	}

	private static final class State {
		float momentum;
		/** 마지막으로 공격한 무기와 그 무기의 다음 콤보 단계. */
		Weapon lastWeapon = Weapon.NONE;
		int nextStep;
		Weapon held = Weapon.NONE;
		int swapBufferTicks, pulseTicks, twinTicks, idle;
		float hitGain;
		Vec3d at, velocity = Vec3d.ZERO;
		final int[] crossCooldown = new int[Crossover.values().length];
		int sent = -1;
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(MomentumCore::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STATES.clear();
			AnchorField.clear();
		});
	}

	private static State state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), id -> new State());
	}

	public static float momentum(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		return s == null ? 0f : s.momentum;
	}

	/** 모든 무기의 피해 배율. */
	public static float power(ServerPlayerEntity player) {
		return 1f + MAX_POWER * momentum(player) / 100f;
	}

	public static void gain(ServerPlayerEntity player, float amount) {
		State s = state(player);
		s.momentum = Math.max(0f, Math.min(100f, s.momentum + GearEffects.gain(player, amount)));
		s.idle = 0;
	}

	public static void spend(ServerPlayerEntity player) {
		state(player).momentum = Math.min(state(player).momentum, com.trick_casino.gear.TarotEffects.kept(player));
	}

	/** 적을 맞힐 때마다 조금씩. 한꺼번에 여럿을 맞혀도 한 틱에 오르는 양은 정해져 있다. */
	public static void hit(ServerPlayerEntity player) {
		State s = state(player);
		float gain = Math.min(HIT_GAIN, HIT_GAIN_PER_TICK - s.hitGain);
		if (gain > 0) {
			s.hitGain += gain;
			gain(player, gain);
		}
	}

	/** 공격을 시작할 때마다 부른다. nextStep = 이 무기의 다음 콤보 단계. */
	public static void attacked(ServerPlayerEntity player, Weapon weapon, int nextStep) {
		State s = state(player);
		s.lastWeapon = weapon;
		s.nextStep = nextStep;
	}

	/** 방금 다른 무기에서 넘어왔으면 이어받을 콤보 단계, 아니면 -1. */
	public static int carriedStep(ServerPlayerEntity player, Weapon weapon) {
		State s = state(player);
		return s.swapBufferTicks > 0 && s.lastWeapon != Weapon.NONE && s.lastWeapon != weapon ? s.nextStep : -1;
	}

	/** 스왑 버퍼를 다시 채운다. 이어서 또 다른 무기로 넘어갈 시간을 번다. */
	public static void refreshSwap(ServerPlayerEntity player) {
		state(player).swapBufferTicks = SWAP_BUFFER + GearEffects.link(player);
	}

	/** 마지막으로 공격한 무기. */
	public static Weapon lastWeapon(ServerPlayerEntity player) {
		return state(player).lastWeapon;
	}

	/** 트윈 스핀: 스왑 버퍼를 늘리고, 펜과 발리송이 함께 물려받는 공격 속도를 켠다. */
	public static void startTwin(ServerPlayerEntity player, int ticks, int buffer) {
		State s = state(player);
		s.twinTicks = ticks;
		s.swapBufferTicks = Math.max(s.swapBufferTicks, buffer);
	}

	public static boolean twin(ServerPlayerEntity player) {
		State s = STATES.get(player.getUuid());
		return s != null && s.twinTicks > 0;
	}

	public static void pulsed(ServerPlayerEntity player) {
		state(player).pulseTicks = PULSE_WINDOW;
	}

	public static boolean inPulse(ServerPlayerEntity player) {
		return state(player).pulseTicks > 0;
	}

	/** 지난 틱의 실제 이동. 서버의 플레이어는 getVelocity 가 맞지 않아서 자리 차이로 잰다. */
	public static Vec3d motion(ServerPlayerEntity player) {
		return state(player).velocity;
	}

	/** 연계 성공. 잇달아 불려도 표시와 보너스는 반 초에 한 번이다. */
	public static void crossover(ServerPlayerEntity player, Crossover kind, Vec3d at) {
		State s = state(player);
		if (s.crossCooldown[kind.ordinal()] > 0) {
			return;
		}
		s.crossCooldown[kind.ordinal()] = 10;
		gain(player, CROSS_GAIN);
		GearEffects.crossed(player, at);
		com.trick_casino.ring.RingEntity.crossed(player);
		com.trick_casino.trick.Tricks.done(player, kind.name().toLowerCase(java.util.Locale.ROOT));
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(kind.ordinal());
		buf.writeVarInt(player.getId());
		buf.writeDouble(at.x);
		buf.writeDouble(at.y);
		buf.writeDouble(at.z);
		for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
			if (other != player) {
				ServerPlayNetworking.send(other, CROSS, PacketByteBufs.copy(buf));
			}
		}
		if (player.networkHandler != null) {
			ServerPlayNetworking.send(player, CROSS, buf);
		}
		SoundGate.play(player.getServerWorld(), at, ModSounds.CROSSOVER, SoundCategory.PLAYERS, 0.9f, 0.94f + 0.03f * kind.ordinal());
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			Weapon held = Weapon.of(player.getMainHandStack());
			if (held == Weapon.NONE && !STATES.containsKey(player.getUuid())) {
				continue;
			}
			State s = state(player);
			Vec3d moved = s.at == null ? Vec3d.ZERO : player.getPos().subtract(s.at);
			s.velocity = moved.lengthSquared() > 4 ? Vec3d.ZERO : moved;
			s.at = player.getPos();
			s.hitGain = 0f;
			s.swapBufferTicks = Math.max(0, s.swapBufferTicks - 1);
			s.pulseTicks = Math.max(0, s.pulseTicks - 1);
			s.twinTicks = Math.max(0, s.twinTicks - 1);
			for (int i = 0; i < s.crossCooldown.length; i++) {
				s.crossCooldown[i] = Math.max(0, s.crossCooldown[i] - 1);
			}
			if (held != s.held) {
				if (held != Weapon.NONE && s.held != Weapon.NONE) {
					s.swapBufferTicks = Math.max(s.swapBufferTicks, SWAP_BUFFER + GearEffects.link(player));
				}
				s.held = held;
			}
			if (!player.isAlive()) {
				s.momentum = 0f;
			}
			if (++s.idle > DECAY_DELAY) {
				s.momentum = Math.max(0f, s.momentum - DECAY * GearEffects.decay(player));
			}
			int value = Math.round(s.momentum);
			if (value != s.sent && player.networkHandler != null) {
				s.sent = value;
				PacketByteBuf buf = PacketByteBufs.create();
				buf.writeByte(value);
				ServerPlayNetworking.send(player, SYNC, buf);
			}
		}
		AnchorField.tickAll();
		SoundGate.tick();
	}
}
