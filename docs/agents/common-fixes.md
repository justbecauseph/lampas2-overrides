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

## Additional Lanterns 1.2.0 (`additionallanterns`)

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

## BetterEnd 26.201.7 knockback (`betterendknockback`)

Gate: BetterEnd 26.201.7 exactly; WARNs on any other version.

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
Startup logs `Enabled the BetterEnd 26.201.7 knockback fix`; `build/run/gameTest/logs/debug.log` shows
`Mixing BetterEndKnockbackMixin ... into net.minecraft.world.entity.LivingEntity`; the exported
`build/run/gameTest/.mixin.out/class/net/minecraft/world/entity/LivingEntity.class` shows
`modify$…$betterend$be_increaseKnockback` calling `lampas2$keepBaseKnockback` first. Knockback in a real
hit is not covered by any test.

## BetterNether 26.201.7 entity attributes (`betternetherattributes`)

Gate: BetterNether 26.201.7 exactly; WARNs on any other version.

- `EntityNagaProjectile` (`betternether:naga_projectile`) extends `net.minecraft.world.entity.Mob`
  (`LivingEntity`). Unlike BetterNether's six regular mobs, which call
  `FabricDefaultAttributeRegistry.register`, `NetherEntities.register()` calls
  `NetherEntities.registerEntity("naga_projectile", NAGA_PROJECTILE)` →
  `registerEntity(String, EntityType, AttributeSupplier)`, storing `Mob.createMobAttributes().build()` in
  BetterNether's private `NetherEntities.ATTRIBUTES` map while `DefaultAttributeRegistryMixin` short-circuits
  `DefaultAttributes#getSupplier` and `hasSupplier` at HEAD.
- Because `NetherEntities.ATTRIBUTES` never enters `DefaultAttributes.SUPPLIERS`,
  `FabricDefaultAttributeRegistry.MODIFY` listeners (`ApothicAttributesFabric`, `ApothicEnchantingFabric`)
  never modify `betternether:naga_projectile`. When another projectile (such as a Ghast `LargeFireball` or
  arrow) hits a Naga projectile mid-air, `PlaceboEvents.PROJECTILE_IMPACT` passes it as a `LivingEntity` to
  `ProjectileImpactEvents#dodgeProjectile`, which threw
  `IllegalArgumentException: Can't find attribute apothic_attributes:dodge_chance`.
- `NetherEntitiesMixin` redirects the `Map#put` inside
  `NetherEntities#registerEntity(String, EntityType, AttributeSupplier)` to
  `FabricDefaultAttributeRegistry.register(entityType, supplier)`, leaving `NetherEntities.ATTRIBUTES` empty
  so `DefaultAttributes` owns the supplier and `FabricDefaultAttributeRegistry.MODIFY` augments it.

Verify: `BetterNetherAttributesContractTest` checks `EntityNagaProjectile`'s superclass, the
`NetherEntities#register` → `registerEntity` call chain, `DefaultAttributeRegistryMixin`, and our `@Redirect`
descriptor (`./gradlew test`). With BetterNether, BCLib, WorldWeaver and WunderLib loaded, startup logs
`Enabled the BetterNether 26.201.7 entity attribute registration fix` and `NetherEntitiesMixin` applies
during `BetterNether#onInitialize`.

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

## No gliding while knocked out (`knockoutglide`)

Gate: Hardcore Revival (`hardcorerevival`) present, any version; member contract pinned to 26.2.0.6.
`KnockoutGlide` is the reflective bridge; `PlayerGlideMixin` injects at `Player.canGlide()Z` HEAD on both sides.

- **Hardcore Revival never stops a glide.** On the server, `ServerGamePacketListenerImplMixin` cancels a
  knocked-out player's `handleMovePlayer` and applies only the packet's rotation
  (`MixinHooks.handleProcessPlayerRotation`), and `KnockoutHandler.onPlayerTick` calls
  `ServerPlayer.travel(Vec3.ZERO)` every tick. On the client, `PlayerMixin` zeroes the `Player.travel`
  argument and `LivingEntityMixin` makes `isImmobile` true, both through
  `MixinHooks.shouldCancelClientMovement` (client level only). `travelFallFlying` ignores the input and
  steers by look angle, so with flag 7 set the server-side `travel` kept gliding on the rotation the
  client still sent. No class in the jar names `canGlide` or a fall-flying member
  (`HardcoreRevivalContractTest` fails if one starts to, which means re-auditing this fix).
- **Client and server positions can differ after the glide stops.** The server falls from where flag 7
  cleared. The knocked-out client moves itself: `travelInAir` keeps the glide's horizontal speed and
  decays it, and the server ignores that position until revival. Read from the code, not run. The same
  gap exists in Hardcore Revival alone for any knockout in motion.
- **`canGlide` covers stop and start.** `LivingEntity.aiStep` calls `updateFallFlying` while the flag is
  set; on the server a false `canGlide` clears shared flag 7. `Player.tryToStartFallFlying` reads it too,
  on the client (`LocalPlayer.aiStep`, before it sends `START_FALL_FLYING`) and on the server (the packet
  handler, which calls `stopFallFlying` on a refusal to resync the client).
- **The lookup is `HardcoreRevivalManager.isKnockedOut(Player)`**, public static, not the API's
  `HardcoreRevivalAPI.isKnockedOut(ServerPlayer)`: the hook also runs for client players. On a client it
  reads Hardcore Revival's in-memory provider, which its sync message fills.
- **The fall is harmless.** `KnockoutHandler.computePlayerDamage` returns 0 for a knocked-out player unless
  the source is `bypasses_invulnerability`, in `hardcorerevival:bypasses_knockout` (`out_of_world`,
  optional `contagion:infection`), `hardcorerevival:not_rescued_in_time` or a configured instant-death
  source. Fall damage is none of those.
- The GameTest needs Balm at runtime (`balm_version`); Hardcore Revival nests `shogi-api` itself.
  `ServerPlayer.doTick()` drives the mock player, which the server does not tick.

Verify: startup logs `Enabled the Hardcore Revival <version> knockout glide stop`; `PlayerGlideMixin`
applies to `net.minecraft.world.entity.player.Player`; no `Hardcore Revival member … unavailable` warning.
In game: glide, `/knockout <player>` (or die to a mob), and the player must drop instead of gliding on.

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

## Cursor item resync during drag placement (`quickcraftcursor`)

Ungated: the target is vanilla `AbstractContainerMenu`, on both sides (on a client the menu has no
synchronizer, so the cancel changes nothing there). Reported as the Traveler's Backpack cursor ghost
(knowledgebase issue 426).

Facts from the 26.2 source that the fix depends on:

- `AbstractContainerScreen#mouseReleased` sends three `QUICK_CRAFT` clicks (`quickCraftToSlots`) when
  `quickCraftSlots` is not empty, and `mouseDragged` adds the pressed slot as soon as the mouse moves inside
  it. A press-move-release on one slot is therefore a drag, not a `PICKUP`.
- `ServerGamePacketListenerImpl#handleContainerClick` calls `setRemoteCarried(packet.carriedItem())` and then
  `broadcastChanges()` for every click it accepts with a matching state id (a mismatch takes
  `broadcastFullState` instead). `broadcastChanges` is the only caller of `synchronizeCarriedToRemote`, which
  sends `ClientboundSetCursorItemPacket` when the client's hash does not match the server's cursor stack.
  That packet carries no state id, and `ClientPacketListener#handleSetCursorItem` applies it whenever the
  creative inventory screen is not open, so one sent for the start or add-slot click overwrites the client's
  later prediction.
- `quickcraftStatus` is 1 after an accepted start click and after each add-slot click, and
  `resetQuickCraft()` sets it to 0 in every branch of the end click and for any non-drag click that arrives
  mid-drag. A start click with an empty server cursor resets it at once. Nothing else resets it: not
  `removed()`, and not a menu the server opens over `inventoryMenu`. If the server opens a menu, kills the
  player or makes them a spectator between a start and its end, `inventoryMenu` keeps status 1 and holds
  cursor corrections until the next click on it (a respawn makes a new player and menu). Only that player's
  cursor display is affected; a bound was judged unnecessary.
- `ServerPlayer` hashes its own stacks through a `LoadingCache<TypedDataComponent<?>, Integer>` (256
  entries, per player object); the client has no cache.

`AbstractContainerMenuMixin` cancels `synchronizeCarriedToRemote` at HEAD while `quickcraftStatus == 1`.
`broadcastFullState` (state id mismatch) does not go through it and still sends the whole menu. Do not move
the check into `handleContainerClick`: the per-tick `broadcastChanges()` in `ServerPlayer#tick` would send
the same packet when a tick falls between the clicks.

The fix hides one symptom of a client/server hash difference; it does not find the component, and it covers
the drag sequence only. Two plain clicks sent inside one round trip (pick up, then place before the server's
answer to the first arrives) leave the same ghost, because the answer to the first click is a cursor packet
and the second click reports an empty cursor.

The reported backpack's component was not identified. Traveler's Backpack 11.3.4's own component codecs and
Spell Engine 1.10.9's `SpellContainer` look symmetric by inspection, which does not clear them. Candidates not
traced: a component of an item stored inside the backpack; `RenderInfo`, which wraps a mutable `CompoundTag`
that `updateCapacity` changes in place (`ItemStack#copy` shares component values, so an in-place change is
never seen as a slot change); a stale entry in the server's per-player hash cache, which is keyed by
component value. To find it, take the player's actual stack, round-trip it through
`ItemStack.OPTIONAL_STREAM_CODEC`, and compare each component's fresh `HashOps.CRC32C_INSTANCE` hash before
and after, and against the hash the server's cache returns.

Verification: `QuickCraftCursorSyncGameTests` drives `handleContainerClick` on a mock player with a recording
`ContainerSynchronizer` whose hasher disagrees with the hashes in the packets. `./gradlew runGameTest` must
log `Mixing AbstractContainerMenuMixin from lampas2-overrides.quickcraftcursor.mixins.json`. The ghost itself
is client-visible only: confirm in game with a stack that showed it (press a slot, move, release).

## Raid boss bar NaN and scaled health (`raidbossbar`, `client/raidbossbar`)

Ungated (vanilla; interacts with Lithium `RaidMixin` and LevelledMobs `END_SERVER_TICK` mob scaling).

- Vanilla `Raid#joinRaid` calls `addWaveMob` (adding base HP to `totalHealth`) before LevelledMobs raises
  `MAX_HEALTH` and health on `END_SERVER_TICK`, while `removeFromRaid(..., true)` subtracts the mob's
  current (scaled) `getHealth()`. When `totalHealth` hits `0.0F` with 0 living raiders, `0.0F / 0.0F` is
  `Float.NaN`, `Mth.clamp(Float.NaN, 0.0F, 1.0F)` returns `Float.NaN`, `ServerBossEvent#setProgress`
  broadcasts `NaN`, and client `LerpingBossEvent#getProgress` (`Mth.lerp`) stays `NaN` permanently across
  future updates, pinning the bar at width 0.
- `RaidBossBarMixin` uses `priority = 900` so its `Raid#tick` HEAD check runs before Lithium's default-1000
  `RaidMixin#onTick` flush. It keeps `totalHealth >= 0.0F` (on `tick` and `removeFromRaid`) and raises
  `totalHealth` to `getHealthOfLivingRaiders()` whenever living health exceeds it.
- `ServerBossEventMixin` sanitizes `ServerBossEvent#setProgress` (catching both vanilla `Raid#updateBossbar`
  and Lithium's `@Overwrite`/`onTick` without conflicting with Lithium); client `LerpingBossEventMixin`
  sanitizes construction, updates, and reads for defense in depth.

Verification: `BossBarProgressSanitizerTest` and `RaidBossBarGameTests` (`./gradlew build runGameTest`).

## Cluttered hand drill and chair lifecycle (`cluttered`)

Gate: `cluttered` mod present, any version; audited on `3.0.3-26.2.x-0.1.2-fabric-unofficial` (Modrinth
`lkSv4ZVS` version `7aLjdFVC`, SHA-256 `2afc58a1...341f0`) and WARNs on any other version.

- **`HandDrillItemMixin`:** Upstream `HandDrillItem#useOn` calls `Level#setBlock` directly without checking
  `Player#mayBuild`, `Level#mayInteract`, `Player#mayUseItemAt`, or block breakability/structure. The HEAD
  inject returns `PASS` in Adventure/Spectator mode, outside interact permission (spawn protection), on
  unbreakable blocks (`destroySpeed < 0`), and when crouch-rotating doors, double chests, active/head/moving
  pistons, or non-Cluttered block entities.
- **`ChairEntityMixin`:** Upstream `ChairEntity` leaves `addAdditionalSaveData` and `readAdditionalSaveData`
  empty (losing `CHAIR_POS` across reloads), invokes `clearChair()` on the client where `CHAIR_POS` is
  `(0, 0, 0)`, and never overrides `tick()` to clean up unseated or broken chairs. The mixin persists
  `lampas2_chair_x/y/z` (with nearby-chair inference for legacy entities), cancels `clearChair()` on the
  client or when `CHAIR_POS` is distant, and overrides `tick()` to eject/clear/discard unseated or broken
  chairs after `tickCount >= 2`.
- **`ChairBlockMixin`:** Wraps `ChairBlock#useItemOn` and `MultiblockChair#useItemOn` with `@WrapMethod` to
  clear stale `OCCUPIED=true` state when no live seated `ChairEntity` is present in the chair's AABB, so a
  crashed/uncleanly-vacated chair seats on the first click.

Verification: `ClutteredContractTest` and `ClutteredGameTests` (`./gradlew build runGameTest`).

## Umbrellas 1.4.4 unloaded-chunk guard (`umbrellas`)

Gate: `umbrellas` exact declared version `1.4.4` (`umbrellas-1.4.4+26.2+A.jar`, Modrinth `dgTb67Ox` version
`Z8GYHxx5`, SHA-256 `b664d460…511c`); WARNs on any other version and stays disabled; silent when absent.

- Upstream `UmbrellaSkylightMixin` mixes into `Level#canSeeSky(BlockPos)` and calls
  `UmbrellaUtils#isUnderUmbrella(Level, BlockPos, boolean)`, which scans 5×11×5 positions via unguarded
  `Level#getBlockEntity(BlockPos)`. Near unloaded or still-generating chunk edges, `Level#getChunkAt` triggers
  `ServerChunkCache#getChunkBlocking` (`managedBlock`), stalling the server thread (224 ms in a single Spark window on
  2026-12-30). `UmbrellaUtils#getShelteredHeight(Level, int, int, int)` (3×12×3 `getBlockEntity` loop) and
  `UmbrellaUtils#getHeightInSmoke(Level, BlockPos, int, boolean)` (vertical `getBlockState` loop along `pos.below(i)`)
  have the same unguarded access.
- `UmbrellaChunkGuard` checks `ChunkSource#getChunkNow(chunkX, chunkZ) != null` rather than `Level#isLoaded` /
  `ChunkSource#hasChunk`. On `ServerChunkCache`, `hasChunk` returns `!chunkAbsent(holder, FULL)`, which is `true` while
  a chunk is still loading/generating asynchronously; `getChunkNow` returns non-null only when the chunk is already at
  `ChunkStatus.FULL` on the server main thread without adding tickets or blocking (and returns the loaded chunk or
  `null` on `ClientChunkCache`).
- `UmbrellaUtilsMixin` wraps `Level#getBlockEntity` in `isUnderUmbrella` and `getShelteredHeight` via `@WrapOperation`
  (checking `isInValidBounds(pos)` + `getChunkNow`), and injects at `getHeightInSmoke` HEAD returning `-1` when the
  horizontal column chunk is not valid or not loaded (omitting vertical `isInValidBounds` so entities gliding above
  `maxY` over a loaded campfire keep smoke boosting).

Verification: `UmbrellasContractTest` (ASM against `Z8GYHxx5`) and `UmbrellasGameTests` (headless server GameTest with
real Umbrellas `1.4.4` and PneumonoCore `1.3.1` JARs; `build/run/gameTest/logs/debug.log` logs `Enabled the Umbrellas
1.4.4 unloaded-chunk guard` and `Mixing UmbrellaUtilsMixin from lampas2-overrides.umbrellas.mixins.json into
net.pneumono.umbrellas.util.UmbrellaUtils`).

## PvP Toggle hostile/mob-owned tameable guard (`pvptoggle`)

Gate: `pvptoggle` present, any version; audited on `1.6.1+26.2` (`pvptoggle-1.6.1+26.2.jar`, Modrinth `N4z36VBo`
version `xldzDGQd`, SHA-256 `e478e531…66e5`); WARNs on any other version; silent when absent.

- In Minecraft 26.2, `Vex` (and Illager Invasion's `Surrendered extends Vex`) extends `Monster` (`Enemy`) and
  implements `OwnableEntity` with its summoning `Mob` (Evoker/Invoker) as `owner`, keeping a non-null `ownerReference`
  even after the summoner dies.
- Upstream `PvPToggleCore#isNotValidTameable(Entity, ServerPlayer)` checks only `entity instanceof OwnableEntity`,
  `getOwnerReference() != null`, and `attacker == getOwner()`. That misclassifies Vexes and Surrendered as another
  player's tamed pet, blocking attacks when PvP is off (`LivingEntityMixin#protectTameables`) and combat-flagging the
  attacker when PvP is on (`LivingEntityMixin#flagPlayer`).
- `PvPToggleCoreMixin` injects at `isNotValidTameable` HEAD and returns `true` when
  `PvPToggleTameableGuard#isNotPlayerTameable` is true (`entity instanceof Enemy`, or `entity instanceof OwnableEntity`
  with a non-null, non-`Player` resolved owner). Offline players' tamed pets (`!Enemy`, `getOwner() == null`) stay
  protected.

Verification: `PvPToggleContractTest` (ASM against `xldzDGQd`) and `PvPToggleVexGameTests` (headless server GameTest
with real PvP Toggle `1.6.1+26.2` and Spell Engine `1.10.9+26.2` JARs).

## Retired: FrozenLib wind compatibility

FrozenLib 3.0 clears `loadedExtensions` during reset and Wilder Wild 4.3 applies cloud sync to its
existing extension; the unpatched isolated client no longer showed the old missing-extension window.
FrozenLib still mutates the singleton during worker decoding, so this does not prove general thread
safety. Do not restore the old shim without a new failure and exact artifact evidence. The probe and
`docs/wind-state.md` were removed after commit `d8d84f1`.
