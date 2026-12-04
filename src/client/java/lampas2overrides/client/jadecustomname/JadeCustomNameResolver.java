package lampas2overrides.client.jadecustomname;

import java.util.function.Function;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Resolves the client display name for Jade when rendering entity titles.
 *
 * <p>When the target entity is a player and the server has synced an updated tab list display name
 * via {@link PlayerInfo#getTabListDisplayName()}, that formatted name is returned. Custom Name can
 * do this from the server without being installed on the client. Missing packet/info data falls
 * back to {@link Entity#getDisplayName()}.
 */
public final class JadeCustomNameResolver {

	private JadeCustomNameResolver() {
	}

	public static Component resolvePlayerDisplayName(Entity entity) {
		if (entity == null) {
			return null;
		}
		if (entity instanceof Player player) {
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft != null) {
				ClientPacketListener connection = minecraft.getConnection();
				if (connection != null) {
					PlayerInfo info = connection.getPlayerInfo(player.getUUID());
					Component displayName = resolveTabListDisplayName(info, null);
					if (displayName != null) {
						return displayName;
					}
				}
			}
		}
		return entity.getDisplayName();
	}

	public static Component resolvePlayerDisplayName(Entity entity, Function<Player, PlayerInfo> playerInfoLookup) {
		if (entity == null) {
			return null;
		}
		if (entity instanceof Player player && playerInfoLookup != null) {
			return resolveTabListDisplayName(playerInfoLookup.apply(player), entity.getDisplayName());
		}
		return entity.getDisplayName();
	}

	/**
	 * Returns Jade's {@code jade.owner} arguments with a bare owner name replaced by that player's synced tab-list
	 * name. Leaves the arguments as they are when the owner is offline, has no synced name, or the name is already
	 * decorated (it then matches no profile name).
	 */
	public static Object[] resolveOwnerArgs(Object[] args) {
		Minecraft minecraft = Minecraft.getInstance();
		ClientPacketListener connection = minecraft == null ? null : minecraft.getConnection();
		if (connection == null) {
			return args;
		}
		return resolveOwnerArgs(args, connection::getPlayerInfo);
	}

	static Object[] resolveOwnerArgs(Object[] args, Function<String, PlayerInfo> playerInfoByName) {
		if (args == null || args.length == 0 || !(args[0] instanceof Component owner)) {
			return args;
		}
		Component displayName = resolveTabListDisplayName(playerInfoByName.apply(owner.getString()), null);
		if (displayName == null) {
			return args;
		}
		Object[] resolved = args.clone();
		resolved[0] = displayName;
		return resolved;
	}

	static Component resolveTabListDisplayName(PlayerInfo info, Component fallback) {
		if (info != null) {
			Component displayName = info.getTabListDisplayName();
			if (displayName != null) {
				return displayName;
			}
		}
		return fallback;
	}
}
