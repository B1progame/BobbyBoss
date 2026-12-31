# Test report - 0.1.0-alpha

## Automated
`./gradlew build` against `paper-api:26.3.build.278-stable`, Java 25: pass. Unit tests cover
progression, rejection reasons, persistence, reward-once, 8-phase health (no hit skips a phase,
elite gate), healing limits, solo-beats-regeneration and fight length arithmetic, scaling, damage
caps, dodges, attack selection (every attack belongs to a phase), language parity, config, and that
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
| All 33 attacks forced with 20 stand-ins | run, no exceptions, hits capped at 17 |
| Phases 1-8 forced, each uses its own attacks | pass |
| Walls, slabs, water around him; sealed into stone twice | never inside a block when idle; he gets out |
| Mace smash of 100 dealt 4.5; player on a 7-block pillar gets the sky kick; idle regrowth | pass |
| Tick time with 20 stand-ins | about 4-12 ms |

Bugs found and fixed here: the ritual crashed on a particle that needs a colour; several hits in one
tick could skip a phase transition; breaking out of a box could strand him on top of it.

## Not verified
- Anything seen or heard by a real client: model, ritual, meteors, particles, sounds, texts, GUI,
  real melee and bow shots, knockback, the magnet pull.
- Whether each attack's escape actually works for a moving player.
- **Balance and fight length with humans.** The minutes in the README are calculated.
- `/bobby admin check` output, far-arrow reduction, chain spark and stack with moving players.
- Long-run performance on a public server.

## Known limitations
- The armour protects the horse wearing it; dropped as an item it can still be destroyed.
- He dodges only between his own attacks.
