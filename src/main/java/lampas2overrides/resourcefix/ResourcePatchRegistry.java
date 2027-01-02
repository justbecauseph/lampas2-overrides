package lampas2overrides.resourcefix;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Registry of known-defective mod resources targeted for virtual patching.
 * Each entry is strictly version-gated and SHA-256 fingerprinted against upstream releases.
 */
public final class ResourcePatchRegistry {

	private static final Map<ResourcePatchKey, ResourcePatch> PATCHES = new HashMap<>();
	/** Declared versions per normalized "modId|path"; the resolver asks for these on every unpatched resource. */
	private static final Map<String, List<String>> VERSIONS = new HashMap<>();
	/**
	 * Normalized mod IDs that have at least one patch. Every resource of every Fabric mod pack passes through the
	 * resource hooks, and only these mods need the key, version and path work.
	 */
	private static final Set<String> PATCHED_MOD_IDS = new HashSet<>();
	private static final Map<String, ResourceTransform> TRANSFORMS = new HashMap<>();
	private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	static {
		// 1. Formations Overworld 1.0.5+c - The loot tables are already 26.2-compatible; only pack.mcmeta needs the format range.
		register(new ResourcePatch(
			"formationsoverworld",
			"1.0.5+c",
			"pack.mcmeta",
			"ffa966eb7835cc4de1273945333236331eff33116e918869e4e29c881b39f940",
			"lampas2-overrides/resource-patches/formationsoverworld/1.0.5+c/pack.mcmeta"
		));

		// 2. Grim Kingdoms Lost Structures Ruins 2.0.3 - Missing supported_formats in pack.mcmeta
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins",
			"2.0.3",
			"pack.mcmeta",
			"a43a389339936bfb6171776a5d41dba3acf4aab2087ad8ad1eb84c11d09018c4",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/pack.mcmeta"
		));

		// Grim Kingdoms 2.0.3 - zero-level enchantments in audited structure items.
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/plains/glimmervault_fortress_plains.nbt",
			"ceaad2f0e6d5b1075872c4a9ea117e51d8cd12542b6a913b67df486ab5795651",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/plains/glimmervault_fortress_plains.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/plains/sandfell_outpost.nbt",
			"cbdeabe0a9b552f4b605c2686c3f52cd76d12844eb376627ecc10f769939396f",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/plains/sandfell_outpost.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/snowy/blackridge_watch.nbt",
			"008469e97c9ef31779adc77bfec7e0c2c14d92559092f102650a3a62c0f82462",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/snowy/blackridge_watch.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/snowy/frozen_onion_fort2.nbt",
			"26314ba4c97bb852b50867c8f215e101714a9168314663c984b2523fc1e90475",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/snowy/frozen_onion_fort2.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/snowy/glimmervault_fortress.nbt",
			"dec9c010ddf102cde7a6f2188e248705b11776422cec5e149d98954b882c47f4",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/snowy/glimmervault_fortress.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/snowy/winterhold_citadel.nbt",
			"8c6674cf35602fa52886a2725b5aca69451c0fc28d57fd8221b7a9ab67d1ef7e",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/snowy/winterhold_citadel.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/taiga/blackridge_watch_taiga.nbt",
			"46ef7b657cec178141ecf98d00fc8e3f8f65bf0528cca492f7253507e6a20249",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/taiga/blackridge_watch_taiga.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/taiga/winterhold_citadel_taiga.nbt",
			"2dc471af463c7df181e0851cfe65f8c85bbc698a7c240a4e6207e0edfe564617",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/taiga/winterhold_citadel_taiga.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/water/ship3.nbt",
			"241a5a5172d04610627f889395668f456b350f4884d29078b50e80a30fb0afa7",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/water/ship3.nbt"
		));
		register(new ResourcePatch(
			"mr_grim_kingdomsloststructuresruins", "2.0.3",
			"data/grim_kingdoms/structure/water/ship9.nbt",
			"d5e0b3fd913cc5cfc48c272346b9c43fb0e64d684f007fff5034023e1fab85aa",
			"lampas2-overrides/resource-patches/mr_grim_kingdomsloststructuresruins/2.0.3/data/grim_kingdoms/structure/water/ship9.nbt"
		));

		// 3. Pyrite 0.19.2+26.2 - Builtin datapack pack.mcmeta files with max format 81 instead of 107
		register(new ResourcePatch(
			"pyrite",
			"0.19.2+26.2",
			"resourcepacks/pyrite_azalea/pack.mcmeta",
			"c8fb5ec87aece1041b99e9910d6f7e07b6dc96f3027b0ec8eae27b3463f90d0d",
			"lampas2-overrides/resource-patches/pyrite/0.19.2+26.2/resourcepacks/pyrite_azalea/pack.mcmeta"
		));
		register(new ResourcePatch(
			"pyrite",
			"0.19.2+26.2",
			"resourcepacks/pyrite_crafting_tables/pack.mcmeta",
			"31ce98a55a3b820c736e344379ca8e11cd778b6fb614cfdd1ba20bd6eff1bba0",
			"lampas2-overrides/resource-patches/pyrite/0.19.2+26.2/resourcepacks/pyrite_crafting_tables/pack.mcmeta"
		));
		register(new ResourcePatch(
			"pyrite",
			"0.19.2+26.2",
			"resourcepacks/pyrite_mushrooms/pack.mcmeta",
			"a1dff9a4b637842f2df0c680dd15e765a2ba99f41aa722b1b8f88201314104d5",
			"lampas2-overrides/resource-patches/pyrite/0.19.2+26.2/resourcepacks/pyrite_mushrooms/pack.mcmeta"
		));
		register(new ResourcePatch(
			"pyrite",
			"0.19.2+26.2",
			"resourcepacks/pyrite_oddities/pack.mcmeta",
			"8876a1008cf065aeb81b74e3fae0a7439f098b22cc6dbc11058395f4f1558188",
			"lampas2-overrides/resource-patches/pyrite/0.19.2+26.2/resourcepacks/pyrite_oddities/pack.mcmeta"
		));

		// 4. Easter's Delight 1.3.1 - Builtin recipe override pack.mcmeta missing supported_formats
		register(new ResourcePatch(
			"eastersdelight",
			"1.3.1",
			"resourcepacks/farmersdelight_overrides/pack.mcmeta",
			"f9a0ce7a98f832eb2f246c521c39c937a1ddef167b56718312584f340b14ed82",
			"lampas2-overrides/resource-patches/eastersdelight/1.3.1/resourcepacks/farmersdelight_overrides/pack.mcmeta"
		));

		// 5. Wilder Wild 4.3.3 - stone pool's radius 15 reaches chunk distance 2
		// under FrozenLib's +1 sampling and four-neighbor exposure checks with C2ME's write radius 1.
		register(new ResourcePatch(
			"wilderwild",
			"4.3.3",
			"data/wilderwild/worldgen/configured_feature/stone_pool.json",
			"59cf59a1c1e86f9627361e1dcec3250b81d535c6e84ff7c3b2950d9b90f2efe4",
			"lampas2-overrides/resource-patches/wilderwild/4.3.3/data/wilderwild/worldgen/configured_feature/stone_pool.json"
		));

		// 5b. Spanish Delight Refabricated 26.2-1.0.11 - the wild crops' placement predicates match #minecraft:dirt, which 26.1
		// narrowed to dirt, coarse dirt and rooted dirt, so they miss grass blocks, mud and moss blocks. The replacements match
		// minecraft:substrate_overworld instead, as Farmer's Delight Refabricated 26.2-3.6.30 does for its wild crops.
		register(new ResourcePatch(
			"spanishdelight",
			"26.2-1.0.11",
			"data/spanishdelight/worldgen/configured_feature/wild_garlic.json",
			"be5683c98d1debabf5953655e95f8e7cfcee48c5b7c7738f971fd55af4f33999",
			"lampas2-overrides/resource-patches/spanishdelight/26.2-1.0.11/data/spanishdelight/worldgen/configured_feature/wild_garlic.json"
		));
		register(new ResourcePatch(
			"spanishdelight",
			"26.2-1.0.11",
			"data/spanishdelight/worldgen/configured_feature/wild_green_pepper.json",
			"4455e65c6c9f24075ccf40a1424b31e52cc45ca1edfa2a52143e40937fb7d2a8",
			"lampas2-overrides/resource-patches/spanishdelight/26.2-1.0.11/data/spanishdelight/worldgen/configured_feature/wild_green_pepper.json"
		));
		register(new ResourcePatch(
			"spanishdelight",
			"26.2-1.0.11",
			"data/spanishdelight/worldgen/configured_feature/wild_red_pepper.json",
			"c3ea5d6b34fd7a178c4268554257c11ab0123ca207b1821986927f04e455eded",
			"lampas2-overrides/resource-patches/spanishdelight/26.2-1.0.11/data/spanishdelight/worldgen/configured_feature/wild_red_pepper.json"
		));

		// 6. Rogues 3.1.3.003+26.2 - Sharpness rewritten as +8% per level of base attack damage plus flat
		// attack-damage modifiers (weapon damage, Strength). Restores flat Sharpness (Apothic Enchanting's
		// definition) and keeps the damage exclusive set so Sharpness cannot stack with Smite or Bane.
		register(new ResourcePatch(
			"rogues",
			"3.1.3.003+26.2",
			"data/minecraft/enchantment/sharpness.json",
			"fe176357898633059d7e37643e19115d25352725a0015630f92f39b2f96f620e",
			"lampas2-overrides/resource-patches/rogues/3.1.3.003+26.2/data/minecraft/enchantment/sharpness.json"
		));

		// 7. Paladins and Rogues 3.1.3.003+26.2 aeternium weapons (BetterEnd-gated) - the handle key is the list
		// ["#c:wood_sticks", "minecraft:stick"]; a 26.2 ingredient list holds item ids only, so the tag entry fails to
		// parse and the recipe is dropped. The replacement uses "minecraft:stick", as upstream 3.1.4.1+26.3 does.
		aeterniumRecipe("paladins", "claymore", "fa5e637b0bc9a4c9a44d38e42cd1fa846d9430e76e835a3c8c283975b431c82c");
		aeterniumRecipe("paladins", "great_hammer", "820b2782dbf37a61ddf3722eb1a40354fad5ef75a015cc08b50bb0dbcff33622");
		aeterniumRecipe("paladins", "mace", "67265d2248c2c53c82217fed21f3f75b3bf449a936fa5f1ad423629cf8dd07fa");
		aeterniumRecipe("rogues", "dagger", "50d78f25dda5b29943529d6ca91225e4fceb403cdb387cce6d3e85353420e1e8");
		aeterniumRecipe("rogues", "double_axe", "25abbc0b23f2aa5485351370763990f008d4af0bb424d0b30ed8ea675824a648");
		aeterniumRecipe("rogues", "glaive", "b2da2ec235865b2f1e9613f764199904db61d00718bc5ef1c4a7e02ecef89fdf");
		aeterniumRecipe("rogues", "sickle", "2277d4e7cb73b661c964dad281e116c86c9dbeb08e7abe0abc6784fa38613483");

		// 7b. Paladins 3.1.3.003+26.2 healer armor (Issue 436) - Crusader Armor and Prior Robe recipes require
		// minecraft:ghast_tear (Nether-gated), while all other tier-2 RPG Series armor is Overworld-craftable.
		// Replaces "T": "minecraft:ghast_tear" with "T": "minecraft:amethyst_shard" (ruby_holy_staff untouched).
		paladinsRecipe("crusader_armor_head", "bd64f332061bc646245ebaef407a1e7801146f9fe4420c21e64447c53c58968e");
		paladinsRecipe("crusader_armor_chest", "7ffaacedc2cc0be279bb5b1ab402bdd78b2effc4e237db193bd927ad2e10fbdf");
		paladinsRecipe("crusader_armor_legs", "5d76e36f03acb14c2057933e8e340a37198433cb9a1eef3f07cb80ba5df626f5");
		paladinsRecipe("prior_robe_head", "99ee9592d22f480fb504eb82a555677369eeabd4fbc74751a5c48824bcfbc42e");
		paladinsRecipe("prior_robe_chest", "aeebe24b8145af8a2965f55063376d1b1c1206edfefe2c4b003a1463f4c2088d");
		paladinsRecipe("prior_robe_legs", "d7aead2c6f750cf349ef336d33790d9fdf9bac1625be4e2b85ef3708d30bf858");

		// 8. RPG Series 26.2 spells - martial cooldowns stop scaling with haste (D3 P1), twelve crowd-control
		// apply limits reach the End top band at Pinnacle (D9), Fire Wall and the Meteor burning ground deal
		// 0.4 x their upstream damage, eleven healing spells add a share of c x max health to their heal (HEAL: 0.1 to 0.25 per spell),
		// Archer Entangling Roots & Rain of Arrows tuning, Arcane Missile & Beam cleave, and FB-57 short-range parity.
		// 81 patches across seven jars.
		RpgSeriesSpellPatches.registerAll(ResourcePatchRegistry::register);

		// 9. Waystone template pools. These pools are the only places Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2
		// and Trek B0.6.2 place Waystones blocks (the four Structory *fwaystone pools place Fabric Waystones blocks).
		// The Structory and Dungeons pools are emptied: each replacement is the upstream pool with its single element
		// replaced by minecraft:empty_pool_element, which JigsawPlacement skips without the "Empty or non-existent pool"
		// warning, leaving the jigsaw's final_state. Trek's eight pools place Waystones' 6x6x6 village plaza
		// (waystones:village/*), so each is repointed to lampas:village/waystone_plaza/common or
		// lampas:village/waystone_plaza/desert, copies of those plaza templates without the two waystone blocks.
		String structoryDir = "data/structory_towers/worldgen/template_pool/waystones/";
		waystonePool("structory_towers", "1.0.17", structoryDir + "deepslate_brick_fwaystone.json",
			"414c87b5791dc3024701f32bbacb671e3d283eac8d9746c0f48edc4a7e349dc5");
		waystonePool("structory_towers", "1.0.17", structoryDir + "desert_fwaystone.json",
			"df3c673cacc178d663608c4d2486ecedadf951933449f3aeb0838514749fa831");
		waystonePool("structory_towers", "1.0.17", structoryDir + "fwaystone.json",
			"3d6286a4feabb69a1d732adeca90c6596e61e8b1db2016d7b187c830cd3740be");
		waystonePool("structory_towers", "1.0.17", structoryDir + "mossy_waystone.json",
			"b19f8302dd87c95ef7d68d5e73a3023fbc39b536b6dfaa968f7cd83d281bcdf6");
		waystonePool("structory_towers", "1.0.17", structoryDir + "sandy_waystone.json",
			"05d6a77429eccaa0a0b47e4ead47de8da5070443d32d05a64d887345ee32062f");
		waystonePool("structory_towers", "1.0.17", structoryDir + "stone_brick_fwaystone.json",
			"a2954c63280174b461cee4759de15c807cdfa2ba442a7344ede8640c8bcac9a4");
		waystonePool("structory_towers", "1.0.17", structoryDir + "waystone.json",
			"4894004faeaa002d735c334777ec72227758e7f5a5adfddf8d8b429c9db402ee");

		String dungeonsDir = "data/nova_structures/worldgen/template_pool/shrine/waystone/";
		waystonePool("mr_dungeons_andtaverns", "5.3.2", dungeonsDir + "waystone.json",
			"b103d4054cde7d17c49cc65bdf2b328997368f9323f7d4dac2a366e2f2186df1");

		// 9b. Dungeons and Taverns 5.3.2 - remove internal marker/jockey-bug enchantments plus antidote, ghasted and
		// gravity from #minecraft:treasure so Treasure Shelves cannot roll broken or internal enchantments.
		register(new ResourcePatch(
			"mr_dungeons_andtaverns",
			"5.3.2",
			"data/minecraft/tags/enchantment/treasure.json",
			"330dbf8fb0f3a84091d68ecaeaf4a2fa5fa06f66f42b31d4e621f4dfcab271a2",
			"lampas2-overrides/resource-patches/mr_dungeons_andtaverns/5.3.2/data/minecraft/tags/enchantment/treasure.json"
		));

		String trekDir = "data/trek/worldgen/template_pool/village/waystone/";
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "cherry.json",
			"850017bd0e275709407cda7e963c645c959a295de194512ce6b1b70647f61f4a");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "desert.json",
			"f7ae2a4357695fcf59a65a172173472dfc2d00e9cdbe6d59e341a28074e80eb5");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "plains.json",
			"0331ef5ca14d7ea87eeb07d391d0b796e81f839b00b5577bdd47fd997a760e92");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "savanna.json",
			"1296c2e4f8c2e60780f6c2d0b5d78e2f6b54a8265741e7b13bb4e41311ec3cbf");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "snowy.json",
			"b26d176c1195cc1878ad8aed82738533a54550cb033d5298d4224ec13def068a");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "swamp.json",
			"08cd294d0e03f6aa3d9752eca5e372ecc4f3924bbba9fefb2c641d7887804529");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "swamp_vanilla.json",
			"7bcb0ac8c4a5155371faf811fc6eb720892b4c3f12eb1f3f731f9a38eefa0585");
		waystonePool("mr_trek", "1-B0.6.2", trekDir + "taiga.json",
			"272f6f0e894f8fe61fa811856cb3af93baa6e33a2ad4db25c022cbe3b021a8c6");

		// 10. Ender Zoology (any version, audited on 26.2.0) - Repellent ships with max_level 4, which Apothic
		// Enchanting scales up to VI (creative tabs, anvil, Enchantment Library) and Infested Zombie loot rolls up to IV.
		// Cap max_level to 1 in place so it stays a single-level enchantment like Rebounding across Ender Zoology updates.
		registerTransform(new ResourceTransform(
			"enderzoology",
			"data/enderzoology/enchantment/repellent.json",
			"26.2.0",
			ResourcePatchRegistry::capEnchantmentMaxLevelToOne
		));

		VERSIONS.replaceAll((resource, versions) -> versions.stream().sorted().toList());
	}

	private static void register(ResourcePatch patch) {
		ResourcePatchKey key = ResourcePatchKey.of(patch.modId(), patch.expectedVersion(), patch.resourcePath());
		// Keys are normalized, so two spellings of one version would otherwise replace each other silently.
		if (PATCHES.put(key, patch) != null) {
			throw new IllegalStateException("Duplicate resource patch " + key);
		}
		VERSIONS.computeIfAbsent(resourceKey(key.modId(), key.resourcePath()), resource -> new ArrayList<>())
			.add(patch.expectedVersion());
		PATCHED_MOD_IDS.add(key.modId());
	}

	private static void registerTransform(ResourceTransform transform) {
		String normMod = transform.modId().toLowerCase(Locale.ROOT);
		String normPath = ResourcePatchResolver.normalizePath(transform.resourcePath()).toLowerCase(Locale.ROOT);
		String key = resourceKey(normMod, normPath);
		if (TRANSFORMS.put(key, transform) != null) {
			throw new IllegalStateException("Duplicate resource transform " + key);
		}
		PATCHED_MOD_IDS.add(normMod);
	}

	private static byte[] capEnchantmentMaxLevelToOne(byte[] originalBytes) {
		JsonElement parsed = JsonParser.parseString(new String(originalBytes, StandardCharsets.UTF_8));
		if (!parsed.isJsonObject()) {
			throw new IllegalStateException("Expected JSON object");
		}
		JsonObject json = parsed.getAsJsonObject();
		json.addProperty("max_level", 1);
		return PRETTY_GSON.toJson(json).getBytes(StandardCharsets.UTF_8);
	}

	private static void aeterniumRecipe(String modId, String weapon, String upstreamSha256) {
		String path = "data/" + modId + "/recipe/aeternium_" + weapon + ".json";
		register(new ResourcePatch(modId, "3.1.3.003+26.2", path, upstreamSha256,
			"lampas2-overrides/resource-patches/" + modId + "/3.1.3.003+26.2/" + path));
	}

	private static void paladinsRecipe(String name, String upstreamSha256) {
		String path = "data/paladins/recipe/" + name + ".json";
		register(new ResourcePatch("paladins", "3.1.3.003+26.2", path, upstreamSha256,
			"lampas2-overrides/resource-patches/paladins/3.1.3.003+26.2/" + path));
	}

	private static void waystonePool(String modId, String version, String path, String upstreamSha256) {
		register(new ResourcePatch(modId, version, path, upstreamSha256,
			"lampas2-overrides/resource-patches/" + modId + "/" + version + "/" + path));
	}

	private static String resourceKey(String normalizedModId, String normalizedPath) {
		return normalizedModId + "|" + normalizedPath;
	}

	/**
	 * Whether any patch, for any version, targets this mod. False means no resource of the mod can be patched or warned
	 * about, so callers may skip it entirely. Fabric mod IDs are lowercase, so the lowercase call does not allocate.
	 */
	public static boolean hasPatchesFor(String modId) {
		return modId != null && PATCHED_MOD_IDS.contains(modId.toLowerCase(Locale.ROOT));
	}

	public static ResourcePatch findPatch(String modId, String version, String resourcePath) {
		return PATCHES.get(ResourcePatchKey.of(modId, version, resourcePath));
	}

	public static ResourcePatch findPatch(String modId, String resourcePath) {
		String normMod = modId.toLowerCase(Locale.ROOT);
		String normPath = ResourcePatchResolver.normalizePath(resourcePath).toLowerCase(Locale.ROOT);
		for (Map.Entry<ResourcePatchKey, ResourcePatch> entry : PATCHES.entrySet()) {
			if (entry.getKey().modId().equals(normMod) && entry.getKey().resourcePath().equals(normPath)) {
				return entry.getValue();
			}
		}
		return null;
	}

	/** Registered versions, as declared, of every patch for this mod resource. */
	public static List<String> registeredVersions(String modId, String resourcePath) {
		String normMod = modId.toLowerCase(Locale.ROOT);
		String normPath = ResourcePatchResolver.normalizePath(resourcePath).toLowerCase(Locale.ROOT);
		return VERSIONS.getOrDefault(resourceKey(normMod, normPath), List.of());
	}

	public static Map<ResourcePatchKey, ResourcePatch> getAllPatches() {
		return Collections.unmodifiableMap(PATCHES);
	}

	public static ResourceTransform findTransform(String modId, String resourcePath) {
		if (modId == null || resourcePath == null) {
			return null;
		}
		String normMod = modId.toLowerCase(Locale.ROOT);
		String normPath = ResourcePatchResolver.normalizePath(resourcePath).toLowerCase(Locale.ROOT);
		return TRANSFORMS.get(resourceKey(normMod, normPath));
	}

	public static Map<String, ResourceTransform> getAllTransforms() {
		return Collections.unmodifiableMap(TRANSFORMS);
	}

	private ResourcePatchRegistry() {
	}
}
