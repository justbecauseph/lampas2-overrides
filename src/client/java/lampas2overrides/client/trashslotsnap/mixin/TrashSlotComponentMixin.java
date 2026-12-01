package lampas2overrides.client.trashslotsnap.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import lampas2overrides.client.trashslotsnap.TrashSlotSnap;
import net.blay09.mods.trashslot.api.layout.TrashContainerLayout;
import net.blay09.mods.trashslot.api.layout.TrashSlotContainerContext;
import net.blay09.mods.trashslot.client.ContainerSettings;
import net.blay09.mods.trashslot.client.gui.TrashSlotComponent;

/**
 * TrashSlot 26.2.0.3 reads the slot position only through {@code getAbsoluteSlotX} and {@code getAbsoluteSlotY}: drawing,
 * hit-testing, the drag start and {@code getRectangle} all call them. Each returns the saved offset plus the screen's
 * current {@code leftPos}/{@code topPos}. This replaces that value with the saved snap's position on the current screen,
 * so a screen that changed size since the snap was saved still draws the slot on its edge.
 */
@Mixin(value = TrashSlotComponent.class, remap = false)
abstract class TrashSlotComponentMixin {

	@Shadow
	@Final
	private TrashContainerLayout layout;

	@Shadow
	@Final
	private ContainerSettings settings;

	@Shadow
	@Final
	private TrashSlotContainerContext context;

	@ModifyReturnValue(method = "getAbsoluteSlotX", at = @At("RETURN"))
	private int lampas2$resolveSnapX(int saved) {
		return TrashSlotSnap.resolveX(layout, context, settings, saved);
	}

	@ModifyReturnValue(method = "getAbsoluteSlotY", at = @At("RETURN"))
	private int lampas2$resolveSnapY(int saved) {
		return TrashSlotSnap.resolveY(layout, context, settings, saved);
	}
}
