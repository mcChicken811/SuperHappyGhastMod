**Created** 2026-12-15 03:32:46 UTC

**Last modified** 2026-12-16 17:43:38 UTC

# Hover and fly modes: flying a Happy Ghast like a spaceship

> **Update:** later changes affect hover mode and the view. A hovering ghast turns toward its pilot's look [only while they move it](rider-controls-design-2026-12-15.md#hover-steering). Piloting switches to third person with [a camera that fits the ghast and its build](pilot-camera-design-2026-12-15.md). The controls of fly mode are unchanged.
>
> In that view the camera no longer stays fixed to the ghast. It [trails the ghast's turns and movement](flight-camera-dynamics-design-2026-12-16.md), scrolling zooms, and the circle is resized with Left Alt held. An option turns the trailing off. First person is still a cockpit.

## Abstract

**X switches a piloted Happy Ghast between hover mode, with vanilla's controls, and fly mode, which flies it like a ship in No Man's Sky.** In fly mode the mouse drags a circular cursor away from the screen's centre, and the ghast keeps turning toward it, freely in all three axes. W and S fly forward and backward, A and D roll, and Left Shift boosts. Switching back eases the ghast to level over a second, along the shortest quaternion arc.

Only the boost uses stamina. When it runs out the boost ends and fly mode carries on. The pilot can shoot and raise shields in both modes.

The ghast's whole attitude is one quaternion per side, so it can loop and roll without gimbal lock. The seats, riders, mouth, deck chests, shields, armour and camera all follow that attitude. The pilot's client flies the ghast, as vanilla does for every ridden mount. The server checks the pilot, owns the stamina and relays the attitude to other players.

## History

Fly mode began as **flee mode**: held rather than toggled, with stamina drained by all flying and no shooting or shields. A config file could then allow shooting and scale the drain. After playing it, the owner found it too much fun to keep for escapes. They asked for two toggled modes, and for the config to go to keep things simple. None of the earlier versions was released, so nothing uses the old options or key names. The later auto-aim option reuses the file name, and ignores old options still in the file. The [journal](../journal.md) has both earlier versions.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Modes | Hover has the normal controls, fly the spaceship controls. X toggles them, rebindable. | Owner |
| Steering | A cursor dragged off centre turns the ghast, drawn as a circle with a thin line to the centre | Owner |
| Cursor damping | The cursor follows the mouse as if on a spring, like No Man's Sky's ([research](no-mans-sky-mouse-flight-2026-12-15.md)) | Owner |
| Damping strength | Soft for small gaps and firm for large ones, without overshoot. The game's own values aren't public. | **My choice** |
| Speed | Slow cruise by default. W and S fly forward and backward, and Shift boosts. | Owner |
| A and D | Roll left and right, as [No Man's Sky's PC controls](https://www.shacknews.com/article/106408/pc-keyboard-controls-and-key-bindings---no-mans-sky-next) do | Owner, from the game's controls |
| Back to hover | A smooth quaternion turn back to upright | Owner |
| Stamina | Only boosting drains it. It refills slowly and is kept between uses. Its bar takes the charge bar's place. | Owner |
| Shooting and shields | Both work in fly mode | Owner |
| Standing | Nobody can stand on a ghast in fly mode | Owner |
| Server config | None. The earlier file and both its options were removed. | Owner |
| Auto-aim option | Mob locking is off by default, because the owner found it distracting. A config option turns it on. When off, the cross stays in the centre. | Owner |
| Where the option lives | In the player's own file, read again on entering fly mode. It is a preference, so nothing is synced. | **My choice** |
| Running out | The boost ends and fly mode stays on. Boosting again takes 10% stamina and a new press of the boost key. | **My choice** |
| Stamina amounts | 6 seconds of boost, 60 seconds to refill | **My choice** |
| Leaving | Z works in fly mode, which flee mode had blocked, because fly mode can stay on indefinitely | **My choice** |
| Getting off | The ghast first goes back to hover mode, levels out and stops, so the pilot ends up standing on it instead of falling | Owner |
| Passengers getting off | They leave at once and drop, even in fly mode. The flight doesn't stop for them. | Owner |
| While waiting to get off | The ghast brakes from full boost in about the time it takes to level out. X calls it off, and after 3 seconds the pilot gets off regardless. | **My choice** |
| Items and inventory | Allowed in fly mode, aimed through the cross. They were blocked until [rocket boosts](ghast-rocket-boost-design-2026-12-15.md) needed them. | Owner |
| Open screens | Opening chat keeps fly mode on. The ghast stops turning and cruises until the screen closes. | **My choice** |
| Starting mode | Every ride starts in hover mode | **My choice** |
| Speeds | 3 blocks a second cruising, 10 forward, 5 backward, 24 boosted (12 backward). The boost alone flies forward. They scale with the ghast's flying speed attribute. | **My choice** |
| Turn rates | Up to 60° a second in pitch and yaw and 90° in roll, easing in and out | **My choice** |
| Cursor | Stays where it is left, limited to a circle, with a small dead zone for flying straight | **My choice** |
| Aim | A shot goes to the block under the cursor, or the way the ghast faces if there is none | Owner |
| Target ring | A second circle around the cursor shows that the aim has something to hit | Owner |
| Colour | The circles, the line and the cross invert the colours behind them instead of being white, without the dark edge | Owner |
| Line option | `cursorLine` shows the line to the centre. It is off by default. | Owner, 2026-12-16 |
| Where lines meet or cross | They count as one shape, so a crossing looks like any other part of the line | **My choice** |
| Line thickness | Whole pixels of the window, the nearest to 0.75 GUI pixels and at least 1, so it is the same all the way round | **My choice** |
| Locking onto mobs | A cross, at the circle's centre by default, locks onto hostile mobs in the circle, and shots fly to them | Owner |
| Moving mobs | The lock aims ahead of them | Owner |
| Sway | A random distortion of the locked cross, to weaken the lock. It shrinks while the aim holds and starts over when it ends. | Owner |
| Sway amounts | Up to 80% of the circle's radius at first, gone after 2 seconds. A larger circle therefore locks more easily but is less accurate at first. | **My choice** |
| What counts as hostile | Vanilla's `Enemy` marker, which includes endermen and zombified piglins even when calm | **My choice** |
| Circle size | Scrolling resizes it within limits, by steps in proportion to the square root of its radius | Owner |
| Size limits | 2.5% to 20% of the screen's height, starting at 4.5%. About 12 notches from the default to the largest, and 3 to the smallest. | **My choice** |
| Which mob | The one nearest the circle's centre, kept until it is 25% past the edge, so the lock doesn't flicker | **My choice** |
| Aim in third person | What the cursor covers on screen, although the camera is behind the ghast. The front view faces the pilot, so there it aims as in first person. | **My choice** |
| Boost key | Its own key, Left Shift by default, so descend can be rebound separately | **My choice** |
| Ascending and descending | They work in fly mode too, along the ghast's own up and down, so they swap in the world when it is upside down | Owner |
| Their speed | Always 20% faster than in hover mode, whatever the boost or anything else does | Owner |
| Their keys | Jump, and a separate descend key for fly mode, Left Ctrl by default, because the boost has Left Shift | Owner, from an offered option |
| View | Fixed to the ghast like a cockpit, so the horizon rolls. Passengers keep their own upright view. | **My choice** |
| Heading on levelling out | The way the ghast was flying, so an upside-down ghast rolls upright instead of turning back | **My choice** |
| Suffocation | Riders take no damage from being inside blocks while the ghast is tilted, because their seats swing outside its hitbox | **My choice** |

## Options considered

- **Euler angles for pitch and roll.** They lock up when the nose points straight up or down, and they don't blend smoothly. A quaternion has neither problem.
- **Flying on the server.** Every turn would lag by a round trip, and vanilla already lets the pilot's client move the mount. The server would have to fight that.
- **Syncing the levelling-out animation.** Each side instead eases from its own current attitude when fly mode ends. Nothing jumps, whatever the network delay.
- **Inverting with a shape drawn by the graphics card.** The circle used to be made of up to 96 short rectangles that overlap at their corners, and an overlap inverted twice shows as a dot. A ring with shared corners fixes the circle, but not the places where the line, the cross and the rings cross each other.
- **Vanilla's own drawing methods.** `GuiGraphicsExtractor` inverts rectangles with `fill` and sprites with `blitSprite`.
  - A sprite can't keep its line thickness while the circle is resized.
  - A `fill` for each row of pixels would need up to about 1,700 at 1080p. Vanilla compares each new one with those before it, and puts it a layer higher if their bounds touch, which they do here because bounds are whole GUI pixels.

## How it works

- **`FlightModel`** is the flight model, in plain Java. It turns the attitude about the body's own axes and eases the velocity toward the wanted speed along the face and along the body's own up direction. `riseSpeed` works out the hover mode speed from vanilla's formula and the ghast's flying speed, so the 20% holds for ghasts with another flying speed.
- **`FlightCursor`** holds the cursor and the target the mouse drags, and moves the cursor toward the target every frame. It turns the cursor's offset into pitch and yaw input.
- **`FlightStamina`** stores a level and the time it was measured. The refill is worked out from the time passed, so only boosting needs updates. It is saved in the `STAMINA` attachment.
- **`FlightAttitude`** is each side's attitude for one ghast, held by `HappyGhastMixin`. After fly mode it keeps the tilt relative to the yaw and slerps that tilt to level over 20 ticks, so hover controls work at once.
- **`GhastFlight`** runs the server. It accepts `FlyPayload` from the front rider of a harnessed adult ghast and syncs the attitude in the `ATTITUDE` attachment. It drains stamina on each tick the pilot's client reports a boost. Fly mode ends when the pilot leaves, or after 20 ticks without word from the client.
- **`GhastFrame`** uses the full attitude about the body's centre. The mouth, deck and shield coverage all go through it, and the seats turn the same way. A shield on a rolled ghast therefore covers the side it is drawn on.
- **On the client:**
  - `FlightControls` handles the keys and cursor and flies the ghast in place of vanilla's steering. It predicts the stamina during a boost, then goes back to the server's value;
  - `FlightCamera` gives the camera the ghast's attitude, and eases in and out;
  - `FlightCrosshair` draws the cursor ([details](#the-crosshairs-colours));
  - `FlightTilt` tilts the drawn ghast about its centre and each rider about their feet.
- **Aiming.** Where the cursor points depends on the field of view and the camera, which only the client knows.
  - `FlightAim` turns the cursor's place on screen into a direction from the pilot's eyes and sends it with the shot. In third person it first finds what the cursor covers from the camera, because the camera sits behind the eyes.
  - The server casts that ray from the pilot's tilted eyes, with the same 128-block search as a hover mode shot. It aims the mouth at the block it finds, or along the ghast's face.
- **Auto-aim option.** `client.ClientConfig` reads `autoAim` from `config/superhappyghast.json`. It adds the option to a file that lacks it and keeps everything else, such as the options of the earlier server config.
- **Locking.** With auto-aim on, `FlightAim` looks for a mob every tick, by projecting each one through the camera and comparing it with the `AimCircle`. It must be within 128 blocks and not behind blocks. The shot request carries the mob's ID and the aim's offset from the middle of the mob. The server checks again that it is a lockable mob, in range, ahead of the ghast and in the open, and otherwise aims through the cursor. It adds the offset to the mob's position on the server.
- **Aiming ahead.** `ShotFlight` has the formula for how far a fireball gets in a given time, including the speed carried from the ghast, and searches for the time when it reaches the moving mob. All three forms' projectiles fly alike. `FlightAim` estimates the mob's velocity from how far it moves each tick on the client, averaged over a few ticks to even out hops.
- **Sway.** `AimSway` drifts between random points in a circle that shrinks with time. It is measured on screen, so it covers more blocks at a distance. The client works it out because the cross must show it.
- **Circle size.** `AimCircle` changes the square root of the radius evenly with the scroll, which makes the radius grow in proportion to its square root. Scrolling back restores the size. Scrolling is read before vanilla rounds it, so trackpads are smooth, and sideways scrolling counts too, because macOS turns the wheel sideways while Shift is held.
- **Shot speed.** In fly mode a shot also carries the ghast's speed, and more at an angle, so it keeps pace along the ghast's path. Fireballs start almost still and take about a second to outpace a boost, so without this the ghast could overtake its own shot and be hit from behind.
- **Leaving.** The pilot's client moves the ghast, so it also does the waiting. `FlightControls` ends fly mode, slows the ghast by 18% a tick in place of vanilla's movement, and sends the leave request once the ghast is upright and slower than 0.02 blocks a tick. Vanilla then holds the empty ghast still while a player stands on it.
- **Ropes.** Vanilla places a hanging boat's four ropes by the ghast's yaw alone, once when drawing them and once when pulling the boat. `EntityRendererMixin` and `LeashableMixin` replace those two turns with the body's rotation from `GhastFrame`. As in vanilla, the ropes are drawn to the lower corners while the pull comes from points at mid-height.
- **Items.** The pilot's look follows the cross, so items, reach and attacks aim there while the camera stays fixed to the ghast. The [rocket boost report](ghast-rocket-boost-design-2026-12-15.md) explains how.

### The crosshair's colours

Vanilla's crosshair is drawn with a blend that turns each colour into its opposite. Drawing on a pixel twice brings the first colour back, so every pixel must be drawn exactly once.

- **`CrosshairPixels`** works out which pixels of the window the rings, the line and the cross cover, row by row, and joins the pieces that overlap. No pixel can come out twice, whatever crosses what. A line is at least one pixel thick, so it has no holes either. The circle's centre moves by whole pixels, so its outline doesn't flicker as it moves.
- **`InvertedPixels`** hands all of them to the HUD as one element, with vanilla's `GuiPipeline.INVERT`. That is the same blend as `GuiPipeline.CROSSHAIR`, which needs a texture.

**What comes from vanilla and Fabric.** The pipeline, the HUD element's interface (`GuiElementRenderState`) and Fabric's `HudElementRegistry`, which puts the cursor in the crosshair's place and order. Fabric API opens `GuiGraphicsExtractor.guiRenderState` for such elements. There is no shader and no new mixin. Only choosing the pixels is our own, because vanilla has no circles or slanted lines for the HUD, and its rectangles fail for the reasons [above](#options-considered). One element with many rectangles is how vanilla draws tiled sprites, in `TiledBlitRenderState`.

## Verification

- **JUnit** covers turn directions, a full loop through upside down, speeds, rising and sinking at any attitude and speed, the return to level, the boost's drain and refill, the cursor's damping and limits, the direction it points in, the circle's growth and limits, the sway, and aiming ahead against a tick-by-tick simulation of a fireball. `CrosshairPixelsTest` adds that no pixel is drawn twice, and that rings are closed and symmetrical at any size, lines have no holes at any angle, and crossings lose nothing.
- **Server game tests** (`GhastFlightGameTest`, 13 tests) cover:
  - the seat, mouth and frame on a rolled ghast, and levelling out;
  - who can switch modes, and broken requests;
  - stamina used only by boosting, and fly mode outlasting it;
  - shooting, shields and using items, with the shot's carried speed and tilted aim;
  - shots to a locked aim with its offset, and locks the server refuses;
  - shots to a block under the cursor, straight ahead without one, and keeping pace at an angle;
  - a left shield deflecting an arrow from straight above on a ghast rolled right;
  - the ropes of a boat below, slack under a level ghast and taut under a rolled one;
  - passing through a ghast in fly mode;
  - hovering again when the pilot leaves or goes quiet.
- **Client game test** (`GhastFlightClientGameTest`), with real keys and mouse movement:
  - X toggled both ways, and fly mode stayed on without holding it;
  - cruise, thrust and boost reached 0.14, 0.49 and 1.15 blocks a tick, and only the boost used stamina;
  - a shot fired at full boost stayed ahead of the ghast;
  - Space rose at 0.090 blocks a tick in hover mode and 0.108 in fly mode, also while boosting at 1.2, Ctrl sank as fast, and on an upside-down ghast Ctrl climbed;
  - B raised the shields, Q dropped an item and E opened the equipment screen;
  - the cursor turned the ghast and D rolled it on both sides;
  - chat kept fly mode on and the ghast straight;
  - running out of stamina slowed the ghast to thrust speed, with Shift still held;
  - Z on a fast, rolled ghast dismounted the pilot 23 ticks later, with no tilt and almost no speed, and two seconds later they still stood on top. X called it off.

  Screenshots show the cursor and line, both bars, the rolled horizon in all three views, and the ghast halfway back to level.
- **Aiming client game test** (`GhastFlightAimClientGameTest`) projects the aimed block back through the game's own camera. It landed within 0.2% of half the screen's height from the circle's centre, in first person and from behind. A real shot passed 0.7 blocks from that point, 26° off the screen's centre. With only sky under the cursor, the shot followed the ghast's face.
- **Locking client game test** (`GhastFlightLockClientGameTest`) first checks that a husk isn't locked with auto-aim off, and how the option is added, read and rejected. With it on, the test ignores a cow, then scrolls until a husk off to the side is inside the circle. It checks the lock in first and third person, that a wall breaks it, and that the sway shrinks and starts over. With the husk walking sideways, the aim led it by 2 blocks and a real shot hit it. It also checks both size limits. Screenshots show the single circle, the second ring, and the cross on and ahead of the husk.
- **Crosshair client game test** (`GhastFlightCrosshairClientGameTest`) draws each frame twice, with and without the HUD, and compares the pixels.
  - Every pixel of the lines is the opposite of what is behind it, to within 2 of 255, and nothing beside them changes, so there is no edge. Where lines are at least 2 pixels thick, their middle is inverted all the way along, also where they cross. At every thickness, paint poured into the circle wouldn't leak out. With the HUD hidden nothing is drawn.
  - It passed exactly on its own and with Sodium and ImmediatelyFast. With Iris and Complementary it allows differences of 40 of 255 and looks for an edge only within 12 pixels of the lines, because the shaders' smoothing changes the picture between two frames. On grey walls it then proves little.
  - It covers sky, clouds, night, six kinds of wall and dark deepslate, three circle sizes, three window sizes at each GUI scale from 1 to 3 that fits, and third person. It turns the line on for that, and then checks that without the option nothing is drawn where the line would be. A cross that a locked aim moves onto the circle is only covered by JUnit.
- **Ropes client game test** (`GhastRopesClientGameTest`) hangs a boat from the ghast. The drawn ropes ended within 0.01 blocks of its corners while hovering, rolling, on its side, upside down and levelling out. The ropes held at thrust, boost and rocket speed, with the boat at most 7 blocks from the ghast on the server. They snap at 12.

**How visible the crosshair is,** as the mean difference in brightness between the lines and what is behind them. 0% is invisible, 100% is black on white:

| Background | Plain | With Complementary shaders |
| --- | --- | --- |
| Night sky | 91% | 68% |
| Black concrete | 89% | 49% to 54% |
| Deepslate at night | 85% | 85% |
| Day sky, clouds | 58% | 47% to 55% |
| Snow | 58% | 44% to 46% |
| Moss | 36% | 12% to 14% |
| White concrete, in the shade of its side | 33% | 33% to 35% |
| Dirt | 31% | 10% to 11% |
| Stone by day | 19% | **5% to 7%** |
| Smooth stone by day | **7%** | 14% to 17% |

Differences of hue don't count here, so the blue and purple lines on dirt and moss look clearer than their numbers. With shaders, haze covered part of the walls.

## Limits

- **The crosshair is hard to see on middle grey,** as vanilla's is. The opposite of middle grey is middle grey. In the screenshots it nearly disappears on sunlit smooth stone, and on sunlit stone with Complementary. Stone without shaders is readable but faint. The owner asked for the dark edge, which would help there, to go.
- **Ropes pass through the body** when the ghast is upside down, and cross each other, because the boat still hangs below while the corners are on top.
- A hanging boat stays level and is drawn slightly behind a fast ghast, since the server moves it and the pilot's client moves the ghast. The ropes are then drawn up to about 11 blocks long.
- An animal on a single lead is still tied to a fixed point inside the ghast's body.
- Holding the default fly mode descend key, Ctrl, changes two other controls. The drop key then drops the whole stack. On a Mac, a left click counts as a right click, unless the player turns off Minecraft's own option for that in the Controls screen.
- **Multiplayer is untested.** Nobody has yet seen another player's ghast in fly mode. Other clients smooth the attitude they receive, and that path has no automated test.
- A pilot removed by anything other than the leave key, such as a command, gets off at once and can fall.
- The hitbox stays an upright 4-block cube. A tilted ghast's corners and riders can pass into walls.
- Passengers' eyes stay above their seat in the world, so on an upside-down ghast they look out from inside its body.
- The camera rolls with the ghast, which may cause motion sickness. There is no option to turn that off.
- The server trusts the client's attitude, movement and boost, as vanilla trusts it to move mounts. A modified client could boost without stamina.
- Where the cursor covers a nearby block that the mouth can't reach in a straight line, the shot hits whatever is in between, as in hover mode.
- With auto-aim off, mobs don't count as something to hit. A shot at a mob with only sky behind it goes the way the ghast faces, even with the cross on the mob.
- Aiming ahead assumes the mob keeps its course. Shots don't home in, so a mob that turns or stops can be missed, more so at a distance.
- The server trusts the client's offset up to 64 blocks, so a modified client could remove the sway.
- There is no locking in the front view, where the camera faces the pilot, or in hover mode.
- The stamina bar shows only in fly mode, and gives way to the charge bar during a shot.
- Speeds, stamina and cursor damping have not been tuned by play testing.
