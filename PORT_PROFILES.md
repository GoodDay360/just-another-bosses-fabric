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
- phantom (Night Phantom) — rite, kit
- piglin (The Hoardkeeper) — kit
- piglin_brute (The Gilded Warden) — kit

Neutral / passive rite profiles (12):
- iron_golem (The Iron Warden) — kit
- enderman (The Rift Seer) — kit
- spider (The Silk Widow) — kit
- cave_spider (The Deep Stalker) — kit
- drowned (The Drowned Captain) — kit
- wolf (The Grey Alpha) — kit
- zombified_piglin (The Wrathful Dead) — kit
- polar_bear (The Glacier Bear) — kit
- snow_golem (The Snow Guardian) — kit
- copper_golem (The Copper Timekeeper)
- sniffer (The Rootkeeper) — kit

Summoned variant rite profiles (9 active):
- silverfish (The Infested Nest) — kit
- slime (The Devouring Slime) — kit
- stray (The Rimebound Archer)
- vex (The Unbidden Vex, ghost/solid windows)
- vindicator (The Last Vindicator) — kit
- witch (The Coven Matriarch) — kit
- wither_skeleton (The Cinder Knight) — kit
- zoglin (The Fearless Zoglin) — kit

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

## Dedicated boss kits (`bosses/profiles/kits/`)

`KitCore` ports the shared Rust `common/cine` helpers (shape geometry, Looks with exact particle
options/dust/block/tinted handling, `Prop` display entities with pose/glide/keyframes, sound
scores/`Playing`/`Voices`, Palette/Mark telegraphs, stage effects Shockwave/Column/Vortex/Rain/
Debris/Keyframed/Spikes/Slash/Beam/Fissure, impact Blast) plus `common/strike` (Blow, land with
shield checks, within/disc/band/lane). `KitHost`/`KitAttack`/`Kit` let a dedicated kit take over
attack selection, per-tick presence, shields/damage gates, enrage turns, death and cleanup in
`MobProfileBoss`; `KitRegistry` maps profiles to kits. `KitRite` + `Kit.prelude`/`Kit.riteShow`
and `KitRites` port each boss's phase-rise prelude and altar rite display choreography into
`Phases.Rise` and `Rites` with clean-up on finale/stop.

Ported 1:1 (move logic, config keys/defaults, timings, particle/sound/display choreography):
- `stray` (`StrayKit`) — Rime & Freeze cold meter and five moves + second wind
- `parched` (`ParchedKit`) — The Debt, sun sweep, bone shards, mirage, withering volley, arrow hail
- `vex` (`VexKit`) — solid/ghost tangibility windows and five moves
- `guardian` (`GuardianKit`) — eye gate and five moves
- `creaking` (`CreakingKit`) — watcher soak, heart/moss presence and four moves + enrage
- `drowned` (`DrownedKit`) — anchor chain, trident return, undertow, bilge, barnacle mines
- `breeze` (`BreezeKit`) — gyroscope presence, cyclone lanes, downburst, crescents, eye of the storm
- `blaze` (`BlazeKit`) — crown presence, cinder rods, ember lattice, flare step, sunfall
- `bogged` (`BoggedKit`) — mushroom shroud presence, Fen Rain, Rootsnare standing coils + lane waves,
  Spore Bloom mushroom prop bloom, Drowning Shot giant arrow; Sunken Oath prelude/Fen Gives Back rite
- `cave_spider` (`CaveSpiderKit`) — Venom Brood charge meter (Weakness HUD, milk clear, 4-charge
  Soul burst), Venom Bite double arc, Venom Spray cone, Ceiling Drop thread/hang/fall, Egg Sacs
  strike hitboxes + timed spiderlings, Toxic Veil linger; Brood-Mother prelude/Nest Wakes rite
- `copper_golem` (`CopperGolemKit`) — Clockwork Storm beat marks on fighters and standing rods,
  copper-bulb clock presence, Bell Toll rings + storm hastening, Rod Grid strike-hitbox rods,
  Arc Discharge double pulses, Magnet Pull, Hour Hand sweeping corridor; Final Hour prelude/Clock Wakes rite
- `creeper` (`CreeperKit`) — Fuse countdown with knockback reset and blast charging, TNT crown,
  Fuse self-blast, Chain Blast zigzag spark, Shrapnel Bloom wedges, Last Fuse lightning/crater;
  Fuse Relit prelude/Fuse Is Lit rite
- `enderman` (`EndermanKit`) — eye-ring presence, Staring Tether gaze LOS/pillar/water break with
  blindness, Blink Strike X-slash, Pillar Take standing obsidian cover pillars, Rift Step, Rift Bloom;
  Unblinking Eye prelude/Seer Looks rite
- `magma_cube` (`MagmaKit`) — Crust & Core hot shell (Resistance V, water quench, natural reheal,
  crust window after Bounce), hot/crust presence, Bounce, Molten Core annulus, Eruption geysers,
  Lava Pool linger, Split Cinder Buds with timed bursts; Kept Soul prelude/Core Forms rite
- `endermite` (`EndermiteKit`) — pearl-gate network (strike hitboxes, shatter/clear), Gate Rush,
  Blink Bite, Debt Mark pearl payment, Orbit Spin, Burrow Bite; Opened Door prelude/Pearl Door rite
- `ghast` (`GhastKit`) — tear orbit presence, Wail Echo ghost lag echoes, Sorrow Rain cover-blocked
  drops, Mourning Pull, Grounded Wail interrupt/crash, Sorrow Bloom petals; Endless Cry prelude/Well of Tears rite
- `hoglin` (`HoglinKit`) — growth orbit presence, Tusks Shove back-swing, Stampede Run slow-turn
  momentum/wall daze, Gore three lanes, Toss; Blooded Herd prelude/Herd Wakes rite
- `husk` (`HuskKit`) — Drought moisture meter/action bar/Slowness/sand shading, Dry Cleave combo,
  Withering Grip grab follow-up, Sand Shroud hunt, Sand Tomb pits/quicksand; Thirst prelude/Thirst Calls rite

All eighteen above have their phase preludes and rite shows ported in `KitRites`.
Remaining profiles still run the shared `MoveRunner` shapes until their dedicated kits are ported.

## Fidelity notes / simplifications

- The generic runner reproduces each move's shape, damage, damage kind, blockability, count,
  wind-up, weight, lingering/pulses, summon/effect fields and visual/audio telegraph. Bosses not
  in the kit list above still approximate boss-specific puzzle gimmicks with the closest generic
  shape and trait shield/effect. The seven kit bosses above replace those approximations with
  their exact move logic/FX; their phase preludes and rite cinematics still use the shared
  Java rise/rite shows.
- Phase health uses the core damage-scaling model: each phase resets the vanilla health bar and
  applies its share of `boss.health_scale` to incoming damage; phase transitions play a rise cue
  and briefly shield the boss.
