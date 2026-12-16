**Created** 2026-12-15 17:14:14 UTC

**Last modified** 2026-12-16 17:32:28 UTC

# The pilot's third-person camera

> **Update:** this camera now [trails the ghast and zooms by scrolling](flight-camera-dynamics-design-2026-12-16.md). The place described here is where it comes to rest, at the usual zoom. Aiming now uses the camera that drew the last frame. Since 2026-12-16, keeping the middle of the screen free applies only to hover mode. Fly mode [centres the ghast and its build](#centred-in-fly-mode).

## Abstract

**Taking the pilot's seat switches to third person, and leaving it restores the view the player had.** The camera stands where the whole ghast and everything built on it are on screen, above the hotbar. In hover mode the middle of the screen stays free for aiming. In fly mode the middle of the ghast and its build is there instead, and the camera moves smoothly between the two. It follows the build, the field of view and the window's shape. A bare ghast puts it about 20 blocks behind the pilot's eyes and 2.4 above, where vanilla uses 8 and 0.

Vanilla has no crosshair in third person, and aims along the pilot's look, which runs beside the camera's line of sight. The mod shows vanilla's crosshair in this view, and makes shots, clicks, attacks, arrows and thrown items go to what it covers. A test shot passes within 0.02 blocks of the point under the crosshair. Without the correction it would miss by 2.4.

Two options turn off the switch and the camera separately, for players with other camera mods.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Switching | Third person from behind on entering the pilot's seat, and the earlier view back on leaving | Owner |
| Options | The feature can be turned off in the config file, for compatibility with other mods | Owner |
| Camera | Further back and slightly higher, so the player sees where the crosshair points | Owner |
| Adjusting | The crosshair gets its own space, and the view tries to cover the whole ghast with its build | Owner |
| Two options | `pilotThirdPerson` for the switch and `pilotCamera` for the camera, both on | **My choice**, agreed by the owner |
| F5 while piloting | Works as usual, and doesn't change which view comes back | **My choice**, agreed by the owner |
| Free space | 15% of half the screen's height on each side of the crosshair | **My choice** |
| Tall builds | Beside the crosshair instead of below it, if below takes more than 1.7 times a bare ghast's distance | **My choice** |
| Furthest | 64 blocks. Vanilla draws at least that far at common settings. | **My choice** |
| When it doesn't fit | The free middle comes first, then the ghast. The far ends of the build leave the screen. | **My choice** |
| Looking round | A hovering pilot who turns away from the ghast's heading without a movement key sees the crosshair pass over the ghast, so they can build | **My choice** |
| Crosshair while hovering | Vanilla's own, with its attack indicator, only while this camera is on | **My choice** |
| Passengers | Nothing changes for them | **My choice** |
| Fly mode | The camera points at the geometric centre of the ghast and its build. Hover mode stays as it was, with a smooth transition between them. | Owner, 2026-12-16 |
| The centre | The middle of the box around the ghast's body and all its blocks, without the pilot | **My choice** |
| How it points there | The camera moves behind the centre. It doesn't turn toward it. | **My choice** |
| Distance in fly mode | As for a bare ghast in hover mode, and further only if a build needs it | **My choice** |
| Clicks in fly mode | They go past the pilot's own ghast and build, as shots do | **My choice** |

## How it works

### Switching

`PilotCamera` watches each client tick whether the player sits in the front seat. It follows the synced seat, which arrives a moment after boarding, rather than the boarding itself. So every way out counts: the leave key, death, the ghast dying, another dimension or leaving the world. `PilotViewSwitch` remembers the earlier view. Turning the option off during a ride still restores it.

### Where the camera stands

Every frame, `PilotCamera` gives `PilotFraming` the corners of the ghast's body, the pilot and each block, as the view sees them. `PilotFraming` returns the nearest place from which all of these hold:

- everything is **below** the free middle, or else all to the **left** or all to the **right** of it;
- nothing is behind the hotbar and the bars above it, or past the other edges;
- the camera is at least 3 blocks from the nearest corner.

Each of these limits moves in proportion to the distance. So only a few extremes of the corners matter, and the distance follows without searching.

**Below or beside.** A tower below the crosshair would need a very distant camera. Past 1.7 times the distance for a bare ghast, the build goes beside the crosshair if that is clearly nearer. It goes to the side for which the camera moves across less. This choice looks at the build from straight behind, so it changes only when the build does. A small margin stops it flickering.

| Build, at 70° and 16:9 | Camera | Build is |
| --- | --- | --- |
| None | 2.4 up, 20 back | Below |
| House, 4 high, 50 blocks | 5.7 up, 27 back | Below |
| Plank, 20 to the left | 1.0 left, 2.4 up, 20 back | Below |
| Plank, 15 ahead | 3.9 up, 23 back | Below |
| Plank, 15 behind | 3.1 up, 27 back | Below |
| Tower, 20 high | 4.6 right, 4.9 up, 25 back | Left |
| Chain, 15 down | 4.1 right, 8.1 down, 20 back | Left |
| Tower, 50 high | 7.4 right, 17 up, 51 back | Left |

**Looking around.** "Up" is toward the top of the screen, and the place is worked out again for each angle, so the middle stays free even looking straight up or down. The camera never comes closer than it stands when looking ahead. For long planks it goes up to twice as far back while the pilot looks up or down, because more of the plank then crosses the screen. In fly mode the view is fixed to the ghast, so the place stays the same.

**When it doesn't fit.** Within 64 blocks nearly every build of 50 blocks fits at the usual field of view. Otherwise the camera stays at 64 and keeps the middle free. Beside the crosshair, the lower end then stays in view, because the ghast is there.

**Moving there.** The camera covers about two thirds of the way in 4 ticks. Boarding starts from vanilla's place.

**Walls.** `CameraMixin` wraps vanilla's call to `getMaxZoom`. It first moves the camera up and across as far as there is room, then lets vanilla move it back from there with its own check. A wall behind only brings the camera closer, and the middle stays free. A ceiling or a wall beside the pilot can bring the ghast in front of the crosshair.

**Looking round.** The rules above keep the ghast away from the crosshair, so the pilot couldn't click on it. If a hovering pilot looks more than 30 to 50 degrees away from the ghast's heading, without moving, the crosshair passes just above their head instead. They can then place, mine and use blocks on the ghast behind them for as long as they like, because it [holds its heading](rider-controls-design-2026-12-15.md#hover-steering). The camera stands as near as for a bare ghast, so that squares stay easy to aim at under a tall build. Moving off or stopping eases between the two places: under a 20-block tower the camera moves at most 0.9 blocks in a tick, and gathers speed by at most 0.4.

### Centred in fly mode

In fly mode the camera stands straight behind the middle of the ghast and its build, so that middle is where the cross rests.

**Moved, not turned.** The view still runs along the ghast's face. The cursor's resting place therefore still means "straight ahead", and steering and aiming work as before. Turning the camera down toward the ghast from its earlier place would have put the flight direction above the middle of the screen.

**The middle** is that of one box around the body and every block, in the ghast's frame. It is the point from which a build needs the least distance, and it changes only when the build does. An average of all the blocks would leave more empty screen beside a tower. The tentacles hang below the box and don't count.

**Distance.** `PilotFraming.distanceAround` fits everything around that point, above the hotbar. The least distance is the one a bare ghast has in hover mode, so the ghast keeps its size when the mode changes.

| Build, at 70° and 16:9 | Camera from the pilot's eyes in fly mode |
| --- | --- |
| None | 3.0 down, 20 back |
| House, 4 high, 50 blocks | 1.0 down, 20 back |
| Plank, 20 to the left | 9.5 left, 2.5 down, 20 back |
| Plank, 15 ahead | 2.5 down, 20 back |
| Plank, 15 behind | 2.5 down, 22 back |
| Tower, 20 high | 7.0 up, 30 back |
| Chain, 15 down | 0.5 left, 8.0 down, 20 back |

These were measured in slow forward flight, where the camera trails about half a block.

**Between the modes.** `PilotCamera` works out both places every frame and goes from one to the other by a share that is eased itself. So the camera gathers speed rather than starting at full speed, as it does for looking round.

**Trailing.** The camera [swings round the ghast](flight-camera-dynamics-design-2026-12-16.md#trailing) a little when it turns. In fly mode it now swings round the middle instead of the pilot's eyes. Otherwise a tower would slide across the screen in every roll.

**Clicks.** The line of sight now starts inside the pilot's own ghast, and runs through its build. In fly mode `GhastDeckClient.pick` leaves that ghast out. Otherwise a click meant for something ahead would mine the build. `FlightAim.covered` also leaves out everything on the pilot's own mount, because vanilla counts any entity whose box the line starts in.

### Aiming

`FlightAim.line` is the line of sight from the real camera, through the crosshair or the flight cross. `FlightAim.covered` follows it from level with the pilot's eyes, so nothing between the camera and the ghast counts. It looks only at the world and other entities, so the pilot's own build never catches a shot.

- **Shots while hovering** send the direction from the eyes to that point in `ShootFireballPayload`, as fly mode already did. The server casts its own ray from the eyes and ignores directions that aren't about one long. Any direction is fair, because a player can look anywhere. If no block lies there, the shot follows the look, parallel to the line of sight.
- **Clicks and attacks** use vanilla's search from the eyes, with vanilla's reach. `PilotPick` only turns the look toward the covered point during that search. The look itself can't stay turned, because the camera and the ghast follow it. In fly mode the look already follows the cross.
- **The pilot's own ghast** is searched along the camera's line of sight from the camera itself, in `GhastDeckClient.pick`. What is outlined is what the crosshair covers. It must be within reach of the pilot's eyes, which the server checks, or the click goes on to the world.
- **Arrows, eggs and other items** are used with the look turned to the covered point for that moment. The server takes the look from the client: with the use, or for a bow in a message just before letting go. Firework rockets are left out, because they boost along the pilot's own look.

## Options considered

- **Raising vanilla's `camera_distance` attribute.** It only changes the distance and is the server's to set.
- **Turning the camera** toward the build instead of moving it. The crosshair would no longer match the direction of flight. That still holds for [fly mode's centred view](#centred-in-fly-mode).
- **Aiming along the pilot's look** and drawing the crosshair where that meets the world. It would move around the screen, behind the pilot, and change with distance.
- **One box around the whole build.** Simpler, but a tower at the back and a plank ahead would count as a solid block, and the camera would go much too far.
- **Letting the build fade or disappear** near the crosshair. It would hide what the owner wants to see.

## Verification

- **JUnit:**
  - `PilotFramingTest`: that every corner is on screen and clear of the middle for several builds, fields of view and window shapes, the choice of side, no flickering, and what stays when nothing fits;
  - `PilotViewTest` and `PilotViewSwitchTest`.
- **Server game test:** a hover shot follows the client's aim, and follows the look when the direction is nonsense.
- **Client game test of the view** (`GhastCameraClientGameTest`), with real keys:
  - switching and restoring in every way listed above, F5, passengers, and both options off;
  - a wall behind and a ceiling above;
  - a block and a mob under the crosshair, reached and hit, and an egg, an arrow and two shots that fly to what it covers.
- **Client game test with builds** (`GhastCameraBuildClientGameTest`):
  - the seven builds of 0 to 50 blocks above but the tallest, hovering at five angles from 75 degrees up to 89 down, and in level and rolled flight. The test projects every corner through the game's camera;
  - a house and a tower at 50° and 110°, and in windows of 1280x480 and 600x600;
  - towers of 50 blocks at 70°, which fits, and at 30°, which doesn't;
  - a shot past a tower, and easing while building, moving off and stopping;
  - from the pilot's seat in survival: three blocks placed where they were outlined, one mined by hand for almost four seconds, and a chest opened.
- **For fly mode's centred view:**
  - `PilotFramingTest`, `ChaseMotionTest` and `CameraZoomTest`: everything on screen around the middle, rolling on the spot with a tower, and zooming no closer than the build;
  - the client test projects the middle of all seven builds, level and rolled. It also switches modes with three of them: the camera goes straight to its place, by at most 9% of the way in a tick (0.5 blocks for a bare ghast, 0.9 for a house, 0.65 for a tower);
  - with the cross on the ghast or a house, a click takes nothing off, and a block just ahead is reached.
- **Screenshots** of every build, hovering and flying, looked at by eye.
- **Other mods:** both camera tests and the deck test passed with Sodium, Iris and Complementary shaders at once, and the pictures show the same framing. Fly mode's centred view hasn't been tested with them.

**Found this way:** at 50° a house filled the screen from beside, because the limits for "too far" were fixed numbers. They now depend on the distance for a bare ghast.

## Limits

- **In fly mode the ghast hides what is straight ahead,** more so with a large build or from close up. That comes with centring it. Zooming out, moving the cursor off it or first person help. Over a grey or white harness the inverted cross is also [hard to see](ghast-flight-modes-design-2026-12-15.md#limits).
- In fly mode the pilot can't click blocks on their own ghast in this view.
- Flying low, the camera is nearer the ground than before, so terrain behind the ghast stops it sooner.
- **Blocks straight ahead of the pilot,** such as a plank out of the front, can't be clicked in this view, because the camera keeps them clear of the crosshair. First person can.
- **From 20 blocks away** a square of the ghast is small on screen. First person is better for fine work.
- While looking round, parts of a large build can leave the screen or stand between the camera and the pilot. What the crosshair covers counts, and if that is out of reach, the click goes on to the world.
- The ghast's tentacles hang below its box and are partly behind the hotbar.
- A field of view changed by speed, water or a zoom mod isn't followed, so the fit can be off meanwhile.
- With a very distant camera, terrain between it and the ghast brings it closer more often.
- Multiplayer and other camera mods are untested.
