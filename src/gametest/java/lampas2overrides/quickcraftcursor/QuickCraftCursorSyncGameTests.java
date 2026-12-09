package lampas2overrides.quickcraftcursor;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Replays left-button and right-button quick-craft drags (start, add slot, end) and a plain click from a client whose hash of the
 * carried stack differs from the server's. The hashers are stubs: {@code SERVER_HASHER} returns 1 and {@code CLIENT_HASHER} returns 2
 * for every component, so every carried stack the client sends mismatches the server's hash. Each test replaces the player's
 * menu synchronizer with a recorder that keeps the cursor items the server sends to a client.
 *
 * <p>{@code dragPlacementSendsNoCursorItem} checks that a drag in progress sends no cursor item, mid-drag or at its end packet,
 * and that the end packet places the stick and leaves the cursor empty. {@code plainClickWithAMismatchedHashStillCorrectsTheCursor}
 * checks that a plain click still sends the cursor item when the hashes differ. {@code dragEndStillCorrectsAClientThatKeepsTheItem}
 * checks that the end packet of a drag still corrects a client that claims to keep the item. {@code aDragTheServerRefusesIsCorrectedAtOnce}
 * checks that a drag start the server refuses sends an empty cursor at once. {@code rightButtonDragEndSendsTheServersRemainingStack}
 * checks that the end packet of a right-button drag, which places one stick and leaves the rest on the cursor, sends the server's
 * remaining stack when the client's predicted cursor differs.
 *
 * <p>The mixin was disabled once to confirm the tests detect the defect (9 Dec 2026). Without it,
 * {@code dragPlacementSendsNoCursorItem} fails at its first assertion (a cursor item sent after the start or add-slot packet), and
 * {@code dragEndStillCorrectsAClientThatKeepsTheItem} and {@code rightButtonDragEndSendsTheServersRemainingStack} each fail with
 * three cursor items instead of one;
 * {@code plainClickWithAMismatchedHashStillCorrectsTheCursor} and {@code aDragTheServerRefusesIsCorrectedAtOnce} pass either way.
 */
public final class QuickCraftCursorSyncGameTests {

	/** The slot number a client sends for a click outside the window, which starts and ends a drag. */
	private static final int OUTSIDE_SLOT = -999;

	/** The server's hash of every component. */
	private static final HashedPatchMap.HashGenerator SERVER_HASHER = component -> 1;

	/** The client's hash of every component, which differs from the server's. */
	private static final HashedPatchMap.HashGenerator CLIENT_HASHER = component -> 2;

	@GameTest(maxTicks = 5)
	public void dragPlacementSendsNoCursorItem(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			InventoryMenu menu = player.inventoryMenu;
			ItemStack stack = ghostStick();
			menu.setCarried(stack);
			Recorder recorder = install(menu);

			HashedStack clientCarried = HashedStack.create(stack, CLIENT_HASHER);
			click(player, OUTSIDE_SLOT, dragMask(0, 0), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			click(player, 9, dragMask(1, 0), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			helper.assertTrue(recorder.cursorItems.isEmpty(),
				"the cursor item was sent after the drag start or add-slot packet, which leaves it on the client's cursor");
			menu.broadcastChanges();
			helper.assertTrue(recorder.cursorItems.isEmpty(),
				"the cursor item was sent by a broadcast while the drag was still in progress");

			click(player, OUTSIDE_SLOT, dragMask(2, 0), ContainerInput.QUICK_CRAFT,
				changed(9, HashedStack.create(stack, CLIENT_HASHER)), HashedStack.EMPTY);
			helper.assertTrue(isStick(menu.getSlot(9).getItem()) && menu.getSlot(9).getItem().getCount() == 1,
				"the drag end did not place one stick in inventory slot 9");
			helper.assertTrue(menu.getCarried().isEmpty(), "the cursor still holds an item after the drag end placed it");
			helper.assertTrue(recorder.cursorItems.isEmpty(), "the drag end sent a cursor item although the client's cursor matched");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 5)
	public void plainClickWithAMismatchedHashStillCorrectsTheCursor(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			InventoryMenu menu = player.inventoryMenu;
			ItemStack stack = ghostStick();
			player.getInventory().setItem(9, stack);
			Recorder recorder = install(menu);

			click(player, 9, 0, ContainerInput.PICKUP, changed(9, HashedStack.EMPTY), HashedStack.create(stack, CLIENT_HASHER));
			helper.assertTrue(isStick(menu.getCarried()), "a plain click did not pick the stick up onto the cursor");
			helper.assertTrue(recorder.cursorItems.size() == 1,
				"a plain click with a mismatched carried hash sent " + recorder.cursorItems.size() + " cursor items, expected 1");
			helper.assertTrue(isStick(recorder.cursorItems.get(0)), "the cursor item sent after a plain click is not the stick");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 5)
	public void dragEndStillCorrectsAClientThatKeepsTheItem(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			InventoryMenu menu = player.inventoryMenu;
			ItemStack stack = ghostStick();
			menu.setCarried(stack);
			Recorder recorder = install(menu);

			HashedStack clientCarried = HashedStack.create(stack, CLIENT_HASHER);
			click(player, OUTSIDE_SLOT, dragMask(0, 0), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			click(player, 9, dragMask(1, 0), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			click(player, OUTSIDE_SLOT, dragMask(2, 0), ContainerInput.QUICK_CRAFT, changed(9, clientCarried), clientCarried);
			helper.assertTrue(recorder.cursorItems.size() == 1,
				"the drag sent " + recorder.cursorItems.size() + " cursor items, expected exactly one correction from the end packet");
			helper.assertTrue(recorder.cursorItems.get(0).isEmpty(),
				"the drag end's correction is not an empty cursor, so a client that keeps the item would not be corrected");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 5)
	public void aDragTheServerRefusesIsCorrectedAtOnce(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			InventoryMenu menu = player.inventoryMenu;
			ItemStack stack = ghostStick();
			Recorder recorder = install(menu);

			click(player, OUTSIDE_SLOT, dragMask(0, 0), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(),
				HashedStack.create(stack, CLIENT_HASHER));
			helper.assertTrue(recorder.cursorItems.size() == 1,
				"a refused drag start sent " + recorder.cursorItems.size() + " cursor items, expected 1");
			helper.assertTrue(recorder.cursorItems.get(0).isEmpty(), "a refused drag start did not send an empty cursor");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 5)
	public void rightButtonDragEndSendsTheServersRemainingStack(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			InventoryMenu menu = player.inventoryMenu;
			ItemStack stack = ghostStick();
			stack.setCount(5);
			menu.setCarried(stack);
			Recorder recorder = install(menu);

			// The server shrinks the carried stack in place, so every hash is built before the first packet is sent.
			HashedStack clientCarried = HashedStack.create(stack, CLIENT_HASHER);
			HashedStack clientPlaced = HashedStack.create(stack.copyWithCount(1), CLIENT_HASHER);
			HashedStack clientRemaining = HashedStack.create(stack.copyWithCount(4), CLIENT_HASHER);
			click(player, OUTSIDE_SLOT, dragMask(0, 1), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			click(player, 9, dragMask(1, 1), ContainerInput.QUICK_CRAFT, Int2ObjectMaps.emptyMap(), clientCarried);
			click(player, OUTSIDE_SLOT, dragMask(2, 1), ContainerInput.QUICK_CRAFT, changed(9, clientPlaced), clientRemaining);
			helper.assertTrue(isStick(menu.getSlot(9).getItem()) && menu.getSlot(9).getItem().getCount() == 1,
				"the right-button drag end did not place one stick in inventory slot 9");
			helper.assertTrue(isStick(menu.getCarried()) && menu.getCarried().getCount() == 4,
				"the cursor after the right-button drag end holds " + menu.getCarried() + ", expected 4 sticks");
			helper.assertTrue(recorder.cursorItems.size() == 1,
				"the right-button drag sent " + recorder.cursorItems.size()
					+ " cursor items, expected exactly one, sent by the end packet");
			helper.assertTrue(isStick(recorder.cursorItems.get(0)) && recorder.cursorItems.get(0).getCount() == 4,
				"the cursor item sent by the right-button drag end is not 4 sticks");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A stick with a custom name, so its hash covers a patched component and the two hashers can differ. */
	private static ItemStack ghostStick() {
		ItemStack stack = new ItemStack(Items.STICK);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("ghost"));
		return stack;
	}

	/**
	 * The button byte of a quick-craft packet: the header is 0 to start a drag, 1 to add a slot and 2 to end it, and the type
	 * is 0 for left-button and 1 for right-button.
	 */
	private static int dragMask(int header, int type) {
		return AbstractContainerMenu.getQuickcraftMask(header, type);
	}

	/** Sends one container click to the player's open menu, as the server reads it from a client. */
	private static void click(ServerPlayer player, int slot, int button, ContainerInput input,
			Int2ObjectMap<HashedStack> changedSlots, HashedStack carriedHash) {
		AbstractContainerMenu menu = player.containerMenu;
		player.connection.handleContainerClick(new ServerboundContainerClickPacket(
			menu.containerId, menu.getStateId(), (short) slot, (byte) button, input, changedSlots, carriedHash));
	}

	private static Int2ObjectMap<HashedStack> changed(int slot, HashedStack hashed) {
		Int2ObjectMap<HashedStack> changedSlots = new Int2ObjectOpenHashMap<>();
		changedSlots.put(slot, hashed);
		return changedSlots;
	}

	private static boolean isStick(ItemStack stack) {
		return !stack.isEmpty() && stack.getItem() == Items.STICK;
	}

	/** Replaces the menu's synchronizer and clears what the installation itself sent, so the test counts only its clicks. */
	private static Recorder install(InventoryMenu menu) {
		Recorder recorder = new Recorder();
		menu.setSynchronizer(recorder);
		recorder.cursorItems.clear();
		return recorder;
	}

	/** Keeps the cursor items the server sends. Slot changes are not recorded. */
	private static final class Recorder implements ContainerSynchronizer {
		private final List<ItemStack> cursorItems = new ArrayList<>();

		@Override
		public void sendInitialData(AbstractContainerMenu container, List<ItemStack> slotItems, ItemStack carried, int[] dataSlots) {
		}

		@Override
		public void sendSlotChange(AbstractContainerMenu container, int slotIndex, ItemStack itemStack) {
		}

		@Override
		public void sendCarriedChange(AbstractContainerMenu container, ItemStack itemStack) {
			this.cursorItems.add(itemStack.copy());
		}

		@Override
		public void sendDataChange(AbstractContainerMenu container, int id, int value) {
		}

		@Override
		public RemoteSlot createSlot() {
			return new RemoteSlot.Synchronized(SERVER_HASHER);
		}
	}
}
