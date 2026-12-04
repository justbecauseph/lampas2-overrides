# lampas2-overrides — Agent Operating Guidelines

This repo is a Fabric mod for Minecraft 26.2 holding compatibility fixes between mods that do not
know about each other: the Figura ↔ ReplayMod avatar bridge, Figura avatars in Chatting's chat
heads, Figura avatars under Punchy! Moves' root-part body tilt, the Punchy! Moves and WalksyLib update checks, Lootr item frames converted into Fast Item Frames blocks, Underground Village's stale loot data and 2.1.1 worldgen structure/pool defects,
Additional Lanterns 1.1.2 unloaded-chunk redstone checks, BetterEnd 26.201.6 adding the held weapon's Attack Knockback to every hit's base knockback, Mob Filter presence-activated threaded-worldgen
entity-discard deadlock and missing dimension context, Beautiful Enchanted Books and Beautiful
Potions stale item-model keys after resource reload, Visual Workbench tag reloads under
Puzzles Lib, Gravestones death inscriptions and glowing outline, Jade entity nameplate suppression, Jade ↔ Custom Name display name bridge, Custom Name 0.4.4-26.2 multi-word player-name parsing, the Custom Name operator gate on `/name other`, `/name nickname` and `/itemname` (any installed version, inspected on 0.4.4-26.2), the version-gated Wilder Delights 1.0.0-26.2 creative tab icon under Wilder Wild 4.3, Better Lib demo villager suppression, version-gated Incendium Legacy 5.5.1 tick-function optimization, version-gated Builder's Boundry 0.2 and Dungeons and Taverns 5.3.2 tick-function optimizations, the ungated Gardener's Dream pot-break-check optimization (audited on 2.6), the version-gated Lootr 1.24.41.124 container tick-delay gate, the version-gated
IllagerBlabber 1.1.0 voice-registry leak fix, Critical Strike crits for thrown tridents, the ungated hotbar slot resync after respawn, Voxy 0.2.19-beta reverse-Z depth under Iris 1.11.4 shader packs, Voxy errors kept out of chat, Magic Vibe Decorations scheduled block ticks turned off (any version, by block namespace), Status Effect Bars duration bars placed on VanillaHUD's effect icons, Fancy World Animations 1.3.4 animation culling under EntityCulling 1.12.0, Signs Faster 1.0.3 sign text for signs with a blank first line, Diagonal Blocks 26.2.0 rotated bars post on diagonal iron/copper bars, the TrashSlot 26.2.0.3 trash slot re-snapped to the current screen size (Traveler's Backpack screens), five Continuity, Elytra Contrails and More Bed Variants built-in resource packs selected by default, Wall-Jump TXF elytra takeoff suppression during wall clings, an 8-tick post-wall-jump grace window, and available double jumps (any version, audited on `26.2-1.3.8-fabric`), Just Enough Filters 3.2.0 `@Inject` parameter-slot corruption under R8-shrunk JEI 30.48.0.244, plus a version-gated virtual resource patcher for defective mod `pack.mcmeta` files and worldgen resources (Formations Overworld, Grim Kingdoms, Pyrite, Easter's Delight, Wilder Wild 4.3.3, Spanish Delight 26.2-1.0.11, Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2 and Trek B0.6.2 waystone pools), the Rogues 3.1.3.003+26.2 Sharpness definition, the seven Paladins and Rogues 3.1.3.003+26.2 aeternium weapon recipes, and 77 RPG Series spell patches (martial cooldowns ignore haste; crowd-control apply limits raised; Fire Wall and Meteor burning ground damage x0.4; eleven heals add a share of c x max health: 0.15 for Heal, Holy Shock and Holy Beam, 0.25 for Circle of Healing and Lightwell Heal, 0.1 for the rest (12% for Flash Heal)). The first two
features, Visual Workbench, Gravestones, Jade nameplates, Jade Custom Name, Beautiful item models, the hotbar slot resync, the Voxy reverse-Z fix, the Voxy chat suppression, the Status Effect Bars alignment under VanillaHUD, the Fancy World Animations culling under EntityCulling (its canceller is common-side), the Signs Faster blank-line fix, the Diagonal Blocks rotated bars post fix, the TrashSlot snap re-resolution, the default-selected built-in packs, and the Just Enough Filters + JEI fix are client-only; the Custom Name space fix, the Custom Name operator gate, Better Lib demo villager suppression, Incendium, Builder's Boundry, Dungeons and Taverns and Gardener's Dream datapacks, BetterEnd knockback fix, IllagerBlabber registry fix, Lootr tick-delay gate, Magic Vibe Decorations tick cancel, thrown-trident crits, and virtual resource patcher are common-side and must also run on a dedicated server; the Wall-Jump TXF elytra compatibility has client mixins and a common C2S packet (`walljumpelytra`) registered when `walljump` is loaded; the Wilder Delights tab icon fix is registered common-side because it targets Wilder Delights' main entrypoint class, though only the client runs the icon supplier; the Lootr ↔ Fast Item Frames bridge has common server
hooks and client renderer hooks, so the mod's declared environment is `*`. Read this file fully
before touching anything; most of it is knowledge that cost real time to establish and is not
recoverable from the code.

Each feature lives in its own package with its own mixin config and gate plugin, and binds only the
members it needs. Keep it that way — one mod being absent or having moved a member must never
disable an unrelated feature.

## Hard rules

1. **Never add Figura or ReplayMod as a build dependency.** Every member of both is resolved by name
   at runtime through `FiguraApi` / `ReplayModApi`. This is not stylistic: ReplayMod's 26.2 build is
   produced by a source preprocessor and is published nowhere the build could resolve it from, and
   Figura here is a local work-in-progress port whose artifact moves. Lootr, Fast Item Frames,
   Puzzles Lib and Fabric API are different: they are intentional `compileOnly` dependencies from
   Modrinth/Fabric Maven. Do not bundle them or turn them into mandatory runtime dependencies.
2. **Never guess an external-mod member or conversion contract.** Confirm Figura and ReplayMod
   names and descriptors with `javap`, and compile Lootr/Fast Item Frames changes against the pinned
   artifacts in `gradle.properties`. Before release, compare against the jars actually deployed to
   the server and Prism instance. A wrong mixin descriptor is compile-clean and runtime-fatal.
3. **Preserve Lootr identity during entity-to-block conversion.** A converted frame must inherit
   the source entity UUID, reference inventory and opened state. It must remain an
   `ILootrBlockEntity`, and its `ILootrType` and wrapper service registrations must remain present;
   otherwise refreshes, per-player inventories or Lootr packets stop resolving it.
4. **Keep common and client hooks separated.** Lootr conversion, state, interaction and protection
   belong in `src/main`; rendering and client attack handling belong in `src/client`. There is no
   common mod initializer—the gated mixin config is what installs the server hooks.
5. **Reflective binding fails loud, mixins fail louder.** `FiguraApi.bind()` / `ReplayModApi.bind()`
   return the name of the first missing member and the bridge disables itself with that name in the
   log. The mixin configs use `defaultRequire: 1` and the animation-clock redirect requires all four
   of its call sites, so an upstream change stops the game at startup naming the target. Do not
   soften either into a silent fallback—a bridge that half-works produces corrupt or misleading
   behavior with no way to tell.
6. **Do not claim Figura rendering behaviour is verified.** See *Verifying changes*. The dev client
   cannot show you what an authenticated avatar looks like. Lootr/Fast Item Frames rendering can be
   verified in the live Fabric server and Prism instance.

## Reference jars

| What | Where |
|---|---|
| Figura 0.1.6-rc.1+26.2 (build 11f80e6a) | `../lampas-pipeline/pack/custom/figura-0.1.6-rc.1+26.2.jar` — pipeline artifact; sources at `../figura-port` |
| ReplayMod 26.2-2.6.28 | `../lampas-pipeline/.lampas/cache/modrinth/Nv2fQJo5/eHbYuA7P/replaymod-26.2-2.6.28.jar` (2.6.27 remains in the Prism instance) |
| Chatting 3.2.5+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/8pJYUDNi/X1qLkbIN/chatting-3.2.5+26.2.jar`; sources at `../Chatting` (stonecutter — trust the built jar) |
| Lootr 1.24.41.124 | `../lampas-pipeline/.lampas/cache/modrinth/EltpO5cN/HegkPUoM/lootr-fabric-26.2-1.24.41.124.jar`; sources at `../Lootr` |
| Fast Item Frames 26.2.1 | `../lampas-server-fabric/mods/FastItemFrames-v26.2.1-mc26.2.x-Fabric.jar`; sources at `../fast-item-frames` |
| Puzzles Lib 26.2.5 | `../lampas-pipeline/.lampas/cache/modrinth/QAGBst4M/TXPuVSH3/puzzleslib-v26.2.5-mc26.2.x+fabric.jar` |
| Fabric API 0.161.0+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/P7dR8mSH/ewUK83HI/fabric-api-0.161.0+26.2.jar` |
| Better Lib 2.1.3 | `../lampas-pipeline/.lampas/cache/modrinth/2x0ULgTj/AX5DjaUW/better_lib-fabric-26.1-2.1.3.jar` (POI and filesystem defects fixed upstream; demo villager mixin still applies) |
| Underground Village 2.1.1 | `../lampas-server-fabric/mods/underground_village-fabric-26.1-2.1.1.jar` |
| Additional Lanterns 1.1.2 | `../lampas-server-fabric/mods/additionallanterns-1.1.2-fabric-mc26.2.jar` |
| Jade 26.2.11 | `../lampas-server-fabric/mods/Jade-mc26.2-Fabric-26.2.11.jar` |
| Custom Name 0.4.4 | `../lampas-server-fabric/mods/customname-fabric-0.4.4-26.2.jar` (SHA-256 `d70aff25…bb04`, Modrinth `saIlazMs` version `w6yXsioC`; the Gradle test and GameTest classpath copy is byte-identical; nests Common Permissions API 0.1.3-26.2) |
| Wilder Delights 1.0.0-26.2 | `../lampas-server-fabric/mods/wilderdelights-1.0.0-26.2.jar` (SHA-256 `b21035bd…c543`, Modrinth version `eeUXfbLN`) |
| Gravestones 1.4.3 | `../lampas-server-fabric/mods/gravestones-1.4.3+26.2+A.jar` |
| Incendium Legacy 5.5.1 | `../lampas-server-fabric/mods/Incendium_26.2_v5.5.1.jar` |
| Builder's Boundry 0.2 (`mr_builders_boundry`) | `../lampas-server-fabric/mods/builders-boundry-0.2.jar` |
| Dungeons and Taverns 5.3.2 (`mr_dungeons_andtaverns`) | `../lampas-server-fabric/mods/dungeons-and-taverns-5.3.2.jar` |
| Magic Vibe Decorations 3.0.1 (`magic_vibe_decorations`) | `../lampas-pipeline/.lampas/cache/modrinth/MPAgKQOE/48BVdgry/magic_vibe_decorations-3.0.1-fabric-26.1.2-26.3.jar` (SHA-256 `a7d9d509…9ab1`) |
| Gardener's Dream 2.6 (`mr_gardeners_dream`) | `../lampas-server-fabric/mods/gardeners-dream-2.6.jar` (SHA-256 `e8969dc7…c376`) |
| Structory: Towers 1.0.17 (`structory_towers`) | `../lampas-server-fabric/mods/Structory_Towers_26.2_v1.0.17.jar` (SHA-256 `226d8cb1…a372`) |
| Trek B0.6.2 (`mr_trek`, declared version `1-B0.6.2`) | `../lampas-server-fabric/mods/trek-B0.6.2.jar` (SHA-256 `5ea0837a…c022`) |
| Waystones 26.2.0.13 (`waystones`) | `../lampas-server-fabric/mods/waystones-fabric-26.2-26.2.0.13.jar` (SHA-256 `d6cb9d9f…eff0`); source of the plaza templates in `src/test/resources/upstream/waystones/26.2.0.13/` and of the shipped copies in `src/main/resources/data/lampas/structure/village/waystone_plaza/` |
| WalksyLib 2.0.7+26.2 (`walksylib`) | `../lampas-pipeline/.lampas/cache/modrinth/7P86n6Vg/PfFrL55n/WalksyLib-2.0.7+26.2.jar` (SHA-256 `310c8fd5…b99a`, Modrinth `7P86n6Vg` version `PfFrL55n`); test-only Modrinth dependency read by `WalksyLibUpdatesContractTest` |
| BetterEnd 26.201.6 (`betterend`, Modrinth `gc8OEnCC` version `caQSJrrF`) | `../lampas-server-fabric/mods/better-end-26.201.6.jar` (SHA-256 `6399628c…df88`); test-only Modrinth dependency read by `BetterEndKnockbackContractTest`. A runtime check also needs `bclib-26.201.6.jar`, `worldweaver-26.201.6.jar` (mod ID `wover`) and `wunderlib-26.201.2.jar` from the same folder |
| Mob Filter 0.28.1+26.2 | `../lampas-server-fabric/mods/mobfilter-fabric-0.28.1+26.2.jar` |
| Formations Overworld 1.0.5+c | `../lampas-server-fabric/mods/formationsoverworld-1.0.5c-mc1.21+.jar` |
| Grim Kingdoms 2.0.3 | `../lampas-server-fabric/mods/grim-kingdoms-lost-structures-ruins-2.0.3.jar` |
| Pyrite 0.18.3+26.2 | `../lampas-server-fabric/mods/pyrite-0.18.3+26.2-fabric.jar` |
| Easter's Delight 1.3.1 | `../lampas-server-fabric/mods/eastersdelight-fabric-26.2-1.3.1.jar` |
| Spanish Delight 26.2-1.0.11 (`spanishdelight`) | `../lampas-server-fabric/mods/spanishdelight-26.2-1.0.11.jar` (SHA-256 `dfa91d73…e74c`, Modrinth `E2LV3K2B` version `Eo49hUEj`) |
| Rogues 3.1.3.003+26.2 | `../lampas-server-fabric/mods/rogues-fabric-3.1.3.003+26.2.jar` |
| Apothic Enchanting 3.0.3 | `../lampas-server-fabric/mods/ApothicEnchanting-26.2-3.0.3.jar` (source of the flat Sharpness definition) |
| RPG Series spell jars | `../lampas-server-fabric/mods/`: `wizards-`, `paladins-`, `archers-fabric-3.1.3.003+26.2.jar`, `spell_engine-fabric-1.10.9+26.2.jar`, `skill_tree-fabric-1.6.2+26.2.jar`, `relics-fabric-1.4.1+26.2.jar`; pins in `tools/generate_rpg_spell_patches.py` |
| Spell Power 1.6.2 | `../lampas-server-fabric/mods/spell_power-fabric-1.6.2+26.2.jar` (`SpellPower.getHaste`, `SpellPower$Result`) |
| Critical Strike 1.0.6+26.2 | `../lampas-server-fabric/mods/critical_strike-fabric-1.0.6+26.2.jar` (SHA-256 `69872634…1234`, Modrinth version `eozhJvBr`); nests Tiny Config 4.0.1 (`net.tiny_config.ConfigManager`) |
| Voxy 0.2.19-beta | `../lampas-pipeline/.lampas/cache/modrinth/fxxUqruK/LzyXnE51/voxy-0.2.19-beta.jar`; sources at `../voxy` (commit `02dfb1b7` is the 0.2.19-beta build; upstream branch `263` holds the reverse-Z fix) |
| Iris 1.11.4+mc26.2 | `../lampas-pipeline/.lampas/cache/modrinth/YL57xq9U/gxZWWnKH/iris-fabric-1.11.4+mc26.2.jar`; sources at `../Iris` (`f98544835^` matches the jar's `DepthTransformer`) |
| Just Enough Filters 3.2.0 | `../lampas-pipeline/.lampas/cache/modrinth/Ka9cnIsF/UHcUj9wX/justenoughfilters-3.2.0+fabric-26.2.jar` (SHA-256 `488ae982…0733`) |
| JEI 30.48.0.244 | `../lampas-pipeline/.lampas/cache/modrinth/u6dRKJwZ/j62WSkzi/jei-26.2-fabric-30.48.0.244.jar` (SHA-256 `0f4adcbd…5a96`, shrunk with R8 9.5.26) |
| Status Effect Bars 1.0.12 | `../lampas-pipeline/.lampas/cache/modrinth/x02cBj9Y/aAXJqboy/status-effect-bars-1.0.12.jar` |
| VanillaHUD 3.5.10+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/pWXJaKrX/rcdwsU6K/vanillahud-3.5.10+26.2.jar` |
| Fancy World Animations 1.3.4 | `../lampas-pipeline/.lampas/cache/modrinth/IAzUFvS6/cSXDNo3Z/fwa+26.2-1.3.4.jar` (SHA-256 `c1b8cbf2…3e02`) |
| EntityCulling 1.12.0 | `../lampas-pipeline/.lampas/cache/modrinth/NNAgCjsB/WISXYrMc/entityculling-fabric-1.12.0-mc26.2.jar` (SHA-256 `457a6535…a953`; sources https://github.com/tr7zw/EntityCulling) |
| Signs Faster 1.0.3 (`sf-plus`, Modrinth `UsPHgp6z`) | `../lampas-pipeline/.lampas/cache/modrinth/NqwetDY4/UsPHgp6z/Signs Faster (v1.0.3) - 26.2 (Fabric).jar` (SHA-256 `849496da…7e41`; closed source; the test classpath uses the same Modrinth version) |
| Diagonal Windows 26.2.0 (`diagonalwindows`, Modrinth `oOi0CKes` version `6dcXwYY3`; nests Diagonal Blocks 26.2.0) | `../lampas-pipeline/.lampas/cache/modrinth/oOi0CKes/6dcXwYY3/DiagonalWindows-v26.2.0-mc26.2.x-Fabric.jar` |
| TrashSlot 26.2.0.3 (`trashslot`, Modrinth `vRYk0bv7` version `AnS25HnQ`) | `../lampas-pipeline/.lampas/cache/modrinth/vRYk0bv7/AnS25HnQ/trashslot-fabric-26.2-26.2.0.3.jar` (SHA-256 `0b73489b…e82a`; the compile and test classpath use the same Modrinth version) |
| Wall-Jump TXF `26.2-1.3.8-fabric` (`walljump`, Modrinth `oUoetxfR` version `USvdhBa1`) | `../lampas-pipeline/.lampas/cache/modrinth/oUoetxfR/USvdhBa1/walljump-26.2-1.3.8-fabric.jar` (SHA-256 `26855ef5…9b75`; test-only Modrinth dependency; runtime binds by reflection) |
| MixinSquared 0.3.7-beta.3 | Bundled as `META-INF/jars/mixinsquared-fabric-0.3.7-beta.3.jar` (nested jar-in-jar). C2ME 0.4.2-alpha.0.67 (`environment` `*`) nests `mixinsquared-fabric-0.3.7-beta.1.jar`, so a dedicated server with C2ME already loads that copy through C2ME; Fabric Loader is expected to select this mod's 0.3.7-beta.3 there (not run on a server). AsyncParticles 26.2.2.11+26.2 (`environment` `client`) nests `mixinsquared-fabric-0.3.7-beta.3.jar` and `mixinsquared-neoforge-0.3.7-beta.3.jar`. |
| Figura sources | `../figura-port/common/src/main/java/org/figuramc/figura/` |
| ReplayMod sources | `../ReplayMod/src/main/java/com/replaymod/` — preprocessed, read `//#if MC>=…` blocks carefully |
| Minecraft 26.2 sources | `../figura-port/.mcsources/` — decompiled, authoritative |

> **ReplayMod cannot be built from its repo on this machine.** `libs/ReplayStudio` uses
> `xyz.wagyourtail.jvmdowngrader` 0.7.2, whose `ShadeTransform` fails to configure under a Java 25
> Gradle daemon. Use the jar above; it serves for both `javap` and `run/mods/`.

Minecraft 26.2 ships deobfuscated—no intermediary, no refmap, no remapping. `remap = false` on
external-mod mixins is documentation rather than necessity, but keep it.

## Verifying changes

Verification splits in two, and neither half substitutes for the other.

**Dev client** (`./gradlew runClient`, with the relevant optional-mod jars in `run/mods/`) proves
structure: that mixins apply, that Lootr frames convert without injection failures, that recording
writes into the `.mcpr`, and that post-processing carries data across. Check
`run/logs/debug.log`:

```bash
grep "Mixing .* from lampas2-overrides" run/logs/debug.log   # every mixin should appear
grep -i "lampas2.*\(Critical\|error\|fail\)" run/logs/debug.log
grep "lampas2-overrides/figura-replay" run/logs/latest.log
```

A mixin only applies when its target class loads: `MarkerProcessor` and `VideoRenderer` do not load
until a recording stops or a render starts.

For the Lootr/Fast Item Frames bridge, all five mixins should appear when a world loads:
`ItemFrameBlockEntityMixin`, `ItemFrameBlockMixin`, `ItemFrameHandlerMixin`,
`ClientEventHandlerMixin`, and `ItemFrameBlockRendererMixin`. The first three must also apply on a
dedicated server. The entity selector below finds only frames that have not converted yet, because
successful conversion removes the entity and leaves a block entity:

```mcfunction
/data get entity @e[type=lootr:item_frame,sort=nearest,limit=1] Pos
```

For the Lootr tick-delay gate, dedicated-server startup must log `Enabled version-gated Lootr 1.24.41.124
tick-delay gate`, and `LootrAPITickGateMixin` must apply to `noobanidus.mods.lootr.common.api.LootrAPI`
(with `-Dmixin.debug.export=true`, the exported `LootrAPI#handleInstanceTick` calls
`handler$…$lampas2$skipUntilLootrTickDelay` before anything else). Any other Lootr version logs `Lootr <version> is
installed but is not the audited 1.24.41.124 artifact; the tick-delay gate remains disabled`. A test server needs
Fast Item Frames, Puzzles Lib and Forge Config API Port beside Lootr: the `lootrfastframes` service registrations
under `META-INF/services/` are not behind its mixin gate, so Lootr's `LootrServiceRegistry` fails with
`NoClassDefFoundError: fuzs/fastitemframes/common/init/ModRegistry` and the server does not start without them.

For Stoneholm, no parse errors should remain for `andesite_worker`, `brass_worker`,
`copper_worker`, or `cleric`; the compatibility logger should name all four repairs. Dedicated-server
startup must log `Enabled version-gated Underground Village 2.1.1 worldgen fixes`, and fresh world generation
must load all Stoneholm structures (including `poi/v4/founten`, `sidebed_bedroom`, and `tall_bedroom`)
and template pools without errors.

For Incendium, dedicated-server startup must log
`Enabled the version-gated Incendium <version> performance datapack` (for verified 5.5.1), and `/datapack list enabled` must
include the Lampas2 Incendium pack. Test the ID rollover by setting `$current.id` in `in.eid` to
`32767`, then spawning a new living mob.
After at most five ticks, the new mob and all previously initialized mobs and players must have
unique IDs in `0..32767`; no entity may retain 32768 or lose its `in.eid_*` bit tags. A version or
fingerprint mismatch must instead log that the performance datapack remains disabled.
For the helper marker, `/forceload query 0 0` in the overworld must report the chunk as force-loaded, and
`/execute store result score #n in.dummy if entity @e[type=marker,tag=in.helper_entity]` must settle at 1
within two 7-second clock cycles, including on a world that already holds duplicate markers.
For the held-item gate, a player with an Incendium item only in the main hand, only in the off hand, or only on the head
must still run that item's `player/main` line (`execute as @p if predicate incendium:lampas/holds_incendium_item` succeeds),
and a player whose Incendium items sit only in other slots must fail the predicate. For the frozen-mob gate, a Chilling
Blade hit must set `$lampas.frozen` in `in.dummy` to 200, the mob's `in.frozen` must count down while it is positive, and
the score must be re-armed to 200 when it reaches 0 while the mob is still frozen.

For Builder's Boundry and Dungeons and Taverns, dedicated-server startup must log
`Enabled the version-gated Builder's Boundry 0.2 performance datapack` and
`Enabled the version-gated Dungeons and Taverns 5.3.2 performance datapack`, and `/datapack list enabled` must show both
Lampas2 packs. Builder's Boundry: place a lamp, break its support block, and confirm the item drops within 4 ticks;
place a wall clock on the ground and confirm it is returned; `/scoreboard players get $lampas.acs_clock acs.facing`
must cycle 0..4. Dungeons and Taverns: sprint on a Swift Soar happy ghast, dismount, and confirm
`/attribute @s movement_speed modifier value get nova_structures:boost_player_fov` fails (modifier gone) and the
`lampas.dnt_fov_boost` tag is cleared; every online player must gain `lampas.dnt_fov_migrated` once.

For Gardener's Dream, dedicated-server startup must log `Enabled the Gardener's Dream performance datapack for <version> (functions
audited on 2.6)` and `/datapack list enabled` must show the Lampas2 Gardener's Dream pack after `mr_gardeners_dream`. Plant a flower in a
flower pot, a big plant in a decorated pot and fill a half-pot, break each pot block, and confirm within one check delay
(2.0 s by default) that the display entity is gone and the plant and pot items drop; repeat in the Nether to cover the
scheduler's Overworld source.

For Mob Filter, dedicated-server startup must succeed and, once the Mob Filter target
classes are loaded by an entity-add or worldgen path, `MixinServiceMixin` and `WorldgenThreadSpawnAttemptMixin`
must appear as applying with no injection failure. The common mixins are absent when Mob Filter is absent and
activate whenever it is installed. The pinned and bytecode-reviewed contract is Mob Filter `0.28.1+26.2`;
other releases also activate but are not claimed as inspected or tested. For the live regression, resume Chunky
with the original C2ME/Lithium
configuration through chunk `[-49, 82]` (approximately `X -776`, `Z 1320`) and confirm it reaches
`FULL` without the old `Sync load chunk [-49, 82]` watchdog stall. Then let generation proceed
materially beyond the prior failure window while checking watchdog, C2ME sync-load, Mob Filter and
mixin logs. Confirm that the configured disallowed worldgen mobs remain absent, that dimension-scoped
rules (e.g. Aria) only apply to their designated dimensions, and that allowed mobs (such as Overworld
village villagers, iron golems, and cats) generate normally.

For the Voxy reverse-Z fix (Sodium 0.9.2, Iris 1.11.4+mc26.2, Voxy 0.2.19-beta and a pack with `voxy.json` in
`run/`), startup must log `Enabled the version-gated Voxy 0.2.19-beta reverse-Z fix for Iris 1.11.4+mc26.2 shader
packs`; entering a world with the pack on must apply `RenderPropertiesMixin`, `IrisShaderPatchMixin`,
`VoxyUniformsMixin` and `ViewportAccessor`, and Voxy must not log `Failed to compile shader patch`. Whether LODs render
needs a world with LOD data beyond vanilla render distance, checked by the user in game.

For the Magic Vibe Decorations tick cancel (on a server or the GameTest server with the mod installed), startup must log
`Disabled scheduled block ticks for Magic Vibe Decorations <version>`, and `BlockStateTickMixin` must apply into
`net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase`. `MagicVibeTicksGameTests` covers the behaviour.

For the Custom Name operator gate (Custom Name 0.4.4-26.2, `require_permissions` false), `./gradlew runGameTest` runs
`CustomNameOperatorGateGameTests` against the pinned jar with the production-shaped config in `src/gametest/rundir/config`, copied
into `build/run/gameTest` before the server starts. It asks Brigadier's `canUse` whether `/name other` is usable at level 0, at
level 2 and by a non-operator player; whether `/name nickname` and `/itemname` are refused to that player; and whether
`/name prefix`, `/name suffix` and `/itemlore` stay open to it. A second case ops the mock player at level 2 through
`PlayerList.op`, checks `/name other`, `/name nickname` and `/itemname`, de-ops it and checks again. Without the gate the
level-0 assertion fails with `/name other is usable at permission level 0`. A dedicated server must log `Enabled the Custom
Name 0.4.4-26.2 operator gate on /name other, /name nickname and /itemname` and `CustomNameCommandsMixin` must apply into
`xyz.eclipseisoffline.eclipsescustomname.CustomNameCommands`. An unaudited Custom Name version still gets the gate and logs a
WARN, so check the three commands by hand after an upgrade. The GameTest server extends `MinecraftServer`, not
`DedicatedServer`, so the dedicated-server check is a separate `runServer` run. Provider-granted gated nodes and the
clear-name click event are not exercised by any test.
`customname:other` is not exercised by any test.

For the BetterEnd knockback fix, copy BetterEnd, BCLib, WorldWeaver and WunderLib (see *Reference jars*) into an empty
folder and run `./gradlew runGameTest` with `JAVA_TOOL_OPTIONS="-Dfabric.addMods=<folder> -Dmixin.debug.export=true"`.
Startup must log `Enabled the BetterEnd 26.201.6 knockback fix`, `build/run/gameTest/logs/debug.log` must show
`Mixing BetterEndKnockbackMixin ... into net.minecraft.world.entity.LivingEntity`, and the exported
`build/run/gameTest/.mixin.out/class/net/minecraft/world/entity/LivingEntity.class` must show
`modify$…$betterend$be_increaseKnockback` calling `lampas2$keepBaseKnockback` before anything else. Knockback in a real
hit is not covered by any test.

For the Voxy chat suppression (Sodium 0.9.2 and Voxy 0.2.19-beta in `run/mods/`), startup must log `Enabled Voxy error
suppression in chat (errors still go to the log)`, and `VoxyLoggerMixin` must appear applying into
`me.cortex.voxy.common.Logger` (Voxy loads it on the render thread before the title screen). Voxy errors must still
appear in `latest.log` under the `Voxy` logger.

For the Signs Faster blank-first-line fix (Signs Faster 1.0.3 in `run/mods/`), startup must log `Enabled the Signs Faster
1.0.3 blank-first-line sign text fix`, and `SignTextureManagerMixin` must appear applying into
`org.lolip_p.signfasterlegacy.util.SignTextureManager`. No world is needed: Signs Faster's own `MinecraftClientMixin`
calls `SignTextureManager.updateDirty()` at the head of `Minecraft.runTick`, so the class loads on the first frame. The
rendered sign (text on lines 2 to 4 under a blank line 1) is checked by the user in game.

For the Wall-Jump TXF elytra compatibility (Wall-Jump TXF `26.2-1.3.8-fabric` in `run/mods/`), startup must log
`Enabled Wall-Jump TXF 26.2-1.3.8-fabric elytra takeoff suppression` and `Registered Wall-Jump TXF elytra-cancel packet receiver`,
and `LocalPlayerElytraMixin`, `WallJumpLogicMixin`, and `DoubleJumpLogicMixin` must apply into `LocalPlayer`,
`WallJumpLogic`, and `DoubleJumpLogic` with no `Wall-Jump TXF member … is unavailable` error in `latest.log`.
`WallJumpElytraPolicyTest` covers the cling, start-cling, 8-tick grace, double-jump, and gliding-cancel/latch conditions;
`WallJumpElytraContractTest` checks all reflected Wall-Jump TXF members and mixin targets against the pinned jar with ASM;
`WallJumpElytraGameTests` verifies server-side receiver registration and `stopFallFlying()` with the real Wall-Jump TXF jar.
In-game wall-jumping, double-jumping, and cancelling elytra on wall grab are checked by the user in game.

For the default-selected built-in packs (Fabric API 0.161.0+26.2, Continuity 3.0.1+26.2, Elytra Contrails 1.6.9-26.2 and
More Bed Variants 2.2.0+26.2 in `run/mods/`; the stale `run/mods/` Fabric API 0.152.1 and Figura must be moved out),
startup must log `Enabled default selection for 5 built-in resource packs`, `ResourceLoaderImplMixin` must appear applying
into `net.fabricmc.fabric.impl.resource.ResourceLoaderImpl`, and each listed ID must appear once in a `Raised built-in
resource pack` line and in `Reloading ResourceManager`. Fabric API only selects an ID that `run/data/fabric_default_resource_packs.json`
does not already hold, so reset that file to `{"values":[]}` before a rerun. More Bed Variants 2.2.0 logs its own
`Invalid REFMAP JSON` error for `quad-lolmbdv.compat.bedspreads.client.mixins.json`; it is unrelated.

For thrown-trident crits (Critical Strike installed), dedicated-server startup must log `Enabled Critical Strike <version>
crits for thrown tridents`, and `ThrownTridentMixin` and `TridentItemMixin` must appear as applying (`./gradlew runGameTest`
writes both to `build/run/gameTest/logs/`). No `Critical Strike member … unavailable` warning may follow the first throw.
In game, a thrown trident with Critical Strike chance enchanted on it should crit, with Critical Strike's crit sound.

For the Wilder Delights tab icon (Wilder Delights 1.0.0-26.2, Wilder Wild 4.3.x, FrozenLib, Farmer's Delight Refabricated
and DelightLib in `run/mods/`), `WilderDelightsTabIconMixin` must appear applying into
`com.lilithelder.wilderdelights.WilderDelights` during startup, before the title screen. In game, paging the creative
inventory to the Wilder Delights tab must show the split coconut icon without a `NoSuchFieldError`. `figura-0.1.6+26.2`
in `run/mods/` currently crashes the dev client before mod initialization (`LivingEntityAccessor`: `@Intrinsic method
must be prefixed interface method`), so move it out for this check.

For the Status Effect Bars alignment (Status Effect Bars 1.0.12 and VanillaHUD 3.5.10+26.2 in `run/mods/`, plus VanillaHUD's
dependencies), the client must log `Enabled Status Effect Bars alignment with VanillaHUD's status effect icons`.
`HudEffectsMixin` and `GuiGraphicsExtractorMixin` apply at startup, but `StatusEffectBarRendererMixin` applies only when
Status Effect Bars' renderer class first loads, which is the first time an effect bar is drawn. Give the player an effect
(`/effect give @s poison 60`) before reading `run/logs/debug.log`. With only a harmful effect, the bar must sit on the icon
in the top row. This passed on 11 Nov 2026 in a dev client with Status Effect Bars 1.0.12, VanillaHUD 3.5.10 and OneConfig 1.6.2; the full pack has not been checked.

For the Fancy World Animations culling fix (fwa 1.3.4 and EntityCulling 1.12.0 in `run/mods/`), the client must reach the title screen and log `Enabled Fancy World Animations 1.3.4 animation culling for EntityCulling 1.12.0`. It must also log `Cancelled mixin fr.madu59.fwa.mixin.client.compat.entityculling.CullTaskMixin` at WARN, which MixinSquared follows with `. Check debug logs for more information.`. `run/logs/debug.log` must show `CullTaskAnimationCullingMixin` applying into `dev.tr7zw.entityculling.CullTask`. `FwaEntityCullingContractTest` checks the descriptors from the jars only and does not start a client.

**Live testing and deployment** are managed declaratively via `lampas-pipeline` (`../lampas-pipeline`):

1. Copy the built jar `build/libs/lampas2-overrides-<version>.jar` to `../lampas-pipeline/pack/custom/`. The
   pack entry (`pack/mods/lampas2-overrides-*.toml`) names the jar file, so a version bump also needs that
   entry replaced (see the `lampas-custom-jar-deploy` workflow); copying the file alone keeps the old jar.
2. In `../lampas-pipeline`, run:
   ```bash
   bun run lampasctl resolve
   bun run lampasctl validate
   bun run lampasctl manifest --portal https://dev.lampas.town
   ```
3. Deploy the server via `python deploy_pack.py` in `../lampas-server-fabric` (which ingests `lampas-pipeline/manifest/server-manifest.json`).
4. Client instances sync from `lampas-pipeline` manifests via the Lampas Launcher or `lampasctl install`.

Zip-level and format work can be tested outside the game entirely; that is how `ReplayArchives` and
`PingLog` were verified, against real `.mcpr` files from `run/replay_recordings/`.

## Things that are true and non-obvious

- **`MarkerProcessor` runs on most recordings, not rarely.** ReplayMod writes a
  `_RM_START_CUT`/`_RM_SPLIT` marker pair whenever a recording is stopped by hand, and `apply`
  rebuilds the replay from scratch copying only metadata, markers, mod info and resource packs.
- **A single post-processing output keeps the input's filename**, because the input is moved into
  `raw/` first. Never decide "this output is the untouched original" by comparing paths — ask whether
  the file already has the entries.
- **ReplayMod's camera entity has a version-3 UUID** (`nameUUIDFromBytes("ReplayModCamera")`), and
  Figura's `checkInvalidPlayer` rejects anything that is not version 4. So the camera never gets an
  avatar fetched or rendered, for free — no special case needed.
- **`FiguraMod.getLocalPlayerUUID()` returns the camera's UUID during a replay**, which is why
  `isHost` is false for every replayed avatar, including the recorder's own.
- **`AvatarManager.setAvatar` removes the id from `FETCHED_USERS`**, so Figura would re-fetch and
  clobber the injected avatar on the next frame. `AvatarManagerMixin` cancelling `fetchBackend` is
  what stops that.
- **`Avatar#runPing` queues onto the avatar's event queue and the queued call drops itself if the
  avatar is not `loaded`.** Anything that fires pings must wait for the script.
- **`AvatarManager.getLoadedAvatar` returns null under panic mode and between levels.** Treating
  that as "this player took their avatar off" writes bogus removals into the recording; hence
  `FiguraApi.avatarsQueryable()`.
- **Video export never enters `Minecraft#runTick`**, which is why the bridge counts ticks with its
  own `Minecraft#tick` mixin rather than Fabric's lifecycle event, and drives animations from
  `VideoRenderer#updateForNextFrame`.
- **Chatting 3.2.5 draws cached heads directly.** `ChatHeads.draw` passes the owner `PlayerInfo`
  through `drawHead` into `drawFace`; both cached textures and skin fallbacks use that boundary.
  The previous `PlayerFaceExtractor` hooks miss cached heads and must not be restored as the
  main route. Scope state to the full draw with cleanup in `finally`; shadow and main calls must
  draw the avatar once. Gate only on Figura and Chatting presence, with no Chatting version or
  artifact-hash gate. Keep required descriptor checks fail-loud when the upstream contract moves.
  The `draw`, `drawFace` and `detect(String)` descriptors were confirmed against 3.2.5 with `javap` on 2026-11-01.
- **Injecting into another mod's `@Unique` method needs a higher `priority`**, since the method only
  exists once that mod's mixin has been applied — Mixin applies higher priority values later. Pair
  it with `require = 0` when the feature is cosmetic: losing a path beats refusing to start.
- **Figura already replaces skin faces with avatar faces** in the tab list and permissions screen
  via `Avatar#renderPortrait`, using the trick of zeroing the vanilla face's size. Reuse that entry
  point rather than rendering an avatar head by hand, and pass a model scale of twice the face size
  as its tab list does.
- **Fast Item Frames discovers convertible entity types through its entity-type tag.** The bridge
  adds `lootr:item_frame` to `data/fastitemframes/tags/entity_type/item_frames.json`; conversion is
  then performed by Fast Item Frames itself rather than by a duplicate scanner.
- **Conversion must capture Lootr state before the source entity disappears.** The
  `ItemFrameHandlerMixin` tail hook runs after Fast Item Frames places its block entity but while the
  original `LootrItemFrame` argument is still available, allowing the UUID, reference inventory and
  opened state to be transferred.
- **The physical object is a Fast Item Frames block entity, but its logical inventory remains
  Lootr-owned per player.** Never use Fast Item Frames' shared `getItem()` as the authoritative loot
  after conversion. `LootrFastItemFrameActions` resolves the player's `ILootrInventory`, clears only
  that personal slot, fires Lootr triggers and sends Lootr updates.
- **Lootr resolves the converted block through Java services.** The `ILootrType` and
  `ILootrBlockEntityWrapper` files under `META-INF/services/` are runtime behavior, not packaging
  debris. Removing or shading them breaks refresh and packet lookup even though conversion still
  appears to work.
- **An emptied frame is not a deleted frame.** After a player takes their item, client rendering can
  show the converted frame as absent or empty. A Lootr refresh repopulates it, and its UUID and
  Lootr properties remain present. Confirm block-entity state before diagnosing this as data loss.
- **Converted frames must implement Lootr's tick scheduling offset contract.** Lootr declares the
  abstract `ILootrContainerInstance#getRandomOffset()` member, including in the pinned 1.24.41.124. The bridge delegates it to
  the converted frame's existing `SimpleLootrInstance`, which lazily chooses and then preserves the
  same `0..19` offset for that live instance. Lootr uses the value for tick scheduling; it is not
  serialized by the helper. Missing this implementation crashes when Lootr's tick path calls the
  new interface member on a converted frame.
- **Lootr fetches container data before its own tick schedule.** In 1.24.41.124 `ILootrAPI#handleInstanceTick` calls `LootrAPI.getData` before `getCurrentTicks() % (getTickDelay() + getRandomOffset())`, so `tick_delay` throttles decay/refresh but not the lookup. `lootrtickgate` moves the check ahead of the lookup; the converted item-frame hook in `lootrfastframes` calls the same static method and is covered. Re-audit the bytecode shape (`LootrTickGateVendorContractTest`) before widening the version gate.
- **Better Lib 2.1.2 fixed its ZIP filesystem startup and POI tag defects upstream, but still registers a demo villager.** Better Lib
  2.1.2 (and 2.1.3, checked 2026-11-01) reuses Fabric Loader's open filesystem via `FileSystems.getFileSystem(uri)` before attempting
  `newFileSystem`, and only closes the filesystem if newly created. It also replaced its malformed POI
  tag comments with an empty values array. However, it still bundles `data/better_lib/villagers/andesite_worker.json`
  and executes `registerJsonVillagers()`, registering `better_lib:andesite_worker` into `POINT_OF_INTEREST_TYPE`
  and `VILLAGER_PROFESSION`. When Better Lib is installed on a dedicated server (e.g. required by Underground Village)
  while connecting clients lack the mod, Fabric Registry Sync aborts with `RemapException`. The common `betterlib`
  mixin cancels `CommonClass.registerJsonVillagers()`, preventing these demo entries from leaking into the registries.
- **`VanillaLanternEvents.handleLanternRedstone` calls `Level#getBlockState` on every neighbor update.**
  At chunk boundaries, this causes `ServerChunkCache` to synchronously load or generate the adjacent
  unloaded chunk on the server thread. Checking `ServerChunkCache#hasChunk` before executing the
  method prevents the stall while leaving loaded-chunk lantern conversion unaffected.
- **Incendium's entity ID is a 15-bit hit-matching key shared by players and living mobs.** Its
  `entity_id/init` increments `$current.id` before assignment, so rollover must start when the
  counter is 32767, reassign all existing owners, exclude the caller during that repair, and let
  `entity_id/check` initialize the caller once after reset. Non-living entities in the `other` tag
  do not call the ID allocator.
- **The Incendium optimization uses a version profile for 5.5.1, the only supported release.** The profile
  declares the expected upstream function fingerprints and maps to the built-in `incendium_5_5_1_optimizations`
  datapack. 5.5.1 preserves upstream's freezing delegate (`entity/chilling`) while removing the redundant
  20 Hz entity-ID scan and throttling living mob initialization. Unknown versions or tampered functions disable
  the datapack fail-closed.
- **Incendium's held-item lines and frozen-mob walk are gated, and both gates rest on whole-mod facts.** The
  `player/main` override moves upstream's seven consecutive held-item lines into `player/lampas_held_items` behind
  `incendium:lampas/holds_incendium_item` (main hand, off hand or head with `custom_data` `{incendium:{}}`;
  `CustomData.matchedBy` calls `NbtUtils.compareNbt(expected, actual, true)`, which treats an expected compound as a
  subset). That is only sound while each of the seven lines' selectors includes at least one predicate requiring an
  `incendium` custom-data compound in the main hand, off hand or head (the two `check_arrow` lines also test
  `holding/loaded`, which reads only `charged_projectiles`, but each ANDs it with `holding/firestorm` or
  `holding/holy_wrath`). The profile fingerprints those ten predicate files; `IncendiumCompatibilityTest` rebuilds
  upstream `player/main` from the two files and checks its SHA-256. Keep the gate in the selector form
  `execute if entity @s[predicate=…]`: `execute if predicate <id>` resolves the ID when the function is compiled, so a
  predicate that fails to load would drop all of `player/main`, while the selector form just evaluates false.
  The frozen gate (`$lampas.frozen` in `in.dummy`, armed for 200 ticks by `item/chilling_blade/on_hit`, run down and
  re-armed by `clocks/lampas_frozen`) is only sound while `on_hit` is the one function that sets `in.frozen`; in 5.5.1
  `in.frozen` appears only in `load`, `clocks/main`, `entity/chilling` and `item/chilling_blade/on_hit`. Re-check both
  by searching every function and predicate before widening the profile to another release.
- **Incendium's helper marker needs overworld chunk [0, 0] loaded.** `technical/summon_helper` counts
  `in.helper_entity` markers with `@e`, which cannot see entities in unloaded chunks, and summons a new one
  whenever the count is not 1. Upstream force-loads [0, 0] only from `technical/load`. On the live server that
  force-load is gone after load even though `load.status` shows Incendium's load ran (14 Oct 2026; the mod that
  removes or blocks it is unidentified, and a Fabric API + Incendium server keeps it), so every call summoned
  another marker into the unloaded chunk (94,300 markers). The override re-adds the force-load before each
  count rather than skipping the summon, because `misc/aim` needs a helper to compute launch vectors.
- **Incendium's `loot replace entity` commands roll loot tables before checking the target selector.** In 26.2,
  `LootCommand#drop` evaluates the loot table (and any Placebo loot modifiers) before resolving `@s[...]` or
  `@e[...]`, so `entity/other/init`'s three armor-stand `loot replace` lines and `player/1s`'s pillory `loot replace`
  line roll loot tables on every non-living entity init and every player-second even when zero targets match. Guarding
  `entity/other/init` with `execute if entity @s[...]` and moving `player/1s`'s two pillory lines into
  `player/lampas_pillory` behind `execute if entity @e[type=armor_stand,tag=in.pillory,distance=..30,limit=1]` skips
  the loot evaluation when no target matches. Both upstream files are fingerprinted in `IncendiumCompatibility`.
- **Builder's Boundry furniture is item frames tagged `acs.acc.block` plus one type tag and a face tag.** Upstream's
  `acs/main` scans with 26 separate `@e[tag=…]` selectors; every selector walks the whole loaded entity list even when
  `type=` is present, because `EntityLookup.getEntities` filters after iteration. The override does one walk and
  dispatches with `@s[tag=…]`. Its delete/face functions `kill @s`, and `@s` still resolves a removed entity, so the
  per-entity function uses `return run` after any path that can remove it. The `acs.place` reset must stay after the
  scan: `face/top` and `face/side` give the item back to `@p[scores={acs.place=1..}]`. Upstream's `acs.tall_lamp`
  action never matches (tall lamps are tagged `acs.<colour>_tall_lamp`); the override keeps the line as-is.
- **Dungeons and Taverns applies the Swift Soar FOV modifier from `swift_soar_1..3`, run by the enchantment on the
  ghast.** `attribute … modifier remove` on an absent modifier throws, and the exception message is built eagerly, so
  a per-player per-tick removal costs ~24 µs per player-tick even when nothing is removed. The override tags
  passengers when the modifier is added and only clears tagged players.
- **The Magic Vibe Decorations tick cancel applies to any version, but only 3.0.1 is inspected.** The mixin cancels
  `BlockStateBase#tick` for the whole `magic_vibe_decorations` namespace, so a later release that adds a block extending
  a vanilla ticking block (a button, a falling block) or uses a scheduled tick for something functional would break
  silently. Another version still applies and logs a WARN. On an update, bump `magic_vibe_decorations_version` and rerun
  `MagicVibeTicksContractTest` and the GameTest. The cancel also skips other mods' hooks inside `BlockStateBase#tick` for
  these blocks (FrozenLib's `BlockTickEvents`; Wilder Wild registers only vanilla blocks there). A cancelled tick is not
  requeued, so removing the fix does not wake existing crystals: each must be broken and placed again.
- **Gardener's Dream 2.6's `pot_break_check` ran `pot_broken` once per online player for nothing.** `pot_broken`'s four
  `as @e[type=block_display,tag=…] at @s` lines rebind executor, position and dimension, and `plant_break` and
  `destroy_halfpot` read only the display (`@s[gamemode=creative]` there is the display and never matches), so the
  player is never read and passes 2..N find nothing the first pass left. The override runs it once, from the
  scheduler's source. That source is the server in the Overworld, which does not narrow the search: in 26.2 only
  `distance`, `x/y/z` and `dx/dy/dz` call `EntitySelectorParser.setWorldLimited`, and an unlimited selector loops over
  `getAllLevels()`. If a later release reads the player anywhere in that chain, the override is wrong. The pack is
  deliberately gated on neither the mod version nor any fingerprint (`DatapackReplacement.registerAnyVersion` with an
  empty resource map; the owner chose this on 17 Nov 2026). `Profile.version()` records only the audited release, and
  `audited_resources` in `compatibility-targets.json` holds the 2.6 SHA-256 values. On a Gardener's Dream update, diff
  `pot_break_check`, `pot_broken`, `plant_break` and `destroy_halfpot` against those by hand.
- **Resource patches are keyed by mod ID, exact version, and resource path.** `ResourcePatchKey` and
  `ResourcePatchRegistry` index each patch by all three, so a patch for one release never applies to another
  release, and each patch fails closed on a changed SHA-256. Formations Overworld 1.0.5+c requires only the root
  `pack.mcmeta` patch because its audited loot tables contain no exact `minecraft:chain` item reference. Candidate
  provenance is recorded in `docs/evidence/formations-overworld-1.0.5c.json`.
  A registered patch whose mod is present at another version logs WARN, like a SHA-256 mismatch, so an
  upstream update cannot silently drop a patch.
  `ModNioPackResourcesMixin` and `ResourcePatchResolver.resolve` return first when
  `ResourcePatchRegistry.hasPatchesFor(modId)` is false (no patch for that mod at any version). Before this,
  every resource of all ~250 mods built a `ResourcePatchKey`, which runs `Version.parse` (about 0.2-0.7 µs a
  resource, 74k data and 111k asset files in the server mods). The check is by mod ID only, so the WARN for an
  unregistered version still fires; keep it that way.
- **Waystone pools use `minecraft:empty_pool_element` rather than an empty `elements` list.** `JigsawPlacement` logs `Empty or non-existent pool` for a zero-size pool that is not `minecraft:empty`, and it breaks out silently on the empty element.
- **Trek's waystone pools are repointed, not emptied.** Their element is Waystones' whole 6x6x6 village plaza (`waystones:village/*`), so an empty pool would also remove the plaza. Each Trek replacement points at `lampas:village/waystone_plaza/common` or `lampas:village/waystone_plaza/desert`, copies of Waystones 26.2.0.13's plaza templates with the two waystone blocks set to air. The templates live in `src/main/resources/data/lampas/structure/village/waystone_plaza/`. Waystones skips a `village/*/waystone` piece that is within 100 blocks of one placed earlier (`SinglePoolElementMixin`, which matches on the template path); the repointed plaza no longer matches, so it is placed in every Trek town center that has room for it.
- **Fabric Loader drops leading zeros from version components.** It rebuilds a semantic version's
  friendly string from parsed integers, so Rogues' declared `3.1.3.003+26.2` reaches the resolver as
  `3.1.3.3+26.2` (that is what the server's mod list prints). `ResourcePatchKey` normalizes registered
  versions through `Version.parse(...).getFriendlyString()`; register the version the upstream
  `fabric.mod.json` declares, and the `Applied …` line prints that registered form.
- **Sharpness belongs to Rogues on this pack.** Fabric API orders mod data packs alphabetically by mod ID
  unless a mod declares `fabric:resource_load_order`, so Rogues' `data/minecraft/enchantment/sharpness.json`
  (+8% per level of base attack damage plus flat attack-damage modifiers) beats Apothic Enchanting's and
  vanilla's. The resource patch is used instead of a later-loading pack because it is version- and
  SHA-gated and WARNs when Rogues changes. It replaces Rogues' file with Apothic Enchanting's flat definition plus
  `exclusive_set: #minecraft:exclusive_set/damage`, which makes it equal to vanilla 26.2 Sharpness.
  Apothic Enchanting's `exclusive_set/damage` tag carries a NeoForge-style `remove: [minecraft:sharpness]`
  that Fabric ignores: the probe decoded the tag with Sharpness still in it, so vanilla Smite and Bane
  also exclude Sharpness. Keep Sharpness' own `exclusive_set` so the exclusion holds if that tag changes.
  The registry loader reads data through `listResources`; `getResource` serves direct lookups. The
  resource mixin wraps both, and `tools/rogues-sharpness-probe/run.py` checks both on a dedicated server.
- **Patches to synced registries must also run on clients.** For a registry entry from a pack the client
  also has (a known pack, which Fabric API declares for each mod pack), the server sends no contents and
  the client decodes its own copy through `getResource`. A client without the matching overrides version
  therefore shows Rogues' Sharpness in tooltips while the server applies flat damage. The pipeline ships
  this jar with `side = "both"`; the client path has not been probed.
- **Haste shortens a spell's cooldown only through `cost.cooldown.haste_affected`.** Spell Engine 1.10.9's
  `SpellParameters.getCooldownDuration` takes `cost.cooldown.duration`, subtracts the player's
  `SpellModifiers.cooldownDeduction`, and divides by `SpellPower.getHaste(caster, spell.school)` only when the
  result is above 0, the server config's `haste_affects_cooldown` is true and the spell's `haste_affected` is
  true (the field defaults to true). Passive procs go through the same path, so skill-tree passives and relic
  procs were hasted too. Physical melee haste is built from the attack-speed modifiers
  (`AttributeModifierUtil.multipliersOf` sums modifier amounts and never reads the attribute value) plus spell
  haste, so an AttributeFix cap on `minecraft:attack_speed` does not cap it; physical ranged haste is
  `ranged_weapon:haste` / 100. D3 P1 therefore sets `haste_affected: false` per spell, on all 59 martial spells
  (physical_melee, physical_melee_dual or physical_ranged with a cooldown above 0) in the seven RPG Series jars,
  and leaves the global switch on for casters. Cast and channel times stay hasted.
- **`SpellImpacts.underApplyLimit` is `health_base + nonCriticalValue x spell_power_multiplier >= target max
  health`** (true when the impact has no limit). The power is the impact's school power after its own
  `power_blend` and `1 + sum(power_multiplier)` (target modifiers, school weakness, spell modifiers without
  impact filters), clamped to `min_power` 1. Separately, any effect that `StatusEffectClassification` flags as
  movement impairing or AI disabling is refused on `#spell_engine:bosses` whatever the limit. D9 raised twelve
  limits (Frost Nova/Spikes/Bolt/Lance/Blizzard, Judgement, Shout, Throw, Throw Net, Shock Powder, Bear Trap,
  Entangling Roots at a flat 780) so CC reaches End top-band health (736.5) at modelled Pinnacle power. Since 1.0.9 the
  five frost multipliers follow the caster loot calibration (29 Oct 2026): upstream health_base, k the smallest multiple
  of 0.5 with base + k x 119.19 >= 1.1 x 736.5, where 119.19 is the realistic Pinnacle frost power with Apotheosis
  staff loot. That gives Frost Nova and Frost Spikes 60 + 6.5P (was 13.5), Frostbolt and Frost Lance 100 + 6P (was
  12.5) and Frost Blizzard 80 + 6.5P (was 12.5). Upstream 60 + 4P at P 119.19 is 536.76, above the Overworld top band
  517.5, so `RpgSeriesSpellPatchTest` compares upstream limits with the End top band. The generator does not derive
  k: the frost k values are literals in its `D9` table. When the modelled Pinnacle frost power changes, recompute k
  by the rule above, update the power and k by hand in `D9` in `tools/generate_rpg_spell_patches.py`, in
  `RpgSeriesSpellPatchTest` (the frost `limit(...)` rows and `FROST_TIER_POWER`) and in `DECISION` in
  `tools/rpg-spell-patch-probe/run.py`, then rerun the generator and `./gradlew test`.
  `frostLimitsAreTheSmallestHalfStepReachingTenPercentOverEndTopBand` is the only check of the rule; the generator's
  `--check` only compares the committed files with its own table.
  Apotheosis elite and invader immunity (W6) lives in `crowdcontrol/` in this mod since 1.0.4.
- **Fire Wall and the Meteor burning ground deal 0.4 x their upstream damage (1.0.9).** The caster loot calibration
  could not keep Haven fire at 80% Fire Wall uptime at or below 70% of the warrior through loot and augments, so the
  generator's `FIRE` table multiplies the damage `spell_power_coefficient` of `wizards:fire_wall` (0.8 -> 0.32) and
  `skill_tree_rpgs:fire_tier_3_spell_1_modifier_2` (0.3 -> 0.12). The new values are written as literals because
  0.8 * 0.4 is 0.32000000000000006 in floating point; the generator asserts each equals upstream x 0.4.
- **Critical Strike never sees a thrown trident.** Its ranged crit is a `@WrapOperation` on the `hurtOrSimulate` call in
  `AbstractArrow.onHitEntity`; vanilla 26.2 `ThrownTrident.onHitEntity` overrides that method, calls `hurtOrSimulate` itself
  and never calls super, so a mixin on the superclass method cannot reach it. `tridentcrits` wraps the trident's own call.
  The crit stats must be taken in `TridentItem.releaseUsing`, not at the hit: by the hit the trident has left the hand, so
  reading the player then (as Critical Strike does for arrows, where the bow is still held) would drop the trident's own
  affixes, gems and enchantments. Equipment modifiers only change in `LivingEntity` ticks, and releasing happens after at
  least 10 ticks of charging, so at `releaseUsing` HEAD the main-hand trident's modifiers are on the player. The snapshot
  rides a thread-local from the `releaseUsing` wrap into the `ThrownTrident(Level, LivingEntity, ItemStack)` constructor,
  matched by thrower identity, and lives in an unsaved field. Critical Strike's attributes sit on a base of 100: chance is
  `(value - 100) / 100` and the multiplier `value / 100`, with an innate `critical_strike:innate_bonus` of +0.05 and +0.5
  (`add_multiplied_base`) on every player; the GameTest removes it to get exact values. Critical Strike's crits are
  player-only (`CriticalStriker` is mixed into `Player`).
- **Spells are the synced `minecraft:spell` registry, decoded by Gson.** Clients decode known-pack entries from
  their own copy, as with Sharpness, so the spell patches also need `side = "both"`. A spell file that needs both
  the P1 and the D9 change has one replacement; the registry throws on a duplicate key. The replacements are
  generated: `python -I tools/generate_rpg_spell_patches.py --mods <server mods>` rebuilds them from the pinned
  jars and `--check` verifies the committed files. Every upstream spell round-trips byte-exactly through
  `json.dumps(indent=2, ensure_ascii=False)` without a trailing newline, so each replacement differs from upstream
  only in the decided keys. An RPG Series update drops that mod's patches with a WARN until they are re-pinned.
- **HEAL impacts read max health through `attribute`, and `attribute_from_target` is for target reads only.** Spell Engine
  1.10.9 takes an impact's base power from the caster's attribute unless `attribute_from_target` is true, and an
  `apply_to_caster` impact still passes the original target, so it must not set that flag. The generator's `HEAL` table has
  two kinds: eight impacts get `minecraft:max_health` with a healing-school power entry at weight 1 / s, where s is the row's share (0.15 for Heal, Holy Shock and
  Holy Beam, 0.25 for Circle of Healing, 0.1 for the rest; Immolation and the Seal of Light modifier blend 7.5 healing
  and 2.5 melee instead, at s 0.1), and three keep the upstream impact and append a `minecraft:max_health` share of
  s x c (0.25 for Lightwell Heal, 0.1 for the relic perks) after it, because the upstream `min_power` would otherwise clamp that share.
  The two relic perks read the caster's max health, as does the Seal of Light modifier. `SpellHealShareGameTests` checks
  the target-read, caster-read and appended cases with test spells on the GameTest server; the eleven replacements are
  checked by formula only, in `RpgSeriesSpellPatchTest`.
- **FrozenLib wind compatibility is retired for the latest supported pair.**
  FrozenLib 3.0 clears `loadedExtensions` during reset and Wilder Wild 4.3 applies
  cloud sync to its existing extension (4.3.3 changes only boat entity/item registration). The unpatched isolated client no longer
  showed the old missing-extension window. FrozenLib still mutates the singleton
  during worker decoding, so this observation does not prove general thread safety.
  Do not restore the old shim without a new failure and exact artifact evidence.
  The probe and `docs/wind-state.md` evidence were removed after commit `d8d84f1`.
- **Mob Filter's worldgen rejection must not call `Entity.remove()` and needs active dimension context.**
  In the inspected 0.28.1+26.2 artifact, the `WorldGenRegion_addFreshEntity` callback has not admitted the entity to the world, so its existing
  `CallbackInfoReturnable#setReturnValue(false)` is sufficient to veto it. Removing a LivingEntity
  from a C2ME worldgen worker can run dismount collision resolution, which asks Lithium for chunks
  and can synchronously join the server thread on the same chunk whose `FEATURES` stage that worker
  owns. The compatibility mixin suppresses only that worldgen call; `ServerLevel_addFreshEntity`
  keeps its normal removal path.
  Furthermore, Mob Filter's `WorldgenThreadSpawnAttempt.getDimensionId()` returns `null`, and its `DimensionCheck`
  treats `null` as matching every rule. Wrapping `WorldGenRegion_addFreshEntity` scopes the region level's
  dimension in `WorldgenDimensionContext`, and injecting into `WorldgenThreadSpawnAttempt#getDimensionId` returns it.
  The mixins activate whenever Mob Filter is installed; the compile/test bytecode contract is pinned to
  inspected 0.28.1+26.2. Other versions activate but are not claimed as inspected or tested. Required
  injection contracts deliberately fail startup if a call site moves or disappears.
- **BetterEnd 26.201.6 adds the attacker's main-hand Attack Knockback to the base knockback of every hurt.** Its
  `LivingEntityMixin` (priority 200, common, no plugin) stores `source.getEntity()` at `hurtServer` HEAD (`be_hurt`), and
  `be_increaseKnockback` is a `@ModifyArg` on the `knockback(DDDLDamageSource;F)V` call in `dealDefaultKnockback`
  returning `0.4 + be_getKnockback(attacker.getMainHandItem())`, the amount of the last `ATTACK_KNOCKBACK` modifier from
  `ItemStack.forEachModifier(MAINHAND, …)`. Apothic Attributes' `ItemStackAttributeModifiersMixin` feeds Apotheosis affix
  and gem modifiers into that overload, so Forceful and Tyrannical counted there unhalved and outside Apothic Attributes'
  "Max Melee Knockback" cap on `getKnockback`. `betterendknockback` cancels that handler only, with MixinSquared's
  `@TargetHandler(prefix = "modify")` at priority 1500; a whole-mixin `MixinCanceller` would also drop BetterEnd's
  attributes, effect immunities and `be_hurt`. Re-audit `be_increaseKnockback` (`BetterEndKnockbackContractTest`) before
  widening the version gate.
- **Visual Workbench dynamically creates replacement crafting-table blocks and copies the source block's bound tags into them.**
  Puzzles Lib's `copyBoundTags` assumes a target's tags are either empty or identical. ReplayMod
  playback and repeated client configuration reloads cause client tags to be reloaded in the same
  process, leaving the generated target block with stale tags and triggering an `IllegalStateException`.
  Rebinding tags is permitted only when the target block belongs to the `visualworkbench` namespace;
  Puzzles Lib's strict behavior remains intact for all other callers/targets. Do NOT broaden the
  patch to all `BlockConversionHelper` calls.
- **Debugify restores the hotbar slot after respawn without telling the server.** `MultiPlayerGameMode#carriedIndex`
  is written only by `ensureHasSentCarriedItem`, which runs each client tick and sends
  `ServerboundSetCarriedItemPacket` only when the selected slot differs from it; respawn reuses the game mode. Vanilla
  self-heals: the new client player starts on slot 0, which differs from the stale index, so the first tick sends 0.
  Debugify 26.2.0.1's MC-143474 fix (`client.mixins.basic.mc143474.ClientPacketListenerMixin`, on by default) copies
  the old selected slot onto the new player in `handleRespawn`; that equals the stale index, so nothing is sent and
  the server's new player stays on 0 (with `keepInventory` the server keeps the old slot through `Inventory.replaceWith`
  and the sides agree). Better Combat then logs `No current attack hand!` with `Selected slot server: 0 | client: N`.
  `hotbarsync` sets `carriedIndex = -1` at the RETURN of the five-argument `createPlayer`, which `handleRespawn` calls
  before Debugify's injection point. It has no plugin, depends on no mod and pins no version, on purpose: it covers
  any client-side slot restore. Do not remove it as redundant with vanilla.
- **Iris 1.11.4 keeps the game reverse-Z under shader packs; Voxy 0.2.19-beta still forces forward-Z.**
  Iris up to 1.11.2 switched to forward-Z for packs (its `UndoReverseZ*` mixins); 1.11.4 registers only
  `UndoReverseZOne`, which is empty. Its `DepthTransformer` instead flips depth-sampler reads (its `DEPTH_SAMPLERS`
  include `vxDepthTexOpaque` and `vxDepthTexTrans`), `gl_FragCoord.z` and `gl_FragDepth` in pack programs, and packs
  get forward-Z matrices from `MatrixUtils.undoRevZ` (`gbufferProjection`) and the injected `iris_undoRevZ` helper. Voxy's
  `RenderProperties.useReverseZ` returns false whenever a pack is on, so packs read LOD depth inverted and draw sky.
  `voxyreversez` makes Voxy follow `DepthStencilState.DEFAULT`, runs the pack's Voxy patch sources (appended to Voxy's
  `quads.frag` without Iris's transform, and with no depth in `VoxyFragmentParameters`) through
  `DepthTransformer.transform(..., FRAGMENT, shadow=false, ...)`, converts `vxProj`/`vxViewProj` with Iris's
  `iris_undoRevZ` row operation (identity placeholders stay unconverted), and adds `vxNearPlane`/`vxFarPlane`. The
  `VOXY` shader define stays at 0.2.19-beta's 2, so a pack that gates the plane uniforms on `263`'s 3 ignores them. Upstream's `263` branch uses a 4-argument
  `invertDepthReads` accessor that does not exist in Iris 1.11.4; the public 6-argument `transform` does. The gate is
  exact version plus JAR SHA-256 for both mods because Iris 1.11.2 must stay unpatched and a later Voxy should carry
  the upstream fix. glsl-transformer is compile-only from Maven Central; at runtime Iris's nested copy loads.
  `NDC_FAR` from `263` is not backported because it equals `FAR` with zero-to-one depth, which 26.2 uses wherever
  `GL_ARB_clip_control` exists. In-game LOD rendering under a pack is unverified.
- **`TechnicalGravestoneBlockEntityRenderer` constructs sign text dynamically while the grave body is a block model.**
  Overriding `getSignText(TechnicalGravestoneBlockEntity)` to return a blank `SignText` suppresses player name,
  death date, and death time for all death graves without touching aesthetic gravestones (which use `AestheticGravestoneBlockEntityRenderer`).
- **Grave ownership is extracted into the render state during `extractRenderState`.**
  This adheres to Minecraft 26.2's render pipeline separation: the local player UUID is matched against `GraveOwner#getUuid()`
  during state extraction, allowing `AbstractGravestoneBlockEntityRenderer#submit` to submit a block model outline pass
  via `RenderTypes.outline(TextureAtlas.LOCATION_BLOCKS)` without touching entity/level state during drawing.
- **`EntityRenderer#submitNameDisplay` is the single funnel for in-world name tags and scoreboard below-name text.**
  `AvatarRenderer` (players) and all standard `EntityRenderer` subclasses delegate to the five-argument
  `submitNameDisplay(EntityRenderState, PoseStack, SubmitNodeCollector, CameraRenderState, int offset)` method.
  Wrapping and suppressing `SubmitNodeCollector#submitNameTag` within this method hides floating nameplates and
  scoreboard text without early-aborting `submitNameDisplay`, preserving Figura's `NameplateRenderContext`
  lifecycle (`begin` at HEAD, `end` at RETURN) and leaving render-state extraction and `TextDisplayRenderer`
  text geometry intact.
- **Custom Name's above-player display creates fake `TextDisplay` passenger entities.**
  When `display_above_player.enabled` is `true`, Custom Name spawns two clientbound `TextDisplay` entities
  riding the player. Because these render via `DisplayRenderer.TextDisplayRenderer`, they bypass
  `EntityRenderer#submitNameDisplay`. To let Jade own above-player presentation, `display_above_player.enabled`
  must remain `false` in `eclipsescustomname.json`.
- **Client `Player#getDisplayName()` does not contain Custom Name's formatted name.**
  Custom Name syncs formatted player display names over `ClientboundPlayerInfoUpdatePacket.UPDATE_DISPLAY_NAME`,
  populating `PlayerInfo#getTabListDisplayName()`. `ObjectNameProviderMixin` redirects `Entity#getDisplayName()`
  inside `ObjectNameProvider#getEntityName` to `JadeCustomNameResolver` so Jade shows the synced player display name.
  Custom Name is server-only in the pipeline. Activate this client mixin when Jade is present,
  without requiring local `eclipsescustomname`; missing TAB names use the vanilla fallback.
- **Custom Name 0.4.4-26.2 passes `operatorsBypassRestrictions` directly as `spaceAllowed` inside `CustomNameUtil#playerNameArgumentToComponent`.**
  When restrictions are not bypassed, `spaceAllowed` is `false` and `nameArgumentToComponent` truncates the argument at the
  first ASCII space — so `/name nickname The Admin` silently becomes `The`. The Lampas compatibility mixin changes only
  that one call-site's `spaceAllowed` argument to `true`. Do not replace this with forcing `bypassRestrictions=true`;
  max-name-length and blacklist enforcement must remain active. The patch intentionally affects `PREFIX`, `NICKNAME`, and
  `SUFFIX` because all three use the same `playerNameArgumentToComponent` path. Spaces are syntax, not a bypass.
  Do not move this fix into `jadecustomname`; Jade is only a display consumer and is unrelated to command parsing.
- **Custom Name 0.4.4-26.2 with `require_permissions: false` lets any player run `/name other`, `/name nickname` and `/itemname`.** `CustomNameCommands#permissionCheck(node)`
  returns `CommonPermissions.require(node, GAMEMASTERS)` when `requirePermissions()` is true and an always-true predicate otherwise.
  `register` attaches `permissionCheck(CustomNamePermissions.OTHER)` to the `other` literal, and `otherPlayerNameCommand` ANDs it onto each
  `other <type>` literal. `playerNameCommand` attaches `permissionCheck(nameType.getPermission())` to each `/name <type>` literal, so `/name nickname` is checked against `NICKNAME`, and `register` attaches `permissionCheck(CustomNamePermissions.ITEM_NAME)` to `/itemname`. `PREFIX`, `SUFFIX` and `ITEM_LORE` keep the always-true predicate. The
  `customnamepermissions` injection returns `require(node, GAMEMASTERS)` only for the `OTHER`, `NICKNAME` and `ITEM_NAME` identities (`CustomNameOperatorNodes`). That predicate is a
  lazy `CommonPermissions.check(source, node, level)`: Brigadier's `CommandNode#canUse` calls it on every use, and with no provider the
  Fabric implementation returns `TriState.DEFAULT`, so the vanilla level decides (level 2 for `GAMEMASTERS`). The own-name commands AND
  `CommandSourceStack#isPlayer`, so a console-type source cannot use them; `/itemname` and `/itemlore` also AND `formattingEnabled`.
  `/name nickname` also ORs `groups.partOfGroup(NICKNAME)`, which is always false while `name_groups` has no `nickname` entries; a group added there passes the gate. The clear-name click event (`CLEAR_NAME_EVENT`) is not gated: it clears the sender's own name of that type.
  `BYPASS_RESTRICTIONS` is read only in `lambda$updatePlayerName$0`, after `operatorsBypassRestrictions()`, through a direct `checkPermission` call, and the fix does not touch it. `PlayerNameManager.updatePlayerName` is called only by `lambda$updatePlayerName$0` and `CustomNameUtil.clearPlayerName`; `clearPlayerName` only by `lambda$menuOrClearPlayerName$0` (with `other` true it clears the named player and never opens a menu) and by the clear-name packet handler (the sender only). `CustomNamePermissionsMixinTest` pins these sets.
  With `require_permissions` false, `checkPermission` returns true for everyone, so `operators_bypass_restrictions: true` would grant
  bypass to every player, and `name_groups` validation in `invalidNameArgument` would be skipped; the pipeline keeps the first off and
  its groups empty.
- **Wilder Delights 1.0.0-26.2 reads `WWItems.SPLIT_COCONUT` as an `Item`; Wilder Wild 4.3 made it `DeferredItem<Item>`.**
  The JVM resolves field references lazily, so startup succeeds and the `NoSuchFieldError` fires only when
  `CreativeModeTab.getIconItem` first runs the tab's icon supplier `lambda$onInitialize$0`, i.e. when the creative
  inventory draws that tab. `wilderdelights` redirects that `GETSTATIC` to
  `BuiltInRegistries.ITEM.getValue(wilderwild:split_coconut)`; the redirect removes the instruction, so the stale
  constant-pool reference is never resolved. It is the only runtime reference into Wilder Wild: `WDBlockTagsProvider`
  and `WDItemTagsProvider` read `WWBlockItemIds` hibiscus/prickly pear fields and `WWItemIds.PEELED_PRICKLY_PEAR`, but
  only the `fabric-datagen` entrypoint loads them, and all seven fields keep their descriptors in Wilder Wild 4.3.3
  (`javap` over every class, 2 Nov 2026). A later Wilder Delights build compiled against Wilder Wild 4.3 would not need the fix, and the
  exact-version gate drops it.
- **IllagerBlabber 1.1.0's `IllagerVoiceRegistry` never forgets an illager.** Its static UUID-keyed
  `ConcurrentHashMap`s (`voiceManagers`, `hadTargetLastTick`, `victoryTimers`, `combatDebounceTimers`,
  `lastProcessedTick`, `lastPillagerTargets`, `lastVindicatorTargets`, `lastEvokerTargets`) have no
  lifecycle cleanup, and each `IllagerVoiceManager` holds its `AbstractIllager`, so every illager that
  ever ticked stays reachable. A dimension change keeps the same UUID, so the new copy reuses the
  manager holding the removed old copy and voices it at the old position. Vendor `RaiderMixin` calls
  `updateIllager` from `Raider.aiStep` TAIL on the server only; that method interns and locks the UUID
  string and writes `lastProcessedTick` every tick, and its "already processed" guard cannot fire
  because `currentGameTick` advances per call. The fix cancels `updateIllager` at HEAD, reuses a manager
  only when its `illager` is the same instance (identity, not UUID), otherwise clears the UUID from
  every per-entity map and creates a manager, then calls `update()` and the shadowed
  `updateIllagerState`. `IllagerBlabberFixes` clears on `ENTITY_UNLOAD` only when no manager exists or
  the manager holds the unloading instance, and clears everything on `SERVER_STOPPED`. The vendor INFO
  logs in the manager constructor, `update()` and `updateIllagerState` are redirected to DEBUG. Gate:
  exact mod ID, version `1.1.0` and full JAR SHA-256 from the sole PATH origin; the plugin, profile and
  entrypoint name no vendor class, and the entrypoint returns before touching accessors when the gate
  fails. State is in memory only, so the fix is safe to add to or remove from an existing world.
  When measuring heap retention, note that vanilla `EntityTickList.passive` keeps entities removed
  mid-tick reachable until the next mid-tick add or remove; force such churn before counting, as
  `tools/illagerblabber-probe/run.py` does. Evidence: `docs/evidence/illagerblabber-registry.json`.
- **Underground Village 2.1.1 bundles corrupted structure binary and mistyped pool references.**
  `poi/v4/founten.nbt` suffered binary corruption in upstream commit `23b7f51f` ("Fix Pool"), causing invalid
  gzip CRC/ISIZE and `NbtFormatException: Missing type on ListTag`. It is restored using the clean parent structure
  from commit `023698f` (blob `88e8ca74fda1a3215dbb803a5da4501a63c5df66`).
  `poi/v4/sidebed_bedroom.nbt` and `abandoned_poi/v4/sidebed_bedroom.nbt` contain `stoneholm:iron_golm` instead of `stoneholm:iron_golem`.
  `poi/v4/tall_bedroom.nbt` contains `stoneholm:villager` instead of `stoneholm:villagers`.
  `better_villagers_point_of_interest.json` and `better_villagers_abandoned_point_of_interest.json` reference `stoneholm:addons/better_villager/` (singular) instead of `stoneholm:addons/better_villagers/` (plural).
  All six assets are replaced via an always-enabled built-in datapack (`stoneholm_2_1_1_fixes`), version-gated to Underground Village 2.1.1 and protected by SHA-256 fingerprints of all six upstream target resources.
- **Fancy World Animations 1.3.4's `CullTaskMixin` cannot apply under EntityCulling 1.12.0, so the fix cancels it.** EntityCulling 1.12.0 (commit `f56e4a5`) retyped `CullTask.culling` to `Ldev/tr7zw/entityculling/versionless/occlusionculling/OcclusionCulling;`, and its jar has no `com/logisticscraft/...` classes. fwa's `@Shadow` names `Lcom/logisticscraft/occlusionculling/OcclusionCullingInstance;`. A shadow matches by name and descriptor, so the mismatch throws `@Shadow field culling was not located`, and fwa's `required` config stops the client. MixinSquared 0.3.7-beta.3 runs cancellers from `ExtensionCancelApplication`, an `IExtension.preApply` that removes the mixin from the target's mixin set before application. It reads cancellers from the `mixinsquared` entrypoint with `getEntrypointContainers`. The canceller and `FwaEntityCullingProfile` live in `src/main` because that entrypoint is also instantiated on dedicated servers, which lack client classes; neither names a Minecraft type. The gate is the exact pair fwa 1.3.4 + EntityCulling 1.12.0. Drop the canceller and re-audit the client mixin when fwa for 26.2 adopts an EntityCulling API in place of the field, or when EntityCulling changes `CullTask`. `FwaEntityCullingContractTest` pins the descriptors.
- **TrashSlot 26.2.0.3 saves the trash slot as an offset from the screen's top-left, once per menu type, and re-reads its snap only while the slot is dragged.** `TrashSlotSaveState#getSettings` computes `slotX`/`slotY` from the layout's default snap the first time a menu type opens (`computeIfAbsent`), and `TrashSlotComponent#update` writes them back only during a drag. Every later open adds the stored offset to `leftPos`/`topPos`. Traveler's Backpack 11.3.4 registers one `BackpackLayout` for `backpack_menu` and `backpack_block_menu`, but its screen height is `114 + 18 x rows` (fewer rows when the window is short) and it is 22 pixels wider on each side with tanks, so the offset saved on one backpack lands inside the player inventory of a taller one. `TrashSlotComponent` reads the offset only in the private `getAbsoluteSlotX`/`getAbsoluteSlotY`, so the fix wraps those two; `TrashSlotSnapContractTest` fails if any other member starts reading `ContainerSettings#getSlotX`/`getSlotY`. A range snap's `Range#get` returns empty for a coordinate outside the range, which is why `TrashSlotSnap` clamps instead of calling it.
- **Diagonal Blocks 26.2.0's `appendNewSelector` ordinal 1 is shared with glass-pane `noside` selectors, so the four-cardinal-key check is what scopes the fix.** `appendDiagonalSelectors` makes three four-argument `appendNewSelector` calls. Ordinal 1 runs for any selector whose condition names a direction and has no `true` term, which includes glass panes' `{"north":"false"}`. The `@Local(ordinal = 0)` selector is the loop variable at LVT slot 5; `newSelector` at slot 12 is the other `Selector` in scope at that call. Re-check both against the bytecode on a Diagonal Blocks update.
- **Upstream generates the rotated bars post for one straight diagonal only, chosen by the first direction key in the blockstate JSON.** The copy's condition is `getAndCondition(k.rotateCounterClockWise(), opposite)`, where `k` is the first direction key `deepCopy` meets, and DFU keeps JSON order. Vanilla bars list `east` first, so the copy lands on north-east/south-west runs; Pyrite's bars and Macaw's Fences' wired fences list `north` first, so theirs lands on north-west/south-east runs. `template_bars_post` is two crossed elements, so one of them is coplanar with the arms on either diagonal. The fix removes that copy and changes nothing else. It also matches Macaw's Fences' 14 all-four-`false` post selectors (`WiredFence extends FenceBlock`); those blocks keep their post on diagonal runs through their `true` selectors (ordinal 0). A bar-style model whose arms stop short of the centre loses its centre piece on the diagonal that had the copy, as it already does on the other one upstream.

## Structure

The client-only `boatmask` feature repairs the audited FA/EMF water mask for 108 boat
layers from Pyrite, Promenade, Wilder Wild, BetterEnd, and BetterNether. BetterEnd and BetterNether are
unpinned (any version, no `wover-item` requirement); the other providers stay exact. Keep plugin
gates in `BoatWaterMaskProfiles` free of Minecraft model classes. EMF artifact policy is
an immutable exact version-to-hash map for 3.3.12 only; never accept a digest
independently of its metadata version. Fingerprints of loaded artifacts may be cached;
selected resource provenance must be checked on renderer construction so resource reloads
reevaluate it. Preserve custom hulls, vanilla animated boats, and the explicit
provider/layer allowlist. BetterX raft renderers and BloomingNature's custom renderer
have different contracts. See `docs/boat-water-mask.md` for fingerprints, verification,
and the probe shutdown caveat.

The boat probe runner requires an audited inventory with artifact path, metadata version,
and SHA-256. Explicit EMF overrides must supply all three identity inputs together.
It verifies every selected JAR before creating a fresh fixture and discovers Biolith through
the inventory rather than relying on a release filename. Each run retains its result files
and logs under the ignored build directory. The probe's temporary GLFW close guard, bounded wait for already observed
non-daemon pool threads, and fixture-only FrozenLib `packDownloading` setting exist only
for deterministic probe shutdown; they are not compatibility behavior and must not be
copied into production code.

The runner's default `--minecraft-root` (`%APPDATA%\.minecraft-lampas`) no longer exists on the
workstation (16 Oct 2026). It needs `versions/26.2/26.2-client.jar`, a `libraries/` tree holding only
the 26.2 classpath (it adds every JAR under it), `natives/` and `assets/` with index 32. The
2026-10-16 runs hardlinked PrismLauncher's `net.minecraft` 26.2, LWJGL 3.4.1, Fabric Loader 0.19.5 and
intermediary libraries from `PrismLauncher/meta` into such a root and junctioned its `assets`; never point
it at Prism's whole `libraries` folder, which holds other Minecraft versions.
No inventory survives between sessions (`build/` is ignored); build one from `pack.lock.json`. Each
inventory `path` must end in the lock filename: the pipeline cache's `sha256/` entries have no `.jar`
extension, the runner copies them under that name, and Fabric Loader silently skips them, which
surfaces only as a `NoSuchElementException` in the probe's runtime-provenance stage.

```
compat/
  Reflection              nullable lookups; invocation failures throw BridgeException
chatheads/
  ChatHeadAvatars         entry point; scopes owner/avatar state to Chatting's complete draw
  ChatPlayerResolver      resolves multi-word and custom TAB display names to PlayerInfo
  FiguraPortraits         Figura's portrait members, resolved by name
  mixin/                  ChatHeads sender detection and required draw/drawFace hooks
jadenameplates/
  JadeNameplatesMixinPlugin applies when Jade is present
  mixin/                    suppresses submitNameTag inside EntityRenderer#submitNameDisplay
jadecustomname/
  JadeCustomNameMixinPlugin applies when client Jade exists; Custom Name runs on the server
  JadeCustomNameResolver    resolves PlayerInfo tabListDisplayName with fallback
  mixin/                    redirects Entity#getDisplayName in ObjectNameProvider
figurareplay/
  FiguraReplayBridge      entry point, tick loop, animation clock, post-processing hooks
  AvatarRecorder          capture side, one Session per recording
  AvatarPlayback          playback side, avatar application and ping replay
  AvatarIndex, PingLog    on-disk formats
  ReplayArchives          zip-level entry copying, for post-processing carry-over
  FiguraApi, ReplayModApi members of each mod, resolved by name
  ReplayFiles             .mcpr entry read/write via ReplayStudio
  BridgeMixinPlugin       applies the mixins only when both mods are present
  mixin/                  each class documents what it hooks and why
lootrfastframes/
  LootrFastFramesMixinPlugin  applies common/client mixins only when Lootr + Fast Item Frames exist
  LootrFastItemFrame          state bridge mixed into Fast Item Frames' block entity
  FixedLootrInstance          preserves the source Lootr entity UUID
  LootrFastItemFrameActions   per-player loot, protection, rotation and trigger behavior
  LootrFastItemFrameType      Lootr data type registered through ServiceLoader
  LootrFastItemFrameWrapper   resolves marked Fast Item Frames block entities for Lootr
  mixin/                      conversion, state persistence, interaction and client rendering hooks
magicvibe/
  MagicVibeTicks            namespace check for magic_vibe_decorations blocks
  MagicVibeTicksMixinPlugin applies whenever the mod is installed; WARNs on a version other than the inspected 3.0.1
  mixin/                    HEAD inject on BlockStateBase#tick, cancels the namespace's scheduled ticks
lootrtickgate/
  LootrTickGateProfile      exact Lootr 1.24.41.124 mod ID, version and JAR SHA-256
  LootrTickGateMixinPlugin  applies the gate only to that artifact; WARNs on any other Lootr
  LootrTickGate             Lootr's tick schedule arithmetic, no vendor types
  mixin/                    HEAD inject on static LootrAPI#handleInstanceTick, cancels off-schedule server ticks
stoneholm/
  StoneholmMixinPlugin      gated on Underground Village 2.1.1
  StoneholmCompatibility    version and resource fingerprint gate
  StoneholmDataFixes        ModInitializer registering the built-in worldgen pack
  mixin/                    suppresses absent-Create tables and upgrades legacy potion functions
resourcepacks/stoneholm_2_1_1_fixes/
  data/stoneholm/           repaired NBT structures and Better Villagers template pools
additionallanterns/
  AdditionalLanternsMixinPlugin applies only to the affected Additional Lanterns 1.1.2 release
  mixin/                     skips handleLanternRedstone on unloaded target chunks
visualworkbench/
  VisualWorkbenchMixinPlugin applies only when Visual Workbench + Puzzles Lib exist
  VisualWorkbenchTagFix     policy check and tag rebinding helper
  mixin/                    intercepts copyBoundTags for visualworkbench:* blocks
voxyreversez/
  VoxyReverseZProfiles      exact Voxy 0.2.19-beta and Iris 1.11.4+mc26.2 mod ID, version and JAR SHA-256
  VoxyReverseZMixinPlugin   applies all four mixins only to that pair; WARNs when both mods are present but differ
  VoxyReverseZ              Iris DepthTransformer over pack patches, forward-Z matrix conversion, plane values
  mixin/                    useReverseZ, patch-source getters, VoxyUniforms matrices and plane uniforms, Viewport accessor
justenoughfilters/
  JustEnoughFiltersProfiles exact Just Enough Filters 3.2.0 mod ID, version and JAR SHA-256 + presence of JEI
  JustEnoughFiltersMixinPlugin gates on audited Just Enough Filters 3.2.0 + any JEI and patches both target ClassNodes in postApply
  JustEnoughFiltersBytecodePatcher replaces unused parameter ALOADs before JEF's woven handlers with ACONST_NULL
  mixin/                    priority-1100 mixins on IngredientFilter and IngredientListOverlayController
hotbarsync/
  mixin/                    resets MultiPlayerGameMode.carriedIndex after createPlayer (ungated, unpinned; Debugify MC-143474 trigger)
gravestones/
  GravestonesMixinPlugin    applies whenever Gravestones is present
  OwnedGraveRenderState     duck interface carrying ownership and block state across render phases
  mixin/                    suppresses death grave text and submits model glowing outline
beautifulitems/
  BeautifulItemsProfiles     independent exact mod ID/version/full-JAR-SHA profiles for both targets
  BeautifulItemsMixinPlugin  gates each target without linking Minecraft client model classes
  mixin/                     clears each target's REGISTERED_MODELS at the exact reload initializer HEAD
incendium/
  IncendiumOptimization     fingerprints Incendium and registers version-specific built-in pack
  IncendiumCompatibility    version profiles and upstream-function fingerprint gate
resourcepacks/incendium_5_5_1_optimizations/
  data/incendium/function/  clock, entity-ID, held-item gate and Chilling Blade overrides for verified Incendium 5.5.1
  data/incendium/predicate/lampas/ holds_incendium_item gate predicate
datapack/
  DatapackReplacement       version- and fingerprint-gated built-in datapack registration; registerAnyVersion skips the version (and, with an empty map, the fingerprints)
  ResourceFingerprint       SHA-256 of upstream resources
buildersboundry/            Builder's Boundry 0.2 profile and initializer
dungeonstaverns/            Dungeons and Taverns 5.3.2 profile and initializer
gardenersdream/             Gardener's Dream profile (ungated; audited on 2.6) and initializer
resourcepacks/builders_boundry_0_2_optimizations/
  data/diesse/function/acs/ main replacement and lampas/ dispatch for verified Builder's Boundry 0.2
resourcepacks/dungeons_and_taverns_5_3_2_optimizations/
  data/nova_structures/function/ tick and swift_soar_1..3 replacements for verified Dungeons and Taverns 5.3.2
resourcepacks/gardeners_dream_optimizations/
  data/gardenersdream/function/ pot_break_check replacement for any Gardener's Dream (audited on 2.6)
resourcefix/
  ResourcePatchKey          composite key (modId, version, resourcePath) for multi-version patches
  ResourcePatchRegistry     registry of defective mod resources with SHA-256 fingerprints
  ResourcePatchResolver     runtime virtual patch resolver
  ResourcePatch             immutable patch rule record
  RpgSeriesSpellPatches     77 RPG Series spell patches (D3 P1 cooldown haste, D9 apply limits, fire coefficients, HEAL max-health share), one Target per jar
  Includes the version- and SHA-gated Wilder Wild 4.3.3 stone-pool radius repair and Rogues Sharpness replacement
lampas2-overrides/resource-patches/
  <mod>/<version>/          replacement resource assets, e.g. wilderwild/4.3.3/, rogues/3.1.3.003+26.2/
customname/
  CustomNameMixinPlugin     applies only to Custom Name 0.4.4-26.2 (common-side, server-safe)
  mixin/                    forces spaceAllowed=true in playerNameArgumentToComponent's nameArgumentToComponent call
customnamepermissions/
  CustomNamePermissionsMixinPlugin  applies whenever Custom Name is present (common-side, server-safe); WARNs that another version is unaudited
  CustomNameOperatorNodes   reflective bridge to customname:other, customname:nickname, customname:itemname and CommonPermissions.require(node, GAMEMASTERS)
  mixin/                    HEAD inject on CustomNameCommands#permissionCheck; replaces the predicate for the three operator-gated nodes only
wilderdelights/
  WilderDelightsMixinPlugin applies only to Wilder Delights 1.0.0-26.2 (common-side, server-safe)
  mixin/                    redirects the WWItems.SPLIT_COCONUT read in the tab icon supplier to a registry lookup
betterendknockback/
  BetterEndKnockbackMixinPlugin applies only to BetterEnd 26.201.6 (common-side, server-safe); WARNs on any other version
  mixin/                    MixinSquared @TargetHandler @Inject HEAD on BetterEnd's be_increaseKnockback; returns its argument
illagerblabber/
  IllagerBlabberProfile     exact mod ID, version and JAR SHA-256 gate; names vendor classes only as strings
  IllagerBlabberMixinPlugin applies only to the audited 1.1.0 artifact (common-side, server-safe)
  IllagerBlabberFixes       main entrypoint; registers ownership-checked unload and server-stop cleanup
  IllagerBlabberRegistryCleanup pure map core plus accessor adapters
  mixin/                    registry/manager accessors, identity-checked updateIllager takeover, INFO→DEBUG
mobfilter/
  MobFilterMixinPlugin      applies whenever Mob Filter is present (common-side, server-safe); bytecode contract pinned to 0.28.1+26.2
  WorldgenDimensionContext  thread-local dimension scoping during worldgen entity placement
  mixin/                    suppresses worldgen Entity.remove discard and supplies dimension to WorldgenThreadSpawnAttempt
crowdcontrol/
  SpellEngineMixinPlugin    applies whenever Spell Engine is present (common-side, server-safe); bytecode contract pinned to 1.10.9+26.2
  CrowdControlImmunity      who is protected (invader, elite, lampas.cc_immune, mount of a protected mob) and why
  ApothicBossMarkers        reflective Placebo PersistentData.peek bridge for the Apotheosis marker keys
  CrowdControlCommands      main entrypoint; /lampas ccimmunity check, only with Spell Engine installed
  mixin/                    wraps the boss gate, the movement-impairing check and the knockback-resistance read in SpellImpacts.performImpact
tridentcrits/
  CriticalStrikeMixinPlugin applies whenever Critical Strike is present (common-side, server-safe); member contract pinned to 1.0.6+26.2
  TridentCriticalStrikes    reflective Critical Strike bridge: throw snapshot, crit roll, damage source mark, crit FX
  mixin/                    wraps TridentItem.releaseUsing (snapshot) and the hurtOrSimulate call in ThrownTrident.onHitEntity (crit)
statuseffectbars/
  EffectIconPosition                  records the x/y where VanillaHUD's effect background was blitted, for the bar to read
  StatusEffectBarsMixinPlugin         applies only when Status Effect Bars and VanillaHUD are both loaded (client-side)
  mixin/HudEffectsMixin               opens a capture window around the two background blits in Hud#extractEffects
  mixin/GuiGraphicsExtractorMixin     records the drawn x/y of the six-argument blitSprite while that window is open
  mixin/StatusEffectBarRendererMixin  replaces the x and y of Status Effect Bars' render with the recorded position
fwaentityculling/
  FwaEntityCullingProfile     exact Fancy World Animations 1.3.4 and EntityCulling 1.12.0 versions; no Minecraft types
  FwaCullTaskMixinCanceller   MixinSquared canceller that removes fwa's CullTaskMixin for that pair only
client/fwaentityculling/
  FwaEntityCullingMixinPlugin applies the animation mixin only to that pair; logs the outcome
  mixin/                      re-adds fwa's animation culling at CullTask#cullEntities TAIL
client/defaultpacks/
  DefaultEnabledPacks       the five built-in pack IDs selected by default, and the selection log line
  DefaultPacksMixinPlugin   applies the mixin whenever fabric-resource-loader-v1 is loaded
  mixin/                    @ModifyArg raises NORMAL to DEFAULT_ENABLED on the client-pack create call in ResourceLoaderImpl#registerBuiltinPack
walljumpelytra/
  StopFallFlyingC2SPayload  unit C2S payload (lampas2-overrides:wall_jump_stop_fall_flying)
  WallJumpElytraNetworking  main entrypoint; registers C2S receiver when walljump is loaded and calls ServerPlayer#stopFallFlying()
client/walljumpelytra/
  WallJumpElytraMixinPlugin applies whenever walljump is loaded; WARNs on versions other than 26.2-1.3.8-fabric
  WallJumpElytraPolicy      pure state machine and predicate for cling, start-cling, 8-tick grace window, double-jump suppression, and gliding wall-grab cancel/latch
  WallJumpElytraBridge      reflective client bridge to Wall-Jump TXF fields/canWallJump, read-only wall probe, and C2S stopFallFlying sender; disables loudly on error
  mixin/                    @Inject HEAD and @WrapOperation on LocalPlayer#tryToStartFallFlying()Z; @WrapOperation on WallJumpLogic#doWallJump isHandsBusy()Z and DoubleJumpLogic#doDoubleJump isPassenger()Z
diagonalbars/
  DiagonalBarsMixinPlugin   applies only to Diagonal Blocks 26.2.0 (client-side); WARNs on any other version
  DiagonalBarsPost          a KeyValueCondition naming all four cardinal keys, and the never-matching replacement
  mixin/                    @ModifyArg on the second appendNewSelector call (ordinal 1) in MultiPartAppender#appendDiagonalSelectors, @Local source selector
trashslotsnap/
  TrashSlotSnapMixinPlugin  applies only to TrashSlot 26.2.0.3 (client-side); WARNs on any other version
  TrashSlotSnap             resolves the saved snap's x/y for the current screen; ranges clamp; no snap or unknown snap keeps the saved value
  mixin/                    @ModifyReturnValue on TrashSlotComponent#getAbsoluteSlotX/getAbsoluteSlotY (private), @Shadow layout/settings/context
src/gametest/               server GameTests (./gradlew runGameTest, part of check) with real Spell Engine, Spell Power, Rogues, Critical Strike, and Wall-Jump TXF;
                            dev/shadowsoffire/placebo/util/PersistentData there is a TEST DOUBLE, never shipped
```

Threading: the client thread owns everything except the recorder's serialisation executor, the
playback loader executor, `AvatarRecorder.stop` (also called from netty on `channelInactive`), and
`recordPing` (also called from Figura's websocket thread). Keep it that way, and keep `ReplayFiles`
access inside `synchronized (replayFile)` — ReplayStudio's `ZipReplayFile` uses plain `HashMap`s and
ReplayMod's own save service takes the same lock.

The Lootr/Fast Item Frames bridge introduces no background executor. Common state and interaction
remain on the logical server thread; its render-state and attack hooks remain on the client thread.

## Definition of done

1. `./gradlew build` passes.
2. Every new Figura/ReplayMod member confirmed against the real jar with `javap`; every direct
   Lootr/Fast Item Frames/Puzzles Lib API use compiled against the pinned artifact and checked
   against the deployed jar versions.
3. Relevant mixins observed applying in `run/logs/debug.log`, with no injection failures. For common
   features, also verify the dedicated server starts with its common mixins applied.
4. Anything visual confirmed by the user in their live instance, or explicitly reported as
   unverified.
5. New behaviour and any new limitation written into `README.md` and, when it changes agent-facing
   architecture or verification knowledge, this file.

## Structure DFU compatibility architecture

The common-side Trinkets datafix repair is a narrowly gated MixinExtras return-value hook. It targets
Minecraft 26.2 V1460 player/entity schema lambdas and repairs only the audited `trinkets_updated`
4.1.1+26.2 V1460 class, selected by exact version and class-hash (SHA-256 recorded in the compatibility
manifest). The 4.1.1 shape needs flat-slot and unknown-entry preservation and Cardinal sibling retention.
It preserves vanilla DFU ownership and fails closed on absent versions, hash mismatch, or unknown
Product/Sum shape. This is common-side and must be present on dedicated servers as well as integrated clients.

Verification requires pure shape/gate tests, the semantic DFU fixtures, and an exact deployed-pack
runtime run. Build success alone is insufficient; until that runtime run passes, report the hook as
pending. The headless runtime probe passed for the 4.1.1 artifact with production JAR `7efacfbb…`; after the
4.1.0 profile was removed, the helper probe passed again on `53e278ad…` (4.1.1 schema code unchanged); the deployed-pack run has not been done.
Re-evaluate bees, spawners, and block-attached entity reports after this schema repair.


## Grim Kingdoms zero-level enchantment resources

Grim Kingdoms 2.0.3 ships zero-level entries inside item component enchantment `levels` maps.
These are a separate invalid-value defect from the repaired Trinkets schema issue. Ten exact
resource/version/SHA-gated replacements remove only the 32 audited zero entries; do not
pre-migrate DataVersion or bypass vanilla DFU. The resolver requires readable originals for
binary NBT replacements. Provenance and paths are in `docs/evidence/grim-zero-enchantments.json`;
`tools/repair_grim_zero_enchantments.py` reproduces/verifies assets using nbtlib 2.0.4.
Full Minecraft NbtIo equality tests preserve all other fields. Live placement is unverified.

## Beautiful item-model reload compatibility

Beautiful Enchanted Books `6.0.0` and Beautiful Potions `2.0.1` create new Fabric
`ExtraModelKey` instances during each `initialize(Set, ModelLoadingPlugin.Context)` call but keep
the first key per item in their static `REGISTERED_MODELS` maps. The model resolver no longer
recognizes those old keys after a resource reload. Each client mixin clears only its target's map at
the HEAD of that exact overload, before upstream registers the current reload's keys.

`BeautifulItemsProfiles` binds each target independently to its mod ID, exact metadata version, and
full origin JAR SHA-256. It accepts only one readable regular path origin; absent mods, unexpected
versions or hashes, non-path origins, unreadable files, and multiple origin paths fail closed. The
Mixin plugin and profile helper contain no Minecraft client model references, and the optional mods
are not build or runtime dependencies. `defaultRequire` stays `1` so a moved initializer stops
startup when the exact supported artifact is selected.

Gate, client-config, and injection contracts pass focused tests, and both installed class descriptors
and registration bytecode were checked with `javap`. The exact-artifact isolated client probe
reproduced the unpatched reload failure and verified repeated reload, selected-model removal,
empty input, restoration, and controlled particle-sprite selection with the fix. The resolver uses
synthetic stacks without world registry synchronization; full-pack behavior and visible inventory
rendering remain unverified. See
`docs/beautiful-items-reload.md` and `docs/evidence/beautiful-items-reload.json`; the probe runner is
`tools/beautiful-items-probe/run.py`.

## Lampas knowledgebase (lampas-kb)

`.mcp.json` connects the `lampas-kb` MCP server at `https://kb.lampas.town/mcp`; it needs a token from https://kb.lampas.town/auth/token in the `LAMPAS_KB_TOKEN` environment variable ([kb README](https://github.com/justbecauseph/lampas-two-kb/blob/main/kb/README.md#mcp-server-lampas-kb)). Ask it before stating what is deployed, decided or designed for Lampas 2 outside this repository: take versions from its `status` tool, attribute discussion to the person who said it, and treat plans as intent.
