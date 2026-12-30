# Test report - 0.1.0-alpha

## Done
| Check | Result |
|---|---|
| Unit tests (35) | pass |
| `./gradlew build`, whole plugin, Java 25 | pass, against `io.papermc.paper:paper-api:26.3.build.278-stable` from repo.papermc.io |
| `./gradlew preview` | pass |
| Jar contents | plugin classes, plugin.yml, config.yml, both lang files; no Bukkit/Adventure classes bundled |
| Model renders | inspected by eye (software renderer): angles, slam, gallop, attacks, death, elites, new moves |

Unit tests cover: horse eligibility, 10,000 threshold and milestones, single trigger, duplicate
deaths, victory status and reward written together, persistence and restart requeue, reward-once and tie breaking, phase floors, cooldowns and
range, hit de-duplication, wave/cone geometry, easing and blending, invalid config, shipped config,
language key and placeholder parity, keys used by code, and that no model part detaches in any
frame of any animation for any variant. Added: raid scaling, damage caps, pool growth,
healing limit, enrage ramp, dodge triggers, leash clamping, new attack selection, presets, and that every joint stays seated at least 0.9 px deep in every clip.

## Live server test (Paper 26.3 build 278, Java 25)
Throwaway server in a directory outside the project, offline mode, bound to 127.0.0.1. The Minecraft
EULA was accepted there only, as the user authorised. No real client can join (bot libraries stop at
protocol 26.1), so a throwaway harness plugin (not part of this project) added **server-side stand-in
players** in Prot IV netherite. They do not move, aim or see anything.

| Check | Result |
|---|---|
| Plugin enables; status, debug, setkills, addkills, reload, cleanup, invalid number, top | pass |
| Natural dark-brown horse kills count, white ones do not | pass (3 of 6) |
| Kill count and DEFEATED state survive a restart | pass |
| Solo and 20-player encounter: intro, scaling (1,200 / 77,200), all 10 non-summon attacks run | pass, no exceptions |
| Side-hop, backstep, escape leap, sprint occur; stays within the 30-block leash (max 29.8) | pass |
| 20 players attacking for 62 s: damage taken matches the 12/s per-player cap | pass |
| No boss hit above 15; 20 targets took about 6-12 per hit; the harness kept stand-ins alive | pass |
| Phase II spawns 4 elites; phase III; death; 0 owned entities afterwards | pass |
| Heal on player death (+2 %), soft enrage (timer lowered to 20 s) | pass |
| 10,000 kills -> fight starts -> boss killed -> exactly 1 golden armour, 5 diamonds per player | pass (phase III forced by command) |
| Stop during a fight: no leftover entities | pass |
| Armoured horse loses 0 health to fire, lava, explosion, fall, lightning, drowning, magic, generic; control horse loses health; void rescue | pass |
| Tick time with 20 stand-ins | usually 6-12 ms; short spikes around restarts and joins |

## Not verified
- Anything seen or felt by a real client: model and animation look, particles, sounds, boss bars,
  GUI, item language, head box, real melee swings and bow shots, knockback.
- Whether the telegraphs can actually be dodged, and whether the 12-15 minute estimate and the
  difficulty feel right with 20 real players. **Balance is untested with humans.**
- Fires as real fire/lava blocks on a horse, potion effects, removing the armour again, /kill.
- Internet-facing multiplayer and long-run performance.

## Known limitations
- The armour protects the horse wearing it. Dropped as an item it can still be destroyed.
- He dodges only between his own attacks.

## First in-game checklist
1. `/bobby admin test`: model looks right, melee on body and head and arrows lower health.
2. Try each attack with `/bobby admin attack <name>` and check its escape works.
3. `phase 2`, `phase 3`, kill him, `/bobby admin debug` shows ownedEntities=0.
4. A group fight: watch duration, deaths and tick time; tune `difficulty.overrides`.
