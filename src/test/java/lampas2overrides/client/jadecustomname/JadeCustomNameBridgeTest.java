package lampas2overrides.client.jadecustomname;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

public class JadeCustomNameBridgeTest {

	@Test
	void testMixinConfigContent() throws IOException {
		try (InputStream input = JadeCustomNameBridgeTest.class.getClassLoader()
				.getResourceAsStream("lampas2-overrides.jadecustomname.mixins.json")) {
			assertNotNull(input, "lampas2-overrides.jadecustomname.mixins.json must exist in resources");
			String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
			assertTrue(json.contains("lampas2overrides.client.jadecustomname.JadeCustomNameMixinPlugin"));
			assertTrue(json.contains("ObjectNameProviderMixin"));
			assertTrue(json.contains("AnimalOwnerProviderClientMixin"));
			assertTrue(json.contains("JAVA_25"));
		}
	}

	@Test
	void gateRequiresJadeOnly() {
		assertTrue(JadeCustomNameMixinPlugin.shouldApply(true));
		assertFalse(JadeCustomNameMixinPlugin.shouldApply(false));
	}

	@Test
	void testResolverNullEntity() {
		assertNull(JadeCustomNameResolver.resolvePlayerDisplayName(null, player -> null));
	}

	@Test
	void testResolverFallbackWhenPlayerInfoMissing() {
		Component fallback = Component.literal("Vanilla Player Name");
		assertSame(fallback, JadeCustomNameResolver.resolveTabListDisplayName(null, fallback));
		assertNull(JadeCustomNameResolver.resolvePlayerDisplayName(null, player -> null));
	}

	@Test
	void resolverUsesServerSyncedTabNameWithoutClientCustomName() {
		PlayerInfo info = new PlayerInfo(new GameProfile(UUID.randomUUID(), "ActualPlayer"), false);
		Component synced = Component.literal("Server Custom Name");
		Component fallback = Component.literal("ActualPlayer");
		info.setTabListDisplayName(synced);

		assertSame(synced, JadeCustomNameResolver.resolveTabListDisplayName(info, fallback));
	}

	@Test
	void resolverFallsBackWhenSyncedTabNameIsNull() {
		PlayerInfo info = new PlayerInfo(new GameProfile(UUID.randomUUID(), "ActualPlayer"), false);
		Component fallback = Component.literal("ActualPlayer");

		assertSame(fallback, JadeCustomNameResolver.resolveTabListDisplayName(info, fallback));
	}

	@Test
	void ownerNameUsesSyncedTabNameOfOnlineOwner() {
		PlayerInfo info = new PlayerInfo(new GameProfile(UUID.randomUUID(), "namae_kun"), false);
		Component synced = Component.literal("[she/her] Namae");
		info.setTabListDisplayName(synced);
		Object[] args = { Component.literal("namae_kun") };

		Object[] resolved = JadeCustomNameResolver.resolveOwnerArgs(args, name -> "namae_kun".equals(name) ? info : null);

		assertSame(synced, resolved[0]);
		assertEquals("namae_kun", ((Component) args[0]).getString(), "the original arguments must not be mutated");
	}

	@Test
	void ownerNameKeptWhenOwnerOfflineOrUndecorated() {
		Object[] args = { Component.literal("offline_owner") };
		assertSame(args, JadeCustomNameResolver.resolveOwnerArgs(args, name -> null));

		PlayerInfo plain = new PlayerInfo(new GameProfile(UUID.randomUUID(), "plain"), false);
		Object[] plainArgs = { Component.literal("plain") };
		assertSame(plainArgs, JadeCustomNameResolver.resolveOwnerArgs(plainArgs, name -> plain));
	}

	@Test
	void ownerNameAlreadyDecoratedByServerIsLeftAlone() {
		PlayerInfo info = new PlayerInfo(new GameProfile(UUID.randomUUID(), "The_Admin"), false);
		info.setTabListDisplayName(Component.literal("[he/him] The Administrator"));
		Object[] args = { Component.literal("[he/him] The Administrator") };

		assertSame(args, JadeCustomNameResolver.resolveOwnerArgs(args, name -> "The_Admin".equals(name) ? info : null));
	}

	@Test
	void ownerArgsWithoutComponentAreLeftAlone() {
		Object[] empty = {};
		assertSame(empty, JadeCustomNameResolver.resolveOwnerArgs(empty, name -> null));
		assertNull(JadeCustomNameResolver.resolveOwnerArgs(null, name -> null));
	}
}
