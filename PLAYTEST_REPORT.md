# Playtest report — Just Another Bosses (pure-Java 0.6.5)

**Date:** 2026-12-29 (Asia/Bangkok)  
**Build tested:** current tree at 05:38 (`./gradlew build --no-daemon` succeeded; `build/libs/just-another-bosses-0.6.5.jar`, no `.so`/`.dll`/`.dylib`/native entries)  
**Client:** Minecraft 26.4.1 Fabric dev client launched with `./gradlew runClient --no-daemon` (Vulkan, RTX 4060), isolated client dir `/tmp/opencode/playtest-client`  
**World:** singleplayer Creative, superflat, `JAB Playtest`, Allow Commands ON; controlled via niri + xdotool/grim on the real desktop.

All screenshots are in `playtest/screenshots/` (also copied to `/tmp/opencode/playtest-shots/`).

## Summary

| Check | Result |
|---|---|
| Build compiles, pure-Java jar | PASS — build successful, no native entries |
| Client launches, world loads, no crash | PASS |
| Advancement tab icons/titles/background | **PASS after manual pack enable; FAIL on fresh world** — generated datapack was not auto-enabled (bug below) |
| Advancement metadata for all 44 bosses | PASS — generated JSON has correct titles/icons; no fallback/experience-bottle icons |
| `/boss` list, pages, lore, summary | PASS |
| `/boss` rite/altar page, grid, note, keystone, back | PASS |
| Greedy Villager spawn/name/scale/chat/wall/boss bar/cleanup | PASS (lightweight visual check) |
| Client/server exceptions during gameplay | PASS — none from mod after enabling pack |

## Bug found: fresh singleplayer world does not enable the mod datapack

1. Create a new singleplayer world (Creative, superflat, commands ON) and join.
2. Open Advancements (`L`): screen shows “There doesn't seem to be anything here...” with no tabs; log says `Loaded 2 advancements`.
3. `/datapack list` reports: `There are 1 data pack(s) enabled: [vanilla (built-in)]` and `There are 1 data pack(s) available: [file/just_another_bosses (world)]`.
4. Workaround that works immediately: `/datapack enable "file/just_another_bosses"` → `Loaded 1965 advancements` / `Loaded 48 advancements`, and the **Just Another Bosses** tab appears with all nodes.

The pack files are generated correctly into `saves/<world>/datapacks/just_another_bosses/` (46 JSON files), they are just not enabled in the new world. Note: a dedicated server log did show `Found new data pack file/just_another_bosses, loading it automatically`; the problem is specific to this singleplayer new-world flow. No Java files were edited by this playtest.

Screenshot of the empty state was overwritten when re-captured after enabling; evidence is the `/datapack list` output and log line above. Screenshot after enabling: [03-advancements-open.png](playtest/screenshots/03-advancements-open.png).

## Verified results

### Advancement tab
After enabling the pack, the tab shows the custom **Just Another Bosses** root (`soul_soil` background, Wither Skeleton Skull icon) with 44 challenge nodes. Spot-checked visually:
- Wither — `Devourer of Souls`, nether star icon, “Set its stolen souls free”, `+5% Souls Power` ([06-advancement-wither.png](playtest/screenshots/06-advancement-wither.png))
- Warden — `What the Silence Hid`, echo shard icon, “Slay what the Deep Dark kept buried”, `+5%` ([07-advancement-warden.png](playtest/screenshots/07-advancement-warden.png))
- Greedy Villager — `The Greedy Villager`, emerald icon, “End what the rot kept standing”, `+1.5%` ([08-advancement-greedy-villager.png](playtest/screenshots/08-advancement-greedy-villager.png))
- Iron Golem — `The Iron Warden`, iron block icon, “Release the guardian from its oath”, `+3%` ([09-advancement-iron-golem.png](playtest/screenshots/09-advancement-iron-golem.png))

Programmatic check of the 46 generated advancement JSONs: all 44 boss entries have the expected titles and non-fallback icons (none use `experience_bottle`/`paper`/`air`).

### `/boss` compendium
- List opens as “The Corrupted (1/2)”, 28 entries on page 1, 16 on page 2; next/previous arrows work ([04-boss-compendium-list.png](playtest/screenshots/04-boss-compendium-list.png), [05-boss-compendium-page2.png](playtest/screenshots/05-boss-compendium-page2.png)).
- Entry tooltip verified: “Devourer of Souls / Set its stolen souls free / A rite calls it — click / +5% Souls Power”. Summary slot shows “Souls Power / Bosses defeated: 0 / 44 / Souls Power: +0 / Damage: +0 / Armor Toughness: +0 / Defeat bosses to gain Souls Power”.
- Clicking Wither opens its rite page: 3×3 soul-sand/skull pattern on the 5×5 board, book note tooltip “The Rite / Build it upright / Set the skulls last”, back arrow returns to the list ([10-compendium-wither-rite.png](playtest/screenshots/10-compendium-wither-rite.png)).
- Clicking Greedy Villager on page 2 opens its altar page: oak/cobblestone/emerald block pattern, “The Keystone / Block of Emerald / Placed in the middle last” tooltip, note book and back arrow ([11-compendium-greedy-altar.png](playtest/screenshots/11-compendium-greedy-altar.png), [12-compendium-keystone-tooltip.png](playtest/screenshots/12-compendium-keystone-tooltip.png)).

### Greedy Villager quick check
- Summoned with `/execute at @s run summon minecraft:villager ^ ^1 ^4 {Tags:["just_another_bosses.zombie_villager"]}`; spawn chat line “I kept my emerald, and I am still waiting for a customer.”; named **The Greedy Villager**, scaled villager, green/emerald particles ([13-greedy-villager-spawn.png](playtest/screenshots/13-greedy-villager-spawn.png), [14-greedy-villager-idle.png](playtest/screenshots/14-greedy-villager-idle.png)).
- It cast Build Up during the short wait (an oak-plank wall appeared beside it); in Survival the green boss bar **The Greedy Villager** appeared at full health and telegraph particles played ([15-greedy-villager-survival-bossbar.png](playtest/screenshots/15-greedy-villager-survival-bossbar.png)).
- `/kill @e[type=villager]` logged death line “The rot is gone, and the villager finally rests.” and the built oak planks were restored to air ([16-greedy-villager-cleanup.png](playtest/screenshots/16-greedy-villager-cleanup.png)).

Observation: in Creative no boss bar is shown because boss-bar recipients are limited to survival/adventure fighters (`BespokeUtil.Bar.show`); switching to Survival showed it immediately. This may be intended, noting it since the request asked for a creative check.

## Logs / cleanup
- Latest client log had no mod-caused exceptions or warnings during the playtest; the only warnings were unrelated startup ones (offline auth/Realms 401, missing narrator `libflite.so`, and vanilla `Requested post effect does not exist: minecraft:end_of_frame`).
- Note for future command scripts on MC 26.4: gamerule IDs are now snake_case (`do_daylight_cycle`, `do_mob_spawning`, `do_weather_cycle`), not camelCase.
- Client exited via Save and Quit to Title → Quit Game; log ends with `Stopping!`. All test processes were stopped (`no playtest processes`); no repo source files were modified (only `PLAYTEST_REPORT.md` and `playtest/` added).
---

## Follow-up fix (after this playtest)

The fresh-world data-pack bug found above is fixed: the 46 advancement JSONs now ship as
built-in mod resources under `data/just_another_bosses/advancement/`, served by `ModDataPack`
through `PackRepositoryMixin` as a required built-in data pack. No world-datapack folder is
written and no `/datapack enable` is needed. Verified on a fresh dedicated server: log
`Found new data pack just_another_bosses, loading it automatically`, `Loaded 1965 advancements`
(1919 vanilla + 46 mod), `datapack list` shows `[just_another_bosses (built-in)]` enabled.
