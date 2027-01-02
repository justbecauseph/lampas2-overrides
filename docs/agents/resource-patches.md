# Virtual resource patches (`resourcefix`)

Common-side. `ResourcePatchResolver` serves replacement bytes for defective mod resources; nothing on
disk is modified. Replacement assets live under `src/main/resources/lampas2-overrides/resource-patches/<mod>/<version>/`.

```
ResourcePatchKey          composite key (modId, version, resourcePath)
ResourcePatchRegistry     registered patches with upstream SHA-256 fingerprints
ResourcePatchResolver     runtime virtual patch resolver
ResourcePatch             immutable patch rule record
RpgSeriesSpellPatches     81 RPG Series spell patches, one Target per jar (see rpg-spells.md)
```

Current targets: `pack.mcmeta` and worldgen resources for Formations Overworld, Grim Kingdoms, Pyrite,
Easter's Delight, Wilder Wild 4.3.3 (stone-pool radius), Spanish Delight 26.2-1.0.11, Structory: Towers
1.0.17, Dungeons and Taverns 5.3.2 and Trek B0.6.2 waystone pools; Rogues 3.1.3.003+26.2 Sharpness; Ender
Zoology 26.2.0 Repellent; the seven Paladins and Rogues aeternium weapon recipes; the six Paladins
3.1.3.003+26.2 healer armor recipes (`crusader_armor_{head,chest,legs}` and `prior_robe_{head,chest,legs}`,
replacing `minecraft:ghast_tear` with `minecraft:amethyst_shard`, Issue 436); the 81 RPG Series spells.

## How patches are keyed and gated

- **Keyed by mod ID, exact version and resource path.** A patch for one release never applies to another,
  and each patch fails closed on a changed SHA-256. A registered patch whose mod is present at another
  version logs WARN, like a SHA-256 mismatch, so an upstream update cannot silently drop a patch.
- **Fast path.** `ModNioPackResourcesMixin` and `ResourcePatchResolver.resolve` return first when
  `ResourcePatchRegistry.hasPatchesFor(modId)` is false. Before this, every resource of all ~250 mods built
  a `ResourcePatchKey`, which runs `Version.parse` (about 0.2-0.7 µs a resource; 74k data and 111k asset
  files in the server mods). The check is by mod ID only, so the WARN for an unregistered version still
  fires; keep it that way.
- **Fabric Loader drops leading zeros from version components.** It rebuilds a semantic version's friendly
  string from parsed integers, so Rogues' declared `3.1.3.003+26.2` reaches the resolver as `3.1.3.3+26.2`
  (what the server's mod list prints). `ResourcePatchKey` normalizes registered versions through
  `Version.parse(...).getFriendlyString()`; register the version the upstream `fabric.mod.json` declares,
  and the `Applied …` line prints that registered form.
- **The registry loader reads data through `listResources`; `getResource` serves direct lookups.** The
  resource mixin wraps both.
- **The resolver requires readable originals for binary NBT replacements.**
- **Patches to synced registries must also run on clients.** For a registry entry from a pack the client
  also has (a known pack, which Fabric API declares for each mod pack), the server sends no contents and
  the client decodes its own copy through `getResource`. A client without the matching overrides version
  shows the unpatched data (e.g. Rogues' Sharpness in tooltips while the server applies flat damage). The
  pipeline ships this jar with `side = "both"`; the client path has not been probed.

## Formations Overworld 1.0.5+c

Needs only the root `pack.mcmeta` patch: its audited loot tables contain no exact `minecraft:chain` item
reference. Provenance: `docs/evidence/formations-overworld-1.0.5c.json`.

## Waystone pools (Structory: Towers, Dungeons and Taverns, Trek)

- **Use `minecraft:empty_pool_element`, not an empty `elements` list.** `JigsawPlacement` logs `Empty or
  non-existent pool` for a zero-size pool that is not `minecraft:empty`, and breaks out silently on the
  empty element.
- **Trek's pools are repointed, not emptied.** Their element is Waystones' whole 6x6x6 village plaza
  (`waystones:village/*`), so an empty pool would also remove the plaza. Each Trek replacement points at
  `lampas:village/waystone_plaza/common` or `lampas:village/waystone_plaza/desert`, copies of Waystones
  26.2.0.13's plaza templates with the two waystone blocks set to air, in
  `src/main/resources/data/lampas/structure/village/waystone_plaza/`. Waystones skips a
  `village/*/waystone` piece within 100 blocks of one placed earlier (`SinglePoolElementMixin`, matching on
  the template path); the repointed plaza no longer matches, so it is placed in every Trek town center
  that has room for it.

## Rogues Sharpness

- **Sharpness belongs to Rogues on this pack.** Fabric API orders mod data packs alphabetically by mod ID
  unless a mod declares `fabric:resource_load_order`, so Rogues' `data/minecraft/enchantment/sharpness.json`
  (+8% per level of base attack damage plus flat attack-damage modifiers) beats Apothic Enchanting's and
  vanilla's. A resource patch is used instead of a later-loading pack because it is version- and SHA-gated
  and WARNs when Rogues changes.
- The replacement is Apothic Enchanting's flat definition plus `exclusive_set:
  #minecraft:exclusive_set/damage`, which equals vanilla 26.2 Sharpness. Apothic Enchanting's
  `exclusive_set/damage` tag carries a NeoForge-style `remove: [minecraft:sharpness]` that Fabric ignores
  (the probe decoded the tag with Sharpness still in it), so vanilla Smite and Bane also exclude
  Sharpness. Keep Sharpness' own `exclusive_set` so the exclusion holds if that tag changes.
- `tools/rogues-sharpness-probe/run.py` checks both `listResources` and `getResource` on a dedicated
  server. Evidence: `docs/evidence/rogues-sharpness.json`.

## Grim Kingdoms 2.0.3 zero-level enchantments

Grim Kingdoms ships zero-level entries inside item component enchantment `levels` maps — an
invalid-value defect, separate from the Trinkets schema issue. Ten exact resource/version/SHA-gated
replacements remove only the 32 audited zero entries; do not pre-migrate DataVersion or bypass vanilla
DFU. Provenance and paths: `docs/evidence/grim-zero-enchantments.json`;
`tools/repair_grim_zero_enchantments.py` reproduces/verifies the assets using nbtlib 2.0.4. Full
Minecraft `NbtIo` equality tests preserve all other fields. Live placement is unverified.

## Ender Zoology Repellent

Ender Zoology (`enderzoology`, audited on `26.2.0`, `EnderZoology-v26.2.0-mc26.2.x-Fabric.jar`) ships
`data/enderzoology/enchantment/repellent.json` with `"max_level": 4`, which Apothic Enchanting scales up
to VI and Infested Zombie loot rolls up to IV. Instead of a version- and SHA-256-gated replacement,
`ResourcePatchRegistry` registers an ungated `ResourceTransform` for `enderzoology` +
`data/enderzoology/enchantment/repellent.json` that parses the upstream JSON object and sets `"max_level": 1`
in place while preserving all other fields across any Ender Zoology version (falling back to the original
bytes with a `WARN` if the JSON fails to parse or is not an object). With `max_level` at 1,
`ApothicEnchanting.computeDefaultMaxLevel()` returns 1 and `getMaxLootLevel()` / `getMaxAnvilCombineLevel()`
fall back to 1 (matching `apothic_enchanting:rebounding`). Enchantments are a synced registry, so clients
also need this mod (`side = "both"`).

## Dungeons and Taverns 5.3.2 enchantment tags and third-party enchantment caps

- **Curated `#minecraft:treasure` and `#minecraft:tradeable` tags:** `mr_dungeons_andtaverns` `5.3.2` adds
  internal marker/jockey-bug enchantments (`boss_behaviour`, `boss_nether`, `shulker_boss`, `shulker_miniboss`,
  `librarian_level_checker`, `tavern_level_checker`, `jockey/spawn_chicken_jockey`, `jockey/spawn_stray_horseman`)
  plus `antidote`, `ghasted`, and `gravity` to `#minecraft:treasure`. A version- and SHA-256-gated resource patch
  replaces `mr_dungeons_andtaverns`'s `data/minecraft/tags/enchantment/treasure.json` in place, and the built-in
  `dungeons_and_taverns_5_3_2_optimizations` datapack also ships `"fabric:remove"` entries for both
  `#minecraft:treasure` and `#minecraft:tradeable` (since Fabric Tag API v1 requires `"fabric:remove"` and applies
  removals in pack load order after mod packs).
- **Third-party `enchantment_info.json` data map:** `src/main/resources/data/apothic_enchanting/data_maps/enchantment/enchantment_info.json`
  merges (no `"replace": true`) `max_level` and `level_cap` caps for 15 third-party modded enchantments
  (`apothic_spawners`, `farmersdelight`, `combat_roll`, `spell_power`, `nova_structures`) alongside `Apothic-Enchanting`'s
  own `minecraft:*` and `apothic_enchanting:*` entries via Placebo's `FabricDataMaps`.
