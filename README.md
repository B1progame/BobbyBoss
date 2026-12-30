# BobbyBoss 0.1.0-alpha - The Ten-Thousandth Clone

A Paper raid boss for vanilla clients: no mods, no resource pack, no other plugins.
German and English, chosen per player.

> **Status: prototype that has never run on a server.** It compiles and its logic is unit tested.
> Nothing has been seen in game. See `docs/TEST_REPORT.md`.

## Requirements
Paper **26.3** and **Java 25**. No other version is supported or verified.

## Install
1. Put `BobbyBoss-0.1.0-alpha.jar` in `plugins/`.
2. Start the server. `config.yml` and `lang/` are created in `plugins/BobbyBoss/`.
3. Optional: stand in an open, flat area and run `/bobby admin setarena`.

## Try the whole fight now
No horses needed. As an operator, in Survival, in a flat open outdoor area, not on Peaceful:

1. `/bobby admin test` - full introduction and fight. Does not touch progress, gives no permanent reward.
2. `/bobby admin phase 2` - call the four elites. `phase 3` - enraged Bobby.
3. `/bobby admin attack hoof_slam` (also `stampede`, `rear_kick`, `fracture`, `leap`, `summon`).
4. `/bobby admin despawn` to stop.
5. `/bobby admin model` / `animation slam` - 30 second preview without a fight.
6. `/bobby admin givearmor <you>` - test the immortal horse armour.

To test the real trigger: `/bobby admin setkills 9999`, then kill one wild dark brown horse.

## Commands
| Command | Effect |
|---|---|
| `/bobby` | Menu: legend, progress, leaderboard, settings |
| `/bobby status`, `stats`, `top` | Progress, own contribution, leaderboard |
| `/bobby hud` | Toggle the progress bar |
| `/bobby language de\|en\|auto` | Choose language (default: client language, else English) |
| `/bobby admin spawn` / `test` | Test fight near you (both are the same) |
| `/bobby admin despawn` | Stop a fight. A real fight is queued again after `retry-seconds` |
| `/bobby admin setkills <n>`, `addkills <n>`, `reset confirm` | Progress |
| `/bobby admin setarena`, `reload`, `cleanup`, `debug` | Maintenance |
| `/bobby admin attack <name>`, `phase <1-3>` | Testing a running fight |
| `/bobby admin model [variant]`, `animation <name>` | Previews |
| `/bobby admin givearmor <player>` | Legendary armour for testing |

Permissions: `bobby.use` (everyone), `bobby.admin` (operators).

## Configuration
Every option is commented in `config.yml`. Invalid values are logged and replaced by defaults.
Texts are in `lang/de_DE.yml` and `lang/en_US.yml` (MiniMessage). Your edited copies override the
bundled ones; new keys fall back to the bundled text.

## The reward
Real golden horse armour, unbreakable, glinting, identified by a persistent data marker (renaming
ordinary armour does nothing). A horse wearing it in its armour slot takes no damage except
administrative `/kill`; a horse that falls into the void is returned to its last safe spot in the
same world. One per encounter, to the highest damage dealer by default.

Item names and lore follow the player's **client** language. `/bobby language` changes messages and
menus only.

## Build
```
./gradlew build                      # needs repo.papermc.io
./gradlew test -PcoreOnly            # logic tests only, no Paper repository
./gradlew preview -PcoreOnly         # renders docs/preview/*.png
./gradlew build -PpaperApiJar=<jar>  # compile against a locally built paper-api
```
`gradle.properties` has `paperVersion=26.3.build.+`. This has not been resolved against Paper's
repository. Check that it does, then pin the build number for reproducible builds.

## Previews
`docs/preview/` holds software renders of the real model and animation data with approximate flat
colours. They are **not** Minecraft screenshots.

## Known limitations
- Never run in game: look, feel, balance, timing and multiplayer behaviour are untested.
- Entity load: the boss is 126 displays at HIGH and each elite 70, so phase II is about 400, above
  the 50-100 target for the boss. Not profiled. Use `visuals.quality: MEDIUM` or `LOW` if it lags.
- No real pathfinding: Bobby steers around small obstacles and returns to the arena centre if stuck.
  Build the arena flat and open.
- Arrows only hit the body box; the head box is melee only.
- Difficulty scales boss damage like mob damage. On Peaceful it would be zero, so no fight starts in a
  Peaceful world (a real encounter stays queued). Switching to Peaceful mid-fight makes Bobby harmless.
- Only living Survival/Adventure players attract or are attacked by Bobby.
- Once Bobby is falling he counts as defeated, also on despawn, world unload or shutdown. A hard
  server crash during the roughly 8 second death animation still queues the fight again.
- The terrain wave copies full solid blocks only, and may flicker slightly on some surfaces.
- Bred or spawn-egg dark brown horses count, so the counter can be farmed. Tamed horses do not count.
- Kills are saved about a second after they happen; a hard crash can lose that last second.
- Rewards are at-most-once: a crash at the exact moment of hand-over loses the item rather than
  duplicating it (`givearmor` restores it).
- Void rescue only works while the plugin is enabled and the horse's chunk is ticking.
- Config changes do not alter a fight already running.
