**Created** 2026-12-16 19:36:25 UTC

**Last modified** 2026-12-16 20:32:48 UTC

# What blocks weigh in other mods

## Abstract

**Valkyrien Skies 2 is the best map of block masses to follow, and the one other mods already support.** It gives nearly every block a mass in kilograms, close to the real material's, in data packs that any mod or player can add to. Its data covers 961 of the 1,314 blocks in Minecraft 26.4.

Sable, the physics engine of Create Aeronautics, is the other large one. It sorts blocks into a few classes, and its licence doesn't allow every reuse.

This mod reads Valkyrien Skies' file format and ships a map with its values, filled in for newer blocks.

## Compared

Both were read from their public repositories on 2026-12-16.

| | [Valkyrien Skies 2](https://github.com/ValkyrienSkies/Valkyrien-Skies-2) | [Sable](https://github.com/ryanhcode/sable) |
| --- | --- | --- |
| Unit | Kilograms | "kpg", its own unit |
| Detail | A mass for each block or tag | Classes by tag: 0.25, 0.5, 1, 2 and 4 |
| Files | `data/<namespace>/vs_mass/*.json` | `data/<namespace>/sable/physics_block_properties/*.json` |
| Unknown blocks | 1,000 kg | 1 kpg |
| Licence | LGPL-3.0 | PolyForm Shield 1.0.0, a source-available licence that forbids competing uses |
| Other mods | Its own data has files for over 20 mods, and [data packs](https://modrinth.com/project/kd2d9Qsd) add more | [A data pack](https://modrinth.com/datapack/massweightcompat) covers some |

Neither repository has a version for 26.4: Valkyrien Skies' main branch is for 1.20.1.

They mostly agree on the order: wool and wooden parts are light, planks and logs lighter than stone, and metal blocks the heaviest. They differ in the spread. Valkyrien Skies' gold weighs 39 times its planks, Sable's only 8 times.

## Valkyrien Skies' rules

From its `MassDatapackResolver`. The wiki describes [the format](https://valkyrienskies.org/wiki/Datapack_System).

- A file has one entry or a list. An entry has a `block` or a `tag`, a `mass`, and optionally `friction`, `elasticity` and `priority`.
- The highest priority counts. Without one it is 50 in the `valkyrienskies` namespace, 1,000 in `custom` and 100 elsewhere.
- Entries for tags are added after those for blocks, so at the same priority the block's own entry counts.
- The state of a block makes no difference, so a double slab weighs as much as one.

| Block | Mass in kg |
| --- | --- |
| Wool, planks | 500 |
| Logs | 800 |
| Dirt | 1,250 |
| Glass, bricks | 2,000 |
| Stone | 2,500 |
| Iron block | 7,850 |
| Gold block | 19,300 |
| Stairs, slab, wall | ¾, ½ and ½ of the full block |

## The map in this mod

[vanilla.json](../../src/main/resources/data/superhappyghast/vs_mass/vanilla.json) has Valkyrien Skies' values for the 961 blocks it covers.

Another 345 are newer, or missing there, and the values are ours:

- **Stairs, slabs and walls** follow its shares of the full block: tuff, calcite, resin, concrete, wool, sulfur and others.
- **Copper parts** follow its iron ones, and chiseled copper, grates and bulbs its cut copper.
- **Leaves** weigh 250. It has no entry, so they would weigh 1,000, twice as much as planks. Sable puts them in its lightest class.
- **New materials** are estimates: resin 1,050, sulfur 2,000 and cinnabar 3,000.

Every entry has priority 10, so any other data pack in this format wins over ours, Valkyrien Skies' own included.

## Licence

The mod is under the MIT License, and `vanilla.json` under LGPL-3.0. The owner chose this on 2026-12-16. The file is based on an LGPL-3.0 project, and only its authors could put their work under MIT. MIT code may read an LGPL file.

LGPL-3.0 asks for a credit, a note of what was changed, and copies of the LGPL and the GPL that it builds on. `SOURCE.txt` beside the file has the first two, and `LICENSES/` the copies. The build puts all of them in the JAR.

Valkyrien Skies' `LICENSE` is the LGPL-3.0, but its Fabric metadata says Apache-2.0. We follow the `LICENSE`, which asks for more.

Nothing was taken from Sable.
