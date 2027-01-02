# Client-side fixes

Client-only unless noted. Figura features and the Jade/Custom Name client parts have their own files.
Most of these load from `src/client` and are checked in the dev client with the target mod in
`run/mods/`.

## Voxy reverse-Z under Iris shader packs (`voxyreversez`)

Gate: `VoxyReverseZProfiles` — exact version and JAR SHA-256 for both Voxy 0.2.19-beta and Iris
1.11.4+mc26.2 (Iris 1.11.2 must stay unpatched, and a later Voxy should carry the upstream fix); WARNs when
both are present but differ. glsl-transformer is compile-only from Maven Central; at runtime Iris's nested
copy loads.

- **Iris 1.11.4 keeps the game reverse-Z under shader packs; Voxy 0.2.19-beta still forces forward-Z.** Iris
  up to 1.11.2 switched to forward-Z for packs (`UndoReverseZ*` mixins); 1.11.4 registers only the empty
  `UndoReverseZOne`. Its `DepthTransformer` instead flips depth-sampler reads (`DEPTH_SAMPLERS` include
  `vxDepthTexOpaque` and `vxDepthTexTrans`), `gl_FragCoord.z` and `gl_FragDepth` in pack programs, and packs
  get forward-Z matrices from `MatrixUtils.undoRevZ` (`gbufferProjection`) and the injected
  `iris_undoRevZ` helper. Voxy's `RenderProperties.useReverseZ` returns false whenever a pack is on, so
  packs read LOD depth inverted and draw sky.
- The fix makes Voxy follow `DepthStencilState.DEFAULT`; runs the pack's Voxy patch sources (appended to
  Voxy's `quads.frag` without Iris's transform, with no depth in `VoxyFragmentParameters`) through
  `DepthTransformer.transform(..., FRAGMENT, shadow=false, ...)`; converts `vxProj`/`vxViewProj` with Iris's
  `iris_undoRevZ` row operation (identity placeholders stay unconverted); and adds
  `vxNearPlane`/`vxFarPlane`.
- The `VOXY` shader define stays at 0.2.19-beta's 2, so a pack that gates the plane uniforms on branch
  `263`'s 3 ignores them. Upstream `263` uses a 4-argument `invertDepthReads` accessor that does not exist
  in Iris 1.11.4; the public 6-argument `transform` does. `NDC_FAR` from `263` is not backported: it equals
  `FAR` with zero-to-one depth, which 26.2 uses wherever `GL_ARB_clip_control` exists.

Verify (Sodium 0.9.2, Iris, Voxy and a pack with `voxy.json` in `run/`): startup logs `Enabled the
version-gated Voxy 0.2.19-beta reverse-Z fix for Iris 1.11.4+mc26.2 shader packs`; entering a world with
the pack on applies `RenderPropertiesMixin`, `IrisShaderPatchMixin`, `VoxyUniformsMixin` and
`ViewportAccessor`, and Voxy does not log `Failed to compile shader patch`. LOD rendering under a pack is
unverified; it needs a world with LOD data beyond vanilla render distance, checked by the user.

## Voxy errors kept out of chat (`voxychat`)

Gate: Voxy present, no version gate; the mixin binds to `Logger.error` and its `showInHUD` call by name and
fails at startup if either moves. Verify (Sodium 0.9.2 and Voxy): startup logs `Enabled Voxy error
suppression in chat (errors still go to the log)`, `VoxyLoggerMixin` applies into
`me.cortex.voxy.common.Logger` before the title screen, and Voxy errors still appear in `latest.log` under
the `Voxy` logger.

## Retired: Just Enough Filters under R8-shrunk JEI (`justenoughfilters`)

Retired in 1.0.51. Just Enough Filters 3.2.2+fabric-26.2 fixed `pSUNSET/JustEnoughFilters#11` upstream;
`javap` on 3.2.3+fabric-26.2 confirmed `JeiIngredientFilterMixin#jef$applyFilters` and
`JeiIngredientListOverlayControllerMixin#jef$updateJefBounds` dropped their unused target parameters, so
the R8 local-slot bytecode patcher is no longer needed.

## Signs Faster 1.0.3 blank first line (`signsfaster`)

Gate: Signs Faster 1.0.3 exactly (closed source); other versions WARN. Verify: startup logs `Enabled the
Signs Faster 1.0.3 blank-first-line sign text fix`, and `SignTextureManagerMixin` applies into
`org.lolip_p.signfasterlegacy.util.SignTextureManager`. No world is needed: Signs Faster's own
`MinecraftClientMixin` calls `SignTextureManager.updateDirty()` at the head of `Minecraft.runTick`, so the
class loads on the first frame. The rendered sign (text on lines 2–4 under a blank line 1) is checked by
the user in game.

## Diagonal Blocks 26.2.0 rotated bars post (`diagonalbars`)

Gate: Diagonal Blocks 26.2.0 exactly (nested in Diagonal Windows); other versions WARN. The mixin is a
`@ModifyArg` on the second `appendNewSelector` call (ordinal 1) in
`MultiPartAppender#appendDiagonalSelectors`, with an `@Local` source selector; `DiagonalBarsPost` holds the
four-cardinal-key `KeyValueCondition` check and the never-matching replacement.

- **Ordinal 1 is shared with glass-pane `noside` selectors, so the four-cardinal-key check is what scopes
  the fix.** `appendDiagonalSelectors` makes three four-argument `appendNewSelector` calls. Ordinal 1 runs
  for any selector whose condition names a direction and has no `true` term, including glass panes'
  `{"north":"false"}`. The `@Local(ordinal = 0)` selector is the loop variable at LVT slot 5; `newSelector`
  at slot 12 is the other `Selector` in scope. Re-check both against the bytecode on an update.
- **Upstream generates the rotated post for one straight diagonal only, chosen by the first direction key
  in the blockstate JSON.** The copy's condition is `getAndCondition(k.rotateCounterClockWise(), opposite)`,
  where `k` is the first direction key `deepCopy` meets, and DFU keeps JSON order. Vanilla bars list `east`
  first (copy on north-east/south-west runs); Pyrite's bars and Macaw's Fences' wired fences list `north`
  first (north-west/south-east). `template_bars_post` is two crossed elements, so one is coplanar with the
  arms on either diagonal. The fix removes that copy and changes nothing else.
- It also matches Macaw's Fences' 14 all-four-`false` post selectors (`WiredFence extends FenceBlock`);
  those keep their post on diagonal runs through their `true` selectors (ordinal 0). A bar-style model
  whose arms stop short of the centre loses its centre piece on the diagonal that had the copy, as it
  already does on the other one upstream.

## TrashSlot 26.2.0.3 snap (`trashslotsnap`)

Gate: TrashSlot 26.2.0.3 exactly; other versions WARN. The mixin is `@ModifyReturnValue` on the private
`TrashSlotComponent#getAbsoluteSlotX/getAbsoluteSlotY`; `TrashSlotSnap` resolves the saved snap for the
current screen (ranges clamp; no snap or an unknown snap keeps the saved value).

- TrashSlot saves the slot as an offset from the screen's top-left, once per menu type
  (`TrashSlotSaveState#getSettings`, `computeIfAbsent`), and `TrashSlotComponent#update` writes it back only
  during a drag. Traveler's Backpack 11.3.4 registers one `BackpackLayout` for `backpack_menu` and
  `backpack_block_menu`, but its height is `114 + 18 x rows` (fewer rows when the window is short) and it is
  22 pixels wider each side with tanks, so an offset saved on one backpack lands inside the player
  inventory of a taller one.
- `TrashSlotSnapContractTest` fails if any other member starts reading `ContainerSettings#getSlotX`/`getSlotY`.
- A range snap's `Range#get` returns empty for a coordinate outside the range, which is why `TrashSlotSnap`
  clamps instead of calling it.

## Built-in packs selected by default (`defaultpacks`)

Gate: `fabric-resource-loader-v1` loaded. `DefaultEnabledPacks` lists the five built-in pack IDs
(Continuity, Elytra Contrails, More Bed Variants); the mixin `@ModifyArg` raises `NORMAL` to
`DEFAULT_ENABLED` on the client-pack create call in `ResourceLoaderImpl#registerBuiltinPack`.

Verify (Fabric API 0.161.2+26.2, Continuity 3.0.1+26.2, Elytra Contrails 1.6.91-26.2 and More Bed Variants
2.2.0+26.2 in `run/mods/`; move out the stale Fabric API 0.152.1 and Figura): startup logs `Enabled default
selection for 5 built-in resource packs`, `ResourceLoaderImplMixin` applies into
`net.fabricmc.fabric.impl.resource.ResourceLoaderImpl`, and each ID appears once in a `Raised built-in
resource pack` line and in `Reloading ResourceManager`. Fabric API only selects an ID that
`run/data/fabric_default_resource_packs.json` does not already hold, so reset it to `{"values":[]}` before
a rerun. More Bed Variants' own `Invalid REFMAP JSON` error is unrelated.

## Hotbar slot resync after respawn (`hotbarsync`)

Ungated and unpinned on purpose: it covers any client-side slot restore. Do not remove it as redundant
with vanilla.

`MultiPlayerGameMode#carriedIndex` is written only by `ensureHasSentCarriedItem`, which runs each client
tick and sends `ServerboundSetCarriedItemPacket` only when the selected slot differs from it; respawn reuses
the game mode. Vanilla self-heals (the new player starts on slot 0, which differs from the stale index).
Debugify 26.2.0.1's MC-143474 fix (`client.mixins.basic.mc143474.ClientPacketListenerMixin`, on by default)
copies the old slot onto the new player in `handleRespawn`; that equals the stale index, so nothing is sent
and the server's new player stays on 0 (with `keepInventory` the server keeps the old slot through
`Inventory.replaceWith` and the sides agree). Better Combat then logs `No current attack hand!` with
`Selected slot server: 0 | client: N`. The fix sets `carriedIndex = -1` at the RETURN of the five-argument
`createPlayer`, which `handleRespawn` calls before Debugify's injection point.

## Gravestones (`gravestones`)

Gate: Gravestones present. `OwnedGraveRenderState` is a duck interface carrying ownership and block state
across render phases.

- `TechnicalGravestoneBlockEntityRenderer` builds sign text dynamically while the grave body is a block
  model. Overriding `getSignText(TechnicalGravestoneBlockEntity)` to return a blank `SignText` hides player
  name, death date and time on death graves without touching aesthetic gravestones
  (`AestheticGravestoneBlockEntityRenderer`).
- Ownership is resolved in `extractRenderState` (local player UUID vs `GraveOwner#getUuid()`), so
  `AbstractGravestoneBlockEntityRenderer#submit` can submit a block-model outline via
  `RenderTypes.outline(TextureAtlas.LOCATION_BLOCKS)` without touching entity/level state while drawing.

## Visual Workbench tag rebinding (`visualworkbench`)

Gate: Visual Workbench and Puzzles Lib present. Visual Workbench creates replacement crafting-table blocks
and copies the source block's bound tags into them; Puzzles Lib's `copyBoundTags` assumes a target's tags
are empty or identical. ReplayMod playback and repeated client configuration reloads reload client tags in
the same process, leaving stale tags and an `IllegalStateException`. Rebinding is allowed only when the
target block is in the `visualworkbench` namespace. Do NOT broaden the patch to all
`BlockConversionHelper` calls.

## Beautiful item-model reloads (`beautifulitems`)

Beautiful Enchanted Books `6.0.0` and Beautiful Potions `2.0.1` create new Fabric `ExtraModelKey`s on each
`initialize(Set, ModelLoadingPlugin.Context)` call but keep the first key per item in static
`REGISTERED_MODELS` maps, which the resolver no longer recognizes after a reload. Each mixin clears only its
target's map at the HEAD of that exact overload.

`BeautifulItemsProfiles` gates each target independently on mod ID, exact version and full origin JAR
SHA-256, accepting only one readable regular path origin; anything else fails closed. The plugin and
profile helper must not reference Minecraft client model classes. `defaultRequire` stays `1` so a moved
initializer stops startup when the exact artifact is selected. Full-pack behavior and visible inventory
rendering are unverified. See `docs/beautiful-items-reload.md`, `docs/evidence/beautiful-items-reload.json`
and `tools/beautiful-items-probe/run.py`.

## Wall-Jump TXF elytra (`walljumpelytra`, client + common)

Gate: `walljump` present, any version; WARNs on versions other than `26.2-1.3.8-fabric`. Client mixins plus
a common C2S packet (`lampas2-overrides:wall_jump_stop_fall_flying`) whose receiver
(`WallJumpElytraNetworking`) calls `ServerPlayer#stopFallFlying()`.

```
WallJumpElytraPolicy   pure state machine: cling, start-cling, 8-tick post-wall-jump grace, double-jump suppression, gliding wall-grab cancel/latch
WallJumpElytraBridge   reflective bridge to Wall-Jump TXF fields/canWallJump, read-only wall probe, C2S sender; disables loudly on error
mixin/                 @Inject HEAD and @WrapOperation on LocalPlayer#tryToStartFallFlying()Z; @WrapOperation on
                       WallJumpLogic#doWallJump isHandsBusy()Z and DoubleJumpLogic#doDoubleJump isPassenger()Z
```

Tests: `WallJumpElytraPolicyTest` (policy), `WallJumpElytraContractTest` (reflected members and mixin
targets against the pinned jar, via ASM), `WallJumpElytraGameTests` (receiver registration and
`stopFallFlying()` with the real jar). Verify in the dev client: startup logs `Enabled Wall-Jump TXF
26.2-1.3.8-fabric elytra takeoff suppression` and `Registered Wall-Jump TXF elytra-cancel packet receiver`;
`LocalPlayerElytraMixin`, `WallJumpLogicMixin` and `DoubleJumpLogicMixin` apply with no `Wall-Jump TXF
member … is unavailable` error. In-game wall-jumping, double-jumping and elytra cancel are checked by the
user.

## Update-check suppression (`punchymovesupdates`, `walksylibupdates`)

Gate: mod present. The pack pins these versions, so their update notifications are disabled.
`WalksyLibUpdatesContractTest` reads the pinned WalksyLib jar.

## Client Projectiles 1.1.2+26.2 entity IDs (`clientprojectiles`)

Gate: Client Projectiles `1.1.2+26.2` (`clientprojectiles`) exactly; other versions WARN and stay unpatched (an
upstream release is expected to assign client entity IDs itself); absent mod is silent.

- **MC 26.2 leaves `Entity#id == 0` on `ClientLevel` and throws on `Entity#getId()`.** `Entity.<init>` calls
  `level.getNextEntityId()`, which returns `0` on `Level`/`ClientLevel`, and `Entity#getId()` throws
  `IllegalStateException("Tried to access entity ID before ID assignment")` while `id == 0`. Client Projectiles
  `1.1.2+26.2` never calls `Entity#setId(int)` anywhere in the jar; every client-created projectile (bows,
  crossbows, ender pearls, experience bottles, splash/lingering potions, wind charges) goes through
  `ProjectileFactory#createProjectile` → `ProjectileFactory$ProjectileBuilder.<init>` → `ProjectileBuilder#spawn` →
  `EventBuffer#addEntity` (which immediately calls `entity.getId()`).
- **`ProjectileBuilderIdMixin`** injects at `@At("TAIL")` of
  `ProjectileFactory$ProjectileBuilder.<init>(Projectile, ClientLevel, ItemStack)V` by string target (`remap = false`)
  and assigns a unique negative client-only ID via `ClientProjectilesIdAllocator` (`-1_000_000` downward to
  `Integer.MIN_VALUE + 1`, skipping any ID where `world.getEntity(id) != null`). That keeps IDs clear of `0`, `-1`
  (used by `BaseSpawner.SPAWNER_ENTITY_ID` and `EventBuffer$ArrowToSpawn(-1, ...)`), and all positive server IDs.
  Assigning at constructor tail guarantees a valid ID before `.setOwner`, `.withVelocity`, `.configure`, or `.spawn`
  (and `Entity#equals`/`hashCode`, which also call `getId()`).
- The only other `ClientLevel#addEntity` call sites in the jar (`ClientProjectiles#addServerArrowToWorld` and
  `ServerProjectileSync#handOver`) replay server packets whose entities already received their server ID via
  `Entity#recreateFromPacket`.

Tests: `ClientProjectilesIdAllocatorTest` (range, uniqueness, occupied skip, wrap-around) and
`ClientProjectilesContractTest` (ASM against the pinned `wr6ziWkB` jar verifying all item mixins, all three
`createProjectile` overloads, zero upstream `setId` calls, exact `addEntity` call sites, and mixin annotations).
Verify in a live client: startup logs `Enabled the Client Projectiles 1.1.2+26.2 client entity ID fix`,
`ProjectileBuilderIdMixin` applies into `walksy.clientprojectiles.factory.ProjectileFactory$ProjectileBuilder`, and
firing bows/crossbows or throwing pearls/potions/bottles/wind charges does not crash. Live in-game verification
remains unchecked.

## Puddles & Floods 1.1.6 block-update packet guard (`puddleflood`)

Gate: Puddles & Floods `1.1.6` (`puddleflood`) exactly (note: the jar filename is `puddleflood-1.1.6+26.2-fabric.jar`,
while `fabric.mod.json` declares `"1.1.6"`); other versions WARN and stay unpatched; absent mod is silent.

- **Upstream injects at `@At("HEAD")` of `ClientPacketListener#handleBlockUpdate(ClientboundBlockUpdatePacket)` —
  before `PacketUtils.ensureRunningOnSameThread(...)` — and reads `Minecraft.getInstance().level.getBlockState(...)`
  with no thread or null check.** On `Netty NIO IO #0` during login, if an air-block `ClientboundBlockUpdatePacket`
  arrives before the render thread finishes `handleLogin` and assigns `Minecraft.level`, `suppressPuddleRemoval`
  throws `NullPointerException` and drops the connection. After login, every air-block update reads `ClientLevel`
  off-thread.
- **`PuddleFloodPacketListenerMixin`** (`priority = 1500`, `remap = false`) uses MixinSquared `@TargetHandler`
  (`mixin = "pigcart.puddleflood.mixin.client.ClientPacketListenerMixin"`, `name = "suppressPuddleRemoval"`,
  `prefix = "handler"`) to inject at `@At("HEAD")` with `cancellable = true` and cancels only the merged handler's
  `CallbackInfo` whenever `!PuddleFloodBlockUpdateGuard.shouldRun(minecraft != null, minecraft.isSameThread(), minecraft.level != null)`.
  Vanilla `handleBlockUpdate` then proceeds to `PacketUtils.ensureRunningOnSameThread(...)`, queues the packet to the
  render thread, and `suppressPuddleRemoval` runs normally once on the render thread with a non-null `level`.

Tests: `PuddleFloodBlockUpdateGuardTest` (all 8 boolean combinations) and `PuddleFloodContractTest` (ASM against the
pinned `3Lk0In7q` jar verifying `fabric.mod.json`, `puddleflood.mixins.json`, upstream `HEAD` injection reading
`Minecraft.level` without a null check, and `PuddleFloodPacketListenerMixin`'s priority and `@TargetHandler`
contract).
Dev-client verification (`runClient` with Fabric API `0.161.2+26.2`, Puddles & Floods `1.1.6`, and
`-Dmixin.debug.export=true` loading `"New World"`): startup logged `Enabled the Puddles & Floods 1.1.6 block-update
packet guard`, `PuddleFloodPacketListenerMixin` applied into `ClientPacketListener` with zero errors, and `javap` on
the exported `ClientPacketListener.class` confirmed `handler$zcl000$puddleflood$suppressPuddleRemoval` invokes
`lampas2$skipOffThreadOrNullLevel` and returns early without cancelling `handleBlockUpdate`'s `CallbackInfo`. Live
multiplayer login race and in-game puddle suppression on a server remain unverified.

## Amecs Key Modifiers 1.0.2+mc26.2-pre-2 off-thread font width guard (`amecskeyname`)

Gate: `amecs_key_modifiers` `1.0.2+mc26.2-pre-2` exactly (nested two levels deep inside `amecs-bundle-1.6.5+mc26.2-pre-2.jar`: `META-INF/jars/amecs-api-legacy-1.8.3+mc26.2-pre-2.jar` → `META-INF/jars/amecs-key-modifiers-1.0.2+mc26.2-pre-2.jar`); other versions WARN and stay unpatched; absent mod is silent.

- **Upstream injects at `@At("TAIL")` of `KeyMapping#getTranslatedKeyMessage()` and unconditionally calls `Minecraft.getInstance().font.width(fullName)` in its prefix-shortening loop (even when `keyModifiers` is unset).** During `SessionSearchTrees#updateCreativeTooltips` (and `updateRecipes`), Minecraft builds `FullTextSearchTree` on `ForkJoinPool.commonPool` by calling `ItemStack#getTooltipLines`. Items whose tooltips query keybind names (such as Rechiseled's `ChiselItem#appendItemInformation`) enter `MixinKeyMapping#getLocalizedName` off the render thread; if any glyph in the translated key name has not yet been uploaded to `FontTexture`, `Font#width` triggers `GlCommandEncoder#copyBufferToTexture` → `RenderSystem.assertOnRenderThread()` → `IllegalStateException: Rendersystem called from wrong thread`, permanently failing `creativeByNameSearch` for the session. (Upstream Amecs `1.6.7+mc26.2` still has the identical `Font#width` call; the pack also holds Amecs at `1.6.5+mc26.2-pre-2` for JEI compatibility.)
- **`AmecsKeyMappingMixin`** (`priority = 1500`, `remap = false`) uses MixinSquared `@TargetHandler` (`mixin = "de.siphalor.amecs.key_modifiers.impl.mixin.MixinKeyMapping"`, `name = "getLocalizedName"`, `prefix = "handler"`) with MixinExtras `@WrapOperation` on `Font#width(FormattedText)I` and returns `0` whenever `!AmecsKeyNameGuard.canMeasureWidth(instance != null, RenderSystem.isOnRenderThread())`. Returning `0` exits the `while (... && font.width(fullName) > 70)` loop on the first (`WIDEST`) prefix without touching `Font` or `RenderSystem`; render-thread callers invoke the original `Font#width` unchanged.

Tests: `AmecsKeyNameGuardTest` (all 4 boolean combinations) and `AmecsKeyNameContractTest` (ASM against the nested jar inside the pinned `amSqflWR` bundle verifying `fabric.mod.json`, `amecs_key_modifiers.mixins.json`, upstream `TAIL` injection calling `Font#width` without `RenderSystem#isOnRenderThread`, and `AmecsKeyMappingMixin`'s priority, `@TargetHandler`, and `@WrapOperation` contract).
Dev-client verification (`runClient` with Fabric API `0.161.2+26.2`, Amecs `1.6.5+mc26.2-pre-2`, and `-Dmixin.debug.export=true`): startup logged `Enabled the Amecs Key Modifiers 1.0.2+mc26.2-pre-2 off-thread font width guard`, `AmecsKeyMappingMixin` applied into `KeyMapping` with zero errors, and `javap` on the exported `KeyMapping.class` confirmed `handler$zjo000$amecs_key_modifiers$getLocalizedName` invokes `wrapOperation$zne000$lampas2-overrides$lampas2$guardOffThreadFontWidth` around `Font#width`. Live full-pack creative search and Controls-screen rendering remain unverified.

## Amecs Core Legacy API 1.8.3+mc26.2-pre-2 deprecation log suppression (`amecsdeprecation`)

Gate: `amecsapi` `1.8.3+mc26.2-pre-2` exactly (nested inside `amecs-bundle-1.6.5+mc26.2-pre-2.jar` at `META-INF/jars/amecs-api-legacy-1.8.3+mc26.2-pre-2.jar`, SHA-256 `1e1b289b…2fc`); other versions WARN and stay unpatched; absent mod is silent.

- **Upstream escalates `AmecsLegacyDeprecationEmitter.REPORTING_LEVEL` by UTC date in `<clinit>` (`ERROR_MORE`, max 10 reports, on/after `2026-08-01`) with no opt-out.** Xaero's World Map / Minimap (`xaerolib` `1.8.11`) still calls `KeyBindingUtils#getBoundModifiers` and `KeyModifiers#getCurrentlyPressed`, emitting up to 10 synthetic `RuntimeException` stack traces at `ERROR` per launch (2 on startup from `SupportModsFabric`, 8 on map key release/press in `AmecsCompatibility#modifiersArePressed`).
- **`AmecsLegacyDeprecationEmitterMixin`** (`remap = false`, string target `de.siphalor.amecs.impl.AmecsLegacyDeprecationEmitter`) cancels `invoke()V` at `@At("HEAD")`. `invoke()` only increments `reports`, instantiates `RuntimeException`, and logs; `<clinit>` is left untouched.

Tests: `AmecsDeprecationContractTest` (4/4, ASM against `META-INF/jars/amecs-api-legacy-1.8.3+mc26.2-pre-2.jar` inside pinned `amSqflWR` verifying `fabric.mod.json`, `AmecsLegacyDeprecationEmitter#invoke()V` bytecode, and `AmecsLegacyDeprecationEmitterMixin` annotations).
Dev-client verification (`runClient` with Fabric API `0.161.2+26.2`, Amecs `1.6.5+mc26.2-pre-2`, Xaero's Minimap `26.6.3`, and `-Dmixin.debug.export=true`): startup logged `Enabled the Amecs Core Legacy API 1.8.3+mc26.2-pre-2 deprecation log suppression`, `AmecsLegacyDeprecationEmitterMixin` mixed into `de.siphalor.amecs.impl.AmecsLegacyDeprecationEmitter` with zero errors, `AmecsLegacyDeprecationEmitter`'s `<clinit>` ran (`ERROR_MORE`) with zero deprecation errors emitted, and `javap` on the exported class confirmed `invoke()` returns immediately on `CallbackInfo#isCancelled()`. Live full-pack Xaero World Map keybind input remains unverified.

## Leawind's Third Person consumable eating check (`leawindeating`)

Gate: `leawind_third_person` present, any version; WARNs on versions other than the audited `3.0.3-beta+fabric-26.2` (Modrinth `S3D3QF0M` version `Fpowpwas`, SHA-256 `03cdc3d2…437a`) while still applying; absent mod is silent.

- **Upstream `Bridge#isEating(LocalPlayer)` checks only `player.isUsingItem() && player.getUseItem().get(DataComponents.FOOD) != null`.** `MinecraftSchedulingIntegration#schedulePlayerRotation` and `#beforeInteraction` call `Bridge#isEating(player)` behind `playerSettings.doNotRotateWhenEating()` (default `true`). Because potions, milk buckets, ominous bottles, and custom elixirs carry `DataComponents.CONSUMABLE` without `DataComponents.FOOD`, Leawind treats drinking as a world interaction and snaps the player toward the camera hit result.
- **`BridgeEatingMixin`** (`remap = false`, string target `io.github.leawind.thirdperson.internal.bridge.Bridge`) injects at `@At("HEAD")` of `isEating(Lnet/minecraft/client/player/LocalPlayer;)Z` with `cancellable = true` and returns `LeawindConsumableCheck.isConsuming(player)`, which is true when `player != null && player.isUsingItem()` and the active `ItemStack` is non-empty and has `DataComponents.FOOD != null`, `DataComponents.CONSUMABLE != null`, or `ItemUseAnimation.EAT`/`DRINK`.

Tests: `LeawindConsumableCheckTest` (food, potions, milk, ominous bottle, honey bottle, custom `CONSUMABLE`, animation-only `EAT`/`DRINK`, non-consumables, not-using, empty stack, null) and `LeawindEatingContractTest` (ASM against pinned `Fpowpwas` verifying `fabric.mod.json`, ungated plugin resolution, `Bridge#isEating` bytecode, `MinecraftSchedulingIntegration` call sites, and `BridgeEatingMixin` annotations).

## Heavy Crossbow back-slot scale (`heavycrossbow`)

Gate: `weaponmaster_ydm` `4.4.3` exactly (shipped in `weaponmaster_ydm-fabric-26.2-4.4.4.jar`, Modrinth `qi1sj2da` version `eqYaSG8r`); other versions WARN and stay unpatched; absent mod is silent.

- **`WeaponMasterRenderHelperMixin`** (`remap = false`, string target `yourdailymodder.weaponmaster.itemlayers.RenderHelper`) hooks `renderCrossbowItem` and, for `archers:{,netherite_,ruby_,aether_}heavy_crossbow` (`HeavyCrossbowBackSlot`), scales by `0.5` and compensates half of `crossbow_32.json`'s `thirdperson_righthand` translation (`[+0.0625, +0.003125, -0.09375]`) so back-slot heavy crossbows match `crossbow_16.json` size/pivot without altering in-hand third-person size.
- Tests: `HeavyCrossbowContractTest` (ASM against pinned `eqYaSG8r` jar).

## Boat water mask (`boatmask`)

Repairs the FA/EMF water mask for 108 boat layers from Pyrite, Promenade, Wilder Wild, BetterEnd and
BetterNether. BetterEnd and BetterNether are unpinned (any version, no `wover-item` requirement); the other
providers stay exact. Keep plugin gates in `BoatWaterMaskProfiles` free of Minecraft model classes.

- EMF is deliberately not gated by version or hash (owner decision, 4 Dec 2026): the defect comes from
  Fresh Animations' `boat_patch.jem`, and it reproduced on every EMF release probed (3.3.11, 3.3.12,
  3.3.15, 3.3.16, 3.3.17). The plugin logs `Enabled the boat water-mask fix for EMF <version> (EMF is not version-gated)`,
  plus a WARN when EMF is not `LAST_PROBED_EMF_VERSION` (3.3.17; bump it after a probe run).
- A reflection failure on `EMFModelPartRoot` (`LinkageError` included) returns an unknown root and logs one
  WARN. The per-renderer hull, EMF water-root, reflection and resource-SHA checks keep it fail-closed; do
  not weaken them.
- Provider artifact fingerprints may be cached; selected resource provenance must be checked on renderer
  construction so reloads reevaluate it. Preserve custom hulls, vanilla animated boats, and the explicit
  provider/layer allowlist. BetterX raft renderers and BloomingNature's custom renderer have different
  contracts.

Probe runner (`tools/boat-water-mask-probe`):
- Needs an audited inventory with artifact path, metadata version and SHA-256; explicit EMF overrides must
  supply all three. It verifies every JAR before creating a fresh fixture and discovers Biolith through the
  inventory. Results and logs stay under the ignored build directory. No inventory survives between
  sessions; build one from `pack.lock.json`. Each inventory `path` must end in the lock filename: the
  pipeline cache's `sha256/` entries have no `.jar` extension, and Fabric Loader silently skips them,
  which surfaces only as a `NoSuchElementException` in the runtime-provenance stage.
- The GLFW close guard, bounded wait for non-daemon pool threads, and fixture-only FrozenLib
  `packDownloading` setting exist only for deterministic probe shutdown; never copy them into production.
- `--minecraft-root` default (`%APPDATA%\.minecraft-lampas`) no longer exists (16 Oct 2026). It needs
  `versions/26.2/26.2-client.jar`, a `libraries/` tree holding only the 26.2 classpath (every JAR under it
  is added — never point it at Prism's whole `libraries`), `natives/` and `assets/` with index 32. The
  2026-10-16 runs hardlinked PrismLauncher's `net.minecraft` 26.2, LWJGL 3.4.1, Fabric Loader 0.19.5 and
  intermediary from `PrismLauncher/meta` and junctioned `assets`. Prism has no Fabric Loader 0.20.1, so the
  2026-12-04 runs took it, ASM 9.10.1 and sponge-mixin 0.17.5 from the Gradle cache, and LWJGL 3.4.1
  Windows x64 natives from Prism.
- `BoatWaterMaskProbe.java` names the three Fresh Animations pack filenames (`FA_*_PACK_SUFFIX`); a Fresh
  Animations update needs them bumped, or stage ON-1 fails with `required resource pack is not available`.

Fingerprints, run history and verification: `docs/boat-water-mask.md`.

## Plasmo Voice default Push-to-Talk keybind (`plasmovoiceptt`)

Gate: `PlasmoVoicePttMixinPlugin` — applies whenever `plasmovoice` is installed, with no version gate;
logs a `WARN` naming the installed version on any release other than the audited `2.2.2`, and is silent
when absent.

- Upstream `su.plo.voice.client.config.hotkey.ConfigHotkeys#<init>()V` registers
  `key.plasmovoice.proximity.ptt` with default keycode `342` (`GLFW_KEY_LEFT_ALT`), which collides with
  Spell Engine's `Alt+1..9` spell hotbar modifier.
- `ConfigHotkeysMixin` (`remap = false`, string target `su.plo.voice.client.config.hotkey.ConfigHotkeys`)
  uses `@ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 342))` and delegates to
  `PlasmoVoicePttDefault#resolveDefaultKeyCode`, remapping `342` to `86` (`GLFW_KEY_V`).
  `key.plasmovoice.general.mute_microphone` (`77` / `M`) and all other hotkeys are untouched, and any
  explicit user override loaded afterward from `config/plasmovoice/client.toml` via
  `ConfigHotkeys#deserialize` still wins.
- `PlasmoVoicePttContractTest` inspects the pinned `3ULlfeRj` jar with ASM (mod metadata, single `342`
  push on `key.plasmovoice.proximity.ptt`, `77` on `mute_microphone`, `deserialize`, and mixin contract).
  Live dev-client verification confirmed fresh init defaults Proximity Push-To-Talk to `V`.
