**Created** 2026-12-15 02:38:29 UTC

**Last modified** 2026-12-15 17:37:58 UTC

# Chests on a Happy Ghast's deck

> **Update:** all of this was replaced the same day, first by [working blocks](ghast-deck-blocks-design-2026-12-15.md) and then by [free building](ghast-deck-grid-design-2026-12-15.md). It is kept for its history.

## Abstract

**Players can place chests, trapped chests and ender chests on top of a harnessed Happy Ghast by sneaking and using the chest on the spot they want.** The top has eight spots, the four corners and the middle of each edge. The front middle is the pilot's seat, which leaves seven. A chest faces the player who placed it.

- Chests and trapped chests store 27 stacks, saved with the ghast. Trapped chests give no redstone signal.
- Ender chests open the player's own ender chest.
- Right-clicking a chest opens it, from the ground, from on top or while riding.
- Sneaking with an empty hand takes a chest back and drops its contents.
- The left, back and right edge middles are also seats: a chest there blocks the seat, and a rider there blocks the chest.

The placing code is general. A **deck fixture type** says which items it accepts, how much storage it has and what using it does. Chests are the first two types, and new placeable things only need a new type.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Placing | Sneak and use a chest on a harnessed ghast. The chest goes on the aimed spot, facing the player. | Owner |
| Items | Chests, trapped chests (no redstone) and ender chests | Owner |
| Spots | Eight around the top's edge, evenly spaced: the corners and the edge middles. The front middle is the pilot's seat, so seven take fixtures. (The owner first described 16 positions with three under the pilot, leaving 13, then reduced it to 8 with one under the pilot.) | Owner |
| Seats | A chest on a seat's spot blocks that seat, and a rider on a seat blocks its spot | Owner |
| General code | Placement is built on fixture types, so other things can be placed the same way later | Owner |
| Storage | Real storage: 27 slots for chests, the player's own ender chest for ender chests | Owner, from a recommended option |
| Removing | Sneak and use an empty hand on a chest. You get the chest back and its contents drop. | Owner, from a recommended option |
| Footprint | A full block: chests keep their vanilla size, standing 1.5 blocks from the centre line on the 4-block top | **My choice** |
| Aiming | When sneaking, the spot nearest the aimed point, measured horizontally, so clicking the ghast's face or side under a spot works. Aiming nearest the pilot's seat places nothing. | **My choice** |
| Facing | A chest turns to face the player in quarter turns of the ghast, so it lines up with the top's edges | **My choice** |
| Opening | Only clicking the chest itself opens it. Clicking the ghast elsewhere still boards a seat. | **My choice** |
| Crosshair | Chests stand above the ghast's hitbox, so the client crosshair also checks chest boxes and reports a hit on the ghast at that point | **My choice** |
| Death | Chests and their contents drop when the ghast dies | **My choice** |

## How it works

- **Spots.** `DeckSpot` lists the seven spots in the ghast's frame: +left is its left and +forward points out of its face. Each spot is 1.5 blocks from the centre line, at the top 4 blocks above the feet, where riders sit. Each edge-middle spot names the seat it stands on. `DeckSpot.nearest` picks the spot nearest a point. It counts the pilot's seat as a candidate, so aiming there picks nothing. `GhastFrame` converts between the world and the ghast's frame. The frame turns with the ghast's drawn body, plus any transformation turn, as the mouth and shields do. While anyone rides, vanilla keeps the body at the ghast's yaw, where the seats are. An empty ghast's body lags its yaw, and the deck follows the body.
- **Fixture types.** `DeckFixtureType` is the extension point:
  - `id()` is saved with each fixture;
  - `accepts(stack)` says which items place it;
  - `storageSize()` gives the item slots, 0 by default;
  - `use(...)` handles a right-click;
  - `sounds(...)` gives the place and remove sounds, by default the item's block sounds.

  `DeckFixtureTypes.register` adds a type. The built-in ones are `CHEST` (chests and trapped chests, 27 slots) and `ENDER_CHEST`.
- **Data.**
  - The `DECK` attachment maps spots to `DeckFixture`s (type, placed item, facing). It is saved and synced to every client for drawing.
  - The `STORAGE` attachment maps spots to stored items. It is saved but never synced, because players see contents through the menu.
- **Interaction.** `GhastDeck.interact` runs from Fabric's `UseEntityCallback` on both sides with the clicked world point. The client predicts the result from the synced deck, so the click swings and reaches the server, and only the server changes anything.
  1. Sneaking with an accepted item places a fixture on the nearest free spot that no rider sits on.
  2. Sneaking with an empty main hand on a fixture removes it, returns the item and drops its storage.
  3. A plain click inside a fixture's box uses it.
  4. Anything else passes on to boarding.
- **Menus.** A chest opens vanilla's three-row `ChestMenu` over a `SpotStorageContainer`, a live view of that spot's storage. An ender chest opens the same menu over the player's `PlayerEnderChestContainer`. Both are wrapped in a `DeckContainer`, which:
  - plays the chest's open and close sounds at the spot;
  - closes the menu if the fixture is taken away, the ghast dies or the player moves out of reach.
- **Seats.** `GhastSeats.isOpen` now requires that no fixture stands on the seat, so clicking a blocked seat's side boards nobody. `canAddPassenger` refuses a new rider when every seat is taken or blocked.
- **Drawing.** `GhastDeckClient` resolves each fixture's item with vanilla's `ItemModelResolver`, so a chest draws as the chest item model, and submits it from a render layer at its spot and facing. The layer works in the model's space, which already turns with the drawn, interpolated body, so fixtures move with the body frame by frame and sit where interaction expects them.
- **Crosshair.** `LocalPlayerMixin` extends `LocalPlayer.raycastHitResult`. If the view ray meets a fixture box nearer than what vanilla hit, the crosshair targets the ghast at that point. That lets players on the ground, on top or riding click a chest that stands above the ghast's hitbox.

### Adding a placeable thing

1. Implement `DeckFixtureType`: choose an id and the accepted items, and return a storage size if it holds items. In `use`, open a menu or act. Wrap any menu container in a `DeckContainer`, so it closes when the fixture goes.
2. Register it from `DeckFixtureTypes`, or from mod initialization, with `DeckFixtureTypes.register`.
3. Placement, removal, storage drops, seat blocking, saving, syncing, the crosshair and drawing then work as for chests. The client draws the placed item's model. A non-block item, or one that needs a different look, would need its own drawing in `GhastDeckClient`.

## Verification

- **JUnit.** `DeckSpotTest` checks the seven spots, that the pilot's seat picks nothing, the nearest spot, and which spots stand on seats.
- **Server game tests** (`GhastDeckGameTest`, 6 tests):
  - sneak-using a chest places it on the nearest spot, facing the player, and uses one item;
  - trapped and ender chests place; dirt, the pilot's seat and taken spots don't;
  - only harnessed ghasts and sneaking players place;
  - a chest blocks its seat, and a rider blocks the spot under them. With the front taken and chests on the other seats, nobody else boards;
  - clicking a chest opens a chest menu that stores items, and an ender chest shows the player's own. Clicking beside the chests passes on;
  - taking a chest back returns it and drops its contents;
  - chests and contents drop on death.
- **Client game test** (`GhastDeckClientGameTest`), with real key presses:
  - from the ground, a sneaking player places a chest and a trapped chest on the front corners by aiming at the ghast's face, then an ender chest on the left seat from the left, facing left;
  - from a platform level with the top, the crosshair reaches a chest above the hitbox and opens it;
  - sneaking with an empty hand takes it back.

  Screenshots show the three chests on the harness, latches toward the player, and the chest menu.
- **Bugs found after release.** The owner saw chests twitch while turning the ghast, and sit off its corners after leaving the seat. The first version placed the deck by the ghast's yaw:
  - the renderer turned the chests by that tick's yaw against the body's yaw interpolated between ticks, so their gap reset each tick and the chests jittered while turning;
  - an empty ghast's body lags its yaw, so the chests drifted off the drawn body.

  The deck now uses the body's frame on both sides, and the renderer needs no correction. A server test sets a yaw different from the body yaw and checks that spots and aiming follow the body. The owner confirmed in game that the twitch is gone.
- **Bugs found while testing.**
  - A forced `startRiding` boarded a full ghast. Vanilla's forced riding skips `canAddPassenger` by design, and `/ride` forces, so normal boarding obeys the seat rule and forced riding doesn't.
  - The first client run aimed from 3.1 blocks, just past survival reach, so the click missed. The test now stands closer.

## Limits

- **Multiplayer is untested.**
- Chest lids stay closed while a player looks inside. There is no opening animation.
- Trapped chests give no redstone signal, as requested, and hoppers can't reach deck chests.
- Riders can't sneak on a modded server, so they can open chests but can't place or remove them. Players do that from the ground or from on top.
- Interaction needs a harness. If the harness comes off, the chests stay and still draw, but nobody can use or remove them until the harness is back.
- `/ride` and other forced riding can still seat a rider when every seat is taken or blocked.
- The crosshair doesn't outline chests, as it doesn't outline entities.
- Opening an ender chest on a ghast doesn't anger piglins, as a placed one does.
