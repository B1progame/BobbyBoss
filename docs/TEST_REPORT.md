# Test report - 0.1.0-alpha

## Automated
`./gradlew build` against `paper-api:26.3.build.278-stable`, Java 25: pass. Unit tests cover
progression, rejection reasons, persistence, reward-once, 8-phase health (no hit skips a phase,
elite gate), healing limits, winnability for 1-60 players and fight length arithmetic, saved-fight round trip, scaling, damage
caps, dodges, attack selection (47 attacks, every one in a phase, long phases show nearly all; three own attacks per elite), language parity, config, and that
no model joint comes loose in any frame.

## Live server (Paper 26.3 build 278)
Throwaway server outside the project, offline mode, 127.0.0.1, EULA accepted there only as the user
authorised. No real client can join (bot libraries stop at protocol 26.1), so a throwaway harness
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

## Not verified
- Anything seen or heard by a real client: model, ritual, meteors, particles, sounds, texts, GUI,
  real melee and bow shots, knockback, the magnet pull.
- Whether each attack's escape actually works for a moving player, including all newest and elite
  ones: the stand-ins cannot sneak, look away, carry the bomb, stamp out totems or break the tether.
- A real hour-long fight: pacing, boredom, whether 298,000 health is right.
- **Balance and fight length with humans.** The minutes in the README are calculated.
- `/bobby admin check` output, far-arrow reduction, chain spark and stack with moving players.
- Long-run performance on a public server.

## Known limitations
- The armour protects the horse wearing it; dropped as an item it can still be destroyed.
- He dodges only between his own attacks.
