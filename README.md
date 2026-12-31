# BobbyBoss 0.1.0-alpha - The Ten-Thousandth Clone

A Paper raid boss for vanilla Java clients: no mods, no resource pack, no other plugins. Bedrock players
via Geyser see a plain horse instead of the model; see [docs/BEDROCK.md](docs/BEDROCK.md).
German and English, chosen per player.

> **Status: early version.** Every attack has been checked to take health from a real protocol client on a
> Paper 26.3 test server (a script, not a person), so looks, feel, balance and whether attacks can be
> dodged are unverified. See `docs/TEST_REPORT.md`.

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

To test the real trigger: `/bobby admin setkills 9999`, then kill one wild horse.

## Why a kill may not count
All players share one total. A kill counts when a player lands it on an **untamed horse of any colour**.
Every colour counts; tamed (and therefore ridden) horses do not. The plugin tells the killer why a horse did not count, and `/bobby admin check` reports the horse you
are looking at. Colours, tamed horses and worlds are set under `progression` in `config.yml`.
After a victory the counter starts again.

## The raid
RAID (default) is meant to take about an hour for 20 players with fully enchanted netherite, and
15-20 minutes for one careful player.

Eight phases, each with its own attacks, name, armour colour and transition: The Awakening, Golden
Fury, The Labyrinth, The Clones (elite clones, he resists damage while they live), Meteor Storm,
The Wild Hunt, Sky and Earth, The True Bobby.

Bobby has 54 attacks of his own, among them laser eyes and six kinds of fast aimed shot that pick out
single players (several at once in big groups). The elites have 15 attacks between them, none shared
with him, and five more they perform **together** about every 20 seconds while at least two live:
united charge, golden cage, turning beam square, united quake, herd and strike. Every attack shows a
warning on the floor or a sight line. Attack names, hints and titles in chat are off
(`visuals.combat-texts`). The phase title is separate and on by default (`visuals.phase-titles`), and a line
beneath the boss bar says when he is vulnerable, protected by his elites or changing phase.

Every attack has its own particle shape, colour, sound and body motion. Fighting him to victory (dealing
damage) and being the winner each give a vanilla advancement, in the player's language; test fights give none.

Halfway through every phase except the fourth he goes on a rampage and is then winded for a few
seconds. From phase 5, with four or more players, a clone comes back to help him.

`difficulty.preset` is `NORMAL`, `RAID` or `NIGHTMARE`; single values can be replaced under
`difficulty.overrides`. RAID, for `n` players:

- Health `8000 + 11700 x (n - 1) + 850 x (min(n, 20) - 1)^2`: 8,000 solo, about 182,000 for 10 and
  298,000 for 20. It only grows during a fight.
- Estimated length, assuming about 21.6 damage per second per player (enchanted netherite, some
  Strength) 40 % of the time: about 16 minutes solo, 57 for 20. **Calculations, not measurements.**
- Normal hits are not capped: Strength, Sharpness and criticals all count, and he can be hit at any
  time after the introduction. Each hit shows its damage above the hotbar. Only a mace smash is
  limited (35 % counts, at most 40). Boss hits are multiplied by 6 and never remove more than 17 of
  20 health.
- He regrows 0.003 % of max health per second in combat and 0.1 % after 6 s without a hit, plus
  0.3 % per player killed (5 % at most). Never back into an earlier phase.
- Against cheese: the mace limit above, arrows from beyond 18 blocks 35 %, nothing from outside
  the arena counts, players in the air or on pillars are shot down, standing inside him hurts.
- Soft enrage after 75 minutes.

### He stays until he is beaten
Only victory or Despawn in `/bobby admin` removes him. With nobody there he waits where he is, without
healing. Health, phase and damage dealt are saved, so after a restart or crash he comes back where the
fight stopped (near a player, or in the arena set with `setarena`). If `/kill` or a clean-up plugin
removes his entities they are put back. `encounter.empty-arena-timeout-seconds` and
`resume-grace-minutes` (both 0 = never) restore the old behaviour.

**Healing:** 0.003 % of max health per second in combat, 0.1 % per second once he has not been hit for
6 seconds, plus 0.3 % for each player he kills (5 % in total at most). He never heals back into an
earlier phase. NORMAL: none in combat; NIGHTMARE: 0.004 % and 0.15 %.

### If nothing hurts
Creative, spectator, invulnerability, Resistance V and Peaceful make a player immune; he is told so
in the action bar. If another plugin cancels Bobby's hits (region protection, god mode), admins get a
message. Riding a horse does not protect: a rider is as grounded as the horse.

## Commands
| Command | Effect |
|---|---|
| `/bobby` | Menu: legend, progress, leaderboard, settings |
| `/bobby status`, `stats`, `top` | Progress, own contribution, leaderboard |
| `/bobby hud` | Toggle the progress bar at the top (off by default) |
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

## Progress
Each counted kill sends the killer a private chat line: total of 10,000, percentage and their own
kills. It can be switched off in the `/bobby` menu.

## The reward
Only the armour: no items or experience unless you add them under `reward`. It is golden horse
armour, unbreakable, identified by a persistent data marker (renaming ordinary armour does nothing).
While a horse wears it in its armour slot:

- it takes no damage except administrative `/kill`, and is rescued from the void,
- it is 25 % faster, jumps higher and survives 8 blocks more fall,
- it walks on water over melting frosted ice, also when jumping or galloping onto it. Vanilla Frost
  Walker only works on a mob's feet slot, so the plugin emulates it and turns leftover ice back into
  water.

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
- Never played by a person: look, feel, balance and whether attacks can be dodged are untested.
- Turning while attacking or a pose such as rearing can still put part of the model into a wall for a
  moment.
- Bedrock: Geyser 2.12.2 and the display extension start on the server, but no Bedrock client has joined.
- The reward armour protects the horse wearing it; dropped as an item it can still be destroyed.
- Entity load: the boss is 128 displays at HIGH and each elite 70, so phase 4 is about 420, above
  the 50-100 target for the boss. The arena radius is now 48 blocks. Meteor waves add about 150 short-lived displays. Use `visuals.quality: MEDIUM` or `LOW` if it lags.
- No real pathfinding: Bobby steers around small obstacles and returns to the arena centre if stuck.
  Build the arena flat and open.
- Arrows only hit the body box; the head box is melee only.
- Difficulty scales boss damage like mob damage. On Peaceful it would be zero, so no fight starts in a
  Peaceful world (a real encounter stays queued). Switching to Peaceful mid-fight makes Bobby harmless.
- Only living Survival/Adventure players attract or are attacked by Bobby.
- Once Bobby is falling he counts as defeated, also on despawn, world unload or shutdown. A hard
  server crash during the roughly 8 second death animation still queues the fight again.
- The terrain wave copies full solid blocks only, and may flicker slightly on some surfaces.
- Bred, spawn-egg or summoned horses count, so the counter can be farmed. Tamed horses do not count.
- Kills are saved about a second after they happen; a hard crash can lose that last second.
- Sealing him in with blocks moves him to the nearest free spot.
- Rewards are at-most-once: a crash at the exact moment of hand-over loses the item rather than
  duplicating it (`givearmor` restores it).
- Void rescue only works while the plugin is enabled and the horse's chunk is ticking.
- Config changes do not alter a fight already running.

## Credits
Created by **B1progame**.
