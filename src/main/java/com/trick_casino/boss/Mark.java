package com.trick_casino.boss;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;

/**
 * 바닥 예고 하나. ticks 뒤에 그 자리가 맞는다.
 *
 * @param size 원의 반지름 · 부채꼴의 반지름 · 줄의 길이
 * @param wide 부채꼴의 반각(도) · 줄의 반폭
 * @param mine 플레이어가 깐 것. 몹이 맞고, 다른 색으로 보인다
 */
public record Mark(Shape shape, Look look, Vec3d at, float yaw, float size, float wide, int ticks, boolean mine) {
	public enum Shape {
		CIRCLE, CONE, LINE
	}

	/** 예고가 끝날 때 무엇이 오는가. */
	public enum Look {
		/** 큰 카드가 꽂힌다. */
		CARD,
		/** 거대한 칩이 떨어진다. */
		CHIP,
		/** 바닥이 큐브처럼 돌며 솟는다. */
		CUBE,
		/** 칼날이 지나간다. */
		BLADE,
		/** 땅을 내리친다. */
		SLAM,
		/** 터진다. */
		BLAST,
		/** 판정 없이 방향만 알린다. */
		AIM,
		/** 맨얼굴 딜러의 큰 손이 내리친다. */
		HAND,
		/** 보랏빛 기운이 솟는다. 룰렛 바닥과 줄. */
		VOID,
		/** 금괴가 쏟아진다. */
		GOLD,
		/** 여행 가방이 떨어진다. */
		LUGGAGE,
		/** 유령 기관차가 지나간다. */
		TRAIN,
		/** 큐브 유성이 떨어진다. */
		METEOR,
		/** 칩 기둥이 솟는다. */
		TOWER,
		/** 잉크 획이 가시처럼 솟는다. */
		INK
	}

	public Mark(Shape shape, Look look, Vec3d at, float yaw, float size, float wide, int ticks) {
		this(shape, look, at, yaw, size, wide, ticks, false);
	}

	public Mark byPlayer() {
		return new Mark(shape, look, at, yaw, size, wide, ticks, true);
	}

	public static Mark circle(Look look, Vec3d at, float radius, int ticks) {
		return new Mark(Shape.CIRCLE, look, at, 0, radius, 0, ticks);
	}

	public static Mark cone(Look look, Vec3d at, float yaw, float radius, float half, int ticks) {
		return new Mark(Shape.CONE, look, at, yaw, radius, half, ticks);
	}

	public static Mark line(Look look, Vec3d at, float yaw, float length, float half, int ticks) {
		return new Mark(Shape.LINE, look, at, yaw, length, half, ticks);
	}

	/** 몸 반지름 r 인 대상이 걸치는가. 높이는 넉넉히 보지만 위층까지 닿지는 않는다. */
	public boolean covers(Vec3d p, float r) {
		double dx = p.x - at.x, dz = p.z - at.z, dy = p.y - at.y;
		if (dy < -2.0 || dy > 2.6) {
			return false;
		}
		double d = Math.sqrt(dx * dx + dz * dz);
		if (shape == Shape.CIRCLE) {
			return d <= size + r * 0.6;
		}
		Vec3d f = Vec3d.fromPolar(0, yaw);
		double along = dx * f.x + dz * f.z, side = Math.abs(dx * f.z - dz * f.x);
		if (shape == Shape.LINE) {
			return along >= -r && along <= size + r && side <= wide + r * 0.6;
		}
		return d <= size + r * 0.6 && (d < 0.6 || Math.toDegrees(Math.atan2(side, along)) <= wide + Math.toDegrees(Math.atan2(r * 0.6, d)));
	}

	public void write(PacketByteBuf buf) {
		buf.writeEnumConstant(shape);
		buf.writeEnumConstant(look);
		buf.writeDouble(at.x);
		buf.writeDouble(at.y);
		buf.writeDouble(at.z);
		buf.writeFloat(yaw);
		buf.writeFloat(size);
		buf.writeFloat(wide);
		buf.writeVarInt(ticks);
		buf.writeBoolean(mine);
	}

	public static Mark read(PacketByteBuf buf) {
		return new Mark(buf.readEnumConstant(Shape.class), buf.readEnumConstant(Look.class), new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readBoolean());
	}
}
