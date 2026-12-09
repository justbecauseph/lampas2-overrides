package lampas2overrides.quickcraftcursor.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Holds the cursor item sync back while a quick-craft drag is in progress. Between a quick-craft start packet and its end
 * packet the menu's {@code quickcraftStatus} is 1. The cursor item is not sent to the client then, because a correction sent
 * for the start or add-slot packet reaches the client after it has predicted the placement and leaves the item on its cursor.
 * The end packet, or any other click, which resets the drag, compares the cursor again.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

	@Shadow
	private int quickcraftStatus;

	@Inject(method = "synchronizeCarriedToRemote", at = @At("HEAD"), cancellable = true)
	private void lampas2$holdCursorSyncDuringQuickCraft(CallbackInfo ci) {
		if (this.quickcraftStatus == 1) {
			ci.cancel();
		}
	}
}
