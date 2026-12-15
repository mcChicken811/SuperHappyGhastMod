**Created** 2026-12-15 00:22:26 UTC

**Last modified** 2026-12-15 09:30:46 UTC

# Happy Ghast armour and equipment screen

## Abstract

**Happy Ghasts can now wear armour in seven materials, and riders open a horse-style equipment screen with the inventory key.** Each piece gives the material's vanilla horse armour stats, so vanilla's armour formula reduces the ghast's damage as it does for horses and players. Pieces wear down like player armour, are repaired with their material, and always drop when the ghast dies.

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
| Not included | Enchanting, dispensers and putting armour on by right-clicking the ghast. | Not requested |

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
- **Drawing.** `GhastArmorClient` adds vanilla's `SimpleEquipmentLayer` for the `happy_ghast_body` layer type, on a copy of the ghast's body model inflated by 0.1 model pixels. A harnessed body shrinks to 93.75%, so the armour sits between the body and the unshrunk harness, and the harness stays visible on top.
- **Textures.** Original art, drawn by [scripts/GhastArmorArt.java](../../scripts/GhastArmorArt.java) and checked in as PNG files. See [The art](#the-art).
- **Icons.** Original pixel art from the same script. Leather has a grey layer that the dye colours, and a brown strap that keeps its colour.

### The art

The first textures were painted at run time in five flat tones, at half the resolution of vanilla's ghast and harness. Most of the plating was hidden under the harness. The owner asked for more detail in the style of Minecraft's textures since 1.14. Vanilla's helmets, horse armour, nautilus armour and harness served as references, and nothing was copied from them.

| Aspect | Before | Now |
| --- | --- | --- |
| Worn texture | 64 × 64 | 128 × 128, like vanilla's ghast and harness |
| Tones | Five, darkened evenly | Seven per material, lit from the top left, with the hue shifting toward the shadows |
| Shape | A flat cap with a straight edge | Bevelled plates, a ridge from back to brow, a point between the eyes, cheek guards, and a scalloped skirt that shows below the harness |
| Materials | Only the colours differed, with a checker for chainmail | Rings with gaps for chainmail, verdigris on copper, a red gem on gold, facets on diamond, and straps and stitches on leather |
| Icons | A square frame seen from the front | A rounded helmet seen from its corner, like nautilus armour. Netherite has a heavier rim. |

The eyes and mouth stay clear, in the idle and shooting faces. These choices were all mine.

**Trade-off.** The worn colours no longer follow a resource pack's armour. Packs can replace the PNG files instead.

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

## Limits

- Multiplayer is not tested.
- Clients and servers both need the mod for the items, the screen and the rendering.
- Armour placed in the chest slot by commands bypasses the tag check. A vanilla chestplate put there by `/item` would give its humanoid stats.
