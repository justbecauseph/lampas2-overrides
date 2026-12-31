package lampas2overrides.cluttered;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;

/**
 * Shared runtime helpers for Cluttered chair blocks and {@code ChairEntity} without compiling against Cluttered.
 */
public final class ClutteredChairSupport {

	public static final String CHAIR_BLOCK_CLASS = "net.redchujelly.cluttered.block.custom.furniture.ChairBlock";
	public static final String MULTIBLOCK_CHAIR_CLASS = "net.redchujelly.cluttered.block.multiblock.MultiblockChair";
	public static final String ARMCHAIR_BLOCK_CLASS = "net.redchujelly.cluttered.block.multiblock.ArmchairBlock";

	private ClutteredChairSupport() {
	}

	public static boolean isChairState(BlockState state) {
		Block block = state.getBlock();
		return (isInstanceOf(block, CHAIR_BLOCK_CLASS) || isInstanceOf(block, MULTIBLOCK_CHAIR_CLASS))
			&& state.hasProperty(BlockStateProperties.OCCUPIED);
	}

	public static boolean isArmchairBlock(Block block) {
		return isInstanceOf(block, ARMCHAIR_BLOCK_CLASS);
	}

	public static BlockPos getOtherArmchairHalfPos(BlockState state, BlockPos pos) {
		if (!isArmchairBlock(state.getBlock()) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			return null;
		}
		int part = getMultiblockPartValue(state);
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		if (facing == Direction.NORTH) {
			return part == 1 ? pos.east() : pos.west();
		}
		if (facing == Direction.EAST) {
			return part == 1 ? pos.south() : pos.north();
		}
		if (facing == Direction.SOUTH) {
			return part == 1 ? pos.west() : pos.east();
		}
		return part == 1 ? pos.north() : pos.south();
	}

	public static BlockPos getLiveOtherArmchairHalf(Level level, BlockPos pos, BlockState state) {
		BlockPos otherHalf = getOtherArmchairHalfPos(state, pos);
		if (otherHalf != null && level.getBlockState(otherHalf).is(state.getBlock())) {
			return otherHalf;
		}
		return null;
	}

	public static boolean hasMatchingSeatedChair(Level level, BlockPos pos, BlockState state,
			Entity exclude, boolean requireHigherPriority) {
		BlockPos otherHalf = getLiveOtherArmchairHalf(level, pos, state);
		AABB searchBox = otherHalf != null
			? new AABB(pos).minmax(new AABB(otherHalf)).inflate(0.0, 1.5, 0.0)
			: new AABB(pos).inflate(0.0, 1.5, 0.0);
		return !level.getEntitiesOfClass(
			Entity.class,
			searchBox,
			entity -> entity != exclude
				&& !entity.isRemoved()
				&& entity.isVehicle()
				&& entity instanceof ClutteredChairSeat seat
				&& matchesChairPos(seat.lampas2$getChairPos(), pos, otherHalf)
				&& (!requireHigherPriority
					|| exclude == null
					|| entity.tickCount > exclude.tickCount
					|| (entity.tickCount == exclude.tickCount && entity.getId() < exclude.getId()))
		).isEmpty();
	}

	public static boolean matchesChairPos(BlockPos seatPos, BlockPos pos, BlockPos otherHalf) {
		return pos.equals(seatPos) || (otherHalf != null && otherHalf.equals(seatPos));
	}

	private static int getMultiblockPartValue(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if ("part".equals(property.getName()) && property instanceof IntegerProperty intProp) {
				return state.getValue(intProp);
			}
		}
		return 1;
	}

	private static boolean isInstanceOf(Object obj, String className) {
		for (Class<?> cls = obj.getClass(); cls != null; cls = cls.getSuperclass()) {
			if (className.equals(cls.getName())) {
				return true;
			}
		}
		return false;
	}
}
