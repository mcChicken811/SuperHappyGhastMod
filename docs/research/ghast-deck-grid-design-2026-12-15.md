**Created** 2026-12-15 17:37:58 UTC

**Last modified** 2026-12-15 18:18:35 UTC

# Building freely on a Happy Ghast

## Abstract

**A harnessed Happy Ghast can be built on like a 4x4x4 piece of ground.** With a block in hand, a player aims at its top face or at any block already there, sees vanilla's outline, and clicks. Builds go up, out past the edge and down the sides, up to 50 blocks per ghast. Blocks on the same ghast affect each other: chests join, bookshelves help an enchanting table, hoppers fill chests, and redstone and pistons work. They never touch blocks on the ground.

Each ghast has a **region** of block positions, high above any normal world, where its blocks are neighbours as they are on the ghast. Vanilla's own code places, uses, mines and updates them there. Of vanilla's block items, 1,104 can be placed on a free square, including doors, beds and tall plants.

Collision with players, mobs and terrain is the next phase and isn't part of this. This replaces the fifteen spots of the [first](ghast-deck-design-2026-12-15.md) and [second](ghast-deck-blocks-design-2026-12-15.md) deck designs.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Where | The whole 4x4 top, then anywhere against other blocks, past the edges too | Owner |
| Limit | 50 blocks in total on one ghast | Owner |
| Placing | A block in hand and a click, without sneaking. The crosshair aims at the top face as at ground. | Owner |
| Outline | Vanilla's, on the aimed square of the top and on blocks | Owner |
| Removing | By mining only. Sneaking with an empty hand no longer takes a block back. | Owner |
| Boarding | With an empty hand | Owner |
| Seats | A block on either of a seat's two squares closes it. A rider keeps blocks out. | Owner |
| Blocks and each other | Blocks on one ghast affect each other, and never blocks on the ground | Owner |
| Refused blocks | Still the heavy ones, with a hint when a block is refused or the ghast is full | Owner |
| Hint | A message above the hotbar, where vanilla shows its own building limit | **My choice** |
| Seats, above | A block right above a seat's squares, at the rider's head, closes it too | **My choice**, told to the owner |
| Counting | A door or a bed is two blocks and is refused whole. A piston's head isn't counted. | **My choice**, the first part told to the owner |
| Reach | No block more than 50 cells from the body. Only a build in separate pieces can meet this. | **My choice** |
| Only for show | TNT, spawners, vaults, beehives, conduits, creaking hearts, lodestones, sculk blocks and now beds. Hoppers work. | **My choice**, the list but beds told to the owner |
| Off hand | Boarding looks at the main hand only. A block in either hand finds the top face. | **My choice** |
| Attacking | With a block in hand, attacking the top face hits the ghast | **My choice** |
| Older saves | Each block moves to the nearest free square, with its contents | **My choice**, told to the owner |

## Options considered

- **Keep one far-off cell for each block, and link neighbours by hand.** Every lookup of a neighbour would need translating, and code that walks over several blocks, such as redstone and pistons, would go wrong.
- **A region high above the world (chosen).** Vanilla declines positions above the height limit before it touches a chunk, so anything the mod doesn't handle stays harmless.
- **A region beyond the world border at normal heights.** It would have no limit on height, but anything the mod missed would generate chunks there.

## How it works

- **`DeckGrid`** is the grid in the ghast's frame: +x is its left, +y is up and +z is out of its face. The first layer is y = 0 on the top, with x and z from -2 to 1. The body fills the 64 cells below. The class also has the limit and each seat's four cells.
- **`DeckRegion`** is a ghast's 128x128 piece of the level, worked out from its entity id, with the first layer at height 1985. Regions lie above height 1920. One shift and one turn convert a whole region to the ghast, so the conversion is the same for every block. In the body, block code sees dirt, so that torches and plants stand.
- **`DeckBlocks`** holds one side's blocks. Its `set` repeats what `LevelChunk.setBlockState` and `Level.setBlock` do, in the same order, so neighbours hear about changes. It also runs scheduled ticks, block events and block entities, and counts blocks.
- **Syncing.** The server sends what changed once a tick, through the `DECK` attachment. A client trusts what its player did for a second at most, or until the server's answer matches. Vanilla would undo such changes, because it waits for block updates that never come, so it doesn't track them here.
- **Placing.** `GhastDeck.clip` finds the aimed block or square of the top face. Vanilla's `useItemOn` does the rest. `DeckView` turns the player's look into the ghast's frame during the click, so every block faces the right way whatever the ghast's direction. `BlockItemMixin` asks `GhastDeck.refusal` just before vanilla changes the level. It sees the final block and place, and knows both halves of a door.
- **`DeckRules`** has the tags for data packs: `happy_ghast_too_heavy`, `happy_ghast_can_carry`, `happy_ghast_cannot_place` and `happy_ghast_inert`. They limit what players place, not what blocks do, or a piston couldn't move anything. The two tags for small decorations are gone.
- **Drawing.** Faces against another block or the body are left out, as in chunks. The box that decides whether to draw the ghast includes the whole build.

New mixins for anchors, beside those of the [working blocks](ghast-deck-blocks-design-2026-12-15.md#how-it-works):

| Mixin | What it does on a ghast |
| --- | --- |
| `LevelTicksMixin` | Keeps scheduled ticks with the ghast, and answers repeaters and observers that ask about them |
| `TallBlockMixin`, `ScaffoldingBlockItemMixin`, `PistonBaseBlockMixin` | Lifts vanilla's height limit for doors, tall plants, scaffolding and pistons. Pistons can't move the body. |
| `PistonMovingBlockEntityMixin` | Keeps moved blocks from pushing players and mobs, because vanilla would compare far-apart places |
| `TntBlockMixin` | Keeps TNT from being lit |
| `BlockItemMixin` | Applies the rules for placing |
| `MultiPlayerGameModeMixin`, `ServerPlayerGameModeMixin` | Turns the player's look during a click, and lets blocks go against those that are only for show |
| `MinecraftMixin` | Aims attacks and block picking through the top face |
| `BlockStatePredictionHandlerMixin` | Leaves undoing predictions to the ghast |
| `ParticleMixin`, `ParticleEngineMixin` | Shows chips from mining and breaking, which were missing before |

**Light.** Block code and renderers that ask for the light at an anchor get the light at the ghast.

**Older saves.** Cells are saved as coordinates, such as `"1,0,-2"`. A save with the old spot names loads, and every block moves to the nearest free square when the ghast first ticks. The seven large spots choose first, in their old order, then the gaps. The pilot's two squares come last, so a lantern that stood beside the pilot doesn't close their seat.

### For collision

The next phase needs:

- `DeckBlocks.near(level, box)`: ghasts whose builds could touch a box, however far they stick out. It is empty at once when no ghast in the level carries a block.
- `DeckBlocks.of(ghast).all()`, and `DeckBlock.collision(context)`: each block's shape in the ghast's frame.
- `DeckBlocks.bounds()` in the frame, and `worldBounds()`.
- `GhastFrame.toWorld`, `toLocal` and `turnedBox`: the smallest upright box around a turned one.

## Verification

- **JUnit.** `DeckGridTest` checks the body, the reach, the seats' cells, the names in saves and where old spots move.
- **Server game tests** (`GhastDeckGameTest`, 26 tests) cover:
  - placing on the top, on and against blocks, and beside the body, through the server's own click code;
  - facing on a turned ghast;
  - every block item in the game, placed, ticked, saved and dropped exactly once;
  - whole doors and beds, the limit, refused blocks and their hints, seats and riders;
  - double chests, a torch falling off a wall, a lever with a lamp, a sticky piston, a piston on a full ghast, hoppers, and bookshelves with an enchanting table;
  - saves from both earlier versions, with contents.
- **Client game test** (`GhastDeckClientGameTest`), with real clicks: the outline on the top, stacking, hitting the ghast with a block in hand, both hints, a house with a door, stairs and a double chest, a furnace, a sign, a jukebox, mining, a lever with a lamp and a piston, a 20-block tower seen without the ghast, a ghast turned by 37 degrees, and building from the pilot's and a passenger's seat.
- **Other mods.** That client test also passed with Sodium, Iris, Lithium, MoreCulling, ImmediatelyFast, EntityCulling and Complementary shaders at once.

## Limits

- **Multiplayer is untested.**
- **No collision yet.** Players and mobs walk through blocks, and blocks pass through terrain.
- **The pilot can hardly build.** In hover mode the ghast turns to where its pilot looks, so the top moves out of view within about a second. The [pilot's camera](pilot-camera-design-2026-12-15.md#where-the-camera-stands) lets them aim at it meanwhile. Passengers can look around freely.
- Riders mine five times slower, as vanilla slows anyone who isn't standing on the ground.
- An empty ghast's goggles sit on the front of its head and cover part of the front squares until something stands there.
- Pistons and shulker boxes don't push players or mobs correctly.
- No random ticks: crops don't grow and copper doesn't age. Bone meal doesn't grow plants, fire can't be lit, and liquids can't be poured out.
- Pressure plates and tripwires don't notice anyone.
- In a data pack world built higher than 1,920 blocks, ghasts can't be built on, and builds brought there can't be used.
- A button or a repeater that is waiting when the ghast is unloaded stays as it is until it is used again.
- Blocks that can't stand on dirt, such as cactus or ladders, need a fitting block first.
