package lampas2overrides.knockoutglide.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import lampas2overrides.knockoutglide.KnockoutGlide;

/**
 * Makes {@code Player.canGlide} (inspected in 26.2) false while Hardcore Revival has the player knocked out. Vanilla reads it
 * in {@code LivingEntity.updateFallFlying}, which clears the fall-flying flag on the server, and in
 * {@code Player.tryToStartFallFlying}, which both sides call before a takeoff.
 */
@Mixin(Player.class)
public abstract class PlayerGlideMixin {

	@Inject(method = "canGlide()Z", at = @At("HEAD"), cancellable = true)
	private void lampas$noGlideWhileKnockedOut(CallbackInfoReturnable<Boolean> cir) {
		if (KnockoutGlide.blocksGlide((Player) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
