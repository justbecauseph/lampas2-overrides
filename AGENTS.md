# lampas2-overrides — agent guide

A Fabric mod for Minecraft 26.2 holding compatibility fixes between mods that do not know about each
other. Each fix lives in its own package with its own mixin config and gate plugin and binds only the
members it needs — one mod being absent or having moved a member must never disable an unrelated
feature. The mod's environment is `*`: `src/main` holds common code that must also run on a dedicated
server; `src/client` holds client-only code.

This file holds the rules and the feature index. The per-feature knowledge (upstream defects, bytecode
facts, verification recipes) is in `docs/agents/`. **Read the feature's doc before touching it**; most of it
cost real time to establish and cannot be recovered from the code.

| Doc | Covers |
|---|---|
| `docs/agents/reference-jars.md` | Pinned jar paths, SHA-256s and source checkouts for `javap` |
| `docs/agents/figura.md` | Figura ↔ ReplayMod bridge, Chatting chat heads, Punchy! Moves pose; threading |
| `docs/agents/lootr.md` | Lootr ↔ Fast Item Frames conversion, Lootr tick-delay gate |
| `docs/agents/datapacks.md` | Incendium, Builder's Boundry, Dungeons and Taverns, Gardener's Dream, Stoneholm packs |
| `docs/agents/resource-patches.md` | Virtual resource patcher, waystone pools, Rogues Sharpness, Grim Kingdoms |
| `docs/agents/rpg-spells.md` | RPG Series spell patches, crowd-control immunity |
| `docs/agents/custom-name-jade.md` | Jade nameplates, Jade ↔ Custom Name, Custom Name parsing and operator gate |
| `docs/agents/common-fixes.md` | Other common fixes (Mob Filter, IllagerBlabber, BetterEnd, tridents, Hardcore Revival gliding, Trinkets DFU, …) |
| `docs/agents/client-fixes.md` | Other client fixes (Voxy, JEF, HUD, signs, bars, TrashSlot, boats, wall-jump, …) |

## Hard rules

1. **Never add Figura or ReplayMod as a build dependency.** Both are resolved by name at runtime
   (`FiguraApi`, `ReplayModApi`); ReplayMod's 26.2 build is published nowhere Gradle can resolve and
   Figura is a moving local port. Other targets are `compileOnly` from Modrinth/Fabric Maven, or
   test-only jars read by contract tests. Never bundle a target mod or make it a mandatory runtime
   dependency.
2. **Never guess an external-mod member, descriptor or contract.** Confirm with `javap` against the jars
   in `docs/agents/reference-jars.md`, compile against the pins in `gradle.properties`, and before release
   compare against the jars actually deployed to the server and Prism instance. A wrong mixin descriptor
   is compile-clean and runtime-fatal.
3. **Fail loud, never half-work.** Mixin configs use `defaultRequire: 1`; reflective bridges report the
   first missing member and disable themselves with that name in the log. Do not soften either into a
   silent fallback — a half-working bridge corrupts data or misleads with no way to tell. (Use
   `require = 0` only for a cosmetic path where losing it beats refusing to start.)
4. **Keep common and client code separated.** Server behaviour goes in `src/main`, rendering and client
   input in `src/client`. Plugin and profile classes must not load Minecraft client classes or vendor
   classes they gate on.
5. **Respect each feature's gate.** Most fixes are pinned to an exact version and often the JAR SHA-256,
   and WARN (not fail) on another version; a few apply to any version by owner decision. Do not widen or
   drop a gate without re-auditing the upstream bytecode or data (each doc names the contract test).
6. **Never claim unverified behaviour is verified.** The dev client cannot show an authenticated Figura
   avatar. Visual and in-game behaviour is confirmed by the user or reported as unverified.

## Toolchain facts

- Minecraft 26.2 ships deobfuscated — no intermediary, refmap or remapping. `remap = false` on
  external-mod mixins is documentation, but keep it.
- Decompiled Minecraft 26.2 sources: `../figura-port/.mcsources/` (authoritative).
- ReplayMod cannot be built from its repo on this machine; use the reference jar.
- Mixin applies higher `priority` values later. Injecting into another mod's `@Unique`/merged handler needs
  a higher priority than that mod's mixin (e.g. MixinSquared `@TargetHandler` at 1500).
- Fabric Loader drops leading zeros from version components (`3.1.3.003` → `3.1.3.3`). Register the version
  the upstream `fabric.mod.json` declares; `ResourcePatchKey` normalizes it.
- Patches to synced registries (enchantments, spells) must also run on clients, so the pipeline ships this
  jar with `side = "both"`.
- MixinSquared 0.3.7-beta.3 is bundled jar-in-jar; C2ME nests beta.1, and Loader is expected to pick ours.

## Feature index

Gate: **exact** = exact version (± SHA), WARNs otherwise; **any** = applies whenever the mod is present.

| Package | Side | Fixes | Gate | Doc |
|---|---|---|---|---|
| `client/figurareplay` | client | Figura avatars in ReplayMod recordings | Figura + ReplayMod present | figura |
| `client/chatheads` | client | Figura avatars in Chatting chat heads | Figura + Chatting present | figura |
| `client/figurapunchy` | client | Figura avatars follow Punchy! Moves body tilt | Figura + Punchy! Moves present | figura |
| `client/compat` | client | `Reflection` helpers; failures throw `BridgeException` | — | — |
| `lootrfastframes` | both | Lootr item frames → Fast Item Frames blocks | Lootr + Fast Item Frames present | lootr |
| `lootrtickgate` | common | Lootr tick delay before data lookup | exact 1.24.41.124 + SHA | lootr |
| `incendium` | common | Incendium tick-function datapack | exact 5.5.1 + fingerprints | datapacks |
| `buildersboundry` | common | Builder's Boundry tick datapack | exact 0.2 + fingerprints | datapacks |
| `dungeonstaverns` | common | Dungeons and Taverns Swift Soar datapack | exact 5.3.2 + fingerprints | datapacks |
| `gardenersdream` | common | Gardener's Dream pot-break check | any (audited 2.6.1) | datapacks |
| `stoneholm` | common | Underground Village loot data + worldgen assets | exact 2.1.1 + fingerprints | datapacks |
| `datapack` | common | `DatapackReplacement`, `ResourceFingerprint` | — | datapacks |
| `resourcefix` | common | Virtual resource patches (mcmeta, worldgen, Sharpness, Repellent, aeternium & healer armor recipes, 81 RPG Series spells) | per mod/version/path + SHA; Repellent ungated | resource-patches |
| `crowdcontrol` | common | Apotheosis elite/invader CC immunity | Spell Engine any (pinned 1.10.9) | rpg-spells |
| `client/jadenameplates` | client | Suppress in-world nameplates for Jade | Jade present | custom-name-jade |
| `client/jadecustomname` | client | Custom Name display names in Jade titles and owner lines | Jade present | custom-name-jade |
| `customname` | common | Multi-word Custom Name arguments | exact 0.4.4-26.2 | custom-name-jade |
| `customnamepermissions` | common | Operator gate on `/name other`, `/name nickname`, `/itemname` | any (audited 0.4.4-26.2) | custom-name-jade |
| `betterlib` | common | Better Lib demo villager registration | Better Lib present | common-fixes |
| `additionallanterns` | common | Redstone check loading unloaded chunks | exact 1.2.0 | common-fixes |
| `mobfilter` | common | Worldgen discard deadlock + dimension context | any (pinned 0.28.1+26.2) | common-fixes |
| `magicvibe` | common | Scheduled block ticks off for the namespace | any (audited 3.0.1) | common-fixes |
| `illagerblabber` | common | Voice-registry leak | exact 1.1.0 + SHA | common-fixes |
| `wilderdelights` | common | Creative tab icon under Wilder Wild 4.3 | exact 1.0.0-26.2 | common-fixes |
| `betterendknockback` | common | Weapon Attack Knockback added to base knockback | exact 26.201.7 | common-fixes |
| `betternetherattributes` | common | `betternether:naga_projectile` registered through `FabricDefaultAttributeRegistry` | exact 26.201.7 | common-fixes |
| `tridentcrits` | common | Critical Strike crits for thrown tridents | any (pinned 1.0.6+26.2) | common-fixes |
| `knockoutglide` | both | No elytra gliding while knocked out by Hardcore Revival | any (pinned 26.2.0.6) | common-fixes |
| `trinketsdatafix` | common | Trinkets V1460 DFU schema repair | exact 4.1.1 + class SHA | common-fixes |
| `quickcraftcursor` | common | Cursor item resync held back during a drag placement (ghost cursor item) | ungated (vanilla) | common-fixes |
| `raidbossbar`, `client/raidbossbar` | both | Raid `totalHealth` sync with post-spawn health scaling and `NaN` boss bar sanitization | ungated (vanilla) | common-fixes |
| `cluttered` | common | Cluttered `HandDrillItem` permission/block guard, `ChairEntity` persistence & orphan cleanup, `ChairBlock` stale-occupied self-heal | any (audited 3.0.3-26.2.x-0.1.2-fabric-unofficial) | common-fixes |
| `umbrellas` | common | Umbrellas `UmbrellaUtils` unloaded-chunk guard (`isUnderUmbrella`, `getShelteredHeight`, `getHeightInSmoke`) | exact 1.4.4 | common-fixes |
| `pvptoggle` | common | Exclude hostile `Enemy` and mob-owned `OwnableEntity` mobs (`Vex`, `Surrendered`) from PvP Toggle tameable protection and combat-flagging | any (audited 1.6.1+26.2) | common-fixes |
| `spellrelations` | common | Prevent Spell Engine `EntityRelations#getRelation` from treating orphaned hostile `OwnableEntity` mobs (`Vex`, `Surrendered`) as absent-owner `FRIENDLY` pets | any (audited 1.10.9+26.2) | rpg-spells |
| `protocol` | both | `lampas:handshake_*` pack-version handshake; rejects mismatched clients | — | — |
| `walljumpelytra` | both | Wall-Jump TXF elytra takeoff, grace window, double jumps | any (audited 26.2-1.3.8-fabric) | client-fixes |
| `client/voxyreversez` | client | Voxy reverse-Z under Iris shader packs | exact Voxy 0.2.19-beta + Iris 1.11.4, SHA | client-fixes |
| `client/voxychat` | client | Voxy errors kept out of chat | Voxy present | client-fixes |
| `client/signsfaster` | client | Signs with a blank first line | exact 1.0.3 | client-fixes |
| `client/diagonalbars` | client | Rotated bars post on diagonal bars | exact Diagonal Blocks 26.2.0 | client-fixes |
| `client/trashslotsnap` | client | Trash slot re-snapped to current screen size | exact 26.2.0.3 | client-fixes |
| `client/defaultpacks` | client | Five built-in resource packs selected by default | Fabric resource loader present | client-fixes |
| `client/hotbarsync` | client | Hotbar slot resync after respawn | ungated on purpose | client-fixes |
| `client/gravestones` | client | Death inscriptions hidden, owner glow outline | Gravestones present | client-fixes |
| `client/visualworkbench` | client | Tag rebinding on reload under Puzzles Lib | both present | client-fixes |
| `client/beautifulitems` | client | Stale item-model keys after reload | exact versions + SHA, per mod | client-fixes |
| `client/punchymovesupdates`, `client/walksylibupdates` | client | Update checks off (pack pins versions) | mod present | client-fixes |
| `client/clientprojectiles` | client | Negative client-only entity IDs for Client Projectiles' local projectiles | exact 1.1.2+26.2 | client-fixes |
| `client/puddleflood` | client | Guard Puddles & Floods `handleBlockUpdate` injection against off-thread / null `level` | exact 1.1.6 | client-fixes |
| `client/amecskeyname` | client | Guard Amecs Key Modifiers `getLocalizedName` against off-thread / null `Font#width` | exact 1.0.2+mc26.2-pre-2 | client-fixes |
| `client/amecsdeprecation` | client | Suppress Amecs Core Legacy API `AmecsLegacyDeprecationEmitter#invoke` `RuntimeException` log spam | exact 1.8.3+mc26.2-pre-2 | client-fixes |
| `client/leawindeating` | client | Expand Leawind's Third Person `Bridge#isEating` to cover `DataComponents.CONSUMABLE` and `EAT`/`DRINK` animations | any (audited 3.0.3-beta+fabric-26.2) | client-fixes |
| `client/plasmovoiceptt` | client | Remap Plasmo Voice default Push-to-Talk (`key.plasmovoice.proximity.ptt`) from Left Alt (`342`) to `V` (`86`) | any (audited 2.2.2) | client-fixes |
| `client/heavycrossbow` | client | Scale `archers:*heavy_crossbow` by `0.5` and compensate half of `crossbow_32.json` translation in Weapon Master back-slot render | exact `weaponmaster_ydm` 4.4.3 (from 4.4.4 jar) | client-fixes |
| `client/boatmask` | client | FA/EMF boat water mask for 108 layers | providers exact (BetterX any), EMF any | client-fixes |

## Verifying changes

The dev client (`./gradlew runClient`, optional-mod jars in `run/mods/`) proves structure: mixins apply
and data flows. It does not prove visuals. A mixin only applies when its target class loads, so some only
appear after a world loads or a feature is used.

```bash
grep "Mixing .* from lampas2-overrides" run/logs/debug.log   # every relevant mixin should appear
grep -i "lampas2.*\(Critical\|error\|fail\)" run/logs/debug.log
```

- `./gradlew build` runs unit and contract tests; `./gradlew runGameTest` (part of `check`) runs server
  GameTests in `src/gametest/` with real target jars and writes logs to `build/run/gameTest/logs/`. The
  GameTest server is not a `DedicatedServer`; common features also need a `runServer` startup check.
- `-Dmixin.debug.export=true` writes merged classes to `.mixin.out/` for bytecode checks.
- Each feature's doc lists its expected startup log line, mixins and in-game checks.
- `run/mods/` holds a stale Fabric API 0.152.1 and a `figura-0.1.6+26.2` that crashes the dev client before
  mod init (`LivingEntityAccessor`: `@Intrinsic method must be prefixed interface method`); move them out
  when they get in the way.

**Live testing and deployment** go through `../lampas-pipeline`:

1. Copy `build/libs/lampas2-overrides-<version>.jar` to `../lampas-pipeline/pack/custom/`. The pack entry
   (`pack/mods/lampas2-overrides-*.toml`) names the jar file, so a version bump also needs that entry
   replaced (see the `lampas-custom-jar-deploy` workflow).
2. In `../lampas-pipeline`: `bun run lampasctl resolve`, `bun run lampasctl validate`,
   `bun run lampasctl manifest --portal https://dev.lampas.town`.
3. Deploy the server with `python deploy_pack.py` in `../lampas-server-fabric`.
4. Clients sync via the Lampas Launcher or `lampasctl install`.

## Definition of done

1. `./gradlew build` passes.
2. Every new external member confirmed with `javap` or compiled against the pinned artifact, and checked
   against the deployed jar versions.
3. Relevant mixins observed applying in `run/logs/debug.log` with no injection failures; for common
   features, the dedicated server also starts with them applied.
4. Anything visual confirmed by the user in their live instance, or explicitly reported as unverified.
5. New behaviour and limitations written into `README.md`; new agent-facing knowledge into the feature's
   doc in `docs/agents/` (and the index above when a package, side or gate changes).

## Lampas knowledgebase (lampas-kb)

`.mcp.json` connects the `lampas-kb` MCP server at `https://kb.lampas.town/mcp`; it needs a token from
https://kb.lampas.town/auth/token in `LAMPAS_KB_TOKEN`
([kb README](https://github.com/justbecauseph/lampas-two-kb/blob/main/kb/README.md#mcp-server-lampas-kb)).
Ask it before stating what is deployed, decided or designed for Lampas 2 outside this repository: take
versions from its `status` tool, attribute discussion to the person who said it, and treat plans as
intent.
