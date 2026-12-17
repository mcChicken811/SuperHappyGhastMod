**Created** 2026-12-15 00:22:26 UTC

**Last modified** 2026-12-17 01:58:41 UTC

# Happy Ghast armour and equipment screen

## Abstract

**Happy Ghasts can now wear armour in seven materials, and riders open a horse-style equipment screen with the inventory key.** Each piece gives the material's vanilla horse armour stats, so vanilla's armour formula reduces the ghast's damage as it does for horses and players. Pieces wear down like player armour, are repaired with their material, and always drop when the ghast dies.

**Worn armour is a layer of its own, with air between it and the skin.** It is a shell a sixteenth of a block thick that stands almost a fifth of a block off the skin, under the harness. See [The worn layer](#the-worn-layer).

The feature reuses vanilla wherever it can: `HasCustomInventoryScreen` and the mount screen packet to open the screen, `AbstractMountInventoryMenu` for its slots, the `happy_ghast_body` equipment layer to draw worn armour, and the armour item components for stats, wear and repair. The only new art is original 16 by 16 item icons. The worn textures are original too.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Materials | Leather, copper, chainmail, iron, gold, diamond and netherite | Owner |
| Protection | Each material's vanilla horse armour (body) values: 3, 4, 4, 5, 7, 11 and 19 armour, plus its toughness (diamond 2, netherite 3) and knockback resistance (netherite 0.1) | Owner |
| Wear | Like player armour: 1 durability per 4 damage, at least 1, as `doHurtEquipment` does. Durability equals a chestplate's: 80, 176, 240, 240, 112, 528 and 592. Repairable with the material. Netherite does not burn. | Owner (wear); **my choice** (chestplate durability) |
| Recipe | 8 of the material around any harness. Netherite upgrades diamond at a smithing table. Chainmail uses iron chains, because vanilla chainmail repairs with iron ingots and has no recipe, and the same ingots would collide with the iron recipe. | Owner (recipe); **my choice** (iron chains) |
| Slot | The chest equipment slot, because the body slot holds the harness. The slot accepts only items in the `superhappyghast:happy_ghast_armor` tag, because vanilla chestplates fit any entity's chest slot. | **My choice** |
| Screen | The inventory key opens the ghast's screen for any rider, like a horse's. It shows the harness slot with the saddle icon, the armour slot with the chestplate icon, and a portrait scaled down to fit the 4-block ghast. | Owner (screen); **my choice** (any rider, icons) |
| Leather | Dyeable like leather horse armour, through vanilla's `dyeable` tag, item tint and equipment layer. Undyed it is vanilla leather brown. | **My choice** |
| Depth | Worn armour is a separate layer that floats between the bare skin and the harness, like armour that is worn | Owner |
| How it fits | The body shrinks further under armour. The harness, and everything outside it, stays where it is. | **My choice** |
| Thickness and openings | The shell has a rim and a dark inside. The skirt is cut into separate flaps, and the corners below the harness are open. | **My choice** |
| Enchanting | In survival at the enchanting table and the anvil, with the eight enchantments that do something for a ghast ([below](#enchanting)) | Owner |
| Unbreaking | As weak as on the player's armour, not as strong as on tools | Owner |
| Enchantability | The same as the player's armour of that material | **My choice** |
| Not included | Dispensers and putting armour on by right-clicking the ghast. | Not requested |

## How it works

- **`GhastArmor`** registers one item per `GhastArmorMaterial`. Each item has:
  - the material's horse armour stats, bound to the chest slot;
  - the material's durability and repair item;
  - an `Equippable` component limited to Happy Ghasts, pointing at the item's equipment asset.

  The items appear in the Combat tab after vanilla's horse armour.
- **`HappyGhastMixin`** implements `HasCustomInventoryScreen`, so vanilla's client sends `OPEN_INVENTORY` while the player rides the ghast. It also:
  - overrides `hurtArmor` to wear the chest slot, as horses and wolves wear their body slot;
  - marks player-given armour as a guaranteed drop.
- **`ServerPlayerMixin`** opens the screen as `ServerPlayer.openHorseInventory` does: it sends `ClientboundMountScreenOpenPacket` and sets up `HappyGhastInventoryMenu`, a subclass of `AbstractMountInventoryMenu`. **`ClientPacketListenerMixin`** builds the same menu and `HappyGhastInventoryScreen` when that packet names a Happy Ghast.
- **Drawing.** `GhastArmorClient` adds vanilla's `SimpleEquipmentLayer` for the `happy_ghast_body` layer type, on `GhastArmorModel`. See [The worn layer](#the-worn-layer).
- **Textures.** Original art, drawn by [scripts/GhastArmorArt.java](../../scripts/GhastArmorArt.java) and checked in as PNG files. See [The art](#the-art).
- **Icons.** Original pixel art from the same script. Leather has a grey layer that the dye colours, and a brown strap that keeps its colour.

### Enchanting

Vanilla's horse armour can only be enchanted in creative mode, where an anvil puts any book on any item. The armour could already be enchanted that way. Since 2026-12-17 it can be in survival too, with what does something for a ghast:

| Enchantment | Table | Anvil | What it does for a ghast |
| --- | --- | --- | --- |
| Protection, Fire, Blast and Projectile Protection | Yes | Yes | The same as on a horse |
| Thorns | Yes | Yes | Hurts attackers, and wears the armour more |
| Unbreaking | Yes | Yes | The same as on the player's armour. Level III keeps 3 in 10 wear away. |
| Curse of Binding | No | Yes | Nobody in survival can take the armour off |
| Curse of Vanishing | No | Yes | The armour is gone when the ghast dies |

- **Left out:** Feather Falling, because ghasts take no fall damage, Mending, because mobs collect no experience, and everything that works only in other slots or in the hand.
- **`GhastArmorItem`** answers Fabric's `canBeEnchantedWith`, which the table, the anvil and the enchant command ask. Vanilla's tags for enchantable items wouldn't do alone: the one for Unbreaking is also the one for Mending.
- **Vanilla's `enchantable/armor` tag** holds the pieces too. Unbreaking uses its weaker rate for items in it. Enchantments from other mods that are made for that tag also fit the armour, whether or not they do anything for a ghast.
- **Data packs** can change the list in the enchantment tag `superhappyghast:happy_ghast_armor`.
- **The effects** are vanilla's own. They look at worn items by slot, and count the chest slot as armour.
- **In creative mode** an anvil still takes any book, as for every item.

### The worn layer

The first version drew the armour on a copy of the body, 0.1 model pixels larger. It stood 0.02 blocks off the skin and looked painted on.

Distances are in blocks from the body's middle to each side. The top and bottom are the same.

| Ghast wears | Skin | Armour | Harness |
| --- | --- | --- | --- |
| Nothing | 2.00 | | |
| Harness, as in vanilla | 1.875 | | 2.00 |
| Armour and harness, **before** | 1.875 | 1.898, one sheet | 2.00 |
| Armour and harness, **now** | 1.711 | 1.893 to 1.946 | 2.00 |
| Armour only, **before** | 2.00 | 2.025, one sheet | |
| Armour only, **now** | 1.825 | 2.019 to 2.076 | |

- **Room.** Vanilla shrinks a harnessed body to 93.75% to fit its harness. `HappyGhastModelMixin` shrinks the body of a ghast in armour to 91.25% of that. So the armour finds its room inside, and the harness stays exactly vanilla's. Blocks at height 4.0, the outline of the aimed square, riders, rockets and blocks beside the body keep their places.
- **Shell.** `GhastArmorModel` registers a model layer for vanilla's `HappyGhastModel`, with three boxes instead of one, 1/32 of a block apart before the shrink. The outer one uses the top half of the texture, and the two inside use the bottom half. From an angle, their edges read as a solid rim. It has no tentacles.
- **Shields** keep the place they had. `GhastShieldsClient` undoes the armour's shrink, because mounted shields were already outside the armour, also without a harness.
- **Ropes.** Vanilla draws the ropes of a ghast that holds a lead just outside the skin, which would now be inside the armour. `RopesLayerMixin` enlarges them to lie between the armour and the harness. Their corner knots move by 0.05 blocks, and the leads still end at them.
- **Babies** wear no armour and aren't shrunk. Other items that commands put in the slot aren't drawn, and don't shrink the body either.

**What is vanilla's and what isn't**

Vanilla draws horse armour and the ghast's ropes as a slightly larger copy of the body: another layer definition for the same model class, drawn by `SimpleEquipmentLayer`. The armour does the same, with its layer registered through Fabric's `ModelLayerRegistry`, so resource reloads and mods that look at model layers see it like any other. Vanilla has nothing for these parts:

| Own code | Why |
| --- | --- |
| `HappyGhastModelMixin` (one injection) | Vanilla's shrink looks only at the harness, and leaves too little room for a visible gap. The injection multiplies vanilla's scale instead of replacing it. |
| `RopesLayerMixin` (one wrapped method) | Vanilla's ropes have a fixed size and no hook to change it. It only changes the pose around vanilla's own drawing. |
| Three sheets with an inside | Vanilla's armour is one sheet. At a ghast's size, players look right into the gap and at the edges. The boxes and the texture are ordinary ones. |

**Options considered**

- **A larger harness**, with the skin at vanilla's size. The sides would reach past 2.0 blocks, into chests, fences and glass beside the body. The top can't grow at all, because blocks stand on it, so the layers would be squeezed there anyway.
- **More room inside** (chosen). The skin is 9% smaller than in a harness alone. The whole ghast keeps its size, because the harness does.
- **One sheet**, as vanilla draws its own armour. This far off the skin, its edges would look like paper from below and at the openings. Not tried.
- **Edges made from the texture's outline**, as vanilla makes its item models. They would be truly solid, but need geometry for every texture and resource pack. Three sheets look nearly the same from where players see them.

### The art

The first textures were painted at run time in five flat tones, at half the resolution of vanilla's ghast and harness. Most of the plating was hidden under the harness. The owner asked for more detail in the style of Minecraft's textures since 1.14. Vanilla's helmets, horse armour, nautilus armour and harness served as references, and nothing was copied from them.

| Aspect | Before | Now |
| --- | --- | --- |
| Worn texture | 64 × 64 | 128 × 128, like vanilla's ghast and harness |
| Tones | Five, darkened evenly | Seven per material, lit from the top left, with the hue shifting toward the shadows |
| Shape | A flat cap with a straight edge | Bevelled plates, a ridge from back to brow, a point between the eyes, cheek guards, and a scalloped skirt that shows below the harness |
| Materials | Only the colours differed, with a checker for chainmail | Rings with gaps for chainmail, verdigris on copper, a red gem on gold, facets on diamond, and straps and stitches on leather |
| Inside (added later) | None | The bottom half of the texture, laid out like the top: dark, with a lighter edge. Chainmail's rings have none, so they stay thin and the skin shows through. |
| Openings (added later) | A closed skirt | Gaps two pixels wide between the skirt's flaps and at the corners, below the harness |
| Icons | A square frame seen from the front | A rounded helmet seen from its corner, like nautilus armour. Netherite has a heavier rim. |

The eyes and mouth stay clear, in the idle and shooting faces. These choices were all mine.

**Trade-off.** The worn colours no longer follow a resource pack's armour. Packs can replace the PNG files instead. A pack's texture without the bottom half should still work, with the armour as one thin sheet. That is untested.

## Verification

- **Server game tests (22 required).** The new ones check:
  - every material's armour, toughness and knockback resistance on a wearing ghast;
  - a 12-damage mob attack: 12 bare, and exactly vanilla's `CombatRules` result with diamond armour, costing 3 durability;
  - a guaranteed drop on death;
  - menu slots that refuse chestplates and horse armour;
  - shift-click moving armour and a harness onto the ghast;
  - recipes for iron, chainmail (iron chains), leather and diamond.

  The first run caught the chestplate bug and two test timing mistakes: stats apply on the next tick, and one test ghast overlapped the arena wall.
- **Client game test.**
  - The inventory key opened the ghast's screen while riding.
  - Real shift-clicks moved diamond armour on, swapped it off, and put dyed leather on.
  - A command put netherite on.
  - Screenshots show the screen with harness, armour and the whole ghast in the portrait; teal diamond plates under the harness goggles; red dyed leather; and dark netherite.

- **Line-up.** The client test also photographs all seven materials from the front, the back and without a harness.

- **The worn layer** (`GhastArmorLayersClientGameTest`).
  - It measures the models: the skin, armour, ropes and harness lie in this order with room between them, the harness doesn't move, a harness without armour is vanilla's size, and babies aren't shrunk.
  - It photographs every material from the front, a corner, the back and close to an edge, and without a harness. Iron is also shown enchanted, glowing, invisible, hurt, on bone and dragon ghasts, with the goggles up and down, from above, below and far away, and with blocks, shields, rockets and ropes.
  - Both armour tests also passed with Sodium, Iris, ImmediatelyFast, EntityCulling and Complementary shaders. With shaders, the armour casts a shadow on the skin behind it.
  - The screenshots were compared by eye with those of the old drawing. No flicker, gaps or parts poking through were seen, in still pictures.

**Enchanting.** `GhastArmorEnchantingGameTest` tries every enchantment at an anvil on every material as a survival player, collects all offers of the table, enchants at a table with shelves, compares the damage with a horse's, and the wear with Unbreaking III with a diamond chestplate's. `GhastArmorEnchantingClientGameTest` clicks an offer in the real screen. A temporary test of all 43 enchantments on diamond armour gave the effects in the [table above](#enchanting), with the stronger Unbreaking it had then, and the glint shows on worn armour.

## Limits

- Shots still start where the mouth of a ghast without armour is, 0.16 blocks in front of the drawn one. Moving it would change the server's rules for something hardly visible.
- Without a harness, armour reaches 0.08 blocks past the top of the hit box, so a player's feet or a block left on top sink in that far. Building and riding need a harness, where this doesn't happen.
- Like vanilla's harness, armour doesn't flash red when the ghast is hurt. Only the skin does.
- With Complementary shaders and the sun straight above, the armour's shadow on the skin has soft vertical stripes, probably because the shader's shadow map is coarse. Other shader packs weren't tried with this layer.
- Resource packs that replace the textures, and packs or mods that replace the ghast's model, weren't tried.
- Multiplayer is not tested.
- Clients and servers both need the mod for the items, the screen and the rendering.
- Armour placed in the chest slot by commands bypasses the tag check. A vanilla chestplate put there by `/item` would give its humanoid stats.
