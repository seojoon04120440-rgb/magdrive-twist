package com.trick_casino.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_casino.client.render.ShowDrawer;
import com.trick_casino.finish.FinishPlan;
import com.trick_casino.kit.ShowPlan;
import com.trick_chip.client.fx.ChipFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 자랑 모션의 화면 쪽: 시점, 소리, 무기가 남기는 빛. */
public final class ShowFx {
	private static final Map<Integer, Run> RUNS = new HashMap<>();
	private static Perspective before;

	public static final class Run {
		public ShowPlan plan;
		PlayerEntity player;
		float born;
		int skin, color, heard = -1;

		public float time() {
			return ClientCube.now() - born;
		}

		private float yaw(float delta) {
			return MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw);
		}

		private Vec3d world(Vector3f p) {
			Vector3f q = new Matrix4f().rotateY((float) Math.toRadians(-player.bodyYaw)).transformPosition(new Vector3f(p));
			return player.getPos().add(q.x, q.y, q.z);
		}
	}

	private ShowFx() {
	}

	public static Run of(Entity player) {
		return RUNS.isEmpty() ? null : RUNS.get(player.getId());
	}

	/** 손에 든 무기를 따로 그리지 않을 때: 피니시, 자랑 모션, 연막 속. */
	public static boolean hides(PlayerEntity player) {
		return FinisherFx.of(player) != null || of(player) != null || player.isInvisible();
	}

	public static void clear() {
		RUNS.clear();
		before = null;
	}

	/** plan 이 음수면 도중에 그만둔다. */
	public static void start(int id, int plan) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null || !(client.world.getEntityById(id) instanceof PlayerEntity player)) {
			return;
		}
		if (plan < 0) {
			end(client, id);
			return;
		}
		Run run = new Run();
		run.plan = ShowPlan.values()[Math.floorMod(plan, 6)];
		run.player = player;
		run.born = ClientCube.now();
		FinishPlan same = FinishPlan.values()[run.plan.ordinal()];
		run.skin = FinisherFx.skin(same, player.getMainHandStack());
		run.color = FinisherFx.color(same, run.skin);
		RUNS.put(id, run);
		if (player == client.player && client.options.getPerspective().isFirstPerson()) {
			before = client.options.getPerspective();
			client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		}
	}

	private static void end(MinecraftClient client, int id) {
		if (RUNS.remove(id) != null && client.player != null && client.player.getId() == id && before != null) {
			client.options.setPerspective(before);
			before = null;
		}
	}

	/** 앞에서 천천히 돌며 비춘다. 벽이 막으면 그 앞에서 멈춘다. */
	public static FinisherFx.Shot camera(Entity focused, Vec3d from, float yaw, float pitch) {
		Run run = focused == null ? null : of(focused);
		if (run == null) {
			return null;
		}
		float t = run.time(), k = Math.min(1, t / run.plan.total), in = ease(t / 10f) * Math.min(1, Math.max(0, (run.plan.total - t) / 7f));
		float push = Math.max(0, 1 - Math.abs(t - run.plan.end()) / 12f), far = 3.7f + .5f * (float) Math.sin(k * Math.PI) - .7f * push;
		Vec3d mid = run.player.getPos().add(0, 1.45, 0), dir = Vec3d.fromPolar(0, run.player.bodyYaw + 34 - 68 * k), to = mid.add(dir.multiply(far)).add(0, .28 - .3 * k, 0);
		var hit = focused.getWorld().raycast(new net.minecraft.world.RaycastContext(mid, to, net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, focused));
		Vec3d at = hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS ? to : hit.getPos().subtract(to.subtract(mid).normalize().multiply(.35)), look = mid.subtract(at);
		float wantYaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90f, wantPitch = (float) -Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
		return new FinisherFx.Shot(from.lerp(at, in), yaw + MathHelper.wrapDegrees(wantYaw - yaw) * in, pitch + (wantPitch - pitch) * in);
	}

	public static void tick(MinecraftClient client) {
		for (Run run : new ArrayList<>(RUNS.values())) {
			int now = (int) run.time();
			for (int t = run.heard + 1; t <= now; t++) {
				run.heard = t;
				beat(run, t);
			}
			if (run.time() > run.plan.total || run.time() < -5 || run.player.isRemoved()) {
				end(client, run.player.getId());
			}
		}
	}

	/** 내가 하는 중에 움직이려 하면 그만둔다. */
	public static boolean restless(ClientPlayerEntity player) {
		Run run = of(player);
		return run != null && run.time() > 8 && (player.input.movementForward != 0 || player.input.movementSideways != 0 || player.input.jumping);
	}

	private static void play(Run run, SoundEvent sound, float volume, float pitch) {
		Vec3d at = run.player.getPos();
		run.player.getWorld().playSound(at.x, at.y + 1, at.z, sound, SoundCategory.PLAYERS, volume, pitch, false);
	}

	/** 무기가 있는 자리 (빛과 불꽃이 나오는 곳). */
	private static Vector3f at(Run run, float t) {
		return switch (run.plan) {
			case CUBE -> ShowDrawer.cubeAt(t);
			case YOYO -> ShowDrawer.yoyoAt(t);
			case BALISONG -> ShowDrawer.knifeAt(t).transformPosition(new Vector3f(0, 1.6f, 0));
			case PEN -> t > 74 && t < 106 ? ShowDrawer.sign(ShowDrawer.written(t)) : ShowDrawer.palm(run.plan, t, false);
			default -> ShowDrawer.palm(run.plan, t, false).lerp(ShowDrawer.palm(run.plan, t, true), .5f);
		};
	}

	private static void beat(Run run, int t) {
		int[] b = run.plan.beats;
		// 박자 사이를 채우는 작은 소리
		SoundEvent small = switch (run.plan) {
			case CUBE -> t > 42 && t < 84 && t % 6 == 0 ? com.magdrive_twist.registry.ModSounds.TWIST_LIGHT : null;
			case CARD -> t > 12 && t < 42 && t % 10 == 4 ? ModSounds.CARD_SHUFFLE : null;
			case CHIP -> t > 46 && t < 82 && t % 7 == 0 || t > 86 && t < 102 && t % 2 == 0 ? com.trick_chip.registry.ModSounds.CHIP_LAND : t > 8 && t < 44 && t % 9 == 0 ? com.trick_chip.registry.ModSounds.CHIP_TOSS : null;
			case YOYO -> t > 12 && t < 46 && t % 11 == 2 || t > 86 && t < 106 && t % 10 == 0 ? com.trick_yoyo.registry.ModSounds.YOYO_LOOPING : null;
			case BALISONG -> t > 8 && t < 42 && t % 8 == 0 || t > 78 && t < 98 && t % 6 == 0 ? com.flipping_balisong.registry.ModSounds.BALISONG_FLIP : null;
			case PEN -> t > 10 && t < 70 && t % 8 == 0 ? com.trick_pen.registry.ModSounds.PEN_CATCH_SNAP : t == 76 || t == 86 || t == 97 ? com.trick_pen.registry.ModSounds.PEN_WHIP : null;
		};
		if (small != null) {
			play(run, small, .55f, .92f + .04f * (t * 7 % 5));
		}
		for (int i = 0; i < b.length; i++) {
			if (b[i] != t) {
				continue;
			}
			boolean last = i == b.length - 1;
			Vec3d at = run.world(at(run, t));
			ChipFx.sparks(at, last ? 34 : 14, last ? .42f : .26f, run.color);
			ChipFx.flash(at, run.color, last ? 1.5f : .8f);
			play(run, switch (run.plan) {
				case CUBE -> i == 0 ? com.trick_casino.registry.CasinoSounds.CUBE_RISE : i == 1 ? com.magdrive_twist.registry.ModSounds.TWIST_HEAVY : com.magdrive_twist.registry.ModSounds.TWIST_FINISH;
				case CARD -> i == 1 ? ModSounds.SYBIL_FLOURISH : i == 2 ? ModSounds.SYBIL_BURST : last ? com.trick_casino.registry.CasinoSounds.FINGER_SNAP : ModSounds.CARD_SHUFFLE;
				case CHIP -> last ? com.trick_casino.registry.CasinoSounds.CHIP_CRASH : com.trick_chip.registry.ModSounds.CHIP_PING;
				case YOYO -> i == 0 ? com.trick_yoyo.registry.ModSounds.YOYO_THROW : i == 1 ? com.trick_yoyo.registry.ModSounds.YOYO_STRING : last ? com.trick_casino.registry.CasinoSounds.CARD_LAND : com.trick_yoyo.registry.ModSounds.YOYO_LOOPING;
				case BALISONG -> com.flipping_balisong.registry.ModSounds.BALISONG_OPEN_SNAP;
				case PEN -> last ? com.trick_pen.registry.ModSounds.PEN_HIT : com.trick_pen.registry.ModSounds.PEN_CATCH_SNAP;
			}, last ? .8f : .8f, 1f);
			if (last) {
				CardFx.puff(run.player.getPos().add(0, 2.2, 0), run.skin % 6, 16);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (RUNS.isEmpty() || context.world() == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		for (Run run : RUNS.values()) {
			int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(run.player.getPos().add(0, 1, 0)));
			ShowDrawer.draw(GamePainter.held(run.player, consumers, light, OverlayTexture.DEFAULT_UV, null), place(run, view, camera, context.tickDelta()), run.plan, run.time(), run.skin, true);
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			for (Run run : RUNS.values()) {
				Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), place(run, view, camera, context.tickDelta()), pass == 0);
				g.rich = true;
				light(g, run);
			}
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	private static Matrix4f place(Run run, Matrix4f view, Vec3d camera, float delta) {
		return new Matrix4f(view).translate(relative(run.player.getLerpedPos(delta), camera)).rotateY((float) Math.toRadians(-run.yaw(delta)));
	}

	/** 지나간 길의 빛. 좌표는 몸 기준이다. */
	private static void light(Glow g, Run run) {
		float t = run.time();
		boolean trail = switch (run.plan) {
			case CUBE -> t > 97 && t < 106;
			case YOYO -> t > 10 && t < 108;
			case BALISONG -> t > 20 && t < 100;
			default -> false;
		};
		if (trail) {
			Vector3f last = null;
			for (int i = 0; i <= 12; i++) {
				Vector3f p = at(run, Math.max(0, t - i * .35f));
				if (last != null) {
					g.ribbon(last, p, .11f * (1 - i / 13f), run.color, .75f * (1 - (i - 1) / 13f), .75f * (1 - i / 13f));
				}
				last = p;
			}
		}
		if (run.plan == ShowPlan.PEN && t > 74) {
			float u = ShowDrawer.written(t), fade = Math.max(0, 1 - Math.max(0, t - 107) / 9f), pulse = t > 104 ? 1 : 0;
			int n = Math.max(1, Math.round(u * 90));
			Vector3f last = null;
			for (int i = 0; i <= n && u > .005f && fade > 0; i++) {
				Vector3f p = ShowDrawer.sign(u * i / n);
				if (last != null) {
					float w = .024f + .026f * Math.max(0, Math.min(1, .5f + (last.y - p.y) * 14f)) + .014f * pulse, a = fade * Math.min(1, i / 4f);
					g.ribbon(last, p, w * 2f, run.color, .45f * a, .45f * a);
					g.ribbon(last, p, w, run.color, a, a);
					g.ribbon(last, p, w * .35f, 0xFFFFFF, .8f * a, .8f * a);
				}
				last = p;
			}
		}
	}
}
