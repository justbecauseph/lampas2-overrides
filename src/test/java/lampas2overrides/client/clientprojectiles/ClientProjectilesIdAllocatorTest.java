package lampas2overrides.client.clientprojectiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class ClientProjectilesIdAllocatorTest {

	@Test
	void allocatesMonotonicNegativeIdsStartingAtFirstClientId() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.FIRST_CLIENT_ID);

		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID, allocator.nextId(id -> false));
		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 1, allocator.nextId(id -> false));
		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 2, allocator.nextId(id -> false));
	}

	@Test
	void skipsOccupiedIds() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.FIRST_CLIENT_ID);
		Set<Integer> occupied = Set.of(
			ClientProjectilesIdAllocator.FIRST_CLIENT_ID,
			ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 1,
			ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 3
		);

		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 2, allocator.nextId(occupied::contains));
		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 4, allocator.nextId(occupied::contains));
	}

	@Test
	void wrapsCleanlyFromMinClientIdBackToFirstClientId() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.MIN_CLIENT_ID + 1);

		assertEquals(ClientProjectilesIdAllocator.MIN_CLIENT_ID + 1, allocator.nextId(id -> false));
		assertEquals(ClientProjectilesIdAllocator.MIN_CLIENT_ID, allocator.nextId(id -> false));
		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID, allocator.nextId(id -> false));
		assertEquals(ClientProjectilesIdAllocator.FIRST_CLIENT_ID - 1, allocator.nextId(id -> false));
	}

	@Test
	void neverAllocatesZeroMinusOnePositiveOrMinValueAcrossRangeEdges() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.MIN_CLIENT_ID + 5);
		Set<Integer> seen = new HashSet<>();

		for (int i = 0; i < 16; i++) {
			int id = allocator.nextId(candidate -> false);
			assertTrue(id <= ClientProjectilesIdAllocator.FIRST_CLIENT_ID, "ID must stay at or below FIRST_CLIENT_ID: " + id);
			assertTrue(id >= ClientProjectilesIdAllocator.MIN_CLIENT_ID, "ID must stay at or above MIN_CLIENT_ID: " + id);
			assertNotEquals(0, id);
			assertNotEquals(-1, id);
			assertNotEquals(Integer.MIN_VALUE, id);
			assertTrue(seen.add(id), "allocated IDs must be unique: " + id);
		}
	}

	@Test
	void failsLoudlyWhenAllProbeAttemptsAreOccupied() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.FIRST_CLIENT_ID);

		assertThrows(IllegalStateException.class, () -> allocator.nextId(id -> true));
	}

	@Test
	void rejectsNullPredicateAndOutOfRangeInitialIds() {
		ClientProjectilesIdAllocator allocator = new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.FIRST_CLIENT_ID);

		assertThrows(NullPointerException.class, () -> allocator.nextId(null));
		assertThrows(IllegalArgumentException.class, () -> new ClientProjectilesIdAllocator(0));
		assertThrows(IllegalArgumentException.class, () -> new ClientProjectilesIdAllocator(-1));
		assertThrows(IllegalArgumentException.class, () -> new ClientProjectilesIdAllocator(ClientProjectilesIdAllocator.FIRST_CLIENT_ID + 1));
		assertThrows(IllegalArgumentException.class, () -> new ClientProjectilesIdAllocator(Integer.MIN_VALUE));
	}
}
