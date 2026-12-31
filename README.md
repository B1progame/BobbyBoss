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

1. `/bobby admin test` - birth ritual and fight. Does not touch progress, gives no permanent reward.
2. `/bobby admin phase 1`-`8` - jump to a phase (4 calls the elite clones).
3. `/bobby admin attack <name>` - force one attack (tab completion lists all of them; elite attacks need that elite, so go to phase 4 first).
4. `/bobby admin despawn` to stop.
5. `/bobby admin model` / `animation slam` - 30 second preview without a fight.
6. `/bobby admin givearmor <you>` - test the horse armour.

To test the real trigger: `/bobby admin setkills 9999`, then kill one wild brown horse.

## Why a kill may not count
All players share one total. A kill counts when a player lands it on an **untamed brown** horse.
Only one horse colour in seven is brown (the very dark "dark brown" one only counts if you add it), and ridden horses are tamed. Since this version the
plugin tells the killer why a horse did not count, and `/bobby admin check` reports the horse you
are looking at. Colours, tamed horses and worlds are set under `progression` in `config.yml`.
After a victory the counter starts again.

## The raid
RAID (default) is meant to take about an hour for 20 players with fully enchanted netherite, and
15-20 minutes for one careful player.

Eight phases, each with its own attacks, name, armour colour and transition: The Awakening, Golden
Fury, The Labyrinth, The Clones (elite clones, he resists damage while they live), Meteor Storm,
The Wild Hunt, Sky and Earth, The True Bobby. Bobby has 47 attacks of his own; each shows a warning
and most a short hint on how to survive it. Each elite has three attacks nobody else uses and its own
colours and effects: Swift (wind), Heavy (stone), Guardian (golden shields, a tether beam you break
by hitting it) and Trickster (illusions).

Halfway through every phase except the fourth he goes on a rampage and is then winded for a few
seconds. From phase 5, with four or more players, a clone comes back to help him.

`difficulty.preset` is `NORMAL`, `RAID` or `NIGHTMARE`; single values can be replaced under
`difficulty.overrides`. RAID, for `n` players:

- Health `4500 + 6500 x (n - 1) + 470 x (min(n, 20) - 1)^2`: 4,500 solo, about 101,000 for 10 and
  298,000 for 20. It only grows during a fight.
- Estimated length, assuming each player lands the capped 12 damage per second 40 % of the time:
  about 18 minutes solo (roughly 12 played very well), 35 for 10 players, 60 for 20. **These are
  calculations, not measurements with real players.**
- One hit counts for at most 30. Boss hits are multiplied by 6 and in tests never removed more than
  17 of 20 health.
- He regrows 0.003 % of max health per second in combat and 0.1 % after 6 s without a hit, plus
  0.3 % per player killed (5 % at most). Never back into an earlier phase.
- Against cheese: mace smashes count 15 %, arrows from beyond 18 blocks 35 %, nothing from outside
  the arena counts, players in the air or on pillars are shot down, standing inside him hurts.
- Soft enrage after 75 minutes.

### A fight that long is saved
Health, phase, elite progress and everyone's damage are saved every few seconds.

- **Restart, crash, `/bobby admin despawn` or a wipe** (nobody in the arena for 5 minutes): he comes
  back where the fight stopped, sized for the players present but at least half the previous raid.
- **Abandoned:** after 30 minutes of server run time with nobody hitting him
  (`encounter.resume-grace-minutes`; time the server is off does not count) the next fight starts fresh.
- Victory and `/bobby admin reset confirm` clear it. Test fights are never saved.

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
| `/bobby admin attack <name>`, `phase <1-8>` | Testing a running fight |
| `/bobby admin check` | Would the horse you look at count? |
| `/bobby admin model [variant]`, `animation <name>` | Previews |
| `/bobby admin givearmor <player>` | Legendary armour for testing |

Permissions: `bobby.use` (everyone), `bobby.admin` (operators).

## Configuration
Every option is commented in `config.yml`. Invalid values are logged and replaced by defaults.
Texts are in `lang/de_DE.yml` and `lang/en_US.yml` (MiniMessage). Your edited copies override the
bundled ones; new keys fall back to the bundled text.

## The reward
Only the armour: no items or experience unless you add them under `reward`. It is golden horse
armour, unbreakable, identified by a persistent data marker (renaming ordinary armour does nothing).
While a horse wears it in its armour slot:

- it takes no damage except administrative `/kill`, and is rescued from the void,
- it is 25 % faster, jumps higher and survives 8 blocks more fall,
- it walks on water over melting frosted ice. Vanilla Frost Walker only works on a mob's feet slot,
  so the plugin emulates it and turns leftover ice back into water.

Item names and lore follow the player's **client** language. `/bobby language` changes messages and
menus only.

## Updating from an older version
An older `config.yml` and the extracted `lang/` files would keep old values and texts. On first
start they are renamed to `*.v<old number>.bak` and replaced by the new defaults; progression, arena and visual
settings are carried over. `state.yml` (the counter) is kept.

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
- Entity load: the boss is 128 displays at HIGH and each elite 70, so phase 4 is about 420, above
  the 50-100 target for the boss. Meteor waves add about 150 short-lived displays. Use `visuals.quality: MEDIUM` or `LOW` if it lags.
- No real pathfinding: Bobby steers around small obstacles and returns to the arena centre if stuck.
  Build the arena flat and open.
- Arrows only hit the body box; the head box is melee only.
- Difficulty scales boss damage like mob damage. On Peaceful it would be zero, so no fight starts in a
  Peaceful world (a real encounter stays queued). Switching to Peaceful mid-fight makes Bobby harmless.
- Only living Survival/Adventure players attract or are attacked by Bobby.
- Once Bobby is falling he counts as defeated, also on despawn, world unload or shutdown. A hard
  server crash during the roughly 8 second death animation still queues the fight again.
- The terrain wave copies full solid blocks only, and may flicker slightly on some surfaces.
- Bred, spawn-egg or summoned brown horses count, so the counter can be farmed. Tamed horses do not count.
- Kills are saved about a second after they happen; a hard crash can lose that last second.
- Sealing him in with blocks moves him to the nearest free spot.
- Rewards are at-most-once: a crash at the exact moment of hand-over loses the item rather than
  duplicating it (`givearmor` restores it).
- Void rescue only works while the plugin is enabled and the horse's chunk is ticking.
- Config changes do not alter a fight already running.
