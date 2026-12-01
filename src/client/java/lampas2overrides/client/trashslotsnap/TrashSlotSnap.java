package lampas2overrides.client.trashslotsnap;

import java.util.Optional;

import net.blay09.mods.trashslot.api.layout.Snap;
import net.blay09.mods.trashslot.api.layout.SnapCoordinateProvider;
import net.blay09.mods.trashslot.api.layout.TrashContainerLayout;
import net.blay09.mods.trashslot.api.layout.TrashSlotContainerContext;
import net.blay09.mods.trashslot.client.ContainerSettings;
import net.minecraft.resources.Identifier;

/**
 * Resolves the trash slot's position from its saved snap against the screen as it is now. TrashSlot 26.2.0.3 saves the
 * slot as an offset from the screen's top-left corner, once per menu type, and only re-reads the snap while the player
 * drags the slot. A menu type whose screen changes size, such as Traveler's Backpack's backpack screen, then draws the
 * slot at the old offset. Each method returns the saved absolute coordinate unchanged when there is nothing to resolve.
 */
public final class TrashSlotSnap {

	private TrashSlotSnap() {
	}

	public static int resolveX(TrashContainerLayout layout, TrashSlotContainerContext context, ContainerSettings settings,
		int saved) {
		return savedSnap(layout, context, settings).map(snap -> coordinate(snap.x(), context, saved)).orElse(saved);
	}

	public static int resolveY(TrashContainerLayout layout, TrashSlotContainerContext context, ContainerSettings settings,
		int saved) {
		return savedSnap(layout, context, settings).map(snap -> coordinate(snap.y(), context, saved)).orElse(saved);
	}

	/** The snap the settings name, if the layout still offers it. A slot placed freely with Shift held names none. */
	static Optional<Snap> savedSnap(TrashContainerLayout layout, TrashSlotContainerContext context,
		ContainerSettings settings) {
		if (layout == null || context == null || settings == null) {
			return Optional.empty();
		}
		Identifier id = settings.getSnap();
		if (id == null) {
			return Optional.empty();
		}
		return layout.getSnap(context, id);
	}

	/**
	 * A fixed provider gives its coordinate for the current screen. A range keeps the saved coordinate along the edge,
	 * clamped into the range as it is now; TrashSlot's own {@code Range#get} returns nothing for a coordinate outside it.
	 */
	static int coordinate(Optional<SnapCoordinateProvider> axis, TrashSlotContainerContext context, int saved) {
		if (axis.isEmpty()) {
			return saved;
		}
		if (axis.get() instanceof SnapCoordinateProvider.Range range) {
			Optional<Integer> from = range.from().get(context, saved);
			Optional<Integer> to = range.to().get(context, saved);
			if (from.isEmpty() || to.isEmpty()) {
				return saved;
			}
			int low = Math.min(from.get(), to.get());
			int high = Math.max(from.get(), to.get());
			return Math.clamp(saved, low, high);
		}
		return axis.get().get(context, saved).orElse(saved);
	}
}
