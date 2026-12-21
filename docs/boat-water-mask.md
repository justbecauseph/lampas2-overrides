# Boat water-mask compatibility

EMF can replace Minecraft's shared boat water-patch layer with the selected
Fresh Animations `boat_patch.jem` from the `FA+All_Extensions` pack (audited on v1.9.2, v1.10, v1.10.1, v1.10.2 and v1.10.3). That
model uses `var.base_*` animation values from
Fresh Animations hull models. A plain hull from an audited provider can therefore leave
the water patch displaced, causing water outside the hull to be rendered transparent.

The client-only hook runs at the end of each `BoatRenderer(Context, ModelLayerLocation)`
constructor. It preserves the constructor's original models and replaces only the
water patch when every gate passes. The replacement is rebuilt from
`BoatModel.createWaterPatch()` and retains `RenderTypes.waterMask()`.

The audited provider profiles are:

- Pyrite `0.19.2+26.2`: `boat/<name>` and `chest_boat/<name>` for `azalea`,
  `black_stained`, `blue_stained`, `brown_mushroom`, `brown_stained`, `cyan_stained`,
  `dragon_stained`, `glow_stained`, `gray_stained`, `green_stained`, `honey_stained`,
  `light_blue_stained`, `light_gray_stained`, `lime_stained`, `magenta_stained`,
  `nostalgia_stained`, `orange_stained`, `pink_stained`, `poisonous_stained`,
  `purple_stained`, `red_mushroom`, `red_stained`, `rose_stained`, `star_stained`,
  `white_stained`, and `yellow_stained`.
- Promenade `5.6.0`: `boat/{sakura,maple,palm}` and
  `chest_boat/{sakura,maple,palm}`.
- Wilder Wild `4.3.3`: `boat/{baobab,willow,cypress,palm,maple}` and
  `chest_boat/{baobab,willow,cypress,palm,maple}`.
- BetterEnd (any version): `boat/<name>_boat` and
  `chest_boat/<name>_chest_boat` for `dragon_tree`, `helix_tree`, `jellyshroom`,
  `lacugrove`, `lucernia`, `mossy_glowshroom`, `pythadendron`, `tenanea`, and
  `umbrella_tree`.
- BetterNether (any version): `boat/<name>_boat` and
  `chest_boat/<name>_chest_boat` for `anchor_tree`, `crimson`, `gloomwood`,
  `mushroom_fir`, `nether_mushroom`, `nether_sakura`, `rubeus`, `stalagnate`,
  `warped`, `wart`, and `willow`.

These profiles cover 108 ordinary and chest-boat model-layer IDs.

The BetterEnd `end_lotus` and BetterNether `nether_reed` raft layers are excluded because
their providers construct `RaftRenderer`, which has a different rendering contract.
BloomingNature is also excluded from this phase because its installed renderer does not
construct the shared water patch; it needs a separate repair target.

Activation requires EMF (any version) and at least one supported provider. EMF is not gated by
version or artifact hash since 1.0.40: the defect comes from the Fresh Animations model EMF selects,
and every EMF release probed (3.3.11, 3.3.12, 3.3.15, 3.3.16, 3.3.17) reproduces it. Under an EMF other than 3.3.17, the
last release probed, the plugin logs a WARN and still applies. If a later EMF release renames the
reflected root members (or they fail to link), every renderer keeps its mask and the fix logs one WARN. Pyrite
requires artifact SHA-256
`f1dda268aa6fda22e8f3c3b2540c1876f7682b23516240990a77e4768ad9448b`. Wilder Wild `4.3.3`
additionally requires artifact SHA-256
`dfcc128df21715b20fe86bba18c5b9f731a66d3854269044ead125f6f9c20204`. The artifact result
is cached per loaded mod container, while selected resources are checked on each renderer
construction so a resource reload cannot reuse an old pack decision.

For each renderer, the hook checks the model-layer namespace, path, and `main` layer against
the profile, then inspects the actual hull root. A plain `ModelPart` is eligible; an EMF hull
with custom model or animation content, an unknown root implementation, or failed reflection
is left untouched. The existing water root must be the EMF root whose directory context reports
the selected identifier `minecraft:optifine/cem/boat_patch.jem`, with both custom model and
animation markers set. The resource manager must resolve that identifier and its bytes must
match SHA-256 `4d924242a3787ca708b0165961078bcf91bd455d0bb881a10b9a28a0a3fa725b`.

JUnit tests cover every provider's positive layer allowlist, entity-style and raft exclusions,
version and resource failures, custom-root gate inputs, artifact path and hash checks, and
geometry equality with the vanilla water patch. The isolated client probe checks the reflective
EMF roots, actual selected resource provenance, constructor behavior across resource reloads,
and the resulting renderer model state. No visual or shader run is recorded for any EMF release.

## Verification — 2026-10-06

The current pipeline inventory selects EMF `3.3.11`, ETF `7.2.5`, Wilder Wild `4.3`,
FrozenLib `3.0.1`, Fabric API `0.161.0+26.2`, and Architectury `21.1.11`.
The new runner reads that inventory and verifies full SHA-256 and Fabric metadata for every
copied mod, and full SHA-256 for the three selected FA packs. A missing inventory path for
FA Player falls back to its installed filename and still requires the inventory's exact digest.
Each run is retained in a fresh `build/boat-mask-probe/<run-id>/` directory.

The unpatched baseline uses no overrides artifact or development output. Runtime checks require
one exact PATH origin, metadata version, and matching full-JAR digest for every fixture mod.
With FA Extensions enabled, all 108 supported provider hulls remained plain while their shared
water masks were EMF models with non-vanilla geometry. With Extensions disabled, their masks
returned to vanilla geometry. The baseline completed ON-1, OFF, ON-2 and OFF-2 with PASS
and normal process exit `0`. This reproduces the incompatible model condition on the current
artifacts; an absent version gate alone was not used to establish a defect.

The patched probe used exactly one production JAR, SHA-256
`7efacfbb125d93ab9eb17de2d796c61feaf3d04547cd62294f1ba0f5ad319a71`. All four strict stages
completed with PASS and process exit `0`. Every supported mask matched vanilla geometry:
Pyrite 52, Promenade 6, Wilder Wild 10, BetterEnd 18 and BetterNether 22. Recorded hull
geometry signature prefixes matched the baseline for all 134 inspected renderers, and the 26 control
and excluded renderer snapshots remained identical. Vanilla oak retained its EMF hull and mask
with Extensions enabled. The boat mixin's application and each exact runtime PATH origin and
digest were verified. Both fixture configs retained `pack_downloading.disabled` after launch.
The ten focused JUnit tests, three runner identity rejection cases, four existing FrozenLib
fixture-config helper cases, Python syntax check and scoped `git diff --check` passed.
Input identities, result/log hashes, root contracts, bytecode contracts and the comparison are
recorded in [`docs/evidence/boat-water-mask-3.3.11.json`](evidence/boat-water-mask-3.3.11.json).

`javap` confirmed EMF `3.3.11` retains `EMFModelPartRoot#getRoot`, the public custom-model,
custom-animation and directory fields, and `EMFDirectoryHandler#getFinalFileLocation`.
Wilder Wild `4.3` registers all ten audited `main` layers and constructs `BoatRenderer` with
the same two-argument descriptor for each of them. The production renderer hook and its
resource, hull and geometry conditions are unchanged.

On 2026-10-13 the baseline and one built production JAR were tested against the then-current pack
2.3.29 inventory (BetterEnd and BetterNether `26.201.3`). For current runs, use the commands in the
2026-10-16 section, which pass `-MinecraftRoot`:

```powershell
./tools/boat-water-mask-probe/run.ps1 -Mode baseline -Strict `
  -InventoryPath build/pipeline-validation-2026-10-13/inventory.json
./tools/boat-water-mask-probe/run.ps1 -Mode patched -Strict `
  -InventoryPath build/pipeline-validation-2026-10-13/inventory.json `
  -OverrideArtifactPath build/libs/lampas2-overrides-1.0.1.jar
```

The runner launches installed Minecraft and Fabric Loader through plain `KnotClient`; it does
not run Gradle or include development class/resource directories. Patched mode requires exactly
one selected production overrides JAR and verifies its runtime origin and hash plus the boat
mixin's application log. Baseline mode rejects any overrides mod. Both modes require every
stage PASS, a result artifact and process exit `0`. The existing bounded shutdown guard remains
fixture-only. The runner disables FrozenLib pack downloading only in the fresh fixture.

The current structural probe does not launch a world, row provider boats, capture screenshots,
or activate a shader. Current gameplay, visual rendering, shader behavior and live installed-client
acceptance remain unverified for EMF `3.3.11` and Wilder Wild `4.3`.

## Update — 2026-10-13 BetterX 26.201.3

BetterEnd and BetterNether moved from `26.201.2` to `26.201.3`. The profiles above now name
`26.201.3` with `wover-item` `26.201.3`. Pipeline lock `2.3.29` records
`better-end-26.201.3.jar` (SHA-256 `4f43af115334e6353c9fe20a4eb2e7478ff69ef58580960548ccd88d028386c1`)
and `better-nether-26.201.3.jar` (SHA-256 `6b9811ea1ba6a266a0929656fcafa42b43e6a5044d0cc47d339914fff56023ab`).

Every archive entry whose path contains `boat` is byte-identical between the `26.201.2` and
`26.201.3` JARs: 112 entries in BetterEnd and 136 in BetterNether. In `wover-item-api`, only
`BoatRendererBuilder.class` and `fabric.mod.json` changed, and `javap -c` output for
`BoatRendererBuilder` is identical between the two versions.

Both strict probe modes then ran against a fresh 2.3.29 inventory
(`build/pipeline-validation-2026-10-13/inventory.json`), which also selects FrozenLib `3.0.3`.
The unpatched baseline (`20261013T061410Z-baseline-17af85d6`) completed ON-1, OFF, ON-2 and OFF-2
with PASS and exit `0`. With FA Extensions enabled, all 18 BetterEnd and 22 BetterNether hulls
stayed plain while their water patch was the selected `boat_patch.jem` EMF root, so the defect
persists on `26.201.3`. The patched run (`20261013T062425Z-patched-3c042eaf`) used the production JAR
with SHA-256 `53e278ad3914af9183eec1c87f78f3a82368138acc24065924b006d5568c5e4f`. `BoatRendererMixin` applied, all four
stages passed with exit `0`, and every supported mask matched vanilla geometry: Pyrite 52,
Promenade 6, Wilder Wild 10, BetterEnd 18 and BetterNether 22. The four raft layers,
BloomingNature, and vanilla boats with EMF hulls kept their masks unchanged. Gameplay, visual
rendering and shader behavior remain unverified.

## Update — 2026-10-16 EMF 3.3.12 and Wilder Wild 4.3.3

Pack `2.3.44` moved EMF from `3.3.11` to `3.3.12` (SHA-256
`3a45fb9b028f6e2303438c74e91410223e8af503637956d876a75dd4f9af4af5`) and Wilder Wild from `4.3` to
`4.3.3` (SHA-256 `dfcc128df21715b20fe86bba18c5b9f731a66d3854269044ead125f6f9c20204`). The profiles
above now name those versions and hashes; `3.3.11` and `4.3` are retired.

EMF `3.3.12` changes 9 of 302 archive entries: `fabric.mod.json`, `MixinEntity` (its entity variable
map is now an `Object2FloatOpenHashMap`) and the animation-math compiler (`EMFMath`, `ASMParser`,
`MultiASMAnimationHandler`, `MathBinaryExpressionComponent`). `EMFModelPartRoot` and
`EMFDirectoryHandler` are byte-identical, so the reflected `getRoot`, custom-model, custom-animation
and directory members are unchanged. Wilder Wild `4.3.3` changes only `fabric.mod.json`, the manifest,
and boat entity/item registration in `WWEntityTypes` and `WWItems`; every client class is byte-identical.

`%APPDATA%\.minecraft-lampas` no longer exists on the workstation, so both runs used a launcher-style
root assembled with hardlinks from PrismLauncher's `net.minecraft` 26.2, LWJGL 3.4.1 and Fabric Loader
0.19.5 libraries, passed with `-MinecraftRoot`. Its client JAR (`40896ee9…`), Fabric Loader (`93044e4d…`)
and Mixin (`1f0ae44d…`) match the 2026-10-06 runs. The pack 2.3.44 inventory selects EMF `3.3.12`,
ETF `7.2.6`, Wilder Wild `4.3.3`, FrozenLib `3.0.3`, Architectury `21.1.12` and the unchanged
Pyrite, Promenade, BetterEnd and BetterNether profiles.

```powershell
./tools/boat-water-mask-probe/run.ps1 -Mode baseline -Strict -MinecraftRoot <root> `
  -InventoryPath build/pipeline-validation-2026-10-16/inventory.json
./tools/boat-water-mask-probe/run.ps1 -Mode patched -Strict -MinecraftRoot <root> `
  -InventoryPath build/pipeline-validation-2026-10-16/inventory.json `
  -OverrideArtifactPath build/libs/lampas2-overrides-1.0.1.jar
```

The unpatched baseline (`20261016T055244Z-baseline-e096d3b1`) completed ON-1, OFF, ON-2 and OFF-2 with
PASS and exit `0`. With FA Extensions enabled, all 108 supported hulls stayed plain while their water
patch was the selected `boat_patch.jem` EMF root, so the defect persists on EMF `3.3.12`. The patched
run (`20261016T060110Z-patched-e0ca8048`) used the production JAR with SHA-256
`2f0ac7bd040d790349927a18537a25c4b28b6f19545abe513bd381bd62fd6caf`. `BoatRendererMixin` applied and
all four stages passed with exit `0`. With FA enabled, exactly the 108 supported renderers changed to
vanilla mask geometry (Pyrite 52, Promenade 6, Wilder Wild 10, BetterEnd 18, BetterNether 22); hull
geometry signatures matched the baseline for all 134 renderers, and the FA-off stages were identical to
the baseline. Rafts, BloomingNature and vanilla boats were unchanged. Gameplay, visual rendering and
shader behavior remain unverified. The audit is recorded in
[`docs/evidence/current-pipeline-audit-2026-10-16.json`](evidence/current-pipeline-audit-2026-10-16.json).

## Update — 2026-10-19 BetterX 26.201.4

Pack `2.3.61` moved BetterEnd, BetterNether, BCLib and WorldWeaver from `26.201.3` to `26.201.4` and
WunderLib from `26.201.0` to `26.201.2`. The profiles above now name `26.201.4` with `wover-item`
`26.201.4`; `26.201.3` is retired. The lock records `better-end-26.201.4.jar` (SHA-256
`57de78dfc39f23b28d4ef7daea7ea5ec2162f6dd5f05362fe21fb62e7f5d2849`), `better-nether-26.201.4.jar`
(SHA-256 `aa282c5c643e590c778b5dc021435b624fadbb281b39bc64c7ea231f9310978f`) and
`worldweaver-26.201.4.jar` (SHA-256 `e35a4c281b8aa1384be79a5f81b8cdfc175b06343dc2143200c76c46e5500218`).

Every archive file whose path contains `boat` is byte-identical between the `26.201.3` and `26.201.4`
JARs: 112 in BetterEnd and 136 in BetterNether. The nested `wover-item-api-26.201.4.jar` has the same
entry list as `26.201.3`; only `fabric.mod.json` (version) and `EnchantmentUtils.class` differ, so
`BoatItemDefinition`, `BoatRendererBinding`, `BoatRendererBuilder` and `ClientBoatRenderBootstrap` are
byte-identical.

Both strict probe modes ran against a pack 2.3.61 inventory
(`build/pipeline-validation-2026-10-19/inventory.json`) with a launcher-style root assembled as in the
2026-10-16 runs; client (`40896ee9…`), Fabric Loader (`93044e4d…`) and Mixin (`1f0ae44d…`) match. The
inventory must point at files carrying the lock filename: the pipeline cache's `sha256/` entries have no
`.jar` extension, and Fabric Loader silently skips them.

The unpatched baseline (`20261019T074409Z-baseline-1cec9800`) completed all four stages with PASS and
exit `0`; with FA Extensions enabled all 108 supported hulls stayed plain while their water patch was
the selected `boat_patch.jem` EMF root. The patched run (`20261019T074555Z-patched-35841075`) used the
production JAR with SHA-256 `ce6ddf535f9b258704bed799be78bc9597991f98a013fda921ffcdeacff7bb6f`.
`BoatRendererMixin` applied and all four stages passed with exit `0`. With FA enabled, exactly the 108
supported renderers changed to vanilla mask geometry (Pyrite 52, Promenade 6, Wilder Wild 10,
BetterEnd 18, BetterNether 22); hull geometry signatures matched the baseline for all 134 renderers,
and the FA-off stages were identical to the baseline. Gameplay, visual rendering and shader behavior
remain unverified. The audit is recorded in
[`docs/evidence/current-pipeline-audit-2026-10-19.json`](evidence/current-pipeline-audit-2026-10-19.json).

## Update — 2026-11-01 BetterEnd and BetterNether unpinned

Pack `2.5.4` moved BetterEnd, BetterNether, BCLib and WorldWeaver from `26.201.4` to `26.201.5`, which
dropped both providers from the exact-version gate. Every archive file whose path contains `boat` is
byte-identical between `26.201.4` and `26.201.5` (112 files in BetterEnd, 136 in BetterNether), and the nested
`wover-item-api-26.201.5.jar` differs from `26.201.4` only in `fabric.mod.json`. BetterX boat code has not
changed in a functional way since `26.201.2` (the `26.201.3` `BoatRendererBuilder` differed only outside
`javap -c`), so the BetterEnd and BetterNether profiles no longer pin a version
and the `wover-item` companion requirement is removed. Their layer allowlist and every runtime check (plain
vanilla hull root, active EMF `boat_patch.jem` root, selected resource SHA-256, EMF 3.3.12 artifact) still
apply; Pyrite, Promenade and Wilder Wild stay pinned. A BetterX release that changes its boat hulls to EMF
models is left untouched by the hull check, but one that renames or adds layers is not covered until the
allowlist is updated.

Fresh Animations Extensions moved to `v1.10` in the same pack; its `boat_patch.jem` still has SHA-256
`4d924242a3787ca708b0165961078bcf91bd455d0bb881a10b9a28a0a3fa725b`. No boat probe ran for this change.
The audit is recorded in
[`docs/evidence/current-pipeline-audit-2026-11-01.json`](evidence/current-pipeline-audit-2026-11-01.json).

## Update — 2026-12-04 EMF 3.3.15, version gate removed

Pack `2.6.73` moved EMF from `3.3.12` to `3.3.13` and pack `2.6.74` to `3.3.15` (SHA-256
`04f2a2a4d7b8ba5f6a3459eaa9bfbb679365009f02fb4c508536b8be89d2b39b`). Under the exact 3.3.12 profile
the plugin stopped applying, so the displaced mask was back in the pack from 2.6.73. In 1.0.40 the
EMF version and artifact gate is removed (owner decision): `BoatWaterMaskMixinPlugin` applies when
EMF is loaded and a supported provider matches, logs the EMF version it found, and WARNs when it is not
3.3.15. A reflection failure on `EMFModelPartRoot`, `LinkageError` included, now leaves the renderer
untouched with one WARN instead of escaping the constructor hook. Pyrite, Promenade and
Wilder Wild keep their exact profiles.

EMF `3.3.15` changes 66 classes against `3.3.12`, `EMFModelPartRoot` and `EMFModelPart` among them,
but `getRoot`, `containsCustomModel`, `containsCustomAnims` and `directoryContext` keep their
signatures and `EMFDirectoryHandler` is byte-identical. Fresh Animations Extensions `v1.10.1` still
ships `boat_patch.jem` with SHA-256 `4d924242a3787ca708b0165961078bcf91bd455d0bb881a10b9a28a0a3fa725b`.

Both strict probe modes ran against a pack 2.6.86 inventory
(`build/pipeline-validation-2026-12-04/inventory.json`: EMF 3.3.15, ETF 7.2.8, Pyrite 0.18.3+26.2,
Promenade 5.6.0, Wilder Wild 4.3.3, FrozenLib 3.0.3, BetterEnd/BetterNether/BCLib/WorldWeaver 26.201.6,
WunderLib 26.201.2, Biolith 3.7.0-beta.1, BloomingNature 1.1.11, Architectury 21.2.14, Fabric API
0.161.0+26.2, FA 1.11.2, FA Extensions v1.10.1, FA Player v1.1) on a root assembled from Prism's 26.2 and
LWJGL 3.4.1 libraries and Fabric Loader 0.20.1 from the Gradle cache. The probe's Fresh Animations
pack filenames were bumped to the current releases first.

The unpatched baseline (`20261204T125450Z-baseline-fc3e40ab`) passed all four stages with exit `0`;
with FA enabled all 108 supported hulls were plain while their water patch was the selected
`boat_patch.jem` EMF root, so the defect persists on EMF `3.3.15`. The patched run
(`20261204T130802Z-patched-c601d83c`) used the 1.0.40 JAR (SHA-256
`04e137047186cf9b822aebc7cb4ba58fe37ffd8682a63bf364b8464531de5333`), logged `Enabled the boat
water-mask fix for EMF 3.3.15 (EMF is not version-gated)` and applied `BoatRendererMixin`; all four
stages passed with exit `0`. In both FA-on stages exactly the 108 supported renderers changed, each to
the vanilla mask geometry (Pyrite 52, Promenade 6, Wilder Wild 10, BetterEnd 18, BetterNether 22); hull
geometry matched the baseline for all 134 renderers, and the FA-off stages were identical to the
baseline. Gameplay, visual rendering and shader behavior remain unverified. The audit is recorded in
[`docs/evidence/current-pipeline-audit-2026-12-04.json`](evidence/current-pipeline-audit-2026-12-04.json).

## Update — 2026-12-06 Fresh Animations Extensions v1.10.2

The pack moves Fresh Animations Extensions from `v1.10.1` to `v1.10.2`. `assets/minecraft/optifine/cem/boat_patch.jem`
in `FA+All_Extensions-v1.10.2.zip` has the same SHA-256
(`4d924242a3787ca708b0165961078bcf91bd455d0bb881a10b9a28a0a3fa725b`), and `boat.jem` and `chest_boat.jem` are
unchanged, so `EXPECTED_MASK_SHA256` stays as it is. The probe's `FA_RESOURCE_PACK_SUFFIX` now names the
`v1.10.2` file. The probe was not rerun against `v1.10.2`.

## Update — 2026-12-09 EMF 3.3.16 and Pyrite 0.19.0+26.2

Pack `2.6.93` moved Pyrite from `0.18.3+26.2` to `0.19.0+26.2` (adding dependency `asphodel_api`
`1.4.3+26.2`, JAR SHA-256 `4cb89cd4f4a42905b381f2dc9852a148c20ab33b403f78ed3193b0c5ee03c5c1`), and pack
`2.6.96` moved EMF from `3.3.15` to `3.3.16` (SHA-256
`d3ee123cd5fd2bb45e70743bbd8735f78ee7a53aee3f889187361458c2b4a671`). Because Pyrite's profile is
exact-gated, all 52 Pyrite boat layers were skipped on `0.19.0+26.2` until updated. In `1.0.43`,
`BoatWaterMaskProfiles` updates Pyrite's profile to `0.19.0+26.2` (SHA-256
`9b49c8beaab9e6d40128be311796aade8df7c94ded6f422b3ea46601ef0bea2e`), bumps `LAST_PROBED_EMF_VERSION`
to `3.3.16`, and `tools/boat-water-mask-probe/run.py` includes `asphodel_api` in `MOD_IDS`.

`javap` confirms EMF `3.3.16` keeps `EMFModelPartRoot#getRoot`, `containsCustomModel`, `containsCustomAnims`,
`directoryContext`, and `EMFDirectoryHandler#getFinalFileLocation` unchanged.

Both strict probe modes ran against the pack `2.6.96` inventory
(`build/pipeline-validation-2026-12-09/inventory.json`, SHA-256
`6be55876e90d855b631979964219c734bad6e4d8216ca430164131b992b7a215`, including EMF `3.3.16`, ETF `7.2.9`,
Asphodel API `1.4.3+26.2`, Pyrite `0.19.0+26.2`, Fabric API `0.161.1+26.2`, and FA Extensions `v1.10.2`) on
the Prism/Gradle-cache launcher root. The unpatched baseline (`20261209T033138Z-baseline-109cba40`,
result SHA-256 `f65e0edd58b23c8d013f678f4c25ab9cf16505f4bfda33a35f45633dd595b763`) passed all four stages
with exit `0`, reproducing the displaced `boat_patch.jem` EMF water root on all 108 plain hulls. The
patched run (`20261209T033354Z-patched-bd705f94`, result SHA-256
`a5345712a266da21879365d1892b4fc84ca1008e3307c417f24344180a5073a3`) used the `1.0.43` JAR (SHA-256
`d39aae3f6e2bbdeb2a0c5327750bdf759cbd0f405154dfa12608092bec0e9c11`), logged `Enabled the boat water-mask
fix for EMF 3.3.16 (EMF is not version-gated)` with no unprobed-EMF `WARN`, applied `BoatRendererMixin`,
and restored vanilla mask geometry on all 108 supported renderers (Pyrite 52, Promenade 6, Wilder Wild 10,
BetterEnd 18, BetterNether 22) in `ON-1` and `ON-2` while keeping hull geometry and all 26 control/excluded
renderers identical to baseline (`OFF` and `OFF-2` matched baseline). Gameplay, visual rendering, and shader
behavior remain unverified. Recorded in
[`docs/evidence/current-pipeline-audit-2026-12-09.json`](evidence/current-pipeline-audit-2026-12-09.json).

## Update — 2026-12-16 Pyrite 0.19.1+26.2 and Fresh Animations Extensions v1.10.3

Pack `2.7.17` moved Pyrite from `0.19.0+26.2` to `0.19.1+26.2` (SHA-256
`d08a135c45f37bfefb4b8020c4daf453440bc5986ad99f5c93659d90163031b9`, with `asphodel_api` `1.4.4+26.2` and
ETF `7.2.10`) and Fresh Animations Extensions from `v1.10.2` to `v1.10.3` (`FA+All_Extensions-v1.10.3.zip`,
same `boat_patch.jem` SHA-256 `4d924242a3787ca708b0165961078bcf91bd455d0bb881a10b9a28a0a3fa725b`).
In `1.0.46`, `BoatWaterMaskProfiles` updates Pyrite's profile to `0.19.1+26.2` and the new artifact
SHA-256, and `BoatWaterMaskProbe.java` updates `FA_RESOURCE_PACK_SUFFIX` to `FA+All_Extensions-v1.10.3.zip`.
All 52 Pyrite boat/chest-boat item definitions and `PyriteFabricClient` bytecode are unchanged (`PyriteClient`
only made `EVENTS` static).

Both strict probe modes ran against the pack `2.7.17` inventory
(`build/pipeline-validation-2026-12-16/inventory.json`, SHA-256
`7df1dcb03f69b81d4e442fe42ef68155d03aa4a0fa39aa4cb6daa7cd9e35aef7`, including EMF `3.3.16`, ETF `7.2.10`,
Asphodel API `1.4.4+26.2`, Pyrite `0.19.1+26.2`, Fabric API `0.161.2+26.2`, and FA Extensions `v1.10.3`)
on a fresh launcher-style root assembled under `build/boat-mask-probe/mcroot` from PrismLauncher's `26.2`
libraries, natives, and assets. The unpatched baseline (`20261216T103239Z-baseline-7ca644d5`, result SHA-256
`4156aeaf09e51e5301fa39462cd70860930961e330b54dd32c9b501a60595c6b`) passed all four stages with exit `0`,
reproducing the displaced `boat_patch.jem` EMF water root on all 108 plain hulls. The patched run
(`20261216T103437Z-patched-ef32cb99`, result SHA-256
`14e8112d5a8e2c2810aa8d4d62389b169be5831255ca97981774f69704c2d94c`) used the `1.0.46` JAR (SHA-256
`cf094708cdc1ec19ccd1089e90eef1a10f69b55d8c6346590d839bc7fed81dfb`), logged `Enabled the boat water-mask
fix for EMF 3.3.16 (EMF is not version-gated)` with no unprobed-EMF `WARN`, applied `BoatRendererMixin`,
and restored vanilla mask geometry on all 108 supported renderers (Pyrite 52, Promenade 6, Wilder Wild 10,
BetterEnd 18, BetterNether 22) in `ON-1` and `ON-2` while keeping hull geometry and all 26 control/excluded
renderers identical to baseline (`OFF` and `OFF-2` matched baseline). Gameplay, visual rendering, and shader
behavior remain unverified. Recorded in
[`docs/evidence/current-pipeline-audit-2026-12-16.json`](evidence/current-pipeline-audit-2026-12-16.json).

## Update — 2026-12-17 Pyrite 0.19.2+26.2

Pack `2.7.20` moved Pyrite from `0.19.1+26.2` to `0.19.2+26.2` (SHA-256
`f1dda268aa6fda22e8f3c3b2540c1876f7682b23516240990a77e4768ad9448b`). In `1.0.47`, `BoatWaterMaskProfiles`
updates Pyrite's profile to `0.19.2+26.2` and the new artifact SHA-256. Every JAR entry except
`fabric.mod.json` is byte-identical to `0.19.1+26.2`, including all 52 Pyrite boat/chest-boat definitions
and all bytecode.

Both strict probe modes ran against the pack `2.7.20` inventory
(`build/pipeline-validation-2026-12-17/inventory.json`, SHA-256
`495c321afa913554be2bda3818b1a08754c652b170a18e84317c6d8ee4f011b8`, including EMF `3.3.16`, ETF `7.2.10`,
Asphodel API `1.4.4+26.2`, Pyrite `0.19.2+26.2`, Fabric API `0.161.2+26.2`, and FA Extensions `v1.10.3`)
on `build/boat-mask-probe/mcroot`. The unpatched baseline (`20261217T110045Z-baseline-e0ed6466`, result
SHA-256 `0312be37cfbef46551a49bd1e53cf6b01aca0a81c36eb27a279ffb15f9ae6548`) passed all four stages with
exit `0`, reproducing the displaced `boat_patch.jem` EMF water root on all 108 plain hulls. The patched
run (`20261217T110226Z-patched-4e272e3b`, result SHA-256
`5740eb3ec9604f947eca91c41d31a4be63359fbd7dc37e7ddca65d6cdbb07275`) used the `1.0.47` JAR (SHA-256
`14f97dc573a3f4ff093ec1308a11e01ac3ab9a48d78698235557560a18bc4604`), logged `Enabled the boat water-mask
fix for EMF 3.3.16 (EMF is not version-gated)` with no unprobed-EMF `WARN`, applied `BoatRendererMixin`,
and restored vanilla mask geometry on all 108 supported renderers (Pyrite 52, Promenade 6, Wilder Wild 10,
BetterEnd 18, BetterNether 22) in `ON-1` and `ON-2` while keeping hull geometry and all 26 control/excluded
renderers identical to baseline (`OFF` and `OFF-2` matched baseline). Gameplay, visual rendering, and shader
behavior remain unverified. Recorded in
[`docs/evidence/current-pipeline-audit-2026-12-17.json`](evidence/current-pipeline-audit-2026-12-17.json).

## Update — 2026-12-21 EMF 3.3.17

Pack `2.7.26` moved EMF from `3.3.16` to `3.3.17` (SHA-256
`6c6d71b8e36b46f4c3787465cc4d11cc3cc3d4ba8caa3a862ee2c6ab24f7aeda`), ETF from `7.2.10` to `7.2.11`
(SHA-256 `9c9f2514ffbe0eaae0a221c77775de8e79717b742e85571ddbd20e9a55759440`), and
Asphodel API from `1.4.4+26.2` to `1.4.5+26.2` (in `2.7.24`). `javap` confirmed EMF `3.3.17` retains
`EMFModelPartRoot#getRoot`, `containsCustomModel`, `containsCustomAnims`, `directoryContext`, and
`EMFDirectoryHandler#getFinalFileLocation`. In `1.0.50`, `BoatWaterMaskProfiles.LAST_PROBED_EMF_VERSION`
updates from `3.3.16` to `3.3.17`.

Both strict probe modes ran against `build/pipeline-validation-2026-12-21/inventory.json` (SHA-256
`d25defd430035d28e3067e002f70957b6d1973af512d4a2c472a386a9637c8c3`, including EMF `3.3.17`, ETF `7.2.11`,
Asphodel API `1.4.5+26.2`, Pyrite `0.19.2+26.2`, Fabric API `0.161.2+26.2`, and FA Extensions `v1.10.3`)
on `build/boat-mask-probe/mcroot`. The unpatched baseline (`20261221T043405Z-baseline-ed6de281`, result
SHA-256 `5f71ec4f2f4e798626eb369b647d38f7b9a41b95029ae92ffc982bc42d539e6e`) passed all four stages with
exit `0`, reproducing the displaced `boat_patch.jem` EMF water root on all 108 plain hulls. The patched
run (`20261221T043434Z-patched-90fe321c`, result SHA-256
`6c602301025768d65ab1c67e5c1db3491715eb72aa319cf71d4b373d5d11af56`) used the `1.0.50` JAR (SHA-256
`f158d3a29344be3d7b3b8dec3fcfa9a9cc134d4addc249b87ff0e4d897307507`), logged `Enabled the boat water-mask
fix for EMF 3.3.17 (EMF is not version-gated)` with no unprobed-EMF `WARN`, applied `BoatRendererMixin`,
and restored vanilla mask geometry on all 108 supported renderers (Pyrite 52, Promenade 6, Wilder Wild 10,
BetterEnd 18, BetterNether 22) in `ON-1` and `ON-2` while keeping hull geometry and all 26 control/excluded
renderers identical to baseline (`OFF` and `OFF-2` matched baseline). Gameplay, visual rendering, and shader
behavior remain unverified. Recorded in
[`docs/evidence/current-pipeline-audit-2026-12-21.json`](evidence/current-pipeline-audit-2026-12-21.json).
