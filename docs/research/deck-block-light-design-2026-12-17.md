**Created** 2026-12-17 00:09:30 UTC

**Last modified** 2026-12-17 00:35:15 UTC

# Block light on the ghast's deck

## Abstract

**Light from blocks on a ghast now spreads from block to block, as in the world.** It fades with distance, walls stop it, and corners get soft shadows. In the test it is the same as the world's in every cell, and looks the same beside a copy built in the world, without shaders and with Complementary, BSL and MakeUp.

Before, a lantern lit the whole ghast. The mod gave the ghast, its riders and every deck block one light value, the brightest block's less one, because Minecraft lights entities with one value.

Each ghast now has a light map of its own, spread by vanilla's rule, and its blocks are drawn the way vanilla draws moving blocks. Iris draws solid and cutout ones with the shader pack's terrain program, so the mod needs no code for shaders.

**The ghast's body is still lit evenly,** because it is one model with one value. That value is now the average over its skin, so one lantern is a soft glow. The owner tried this and kept it.

## How light works

### Minecraft

- **The light map.** Every block position has a block light and a sky light from 0 to 15. Block light starts at a block's own level and loses at least 1 for each step. Solid blocks stop it.
- **Blocks in the world.** `BlockModelLighter` reads the positions around each face and blends them for each corner. It also darkens corners where blocks meet (ambient occlusion).
- **Entities.** `EntityRenderer.getPackedLightCoords` reads one position, and the whole model gets that value.
- **Moving blocks.** Falling sand and blocks pushed by pistons go through `submitMovingBlock`. It isn't part of the world's chunks, but it uses the same `BlockModelLighter`, with a light value for each corner. It asks a `BlockAndTintGetter` for the neighbours and their light, and that can be our own.

In the end each corner's value picks a colour from a small texture. So the only question is who works out the values, and for how many points.

### Shader packs

- All three packs take an object's block light from the same light value that vanilla uses, and apply their own curve and colour. They don't look for lanterns. If the mod gives better values, the packs show them.
- Iris picks the pack's program by how something is drawn:

| Drawn as | Iris program |
| --- | --- |
| Deck blocks before (`itemCutout`) | Entities |
| Moving block, solid or cutout | Terrain |
| Moving block, translucent | Block entities |

- Complementary's entity program also caps block light at 0.9. Its terrain program doesn't.
- **Coloured light** in Complementary is off by default. It finds light sources among the world's chunks, so a lantern on a ghast doesn't colour its surroundings. The brightness still comes from that light value.

### This mod before

`GhastDeckClient.blockLight` raised the ghast and its riders to `DeckBlocks.light() - 1`. `DeckLayer` drew every block with that value, or its own if it was brighter. `LevelMixin.getBrightness` gave the same value for every position in the region. So distance and walls didn't count.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Blocks | They follow a light map, as blocks in the world do | Owner |
| The body | Dimmer: the average over its skin. Tried first, and then kept. | Owner |
| Skin under solid blocks | Doesn't count toward the average | **My choice** |
| Riders | The light at their head | **My choice** |
| Grass and leaves | The colour of the biome where the ghast is, as for vanilla's moving blocks. Before, always the same green. | **My choice** |

## How it works

1. **`DeckLight`** spreads light from the blocks through the cells by vanilla's rule. `LightEngine.getLightDampeningInto` says how much a block lets through, slabs and stairs included. `DeckBlocks` works it out again when it is needed after a block changed.
2. **`DeckBlocks.light`** combines it with the world's light at that spot. The inside of solid blocks gets none, as in the world, because smooth lighting relies on that. `LevelMixin.getBrightness` answers with it, so signs, chests and other block entities are right too.
3. **`DeckView`** is what the block renderer sees: the blocks, their light and their shading. It remembers the light for the frame, because smooth lighting asks for the same cells hundreds of times.
4. **`GhastDeckClient`** has Fabric's `Renderer.altModelBlockRenderer` work out the blocks' faces, and draws them with vanilla's render types for moving blocks. Sodium supplies its own version of that renderer. It leaves out hidden faces itself, so the mod's own code for that is gone.
5. **`DeckShading`** turns vanilla's fixed shading, such as dark undersides, with the ghast. It asks `CardinalLighting.byFace`, where Iris answers for packs that shade faces themselves.
6. **In menus** the portrait stays fully lit, as vanilla does for every entity.

### How bright it is

From a simulation of vanilla's rule around the 4x4x4 body, with no other light. The numbers are averages for each side.

| Light | Top | Left, front | Right, back | Underside | Body | Body before |
| --- | --- | --- | --- | --- | --- | --- |
| Lantern (15), in the middle | 13.0 | 9.5 | 8.5 | 5.5 | 9.1 | 14 |
| Lantern, front left corner | 12.0 | 10.0 | 7.0 | 5.0 | 8.5 | 14 |
| Soul lantern (10), in the middle | 8.0 | 4.5 | 3.5 | 0.6 | 4.1 | 9 |
| Lantern in a closed hut | 3.5 | 0 | 0 | 0 | 0.6 | 14 |

The body's value is rounded. Blocks get 14 beside the lantern, 13 one further, and so on.

## Options considered

| Option | Result | Verdict |
| --- | --- | --- |
| A light map, one value per block | Falloff from block to block, with visible steps. Blocks stay in the entity program. | Less change, but worse looking |
| **A light map with moving block drawing** | Like blocks in the world, with shaders too | **Built** |
| The same through `submitMovingBlock` itself | Less code, and vanilla sorts see-through blocks | It never hides faces, so glass beside glass would show its inner faces |
| Light for each corner of the body too | A gradient over the body, from only 8 corners | Needs a mixin into the model renderer, for little gain. Maybe later. |
| Real light in the world, with invisible light blocks | Lights the ground too | Changes the world, lags behind and updates chunks all the time |
| Vanilla's `LevelLightEngine` for the region | The same light map | Needs made-up chunks. The spread itself is short. |

## Verification

- **JUnit:** `DeckLightTest` covers fading, going round the body, walls, glass, slabs, several lights and the body's average. `DeckShadingTest` covers level, turned and upside-down blocks. All unit tests passed.
- **Client game test** (`GhastDeckLightClientGameTest`, section `decklight`): puts three builds on a ghast and, around a body of dirt, in the world. The block light is equal in all 2,662 cells around each. It photographs both by night, and one by day, and also a glowing ghast, the menu at night and fly mode.
- **With shaders:** the same test passed with Sodium, Iris and each of Complementary, BSL and MakeUp. I compared the pictures side by side.
- **Other tests:** the deck's 48 server tests passed, also with Lithium. The deck and seat client tests passed. The deck's also passed with Sodium, Iris, ImmediatelyFast, EntityCulling, MoreCulling and Complementary, and its pictures show cracks, signs and machines as before.
- **With LambDynamicLights** the new test fails, because of the [known issue](mod-compatibility-2026-12-15.md#known-issue-with-lambdynamiclights).
- **Not run:** the other client and server game tests, at the owner's request, to save time.

## Limits

- **The body has one value.** Its top isn't brighter than its underside.
- **The ground stays dark** without LambDynamicLights, as before.
- **With LambDynamicLights** the ghast stays fully lit, and its blocks hardly get darker away from a light. This is a [known issue](mod-compatibility-2026-12-15.md#known-issue-with-lambdynamiclights).
- **Sky light** ignores the build, so a closed hut stays bright inside by day.
- **Shader materials.** Blocks on a ghast reach packs without their block ID, as before, so leaves don't wave. With Complementary, glowstone looks slightly flatter than in the world.
- **Rolled ghasts:** the shading is tested in numbers only. The pilot's camera rolls along, so the pictures don't show it.
- **Speed** wasn't measured. Faces are worked out again every frame, for at most 50 blocks on each ghast.
- **See-through blocks** are sorted among themselves, but not with other see-through entities.

To undo only the dimmer body, have `GhastDeckClient.blockLight` return `DeckBlocks.light() - 1` again for the ghast and its riders.
