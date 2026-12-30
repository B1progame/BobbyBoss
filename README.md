# BobbyBoss 0.1.0-alpha - The Ten-Thousandth Clone

A Paper raid boss for vanilla clients: no mods, no resource pack, no other plugins.
German and English, chosen per player.

> **Status: early version.** It runs on a Paper 26.3 test server with server-side stand-in players,
> but no real client has ever played it, so looks, feel and balance are unverified. See
> `docs/TEST_REPORT.md`.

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
3. `/bobby admin attack hoof_slam` (also `stampede`, `rear_kick`, `fracture`, `leap`, `summon`,
   `cyclone`, `meteors`, `chain_dash`, `neigh`, `corral`).
4. `/bobby admin despawn` to stop.
5. `/bobby admin model` / `animation slam` - 30 second preview without a fight.
6. `/bobby admin givearmor <you>` - test the immortal horse armour.

To test the real trigger: `/bobby admin setkills 9999`, then kill one wild dark brown horse.

## The raid

The default preset `RAID` is built for about 20 players in Protection IV netherite.

| Attack | How to survive |
|---|---|
| Hoof Slam | jump the ground wave, or get out of the ring |
| Stampede / Zig-Zag Sprint | step sideways out of the marked lane |
| Rear Kick | do not stand behind him |
| Fractured Earth | stand between the cracks |
| Leap (phase III) | leave the landing ring |
| Golden Cyclone | run out of the ring; he is dizzy afterwards |
| Hoof Meteors | move out of your circle |
| Deafening Neigh | jump as the ring reaches you, or hide behind a block |
| Golden Corral (phase III) | leave through the gap in the fence |

He hops, backs off or leaps away from arrow volleys, melee bursts and crowds (with a cooldown), and
gallops around to flank. A shield blocks one hit and is then disabled for 5 seconds.

### Difficulty

`difficulty.preset` is `NORMAL`, `RAID` or `NIGHTMARE`; any single value can be replaced under
`difficulty.overrides`. `/bobby admin reload` applies it to the next fight.

RAID numbers for `n` players:

- Health `1200 + 4000 x (n - 1)`: 1,200 solo, 77,200 for 20. It only grows during a fight (a
  newcomer counts after 5 s; leaving or rejoining changes nothing).
- One hit counts for at most 35 damage, one player for at most 12 per second. 20 players therefore
  deal at most 240/s: over 5 minutes even with perfect uptime. At an assumed 35-45 % uptime the
  health bar lasts **12-15 minutes**, plus time for the elites. These uptimes are estimates, not
  measured with real players.
- He heals 2 % per player he kills, 12 % at most, never back into an earlier phase.
- Soft enrage after 18 minutes: +10 % every 30 s, up to double.
- Elite health is `base x (1 + 0.9 x (n - 1))`; up to 3 elites attack at once.
- Boss hits are multiplied by 4.5 and never remove more than 15 of 20 health.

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
./gradlew build                      # needs repo.papermc.io (paper-api 26.3.build.278-stable)
./gradlew test -PcoreOnly            # logic tests only, no Paper repository
./gradlew preview -PcoreOnly         # renders docs/preview/*.png
./gradlew build -PpaperApiJar=<jar>  # compile against a locally built paper-api
```
The Paper build is pinned in `gradle.properties`.

## Previews
`docs/preview/` holds software renders of the real model and animation data with approximate flat
colours. They are **not** Minecraft screenshots.

## Known limitations
- Never seen by a real client: look, feel, balance and whether attacks can be dodged are untested.
- The reward armour protects the horse wearing it; dropped as an item it can still be destroyed.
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
