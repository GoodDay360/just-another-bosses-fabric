# Pure-Java Port Status

The mod now runs on a pure-Java boss engine. The Rust/native JNI bridge, wire protocol,
Cargo build tasks and native library packaging have been removed; Java 25 + Fabric Loom is
the only build path.

## Ported core systems (`com.goodday360.justanotherbosses.core`)

- **BossEngine** — tracks bosses per `(dimension, entity id)`, entity join/leave, server tick,
  server start/stop/reload, player login, mob spawn, and all living/player/block/menu/command
  hooks from `rust/src/lib.rs`. Builtin boss packages are registered reflectively
  (`bosses.bespoke.BossesBespoke.register()`, `bosses.profiles.BossesProfiles.register()`)
  so the tree compiles before those packages land.
- **BossRegistry / BossContext / BossBrain** — API contract preserved and extended with
  optional `holdsDeath`, `onDamagePost`, `onHeal` defaults and context health/config helpers.
- **ConfigManager / BossConfig** — TOML-subset parser and loader (`config/just_another_bosses/*.toml`,
  world `serverconfig` override, mtime reload, missing-key warnings). Bundled default configs
  are shipped under `src/main/resources/defaults/just_another_bosses/`.
- **HealthTracker** — boss health scaling by damage division, co-op player scaling, roster
  boost, specialized-enemy extra hide, invulnerability (`Float.POSITIVE_INFINITY`), `Scaling`.
- **Rng / Cadence** — exact SplitMix64/xorshift RNG and jittered/chained attack cadence.
- **Phases** — phase specs/config loading, health shares, false-end guard/loot suppression,
  pending rising phases with prelude/title/speech, phase tags, size/name application, custom
  boss bars via vanilla `CustomBossEvents`, bar sweeping.
- **Fx** — helper `just_another_bosses.fx` tagging, tracked helper summon/discard/all, sweep
  and near-player sweep, NBT helpers and entity NBT merging.
- **BossUtil** — damage (physical `mob_attack`/`player_attack` vs soul `magic`/`indirect_magic`),
  particles/dust, sounds, text/colors/speech/titles, commands, level/block/entity/collision
  queries, ground-below, line of sight, target selection, boss-bar helpers.
- **Advancements / SoulsPower / Gate / Compendium / Undead / PlayerPersistentData** — boss tab
  entries and data-pack generation, persisted wins, Souls Power damage/toughness bonus, End
  gate, vanilla chest-menu `/boss` compendium, undead sunlight ward, persisted player compound.
- **BossHooks** — optional listener hooks for boss packages (entity join, item offering,
  mob spawned, attack, block place, server tick/stop).
- **Mixins** — call `BossEngine` directly; `HorizonHost` remains as a thin delegating facade.

## Simplified or remaining

- Boss packages (`bosses.bespoke`, `bosses.profiles`) are owned by other agents and are not
  part of this change; their gameplay/movesets remain to be supplied there.
- `common::altar` / `common::rite` cinematics, `common::cine` staging/budget, `common::vigil`
  chunk tickets, `common::magic` circle rendering and `common::souls` drain visuals are not
  fully ported. Bosses can implement their own visuals with `Fx` / `BossUtil` and `BossHooks`.
- Warden drop multiplication and some death/drop-event details are limited by the existing
  mixin surface (loot cancellation and Warden XP are ported).
- The `/boss` compendium is functional but simplified compared to the Rust version (no
  asynchronous slot-by-slot page building; pages open on the next server tick).
- Config default text for bosses is shipped from the current generated `run/config` snapshot;
  boss packages may override defaults through `ConfigManager.registerDefault`.
