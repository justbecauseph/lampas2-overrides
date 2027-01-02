# RPG Series spells and crowd control

Common-side. Spell patches are resource patches (`resourcefix/RpgSeriesSpellPatches`, see
`resource-patches.md`); crowd-control immunity is the `crowdcontrol` mixin package.

## Spell patches (81)

Decisions: martial cooldowns ignore haste (D3 P1); twelve crowd-control apply limits raised (D9); Fire
Wall and Meteor burning ground damage x0.4; eleven heals add a share of c x max health (0.15 for Heal,
Holy Shock and Holy Beam, 0.25 for Circle of Healing and Lightwell Heal, 0.1 for the rest; 12% for Flash
Heal); Archer tuning (`entangling_roots` aimed at 20 blocks with caster fallback and `clouds[0].volume.radius`
4.5; `rain_of_arrows` `deliver.meteor.launch_radius` 2.0 → 1.1 and `area_impact.radius` 1.5 → 1.75);
Arcane pack AoE (`arcane_missile` and `arcane_beam` add `area_impact` radius 1.8 with `SQUARED` dropoff,
with `SpellImpacts.performImpacts` excluding the primary target from `lookupAndPerformAreaImpact`); and
FB-57 short-range parity (`fire_scorch` and `arcane_blast` range 16 → 32; `holy_shock` and `heal` 16 → 24).

- **Spells are the synced `minecraft:spell` registry, decoded by Gson.** Clients decode known-pack entries
  from their own copy, so the patches need `side = "both"`. A spell file that needs both the P1 and the D9
  change has one replacement; the registry throws on a duplicate key.
- **The replacements are generated.** `python -I tools/generate_rpg_spell_patches.py --mods <server mods>`
  rebuilds them from the pinned jars and `--check` verifies the committed files. Every upstream spell
  round-trips byte-exactly through `json.dumps(indent=2, ensure_ascii=False)` without a trailing newline,
  so each replacement differs from upstream only in the decided keys. An RPG Series update drops that
  mod's patches with a WARN until they are re-pinned.

### Cooldown haste (D3 P1)

Spell Engine 1.10.9's `SpellParameters.getCooldownDuration` takes `cost.cooldown.duration`, subtracts the
player's `SpellModifiers.cooldownDeduction`, and divides by `SpellPower.getHaste(caster, spell.school)` only
when the result is above 0, the server config's `haste_affects_cooldown` is true and the spell's
`haste_affected` is true (default true). Passive procs go through the same path, so skill-tree passives and
relic procs were hasted too. Physical melee haste is built from the attack-speed modifiers
(`AttributeModifierUtil.multipliersOf` sums modifier amounts and never reads the attribute value) plus
spell haste, so an AttributeFix cap on `minecraft:attack_speed` does not cap it; physical ranged haste is
`ranged_weapon:haste` / 100. P1 therefore sets `haste_affected: false` on all 59 martial spells
(physical_melee, physical_melee_dual or physical_ranged with a cooldown above 0) in the seven RPG Series
jars and leaves the global switch on for casters. Cast and channel times stay hasted.

### Apply limits (D9)

`SpellImpacts.underApplyLimit` is `health_base + nonCriticalValue x spell_power_multiplier >= target max
health` (true when the impact has no limit). The power is the impact's school power after its own
`power_blend` and `1 + sum(power_multiplier)` (target modifiers, school weakness, spell modifiers without
impact filters), clamped to `min_power` 1. Separately, any effect `StatusEffectClassification` flags as
movement impairing or AI disabling is refused on `#spell_engine:bosses` whatever the limit.

D9 raised twelve limits (Frost Nova/Spikes/Bolt/Lance/Blizzard, Judgement, Shout, Throw, Throw Net, Shock
Powder, Bear Trap, Entangling Roots at a flat 780) so CC reaches End top-band health (736.5) at modelled
Pinnacle power.

Frost rule (since 1.0.9, caster loot calibration of 29 Oct 2026): keep upstream `health_base`; k is the
smallest multiple of 0.5 with base + k x 119.19 >= 1.1 x 736.5, where 119.19 is the realistic Pinnacle
frost power with Apotheosis staff loot. Result: Frost Nova and Frost Spikes 60 + 6.5P, Frostbolt and Frost
Lance 100 + 6P, Frost Blizzard 80 + 6.5P. Upstream 60 + 4P at P 119.19 is 536.76, above the Overworld top
band 517.5, so `RpgSeriesSpellPatchTest` compares upstream limits with the End top band.

The generator does not derive k: the frost k values are literals in its `D9` table. When the modelled
Pinnacle frost power changes, recompute k by the rule above and update the power and k by hand in:
`D9` in `tools/generate_rpg_spell_patches.py`; `RpgSeriesSpellPatchTest` (the frost `limit(...)` rows and
`FROST_TIER_POWER`); `DECISION` in `tools/rpg-spell-patch-probe/run.py`. Then rerun the generator and
`./gradlew test`. `frostLimitsAreTheSmallestHalfStepReachingTenPercentOverEndTopBand` is the only check of
the rule; `--check` only compares the committed files with the generator's own table.

### Fire damage (1.0.9)

The caster loot calibration could not keep Haven fire at 80% Fire Wall uptime at or below 70% of the
warrior through loot and augments, so the generator's `FIRE` table multiplies the damage
`spell_power_coefficient` of `wizards:fire_wall` (0.8 → 0.32) and
`skill_tree_rpgs:fire_tier_3_spell_1_modifier_2` (0.3 → 0.12). The values are literals because 0.8 * 0.4 is
0.32000000000000006 in floating point; the generator asserts each equals upstream x 0.4.

### Heal max-health share

HEAL impacts read max health through `attribute`; `attribute_from_target` is for target reads only. Spell
Engine 1.10.9 takes an impact's base power from the caster's attribute unless `attribute_from_target` is
true, and an `apply_to_caster` impact still passes the original target, so it must not set that flag.

The generator's `HEAL` table has two kinds, with s the row's share:
- Eight impacts get `minecraft:max_health` with a healing-school power entry at weight 1 / s (s 0.15 for
  Heal, Holy Shock and Holy Beam, 0.25 for Circle of Healing, 0.1 for the rest; Immolation and the Seal of
  Light modifier blend 7.5 healing and 2.5 melee instead, at s 0.1).
- Three keep the upstream impact and append a `minecraft:max_health` share of s x c after it (0.25 for
  Lightwell Heal, 0.1 for the relic perks), because the upstream `min_power` would otherwise clamp that
  share.

The two relic perks and the Seal of Light modifier read the caster's max health. `SpellHealShareGameTests`
checks the target-read, caster-read and appended cases with test spells on the GameTest server; the eleven
replacements are checked by formula only, in `RpgSeriesSpellPatchTest`.

## Crowd-control immunity (`crowdcontrol`)

Apotheosis elite and invader immunity (W6). `SpellEngineMixinPlugin` applies whenever Spell Engine is
present; the bytecode contract is pinned to 1.10.9+26.2.

```
CrowdControlImmunity      who is protected (invader, elite, lampas.cc_immune, mount of a protected mob) and why
ApothicBossMarkers        reflective Placebo PersistentData.peek bridge for the Apotheosis marker keys
CrowdControlCommands      main entrypoint; /lampas ccimmunity check, only with Spell Engine installed
mixin/                    wraps the boss gate, the movement-impairing check and the knockback-resistance read in SpellImpacts.performImpact
```

`src/gametest/java/dev/shadowsoffire/placebo/util/PersistentData.java` is a TEST DOUBLE and is never shipped.

## Hostile ownable relation fix (`spellrelations`)

Gate: `spell_engine` present, any version; audited on `1.10.9+26.2`.

- `EntityRelations#getRelation(LivingEntity, Entity)` checks `target instanceof OwnableEntity`, resolves
  `ownerUuid(ownable)`, and when `ownable.getOwner() == null` returns `config.player_relation_to_absent_owner_pets`
  (`FRIENDLY` in the Lampas pack config).
- For an orphaned `Vex` or `Surrendered` whose summoning Evoker/Invoker died, `ownerUuid` stays non-null while
  `getOwner()` returns `null`, causing Spell Engine to treat the hostile mob as `FRIENDLY` (immune to AoE harmful
  spells and healed by helpful spells).
- `EntityRelationsMixin` wraps `EntityRelations#ownerUuid(OwnableEntity)` inside `getRelation` and returns `null` when
  `ownable instanceof Enemy`, letting hostile mobs fall through to `Monster` -> `HOSTILE` while preserving absent-owner
  `FRIENDLY` protection for non-`Enemy` player pets.

Verification: `SpellRelationsContractTest` and `PvPToggleVexGameTests`.
