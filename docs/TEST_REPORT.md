# Test report - 0.1.0-alpha

## Automated
`./gradlew build` against `paper-api:26.3.build.278-stable`, Java 25: pass. Unit tests cover
progression, rejection reasons, persistence, reward-once, 8-phase health (no hit skips a phase,
elite gate), healing limits, winnability for 1-60 players and fight length arithmetic, saved-fight round trip, scaling, damage
caps, dodges, attack selection (every attack in a phase, long phases show nearly all; own attacks per elite), language parity, config, and that
no model joint comes loose in any frame.

## Live server (Paper 26.3 build 278)
Throwaway server outside the project, offline mode, 127.0.0.1, EULA accepted there only as the user
authorised. At first no real client joined (bot libraries stop at protocol 26.1), so a throwaway harness
added **server-side stand-in players** in Prot IV netherite. They do not move, aim or see.

| Check | Result |
|---|---|
| Real sword kills: brown natural horses count; dark brown, white and tamed do not (dark brown was wrongly the default before) | pass |
| Old config.yml migrated with a backup; DEFEATED state from the old version restarts the counter | pass |
| Armour on a horse: speed 0.179 -> 0.223, jump 0.484 -> 0.734, armour 7, removed again on unequip | pass |
| Frosted ice under an armoured horse on water, all gone within 10 s of removal | pass |
| Armoured horse takes no fire/lava/explosion/fall/lightning/drown/magic damage; void rescue (earlier build) | pass |
| 9,999 + one real kill -> birth ritual -> fight -> all phases and elite gate -> death (health lowered to 11,800) | pass |
| Reward: exactly one golden horse armour, no diamonds; counter back to 0 | pass |
| 33 earlier attacks forced with 20 stand-ins | run, no exceptions, hits at most 17 |
| 14 newest attacks (10 stand-ins) and 12 elite attacks (8 stand-ins) forced | all start, no exceptions, about 2-3 ms per tick |
| Saved fight: phase 6 at 32 %, server restart, resumed in phase 6; rampage and returning clone | pass |
| Abandonment with the grace period set to 1 minute: saved fight dropped | pass |
| Kill, ritual, fight, death, one armour, counter back to 0 (health lowered to 1,500) | pass |
| Phases 1-8 forced, each uses its own attacks | pass |
| Walls, slabs, water around him; sealed into stone twice | never inside a block when idle; he gets out |
| Mace smash of 100 dealt 4.5; player on a 7-block pillar gets the sky kick; idle regrowth | pass |
| Tick time with 20 stand-ins | about 4-12 ms |

Bugs found and fixed here: the ritual crashed on a particle that needs a colour; several hits in one
tick could skip a phase transition; breaking out of a box could strand him on top of it.

## Real protocol client (after the "attacks do no damage" report)
A raw protocol 777 client written for this (it logs in, moves, can ride and reads its own health) stood
on the test server. **Attacks were forced one at a time with the other attacks suppressed, and the
client had to lose health.** A control run without an attack lost none.

| Check | Result |
|---|---|
| All 54 own attacks, 15 elite attacks, 5 team attacks | each took health from the client |
| Attacks from 16-30 blocks (8 of them) | pass; laser eyes failed at 30 and was fixed |
| 14 attacks against the client riding a horse | pass |
| Cause of "no damage" | not reproduced for a standing Survival player. Found: riders counted as airborne and dodged ground attacks; Creative, Peaceful, Resistance V and protection plugins give no sign (they do now) |
| Ridden armoured horse jumping onto water | frosted ice there on landing |
| Kill line in chat; all colours | pass |
| `/kill` on his entities; nobody nearby; restart | restored; waits with health; resumes phase and health |
| Walls, fences, stairs, overhang, trees: 75 samples of the model | 72, then 73 clean; the rest momentary |
| Bedrock stand-in (client listed as Bedrock) | created, visible only to it, damage counted once, removed afterwards |

Not covered by this: the client does not see, hear or dodge.

## Bedrock / Geyser
Geyser and the display extension were **not run**: `download.geysermc.org` and
`repo.opencollab.dev` are blocked here. The extension's source was read; see `BEDROCK.md`.

## Elites, status line, signatures, advancements
| Check | Result |
|---|---|
| Phase 4 reached by damage, client on foot, about 4 min, no forced attacks | each of the four elites started 37-43 attacks (all own specials plus the bite); 23 team attacks |
| Same, client riding a horse, about 3 min | each elite 21-26 attacks; 13 team attacks; the rider was killed once |
| Status line beneath the boss bar (read server-side) | vulnerable, phase change, clones arriving, protected (85%) shown in those states |
| Real counter fight won | the client got both advancements (chat line from the vanilla announcement) |
| Every attack has its own signature, joints stay seated | unit tests; `docs/preview/bobby-signatures.png` shows each strike pose |

Cause of "the clones don't attack": one shared attack token for up to seven players and a fixed list order, so
the trickster never got a turn and the others mostly walked or stood. How the new signatures look in the
game is unverified; the motions are deliberately small in some cases.

## Not verified
- Anything seen or heard by a person: model, ritual, VFX, sounds, menus, Bedrock.
- Whether each attack can actually be dodged by a moving player.
- A real hour-long fight, balance with humans, long-run performance, the arena radius of 48.
- Bedrock and Geyser at all.

## Known limitations
- The armour protects the horse wearing it; dropped as an item it can still be destroyed.
- He dodges only between his own attacks.
