package lampas2overrides.cluttered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.cluttered.ClutteredHandDrillGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Guards Cluttered's {@code GarlandBlock#useItemOn} hand-drill offset cycling with the same build/interact/unbreakable
 * checks enforced on {@code HandDrillItem#useOn}.
 */
@Mixin(
	targets = "net.redchujelly.cluttered.block.custom.furniture.GarlandBlock",
	remap = false
)
public abstract class GarlandBlockMixin {

	private static final Identifier HAND_DRILL_ID = Identifier.fromNamespaceAndPath("cluttered", "hand_drill");

	@Inject(
		method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;"
			+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
			+ "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
		at = @At("HEAD"),
		cancellable = true
	)
	private void lampas2$guardGarlandHandDrill(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (player != null
				&& !player.isCrouching()
				&& HAND_DRILL_ID.equals(BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()))
				&& !ClutteredHandDrillGuard.canModifyBlock(level, pos, player, state, hit.getDirection(), stack)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
