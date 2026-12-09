package lampas2overrides.knockoutglide;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.world.entity.player.Player;

/**
 * Stops a player knocked out by Hardcore Revival from gliding. Hardcore Revival 26.2.0.6 discards a knocked-out player's
 * position packets, keeps their rotation, and moves them on the server with {@code travel(Vec3.ZERO)} every tick; on the
 * client it zeroes the {@code Player.travel} input. Elytra flight ignores that input and steers by look direction, so a
 * player knocked out in the air kept gliding on both sides, and one knocked out while falling could still take off.
 *
 * <p>{@code Player.canGlide} answers false for a knocked-out player on both sides. On the server, vanilla
 * {@code LivingEntity.updateFallFlying} then clears the fall-flying flag on the player's next tick and
 * {@code Player.tryToStartFallFlying} refuses a new takeoff; on the client the takeoff is not predicted. Hardcore Revival
 * cancels all damage to a knocked-out player except {@code bypasses_invulnerability}, {@code hardcorerevival:bypasses_knockout}
 * and its configured instant-death sources, so the fall that follows deals none.
 *
 * <p>Hardcore Revival's knockout lookup is resolved by name, once, on the first {@code canGlide} call, so Hardcore Revival
 * stays off the compile classpath. The first failure to resolve or call it disables the fix for the session and logs one
 * warning naming the member; knocked-out players then glide as they did before.
 */
public final class KnockoutGlide {
	private static final Logger LOGGER = LoggerFactory.getLogger("lampas2-overrides/knockoutglide");
	static final String HARDCORE_REVIVAL_MOD_ID = "hardcorerevival";
	static final String MANAGER_CLASS = "net.blay09.mods.hardcorerevival.HardcoreRevivalManager";
	static final String IS_KNOCKED_OUT = "isKnockedOut";

	/** Set once a lookup or call has failed. Read from the client and server threads. */
	private static volatile boolean failed;

	private KnockoutGlide() {
	}

	/** Whether {@code player} is knocked out, so must not glide. False once the bridge has failed. */
	public static boolean blocksGlide(Player player) {
		if (failed) {
			return false;
		}
		MethodHandle isKnockedOut = Lookup.HANDLE;
		if (isKnockedOut == null) {
			return false;
		}
		try {
			return (boolean) isKnockedOut.invokeExact(player);
		} catch (Throwable failure) {
			disable(MANAGER_CLASS + "." + IS_KNOCKED_OUT, failure);
			return false;
		}
	}

	/** Whether the knockout lookup resolved and has not failed since. */
	public static boolean isActive() {
		return Lookup.HANDLE != null && !failed;
	}

	/** Resolved on first use; class initialisation keeps the client and server threads from racing. */
	private static final class Lookup {
		@Nullable
		static final MethodHandle HANDLE = resolve();

		@Nullable
		private static MethodHandle resolve() {
			String member = MANAGER_CLASS;
			try {
				Class<?> manager = Class.forName(MANAGER_CLASS, false, KnockoutGlide.class.getClassLoader());
				member = MANAGER_CLASS + "." + IS_KNOCKED_OUT;
				return MethodHandles.publicLookup()
						.findStatic(manager, IS_KNOCKED_OUT, MethodType.methodType(boolean.class, Player.class));
			} catch (Throwable failure) {
				disable(member, failure);
				return null;
			}
		}
	}

	private static synchronized void disable(String member, Throwable failure) {
		if (failed) {
			return;
		}
		failed = true;
		LOGGER.warn("Hardcore Revival member {} unavailable; knocked-out players can glide", member, failure);
	}
}
