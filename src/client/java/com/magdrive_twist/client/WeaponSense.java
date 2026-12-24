package com.magdrive_twist.client;

import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.momentum.Weapon;
import com.magdrive_twist.registry.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 화면 글씨와 게이지 대신 쓰는 감각. 다섯 무기가 함께 쓴다.
 * 모멘텀과 충전은 무기가 머금은 빛으로, 가득 찬 순간은 숨 쉬듯 뛰는 빛과 소리 한 번으로, 아직 못 쓰는 것은 손이 움찔하는 것으로 느낀다.
 */
public final class WeaponSense {
	private static final float SHAKE_TICKS = 7f;
	private static float deniedAt = -1000f;
	private static Weapon held = Weapon.NONE;
	private static boolean full;

	private WeaponSense() {
	}

	/** 이 플레이어가 든 무기의 빛 0~1. 남의 모멘텀은 모르므로 아이템에 적힌 충전만 비친다. */
	public static float glow(PlayerEntity player) {
		float charge = charge(player);
		float calm = 0.55f * (float) Math.pow(charge, 1.6);
		return charge >= 1f ? 0.62f + 0.38f * MathHelper.sin(ClientCube.now() * 0.30f) * 0.9f : calm;
	}

	/** 궁극기까지 얼마나 찼는가 0~1. */
	public static float charge(PlayerEntity player) {
		ItemStack stack = player.getMainHandStack();
		return switch (Weapon.of(stack)) {
			case NONE -> 0f;
			case CUBE -> stack.hasNbt() ? MathHelper.clamp(stack.getNbt().getInt("cfopCharge") / 100f, 0f, 1f) : 0f;
			case CARD -> stack.hasNbt() ? MathHelper.clamp(stack.getNbt().getInt("flourishCharge") / 100f, 0f, 1f) : 0f;
			default -> player == MinecraftClient.getInstance().player ? ClientMomentum.shown() / 100f : 0f;
		};
	}

	/** 아직 쓸 수 없다: 둔탁한 헛소리와 함께 손이 움찔한다. */
	public static void denied(ClientPlayerEntity player) {
		if (ClientCube.now() - deniedAt > SHAKE_TICKS || ClientCube.now() < deniedAt) {
			deniedAt = ClientCube.now();
			player.playSound(com.trick_chip.registry.ModSounds.CHIP_LAND, 0.45f, 0.72f);
		}
	}

	/** 1인칭 손을 그리기 직전에 부른다. */
	public static void shake(MatrixStack matrices) {
		float t = (ClientCube.now() - deniedAt) / SHAKE_TICKS;
		if (t >= 0f && t < 1f) {
			float a = MathHelper.sin(t * 6f * (float) Math.PI) * (1f - t);
			matrices.translate(0.012f * a, 0f, 0f);
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(1.6f * a));
		}
	}

	/**
	 * 무기 뒤로 번지는 후광. 충전이 게이지 대신 여기 쌓인다: 절반이면 은은하고, 가득 차면 맥박치며 고리가 퍼져 나간다.
	 * 1인칭 손보다 먼저 그려서 언제나 손과 무기 뒤에 놓인다.
	 *
	 * @param x y z 화면 좌표계에서 무기의 가운데 (블록)
	 */
	public static void halo(PlayerEntity player, Matrix4f view, VertexConsumerProvider consumers, float x, float y, float z, float radius, int color) {
		float charge = charge(player), now = ClientCube.now();
		if (charge < 0.12f) {
			return;
		}
		boolean ready = charge >= 1f;
		float beat = 0.5f + 0.5f * MathHelper.sin(now * 0.30f), alpha = ready ? 0.62f + 0.30f * beat : 0.42f * charge * charge, r = radius * (ready ? 1.06f + 0.07f * beat : 0.72f + 0.28f * charge);
		Vector3f c = new Vector3f(x, y, z).mul(1.08f), away = new Vector3f(c).normalize(), u = new Vector3f(away).cross(0, 1, 0).normalize(), v = new Vector3f(u).cross(away);
		for (boolean under : new boolean[] {true, false}) {
			Glow g = new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under);
			g.rich = true;
			g.ring(c, u, v, 0f, r * 0.55f, color, 0.55f * alpha, 0.42f * alpha, 40);
			g.ring(c, u, v, r * 0.55f, r * 1.25f, color, 0.42f * alpha, 0f, 40);
			// 차오른 만큼만 이어지는 가는 테두리
			int steps = 48, lit = Math.round(steps * charge);
			for (int i = 0; i < lit; i++) {
				double t0 = -Math.PI / 2 + Math.PI * 2 * i / steps, t1 = -Math.PI / 2 + Math.PI * 2 * (i + 1) / steps;
				g.ribbon(Glow.polar(c, u, v, t0, r), Glow.polar(c, u, v, t1, r), 0.0030f * (ready ? 1.6f : 1f), 0xFFFFFF, 1.1f * alpha, 1.1f * alpha);
			}
			if (ready) {
				float t = now * 0.045f % 1f;
				g.ring(c, u, v, r * (1f + 0.7f * t), r * (1.05f + 0.7f * t), color, 0f, 0.8f * (1f - t), 48);
				for (int i = 0; i < 6; i++) {
					double turn = now * 0.05 + i * Math.PI / 3;
					g.ribbon(Glow.polar(c, u, v, turn, r * 0.98f), Glow.polar(c, u, v, turn, r * (1.18f + 0.12f * beat)), 0.004f, 0xFFFFFF, 0.9f * alpha, 0f);
				}
			}
		}
	}

	/** 막 가득 찬 순간 무기마다 다른 소리를 한 번 낸다. 카드와 큐브는 서버가 이미 소리를 낸다. */
	static void tick(ClientPlayerEntity player) {
		Weapon now = Weapon.of(player.getMainHandStack());
		boolean ready = charge(player) >= 0.995f;
		if (ready && !full && now == held) {
			SoundEvent sound = switch (now) {
				case CHIP -> com.trick_chip.registry.ModSounds.CHIP_PING;
				case YOYO -> com.trick_yoyo.registry.ModSounds.YOYO_STRING;
				case BALISONG -> com.flipping_balisong.registry.ModSounds.BALISONG_OPEN_SNAP;
				default -> null;
			};
			if (sound != null) {
				player.playSound(sound, 0.8f, 1.12f);
				player.playSound(ModSounds.CROSSOVER, 0.35f, 1.25f);
			}
		}
		full = ready;
		held = now;
	}

	static void clear() {
		held = Weapon.NONE;
		full = false;
		deniedAt = -1000f;
	}

	/** 요요 림의 빛: 회전수와 모멘텀 가운데 큰 쪽. */
	public static float rim(PlayerEntity player, float rpm) {
		return Math.max(0.55f * rpm, glow(player));
	}
}
