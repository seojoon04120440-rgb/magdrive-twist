package com.magdrive_twist.combat;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.network.ModPackets;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.finish.Finisher;
import com.trick_casino.gear.GearEffects;
import com.trick_casino.kit.DecoyEntity;
import com.trick_casino.kit.DummyEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 대상 찾기, 피해, 끌고 미는 힘. 기본 공격과 궁극기가 함께 쓴다. */
public final class Magnetics {
	public static final RegistryKey<DamageType> TWIST_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, MagDriveTwistMod.id("twist"));
	private static final Map<LivingEntity, Freeze> FROZEN = new HashMap<>();
	/** 자석에 고정된 몹과 남은 틱. */
	private static final Map<LivingEntity, Integer> LOCKED = new HashMap<>();

	private static final class Freeze {
		int ticks;
		final Vec3d after;

		Freeze(int ticks, Vec3d after) {
			this.ticks = ticks;
			this.after = after;
		}
	}

	private Magnetics() {
	}

	static void clear() {
		FROZEN.clear();
		LOCKED.clear();
	}

	// ---- 자석 고정 ---------------------------------------------------------

	/** 고정된 몹은 AI 가 통째로 멈춘다 (MobEntityMixin). 걷기, 때리기, 쏘기, 크리퍼 점화가 모두 끊긴다. */
	public static boolean isLocked(Entity entity) {
		return !LOCKED.isEmpty() && entity instanceof LivingEntity living && LOCKED.containsKey(living);
	}

	public static boolean isBoss(LivingEntity target) {
		return target instanceof EnderDragonEntity || target instanceof WitherEntity || target instanceof WardenEntity || target instanceof DealerEntity || target instanceof JackpotMimicEntity || target instanceof CasinoBoss;
	}

	/** @return 고정되었으면 true. 보스와 플레이어는 고정되지 않고, 보스를 상대할 때는 대신 저항을 받는다. */
	public static boolean lock(ServerPlayerEntity player, LivingEntity target, int ticks) {
		if (isBoss(target)) {
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, TwistConfig.BOSS_GUARD_TICKS, 0, false, false, true));
			return false;
		}
		if (!(target instanceof MobEntity mob) || !target.isAlive()) {
			return false;
		}
		mob.getNavigation().stop();
		if (mob instanceof CreeperEntity creeper) {
			creeper.setFuseSpeed(-1);
		}
		LOCKED.merge(target, ticks, Math::max);
		return true;
	}

	public static void lockAll(ServerPlayerEntity player, List<LivingEntity> targets, int ticks) {
		List<LivingEntity> held = new ArrayList<>();
		for (LivingEntity target : targets) {
			if (lock(player, target, ticks)) {
				held.add(target);
			}
		}
		if (!held.isEmpty()) {
			ModPackets.sendLock(player, held, ticks);
		}
	}

	/** AI 없이 몸으로 부딪혀 피해를 주는 슬라임 같은 몹도 고정된 동안에는 피해를 못 준다. 이미 날아간 화살은 막지 않는다. */
	static boolean allowDamage(DamageSource source) {
		return source.getAttacker() == null || source.getSource() != source.getAttacker() || !isLocked(source.getAttacker());
	}

	/** 히트스톱으로 멈춘 대상을 붙잡아 두었다가 풀어 준다. */
	static void tickFrozen() {
		LOCKED.entrySet().removeIf(entry -> {
			entry.setValue(entry.getValue() - 1);
			return entry.getValue() <= 0 || entry.getKey().isRemoved() || !entry.getKey().isAlive();
		});
		Iterator<Map.Entry<LivingEntity, Freeze>> it = FROZEN.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<LivingEntity, Freeze> entry = it.next();
			LivingEntity target = entry.getKey();
			Freeze freeze = entry.getValue();
			if (target.isRemoved()) {
				it.remove();
			} else if (--freeze.ticks <= 0) {
				setMotion(target, freeze.after);
				it.remove();
			} else {
				setMotion(target, Vec3d.ZERO);
			}
		}
	}

	public static boolean canHurt(PlayerEntity player, LivingEntity target) {
		if (target == player || !target.isAlive() || target.isSpectator() || target.isInvulnerable() || !target.isAttackable()
				|| target instanceof ArmorStandEntity || target instanceof DecoyEntity || target.isConnectedThroughVehicle(player) || player.isTeammate(target)) {
			return false;
		}
		if (target instanceof PlayerEntity other) {
			return !other.isCreative() && player.shouldDamagePlayer(other);
		}
		// 길들인 늑대·고양이뿐 아니라 내 말도 보호한다
		if (target instanceof Tameable pet && player.getUuid().equals(pet.getOwnerUuid())) {
			return false;
		}
		// 광역 공격에 휘말리면 곤란한 우호 몹. 셜커처럼 적대적인 골렘은 때릴 수 있다
		return !(target instanceof MerchantEntity) && !(target instanceof AllayEntity)
				&& !(target instanceof GolemEntity && !(target instanceof Monster));
	}

	/**
	 * 광역 판정이 저절로 맞혀도 되는 적인가. 가축이나 가만히 있는 엔더맨·좀비화 피글린은 직접 겨냥했을 때만 맞는다.
	 */
	public static boolean isFoe(PlayerEntity player, LivingEntity target) {
		if (target instanceof PlayerEntity || target instanceof DummyEntity) {
			return true;
		}
		if (target instanceof MobEntity mob && mob.getTarget() != null && (mob.getTarget() == player || mob.getTarget() instanceof PlayerEntity)) {
			return true;
		}
		return target instanceof Monster && !(target instanceof Angerable angry && !angry.hasAngerTime());
	}

	/** 조준선이 이 대상을 지나가는가. */
	public static boolean aimedAt(ServerPlayerEntity player, LivingEntity target, double range) {
		Vec3d eye = player.getEyePos();
		Box box = target.getBoundingBox().expand(0.2);
		return box.contains(eye) || box.raycast(eye, eye.add(player.getRotationVec(1f).multiply(range + 1))).isPresent();
	}

	/** 눈에서 가장 가까운 히트박스 지점까지의 거리. */
	static double reach(Vec3d eye, LivingEntity target) {
		Box b = target.getBoundingBox();
		double dx = Math.max(0, Math.max(b.minX - eye.x, eye.x - b.maxX)), dy = Math.max(0, Math.max(b.minY - eye.y, eye.y - b.maxY)), dz = Math.max(0, Math.max(b.minZ - eye.z, eye.z - b.maxZ));
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public static double flatDistance(Vec3d from, LivingEntity target) {
		Box b = target.getBoundingBox();
		double dx = Math.max(0, Math.max(b.minX - from.x, from.x - b.maxX)), dz = Math.max(0, Math.max(b.minZ - from.z, from.z - b.maxZ));
		return Math.sqrt(dx * dx + dz * dz);
	}

	/** 앞쪽 부채꼴 안의 대상. cornerCut 이 있으면 모서리에 반쯤 가린 대상도 잡는다. */
	public static List<LivingEntity> sweep(ServerPlayerEntity player, float range, float halfArc, float cornerCut) {
		Vec3d eye = player.getEyePos(), look = player.getRotationVec(1f), flat = flatLook(player);
		Box box = player.getBoundingBox().expand(range + 1, range + 1, range + 1);
		double flatLimit = Math.cos(Math.toRadians(halfArc)), aimLimit = Math.cos(Math.toRadians(Math.min(halfArc, 50f)));
		return new ArrayList<>(player.getWorld().getEntitiesByClass(LivingEntity.class, box, target -> {
			if (!canHurt(player, target) || reach(eye, target) > range) {
				return false;
			}
			Vec3d to = center(target).subtract(eye);
			boolean level = target.getBoundingBox().minY < player.getY() + player.getHeight() + TwistConfig.VERTICAL_REACH && target.getBoundingBox().maxY > player.getY() - TwistConfig.VERTICAL_REACH;
			boolean touching = flatDistance(player.getPos(), target) < 0.35 && away(player.getPos(), target, flat).dotProduct(flat) > -0.2;
			if (!isFoe(player, target) && !aimedAt(player, target, range)) {
				return false;
			}
			boolean inside = touching || level && away(player.getPos(), target, flat).dotProduct(flat) >= flatLimit || to.normalize().dotProduct(look) >= aimLimit;
			return inside && reachable(player, target, cornerCut);
		}));
	}

	/** 수평 반경 안의 대상 (높이는 넉넉하게). */
	public static List<LivingEntity> around(ServerPlayerEntity player, Vec3d center, float radius, double height, boolean needSight) {
		Box box = new Box(center.x - radius - 1, center.y - height, center.z - radius - 1, center.x + radius + 1, center.y + height + 1, center.z + radius + 1);
		return new ArrayList<>(player.getWorld().getEntitiesByClass(LivingEntity.class, box, target ->
				canHurt(player, target) && isFoe(player, target) && flatDistance(center, target) <= radius && (!needSight || player.canSee(target))));
	}

	/** 코너커팅: 눈을 좌우로 cornerCut 만큼 옮긴 자리에서 보여도 닿는 것으로 친다. */
	private static boolean reachable(ServerPlayerEntity player, LivingEntity target, float cornerCut) {
		if (player.canSee(target)) {
			return true;
		}
		if (cornerCut <= 0) {
			return false;
		}
		Vec3d eye = player.getEyePos(), side = flatLook(player).rotateY((float) (Math.PI / 2)).multiply(cornerCut);
		for (int s = -1; s <= 1; s += 2) {
			Vec3d from = eye.add(side.multiply(s));
			if (clear(player, eye, from) && clear(player, from, center(target))) {
				return true;
			}
		}
		return false;
	}

	private static boolean clear(ServerPlayerEntity player, Vec3d a, Vec3d b) {
		return player.getWorld().raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
	}

	public static Vec3d center(LivingEntity target) {
		return target.getPos().add(0, target.getHeight() * 0.55, 0);
	}

	public static List<Vec3d> centers(List<? extends LivingEntity> targets) {
		List<Vec3d> out = new ArrayList<>(targets.size());
		for (LivingEntity target : targets) {
			out.add(center(target));
		}
		return out;
	}

	public static Vec3d flatLook(Entity player) {
		return Vec3d.fromPolar(0, player.getYaw());
	}

	public static Vec3d away(Vec3d from, LivingEntity target, Vec3d fallback) {
		Vec3d d = new Vec3d(target.getX() - from.x, 0, target.getZ() - from.z);
		return d.lengthSquared() < 1.0e-4 ? fallback : d.normalize();
	}

	public static double resistance(LivingEntity target) {
		return MathHelper.clamp(target.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE), 0, 1);
	}

	/** 방어력의 pierce 만큼을 무시하도록 피해를 미리 키운다. 한 번만 때리므로 무적 시간이나 피격 소리가 겹치지 않는다. */
	static float pierced(LivingEntity target, float damage, float pierce) {
		if (pierce <= 0 || damage <= 0) {
			return damage;
		}
		float armor = target.getArmor(), tough = (float) target.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
		float wanted = damage * pierce + DamageUtil.getDamageLeft(damage, armor, tough) * (1 - pierce);
		float out = damage;
		for (int i = 0; i < 4; i++) {
			float left = DamageUtil.getDamageLeft(out, armor, tough);
			out *= MathHelper.clamp(wanted / Math.max(0.01f, left), 1f, 5f);
		}
		return Math.min(out, damage * 5f);
	}

	/** 한 대 때린다. 히트스톱 동안 붙잡았다가 push 를 준다. push 가 null 이면 움직임을 건드리지 않는다. */
	public static boolean strike(ServerPlayerEntity player, LivingEntity target, float damage, float pierce, Vec3d push, int hitstop) {
		return strike(player, target, damage, pierce, push, hitstop, TWIST_DAMAGE);
	}

	/** 카드 덱처럼 다른 피해 종류를 쓰는 무기용. */
	public static boolean strike(ServerPlayerEntity player, LivingEntity target, float damage, float pierce, Vec3d push, int hitstop, RegistryKey<DamageType> type) {
		if (Finisher.running(player)) {
			return false; // 피니시 동안에는 연출의 타격만 들어간다
		}
		DamageSource source = new DamageSource(player.getWorld().getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(type), player);
		Vec3d before = target.getVelocity();
		damage *= MomentumCore.power(player) * GearEffects.damage(player, target);
		float health = target.getHealth();
		target.timeUntilRegen = 0;
		if (!target.damage(source, pierced(target, damage, pierce))) {
			return false;
		}
		player.onAttacking(target);
		MomentumCore.hit(player);
		GearEffects.landed(player, target, health - target.getHealth());
		if (!target.isAlive()) {
			// 처치하면 허기와 체력을 조금 채운다. 싸우다 말고 밥을 먹으러 빠질 일이 줄어든다
			player.heal(TwistConfig.KILL_HEAL);
			player.getHungerManager().add(TwistConfig.KILL_FOOD, TwistConfig.KILL_SATURATION);
			return true;
		}
		double res = resistance(target);
		if (push == null || res >= 1) {
			setMotion(target, before);
			return true;
		}
		Vec3d after = push.multiply(1 - res);
		Freeze frozen = FROZEN.get(target);
		if (hitstop <= 0 && frozen != null) {
			// 이미 히트스톱에 걸려 있으면 풀릴 때 받을 힘을 이것으로 바꾼다 (엣지 반발이 견인에 덮이지 않게)
			FROZEN.put(target, new Freeze(frozen.ticks, after));
		} else if (hitstop <= 0 || target instanceof PlayerEntity) {
			setMotion(target, after);
		} else {
			setMotion(target, Vec3d.ZERO);
			FROZEN.put(target, new Freeze(hitstop + 1, after));
		}
		return true;
	}

	public static void setMotion(LivingEntity target, Vec3d motion) {
		target.setVelocity(motion);
		target.velocityModified = true;
	}

	/** 목표 지점으로 끌어당긴다. 이미 가까우면 지나치지 않게 약해진다. */
	public static void pull(LivingEntity target, Vec3d to, double strength, double lift) {
		double res = resistance(target);
		if (res >= 1 || FROZEN.containsKey(target)) {
			return;
		}
		Vec3d d = new Vec3d(to.x - target.getX(), 0, to.z - target.getZ());
		double length = d.length();
		if (length < 0.15) {
			return;
		}
		double speed = Math.min(length * 0.42, strength * (1.2 + length * 0.22)) * (1 - res);
		setMotion(target, d.multiply(speed / length).add(0, lift, 0));
	}
}
