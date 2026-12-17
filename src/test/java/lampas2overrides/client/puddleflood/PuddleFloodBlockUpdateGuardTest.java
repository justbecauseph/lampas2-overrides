package lampas2overrides.client.puddleflood;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PuddleFloodBlockUpdateGuardTest {

	@Test
	void allowsSuppressionOnlyOnMainThreadWithNonNullClientAndLevel() {
		assertTrue(PuddleFloodBlockUpdateGuard.shouldRun(true, true, true));

		// Netty IO thread during login before handleLogin populates Minecraft.level
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(true, false, false));
		// Netty IO thread during normal play before PacketUtils reschedules onto the render thread
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(true, false, true));
		// Render thread while no level is loaded (e.g., disconnect / dimension swap)
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(true, true, false));
		// Null Minecraft instance
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(false, true, true));
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(false, true, false));
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(false, false, true));
		assertFalse(PuddleFloodBlockUpdateGuard.shouldRun(false, false, false));
	}
}
