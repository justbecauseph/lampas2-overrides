# Built-in datapack replacements

All common-side; they must also run on a dedicated server. `datapack/DatapackReplacement` registers a
built-in pack gated on mod version and SHA-256 fingerprints of the upstream resources it replaces
(`ResourceFingerprint`); `registerAnyVersion` skips the version check and, with an empty resource map,
the fingerprints. A version or fingerprint mismatch logs that the pack remains disabled.

| Package | Pack under `src/main/resources/resourcepacks/` | Gate |
|---|---|---|
| `incendium` | `incendium_5_5_1_optimizations` | Incendium Legacy 5.5.1 + function/predicate fingerprints |
| `buildersboundry` | `builders_boundry_0_2_optimizations` | Builder's Boundry 0.2 + fingerprints |
| `dungeonstaverns` | `dungeons_and_taverns_5_3_2_optimizations` | Dungeons and Taverns 5.3.2 + fingerprints |
| `gardenersdream` | `gardeners_dream_optimizations` | none (any version; audited on 2.6.1) |
| `stoneholm` | `stoneholm_2_1_1_fixes` | Underground Village 2.1.1 + fingerprints of all six targets |

General 26.2 command facts these overrides rely on:

- `@e[type=…]` still walks the whole loaded entity list: `EntityLookup.getEntities` filters after
  iteration.
- `@s` still resolves an entity removed earlier in the same function, so use `return run` after any path
  that can `kill @s`.
- `execute if predicate <id>` resolves the ID when the function is compiled, so a predicate that fails to
  load drops the whole function; `execute if entity @s[predicate=…]` just evaluates false.
- `LootCommand#drop` evaluates the loot table (and any Placebo loot modifiers) before resolving the
  target selector, so `loot replace entity @e[...]` rolls loot even when nothing matches.
- Only `distance`, `x/y/z` and `dx/dy/dz` call `EntitySelectorParser.setWorldLimited`; an unlimited
  selector loops over `getAllLevels()`.

## Incendium (`incendium`)

`IncendiumOptimization` fingerprints Incendium and registers the version-specific pack;
`IncendiumCompatibility` holds the version profiles and upstream-function fingerprints. 5.5.1 is the only
supported release. The pack keeps upstream's freezing delegate (`entity/chilling`), removes the redundant
20 Hz entity-ID scan and throttles living mob initialization. Unknown versions or tampered functions
disable it fail-closed.

- **The entity ID is a 15-bit hit-matching key shared by players and living mobs.** `entity_id/init`
  increments `$current.id` before assignment, so rollover must start when the counter is 32767, reassign
  all existing owners, exclude the caller during that repair, and let `entity_id/check` initialize the
  caller once after reset. Non-living entities in the `other` tag do not call the ID allocator.
- **Held-item gate.** The `player/main` override moves upstream's seven consecutive held-item lines into
  `player/lampas_held_items` behind `incendium:lampas/holds_incendium_item` (main hand, off hand or head
  with `custom_data` `{incendium:{}}`; `CustomData.matchedBy` calls `NbtUtils.compareNbt(expected,
  actual, true)`, which treats an expected compound as a subset). That is only sound while each of the
  seven lines' selectors includes at least one predicate requiring an `incendium` custom-data compound in
  the main hand, off hand or head (the two `check_arrow` lines also test `holding/loaded`, which reads only
  `charged_projectiles`, but each ANDs it with `holding/firestorm` or `holding/holy_wrath`). The profile
  fingerprints those ten predicate files; `IncendiumCompatibilityTest` rebuilds upstream `player/main`
  from the two files and checks its SHA-256. Keep the gate in the selector form (see above).
- **Frozen-mob gate.** `$lampas.frozen` in `in.dummy` is armed for 200 ticks by
  `item/chilling_blade/on_hit` and run down and re-armed by `clocks/lampas_frozen`. Only sound while
  `on_hit` is the one function that sets `in.frozen`; in 5.5.1 `in.frozen` appears only in `load`,
  `clocks/main`, `entity/chilling` and `item/chilling_blade/on_hit`. Re-check both gates by searching
  every function and predicate before widening the profile to another release.
- **The helper marker needs overworld chunk [0, 0] loaded.** `technical/summon_helper` counts
  `in.helper_entity` markers with `@e`, which cannot see entities in unloaded chunks, and summons a new
  one whenever the count is not 1. Upstream force-loads [0, 0] only from `technical/load`. On the live
  server that force-load is gone after load even though `load.status` shows Incendium's load ran (14 Oct
  2026; the mod that removes or blocks it is unidentified, and a Fabric API + Incendium server keeps it),
  so every call summoned another marker (94,300 markers). The override re-adds the force-load before each
  count rather than skipping the summon, because `misc/aim` needs a helper to compute launch vectors.
- **`loot replace` guards.** `entity/other/init`'s three armor-stand `loot replace` lines are guarded with
  `execute if entity @s[...]`, and `player/1s`'s two pillory lines move into `player/lampas_pillory` behind
  `execute if entity @e[type=armor_stand,tag=in.pillory,distance=..30,limit=1]`. Both upstream files are
  fingerprinted in `IncendiumCompatibility`.

Verify: startup logs `Enabled the version-gated Incendium <version> performance datapack`, and
`/datapack list enabled` includes the Lampas2 Incendium pack.
- ID rollover: set `$current.id` in `in.eid` to `32767`, spawn a living mob. Within five ticks the new mob
  and all previously initialized mobs and players must have unique IDs in `0..32767`; none may keep 32768
  or lose its `in.eid_*` bit tags.
- Helper: `/forceload query 0 0` in the overworld reports force-loaded, and
  `/execute store result score #n in.dummy if entity @e[type=marker,tag=in.helper_entity]` settles at 1
  within two 7-second clock cycles, including on a world that already holds duplicate markers.
- Held items: with an Incendium item only in the main hand, only in the off hand, or only on the head,
  `execute as @p if predicate incendium:lampas/holds_incendium_item` succeeds; with Incendium items only
  in other slots it fails.
- Frozen: a Chilling Blade hit sets `$lampas.frozen` to 200, the mob's `in.frozen` counts down while
  positive, and the score is re-armed to 200 when it reaches 0 while the mob is still frozen.

## Builder's Boundry (`buildersboundry`)

- Furniture is item frames tagged `acs.acc.block` plus one type tag and a face tag. Upstream's `acs/main`
  scans with 26 separate `@e[tag=…]` selectors; the override does one walk and dispatches with
  `@s[tag=…]`. Its delete/face functions `kill @s`, so the per-entity function uses `return run` after any
  path that can remove it.
- The `acs.place` reset must stay after the scan: `face/top` and `face/side` give the item back to
  `@p[scores={acs.place=1..}]`.
- Upstream's `acs.tall_lamp` action never matches (tall lamps are tagged `acs.<colour>_tall_lamp`); the
  override keeps the line as-is.

Verify: startup logs `Enabled the version-gated Builder's Boundry 0.2 performance datapack`. Place a lamp,
break its support block, confirm the item drops within 4 ticks; place a wall clock on the ground and
confirm it is returned; `/scoreboard players get $lampas.acs_clock acs.facing` cycles 0..4.

## Dungeons and Taverns (`dungeonstaverns`)

- The Swift Soar FOV modifier is applied from `swift_soar_1..3`, run by the enchantment on the ghast.
  `attribute … modifier remove` on an absent modifier throws, and the exception message is built
  eagerly, so upstream's per-player per-tick removal cost ~24 µs per player-tick even when nothing was
  removed. The override tags passengers when the modifier is added and only clears tagged players.

Verify: startup logs `Enabled the version-gated Dungeons and Taverns 5.3.2 performance datapack`. Sprint on
a Swift Soar happy ghast, dismount, and confirm
`/attribute @s movement_speed modifier value get nova_structures:boost_player_fov` fails and the
`lampas.dnt_fov_boost` tag is cleared; every online player gains `lampas.dnt_fov_migrated` once.

## Gardener's Dream (`gardenersdream`)

- **2.6's `pot_break_check` ran `pot_broken` once per online player for nothing.** `pot_broken`'s four
  `as @e[type=block_display,tag=…] at @s` lines rebind executor, position and dimension, and
  `plant_break` and `destroy_halfpot` read only the display (`@s[gamemode=creative]` there is the display
  and never matches), so the player is never read and passes 2..N find nothing. The override runs it
  once, from the scheduler's source (the server in the Overworld, which does not narrow the search — see
  `setWorldLimited` above). If a later release reads the player anywhere in that chain, the override is
  wrong.
- **Deliberately ungated** (`registerAnyVersion` with an empty resource map; owner decision, 17 Nov 2026).
  `Profile.version()` records only the audited release, and `audited_resources` in
  `compatibility-targets.json` holds the 2.6.1 SHA-256 values (confirmed byte-identical to 2.6). On an update, diff `pot_break_check`,
  `pot_broken`, `plant_break` and `destroy_halfpot` against those by hand.

Verify: startup logs `Enabled the Gardener's Dream performance datapack for <version> (functions audited
on 2.6.1)` and `/datapack list enabled` shows the pack after `mr_gardeners_dream`. Plant a flower in a
flower pot, a big plant in a decorated pot and fill a half-pot, break each pot block, and confirm within
one check delay (2.0 s by default) that the display entity is gone and the plant and pot items drop;
repeat in the Nether.

## Underground Village / Stoneholm (`stoneholm`)

`StoneholmMixinPlugin` gates on Underground Village 2.1.1; `StoneholmCompatibility` checks version and
resource fingerprints; `StoneholmDataFixes` (a `ModInitializer`) registers the pack. The mixins suppress
absent-Create loot tables and upgrade legacy potion functions (the stale loot data).

The pack replaces six defective 2.1.1 assets:
- `poi/v4/founten.nbt` was corrupted in upstream commit `23b7f51f` ("Fix Pool"): invalid gzip CRC/ISIZE
  and `NbtFormatException: Missing type on ListTag`. Restored from the clean parent commit `023698f`
  (blob `88e8ca74fda1a3215dbb803a5da4501a63c5df66`).
- `poi/v4/sidebed_bedroom.nbt` and `abandoned_poi/v4/sidebed_bedroom.nbt` reference
  `stoneholm:iron_golm` instead of `stoneholm:iron_golem`.
- `poi/v4/tall_bedroom.nbt` references `stoneholm:villager` instead of `stoneholm:villagers`.
- `better_villagers_point_of_interest.json` and `better_villagers_abandoned_point_of_interest.json`
  reference `stoneholm:addons/better_villager/` instead of `stoneholm:addons/better_villagers/`.

Verify: no parse errors remain for `andesite_worker`, `brass_worker`, `copper_worker` or `cleric`, and the
compatibility logger names all four repairs. Dedicated-server startup logs `Enabled version-gated
Underground Village 2.1.1 worldgen fixes`, and fresh world generation loads all Stoneholm structures
(including `poi/v4/founten`, `sidebed_bedroom` and `tall_bedroom`) and template pools without errors.
