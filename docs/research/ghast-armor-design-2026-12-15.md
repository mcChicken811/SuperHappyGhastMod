**Created** 2026-12-15 00:22:26 UTC

**Last modified** 2026-12-15 00:22:26 UTC

# Happy Ghast armour and equipment screen

## Abstract

**Happy Ghasts can now wear armour in seven materials, and riders open a horse-style equipment screen with the inventory key.** Each piece gives the material's vanilla horse armour stats, so vanilla's armour formula reduces the ghast's damage as it does for horses and players. Pieces wear down like player armour, are repaired with their material, and always drop when the ghast dies.

The feature reuses vanilla wherever it can: `HasCustomInventoryScreen` and the mount screen packet to open the screen, `AbstractMountInventoryMenu` for its slots, the `happy_ghast_body` equipment layer to draw worn armour, and the armour item components for stats, wear and repair. The only new art is original 16 by 16 item icons. Worn textures are painted at run time from each material's vanilla armour colours.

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
- **Textures.** `GhastArmorPainter` paints a plated cap with rivets in five tones: a top plate, upper side and back plates, and a brow and cheek guards that leave the face open. The tones come from the material's vanilla humanoid armour texture: its median, light and brightest colours, plus darker shades of the median. Chainmail gets a mesh. The tentacles' corner of the sheet and the underside stay clear.
- **Icons.** Original pixel art from a small generator: a boxy shell with an open visor and rivets, in a hand-picked five-tone palette per material. The leather icon is grey so the dye tint colours it.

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

## Limits

- Multiplayer is not tested.
- Clients and servers both need the mod for the items, the screen and the rendering.
- Armour placed in the chest slot by commands bypasses the tag check. A vanilla chestplate put there by `/item` would give its humanoid stats.
