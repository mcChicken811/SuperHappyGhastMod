**Created** 2026-12-15 17:14:14 UTC

**Last modified** 2026-12-15 17:14:14 UTC

# The pilot's third-person camera

## Abstract

**Taking the pilot's seat now switches to third person, and leaving it restores the view the player had.** The camera stands 18 blocks behind the pilot's eyes and 2.5 above them, instead of vanilla's 8 and 0. The whole ghast fits below the crosshair at the default field of view, so it no longer covers what the pilot aims at.

Vanilla has no crosshair in third person, and aims along the pilot's look, which runs below a raised camera's line of sight. The mod therefore shows vanilla's crosshair in this view, and makes shots and clicks go to what it covers. A test shot passes within 0.02 blocks of the point under the crosshair. Without the correction it would miss by 2.5.

Two options turn off the switch and the camera position separately, for players with other camera mods.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Switching | Third person from behind on entering the pilot's seat, and the earlier view back on leaving | Owner |
| Options | The feature can be turned off in the config file, for compatibility with other mods | Owner |
| Camera | Further back and slightly higher, so the player sees where the crosshair points | Owner |
| Two options | `pilotThirdPerson` for the switch and `pilotCamera` for the position, both on | **My choice**, agreed by the owner |
| F5 while piloting | Works as usual, and doesn't change which view comes back | **My choice**, agreed by the owner |
| Place | 4.5 ghast widths back and 0.625 up, judged from screenshots at 70° field of view. 4 back and 0.75 up hid the ghast's lower part behind the hotbar. | **My choice** |
| Crosshair while hovering | Vanilla's own, with its attack indicator, only while the camera is at this place | **My choice** |
| Aim | Shots, clicks and attacks go to what the crosshair covers | **My choice** |
| Entering | The camera moves from vanilla's place to its own over 8 ticks | **My choice** |
| Passengers | Nothing changes for them | **My choice** |

## How it works

- **Switching.** `PilotCamera` watches each client tick whether the player sits in the front seat. It follows the synced seat, which arrives a moment after boarding, rather than the boarding itself. So every way out counts: the leave key, death, the ghast dying, another dimension or leaving the world. `PilotViewSwitch` remembers the earlier view. Turning the option off during a ride still restores it.
- **Place.** `PilotView.of(width)` is the only place that decides the distance and height, in the camera's own frame. "Up" is toward the top of the screen, so the ghast stays at the same spot on screen while the pilot looks up or down, and when fly mode rolls.
- **Walls.** `CameraMixin` wraps vanilla's call to `getMaxZoom`. It first raises the camera as far as the ceiling allows, then lets vanilla move it back from there with its own check for walls.
- **Crosshair.** `HudMixin` tells vanilla's `extractCrosshair` that the view counts as first person. The fly mode cursor is unchanged.
- **Aim.** `FlightAim` follows the line of sight from the real camera, starting level with the pilot's eyes, so nothing between the camera and the ghast counts. It then returns the direction from the eyes to the point it finds.
  - **Shots while hovering** send that direction in `ShootFireballPayload`, as fly mode already did. The server casts its own ray from the eyes and ignores directions that aren't about one long. Any direction is fair, because a player can look anywhere. If no block lies there, the shot follows the look, parallel to the line of sight.
  - **Fly mode** used the same method, but assumed a camera straight behind the eyes. It now uses the camera's real place.
  - **Clicks and attacks while hovering** still use vanilla's search from the eyes, with vanilla's reach. `PilotPick` only turns the look toward the covered block or entity during that search. The look itself can't turn, because the camera and the ghast follow it. In fly mode the look already follows the cross.

## Options considered

- **Raising vanilla's `camera_distance` attribute.** It only changes the distance and is the server's to set.
- **Turning the camera down or up** instead of raising it. The crosshair would no longer match the direction of flight.
- **Aiming along the pilot's look** and drawing the crosshair where that meets the world. It would move around the screen, behind the pilot, and change with distance.

## Verification

- **JUnit:** `PilotViewTest` and `PilotViewSwitchTest`.
- **Server game test:** a hover shot follows the client's aim, and follows the look when the direction is nonsense.
- **Client game test** (`GhastCameraClientGameTest`), with real keys:
  - the switch from first person and from the front view, F5 while piloting, and the view restored after leaving with the key, the ghast's death, the pilot's death, going to the End and leaving the world;
  - a passenger's view staying as it was;
  - the camera's place while hovering level, up and down, in level flight and in a rolled turn;
  - a wall behind and a ceiling above;
  - a block under the crosshair that the pilot can reach, and two shots that land under it;
  - both options off, with vanilla's place and view.
- **Screenshots,** looked at by eye: the crosshair has free space above the pilot's head in hover mode and fly mode, and the ghast's body is clear of the hotbar. Its tentacles are partly behind it.
- The other client tests look through the pilot's eyes or set their own view, so they turn the switch off. The fly mode aiming test keeps it on and also covers the new camera.

## Limits

- **Looking steeply up,** beyond about 60 degrees, brings the ghast between the camera and the crosshair. Shots still go to what lies behind it. That angle is worked out from the sizes, not measured.
- **Thrown items and arrows** used while hovering follow the pilot's look, so they land about 2.5 blocks below the crosshair, plus their fall. Vanilla's server throws them along the look.
- **Deck blocks** count for the crosshair only along the line from the eyes. The camera's line of sight doesn't look for them, so clicking blocks on one's own ghast is easier in first person.
- **The fit** was judged at 70° and a 16:9 window. A narrower field of view hides more of the ghast.
- Multiplayer and other camera mods are untested.
