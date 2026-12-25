package com.trick_casino.client.render;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

/** 벽 뒤에 완전히 가려진 몹은 그리지 않는다. 몇 틱에 한 번만 확인하고 그동안은 지난 결과를 쓴다. */
final class Sight {
	private static final int EVERY = 4;
	private static final Map<Entity, Look> LOOKS = new WeakHashMap<>();

	private static final class Look {
		int next;
		boolean seen = true;
	}

	private Sight() {
	}

	static boolean seen(Entity entity) {
		Look look = LOOKS.computeIfAbsent(entity, e -> new Look());
		if (entity.age >= look.next || look.next - entity.age > EVERY) {
			look.seen = check(entity);
			look.next = entity.age + EVERY;
		}
		return look.seen;
	}

	private static boolean check(Entity entity) {
		Vec3d eye = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
		// 걷다가 모퉁이에서 갑자기 나타나지 않게 넉넉한 상자로 본다
		Box box = entity.getBoundingBox().expand(0.8, 0.4, 0.8);
		if (box.getCenter().squaredDistanceTo(eye) < 36 || clear(entity, eye, box.getCenter())) {
			return true;
		}
		for (int i = 0; i < 8; i++) {
			if (clear(entity, eye, new Vec3d((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY + 0.5 : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ))) {
				return true;
			}
		}
		return false;
	}

	/** 두 점 사이에 속이 꽉 찬 불투명한 블록이 없는가. 유리와 난간, 가구는 가리지 않는다. */
	private static boolean clear(Entity entity, Vec3d from, Vec3d to) {
		return BlockView.raycast(from, to, entity.getWorld(), (world, pos) -> {
			BlockState state = world.getBlockState(pos);
			return state.isOpaqueFullCube(world, pos) ? Boolean.FALSE : null;
		}, world -> Boolean.TRUE);
	}
}
