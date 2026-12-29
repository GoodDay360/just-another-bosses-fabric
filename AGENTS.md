## graphify

This project has a knowledge graph at graphify-out/ with god nodes, community structure, and cross-file relationships.

When the user types `/graphify`, use the installed graphify skill or instructions before doing anything else.

Rules:
- When graphify-out/graph.json exists, use the graph before your first grep, search or source-file read for a codebase question, and put this rule in every subagent prompt that explores code. For a precise structural lookup, run a terse `file:line` command — `graphify def NAME`, `graphify callers NAME` / `graphify callees NAME` (add `--depth 3` for callers of callers), `graphify chain FROM TO`, `graphify importers FILE`, `graphify tests NAME`, or `graphify outline FILE`; `callers` already cross-checks with rg, so do not grep again to confirm. Use `graphify query "<question>"` for a broad question about how a feature spans files. Read raw files only for the lines these commands point to. Use `graphify path "<A>" "<B>"` for relationships and `graphify explain "<concept>"` for focused concepts. When the answer is under a Markdown heading, `graphify section "<heading>"` prints that section's text, so the .md need not be opened. These return a scoped subgraph, usually much smaller than GRAPH_REPORT.md or raw grep output.
- Dirty graphify-out/ files are expected after hooks or incremental updates; dirty graph files are not a reason to skip graphify. Only skip graphify if the task is about stale or incorrect graph output, or the user explicitly says not to use it.
- If graphify-out/wiki/index.md exists, use it for broad navigation instead of raw source browsing.
- Read graphify-out/GRAPH_REPORT.md only for broad architecture review or when query/path/explain do not surface enough context.
- After modifying code, run `graphify update .` to keep the graph current (AST-only, no API cost).
- A committed graphify-out/graph.json is rewritten whole on every build, so a large diff to it in a pull request is expected. Do not flag it as churn or suggest skipping the graph rebuild or its hooks.

---

# Just Another Bosses — Fabric 26.4 (pure-Java port)

## Project state
- Pure-Java Fabric server-side port of the Rust Horizon mod **Just Another Bosses** (MC 26.4.1, Java 25, Fabric Loader 0.20.1). No Rust/native/JNI in the build or jar.
- The original Rust source stays at `rust/src/` as the behavioral source of truth; `rust/.horizon/` is a vendored SDK mirror and is excluded from graphify. Do not build Rust.
- No Fabric API dependency (mixins only). Server-side only, vanilla-client compatible: no custom items/blocks/entity types/textures/sounds; only vanilla blocks/items/entities/particles/sounds/display entities.
- Current release baseline: `mod_version=0.6.5`; published release `v0.6.5` is the pure-Java port. Do not bump versions, push, or release unless the user asks.

## Architecture (Java)
- `api/` — `BossBrain` (`tick`, `cleanUp`, `shields`, `holdsDeath`, `onDamagePost`, `onHeal`), `BossFactory`, `BossContext`, `BossRegistry`.
- `core/` — `BossEngine` (entity tracking + all server/combat hooks + cleanup), `BossUtil`, `BossHooks`, `ConfigManager`/`BossConfig`, `HealthTracker`, `Phases`, `Fx`, `Advancements`, `Compendium` (`/boss`), `Gate`, `SoulsPower`, `Undead`, `Rng`, `Cadence`, `PlayerPersistentData`.
- `bosses/bespoke/` — Wither, Ender Dragon, Hollow Lord (`zombie` tag), Warden, Bonewright (`skeleton` tag), Greedy Villager (`villager`/`zombie_villager` tag), Evoker, Elder Guardian, Pillager, Ravager + `BespokeRites`, `BespokeUtil`, `BespokeConfig`.
- `bosses/profiles/` — generic profile engine (`MobProfileBoss`, `MoveRunner`, `ProfileFx`, `ProfileConfig`, `Rites`) + 34 active profiles; 4 kinds (`evoker`, `elder_guardian`, `pillager`, `ravager`) are delegated to bespoke and only keep altar/rite data in `BossesProfiles.DELEGATED_TO_BESPOKE`.
- `mixin/` — injects Minecraft 26.4 hooks into `BossEngine`; `HorizonHost` is a thin compatibility facade (no wire protocol/native bridge).
- Config defaults: `src/main/resources/defaults/just_another_bosses/*.toml`; Rust `CONFIG` strings in `rust/src/bosses/**` are authoritative.
- Port notes: `PORT_STATUS.md`, `PORT_BESPOKE.md`, `PORT_PROFILES.md`, `PORT_AUDIT.md`.

## Common commands
- Compile/build: `./gradlew build --no-daemon` (or `./gradlew compileJava --no-daemon`).
- Dev server: `./gradlew runServer --no-daemon` (uses `run/`; EULA accepted; `server.properties` has RCON port 25575 password `test`). Stop via RCON `python3 /tmp/opencode/rcon.py "stop"`; never leave a server process running.
- Graph: `graphify update . --force` after code changes; `graphify query "<question>"`, `graphify def/callers/callees/outline ...`.
- Git: work on `build`; pushing to `build` triggers `.github/workflows/build.yml` (pure-Java build + draft release). Keep remote `main` in sync with `git push origin build:main` only when asked.

## Porting rules
- Strict 1:1 port of the Rust behavior (configs, names, titles, icons, movesets, timings, damage, FX, events, cleanup, persistence) from `rust/src/` — including exact particles, sounds, rites/altars/cinematics, and display-entity animations.
- 100% pure Java only: no Rust/C/C++/JNI/JNA/FFM, no native libraries or linker/cross-compiler/cargo steps, no Fabric API; output jar is Java classes + resources only.
- No memory leaks: every static map/set/cache/list keyed by entity/UUID/player/boss/menu must be cleaned on leave/death/unload/close/logout/reload/server-stop; no unbounded growth, duplicated listeners, dangling tasks, or leftover temp files.
- Copy exact boss names/titles/descriptions/icons/config keys/values from `rust/src`; do not invent names. All 44 bosses follow `rust/src/bosses/mod.rs::ADVANCEMENTS`.
- Boss brains register through `BossRegistry` (bespoke before profiles); delegated kinds must never be double-registered/promoted.
- Natural promotion fires on `mob_spawned` with its real `natural` flag; `BossEngine` re-checks `BossRegistry` after spawn hooks.
- Altar/rite triggers go through `BossHooks`; keep helper tags/cleanup, boss bars, storage, and advancement grants consistent with Rust.
- Do not edit the `Advancements`/`Compendium` metadata data files without updating the matching Rust-derived entries; data pack JSON is generated from them.

## Context handoff (before compaction / at near-max context)
- Run `graphify update . --force` so `graphify-out/` reflects the latest code, then rely on `AGENTS.md` + `graphify query/def/callers/outline` + `PORT_STATUS.md`/`PORT_AUDIT.md`/`PLAYTEST_REPORT.md` to resume without re-reading everything.
- Keep `AGENTS.md` porting state current; note unresolved work explicitly in the latest `PORT_*` doc or a handoff section.
