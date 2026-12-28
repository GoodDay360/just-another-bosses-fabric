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
