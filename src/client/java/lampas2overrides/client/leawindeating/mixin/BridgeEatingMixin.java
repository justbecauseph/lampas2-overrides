package lampas2overrides.client.leawindeating.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import lampas2overrides.client.leawindeating.LeawindConsumableCheck;
import net.minecraft.client.player.LocalPlayer;

/**
 * Expands Leawind's Third Person {@code 3.0.3-beta+fabric-26.2}'s {@code Bridge#isEating(LocalPlayer)} so drinking
 * potions, milk buckets, ominous bottles, honey bottles, and custom {@code DataComponents.CONSUMABLE} items also
 * respect {@code doNotRotateWhenEating}.
 * <p>
 * Upstream checks only {@code player.isUsingItem() && player.getUseItem().get(DataComponents.FOOD) != null}. Because
 * drinkables and custom elixirs carry {@code DataComponents.CONSUMABLE} without {@code DataComponents.FOOD},
 * {@code MinecraftSchedulingIntegration#schedulePlayerRotation} and {@code #beforeInteraction} treat drinking as a
 * world interaction and snap the player's back toward the camera hit target instead of holding their facing.
 */
@Mixin(targets = "io.github.leawind.thirdperson.internal.bridge.Bridge", remap = false)
public abstract class BridgeEatingMixin {

	@Inject(method = "isEating(Lnet/minecraft/client/player/LocalPlayer;)Z", at = @At("HEAD"), cancellable = true)
	private static void lampas2$treatConsumablesAsEating(LocalPlayer player, CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(LeawindConsumableCheck.isConsuming(player));
	}
}
