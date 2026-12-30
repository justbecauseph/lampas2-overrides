package lampas2overrides.cluttered;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Permission and block-safety checks for Cluttered's {@code HandDrillItem#useOn}.
 *
 * <p>Upstream calls {@code Level#setBlock} directly without checking {@link Player#mayBuild()},
 * {@link Level#mayInteract(Player, BlockPos)}, {@link Player#mayUseItemAt}, or block breakability/structure, allowing
 * Adventure-mode players or players inside spawn protection to rotate arbitrary blocks and corrupt multi-block
 * vanilla structures (double chests, doors, extended pistons) or non-Cluttered block entities.
 */
public final class ClutteredHandDrillGuard {

	private ClutteredHandDrillGuard() {
	}

	public static boolean canUseOn(Level level, BlockPos pos, Player player, BlockState state,
			Direction clickedFace, ItemStack stack) {
		if (player == null) {
			return false;
		}
		if (!player.mayBuild()) {
			return false;
		}
		if (!level.mayInteract(player, pos)) {
			return false;
		}
		if (!player.mayUseItemAt(pos, clickedFace, stack)) {
			return false;
		}
		if (state.getDestroySpeed(level, pos) < 0.0F) {
			return false;
		}
		if (player.isCrouching() && !canCrouchRotate(state)) {
			return false;
		}
		return true;
	}

	static boolean canCrouchRotate(BlockState state) {
		Block block = state.getBlock();
		if (block instanceof DoorBlock || block instanceof PistonHeadBlock || block instanceof MovingPistonBlock) {
			return false;
		}
		if (block instanceof PistonBaseBlock
				&& state.hasProperty(PistonBaseBlock.EXTENDED)
				&& state.getValue(PistonBaseBlock.EXTENDED)) {
			return false;
		}
		if (block instanceof ChestBlock
				&& state.hasProperty(ChestBlock.TYPE)
				&& state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			return false;
		}
		if (state.hasBlockEntity() && !ClutteredMixinPlugin.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
			return false;
		}
		return true;
	}
}
