package lampas2overrides.cluttered.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import lampas2overrides.cluttered.ClutteredChairSeat;
import lampas2overrides.cluttered.ClutteredChairSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Self-heals stale {@code OCCUPIED=true} state on Cluttered's {@code ChairBlock} and {@code MultiblockChair} using
 * exact {@code chairPos} matching, and replaces {@code affectNeighborsAfterRemoval}'s block-only AABB search with an
 * exact {@code chairPos}-filtered search (covering both halves on {@code ArmchairBlock}, which inherits
 * {@code MultiblockChair#affectNeighborsAfterRemoval}).
 */
@Mixin(
	targets = {
		"net.redchujelly.cluttered.block.custom.furniture.ChairBlock",
		"net.redchujelly.cluttered.block.multiblock.MultiblockChair"
	},
	remap = false
)
public abstract class ChairBlockMixin {

	@WrapMethod(
		method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;"
			+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
			+ "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"
	)
	private InteractionResult lampas2$clearStaleOccupiedChair(ItemStack stack, BlockState state, Level level,
			BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
			Operation<InteractionResult> original) {
		if (!level.isClientSide()
				&& !player.isShiftKeyDown()
				&& state.hasProperty(BlockStateProperties.OCCUPIED)
				&& state.getValue(BlockStateProperties.OCCUPIED)) {
			boolean hasSeatedChair = ClutteredChairSupport.hasMatchingSeatedChair(level, pos, state, null, false);
			if (!hasSeatedChair) {
				state = state.setValue(BlockStateProperties.OCCUPIED, false);
				level.setBlock(pos, state, 2);
			}
		}
		return original.call(stack, state, level, pos, player, hand, hit);
	}

	@Inject(
		method = "affectNeighborsAfterRemoval(Lnet/minecraft/world/level/block/state/BlockState;"
			+ "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Z)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void lampas2$killOwnedChairEntitiesOnRemoval(BlockState state, ServerLevel level, BlockPos pos,
			boolean movedByPiston, CallbackInfo ci) {
		BlockPos otherHalf = ClutteredChairSupport.getOtherArmchairHalfPos(state, pos);
		AABB searchBox = otherHalf != null
			? new AABB(pos).minmax(new AABB(otherHalf)).inflate(0.0, 1.5, 0.0)
			: new AABB(pos).inflate(0.0, 1.5, 0.0);
		List<Entity> chairEntities = level.getEntitiesOfClass(
			Entity.class,
			searchBox,
			entity -> entity instanceof ClutteredChairSeat seat
				&& ClutteredChairSupport.matchesChairPos(seat.lampas2$getChairPos(), pos, otherHalf)
		);
		for (Entity chair : chairEntities) {
			chair.kill(level);
		}
		ci.cancel();
	}
}
