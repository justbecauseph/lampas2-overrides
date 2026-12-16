package lampas2overrides.client.clientprojectiles;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntPredicate;

/**
 * Allocates unique negative client-only entity IDs for projectiles created locally by Client Projectiles.
 *
 * <p>Minecraft 26.2 initializes {@code Entity#id} from {@code Level#getNextEntityId()}, which returns {@code 0} on
 * {@code ClientLevel}, and {@code Entity#getId()} throws {@code IllegalStateException} while {@code id == 0}. Positive
 * IDs belong to {@code ServerLevel.ENTITY_COUNTER}, {@code 0} is unassigned, and {@code -1} is used as a sentinel by
 * both vanilla ({@code BaseSpawner.SPAWNER_ENTITY_ID}) and Client Projectiles ({@code EventBuffer.ArrowToSpawn}).
 * Starting at {@code -1_000_000} and stepping downward to {@code Integer.MIN_VALUE + 1} keeps client-only projectile
 * IDs disjoint from server entity IDs and low negative sentinels while skipping any ID already present in the level.
 */
public final class ClientProjectilesIdAllocator {

	static final int FIRST_CLIENT_ID = -1_000_000;
	static final int MIN_CLIENT_ID = Integer.MIN_VALUE + 1;
	static final int MAX_PROBE_ATTEMPTS = 4096;

	private static final ClientProjectilesIdAllocator INSTANCE = new ClientProjectilesIdAllocator(FIRST_CLIENT_ID);

	private final AtomicInteger nextId;

	ClientProjectilesIdAllocator(int initialId) {
		if (initialId > FIRST_CLIENT_ID || initialId < MIN_CLIENT_ID) {
			throw new IllegalArgumentException(
				"initialId must be within [" + MIN_CLIENT_ID + ", " + FIRST_CLIENT_ID + "]: " + initialId);
		}
		this.nextId = new AtomicInteger(initialId);
	}

	/** Allocates the next unused negative client-only entity ID using the shared process-wide sequence. */
	public static int allocate(IntPredicate isOccupied) {
		return INSTANCE.nextId(isOccupied);
	}

	int nextId(IntPredicate isOccupied) {
		Objects.requireNonNull(isOccupied, "isOccupied");
		for (int attempt = 0; attempt < MAX_PROBE_ATTEMPTS; attempt++) {
			int candidate = nextCandidate();
			if (!isOccupied.test(candidate)) {
				return candidate;
			}
		}
		throw new IllegalStateException(
			"Unable to allocate an unused client-only projectile entity ID after " + MAX_PROBE_ATTEMPTS + " attempts");
	}

	private int nextCandidate() {
		return nextId.getAndUpdate(current -> current <= MIN_CLIENT_ID ? FIRST_CLIENT_ID : current - 1);
	}
}
