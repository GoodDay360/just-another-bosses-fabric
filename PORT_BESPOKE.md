# Pure-Java bespoke bosses (PORT_BESPOKE)

Package: `com.goodday360.justanotherbosses.bosses.bespoke`
Entry point: `BossesBespoke.register()` (reflective engine call), which registers into
`BossRegistry` using only the fixed `api` package. No Rust, JNI, Fabric API or custom
content is used. Everything is server-side vanilla particles, sounds, effects, blocks,
mobs, and armor-stand markers.

## Ported bosses

| Kind | Brain | Status |
| --- | --- | --- |
| `minecraft:wither` | `WitherBoss` | Ported: two phases (25/75%), false death + 19 s rebirth, 3x vanilla health scaling with +12.5% per extra player, armor below half, barrage (10 spots/player, waves, delayed skulls, soul damage + Wither), phase-2 Soul Blade (2–3 cleaves), Soul Whirl (2–3 spins), Soul Rend (1–2 lunges + crash), one-shot Soul Tether (wither skeletons, shields, heal, break stun), one-shot Soul Rift (waves of undead, ordered star anchors to seal, satiation by healing to full), kill-heal, boss bar, cadence. |
| `minecraft:ender_dragon` | `EnderDragonBoss` | Ported: three phases (20/35/45% of 6x health), 8 s transition/refill, rekindled End Crystals (2 then 4) that heal and grant 20%/crystal Resistance (up to 80%), Downwash, Breath of the End, Turning Eye beam sweep, Crystal Guard discs, Skyfall, The Yielding opening, greeting, boss bar, cadence. Vanilla dragon flight, crystals and death remain in charge. |
| `minecraft:zombie` (tag `just_another_bosses.hollow_king`) | `ZombieBoss` | Ported: two phases (35/65%), 25x health, diamond armour with wear/break lines and diamond sword, Hollow Cleave (150°, second wider sweep below half), Hollow Scepter (expanding ring, second ring below half), Audience (40-tick interruptible channel, 2/3 spectral courtiers, next 3/4 blows echoed 10 ticks later for 10.5), Soul Pull (phase 2, line-of-sight yank + burst), Sovereign's Fall at half health each phase, rift rise transition, boss bars. |
| `minecraft:warden` | `WardenBoss` | Ported: two phases (25/75%), 1.5x health, vanilla armour stripping at 60% each phase, false death + 6 s silence + bigger phase 2 rise, 3 mini Wardens (15% health, 0.65 scale, 25% armour/damage) tether-healing 7.5%/s each while shielding below 50%, break-tether at full or dead, Warden absorption below 60% (1–5 s wind-up, kills a nearby Warden, heals 25%), body block breaking, Resonant Wave (1.5 s charge, 16-block edge, shield-blockable soul, 0.75% health cost, 2 s recovery), boss bars. |
| `minecraft:skeleton` (tag `just_another_bosses.bonewright`) | `SkeletonBoss` | Ported: two phases (35/65%), 25x health, diamond armour wear/break, vanilla bow, Stuck Arrow Volley (5 falling marks, misses stick), Bone Shot (6.25x lane), Knockback Shot (11.25x lane + shove), Wheel (phase 2, 8/10 spokes, two rotated turns, cover-clipped), Endless Quiver (breakable stuck-arrow markers that refire after 2.8 s / 25% faster in phase 2, max 10/14), rift rise transition, boss bars. |
| `minecraft:villager` / `minecraft:zombie_villager` (tag `just_another_bosses.zombie_villager`) | `ZombieVillagerBoss` | Ported: single phase, 22x health, emerald stall trades (good cure/heal/regen vs bad hex/heal, 3/4 emeralds, 4 s fuses, colour-coded rings), Rot Bargain, Rot Feast (heal per victim capped), Plague Cloud (2.6 s pulsing cloud), Ender Pearl reposition (2 hops), Build Up (real 3-high tower or 3x2 plank wall, fully restored on cleanup), Golden Apple (1.3 s interruptible bite), manual chase/melee, boss bar. |

| `minecraft:evoker` (tag `just_another_bosses.evoker`; 40% of natural Evokers promoted by the spawn hook) | `EvokerBoss` | Ported: two phases (25/75%), 22x health, Spoken Runes (4/5 runes, 1.9 s staggered fuses, 0.5 s hold to silence, 11 Soul with 50% rim, delayed pair below half), Fang Chase (7/10 stepping fangs turning up to 23°), Fang Jaws (closing corridor walls), Wololo (112° 12.5-block cover-clipped cone, 10.5 Soul + Nausea), Fang Ring (8 fangs with second rotated ring below half), Rite Unbound spiral below half, boss bars. |
| `minecraft:elder_guardian` | `ElderGuardianBoss` | Ported: two phases (25/75%), 12x health, Curse Pylons (3 breakable prismarine-brick markers, 6.5 s channel, Darkness + Mining Fatigue in hall, 1.5%/s/pylon healing, break all for 2 s daze), Beam Cross, Tide Push, Deep Pressure with mint air pocket, Whirlpool pull + pulses, Sweeping Beam sector, boss bars. |
| `minecraft:pillager` (tag `just_another_bosses.pillager`) | `PillagerBoss` | Ported: two phases (35/65%), 21x health, The Horn (22-tick blow, 1/2 rooted bearers with 2.6 s rings, kill all to break, survivors summon raiders up to 4 adds, 16 s cooldown), Raider's Mark (3.2-block reticle, optional hold, 15 Physical, second stab below half), Raider Volley (4/6 marks + second wave below half), Barrage (6/8 locking lanes, heavy slug below half), Powder Keg (2.0 s fuse, 9 Soul burst, 3.5 s 3-Soul cloud, second keg below half), Smoke Step (teleport behind, decoy + feint shot below half), boss bars. |
| `minecraft:ravager` (tag `just_another_bosses.ravager`) | `RavagerBoss` | Ported: two phases (25/75%), 8.5x health, Shatterfloor hazard pits (10 s, 3 Soul every 10 ticks, refresh not stack), Rampage Stomp (impact + cross tiles, 16 Physical 50% rim, 14-tick kneel), Gore, Horn Sweep (160° arc, 16 Physical, leaves pits), Roar (expanding ring, 11 Physical), Unstoppable Charge (20-block lane, breaks blocks, 20 Physical, 2.8 s stun), boss bars. |

Shared helpers: `BespokeConfig` (live-reloading TOML reader for
`config/just_another_bosses/<boss>.toml` using the Rust key names and defaults),
`BespokeUtil` (cadence, health scaling, targeting/ally rules, physical/soul damage,
directional/overhead shield checks, telegraph rings/discs/arcs/cones/strips, boss bars,
helper tagging), `BespokeRites` (altar patterns, offering/keystone triggers, summoning).

## Altars / rites

Implemented patterns (any of four rotations):

- **The Hollow Lord (`zombie`)**: 3x3 — soul sand corners, gold blocks between; offering
  **64 rotten flesh** dropped in the middle. Consumes altar, spawns zombie tagged
  `just_another_bosses.hollow_king`.
- **The Bonewright (`skeleton`)**: 5x5 `B.B.B / .D.D. / B.@.B / .D.D. / B.B.B` (B bone
  block, D deepslate diamond ore); offering **16 spectral arrows**. Spawns skeleton tagged
  `just_another_bosses.bonewright`.
- **The Greedy Villager (`villager`)**: 3x3 `P.P / C@C / PCP` (P oak planks, C cobblestone);
  keystone **emerald block** placed last in the middle. Spawns villager tagged
  `just_another_bosses.zombie_villager`.
- **The Raid Captain (`pillager`)**: 5x5 `..L.. / .C.C. / L.@.L / .C.C. / ..L..` (L dark
  oak log, C cobblestone); offering **1 goat horn**. Spawns pillager tagged
  `just_another_bosses.pillager`.
- **The Unyoked Ravager (`ravager`)**: 5x5 `.H. / HLH / H@H / HLH / .H.` (H hay block,
  L dark oak log); offering **a saddle**. Spawns ravager tagged
  `just_another_bosses.ravager`.

Entry points for the engine:

```java
BespokeRites.tick(serverLevel);                 // scans dropped offerings near players (cheap, 5-tick cadence)
BespokeRites.onItem(serverLevel, itemEntity);   // preferred: call for each ItemEntity tick / drop
BespokeRites.placeKeystone(serverLevel, pos);   // call after a player places a block
BespokeRites.cleanupAll(serverLevel);           // on server stop
```

`BossesBespoke.tickRites(level)` / `BossesBespoke.cleanup(level)` are convenience wrappers.
`BossesBespoke.register()` also wires the current core's `BossHooks` (`onItemJoin`,
`onPlace`, `onServerTick`, `onServerStopping`, `onMobSpawned` for 40% natural Evokers)
automatically, so altar offerings, keystones and cleanup work with the existing engine.
The wither and dragon need no rite: they are met where they already spawn.

## Engine hooks still needed (outside this package)

1. **Core engine behaviour already present**: `BossEngine` invokes `BossesBespoke.register()`
   reflectively, ticks/cleans every brain, and calls `shields(cx)`/`holdsDeath(...)`.
   Phase transitions use `holdsDeath` plus `setPermanentlyInvulnerable` so a lethal hit at a
   phase boundary is cancelled and the rise starts; `cleanUp` clears saved invulnerability,
   AI pause, scale and attributes.
2. **Optional damage-source polish (not required for the fights to run)**:
   - The Yielding on the dragon should multiply incoming damage by `yield.damage_multiplier`
     (2.0) while the yielding state is active; this package cannot intercept player hits,
     so it currently only stops attacks and opens the 7 s window.
   - Hollow Lord / Bonewright arrow immunity below half health and exact roster health
     hide accounting are approximated with max-health scaling; a damage hook on the boss
     entity can enforce projectile immunity if desired.
3. **Boss bars** are created with `ServerBossEvent` directly in each boss and removed in
   `cleanUp`; no external boss-bar hook is required.
4. **Helper cleanup** tags every summoned helper with both `just_another_bosses.helper` and
   `just_another_bosses.fx` (the core's FX tag) and removes tracked UUIDs in `cleanUp`, so
   nothing survives a fight or reload.

## Exactness pass (2026-12-29, bespoke subagent)

Completed in `bosses/bespoke/**` (Warden/WardenRebirth excluded, owned by the main agent):

- **Fresh-entity false-end rises (Rust `common::phases`)** for Wither, Hollow Lord/`zombie`,
  Bonewright/`skeleton`, Rift Evoker, Ancient Guardian, Raid Captain/`pillager` and
  Unyoked Ravager/`ravager`:
  - Removed every in-place health-threshold rise, `holdsDeath` phase guard and custom phase tag.
  - Entities now restore `Phases.savedPhase`, mark `phase_0` on first load, call
    `Phases.guard(id, nextExists && !rising)` every tick, die for real with loot/XP suppressed
    (engine `Phases.onDeath` + `markNoLoot`), speak the configured `death_line` under the
    configured speaker/colour, and schedule `Phases.Rise` with configured delay, title,
    subtitle, line, reach and 50-tick title lead.
  - Delays match Rust per family: Wither fixed 19 s; zombie/skeleton/pillager/ravager 80–120%
    of `delay_seconds` with 40-tick floor; evoker/elder `delay + [0, transition.jitter_seconds]`.
  - Fresh entities arrive with `Phases.takeRising`, 60-tick invulnerability + `play_rise`
    (roar, refill over 40 ticks, name/size, shrinking soul ring + sculk burst, 44-tick
    knockback-only 7-block explosion + sonic boom, rolling soul-fire ring), then cooldown
    `FIRST_COOLDOWN/2` (Wither/Zombie/Skeleton/Evoker/Elder) or `FIRST_COOLDOWN` (variants),
    plus exact configured phase names/sizes/health shares/bar colours/text colours.
  - Wither keeps its own rise (no magic circle, `entity.wither.spawn`) and final death
    `item_display` `nether_star` burst; Dragon remains in-place per Rust with exact
    `Phases.savedPhase` tags, phase specs, 0.5 health floor trigger, transition display
    crown/shards, title/line timings, refill and finale.
  - Variant death bursts (`common::variant::death_burst`) added for pillager/ravager/greedy
    villager; profile death bursts (`common::passive::effects::DeathLook`) added for
    evoker/elder guardian; Hollow Lord keeps its own 24-flesh death burst.
- **Exact preludes** (`BespokePreludes`), ported from each boss's own Rust source:
  `WitherRebirth` (290 ticks: aura, soul sand T blocks, three skulls orbit/slam/gather, final
  swirl), `LordOfEchoes` (70), `BonewrightAscendant` (70), `SecondWord` (80), `RisingTide` (80),
  `RaidUnending` (70), `HoovesReturn` (70), `StallReopens` (70). Display props use
  `KitCore.Prop` poses/keyframes, exact particles, sounds/scores and `Shockwave`/`Vortex`/
  `Column`/`Rain` stage effects; all props clean up.
- **Exact rites** (`BespokeRites`, `BespokeRiteShows`, `BespokeMagic`):
  - Full Rust altar definitions (bonewright, evoker dark-oak/log + plank altar, pillager,
    ravager, zombie_villager keystone, hollow lord custom altar) with 4 rotations, keystone
    validation, tight offering box, config `[rite] offerings`, 600-tick watched drops and
    48/12 caps.
  - Each boss's own `RiteShow`: QuiverFills (100), UnspokenRite (110), RaidAnswers (100),
    UnyokedBreaksFree (100), StallRises (110) with all props, scores, shockwaves, vortexes,
    columns, rain, finales and clean-up; Hollow Lord custom 100-tick flesh assembly + ritual
    lightning; generic shared 110-tick ritual retained as fallback.
  - `BespokeMagic` ports `common/magic.rs` exactly: particle circle bloom/fade/rings/runes/
    star/spokes/sigil, `OPEN`/`CAST`/`FADE` scores, `MagicCircle` and display `Sigil`
    (text_display rune ring + item motes) using `core.Magic` styles.
  - Rite summons now match Rust tags/drop chances: common rite `[marker]`, evoker
    `[marker, just_another_bosses.rite]`, all equipment drop chances zeroed.
- **Shared helpers**: `BespokeHost` (minimal `KitHost` so bespoke code reuses the
  `profiles/kits/KitCore` Rust `common/cine` port), `BespokeRise` (exact `common/rise.rs`
  arrival + `RiftRise`), `BespokeDeathFx`, `BespokeUtil.bossHide` / `named`; fixed bespoke
  reach constants (evoker 40, pillager/ravager 44), boss hide armor/toughness on all variant and
  profile-backed bespoke bosses, Skeleton/Zombie gear wear constants and baseline stats.
- **Config corrections**: evoker/elder transition jitter now reads `[transition]
  jitter_seconds`; elder curse healing uses Rust's fixed 1.5% max health per standing pylon.

Attack-internal exactness pass (2026-12-29, later bespoke pass):
- Rewrote all 10 bespoke attack kits/cinematics against their Rust sources:
  - `BespokeFx` wraps `KitCore` for exact cine/geometry/score/voicing, shared area shapes,
    `BespokeRise` shockwave, cadence, spikes, blast, and status effects.
  - Greedy Villager (`ZombieVillagerBoss.java`): exact stall trades (good/bad displays, ring fade,
    cure/heal vs hex/rot feed), Rot Bargain, Rot Feast (cap + ring), Plague Cloud (pulses/rings),
    ender pearl hops, Build Up (real tower/wall with restore), Golden Apple (interruptible,
    absorption/regen), gear/attributes, death burst, song and phases.
  - Hollow Lord (`ZombieBoss.java`): exact courtier display props (helmet/chestplate/sword),
    court call/echo cues and geometry, cleave phantom sword/ring, scepter mace + settle/band,
    audience channel/shatter/flank helix, soul pull vortex/trails/burst, Sovereign's Fall
    crying-obsidian prop/rise/impact column/debris, sun shield canopy, half-health aura, gear
    enchant/wear/face swap, final burst.
  - Bonewright (`SkeletonBoss.java`): exact Endless Quiver stuck-arrow displays/interaction
    hitboxes/refire lanes, Stuck Arrow Volley marks/falling arrows/second wave, Bone Shot,
    Knockback Shot, Wheel spokes/turn, gear bow enchantments.
  - Rift Evoker (`EvokerBoss.java`): exact Spoken Runes fuses/silence/fizzle/echo, Fang Chase
    path, Fang Jaws corridor, Wololo clipped wedge/nausea, Fang Ring waves, Rite Unbound spiral,
    Halo presence orb/props/enrage/arrive/death.
  - Ancient Guardian (`ElderGuardianBoss.java`): exact Deep presence orbs/shards/enrage,
    PylonManager prismarine block displays + interaction strikes/channel/heal/break daze, Hall
    Curse threads/darkness/fatigue/heal/fade, Beam Cross, Tide Push, Deep Pressure pocket,
    Whirlpool vortex/pull/pulses, Sweeping Beam.
  - Raid Captain (`PillagerBoss.java`): exact Raider's Mark reticle/javelin prop/second mark,
    Raider Volley arrow displays/two waves, Barrage locked lanes/bolt displays/heavy slugs,
    Powder Keg tnt display/mark/fuse/cloud, Smoke Step decoy/crossbow, Horn Call blow prop/bearers/
    rings/reinforcements, Second Wind vortex/beams, arrival/death pieces, variant death burst.
  - Unyoked Ravager (`RavagerBoss.java`): exact Shatterfloor pit request blackstone displays/
    crumbling/outline/pulse, Rampage Stomp crossing tiles/debris/shockwave, Gore lane/cover,
    Roar ring, Horn Sweep wedge/tiles, Unstoppable Charge carving/keeps-items/crash, stage
    arrival/death/shockwaves.
  - Wither (`WitherBoss.java`): exact `Rng(id)` brain with fresh-entity phase rises and
    `WitherRebirth` prelude handoff, health bars/armor via `WornArmor`, kill-heal via
    `Kills`, layered ability cues, and exact attack internals: Soul Meteor Barrage
    (10 spots/player cap/per-wave RNG, blue/orange rings, delayed hangs/shudders, item-display
    skulls with flight/air strikes/landing explosion, lightning, Wither effect, soul spend/refund),
    Soul Blade (netherite sword display with quaternion upright/edge transform, summon/windup/
    lock/fall/buried/shatter timings, exact strip hit/shield push), Soul Whirl (upright sword,
    draw/windup/spin/shatter, heading sweep test, drift with collision check), Soul Rend
    (rear-up lunge path/break_path/unbreakable stops, crash push/ring, second lunge reset),
    Soul Tether (spot ground search, 3 orbiting black-banner shield displays, wither skeleton
    helpers with equipment/slow falling, staggered shield guard cycle and tether pulses/heal,
    break), Soul Rift (ground tear, 3 orbiting nether-star/interaction anchors with randomized
    order and strike detection, rift mob wave spawn/fire resistance/targeting/heal-on-feed,
    seal/sated cleanup, shockwave), plus exact rise/tired/crystal-independent death burst.
  - Ender Dragon (`EnderDragonBoss.java`): exact `Rng(id)` brain, phase cache, guard hooks
    (`adjustDamage`/`onDamagePost`/`holdsDeath` preserved, `HealthTracker` invulnerability during
    transitions so `/kill` bypasses it), greeting, transition (perch teleport/turn, all sounds/
    bursts, crown/shards item displays with teleport keyframes, title/line timings, lightning,
    refill, wake push, takeoff), rekindled end crystals (random ring angles, `ShowBottom=0`,
    Resistance via `forceAddEffect` up to amp 3, beam lines, heal ticks scaled to phase max),
    final global finale ticker (works after the dying dragon leaves normal tracking),
    and exact attack internals: Wing Gale (10 feather displays riding the band, ring mark/armed
    colors, beat push/band hit, sounds), Breath of the End (amethyst cluster lens, target
    tracking/turn cap, exact cone edge+arc points, burn box/inside test, interval hits),
    Turning Eye (ender-eye display orbit, lane mark, full sweep line hit), Crystal Guard
    (marks under fighters + lone second mark, falling end-crystal shards/shake, ground beam,
    lightning/impact/push/disc), Skyfall (ward crystal ring, hover/dive/takeoff teleport, safe
    ward ring, island-wide split disc hit, impact/lightning), and Yielding (heart/motes
    displays, heartbeat, damage multiplier, title/line, cleanup), plus exact layered cues.
  - Death bursts (`BespokeDeathFx.java`): exact `common/variant.rs::death_burst` (14-piece
    implode/scatter, explosion/large smoke/sound, cleanup at 40 ticks) and
    `common/passive/effects.rs::DeathLook` (staggered 4 pieces/tick, implode/scatter, burst
    particles/sound, cleanup at 50 ticks) with exact display NBT brightness/transforms.
  - Dragon finale ticker is driven from `BespokeRites.tick(level)` and cleared in
    `cleanupAll(null)`; `WitherBoss` and `EnderDragonBoss` use `HealthTracker.setInvulnerable`
    for shielded/transition states so final-damage types still bypass shields.

Verification of this pass:
- `./gradlew compileJava --no-daemon --rerun-tasks` succeeds after all rewrites.
- Live dedicated server (`./gradlew runServer --no-daemon`, RCON) checks:
  - Wither summon loads phase-1 max 225, damage 300 kills phase 1 and schedules the 380-tick
    rebirth; the phase-2 entity appears at full 675 health with `phase_1` tag; final damage starts
    the 24-piece star death burst and removes every display after 50 ticks.
  - Wither Soul Tether triggered at low health (5 skeletons with axe/shield/slow-falling, 3
    orbiting shield displays, health healing over time); `/kill`/generic damage bypasses shields
    and removes skeletons/interactions/stars; Soul Rift opens with 3 interaction anchors, 3 star
    displays and wave mobs, and `/kill` cleanup removes all of them.
  - Dragon summon loads phase-1 324 health; forcing health 0.4 runs the full 8 s transition
    (12 crown/shard displays moved to perch 0,78,0), lands in phase 2 at 567 health with 2 end
    crystals and Resistance II; second 0.4 trigger lands in phase 3 at 729 health with 4
    crystals and Resistance IV; Turning Eye display spawns and cleans up; no log errors.

Remaining differences / core requests (outside bespoke attack internals):
- Core `BossEngine` shield handling: `shields()` is checked for final damage types too, unlike
  Rust `health::shrugsOff` which exempts `minecraft:generic_kill` and `minecraft:out_of_world`.
  Wither and Dragon now avoid this by using `HealthTracker.setInvulnerable` (restoring 1.0 when
  unshielded), so `/kill` works during Rift/Tether/transition; older bespoke shields still use
  `shields()` during rises. A core exemption for FINAL types in `onLivingIncomingDamage` would
  make all brains match Rust.
- Warden (outside this pass) still consumes `Phases.takeFair` on final death before
  `BossEngine` grants the advancement; move `takeFair` behind `next < phases` as previously
  reported.
- No connected player was available in the RCON test session, so player-hit paths, shield
  blocking, advancement toasts, and exact client display interpolation for displays were
  compile- and code-reviewed rather than visually observed. The Dragon final phase kill via a
  real player was not exercised because vanilla `EnderDragon.hurt` rejects non-player damage
  outside its damage tags; `/kill` directly removes the dragon without the hurt hook.
- Health model remains the established bespoke max-HP scaling (`BespokeUtil.healthScaleTotal`
  + `refreshHealth`); absolute flat heals are scaled where necessary to keep the Rust fraction
  (Dragon crystal heal uses `phaseMax/200`; percentages already match).
