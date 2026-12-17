package lampas2overrides.dungeonstaverns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import lampas2overrides.datapack.DatapackReplacement;
import lampas2overrides.resourcefix.ResourcePatch;
import lampas2overrides.resourcefix.ResourcePatchRegistry;
import lampas2overrides.resourcefix.ResourcePatchResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;

public class DungeonsTavernsCompatibilityTest {

	private static final String PACK_ROOT = "resourcepacks/dungeons_and_taverns_5_3_2_optimizations/";

	@Test
	void supportsOnlyVerifiedVersions() {
		assertTrue(DungeonsTavernsCompatibility.supportsVersion("5.3.2"));
		assertFalse(DungeonsTavernsCompatibility.supportsVersion("5.3.1"));
		assertFalse(DungeonsTavernsCompatibility.supportsVersion("5.3.3"));
		assertFalse(DungeonsTavernsCompatibility.supportsVersion("5.3.2+modified"));
		assertFalse(DungeonsTavernsCompatibility.supportsVersion(""));
	}

	@Test
	void versionProfileMapsToPack() {
		Optional<DatapackReplacement.Profile> profile = DungeonsTavernsCompatibility.getProfile("5.3.2");
		assertTrue(profile.isPresent());
		assertEquals(Identifier.fromNamespaceAndPath("lampas2-overrides", "dungeons_and_taverns_5_3_2_optimizations"),
				profile.get().packId());
		assertEquals(4, profile.get().expectedResources().size());
	}

	@Test
	void tickOnlyRemovesTheModifierFromTaggedPlayers() throws IOException {
		String tick = readPackResource("data/nova_structures/function/tick.mcfunction");
		List<String> commands = tick.lines().filter(line -> !line.isBlank() && !line.startsWith("#")).toList();

		assertFalse(tick.contains("execute as @a[predicate=!nova_structures:riding_happy_ghast] run attribute"),
				"the upstream every-player removal must be gone");
		assertTrue(commands.contains(
				"execute as @a[tag=lampas.dnt_fov_boost,predicate=!nova_structures:riding_happy_ghast] run function nova_structures:lampas/clear_fov_boost"));
		assertTrue(commands.contains(
				"execute as @a[tag=!lampas.dnt_fov_migrated] run function nova_structures:lampas/migrate_fov_boost"));
		// Upstream's chart bundle line is kept verbatim.
		assertTrue(commands.contains(
				"execute as @a if items entity @s player.cursor *[minecraft:custom_data~{dnt_chart_bundle:false}] run item modify entity @s player.cursor nova_structures:chart_bundle_ready"));

		String clear = readPackResource("data/nova_structures/function/lampas/clear_fov_boost.mcfunction");
		assertTrue(clear.contains("attribute @s movement_speed modifier remove nova_structures:boost_player_fov"));
		assertTrue(clear.contains("tag @s remove lampas.dnt_fov_boost"));

		String migrate = readPackResource("data/nova_structures/function/lampas/migrate_fov_boost.mcfunction");
		assertTrue(migrate.contains("execute unless predicate nova_structures:riding_happy_ghast run attribute @s movement_speed modifier remove nova_structures:boost_player_fov"));
		assertTrue(migrate.contains("tag @s add lampas.dnt_fov_migrated"));
	}

	@Test
	void swiftSoarFunctionsTagBoostedPassengers() throws IOException {
		String[][] tiers = { { "1", "0.2", "0.1" }, { "2", "0.35", "0.175" }, { "3", "0.5", "0.25" } };
		for (String[] tier : tiers) {
			String function = readPackResource("data/nova_structures/function/swift_soar_" + tier[0] + ".mcfunction");
			List<String> commands = function.lines().filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
			assertEquals(8, commands.size(), "upstream has seven commands; the override adds one tag line");
			int tag = commands.indexOf("execute as @s[tag=sprinting] run execute on passengers run tag @s add lampas.dnt_fov_boost");
			int add = commands.indexOf("execute as @s[tag=sprinting] run execute on passengers run attribute @s movement_speed modifier add nova_structures:boost_player_fov "
					+ tier[2] + " add_multiplied_base");
			assertTrue(tag >= 0 && add == tag + 1, "tag must precede the modifier add in tier " + tier[0]);
			assertTrue(commands.contains("execute on controller if predicate nova_structures:forward_key run execute on vehicle as @s[tag=sprinting] run attribute @s flying_speed modifier add nova_structures:sprint_flight_speed "
					+ tier[1] + " add_multiplied_base"));
			assertTrue(commands.contains("execute as @s[tag=!sprinting] run execute on passengers run attribute @s movement_speed modifier remove nova_structures:boost_player_fov"));
		}
	}

	@Test
	void curatedNovaStructuresEnchantmentTagsRemoveInternalAndBrokenEntries() throws IOException {
		List<String> removed = List.of(
			"nova_structures:boss_behaviour",
			"nova_structures:boss_nether",
			"nova_structures:shulker_boss",
			"nova_structures:shulker_miniboss",
			"nova_structures:librarian_level_checker",
			"nova_structures:tavern_level_checker",
			"nova_structures:jockey/spawn_chicken_jockey",
			"nova_structures:jockey/spawn_stray_horseman",
			"nova_structures:antidote",
			"nova_structures:ghasted",
			"nova_structures:gravity"
		);

		for (String tagPath : List.of(
				"data/minecraft/tags/enchantment/treasure.json",
				"data/minecraft/tags/enchantment/tradeable.json")) {
			JsonObject tag = JsonParser.parseString(readPackResource(tagPath)).getAsJsonObject();
			assertFalse(tag.get("replace").getAsBoolean(), tagPath);
			assertEquals(0, tag.getAsJsonArray("values").size(), tagPath);
			assertFalse(tag.has("remove"), "Fabric Tag API ignores NeoForge 'remove'; must use 'fabric:remove': " + tagPath);
			JsonArray fabricRemove = tag.getAsJsonArray("fabric:remove");
			assertEquals(removed.size(), fabricRemove.size(), tagPath);
			List<String> actual = fabricRemove.asList().stream().map(JsonElement::getAsString).toList();
			assertEquals(removed, actual, tagPath);
		}

		// Also verify the version- and SHA-256-gated resource patch on mr_dungeons_andtaverns 5.3.2 treasure.json.
		String treasurePath = "data/minecraft/tags/enchantment/treasure.json";
		ResourcePatch patch = ResourcePatchRegistry.findPatch("mr_dungeons_andtaverns", "5.3.2", treasurePath);
		assertTrue(patch != null, "Missing mr_dungeons_andtaverns treasure.json resource patch");
		byte[] upstream;
		try (InputStream in = DungeonsTavernsCompatibilityTest.class.getClassLoader()
				.getResourceAsStream("upstream/mr_dungeons_andtaverns/5.3.2/" + treasurePath)) {
			assertTrue(in != null, "Missing upstream treasure.json fixture");
			upstream = in.readAllBytes();
		}
		assertEquals(patch.expectedSha256(), ResourcePatchResolver.sha256Hex(upstream));
		byte[] replacement;
		try (InputStream in = DungeonsTavernsCompatibilityTest.class.getClassLoader()
				.getResourceAsStream(patch.replacementPath())) {
			assertTrue(in != null, "Missing replacement treasure.json");
			replacement = in.readAllBytes();
		}
		List<String> curatedValues = JsonParser.parseString(new String(replacement, StandardCharsets.UTF_8))
			.getAsJsonObject().getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
		for (String id : removed) {
			assertFalse(curatedValues.contains(id), "Curated treasure.json must not contain " + id);
		}
		assertEquals(14, curatedValues.size(), "Expected the 14 legitimate Dungeons and Taverns treasure enchantments");
	}

	@Test
	void thirdPartyEnchantmentInfoDataMapMergesAllFifteenModdedCaps() throws IOException {
		String path = "data/apothic_enchanting/data_maps/enchantment/enchantment_info.json";
		JsonObject root;
		try (InputStream in = DungeonsTavernsCompatibilityTest.class.getClassLoader().getResourceAsStream(path)) {
			assertTrue(in != null, "Missing third-party enchantment_info.json data map");
			root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		}
		assertFalse(root.has("replace"), "Merging data map must omit 'replace' so Apothic-Enchanting entries stay intact");
		JsonObject values = root.getAsJsonObject("values");
		assertEquals(15, values.size());
		java.util.Map<String, Integer> expected = java.util.Map.ofEntries(
			java.util.Map.entry("apothic_spawners:capturing", 3),
			java.util.Map.entry("farmersdelight:backstabbing", 4),
			java.util.Map.entry("combat_roll:acrobat", 5),
			java.util.Map.entry("combat_roll:longfooted", 4),
			java.util.Map.entry("combat_roll:multi_roll", 3),
			java.util.Map.entry("spell_power:magic_protection", 6),
			java.util.Map.entry("spell_power:sunfire", 5),
			java.util.Map.entry("spell_power:soulfrost", 5),
			java.util.Map.entry("spell_power:energize", 5),
			java.util.Map.entry("spell_power:spell_power", 6),
			java.util.Map.entry("spell_power:haste", 6),
			java.util.Map.entry("spell_power:critical_chance", 6),
			java.util.Map.entry("spell_power:critical_damage", 6),
			java.util.Map.entry("nova_structures:outreach", 4),
			java.util.Map.entry("nova_structures:traveler", 3)
		);
		for (var entry : expected.entrySet()) {
			JsonObject info = values.getAsJsonObject(entry.getKey());
			assertTrue(info != null, "Missing enchantment_info entry for " + entry.getKey());
			assertEquals(entry.getValue().intValue(), info.get("max_level").getAsInt(), entry.getKey() + " max_level");
			assertEquals(entry.getValue().intValue(), info.get("level_cap").getAsInt(), entry.getKey() + " level_cap");
		}
	}

	private static String readPackResource(String path) throws IOException {
		try (InputStream input = DungeonsTavernsCompatibilityTest.class.getClassLoader()
				.getResourceAsStream(PACK_ROOT + path)) {
			if (input == null) {
				throw new IOException("Missing test resource: " + PACK_ROOT + path);
			}
			return new String(input.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
