**Created** 2026-12-15 03:32:46 UTC

**Last modified** 2026-12-15 04:55:35 UTC

# Hover and fly modes: flying a Happy Ghast like a spaceship

## Abstract

**X switches a piloted Happy Ghast between hover mode, with vanilla's controls, and fly mode, which flies it like a ship in No Man's Sky.** In fly mode the mouse drags a circular cursor away from the screen's centre, and the ghast keeps turning toward it, freely in all three axes. W and S fly forward and backward, A and D roll, and Left Shift boosts. Switching back eases the ghast to level over a second, along the shortest quaternion arc.

Only the boost uses stamina. When it runs out the boost ends and fly mode carries on. The pilot can shoot and raise shields in both modes.

The ghast's whole attitude is one quaternion per side, so it can loop and roll without gimbal lock. The seats, riders, mouth, deck chests, shields, armour and camera all follow that attitude. The pilot's client flies the ghast, as vanilla does for every ridden mount. The server checks the pilot, owns the stamina and relays the attitude to other players.

## History

Fly mode began as **flee mode**: held rather than toggled, with stamina drained by all flying and no shooting or shields. A config file could then allow shooting and scale the drain. After playing it, the owner found it too much fun to keep for escapes. They asked for two toggled modes, and for the config to go to keep things simple. None of the earlier versions was released, so nothing reads the old file or key names. The [journal](../journal.md) has both earlier versions.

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
| Config | None. The file and both options were removed. | Owner |
| Running out | The boost ends and fly mode stays on. Boosting again takes 10% stamina and a new press of the boost key. | **My choice** |
| Stamina amounts | 6 seconds of boost, 60 seconds to refill | **My choice** |
| Leaving | Z works in fly mode, which flee mode had blocked, because fly mode can stay on indefinitely | **My choice** |
| Getting off | The ghast first goes back to hover mode, levels out and stops, so the pilot ends up standing on it instead of falling | Owner |
| Passengers getting off | They leave at once and drop, even in fly mode. The flight doesn't stop for them. | Owner |
| While waiting to get off | The ghast brakes from full boost in about the time it takes to level out. X calls it off, and after 3 seconds the pilot gets off regardless. | **My choice** |
| Items and inventory | Still blocked in fly mode, because the mouse steers | **My choice**, carried over from flee mode |
| Open screens | Opening chat keeps fly mode on. The ghast stops turning and cruises until the screen closes. | **My choice** |
| Starting mode | Every ride starts in hover mode | **My choice** |
| Speeds | 3 blocks a second cruising, 10 forward, 5 backward, 24 boosted (12 backward). The boost alone flies forward. They scale with the ghast's flying speed attribute. | **My choice** |
| Turn rates | Up to 60° a second in pitch and yaw and 90° in roll, easing in and out | **My choice** |
| Cursor | Stays where it is left, limited to a circle, with a small dead zone for flying straight | **My choice** |
| Aim | A shot goes to the block under the cursor, or the way the ghast faces if there is none | Owner |
| Aim in third person | What the cursor covers on screen, although the camera is behind the ghast. The front view faces the pilot, so there it aims as in first person. | **My choice** |
| Boost key | Its own key, Left Shift by default, so descend can be rebound separately | **My choice** |
| View | Fixed to the ghast like a cockpit, so the horizon rolls. Passengers keep their own upright view. | **My choice** |
| Heading on levelling out | The way the ghast was flying, so an upside-down ghast rolls upright instead of turning back | **My choice** |
| Suffocation | Riders take no damage from being inside blocks while the ghast is tilted, because their seats swing outside its hitbox | **My choice** |

## Options considered

- **Euler angles for pitch and roll.** They lock up when the nose points straight up or down, and they don't blend smoothly. A quaternion has neither problem.
- **Flying on the server.** Every turn would lag by a round trip, and vanilla already lets the pilot's client move the mount. The server would have to fight that.
- **Syncing the levelling-out animation.** Each side instead eases from its own current attitude when fly mode ends. Nothing jumps, whatever the network delay.

## How it works

- **`FlightModel`** is the flight model, in plain Java. It turns the attitude about the body's own axes and eases the velocity toward the wanted speed along the face.
- **`FlightCursor`** holds the cursor and the target the mouse drags, and moves the cursor toward the target every frame. It turns the cursor's offset into pitch and yaw input.
- **`FlightStamina`** stores a level and the time it was measured. The refill is worked out from the time passed, so only boosting needs updates. It is saved in the `STAMINA` attachment.
- **`FlightAttitude`** is each side's attitude for one ghast, held by `HappyGhastMixin`. After fly mode it keeps the tilt relative to the yaw and slerps that tilt to level over 20 ticks, so hover controls work at once.
- **`GhastFlight`** runs the server. It accepts `FlyPayload` from the front rider of a harnessed adult ghast and syncs the attitude in the `ATTITUDE` attachment. It drains stamina on each tick the pilot's client reports a boost. Fly mode ends when the pilot leaves, or after 20 ticks without word from the client.
- **`GhastFrame`** uses the full attitude about the body's centre. The mouth, deck and shield coverage all go through it, and the seats turn the same way. A shield on a rolled ghast therefore covers the side it is drawn on.
- **On the client:**
  - `FlightControls` handles the keys and cursor and flies the ghast in place of vanilla's steering. It predicts the stamina during a boost, then goes back to the server's value;
  - `FlightCamera` gives the camera the ghast's attitude, and eases in and out;
  - `FlightCrosshair` draws the cursor;
  - `FlightTilt` tilts the drawn ghast about its centre and each rider about their feet.
- **Aiming.** Where the cursor points depends on the field of view and the camera, which only the client knows.
  - `FlightAim` turns the cursor's place on screen into a direction from the pilot's eyes and sends it with the shot. In third person it first finds what the cursor covers from the camera, because the camera sits behind the eyes.
  - The server casts that ray from the pilot's tilted eyes, with the same 128-block search as a hover mode shot. It aims the mouth at the block it finds, or along the ghast's face.
- **Shot speed.** In fly mode a shot also carries the ghast's speed, and more at an angle, so it keeps pace along the ghast's path. Fireballs start almost still and take about a second to outpace a boost, so without this the ghast could overtake its own shot and be hit from behind.
- **Leaving.** The pilot's client moves the ghast, so it also does the waiting. `FlightControls` ends fly mode, slows the ghast by 18% a tick in place of vanilla's movement, and sends the leave request once the ghast is upright and slower than 0.02 blocks a tick. Vanilla then holds the empty ghast still while a player stands on it.
- **Blocking.** The client drops presses of every blocked key, so they don't act after switching back. The server also refuses item use, attacks and the equipment screen from a pilot in fly mode.

## Verification

- **JUnit** (20 tests) covers turn directions, a full loop through upside down, speeds, the return to level, the boost's drain and refill, the cursor's damping and limits, and the direction it points in.
- **Server game tests** (`GhastFlightGameTest`, 11 tests) cover:
  - the seat, mouth and frame on a rolled ghast, and levelling out;
  - who can switch modes, and broken requests;
  - stamina used only by boosting, and fly mode outlasting it;
  - shooting, shields and blocked items, with the shot's carried speed and tilted aim;
  - shots to a block under the cursor, straight ahead without one, and keeping pace at an angle;
  - a left shield deflecting an arrow from straight above on a ghast rolled right;
  - passing through a ghast in fly mode;
  - hovering again when the pilot leaves or goes quiet.
- **Client game test** (`GhastFlightClientGameTest`), with real keys and mouse movement:
  - X toggled both ways, and fly mode stayed on without holding it;
  - cruise, thrust and boost reached 0.14, 0.49 and 1.15 blocks a tick, and only the boost used stamina;
  - a shot fired at full boost stayed ahead of the ghast;
  - B raised the shields, and E and Q did nothing;
  - the cursor turned the ghast and D rolled it on both sides;
  - chat kept fly mode on and the ghast straight;
  - running out of stamina slowed the ghast to thrust speed, with Shift still held;
  - Z on a fast, rolled ghast dismounted the pilot 23 ticks later, with no tilt and almost no speed, and two seconds later they still stood on top. X called it off.

  Screenshots show the cursor and line, both bars, the rolled horizon in all three views, and the ghast halfway back to level.
- **Aiming client game test** (`GhastFlightAimClientGameTest`) projects the aimed block back through the game's own camera. It landed within 0.2% of half the screen's height from the circle's centre, in first person and from behind. A real shot passed 0.7 blocks from that point, 26° off the screen's centre. With only sky under the cursor, the shot followed the ghast's face.

## Limits

- **Multiplayer is untested.** Nobody has yet seen another player's ghast in fly mode. Other clients smooth the attitude they receive, and that path has no automated test.
- A pilot removed by anything other than the leave key, such as a command, gets off at once and can fall.
- The hitbox stays an upright 4-block cube. A tilted ghast's corners and riders can pass into walls.
- Passengers' eyes stay above their seat in the world, so on an upside-down ghast they look out from inside its body.
- The camera rolls with the ghast, which may cause motion sickness. There is no option to turn that off.
- The server trusts the client's attitude, movement and boost, as vanilla trusts it to move mounts. A modified client could boost without stamina.
- Where the cursor covers a nearby block that the mouth can't reach in a straight line, the shot hits whatever is in between, as in hover mode.
- Only blocks count as a target. A shot at a mob against the sky goes straight ahead, as hover mode also ignores mobs.
- The stamina bar shows only in fly mode, and gives way to the charge bar during a shot.
- Speeds, stamina and cursor damping have not been tuned by play testing.
