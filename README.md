# BobbyBoss 1.1.0 - The Ten-Thousandth Clone

A Paper raid boss. Java players need no mods and no resource pack. Bedrock players join through Geyser with the
add-on in this repository; see [docs/BEDROCK.md](docs/BEDROCK.md). The Bedrock visuals have not been confirmed on
a real device since the last fixes.

**Download:** see [Releases](https://github.com/B1progame/BobbyBoss/releases).
German and English, chosen per player.

> **Status: early version.** Every attack has been checked to take health from a real protocol client on a
> Paper 26.3 test server (a script, not a person), so looks, feel, balance and whether attacks can be
> dodged are unverified. See `docs/TEST_REPORT.md`.

## Requirements
Paper **26.3** and **Java 25**. No other version is supported or verified.

## Install
1. Put `BobbyBoss-1.1.0.jar` in `plugins/`.
2. Start the server. `config.yml` and `lang/` are created in `plugins/BobbyBoss/`.
3. Optional: stand in an open, flat area, open `/bobby admin` and click **Set arena here**.

## Try the whole fight now
No horses needed. As an operator, in Survival, in a flat open outdoor area, not on Peaceful:

Type `/bobby admin` to open the admin menu, then:

1. **Test fight** - birth ritual and fight. Does not touch progress or advancements, but his death drops a
   real armour (`reward.test-drops: false` turns that off).
2. **Phase 1-8** - jump to a phase (4 calls the elite clones).
3. **Attacks** - start any attack (elite attacks need that elite, so go to phase 4 first).
4. **Despawn** to stop.
5. **Model / Animation preview**, **Give armour**.

To test the real trigger: set the counter to 9,999 in the menu, then kill one wild horse.
Full setup guide, including Bedrock: [docs/INSTALL.md](docs/INSTALL.md).

## Why a kill may not count
All players share one total. A kill counts when a player lands it on an **untamed horse of any colour**.
Every colour counts; tamed (and therefore ridden) horses do not. The plugin tells the killer why a horse did not count, and the admin menu (Check horse) reports the horse you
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
(`visuals.combat-texts`). The phase title is separate and on by default (`visuals.phase-titles`).

Every attack has its own particle shape, colour, sound and body motion. Fighting him to victory (dealing
damage) and being the winner each give a vanilla advancement, in the player's language; test fights give none.

Halfway through every phase except the fourth he goes on a rampage and is then winded for a few
seconds. From phase 5, with four or more players, a clone comes back to help him.

`difficulty.preset` is `NORMAL`, `RAID` or `NIGHTMARE`; single values can be replaced under
`difficulty.overrides`. RAID, for `n` players:

- Health `8000 + 11700 x (n - 1) + 850 x (min(n, 20) - 1)^2`: 8,000 solo, about 182,000 for 10 and
  537,000 for 20. It only grows during a fight.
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
fight stopped (near a player, or in the arena set in the admin menu). If `/kill` or a clean-up plugin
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
| Command | Who | Effect |
|---|---|---|
| `/bobby` | everyone | Menu: legend, progress, own statistics, leaderboard, settings |
| `/bobby admin` | operators | Admin menu (all actions are buttons) |
| `bobby admin reload`, `setkills <n>`, `reset confirm`, `despawn`, `givearmor <player>`, `debug` | console | The console has no inventory |

`bobby.admin` defaults to **false**: operators always have admin rights, anyone else only if a permission
plugin explicitly grants that node. Command blocks and command minecarts are refused.

Own counted kills give personal advancements (1, 100, 1,000, 2,500 and half of the goal).

## Configuration
Every option is commented in `config.yml`. Invalid values are logged and replaced by defaults.
Texts are in `lang/de_DE.yml` and `lang/en_US.yml` (MiniMessage). Your edited copies override the
bundled ones; new keys fall back to the bundled text.

## Progress
Each counted kill sends the killer a private chat line: total of 10,000, percentage and their own
kills. It can be switched off in the `/bobby` menu.

## The reward
**Every Bobby death drops it**, real and test fights alike: it floats above the spot where he fell and only
the winner can take it (walk into it or right-click). With no recorded damage it goes to the killer, else to
whoever called him, else the nearest player. Only real kills move the counter, cycle and advancements.

Only the armour: no items or experience unless you add them under `reward`. It is golden horse
armour, unbreakable, identified by a persistent data marker (renaming ordinary armour does nothing).
While a horse wears it in its armour slot:

- it takes no damage except administrative `/kill`, and is rescued from the void,
- it is 25 % faster, jumps higher and survives 8 blocks more fall,
- it walks on water over melting frosted ice, also when jumping or galloping onto it. Vanilla Frost
  Walker only works on a mob's feet slot, so the plugin emulates it and turns leftover ice back into
  water.

Item names and lore follow the player's **client** language. The language button in `/bobby` changes messages and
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
- Bedrock: the pack maths was checked against one user screenshot and a simulation; no Bedrock client was
  available to verify pack 1.1.0.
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
  duplicating it (Give armour restores it).
- Void rescue only works while the plugin is enabled and the horse's chunk is ticking.
- Config changes do not alter a fight already running.

## Credits
Created by **B1progame**.

The Bedrock display extension in `bedrock-addon/` is a separate work under AGPL-3.0; see its LICENSE.
