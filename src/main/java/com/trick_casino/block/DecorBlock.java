package com.trick_casino.block;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/** 카지노의 건축 조각과 가구. 모양은 화면 쪽의 Decor 가 빚고, 여기는 방향과 부딪히는 모양만 정한다. */
public class DecorBlock extends Block {
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
	/** 이름 (화면 쪽 Decor 의 이름과 같다). */
	public final String name;
	private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
	private final boolean solid;

	/** @param boxes 북쪽을 볼 때의 상자들 {x0, y0, z0, x1, y1, z1} (1/16 칸). 비었으면 지나갈 수 있다 */
	public DecorBlock(String name, Settings settings, List<double[]> boxes, boolean solid) {
		super(settings);
		this.name = name;
		this.solid = solid;
		for (Direction facing : Direction.Type.HORIZONTAL) {
			VoxelShape shape = VoxelShapes.empty();
			for (double[] b : boxes) {
				double[] r = turn(b, facing);
				shape = VoxelShapes.union(shape, VoxelShapes.cuboid(r[0] / 16, r[1] / 16, r[2] / 16, r[3] / 16, r[4] / 16, r[5] / 16));
			}
			shapes.put(facing, shape);
		}
		setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
	}

	private static double[] turn(double[] b, Direction facing) {
		return switch (facing) {
			case EAST -> new double[] {16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]};
			case SOUTH -> new double[] {16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]};
			case WEST -> new double[] {b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]};
			default -> b;
		};
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext context) {
		return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	public BlockState rotate(BlockState state, BlockRotation rotation) {
		return state.with(FACING, rotation.rotate(state.get(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, BlockMirror mirror) {
		return state.rotate(mirror.getRotation(state.get(FACING)));
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		VoxelShape shape = shapes.get(state.get(FACING));
		return shape.isEmpty() ? VoxelShapes.cuboid(0.2, 0, 0.2, 0.8, 0.8, 0.8) : shape;
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return solid ? shapes.get(state.get(FACING)) : VoxelShapes.empty();
	}

	@Override
	public VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
		return VoxelShapes.empty();
	}

	@Override
	public float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
		return 1f;
	}

	@Override
	public boolean isTransparent(BlockState state, BlockView world, BlockPos pos) {
		return true;
	}

	@Override
	public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
		return !solid;
	}

	/** 블록 엔티티가 있는 조각이 쓰는 도우미. */
	protected static boolean isClient(BlockEntity entity) {
		return entity.getWorld() != null && entity.getWorld().isClient;
	}
}
