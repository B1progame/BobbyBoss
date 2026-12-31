# Test report - 1.0.0

Paper 26.3 build 278, Java 25, a throwaway offline server on 127.0.0.1. "Client" is a protocol 777 bot that
logs in, moves and reads its own health; "stand-ins" are server-side fake players. Nobody has played this
with eyes on a screen apart from two Bedrock photos from a playtest, so looks, feel and balance are unverified.

## Every request and how it was checked
**S** = verified on the server, **T** = unit test or render only, **N** = not verifiable here.

| Request | Status | Evidence / open point |
|---|---|---|
| Shared 10,000 counter, any horse colour, kill lines in chat | S | 4 stand-in kills counted |
| Cinematic birth ritual; pillars rise and hold | S | pillar height sampled: monotonic, then constant, nothing resent |
| 74 attacks (54 Bobby, 15 elite, 5 team), all hurt | S | client lost health to each, table below |
| Attack animations and particles | T | a contact sheet per attack from server recordings; software render |
| Telegraph matches hit area | N | judged only from the sheets, not measured |
| 8 phases, elite clones with own and team attacks | S | phases forced; elite attacks hurt the client |
| Long fight for 20 players (about an hour) | T | calculation from the health formula, never played |
| Always attackable; Strength and Sharpness count; damage shown | S | 12 swings: 124 without, 196 with Strength II |
| Second status bar and attack texts removed | T | code removed |
| Armour from every death (real, test, creative, no damage), repeatedly | S | six drops claimed |
| Drop survives restart; only the winner takes it | S | claimed after restart; other stand-in got nothing |
| Floating drop animation | T | displays counted on the server; no preview sheet of the sequence; full inventory and void/lava paths not exercised |
| One real boss per cycle | T | refusal in code; two real kills in a row each gave one armour |
| `/bobby` and `/bobby admin` only, chest menus, operators only | S | non-operator refused (also namespaced, no tab entries, stale menu); operator clicked every screen |
| Explicit `bobby.admin` grant by a permission plugin | N | no permission plugin installed |
| Armour: speed, jump, frost walker | S | speed 0.303 to 0.379, jump 0.779 to 1.029, armour 7, ice appears and melts |
| Dropped armour item is immune | - | not a feature: protection covers the horse wearing it |
| Achievements (fight, win, own kills) | S | first-kill advancement and winner flow; higher kill steps not reached |
| German and English | T | key parity test |
| Old configuration upgraded | S | first version's file: backed up, kill goal kept |
| Credits B1progame | T | in menu and plugin.yml |
| Bedrock: rotation, lighting, smoothness, drop | N | fixed from the pack maths and playtest photos; no Bedrock client here |
| Never despawns; does not stay stuck in blocks | T | handled in code; not provoked in this round |
| Regeneration | T | unit tests for the healing limits |
| Runs on Paper 26.3 | S | build 278 |
| Geyser loads the extension and 70 meshes from the ZIP | S | Geyser then shut down here, see below |
| A Bedrock player can join | N | Geyser needs a Microsoft host that this test network blocks |

## Performance (20 stand-ins, this container)
| Situation | MSPT | Model displays | CPU of one core, two runs |
|---|---|---|---|
| idle, no boss | not sampled | 0 | 20 % / 19 % |
| fight, phase 1 | 7.2-8.4 | 128 | 35 % / 36 % |
| phase 4, four elites | 13.9-16.3 | 408 | 51 % / 41 % |
| phase 8 | 15.7-19.0 | 128 | 42 % / 41 % |

MSPT must stay under 50. The second run had the Geyser jar installed, but Geyser shuts itself down here,
so **Geyser's cost is not measured**. No Bedrock client was connected. A reported 99 % CPU on a hosted server was not
reproduced.

## ZIP check
Installed from the ZIP onto a new server folder with Geyser 2.12.2 b1352 and Floodgate 2.2.5 b143: all
plugins enabled, the extension loaded with pack 1.2.0 and 70 meshes, a test fight was won in phase 8 and
the armour was claimed. Geyser stopped with "Unable to fetch discovery data"
(client.discovery.minecraft-services.net is blocked here).

## Bedrock smoothness (simulation of the pack's formula, not a client)
| | speed while a part moves at 1.00 | mean delay |
|---|---|---|
| before: 5 updates/s, exponential follow | 0.16 to 2.92 | 146 ms |
| now: 10 updates/s, linear glide | 1.00 to 1.00 | 98 ms |

## Attacks against the client
Health lost (of 20) after the attack was forced alone.

| Attack | By | Lost | Sheet |
|---|---|---|---|
| BEAM | Bobby | 4 | [sheet](preview/attacks/BEAM.png) |
| BITE | Bobby | 20 | [sheet](preview/attacks/BITE.png) |
| BOMB | Bobby | 4 | [sheet](preview/attacks/BOMB.png) |
| BOOMERANG | Bobby | 17 | [sheet](preview/attacks/BOOMERANG.png) |
| CHAIN_DASH | Bobby | 20 | [sheet](preview/attacks/CHAIN_DASH.png) |
| CHAIN_SPARK | Bobby | 17 | [sheet](preview/attacks/CHAIN_SPARK.png) |
| CHECKERBOARD | Bobby | 8 | [sheet](preview/attacks/CHECKERBOARD.png) |
| CORRAL | Bobby | 4 | [sheet](preview/attacks/CORRAL.png) |
| CROSSFIRE | Bobby | 17 | [sheet](preview/attacks/CROSSFIRE.png) |
| CROWN_RAIN | Bobby | 2 | [sheet](preview/attacks/CROWN_RAIN.png) |
| CYCLONE | Bobby | 4 | [sheet](preview/attacks/CYCLONE.png) |
| DONUT | Bobby | 17 | [sheet](preview/attacks/DONUT.png) |
| DUST_STORM | Bobby | 4 | [sheet](preview/attacks/DUST_STORM.png) |
| ECHO | Bobby | 2 | [sheet](preview/attacks/ECHO.png) |
| EMBER_TRAIL | Bobby | 2 | [sheet](preview/attacks/EMBER_TRAIL.png) |
| FRACTURE | Bobby | 17 | [sheet](preview/attacks/FRACTURE.png) |
| GHOST_HERD | Bobby | 20 | [sheet](preview/attacks/GHOST_HERD.png) |
| GOLD_BOLTS | Bobby | 17 | [sheet](preview/attacks/GOLD_BOLTS.png) |
| HALVES | Bobby | 4 | [sheet](preview/attacks/HALVES.png) |
| HAVENS | Bobby | 4 | [sheet](preview/attacks/HAVENS.png) |
| HAY_BARRAGE | Bobby | 8 | [sheet](preview/attacks/HAY_BARRAGE.png) |
| HOOF_SLAM | Bobby | 17 | [sheet](preview/attacks/HOOF_SLAM.png) |
| LASER_BURST | Bobby | 17 | [sheet](preview/attacks/LASER_BURST.png) |
| LASER_EYES | Bobby | 8 | [sheet](preview/attacks/LASER_EYES.png) |
| LASSO | Bobby | 17 | [sheet](preview/attacks/LASSO.png) |
| LEAP | Bobby | 8 | [sheet](preview/attacks/LEAP.png) |
| LOOK_AWAY | Bobby | 4 | [sheet](preview/attacks/LOOK_AWAY.png) |
| MAGNET | Bobby | 4 | [sheet](preview/attacks/MAGNET.png) |
| METEORS | Bobby | 8 | [sheet](preview/attacks/METEORS.png) |
| MINES | Bobby | 17 | [sheet](preview/attacks/MINES.png) |
| NEIGH | Bobby | 17 | [sheet](preview/attacks/NEIGH.png) |
| NOOSE | Bobby | 8 | [sheet](preview/attacks/NOOSE.png) |
| NOVA | Bobby | 4 | [sheet](preview/attacks/NOVA.png) |
| ORBS | Bobby | 4 | [sheet](preview/attacks/ORBS.png) |
| PENDULUM | Bobby | 2 | [sheet](preview/attacks/PENDULUM.png) |
| PILLARS | Bobby | 17 | [sheet](preview/attacks/PILLARS.png) |
| PYLONS | Bobby | 6 | [sheet](preview/attacks/PYLONS.png) |
| REAR_KICK | Bobby | 17 | [sheet](preview/attacks/REAR_KICK.png) |
| RINGS | Bobby | 17 | [sheet](preview/attacks/RINGS.png) |
| SEEKERS | Bobby | 17 | [sheet](preview/attacks/SEEKERS.png) |
| SHOE_VOLLEY | Bobby | 17 | [sheet](preview/attacks/SHOE_VOLLEY.png) |
| SKY_KICK | Bobby | 17 | [sheet](preview/attacks/SKY_KICK.png) |
| SNIPE | Bobby | 2 | [sheet](preview/attacks/SNIPE.png) |
| SPIKES | Bobby | 4 | [sheet](preview/attacks/SPIKES.png) |
| SPREAD | Bobby | 21 | [sheet](preview/attacks/SPREAD.png) |
| STACK | Bobby | 4 | [sheet](preview/attacks/STACK.png) |
| STALKER | Bobby | 17 | [sheet](preview/attacks/STALKER.png) |
| STAMPEDE | Bobby | 17 | [sheet](preview/attacks/STAMPEDE.png) |
| STATUE | Bobby | 17 | [sheet](preview/attacks/STATUE.png) |
| SWEEP_BEAM | Bobby | 4 | [sheet](preview/attacks/SWEEP_BEAM.png) |
| TAIL_WHIP | Bobby | 8 | [sheet](preview/attacks/TAIL_WHIP.png) |
| TREMOR | Bobby | 4 | [sheet](preview/attacks/TREMOR.png) |
| TRIPLE_STOMP | Bobby | 17 | [sheet](preview/attacks/TRIPLE_STOMP.png) |
| WALL_WAVE | Bobby | 4 | [sheet](preview/attacks/WALL_WAVE.png) |
| ANVIL_DROP | Heavy | 20 | [sheet](preview/attacks/ANVIL_DROP.png) |
| BEAM_SQUARE | Team | 17 | [sheet](preview/attacks/BEAM_SQUARE.png) |
| BELLY_FLOP | Heavy | 17 | [sheet](preview/attacks/BELLY_FLOP.png) |
| BLADE_DASH | Swift | 8 | [sheet](preview/attacks/BLADE_DASH.png) |
| BOULDER | Heavy | 17 | [sheet](preview/attacks/BOULDER.png) |
| CYCLONE_TRAIL | Swift | 17 | [sheet](preview/attacks/CYCLONE_TRAIL.png) |
| DECOYS | Trickster | 17 | [sheet](preview/attacks/DECOYS.png) |
| GOLDEN_CAGE | Team | 17 | [sheet](preview/attacks/GOLDEN_CAGE.png) |
| HERD_STRIKE | Team | 17 | [sheet](preview/attacks/HERD_STRIKE.png) |
| HOOF_TRAPS | Trickster | 20 | [sheet](preview/attacks/HOOF_TRAPS.png) |
| PHANTOM_BARRAGE | Trickster | 21 | [sheet](preview/attacks/PHANTOM_BARRAGE.png) |
| QUAKE_PILLARS | Heavy | 17 | [sheet](preview/attacks/QUAKE_PILLARS.png) |
| REBOUND | Swift | 4 | [sheet](preview/attacks/REBOUND.png) |
| SHIELD_DOME | Guardian | 17 | [sheet](preview/attacks/SHIELD_DOME.png) |
| SHIELD_WALL | Guardian | 4 | [sheet](preview/attacks/SHIELD_WALL.png) |
| SWAP_STRIKE | Trickster | 17 | [sheet](preview/attacks/SWAP_STRIKE.png) |
| SYNC_QUAKE | Team | 20 | [sheet](preview/attacks/SYNC_QUAKE.png) |
| TEAM_CHARGE | Team | 17 | [sheet](preview/attacks/TEAM_CHARGE.png) |
| TETHER | Guardian | 20 | [sheet](preview/attacks/TETHER.png) |
| WIND_CROSS | Swift | 17 | [sheet](preview/attacks/WIND_CROSS.png) |

## Automated
`./gradlew build` with unit tests: progression, persistence, one reward per winner, eight-phase health,
healing limits, winnability for 1-60 players, saved fights, scaling, attack selection, language parity,
configuration, model joints, Bedrock rotation maths.
