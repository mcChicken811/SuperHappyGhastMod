**Created** 2026-12-15 03:32:46 UTC

**Last modified** 2026-12-15 03:32:46 UTC

# Flee mode: flying a Happy Ghast like a spaceship

## Abstract

**While the pilot holds X, the Happy Ghast flies like a ship in No Man's Sky, turning freely in all three axes until its stamina runs out.** The mouse drags a circular cursor away from the screen's centre, and the ghast keeps turning toward it. W and S fly forward and backward, A and D roll, and Left Shift boosts. Releasing X eases the ghast back to level over a second, along the shortest quaternion arc.

The ghast's whole attitude is one quaternion per side, so it can loop and roll without gimbal lock. The seats, riders, mouth, deck chests, shields, armour and camera all follow that attitude. The pilot's client flies the ghast, as vanilla does for every ridden mount. The server checks the pilot, owns the stamina and relays the attitude to other players.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Key | Hold X to flee, rebindable | Owner |
| Steering | A cursor dragged off centre turns the ghast, drawn as a circle with a thin line to the centre | Owner |
| Speed | Slow cruise by default. W and S fly forward and backward, and Shift boosts. | Owner |
| A and D | Roll left and right, as [No Man's Sky's PC controls](https://www.shacknews.com/article/106408/pc-keyboard-controls-and-key-bindings---no-mans-sky-next) do | Owner, from the game's controls |
| Release | A smooth quaternion turn back to the normal upright state | Owner |
| Standing | Nobody can stand on a fleeing ghast | Owner |
| Other actions | The pilot can't shoot, raise shields or do anything but fly | Owner |
| Stamina | Replaces the charge bar while fleeing. Drains faster for boosts and manoeuvres, refills slowly, and is kept between uses. | Owner |
| Speeds | 3 blocks a second cruising, 10 forward, 5 backward, 24 boosted (12 backward). The boost alone flies forward. They scale with the ghast's flying speed attribute. | **My choice** |
| Turn rates | Up to 60° a second in pitch and yaw and 90° in roll, easing in and out | **My choice** |
| Cursor | Stays where it is left, limited to a circle, with a small dead zone for flying straight | **My choice** |
| Stamina amounts | Empties in 20 seconds of cruising, 15 of thrust or about 6 of boost, sooner with turning. Refills in 60 seconds. | **My choice** |
| Exhaustion | Flee mode ends. It needs 10% stamina and a new key press to start again. | **My choice** |
| Boost key | Its own key, Left Shift by default, so descend can be rebound separately | **My choice** |
| View | Fixed to the ghast like a cockpit, so the horizon rolls. Passengers keep their own upright view. | **My choice** |
| Heading after release | The way the ghast was flying, so a ghast let go upside down rolls upright instead of turning back | **My choice** |
| Passengers | Keep their hands free: only the pilot is restricted | **My choice** |
| Suffocation | Riders take no damage from being inside blocks while the ghast is tilted, because their seats swing outside its hitbox | **My choice** |

## Options considered

- **Euler angles for pitch and roll.** They lock up when the nose points straight up or down, and they don't blend smoothly. A quaternion has neither problem.
- **Flying on the server.** Every turn would lag by a round trip, and vanilla already lets the pilot's client move the mount. The server would have to fight that.
- **Syncing the release animation.** Each side instead eases from its own current attitude when fleeing ends. Nothing jumps, whatever the network delay.

## How it works

- **`FleeFlight`** is the flight model, in plain Java. It turns the attitude about the body's own axes and eases the velocity toward the wanted speed along the face.
- **`FleeCursor`** holds the cursor and turns its offset into pitch and yaw input.
- **`FleeStamina`** stores a level and the time it was measured. The refill is worked out from the time passed, so a resting ghast needs no updates. It is saved in the `STAMINA` attachment.
- **`FleeAttitude`** is each side's attitude for one ghast, held by `HappyGhastMixin`. After fleeing it keeps the tilt relative to the yaw and slerps that tilt to level over 20 ticks, so normal steering works at once.
- **`GhastFlee`** runs the server. It accepts `FleePayload` from the front rider of a harnessed adult ghast, lowers the shields, and syncs the attitude in the `ATTITUDE` attachment. Each tick it charges stamina for the controls and the degrees turned. It ends flee mode on exhaustion, when the pilot leaves, or after 20 ticks without word from the client.
- **`GhastFrame`** now uses the full attitude about the body's centre. The mouth, deck and shield coverage all go through it, and the seats turn the same way.
- **On the client:**
  - `FleeControls` reads the keys and cursor, flies the ghast in place of vanilla's steering, and predicts the stamina so the bar doesn't lag;
  - `FleeCamera` gives the camera the ghast's attitude, and eases in and out;
  - `FleeCrosshair` draws the cursor;
  - `FleeTilt` tilts the drawn ghast about its centre and each rider about their feet.
- **Blocking.** The client drops presses of every blocked key, so they don't act after release. The server also refuses item use, attacks, shots, shields and the equipment screen from a fleeing pilot.

## Verification

- **JUnit** (15 tests) covers turn directions, a full loop through upside down, speeds, the return to level, stamina drain and refill, and the cursor.
- **Server game tests** (`GhastFleeGameTest`, 6 tests) cover:
  - the seat, mouth and frame on a rolled ghast;
  - levelling out with the stamina kept;
  - who can flee, and broken requests;
  - what a fleeing pilot can't do;
  - passing through a fleeing ghast;
  - exhaustion and silence.
- **Client game test** (`GhastFleeClientGameTest`), with real keys and mouse movement:
  - cruise, thrust and boost reached 0.14, 0.49 and 1.15 blocks a tick;
  - V, Z, E and Q did nothing;
  - dragging the cursor turned the ghast, and D rolled it on both sides;
  - releasing X levelled it, and exhaustion ended flee mode.

  Screenshots show the cursor and line, the stamina bar, the rolled horizon in first person and both third-person views, and the ghast halfway back to level.
- **Bugs found while testing.**
  - The ghast's drawn body never turned. `HappyGhast.tick` returns early on the client, and the existing hook ran only at the last return. It now runs at every return.
  - Two deck tests failed now and then, before this change too. See the [journal](../journal.md).

## Limits

- **Multiplayer is untested.** Nobody has yet seen another player's ghast flee. Other clients smooth the attitude they receive, and that path has no automated test.
- The hitbox stays an upright 4-block cube. A tilted ghast's corners and riders can pass into walls.
- Passengers' eyes stay above their seat in the world, so on an upside-down ghast they look out from inside its body.
- The camera rolls with the ghast, which may cause motion sickness. There is no option to turn that off.
- The server trusts the client's attitude and movement, as vanilla does for mounts. It charges stamina for what the client reports.
- Stamina shows only while X is held.
- Speeds and stamina costs have not been balanced in survival play.
