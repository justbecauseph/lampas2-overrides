# Reference jars

Pinned artifacts and source checkouts used for `javap`, contract tests and `run/mods/`. Paths are
relative to this repo. Compile/test pins live in `gradle.properties`; before release, compare against
the jars actually deployed to the server and Prism instance.

| What | Where |
|---|---|
| Figura 0.1.6-rc.1+26.2 (build 5ac92281) | `../lampas-pipeline/pack/custom/figura-0.1.6-rc.1+26.2.jar` (SHA-256 `64b42967…bd8d`) — pipeline artifact; sources at `../figura-port` |
| ReplayMod 26.2-2.6.28 | `../lampas-pipeline/.lampas/cache/modrinth/Nv2fQJo5/eHbYuA7P/replaymod-26.2-2.6.28.jar` (2.6.27 remains in the Prism instance) |
| Chatting 3.2.11+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/8pJYUDNi/TKc9r1Iu/chatting-3.2.11+26.2.jar` (SHA-256 `891b0de0…7994`); sources at `../Chatting` (stonecutter — trust the built jar) |
| Lootr 1.24.41.124 | `../lampas-pipeline/.lampas/cache/modrinth/EltpO5cN/HegkPUoM/lootr-fabric-26.2-1.24.41.124.jar`; sources at `../Lootr` |
| Fast Item Frames 26.2.1 | `../lampas-server-fabric/mods/FastItemFrames-v26.2.1-mc26.2.x-Fabric.jar`; sources at `../fast-item-frames` |
| Puzzles Lib 26.2.5 | `../lampas-pipeline/.lampas/cache/modrinth/QAGBst4M/TXPuVSH3/puzzleslib-v26.2.5-mc26.2.x+fabric.jar` |
| Fabric API 0.161.2+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/P7dR8mSH/DObWGuFb/fabric-api-0.161.2+26.2.jar` |
| Better Lib 2.1.3 | `../lampas-pipeline/.lampas/cache/modrinth/2x0ULgTj/AX5DjaUW/better_lib-fabric-26.1-2.1.3.jar` (POI and filesystem defects fixed upstream; demo villager mixin still applies) |
| Underground Village 2.1.1 | `../lampas-server-fabric/mods/underground_village-fabric-26.1-2.1.1.jar` |
| Additional Lanterns 1.2.0 | `../lampas-pipeline/.lampas/cache/modrinth/jXNvTKds/G7KQFDBz/additionallanterns-1.2.0-fabric-mc26.2.jar` (SHA-256 `16a52800…183f`) |
| Jade 26.2.11 | `../lampas-server-fabric/mods/Jade-mc26.2-Fabric-26.2.11.jar` |
| Custom Name 0.4.4 | `../lampas-server-fabric/mods/customname-fabric-0.4.4-26.2.jar` (SHA-256 `d70aff25…bb04`, Modrinth `saIlazMs` version `w6yXsioC`; the Gradle test and GameTest classpath copy is byte-identical; nests Common Permissions API 0.1.3-26.2) |
| Wilder Delights 1.0.0-26.2 | `../lampas-server-fabric/mods/wilderdelights-1.0.0-26.2.jar` (SHA-256 `b21035bd…c543`, Modrinth version `eeUXfbLN`) |
| Gravestones 1.4.3 | `../lampas-server-fabric/mods/gravestones-1.4.3+26.2+A.jar` |
| Incendium Legacy 5.5.1 | `../lampas-server-fabric/mods/Incendium_26.2_v5.5.1.jar` |
| Builder's Boundry 0.2 (`mr_builders_boundry`) | `../lampas-server-fabric/mods/builders-boundry-0.2.jar` |
| Dungeons and Taverns 5.3.2 (`mr_dungeons_andtaverns`) | `../lampas-server-fabric/mods/dungeons-and-taverns-5.3.2.jar` |
| Magic Vibe Decorations 3.0.1 (`magic_vibe_decorations`) | `../lampas-pipeline/.lampas/cache/modrinth/MPAgKQOE/48BVdgry/magic_vibe_decorations-3.0.1-fabric-26.1.2-26.3.jar` (SHA-256 `a7d9d509…9ab1`) |
| Gardener's Dream 2.6.1 (`mr_gardeners_dream`) | `../lampas-server-fabric/mods/gardeners-dream-2.6.1.jar` (SHA-256 `bc02f31b…20dc`) |
| Structory: Towers 1.0.17 (`structory_towers`) | `../lampas-server-fabric/mods/Structory_Towers_26.2_v1.0.17.jar` (SHA-256 `226d8cb1…a372`) |
| Trek B0.6.2 (`mr_trek`, declared version `1-B0.6.2`) | `../lampas-server-fabric/mods/trek-B0.6.2.jar` (SHA-256 `5ea0837a…c022`) |
| Waystones 26.2.0.13 (`waystones`) | `../lampas-server-fabric/mods/waystones-fabric-26.2-26.2.0.13.jar` (SHA-256 `d6cb9d9f…eff0`); source of the plaza templates in `src/test/resources/upstream/waystones/26.2.0.13/` and of the shipped copies in `src/main/resources/data/lampas/structure/village/waystone_plaza/` |
| WalksyLib 2.0.12+26.2 (`walksylib`) | `../lampas-pipeline/.lampas/cache/modrinth/7P86n6Vg/qwTpk4Hm/WalksyLib-2.0.12+26.2.jar` (SHA-256 `7f1cb7f6…d152`, Modrinth `7P86n6Vg` version `qwTpk4Hm`); test-only Modrinth dependency read by `WalksyLibUpdatesContractTest` |
| Client Projectiles 1.1.2+26.2 (`clientprojectiles`) | `../lampas-pipeline/.lampas/cache/modrinth/7GJJosXo/wr6ziWkB/ClientProjectiles-1.1.2+26.2.jar` (SHA-256 `47d3ca31…c3259`, Modrinth `7GJJosXo` version `wr6ziWkB`); test-only Modrinth dependency read by `ClientProjectilesContractTest` |
| Puddles & Floods 1.1.6 (`puddleflood`) | `../lampas-pipeline/.lampas/cache/modrinth/xeRVd78z/3Lk0In7q/puddleflood-1.1.6+26.2-fabric.jar` (SHA-256 `e5789d0a…be39`, Modrinth `xeRVd78z` version `3Lk0In7q`, declared `fabric.mod.json` version `1.1.6`); test-only Modrinth dependency read by `PuddleFloodContractTest` |
| Amecs 1.6.5+mc26.2-pre-2 (`amecs`, Modrinth `rcLriA4v` version `amSqflWR`; nests `amecsapi` `1.8.3+mc26.2-pre-2` and `amecs_key_modifiers` `1.0.2+mc26.2-pre-2`) | `../lampas-pipeline/.lampas/cache/modrinth/rcLriA4v/amSqflWR/amecs-bundle-1.6.5+mc26.2-pre-2.jar` (outer SHA-256 `717d51cf…860a`; nested `amecs-api-legacy-1.8.3+mc26.2-pre-2.jar` SHA-256 `1e1b289b…2fc`; nested `amecs-key-modifiers-1.0.2+mc26.2-pre-2.jar` SHA-256 `c41f4202…cfaa`); test-only Modrinth dependency read by `AmecsKeyNameContractTest` and `AmecsDeprecationContractTest` |
| Leawind's Third Person 3.0.3-beta+fabric-26.2 (`leawind_third_person`, Modrinth `S3D3QF0M` version `Fpowpwas`) | `../lampas-pipeline/.lampas/cache/modrinth/S3D3QF0M/Fpowpwas/leawind_third_person-3.0.3-beta+fabric-26.2.jar` (SHA-256 `03cdc3d2…437a`, declared `fabric.mod.json` version `3.0.3-beta+fabric-26.2`); test-only Modrinth dependency read by `LeawindEatingContractTest` |
| Plasmo Voice 2.2.2 (`plasmovoice`, Modrinth `1bZhdhsH` version `3ULlfeRj`) | `../lampas-pipeline/.lampas/cache/modrinth/1bZhdhsH/3ULlfeRj/plasmovoice-fabric-26.2-2.2.2.jar` (SHA-256 `c7d23c5b…58172`, declared `fabric.mod.json` version `2.2.2`); test-only Modrinth dependency read by `PlasmoVoicePttContractTest` |
| YDM's Weapon Master 4.4.4 (`weaponmaster_ydm`, Modrinth `qi1sj2da` version `eqYaSG8r`) | `../lampas-pipeline/.lampas/cache/modrinth/qi1sj2da/eqYaSG8r/weaponmaster_ydm-fabric-26.2-4.4.4.jar` (declared `fabric.mod.json` version `4.4.3`); test-only Modrinth dependency read by `HeavyCrossbowContractTest` |
| BetterEnd 26.201.7 (`betterend`, Modrinth `gc8OEnCC` version `6kQHZbDi`) | `better-end-26.201.7.jar` (SHA-256 `16c9d1bf…505a`); test-only Modrinth dependency read by `BetterEndKnockbackContractTest`. A runtime check also needs `bclib-26.201.7.jar`, `worldweaver-26.201.7.jar` (mod ID `wover`) and `wunderlib-26.201.3.jar` |
| BetterNether 26.201.7 (`betternether`, Modrinth `MpzVLzy5` version `Ctnph3z8`) | `../lampas-pipeline/.lampas/cache/modrinth/MpzVLzy5/Ctnph3z8/better-nether-26.201.7.jar` (SHA-256 `2b552344…5d7e`); test-only Modrinth dependency read by `BetterNetherAttributesContractTest`. Needs the same `bclib`, `worldweaver` and `wunderlib` runtime set as BetterEnd |
| Mob Filter 0.28.1+26.2 | `../lampas-server-fabric/mods/mobfilter-fabric-0.28.1+26.2.jar` |
| Formations Overworld 1.0.5+c | `../lampas-server-fabric/mods/formationsoverworld-1.0.5c-mc1.21+.jar` |
| Grim Kingdoms 2.0.3 | `../lampas-server-fabric/mods/grim-kingdoms-lost-structures-ruins-2.0.3.jar` |
| Pyrite 0.19.2+26.2 | `../lampas-pipeline/.lampas/cache/modrinth/qO4ozPoe/dcETqXx9/pyrite-0.19.2+26.2-fabric.jar` (SHA-256 `f1dda268…448b`) |
| Easter's Delight 1.3.1 | `../lampas-server-fabric/mods/eastersdelight-fabric-26.2-1.3.1.jar` |
| Spanish Delight 26.2-1.0.11 (`spanishdelight`) | `../lampas-server-fabric/mods/spanishdelight-26.2-1.0.11.jar` (SHA-256 `dfa91d73…e74c`, Modrinth `E2LV3K2B` version `Eo49hUEj`) |
| Rogues 3.1.3.003+26.2 | `../lampas-server-fabric/mods/rogues-fabric-3.1.3.003+26.2.jar` |
| Ender Zoology 26.2.0 (`enderzoology`) | `../lampas-server-fabric/mods/EnderZoology-v26.2.0-mc26.2.x-Fabric.jar` (SHA-256 `0f45423a…6bcf9e`, Modrinth `CUQhzQjg` version `ZH7vZ3hL`) |
| Apothic Enchanting 3.0.6 | `../lampas-pipeline/pack/custom/ApothicEnchanting-26.2-3.0.6.jar` (SHA-256 `7470f9d0…8893`; source of the flat Sharpness definition, unchanged from 3.0.5) |
| RPG Series spell jars | `../lampas-server-fabric/mods/`: `wizards-`, `paladins-`, `archers-fabric-3.1.3.003+26.2.jar`, `spell_engine-fabric-1.10.9+26.2.jar`, `skill_tree-fabric-1.7.0+26.2.jar`, `relics-fabric-1.4.1+26.2.jar`; pins in `tools/generate_rpg_spell_patches.py` |
| Spell Power 1.6.2 | `../lampas-server-fabric/mods/spell_power-fabric-1.6.2+26.2.jar` (`SpellPower.getHaste`, `SpellPower$Result`) |
| Critical Strike 1.0.6+26.2 | `../lampas-server-fabric/mods/critical_strike-fabric-1.0.6+26.2.jar` (SHA-256 `69872634…1234`, Modrinth version `eozhJvBr`); nests Tiny Config 4.0.1 (`net.tiny_config.ConfigManager`) |
| Voxy 0.2.19-beta | `../lampas-pipeline/.lampas/cache/modrinth/fxxUqruK/LzyXnE51/voxy-0.2.19-beta.jar`; sources at `../voxy` (commit `02dfb1b7` is the 0.2.19-beta build; upstream branch `263` holds the reverse-Z fix) |
| Iris 1.11.4+mc26.2 | `../lampas-pipeline/.lampas/cache/modrinth/YL57xq9U/gxZWWnKH/iris-fabric-1.11.4+mc26.2.jar`; sources at `../Iris` (`f98544835^` matches the jar's `DepthTransformer`) |
| Signs Faster 1.0.3 (`sf-plus`, Modrinth `UsPHgp6z`) | `../lampas-pipeline/.lampas/cache/modrinth/NqwetDY4/UsPHgp6z/Signs Faster (v1.0.3) - 26.2 (Fabric).jar` (SHA-256 `849496da…7e41`; closed source; the test classpath uses the same Modrinth version) |
| Diagonal Windows 26.2.0 (`diagonalwindows`, Modrinth `oOi0CKes` version `6dcXwYY3`; nests Diagonal Blocks 26.2.0) | `../lampas-pipeline/.lampas/cache/modrinth/oOi0CKes/6dcXwYY3/DiagonalWindows-v26.2.0-mc26.2.x-Fabric.jar` |
| TrashSlot 26.2.0.3 (`trashslot`, Modrinth `vRYk0bv7` version `AnS25HnQ`) | `../lampas-pipeline/.lampas/cache/modrinth/vRYk0bv7/AnS25HnQ/trashslot-fabric-26.2-26.2.0.3.jar` (SHA-256 `0b73489b…e82a`; the compile and test classpath use the same Modrinth version) |
| Wall-Jump TXF `26.2-1.3.8-fabric` (`walljump`, Modrinth `oUoetxfR` version `USvdhBa1`) | `../lampas-pipeline/.lampas/cache/modrinth/oUoetxfR/USvdhBa1/walljump-26.2-1.3.8-fabric.jar` (SHA-256 `26855ef5…9b75`; test-only Modrinth dependency; runtime binds by reflection) |
| Hardcore Revival 26.2.0.6 (`hardcorerevival`, Modrinth `HqKoXaXz` version `NqBY7aOQ`) | `../lampas-pipeline/.lampas/cache/modrinth/HqKoXaXz/NqBY7aOQ/hardcorerevival-fabric-26.2-26.2.0.6.jar` (SHA-256 `45488de7…4697`; test and GameTest Modrinth dependency; runtime binds by reflection) |
| Balm 26.2.0.10 (`balm`, Modrinth `MBAkmtvl` version `Rc8wIC7l`) | `../lampas-pipeline/.lampas/cache/modrinth/MBAkmtvl/Rc8wIC7l/balm-fabric-26.2-26.2.0.10.jar` (SHA-256 `952f5c61…c7e4`; GameTest runtime only, for Hardcore Revival) |
| Umbrellas 1.4.4 (`umbrellas`, Modrinth `dgTb67Ox` version `Z8GYHxx5`) | `../lampas-server-fabric/mods/umbrellas-1.4.4+26.2+A.jar` (SHA-256 `b664d460…511c`; test and GameTest Modrinth dependency; mixin names `UmbrellaUtils` only by string) |
| PneumonoCore 1.3.1 (`pneumonocore`, Modrinth `ZLKQjA7t` version `904miTgt`) | `../lampas-server-fabric/mods/pneumonocore-1.3.1+26.2+A.jar` (SHA-256 `8740f369…5ccd`; GameTest runtime only, for Umbrellas) |
| PvP Toggle 1.6.1+26.2 (`pvptoggle`, Modrinth `N4z36VBo` version `xldzDGQd`) | `../lampas-server-fabric/mods/pvptoggle-1.6.1+26.2.jar` (SHA-256 `e478e531…66e5`; test and GameTest Modrinth dependency; mixin names `PvPToggleCore` only by string) |
| MixinSquared 0.3.7-beta.3 | Bundled as `META-INF/jars/mixinsquared-fabric-0.3.7-beta.3.jar` (nested jar-in-jar). C2ME 0.4.2-alpha.0.79 (`environment` `*`) nests `mixinsquared-fabric-0.3.7-beta.1.jar`, so a dedicated server with C2ME already loads that copy through C2ME; Fabric Loader is expected to select this mod's 0.3.7-beta.3 there (not run on a server). AsyncParticles 26.2.5.1-alpha.1+26.2 (`environment` `client`) nests `mixinsquared-fabric-0.3.7-beta.3.jar`. |
| Figura sources | `../figura-port/common/src/main/java/org/figuramc/figura/` |
| ReplayMod sources | `../ReplayMod/src/main/java/com/replaymod/` — preprocessed, read `//#if MC>=…` blocks carefully |
| Minecraft 26.2 sources | `../figura-port/.mcsources/` — decompiled, authoritative |

**ReplayMod cannot be built from its repo on this machine.** `libs/ReplayStudio` uses
`xyz.wagyourtail.jvmdowngrader` 0.7.2, whose `ShadeTransform` fails to configure under a Java 25
Gradle daemon. Use the jar above; it serves for both `javap` and `run/mods/`.
