package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.item.BossCardItem.Skill;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import com.trick_casino.boss.JokerMove;

/** 마지막 보스 조커. 큐브, 카드, 칩, 요요, 발리송, 펜을 차례로 꺼내 쓰고, 마지막 판에는 여섯을 한꺼번에 돌린다. */
public class JokerEntity extends CasinoBoss {
	public static final double HEALTH = 1100;
	private Vec3d spot = Vec3d.ZERO;

	public JokerEntity(EntityType<? extends JokerEntity> type, World world) {
		super(type, world);
		experiencePoints = 500;
	}

	@Override
	protected int length(int action) {
		return JokerMove.byId(action).total;
	}

	@Override
	protected int phases() {
		return 4;
	}

	@Override
	protected float sturdy() {
		return 190;
	}

	@Override
	protected float taken() {
		return 0.55f;
	}

	@Override
	public int tune() {
		return phase() >= 3 ? 9 : 8;
	}

	@Override
	protected SoundEvent introSound() {
		return CasinoSounds.JOKER_LAUGH;
	}

	@Override
	protected double spacing() {
		return 6.5;
	}

	@Override
	protected int pause(int action) {
		return phase() == 4 ? 8 : 14;
	}

	@Override
	protected float exposed() {
		// 웃느라 정신이 팔렸을 때가 틈이다
		return action() == JokerMove.LAUGH.ordinal() && actionTicks() > 18 ? 1.7f : 1f;
	}

	@Override
	protected boolean tracks(int action, int tick) {
		JokerMove move = JokerMove.byId(action);
		return move == JokerMove.KNIVES ? (tick - 10) % 16 < 6 : move != JokerMove.BOX && tick < move.strike;
	}

	/** 지금 꺼내 든 무기 1~6. 화면과 함께 쓴다. */
	public static int held(int action, int phase, int age) {
		return action >= JokerMove.CUBE.ordinal() && action <= JokerMove.PEN.ordinal() ? action - JokerMove.CUBE.ordinal() + 1 : phase == 1 ? 1 + age / 120 % 2 : phase == 2 ? 3 + age / 120 % 2 : 5 + age / 120 % 2;
	}

	private int encore;

	@Override
	protected int pick(double distance) {
		JokerMove[] pool = switch (phase()) {
			case 1 -> new JokerMove[] {JokerMove.CUBE, JokerMove.CARDS, JokerMove.CUBE, JokerMove.CARDS, JokerMove.LAUGH, JokerMove.BOX};
			case 2 -> new JokerMove[] {JokerMove.CHIPS, JokerMove.YOYO, JokerMove.CHIPS, JokerMove.YOYO, JokerMove.BOX, JokerMove.LAUGH};
			case 3 -> new JokerMove[] {JokerMove.KNIVES, JokerMove.PEN, JokerMove.KNIVES, JokerMove.PEN, JokerMove.BOX, JokerMove.LAUGH};
			default -> new JokerMove[] {JokerMove.CUBE, JokerMove.CARDS, JokerMove.CHIPS, JokerMove.YOYO, JokerMove.KNIVES, JokerMove.PEN, JokerMove.BOX, JokerMove.LAUGH};
		};
		if (phase() == 4 && encore++ % 4 == 0) {
			return JokerMove.ENCORE.ordinal();
		}
		return pool[random.nextInt(pool.length)].ordinal();
	}

	private Vec3d around(Vec3d at, double near, double far) {
		double a = random.nextDouble() * Math.PI * 2, r = near + random.nextDouble() * (far - near);
		return floor(at.add(Math.cos(a) * r, 0, Math.sin(a) * r));
	}

	private void fan(Vec3d prey, int half, float step, float damage) {
		Vec3d from = getPos().add(0, 1.9, 0), to = prey.add(0, 0.9, 0).subtract(from).normalize();
		for (int i = -half; i <= half; i++) {
			CasinoShot.fire(this, CasinoShot.CARD, from.add(to.multiply(0.8)), to.rotateY((float) Math.toRadians(i * step)).multiply(0.9), power(damage), random.nextInt(52));
		}
		playSound(CasinoSounds.CARD_THROW, 1.3f, 0.9f + random.nextFloat() * 0.2f);
	}

	@Override
	protected void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world) {
		JokerMove move = JokerMove.byId(action);
		switch (move) {
			case CUBE -> {
				if (tick == 4) {
					aim = getYaw();
					playSound(CasinoSounds.CUBE_RISE, 1.4f, 1f);
				}
				if (tick >= 6 && tick <= 54 && (tick - 6) % 16 == 0) {
					for (int i = 0; i < 2; i++) {
						Marks.place(this, Mark.cone(Mark.Look.CUBE, floor(getPos()), aim + (tick - 6) / 16 * 90 + i * 180, 12, 45f, 15), power(10), 0.4f);
					}
					Marks.place(this, Mark.circle(Mark.Look.METEOR, floor(prey), 2.4f, 22), power(11), 0.5f);
				}
			}
			case CARDS -> {
				if (tick == 15 || tick == 27) {
					fan(prey, 3, 11, 7);
				}
				if (tick >= 36 && tick <= 50 && tick % 2 == 0) {
					Marks.place(this, Mark.circle(Mark.Look.CARD, tick == 36 ? floor(prey) : around(prey, 1.5, 6), 1.7f, 20), power(10), 0.3f);
				}
			}
			case CHIPS -> {
				if (tick == 17) {
					Vec3d dir = prey.subtract(getPos()).multiply(1, 0, 1).normalize();
					for (int i = -1; i <= 1; i++) {
						CasinoShot.fire(this, CasinoShot.ROLLER, getPos().add(0, 0.5, 0).add(dir.multiply(1.2)), dir.rotateY((float) Math.toRadians(i * 22)).multiply(0.72), power(9), 4);
					}
					playSound(CasinoSounds.CHIP_ROLL, 1.4f, 1f);
				}
				if (tick >= 24 && tick <= 44 && tick % 4 == 0) {
					Marks.place(this, Mark.circle(Mark.Look.TOWER, floor(prey.add(Vec3d.fromPolar(0, tick * 40).multiply(tick == 24 ? 0 : 2.6))), 1.7f, 16), power(8), 0.4f);
				}
				if (tick == 40) {
					Marks.place(this, Mark.circle(Mark.Look.CHIP, floor(prey), 4.0f, 26), power(16), 1.0f);
					playSound(CasinoSounds.CHIP_FALL, 1.5f, 1f);
				}
			}
			case YOYO -> {
				if (tick == 3) {
					playSound(com.trick_yoyo.registry.ModSounds.YOYO_THROW, 1.4f, 0.75f);
				}
				// 멀리서부터 도는 부채꼴이 좁혀 온다. 마지막은 가운데
				if (tick >= 6 && tick <= 52 && tick % 5 == 1) {
					for (int i = 0; i < (phase() == 4 ? 3 : 2); i++) {
						Marks.place(this, Mark.cone(Mark.Look.BLADE, floor(getPos()), tick * 17 + i * (phase() == 4 ? 120 : 180), 10, 24f, 13), power(8), 0.5f);
					}
				}
				if (tick == 46) {
					Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(getPos()), 5f, 16), power(13), 1.2f);
				}
			}
			case KNIVES -> {
				int round = (tick - 10) / 16, in = (tick - 10) % 16;
				if (tick >= 10 && round < 4) {
					if (in == 5) {
						aim = yawTo(getPos(), prey);
						setYaw(aim);
						bodyYaw = aim;
						Marks.place(this, Mark.line(Mark.Look.BLADE, floor(getPos()), aim, 9, 1.0f, 7), power(10), 0.5f);
						playSound(CasinoSounds.KNIFE_OPEN, 1.2f, 1f + round * 0.06f);
					}
					if (in >= 12 && in < 16) {
						move(net.minecraft.entity.MovementType.SELF, Vec3d.fromPolar(0, aim).multiply(2.1));
						if (in == 12) {
							CasinoPackets.fx(world, Fx.DASH, getPos().add(0, 1, 0), aim, 8);
							playSound(CasinoSounds.BLADE_RUSH, 1.3f, 1f);
						}
					}
				}
			}
			case PEN -> {
				if (tick == 6) {
					playSound(com.trick_pen.registry.ModSounds.PEN_WHIP, 1.5f, 0.7f);
				}
				if (tick >= 10 && tick <= 46 && (tick - 10) % 9 == 0) {
					float turn = random.nextFloat() * 180;
					for (int i = 0; i < 2; i++) {
						Vec3d dir = Vec3d.fromPolar(0, turn + i * 62);
						Marks.place(this, Mark.line(Mark.Look.INK, floor(prey.subtract(dir.multiply(7))), turn + i * 62, 14, 1.0f, 18), power(10), 0.3f);
					}
				}
			}
			case LAUGH -> {
				if (tick == 4) {
					playSound(CasinoSounds.JOKER_LAUGH, 1.8f, 1f);
				}
				if (tick == move.strike && minions() < 4) {
					for (int i = 0; i < 3; i++) {
						Vec3d at = getPos().add(Vec3d.fromPolar(0, getYaw() + 90 + i * 90).multiply(3));
						CasinoMob helper = switch (random.nextInt(4)) {
							case 0 -> new PuppetEntity(CasinoEntities.PUPPET, world);
							case 1 -> new CubeletEntity(CasinoEntities.CUBELET, world);
							case 2 -> new DiceBombEntity(CasinoEntities.DICE_BOMB, world);
							default -> new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world);
						};
						call(world, target, helper, at);
					}
				}
			}
			case BOX -> {
				if (tick == 12) {
					// 상자는 이 자리에 남아 터지고, 조커는 등 뒤에서 나온다
					Marks.place(this, Mark.circle(Mark.Look.BLAST, floor(getPos()), 4.2f, 26), power(14), 1.1f);
					CasinoPackets.fx(world, Fx.SURPRISE, getPos(), getYaw(), 26);
					playSound(CasinoSounds.SURPRISE, 1.4f, 1f);
				}
				if (tick == move.strike) {
					CasinoPackets.fx(world, Fx.CARDS, getPos().add(0, 1.3, 0), 26, 4);
					Vec3d behind = target == null ? home : target.getPos().subtract(Vec3d.fromPolar(0, target.getYaw()).multiply(4.5));
					Vec3d to = floor(behind);
					for (int i = 0; i < 8 && !fits(to); i++) {
						to = around(home, 1, 7);
					}
					if (fits(to)) {
						requestTeleport(to.x, to.y, to.z);
					}
					if (target != null) {
						face(target, 360);
					}
					CasinoPackets.fx(world, Fx.CARDS, getPos().add(0, 1.3, 0), 26, 4);
				}
				if (tick == 32) {
					fan(prey, 2, 9, 8);
				}
			}
			case ENCORE -> encore(tick, prey, world);
			default -> {
			}
		}
	}

	/** 여섯 무기가 둘레를 돌며 한 박자씩 터진다. */
	private void encore(int tick, Vec3d prey, ServerWorld world) {
		if (tick == 4) {
			playSound(CasinoSounds.JOKER_LAUGH, 1.8f, 1.15f);
		}
		if (tick < 24 || tick > 140 || (tick - 24) % 10 != 0) {
			if (tick == 146) {
				Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(getPos()), 7f, 14), power(16), 1.4f);
			}
			return;
		}
		int beat = (tick - 24) / 10;
		Vec3d at = floor(prey);
		switch (beat % 6) {
			case 0 -> Marks.place(this, Mark.circle(Mark.Look.METEOR, at, 3f, 24), power(11), 0.6f);
			case 1 -> {
				fan(prey, 4, 10, 6);
			}
			case 2 -> {
				for (int i = 0; i < 4; i++) {
					Marks.place(this, Mark.circle(Mark.Look.TOWER, floor(prey.add(Vec3d.fromPolar(0, i * 90 + beat * 30).multiply(2.4))), 1.6f, 18), power(8), 0.3f);
				}
			}
			case 3 -> {
				for (int i = 0; i < 3; i++) {
					Marks.place(this, Mark.cone(Mark.Look.BLADE, floor(getPos()), getYaw() + 60 + i * 120, 11, 22f, 18), power(8), 0.5f);
				}
			}
			case 4 -> Marks.place(this, Mark.line(Mark.Look.BLADE, floor(getPos()), yawTo(getPos(), prey), 15, 1.1f, 15), power(10), 0.4f);
			default -> {
				for (int i = 0; i < 3; i++) {
					Vec3d dir = Vec3d.fromPolar(0, i * 60 + beat * 20);
					Marks.place(this, Mark.line(Mark.Look.INK, floor(prey.subtract(dir.multiply(6))), i * 60 + beat * 20, 12, 0.9f, 20), power(9), 0.3f);
				}
			}
		}
	}

	@Override
	protected void loot(DamageSource source, int looting) {
		for (int i = 0; i < 2; i++) {
			dropStack((i == 0 ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(GearRarity.LEGENDARY, random));
		}
		dropStack((random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).cursed(random));
		dropStack(new ItemStack(CasinoItems.JOKER_LACQUER));
		dropBossCard(Skill.JOKER);
		dropTarot();
		dropTarot();
		dropStack(new ItemStack(CasinoItems.JOKER_CARD));
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.DEALER_HURT;
	}
}
