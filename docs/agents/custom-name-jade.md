# Custom Name and Jade

| Package | Side | Gate |
|---|---|---|
| `client/jadenameplates` | client | Jade present |
| `client/jadecustomname` | client | client Jade present (Custom Name is server-only in the pipeline) |
| `customname` | common | Custom Name 0.4.4-26.2 exactly |
| `customnamepermissions` | common | Custom Name present, any version; WARNs that another version is unaudited |

## Jade nameplate suppression (`jadenameplates`)

- **`EntityRenderer#submitNameDisplay` is the single funnel for in-world name tags and scoreboard
  below-name text.** `AvatarRenderer` (players) and all standard `EntityRenderer` subclasses delegate to
  the five-argument `submitNameDisplay(EntityRenderState, PoseStack, SubmitNodeCollector,
  CameraRenderState, int offset)`. Wrapping and suppressing `SubmitNodeCollector#submitNameTag` inside it
  hides nameplates and scoreboard text without early-aborting `submitNameDisplay`, preserving Figura's
  `NameplateRenderContext` lifecycle (`begin` at HEAD, `end` at RETURN) and leaving render-state
  extraction and `TextDisplayRenderer` text geometry intact.
- **Custom Name's above-player display creates fake `TextDisplay` passenger entities**, which render via
  `DisplayRenderer.TextDisplayRenderer` and bypass `submitNameDisplay`. To let Jade own above-player
  presentation, `display_above_player.enabled` must remain `false` in `eclipsescustomname.json`.

## Jade ↔ Custom Name display name (`jadecustomname`)

- **Client `Player#getDisplayName()` does not contain Custom Name's formatted name.** Custom Name syncs it
  over `ClientboundPlayerInfoUpdatePacket.UPDATE_DISPLAY_NAME` into `PlayerInfo#getTabListDisplayName()`.
  `ObjectNameProviderMixin` redirects `Entity#getDisplayName()` inside `ObjectNameProvider#getEntityName`
  to `JadeCustomNameResolver`. Activate when Jade is present, without requiring local
  `eclipsescustomname`; missing TAB names use the vanilla fallback.
- **Jade's owner line takes the client path whenever it can.** In Jade 26.2.11,
  `AnimalOwnerProvider#shouldRequestData` returns `ClientProxy.shouldFetchFromServer(uuid)`, which is true only
  when `ClientProxy.lookupPlayerName` (Jade's `PlayerNameLookup` over `Minecraft.services().nameToIdCache()`, with
  an async profile fetch) returns null or `???`. Only then does the server's `streamData` run: an online owner
  goes through `ObjectNameProvider.getEntityName(owner, false)`, i.e. the server's decorated
  `Player#getDisplayName()` (lampas-addons `PlayerDisplayNameMixin`, Custom Name); an offline owner gets
  `PlayerNameLookup.get` as a literal. `AnimalOwnerProvider$Client#appendTooltip` uses the server component if
  present, else `Component.literal(lookupPlayerName(uuid))`, and formats `Component.translatable("jade.owner",
  name)`. The same provider serves every `OwnableEntity` (horses and tameables alike); the horse/parrot
  difference seen in game was the client cache, not the entity type.
- `AnimalOwnerProviderClientMixin` `@ModifyArg`s that translatable call and passes the argument through
  `JadeCustomNameResolver.resolveOwnerArgs`: `ClientPacketListener#getPlayerInfo(String)` on the component's
  string, replaced only when that entry has a tab-list display name. A server-decorated name matches no profile
  name and passes through. Offline owners keep the plain name; fixing that needs a server-side name source for
  offline players.
- `JadeCustomNameContractTest` reads Jade 26.2.11 (test-only, `jade_version`) and pins one translatable call in
  `appendTooltip` and one `getDisplayName` call in `getEntityName`. Both mixins are `require = 1`, so a Jade
  update that changes either fails startup: re-run the contract test and `javap` before bumping Jade.

## Multi-word names (`customname`)

- **Custom Name 0.4.4-26.2 passes `operatorsBypassRestrictions` directly as `spaceAllowed` inside
  `CustomNameUtil#playerNameArgumentToComponent`.** When restrictions are not bypassed,
  `nameArgumentToComponent` truncates at the first ASCII space — `/name nickname The Admin` becomes `The`.
  The mixin changes only that call site's `spaceAllowed` argument to `true`.
- Do not replace this with forcing `bypassRestrictions=true`; max-name-length and blacklist enforcement
  must stay active. The patch intentionally affects `PREFIX`, `NICKNAME` and `SUFFIX` (all three use the
  same path). Spaces are syntax, not a bypass.
- Do not move this fix into `jadecustomname`; Jade is only a display consumer.

## Operator gate (`customnamepermissions`)

**With `require_permissions: false`, Custom Name 0.4.4-26.2 lets any player run `/name other`,
`/name nickname` and `/itemname`.**

- `CustomNameCommands#permissionCheck(node)` returns `CommonPermissions.require(node, GAMEMASTERS)` when
  `requirePermissions()` is true and an always-true predicate otherwise. `register` attaches
  `permissionCheck(CustomNamePermissions.OTHER)` to the `other` literal, and `otherPlayerNameCommand` ANDs
  it onto each `other <type>` literal. `playerNameCommand` attaches `permissionCheck(nameType.getPermission())`
  to each `/name <type>` literal (so `/name nickname` checks `NICKNAME`), and `register` attaches
  `permissionCheck(CustomNamePermissions.ITEM_NAME)` to `/itemname`. `PREFIX`, `SUFFIX` and `ITEM_LORE`
  keep the always-true predicate.
- The fix (HEAD inject on `permissionCheck`) returns `require(node, GAMEMASTERS)` only for the `OTHER`,
  `NICKNAME` and `ITEM_NAME` identities (`CustomNameOperatorNodes`, a reflective bridge). That predicate is a
  lazy `CommonPermissions.check(source, node, level)`: Brigadier's `CommandNode#canUse` calls it on every
  use, and with no provider the Fabric implementation returns `TriState.DEFAULT`, so the vanilla level
  decides (level 2 for `GAMEMASTERS`).
- The own-name commands AND `CommandSourceStack#isPlayer`, so a console-type source cannot use them;
  `/itemname` and `/itemlore` also AND `formattingEnabled`. `/name nickname` also ORs
  `groups.partOfGroup(NICKNAME)`, which is always false while `name_groups` has no `nickname` entries; a
  group added there passes the gate.
- The clear-name click event (`CLEAR_NAME_EVENT`) is not gated: it clears the sender's own name of that
  type. `BYPASS_RESTRICTIONS` is read only in `lambda$updatePlayerName$0`, after
  `operatorsBypassRestrictions()`, through a direct `checkPermission` call; the fix does not touch it.
  `PlayerNameManager.updatePlayerName` is called only by `lambda$updatePlayerName$0` and
  `CustomNameUtil.clearPlayerName`; `clearPlayerName` only by `lambda$menuOrClearPlayerName$0` (with
  `other` true it clears the named player and never opens a menu) and by the clear-name packet handler
  (the sender only). `CustomNamePermissionsMixinTest` pins these sets.
- With `require_permissions` false, `checkPermission` returns true for everyone, so
  `operators_bypass_restrictions: true` would grant bypass to every player, and `name_groups` validation in
  `invalidNameArgument` would be skipped; the pipeline keeps the first off and its groups empty.

Verify: `./gradlew runGameTest` runs `CustomNameOperatorGateGameTests` against the pinned jar with the
production-shaped config in `src/gametest/rundir/config` (copied into `build/run/gameTest` before the
server starts). It asks Brigadier's `canUse` whether `/name other` is usable at level 0, at level 2 and by a
non-operator player; whether `/name nickname` and `/itemname` are refused to that player; and whether
`/name prefix`, `/name suffix` and `/itemlore` stay open to it. A second case ops the mock player at level 2
through `PlayerList.op`, checks the three gated commands, de-ops it and checks again. Without the gate the
level-0 assertion fails with `/name other is usable at permission level 0`.

The GameTest server extends `MinecraftServer`, not `DedicatedServer`, so also do a `runServer` run: it must
log `Enabled the Custom Name 0.4.4-26.2 operator gate on /name other, /name nickname and /itemname` and
`CustomNameCommandsMixin` must apply into `xyz.eclipseisoffline.eclipsescustomname.CustomNameCommands`. An
unaudited version still gets the gate and logs a WARN, so check the three commands by hand after an
upgrade. Not exercised by any test: provider-granted gated nodes, the clear-name click event, and the
`customname:other` node itself.
