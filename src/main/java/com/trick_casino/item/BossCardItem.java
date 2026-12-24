package com.trick_casino.item;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** 보스의 기술 한 장. 우클릭하면 그 기술을 내가 쓴다. 닳지 않고, 쉬는 시간이 있다. */
public class BossCardItem extends Item {
	/** 기술과 쉬는 시간(틱). */
	public enum Skill {
		/** 거대한 칩 떨어뜨리기. */
		DROP(260),
		/** 카드 비. */
		RAIN(240),
		/** 바닥 돌리기. */
		SPIN(320),
		/** 맨얼굴의 손. */
		HANDS(300),
		/** 잭팟: 무엇이 나올지 모른다. */
		JACKPOT(220),
		/** 금고지기의 금괴 비와 빨아들이기. */
		VAULT(300),
		/** 유령 기관차를 달리게 한다. */
		TRAIN(280),
		/** 큐브 골렘의 유성. */
		GOLEM(300),
		/** 인형술사의 줄: 걸린 적을 코앞으로 끌어온다. */
		PUPPET(240),
		/** 조커의 앙코르: 여섯 무기가 차례로 터진다. */
		JOKER(420);

		public final int rest;

		Skill(int rest) {
			this.rest = rest;
		}

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public final Skill skill;

	public BossCardItem(Skill skill, Settings settings) {
		super(settings);
		this.skill = skill;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (player instanceof ServerPlayerEntity user) {
			play(user, skill);
		}
		player.getItemCooldownManager().set(this, skill.rest);
		return TypedActionResult.success(stack, world.isClient);
	}

	/** 보는 곳의 바닥. 허공을 보면 앞 9 블록 아래. */
	public static Vec3d aim(ServerPlayerEntity player) {
		Vec3d eye = player.getEyePos(), end = eye.add(player.getRotationVec(1f).multiply(20));
		HitResult hit = player.getWorld().raycast(new RaycastContext(eye, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		return floor(player, hit.getType() == HitResult.Type.MISS ? player.getPos().add(Vec3d.fromPolar(0, player.getYaw()).multiply(9)) : hit.getPos().subtract(player.getRotationVec(1f).multiply(0.3)));
	}

	public static Vec3d floor(ServerPlayerEntity player, Vec3d at) {
		BlockPos.Mutable pos = BlockPos.ofFloored(at.x, at.y + 1.2, at.z).mutableCopy();
		for (int i = 0; i < 12; i++) {
			if (player.getWorld().getBlockState(pos.down()).isSideSolidFullSquare(player.getWorld(), pos.down(), Direction.UP)) {
				return new Vec3d(at.x, pos.getY(), at.z);
			}
			pos.move(Direction.DOWN);
		}
		return new Vec3d(at.x, player.getY(), at.z);
	}

	public static void play(ServerPlayerEntity player, Skill skill) {
		ServerWorld world = player.getServerWorld();
		Vec3d at = aim(player), here = player.getPos();
		var random = player.getRandom();
		switch (skill) {
			case DROP -> {
				Marks.place(player, Mark.circle(Mark.Look.CHIP, at, 3.6f, 20).byPlayer(), 22, 0.7f);
				world.playSound(null, at.x, at.y, at.z, CasinoSounds.CHIP_FALL, SoundCategory.PLAYERS, 1.2f, 1f);
			}
			case RAIN -> {
				for (int i = 0; i < 9; i++) {
					double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 1.4 + random.nextDouble() * 3.4;
					Marks.place(player, Mark.circle(Mark.Look.CARD, floor(player, at.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.8f, 12 + i * 3).byPlayer(), 9, 0.25f);
				}
				world.playSound(null, player.getBlockPos(), CasinoSounds.DEALER_WINDUP, SoundCategory.PLAYERS, 1f, 1.25f);
			}
			case SPIN -> {
				for (int turn = 0; turn < 4; turn++) {
					for (int side = 0; side < 2; side++) {
						Marks.place(player, Mark.cone(Mark.Look.CUBE, here, player.getYaw() + turn * 90 + side * 180, 8.5f, 45f, 12 + turn * 11).byPlayer(), 9, 0.3f);
					}
				}
				world.playSound(null, player.getBlockPos(), CasinoSounds.CUBE_RISE, SoundCategory.PLAYERS, 1.1f, 1f);
			}
			case HANDS -> {
				Vec3d dir = Vec3d.fromPolar(0, player.getYaw());
				for (int i = 0; i < 4; i++) {
					Marks.place(player, Mark.circle(Mark.Look.HAND, floor(player, here.add(dir.multiply(3 + i * 3))), 2.5f, 14 + i * 6).byPlayer(), 14, 0.6f);
				}
				world.playSound(null, player.getBlockPos(), CasinoSounds.UNMASK_WIND, SoundCategory.PLAYERS, 0.9f, 1.2f);
			}
			case VAULT -> {
				for (LivingEntity foe : Magnetics.around(player, at, 9, 4, false)) {
					if (!Magnetics.isBoss(foe)) {
						Magnetics.pull(foe, at, 1.4, 0.2);
						Magnetics.lock(player, foe, 24);
					}
				}
				for (int i = 0; i < 8; i++) {
					double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : random.nextDouble() * 3.2;
					Marks.place(player, Mark.circle(Mark.Look.GOLD, floor(player, at.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.9f, 14 + i * 3).byPlayer(), 10, 0.2f);
				}
				world.playSound(null, at.x, at.y, at.z, CasinoSounds.VAULT_SUCK, SoundCategory.PLAYERS, 1f, 1.2f);
			}
			case TRAIN -> {
				Marks.place(player, Mark.line(Mark.Look.TRAIN, floor(player, here.subtract(Vec3d.fromPolar(0, player.getYaw()).multiply(3))), player.getYaw(), 26, 2.0f, 18).byPlayer(), 24, 1.1f);
				world.playSound(null, player.getBlockPos(), CasinoSounds.TRAIN_WHISTLE, SoundCategory.PLAYERS, 1.1f, 1.2f);
			}
			case GOLEM -> {
				for (int i = 0; i < 6; i++) {
					double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 1.5 + random.nextDouble() * 3.5;
					Marks.place(player, Mark.circle(Mark.Look.METEOR, floor(player, at.add(Math.cos(a) * r, 0, Math.sin(a) * r)), i == 0 ? 3f : 2f, 18 + i * 5).byPlayer(), i == 0 ? 18 : 10, 0.5f);
				}
				world.playSound(null, player.getBlockPos(), CasinoSounds.CUBE_RISE, SoundCategory.PLAYERS, 1.1f, 0.9f);
			}
			case PUPPET -> {
				Vec3d dir = Vec3d.fromPolar(0, player.getYaw());
				Mark line = Mark.line(Mark.Look.VOID, floor(player, here), player.getYaw(), 16, 1.6f, 4).byPlayer();
				for (LivingEntity foe : Magnetics.around(player, here.add(dir.multiply(8)), 10, 4, false)) {
					if (line.covers(foe.getPos(), foe.getWidth() / 2)) {
						Magnetics.lock(player, foe, 40);
						if (!Magnetics.isBoss(foe)) {
							Vec3d pull = here.add(dir.multiply(2.6)).subtract(foe.getPos()).multiply(1, 0, 1);
							Magnetics.setMotion(foe, pull.multiply(0.18).add(0, 0.3, 0));
						}
					}
				}
				Marks.place(player, line, 8, 0f);
				Marks.place(player, Mark.circle(Mark.Look.SLAM, floor(player, here.add(dir.multiply(2.6))), 3.8f, 22).byPlayer(), 18, 0.8f);
				world.playSound(null, player.getBlockPos(), CasinoSounds.PUPPET_STRING, SoundCategory.PLAYERS, 1.1f, 1f);
			}
			case JOKER -> {
				Vec3d dir = Vec3d.fromPolar(0, player.getYaw());
				Marks.place(player, Mark.circle(Mark.Look.METEOR, at, 3.2f, 18).byPlayer(), 18, 0.6f);
				for (int i = 0; i < 4; i++) {
					Marks.place(player, Mark.circle(Mark.Look.TOWER, floor(player, at.add(Vec3d.fromPolar(0, i * 90).multiply(2.6))), 1.7f, 26).byPlayer(), 9, 0.1f);
					Marks.place(player, Mark.circle(Mark.Look.CARD, floor(player, at.add(Vec3d.fromPolar(0, 45 + i * 90).multiply(3))), 1.8f, 36).byPlayer(), 9, 0.2f);
				}
				for (int i = 0; i < 3; i++) {
					Marks.place(player, Mark.line(Mark.Look.INK, floor(player, at.subtract(Vec3d.fromPolar(0, i * 60).multiply(6))), i * 60, 12, 1.1f, 48).byPlayer(), 11, 0.3f);
				}
				Marks.place(player, Mark.circle(Mark.Look.CHIP, at, 4.6f, 66).byPlayer(), 26, 1.0f);
				world.playSound(null, player.getBlockPos(), CasinoSounds.JOKER_LAUGH, SoundCategory.PLAYERS, 1.1f, 1f);
			}
			case JACKPOT -> {
				world.playSound(null, player.getBlockPos(), CasinoSounds.SLOT_STOP, SoundCategory.PLAYERS, 1f, 1f);
				switch (random.nextInt(5)) {
					case 0 -> play(player, Skill.DROP);
					case 1 -> play(player, Skill.RAIN);
					case 2 -> play(player, Skill.SPIN);
					case 3 -> {
						player.heal(8);
						MomentumCore.gain(player, 60);
						world.playSound(null, player.getBlockPos(), CasinoSounds.SLOT_WIN, SoundCategory.PLAYERS, 1f, 1f);
						CasinoPackets.fx(world, Fx.CHIPS, here.add(0, 1.6, 0), 20, 0);
					}
					default -> CasinoPackets.fx(world, Fx.CARDS, here.add(0, 1.2, 0), 14, 2);
				}
			}
		}
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("tooltip.trick_casino.skill." + skill.key()).formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("tooltip.trick_casino.skill", skill.rest / 20).formatted(Formatting.DARK_GRAY));
	}
}
