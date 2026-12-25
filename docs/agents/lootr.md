# Lootr features

Packages: `lootrfastframes` (common hooks in `src/main`, rendering and client attack handling in
`src/client`) and `lootrtickgate` (common). Lootr, Fast Item Frames and Puzzles Lib are intentional
`compileOnly` dependencies: compile changes against the pinned artifacts in `gradle.properties` and
check against the deployed jars. Do not bundle them or make them mandatory runtime dependencies.

## Lootr item frames → Fast Item Frames blocks (`lootrfastframes`)

Gate: `LootrFastFramesMixinPlugin` applies the common and client mixins only when Lootr and Fast Item
Frames are both present. There is no common mod initializer — the gated mixin config is what installs
the server hooks. The bridge introduces no background executor: common state and interaction stay on
the logical server thread, render-state and attack hooks on the client thread.

Code:

```
LootrFastItemFrame          state bridge mixed into Fast Item Frames' block entity
FixedLootrInstance          preserves the source Lootr entity UUID
LootrFastItemFrameActions   per-player loot, protection, rotation and trigger behavior
LootrFastItemFrameType      Lootr data type registered through ServiceLoader
LootrFastItemFrameWrapper   resolves marked Fast Item Frames block entities for Lootr
mixin/                      conversion, state persistence, interaction and client rendering hooks
```

Hard rule: **preserve Lootr identity during conversion.** A converted frame must inherit the source
entity UUID, reference inventory and opened state. It must remain an `ILootrBlockEntity`, and its
`ILootrType` and wrapper service registrations must remain present; otherwise refreshes, per-player
inventories or Lootr packets stop resolving it.

- **Fast Item Frames discovers convertible entity types through its entity-type tag.** The bridge adds
  `lootr:item_frame` as an optional (`"required": false`) entry in
  `data/fastitemframes/tags/entity_type/item_frames.json`; conversion is then performed by Fast Item
  Frames itself rather than by a duplicate scanner, while leaving the vanilla frame entries intact when
  Lootr is not installed.
- **Conversion must capture Lootr state before the source entity disappears.** The
  `ItemFrameHandlerMixin` tail hook runs after Fast Item Frames places its block entity but while the
  original `LootrItemFrame` argument is still available, allowing the UUID, reference inventory and
  opened state to be transferred.
- **The physical object is a Fast Item Frames block entity, but its logical inventory remains
  Lootr-owned per player.** Never use Fast Item Frames' shared `getItem()` as the authoritative loot
  after conversion. `LootrFastItemFrameActions` resolves the player's `ILootrInventory`, clears only that
  personal slot, fires Lootr triggers and sends Lootr updates.
- **Lootr resolves the converted block through Java services.** The `ILootrType` and
  `ILootrBlockEntityWrapper` files under `META-INF/services/` are runtime behavior, not packaging debris.
  Removing or shading them breaks refresh and packet lookup even though conversion still appears to
  work. They are not behind the mixin gate (see the test-server note below).
- **An emptied frame is not a deleted frame.** After a player takes their item, client rendering can show
  the converted frame as absent or empty. A Lootr refresh repopulates it, and its UUID and Lootr
  properties remain present. Confirm block-entity state before diagnosing this as data loss.
- **Converted frames must implement Lootr's tick scheduling offset contract.** Lootr declares the abstract
  `ILootrContainerInstance#getRandomOffset()` member, including in the pinned 1.24.41.124. The bridge
  delegates it to the converted frame's existing `SimpleLootrInstance`, which lazily chooses and then
  preserves the same `0..19` offset for that live instance. Lootr uses the value for tick scheduling; it
  is not serialized by the helper. Missing this implementation crashes when Lootr's tick path calls the
  interface member on a converted frame.

Verify: all five mixins should appear when a world loads — `ItemFrameBlockEntityMixin`,
`ItemFrameBlockMixin`, `ItemFrameHandlerMixin`, `ClientEventHandlerMixin`, `ItemFrameBlockRendererMixin`.
The first three must also apply on a dedicated server. This selector finds only frames that have not
converted yet (conversion removes the entity and leaves a block entity):

```mcfunction
/data get entity @e[type=lootr:item_frame,sort=nearest,limit=1] Pos
```

Rendering can be verified in the live Fabric server and Prism instance.

## Lootr container tick-delay gate (`lootrtickgate`)

Gate: `LootrTickGateProfile` — exact Lootr 1.24.41.124 mod ID, version and JAR SHA-256; any other Lootr
logs a WARN and the gate stays off. `LootrTickGate` holds Lootr's tick schedule arithmetic with no vendor
types; the mixin is a HEAD inject on static `LootrAPI#handleInstanceTick` that cancels off-schedule
server ticks.

- **Lootr fetches container data before its own tick schedule.** In 1.24.41.124
  `ILootrAPI#handleInstanceTick` calls `LootrAPI.getData` before
  `getCurrentTicks() % (getTickDelay() + getRandomOffset())`, so `tick_delay` throttles decay/refresh but
  not the lookup. `lootrtickgate` moves the check ahead of the lookup; the converted item-frame hook in
  `lootrfastframes` calls the same static method and is covered. Re-audit the bytecode shape
  (`LootrTickGateVendorContractTest`) before widening the version gate.

Verify: dedicated-server startup must log `Enabled version-gated Lootr 1.24.41.124 tick-delay gate`, and
`LootrAPITickGateMixin` must apply to `noobanidus.mods.lootr.common.api.LootrAPI` (with
`-Dmixin.debug.export=true`, the exported `LootrAPI#handleInstanceTick` calls
`handler$…$lampas2$skipUntilLootrTickDelay` before anything else). Any other Lootr version logs `Lootr
<version> is installed but is not the audited 1.24.41.124 artifact; the tick-delay gate remains
disabled`.

A test server needs Fast Item Frames, Puzzles Lib and Forge Config API Port beside Lootr: the
`lootrfastframes` service registrations under `META-INF/services/` are not behind its mixin gate, so
Lootr's `LootrServiceRegistry` fails with `NoClassDefFoundError:
fuzs/fastitemframes/common/init/ModRegistry` and the server does not start without them.
