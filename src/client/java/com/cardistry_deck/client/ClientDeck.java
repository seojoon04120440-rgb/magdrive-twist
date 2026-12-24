package com.cardistry_deck.client;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.anim.CardMotion;
import com.cardistry_deck.client.anim.CardMotions;
import com.cardistry_deck.client.anim.CardPose;
import com.cardistry_deck.client.anim.CardSolver;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.WeaponSense;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

/** 플레이어 한 사람이 든 덱의 화면 상태. 1인칭과 3인칭(playerAnimator)이 같은 시계와 같은 동작을 쓴다. */
public final class ClientDeck {
	private static final Map<Integer, ClientDeck> ALL = new HashMap<>();

	private final int id;
	/** 마지막으로 받은 서버 값. */
	public DeckData data = new DeckData();
	public final CardSolver solver = new CardSolver();
	/** 자세가 바닐라 위에 덮이는 정도, 다리와 "다른 물건을 든 팔"의 몫. */
	public float weight, legWeight, busyArm;

	private float last = -1f;
	private CardMotion motion;
	private boolean fidget;
	private float elapsed, speed = 1f, speedAfter = 1f, frozen;
	private float spring, admiring, moving, equip;
	private boolean wasHeld;
	private CardPose hands = CardPose.hands(), body = CardPose.body(), fromHands = hands, fromBody = body;
	private float blend = 1f, blendTicks = 1f;
	private float idleTime, flow;
	private int fidgetCount, bottom;
	/** 다른 물건을 든 손. 0 = 오른손, 1 = 왼손, -1 = 없음. */
	private int busy = -1;

	private ClientDeck(int id) {
		this.id = id;
	}

	public static ClientDeck of(Entity entity) {
		return byId(entity.getId());
	}

	public static ClientDeck byId(int id) {
		return ALL.computeIfAbsent(id, ClientDeck::new);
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

	/** windup = 서버가 정한 "입력 → 타격" 틱. 동작의 정점이 이때 온다. */
	public void swing(AbstractClientPlayerEntity player, int combo, float ticks) {
		CardMotion next = combo == 0 ? CardMotions.OVERHAND_FAN : combo == 1 ? CardMotions.PACKET_CROSS : CardMotions.DOUBLE_SNAP;
		play(player, next, DeckConfig.COMBO_WINDUP[combo], ticks);
	}

	public void cut(AbstractClientPlayerEntity player) {
		play(player, CardMotions.CUT_CANCEL, 2f, DeckConfig.CUT_TICKS);
	}

	public void anaconda(AbstractClientPlayerEntity player) {
		play(player, CardMotions.ANACONDA, 3.5f, 14f);
	}

	private void play(AbstractClientPlayerEntity player, CardMotion next, float windup, float ticks) {
		start(next, next.ticks * next.impact / (windup + 0.4f), Math.min(1.4f, windup * 0.6f));
		speedAfter = next.ticks * (1f - next.impact) / Math.max(3f, ticks * 1.15f - windup);
		if (player != null) {
			player.bodyYaw = player.headYaw;
		}
	}

	public void sybil() {
		start(CardMotions.SYBIL_CUT, 1f, 1.5f);
	}

	public void cancelSybil() {
		if (motion == CardMotions.SYBIL_CUT) {
			motion = null;
			snapshot(4f);
		}
	}

	public void hitstop(float ticks) {
		if (motion != CardMotions.SYBIL_CUT) {
			frozen = Math.max(frozen, ticks);
		}
	}

	private void start(CardMotion next, float rate, float fade) {
		snapshot(fade);
		motion = next;
		fidget = false;
		speed = speedAfter = rate;
		elapsed = 0f;
		frozen = 0f;
		idleTime = 0f;
	}

	private void snapshot(float fade) {
		fromHands = hands.copy();
		fromBody = body.copy();
		float spin = body.get(CardPose.SPIN) % 360f;
		fromBody.set(CardPose.SPIN, spin > 180f ? spin - 360f : spin);
		blend = 0f;
		blendTicks = fade;
	}

	// ---- 조회 -------------------------------------------------------------

	public boolean flourishing() {
		return motion == CardMotions.SYBIL_CUT && elapsed < DeckConfig.SYBIL_TOTAL;
	}

	public CardPose hands() {
		return hands;
	}

	public CardPose body() {
		return body;
	}

	public int busy() {
		return busy;
	}

	public float flow() {
		return flow;
	}

	public int bottom() {
		return bottom;
	}

	// ---- 프레임 -------------------------------------------------------------

	/** 프레임마다 한 번만 계산한다. */
	public void update(AbstractClientPlayerEntity player) {
		float now = ClientCube.now();
		if (now == last) {
			return;
		}
		float dt = last < 0 || now < last || now - last > 20f ? 1f : now - last;
		last = now;
		boolean held = CardistryDeckItem.isHeld(player) && !player.isSpectator();
		if (held) {
			data = DeckData.read(player.getMainHandStack());
		}
		if (held && !wasHeld) {
			equip = 0f;
			motion = null;
			hands = CardPose.hands();
			body = CardPose.body();
			blend = 1f;
			spring = 0f;
			idleTime = 30f;
		}
		wasHeld = held;
		equip = Math.min(1f, equip + dt / 7f);

		boolean stands = held && !player.isSleeping() && !player.isFallFlying() && !player.isSwimming() && player.getPose() != EntityPose.SWIMMING && player.getPose() != EntityPose.SPIN_ATTACK && player.isAlive();
		weight = approach(weight, stands ? 1f : 0f, dt * 0.28f);
		double dx = player.getX() - player.prevX, dz = player.getZ() - player.prevZ;
		moving = approach(moving, dx * dx + dz * dz > 9.0e-4 || !player.isOnGround() ? 1f : 0f, dt * 0.2f);
		legWeight = weight * (1f - moving) * (player.isInSneakingPose() || player.hasVehicle() ? 0f : 1f);

		boolean springing = held && data.isSpringing;
		boolean usingOff = player.isUsingItem() && player.getActiveHand() == Hand.OFF_HAND;
		boolean active = motion != null && !fidget || springing;
		boolean oneHanded = !player.getOffHandStack().isEmpty() && (usingOff || !active);
		busy = !oneHanded ? -1 : player.getMainArm() == Arm.RIGHT ? 1 : 0;
		busyArm = approach(busyArm, oneHanded ? 1f : 0f, dt * 0.25f);

		boolean admire = held && !oneHanded && CardistryDeckClient.isCustomizing(player);
		admiring = approach(admiring, admire && motion == null ? 1f : 0f, dt * 0.14f);
		if (springing && motion != null && (fidget || elapsed > motion.ticks * 0.6f)) {
			motion = null;
			snapshot(2.5f);
		}
		spring = approach(spring, springing && motion == null ? 1f : 0f, dt * 0.34f);
		flow += dt * (springing ? DeckConfig.cardRate(data.springTension) / 20f * 1.35f : motion == CardMotions.SYBIL_CUT ? 1f : 0.6f);
		if (flow > 5200f) {
			flow -= 5200f;
		}

		float step = dt;
		if (frozen > 0f) {
			float used = Math.min(frozen, dt);
			frozen -= used;
			step = dt - used + used * 0.06f;
		}
		blend = Math.min(1f, blend + step / Math.max(0.1f, blendTicks));
		if (motion != null) {
			float before = elapsed, peak = motion.ticks * motion.impact, move = step * (elapsed < peak ? speed : speedAfter);
			if (elapsed < peak && elapsed + move > peak) {
				move = peak - elapsed + (move - (peak - elapsed)) * speedAfter / speed;
			}
			elapsed += move;
			if (fidget && before < peak && elapsed >= peak) {
				SoundEvent sound = motion == CardMotions.RIFFLE ? ModSounds.CARD_SHUFFLE : motion == CardMotions.THUMB_FAN ? ModSounds.CARD_FAN : ModSounds.CARD_SNAP;
				player.getWorld().playSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), sound, SoundCategory.PLAYERS, 0.28f, 1.08f + player.getRandom().nextFloat() * 0.1f, false);
			}
			if (elapsed >= motion.ticks) {
				if (motion != CardMotions.THUMB_FAN) {
					bottom = Math.floorMod(bottom + 23, 52);
				}
				motion = null;
				fidget = false;
				body.set(CardPose.SPIN, 0f);
			}
		}
		fidget(player, dt, held && !oneHanded && spring <= 0f && admiring <= 0f);
		compose(player, now, oneHanded);
	}

	/** 가만히 있으면 4~7초마다 손장난을 한다. */
	private void fidget(AbstractClientPlayerEntity player, float dt, boolean free) {
		if (!free || motion != null) {
			idleTime = 0f;
			return;
		}
		idleTime += dt;
		if (idleTime > 80f + (id * 31 + fidgetCount * 17) % 60) {
			int pick = Math.floorMod(id + fidgetCount++, CardMotions.FIDGETS.length);
			start(CardMotions.FIDGETS[pick], 1f, 2f);
			fidget = true;
		}
	}

	private void compose(AbstractClientPlayerEntity player, float now, boolean oneHanded) {
		CardPose h = CardPose.hands(), b = CardPose.body();
		if (oneHanded) {
			// 다른 손이 바쁘면 주로 쓰는 손에 작은 부채로 쥔다
			if (busy == 1) {
				h.right(0.30f, -0.22f, -0.76f, -22, -10, -4).grips(CardPose.BASE, CardPose.FAN).fans(0, 34).set(CardPose.SPLIT, 1);
				b.right(4.6f, -6.5f, -7.5f, -20, -14, -10).grips(CardPose.BASE, CardPose.FAN).fans(0, 40).set(CardPose.SPLIT, 1);
			} else {
				h.left(-0.30f, -0.22f, -0.76f, -22, 10, 4).grips(CardPose.FAN, CardPose.BASE).fans(34, 0);
				b.left(-4.6f, -6.5f, -7.5f, -20, 14, 10).grips(CardPose.FAN, CardPose.BASE).fans(40, 0);
			}
		}
		CardMotions.idle(h, b, now, moving);
		if (admiring > 0f) {
			CardMotions.admire(h, b, now, smooth(admiring));
		}
		if (spring > 0f) {
			CardMotions.springHands(h, now, data.springCharge(), smooth(spring));
			CardMotions.springBody(b, now, data.springCharge(), smooth(spring));
		}
		if (motion != null) {
			float p = elapsed / motion.ticks, stance = b.get(CardPose.STANCE);
			h = motion.hands(p);
			b = motion.body(p).set(CardPose.STANCE, stance);
		}
		if (blend < 1f) {
			float w = smooth(blend);
			h = fromHands.copy().mix(h, w);
			b = fromBody.copy().mix(b, w);
		}
		if (equip < 1f) {
			float drop = 1f - smooth(equip);
			h.add(CardPose.LY, -0.5f * drop).add(CardPose.RY, -0.5f * drop).add(CardPose.LROLL, 40f * drop).add(CardPose.RROLL, 40f * drop);
		}
		// 찰수록 카드 옆면과 무늬가 빛을 머금는다
		float sense = WeaponSense.glow(player);
		h.set(CardPose.GLOW, Math.max(h.get(CardPose.GLOW), sense));
		b.set(CardPose.GLOW, Math.max(b.get(CardPose.GLOW), sense));
		hands = h;
		body = b;
		solver.rig.flow = flow;
		solver.rig.bottom = bottom;
		solver.rig.skin = data.backDesign;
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
