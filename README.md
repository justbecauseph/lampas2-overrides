# lampas2-overrides

A Fabric mod for Minecraft 26.2 holding compatibility fixes between mods that do not know
about each other. Each feature is gated on the mods it bridges and is inert without them, except the
ungated hotbar slot resync after respawn, the ungated cursor item fix for drag placement, and the default-selected
built-in packs, which apply with Fabric API and change nothing unless Continuity, Elytra Contrails or More Bed Variants
registers a listed pack.

| Feature | Needs | What it does |
|---|---|---|
| [Figura in ReplayMod](#figura--replaymod) | Figura + ReplayMod | Makes Figura avatars survive into recordings, playback and video exports |
| [Figura chat heads](#figura-chat-heads) | Figura + Chatting | Draws the Figura avatar's face in Chatting's chat heads instead of the vanilla skin |
| [Figura avatars under Punchy! Moves](#figura-avatars-under-punchy-moves) | Figura + Punchy! Moves | Lays Figura avatars flat for elytra flight and swimming, as Punchy! Moves lays the vanilla model |
| [Punchy! Moves update check](#punchy-moves-update-check) | Punchy! Moves | Stops the Modrinth update request and the update toast |
| [WalksyLib update check](#walksylib-update-check) | WalksyLib | Keeps WalksyLib's Modrinth update check, update toasts and download offers off, whatever its per-user setting says |
| [BetterEnd weapon knockback](#betterend-weapon-knockback) | BetterEnd 26.201.7 | Stops BetterEnd adding the held weapon's Attack Knockback to every hit's base knockback, so Apothic Attributes' melee knockback cap holds |
| [Lootr fast item frames](#lootr--fast-item-frames) | Lootr + Fast Item Frames | Converts Lootr item-frame entities into blocks while preserving per-player loot |
| [Underground Village fixes](#underground-village-fixes) | Underground Village 2.1.1 | Repairs obsolete/absent-mod loot tables and worldgen structure/pool data defects |
| [Additional Lanterns chunk loading](#additional-lanterns-chunk-loading) | Additional Lanterns 1.2.0 | Prevents redstone neighbor checks from synchronously loading unloaded chunks |
| [Mob Filter worldgen safety and dimension context](#mob-filter-worldgen-safety-and-dimension-context) | Mob Filter | Prevents C2ME worldgen deadlock on rejected mobs and provides dimension context for worldgen rules |
| [Visual Workbench tag rebinding](#visual-workbench-tag-rebinding) | Visual Workbench + Puzzles Lib | Prevents replay loading and tag reload crashes from stale Visual Workbench tags |
| [Incendium tick optimization](#incendium-tick-optimization) | Incendium Legacy 5.5.1 | Removes a redundant 20 Hz entity-ID scan, throttles living-mob initialization, gates the per-player held-item checks, the frozen-mob walk, and the unguarded armor-stand/pillory `loot replace` commands, and stops helper markers accumulating in chunk [0, 0] |
| [Builder's Boundry tick optimization](#builders-boundry-tick-optimization) | Builder's Boundry 0.2 | Replaces 26 full entity scans per tick with one scan every 4 ticks and repairs the wall-clock function for 26.2 |
| [Dungeons and Taverns Swift Soar tick](#dungeons-and-taverns-swift-soar-tick) | Dungeons and Taverns 5.3.2 | Limits the per-tick FOV-modifier removal to players that carry it |
| [Gardener's Dream pot-break check](#gardeners-dream-pot-break-check) | Gardener's Dream (any version; audited on 2.6.1) | Runs the scheduled pot-break check once per firing instead of once per online player |
| [Gravestones death inscription and glow](#gravestones-death-inscription-and-glow) | Gravestones | Suppresses technical death grave text and renders a glowing outline only on your own graves |
| [Jade nameplates and Custom Name](#jade-nameplates-and-custom-name) | Client Jade; server TAB name sync | Suppresses vanilla in-world entity/player nameplates and shows server-synced player display names in Jade |
| [Custom Name multi-word names](#custom-name-multi-word-names) | Custom Name 0.4.4-26.2 | Permits spaces in nickname, prefix, and suffix commands for non-operators |
| [Custom Name operator gate](#custom-name-operator-gate) | Custom Name 0.4.4-26.2 | Lets only permission level 2 and above rename other players, set their own nickname or rename held items; prefix, suffix and lore stay open to every player |
| [Wilder Delights tab icon](#wilder-delights-tab-icon) | Wilder Delights 1.0.0-26.2 | Stops the creative inventory crashing when it draws the Wilder Delights tab under Wilder Wild 4.3 |
| [Virtual Resource & Datapack Patches](#virtual-resource--datapack-patches) | Formations Overworld, Grim Kingdoms, Pyrite, Easter's Delight, Wilder Wild 4.3.3, Spanish Delight 26.2-1.0.11, Paladins and Rogues 3.1.3.003+26.2, Ender Zoology (any version), RPG Series spells, Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2, Trek B0.6.2 | Transparently repairs malformed `pack.mcmeta` formats, worldgen resources, Rogues' Sharpness, Ender Zoology's Repellent, the aeternium weapon recipes and RPG Series spell data at runtime |
| [Wilder Wild stone pool](#wilder-wild-stone-pool) | Wilder Wild 4.3.3 | Keeps the mesoglea stone pool inside C2ME's safe worldgen read/write radius |
| [Spanish Delight wild crops](#spanish-delight-wild-crops) | Spanish Delight 26.2-1.0.11 | Lets the wild garlic and pepper crops generate on grass, podzol, mud and moss blocks again |
| [Rogues Sharpness](#rogues-sharpness) | Rogues 3.1.3.003+26.2 | Restores flat Sharpness in place of Rogues' +8% base attack damage per level |
| [Ender Zoology Repellent](#ender-zoology-repellent) | Ender Zoology (any version; audited on 26.2.0) | Caps Repellent to level I (`max_level: 1`), matching Rebounding |
| [RPG Series spell patches](#rpg-series-spell-patches) | RPG Series 26.2 (Rogues, Wizards, Paladins, Archers, Spell Engine, Skill Tree, Relics) | Martial spell cooldowns ignore haste; crowd-control apply limits reach Pinnacle mobs; Fire Wall and the Meteor burning ground deal 40% of their upstream damage; eleven heals add a share of c x max health: 0.15 for Heal, Holy Shock and Holy Beam, 0.25 for Circle of Healing and Lightwell Heal, 0.1 for the rest (12% for Flash Heal) |
| [Spell crowd-control immunity](#spell-crowd-control-immunity) | Spell Engine (any version); Placebo + Apotheosis for markers | Apotheosis invaders and elites, their mounts and `lampas.cc_immune` mobs ignore RPG Series crowd control |
| [Thrown-trident crits](#thrown-trident-crits) | Critical Strike (any version) | Thrown tridents roll Critical Strike crits with the thrower's stats from the moment of the throw |
| [No gliding while knocked out](#no-gliding-while-knocked-out) | Hardcore Revival (any version; audited on 26.2.0.6) | A player knocked out in the air stops gliding and cannot take off until revived |
| [Bee and spawner structure DFU validation](#bee-and-spawner-structure-dfu-validation) | Exact Trek and Stoneholm fixtures | Historical run on the removed Trinkets 4.1.0 profile; re-validation on 4.1.1 is pending |
| [Boat water-mask compatibility](#boat-water-mask-compatibility) | EMF (any version) + audited boat providers | Restores the vanilla water mask for plain hulls when the selected Fresh Animations mask is incompatible |
| [Better Lib demo villager suppression](#better-lib-demo-villager-suppression) | Better Lib | Suppresses hardcoded demo villager registration that causes RemapException registry sync disconnects |
| [Beautiful item-model reloads](#beautiful-item-model-reloads) | Beautiful Enchanted Books 6.0.0 and/or Beautiful Potions 2.0.1 | Clears stale extra-model keys so each resource reload uses the keys registered for that reload |
| [IllagerBlabber voice registry](#illagerblabber-voice-registry) | IllagerBlabber 1.1.0 | Releases per-illager voice state on unload, follows illagers across dimensions, and drops per-tick lock and log overhead |
| [Hotbar slot resync after respawn](#hotbar-slot-resync-after-respawn) | Nothing (triggered by Debugify MC-143474) | Resends the selected hotbar slot after respawn so the server does not keep slot 0 |
| [Cursor item ghost after drag placement](#cursor-item-ghost-after-drag-placement) | Nothing (server-side) | Stops the server resending the held item in the middle of a drag placement, which left it drawn on the client's cursor |
| [Voxy LODs under Iris shader packs](#voxy-lods-under-iris-shader-packs) | Voxy 0.2.19-beta + Iris 1.11.4+mc26.2 | Keeps Voxy's LOD depth reverse-Z so shader packs stop drawing LOD terrain as sky |
| [Lootr container tick delay](#lootr-container-tick-delay) | Lootr 1.24.41.124 | Skips Lootr's per-tick container data lookup on the ticks where Lootr's own schedule does nothing with it |
| [Waystone-free structures](#waystone-free-structures) | Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2, Trek B0.6.2 | Empties the Structory: Towers and Dungeons and Taverns waystone pools and repoints Trek's to a plaza without the waystone, so new structures generate without waystones |
| [Built-in resource packs selected by default](#built-in-resource-packs-selected-by-default) | Fabric API resource loader; Continuity, Elytra Contrails, More Bed Variants | Selects five of their built-in resource packs on first launch; players can still turn them off |
| [Signs Faster blank first line](#signs-faster-blank-first-line) | Signs Faster 1.0.3 | Draws the lines of a sign whose first line is blank, which Signs Faster drew as an empty sign |
| [Diagonal Blocks rotated bars post](#diagonal-blocks-rotated-bars-post) | Diagonal Blocks 26.2.0 (in Diagonal Windows 26.2.0) | Hides the rotated post that Diagonal Blocks adds to straight diagonal iron and copper bars, where it z-fights with the arms |
| [TrashSlot snap on resized screens](#trashslot-snap-on-resized-screens) | TrashSlot 26.2.0.3 | Keeps the trash slot on its chosen screen edge when the same kind of screen opens at another size, such as a taller Traveler's Backpack |
| [Magic Vibe Decorations crystal ticks](#magic-vibe-decorations-crystal-ticks) | Magic Vibe Decorations (any version) | Turns off every scheduled block tick of the mod, so its protective crystals no longer delete, damage or burn mobs |
| [Wall-Jump TXF elytra takeoff suppression](#wall-jump-txf-elytra-takeoff-suppression) | Wall-Jump TXF 26.2-1.3.8-fabric (any version; audited on 26.2-1.3.8-fabric) | Suppresses jump-to-elytra takeoff during wall clings/grace/double jumps, cancels elytra flight on wall grab with Shift without clinging, and blocks clings and double jumps while gliding |
| [Client Projectiles entity ID assignment](#client-projectiles-entity-id-assignment) | Client Projectiles 1.1.2+26.2 | Assigns unique negative client-only entity IDs to Client Projectiles' local projectiles so Minecraft 26.2 does not crash with `Tried to access entity ID before ID assignment` |
| [Puddles & Floods block-update packet guard](#puddles--floods-block-update-packet-guard) | Puddles & Floods 1.1.6 | Guards `suppressPuddleRemoval` against running on the Netty IO thread or while `Minecraft.level` is `null`, preventing login-time `NullPointerException` disconnects |
| [Amecs key name off-thread font width guard](#amecs-key-name-off-thread-font-width-guard) | Amecs Key Modifiers 1.0.2+mc26.2-pre-2 (in Amecs 1.6.5+mc26.2-pre-2) | Guards `MixinKeyMapping#getLocalizedName` against calling `Font#width` off the render thread during background search-tree indexing, preventing creative-search and recipe-search crashes |
| [Amecs legacy deprecation log suppression](#amecs-legacy-deprecation-log-suppression) | Amecs Core Legacy API 1.8.3+mc26.2-pre-2 (in Amecs 1.6.5+mc26.2-pre-2) | Cancels `AmecsLegacyDeprecationEmitter#invoke` so legacy API calls from Xaero's World Map / Minimap no longer dump synthetic `RuntimeException` stack traces at `ERROR` |
| [Raid boss bar NaN and scaled health fix](#raid-boss-bar-nan-and-scaled-health-fix) | Nothing (vanilla + Lithium/LevelledMobs) | Keeps `Raid#totalHealth` synced with post-spawn health scaling and sanitizes non-finite boss bar progress on server and client so `0.0F / 0.0F` (`NaN`) cannot lock a raid bar empty |
| [Cluttered hand-drill safety and chair lifecycle](#cluttered-hand-drill-safety-and-chair-lifecycle) | Cluttered (any version; audited on 3.0.3-26.2.x-0.1.2-fabric-unofficial) | Enforces build/interact/block-type guards on `HandDrillItem`, persists `ChairEntity` positions and cleans up orphans, and self-heals stale `OCCUPIED` chairs |
| [Umbrellas unloaded-chunk guard](#umbrellas-unloaded-chunk-guard) | Umbrellas 1.4.4 | Prevents `UmbrellaUtils` (`isUnderUmbrella`, `getShelteredHeight`, `getHeightInSmoke`) from synchronously loading unloaded or still-generating chunks |
| [Leawind's Third Person consumable eating check](#leawinds-third-person-consumable-eating-check) | Leawind's Third Person (any version; audited on 3.0.3-beta+fabric-26.2) | Treats potions, milk buckets, ominous bottles, honey bottles, and custom `DataComponents.CONSUMABLE` / `EAT` / `DRINK` items as eating so `doNotRotateWhenEating` prevents camera-hit rotation snaps while drinking |
| [Plasmo Voice default Push-to-Talk keybind](#plasmo-voice-default-push-to-talk-keybind) | Plasmo Voice (any version; audited on 2.2.2) | Remaps Plasmo Voice's default `key.plasmovoice.proximity.ptt` keycode from Left Alt (`342`) to `V` (`86`) so it does not collide with Spell Engine's `Alt+1..9` spell hotbar modifier, while preserving any user override in `config/plasmovoice/client.toml` |
| [Heavy Crossbow back-slot scale](#heavy-crossbow-back-slot-scale) | YDM's Weapon Master 4.4.4 (`weaponmaster_ydm` 4.4.3) | Scales `archers:{,netherite_,ruby_,aether_}heavy_crossbow` by `0.5` and compensates half of `crossbow_32.json`'s `thirdperson_righthand` translation in Weapon Master's back-slot render so back-slot heavy crossbows match `crossbow_16.json` size and pivot without altering in-hand third-person size |

## Heavy Crossbow back-slot scale

YDM's Weapon Master **4.4.4** (`weaponmaster_ydm`, which declares version `4.4.3` in its `fabric.mod.json`) renders back-slot crossbows in `yourdailymodder.weaponmaster.itemlayers.RenderHelper#renderCrossbowItem` using `THIRD_PERSON_RIGHT_HAND` display transforms. Because Archers' four heavy crossbows (`archers:heavy_crossbow`, `archers:netherite_heavy_crossbow`, `archers:ruby_heavy_crossbow`, `archers:aether_heavy_crossbow`) inherit `crossbow_32.json`'s `1.8x` third-person scale, they render oversized and offset on the player's back.

The client-only `HeavyCrossbowMixinPlugin` applies `WeaponMasterRenderHelperMixin` only when `weaponmaster_ydm` is installed at declared version `4.4.3` (from the `4.4.4` jar). Any other version logs a `WARN` and leaves the mod unchanged; an absent mod is silent. `WeaponMasterRenderHelperMixin` (`remap = false`, string target `yourdailymodder.weaponmaster.itemlayers.RenderHelper`) scales the pose stack by `0.5` and translates by `[+0.0625, +0.003125, -0.09375]` via `HeavyCrossbowBackSlot` for those four item IDs, matching `crossbow_16.json` on the back without altering in-hand third-person size.

`HeavyCrossbowContractTest` reads the pinned Modrinth `qi1sj2da:eqYaSG8r` jar with ASM to verify `fabric.mod.json` (`4.4.3`), `RenderHelper#renderCrossbowItem`, and `WeaponMasterRenderHelperMixin`'s target and annotations.

## Plasmo Voice default Push-to-Talk keybind

Plasmo Voice (audited on **2.2.2**, `plasmovoice`, Modrinth `1bZhdhsH` version `3ULlfeRj`) registers `key.plasmovoice.proximity.ptt` in `su.plo.voice.client.config.hotkey.ConfigHotkeys#<init>` with default keycode `342` (`GLFW_KEY_LEFT_ALT`), which collides with Spell Engine's `Alt+1..9` spell hotbar modifier.

The client-only `PlasmoVoicePttMixinPlugin` applies `ConfigHotkeysMixin` whenever `plasmovoice` is installed, with no version gate (silent when absent), and logs a `WARN` naming the installed version on any release other than the audited `2.2.2`. `ConfigHotkeysMixin` (`remap = false`, string target `su.plo.voice.client.config.hotkey.ConfigHotkeys`) uses `@ModifyConstant` on `<init>()V` for `intValue = 342` and delegates to `PlasmoVoicePttDefault.resolveDefaultKeyCode`, remapping `342` (`GLFW_KEY_LEFT_ALT`) to `86` (`GLFW_KEY_V`). `key.plasmovoice.general.mute_microphone` (`77` / `M`) and all other hotkeys are untouched, and any explicit user override loaded afterward from `config/plasmovoice/client.toml` via `ConfigHotkeys#deserialize` still wins.

`PlasmoVoicePttContractTest` reads the pinned `3ULlfeRj` jar with ASM to verify `fabric.mod.json`, the ungated plugin resolution, `PlasmoVoicePttDefault#resolveDefaultKeyCode`, that `ConfigHotkeys#<init>` pushes `342` once for `key.plasmovoice.proximity.ptt` and keeps `key.plasmovoice.general.mute_microphone` at `77`, that `ConfigHotkeys#deserialize` exists, and `ConfigHotkeysMixin`'s target and `@ModifyConstant` contract.

## Leawind's Third Person consumable eating check

Leawind's Third Person (audited on **3.0.3-beta+fabric-26.2**, `leawind_third_person`, Modrinth `S3D3QF0M` version `Fpowpwas`) gates its `doNotRotateWhenEating` option in `MinecraftSchedulingIntegration#schedulePlayerRotation` and `#beforeInteraction` on `Bridge#isEating(LocalPlayer)`, which checks only `player.isUsingItem() && player.getUseItem().get(DataComponents.FOOD) != null`. Because potions, milk buckets, ominous bottles, and custom elixirs carry `DataComponents.CONSUMABLE` without `DataComponents.FOOD`, Leawind treats drinking them as a block/world interaction and immediately snaps the player's back toward the camera hit target instead of holding their facing.

The client-only `LeawindEatingMixinPlugin` applies `BridgeEatingMixin` whenever `leawind_third_person` is installed, with no version gate (silent when absent), and logs a `WARN` naming the installed version on any release other than the audited `3.0.3-beta+fabric-26.2`. `BridgeEatingMixin` (`remap = false`, string target `io.github.leawind.thirdperson.internal.bridge.Bridge`) injects at `@At("HEAD")` of `isEating(Lnet/minecraft/client/player/LocalPlayer;)Z` and returns `LeawindConsumableCheck.isConsuming(player)`, which is true whenever `player != null && player.isUsingItem()` and the active `ItemStack` is non-empty and carries `DataComponents.FOOD`, carries `DataComponents.CONSUMABLE`, or uses `ItemUseAnimation.EAT` or `ItemUseAnimation.DRINK`.

`LeawindConsumableCheckTest` covers food, potions, milk buckets, ominous bottles, honey bottles, custom `DataComponents.CONSUMABLE` stacks, animation-only `EAT`/`DRINK` items, non-consumable usable items (bows, shields, spyglasses, crossbows, tridents, plain items), not-using states, empty stacks, and nulls. `LeawindEatingContractTest` reads the pinned `Fpowpwas` jar with ASM to verify `fabric.mod.json`, the ungated plugin resolution, `Bridge#isEating`'s food-only bytecode, `MinecraftSchedulingIntegration#schedulePlayerRotation` and `#beforeInteraction` as its only call sites, and `BridgeEatingMixin`'s target and `@Inject` contract.

## Raid boss bar NaN and scaled health fix

Vanilla `Raid#updateBossbar` (and Lithium's `RaidMixin#onTick`) sets the raid boss bar progress to `Mth.clamp(getHealthOfLivingRaiders() / totalHealth, 0.0F, 1.0F)`. Because `Mth.clamp(Float.NaN, 0.0F, 1.0F)` returns `Float.NaN`, removing the last raider with `removeFromTotalHealth = true` (or subtracting a LevelledMobs-scaled raider's higher HP from the unbuffed base `totalHealth` recorded in `Raid#addWaveMob` before `END_SERVER_TICK` scaling) can drive `totalHealth` to `0.0F` or negative, producing `0.0F / 0.0F = NaN`. Once `ServerBossEvent` sends `NaN` to a client, `LerpingBossEvent#getProgress` (`Mth.lerp(alpha, progress, targetPercent)`) propagates `NaN` permanently across every subsequent update, leaving the raid bar stuck empty (width 0) until the player leaves and re-enters the 96-block raid radius.

The ungated `raidbossbar` (common) and `raidbossbar-client` (client) mixins fix both sides:

- `RaidBossBarMixin` (priority 900, running before Lithium's priority-1000 `RaidMixin#onTick` at `Raid#tick` HEAD) clamps `totalHealth >= 0.0F` on `tick` and `removeFromRaid`, and raises `totalHealth` to `getHealthOfLivingRaiders()` whenever living raiders' health exceeds it (matching LevelledMobs/Apotheosis post-spawn health scaling).
- `ServerBossEventMixin` sanitizes `ServerBossEvent#setProgress` via `BossBarProgressSanitizer`, mapping non-finite values (`NaN`, `±Infinity`) to `0.0F` and clamping finite values to `[0.0F, 1.0F]`.
- Client `LerpingBossEventMixin` sanitizes constructor, incoming `setProgress`, and existing `progress`/`targetPercent` fields on `setProgress` and `getProgress`, recovering even if an unpatched server sends `NaN`.

`BossBarProgressSanitizerTest` covers all non-finite and boundary values, and `RaidBossBarGameTests` verifies `ServerBossEvent` `NaN` sanitization, post-spawn scaled health sync on `Raid#tick`, and final `removeFromRaid(..., true)` clamping on a real GameTest server.

## Amecs legacy deprecation log suppression

Amecs Core Legacy API **1.8.3+mc26.2-pre-2** (`amecsapi`, nested inside `amecs-bundle-1.6.5+mc26.2-pre-2.jar`) escalates `AmecsLegacyDeprecationEmitter` by wall-clock UTC date in its static initializer and, from `2026-08-01` onward, sets `REPORTING_LEVEL = ERROR_MORE` with no config or system-property opt-out. Every legacy API call — including Xaero's World Map and Minimap (`xaerolib` `1.8.11`'s `AmecsCompatibility#modifiersArePressed` and `SupportModsFabric`) — then constructs a synthetic `new RuntimeException()` and logs a full stack trace at `ERROR` (up to 10 per client launch) despite no functional failure.

The client-only `AmecsDeprecationMixinPlugin` applies `AmecsLegacyDeprecationEmitterMixin` only when `amecsapi` is installed at declared version `1.8.3+mc26.2-pre-2`. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. `AmecsLegacyDeprecationEmitterMixin` (`remap = false`, string target `de.siphalor.amecs.impl.AmecsLegacyDeprecationEmitter`) injects at `@At("HEAD")` of `invoke()V` and cancels it immediately. Because `invoke()` only increments its report counter and logs, cancelling it removes the stack-trace noise with no behaviour change.

`AmecsDeprecationContractTest` reads the nested `amecs-api-legacy-1.8.3+mc26.2-pre-2.jar` inside the pinned `amSqflWR` bundle with ASM to verify `fabric.mod.json`, `AmecsLegacyDeprecationEmitter#invoke()V` allocating `RuntimeException` and calling Log4j `Logger#error`/`warn`, and `AmecsLegacyDeprecationEmitterMixin`'s target and `@Inject` contract. Dev-client weaving (`runClient` with Fabric API `0.161.2+26.2`, Amecs `1.6.5+mc26.2-pre-2`, Xaero's Minimap `26.6.3`, and `-Dmixin.debug.export=true`) confirmed `AmecsLegacyDeprecationEmitterMixin` applies into `AmecsLegacyDeprecationEmitter`, cancels `invoke()` at `HEAD` in exported bytecode, and produces zero `Amecs API Legacy Implementation is deprecated` error lines during startup even after `AmecsLegacyDeprecationEmitter`'s static initializer sets `ERROR_MORE`. Live full-pack client runs with Xaero's World Map key input remain unverified.

## Amecs key name off-thread font width guard

Amecs Key Modifiers **1.0.2+mc26.2-pre-2** (`amecs_key_modifiers`, nested inside `amecs-bundle-1.6.5+mc26.2-pre-2.jar`) injects `MixinKeyMapping#getLocalizedName` at `@At("TAIL")` of vanilla `KeyMapping#getTranslatedKeyMessage()` and always calls `Minecraft.getInstance().font.width(fullName)` in its prefix-shortening loop (`while ((variation = variation.getSmaller()) != null && font.width(fullName) > 70)`), even when the keybind has no modifiers. When `SessionSearchTrees#updateCreativeTooltips` (or `updateRecipes`) builds search trees on `ForkJoinPool.commonPool` and any item tooltip queries a keybind name (such as Rechiseled's `ChiselItem`), any unbaked glyph causes `Font#width` → `FontSet$DelayedBake#get` → `FontTexture#add` → `GlCommandEncoder#copyBufferToTexture` to fail `RenderSystem.assertOnRenderThread()` with `IllegalStateException: Rendersystem called from wrong thread`. Once that background `CompletableFuture` fails, creative item search stays broken for the rest of the session.

The client-only `AmecsKeyNameMixinPlugin` applies `AmecsKeyMappingMixin` only when `amecs_key_modifiers` is installed at declared version `1.0.2+mc26.2-pre-2`. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. `AmecsKeyMappingMixin` (`priority = 1500`, `remap = false`) uses MixinSquared's `@TargetHandler` and MixinExtras' `@WrapOperation` on `Font#width(FormattedText)I` inside `MixinKeyMapping#getLocalizedName`, returning `0` whenever `!AmecsKeyNameGuard.canMeasureWidth(instance != null, RenderSystem.isOnRenderThread())`. Off-thread callers exit the shortening loop on the first (`WIDEST`) variation without touching `Font` or `RenderSystem`, while render-thread callers keep normal Controls-screen shrinking.

`AmecsKeyNameGuardTest` checks all four `(hasFont, onRenderThread)` combinations, and `AmecsKeyNameContractTest` reads the nested `amecs-key-modifiers-1.0.2+mc26.2-pre-2.jar` inside the pinned `amSqflWR` bundle with ASM to verify `fabric.mod.json`, `amecs_key_modifiers.mixins.json`, the unguarded upstream `TAIL` injection calling `Font#width`, and `AmecsKeyMappingMixin`'s priority, `@TargetHandler`, and `@WrapOperation` contract. Dev-client weaving (`runClient` with Fabric API `0.161.2+26.2`, Amecs `1.6.5+mc26.2-pre-2`, and `-Dmixin.debug.export=true`) confirmed `AmecsKeyMappingMixin` applies into `KeyMapping` and wraps `Font#width` inside `handler$zjo000$amecs_key_modifiers$getLocalizedName`. Live full-pack creative search and Controls-screen rendering remain unverified.

## Puddles & Floods block-update packet guard

Puddles & Floods **1.1.6** (`puddleflood`, shipped as `puddleflood-1.1.6+26.2-fabric.jar`) injects `ClientPacketListenerMixin#suppressPuddleRemoval` at `@At("HEAD")` of vanilla `ClientPacketListener#handleBlockUpdate(ClientboundBlockUpdatePacket)` — before `PacketUtils.ensureRunningOnSameThread(...)` hands execution from the Netty IO thread to the client render thread — and immediately reads `Minecraft.getInstance().level.getBlockState(packet.getPos())` without a thread or null check. During server login, if an air-block `ClientboundBlockUpdatePacket` arrives on `Netty NIO IO #0` before the render thread finishes `handleLogin` and assigns `Minecraft.level`, `suppressPuddleRemoval` throws `NullPointerException` and Netty drops the connection; during normal play, air-block updates also read `ClientLevel` off-thread.

The client-only `PuddleFloodMixinPlugin` applies `PuddleFloodPacketListenerMixin` only when Puddles & Floods is installed at declared version `1.1.6`. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. `PuddleFloodPacketListenerMixin` (`priority = 1500`, `remap = false`) uses MixinSquared's `@TargetHandler` to inject at `@At("HEAD")` of `suppressPuddleRemoval` and cancels only that merged handler's `CallbackInfo` whenever `PuddleFloodBlockUpdateGuard.shouldRun(...)` is false (client missing, not on the client main thread, or `Minecraft.level == null`). Because `handleBlockUpdate`'s own `CallbackInfo` is left uncancelled, Netty still reaches `PacketUtils.ensureRunningOnSameThread(...)` and queues the packet onto the render thread, where `suppressPuddleRemoval` runs normally once `level` is loaded.

`PuddleFloodBlockUpdateGuardTest` checks all eight `(hasMinecraft, onMainThread, hasLevel)` combinations, and `PuddleFloodContractTest` reads the pinned `3Lk0In7q` jar with ASM to verify `fabric.mod.json`, `puddleflood.mixins.json`, the unguarded upstream `HEAD` injection reading `Minecraft.level`, and `PuddleFloodPacketListenerMixin`'s priority and `@TargetHandler` contract. Dev-client weaving (`runClient` with Fabric API `0.161.2+26.2`, Puddles & Floods `1.1.6`, and `-Dmixin.debug.export=true`) confirmed `PuddleFloodPacketListenerMixin` applies into `ClientPacketListener` and returns early from `suppressPuddleRemoval` when guarded without cancelling `handleBlockUpdate`. Live multiplayer login-race stress and in-game puddle retention on a multiplayer server have not been checked.

## Client Projectiles entity ID assignment

In Minecraft 26.2, `Entity.<init>` reads `level.getNextEntityId()`, which returns `0` on `ClientLevel`, and `Entity#getId()` throws `IllegalStateException("Tried to access entity ID before ID assignment")` while `id == 0`. Client Projectiles **1.1.2+26.2** (`clientprojectiles`) constructs client-side projectiles (bows, crossbows, ender pearls, experience bottles, splash/lingering potions, and wind charges) directly on `ClientLevel` and wraps each in `ProjectileFactory$ProjectileBuilder` without calling `Entity#setId(int)`. Shooting or throwing any of those items immediately crashes inside `EventBuffer#addEntity` (which calls `entity.getId()` before `ClientLevel#addEntity`).

The client-only `ClientProjectilesMixinPlugin` applies `ProjectileBuilderIdMixin` only when Client Projectiles is installed at exactly `1.1.2+26.2`. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. `ProjectileBuilderIdMixin` injects at `@At("TAIL")` of `ProjectileFactory$ProjectileBuilder.<init>` (by string target, so no Client Projectiles class is compiled in or bundled) and assigns a unique negative entity ID via `ClientProjectilesIdAllocator`, stepping downward from `-1_000_000` to `Integer.MIN_VALUE + 1` (wrapping back to `-1_000_000`) and skipping any ID already present in `ClientLevel#getEntity(int)`. Staying strictly at or below `-1_000_000` avoids `0` (unassigned), `-1` (used as a sentinel by vanilla's `BaseSpawner` and Client Projectiles' `EventBuffer$ArrowToSpawn`), and all positive IDs allocated by `ServerLevel.ENTITY_COUNTER`, so local projectiles cannot collide with or evict real server entities in `ClientLevel`.

Server-replayed arrows and synced shadow entities (`ClientProjectiles#addServerArrowToWorld` and `ServerProjectileSync#track`) already receive their server entity IDs via `Entity#recreateFromPacket` and are left untouched.

`ClientProjectilesIdAllocatorTest` verifies monotonic negative allocation, occupied-ID skipping, wrap-around, and sentinel exclusion. `ClientProjectilesContractTest` reads the pinned `1.1.2+26.2` jar with ASM and verifies the jar's mod ID and version, the single `ProjectileBuilder` constructor and its `spawn` call sites, that all three `ProjectileFactory#createProjectile` overloads and all six item mixins route through `ProjectileBuilder`, that no class in the jar calls `setId(I)V` already, that the only other `ClientLevel#addEntity` call sites use `Entity#recreateFromPacket`, and the mixin's target and handler annotations. Live in-game shooting and throwing in a client have not been checked.

## Wall-Jump TXF elytra takeoff suppression

Vanilla `LocalPlayer#aiStep` triggers `tryToStartFallFlying()` and sends `START_FALL_FLYING` on any fresh mid-air jump press when `!onClimbable()`. Wall-Jump TXF (`walljump`) runs `WallJumpLogic.doWallJump` and `DoubleJumpLogic.doDoubleJump` at `@At("TAIL")` of `LocalPlayer#aiStep` after vanilla has already started fall-flying, never resets on `isFallFlying()` (unlike creative `abilities.flying`), and does not affect `onClimbable()` or `tryToStartFallFlying()`.

The `walljumpelytra` feature bridges client and server behavior:

- **Jump-to-elytra suppression (`LocalPlayerElytraMixin`):** tracks `WallJumpLogic.wallJumpCount` at `@At("HEAD")` of `LocalPlayer#aiStep` and wraps `LocalPlayer#tryToStartFallFlying()` with `@WrapOperation`, returning `false` when:
  - **Active cling or slide:** `WallJumpLogic.ticksWallClinged > 0`.
  - **Starting a cling on the current tick:** `KEY_WALL_JUMP` is down (`ticksKeyDown < 3`), `canWallJump(player)` is true, `!stopSlid`, not latched from a post-elytra-cancel grab, clear of the ground (`-0.8` AABB check) with `deltaY <= 0.2`, food level `>= 1`, not on ground/climbable/flying/hands-busy/fluid, and a read-only 4-direction wall probe finds an adjacent block allowed by `ModConfig.blockList` / `blockListMode`.
  - **Post-wall-jump grace window:** for `8` ticks (`WallJumpElytraPolicy.WALL_JUMP_GRACE_TICKS`) after `WallJumpLogic.wallJumpCount` increases, reset early if the player touches the ground, enters water, flies creatively, starts fall-flying, or switches player instances.
  - **Available Double Jump:** Wall-Jump TXF double jump is enabled (`(enableEnchantments && enableDoubleJump) || useDoubleJump`), `DoubleJumpLogic.jumpCount > 0`, `!DoubleJumpLogic.jumpKey`, and the player satisfies `DoubleJumpLogic`'s jump conditions (`!onGround`, `!passenger`, `!mayfly`, not in upper liquid, `foodLevel > 0`, and `onFallDoubleJump || deltaY >= -0.8`).
- **Cancel elytra on wall grab + block wall-clinging while gliding (`WallJumpLogicMixin` + `WallJumpElytraNetworking`):** wraps `LocalPlayer#isHandsBusy()` inside `WallJumpLogic#doWallJump` to return `true` whenever `player.isFallFlying()` (entering Wall-Jump TXF's own reset branch so gliding never pins the player sideways in the elytra pose). If `KEY_WALL_JUMP` is held against an adjacent allowed wall while gliding and the server supports `lampas2-overrides:wall_jump_stop_fall_flying` (`StopFallFlyingC2SPayload`), the client calls `player.stopFallFlying()`, sends `StopFallFlyingC2SPayload` to cancel fall-flying server-side (without resetting `fallDistance`), and latches wall-clinging off until `KEY_WALL_JUMP` is released or the player lands. On servers without the packet, local `stopFallFlying()` is skipped so client and server do not desync.
- **Block double jumps while gliding (`DoubleJumpLogicMixin`):** wraps `LocalPlayer#isPassenger()` inside `DoubleJumpLogic#doDoubleJump` to return `true` when `player.isFallFlying()`, keeping double jumps disabled during elytra flight.

`WallJumpElytraMixinPlugin` applies the client mixins whenever `walljump` is installed (silent when absent) and logs a `WARN` on versions other than `26.2-1.3.8-fabric`. `WallJumpElytraNetworking` registers `StopFallFlyingC2SPayload` in `main` only when `walljump` is loaded. `WallJumpElytraBridge` binds Wall-Jump TXF fields and `canWallJump` lazily by reflection; if any member is missing or fails, it logs an `ERROR` once and disables suppression rather than half-working. Easy Elytra Takeoff's firework-right-click takeoff is server-side and is left unchanged. `WallJumpElytraPolicyTest`, `WallJumpElytraContractTest` (ASM against the pinned `26.2-1.3.8-fabric` jar), and `WallJumpElytraGameTests` (server-side with the real Wall-Jump TXF jar) verify the state machine, mixin targets, reflected members, and server packet handler; in-game wall-jumping and gliding in a live client have not been checked.

## Built-in resource packs selected by default

Continuity, Elytra Contrails and More Bed Variants ship optional built-in resource packs that they register as
`PackActivationType.NORMAL`, so a new install lists them under Available. The client-only `defaultpacks` mixin raises
these five to `DEFAULT_ENABLED`:

| Pack ID | Pack screen name | Mod |
|---|---|---|
| `continuity:default` | Default Connected Textures | Continuity 3.0.1+26.2 |
| `continuity:glass_pane_culling_fix` | Glass Pane Culling Fix | Continuity 3.0.1+26.2 |
| `elytratrails:allaytrails` | Allay Trails | Elytra Contrails 1.6.91-26.2 |
| `elytratrails:arrowtrails` | Arrow Trails | Elytra Contrails 1.6.91-26.2 |
| `quad-lolmbdv:more-pillowed-connected-bed-variants` | More Pillowed (C) Bed Variants | More Bed Variants 2.2.0+26.2 |

Fabric API's `DefaultResourcePackStorage` selects a default-enabled pack the first time it sees the pack ID and records
the ID in `data/fabric_default_resource_packs.json`. After that, `options.txt` decides, so a player who turns a pack off
keeps it off. Existing installs have never tracked these IDs, so the first launch with this version selects them too.
Fabric API drops an ID from the tracker file on any launch where that pack is not default-enabled: the owning mod or
this mod removed or disabled, or a later release dropping the ID. The next launch with both mods then selects the pack
again, even if the player had turned it off.

Fabric API appends the packs to the end of the selected list, which is the top of the Selected column on that launch.
The Lampas Launcher keeps them as player packs and re-appends its required packs after them on every sync, so from the
next launch the launcher's required packs outrank them. On 25 Nov 2026 none of the files the five packs override was
also in a required pack.

`ResourceLoaderImplMixin` is a `@ModifyArg` on the `activationType` argument of the first `ModNioPackResources.create`
call in Fabric API's five-argument `ResourceLoaderImpl.registerBuiltinPack`, where every v1 `ResourceLoader` and
deprecated v0 `ResourceManagerHelper` registration ends. That call creates the client resource pack; the second call,
for a data pack under the same ID, keeps the mod's own activation type. Only `NORMAL` registrations of the listed IDs
change; each logs `Raised built-in resource pack <id> to DEFAULT_ENABLED` on every launch, whether or not Fabric API
then selects it. `DefaultPacksMixinPlugin` applies the mixin when `fabric-resource-loader-v1` is loaded. The list is
fixed in `DefaultEnabledPacks`, so changing it needs a new release.

`DefaultPacksContractTest` reads Fabric API 0.161.2+26.2 and the three mod jars pinned in `gradle.properties` (the
builds the pack ships) with ASM. It checks the mixin's target, `@At` ordinal and argument index; that the first `create`
call is `CLIENT_RESOURCES` and receives the registered activation type; that every v1 and v0 overload delegates to the
target; that Fabric API's `OptionsMixin` runs `DefaultResourcePackStorage.process`, which selects by
`isEnabledByDefault`; and that each mod registers each listed ID with `NORMAL` passed directly to the registration call
and ships `resourcepacks/<path>/pack.mcmeta` with no `overlays` and no `data/`. A pack with overlays opens as a
`CompositePackResources`, which Fabric API never default-selects. The test covers only the pinned versions: the pipeline
updates Fabric API and the three mods on its own, and a renamed pack or a pack that gains overlays is then skipped
without an error until the ID or pin here is updated. A changed `registerBuiltinPack` signature stops the client at
startup (`defaultRequire: 1`).

A dev client with only Fabric API 0.161.0+26.2, Continuity 3.0.1+26.2, Elytra Contrails 1.6.9-26.2 and More Bed
Variants 2.2.0+26.2 in `run/mods/`, an empty `resourcePacks` list and an empty tracker file applied
`ResourceLoaderImplMixin`, logged the five raised packs, listed all five IDs in `Reloading ResourceManager`, and wrote
them to `data/fabric_default_resource_packs.json`. Not checked: the full pack, and a second launch after a player turns
a pack off (that path is Fabric API's own tracking).

## Signs Faster blank first line

Signs Faster **1.0.3** (`signfasterlegacy`, closed source) replaces vanilla sign text rendering. Its `SignTextureManager.getOrCreateRegion` returned null whenever the first line of a sign was empty, and a null region makes the caller draw nothing. The mod had already cancelled vanilla's `AbstractSignRenderer.submitSignText`, so a sign with a blank first line and text on lines 2 to 4 showed no text. The texture generator already skips empty lines one at a time, so that first-line check was the only defect.

The client-only `SignsFasterMixinPlugin` applies `SignTextureManagerMixin` only when Signs Faster is installed at exactly 1.0.3. The mixin wraps the one `String.isEmpty` call in `getOrCreateRegion` by string target, so no Signs Faster type is referenced. It returns null only when every line of `SignText#getMessages(false)` is empty. Any other Signs Faster version logs a `WARN` naming the installed version and leaves the mod unchanged.

`SignsFasterBlankCheckTest` covers the all-empty and text-on-one-line cases. `SignsFasterContractTest` reads the 1.0.3 jar with ASM and checks that `getOrCreateRegion` reads line 0, calls `isEmpty` once right after `Component#getString` and returns null on an empty line, that `generate` skips an empty line with a `continue` to the loop increment, the jar's mod ID and version, and the mixin's target and handler descriptor. A dev client with Signs Faster 1.0.3 showed the mixin applying; a sign in a world has not been checked.

## Diagonal Blocks rotated bars post

Diagonal Blocks **26.2.0** (`diagonalblocks`, nested in Diagonal Windows 26.2.0) appends one rotated copy of each multipart selector whose condition names a direction but has no `true` term. The copy matches exactly one straight diagonal run, chosen by the first direction key in the blockstate JSON: north-east/south-west for vanilla bars, north-west/south-east for blockstates that list `north` first, such as Pyrite's bars. Iron bars, copper bars and other bar-style blocks select on all four cardinal keys being `false` (`{"east":"false","north":"false","south":"false","west":"false"}`, model `template_bars_post`, two crossed elements). On either diagonal one element of the rotated post lies in the same plane as the two rotated arms, so the post and the arms z-fight on that straight run. Vanilla draws no post on straight bars.

The client-only `DiagonalBarsMixinPlugin` applies `MultiPartAppenderMixin` only when Diagonal Blocks is installed at exactly 26.2.0. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. The mixin wraps the Condition argument of the second `appendNewSelector` call (ordinal 1) with `@ModifyArg`. When the source selector's condition is a `KeyValueCondition` naming all four cardinal keys, that argument becomes a condition that never matches. `DiagonalBarsPost` holds the check and references no Diagonal Blocks type, so nothing from Diagonal Blocks is compiled in or bundled.

Limitations: glass panes keep their rotated copy, since their `noside` selectors name one direction. The check also matches fences with an all-four-`false` post selector, such as Macaw's Fences' wired fences and cheval de frise; they still draw their post on diagonal runs from their `true` selectors and lose only the extra copy. A bar-style model whose arms stop short of the block centre loses its centre piece on the one diagonal run that had the copy, as it already does on the other diagonal upstream. A dev client run showed the mixin applying; rendering has not been checked in game.

`DiagonalBarsPostTest` covers the four-key, single-key, missing, combined and never-matching cases. `DiagonalBarsContractTest` reads the nested Diagonal Blocks jar with ASM and checks the three `appendNewSelector` calls, the `getAndCondition` call between calls 0 and 1, the mixin's target, `@ModifyArg` index, `@At` ordinal and `@Local` selector, and the mod ID and version.

## TrashSlot snap on resized screens

TrashSlot **26.2.0.3** (`trashslot`) saves the trash slot's position once per menu type, as an offset from the screen's top-left corner, together with the snap the player chose (for example `bottom_right`). It re-reads the snap only while the player drags the slot. Traveler's Backpack registers one layout for every backpack, but its backpack screen is `114 + 18 x rows` pixels tall and 44 pixels wider with tanks shown. The offset saved on one backpack therefore puts the slot inside the player inventory of a taller backpack, where it covers the top-right inventory slots.

The client-only `TrashSlotSnapMixinPlugin` applies `TrashSlotComponentMixin` only when TrashSlot is installed at exactly 26.2.0.3. Any other version logs a `WARN` naming the installed version and leaves the mod unchanged; an absent mod is silent. The mixin wraps the two private getters through which TrashSlot reads the saved position, `getAbsoluteSlotX` and `getAbsoluteSlotY`. When the saved settings name a snap that the screen's layout still offers, each getter returns that snap's coordinate for the screen as it is now. A range snap (such as `bottom`, along an edge) keeps the saved coordinate, clamped into the range. A slot placed freely with Shift held has no snap and stays where it was saved. The saved file is not rewritten; the next drag saves the position as before. The fix applies to every TrashSlot screen, not only backpacks; on a screen whose size never changes, the snap resolves to the saved position.

Limitations: a snap the layout no longer offers keeps the saved position. Traveler's Backpack's `extended_left*` snaps exist only on a backpack screen with tanks or the wider layout, so a slot snapped there keeps its old offset on a backpack without them. In-game drawing has not been checked.

`TrashSlotSnapTest` runs TrashSlot's own snap providers against a test layout and context modelled on Traveler's Backpack's `extended_bottom` rect: a taller and a wider screen, a range inside and outside its bounds, a freely placed slot, an unknown snap, a snap that fixes one axis, and a missing rect. `TrashSlotSnapContractTest` reads the TrashSlot jar with ASM and checks the two private getters, that no other `TrashSlotComponent` member reads `ContainerSettings#getSlotX`/`getSlotY`, the three shadowed final fields, the mixin's target and handlers, the mixin registration, and the jar's version.

## Magic Vibe Decorations crystal ticks

Magic Vibe Decorations runs all of its periodic behaviour from scheduled block ticks: placing a block schedules a tick 10 ticks out and every tick schedules the next. In 3.0.1 the Ender Amethyst, Nether Fire and Overworld Secrets crystals (and their druze, columns and crystallised forms) use that tick to `discard()` every Enderman and Phantom within 10 blocks, deal 50 generic damage to every Creeper within 10 blocks, and set Zombies and Skeletons within 7.5 blocks on fire for 100 ticks. A discarded mob drops nothing, so a crystal next to a Gateway fails it with `ENTITY_DISCARDED` and deletes Apotheosis Enderman and Phantom invaders. The other ticking blocks (cocoa, crystal ball, magic pots) only send particles and a bubble sound.

The common `BlockStateTickMixin` injects at `HEAD` of `BlockBehaviour.BlockStateBase#tick` and cancels it for any block whose registry namespace is `magic_vibe_decorations`. The tick does not reschedule, so each placed block ticks once and does nothing. Vanilla `BlockBehaviour#tick` is empty and every 3.0.1 and 4.0.0 block extends `Block` directly, so no vanilla tick logic is skipped. Fluid ticks of waterlogged blocks run through `FluidState#tick` and are unaffected. Other mods' hooks inside `BlockStateBase#tick` are skipped for these blocks too: FrozenLib fires `BlockTickEvents` there, and its only registrant in the pack, Wilder Wild, registers vanilla blocks only. Lost: all server-sent particles of the mod's ticking blocks and the magic pot's bubble sound. A cancelled tick is not requeued, so if this fix is removed, existing crystals stay inert until each is broken and placed again.

`MagicVibeTicksMixinPlugin` applies the mixin whenever `magic_vibe_decorations` is installed, with no version gate, and logs a `WARN` for any version other than 3.0.1, the only one inspected. 4.0.0 (Minecraft 26.3 only) renamed every class but keeps the namespace and the scheduled-tick design. A later release could add a block that inherits a vanilla tick or uses its tick for something functional, so on an update bump `magic_vibe_decorations_version` and rerun the contract test and GameTest.

`MagicVibeTicksContractTest` reads the 3.0.1 jar and checks that the entity calls (`getEntitiesOfClass`, `discard`, `hurt`, `setRemainingFireTicks` and similar, as direct calls or method references) occur only in the 12 blocks' `tick` methods, that no class has a random tick, block entity or tick event, that every block extends `Block` directly, and that vanilla `BlockBehaviour#tick` is a bare `RETURN`. `MagicVibeTicksGameTests` places the three crystals next to an Enderman, a Creeper and a Husk on a GameTest server with the real 3.0.1 jar and checks after 30 ticks that every mob is alive at full health and not burning and that no tick is scheduled. With the mixin config removed, the same GameTest fails because the Enderman is removed.

## Lootr container tick delay

Lootr **1.24.41.124** runs `ILootrAPI#handleInstanceTick` every server tick for every loaded Lootr container (chests, barrels, shulker boxes, decorated pots, brushable blocks, chest minecarts, Lootr item frames and the frames `lootrfastframes` converts). The method first calls `LootrAPI.getData(instance)` — a `SavedDataStorage` lookup, a `Section.getStore` map lookup and a `BaseLootrData` copy-and-compare in `LootrInventoryStore#update` — and only then checks Lootr's own schedule, `getCurrentTicks() % (tick_delay + getRandomOffset()) == 0`. On every other tick it returns without using the data. On production (8 Nov 2026 spark profile, one player) that lookup sampled 0.44 ms per tick, the largest single modded cost on the server thread.

`LootrAPITickGateMixin`, applied by the common `LootrTickGateMixinPlugin`, injects at `HEAD` of the static `LootrAPI#handleInstanceTick(ILootrContainerInstance)` and cancels the call when the container is on a server level and the same modulo is non-zero, so the lookup runs only on the ticks where Lootr acts: one in `tick_delay + offset` (20–39 with the default `tick_delay` of 20). Decay and refresh timing are unchanged. The lookup's own side effects move to the container's next scheduled tick: loading or creating its `Section` and store, and `LootrInventoryStore#update` re-comparing the full container record (position, name, dimension, size, reference inventory, loot table and seed) and marking the section changed when it differs. Opening a container still fetches its data immediately through `getInventory`. A zero period is left to Lootr, which throws as before.

The gate requires `lootr` `1.24.41.124` (exact version and full JAR SHA-256); another Lootr release logs a `WARN` and leaves the method untouched. `LootrTickGateVendorContractTest` reads the deployed Fabric jar (checked by SHA-256) and verifies that `LootrAPI#handleInstanceTick` only delegates to `ILootrAPI#handleInstanceTick`, that no class from Lootr's Fabric `LootrAPIImpl` up through `DefaultLootrAPIImpl` overrides it, that only the null and client-side checks, `getData` and the three schedule reads run before the modulo, that the modulo is `getCurrentTicks() % (getTickDelay() + getRandomOffset())`, and that a non-zero result jumps straight to `RETURN`. The production per-tick saving has not been measured yet.

## Voxy LODs under Iris shader packs

With Voxy **0.2.19-beta** and Iris **1.11.4+mc26.2** (the Sodium 0.9.2 pair), every shader pack draws Voxy's LOD
terrain as sky ([MCRcortex/voxy#700](https://github.com/MCRcortex/voxy/issues/700)). Iris up to 1.11.2 switched the
game to forward-Z depth while a pack was on, and Voxy 0.2.19-beta forces forward-Z whenever a pack is on to match.
Iris 1.11.4 keeps the depth buffer reverse-Z and rewrites pack shaders with its `DepthTransformer`, whose depth
samplers include `vxDepthTexOpaque` and `vxDepthTexTrans`. Packs therefore read Voxy's forward-Z depth inverted.

The client-only fix backports the reverse-Z handling from Voxy's upstream `263` branch, which is not released for
26.2:

- `RenderProperties.useReverseZ` follows vanilla's depth direction with or without a pack.
- The pack's `voxy_opaque`/`voxy_translucent` patch sources go through Iris's own fragment
  `DepthTransformer.transform`, so depth-sampler reads, `gl_FragCoord.z` and `gl_FragDepth` writes are forward-Z for
  the pack's code, as in every other pack program.
- `vxProj`, `vxViewProj` and their inverse and previous-frame uniforms are converted to forward-Z with Iris's
  `iris_undoRevZ` row operation.
- `vxNearPlane` and `vxFarPlane` are added for packs written against the `263` branch. They report Voxy
  0.2.19-beta's planes (near 8, 16 or 0.1 blocks; far 48,000 blocks). The `VOXY` shader define stays at 2, so a
  pack that only uses them when `VOXY >= 3` ignores them.

The `263` branch's `NDC_FAR` shader change is not backported: it only differs from `FAR` without zero-to-one depth,
and 26.2 enables zero-to-one depth on every GPU with `GL_ARB_clip_control`.

The gate requires both artifacts by mod ID, exact version and full JAR SHA-256. Another Voxy or Iris release logs a
WARN and leaves Voxy unpatched: Iris 1.11.2 and earlier still switch to forward-Z themselves, and a later Voxy is
expected to carry the upstream fix. A shader patch the transform cannot parse logs an error and Iris fails to create
the pack pipeline.

Unit tests run Iris 1.11.4's real `DepthTransformer` over a Voxy-style patch and check the matrix conversion against
JOML's forward-Z projection. A dev client with Sodium 0.9.2, Iris 1.11.4, Voxy 0.2.19-beta and Complementary
Reimagined r5.8.1 (the pack ships r5.9.3) applied all four mixins, built `IrisVoxyRenderPipeline` from the transformed patches, and compiled
the patched LOD shader without falling back. Whether LOD terrain renders correctly under a pack has not been seen in
game.

## Beautiful item-model reloads

Beautiful Enchanted Books **6.0.0** and Beautiful Potions **2.0.1** keep their Fabric extra-model
keys in a static `REGISTERED_MODELS` map. Each resource reload creates new keys, while
`putIfAbsent` leaves the map pointing at keys from the earlier reload. Model resolution then asks
for a key that the current `ModelManager` does not know and receives `null`.

The client-only mixins clear that map at the start of each mod's exact
`initialize(Set, ModelLoadingPlugin.Context)` overload. Each mixin has an independent gate requiring
the matching mod ID, exact metadata version, and full installed-JAR SHA-256. Missing, unreadable,
multi-path, or changed artifacts leave only that target's mixin disabled.

Exact-artifact isolated client probes reproduce and repair the reload failure. Without the override,
the initial load resolved all 695 book and 828 potion keys, then a resource reload resolved none of
them. With the override, two successive reloads resolved all 695 and 828 keys. A resource-pack check
removed the selected Sharpness and Swiftness extra models as expected, and removing that pack restored
all keys. Blocking all matching models cleared both maps to zero, then restoration repopulated them.
Controlled item-resolver checks preserved the custom book/potion particle sprites after reload and
restoration. Both mixins appeared in the client log and both clients exited normally.

The resolver uses synthetic stacks without world registry synchronization. Full-pack behavior and visible
inventory rendering remain unverified. See [reload compatibility evidence](docs/beautiful-items-reload.md),
the [probe runner](tools/beautiful-items-probe/run.py), and [recorded probe data](docs/evidence/beautiful-items-reload.json).

## IllagerBlabber voice registry

IllagerBlabber **1.1.0** keeps every illager's voice state in static `ConcurrentHashMap`s on
`IllagerVoiceRegistry`, keyed by entity UUID, and never removes it. Each `IllagerVoiceManager` holds
its `AbstractIllager`, so every pillager, vindicator and evoker that ever ticked stays reachable until
the server stops. After a dimension change the new copy (same UUID) keeps using the manager that
holds the removed old copy, so its lines are voiced at the old position. Every tick, each illager
also interns its UUID string, locks on it and writes a tick marker whose "already processed" guard can
never fire, and new managers log at INFO.

On the server, Lampas2 Overrides takes over `IllagerVoiceRegistry.updateIllager` at HEAD. It reuses a
manager only when that manager holds this exact entity instance. Otherwise it clears the UUID's
per-entity state and creates a manager for the current instance, then runs the same manager update
and state update as upstream, without the intern, lock or tick marker. On entity unload the UUID's
state is cleared only if the unloading instance still owns it, so a newer same-UUID copy keeps its
state. All registry maps are cleared when a server stops. The per-illager INFO logs are demoted to
DEBUG.

The fix is common-side and runs on dedicated and integrated servers. It applies only when the
installed mod is exactly `illagerblabber` `1.1.0` with the audited JAR SHA-256; otherwise it logs a
warning naming the installed version and stays disabled. It changes only in-memory state, so it is
safe to add or remove on an existing world. IllagerBlabber is optional and is never bundled.

A disposable dedicated-server probe with 200 pillagers showed 200 managers and 200 dead pillagers
still reachable after the kill without the fix, and 0 of each with it. After a real Nether portal
crossing, the old copy stayed reachable without the fix and was released with it. Vanilla briefly
keeps entities removed during a tick in `EntityTickList`'s last snapshot; the probe forces one
mid-tick removal before counting so that vanilla retention is not mistaken for the leak. Audible
playback position on a client and long-uptime heap behaviour on the live server remain unverified.
See the [probe runner](tools/illagerblabber-probe/run.py) and [recorded probe data](docs/evidence/illagerblabber-registry.json).

## Mob Filter worldgen safety and dimension context

The inspected Mob Filter `0.28.1+26.2` artifact has two major defects during world generation:

1. **Unsafe `Entity.remove` worldgen discard (deadlock)**:
   When rejecting disallowed mobs from `WorldGenRegion#addFreshEntity`, Mob Filter calls
   `Entity.remove(DISCARDED)` before returning `false`. During threaded C2ME worldgen, that
   removal can enter `LivingEntity` dismount collision resolution, ask Lithium for a chunk, and
   synchronously join the server thread while the same chunk is still waiting for its C2ME
   `FEATURES` stage:

   ```text
   Mob Filter rejection
     -> Entity.remove
     -> dismount collision search
     -> Lithium getChunk
     -> server thread
     -> same C2ME generation future
     -> deadlock
   ```

   Lampas2 Overrides suppresses only that `Entity.remove(...)` call inside Mob Filter's
   `WorldGenRegion_addFreshEntity` callback. Mob Filter still performs its complete rule evaluation
   and its existing `CallbackInfoReturnable#setReturnValue(false)`, so rejected worldgen mobs remain
   absent. The `ServerLevel_addFreshEntity` callback is deliberately untouched; normal server-thread
   rejections retain their ordinary removal behavior.

2. **Missing worldgen dimension context**:
   Mob Filter's `WorldgenThreadSpawnAttempt` cannot resolve the dimension on its own, returning
   `null` from `getDimensionId()`. Its `DimensionCheck` treats `null` as matching every dimension rule.
   Consequently, dimension-specific rules (such as disabling mob spawning in a custom dimension like
   `lampas:aria`) match all worldgen spawns across every dimension, silently wiping out Overworld
   village villagers, iron golems, and cats during structure placement.

   Lampas2 Overrides wraps `WorldGenRegion_addFreshEntity` to capture the region level's dimension
   (`worldGenRegion.getLevel().dimension().identifier()`) in a thread-local context
   (`WorldgenDimensionContext`), and injects into `WorldgenThreadSpawnAttempt#getDimensionId` to return
   that scoped dimension. This allows dimension-restricted rules to evaluate against the actual dimension
   being generated without leaking across threads or tasks.

These common-side mixins activate whenever Mob Filter is present, without checking its version. Their
compile-time and bytecode contract is pinned to Modrinth version `EDuF1CWZ` (`0.28.1+26.2`). Other
Mob Filter versions also activate, but have not been inspected or tested against this contract. C2ME,
Lithium, and Chunky are not activation requirements: Chunky exposed the issue through aggressive
generation, but the unsafe side effects belong to Mob Filter's worldgen logic. Both mixins keep a hard
`require = 1` contract, so startup fails if an installed version changes a call site.

A disposable dedicated-server probe with `0.28.1+26.2` verified that Overworld structure mobs are
admitted, Aria worldgen mobs are vetoed, and rejecting a zombie nautilus carrying a drowned avoids
removal on both the main thread and a worker thread. It also verified dimension-context restoration,
ordinary server-level discard, and startup without Mob Filter. The prior JAR reproduced the incorrect
Overworld rejection in the same fixture. Full-pack C2ME pregeneration and production recovery remain
unverified until the new JAR is deployed and the affected generation path is exercised.

## Jade nameplates and Custom Name

This integration comprises two independent client features:

### 1. Jade nameplates (gated on `jade`)
When Jade is installed, entity and player identification is handled through Jade's HUD tooltip rather
than floating vanilla world nameplates:
- **Suppresses vanilla in-world nameplate rendering**: Wraps and suppresses `SubmitNodeCollector#submitNameTag`
  calls inside `EntityRenderer#submitNameDisplay`. This hides floating player usernames, custom-named mobs,
  named pets, armor-stand nameplates, below-name scoreboard objective text, and Figura entity nameplates, while
  allowing surrounding method lifecycles (such as Figura's `NameplateRenderContext.begin/end`) to execute cleanly.
- **Preserves render-state extraction and data queries**: Render-state properties (`state.nameTag`,
  `state.scoreText`, `state.nameTagAttachment`) and entity data methods (`getName()`, `getCustomName()`,
  `getDisplayName()`, `hasCustomName()`) remain fully populated, allowing Jade and other mods to inspect
  them normally.
- **Genuine `TextDisplay` entities remain visible**: Content rendered via `DisplayRenderer.TextDisplayRenderer`
  does not rely on entity nameplates and continues to render uninterrupted.
- **Fail-safe**: When Jade is not installed, the mixin is disabled and vanilla nameplates render normally.

### 2. Jade ↔ Custom Name bridge (gated on client `jade`)
Jade resolves player titles using the server-synced TAB display name. Custom Name runs on the
server; the client bridge needs only Jade and the standard player-info packet:
- **Data flow**:
  ```text
  Custom Name (server)
      ↓ (ClientboundPlayerInfoUpdatePacket.UPDATE_DISPLAY_NAME)
  PlayerInfo.tabListDisplayName (client)
      ↓
  JadeCustomNameResolver (Lampas2 Overrides)
      ↓
  Jade ObjectNameProvider#getEntityName (entity titles)
  Jade AnimalOwnerProvider$Client#appendTooltip (the "Owner:" line on tamed animals)
  ```
- **Owner line**: Jade looks a tamed animal's owner up on the client first and asks the server only when that
  fails, so the line showed the bare account name whenever the client already knew it. The bridge replaces a
  bare owner name with that player's synced tab-list name. An offline owner has no tab-list entry and keeps the
  plain name.
- **Transparent fallback**: If a player has no custom display name or `PlayerInfo` is missing, the resolver
  falls back immediately to vanilla `Entity#getDisplayName()`. Unnamed and custom-named mobs, villagers,
  and item entities follow Jade's standard logic.
- **Custom Name configuration**: Custom Name's optional floating above-head labels use fake clientbound
  `TextDisplay` passengers rather than vanilla nameplates. Keep `display_above_player.enabled = false`
  (the default) in `eclipsescustomname.json` so Jade handles all entity identity presentation.

## Custom Name multi-word names

In Custom Name 0.4.4-26.2, `CustomNameUtil#playerNameArgumentToComponent` passes `operatorsBypassRestrictions`
directly as the `spaceAllowed` parameter to `nameArgumentToComponent`. When a player without operator permissions
executes `/name nickname`, `/name prefix`, or `/name suffix`, `spaceAllowed` evaluates to `false`. The underlying
component parser silently truncates the argument at the first ASCII space character:
```text
/name nickname The Administrator  ->  silently sets nickname to "The"
/name prefix [Admin] The Boss     ->  silently sets prefix to "[Admin]"
```

Lampas2 Overrides applies a server-safe, common mixin to `CustomNameUtil` that sets `spaceAllowed = true` for
`playerNameArgumentToComponent`. This allows non-operator players to set multi-word nicknames, prefixes, and suffixes
while keeping name length limits, regex validation, and blacklist enforcement fully active.
The mixin is common-side (runs on both dedicated servers and clients) and is version-gated to Custom Name `0.4.4-26.2`.

## Custom Name operator gate

With `require_permissions` set to `false` in `eclipsescustomname.json`, Custom Name 0.4.4-26.2 skips its permission check for every `/name` command and for `/itemname`, so any player can run `/name other`, set their own nickname with `/name nickname`, or rename the held item with `/itemname`. `/name other` renames another player: `/name other prefix|suffix|nickname <player> <name>` sets that player's prefix, suffix or nickname. `/name other prefix|suffix|nickname <player>` with no name clears that player's name; it never opens a menu. Nicknames are set from the Lampas Portal and item renaming is staff-only, so players must not set either in game. Setting `require_permissions` to `true` would close the hole, but it also makes `/name prefix`, `/name suffix`, `/name nickname`, `/itemname` and `/itemlore` require permission level 2, and this server has no permissions mod to grant those back to players.

Lampas2 Overrides keeps `require_permissions` as configured and changes only three nodes: `customname:other` behind `/name other`, `customname:nickname` behind `/name nickname`, and `customname:itemname` behind `/itemname`. Each now requires permission level 2 (game master) or higher, checked with the same `CommonPermissions.require` call Custom Name makes when `require_permissions` is `true`. A permissions mod that sets one of these nodes for a player overrides that level check, as Common Permissions does for any node. `/name prefix`, `/name suffix` and `/itemlore` keep their behaviour under `require_permissions: false`, so players still set their own prefix and suffix and their item lore. The `/name nickname` gate holds only while `name_groups` has no `nickname` entries: Custom Name also admits members of a `nickname` group, and this gate does not stop them. The clear-name click event that Custom Name's name menu uses is not gated; it clears the sender's own name of that type.

The mixin is common-side and applies whenever any Custom Name version is installed, so an upgrade keeps the gate. On the inspected `0.4.4-26.2` it logs `Enabled the Custom Name 0.4.4-26.2 operator gate on /name other, /name nickname and /itemname` at startup. On any other version it still applies and logs a WARN naming that version as not inspected, so check the three commands after an upgrade. If a later release moves the members the fix depends on, the server fails to start rather than leaving those commands open.

## Wilder Delights tab icon

Wilder Delights 1.0.0-26.2 was built before Wilder Wild 4.3 and builds its creative tab icon from
`WWItems.SPLIT_COCONUT` read as an `Item`. Wilder Wild 4.3 changed that field to FrozenLib's `DeferredItem<Item>`, so
the reference no longer resolves and drawing the tab crashes the client:
```text
java.lang.NoSuchFieldError: Class net.frozenblock.wilderwild.registry.WWItems does not have member field
'net.minecraft.world.item.Item SPLIT_COCONUT'
```
The tab is drawn when the creative inventory shows the page that holds it. Wilder Delights declares `"wilderwild": "*"`,
so Fabric Loader does not catch the mismatch.

A common mixin redirects that one `GETSTATIC` in `WilderDelights.lambda$onInitialize$0` to an item registry lookup of
`wilderwild:split_coconut`, which does not depend on the field's type. It is the only Wilder Wild member Wilder Delights
reads at runtime; its data generators also read Wilder Wild item ids, which still match in Wilder Wild 4.3.3. The gate is the exact Wilder Delights version `1.0.0-26.2`, and
`defaultRequire: 1` stops startup if that build's icon supplier or field reference moves.
`WilderDelightsTabIconContractTest` pins the jar's SHA-256 and checks the redirect target against its bytecode.

## Gravestones death inscription and glow

Gravestones normally renders an inscription on technical player death graves showing the owner's
name, death date, and death time.

Lampas2 Overrides implements a client-only override whenever Gravestones is present:
- **Technical/death graves render no text at all**: `TechnicalGravestoneBlockEntityRenderer#getSignText`
  returns a blank `SignText`, eliminating in-world text inscriptions.
- **Your own graves receive a vanilla-style glowing outline**: local player ownership is determined
  during `extractRenderState` and attached to the render state. During `AbstractGravestoneBlockEntityRenderer#submit`,
  an outline pass for the grave's block model is submitted using `RenderTypes.outline(TextureAtlas.LOCATION_BLOCKS)`.
- **Other players' graves render with no outline and no inscription**.
- **Aesthetic/decorative gravestones remain untouched**, keeping their custom text and normal rendering.
- **Player skulls/heads on the grave remain untouched**, honoring Gravestones' `SHOW_HEADS` configuration.

The mixin is client-only and is not restricted to a specific Gravestones version.

## Hotbar slot resync after respawn

The client sends `ServerboundSetCarriedItemPacket` only from `MultiPlayerGameMode#ensureHasSentCarriedItem`,
which runs every client tick and sends only when the selected slot differs from the private `carriedIndex`;
nothing else writes that field. Respawn keeps the same `MultiPlayerGameMode`. In vanilla the new client player
starts on slot 0, the stale `carriedIndex` differs from it, and the first tick sends 0, so both sides agree.

Debugify's MC-143474 fix (`dev.isxander.debugify.client.mixins.basic.mc143474.ClientPacketListenerMixin`,
client-side and enabled by default) copies the old player's selected slot onto the new one inside
`ClientPacketListener#handleRespawn` without sending a packet. The restored slot equals the stale
`carriedIndex`, so nothing is sent, while the server's new player stays on slot 0 (without `keepInventory`).
The client shows and swings the pre-death item; the server sees slot 0. Better Combat then logs
`No current attack hand!` with `Selected slot server: 0 | client: 4` and drops the attack, and other main-hand
actions also use the server's slot, until the player selects a different slot.

The client mixin sets `carriedIndex` to `-1` at the return of the five-argument `createPlayer` (the
three-argument overload delegates to it, and `handleRespawn` calls it before Debugify's injection point), so
the next client tick sends the real slot. On login and dimension change it resends the current slot once. The
fix is deliberately not gated on Debugify or any version, so it also covers any other mod that changes the
client's selected slot during respawn; `defaultRequire: 1` stops startup if a Minecraft update moves
`createPlayer` or removes `carriedIndex`. Players need the client jar; a server-only install changes nothing.

## Cursor item ghost after drag placement

A held item placed by pressing a slot and moving the mouse before releasing could stay drawn on the cursor,
through closing and reopening the inventory, until another slot was clicked. It needs the client's hash of the
held stack to differ from the server's stack; the reported case was a stack whose data components hash
differently on the two sides.

Pressing with an item and moving inside the slot is a one-slot drag in vanilla, so on release the client sends
three `QUICK_CRAFT` clicks (start, add slot, end) instead of one `PICKUP`. Each click carries a hash of the
client's cursor stack, and after each one `ServerGamePacketListenerImpl#handleContainerClick` sends the cursor
item again when the hash does not match the server's stack. For the start and add-slot clicks the server still
holds the item, so it sends `ClientboundSetCursorItemPacket` with the item twice; for the end click both sides
report an empty cursor, so it sends nothing. The two packets reach the client after it has predicted the
placement, and the client then shows the item in the slot and on the cursor. Its inventory menu keeps that
cursor stack until the next click, which the server corrects.

The common mixin cancels `AbstractContainerMenu#synchronizeCarriedToRemote` while a drag is in progress
(`quickcraftStatus == 1`, from an accepted start click until the end click or any other click). The end click
compares the cursor again, so a client that really is out of step is still corrected there, and a start click
the server refuses (its cursor is empty) is corrected at once. Plain clicks are unchanged. The fix is
server-side: the server needs the jar, clients need nothing. It targets vanilla and is not gated; the
required mixin config stops startup if a Minecraft update renames the method or the field.

Limits. The fix covers the drag sequence only and does not remove the hash difference: the server still
resends such a stack after a plain click, so picking it up and placing it with two plain clicks inside one
network round trip can leave the same ghost. Which component differed on the reported Traveler's Backpack was
not identified. While a drag start has been accepted and no end or other click has followed on that menu,
cursor corrections for it are held; the vanilla client sends the three clicks together on release. The fix
was checked with server GameTests, not in a game client.

## Visual Workbench tag rebinding

Visual Workbench dynamically creates replacement crafting-table blocks and copies the source
block's bound tags into them.

Puzzles Lib's `BlockConversionHelper.copyBoundTags` assumes a target block's tags are either empty or
identical. ReplayMod playback and repeated client configuration reloads trigger client tag updates
in the same process, leaving the generated target block with stale tags and causing Puzzles Lib to throw
`IllegalStateException`.

Lampas2 Overrides intercepts `BlockConversionHelper.copyBoundTags` and rebinds the tags when the target
block belongs to the `visualworkbench` namespace. Puzzles Lib's strict invariant remains untouched for
all other targets and callers. The mixin is client-only and gated on both `visualworkbench` and
`puzzleslib`. Puzzles Lib 26.2.5, the version the build compiles against, keeps the `BlockConversionHelper`
bytecode of 26.2.4 (checked 2026-10-13).

## Incendium tick optimization

Incendium Legacy 5.5.1 scans every living non-player entity each tick to repair missing or
invalid entity IDs, even though the same clock initializes previously unseen mobs. Lampas2 Overrides
installs an always-enabled built-in datapack that removes that redundant scan and runs only the unseen
living-mob initialization pass every five ticks (4 Hz). Existing ticking mobs, particles, player logic, altar
items, and short-lived projectile initialization remain at 20 Hz; frozen-state updates run at 20 Hz while armed
(see below).

The pack also makes the 15-bit ID rollover safe without relying on the removed validation pass. It
resets before assigning 32768, immediately reassigns every existing player and initialized mob, and
then assigns the entity that triggered the rollover exactly once.

The pack also stops Incendium's helper marker from multiplying. Upstream's `technical/summon_helper` runs
every 7 seconds and on every aim, keeps one `in.helper_entity` marker at overworld `0 0 0`, and relies on
`technical/load` running `forceload add 0 0` so that chunk stays loaded. On the live Lampas server the
force-load is gone after load (cause not yet identified; a server with only Fabric API and Incendium keeps it).
With the chunk unloaded, `@e` counted zero markers and every check summoned another into it; the live server
had accumulated 94,300 of them (26.8 MB of entity NBT in chunk [0, 0]) by 14 Oct 2026. The override re-adds the
force-load before every count, so the existing markers become visible and upstream's "count is not 1" branch
kills every duplicate and summons one. The first check after the chunk is re-added can add one extra marker
while the chunk's entities load; the next 7-second check removes it. If another mod blocks force-loading
outright, this override cannot help.

The pack also gates two per-tick costs that do nothing on almost every tick:

- **Held-item checks.** Upstream's `player/main` runs as every player every tick, and seven consecutive lines in it
  (Voltaic Trident, Hefty Pickaxe, Scout's Battle Helm, Firestorm, the two loaded-crossbow arrow checks, Sentry's Wrath)
  each evaluate loot-table predicates on the player's slots. Every one of them requires an item whose `custom_data`
  holds `{incendium:{item:'…'}}` in the main hand, off hand or head slot. The override moves those seven lines, unchanged
  and in order, into `player/lampas_held_items` and calls it from the same place only when
  `incendium:lampas/holds_incendium_item` passes: a check of those three slots for `custom_data` `{incendium:{}}`, which
  Minecraft's partial NBT match accepts for any item carrying an `incendium` compound. No line can match while the
  check fails, so behaviour is unchanged. The gate uses the same `execute if entity @s[predicate=…]` form as upstream,
  so a predicate that fails to load makes the gate false rather than dropping all of `player/main`. The rest of
  `player/main` is upstream's text, and the profile fingerprints the ten predicate files the seven lines use.
- **Frozen-mob walk.** Upstream's clock runs `execute as @e[type=#incendium:mobs,scores={in.frozen=1..},…]` every
  tick; a type tag does not narrow the walk, so it visits every loaded entity although a mob is frozen only after a
  Chilling Blade hit. `item/chilling_blade/on_hit`, the only function that gives a mob `in.frozen`, now also sets the
  fake player `$lampas.frozen` in `in.dummy` to 200. The clock runs the walk (moved to `clocks/lampas_frozen`) only
  while that score is positive, counts it down, and re-arms it when it runs out while any loaded mob is still frozen.
  Side effect: a mob that is still frozen when its chunk unloads, or that was frozen before this version was deployed,
  keeps its `in.frozen` score but gets no freeze particles and no countdown after it loads again, until the next
  Chilling Blade hit anywhere re-arms the walk. The same holds for a player hit in PvP who logs out or stays dead
  while the score runs out (`#incendium:mobs` includes players, and `@e` skips dead entities). `in.frozen` drives only those particles and that countdown; the
  slowness from the hit is a normal effect and is unaffected.
- **Armor-stand and pillory loot checks.** In 26.2 `LootCommand#drop` evaluates the loot table (and Placebo loot
  modifiers) before resolving the target selector. `entity/other/init` runs three `loot replace entity @s[type=armor_stand,…]`
  lines on every newly loaded `#incendium:other` entity (items, arrows, falling blocks, item frames, minecarts, markers),
  so the override guards each with `execute if entity @s[…]`. Similarly, `player/1s` runs
  `loot replace entity @e[type=armor_stand,tag=in.pillory,distance=..30]` every second per player; the override moves
  both pillory lines unchanged into `player/lampas_pillory` behind `execute if entity @e[type=armor_stand,tag=in.pillory,distance=..30,limit=1]`.
  Both upstream files are fingerprinted in `IncendiumCompatibility`.

This feature fails closed using an explicit version profile for Incendium 5.5.1, the only supported release.
It registers `incendium_5_5_1_optimizations` only when Incendium 5.5.1 matches that profile's exact SHA-256
fingerprints. The optimization semantically rebases on upstream's `entity/chilling` call while removing the
redundant ID check.

A modified or unsupported Incendium release is left untouched and produces a warning in the server
log instead of receiving potentially stale function overrides.

## Builder's Boundry tick optimization

Builder's Boundry 0.2 (`mr_builders_boundry`) places its furniture as invisible item frames and drives them from
`diesse:acs/main` in `#minecraft:tick`: two support checks, three facing checks and 21 actions, each its own untyped
`@e[tag=acs.*]` selector. Every selector walks the whole loaded entity list, so the pack cost 26 full scans per tick
regardless of how much furniture exists; in the 19 Oct 2026 production profile it was the largest contributor to the
tick-function cost with one player and 370 entities.

The version-gated `builders_boundry_0_2_optimizations` datapack replaces `acs/main` with a 4-tick counter
(`$lampas.acs_clock` in the upstream `acs.facing` objective) that runs one `@e[tag=acs.acc.block]` walk and
dispatches each furniture entity through `diesse:acs/lampas/entity` with `@s[tag=…]` checks. The per-entity order is
upstream's: support check, facing check, action; the upstream delete, face and action functions are called unchanged,
and the dispatch returns after any path that kills the entity. Light-block re-placement, clock faces, cutting-board
rotation and misplaced-item give-back now react within 4 ticks instead of 1. The pack registers only when the mod is
exactly 0.2 and the eight upstream functions the replacement depends on match their recorded SHA-256; otherwise
startup logs that the performance datapack remains disabled.

The pack also replaces `diesse:acs/actions/clock/all`. In 26.2 `time query` takes `gametime` or a `minecraft:timeline`
id, so upstream's `time query daytime` looked up the missing `minecraft:daytime` and the function failed to load
(`Failed to load function diesse:acs/actions/clock/all` at every start), leaving wall clocks on one face. The
replacement runs `time of minecraft:overworld query day`, the Overworld clock's 24000-tick day timeline, and fixes two
upstream ranges (`18000..18099` and `15000999`) so every hour sets a face. Naming the clock matters: a bare
`time query day` uses the source dimension's default clock, which the Nether lacks and the End sets to
`minecraft:the_end`, so clocks there would fail the query, store 0 and stay on one face. On the production server the
named query answers from the Overworld, Nether, End and `lampas:aria`, as upstream's global `daytime` did.

## Dungeons and Taverns Swift Soar tick

Dungeons and Taverns 5.3.2 (`mr_dungeons_andtaverns`) runs `nova_structures:tick` every tick with
`execute as @a[predicate=!nova_structures:riding_happy_ghast] run attribute @s movement_speed modifier remove
nova_structures:boost_player_fov`. The modifier exists only while a player sprints on a Swift Soar happy ghast, so
for everyone else the command fails and builds a `CommandSyntaxException` message every tick: about 24 µs per
player-tick in the 19 Oct 2026 profile, linear in online players.

The version-gated `dungeons_and_taverns_5_3_2_optimizations` datapack replaces `tick` and `swift_soar_1..3`. The
enchantment functions are upstream's with one added line that tags passengers `lampas.dnt_fov_boost` when the
modifier is applied; `tick` removes the modifier and tag only from tagged players who are no longer riding, runs a
one-time per-player migration (`lampas.dnt_fov_migrated`) that clears a modifier applied before the override, and keeps
the chart-bundle line verbatim. Gated on the exact version and the SHA-256 of the four upstream functions.

## Gardener's Dream pot-break check

Gardener's Dream 2.6.1 (`mr_gardeners_dream`, audited on 2.6 and confirmed byte-identical in 2.6.1) schedules `gardenersdream:pot_break_check` every 2.0 s (the default
`#gd_setting gd_check_delay` 3; 1.0 s and 0.3 s at settings 2 and 1). Upstream runs `execute as @a run function
gardenersdream:pot_broken`, and each of `pot_broken`'s four lines is `execute align xyz as
@e[type=block_display,tag=<smallpp|bigpp|widepp|gd_halfpot_pot>] at @s unless block ... run function ...`. The
selectors carry no `distance`, `x/y/z` or `dx/dy/dz`, so each one walks every loaded entity in every level, and the
function did that four times per online player. In the 200-player load test (spread layout, about 36,000 loaded
entities) one firing took 0.9–1.0 s, a stall every 40 ticks averaging 23–31 ms/tick.

The `gardeners_dream_optimizations` datapack replaces `pot_break_check` with one
`execute if entity @a[limit=1] run function gardenersdream:pot_broken` followed by upstream's three reschedule
lines unchanged. `pot_broken` never reads the player it runs as: every line rebinds the executor with `as @e[...]`
and the position and dimension with `at @s`, and `plant_break` and `destroy_halfpot` read only that display entity
(`@s[gamemode=creative]` in `destroy_halfpot` is the display, so it never matches). Upstream's first pass kills every
display whose pot is gone, so passes 2..N found nothing. Running from the scheduler's source (server, Overworld)
instead of a player's does not narrow the search, because a selector without positional options is not world-limited
in 26.2 (`EntitySelector.findEntitiesRaw` loops over `getAllLevels()`). The `@a[limit=1]` test keeps upstream's
behaviour of not checking while nobody is online. The pack is gated on neither the mod version nor the content of
the upstream functions: it registers whenever Gardener's Dream is installed. The equivalence was checked on 2.6 and confirmed byte-identical in 2.6.1
(SHA-256 of the four functions under `audited_resources` in `compatibility-targets.json`). A later release that makes
`pot_broken`, `plant_break` or `destroy_halfpot` read the player, changes the reschedule lines or renames
`pot_broken` still gets this `pot_break_check`, so re-audit those functions when Gardener's Dream is updated.

On 17 Nov 2026 a temporary, uncommitted GameTest on this repo's GameTest server ran with the real Gardener's Dream 2.6 jar in its `mods/` folder, and again with a copy whose `fabric.mod.json` declares version 2.7. Both runs enabled the pack (the second logged `Enabled the Gardener's Dream performance datapack for 2.7 (functions audited on 2.6)`) and selected it after `mr_gardeners_dream`. With one mock player online, one `function gardenersdream:pot_break_check` removed orphaned `smallpp` and `gd_halfpot_pot` displays in the Overworld and a `widepp` display in the Nether and dropped their plants, and a `smallpp` display on a flower pot stayed. Not checked: a real server with real players and player-placed pots, and the tick-time saving, which the
load test has to measure.

## Wilder Wild stone pool

Wilder Wild `4.3.3` ships the stone-pool resource with a sampled radius of 12–15. FrozenLib's
circular waterlogged vegetation feature (audited in 3.0.1; 3.0.3 ships byte-identical classes) adds one block to the sampled radius before placement, then
checks the four horizontal neighbors of each placed block. At a chunk edge, the upstream maximum reaches two chunks away.
Historical C2ME 0.4.2-alpha.0.43 logs report unsafe worldgen reads from
`mesoglea_caves_stone_pool`.

The virtual resource patch keeps the feature type, stone ground, depth, vertical range, minimum
radius, and placement unchanged, and changes only `xz_radius.max_inclusive` from 15 to 14. The
largest sampled radius is then 15 and the four-neighbor checks reach at most 16 blocks, which fits
the active chunk and its one-chunk write radius even at positive, negative, edge, and corner
coordinates. The patch is version and SHA-256 gated; an unknown Wilder Wild release or changed
`stone_pool.json` remains untouched.

Verification on 4 October 2026 passed 103 unit tests at that run, exact installed-artifact and fixture
checks, and a disposable production-JAR dedicated-server probe with Wilder Wild 4.3 and
FrozenLib 3.0.1. The resource mixin applied, the selected stone-pool JSON matched the replacement,
and Minecraft decoded its configured-feature radius as 12–14 before normal shutdown.
Fresh cave generation with C2ME/Lithium and full-pack gameplay remain unverified.

On 16 October 2026 the patch moved from Wilder Wild `4.3` to `4.3.3`. The two JARs differ only in
`fabric.mod.json`, the manifest, and boat entity/item registration in `WWEntityTypes` and `WWItems`;
`stone_pool.json` (SHA-256 `59cf59a1…f2efe4`) and FrozenLib 3.0.3 are unchanged, so the analysis above
still applies. The dedicated-server probe was not re-run on 4.3.3.

## Spanish Delight wild crops

Spanish Delight Refabricated **26.2-1.0.11** places wild garlic, wild green pepper and wild red pepper with
`farmersdelight:in_order` features. Each file has two `minecraft:matching_block_tag` predicates that check the block
below against `minecraft:dirt`: one for the crop and one for the `minecraft:short_grass` beside it. In 26.2 that tag
holds only dirt, coarse dirt and rooted dirt, so the crops do not generate on grass blocks, podzol, mud or moss blocks.

The virtual patch changes each `"tag": "minecraft:dirt"` to `"tag": "minecraft:substrate_overworld"` and nothing else.
In 26.2 that tag holds `#minecraft:dirt`, `#minecraft:mud`, `#minecraft:moss_blocks` and `#minecraft:grass_blocks`, the
last of which holds grass blocks, podzol and mycelium. Farmer's Delight Refabricated 26.2-3.6.30 made the same change to
its own wild crops. The patch is version- and SHA-256-gated: it applies only to Spanish Delight 26.2-1.0.11 with the
upstream fingerprints of `wild_garlic.json` (`be5683c9…3999`), `wild_green_pepper.json` (`4455e65c…d2a8`) and
`wild_red_pepper.json` (`c3ea5d6b…eded`). An unknown version or a changed file keeps the upstream placement.

Checks run on 21 Nov 2026: `./gradlew build` passed with 287 unit tests (one skipped without `-PserverModsDir`) and 17
GameTests. The unit tests check the three fingerprints against the fixtures and the deployed jar, check that each
replacement differs from its fixture only in those tags, and check that an unknown version or a changed file stays
unpatched. Not checked: no world was generated with the patch and no server ran with Spanish Delight. The crops change
only in chunks generated after the patch loads; existing crops stay as they are.

## Rogues Sharpness

Rogues `3.1.3.003+26.2` (RPG Series) ships `data/minecraft/enchantment/sharpness.json` with a
`minecraft:attributes` effect: +8% of base attack damage per level (`add_multiplied_base`, linear
0.08 + 0.08 per level above the first). It scales base attack damage plus every flat attack-damage
modifier (weapon damage, Strength), unlike vanilla's flat bonus. Fabric API orders mod data packs
alphabetically by mod ID unless a mod declares `fabric:resource_load_order`, so Rogues' file overrides
Apothic Enchanting's and vanilla's. A version- and SHA-gated resource patch replaces it instead of a
later-loading pack, so a Rogues update is detected rather than silently overridden.

The virtual resource patch replaces Rogues' file with Apothic Enchanting's flat Sharpness (checked against 3.0.5: flat
`minecraft:damage` add, 1.0 + 0.5 per level above the first; Apothic Enchanting's costs, weight and
max level 5) plus `"exclusive_set": "#minecraft:exclusive_set/damage"`, which Apothic Enchanting's file
omits. The result is semantically equal to vanilla 26.2 Sharpness. Apothic Enchanting also ships an
`exclusive_set/damage` tag with a NeoForge-style `remove` of Sharpness; Fabric ignores `remove`, so the
decoded tag still contains Sharpness and Smite and Bane of Arthropods also exclude it through their
own sets. The patch requires mod ID `rogues`, version `3.1.3.003+26.2` and the original resource
SHA-256 `fe176357…f620e`; another release or a changed file keeps Rogues' resource and logs WARN.

Verification on 16 October 2026: unit tests cover the exact version and hash gate, the WARN on an
unregistered version or changed resource, the installed Rogues JAR (SHA-256 `77bdff88…08f113`) and
equality with Apothic Enchanting's file plus the exclusive set. The production-JAR dedicated-server
probe (`tools/rogues-sharpness-probe/run.py`) ran Rogues, Apothic Enchanting and their dependency
closure from the deployed server's mods directory:

| Run | Decoded Sharpness | Rogues pack `getResource` / `listResources` | Log |
|---|---|---|---|
| Without overrides | `minecraft:attributes` +8% `add_multiplied_base`, no flat damage | original `fe176357…` | — |
| With `lampas2-overrides-1.0.1.jar` | one `minecraft:damage` add: +1.0, 1.5, 2.0, 2.5, 3.0 at levels 1–5; no attribute effect; `exclusive_set` `#minecraft:exclusive_set/damage`; incompatible with Smite and Bane | replacement `b1b06c64…` on both | `Applied rogues 3.1.3.003+26.2 compatibility resource: data/minecraft/enchantment/sharpness.json` |
| Rogues declared as `3.1.3.004+26.2` | unchanged Rogues +8% `minecraft:attributes` | original `fe176357…` | WARN `Skipping rogues resource patch for data/minecraft/enchantment/sharpness.json: version 3.1.3.4+26.2 is not registered (patch targets 3.1.3.003+26.2); using upstream resource` |

The resource manager's top `sharpness.json` came from the `rogues` pack in every run, and the registry
loader's `listResources` path decoded the replacement. Evidence: `docs/evidence/rogues-sharpness.json`.
Damage in combat and full-pack behavior with every other mod are not covered by the probe.

Enchantments are a synced registry. For entries from packs the client also has, the server sends no
contents and each client decodes its own Rogues copy, so the patch must run on clients as well; the
pipeline ships this jar on both sides. A client without it shows Rogues' +8% modifier in tooltips while
the server deals flat damage. The client-side path has not been probed.

## Ender Zoology Repellent

Ender Zoology (`enderzoology`, audited on `26.2.0`) ships `data/enderzoology/enchantment/repellent.json` with
`"max_level": 4`, so Apothic Enchanting scales Repellent up to level VI in creative tabs, enchanting
tables, anvils and Enchantment Libraries, and Infested Zombie loot rolls up to level IV. An ungated JSON
resource transform (`ResourceTransform`) parses `data/enderzoology/enchantment/repellent.json` and sets
`"max_level": 1` in place while preserving all other fields (costs, weight, `supported_items`, `primary_items`,
and effects). With `max_level` at 1, Apothic Enchanting treats Repellent as a single-level enchantment (like
Rebounding) and does not scale it above I. Existing items keep their stored levels.

The transform applies for any installed `enderzoology` version without a version or SHA-256 gate; if the
upstream resource fails to parse as a JSON object, it logs `WARN` and leaves the upstream bytes untouched.
Because enchantments are a synced registry and clients decode their own Ender Zoology copy, this jar must
run on both sides (`side = "both"`). Unit tests verify ungated version matching, preservation of upstream JSON
changes, invalid-JSON fallback, and the deployed `26.2.0` JAR SHA-256 (`0f45423a…6bcf9e`). Creative search,
enchanting tables, anvils, Enchantment Libraries and Infested Zombie loot in a running game are unverified.

## RPG Series spell patches

Two class balance decisions of 17 October 2026 (D3 P1 and D9) and the caster loot scaling calibration of
29 October 2026 (frost multipliers and fire damage) change RPG Series spell data. All are version- and
SHA-gated resource patches: 77 spell files in seven jars, one replacement per file even where a file gets
both P1 and D9.

**Martial cooldowns ignore haste (D3 P1).** Spell Engine 1.10.9's `SpellParameters.getCooldownDuration`
divides a spell's cooldown by the caster's haste for its school when the server's
`haste_affects_cooldown` and the spell's `cost.cooldown.haste_affected` are both true; the field defaults
to true. Physical melee haste comes from attack-speed modifiers plus spell haste, and physical ranged
haste from `ranged_weapon:haste`, so attack speed shortened melee cooldowns and Agile/Slipstream shortened
archer ones. AttributeFix's cap on `minecraft:attack_speed` does not limit it: Spell Engine sums modifier
amounts and never reads the capped value. Every spell in the physical_melee, physical_melee_dual or
physical_ranged school with a cooldown above 0 gets `"haste_affected": false` as the last key of
`cost.cooldown`:

| Mod (version) | Spells |
|---|---|
| Rogues & Warriors (3.1.3.003+26.2) | bear_trap, charge, mortal_strike, mutilate, shadow_step, shock_powder, shout, slice_and_dice, throw, throw_net, vanish |
| Spell Engine `rpg_series` (1.10.9+26.2) | cleave, fan_of_knives, flurry, ground_slam, impale, smash, swift_strikes, swipe, thrust, whirlwind |
| Paladins & Priests (3.1.3.003+26.2) | judgement |
| Archers (3.1.3.003+26.2) | barrage, entangling_roots, magic_arrow, power_shot, rain_of_arrows |
| Skill Tree (1.7.0+26.2) | 18 passives: archer tier 1-3, paladin tier 1 and 3, rogue tier 1-3, warrior tier 1 and 3, weapon_bow_passive_1, weapon_swipe_modifier_2 |
| Relics (1.4.1+26.2) | 14 procs and uses, including medium_proc_attack_speed, whose own attack speed used to shorten its 45 s cooldown |

`archers:spirit_wolf` already sets `haste_affected: false`, and `rogues:last_stand` is in the health
school, which has no haste source. Caster and healer cooldowns, the global switch and cast times stay
hasted.

**Crowd-control apply limits reach Pinnacle (D9).** A status effect with an `apply_limit` lands only when
`health_base + power x spell_power_multiplier >= target max health`. Twelve limits are raised so a
modelled Pinnacle user reaches the End top band (736.5 health at level 200) with at least 5% margin. The
frost multipliers (1.0.9) keep the upstream base and take the smallest multiple of 0.5 that reaches
1.1 x 736.5 = 810.15 at the modelled Pinnacle frost power with Apotheosis caster loot, P = 119.19:

| Spell (impact) | Effect | Upstream | Patched | Modelled Pinnacle limit |
|---|---|---|---|---|
| Frost Nova, Frost Spikes [1] | wizards:frozen | 60+4P | 60+6.5P | 835 |
| Frostbolt, Frost Lance [1] | wizards:frost_slowness | 100+4P | 100+6P | 815 |
| Frost Blizzard [1] | wizards:frost_slowness | 80+4P | 80+6.5P | 855 |
| Judgement [1] | paladins:judgement | 50+2P | 50+7.5P | 823 |
| Shout [0] | rogues:demoralize | 50+2P | 50+9.5P | 848 |
| Throw, Throw Net [1] | rogues:shatter, rogues:net_trap | 100+2P | 100+8.5P | 814 |
| Shock Powder [0] | rogues:shock | 50+2P | 50+7.5P | 842 |
| Bear Trap [1] | rogues:bear_trap | 100+2P | 100+5.5P | 835 |
| Entangling Roots [0] | archers:entangling_roots | 50+5P | 780+5P | 785-815 at every tier |

The frost P is the calibration's realistic Pinnacle frost wizard (searched Apotheosis staff affixes and
gems); the others are the audit's scratch models with idealized gear. At each tier's realistic frost power
(22.15, 40.54, 67.38, 112.32, 119.19 from Haven to Pinnacle) every frost limit holds that tier's Overworld
top band (67.5, 142.5, 267.5, 392.5, 517.5). A frost wizard without Apotheosis loot (P 67.27 at Pinnacle)
now holds 497-517 health; the 1.0.8 multipliers held 921-968 at that power. Roots' power is the archer's
attack damage (about 1, or 7 with Strength II), so its base is raised instead. Spell Engine refuses
movement-impairing and AI-disabling effects on `#spell_engine:bosses` regardless of the limit; that
covers every effect above except Demoralize and Shatter. Apotheosis elites and invaders are not bosses,
so their immunity comes from [Spell crowd-control immunity](#spell-crowd-control-immunity) in this mod.

**Fire Wall and burning ground deal 40% damage (1.0.9).** The caster loot calibration could not hold a fire
wizard at 80% Fire Wall uptime at or below 70% of the warrior's damage at Haven through loot and World Tier
augments alone, so both cloud spells' damage `spell_power_coefficient` is multiplied by 0.4:

| Spell (impact) | Upstream | Patched |
|---|---|---|
| `wizards:fire_wall` [0] | 0.8 | 0.32 |
| `skill_tree_rpgs:fire_tier_3_spell_1_modifier_2` (Meteor burning ground) [0] | 0.3 | 0.12 |

Only the coefficient changes, so the hits still land, roll crit and trigger on-hit passives. Meteor's own
hit is unchanged.

**Healing adds a share of max health (HEAL, 1.0.22; priest shares 1.0.36 and 1.0.37).** Lampas players have 70 to 380+ max health from tier bonuses, which made the fixed heals small. Eleven healing spells each gain a share `s x c x max health` on top of their heal, where c is the impact's upstream `spell_power_coefficient`. Each heal becomes `c x P + s x c x max health`, where P is the impact's upstream power. The shares are s = 0.15 for Heal, Holy Shock and Holy Beam (the holy wand, the holy staff and the priest's Holy Book), s = 0.25 for Circle of Healing and Lightwell Heal, s = 0.1 for the other six. Heal (c 0.5) therefore adds 7.5% of max health, Holy Shock (c 0.4) 6%, Circle of Healing (c 0.4) 10%, and Flash Heal (c 1.2, the paladin's book) 12%. Lightwell Heal (c 0.35) adds 8.75% of max health a pulse. Two kinds of change produce it:

- **Blend kind (eight impacts).** The impact gets `"attribute": "minecraft:max_health"` and a `power_blend`, and its coefficient becomes c x (1 + s). For a plain impact the blend is the healing school at weight 1 / s, so Spell Engine computes power = (max health + P / s) / (1 + 1 / s) and the heal is c(1 + s) x (max health + P / s) / (1 + 1 / s) = c x P + s x c x max health. The weight is 6.666666666666667 for s 0.15, 4 for s 0.25 and 10 for s 0.1. Immolation and the Seal of Light modifier blend 7.5 healing and 2.5 melee instead, which keeps the upstream 0.75 P_heal + 0.25 P_melee and the melee crit blend; those weights encode s 0.1, so their share stays at 0.1.
- **Appended kind (three impacts).** The upstream impact is unchanged, and one impact is inserted directly after it with `"attribute": "minecraft:max_health"` and coefficient `s x c`: 0.0875 for Lightwell Heal (s 0.25), 0.1 x c for the two relic perks (s 0.1). The upstream `min_power` (8.0 and 10.0 on the relic perks) clamps only the upstream part, so the share is not cut when healing power is below `min_power`. The heal is c x max(P, min_power) + s x c x max health. Lightwell Heal is appended for a different reason: the lightwell casts with a cached context power of 1.0 + 0.5 x its owner's healing power, but the effective caster is the owner, so a blend entry at weight 1 / s would read the owner's full healing power and roughly double the healing-power term.

P is the impact's upstream power: the healing power for most spells; the healing and melee blend for Immolation and the Seal of Light modifier; and the lightwell's cached power for Lightwell Heal.

Max health is read from the **target** for `circle_of_healing`, `flash_heal`, `heal`, `holy_beam`, `holy_shock`, `immolation`, `lightwell_heal` and `priest_tier_4_spell_2_modifier_1`. It is read from the **caster** for `greater_perk_defense_block`, `greater_perk_heal_danger` and `paladin_tier_2_spell_2_modifier_2`. The modifier is `apply_to_caster`, so it must not set `attribute_from_target`. The two relic perks have no `attribute_from_target` either, so their max health comes from the caster as the table sets. That accounts for all eleven.

| Spell (impact) | Kind | Upstream | New coefficient | Share | Max health read from |
|---|---|---|---|---|---|
| Paladins: Circle of Healing [0] | blend | 0.4 | 0.5 | 0.25 | target |
| Paladins: Flash Heal [0] | blend | 1.2 | 1.32 | 0.1 | target |
| Paladins: Heal [0] | blend | 0.5 | 0.575 | 0.15 | target |
| Paladins: Holy Beam [0] | blend | 0.4 | 0.46 | 0.15 | target |
| Paladins: Holy Shock [0] | blend | 0.4 | 0.46 | 0.15 | target |
| Paladins: Immolation [2] | blend, melee share kept | 0.5 | 0.55 | 0.1 | target |
| Paladins: Lightwell Heal [0] | appended after [0] | 0.35 | 0.0875 (share) | 0.25 | target |
| Skill Tree: Sacred Refuge, priest tier 4 spell 2 modifier 1 [0] | blend | 0.1 | 0.11 | 0.1 | target |
| Skill Tree: Seal of Light, paladin tier 2 spell 2 modifier 2, modifiers[0].impacts[0] | blend, melee share kept | 0.25 | 0.275 | 0.1 | caster |
| Relics: Greater Perk Defense Block [0] | appended after [0] | 0.25 | 0.025 (share) | 0.1 | caster |
| Relics: Greater Perk Heal Danger [0] | appended after [0] | 0.3 | 0.03 (share) | 0.1 | caster |

Limitations:

- **Multipliers apply to the share of the blend kind.** The share is part of the blended power, so skill-tree power modifiers, charge, channel and haste multiply it too. Flash Heal with a +10% power modifier adds 13.2% of max health, not 12%. Healing power is read live when the impact lands, not from the snapshot taken at cast time. Whether the three appended shares take the same multipliers is not checked.
- **Tooltips** estimate a target heal with the viewer's own max health, not the target's.
- **Neutral mobs with large health pools.** A direct heal on a NEUTRAL mob heals it by a share of that mob's pool. In 26.2 hoglins are `AgeableMob`, so `player_relation_to_passives` makes them NEUTRAL; a server Spell Engine `player_relations` entry `"minecraft:hoglin": "HOSTILE"` would close this. That entry is not changed here.

Verification on 17 November 2026: unit tests read each HEAL replacement back from its file and evaluate Spell Engine's HEAL total from the JSON alone (max health 380, healing power 47, melee power 90), check the appended shape of Lightwell Heal and the relic perks, check the relic perks at healing power 1 (7.0 and 9.0 at max health 200), and the deployed-jar scan covers all eleven. `SpellHealShareGameTests` casts test spells on the GameTest server: the upstream 1.2 coefficient heals 48, the 1.32 share heals 93.6 on a 380 max health ally, the caster-read 0.275 share heals 12.5 when the caster has 100 max health, and an upstream 0.25 with min_power 8 plus a 0.025 appended share heals 11.5 at context power 1. Not verified: the eleven real spells in play, tooltips, the client decode, and the probe, which was not rerun.

The 1.0.36 shares are covered by the same unit tests plus `priestHealsUseTheRetunedShares`; no GameTest or real cast was added for them. The 1.0.37 Lightwell Heal share is covered the same way.

Each patch requires the mod ID, the version the upstream `fabric.mod.json` declares and the upstream
file's SHA-256; another release or a changed file keeps the upstream spell and logs WARN. The
replacements are generated: `python -I tools/generate_rpg_spell_patches.py --mods <server mods>`
rebuilds them and their test fixtures from the pinned jars, and `--check` verifies the committed files.
Every upstream spell file is written exactly as `json.dumps(indent=2)` writes it, so each replacement
differs from upstream only in the decided keys. Per-file SHA-256 values are in
`docs/evidence/rpg-spell-patches.manifest.json`.

1.0.9 on 29 October 2026: lampas-yggdrasil's balance GameTests ran the 1.0.9 jar (SHA-256 ef14f50d...) on a
Fabric GameTest server. All 66 spell patches logged as applied with no WARN, and Fire Wall cast by a mock
player landed spell power x 0.32 in all 40 hit checks (Haven to Pinnacle, zombie and piglin, crit on and
off). The frost multipliers and the burning-ground coefficient have unit tests only, including the
per-tier frost check; the probe below was not rerun for 1.0.9, and the client-side registry decode is
unverified.

Verification on 17 October 2026: unit tests check that
the registry holds exactly the decided spells, that each replacement is its upstream jar entry with only
the decided keys changed (byte for byte), the limit margins, the Loader-normalized version gate, and the
WARN on an unregistered version or changed file. `./gradlew test -PserverModsDir=../lampas-server-fabric/mods`
also scans every spell in the deployed jars for an unpatched hasted martial cooldown or apply limit and
checks that both fire spells match their fixtures. The dedicated-server probe
(`tools/rpg-spell-patch-probe/run.py`) ran the seven jars and their dependency closure, with a
FakePlayer at haste 3.0 (melee), 2.0 (ranged) and 2.0 (spell):

| Run | Applied lines | `rogues:charge` (12 s) | `wizards:fire_meteor` (10 s) | Frost Nova vs 736.5 health at P 56.99 | WARN |
|---|---|---|---|---|---|
| Without overrides | 0 | 4.0 s | 5.0 s | does not apply (60+4P) | none |
| With `lampas2-overrides-1.0.2.jar` | 64 | 12.0 s | 5.0 s | applies (60+13.5P); off at P 49.6, on at P 50.6 | none |
| Wizards declared `3.1.3.004+26.2` | 59 | 12.0 s | 5.0 s | does not apply (60+4P) | 5 x `is not registered` |
| Whirlwind entry tampered | 63 | 12.0 s | 5.0 s | applies | 1 x `SHA-256 mismatch`; Whirlwind stays hasted |

Evidence: `docs/evidence/rpg-spell-patches.json`. Spells are the synced `minecraft:spell` registry, and
clients decode known-pack entries from their own copy, so the jar must also run on clients; a client
without it shows hasted cooldowns in tooltips while the server enforces the patched ones. Combat with a
real player, the client-side decode and full-pack behavior are not covered.

## Spell crowd-control immunity

RPG Series spells cannot crowd-control Apotheosis invaders and elites. Debuffs, damage and damage knockback still land on
them. This server-side fix reuses Spell Engine's own boss gate in `SpellImpacts.performImpact`, so it covers every spell
delivery: projectiles, arrows, melee, clouds, area impacts and triggered passives. It moved here from lampas-addons 1.0.5
unchanged except for the version gate, and keeps its names: the `lampas.cc_immune` tag, the `#lampas:spell_crowd_control`
effect tag and `/lampas ccimmunity check`.

**Who is protected**

| Mob | Why |
| :--- | :--- |
| Apotheosis invader | Placebo data `apoth.boss` is present (`/apoth spawn_boss`, summoner items, natural and gateway invaders) |
| Apotheosis elite | Placebo data `apoth.miniboss` is `true`. A pending elite, which still holds the elite id as text, is not protected |
| The mount of a protected mob | A protected mob rides it, such as an elite undead knight's skeleton horse |
| Any mob tagged `lampas.cc_immune` | `/tag <mob> add lampas.cc_immune`, for staff encounter bosses |

Only non-player mobs are protected; players never are, whatever their tags. A player, armor stand or display entity riding a
mob does not protect it. Mobs in `#spell_engine:bosses` (the Wither and the Ender Dragon through `#c:bosses`) keep Spell
Engine's own boss rules unchanged, unless they are also protected, for example tagged `lampas.cc_immune`.

**What is blocked on a protected mob**
- Status effects that Spell Engine classifies as crowd control, applied in ADD or SET mode: effects with a slowing movement
  speed, flying speed or gravity modifier (Frozen, Frost Slowness, Bear Trap, Net Trap, Entangling Roots, Immobilize, Nature's
  Grasp, Slowness and others) and effects that stop mob AI (Stun, Judgement, Shock).
- Effects in the mob effect tag `#lampas:spell_crowd_control`: Shatter (Throw) and Demoralize (Shout). A datapack can add more
  with `"replace": false`. Levitation is not in it.
- Harmful velocity impacts (knock-ups and drags such as Impaling Spikes, Condemn and Flame Whirlpool): the mob reads knockback
  resistance 1.0 for them, so they move it by nothing.

A refused impact is skipped as it is on a Spell Engine boss: no particles or sound on that mob. When every impact of a spell
is refused on a mob, Spell Engine also skips what depends on an impact landing there, as it does for bosses: the caster's
on-impact triggers and an area impact that needs a landed action of that type.

**Checking a mob.** `/lampas ccimmunity check <targets>` (op level 2, read-only, registered only when Spell Engine is
installed) prints one line per entity:

```
minecraft:zombie <uuid> protected=true reason=INVADER spellEngineHook=applied placebo=READY
```

`reason` is `INVADER`, `ELITE`, `ENTITY_TAG`, `RIDDEN_BY_PROTECTED`, `SPELL_ENGINE_BOSS` (not protected by this feature) or
`NONE`. `spellEngineHook` is `applied`, `enabled` (no spell has been cast since start) or `disabled`. `placebo` is `READY`,
`MISSING` or `FAILED`.

Limitations:
- **No version gate; fails loud.** The hooks apply whenever Spell Engine is installed, and startup logs `Enabled Spell Engine
  <version> crowd-control immunity`. The bytecode contract (`SpellImpactsContractTest`) and the GameTests cover the inspected
  1.10.9+26.2; other releases activate but are not claimed as inspected or tested. The three hooks are required
  (`defaultRequire: 1`): if a Spell Engine release, or another mod, moves or changes a wrapped call in `performImpact`, the
  error comes when `SpellImpacts` loads, at the first spell impact, and spells then fail. A release that keeps the calls but
  changes their meaning is not detected.
- **Placebo lookup.** Markers are read through Placebo's `PersistentData.peek` by reflection, with the keys Apotheosis 10.0.4
  writes. If the lookup fails, including Placebo being installed without that class, it logs one warning, `placebo=FAILED`,
  and no invader or elite is protected for the session. If Apotheosis renames the keys, nothing is protected and nothing is
  logged; the check command shows `reason=NONE` on a real invader.
- **Classification limits.** A new crowd-control effect without a movement or AI modifier needs an entry in
  `#lampas:spell_crowd_control`.
- **Not verified on the dev server.** `./gradlew runGameTest` runs real Spell Engine 1.10.9, Spell Power 1.6.2 and Rogues
  3.1.3.003 jars on a headless server, but a test double stands in for Placebo, and Apotheosis is not loaded. Invaders and
  elites that Apotheosis itself spawns, and the live log line, still need the dev-server probe.

## Thrown-trident crits

Critical Strike rolls ranged crits in `AbstractArrow.onHitEntity`, which `ThrownTrident` overrides without calling, so a
thrown trident never crit, and the crit affixes, gems and Critical Strike enchantments on a trident counted only for melee
hits with it. This server-side fix gives thrown tridents the crit Critical Strike gives arrows:

- The crit chance and multiplier are the thrower's at the moment the trident leaves their hand (`TridentItem.releaseUsing`),
  so the trident's own crit stats count. Critical Strike's arrows read the player when the arrow lands instead.
- On a crit the damage is multiplied by the multiplier and by `balance_ranged_damage_multiplier`, the damage source is
  marked critical as Critical Strike's own crits are, and Critical Strike's crit sound and particles play at
  `sound_ranged_crit_volume`.
- `enable_ranged_criticals: false` in Critical Strike's config turns it off along with Critical Strike's arrow crits.

Limitations:
- **No version gate; fails loud.** The two vanilla hooks apply whenever Critical Strike is installed, and startup logs
  `Enabled Critical Strike <version> crits for thrown tridents`. They are required (`defaultRequire: 1`). Critical Strike's
  members are resolved by name on the first throw; if one is missing, one warning names it and thrown tridents deal plain
  damage for the session. `CriticalStrikeContractTest` and the GameTest cover the inspected 1.0.6+26.2.
- **Players only.** Tridents thrown by drowned never crit, as Critical Strike's crits are player-only.
- **Off-hand throws** use the stats the player has at the throw. A trident's own stats apply from the main hand only, so a
  trident thrown from the off hand crits with the main-hand item's stats.
- **No on-crit procs for the thrower.** Spell Engine fires the thrower's arrow and melee impact triggers from
  `AbstractArrow.onHitEntity` and the player's attack, neither of which a thrown trident goes through, so the thrower's
  on-crit passives (Paladin, Rogue) do not fire from a trident crit. The critical mark is seen only by triggers on a player
  the trident hits.
- **In memory only.** A trident that is saved, unloaded or moved to another dimension in flight loses its snapshot and
  hits without a crit.
- **One roll per hit.** Critical Strike's `enable_critical_strike_batching` (off by default) is not honoured.
- **Not verified on the dev server.** `./gradlew runGameTest` throws real tridents with the real Critical Strike jar on a
  headless server; the crit sound and particles, and play on the dev server, are unverified.

## No gliding while knocked out

Hardcore Revival moves a knocked-out player itself, with no movement input, and takes only their look direction from the
client. Elytra flight ignores movement input and steers by look direction, so a player knocked out in the air kept gliding,
and one knocked out while falling could still take off. This fix makes `Player.canGlide` false for a knocked-out player:

- The server clears the glide on the player's next tick (vanilla `LivingEntity.updateFallFlying`), so they fall instead of
  gliding, and refuses a new takeoff until they are revived.
- The client does not predict a takeoff either, as the hook runs on both sides.
- The fall deals no damage: Hardcore Revival cancels damage to a knocked-out player, except damage that bypasses
  invulnerability, the `hardcorerevival:bypasses_knockout` tag and its configured instant-death sources.
- The knocked-out player's own client keeps the speed it had when the glide ended and slows down from there, while the
  server, which ignores that client's position until revival, drops the player where the glide stopped. The two can
  disagree about where the player lands until they are revived. Hardcore Revival already had this gap for any knockout
  in motion.

Limitations:
- **No version gate; fails loud.** The vanilla hook applies whenever Hardcore Revival is installed, and startup logs
  `Enabled the Hardcore Revival <version> knockout glide stop`. It is required (`defaultRequire: 1`). Hardcore Revival's
  `HardcoreRevivalManager.isKnockedOut` is resolved by name on the first glide check; if it is missing, one warning names
  it and knocked-out players glide as before for the session. `HardcoreRevivalContractTest` and the GameTest cover the
  inspected 26.2.0.6.
- **Elytra flight only.** Nothing else about how Hardcore Revival holds a knocked-out player is changed.
- **Not verified in game.** `./gradlew runGameTest` knocks a gliding mock player out with the real Hardcore Revival and
  Balm jars on a headless server; a real client and the dev server are unverified.

## Retired FrozenLib wind compatibility

Lampas2 Overrides applies no FrozenLib wind shim: an unpatched isolated client with FrozenLib 3.0 and Wilder Wild 4.3 showed no missing-extension failure. FrozenLib still changes the wind singleton during worker decoding, so general thread safety is not established. The probe and evidence for this observation were removed after commit `d8d84f1` (`docs/wind-state.md`).

## Boat water-mask compatibility

EMF can replace Minecraft's shared boat water-patch layer with the Fresh Animations
`assets/minecraft/optifine/cem/boat_patch.jem` model. That model's animation expects `var.base_*`
values supplied by Fresh Animations hull models. Plain hulls from the audited Pyrite 0.19.2+26.2,
Promenade 5.6.0, Wilder Wild 4.3.3, BetterEnd, and BetterNether providers do not supply those values.
BetterEnd and BetterNether are not version-pinned: their layer allowlist applies to any installed release.
EMF is not version-pinned either: the fix applies under any installed EMF release. The defect comes from the
Fresh Animations model EMF selects, not from a particular EMF build; the per-renderer checks below still
decide whether a renderer is touched.

The client-only compatibility hook runs at the end of each `BoatRenderer` construction. It checks
the exact provider layer, provider version (except for BetterEnd and BetterNether), that EMF is installed, selected resource bytes, and EMF's actual
`minecraft:optifine/cem/boat_patch.jem` root. It replaces the water patch with the vanilla
`BoatModel.createWaterPatch()` geometry only when the hull root is ordinary vanilla geometry.
Custom EMF hulls or animations, disabled or different resource packs, absent or mismatched versions
of the pinned providers, and unlisted boat layers remain untouched. Under an EMF other than 3.3.17, the last
release probed, the plugin logs a WARN and still applies; if a later EMF release renames the reflected root
members, every renderer keeps its mask and the fix logs one WARN. The explicit provider list and verification limits are recorded in
[docs/boat-water-mask.md](docs/boat-water-mask.md). The latest probe runs (EMF 3.3.17, ETF 7.2.11, Pyrite 0.19.2+26.2, pack 2.7.26) are recorded in
[the 2026-12-21 pipeline audit](docs/evidence/current-pipeline-audit-2026-12-21.json).

The isolated probe verifies artifact identities from the audited pipeline inventory:

```powershell
./tools/boat-water-mask-probe/run.ps1 -Mode baseline -Strict -MinecraftRoot <root> `
  -InventoryPath build/pipeline-validation-2026-10-16/inventory.json
./tools/boat-water-mask-probe/run.ps1 -Mode patched -Strict -MinecraftRoot <root> `
  -InventoryPath build/pipeline-validation-2026-10-16/inventory.json `
  -OverrideArtifactPath build/libs/lampas2-overrides-1.0.1.jar
```

`-MinecraftRoot` defaults to `%APPDATA%\.minecraft-lampas`, which no longer exists on the workstation;
the runs use a launcher-style root hardlinked from PrismLauncher's 26.2 libraries (see `AGENTS.md`).
On 2026-12-21 both modes passed against the pack 2.7.26 inventory: the baseline reproduced the
displaced mask on all 108 supported hulls with EMF 3.3.17, ETF 7.2.11, and Pyrite 0.19.2+26.2, and the patched 1.0.50 run restored vanilla
mask geometry for those 108 layers while leaving the other 26 renderers unchanged. Earlier runs
(EMF 3.3.11, 3.3.12, 3.3.15, and 3.3.16 on packs 2.6.96, 2.7.17, and 2.7.20) are in [docs/boat-water-mask.md](docs/boat-water-mask.md).

The runner verifies selected JAR metadata and SHA-256 before creating each fresh fixture,
preserves prior run evidence, discovers Biolith through the inventory, and uses
fixture-only FrozenLib and shutdown guards. The guards do not affect the installed client.
No visual, movement, or shader run is recorded for any EMF release. The probe establishes artifact identity,
resource provenance, and renderer geometry only; live rendering in the installed instance remains unverified.

## Additional Lanterns chunk loading

Additional Lanterns 1.2.0 hooks `ServerLevel` neighbor updates (`updateNeighborsAt` and
`updateNeighborsAtExceptFromFacing`) and inspects each adjacent block to convert powered vanilla
lanterns into Additional Lanterns equivalents.

At chunk boundaries, the inspected position can belong to an unloaded chunk. `Level#getBlockState`
then synchronously requests that chunk from `ServerChunkCache`, stalling the server thread.

Lampas2 Overrides cancels Additional Lanterns' `VanillaLanternEvents.handleLanternRedstone` call
when the target position's chunk is not currently loaded in `ServerChunkCache`. Loaded chunks retain
the original behavior. The mixin is version-gated to Additional Lanterns 1.2.0.

## Underground Village fixes

Underground Village 2.1.1 contains several upstream data bugs:

1. **Loot table defects**: Bundles three Create integration loot tables that hard-reference Create items even when Create is absent, plus a cleric table using the removed `minecraft:set_nbt` function. Before registry-aware loot validation, this compatibility layer substitutes empty tables for Create-only rooms when Create is absent and upgrades cleric potion functions to `minecraft:set_potion`.
2. **Worldgen structure & template pool defects**:
   - `poi/v4/founten.nbt` was corrupted in commit `23b7f51f` ("Fix Pool") with invalid gzip CRC/ISIZE and malformed NBT tags; repaired using the clean parent structure.
   - `poi/v4/sidebed_bedroom.nbt` and `abandoned_poi/v4/sidebed_bedroom.nbt` reference non-existent `stoneholm:iron_golm`; corrected to `stoneholm:iron_golem`.
   - `poi/v4/tall_bedroom.nbt` references non-existent `stoneholm:villager`; corrected to `stoneholm:villagers`.
   - `better_villagers_point_of_interest.json` and `better_villagers_abandoned_point_of_interest.json` reference non-existent `stoneholm:addons/better_villager/poi/...` (singular); corrected to `stoneholm:addons/better_villagers/poi/...` (plural).

Worldgen data fixes are packaged in an always-enabled built-in datapack (`stoneholm_2_1_1_fixes`), version-gated to Underground Village 2.1.1 and protected by SHA-256 fingerprints of all six upstream target resources. Other Stoneholm structures and pools are untouched.

## Better Lib demo villager suppression

Better Lib **2.1.2** and **2.1.3** bundle `data/better_lib/villagers/andesite_worker.json` and call
`registerJsonVillagers()` at startup. That registers the demo `better_lib:andesite_worker` profession in
`POINT_OF_INTEREST_TYPE` and `VILLAGER_PROFESSION`. When Better Lib runs on a dedicated server, which
Underground Village depends on, and a connecting client lacks the mod, Fabric Registry Sync aborts with
`RemapException`.

The common-side `betterlib` mixin cancels `CommonClass.registerJsonVillagers()` at HEAD, so the demo
entries never enter the registries. It applies whenever Better Lib is installed and runs on dedicated
servers as well as clients. Better Lib 2.1.2 (and 2.1.3) already fixed its ZIP filesystem startup and POI tag
defects upstream, so this mixin is the only Better Lib override.

## Waystone-free structures

Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2 and Trek B0.6.2 place waystones from 16 template
pools. Lampas2 Overrides replaces those pools so that newly generated structures stop placing waystones:

- **Structory: Towers** uses seven pools under `structory_towers:waystones/*`, which 23 tower structures reference.
  `waystone`, `mossy_waystone` and `sandy_waystone` place Waystones blocks. The four `*fwaystone` pools place Fabric
  Waystones (`fwaystones:`) blocks, which decode to air because that mod is not in the pack; they are emptied too.
  Each template is only the waystone and a jigsaw.
- **Dungeons and Taverns** uses `nova_structures:shrine/waystone/waystone`, which 11 shrine entry pieces reference.
- **Trek** has eight pools under `trek:village/waystone/*` (21 town centers reference seven; none references `swamp`).
  They place Waystones' `waystones:village/*` plaza templates and are not governed by Waystones' `spawnInVillages`
  config. The patch repoints each pool to `lampas:village/waystone_plaza/common` or
  `lampas:village/waystone_plaza/desert`, which this mod ships as copies of Waystones 26.2.0.13's templates with the
  two waystone blocks set to air. The plaza is meant to generate as before (Trek's processors still apply) with
  nothing on its center. Waystones skips a `village/*/waystone` piece that is within 100 blocks of one placed earlier (`SinglePoolElementMixin`, which matches on the template path); the repointed plaza no longer matches, so it is placed in every Trek town center that has room for it. The templates are always present in the mod's data but only referenced when the Trek patch applies.

Each Structory and Dungeons replacement is the upstream pool with its single element replaced by `minecraft:empty_pool_element`; `name`
and `fallback` are unchanged. `JigsawPlacement` skips the empty element without the "Empty or non-existent pool"
warning that a zero-size pool logs, and the jigsaw keeps its `final_state`.

Each patch is gated on the exact mod version and the upstream SHA-256. Any other version of these mods keeps its
upstream pools and logs a WARN.

Structures that start generating after the update change. Waystones stay in existing chunks, and a structure whose start was computed before the update keeps its stored waystone piece and still places it when its remaining chunks generate.

Unit tests in `WaystonePoolPatchTest` cover the version and SHA-256 gate, the WARN paths, the replacement contents and the
plaza templates. `tools/waystone-structures-probe` (15 Nov 2026, disposable flat-world dedicated server, seed 1, production jars, lampas2-overrides 1.0.19) placed each of the 21 Structory: Towers structures, 12 Dungeons and Taverns shrine structures and 8 Trek villages three times through the `/place structure` code path. Without this mod, 80 of 120 valid placements held Waystones blocks (160 blocks); with it, none did, all 16 `Applied` lines were logged, and the six Trek village types that placed a waystone plaza in the baseline (cherry, desert, plains, savanna, snowy, taiga) each placed the `lampas:village/waystone_plaza` piece in all three attempts with no template load error. Not covered: `nova_structures:shrine_tower` (invalid placement in the flat world in both runs), `trek:village/swamp_vanilla` (no waystone or plaza piece in either run), natural generation in real terrain and biomes, and how the structures look, which no client has checked.

## Virtual Resource & Datapack Patches

Minecraft 26.2 enforces strict pack format metadata checks via `PackMetadataSection` and `PackFormat`.
Several mods bundle data or built-in datapacks with malformed `pack.mcmeta` files (such as declaring
format ranges without `supported_formats`, or specifying obsolete maximum format versions like 81 instead of 107), malformed JSON files, or invalid values in worldgen data.

Lampas2 Overrides implements a low-overhead runtime virtual patch system (`ResourcePatchResolver`) that intercepts
mod resource streams. Each patch is strictly version-gated and SHA-256 fingerprinted: if an upstream mod updates
or fixes the bug, the patch fails closed and leaves the upstream resource untouched.

Patched mods and resources:

1. **Formations Overworld (1.0.5+c)**:
   - **Defect**: Root `pack.mcmeta` is missing `supported_formats`.
   - **Fix**: Virtually replaces `pack.mcmeta` with valid `supported_formats: [48, 107]`. Its audited loot tables contain no exact `minecraft:chain` item reference, so no loot table is replaced.
   - **Evidence**: Candidate artifact identity and resource hashes are recorded in [`docs/evidence/formations-overworld-1.0.5c.json`](docs/evidence/formations-overworld-1.0.5c.json).
2. **Grim Kingdoms Lost Structures Ruins (2.0.3)**:
   - **Defect**: Missing `supported_formats` in root `pack.mcmeta`.
   - **Fix**: Virtually replaces `pack.mcmeta` with valid `supported_formats: [48, 107]`. Zero-level enchantments in ten structure templates are repaired separately; see [Grim Kingdoms 2.0.3 zero-level enchantments](#grim-kingdoms-203-zero-level-enchantments).
3. **Pyrite (0.19.2+26.2)**:
   - **Defect**: All four built-in datapacks (`pyrite_azalea`, `pyrite_crafting_tables`, `pyrite_mushrooms`, and `pyrite_oddities`) declare `max_format: 81` in `pack.mcmeta`. In MC 26.2 (which requires format up to 107), Minecraft flags the datapacks as incompatible or fails to load them.
   - **Fix**: Replaces `pack.mcmeta` across all 4 built-in packs with `supported_formats: [48, 107]` and `max_format: 107`.
4. **Easter's Delight (1.3.1)**:
   - **Defect**: Built-in recipe override datapack `resourcepacks/farmersdelight_overrides/pack.mcmeta` is missing `supported_formats`.
   - **Fix**: Replaces `pack.mcmeta` with valid `supported_formats: [48, 107]`.
5. **Wilder Wild (4.3)**: The stone-pool radius repair is described in [Wilder Wild stone pool](#wilder-wild-stone-pool).
6. **Rogues (3.1.3.003+26.2)**: The Sharpness replacement is described in [Rogues Sharpness](#rogues-sharpness).
7. **RPG Series spells**: 77 spell files across seven jars, described in [RPG Series spell patches](#rpg-series-spell-patches).
8. **Paladins and Rogues (3.1.3.003+26.2) aeternium weapons**:
   - **Defect**: The BetterEnd-gated recipes for the aeternium claymore, great hammer and mace (Paladins) and dagger,
     double axe, glaive and sickle (Rogues) write the handle key as `["#c:wood_sticks", "minecraft:stick"]`. A 26.2
     ingredient list holds item ids only, so the server logs `Not a valid resource location: #c:wood_sticks` and drops
     all seven recipes. The kite shield has no stick and loads.
   - **Fix**: Each replacement is the upstream file with that key set to `"minecraft:stick"`, as upstream 3.1.4.1+26.3
     does; the `betterend` load condition is unchanged. Crafting in-game is unverified.
9. **Waystone template pools (Structory: Towers 1.0.17, Dungeons and Taverns 5.3.2, Trek B0.6.2)**: The 16 waystone pools are changed. Structory and Dungeons pools become empty pools; Trek's are repointed to plaza
   templates without the waystone. See [Waystone-free structures](#waystone-free-structures).
10. **Spanish Delight Refabricated (26.2-1.0.11)**: The wild crop substrate repair is described in [Spanish Delight wild crops](#spanish-delight-wild-crops).
11. **Ender Zoology (any version; audited on 26.2.0)**: Caps `enderzoology:repellent` to `max_level: 1` via an ungated JSON transform; see [Ender Zoology Repellent](#ender-zoology-repellent).

A registered patch whose mod is installed at a different version is skipped with a WARN naming both
versions, as a changed SHA-256 is. Fabric Loader reports versions without leading zeros in numeric
components (Rogues `3.1.3.003+26.2` appears as `3.1.3.3+26.2` in the mod list); registered versions are
compared in that form, so register the version the upstream `fabric.mod.json` declares.

The resource hooks on Fabric's `ModNioPackResources` see every resource of every mod pack on each reload. A mod with no
registered patch, for any version, returns from all four hooks before any path or registry work, so only the 17 patched
mods pay for the version and path lookup. Adding a patch for a new mod ID needs nothing else: registering it adds the ID.

Moog's Voyager Structures 5.2.1 and Moog's Nether Structures 3.2.2 both declare
`supported_formats: [48, 129]` upstream; both cover 26.2's data format 107.1, so neither needs a virtual patch. Better Lib 2.1.2 (and 2.1.3) fixed its POI tag
upstream and needs no virtual patch.

## Lootr ↔ Fast Item Frames

Fast Item Frames normally converts vanilla item-frame entities into block entities, but does not
recognize Lootr's custom `lootr:item_frame` entity. This bridge adds that entity type to the
conversion set and transfers its UUID, reference inventory and opened state into the resulting Fast
Item Frames block entity. The converted frame continues to use Lootr's per-player inventory,
protection, advancement and refresh behavior instead of becoming a shared vanilla item frame.

The common hooks run on the server and the renderer hooks run on the client, so the mod must be
installed on both sides when this feature is used. Lootr and Fast Item Frames remain optional; the
bridge is not applied unless both are present.

Live testing confirmed conversion, per-player looting and Lootr refresh behavior. Once a player
takes their item, the converted frame renders empty for that player; refreshing it through Lootr
repopulates it, and its Lootr identity and properties remain intact.

The bridge is compiled against Lootr 1.24.41.124 and Puzzles Lib 26.2.5. Converted frames delegate Lootr's random
tick-scheduling offset to their existing per-instance state, so the value remains stable while the
frame instance is live.

## Figura chat heads

Chatting draws a chat head from the player's skin texture, so someone wearing a Figura avatar shows
up in chat as their vanilla face rather than the character everyone can see in the world. Figura
already substitutes its avatars for skin faces in the tab list and the permissions screen, through
`Avatar#renderPortrait`; this extends the same treatment to chat, so a chat head matches the face
Figura draws everywhere else.

The bridge intercepts `ChatHeads.draw` and its `drawFace` calls, using the `PlayerInfo` supplied
for that draw. This covers Chatting's cached texture and skin fallback paths. Shadow and main
face calls share one scope, which ends even if drawing throws. Players without an avatar keep
their skin face.

Activation requires Figura and Chatting. There is no Chatting version or artifact-hash gate.
The required draw and detect descriptors were inspected in Chatting 3.2.5 with `javap` on 2026-11-01, re-confirmed in Chatting 3.2.8+26.2 on 2026-12-09, and updated for Chatting 3.2.11+26.2 (`detect(ClientPacketListener, String)`) on 2026-12-25; a changed target causes a clear
mixin failure at startup. Authenticated avatar rendering still requires a live client check.

Chatting's sender detector is also enhanced with `ChatPlayerResolver` to associate multi-word,
formatted, or custom TAB display names (e.g. from CustomName or server prefixes such as
`The Administrator` or `[Admin] The Administrator`) with their authentic `PlayerInfo`. Display names
are used strictly to discover the player; the player's real UUID remains the identity for Figura avatar
lookups and permissions.

Chat screenshots pick it up too, since they resolve the head owner the same way.

## Figura avatars under Punchy! Moves

Punchy! Moves lays the player flat for elytra flight and swimming by rotating the player model's root part, and
switches off vanilla's matching tilt in `AvatarRenderer#setupRotations`. Figura draws an avatar from the PoseStack
`LivingEntityRenderer#submit` holds after `setupAnim` and copies the head, body, arm and leg poses, but not the root
part they hang from, so an avatar stood upright while gliding and swimming.

`AvatarRootPoseMixin` wraps Figura's `Avatar#render` for players: it pushes the PoseStack, applies the player model's
`root().translateAndRotate`, as vanilla does before drawing the model's children, and pops it on return. With the root
at rest the transform is the identity, so avatars render as before when Punchy! Moves leaves the root alone.

Activation requires Figura and Punchy! Moves; there is no version gate. The `Avatar#render` descriptor was checked with
`javap` against Figura build 06d4c4a8 (pack 2.6.96), and a changed descriptor fails at startup. A client gametest
(Punchy! Moves 1.0.4, Fluid & Foolish 1.0.1, Figura and a local avatar that hides the vanilla model) showed the
avatar upright while gliding and swimming without the mixin and lying flat with it; standing was unchanged. With Punchy!
Moves 1.0.5, which brings back vanilla's elytra pitch, the avatar still stood upright without the mixin and followed the
vanilla model's glide angle with it.

## Punchy! Moves update check

Punchy! Moves' client entrypoint calls `UpdateNotification#initialize`, which starts a background request to
`api.modrinth.com` on every launch. When Modrinth lists a newer release it draws a clickable toast linking to the project
page on every screen. Punchy! Moves has no setting for either. The pack pins the version, so `UpdateNotificationMixin`
cancels `initialize` before the request starts; with no result, the toast never draws.

Activation requires Punchy! Moves; there is no version gate. The `initialize(String, String, String)` descriptor was
checked with `javap` in Punchy! Moves 1.0.4 and 1.0.5, and a changed descriptor fails at startup. Punchy! (first person)
3.1a and 3.1b make no update request, so nothing is needed for it.

## WalksyLib update check

WalksyLib checks Modrinth for newer releases of itself and of every Walksy mod, shows a toast for each and offers to
download the new jar into `mods/`, which would replace the version the pack pins. Its "Notify For New Updates" option
(Appearance > Notifications) turns this off, but WalksyLib 2.0.10 stores Appearance in a per-user file outside the
instance: `%APPDATA%\WalksyLib\walksylib.json` on Windows, `~/Library/Application Support/WalksyLib/` on macOS and
`$XDG_CONFIG_HOME/walksylib/` or `~/.config/walksylib/` elsewhere. It imports the instance's
`config/WalksyLib/walksylib.json` (`Config#importSeed`) only when that file has no Appearance section, so the pack's seed
has no effect for anyone who has run WalksyLib before, in any instance.

`WalksyLibMixin` replaces the value of the `AppearanceConfig#checksForUpdates` call inside `WalksyLib#applyUpdateChecks`
with false (`@ModifyExpressionValue`). `applyUpdateChecks` then takes WalksyLib's own "off" branch,
`ModUpdates#stopChecking`, so neither the update check nor the startup changelog request starts. The getter itself is
left alone: `AppearanceConfig#config` also passes it as the option's getter, which WalksyLib's screen shows and its
serializer writes back to the per-user file on every save (at the latest when the game closes). Overriding the getter
would turn the option off in the player's other instances too. The option keeps its stored value and its screen toggle,
and has no effect in Lampas. The changelog pane still fetches the WalksyLib changelog when a player opens it or clicks
its refresh or "Try Again" button; that request shows no toast.

Activation requires WalksyLib; there is no version gate. `WalksyLibUpdatesContractTest` reads WalksyLib 2.0.10+26.2 (the
pack's build). It checks that `applyUpdateChecks` reads the option exactly once and that its false branch calls
`stopChecking`, and it pins every caller and method reference of the option getter, `ModUpdates#checkAll`,
`ModUpdate#check` and `Changelog#ensureLoaded`/`refresh`. A new caller fails the test, and a changed target fails at
startup.

## BetterEnd weapon knockback

BetterEnd 26.201.7's `LivingEntityMixin#be_increaseKnockback` is a `@ModifyArg` on the `knockback` call in
`LivingEntity#dealDefaultKnockback`, the 0.4 base knockback every hurt deals. It adds the amount of the last
`minecraft:attack_knockback` modifier on the attacker's main-hand item, whatever the item. Apotheosis affixes and gems
reach that modifier list through Apothic Attributes, so a Forceful or Tyrannical weapon pushed harder on every hit, at full
value (vanilla halves Attack Knockback) and around Apothic Attributes' "Max Melee Knockback" cap, which applies to
`LivingEntity#getKnockback`. A BetterEnd hammer's own Attack Knockback was counted twice: once here and once in
`getKnockback`. The addition also applied to spell and projectile damage while the attacker held such a weapon.

`BetterEndKnockbackMixin` uses MixinSquared's `@TargetHandler` to inject at the head of BetterEnd's merged handler and
return the argument it received, so the base knockback is what vanilla (or any mod before BetterEnd) passes, and the
weapon's knockback counts once, through `getKnockback`. BetterEnd's other injections in that mixin (its attributes,
effects and `hurtServer` hook) are untouched. The mixin has priority 1500, after BetterEnd's 200, which MixinSquared needs
to find the merged handler.

Gated on the exact BetterEnd version 26.201.7; another version logs a WARN and is left alone. Common-side: the
knockback is dealt on the server. `BetterEndKnockbackContractTest` reads the pinned jar: the handler's name, descriptor,
`@ModifyArg` target and argument, that it still reads the main-hand item's knockback, that the mixin is in BetterEnd's
common mixin config, and that this mixin's priority is above BetterEnd's.

## BetterNether Naga projectile attributes

BetterNether 26.201.7 implements `betternether:naga_projectile` (`EntityNagaProjectile`) as a subclass of `Mob`
(`LivingEntity`), so projectile collision checks treat it as a living target. While BetterNether registers its six regular
mobs through `FabricDefaultAttributeRegistry.register`, `NetherEntities#register` registers `naga_projectile` through a
separate `NetherEntities#registerEntity` helper that puts `Mob.createMobAttributes().build()` into a private
`NetherEntities.ATTRIBUTES` map and intercepts `DefaultAttributes#getSupplier` at HEAD via `DefaultAttributeRegistryMixin`.
Because that supplier never enters `DefaultAttributes.SUPPLIERS`, `FabricDefaultAttributeRegistry.MODIFY` callbacks (such
as Apothic Attributes and Apothic Enchanting) never run on `betternether:naga_projectile`, crashing the server with
`IllegalArgumentException: Can't find attribute apothic_attributes:dodge_chance` when another projectile (such as a Ghast
fireball) collides with a Naga projectile mid-air.

`NetherEntitiesMixin` redirects the `Map#put` inside `NetherEntities#registerEntity(String, EntityType, AttributeSupplier)`
to `FabricDefaultAttributeRegistry.register`, leaving `NetherEntities.ATTRIBUTES` empty so `DefaultAttributes` owns the
supplier and `FabricDefaultAttributeRegistry.MODIFY` adds every shared living-entity attribute to `betternether:naga_projectile`.
Common-side and gated on the exact BetterNether version 26.201.7 (another version logs a WARN and is left alone);
`BetterNetherAttributesContractTest` pins `EntityNagaProjectile`'s superclass, the `NetherEntities` registration chain,
`DefaultAttributeRegistryMixin`, and the redirect contract.

## Figura ↔ ReplayMod

### Why a bridge is needed

Figura avatars are fetched from Figura's own backend over a websocket, keyed by player UUID. Nothing
about them travels over the Minecraft protocol, so a ReplayMod recording — which is a capture of the
packet stream — contains no trace of them. Play such a replay back and the best Figura can do is ask
the backend what those players are wearing *right now*: wrong for anyone who has since changed
avatar, and nothing at all for players who went offline, deleted the avatar, or were wearing a local
one that was never uploaded.

The same is true of an avatar's *state*. A toggled animation is a Lua variable its owner flips with
a keybind and broadcasts with `pings.setSomething(state)`; the broadcast goes over the backend, so
without the pings every avatar plays back with every toggle off.

Two further problems only show up when exporting video, and both make avatars look broken rather
than absent:

- Figura advances Blockbench animations off the wall clock. An export renders frames at whatever
  rate the machine manages, not at real time, so animations run at whatever ratio those two happen
  to differ by — frequently 10× or worse. The same applies, less dramatically, to watching a replay
  at anything other than 1× speed.
- Figura applies and clears animation transforms in `Minecraft#runTick`. ReplayMod's export pipeline
  drives `Minecraft#tick` and the world renderer directly and never enters `runTick`, so exported
  footage shows every avatar frozen in whatever pose it held when rendering started.

### What it does

| | |
|---|---|
| **While recording** | Watches the tab list and copies each player's avatar into the `.mcpr` as it is seen. Blobs are keyed by content hash, so players sharing an avatar cost one copy, and a player swapping avatars mid-recording is recorded as a change with a timestamp. Serialisation and archive writes happen off-thread. |
| **Script state** | Records the pings that carry it. `Avatar#runPing` is where received pings and the owner's own both land, so recording there captures exactly what the recording client was rendering. |
| **While watching** | Applies the recorded avatars for the current point in the replay and suppresses Figura's backend fetch for those players, so a recorded avatar cannot be replaced by a current one. Replays play back with no network connection at all. Pings fire as their timestamps pass. |
| **Animation timing** | Replaces Figura's animation clock with one derived from the replay's own timeline for as long as a replay is open, so animations track playback speed, stop when playback is paused, and advance one video frame at a time during an export. |
| **Video export** | Drives Figura's animation apply/clear once per exported frame — once per *frame*, not once per view, so cubic and stereoscopic exports do not advance animations several times over. |
| **Post-processing** | Carries the data into the files ReplayMod's cut/split pass produces. That pass copies only metadata, markers, mod info and resource packs into its fresh output files, and it runs on most recordings — ReplayMod writes a `_RM_START_CUT`/`_RM_SPLIT` pair whenever you stop recording by hand — so without this almost every replay would come out empty. |
| **On close** | Hands every player it touched back to Figura, restoring the local avatar you had loaded before opening the replay. |

Storage layout inside the `.mcpr`:

```
figura/index.json           changes as [{time, uuid, hash}], time in ms into the recording
figura/avatars/<hash>.nbt   gzipped avatar data, one entry per distinct avatar
figura/pings.bin            (time, uuid, pingId, payload) records, in order
```

A player's *first* recorded avatar applies from the start of the replay regardless of its timestamp.
That timestamp records when the recording client finished downloading the avatar, not when the
player put it on, so honouring it literally would leave players briefly vanilla-skinned for reasons
that have nothing to do with what was recorded.

### Known limitations

- **Change timestamps are not remapped across cuts and splits.** The data is carried into
  post-processed replays, but the times in the index still refer to the original recording. Because
  a player's first avatar applies from the start regardless, this is invisible unless someone
  changed avatar mid-recording *and* the replay was cut or split — in which case that switch can
  land early or late. Remapping properly means reproducing ReplayMod's internal cut/split state
  machine, which is not worth the risk of putting avatars at confidently wrong times.
- **Seeking backwards restarts the avatar scripts.** Lua state cannot be rewound, so a backward seek
  reloads every avatar and re-runs its pings from the beginning. That is exact below 2000 pings; past
  it the oldest are skipped, which is invisible for the usual `pings.setX(state)` shape — a later
  ping overwrites what a skipped one would have set — but can lose state for a ping that flips a
  value rather than setting it. Ping replay also waits (up to 10s) for scripts to finish loading,
  since Figura silently drops pings aimed at an unloaded script.
- **Avatars are not host-mode during playback.** Figura decides `isHost` from the local player UUID,
  which during a replay is ReplayMod's camera entity. Avatars that gate visuals on `host:isHost()`
  therefore render the way other players saw them, not the way the recorder did. This also means a
  replayed avatar's script cannot send chat, set the clipboard, or react to keybinds — which is why
  it has been left as is.
- **`client:getSystemTime()` still returns real time.** Scripts that animate off it drift during an
  export. Only `TimeController`, which drives Blockbench animations, is switched to the replay clock.

## Installing

Requires Minecraft 26.2, Fabric Loader 0.19.3+ and Java 25. Each feature additionally needs the
mods it bridges; anything absent simply switches that feature off. Drop the jar
from [Releases](https://github.com/justbecauseph/lampas2-overrides/releases) — or from the `build`
workflow's artifacts — into your `mods` folder.

## Building

```bash
./gradlew build          # jar lands in build/libs/
./gradlew test -PserverModsDir=../lampas-server-fabric/mods   # adds checks against the deployed RPG Series jars
./gradlew runGameTest    # crowd-control immunity and thrown-trident crit GameTests on a headless server with real Spell Engine, Spell Power, Rogues and Critical Strike; check and build run it too
./gradlew runClient      # dev client; put figura + replaymod jars in run/mods/ first
```

Neither Figura nor ReplayMod is a build dependency. The optional Lootr and Fast Item Frames bridge
uses compile-only artifacts for Lootr, Fast Item Frames, Puzzles Lib and Fabric API; none are bundled
into this mod. See [CLAUDE.md](CLAUDE.md) for how the bridges are structured and how changes get
verified.

### Trinkets entity schema repair (common-side)

The `trinkets_updated` 4.1.1+26.2 V1460 schema repair is gated on the exact version and V1460 class
SHA-256. Upstream's shape still drops modern flat slot inventories and unrelated Cardinal components during
typed round trips. The repair preserves grouped legacy slots, flat `Items`/`cosmetic` slots, unknown data,
and sibling components while retaining the vanilla tail responsible for item migration. It fails closed on
version, class-hash, or schema mismatch. See [the repair evidence and verification limits](docs/trinkets-dfu-repair.md).

## Bee and spawner structure DFU validation

Phase 2B validates the exact Trek and Stoneholm runtime fixtures that previously produced bee and spawner decode failures. That run used the removed Trinkets 4.1.0 repair profile, so the fixtures still need re-validation with 4.1.1. The complete fixture provenance, hashes, coordinates, and vanilla-reference comparisons are recorded in [docs/bee-spawner-dfu-validation.md](docs/bee-spawner-dfu-validation.md) and [docs/evidence/phase2b-bees-spawner.json](docs/evidence/phase2b-bees-spawner.json).

## Grim Kingdoms 2.0.3 zero-level enchantments

The virtual resource patcher repairs 10 audited Grim Kingdoms structure templates, removing
32 zero-level enchantment entries from their item components. This includes the "way of the
fisherman" rods and affected wooden hoes. Minecraft 26.2 requires serialized enchantment
levels in 1..255. Positive levels, names, lore, attributes, inventory slots, entities, blocks,
and DataVersion remain unchanged; vanilla STRUCTURE DFU still performs schema migration.

Each replacement requires mod ID `mr_grim_kingdomsloststructuresruins`, version `2.0.3`,
and the exact original resource SHA-256. Missing/unreadable or changed originals are not patched.
The source JAR is never modified. Resource hashes and all removed NBT paths are recorded in
`docs/evidence/grim-zero-enchantments.json`. Reproduce or verify against the audited JAR with
Python and `nbtlib==2.0.4`:

```text
python tools/repair_grim_zero_enchantments.py <grim-kingdoms-2.0.3.jar>
```

Add `--write` to regenerate the replacement assets and evidence. Gradle tests independently
read original and replacement fixtures with Minecraft NbtIo and compare complete NBT after
only the recorded zero-level removals, alongside version/hash/missing-resource gate tests.
Automated tests and packaging are verified; live structure placement remains unverified.
This prevents malformed items in subsequently loaded templates; it does not restore items
already lost from saved chests. Deployment is a separate step.

## Cluttered hand-drill safety and chair lifecycle

When `cluttered` (Unofficial Fabric Port, audited on `3.0.3-26.2.x-0.1.2-fabric-unofficial`, Modrinth
`lkSv4ZVS` version `7aLjdFVC`) is installed, `lampas2-overrides.cluttered.mixins.json` applies five
common-side mixins:

1. **`HandDrillItem` and `GarlandBlock` guards (`HandDrillItemMixin`, `GarlandBlockMixin`):** Upstream calls
   `Level#setBlock` directly without permission or block-type checks. Both mixins enforce `Player#mayBuild`,
   `Level#mayInteract`, `Player#mayUseItemAt`, and `destroySpeed >= 0`. `HandDrillItemMixin` also blocks
   crouch-rotation on doors, `DOUBLE_BLOCK_HALF` / `BED_PART` multi-part blocks, attached/big-dripleaf stems,
   extended/head/moving pistons, and non-Cluttered block entities, and skips `FACING`/`HORIZONTAL_FACING`
   candidates that fail `BlockState#canSurvive`.
2. **`ChairEntity` persistence, relog occupancy, and orphan cleanup (`ChairEntityMixin`):** Defaults
   `CHAIR_POS` to `null` instead of `(0, 0, 0)`, persists `CHAIR_POS` across reloads (`lampas2_chair_x/y/z`,
   also reading `chair_x/y/z`, with a `Math.floor(getY() + 0.625)` nearby-chair fallback), cancels
   `clearChair()` on the client or when another seated `ChairEntity` owns the chair, re-marks `OCCUPIED=true`
   on relog (both halves on `ArmchairBlock`) while ejecting lower-priority duplicate seats, and discards
   unseated or broken chairs once `tickCount >= 2`.
3. **`ChairBlock`, `MultiblockChair`, and `ArmchairBlock` occupancy and removal (`ChairBlockMixin`,
   `ArmchairBlockMixin`):** Clears stale `OCCUPIED=true` on right-click (checking both halves on
   `ArmchairBlock`) using exact `chairPos` matching, and replaces `affectNeighborsAfterRemoval`'s block-only
   AABB search with an exact `chairPos`-filtered `inflate(0.0, 1.5, 0.0)` search covering both halves on
   `ArmchairBlock`.

Verified by `ClutteredContractTest` (ASM contract against the pinned JAR) and `ClutteredGameTests`
(headless server GameTest with the real Cluttered JAR).

## Umbrellas unloaded-chunk guard

Umbrellas **1.4.4** (`umbrellas`, shipped as `umbrellas-1.4.4+26.2+A.jar`) hooks `Level#canSeeSky(BlockPos)` via
`UmbrellaSkylightMixin` and calls `UmbrellaUtils#isUnderUmbrella`, which loops over a 5×11×5 volume (275 block
positions) calling `Level#getBlockEntity(BlockPos)` without checking whether each position's chunk is loaded. Near
unloaded or still-generating chunk edges, `Level#getBlockEntity` calls `Level#getChunkAt` →
`ServerChunkCache#getChunkBlocking` (`managedBlock`), synchronously stalling the server thread. The sibling methods
`UmbrellaUtils#getShelteredHeight` (3×12×3 `Level#getBlockEntity` loop) and `UmbrellaUtils#getHeightInSmoke` (vertical
`Level#getBlockState` loop along one chunk column) share the same unguarded pattern.

The common-side `UmbrellasMixinPlugin` applies `UmbrellaUtilsMixin` only when `umbrellas` is installed at declared
version `1.4.4` (any other version logs a `WARN` and stays unpatched; an absent mod is silent):

- Wraps `Level#getBlockEntity(BlockPos)` in both `isUnderUmbrella` and `getShelteredHeight` via `@WrapOperation`,
  returning `null` whenever `!level.isInValidBounds(pos)` or `level.getChunkSource().getChunkNow(chunkX, chunkZ) == null`.
- Injects at `@At("HEAD")` of `getHeightInSmoke(Level, BlockPos, int, boolean)` and returns `-1` whenever the horizontal
  chunk column `(chunkX, chunkZ)` is invalid or `getChunkNow(chunkX, chunkZ) == null` (leaving vertical build-height
  checks to `Level#getBlockState` so entities gliding above max build height over a campfire in a loaded chunk still
  receive smoke boosting).

Using `ChunkSource#getChunkNow(int, int)` instead of `Level#isLoaded` / `ChunkSource#hasChunk` avoids blocking even when
a `ChunkHolder` already holds a `FULL` ticket while async chunk loading or generation is still in flight. Loaded chunks
retain normal umbrella shelter and smoke-boost behavior.

Verified by `UmbrellasContractTest` (ASM bytecode contract against the pinned `Z8GYHxx5` JAR) and `UmbrellasGameTests`
(headless server GameTest with the real Umbrellas `1.4.4` and PneumonoCore `1.3.1` JARs). Live production server
telemetry under player movement near chunk edges remains to be confirmed after deployment.

## PvP Toggle and Spell Engine hostile `OwnableEntity` fixes

In Minecraft 26.2, `Vex` (and Illager Invasion's `Surrendered extends Vex`) implements `OwnableEntity` with its
summoning `Mob` (Evoker/Invoker) as owner and retains a non-null `ownerReference` after the summoner dies:

- **`pvptoggle` (`PvPToggleCoreMixin`):** `PvPToggleCore#isNotValidTameable` checks only `entity instanceof
  OwnableEntity`, `getOwnerReference() != null`, and `attacker == getOwner()`, blocking attacks on Vexes when PvP is
  off and combat-flagging attackers when PvP is on. The HEAD inject returns `true` for any `Enemy` or any
  `OwnableEntity` whose resolved owner is non-null and not a `Player`, keeping offline players' tamed pets protected.
- **`spellrelations` (`EntityRelationsMixin`):** `EntityRelations#getRelation` falls back to
  `player_relation_to_absent_owner_pets` (`FRIENDLY`) when an `OwnableEntity` has a non-null owner UUID and a `null`
  resolved owner. Wrapping `EntityRelations#ownerUuid` to return `null` for `Enemy` instances keeps orphaned Vexes and
  Surrendered `HOSTILE` while preserving absent-owner `FRIENDLY` protection for non-`Enemy` player pets.

Verified by `PvPToggleContractTest`, `SpellRelationsContractTest`, and `PvPToggleVexGameTests`.
