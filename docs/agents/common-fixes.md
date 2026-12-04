# Common-side fixes

These must also run on a dedicated server. Datapack replacements, resource patches, Lootr, Custom Name
and RPG spells have their own files.

## Better Lib demo villager (`betterlib`)

Gate: Better Lib present. Better Lib 2.1.2 (and 2.1.3, checked 2026-11-01) fixed its ZIP filesystem
startup and POI tag defects upstream, but still bundles `data/better_lib/villagers/andesite_worker.json`
and runs `registerJsonVillagers()`, registering `better_lib:andesite_worker` into
`POINT_OF_INTEREST_TYPE` and `VILLAGER_PROFESSION`. With Better Lib on a dedicated server (e.g. required by
Underground Village) and clients lacking it, Fabric Registry Sync aborts with `RemapException`. The mixin
cancels `CommonClass.registerJsonVillagers()`.

## Additional Lanterns 1.1.2 (`additionallanterns`)

`VanillaLanternEvents.handleLanternRedstone` calls `Level#getBlockState` on every neighbor update; at
chunk boundaries that makes `ServerChunkCache` synchronously load or generate the adjacent unloaded chunk
on the server thread. The mixin checks `ServerChunkCache#hasChunk` first; loaded-chunk lantern conversion
is unaffected.

## Mob Filter (`mobfilter`)

Gate: Mob Filter present, any version. The bytecode contract is pinned to and reviewed on 0.28.1+26.2;
other releases activate but are not claimed as inspected or tested. Required injections deliberately
fail startup if a call site moves or disappears.

- **Worldgen rejection must not call `Entity.remove()`.** In 0.28.1+26.2 the
  `WorldGenRegion_addFreshEntity` callback has not admitted the entity to the world, so its
  `CallbackInfoReturnable#setReturnValue(false)` already vetoes it. Removing a LivingEntity from a C2ME
  worldgen worker can run dismount collision resolution, which asks Lithium for chunks and can
  synchronously join the server thread on the same chunk whose `FEATURES` stage that worker owns
  (deadlock). The mixin suppresses only that worldgen call; `ServerLevel_addFreshEntity` keeps its normal
  removal path.
- **Dimension context.** `WorldgenThreadSpawnAttempt.getDimensionId()` returns `null`, and `DimensionCheck`
  treats `null` as matching every rule. Wrapping `WorldGenRegion_addFreshEntity` scopes the region level's
  dimension in `WorldgenDimensionContext` (thread-local), and an inject into
  `WorldgenThreadSpawnAttempt#getDimensionId` returns it.

Verify: dedicated-server startup succeeds and, once an entity-add or worldgen path loads the targets,
`MixinServiceMixin` and `WorldgenThreadSpawnAttemptMixin` apply with no injection failure. Live
regression: resume Chunky with the original C2ME/Lithium configuration through chunk `[-49, 82]`
(about `X -776`, `Z 1320`) and confirm it reaches `FULL` without the old `Sync load chunk [-49, 82]`
watchdog stall; let generation continue well past that window while watching watchdog, C2ME sync-load,
Mob Filter and mixin logs. Disallowed worldgen mobs stay absent, dimension-scoped rules (e.g. Aria) apply
only to their dimensions, and allowed mobs (Overworld village villagers, iron golems, cats) generate
normally.

## Magic Vibe Decorations ticks (`magicvibe`)

Gate: mod present, any version; WARNs on a version other than the inspected 3.0.1. A HEAD inject on
`BlockStateBase#tick` cancels scheduled ticks for the whole `magic_vibe_decorations` namespace.

- A later release that adds a block extending a vanilla ticking block (a button, a falling block) or uses a
  scheduled tick for something functional would break silently. On an update, bump
  `magic_vibe_decorations_version` and rerun `MagicVibeTicksContractTest` and the GameTest.
- The cancel also skips other mods' hooks inside `BlockStateBase#tick` for these blocks (FrozenLib's
  `BlockTickEvents`; Wilder Wild registers only vanilla blocks there).
- A cancelled tick is not requeued, so removing the fix does not wake existing crystals: each must be
  broken and placed again.

Verify: startup logs `Disabled scheduled block ticks for Magic Vibe Decorations <version>`, and
`BlockStateTickMixin` applies into `net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase`.
`MagicVibeTicksGameTests` covers the behaviour.

## IllagerBlabber 1.1.0 registry leak (`illagerblabber`)

Gate: exact mod ID, version `1.1.0` and full JAR SHA-256 from the sole PATH origin. The plugin, profile
and entrypoint name no vendor class, and the entrypoint returns before touching accessors when the gate
fails. State is in memory only, so the fix is safe to add to or remove from an existing world. Evidence:
`docs/evidence/illagerblabber-registry.json`.

- **`IllagerVoiceRegistry` never forgets an illager.** Its static UUID-keyed `ConcurrentHashMap`s
  (`voiceManagers`, `hadTargetLastTick`, `victoryTimers`, `combatDebounceTimers`, `lastProcessedTick`,
  `lastPillagerTargets`, `lastVindicatorTargets`, `lastEvokerTargets`) have no lifecycle cleanup, and each
  `IllagerVoiceManager` holds its `AbstractIllager`, so every illager that ever ticked stays reachable. A
  dimension change keeps the UUID, so the new copy reuses the manager holding the removed old copy and
  voices it at the old position.
- Vendor `RaiderMixin` calls `updateIllager` from `Raider.aiStep` TAIL on the server only; that method
  interns and locks the UUID string and writes `lastProcessedTick` every tick, and its "already processed"
  guard cannot fire because `currentGameTick` advances per call.
- The fix cancels `updateIllager` at HEAD, reuses a manager only when its `illager` is the same instance
  (identity, not UUID), otherwise clears the UUID from every per-entity map and creates a manager, then
  calls `update()` and the shadowed `updateIllagerState`. `IllagerBlabberFixes` clears on `ENTITY_UNLOAD`
  only when no manager exists or the manager holds the unloading instance, and clears everything on
  `SERVER_STOPPED`. The vendor INFO logs in the manager constructor, `update()` and `updateIllagerState`
  are redirected to DEBUG.
- When measuring heap retention, vanilla `EntityTickList.passive` keeps entities removed mid-tick reachable
  until the next mid-tick add or remove; force such churn before counting, as
  `tools/illagerblabber-probe/run.py` does.

## Wilder Delights tab icon (`wilderdelights`)

Gate: Wilder Delights 1.0.0-26.2 exactly. Registered common-side because it targets Wilder Delights' main
entrypoint class, though only the client runs the icon supplier.

- Wilder Delights reads `WWItems.SPLIT_COCONUT` as an `Item`; Wilder Wild 4.3 made it `DeferredItem<Item>`.
  Field references resolve lazily, so startup succeeds and the `NoSuchFieldError` fires only when
  `CreativeModeTab.getIconItem` first runs the icon supplier `lambda$onInitialize$0`. The mixin redirects
  that `GETSTATIC` to `BuiltInRegistries.ITEM.getValue(wilderwild:split_coconut)`, so the stale reference is
  never resolved.
- That is the only runtime reference into Wilder Wild: `WDBlockTagsProvider` and `WDItemTagsProvider` read
  `WWBlockItemIds` hibiscus/prickly pear fields and `WWItemIds.PEELED_PRICKLY_PEAR` (seven fields), but only
  the `fabric-datagen` entrypoint loads them, and all seven keep
  their descriptors in Wilder Wild 4.3.3 (`javap`, 2 Nov 2026). A Wilder Delights build compiled against
  Wilder Wild 4.3 would not need the fix, and the exact-version gate drops it.

Verify (Wilder Delights, Wilder Wild 4.3.x, FrozenLib, Farmer's Delight Refabricated and DelightLib in
`run/mods/`): `WilderDelightsTabIconMixin` applies into `com.lilithelder.wilderdelights.WilderDelights`
before the title screen; in game, the Wilder Delights creative tab shows the split coconut icon without a
`NoSuchFieldError`.

## BetterEnd 26.201.6 knockback (`betterendknockback`)

Gate: BetterEnd 26.201.6 exactly; WARNs on any other version.

- BetterEnd's `LivingEntityMixin` (priority 200, common, no plugin) stores `source.getEntity()` at
  `hurtServer` HEAD (`be_hurt`), and `be_increaseKnockback` is a `@ModifyArg` on the
  `knockback(DDDLDamageSource;F)V` call in `dealDefaultKnockback` returning
  `0.4 + be_getKnockback(attacker.getMainHandItem())` — the amount of the last `ATTACK_KNOCKBACK` modifier
  from `ItemStack.forEachModifier(MAINHAND, …)`. Apothic Attributes' `ItemStackAttributeModifiersMixin`
  feeds Apotheosis affix and gem modifiers into that overload, so Forceful and Tyrannical counted there
  unhalved and outside Apothic Attributes' "Max Melee Knockback" cap on `getKnockback`.
- The fix cancels that handler only, with MixinSquared's `@TargetHandler(prefix = "modify")` at priority
  1500. A whole-mixin `MixinCanceller` would also drop BetterEnd's attributes, effect immunities and
  `be_hurt`. Re-audit `be_increaseKnockback` (`BetterEndKnockbackContractTest`) before widening the gate.

Verify: copy BetterEnd, BCLib, WorldWeaver and WunderLib into an empty folder and run
`./gradlew runGameTest` with `JAVA_TOOL_OPTIONS="-Dfabric.addMods=<folder> -Dmixin.debug.export=true"`.
Startup logs `Enabled the BetterEnd 26.201.6 knockback fix`; `build/run/gameTest/logs/debug.log` shows
`Mixing BetterEndKnockbackMixin ... into net.minecraft.world.entity.LivingEntity`; the exported
`build/run/gameTest/.mixin.out/class/net/minecraft/world/entity/LivingEntity.class` shows
`modify$…$betterend$be_increaseKnockback` calling `lampas2$keepBaseKnockback` first. Knockback in a real
hit is not covered by any test.

## Thrown-trident crits (`tridentcrits`)

Gate: Critical Strike present, any version; member contract pinned to 1.0.6+26.2.
`TridentCriticalStrikes` is the reflective bridge (throw snapshot, crit roll, damage source mark, crit FX).

- **Critical Strike never sees a thrown trident.** Its ranged crit is a `@WrapOperation` on the
  `hurtOrSimulate` call in `AbstractArrow.onHitEntity`; vanilla `ThrownTrident.onHitEntity` overrides that
  method and never calls super. `tridentcrits` wraps the trident's own call.
- **Crit stats are taken in `TridentItem.releaseUsing`, not at the hit.** By the hit the trident has left
  the hand, so reading the player then would drop the trident's own affixes, gems and enchantments.
  Equipment modifiers only change in `LivingEntity` ticks and releasing needs at least 10 ticks of
  charging, so at `releaseUsing` HEAD the trident's modifiers are on the player. The snapshot rides a
  thread-local from the `releaseUsing` wrap into the `ThrownTrident(Level, LivingEntity, ItemStack)`
  constructor, matched by thrower identity, and lives in an unsaved field.
- Critical Strike's attributes sit on a base of 100: chance is `(value - 100) / 100`, multiplier
  `value / 100`, with an innate `critical_strike:innate_bonus` of +0.05 and +0.5 (`add_multiplied_base`) on
  every player; the GameTest removes it to get exact values. Crits are player-only (`CriticalStriker` is
  mixed into `Player`).

Verify: startup logs `Enabled Critical Strike <version> crits for thrown tridents`; `ThrownTridentMixin` and
`TridentItemMixin` apply (`./gradlew runGameTest` writes both to `build/run/gameTest/logs/`); no `Critical
Strike member … unavailable` warning follows the first throw. In game, a trident with Critical Strike
chance enchanted crits with Critical Strike's sound.

## Trinkets V1460 DFU repair (`trinketsdatafix`)

A narrowly gated MixinExtras return-value hook on Minecraft 26.2 V1460 player/entity schema lambdas. It
repairs only the audited `trinkets_updated` 4.1.1+26.2 V1460 class, selected by exact version and class
SHA-256 (recorded in the compatibility manifest). The 4.1.1 shape needs flat-slot and unknown-entry
preservation and Cardinal sibling retention. It preserves vanilla DFU ownership and fails closed on absent
versions, hash mismatch, or unknown Product/Sum shape. See `docs/trinkets-dfu-repair.md`.

Verification needs pure shape/gate tests, the semantic DFU fixtures, and an exact deployed-pack runtime
run; until that runtime run passes, report the hook as pending. The headless probe passed on production
JAR `7efacfbb…` and, after the 4.1.0 profile was removed, on `53e278ad…`; the deployed-pack run has not been
done. Re-evaluate bees, spawners and block-attached entity reports after this repair
(`docs/bee-spawner-dfu-validation.md`).

## Retired: FrozenLib wind compatibility

FrozenLib 3.0 clears `loadedExtensions` during reset and Wilder Wild 4.3 applies cloud sync to its
existing extension; the unpatched isolated client no longer showed the old missing-extension window.
FrozenLib still mutates the singleton during worker decoding, so this does not prove general thread
safety. Do not restore the old shim without a new failure and exact artifact evidence. The probe and
`docs/wind-state.md` were removed after commit `d8d84f1`.
