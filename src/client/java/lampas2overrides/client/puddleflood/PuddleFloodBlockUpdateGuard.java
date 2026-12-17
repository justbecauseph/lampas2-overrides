package lampas2overrides.client.puddleflood;

/**
 * Pure guard deciding whether Puddles &amp; Floods' {@code handleBlockUpdate} injection may inspect
 * {@code Minecraft.getInstance().level}. Kept free of Minecraft and mod classes so unit tests run directly.
 */
public final class PuddleFloodBlockUpdateGuard {

	private PuddleFloodBlockUpdateGuard() {
	}

	/**
	 * Returns {@code true} only when the client instance exists, execution is on the client main thread (after
	 * {@code PacketUtils.ensureRunningOnSameThread} has resynchronized the packet), and {@code Minecraft.level} is
	 * non-null.
	 */
	public static boolean shouldRun(boolean hasMinecraft, boolean onMainThread, boolean hasLevel) {
		return hasMinecraft && onMainThread && hasLevel;
	}
}
