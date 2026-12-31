package lampas2overrides.cluttered.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import lampas2overrides.cluttered.ClutteredChairSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Checks and self-heals both halves of Cluttered's 2-block {@code ArmchairBlock} in {@code useItemOn} so a player
 * cannot double-seat onto an occupied half or stay locked out by a stale {@code OCCUPIED=true} on either half.
 */
@Mixin(
	targets = "net.redchujelly.cluttered.block.multiblock.ArmchairBlock",
	remap = false
)
public abstract class ArmchairBlockMixin {

	@WrapMethod(
		method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;"
			+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
			+ "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"
	)
	private InteractionResult lampas2$checkBothArmchairHalves(ItemStack stack, BlockState state, Level level,
			BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
			Operation<InteractionResult> original) {
		if (player.isShiftKeyDown() || !state.hasProperty(BlockStateProperties.OCCUPIED)) {
			return original.call(stack, state, level, pos, player, hand, hit);
		}
		BlockPos otherHalf = ClutteredChairSupport.getLiveOtherArmchairHalf(level, pos, state);
		BlockState otherHalfState = otherHalf != null ? level.getBlockState(otherHalf) : null;
		boolean otherHalfOccupied = otherHalfState != null
			&& otherHalfState.hasProperty(BlockStateProperties.OCCUPIED)
			&& otherHalfState.getValue(BlockStateProperties.OCCUPIED);
		boolean occupied = state.getValue(BlockStateProperties.OCCUPIED) || otherHalfOccupied;
		if (!occupied) {
			return original.call(stack, state, level, pos, player, hand, hit);
		}
		if (level.isClientSide()) {
			return InteractionResult.PASS;
		}
		if (ClutteredChairSupport.hasMatchingSeatedChair(level, pos, state, null, false)) {
			return InteractionResult.PASS;
		}
		if (state.getValue(BlockStateProperties.OCCUPIED)) {
			state = state.setValue(BlockStateProperties.OCCUPIED, false);
			level.setBlock(pos, state, 2);
		}
		if (otherHalfOccupied) {
			level.setBlock(otherHalf, otherHalfState.setValue(BlockStateProperties.OCCUPIED, false), 2);
		}
		return original.call(stack, state, level, pos, player, hand, hit);
	}
}
