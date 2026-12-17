**Created** 2026-12-17 00:44:01 UTC

**Last modified** 2026-12-17 01:26:48 UTC

# Blocks on the ghast that work as on the ground

## Abstract

**Redstone dust, TNT and both sculk sensors now work on a ghast, also with Lithium.** The same circuits and sensors, built on a ghast and on the ground and set off together, change in the same ticks.

Redstone dust was dead with Lithium, which the owner plays with, and worked without it. Lithium reads the blocks around dust from the chunk instead of the level, and the mod answered only through the level. TNT and sensors were switched off on purpose, because explosions passed through the ghast's blocks and vanilla never told them about sounds.

The mod still lets vanilla's own code run. Instead of rules for single blocks, it now provides three things that vanilla ties to chunks or to places in the world: chunk lookups, explosions and game events.

**Explosions cross between a ghast and the ground.** TNT on a ghast breaks the ground around it and hurts the ghast, and any blast breaks the ghast's blocks.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Which blocks | TNT, sculk sensor, calibrated sculk sensor, and the redstone fix | Owner |
| Explosions cross | Both ways | Owner, from my proposal |
| TNT hurts the ghast | As in vanilla. Shields block it as any explosion. | Owner, from my proposal |
| Sounds cross | Sensors on a ghast hear the world, and sensors and wardens in the world hear the ghast's blocks | **My choice** |
| The body | Weakens a blast as the dirt that block code sees there | **My choice** |
| Shrieker and catalyst | Still only for show | Not asked for |

This changes the owner's earlier rule that blocks on a ghast never affect the ground. It still holds for redstone, pistons and everything but explosions and sounds.

## How it works

| What vanilla needs | What the mod does |
| --- | --- |
| Blocks asked of a **chunk** | `LevelChunkMixin` answers for regions, for blocks, fluids and block entities. Block entities are answered before vanilla runs, which would otherwise make a second one. |
| **Explosions** | `ServerExplosionMixin` adds the ghast's blocks to the list that vanilla found. Vanilla then breaks and drops them and lights more TNT. |
| **Game events** | `ServerLevelMixin` passes each one to `DeckVibrations`, which tells the listening blocks on ghasts nearby, and posts a deck block's own events where the ghast is. |

- **`DeckExplosion`** follows vanilla's rays again, turned with the ghast, but only those that meet the build. The ghast's blocks, its body and the world's blocks all weaken them. It works on vanilla's result because Lithium replaces the search.
- **Lit TNT** is an ordinary entity, so vanilla does the damage to the world. `TntBlockMixin` is gone.
- **`VibrationListenerMixin`** measures steps on a sensor from the ghast. **`SculkSensorVibrationUserMixin`** drops vanilla's check for the chunks around a sensor. **`VibrationSignalParticleMixin`** makes the vibration fly to the ghast.
- **Cost.** With no loaded ghast that carries blocks, each explosion and event costs one check. Speed wasn't measured.

## Options considered

- **Switching off Lithium's redstone option.** It slows redstone everywhere, and the next such optimisation would break something else.
- **Joining vanilla's search for exploded blocks.** With Lithium it never runs.
- **Real chunks for a ghast's blocks, as I understand Valkyrien Skies to do.** Everything that belongs to a chunk would work by itself, but the mod would have to load, save, send and draw those chunks and keep them with the ghast. That replaces most of the deck code.

## Verification

- **`GhastDeckParityGameTest`**, on the server, builds the same things on a ghast and on the ground and compares every change:
  - 13 circuits, with dust, repeaters, a latch, a torch, comparators, an observer, a sticky piston with slime, doors, rails, a hopper and a button;
  - sensors alone, behind wool and beside amethyst, and calibrated ones, with a sound in the world and one on the build.

  It also checks a step on a sensor, what chunks answer, TNT that lights more TNT and breaks the ground beside the ghast, a blast behind a wall on a turned ghast, and that a blast hurts the ghast. Four repeated runs passed.
- **Trial before the change:** the comparison of 19 circuits gave 19 the same without mods, and 4 with Lithium.
- **All 120 server game tests** passed, also with Lithium, C2ME, Krypton and FerriteCore, and so did all unit tests.
- **`GhastDeckRedstoneClientGameTest`** places and uses dust, a lamp, a lever, a sensor and TNT with real clicks. It passed with Lithium, Sodium and Iris, and I looked at its pictures. `GhastDeckClientGameTest` and `GhastDeckLightClientGameTest` passed with the same mods.
- **Not run:** the other client game tests, at the owner's wish to save time.

## Limits

- **Blocks on a ghast don't shelter the world** from a blast, nor riders behind a wall on the ghast.
- **One TNT on its back hurts a ghast badly, and more can kill it.** It then drops its blocks first.
- **Lit TNT stays behind** when the ghast moves, because a moving ghast carries nobody. In fly mode it falls through the build.
- **Wool in the world** between a sound and a sensor on a ghast doesn't muffle it. Wool on the ghast does.
- **Fire** from an explosion doesn't catch on a ghast.
- **Still missing:** random ticks, so crops and copper don't change, and growing plants with bone meal.
- **Still only for show:** spawners, trial spawners, vaults, beehives, bee nests, conduits, creaking hearts, lodestones, sculk catalysts and sculk shriekers.
- Two players were not tested with this.
- Beds [can be slept in](deck-beds-design-2026-12-17.md) since later the same day.
