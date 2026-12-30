package lampas2overrides.cluttered.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.cluttered.ClutteredHandDrillGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Guards Cluttered's {@code HandDrillItem#useOn} so players cannot rotate or swap blocks in Adventure mode, inside
 * spawn protection, on unbreakable blocks, or on structural/non-Cluttered block entities.
 */
@Mixin(
	targets = "net.redchujelly.cluttered.item.HandDrillItem",
	remap = false
)
public abstract class HandDrillItemMixin {

	@Inject(
		method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
		at = @At("HEAD"),
		cancellable = true
	)
	private void lampas2$guardHandDrillUse(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!ClutteredHandDrillGuard.canUseOn(
				level, pos, context.getPlayer(), state, context.getClickedFace(), context.getItemInHand())) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
