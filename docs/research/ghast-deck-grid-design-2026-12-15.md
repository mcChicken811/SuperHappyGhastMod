**Created** 2026-12-15 17:37:58 UTC

**Last modified** 2026-12-17 02:23:19 UTC

# Building freely on a Happy Ghast

## Abstract

**A harnessed Happy Ghast can be built on like a 4x4x4 piece of ground.** With a block in hand, a player aims at its top face, at the harnessed upper two rows of its left, right and back sides, or at any block already there, sees vanilla's outline, and clicks. Builds go up, out past the edge and down the sides, up to 50 blocks per ghast. Blocks on the same ghast affect each other: chests join, bookshelves help an enchanting table, hoppers fill chests, and redstone and pistons work. They never touch blocks on the ground.

Each ghast has a **region** of block positions, high above any normal world, where its blocks are neighbours as they are on the ghast. Vanilla's own code places, uses, mines and updates them there. Of vanilla's block items, 1,104 can be placed on a free square, including doors, beds and tall plants.

Blocks are solid, with the shapes they have in the world. Players and mobs walk, climb and land on them, projectiles hit them, and a ghast stops when its build meets terrain.

This replaces the fifteen spots of the [first](ghast-deck-design-2026-12-15.md) and [second](ghast-deck-blocks-design-2026-12-15.md) deck designs.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Where | The whole 4x4 top, then anywhere against other blocks, past the edges too | Owner |
| Harnessed sides | Since 2026-12-17, also the left, right and back sides, two blocks down from the top, where the harness covers them | Owner |
| Not the front | The front takes nothing, with the mouth and the shots coming out of it. The owner named only the left, right and back. | Owner |
| Sides, details | The whole aimed cell of the body is outlined, as on the top. Corner cells take blocks on both faces. Blocks there don't close seats, which are on the top. A hovering pilot who can reach the back of their own ghast can build there. | **My choice** |
| Limit | 50 blocks in total on one ghast | Owner |
| Placing | A block in hand and a click, without sneaking. The crosshair aims at the top face as at ground. | Owner |
| Outline | Vanilla's, on the aimed square of the top and on blocks | Owner |
| Removing | By mining only. Sneaking with an empty hand no longer takes a block back. | Owner |
| Boarding | With an empty hand | Owner |
| Collision | Blocks are solid for players, mobs and terrain | Owner |
| At other angles | Exact boxes at quarter turns, and narrow slices that follow the turned block at other angles | **My choice**, told to the owner |
| Standing on a build | A player on any part of it holds the ghast still, as on its back | **My choice** |
| Fly mode | Nobody stands on the blocks of a ghast in fly mode, as nobody stands on its back. They still stop at terrain, and projectiles still hit them. | **My choice** |
| Stuck builds | Turning is never stopped. A build that turned into terrain lets the ghast move out. | **My choice** |
| Own shots | Pass through the build of the ghast their shooter rides | **My choice** |
| Seats | A block on either of a seat's two squares closes it. A rider keeps blocks out. | Owner |
| Blocks and each other | Blocks on one ghast affect each other, and never blocks on the ground. Since 2026-12-17 [explosions and sounds](deck-vanilla-parity-design-2026-12-17.md) cross. | Owner |
| Refused blocks | Still the heavy ones, with a hint when a block is refused or the ghast is full | Owner |
| Hint | A message above the hotbar, where vanilla shows its own building limit | **My choice** |
| Seats, above | A block right above a seat's squares, at the rider's head, closes it too | **My choice**, told to the owner |
| Counting | A door or a bed is two blocks and is refused whole. A piston's head isn't counted. | **My choice**, the first part told to the owner |
| Reach | No block more than 50 cells from the body. Only a build in separate pieces can meet this. | **My choice** |
| Only for show | TNT and sculk sensors (both [work](deck-vanilla-parity-design-2026-12-17.md) since 2026-12-17), spawners, vaults, beehives, conduits, creaking hearts, lodestones, sculk blocks and now beds, which can be [slept in](deck-beds-design-2026-12-17.md) since 2026-12-17. Hoppers work. | **My choice**, the list but beds told to the owner |
| Off hand | Boarding looks at the main hand only. A block in either hand finds the body's faces. | **My choice** |
| Attacking | With a block in hand, attacking the top face or a harnessed side hits the ghast | **My choice** |
| Older saves | Each block moves to the nearest free square, with its contents | **My choice**, told to the owner |

## Harnessed sides

Added on 2026-12-17. The owner asked that players can also place blocks against the left, right and back sides, two blocks down from the top, where the harness covers them.

- **One rule.** `DeckGrid.canBuildAgainst(cell, face)` says which faces of the body take blocks: the top, and a horizontal face other than `DeckGrid.FRONT` on the outside of the body in the top `HARNESS_DEPTH` rows. With +x to the ghast's left and +z out of its face, the left is `EAST`, the right `WEST` and the back `NORTH`. Both the crosshair and the server ask it, so a client can't build anywhere else.
- **Aiming.** `GhastDeck.clip` asks vanilla's `AABB.clip` for the face a ray goes in by, instead of only checking for the top. It returns a hit on the body's cell under that point, with that face, if the rule allows it. Elsewhere the body still hides what is behind it.
- **Placing.** Vanilla places the block in the cell beside the face, as against any block. The body is dirt to block code, so torches, ladders and buttons hang on it.
- **Checks.** `DeckGridTest` counts the 40 faces that take blocks and refuses the front, the rows below and the underside. `GhastDeckGameTest.theHarnessedSidesAndBackTakeBlocks` aims rays at each side and clicks them through the server's own code, with a torch on the side. The deck client test outlines both rows on the left and nothing below, and places planks on the left, right and back and a torch with real clicks.

## Options considered

- **Keep one far-off cell for each block, and link neighbours by hand.** Every lookup of a neighbour would need translating, and code that walks over several blocks, such as redstone and pistons, would go wrong.
- **A region high above the world (chosen).** Vanilla declines positions above the height limit before it touches a chunk, so anything the mod doesn't handle stays harmless.
- **A region beyond the world border at normal heights.** It would have no limit on height, but anything the mod missed would generate chunks there.

## How it works

- **`DeckGrid`** is the grid in the ghast's frame: +x is its left, +y is up and +z is out of its face. The first layer is y = 0 on the top, with x and z from -2 to 1. The body fills the 64 cells below. The class also has the limit and each seat's four cells.
- **`DeckRegion`** is a ghast's 128x128 piece of the level, worked out from its entity id, with the first layer at height 1985. Regions lie above height 1920. One shift and one turn convert a whole region to the ghast, so the conversion is the same for every block. In the body, block code sees dirt, so that torches and plants stand.
- **`DeckBlocks`** holds one side's blocks. Its `set` repeats what `LevelChunk.setBlockState` and `Level.setBlock` do, in the same order, so neighbours hear about changes. It also runs scheduled ticks, block events and block entities, and counts blocks.
- **Syncing.** The server sends what changed once a tick, through the `DECK` attachment. A client trusts what its player did for a second at most, or until the server's answer matches. Vanilla would undo such changes, because it waits for block updates that never come, so it doesn't track them here.
- **Lost races.** When a placement fails, vanilla only sends the two squares again, so a player who was too late would see a block missing from their hand until that slot changes. `ServerPlayerGameModeMixin` then also calls `sendAllDataToRemote`, as vanilla's `useItem` does.
- **Placing.** `GhastDeck.clip` finds the aimed block, or the aimed square of a face of the body that takes blocks ([below](#harnessed-sides)). Vanilla's `useItemOn` does the rest. `DeckView` turns the player's look into the ghast's frame during the click, so every block faces the right way whatever the ghast's direction. `BlockItemMixin` asks `GhastDeck.refusal` just before vanilla changes the level. It sees the final block and place, and knows both halves of a door.
- **`DeckRules`** has the tags for data packs: `happy_ghast_too_heavy`, `happy_ghast_can_carry`, `happy_ghast_cannot_place` and `happy_ghast_inert`. They limit what players place, not what blocks do, or a piston couldn't move anything. The two tags for small decorations are gone.
- **Drawing.** Faces against another block or the body are left out, as in chunks. The box that decides whether to draw the ghast includes the whole build.

New mixins for anchors, beside those of the [working blocks](ghast-deck-blocks-design-2026-12-15.md#how-it-works):

| Mixin | What it does on a ghast |
| --- | --- |
| `LevelTicksMixin` | Keeps scheduled ticks with the ghast, and answers repeaters and observers that ask about them |
| `TallBlockMixin`, `ScaffoldingBlockItemMixin`, `PistonBaseBlockMixin` | Lifts vanilla's height limit for doors, tall plants, scaffolding and pistons. Pistons can't move the body. |
| `PistonMovingBlockEntityMixin` | Keeps moved blocks from pushing players and mobs, because vanilla would compare far-apart places |
| `TntBlockMixin` | Kept TNT from being lit. Gone since TNT [works](deck-vanilla-parity-design-2026-12-17.md). |
| `FallingBlockEntityMixin` | Lets sand from a build settle on it again |
| `HopperBlockEntityMixin` | Lets hoppers pick up items with Lithium, which watches only the anchor for them |
| `BlockItemMixin` | Applies the rules for placing |
| `MultiPlayerGameModeMixin`, `ServerPlayerGameModeMixin` | Turns the player's look during a click, and lets blocks go against those that are only for show |
| `MinecraftMixin` | Aims attacks and block picking through the body's faces |
| `BlockStatePredictionHandlerMixin` | Leaves undoing predictions to the ghast |
| `ParticleMixin`, `ParticleEngineMixin` | Shows chips from mining and breaking, which were missing before |

**Light.** Block code and renderers that ask for the light at an anchor get the light there on the ghast. Since 2026-12-17 it [spreads between the blocks](deck-block-light-design-2026-12-17.md).

**Contents and waiting blocks.** `DeckData` and `DeckTimers` save block entities and scheduled ticks. They read them from the live blocks when the ghast is saved. A ghast that changes dimension is a new entity, and Fabric gives it the old one's attachment objects after loading it. So both classes copy what they need from the old ghast's blocks when another ghast takes them over.

**Older saves.** Cells are saved as coordinates, such as `"1,0,-2"`. A save with the old spot names loads, and every block moves to the nearest free square when the ghast first ticks. The seven large spots choose first, in their old order, then the gaps. The pilot's two squares come last, so a lantern that stood beside the pilot doesn't close their seat.

### Finding builds and shapes

Collision and other code use:

- `DeckBlocks.near(level, box)`: ghasts whose builds could touch a box, however far they stick out. It is empty at once when no ghast in the level carries a block.
- `DeckBlocks.of(ghast).all()`, and `DeckBlock.collision(context)`: each block's shape in the ghast's frame.
- `DeckBlocks.bounds()` in the frame, and `worldBounds()`.
- `GhastFrame.toWorld`, `toLocal` and `turnedBox`: the smallest upright box around a turned one.

## Collision

**Who meets a build.** `DeckCollision.colliders` gives the boxes of blocks near an entity. `LevelMixin` adds them to `getEntityCollisions`, which vanilla uses for walking, stepping up, sneaking at an edge, poses and free space. Riders of a ghast and the ghast itself are left out.

**At an angle.** Minecraft only collides with upright boxes along the world's axes. `DeckPose` turns a block's boxes into the world:

- At a quarter turn they are exact. Vanilla squares the yaw of a ghast that holds still for a player, and `HappyGhastMixin` now turns the body of one with a build along at once.
- At other angles each box is cut into slices at most a quarter of a block wide. Each slice gets the turned box's extent along its middle. Tops stay flat, and a wall has steps of up to a quarter block instead of filling the square around it.

**Nobody gets stuck.** A part that an entity is already inside doesn't hold it. If a block has risen into its feet by less than a quarter block, it still carries the entity.

**Server and client.** A player's client decides where they stop, as for a ghast's back. The server only checks a player against a ghast that holds still, and takes walls 0.1 blocks narrower. Otherwise it would pull players back whenever it saw the ghast a little differently.

**Standing on a build.** `scanPlayerAboveGhast` also counts players over or climbing any block. `checkSupportingBlock` remembers the ghast's block under an entity, so steps sound right, slime bounces, ice slides and magma burns. Ladders, vines and scaffolding can be climbed. Cactus, cobwebs and pressure plates notice who is inside them.

**A ghast against terrain.** `DeckTerrain.stop` runs after vanilla has moved the body, for wandering ghasts, pilots and fly mode alike. Every solid block gets one upright box that keeps its volume when it is turned. The boxes stop at the world's blocks one axis at a time, so the ghast slides. Two rules keep it from sticking:

- A block that turned less than 0.2 blocks into a wall still stops at it, and can leave.
- A block that is in deeper stops nothing. If the rest of the build then holds back most of a move, the build lets go of the ghast entirely.

The pilot's client does this alone. The server sees the ghast turned slightly differently, and repeating it there would jolt the pilot.

**Projectiles.** `LevelMixin` adds builds to `clipIncludingBorder`, which vanilla uses for things that fly. The ray is turned into the ghast's frame, so this is exact at any angle. The hit is at the place on the ghast, with the block's position in its region, so target blocks and pots react.

**Lithium** replaces vanilla's movement and its check for free space with code that only knows whole entities. `EntityOnDeckMixin` runs vanilla's own steps when a build is near, and `LevelNoCollisionMixin` adds builds to Lithium's check.

**Speed.** Measured on an Apple M2. Looking for builds costs an entity about 0.1 to 0.2 microseconds when none is near, and 2 to 4 next to a build of 50 stairs. Moving such a build costs about 0.09 milliseconds a tick.

## Verification

- **JUnit.** `DeckGridTest` checks the body, the reach, the seats' cells, the names in saves and where old spots move.
- **Server game tests** (`GhastDeckGameTest`, 26 tests) cover:
  - placing on the top, on and against blocks, and beside the body, through the server's own click code;
  - facing on a turned ghast;
  - every block item in the game, placed, ticked, saved and dropped exactly once;
  - whole doors and beds, the limit, refused blocks and their hints, seats and riders;
  - double chests, a torch falling off a wall, a lever with a lamp, a sticky piston, a piston on a full ghast, hoppers, and bookshelves with an enchanting table;
  - saves from both earlier versions, with contents.
- **Edge cases, server game tests** (`GhastDeckEdgeCasesGameTest`, 10 tests):
  - contents and menus when the ghast changes dimension, dies or goes away;
  - a pressed button after two reloads, sand that settles again, hoppers and dropped items, a replaced chest under a hopper, and a dispenser on a turned ghast;
  - clicks sent from out of reach or at the ghast's body, and no chunks loaded around a region.
- **Leaving and joining again, client game test** (`GhastDeckServerClientGameTest`), with real input: outline, placing, a refusal and its hint, a chest, another player's mining cracks, mining, a blocked and an open seat, stairs, and the build, its contents and the player's place on it after leaving and coming back. It passes in single player and on a [dedicated server](../code-base-setup.md#test-on-a-dedicated-server), over a local network connection.
- **Two players, client game test** (`GhastTwoPlayersClientGameTest`), with two games on a [dedicated server](../code-base-setup.md#test-two-players), once directly and once with a third of a second of delay there and back:
  - building side by side, both clicking one square at once, mining each other's block, and sharing a chest;
  - a ghast that holds still for who stands on it, whatever its pilot does;
  - a pilot and a passenger looking round, flying, building from their seats and rolling in fly mode;
  - getting off in the air, and joining late.

  Both players and the server ended every scene with the same blocks, place and heading, and the server never took back a movement. In flight the passenger sees the ghast up to 0.5 blocks behind on a fast connection and 1.2 on the slow one, as for any vanilla mount.
- **Collision, JUnit.** `DeckPoseTest` checks exact quarter turns, the slices at other angles, and how a box stops at, slides along and leaves another.
- **Collision, server game tests** (`GhastDeckCollisionGameTest`, 13 tests):
  - standing, walls, slabs, stairs and a block past the edge, on square and turned ghasts;
  - leaving a wall from inside it, landing mobs, a pressure plate, magma, cactus, slime and a ladder;
  - holding still for a player on an overhang, riders, and getting off on top of a build;
  - a tower stopped by a roof and a beam, sliding, a stuck tower, and fly mode;
  - arrows from a stranger and from a rider.
- **Collision, client game test** (`GhastDeckCollisionClientGameTest`), with real keys: up stairs to a wall, jumping onto a beam and along it to a fence, sneaking at the edge, sliding along a wall of a turned ghast, and a pilot flying a tower under a roof and into a beam. Client and server agree on every position. It also passes with Sodium and Lithium.
- **Collision with other mods.** All 89 server game tests of that phase passed with Lithium, and with Lithium and C2ME.
- **Client game test** (`GhastDeckClientGameTest`), with real clicks: the outline on the top, stacking, hitting the ghast with a block in hand, both hints, a house with a door, stairs and a double chest, a furnace, a sign, a jukebox, mining, a lever with a lamp and a piston, a 20-block tower seen without the ghast, a ghast turned by 37 degrees, and building from the pilot's and a passenger's seat.
- **Other mods.** That client test also passed with Sodium, Iris, Lithium, MoreCulling, ImmediatelyFast, EntityCulling and Complementary shaders at once.
- **After the merge** with the pilot's camera and hover steering, all 101 server and all seventeen client game tests passed. The building, collision, camera, hover and seat tests also passed [with other mods and shaders](mod-compatibility-2026-12-15.md).

## Limits

- More than two players are untested, and so is a connection that loses data for a while.
- **A moving ghast carries nobody.** Blocks slide from under mobs and items, as a ghast's back does. Only a player makes it stop.
- A ghast that stops for a player turns square at once, up to 45 degrees, and its blocks turn with it.
- Walls of a ghast at an angle have small steps, and a ghast at an angle can cut a corner of terrain by up to 0.2 blocks.
- Mobs don't see builds when they look for a way.
- Two builds pass through each other. A ghast's body stops at another ghast's build.
- An open trapdoor above a ladder can't be climbed, and water on the ghast doesn't slow or wet anyone.
- **The pilot builds while hovering still.** The ghast then [keeps its heading](rider-controls-design-2026-12-15.md#hover-steering), so they can look round at it. While they move, it turns after their look. Passengers can always look around freely.
- Riders mine five times slower, as vanilla slows anyone who isn't standing on the ground.
- An empty ghast's goggles sit on the front of its head and cover part of the front squares until something stands there.
- Pistons don't push players or mobs, and shulker boxes may not.
- No random ticks: crops don't grow and copper doesn't age. Bone meal doesn't grow plants, fire can't be lit, not even by fireballs, and liquids can't be poured out.
- In a data pack world built higher than 1,920 blocks, ghasts can't be built on, and builds brought there can't be used.
- Sand settles only on its own ghast's build. Where it misses, it falls to the ground like any sand. It falls through the back of a ghast that isn't holding still for a player.
- Commands on signs and in books, which only operators can make, run at the anchor. One that moves a player relative to the sign would send them far away.
- Blocks that can't stand on dirt, such as cactus or ladders, need a fitting block first.
