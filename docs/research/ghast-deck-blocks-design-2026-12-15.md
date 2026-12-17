**Created** 2026-12-15 08:32:36 UTC

**Last modified** 2026-12-17 00:28:23 UTC

# Working blocks on a Happy Ghast's deck

> **Update:** [free building](ghast-deck-grid-design-2026-12-15.md) replaced the fifteen spots, the gaps for decorations, sneaking to place and take back, and the outline before placing. It also changed `DeckCell` to `DeckRegion`. How blocks run at anchors, what is too heavy, and light still apply.

## Abstract

**Any block that fits in one block space and isn't too heavy can stand on a Happy Ghast, and it works as it does in the world.** Furnaces smelt in flight, crafting tables craft, signs can be written on, jukebox music follows the ghast, and blocks can be mined with the usual cracks. A test places every block item in the game, ticks it, saves it and takes it back: 1,057 of them fit.

Small decorations, such as lanterns, skulls and flower pots, also fit in the eight gaps between those spots. 179 block items are small enough.

No block has code of its own. Each deck spot has a fixed block position far above any world, called its **anchor**. Vanilla treats such positions as empty and refuses to change them. A few mixins make the level answer for anchors instead, so vanilla's and other mods' block code, menus and packets run there unchanged. Sounds, particles and dropped items are moved from the anchor to the ghast.

This replaces the chest-only code of the [first deck design](ghast-deck-design-2026-12-15.md), whose spots, seats and aiming still apply.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Blocks | Any block on the seven spots, working as in the world. General code that allows all and refuses the few, not a list of blocks. | Owner |
| Too heavy | Blocks as hard as obsidian (50) or harder, and unbreakable ones: obsidian, crying obsidian, netherite blocks, respawn anchors, reinforced deepslate, bedrock | Owner, from a recommended option |
| Not full blocks | Allowed if they fit in one block space: slabs, anvils, enchanting tables. Beds, doors and tall plants are refused. | Owner, from a recommended option |
| Only for show | Things that act on the world around them are decoration. They are listed in a tag: TNT, hoppers, spawners, vaults, beehives, conduits, creaking hearts, lodestones and sculk blocks. | Owner (the principle), **my choice** (the list) |
| Light | Blocks that give off light brighten the ghast and its riders, with shaders too. They don't light the world around it. | Owner |
| Refused outright | Dragon eggs, because they teleport when touched and would be lost | **My choice** |
| Small decorations | Eight more spots in the gaps between the seven and beside the pilot, for small blocks, chosen by a general rule | Owner |
| What counts as small | An outline at most 10 pixels wide and centred, which is a piglin's head. The gaps are 8 pixels wide. Banners, standing signs and dragon heads are left out, because they look much larger than their outline. | **My choice** |
| Which spot a decoration takes | The nearest of either kind, so a torch can also stand on a corner | **My choice** |
| Heavy cores | Too heavy, despite their low hardness | **My choice** |
| Goggles | They stay down while something stands at the front. Vanilla pushes an empty ghast's goggles up onto its head, through those blocks. | **My choice** |
| Refusal | A message above the hotbar says the block is too heavy or doesn't fit | **My choice** |
| Outline before placing | While sneaking with a block, an outline shows where it will go, with vanilla's code where possible | Owner |
| What is outlined | The block's own shape as it would stand. For a small decoration, the space it goes in. Nothing when the click would place nothing. | **My choice** |
| Breaking | Attacking a deck block mines it, as in the world, instead of hitting the ghast. Sneaking with an empty hand still takes it back whole. | **My choice** |
| Plain blocks | Clicking one does nothing. It doesn't board the ghast. | **My choice** |
| Without a harness | Blocks can still be used and taken back if the harness comes off. Only placing needs one. | **My choice** |

## Options considered

- **One type per kind of block.** The chest code worked this way. Every furnace, loom and modded machine would need its own code, and menus would have to be rewritten because vanilla's close when the block isn't at their position.
- **A hidden area or dimension with real blocks.** Blocks would work fully, but sounds, drops and distances would be in the wrong place, and the area would need loaded chunks.
- **A copy of the level for block code.** A server level can't be copied cheaply, and code that checks for the real one would break.
- **Pretending that the deck's blocks are in the world where the ghast is.** Their positions would change as it moves, but menus, music and block entities remember theirs. A mistake would also change real blocks.
- **Fixed positions outside the world (chosen).** Remembered positions stay valid, and whatever the mod doesn't handle is harmless, because vanilla ignores these positions.

## How it works

- **`DeckCell`** links a spot and its anchor. Anchors are at height 2040, above the highest possible world (2032), with 16 blocks between them. The ghast's entity id and the spot give the position, so both sides agree without syncing. Around the block, a cell holds only air, with solid ground below so that torches and plants can stand. Cells also convert points and directions to the world.
- **`DeckBlock`** does for a spot what a chunk does for a position: it holds the state and the block entity, runs tickers, scheduled ticks and animations, and changes blocks in the same order as `LevelChunk.setBlockState`. If a block's code fails while ticking, it stops ticking and the error is logged. Otherwise the world would crash each time it loads.
- **`DeckBlocks`** holds one side's blocks for a ghast. The server publishes changes to the `DECK` attachment. Clients follow it, and predict their own clicks for at most 2 seconds.
- **`DeckData`** saves block entities. It reads them at the moment the ghast is saved, because a furnace's progress changes without notice.
- **`DeckRules`** decides what fits, with block tags for data packs and other mods: `happy_ghast_too_heavy`, `happy_ghast_can_carry`, `happy_ghast_cannot_place`, `happy_ghast_inert`, `happy_ghast_decorations` and `happy_ghast_not_decorations`.
- **Small decorations** are ordinary deck blocks on the `DeckSpot`s whose `small()` is true. Each is drawn and aimed at in the middle of its gap. The rule looks at the block's outline, so other mods' lanterns and plants qualify too. It applies to every change, so a gap can't hold more sea pickles than fit.
- **`GhastDeck`** places blocks through vanilla's `BlockItem.place` with a `DeckPlaceContext` that turns the player into the ghast's frame, and takes them back.

The mixins, all acting only above height 2032:

| Mixin | What it does for anchors |
| --- | --- |
| `LevelMixin` | Reads and changes blocks, schedules ticks, and looks for entities around the ghast |
| `ServerLevelMixin`, `PlayerListMixin` | Runs block events, and moves spawned items and the range of sounds and particles |
| `PlayerMixin` | Measures reach to the block on the ghast, which also closes menus out of reach |
| `ServerGamePacketListenerImplMixin`, `ServerPlayerGameModeMixin`, `WorldBorderMixin` | Accepts clicks above the height limit and outside a small world border |
| `SignBlockEntityMixin`, `EnchantingTableBlockEntityMixin` | Works out where the player is around the block |
| `ClientLevelMixin`, `LevelEventHandlerMixin` | Plays sounds and particles at the ghast, and music that follows it |
| `LocalPlayerMixin`, `LevelRendererMixin` | Aims the crosshair at deck blocks and outlines them |

**Speed.** Reading blocks is among the game's busiest code. The hooks run after vanilla has answered and compare one number, so they change nothing for positions in the world.

**Drawing.** Each block is drawn with its chunk model, plus its block entity's own renderer, inside the ghast's render layer.

**Outline before placing.** `GhastDeck.preview` runs the same checks as `place`, then asks the item what it would place (`BlockItem.getPlacementState`), as vanilla does on a click. So it works for other mods' blocks too. The client puts the result where vanilla keeps the outline of the aimed block, through Fabric's `AFTER_BLOCK_OUTLINE_EXTRACTION` event. Vanilla then draws it, with its colour, line width and high-contrast option, and `LevelRendererMixin` moves it onto the ghast as for a placed block.

A torch or lantern stands back from the ghast's edge, so its own outline is hidden or barely visible from the ground. Decorations therefore show the whole space of their spot, which reaches the edge. The half-width box also makes a gap easy to tell from a full spot.

**Light** (replaced by a [light map](deck-block-light-design-2026-12-17.md)). The brightest deck block, less one level, sets the least block light that the ghast and its riders are drawn with. Vanilla and shader packs both light entities from that value.

**Taking back.** A block returns what a Silk Touch pickaxe would get, so shulker boxes stay full and stacked candles keep their count. Blocks that drop nothing even then return as their own item, except a cake someone has eaten from.

**Older worlds.** Chests from the first version load as chest blocks, and their contents move into them.

## Verification

- **JUnit.** `DeckSpotTest` checks the spots, that the gaps overlap nothing, and the conversion to block positions.
- **Server game tests** (`GhastDeckGameTest`, 18 tests) cover:
  - every block item in the game, placed, ticked, saved and taken back, and the preview matching what was placed or refused;
  - refused blocks, taken spots, seats and the harness;
  - full blocks on all seven spots with a decoration in each gap, and potting a flower there;
  - chests, ender chests and crafting tables with their real menus, which close out of reach;
  - a furnace smelting while the ghast moves;
  - filling a cauldron, stripping a log, pressing a button, and TNT that won't light;
  - breaking, death drops, saving, and chests from the earlier version.
- **Client game test** (`GhastDeckClientGameTest`), with real clicks: placing, the chest's lid, a furnace's screen, writing on a sign, music that follows the ghast, mining, a lantern and a skull placed beside the pilot's seat from the ground, the outline before placing from the ground and from on top, and the ghast at night without and with lights.

**Bugs found by the tests.**
- A dead bush was lost when taken back, because Silk Touch gives nothing for it.
- Carved pumpkins crashed while looking for a golem's body around them.
- Between a survival player's reach for entities (3 blocks) and for blocks (4.5), the crosshair picked deck blocks through the ghast's body. It now stops at the body, as vanilla's does.
- Text went on the back of a sign, because the sign compared its anchor with the player's real position.

## Limits

- **Multiplayer is untested.**
- A block sees only air around it. Enchanting tables get no bookshelves, beacons have no pyramid, and chests don't join.
- No redstone between blocks, and no random ticks, so crops don't grow and copper doesn't age.
- A button pressed or a repeater switching when the ghast is unloaded stays that way until it is used again.
- Nothing can be placed against a deck block, so aiming at one doesn't show or fill the gap beside it. Also, players can't stand on one.
- Lights brighten the ground and mobs nearby only with [LambDynamicLights](mod-compatibility-2026-12-15.md#support-added) installed.
- The outline for a block in the second hand also shows when the item in the main hand would be used first, such as a bow.
- Mods that work out a block's place in their own way, without the level's methods, may put effects in the wrong place.
