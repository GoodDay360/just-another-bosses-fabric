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
- **Advancements / SoulsPower / Gate / Compendium / Undead / PlayerPersistentData** — 44
  Rust-exact boss tab entries (titles/descriptions/icons/heads/tiers/encounters/altars/rites),
  persisted wins, Souls Power damage/toughness bonus, End gate, full 1:1 vanilla chest-menu
  `/boss` compendium port (list/rite/altar pages, slots, lore/colors, glint, tooltips,
  queue/cache), undead sunlight ward, persisted player compound. The 46 advancement JSONs ship
  as Fabric mod resources under `src/main/resources/data/just_another_bosses/advancement/` and
  are loaded automatically in every world by the built-in `ModDataPack` source injected through
  `PackRepositoryMixin` (`Found new data pack just_another_bosses, loading it automatically`).
  `BossEngine` no longer writes `world/datapacks/just_another_bosses`; it only removes stale
  runtime-generated legacy packs.
- **BossHooks** — optional listener hooks for boss packages (entity join, item offering,
  mob spawned, attack, block place, server tick/stop).
- **Mixins** — call `BossEngine` directly; `HorizonHost` remains as a thin delegating facade.

## Final status (updated after full port pass)

- All 44 bosses are ported in pure Java: 10 bespoke bosses in `bosses/bespoke/` (Wither,
  Ender Dragon, Hollow Lord, Warden, Bonewright, Greedy Villager, Evoker, Elder Guardian,
  Pillager, Ravager) and all 34 profile-driven bosses in `bosses/profiles/kits/` with exact
  per-boss kits, preludes, and rites. Generic `MoveRunner` remains only as a fallback; every
  profile has a registered dedicated kit.
- Advancement metadata, data pack, and `/boss` compendium are 1:1 with Rust: 44 exact entries,
  46 JSONs served by the built-in `ModDataPack` source, full list/rite/altar pages, clicks,
  tooltips, queue/cache and cleanup.
- Core systems ported: boss tracking/hooks, configs, health/scaling/armor, phases/false ends,
  altar/rite triggers and shows, magic circles/sigils, cine stage/budget, soul drain visuals,
  kills/strikes, vigil tickets, worn armor, undead ward, Souls Power, End gate, advancements,
  compendium, helper sweeping, and leak cleanup on leave/death/unload/close/logout/reload/stop.
- Pure Java only: 100% Java classes + resources in the jar, no Rust/C/JNI/JNA/FFM/native libs,
  no linker/cargo, no Fabric API. All visual/effect content uses vanilla entities/particles/
  sounds/display entities.
- Known host-level notes are documented at the end of `PORT_AUDIT.md` (e.g. Java vanilla has no
  per-mob activation-range API; `Magic`/`Cine` callers use the exact shared implementations in
  `core.Magic`, `KitCore`, and `BespokeMagic`; `Advancements.grant` awards directly rather than
  via the `/advancement` command). Player-dependent `/boss` click/toast/gate paths were verified
  by static/parity review and the recent live client playtest, not an automated connected client.

## Core/api/mixin audit (2026-12-29)

All `core/**`, `api/**`, `mixin/**`, `JustAnotherBossesMod` and `HorizonHost` were audited
against `rust/src/lib.rs`, `rust/src/common/**` and `rust/src/bridge.rs`; full details, fixes,
live evidence and remaining differences are in `PORT_AUDIT.md` "Core/api/mixin audit pass".
Key corrections in this pass: damage hook order (incoming after vanilla guards; pre-damage after
armor/Resistance redirecting `getDamageAfterMagicAbsorb`; tuning pre-armor), hard-damage bypass
and non-final unfair `Advancements.forget`, bespoke advancement reach constants, Warden
dig-cooldown NBT on raised phases, Warden drop-boost snapshot bug, Wither-only SoulFx ticking,
logout/leave/stop cleanup for all core static maps/queues/tickets/preludes, config reload/root
resets, `/boss` idempotent registration, and BossUtil/Fx/Phases parity fixes.

Verified on the final jar: pure classes/resources (786 entries, 46 advancement JSONs, 45 default
TOMLs, zero native libraries), fresh world auto-loads the data pack and writes defaults
byte-identically, all 44 bosses live-spawn/track/name/phase-transition/final-death/cleanup 44/44
via RCON, altars/rites for profile Blaze and bespoke Hollow Lord, live config reload + `/reload`,
pending-rise save/restart persistence, `/kill` while rising/shielded, and zero server-log
exceptions. Player-dependent paths (`/boss` click/close, advancement toast, SoulsPower, End
gate) remain verified by source review/static data comparison only because no client connected.

Remaining core notes: `Magic.draw` still uses the earlier simplified signature/layout; `Cine`
lacks the full Rust stock-effect catalogue; `Fx.sweepNearPlayers` has no 256-entity budget cursor;
`Vigil` does not raise entity activation range (brains tick directly); `Compendium` keeps its
256-entry cache cap; `Advancements.grant` uses direct `award` instead of a command. Outside core
scope: `bosses/bespoke/ZombieBoss.java:1752-1773` still schedules its next phase on hard kills
(`/kill` on phase-0 Hollow Lord spawns The Lord of Echoes; use `rises = !hard && takeDied`);
`bosses/profiles/MobProfileBoss.java:517` adds the profile marker tag to raised phases (Rust
raised phases carry only phase/rising tags); `bosses/bespoke/BossesBespoke.java:26` registers an
extra `minecraft:zombie_villager` alias not present in Rust (`villager` only).
