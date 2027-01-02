package lampas2overrides.resourcefix;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.server.packs.resources.IoSupplier;

/**
 * Paladins 3.1.3.003+26.2 healer armor recipes (Issue 436). Crusader Armor and Prior Robe recipes require
 * {@code minecraft:ghast_tear} (Nether-gated), while all other tier-2 RPG Series armor is Overworld-craftable.
 * Replaces {@code "T": "minecraft:ghast_tear"} with {@code "T": "minecraft:amethyst_shard"} (leaving
 * {@code ruby_holy_staff} untouched).
 */
public class HealerArmorRecipePatchTest {

	private static final String VERSION = "3.1.3.003+26.2";
	private static final Map<String, String> RECIPES = Map.of(
		"crusader_armor_head", "bd64f332061bc646245ebaef407a1e7801146f9fe4420c21e64447c53c58968e",
		"crusader_armor_chest", "7ffaacedc2cc0be279bb5b1ab402bdd78b2effc4e237db193bd927ad2e10fbdf",
		"crusader_armor_legs", "5d76e36f03acb14c2057933e8e340a37198433cb9a1eef3f07cb80ba5df626f5",
		"prior_robe_head", "99ee9592d22f480fb504eb82a555677369eeabd4fbc74751a5c48824bcfbc42e",
		"prior_robe_chest", "aeebe24b8145af8a2965f55063376d1b1c1206edfefe2c4b003a1463f4c2088d",
		"prior_robe_legs", "d7aead2c6f750cf349ef336d33790d9fdf9bac1625be4e2b85ef3708d30bf858"
	);

	@BeforeEach
	void setUp() {
		ResourcePatchResolver.clearLogHistoryForTests();
	}

	@Test
	void replacementChangesOnlyGhastTearToAmethystShard() throws IOException {
		for (Map.Entry<String, String> recipe : RECIPES.entrySet()) {
			String path = path(recipe.getKey());
			byte[] upstream = readRaw("upstream/paladins/" + VERSION + "/" + path);
			assertEquals(recipe.getValue(), ResourcePatchResolver.sha256Hex(upstream), "Fixture is not the deployed jar entry: " + path);

			ResourcePatch patch = ResourcePatchRegistry.findPatch("paladins", VERSION, path);
			assertNotNull(patch, path);
			assertEquals(recipe.getValue(), patch.expectedSha256(), path);

			JsonObject expected = parse(upstream);
			JsonObject key = expected.getAsJsonObject("key");
			assertEquals("minecraft:ghast_tear", key.get("T").getAsString(), path);
			key.addProperty("T", "minecraft:amethyst_shard");

			JsonObject replacement = parse(readRaw(patch.replacementPath()));
			assertEquals(expected, replacement, "Replacement must equal upstream with only key T changed: " + path);
		}
		assertNull(ResourcePatchRegistry.findPatch("paladins", VERSION, "data/paladins/recipe/ruby_holy_staff.json"),
			"ruby_holy_staff must remain untouched");
	}

	@Test
	void appliesForDeclaredVersionAndHash() throws IOException {
		for (String name : RECIPES.keySet()) {
			String path = path(name);
			byte[] upstream = readRaw("upstream/paladins/" + VERSION + "/" + path);
			try (ResourcePatchResolverTest.LogCapture logs = ResourcePatchResolverTest.LogCapture.attach()) {
				IoSupplier<InputStream> patched = ResourcePatchResolver.resolve(
					ResourcePatchResolverTest.createMockModContainer("paladins", VERSION), path, () -> new ByteArrayInputStream(upstream));
				assertNotNull(patched, path);
				try (InputStream in = patched.get()) {
					assertEquals("minecraft:amethyst_shard", parse(in.readAllBytes()).getAsJsonObject("key").get("T").getAsString(), path);
				}
				assertTrue(logs.has(Level.INFO, "Applied paladins " + VERSION + " compatibility resource: " + path),
					"Expected the applied line: " + logs.messages());
			}
		}
	}

	@Test
	void keepsUpstreamForOtherVersionOrChangedFile() throws IOException {
		String path = path("crusader_armor_head");
		byte[] upstream = readRaw("upstream/paladins/" + VERSION + "/" + path);
		try (ResourcePatchResolverTest.LogCapture logs = ResourcePatchResolverTest.LogCapture.attach()) {
			assertNull(ResourcePatchResolver.resolve(ResourcePatchResolverTest.createMockModContainer("paladins", "3.1.4.1+26.3"),
				path, () -> new ByteArrayInputStream(upstream)));
			assertTrue(logs.has(Level.WARN, "Skipping paladins resource patch for " + path), logs.messages().toString());
		}

		byte[] changed = new String(upstream, StandardCharsets.UTF_8).replace("equipment", "misc").getBytes(StandardCharsets.UTF_8);
		try (ResourcePatchResolverTest.LogCapture logs = ResourcePatchResolverTest.LogCapture.attach()) {
			IoSupplier<InputStream> resolved = ResourcePatchResolver.resolve(
				ResourcePatchResolverTest.createMockModContainer("paladins", VERSION), path, () -> new ByteArrayInputStream(changed));
			assertNotNull(resolved);
			try (InputStream in = resolved.get()) {
				assertArrayEquals(changed, in.readAllBytes(), "A changed upstream file must pass through unchanged");
			}
			assertTrue(logs.has(Level.WARN, "SHA-256 mismatch (expected " + RECIPES.get("crusader_armor_head")), logs.messages().toString());
		}
	}

	private static String path(String name) {
		return "data/paladins/recipe/" + name + ".json";
	}

	private static byte[] readRaw(String resource) throws IOException {
		try (InputStream input = HealerArmorRecipePatchTest.class.getClassLoader().getResourceAsStream(resource)) {
			assertNotNull(input, "Missing test resource: " + resource);
			return input.readAllBytes();
		}
	}

	private static JsonObject parse(byte[] bytes) {
		return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
