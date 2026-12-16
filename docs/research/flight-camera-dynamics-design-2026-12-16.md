**Created** 2026-12-16 06:28:31 UTC

**Last modified** 2026-12-16 17:32:28 UTC

# A pilot's camera that moves with the ghast, and zooming

> **Update:** in fly mode the camera now [rests behind the middle of the ghast and its build](pilot-camera-design-2026-12-15.md#centred-in-fly-mode) instead of above or beside them. It trails as described here, but swings round that middle instead of the pilot's eyes, and zooming keeps it in the middle of the screen. The measurements below are from before.

## Abstract

**In fly mode the ghast now turns, rolls and shifts on screen, and the camera catches up smoothly, most of it within half a second.** Before, the view was fixed to the ghast, which looked like a model glued to the screen. The view falls behind the ghast's turns by up to 15 degrees in yaw and pitch and about 20 in roll. The camera falls behind its movement too, so a boost pulls the ghast about 4 blocks away. It never swings past, and moves the same at any frame rate.

**Scrolling zooms** in and out, from about a third to two and a half times the automatic distance, in both modes. Holding Left Alt, rebindable, gives the wheel its earlier use: the aiming circle in fly mode, and items while hovering.

Aiming stays exact because it uses the camera that drew the last frame. In tests, shots fired during hard turns passed within 0.1 blocks of what the cross covered. The camera has no effect on steering, so the two can't chase each other.

A new option, `cameraMotion`, turns the trailing off for players it makes sick. Everything here belongs to the pilot's third-person view from behind, and `pilotCamera` turns all of it off.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Motion | The camera is dynamic and damped in fly mode, after research on space games ([report](space-game-chase-camera-2026-12-16.md)) | Owner |
| Zoom | Scrolling zooms in the pilot's third-person view, as part of the same camera motion | Owner |
| Circle size | Holding Left Alt while scrolling enlarges and shrinks the circle in fly mode | Owner, from the agent's proposal |
| Items while hovering | Left Alt also makes scrolling switch items in hover mode. The number keys still do without it. | **Agent's default**, told to the owner |
| The key | Its own rebindable key, **Hold to Scroll Items or Aiming Circle**, in the mod's group | **Agent's default** |
| Elsewhere | In first person, in the front view, for passengers and on foot, scrolling does what it did | **Agent's default** |
| Method | Exponential following, without momentum | **My choice** |
| Delay | 5 ticks behind turns and 4 behind movement | **My choice** |
| Limits | 30 degrees and 8 blocks. Normal flight stays well below both. | **My choice** |
| Steering | The cursor still sets how fast the ghast turns about its own axes, whatever the camera does | **My choice** |
| Hover mode | The camera trails the movement, with the same delay. The view itself follows the mouse at once. | **My choice** |
| Zoom limits | 0.35 to 2.5 times the automatic distance, and at most 64 blocks. A notch changes it by an eighth. | **My choice** |
| Option | `cameraMotion`, on by default. Zooming works without it. | **My choice** |
| Field of view | Unchanged by speed or the boost | **My choice** |

## How it works

### Trailing

`flight.CameraLag` holds how far something is behind. At every moment it closes a share of the gap in proportion to the gap. Behind a steady movement, the gap settles at the delay times the speed. `flight.ChaseMotion` uses two of them:

- **The view's turn.** While the ghast turns at its fastest, 60 degrees a second, the view is 15 degrees behind. In a roll at 90 a second it is about 21 behind.
- **The camera's place.** It falls behind by 4 ticks of movement: 0.6 blocks when cruising, 2 at full thrust and 4.8 in a steady boost. Backing up brings it closer.

Part of the view's lag also swings the camera round the ghast. The rest moves the ghast across the screen, into the turn:

| | Swings round the ghast | Moves it on screen |
| --- | --- | --- |
| Yaw | 50% | 50% |
| Pitch | 60% | 40%, because above is the crosshair and below the hotbar |
| Roll | All | Nothing. It rolls on the spot. |

Across the screen, trailing behind the movement counts half. A fast ghast skids outward in a turn, because its speed takes time to turn with it. In full, that cancelled the move into the turn.

**No jitter.** The game moves the ghast once a tick and draws it moving evenly in between. `CameraLag` works out the gap at any moment of that movement with an exact formula, rather than adding up frames. So the camera's path is the same at 30 and 240 frames a second, and its speed has no jumps at tick boundaries, unlike the ghast's own.

**With the rest of the camera.** `PilotFraming` still decides the usual place, from the ghast's own attitude. The trailing comes on top, in `PilotCamera.follow`. `CameraMixin` then puts the camera there through vanilla's wall check, as before. The turn of the view is left out of the remembered view when the mode changes, and fades by itself, so entering and leaving fly mode stay smooth. The trailing is worked out in every view, so F5 finds the camera where it should be.

**First person** stays fixed to the ghast.

**Hover mode.** The view follows the mouse directly, and delaying that would only feel slow. The ghast already turns after the view. But a camera that trails a flying ghast in one mode and is rigid in the other would feel like two cameras, so the movement part applies in both. A ghast that hovers still has no movement to trail, so building from the seat is as exact as before.

### Steering

The cursor's distance from the middle of the screen sets a turning rate about the ghast's own axes. That hasn't changed, and the camera isn't part of it. So nothing can oscillate, whatever the delay.

- **The middle means "don't turn".** With the cursor there, the ghast holds its course, and the view turns on until it looks along it. In a steady turn the ghast's face is ahead of the middle, on the cursor's side.
- During a roll the screen is tilted from the ghast by up to 21 degrees, so the ghast's nose moves at that angle to the cursor's line for a moment. Turning the cursor by the same angle would fix that, but would feed the camera into the steering.

### Aiming

The cross is drawn on screen, so what it covers depends on the camera. Before, `FlightAim` worked out where the camera would be from the ghast's attitude. That no longer holds, and was already up to a tick ahead of the picture.

Now `FlightAim` takes the real camera of the last frame, and follows its line of sight through the cross to a point in the world. That is what the player saw when they pressed the key, and it stays the same point while the ghast moves on. Shots, locks, clicks, attacks and used items all go there, in hover mode too. The pilot's look turns to the cross once the camera is in place for a frame, and again as a tick starts, because the ghast has moved since.

### Zoom

`flight.CameraZoom` keeps a factor that the wheel multiplies. Equal scrolls change the distance in equal proportion, parts of a notch count, and scrolling back undoes them. It stops where the camera would pass 64 blocks, so scrolling back always shows at once.

`PilotFraming.zoomed` moves the camera along its line to the pilot. The pilot stays at the same place on screen, and the middle stays free at every zoom. From nearer, the ends of the build and then the ghast's lower part leave the screen. The camera goes there with the easing it already had for builds, two thirds of the way in a fifth of a second.

The factor stays until the game closes. While looking round at the ghast in hover mode it applies too, which makes squares larger for building.

### Vanilla and Fabric first

Project Rule 10 asks to use their code where possible, for compatibility with other mods, and to say where that didn't work.

| Need | Vanilla or Fabric | Used? |
| --- | --- | --- |
| Distance and walls | The `camera_distance` attribute and `Camera.getMaxZoom` | Yes. The mount's distance is the least the automatic camera uses, and vanilla's wall check still has the last word. |
| Keys | Fabric's `KeyMappingHelper` and key contexts | Yes |
| Wheel settings | Vanilla's sensitivity and discrete scrolling options | Yes. The mod reads the wheel after they apply. |
| Scrolling in game | Fabric's `ClientHotbarScrollEvents.ALLOW` | **No.** It fires only once vanilla has added up a whole step, so a trackpad would zoom in jumps. The mod keeps its existing hook, one call earlier. When the camera takes a scroll no item changes, so the event doesn't fire either. |
| Damping | `SmoothDouble`, from vanilla's cinematic camera | **No.** It adds up frames, so it depends on the frame rate and has no value for a moment within a tick, which aiming needs. |
| Moving the camera | Fabric has no event for it | The existing `CameraMixin`. This adds one small hook at its end, which turns the pilot's look to the cross. |

## Options considered

- **A spring with momentum** (critically damped). It starts more gently. But the ghast already eases into its turns, so it would only add delay between the mouse and the view.
- **The view stays on the ghast and only the camera's place trails.** Aiming needs no change, but the ghast slides without ever turning, so it still looks like a model.
- **The camera follows the cursor** and the ghast turns after it, as War Thunder does. The cursor here sets a turning rate rather than a direction, so this would replace the steering.
- **Widening the field of view on a boost,** as No Man's Sky does. It would change the framing and what the cross covers, and Minecraft has its own field of view effects. Pulling back shows speed without it.
- **Leaning the ghast into turns.** It would show an attitude the ghast doesn't have, with its shields and mouth elsewhere.
- **Working it out each tick and blending frames.** Simple, but the camera's speed would change abruptly 20 times a second.

## Verification

- **JUnit:**
  - `CameraLagTest`: the gap behind a steady movement, catching up without swinging past, the same path at 30, 60, 144 and 240 frames a second, no jumps in speed, and the limit;
  - `ChaseMotionTest`, which flies `FlightModel`: which way and how far the ghast moves and turns in yaw, pitch, roll and boosted turns, coming to rest, staying on screen through 20 seconds of wild flight, and teleports;
  - `CameraZoomTest` and `PilotFramingTest`: limits, parts of a notch, and the free middle at every zoom.
- **Client game test** (`GhastCameraMotionClientGameTest`), with real keys, mouse and wheel, measured through the game's own projection:

| At 70 degrees, 854x480 | Ghast on screen, from where it rests |
| --- | --- |
| Hard right turn, 16 ticks | 13 degrees into the turn, and 15% of half the screen's height to the right |
| Climb, 12 ticks | 11 degrees nose up, 11% higher |
| Dive, 10 ticks | 13 degrees nose down, 13% lower |
| Roll, 14 ticks | 19 degrees ahead of the view |
| Boost, 30 ticks | Camera 3.9 blocks further back |
| Boosted left turn, 16 ticks | 12 degrees and 11% into the turn |

  - After each one it was back at rest, and leaving fly mode in a turn moved the camera at most 0.3 blocks and 6 degrees a tick.
  - Four shots during turns, with the view 4 to 12 degrees behind, passed 0.03 to 0.08 blocks from what the cross covered in the last frame. The aim was also compared with the picture on every tick. A shot from a moving, hovering ghast passed within 0.07.
  - Zooming in both modes to both limits (6.9 and 49 blocks back), by a notch and by twentieths of one. Left Alt in both modes, first person, the front view, on foot, the next ride, and both options off.
- **Screenshots** of each manoeuvre at several moments. They led to two changes. Delays of 4 ticks and a swing of 60% hid most of the shift, so turns got 5 ticks and half. Boosted turns barely moved the ghast, so trailing across the screen now counts half.
- The earlier camera, flight, hover, rocket and rider controls tests pass. Two needed changes: the camera's usual place is now checked after a turn instead of during it, and the locking test sets first person itself, because from behind plain scrolling zooms.

## Limits

- **How it feels needs a person.** The numbers come from pictures and measurements.
- While a fast turn lasts, large builds move further on screen than the bare ghast, and their far ends can leave it for a moment.
- After a hard turn, the view turns on by up to 15 degrees once the cursor is back in the middle.
- Close to a wall, the camera has little room behind but still moves sideways, so a turn shifts the ghast further on screen.
- The trailing needs both the ghast and the pilot on this client. Passengers keep vanilla's camera.
- A sudden change of the ghast's speed from outside, such as a collision, shows as a quick but smooth move.
- Other camera mods are untested. `pilotCamera` turns this off for them.

To adjust the feel, change `TURN_TICKS`, `TRAIL_TICKS` and `SWING` in [ChaseMotion](../../src/main/java/io/github/mcchicken811/superhappyghast/flight/ChaseMotion.java).
