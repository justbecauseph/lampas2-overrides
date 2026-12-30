# Figura features

Packages: `client/figurareplay`, `client/chatheads`, `client/figurapunchy`. All client-only. Figura and
ReplayMod are never build dependencies: every member is resolved by name at runtime (`FiguraApi`,
`ReplayModApi`, `FiguraPortraits`). ReplayMod's 26.2 build comes from a source preprocessor and is
published nowhere Gradle could resolve it; Figura here is a local work-in-progress port whose artifact
moves. Confirm every member and descriptor with `javap` against the jars in `reference-jars.md`.

## Figura ↔ ReplayMod (`figurareplay`)

Gate: `BridgeMixinPlugin` applies the mixins only when both mods are present.

Code:

```
FiguraReplayBridge      entry point, tick loop, animation clock, post-processing hooks
AvatarRecorder          capture side, one Session per recording
AvatarPlayback          playback side, avatar application and ping replay
AvatarIndex, PingLog    on-disk formats
ReplayArchives          zip-level entry copying, for post-processing carry-over
FiguraApi, ReplayModApi members of each mod, resolved by name
ReplayFiles             .mcpr entry read/write via ReplayStudio
mixin/                  each class documents what it hooks and why
```

Fail-loud contract: `FiguraApi.bind()` / `ReplayModApi.bind()` return the name of the first missing
member and the bridge disables itself with that name in the log. The animation-clock redirect requires
all four of its call sites, so an upstream change stops the game at startup naming the target.

Threading: the client thread owns everything except the recorder's serialisation executor, the playback
loader executor, `AvatarRecorder.stop` (also called from netty on `channelInactive`), and `recordPing`
(also called from Figura's websocket thread). Keep it that way, and keep `ReplayFiles` access inside
`synchronized (replayFile)` — ReplayStudio's `ZipReplayFile` uses plain `HashMap`s and ReplayMod's own
save service takes the same lock.

Facts:

- **`MarkerProcessor` runs on most recordings, not rarely.** ReplayMod writes a `_RM_START_CUT`/`_RM_SPLIT`
  marker pair whenever a recording is stopped by hand, and `apply` rebuilds the replay from scratch
  copying only metadata, markers, mod info and resource packs.
- **A single post-processing output keeps the input's filename**, because the input is moved into `raw/`
  first. Never decide "this output is the untouched original" by comparing paths — ask whether the file
  already has the entries.
- **ReplayMod's camera entity has a version-3 UUID** (`nameUUIDFromBytes("ReplayModCamera")`), and
  Figura's `checkInvalidPlayer` rejects anything that is not version 4. So the camera never gets an
  avatar fetched or rendered, for free — no special case needed.
- **`FiguraMod.getLocalPlayerUUID()` returns the camera's UUID during a replay**, which is why `isHost` is
  false for every replayed avatar, including the recorder's own.
- **`AvatarManager.setAvatar` removes the id from `FETCHED_USERS`**, so Figura would re-fetch and clobber
  the injected avatar on the next frame. `AvatarManagerMixin` cancelling `fetchBackend` is what stops that.
- **`Avatar#runPing` queues onto the avatar's event queue and the queued call drops itself if the avatar
  is not `loaded`.** Anything that fires pings must wait for the script.
- **`AvatarManager.getLoadedAvatar` returns null under panic mode and between levels.** Treating that as
  "this player took their avatar off" writes bogus removals into the recording; hence
  `FiguraApi.avatarsQueryable()`.
- **Figura `5ac92281` drops `Avatar#nbt` on non-host cached avatars after `REPLAY_NBT_GRACE_TICKS` (100 ticks).**
  `FiguraApi` binds `Avatar#getOrLoadNbt()` optionally; when `AvatarRecorder` meets a loaded avatar whose
  in-memory `nbt` is already `null` (e.g. recording started mid-session or the avatar went `DORMANT`), it
  marks the avatar seen and reloads NBT from Figura's disk cache on the recorder's background `io` executor
  rather than blocking the client thread or spinning forever waiting for `nbt`.
- **Video export never enters `Minecraft#runTick`**, which is why the bridge counts ticks with its own
  `Minecraft#tick` mixin rather than Fabric's lifecycle event, and drives animations from
  `VideoRenderer#updateForNextFrame`.

Verify: the dev client proves structure (mixins apply, recording writes into the `.mcpr`,
post-processing carries data across), not what an authenticated avatar looks like — never claim Figura
rendering is verified. `MarkerProcessor` and `VideoRenderer` only load when a recording stops or a render
starts, so their mixins appear in `debug.log` only then. `grep "lampas2-overrides/figura-replay"
run/logs/latest.log` shows the bridge's own log. Zip-level and format work can be tested outside the
game: `ReplayArchives` and `PingLog` were verified against real `.mcpr` files from
`run/replay_recordings/`.

## Figura avatars in Chatting chat heads (`chatheads`)

Gate: Figura and Chatting presence only — no Chatting version or artifact-hash gate. Keep required
descriptor checks fail-loud when the upstream contract moves.

Code: `ChatHeadAvatars` (entry point; scopes owner/avatar state to Chatting's complete draw),
`ChatPlayerResolver` (resolves multi-word and custom TAB display names to `PlayerInfo`), `FiguraPortraits`
(Figura's portrait members, resolved by name), `mixin/` (sender detection and the required
`draw`/`drawFace` hooks).

- **Chatting 3.2.5 draws cached heads directly.** `ChatHeads.draw` passes the owner `PlayerInfo` through
  `drawHead` into `drawFace`; both cached textures and skin fallbacks use that boundary. The previous
  `PlayerFaceExtractor` hooks miss cached heads and must not be restored as the main route. Scope state
  to the full draw with cleanup in `finally`; shadow and main calls must draw the avatar once. The
  `draw`, `drawFace` and `detect(ClientPacketListener, String)` descriptors were confirmed against 3.2.11+26.2 with `javap` on 2026-12-25 (`3.2.11` replaced `detect(String)` with `detect(ClientPacketListener, String)`, called from the caching `detect(Component)` wrapper).
- **Figura already replaces skin faces with avatar faces** in the tab list and permissions screen via
  `Avatar#renderPortrait`, using the trick of zeroing the vanilla face's size. Reuse that entry point
  rather than rendering an avatar head by hand, and pass a model scale of twice the face size as its tab
  list does.

## Figura avatars under Punchy! Moves (`figurapunchy`)

Gate: Figura and Punchy! Moves (`punchy_moves`) both present. `AvatarRootPoseMixin` carries Punchy!
Moves' root-part body tilt over to the avatar; without Punchy! Moves the root stays at rest and there is
nothing to carry over.
