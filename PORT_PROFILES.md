# Profile-driven bosses port

Package: `src/main/java/com/goodday360/justanotherbosses/bosses/profiles/**`

The package implements a pure-Java profile engine on top of `api.BossBrain` / `api.BossContext` /
`api.BossRegistry`, with no Rust, JNI or Fabric API:

- `BossProfile` / `Move` / `Shape` / `PhaseSpec` / `AltarSpec`: compact data profiles.
- `MobProfileBoss`: load/scale/bar/phase/cadence/recovery state machine, trait shields (guardian,
  vex, creaking watcher, creeper fuse suppression), phase transitions via `BossBrain.holdsDeath`,
  attribute setup/restore, advancement grant, and full cleanup.
- `MoveRunner`: config-tuned telegraph/impact runner covering nova/ring/wave, falling marks and
  volleys, lanes, cones, spokes, pull, leap/blink/ambush, cross, chains, lingering pools and helper
  summons. Physical vs Soul damage, shield-facing checks, effects, pulls, launches, bounded
  particle telegraphs and vanilla sounds.
- `ProfileFx`: vanilla particles, sounds, physics and damage helpers.
- `ProfileConfig`: package-local TOML-subset reader for
  `config/just_another_bosses/<boss>.toml` (also honours a world's
  `serverconfig/just_another_bosses/<boss>.toml`). Default configs are also registered with
  `core.ConfigManager` so the core engine writes them and health scaling reads the same values.
- `Rites`: 4-rotation altar matcher for 3x3 / 5x5 patterns, offering and keystone triggers,
  consumption of the altar, and the delayed summoning show.
- `BossesProfiles`: `public static void register()` registers all profiles with
  `BossRegistry.register("minecraft:<kind>", matcher, factory)` and wires the optional core hooks.
  Also supplies public engine hooks for engines that do not use `core.BossHooks`:
  - `onMobSpawned(ServerLevel, Mob, boolean natural)` / `tryPromoteNatural(LivingEntity, boolean)`
  - `onItemJoin(ServerLevel, ItemEntity)` (offering dropped on an altar)
  - `onBlockPlaced(ServerLevel, BlockPos, BlockState)` (keystone placed last)
  - `onServerTick(MinecraftServer)` (must be called every server tick to advance pending rites)
  - `onServerStopping()` / `Rites.forget()` to clear pending rites.

## Profile-brained bosses (34 active profiles)

Mob / natural-promotable profiles (13 active):
- blaze (Cinder Blaze) — natural chance 0, rite
- bogged (Bogged Archer) — rite
- breeze (Gale Breeze) — rite
- creaking (Pale Creaking) — natural 50%, rite
- creeper (Fuse Creeper) — rite, fuse suppressed
- endermite (Pearl Endermite) — rite
- ghast (Wailing Ghast) — rite
- guardian (Tide Guardian) — rite, eye shield openings
- hoglin (Crimson Hoglin) — rite
- husk (Dune Husk) — rite
- magma_cube (Molten Cube) — rite
- parched (Desert Parched) — rite
- phantom (Night Phantom) — rite

Neutral / passive rite profiles (12):
- iron_golem (The Iron Warden)
- enderman (The Rift Seer)
- spider (The Silk Widow)
- cave_spider (The Deep Stalker)
- drowned (The Drowned Captain)
- wolf (The Grey Alpha)
- piglin (The Hoardkeeper)
- zombified_piglin (The Wrathful Dead)
- polar_bear (The Glacier Bear)
- snow_golem (The Snow Guardian)
- copper_golem (The Copper Timekeeper)
- sniffer (The Rootkeeper)

Summoned variant rite profiles (9 active):
- piglin_brute (The Gilded Warden)
- silverfish (The Infested Nest)
- slime (The Devouring Slime)
- stray (The Rimebound Archer)
- vex (The Unbidden Vex, ghost/solid windows)
- vindicator (The Last Vindicator)
- witch (The Coven Matriarch)
- wither_skeleton (The Cinder Knight)
- zoglin (The Fearless Zoglin)

All 34 active profiles have per-boss phase names/shares/colours, config defaults, health scaling
through the core `HealthTracker.Scaling` (per-player scaling, roster hide and phase shares),
cadence and recovery, physical/soul moves with blockable flags, and visible/audible telegraphs.
Natural promotion is only active for creaking (0.5); everything else is marker/phase-tagged by
its rite.

## Delegated to bespoke (profile tables kept for altars/rites only)

The bespoke package owns the full brains for these kinds. `BossesProfiles.register()` skips
their `BossRegistry` registration, skips their default config registration (bespoke's bundled
defaults stay authoritative), skips natural-promotion rolls, and `Rites` spawns them with the
tags the bespoke matchers expect:

- `minecraft:evoker` — bespoke tag `just_another_bosses.evoker` (natural promotion owned by bespoke)
- `minecraft:elder_guardian` — bespoke matcher `e -> true`; rite also tags `just_another_bosses.elder_guardian`
- `minecraft:ravager` — bespoke tag `just_another_bosses.ravager`
- `minecraft:pillager` — bespoke tag `just_another_bosses.pillager`

`BossesProfiles.activeProfileCount()` returns 34; `allProfiles()` still exposes all 38 profile
definitions for altar/rite data and `delegatedKinds()` lists the four delegated kinds.

## Not ported here (other packages / bespoke / absent in Rust)

- Bespoke agent scope: wither, warden, zombie (Hollow Lord), skeleton (Bonewright),
  zombie_villager, ender_dragon, plus the delegated kinds above.
- No Rust profile existed for `shulker`; it is not registered by this package.
- Shared engine concerns owned by core: `/boss` compendium, altar/rite UI data, advancements
  data pack, gate/seal, global sweep and damage pre-hooks.

## Fidelity notes / simplifications

- The generic runner reproduces each move's shape, damage, damage kind, blockability, count,
  wind-up, weight, lingering/pulses, summon/effect fields and visual/audio telegraph. Boss-specific
  puzzle gimmicks that need per-move bespoke code (e.g. rune silencing, writ strikes, anchor
  severing, item coins/morsels, wrath meters, frost/moisture/cold meters, pylon break checks,
  fuse reset on knockback, hovering/knockdown) are approximated by the closest generic shape and
  trait shield/effect. They remain playable fights with movement, telegraphs, cooldown, recovery,
  phases and enrage.
- Phase health uses the core damage-scaling model: each phase resets the vanilla health bar and
  applies its share of `boss.health_scale` to incoming damage; phase transitions play a rise cue
  and briefly shield the boss.
