package lampas2overrides.customnamepermissions;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionLevel;

/**
 * Reaches the three Custom Name nodes that need operator permission, and Common Permissions API's {@code require(node, level)},
 * through reflection, so the mod has no compile-time link to either. The gated nodes are {@code customname:other} behind
 * {@code /name other}, {@code customname:nickname} behind {@code /name nickname}, and {@code customname:itemname} behind
 * {@code /itemname}. Nicknames are set from the Lampas Portal and item renaming is staff-only, so players may set neither
 * in game. The three fields are resolved on first use and cached. A missing member throws {@link IllegalStateException}
 * rather than falling back to a weaker check, and a null field is rejected, so it can never compare equal to a node.
 *
 * <p>Custom Name calls {@code permissionCheck} while it builds its command tree. That runs at startup and again on
 * {@code /reload} when the dispatcher is rebuilt, and the rebuild may happen on a worker thread. The cached fields are
 * therefore {@code volatile}. Each lookup is idempotent, so two threads that race on the first use only repeat it.
 */
public final class CustomNameOperatorNodes {

	static final String PERMISSIONS_CLASS = "xyz.eclipseisoffline.eclipsescustomname.CustomNamePermissions";
	static final String OTHER_FIELD = "OTHER";
	static final String NICKNAME_FIELD = "NICKNAME";
	static final String ITEM_NAME_FIELD = "ITEM_NAME";
	static final String API_CLASS = "xyz.eclipseisoffline.commonpermissionsapi.api.CommonPermissions";
	static final String NODE_CLASS = "xyz.eclipseisoffline.commonpermissionsapi.api.CommonPermissionNode";
	static final String REQUIRE_METHOD = "require";

	private static volatile Gated gated;
	private static volatile MethodHandle require;

	private CustomNameOperatorNodes() {
	}

	/** Whether {@code node} is one of the three gated Custom Name nodes, compared by identity. */
	public static boolean isGated(Object node) {
		Gated resolved = gated;
		if (resolved == null) {
			resolved = resolveGated();
			gated = resolved;
		}
		return node == resolved.other() || node == resolved.nickname() || node == resolved.itemName();
	}

	/**
	 * The predicate that Common Permissions builds for {@code node} at {@link PermissionLevel#GAMEMASTERS}: the same call
	 * Custom Name makes for every node when {@code require_permissions} is true. The predicate evaluates the source each
	 * time it is tested, so Brigadier sees the current permission of every command source.
	 */
	@SuppressWarnings("unchecked")
	public static Predicate<CommandSourceStack> requireGamemasters(Object node) {
		MethodHandle handle = require;
		if (handle == null) {
			handle = resolveRequire();
			require = handle;
		}
		try {
			return (Predicate<CommandSourceStack>) handle.invoke(node, PermissionLevel.GAMEMASTERS);
		} catch (Throwable failure) {
			throw new IllegalStateException("Common Permissions require(node, GAMEMASTERS) failed for a Custom Name "
					+ "operator-gated node", failure);
		}
	}

	/** The three gated nodes, held together so that one volatile read yields a consistent set. */
	private record Gated(Object other, Object nickname, Object itemName) {
	}

	private static Gated resolveGated() {
		ClassLoader loader = CustomNameOperatorNodes.class.getClassLoader();
		Class<?> permissions;
		Class<?> node;
		try {
			permissions = Class.forName(PERMISSIONS_CLASS, false, loader);
			node = Class.forName(NODE_CLASS, false, loader);
		} catch (ClassNotFoundException | LinkageError failure) {
			throw new IllegalStateException("Custom Name " + PERMISSIONS_CLASS + " or " + NODE_CLASS + " is unavailable",
					failure);
		}
		return new Gated(
				resolveField(permissions, node, OTHER_FIELD),
				resolveField(permissions, node, NICKNAME_FIELD),
				resolveField(permissions, node, ITEM_NAME_FIELD));
	}

	private static Object resolveField(Class<?> permissions, Class<?> node, String field) {
		try {
			Object resolved = MethodHandles.publicLookup().findStaticGetter(permissions, field, node).invoke();
			return Objects.requireNonNull(resolved, PERMISSIONS_CLASS + "." + field + " is null");
		} catch (Throwable failure) {
			throw new IllegalStateException("Custom Name " + PERMISSIONS_CLASS + "." + field + " is unavailable", failure);
		}
	}

	private static MethodHandle resolveRequire() {
		ClassLoader loader = CustomNameOperatorNodes.class.getClassLoader();
		try {
			Class<?> api = Class.forName(API_CLASS, false, loader);
			Class<?> node = Class.forName(NODE_CLASS, false, loader);
			return MethodHandles.publicLookup().findStatic(api, REQUIRE_METHOD,
					MethodType.methodType(Predicate.class, node, PermissionLevel.class));
		} catch (ReflectiveOperationException | LinkageError failure) {
			throw new IllegalStateException("Common Permissions " + API_CLASS + "." + REQUIRE_METHOD + " is unavailable",
					failure);
		}
	}
}
