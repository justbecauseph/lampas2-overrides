package lampas2overrides.cluttered;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Permission and block-safety checks for Cluttered's {@code HandDrillItem#useOn} and {@code GarlandBlock#useItemOn}.
 *
 * <p>Upstream calls {@code Level#setBlock} directly without checking {@link Player#mayBuild()},
 * {@link Level#mayInteract(Player, BlockPos)}, {@link Player#mayUseItemAt}, or block breakability/structure, allowing
 * Adventure-mode players or players inside spawn protection to rotate arbitrary blocks or cycle garland offsets and
 * corrupt multi-block vanilla structures (doors, beds, double-height blocks, attached stems, extended pistons),
 * wall-mounted blocks with no valid adjacent face, or non-Cluttered block entities.
 */
public final class ClutteredHandDrillGuard {

	private static final String BRACKET_BLOCK_CLASS = "net.redchujelly.cluttered.block.custom.BracketBlock";
	private static final String MULTIBLOCK_PLACER_CLASS = "net.redchujelly.cluttered.block.multiblock.MultiblockPlacer";

	private ClutteredHandDrillGuard() {
	}

	public static boolean canModifyBlock(Level level, BlockPos pos, Player player, BlockState state,
			Direction clickedFace, ItemStack stack) {
		if (player == null || !player.mayBuild()) {
			return false;
		}
		if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, clickedFace, stack)) {
			return false;
		}
		return state.getDestroySpeed(level, pos) >= 0.0F;
	}

	public static boolean canUseOn(Level level, BlockPos pos, Player player, BlockState state,
			Direction clickedFace, ItemStack stack) {
		if (!canModifyBlock(level, pos, player, state, clickedFace, stack)) {
			return false;
		}
		if (player.isCrouching()) {
			if (!canCrouchRotate(state)) {
				return false;
			}
			if (!isSpecialCrouchBlock(state.getBlock())) {
				if (state.hasProperty(BlockStateProperties.FACING)
						&& nextSurvivingFacingState(state, level, pos) == null) {
					return false;
				}
				if (!state.hasProperty(BlockStateProperties.FACING)
						&& !state.hasProperty(BlockStateProperties.AXIS)
						&& state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
						&& nextSurvivingHorizontalFacingState(state, level, pos) == null) {
					return false;
				}
			}
		}
		return true;
	}

	public static boolean canCrouchRotate(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof DoorBlock
				|| block instanceof PistonHeadBlock
				|| block instanceof MovingPistonBlock
				|| block instanceof AttachedStemBlock
				|| block instanceof BigDripleafStemBlock) {
			return false;
		}
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				|| state.hasProperty(BlockStateProperties.BED_PART)) {
			return false;
		}
		if (block instanceof PistonBaseBlock
				&& state.hasProperty(PistonBaseBlock.EXTENDED)
				&& state.getValue(PistonBaseBlock.EXTENDED)) {
			return false;
		}
		if (state.hasBlockEntity() && !ClutteredMixinPlugin.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
			return false;
		}
		return true;
	}

	public static BlockState nextSurvivingFacingState(BlockState state, Level level, BlockPos pos) {
		Direction facing = state.getValue(BlockStateProperties.FACING);
		for (int i = 0; i < 6; i++) {
			if (facing == Direction.WEST) {
				facing = Direction.UP;
			} else if (facing == Direction.UP) {
				facing = facing.getOpposite();
			} else if (facing == Direction.DOWN) {
				facing = Direction.NORTH;
			} else {
				facing = facing.getClockWise();
			}
			BlockState candidate = state.setValue(BlockStateProperties.FACING, facing);
			if (candidate != state && candidate.canSurvive(level, pos)) {
				return candidate;
			}
		}
		return null;
	}

	public static BlockState nextSurvivingHorizontalFacingState(BlockState state, Level level, BlockPos pos) {
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		for (int i = 0; i < 4; i++) {
			facing = facing.getClockWise();
			BlockState candidate = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
			if (candidate != state && candidate.canSurvive(level, pos)) {
				return candidate;
			}
		}
		return null;
	}

	private static boolean isSpecialCrouchBlock(Block block) {
		for (Class<?> cls = block.getClass(); cls != null; cls = cls.getSuperclass()) {
			String name = cls.getName();
			if (BRACKET_BLOCK_CLASS.equals(name) || MULTIBLOCK_PLACER_CLASS.equals(name)) {
				return true;
			}
		}
		return false;
	}
}
