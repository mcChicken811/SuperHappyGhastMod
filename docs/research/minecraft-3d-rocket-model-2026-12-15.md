**Created** 2026-12-15 07:04:48 UTC

**Last modified** 2026-12-15 07:04:48 UTC

# Modelling Minecraft's firework rocket in 3D

## Abstract

**3D rocket packs agree on one shape: vanilla's 16 by 16 sprite, turned into boxes pixel for pixel.** It has a square tube with red and white stripes winding around it, a red cap in steps, and a dark fuse. Blockbench's Minecraft style guide leads to the same model: few boxes, one texture pixel per model pixel, and a single box for a round tube.

The ghast's mounted rocket now follows this. It uses five boxes and an original 32 by 32 texture. No pack's model or texture was copied. The earlier model, a wide tube with gold rings, iron nose and fins, resembled no version of the game's rocket.

## Vanilla's sprite

Measured from `assets/minecraft/textures/item/firework_rocket.png` in the 26.4 client:

| Part | Size in pixels | Colours |
| --- | --- | --- |
| Cap | Steps from 1 to 3 to 5 wide, 4 tall | Reds, lighter on the left and darker on the right |
| Tube | 3 wide, 8 tall | Red and white diagonal stripes, with a pale blue-grey and dark red shadow in the right column |
| Fuse | 1 wide, curling to the right below the tube | Very dark brown |

## Packs compared

These were found with web searches. Their pages don't describe the models, so the notes come from their public preview pictures. Downloads are Modrinth's on 2026-12-15.

| Pack | Downloads | Licence | What the model shows |
| --- | --- | --- | --- |
| [Fireworks 3D](https://modrinth.com/resourcepack/fireworks-3d) | 24,400 | All rights reserved | The sprite's proportions: a square striped tube, a cap in three steps wider than the tube, and a short straight fuse |
| [3D Firework Rocket](https://modrinth.com/resourcepack/3d-firework-rocket) | 8,000 | All rights reserved | The same stepped cap, with the widest step built as a cross |
| [Evol's 3D Rocket Variants](https://modrinth.com/resourcepack/evols-3d-rocket-variants) | 408 | CC0 | Twice the resolution: a tall cap in many thin steps, winding stripes and a long wooden stick, in a different colour per flight duration |

[Firework 3D](https://modrinth.com/project/l1Jm0Sl8) (7,500 downloads) was also found, but its pictures were not examined. A Planet Minecraft page refused automated reading.

## Guidelines used

From [Blockbench's Minecraft style guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide):

- "Keep the element count as low as possible while still accurately depicting the object."
- A cylinder "would be translated into a single element", so the tube is one square box.
- "A pixel on the texture corresponds to a pixel on the model." Mixed pixel sizes are avoided.
- Light comes from the top left, and tops are brighter than undersides.
- Noise "adds no information", so the old texture's random speckle is gone.

## The model

| Box | Size (width, height, length) |
| --- | --- |
| Tube | 3 × 3 × 8 |
| Cap, widest step | 5 × 5 × 2 |
| Cap, middle step | 3 × 3 × 1 |
| Cap, tip | 1 × 1 × 1 |
| Fuse | 1 × 1 × 3 |

- **Stripes.** Two pixels of white and two of red wind around the tube. It is twelve pixels around, so the spiral meets itself at every corner.
- **Shading.** Each side has vanilla's shaded last column, so the rocket looks like the sprite from any side.
- **Fuse.** Straight rather than curled, as in the most downloaded pack. Sparks come from its end.

The same shape could be reused if the mod ever needs a 3D rocket elsewhere. Resource packs can replace its texture at `assets/superhappyghast/textures/entity/ghast_rocket.png`.
