**Created** 2026-12-15 02:06:52 UTC

**Last modified** 2026-12-16 05:20:42 UTC

# Choosing a seat on a Happy Ghast

> **Update:** since [free building](ghast-deck-grid-design-2026-12-15.md#decisions), boarding needs an empty main hand. Each seat covers two squares of the ghast's top, and a block on either, or right above them, closes it. A pilot who boards by clicking the face now [starts out looking back](rider-controls-design-2026-12-15.md#hover-steering) at the ghast. How seats are chosen and kept still applies.

## Abstract

**A player who right-clicks a harnessed Happy Ghast now sits in the seat on the side they clicked: front, back, left or right.** Riders keep their seats until they get off, and only the front seat steers. A ghast with an empty front seat has no pilot, even with riders aboard. Clicking a side whose seat is taken does nothing.

Vanilla has no seat choice. It seats riders by boarding order, so the first player aboard always takes the front and steers, and everyone shifts forward when they leave. The mod replaces that order with a seat per rider, synced to clients, and makes the front seat's rider the controller. Vanilla's four seat positions, dismount spot and riding rules are otherwise unchanged.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Seat choice | The seat on the side of the ghast the player's cursor points at | Owner |
| When the front empties | Riders stay in their seats. Nobody steers until someone sits in front. | Owner, from a recommended option |
| Taken seat | Clicking a taken seat's side does nothing; the player doesn't board | Owner (my recommendation was the nearest free seat) |
| Which side was clicked | The point the player's look ray hits on the ghast's hitbox, turned into the frame of the ghast's drawn body, so an empty ghast whose body lags its yaw still seats by what the player sees. The side it is furthest toward picks the seat, so clicking the top near an edge picks that edge's seat. | **My choice** |
| Other ways aboard | `/ride`, a rider re-boarding after loading, and other code take the first free seat, front first, as vanilla would | **My choice** |
| Saved seats | Seats are synced but not saved. After a reload, riders who re-board take the first free seat. | **My choice** |

## How it works

- **Seats.** Vanilla's four Happy Ghast passenger attachment points are front, right, back and left, in that order (`SeatChoice.FRONT` to `LEFT`). The `SEATS` attachment holds a `SeatMap` of rider UUID to seat, synced to every client that sees the ghast.
- **Boarding by click.** Vanilla's `mobInteract` handles item interactions and sneaking, then calls the private `doPlayerRide`. `HappyGhastMixin` takes over that call:
  1. `GhastSeats.board` works out the clicked seat from the player's eye and look direction against the ghast's bounding box.
  2. If the seat is taken it returns, and the player stays off.
  3. Otherwise it records the choice and calls vanilla's `startRiding`. The `addPassenger` hook gives the rider that seat.
  
  Leads, name tags and other item uses still happen first, as in vanilla.
- **Seat positions.** `HappyGhastMixin` overrides `getPassengerAttachmentPoint`, which vanilla uses to place every rider. It returns the rider's own seat from the ghast's attachment points. A rider whose seat hasn't synced yet is placed by boarding order for a tick.
- **Steering.** Vanilla's `getControllingPassenger` takes the ghast's first passenger. A MixinExtras wrapper hands it the front seat's rider instead, on both sides. `ShootFireballPayload.frontSeatMount` checks the seat, so firing, raising shields and the charge bar follow the front seat too.
- **Leaving.** The `removePassenger` hook frees the leaving rider's seat and moves nobody else.

## Verification

- **JUnit.** `SeatChoiceTest` checks that each side picks its seat, that seats stay put, that the first free seat goes front first, and a full ghast.
- **Server game tests** (`GhastSeatsGameTest`, 4 tests):
  - a player looking at each side of the ghast boards that seat and is placed over that side;
  - a second player clicking a taken seat stays off;
  - the first aboard at the back doesn't steer, and a later front rider does. When the front rider leaves, the back rider keeps their seat and doesn't steer;
  - a real `interactOn` click on a harnessed ghast seats the player by aim.
- **Updated tests.** Two earlier tests expected the next rider to slide forward:
  - the fireball seat test now checks that a rider behind an empty front can't fire, then moves the rider to the front;
  - the shields pilot test now checks that a rider behind an empty front can't raise the shields, then moves the rider to the front.
- **Client game test** (`GhastSeatsClientGameTest`), with real mouse clicks:
  - clicking a harnessed ghast's back seats the player at the back with no charge bar, and V doesn't fire;
  - after leaving, clicking the face seats the player in front with the charge bar.

  The full build passed with 35 server game tests, and all six client game tests passed.

## Limits

- **Multiplayer is untested.** Seat choice matters most with several players, and so far it has only been tested with mock players on the server.
- Riders can't change seats without getting off and clicking again.
- Players without the mod on a modded server see riders in boarding-order positions, because they don't receive seats. The server still steers by the front seat.
- A rider re-boarding after a reload or a relog takes the first free seat, not their earlier one.
- For a tick after boarding, before the seat syncs, the client may show the rider at their boarding-order position.
