package lampas2overrides.client.trashslotsnap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import net.blay09.mods.trashslot.api.layout.Snap;
import net.blay09.mods.trashslot.api.layout.SlotVisual;
import net.blay09.mods.trashslot.api.layout.SnapCoordinateProvider;
import net.blay09.mods.trashslot.api.layout.TrashContainerLayout;
import net.blay09.mods.trashslot.api.layout.TrashSlotAvailability;
import net.blay09.mods.trashslot.api.layout.TrashSlotContainerContext;
import net.blay09.mods.trashslot.client.ContainerSettings;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;

/**
 * Runs {@link TrashSlotSnap} against TrashSlot 26.2.0.3's own snap providers. The rect and snaps mirror Traveler's Backpack's
 * {@code backpack_extended} layout: {@code bottom_right} is {@code right(extended_bottom) - 24}, {@code bottom(extended_bottom)
 * - 1}, and {@code bottom} ranges from {@code left + 12} to {@code right - 28}. The layout and context are test doubles; the
 * providers, {@link Snap} and {@link ContainerSettings} are the real TrashSlot classes.
 */
class TrashSlotSnapTest {

	private static final Identifier RECT = Identifier.fromNamespaceAndPath("travelersbackpack", "extended_bottom");
	private static final Identifier BOTTOM_RIGHT = Identifier.withDefaultNamespace("bottom_right");
	private static final Identifier BOTTOM = Identifier.withDefaultNamespace("bottom");
	private static final Identifier RIGHT_ONLY = Identifier.withDefaultNamespace("right_only");

	private static final Snap BOTTOM_RIGHT_SNAP = new Snap(
		Optional.of(new SnapCoordinateProvider.Right(RECT, -24)),
		Optional.of(new SnapCoordinateProvider.Bottom(RECT, -1)),
		SlotVisual.DEFAULT);
	private static final Snap BOTTOM_SNAP = new Snap(
		Optional.of(new SnapCoordinateProvider.Range(
			new SnapCoordinateProvider.Left(RECT, 12),
			new SnapCoordinateProvider.Right(RECT, -28))),
		Optional.of(new SnapCoordinateProvider.Bottom(RECT, -1)),
		SlotVisual.DEFAULT);
	/** A snap that fixes only x, so y keeps the saved value. */
	private static final Snap RIGHT_ONLY_SNAP = new Snap(
		Optional.of(new SnapCoordinateProvider.Right(RECT, -24)),
		Optional.empty(),
		SlotVisual.DEFAULT);

	@Test
	void fixedSnapFollowsTheRectWhenTheScreenGrows() {
		// Saved on a 3-row backpack: the rect was (122, 143, 176, 89), so bottom_right was (274, 231).
		// The same menu type now opens a 7-row backpack, whose player-inventory rect sits 72 pixels lower.
		Context context = context(new Rect2i(122, 215, 176, 89));
		ContainerSettings settings = settings(BOTTOM_RIGHT, 274 - 122, 231 - 143);

		assertEquals(274, TrashSlotSnap.resolveX(LAYOUT, context, settings, 274));
		assertEquals(303, TrashSlotSnap.resolveY(LAYOUT, context, settings, 231));
	}

	@Test
	void fixedSnapFollowsTheRectWhenTheScreenWidens() {
		// Tanks shown add 22 pixels on each side; the rect moves right by 22 and keeps its width.
		Context context = context(new Rect2i(144, 143, 176, 89));
		ContainerSettings settings = settings(BOTTOM_RIGHT, 152, 88);

		assertEquals(296, TrashSlotSnap.resolveX(LAYOUT, context, settings, 274));
		assertEquals(231, TrashSlotSnap.resolveY(LAYOUT, context, settings, 231));
	}

	@Test
	void rangeKeepsTheSavedPositionAlongTheEdge() {
		Context context = context(new Rect2i(122, 215, 176, 89));
		ContainerSettings settings = settings(BOTTOM, 60, 88);

		// Range is 134..270 on this rect; 182 lies inside it.
		assertEquals(182, TrashSlotSnap.resolveX(LAYOUT, context, settings, 182));
		assertEquals(303, TrashSlotSnap.resolveY(LAYOUT, context, settings, 231));
	}

	@Test
	void rangeClampsASavedPositionThatFellOutside() {
		// A narrower rect: range is 134..226.
		Context context = context(new Rect2i(122, 215, 132, 89));
		ContainerSettings settings = settings(BOTTOM, 148, 88);

		assertEquals(226, TrashSlotSnap.resolveX(LAYOUT, context, settings, 270));
		assertEquals(134, TrashSlotSnap.resolveX(LAYOUT, context, settings, 100));
	}

	@Test
	void freelyPlacedSlotKeepsItsSavedPosition() {
		Context context = context(new Rect2i(122, 215, 176, 89));
		ContainerSettings settings = settings(null, 40, 50);

		assertEquals(162, TrashSlotSnap.resolveX(LAYOUT, context, settings, 162));
		assertEquals(193, TrashSlotSnap.resolveY(LAYOUT, context, settings, 193));
	}

	@Test
	void snapTheLayoutNoLongerOffersKeepsItsSavedPosition() {
		Context context = context(new Rect2i(122, 215, 176, 89));
		ContainerSettings settings = settings(Identifier.withDefaultNamespace("extended_left"), 0, 20);

		assertEquals(107, TrashSlotSnap.resolveX(LAYOUT, context, settings, 107));
		assertEquals(163, TrashSlotSnap.resolveY(LAYOUT, context, settings, 163));
	}

	@Test
	void axisTheSnapDoesNotFixKeepsItsSavedValue() {
		Context context = context(new Rect2i(122, 215, 176, 89));
		ContainerSettings settings = settings(RIGHT_ONLY, 152, 70);

		assertEquals(274, TrashSlotSnap.resolveX(LAYOUT, context, settings, 200));
		assertEquals(213, TrashSlotSnap.resolveY(LAYOUT, context, settings, 213));
	}

	@Test
	void missingRectKeepsTheSavedPosition() {
		Context context = new Context(Map.of());
		ContainerSettings settings = settings(BOTTOM_RIGHT, 152, 88);

		assertEquals(274, TrashSlotSnap.resolveX(LAYOUT, context, settings, 274));
		assertEquals(231, TrashSlotSnap.resolveY(LAYOUT, context, settings, 231));
	}

	@Test
	void componentFieldsNotYetSetKeepTheSavedPosition() {
		assertEquals(5, TrashSlotSnap.resolveX(null, null, null, 5));
		assertEquals(7, TrashSlotSnap.resolveY(LAYOUT, null, settings(BOTTOM_RIGHT, 0, 0), 7));
	}

	private static ContainerSettings settings(Identifier snap, int slotX, int slotY) {
		return new ContainerSettings(snap, slotX, slotY, true, false);
	}

	private static Context context(Rect2i rect) {
		Map<Identifier, Rect2i> rects = new HashMap<>();
		rects.put(RECT, rect);
		return new Context(rects);
	}

	private static final Map<Identifier, Snap> SNAPS = Map.of(
		BOTTOM_RIGHT, BOTTOM_RIGHT_SNAP,
		BOTTOM, BOTTOM_SNAP,
		RIGHT_ONLY, RIGHT_ONLY_SNAP);

	/** Test double: answers {@code getSnap} from {@link #SNAPS}; the component never calls the other methods here. */
	private static final TrashContainerLayout LAYOUT = new TrashContainerLayout() {
		@Override
		public Optional<Snap> getSnap(TrashSlotContainerContext context, Identifier id) {
			return Optional.ofNullable(SNAPS.get(id));
		}

		@Override
		public List<Rect2i> getAllBounds(TrashSlotContainerContext context) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Optional<Rect2i> getBounds(TrashSlotContainerContext context, Identifier id) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Map<Identifier, Snap> getSnaps(TrashSlotContainerContext context) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Optional<Snap> getDefaultSnap(TrashSlotContainerContext context) {
			throw new UnsupportedOperationException();
		}

		@Override
		public TrashSlotAvailability getAvailability() {
			throw new UnsupportedOperationException();
		}
	};

	/** Test double: resolves rect IDs from a map, as the layout's {@code getBounds} would for the open screen. */
	private record Context(Map<Identifier, Rect2i> rects) implements TrashSlotContainerContext {
		@Override
		public Optional<Rect2i> rect(Identifier id) {
			return Optional.ofNullable(rects.get(id));
		}

		@Override
		public AbstractContainerScreen<?> screen() {
			throw new UnsupportedOperationException();
		}

		@Override
		public TrashContainerLayout layout() {
			return LAYOUT;
		}
	}
}
