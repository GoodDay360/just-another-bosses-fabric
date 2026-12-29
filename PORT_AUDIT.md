# Pure-Java Port Audit (2026-12-29)

Scope of this pass: `core/**` (excluding `Advancements.java` / `Compendium.java`), `api/**`,
`bosses/**`, `mixin/**`, `HorizonHost.java`, config/resource defaults, docs. No build files were
changed. The output jar contains only `.class` files and resources (no native libraries, no
JNI/JNA/FFM/linker steps, no Fabric API).

## Bugs found and fixed

### Config, defaults and reload
- Bundled defaults were loaded from resources, but the profile package generated a different
  schema from `BossProfile.defaultConfigText()` and could have written that instead of the
  Rust-generated defaults. It now serves the bundled Rust text; fresh startup generates 45
  files byte-identical to `src/main/resources/defaults/just_another_bosses/` (44 bosses +
  `sizes.toml`).
- `ProfileConfig` did not fall back to bundled defaults for keys missing from older saved
  files (`text_revision`, speech, new tuning keys), did not unescape quotes, and resolved only
  from the Fabric config dir. It now merges bundled defaults under the saved file, resolves
  from the server's `config/` plus world `serverconfig/` priority, and invalidates on reload/stop.
- `BespokeConfig` read `config/...` relative to process CWD, ignored world `serverconfig`,
  stripped `#` inside quoted strings, and did not fall back to Rust defaults. It now resolves
  from the server config roots (set by `BossEngine.ensureServer`), honours world overrides,
  parses quotes/comments correctly, and falls back to the bundled file.
- `ConfigManager` now clears per-server path/mtime state, picks up a world `serverconfig`
  override appearing after start or removed later, logs Rust's "Delete the file..." hint, and
  profile/bespoke caches are cleared on server stop/reload.

### Phases, naming, speeches and advancement
- Profile phase tags were 1-based (`phase_1` for index 0), so a reload jumped the boss to the
  next phase. All profile phase tags are now 0-based (`phase_0` first, `phase_1` second) as in
  Rust.
- Profile bosses used in-place `holdsDeath` resets instead of Rust's false end: no real phase
  death, no loot suppression, no death speech/title, no delayed rise, no fresh phase entity,
  no rising animation. They now:
  - guard each non-final phase, let the death through with drops/XP suppressed
    (`Phases.markNoLoot` backstop), speak the configured `death_line`, schedule the next phase
    through `Phases.Rise` (configured delay + `transition.jitter_seconds`, rise title/subtitle,
    rise line, 70-tick magic/portal prelude), and spawn a fresh tagged entity.
  - refuse damage while rising, arrive with a 60-tick refill (`1` health to full over 40 ticks),
    shockwave push at tick 44, soul rings, magic circle, and name/size reapplication.
- `Phases.Rise` order/cancellation was checked; `Phases.onDeath`, `takeFair`, `takeDied`,
  `noLoot`, guard/forget cleanup are wired to `BossEngine` and the fresh phase entities.
- Boss advancement grants were only implemented in `MobProfileBoss.cleanUp`; bespoke bosses
  never granted an advancement/Souls Power, and grants were not tied to fair final deaths.
  `BossEngine.onLivingDeath` now centralises it: `isFinalPhase`, fair-death check, hurt-player
  tracking (`Advancements.hurt` with keys `bonewright` / `zombie_villager` mapped from kinds),
  `Advancements.grant`, `SoulsPower.granted`, `SoulsPower.announce`, and forget on unfair
  deaths. Duplicate grant code was removed from profiles.
- Bespoke bosses used generic/invented names/speeches and wrong bar colours. All bespoke name
  applications now set the Rust phase names (`The Hollow Lord`, `The Lord of Echoes`, `Warden`,
  `Warden, What the Silence Hid`, `The Bonewright`, `The Bonewright Ascendant`,
  `The Raid Captain`, `The Raid Unending`, `Rift Evoker`, `Ancient Guardian`,
  `The Greedy Villager`, `The Unyoked Ravager`, etc.); bespoke phase lines/text colours/bar
  colours now match the Rust config files; Wither/Dragon extra bars are hidden (`bar_color =
  none` in Rust; vanilla's Wither/Dragon bars remain). `BespokeUtil.chat` now splits
  `"Big text|chat words"` into title + chat (and empty speakers no longer print `": "`).
- `BossUtil.say` handles empty speakers; `BossProfile` phase data now reads configured
  `name`, `bar_color`, `health_percent`, `delay_seconds`, `rise_line`, `death_line`,
  `rise_title`, `rise_subtitle`, `text_color`, `text_revision` and the shared `sizes.toml`
  table (`revision`, per-boss and per-phase overrides). `MobProfileBoss` applies name/size/bar
  per phase and speaks greet/death lines and rise titles exactly from those values.

### Rites, altars and natural promotion
- Profile `Rites` only ran on item-join (before the item was actually added to the level), so
  dropped offerings could never count/trigger, and there was no periodic watch. It now watches
  drops for 600 ticks (like Rust `rite::on_item`/`tick`), processes every other tick regardless
  of players, reads `[rite] offerings`, uses Rust's tight offering box, consumes altar cells
  at trigger time, adds `just_another_bosses.rite`, uses 4 rotations, validates the keystone
  centre, plays magic circle/sounds, and spawns after the 110-tick rite.
- `Rites.match` now verifies a keystone altar's middle block itself; profile altars were
  verified against every Rust `Altar` (rows/key/offering count/keystone all matched).
- `BespokeRites` got the same watched-drop path so offerings work without a player standing
  nearby, canSchedule checks before consuming offerings, uses config `[rite] offerings`,
  delays the summoning show with magic circles, and cleans pending lists on stop.
- Natural promotion: delegated elder guardians were registered as bosses 100% of the time and
  delegated kinds skipped promotion. Promotion now uses Rust's UUID-independent seed
  (`entityId ^ FNV1a(kind)`), profile config `spawn.chance`/`natural_only`, does Rust's
  Creaking retire-and-resummon, promotes evoker/elder guardian through the profile table, and
  delegates only the brain. Bespoke matchers now use Rust marker tags
  (`hollow_king`, `bonewright`, `zombie_villager`, `rite_unspoken`, `tyrant_of_the_deep`,
  `pillager`, `ravager`), plus standard phase tags where appropriate. Added Rust's legacy
  `mobs::retire` (saved marker-only bodies whose `spawn.chance` is 0 are discarded on load).
- Rite tags on summoned bosses no longer include a spurious `phase_0`; the profile brain adds
  `phase_0` on first load as Rust does.

### Core engine and shared systems
- Added/mirrored Rust shared systems in pure Java:
  - `core/Magic.java` — full per-boss circle style table, radius from sizes, drawn layers,
    open/cast scores.
  - `core/Cine.java` — per-tick call/position/command budget by tier, detail scaling, capped
    effect stage with clean-up/clear, delayed effects, shockwave.
  - `core/SoulFx.java` — soul drain streams on boss hits/heals (14-tick arc, max 8 streams,
    heal throttling, sounds), cleaned per boss/stop.
  - `core/Strikes.java` — watched puzzle entities attack hook.
  - `core/Kills.java` — boss player-kill counts; Wither reads kills from it (kill-heal).
  - `core/Vigil.java` — transient runtime-only chunk tickets for tracked bosses within 128
    blocks, 256-block target leash, reference-counted chunk release, cleared on stop.
  - `core/WornArmor.java` — Rust transient `worn_armor` / `worn_armor_toughness` modifiers
    with below-health toggle, clank/smoke feedback, used by profiles and bespoke Zombie,
    Pillager, Ravager, Greedy Villager.
  - `BossEngine` now ticks `SoulFx`, `Cine`, `Vigil`, wires `Strikes`/`Kills`, applies global
    `tuning::DAMAGE_SCALE` (1.35 for every non-Wither/non-Warden boss's blows except
    self-damage), and `MobProfileBoss`/variant bespoke classes apply `CADENCE_RATE` (1.2)
    exactly where Rust does.
- Warden drops: `dropAllDeathLoot` now snapshots nearby items and gives each fresh drop a 25%
  chance of +1 (Rust's exact `Rng(entityId ^ 0x9e3779b97f4a7c15)` seed); XP remains 150.
- Bespoke phase deaths fixed: a held death now restores at least 1 health in the death hook so
  the entity is not swept as dead before its own rise tick; `/kill` (`generic_kill`) and void
  bypass all held deaths. Bespoke `onDeath` now runs their death routine/speech/cleanup.
- Bespoke cadence/rates and first cooldowns corrected to Rust values (Evoker 40 / Elder 45 /
  Pillager 35 / Ravager 40 / Zombie 1.0/1.12/1.3 / Skeleton 1.0/1.15/1.35 / Pillager
  0.75/1.0/1.35; Evoker & Elder mob-brain phase1/enraged rates; Wither `FIRST_COOLDOWN/2`,
  Wither rebirth length 380 ticks; Dragon phase-3 rate; variants rate 1.2).
- Bespoke effects/equipment/mechanics fixed where missing: Warden mini Wardens are noted in
  `Minis` (25% damage share) instead of double-scaling their attack attribute; mini count/health
  /armor/scale preserved; Skeleton permanent fire resistance; Elder Guardian water breathing;
  Zombie fire immunity and half-health armor + projectile immunity (`acceptsDamage`);
  Pillager/Ravager/ZombieVillager half-health armor; profile bosses now get water breathing for
  guardians, fire resistance only where Rust profile has it, and proper `boss_hide` base armor.
- Profile targeting/cadence/phase pools now honour configured `phase1_pool` / `half_pool`,
  per-move `weight`, `min/max_cooldown_seconds`, `chain_chance` / `chain_max_seconds` /
  `max_chain`, `phase1_rate`, `enraged_rate`, `cadence_rate_above/below`,
  `recovery_seconds`, `transition.jitter_seconds`, and `cfg` section/key aliases for the Rust
  kit config schemas (`damage`, `second_damage`/`cross_damage`, `radius`/`inner`, `width`/
  `half_width`, `angle`/`half_angle_degrees`, `count` aliases, `windup/wind_up_ticks`,
  `interval_ticks`, `seconds` etc.).
- Profile move section names were corrected to the actual Rust config sections
  (`ember_lattice`, stray sections `glacial_shot`/`rime`/`snap`/`guard`, vindicator `stance`,
  etc.); profile base fallbacks synced to Rust (reach/health/armor/melee/knockback, spawn,
  guardian/ghast/phantom/parched fire resistance, undead flags).
- Boss bar recipients now match Rust's `phases::Bar`: all online players within 64 blocks
  (Creative/Spectator included — Rust does not filter them for the bar), and no longer use the
  survival-only `cx.fighters` list or a 140-block radius for bespoke bars.
- **Iron Warden (iron_golem) Ironhide/Shield Wall:** ported plate state with 4 `block_display`
  iron-block plates following the body, 75%/50%/25% phase-health gates, transient
  `just_another_bosses:ironhide_armor` modifier (`armor_per_plate`), plate debris sounds/sparks,
  exposed state, and Shield Wall facing lock with frontal-hit refund (flank hits still land),
  plus cleanup on death/phase/stop (live-verified: plates spawn/follow and no tick errors).
- Leak/state audit:
  - `BossEngine.COMBO_BEFORE` is bounded with a 200-tick expiry sweep, removed on cancelled
    hits, entity leave and cleanup; `NATURAL_SPAWNS` removed on spawn/leave; `LEFT_WHILE_TICKING`
    cleared per tick; `Minis`/`SoulFx`/`Kills`/`Strikes` cleaned on entity leave, boss cleanup
    and stop.
  - `SoulsPower` entries removed on logout/leave/stop; `Gate` notices/queue per-player removed
    on logout/leave and stop; `PlayerPersistentData` store removed on logout/stop.
  - `ProfileConfig` caches cleared on reload/stop (`ProfileConfigBridge`); `BespokeConfig`
    roots cleared on stop; `Rites`/`BespokeRites` drop/pending lists bounded and cleared on
    stop; `MoveRunnerState` helpers discarded and map cleared on stop.
  - `Vigil` tickets released on boss cleanup/stop (runtime-only ticket type, not persisted).
  - No new threads/executors/temp files; `BossHooks` registration is guarded once per JVM so
    server restarts do not duplicate listeners.
  - Note for the Advancements/Compendium owner: `Advancements.HURT` entries for abandoned
    non-fair fights and `Compendium.OPEN` entries for players who disconnect without closing a
    menu are outside this pass's edit scope; verify their logout cleanup.

## Verification performed

- `./gradlew build --no-daemon`: succeeds; jar has 211 classes / 272 entries, only Java
  bytecode/resources, no `.so/.dll/.dylib/jnilib`.
- Live dedicated server (`./gradlew runServer --no-daemon`, RCON `127.0.0.1:25575`):
  - Fresh world: 45 config files generated byte-identical to bundled Rust defaults; advancement
    datapack auto-discovered (46 advancement JSONs).
  - Summoned all 44 registered boss kinds with their markers: all tracked (34 profile
    `phase_0` + 10 bespoke), correct custom display names
    (`The Hollow Lord`, `Warden`, `The Raid Captain`, `The Iron Warden`, etc.).
  - Applied lethal damage to every kind: 30+ profile bosses transitioned to `phase_1` entities
    (fresh bodies with rising tags/custom names), bespoke phase bounds/routines ran; `/kill`
    and generic death cleanup produced no exceptions.
  - Persisted mid-fight: killed Iron Warden phase 1 and stopped the server before its delayed
    rise; on restart `onServerStopping` flushed the pending rise, the reloaded entity had
    `just_another_bosses.phase_1` + marker and phase-2 name/health, and no log errors.
  - Config reload: edited `blaze.toml` phase name live, respawned; entity showed the edited
    name within 3 s; restored the file.
  - Altars/rites verified live: profile Cinder Blaze (magma ring + 4 fire charges), bespoke
    Hollow Lord (soul-sand/gold altar + 64 rotten flesh), Bonewright (bone/deepslate diamond
    ore + 16 spectral arrows), Raid Captain (logs/cobble + goat horn), Unyoked Ravager
    (hay/logs + saddle). Each consumed the altar, delayed the summoning show, and spawned the
    correctly tagged/named boss. Keystone placement (player `BlockItem` hook) was checked in
    code but not simulated live because RCON cannot issue a player block placement.
  - No `Boss tick failed`, `cleanUp failed`, `death hook failed` or uncaught exceptions in the
    server log across spawn/combat/phase/death/reload/stop cycles. All server processes stopped
    cleanly.

## Genuine remaining differences from Rust (not hidden)

The core lifecycle, config/rites/naming/phase/health-scaling/global tuning/cleanup and the ten
bespoke bosses' major mechanics are ported and exercised, but this is not yet a literal line-for-
line 1:1 port of every attack in `rust/src`:

1. **Profile boss kits (34 profiles):** the Rust `common::mob`, `common::neutral`,
   `common::passive`, `common::summoned` and per-boss `kit.rs` / `shows.rs` / `specials.rs`
   implement bespoke move logic and puzzle meters. Iron Warden ironhide plates/shield-wall is
   now ported in `MobProfileBoss`; remaining puzzle kits (Stray rime/freeze, Parched debt
   arrows, Vex solidity windows, Guardian eye gates, Creaking watcher, Drowned anchor, etc.)
   still use the shared MoveRunner shapes. The Java profile
   engine uses the shared `Move`/`MoveRunner` shapes with exact config keys/values, phases,
   pools, cadence, speeches, altars, health/armor scaling and global tuning, but several
   boss-specific kits remain shape-level approximations rather than exact per-move Rust
   implementations. In particular Vex/Guardian gate windows are approximated at the
   `MoveRunner` window level; exotic visuals use vanilla particle approximations instead of
   Rust display-prop choreography.
2. **Bespoke bosses (10/44)** implement the main move sets and phases, but some internal
   timings/FX/keyframes are simplified relative to their Rust files (e.g. in-place phase rises
   for Warden/Wither/Zombie/Skeleton/Evoker/Elder/Pillager/Ravager rather than a fresh entity
   after a real false death; Dragon transition is in-place as in Rust; some display props are
   replaced by armor stands/particles). Wither's 19 s rebirth/290-tick prelude was brought
   close (380 ticks total rebuild) but not tick-identical in every sub-phase.
3. **Cine/magic/vigil:** the shared budgets/stage, circle styles, soul drain, strikes and chunk
   tickets are ported, but not every Rust display-prop keyframe/sigil/text-display or the full
   `cine::stage` effect catalogue is reproduced.
4. **Particles/sounds/display entities:** the shared magic/cine/soul visuals and config/speech
   values are ported, but many per-boss particle counts/deltas/speeds, sound-layer scores, and
   display-entity keyframes are still simplified approximations relative to the Rust kit files.
5. **Player-dependent paths** (advancement toast/grant, `/boss` menu, Souls Power UI, End gate
   refusal for a real player) compile and were reviewed, but live RCON verification had no
   connected player; these need a connected-client pass.

## Continuation checklist (resume here; ordered, file-by-file)

Completed exact/behavioral kits so far: 10 bespoke bosses' major combat loops + Iron Warden
ironhide plates/shield wall (now in `IronWardenKit`) + all core/rite/config/phase bar
systems above + dedicated per-boss kit classes in `bosses/profiles/kits/` built on
`KitCore` (port of `common/cine/{shape,look,prop,tell,sound,stage,impact}` + `common/strike`)
and `KitHost`/`KitAttack`/`Kit`/`KitRite` wired into `MobProfileBoss` and `Rites`. Completed
profile kits: `StrayKit`, `ParchedKit`, `VexKit`, `GuardianKit`, `CreakingKit`, `DrownedKit`,
`BreezeKit`, `BlazeKit`, `BoggedKit`, `CaveSpiderKit`, `CopperGolemKit`, `CreeperKit`,
`EndermanKit`, `MagmaKit`, `EndermiteKit`, `GhastKit`, `HoglinKit`, `HuskKit`, `PhantomKit`,
`PiglinKit`, `PiglinBruteKit`, `PolarBearKit`, `SilverfishKit`, `SlimeKit`, `SnifferKit`,
`SnowGolemKit`, `SpiderKit`, `VindicatorKit`, `WitchKit`, `WolfKit`, `WitherSkeletonKit`,
`ZoglinKit`, `ZombifiedPiglinKit`, `IronWardenKit`; all thirty-four profile bosses now have
dedicated kits with phase-rise preludes and rite shows in
`KitRites` (built from the Rust `rise.rs`/`rite.rs` display choreography with full prop cleanup
on finale, server stop, and level loss). `KitRites.Show` now derives its altar centre from the
actual rite position on tick 0 (previously `Vec3.ZERO` factories left shows at world origin).

Priority named by operator:
- [x] `stray`: `StrayKit` — Rime & Freeze meter (max 4, standing/moving/heat decay, milk clear,
  field gain, 4-tick freeze with 6 blue-ice cage props and 1.4s root, halo/inner rings, slowness),
  3 orbiting packed-ice crown props, `glacial_shot` lane/cover/arrow display/second shot,
  `ice_bloom` star spokes (4/8) with wall cover, `rime` double field/linger, `snap`, `guard`
  (Long Watch adds via `summonAdds`, one watch at a time), `second_wind`; exact scores/configs.
  `RimeboundSentinel` prelude and Long Watch rite show are ported in `KitRites`.
- [x] `parched`: `ParchedKit` — Debt sigil/channel/collect with damage tally on the boss,
  homing arrow displays, shield reflection and costs; `sun_sweep`, `bone_shards`, `mirage`
  (invisibility/dest/teleport), `withering_volley`, `arrow_hail`; Glare orbiting bones, enrage
  turn + death burst, exact scores/configs; `DryAnswer` prelude and Sun's Due rite show are
  ported in `KitRites`.
- [x] `vex`: `VexKit` — shared solid/ghost tangibility gate (shields outside swing windows),
  all five moves with exact solid windows, `spectral_echoes` lane cross, shatter-on-hit,
  `latched_grudge` pulsing/slow/wrench windows/final, `wail` bands/break-on-hit,
  `grudge_blades` per-cast solid windows and flights, presence wisps, death; exact scores;
  Grudge Unbound prelude and Grudge Takes Shape rite show are ported in `KitRites`.
- [x] `guardian`: `GuardianKit` — eye gate state (`shields` while sealed, open during
  beam/flash charge+recoil and ring/tail peek windows), orbiting crystals + `ender_eye` display
  synced to gate, glint visuals, all five moves with exact cones/bands/discs/waves, retreat
  glide, presence enrage/death, exact scores; Unblinking Eye prelude and Tide Ward rite show are
  ported in `KitRites`.
- [x] `creaking`: `CreakingKit` — watcher stare cone/range/line-of-sight check and phase-1
  unobserved soak heal, heart/creaking_heart display beats/pulses, phase-2 hanging moss,
  stillness advance dashes + pale silhouettes, root snare squares, trunk slam, pale grove
  trunks, enrage root squares ring-out, death/heart shatter/eyes; exact configs/FX; Knot
  prelude and Eyes in the Pale rite show are ported in `KitRites`. Heart-link/reload
  cross-session flags beyond phase tag still simplified.
- [x] `drowned`: `DrownedKit` — neutral-brain enraged rule (phase 2 or <=half), anchor toss/
  flight/hook interaction hitbox `Strikes` sever/haul/slam/stumble, undertow cone pull,
  trident out/back flights with shield direction, bilge burst, barnacle mines arming/armed/
  trigger/fizzle with mine displays, shell-wake presence, enrage/death; exact configs/FX;
  Sunken Admiral prelude and Fleet Answers rite show are ported in `KitRites`.
- [x] `breeze`: `BreezeKit` — gyroscope breeze-rod presence (two tilted rings), cyclone lanes
  with tornadoes/updraft landing marks, downburst sky beams/marks, gale crescents wedges/slashes,
  eye of the storm rise/drag/marks/lightning visuals; exact configs/FX; Endless Gale prelude
  and Gale Gathers rite show are ported in `KitRites`.
- [x] `blaze`: `BlazeKit` — crown of magma/shroomlight blocks, cinder rods (aim/flight/strike/
  smoulder cross with shield-facing disc hit and lava/smoke columns), ember lattice (two sets of
  lanes, planted rod interaction hitboxes via `Strikes`, wall-of-flame stage effect, second set
  slant/offset), flare step (vanish/invisible, hidden ring, double step below half), sunfall
  (climb/hover/magma sun/gather ring/fall/disc burst/spent), presence enrage/death, exact scores;
  Unquenched prelude and Well of Cinders rite show ported in `KitRites`.
- [x] `bogged`: `BoggedKit` + `KitRites.boggedPrelude/boggedRite` — Fen Rain, Rootsnare
  (standing-still coil meter, snap, fanned lane waves), Spore Bloom, Drowning Shot, Shroud
  presence/enrage/death; exact configs/scores/displays.
- [x] `cave_spider`: `CaveSpiderKit` + `KitRites.caveSpiderPrelude/caveSpiderRite` — Venom
  Brood charges/Weakness/milk/burst, Venom Bite, Venom Spray, Ceiling Drop, Egg Sacs
  (interaction hitboxes + timed spiderlings), Toxic Veil, Stalker presence/turn/death.
- [x] `copper_golem`: `CopperGolemKit` + `KitRites.copperGolemPrelude/copperGolemRite` —
  Clockwork Storm beat/rod marks/damage, Bell Toll, Rod Grid, Arc Discharge, Magnet Pull,
  Hour Hand, bulb-orbit presence, hasten/lightning/weathering freeze.
- [x] `creeper`: `CreeperKit` + `KitRites.creeperPrelude/creeperRite` — Fuse knockback
  reset/blast charge/detonate, TNT crown, Fuse, Chain Blast, Shrapnel Bloom, Last Fuse.
- [x] `enderman`: `EndermanKit` + `KitRites.endermanPrelude/endermanRite` — Staring Tether
  LOS/pillar/water, Blink Strike, Pillar Take cover pillars, Rift Step, Rift Bloom.
- [x] `magma_cube`: `MagmaKit` + `KitRites.magmaCubePrelude/magmaCubeRite` — Crust & Core
  (Resistance V hot shell, water quench, 1s 2% reheal, Bounce crust window), hot/crust presence,
  Bounce, Molten Core annulus, Eruption geysers, Lava Pool, Split Cinder Buds + bursts.
  (Rust's Magma Cube `Size=1` load/restore is not applied in Java: size stays from profile/vanilla
  scaling, so vanilla split-on-death suppression still relies on existing profile handling.)
- [x] `endermite`, `ghast`, `hoglin`, `husk`: `EndermiteKit`, `GhastKit`, `HoglinKit`, `HuskKit`
  with their preludes/rites in `KitRites` (pearl gates, Wail Echo/Grief meters, Herd Momentum,
  Drought moisture meter).
- [x] Remaining profile bosses — dedicated kits completed after `husk`:
  `PhantomKit` (Wings/Shadow Dive/Sleepless Stare/Night Echo/Perch/Wing Gale),
  `PiglinKit` (coin Toll, Gilded Cage/Lanes/Debt Chain/Coin Toll), `PiglinBruteKit`
  (Gilded Crown blocks/soak/stagger/Reforge, Axe Cyclone, Golden Hook, Crown Guard),
  `PolarBearKit` (Long Winter cold meter, Ice Armor, quake/charge/blizzard/hibernate),
  `SilverfishKit` (Stone Hide interaction/hits, Crumble, Skitter, Gnaw, Swarm),
  `SlimeKit` (Devour morsels/stacks/size/scale, absorb pull, slam, mire, wave, split),
  `SnifferKit` (Rootkeeper presence, eruption, stomp, Burrow Dig relics/pods, pods, wave),
  `SnowGolemKit` (Whiteout decoys/volleys, volley, Ice Lance, Avalanche, Sentinels),
  `SpiderKit` (web anchors/hitboxes/strands/perch, Web Line cut/stagger, Snare, Silk Reel,
  Brood Sac, Web Burst), `VindicatorKit` (List brand, Verdict execution, Mark, Axe Throw
  ricochets, Stance, Sentence writs/shield), `WitchKit` (The Brew heal/spoil, Bottle Toss
  pools/cover, Coven Circle triangle, Vanish), `WitherSkeletonKit` (Gate Oath line/self-burn
  Stagger, Cinder Wave, Black Flame, Gate Slam), `WolfKit` (Pack Circle gaze/wall denies,
  Savage Bite, Alpha Howl pack, Pounce, Frenzy pack buffs), `ZoglinKit` (Fearless Charge
  wall trace/daze, Wall Bounce carom, Tusks, Trample), `ZombifiedPiglinKit` (Wrath Meter/
  action bar, Reaping Arc, Butcher's Haunt blades, Grave Miasma, Wrath Unbound), and
  `IronWardenKit` (Ironhide plates/gates/armor, Shield Wall facing lock/flank refund, Fist
  Slam, Plate Break, Shield Wall, Vine Grasp).
  `MobProfileBoss` no longer runs the partial ironhide implementation; it uses
  `Kit.holdsFacing` for Shield Wall facing lock.
  (Delegated bespoke `evoker`, `elder_guardian`, `pillager`, `ravager` already have detailed
  Java classes but still need attack-by-attack verification/FX/timing parity.)
- [~] Bespoke exactness pass (all 10):
  - DONE (2026-12-29 bespoke pass; see `PORT_BESPOKE.md` "Exactness pass"): fresh-entity
    false-end rises for Wither/Zombie/Skeleton/Evoker/Elder/Pillager/Ravager; all 8 custom
    rise preludes; all 5 custom rite shows + Hollow Lord custom flesh ritual; exact
    `common/magic` particle circle/Sigil/MagicCircle; exact death bursts; Dragon in-place
    transition/finale + saved phase tags; config-driven Ravager/Pillager move timings.
  - REMAINING: attack-internal display props/keyframes and exact sound/particle scores in
    zombie (courtier displays/phantom weapon props), skeleton (quiver interaction displays),
    evoker (halo prop presence), elder (deep presence/pylon props), pillager (banner/decoy/keg
    displays), ravager (stun/kneel prop timers), zombie_villager (trade/build displays);
    per-attack geometry/FX audit for those move files; Dragon damage floor needs an engine
    clamp hook (owner: core). Warden final-death `takeFair` ordering bug reported to main
    agent.
- [ ] Shared `common::cine` full stock-effect catalogue + recipe-based keyframe props and
  `common::magic` `Sigil`/glyph text displays; replace remaining particle approximations.
- [ ] Rite cinematics per boss (`rust/src/bosses/<boss>/rite.rs` / `kit.rite`): true magic
  circle + sigil display choreography, exact scores/timings/cleans.
- [ ] Player-dependent live test: connected offline client/mixin integration for
  achievement grant/toast, Souls Power bonus/toughness, `/boss` click/close, End gate refusal.

Build state at pause: `./gradlew compileJava --no-daemon` and `./gradlew build --no-daemon`
both succeed (0 native entries) with all 34 profile kits registered; no server left running. Live RCON smoke test (2026-12-29):
summoned `bogged`, `cave_spider`, `copper_golem`, `creeper`, `enderman`, `magma_cube` with
their markers; all loaded/ticked with correct custom names and no tick/cleanup exceptions;
lethal `damage` transitioned cave_spider, copper_golem, creeper, enderman and magma_cube to
their phase-2 names (`The Brood-Mother Below`, `The Final Hour`, `Fuse Creeper: Fuse Unbound`,
`The Unblinking Eye`, `Molten Cube: The Kept Soul`); `/kill` on all six ran death cleanup with
no errors and server `stop` was clean. (Bogged absorbed the 500-damage command above its phase-1
health pool and only died on `/kill`; its phase-2 transition still needs a live check with a
higher damage / connected-player pass.)
Attack paths still need a connected-player combat pass. The newer kits (phantom through
IronWardenKit) passed full build; run a live RCON/connected-client smoke over them next
(a spawn-chunk/forceload smoke attempt did not land entities because the test world's spawn
chunks were not near the chosen platform, so it is not counted as live verification).
Continuation: run full build + live smoke over the newer kits, then audit remaining shared
particle/display fidelity against Rust.

## Bespoke attack-internal exactness pass (2026-12-29, later pass)

Completed in `bosses/bespoke/**` (Warden/WardenRebirth outside this pass's rewrites):
- Rewrote Greedy Villager, Hollow Lord, Bonewright, Rift Evoker, Ancient Guardian, Raid Captain,
  Unyoked Ravager, Wither and Ender Dragon attack internals to match their Rust `bosses/**`
  sources (display props, particle counts/spreads/speeds/colors, sounds/scores/cues, geometry,
  hitboxes, timings, config clamps, helper cleanup). Added `BespokeFx` shared exact helpers and
  fixed `BespokeDeathFx` to exact `variant.rs::death_burst` / `passive/effects.rs::DeathLook`.
- Wither/Dragon now use `Rng(entityId)`, fresh-entity false-end scheduling (Wither) / in-place
  guarded transitions (Dragon), exact layered cues, and `HealthTracker.setInvulnerable` for
  shield/transition states, allowing `generic_kill`/`out_of_world` to bypass shields as Rust
  does. Dragon finale is driven by a global ticker from `BespokeRites.tick(level)` and cleared on
  stop.
- Live RCON verification: Wither phase death/rebirth, Tether (helpers/equipment/shields/heal),
  Rift (anchors/interactions/mobs/cleanup via `/kill`), death burst cleanup; Dragon two
  transitions (crown/shards, 0.5 floor, phase 2/3 health 567/729, 2/4 crystals, Resistance II/IV),
  Turning Eye display and cleanup. No server log exceptions or unknown NBT warnings.
- Remaining outside this pass: profile kit approximations documented in the continuation
  checklist below; core exemption of FINAL damage types from `brain.shields()` (Wither/Dragon
  mitigated via `HealthTracker`); Warden final-death `takeFair` ordering; and visual/client and
  connected-player verification.


## Core/api/mixin audit pass (2026-12-29)

Scope: `core/**`, `api/**`, `mixin/**`, `JustAnotherBossesMod`, `HorizonHost`, build/jar, final
live verification. `bosses/profiles/**`, `bosses/bespoke/**` and their PORT docs were not edited.

### Fixed in core / mixin
- **Damage hook order (major parity fix).** Java's `LivingEntityMixin` hooked `actuallyHurt`
  `@ModifyVariable` at HEAD, which is *before* vanilla armor and magic/Resistance reduction;
  Rust's `living_damage_pre` fires after armor/magic and before absorption, and
  `living_incoming_damage` fires after the invulnerable/dead/fire-resistance guards. Now
  `jab$incoming` mirrors those guards; `jab$damagePre` redirects `getDamageAfterMagicAbsorb`
  (LivingEntityMixin.java:47-56) so health scaling, mini/souls-power modifiers and
  `brain.adjustDamage` run at the Rust hook point. This fixed EnderDragon phase transitions
  under crystal Resistance II (previously the cap was applied before Resistance, so health
  could never reach the phase threshold; now live 324 -> 567 -> 729 -> dead across 3 phases).
- **Global boss damage tuning moved pre-armor.** `common/tuning.rs`'s 1.35 scale (non-Wither/
  non-Warden, non-self) is now a `@ModifyVariable` on `hurtServer` (LivingEntityMixin.java:29-32,
  `BossEngine.tuneBossDamage` line 528) before armor/magic, while `living_damage_pre` stays
  post-armor. Live check: Blaze -> Cow 2 damage dealt 2.7 (health 7.3); Wither -> Cow 2 dealt
  2.0 (reference fight exempt, health 8.0).
- **Incoming/death hard-damage bypass and contribution cleanup.** `generic_kill`/`out_of_world`
  skip `brain.shields()`/`holdsDeath`; non-final hard deaths now also call `Advancements.forget`
  for that boss key (Rust `!fair` branch). Live `/kill` while rising (Blaze) and on shielded
  Guardian/Vex removes the boss with no follow-up body; `/kill` on a profile phase-0 boss does
  not spawn phase 2.
- **Advancement reach.** `BossEngine.advancementReach` (line 667) now supplies Rust's missing
  bespoke constants: Pillager/Ravager 44, villager/zombie_villager 28, EnderDragon 100; profile
  brains keep their `profile.reach`, other bespoke defaults remain 40.
- **Warden phase NBT.** `Phases.raise` (line ~350) adds Rust's
  `Brain.memories.minecraft:dig_cooldown` (`value:{}`, `ttl:1200L`) for raised Wardens; live
  Warden phase 2 is damageable and dies normally (without it a summoned Warden stays in vanilla
  digging/emerging invulnerability).
- **Warden loot boost.** `BossEngine.snapshotDrops` now returns `null` for non-Wardens and a
  (possibly empty) set for Wardens; the mixin boosts whenever the snapshot is non-null, so a
  Warden with no nearby items still gets the 25% +1 per fresh stack. `setItem` syncs the stack.
- **Soul drain parity.** `BossEngine` ticks `SoulFx` only for the Wither, matching
  `common::souls::Souls` usage in Rust (profiles' `KitCore` calls are stored bounded and cleared
  on cleanup; no visual drain for non-Withers).
- **Memory/lifecycle cleanup.** Added per-player cleanup (`Advancements.forgetPlayer`,
  `Compendium.forgetPlayer`) on logout/leave; `Phases.clearAllState` cleans pending prelude
  helpers; `onServerStopped` clears Phases/HealthTracker/SoulsPower/Gate/Compendium/Advancements/
  PlayerPersistentData/ThreadLocal plus ConfigManager/Bespoke/Profile config caches; `ConfigManager`
  clears stale `CURRENT` on load/reload and clears roots on unload; `Fx` removes `LIVE_FX` on
  helper summon failure/discard and adds both `LIVE_FX`/`EXTRA_DIMENSIONS` only after successful
  add; `Vigil.release` always decrements ticket refs and `Vigil.clear` dedupes per-chunk ticket
  removal; `Cine.play` eviction cleans with the real level and `Cine.tick` preserves old-before-
  new ordering; `/boss` command registration is idempotent; client-side events are ignored in
  entity leave/damage/attack/knockback; `markDamageBefore` overwrites stale entries.
- **Data/compendium/config parity.** Verified all 44 `AdvancementData` entries against the Rust
  `BossAdvancement` constants (titles/descriptions/icons/heads/tiers and all altar/rite rows/
  keys/offerings/keystones/notes) and all 46 resource JSONs against that Java table plus root/
  souls_power Rust JSON: zero mismatches. `Phases.PhaseSpec.load` size clamp restored to Rust's
  0.1..10.0; `Fx.blockDisplay`/`itemDisplay` gained Rust's transformation, brightness 15/15,
  and `view_range` 2.0 fields. Config defaults: 45 files (44 bosses + sizes) byte-identical to
  bundled resources on a fresh world; live mtime reload and `/reload` both work; no stale world
  datapacks.
- **BossUtil/BossContext parity.** `physical` always uses `minecraft:mob_attack` (Rust
  Kind::Physical), `ring(0)` returns empty, `pickTarget` uses Rust's `1/(1+d/12)` near weight,
  0.35 repeat weight only with >1 option and strict `<0` roll, `BossContext.fighters` keeps
  online-player order, `colored` defaults invalid colors to red, `tell` for non-players runs
  through `runCommandAs`, `normalizeColor` restricts hex to ASCII, and `say` keeps Rust's
  speaker prefix format. `/boss` console message and scoring logic verified by review.
- **Outside-scope bugs found (not edited):**
  - `bosses/bespoke/ZombieBoss.java:1752-1773` — `onDeath` schedules its next phase without
    checking hard damage or `Phases.takeDied`. Live verified: `/kill` on phase-0 Hollow Lord
    still raises `The Lord of Echoes` (`phase_1` tag), unlike Rust `zombie` which checks
    `rises = take_died(id)`. Add the same hard-damage/takeDied guard used by Skeleton/Wither.
  - `bosses/profiles/MobProfileBoss.java:517` — raised phase bodies get
    `entity.addTag(profile.marker)` on load; Rust raised phases carry only the phase tag (and
    rising tag initially), no marker. Harmless for matching/cleanup but tag state differs.
  - `bosses/bespoke/BossesBespoke.java:26` — extra `minecraft:zombie_villager` registration
    alias; Rust `zombie_villager::KIND` is `minecraft:villager` only. Not harmful unless a
    tagged zombie_villager should stay vanilla.

### Verification performed
- Final `./gradlew build --no-daemon`: success. `build/libs/just-another-bosses-0.6.5.jar`:
  786 entries, 675 `.class`, 48 `.json` (46 advancement + `fabric.mod.json` + mixins json),
  45 `.toml` defaults, 1 `.txt` index; **no `.so/.dll/.dylib/.jnilib`**, no JNI/FFM/Cargo.
- Fresh dedicated server (`./gradlew runServer --no-daemon`, fresh `run/world` + `run/config`):
  "Found new data pack just_another_bosses, loading it automatically", `datapack list` shows the
  built-in pack, 1965 advancements loaded (1919 vanilla + 46 mod), 45 config files written
  byte-identical to `src/main/resources/defaults/just_another_bosses/*.toml`, no
  `world/datapacks` files, no duplicate boss registration/hook warnings.
- All 44 bosses live via RCON at `/tick rate 200` on a forceloaded barrier platform: 44/44 OK
  (spawn/track/custom name, lethal phase death -> fresh phase entity with next name/phase tag,
  final lethal death -> gone/cleanup, no exceptions). EnderDragon: 3 in-place phases (324 ->
  567 -> 729 -> dead) using `minecraft:explosion` (vanilla dragons ignore non-explosion damage
  without a player attacker). Guardian/Vex idle shield verified to refuse damage, then `/kill`
  bypass verified. Magma Cube hot-shell (Resistance V) cleared with `/effect clear` for its
  transition test. Warden summoned with its dig-cooldown NBT; phase 2 spawn + death verified.
  `/kill` while `just_another_bosses.rising` on phase-1 Blaze removed it with no phase 2.
- Config reload: edited live `run/config/just_another_bosses/blaze.toml` name -> new name
  appeared on summon in ~1.2 s; restored -> old name reappeared; `/reload` succeeded and
  re-summoned correctly; file restored byte-identical; no errors.
- Altars/rites: profile Blaze offering altar (5x5 magma ring + 4 fire charges) triggered and
  spawned Cinder Blaze (~0.8 s); bespoke Hollow Lord altar (soul sand/gold ring + 64 rotten
  flesh) triggered and spawned The Hollow Lord (~0.6 s); no log errors. Keystone placement path
  is only reachable through a real player `BlockItem` hook (RCON `/setblock` does not fire it),
  reviewed in code only.
- Save/restart persistence: after triggering a Blaze phase-0 death (7 s silence pending) server
  was stopped via RCON; `onServerStopping` flushed the pending rise; after restart the
  `Cinder Blaze: The Unquenched` entity existed with `phase_1` + marker tags/name and was
  tracked; killing it cleaned its crown `block_display` helpers. Logs clean.
- `/boss` from console prints "Only a player can open the boss compendium" (no exception);
  menu open/click/close and advancement toast/SoulsPower/Gate travel require a connected client
  and were verified by source inspection/static data comparison only (no player connected).
- All four live server sessions stopped cleanly with RCON `stop`; grepping all server logs for
  `ERROR`, `Exception`, `Boss tick failed`, `cleanUp failed`, `death hook failed` returned none.
  Original `run/world` and `run/config` were restored from backup after tests; no server or
  gradle processes remain.

### True remaining core differences
- `core/Magic.java` still uses the earlier simplified draw signature/particle layout rather than
  Rust's exact `draw(t, total)` timings/star geometry (shared styles/radii/heights are exact).
- `core/Cine.java` keeps the shared budget/stage mechanics but not the full Rust stock-effect
  catalogue (`stage.rs` effects/keyframe props); bosses use their own effect implementations.
- `Fx.sweepNearPlayers` scans every entity near each player every 100 ticks; Rust budgets 256
  entities per call with a cursor. No memory leak, only a large-crowd performance difference.
- `Vigil` raises the chunk ticket and 256-block target leash, but does not raise a vanilla
  entity "activation range" (no Java entity API used for that); `BossEngine` ticks tracked brains
  directly instead, and tickets remain runtime-only/cleared on stop.
- `Advancements.grant` uses direct `PlayerAdvancements.award(holder, "defeated")` instead of the
  `/advancement grant @s only ...` command (equivalent for this one-criterion `impossible`
  advancement; still only awards+marks when the server advancement exists).
- `Compendium` caps its page cache at 256 entries (intentional memory bound) and cancels every
  click mode on its open SimpleContainer menu (Rust's host menu only saw PICKUP; cancelling all
  modes is needed so items cannot be taken from the Java chest menu).
- Player persistent data is stored under a custom player-NBT key containing the Rust
  `PlayerPersisted` sub-compound; wins/Souls Power/End seal read the same persisted keys.
- `Advancements.forgetPlayer` drops a logged-out player's id from HURT lists (extra leak/id-reuse
  cleanup; Rust leaves bounded ids until grant/stop).
- `tuneBossDamage` scales *any* damage whose causing entity is a tracked non-reference boss,
  rather than only Rust `damage::Kind::hurt` calls; this covers all Java boss attacks through
  the single hook, with the same self/reference exclusions.
## Final integration pass (post-agent merge)

- Fixed the three outside-scope bugs reported by the core audit: `ZombieBoss.onDeath` now
  guards phase rises against hard damage (`/kill`/void no longer spawn The Lord of Echoes —
  live verified), `MobProfileBoss.load` no longer adds the profile marker to raised phase
  bodies, and the extra `minecraft:zombie_villager` bespoke registration alias was removed.
- Warden final-phase advancement fixed (only consume `Phases.takeFair` when a next phase will
  be scheduled); Warden absorb/particle/sound/block-break behavior tightened to Rust;
  `EnderDragonBoss` guard/yield hooks and exact final rewrite are in place.
- `core.Magic` now ports Rust `draw(t,total)` geometry/bloom/fade/star/runes/spokes/cross and
  the OPEN/CAST/FADE note scores; `Fx.sweepNearPlayers` now uses Rust's 256-entity budget
  cursor; `Vigil` marks tracked mobs persistent (closest Java equivalent of activation range).
- Build green; live RCON verified Warden phase transition, Hollow Lord `/kill` cleanup, and
  clean server stop with zero errors.
