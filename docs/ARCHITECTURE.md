# BobbyBoss - research and architecture

Target: Paper 26.3 (API version "26.3"), Java 25, vanilla clients, no dependencies.
API signatures were checked against the PaperMC/Paper git tag `26.3`.

## Layers
- `dev.bobbyboss.core.*` - no Bukkit imports: math, skeleton, animation, model
  definition, wave geometry, combat rules, progression, language lookup. Unit tested.
- everything else - the Paper adapter: entities, events, commands, UI.

## Decisions
| Topic | Decision | Why |
|---|---|---|
| Model | 70-131 BlockDisplays (126 at HIGH), one per cuboid, posed by a bone hierarchy (JOML). All displays sit at the model origin with yaw 0; the matrix carries everything. | No rider/teleport drift, one matrix per part. |
| Smoothness | Pose sampled every 2 ticks, interpolation and teleport duration 2; unchanged parts are not resent. Parts are sent as explicit translation/rotation/scale, not raw matrices. | Fewer packets; avoids parts spinning when the client decomposes a matrix. |
| Hitbox | Hidden, silent, AI-less **Horse** proxy sized with the `scale` attribute, plus an Interaction box on the head whose clicks are replayed with `player.attack(proxy)`. | A horse gives exactly a horse-shaped box (Ravager was considered and rejected). Living entities get normal melee/arrow damage and attribution. |
| Health | One authoritative `HealthPool` in core. The proxy takes `setDamage(0)` after `getFinalDamage()` is read, so it never loses health. | Phase floors mean big hits never skip the elite phase. |
| AI | Own state machine; the proxy is moved by teleport with ground and collision checks. | Predictable telegraphs. |
| Terrain wave | Temporary BlockDisplays copying the surface block, slightly inflated to hide z-fighting; real blocks untouched. Damage uses the same `ShockwaveMath` as the visuals. | Synchronised, non-destructive. |
| Entity safety | Display entities are `setPersistent(false)` and tagged in the PDC; chunk load and enable sweep tagged leftovers. | No orphans. |
| Text | Adventure `TranslationStore` on `GlobalTranslator` for items (Paper renders per client locale); own catalog for messages so the language choice in `/bobby` can override. | Bilingual without a resource pack. |
| Armor | PDC marker on GOLDEN_HORSE_ARMOR; `EntityDamageEvent` cancelled when the horse's body slot holds it. No `setInvulnerable`. | Nothing to undo on removal. |
| Persistence | YAML snapshot written atomically (temp file + move) off the main thread; synchronous on disable. Reward is recorded before it is handed out. | No duplicate rewards. |

## Known trade-offs
- Item names follow the client language, not the the language choice in `/bobby` override.
- Armor cannot stop `/kill`-style administrative removal or plugins that delete entities.

## Raid layer
- `core.config.Difficulty` presets; `core.combat` `Scaling`, `DamageLimiter`, `HealBudget`,
  `DodgeTracker`, `Steering` (all unit tested).
- `DodgeMove` and `SprintMove` are movement-only actions that a real attack or phase change may
  replace. `Paths` validates every leap arc against the leash and terrain.
