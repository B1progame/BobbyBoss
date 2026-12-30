# Test report - 0.1.0-alpha

## Done
| Check | Result |
|---|---|
| Unit tests (24) | pass |
| Compile, whole plugin, Java 25 | pass, against a `paper-api` compiled with javac from PaperMC/Paper tag `26.3` |
| Jar contents | plugin classes, plugin.yml, config.yml, both lang files; no Bukkit/Adventure classes bundled |
| Model renders | inspected by eye (software renderer): angles, slam, gallop, attacks, death, elites |

Unit tests cover: horse eligibility, 10,000 threshold and milestones, single trigger, duplicate
deaths, victory status and reward written together, persistence and restart requeue, reward-once and tie breaking, phase floors, cooldowns and
range, hit de-duplication, wave/cone geometry, easing and blending, invalid config, shipped config,
language key and placeholder parity, keys used by code, and that no model part detaches in any
frame of any animation for any variant.

## Not done
- **No server was started and no client connected.** None of the in-game items in the specification
  are verified: spawning, melee/arrow hits, head box, animation in game, wave/damage sync as seen by
  players, elites, phases, GUI, item language rendering, armour immunity, void rescue, restart
  behaviour, cleanup, multiplayer, performance.
- The build has not been run against Paper's own repository.
- `LegendaryArmor`, listeners and combat classes have no automated tests (they need a server).

## First in-game checklist
1. Console clean on enable; `/bobby` opens; German client shows German.
2. `/bobby admin test`: model looks right, no spinning parts, melee on body and head and arrows lower health.
3. Jump over the slam wave; stand in it; block with a shield.
4. `phase 2`: four elites, reduced damage, vulnerable after they die; `phase 3`.
5. Kill him: collapse, no leftover entities (`/bobby admin debug` shows ownedEntities=0).
6. `givearmor`, equip, try fall, lava, explosion, void; remove armour and check damage returns.
7. Restart and repeat 6; rename ordinary golden horse armour and confirm no protection.
