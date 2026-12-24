package com.trick_casino.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.registry.ModSounds;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.flipping_balisong.item.BalisongData;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.client.render.FinishDrawer;
import com.trick_casino.finish.FinishPlan;
import com.trick_casino.finish.Finisher;
import com.trick_casino.network.CasinoPackets;
import com.trick_chip.client.fx.ChipFx;
import com.trick_chip.item.ChipData;
import com.trick_pen.client.render.PenDrawer;
import com.trick_pen.item.PenData;
import com.trick_yoyo.item.YoyoData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 피니시의 화면 쪽: 키, 시점, 소리, 빛. 무릎 꿇은 보스의 가슴에는 붙잡을 수 있다는 빛이 뛴다. */
public final class FinisherFx {
	private static final Map<Integer, Run> RUNS = new HashMap<>();
	private static Perspective before;
	private static boolean held, claimed;

	/** 진행 중인 피니시 하나. */
	public static final class Run {
		public FinishPlan plan;
		LivingEntity target;
		PlayerEntity player;
		float born, yaw;
		Vec3d at;
		int skin, color, side, heard = -1;

		public float time() {
			return ClientCube.now() - born;
		}

		private Matrix4f place(Vec3d camera, Matrix4f view) {
			return new Matrix4f(view).translate(relative(at, camera)).rotateY((float) Math.toRadians(-yaw));
		}

		/** 피니시 좌표를 세계 좌표로. */
		private Vec3d world(Vector3f p) {
			Vector3f q = new Matrix4f().rotateY((float) Math.toRadians(-yaw)).transformPosition(new Vector3f(p));
			return at.add(q.x, q.y, q.z);
		}
	}

	private FinisherFx() {
	}

	public static Run of(Entity player) {
		return RUNS.isEmpty() ? null : RUNS.get(player.getId());
	}

	public static void clear() {
		RUNS.clear();
		before = null;
		held = claimed = false;
	}

	private static int skin(FinishPlan plan, ItemStack stack) {
		return switch (plan) {
			case CARD -> com.cardistry_deck.item.DeckData.read(stack).backDesign;
			case CHIP -> ChipData.skin(stack);
			case YOYO -> YoyoData.read(stack).finish;
			case BALISONG -> BalisongData.read(stack).finish;
			case PEN -> PenData.read(stack).modWeight;
			default -> 0;
		};
	}

	private static int color(FinishPlan plan, int skin) {
		return switch (plan) {
			case CUBE -> 0x4AA8FF;
			case CARD, CHIP -> CardFx.color(skin);
			case YOYO -> 0xFFC94A;
			case BALISONG -> BalisongDrawer.EDGE[Math.max(0, Math.min(3, skin))];
			case PEN -> PenDrawer.INK[Math.max(0, Math.min(2, skin))];
		};
	}

	public static void start(int playerId, int targetId, int plan) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || !(client.world.getEntityById(playerId) instanceof PlayerEntity player) || !(client.world.getEntityById(targetId) instanceof LivingEntity target)) {
			return;
		}
		Run run = new Run();
		run.plan = FinishPlan.values()[Math.floorMod(plan, 6)];
		run.player = player;
		run.target = target;
		run.born = ClientCube.now();
		run.at = target.getPos();
		run.yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - player.getZ(), target.getX() - player.getX())) - 90f;
		run.skin = skin(run.plan, player.getMainHandStack());
		run.color = color(run.plan, run.skin);
		RUNS.put(playerId, run);
		if (player == client.player && client.options.getPerspective().isFirstPerson()) {
			before = client.options.getPerspective();
			client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		}
	}

	/** 카메라 한 장. */
	public record Shot(Vec3d at, float yaw, float pitch) {
	}

	/** 옆에서 천천히 돌며 둘을 비춘다. 마지막 한 대에는 훅 다가갔다가 물러난다. 벽이 막으면 그 앞에서 멈춘다. */
	public static Shot camera(Entity focused, Vec3d from, float yaw, float pitch) {
		Run run = focused == null ? null : of(focused);
		if (run == null) {
			return null;
		}
		float t = run.time(), k = Math.min(1, t / run.plan.total), in = ease(t / 9f) * Math.min(1, Math.max(0, (run.plan.total - t) / 6f));
		Vec3d f = Vec3d.fromPolar(0, run.yaw), mid = run.at.subtract(f.multiply(1.25)).add(0, 1.35, 0);
		float push = Math.max(0, 1 - Math.abs(t - run.plan.last + 1) / 5f), far = (run.plan == FinishPlan.CUBE ? 6.2f : 5.3f) + 0.7f * k - 0.9f * push;
		Vec3d best = null;
		for (int side : run.side == 0 ? new int[] {1, -1} : new int[] {run.side}) {
			Vec3d dir = f.multiply(-1).rotateY((float) Math.toRadians(side * (run.plan == FinishPlan.PEN ? 30 + 14 * k : 46 + 42 * k))), to = mid.add(dir.multiply(far)).add(0, 0.75 + 0.5 * k, 0);
			var hit = focused.getWorld().raycast(new net.minecraft.world.RaycastContext(mid, to, net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, focused));
			Vec3d at = hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? to : hit.getPos().subtract(to.subtract(mid).normalize().multiply(0.35));
			if (best == null || at.distanceTo(mid) > best.distanceTo(mid) + 0.5) {
				best = at;
				if (run.side == 0 || best == at) {
					run.side = side;
				}
			}
		}
		Vec3d look = mid.subtract(best);
		float wantYaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90f, wantPitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
		return new Shot(from.lerp(best, in), yaw + net.minecraft.util.math.MathHelper.wrapDegrees(wantYaw - yaw) * in, pitch + (wantPitch - pitch) * in);
	}

	/** 궁극기 키를 피니시가 가져가는가. 한 번 가져가면 손을 뗄 때까지 무기의 궁극기가 나가지 않는다. */
	public static boolean claims() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		return claimed || player != null && (RUNS.containsKey(player.getId()) || Finisher.target(player) != null);
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			return;
		}
		boolean down = MagDriveTwistClient.rawPressed(client, MagDriveTwistClient.ultimateKey());
		if (down && !held && client.currentScreen == null && !RUNS.containsKey(player.getId()) && Finisher.target(player) != null) {
			claimed = true;
			ClientPlayNetworking.send(CasinoPackets.FINISH, PacketByteBufs.empty());
		}
		if (!down) {
			claimed = false;
		}
		held = down;
		for (Run run : new ArrayList<>(RUNS.values())) {
			advance(client, run);
			if (run.time() > run.plan.total || run.time() < -5 || run.player.isRemoved()) {
				RUNS.remove(run.player.getId());
				if (run.player == player && before != null) {
					client.options.setPerspective(before);
					before = null;
				}
			}
		}
		if (RUNS.containsKey(player.getId())) {
			// 연출이 끝날 때까지 제자리에 선다
			player.setVelocity(0, Math.min(0, player.getVelocity().y), 0);
			player.input.movementForward = player.input.movementSideways = 0;
			player.input.jumping = false;
		}
	}

	private static void play(Run run, SoundEvent sound, float volume, float pitch) {
		run.target.getWorld().playSound(run.at.x, run.at.y + 1, run.at.z, sound, SoundCategory.PLAYERS, volume, pitch, false);
	}

	/** 지난 틱에서 지금까지 지나간 박자마다 소리와 불꽃. */
	private static void advance(MinecraftClient client, Run run) {
		int now = (int) run.time();
		float h = run.target.getHeight();
		Vec3d center = run.at.add(0, h * .5, 0);
		double far = client.player.getPos().distanceTo(run.at);
		float near = (float) Math.max(0, 1 - far / 18);
		for (int t = run.heard + 1; t <= now; t++) {
			run.heard = t;
			if (t == 1) {
				play(run, switch (run.plan) {
					case CUBE -> com.trick_casino.registry.CasinoSounds.CUBE_RISE;
					case CARD -> ModSounds.CARD_SHUFFLE;
					case CHIP -> com.trick_chip.registry.ModSounds.CHIP_TOSS;
					case YOYO -> com.trick_yoyo.registry.ModSounds.YOYO_THROW;
					case BALISONG -> com.flipping_balisong.registry.ModSounds.BALISONG_OPEN_SNAP;
					case PEN -> com.trick_pen.registry.ModSounds.PEN_CATCH_SNAP;
				}, 1f, 1f);
			}
			for (int i = 0; i < run.plan.hits.length; i++) {
				if (run.plan.hits[i] != t) {
					continue;
				}
				float pitch = .92f + .05f * i;
				play(run, switch (run.plan) {
					case CUBE -> com.magdrive_twist.registry.ModSounds.TWIST_HEAVY;
					case CARD -> ModSounds.CARD_HIT;
					case CHIP -> com.trick_chip.registry.ModSounds.CHIP_HIT;
					case YOYO -> com.trick_yoyo.registry.ModSounds.YOYO_LOOPING;
					case BALISONG -> com.flipping_balisong.registry.ModSounds.BALISONG_SLASH;
					case PEN -> com.trick_pen.registry.ModSounds.PEN_WHIP;
				}, 1f, pitch);
				ChipFx.sparks(center, 8, .34f, run.color);
				ScreenShake.add(.22f * near);
				if (run.plan == FinishPlan.CHIP) {
					Vec3d ring = run.at.add(0, .2 + i * h * .235, 0);
					for (int k = 0; k < 6; k++) {
						ChipFx.sparks(ring.add(Math.cos(k * 1.05) * 1.1, 0, Math.sin(k * 1.05) * 1.1), 2, .2f, 0xFFD27A);
					}
				}
			}
			if (run.plan == FinishPlan.CARD && t == 40) {
				play(run, ModSounds.SYBIL_FLOURISH, .9f, 1.1f);
			}
			if (run.plan == FinishPlan.CUBE && t == 39) {
				play(run, com.magdrive_twist.registry.ModSounds.CFOP_SOLVE, 1.1f, 1f);
			}
			if (run.plan == FinishPlan.CHIP && t == 32) {
				play(run, com.trick_casino.registry.CasinoSounds.CHIP_FALL, 1.1f, 1f);
			}
			if (run.plan == FinishPlan.BALISONG && t == run.plan.last - 1) {
				play(run, com.flipping_balisong.registry.ModSounds.BALISONG_FLIP, 1.3f, .9f);
			}
			if (t == run.plan.last) {
				climax(run, center, h, near);
			}
		}
	}

	private static void climax(Run run, Vec3d center, float h, float near) {
		play(run, switch (run.plan) {
			case CUBE -> com.magdrive_twist.registry.ModSounds.CFOP_BURST;
			case CARD -> ModSounds.SYBIL_BURST;
			case CHIP -> com.trick_casino.registry.CasinoSounds.CHIP_CRASH;
			case YOYO -> com.trick_yoyo.registry.ModSounds.YOYO_BURST;
			case BALISONG -> com.flipping_balisong.registry.ModSounds.BALISONG_HIT;
			case PEN -> com.trick_pen.registry.ModSounds.PEN_HIT;
		}, 1.3f, 1f);
		ChipFx.flash(center, run.color, 2.6f);
		ChipFx.sparks(center, 60, .8f, run.color);
		ScreenShake.add(1.7f * near);
		switch (run.plan) {
			case CUBE -> {
				int[] stickers = {0xE02030, 0xFF8A1E, 0xFFD21E, 0x1FA14A, 0x1F62D8, 0xF4F4F4};
				for (int color : stickers) {
					ChipFx.sparks(center, 10, .9f, color);
				}
			}
			case CARD -> CardFx.puff(center, run.skin, 46);
			case CHIP -> CasinoFx.play(CasinoPackets.Fx.CHIPS, center, 40, 0);
			case PEN -> ink(run, center);
			default -> {
			}
		}
		Vec3d floor = run.at;
		int color = run.color;
		ChipFx.add(14f, (g, camera, age) -> {
			float t = age / 14f;
			CasinoFx.disc(g, relative(floor.add(0, .07, 0), camera), 0, 360, 0, 6.5f * ease(t), color, .6f * (1 - t) * (1 - t), 0f);
		});
	}

	/** 펜: 서명이 터지며 잉크가 사방으로 뻗는다. */
	private static void ink(Run run, Vec3d center) {
		int color = run.color;
		ChipFx.add(16f, (g, camera, age) -> {
			float t = age / 16f, fade = (1 - t) * (1 - t);
			Vector3f c = relative(center, camera);
			for (int i = 0; i < 22; i++) {
				float a = i * 2.39996f, y = 1 - 2 * (i + .5f) / 22, r = (float) Math.sqrt(1 - y * y), far = (1.6f + 1.9f * ((i * 7) % 5) / 5f) * ease(t * 1.6f);
				Vector3f d = new Vector3f((float) Math.cos(a) * r, y * .8f, (float) Math.sin(a) * r);
				g.ribbon(new Vector3f(c).fma(far * (.15f + .6f * t), d), new Vector3f(c).fma(far, d), .16f * (1 - t), color, 0f, fade);
			}
		});
	}

	public static void render(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (context.world() == null || client.player == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		LivingEntity open = RUNS.containsKey(client.player.getId()) ? null : Finisher.target(client.player);
		if (RUNS.isEmpty() && open == null) {
			return;
		}
		for (Run run : RUNS.values()) {
			int light = Math.max(WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(run.at.add(0, 1, 0))), 0xA00000 | 0xA0);
			FinishDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), run.place(camera, view), run.plan, run.time(), run.target.getHeight(), run.skin, true);
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), view, pass == 0);
			g.rich = true;
			for (Run run : RUNS.values()) {
				light(g, run, camera);
			}
			if (open != null) {
				invite(g, open, camera, context.tickDelta());
			}
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	/** 붙잡을 수 있다는 신호: 가슴에서 심장처럼 뛰는 붉은 빛. */
	private static void invite(Glow g, LivingEntity target, Vec3d camera, float delta) {
		float time = target.age + delta, beat = (float) Math.pow(Math.max(0, Math.sin(time * .42f)), 3);
		Vector3f c = relative(target.getLerpedPos(delta).add(0, target.getHeight() * .52, 0), camera);
		Vector3f[] axes = ChipFx.facing(c);
		c.fma(-.35f, new Vector3f(c).normalize());
		for (int i = 0; i < 3; i++) {
			float r = (.20f + .22f * i) * (1 + .35f * beat);
			g.ring(c, axes[0], axes[1], 0, r, i == 0 ? 0xFFF0E0 : 0xFF4A3A, (.75f - .2f * i) * (.35f + .65f * beat), 0f, 28);
		}
		for (int i = 0; i < 6; i++) {
			double a = i * Math.PI / 3 + time * .03;
			g.ribbon(Glow.polar(c, axes[0], axes[1], a, .15f), Glow.polar(c, axes[0], axes[1], a, .5f + .5f * beat), .05f, 0xFF8A5A, .7f * beat, 0f);
		}
	}

	private static void light(Glow g, Run run, Vec3d camera) {
		float t = run.time(), h = run.target.getHeight();
		FinishPlan plan = run.plan;
		switch (plan) {
			case CARD -> {
				if (t > plan.last + 4) {
					return;
				}
				for (int i = 0; i < 52; i++) {
					if (t < i * .15f + 1) {
						continue;
					}
					Vector3f a = relative(run.world(FinishDrawer.card(plan, t, h, i)), camera), b = relative(run.world(FinishDrawer.card(plan, t - 1.4f, h, i)), camera);
					g.ribbon(a, b, .10f, run.color, .55f, 0f);
				}
			}
			case YOYO -> {
				Vector3f last = null;
				for (int i = 0; i <= 14; i++) {
					Vector3f p = relative(run.world(FinishDrawer.yoyo(plan, Math.max(0, t - i * .28f), h)), camera);
					if (last != null) {
						g.ribbon(last, p, .24f * (1 - i / 15f), run.color, .8f * (1 - (i - 1) / 15f), .8f * (1 - i / 15f));
					}
					last = p;
				}
			}
			case BALISONG -> {
				// 벤 자리는 가늘게 남아 있다가, 칼을 접는 순간 모두 벌어진다
				float open = t < plan.last ? 0 : ease((t - plan.last) / 3f), fade = t < plan.last ? 1 : Math.max(0, 1 - (t - plan.last) / 11f);
				for (int i = 0; i < plan.hits.length; i++) {
					float age = t - plan.hits[i] + 2;
					if (age <= 0 || fade <= 0) {
						continue;
					}
					Vector3f[] cut = FinishDrawer.cut(plan, i, h);
					float reach = 3.4f, k = Math.min(1, age / 4f), width = age < 6 ? .22f * (1 - age / 7f) + .035f : .035f;
					Vector3f a = relative(run.world(new Vector3f(cut[0]).fma(-reach, cut[1])), camera), b = relative(run.world(new Vector3f(cut[0]).fma(-reach + 2 * reach * k, cut[1])), camera), mid = new Vector3f(a).add(b).mul(.5f);
					float w = width + .34f * open * fade;
					g.ribbon(a, mid, w, run.color, 0f, fade);
					g.ribbon(mid, b, w, run.color, fade, k < 1 ? fade : 0f);
					g.ribbon(a, mid, w * .3f, 0xFFFFFF, 0f, fade);
					g.ribbon(mid, b, w * .3f, 0xFFFFFF, fade, k < 1 ? fade : 0f);
				}
			}
			case PEN -> {
				float u = FinishDrawer.written(plan, t), fade = t < plan.last ? 1 : Math.max(0, 1 - (t - plan.last) / 3f), pulse = t > 40 ? .5f + .5f * (float) Math.sin((t - 40) * 1.2f) : 0;
				int n = Math.max(1, Math.round(u * 110));
				Vector3f last = null;
				for (int i = 0; i <= n && u > .005f; i++) {
					Vector3f p = relative(run.world(FinishDrawer.sign(u * i / n, h)), camera);
					if (last != null) {
						// 붓처럼 내려올 때 굵고 올라갈 때 가늘다
						float w = .05f + .055f * Math.max(0, Math.min(1, .5f + (last.y - p.y) * 7f)) + .03f * pulse, a = fade * Math.min(1, i / 4f);
						g.ribbon(last, p, w * 1.9f, run.color, .45f * a, .45f * a);
						g.ribbon(last, p, w, run.color, a, a);
						g.ribbon(last, p, w * .35f, 0xFFFFFF, .8f * a, .8f * a);
					}
					last = p;
				}
			}
			case CHIP -> {
				if (t > 33 && t < plan.last) {
					Vector3f c = relative(run.at.add(0, .08, 0), camera);
					float k = (t - 33) / (plan.last - 33);
					CasinoFx.disc(g, c, 0, 360, 0, 2.9f * k, 0xFFB52E, .5f * k, .15f);
				}
			}
			case CUBE -> {
				float k = Math.max(0, Math.min(1, (t - 38) / 9f));
				if (k > 0 && t < plan.last) {
					Vector3f c = relative(run.at.add(0, h * .5, 0), camera);
					Vector3f[] axes = ChipFx.facing(c);
					for (int i = 0; i < 12; i++) {
						double a = i * Math.PI / 6 + t * .05;
						float r = 4.2f * (1 - (t * .13f + i * .37f) % 1f);
						g.ribbon(Glow.polar(c, axes[0], axes[1], a, r), Glow.polar(c, axes[0], axes[1], a, r + .9f), .07f, i % 2 == 0 ? 0x4AA8FF : 0xFF5A6A, k, 0f);
					}
				}
			}
		}
	}

	static List<Run> running() {
		return new ArrayList<>(RUNS.values());
	}
}
