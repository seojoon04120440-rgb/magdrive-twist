package com.magdrive_twist.network;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.combat.TwistCombat;
import com.magdrive_twist.item.CubeData;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 클라이언트 수신은 MagDriveTwistClient 가 맡는다. */
public final class ModPackets {
	// C2S
	public static final Identifier TWIST = MagDriveTwistMod.id("twist");
	public static final Identifier CFOP = MagDriveTwistMod.id("cfop");
	public static final Identifier TUNE = MagDriveTwistMod.id("tune");
	// S2C
	public static final Identifier SYNC = MagDriveTwistMod.id("sync");
	public static final Identifier FX = MagDriveTwistMod.id("fx");
	public static final Identifier LOCK = MagDriveTwistMod.id("lock");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 스윙 시작. a = 콤보, b = 간격 틱 */
		SWING,
		/** 타격. a = 히트스톱, b = 콤보. points = 맞은 자리 */
		HIT,
		/** 자석 견인. points = 끌려오는 대상 */
		PULL,
		/** 엣지 반발 펄스 */
		PULSE,
		/** 군집 결속. points = 묶인 대상 */
		BIND,
		/** 실크 연쇄. points = 순서대로 이어지는 자리 */
		CHAIN,
		CFOP_START, CFOP_CROSS, CFOP_PAIR, CFOP_RING, CFOP_PERMUTE, CFOP_BURST, CFOP_CANCEL,
		LOOK_AHEAD, CHARGED,
		/** 카드 함정이 자석 말뚝이 됨. pos = 중심, a = 틱, b = 반경, points = 말뚝 */
		ANCHOR;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(TWIST, (server, player, handler, buf, sender) ->
				server.execute(() -> TwistCombat.twist(player)));
		ServerPlayNetworking.registerGlobalReceiver(CFOP, (server, player, handler, buf, sender) ->
				server.execute(() -> TwistCombat.startCfop(player)));
		ServerPlayNetworking.registerGlobalReceiver(TUNE, (server, player, handler, buf, sender) -> {
			CubeData wanted = new CubeData();
			wanted.readTuning(buf);
			server.execute(() -> TwistCombat.tune(player, wanted));
		});
	}

	/** 큐브 상태 전체를 보낸다. onlyTo 가 null 이면 본인과 주변 모두에게. */
	public static void sendSync(ServerPlayerEntity owner, ServerPlayerEntity onlyTo, CubeData data) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(owner.getId());
		data.writeAll(buf);
		if (onlyTo != null) {
			ServerPlayNetworking.send(onlyTo, SYNC, buf);
		} else {
			broadcast(owner, SYNC, buf, true);
		}
	}

	/** @param toSelf 본인에게도 보낼지. 내 스윙은 내 화면에서 먼저 재생하므로 보내지 않는다. */
	public static void sendFx(ServerPlayerEntity owner, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeVarInt(owner.getId());
		buf.writeDouble(pos.x);
		buf.writeDouble(pos.y);
		buf.writeDouble(pos.z);
		buf.writeFloat(owner.getYaw());
		buf.writeFloat(owner.getPitch());
		buf.writeFloat(a);
		buf.writeFloat(b);
		int count = Math.min(points.size(), 32);
		buf.writeByte(count);
		for (int i = 0; i < count; i++) {
			Vec3d p = points.get(i).subtract(pos);
			buf.writeFloat((float) p.x);
			buf.writeFloat((float) p.y);
			buf.writeFloat((float) p.z);
		}
		broadcast(owner, FX, buf, toSelf);
	}

	/** 자석에 고정된 몹들. 클라이언트가 발밑에 고정 표시를 그린다. */
	public static void sendLock(ServerPlayerEntity owner, List<LivingEntity> targets, int ticks) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(ticks);
		buf.writeVarInt(targets.size());
		for (LivingEntity target : targets) {
			buf.writeVarInt(target.getId());
		}
		broadcast(owner, LOCK, buf, true);
	}

	private static void broadcast(ServerPlayerEntity owner, Identifier id, PacketByteBuf buf, boolean toSelf) {
		for (ServerPlayerEntity other : PlayerLookup.tracking(owner)) {
			if (other != owner) {
				ServerPlayNetworking.send(other, id, PacketByteBufs.copy(buf));
			}
		}
		if (toSelf && owner.networkHandler != null) {
			ServerPlayNetworking.send(owner, id, buf);
		}
	}
}
