package lampas2overrides.cluttered.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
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
 * Self-heals stale {@code OCCUPIED=true} state on Cluttered's {@code ChairBlock} and {@code MultiblockChair} when a
 * server crash or external entity removal leaves the block marked occupied with no live seated {@code ChairEntity}.
 * Wraps {@code useItemOn} so the stale flag is cleared before the occupied check runs, letting the player sit on the
 * first click without breaking the chair.
 */
@Mixin(
	targets = {
		"net.redchujelly.cluttered.block.custom.furniture.ChairBlock",
		"net.redchujelly.cluttered.block.multiblock.MultiblockChair"
	},
	remap = false
)
public abstract class ChairBlockMixin {

	private static final String CHAIR_ENTITY_CLASS = "net.redchujelly.cluttered.entity.ChairEntity";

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
			AABB searchBox = new AABB(pos).inflate(0.5, 1.5, 0.5);
			boolean hasSeatedChair = !level.getEntitiesOfClass(
				Entity.class,
				searchBox,
				entity -> entity.isVehicle() && CHAIR_ENTITY_CLASS.equals(entity.getClass().getName())
			).isEmpty();
			if (!hasSeatedChair) {
				state = state.setValue(BlockStateProperties.OCCUPIED, false);
				level.setBlock(pos, state, 2);
			}
		}
		return original.call(stack, state, level, pos, player, hand, hit);
	}
}
