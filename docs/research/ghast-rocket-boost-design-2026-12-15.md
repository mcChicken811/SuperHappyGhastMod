**Created** 2026-12-15 06:05:20 UTC

**Last modified** 2026-12-16 05:20:42 UTC

# Rocket boosts for Happy Ghasts

> **Update:** a hovering ghast now [keeps its heading](rider-controls-design-2026-12-15.md#hover-steering) until its pilot moves it. A boost still goes the way the ghast faces, so a pilot who looks behind without moving boosts forward.

## Abstract

**A pilot who uses firework rockets spends five of them to boost the Happy Ghast, as a rocket boosts an elytra.** In hover mode the boost goes where the pilot's keys and look point, flattened onto the ghast's left and right faces. In fly mode it adds speed straight ahead and leaves turning alone. Four 3D rockets appear on the ghast's sides, point along the boost and spray firework sparks behind them. The direction is set when the boost starts and doesn't change.

Boosting needs item use, which fly mode used to block. The pilot can now do everything with items in fly mode, aimed through the cross. Only their view stays fixed to the ghast.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Trigger | The pilot uses firework rockets, in either mode | Owner |
| Cost | Five rockets. With fewer in the hand, no boost. | Owner |
| Hover mode direction | The pilot's keys and look, projected onto the left and right faces. The first versions used the ghast's actual movement, which its momentum could bend. | Owner |
| Fly mode direction | Always ahead. It adds speed, not turning. | Owner |
| Rockets | 3D models on the left and right faces, pointing along the boost, with sparks behind | Owner |
| Items in fly mode | Allowed for the pilot, in the direction of the cross. Passengers use items as usual. | Owner |
| Number and place | Four. Each side face has one at its top back and one in the middle of the harness's panel, clear of the shields. (The first version had them at the top and bottom of each side.) | Owner |
| Size | 40% smaller than the first version: about one and a half blocks long | Owner |
| Model | Close to a 3D version of vanilla's rocket ([research](minecraft-3d-rocket-model-2026-12-15.md)) | Owner |
| Showing and hiding | At once, without growing or shrinking | Owner |
| Duration | 1.5 seconds for the simplest rockets and half a second more per extra gunpowder | **My choice** |
| Speed | Hover mode about 26 blocks a second. Fly mode adds 24 to the current speed. | **My choice** |
| No keys, or only sideways ones | Boosts where the pilot looks, up or down included | **My choice** |
| Turning during a boost | None. The boost's first direction decides the rockets' direction, whatever the pilot does next. | Owner |
| When the ghast itself turns | The rockets are fixed to it, so they and the push turn with it | **My choice** |
| Repeated use | Rockets do nothing during a boost, so holding the use key doesn't waste them | **My choice** |
| Creative mode | Takes no rockets, but still needs five in the hand | **My choice** |
| Other keys in fly mode | Attacking, dropping, switching items and the equipment screen are allowed too, since only the view was meant to be locked. Scrolling still resizes the circle, so items are switched with the number keys. | **My choice** |

## How it works

- **Starting.** `GhastRockets.use` runs from Fabric's item, block and entity use callbacks on both sides, so a pilot aiming at a block boosts instead of launching a rocket there. The pilot's client starts the boost at once. The server takes the rockets, plays the launch sound and sets the `BOOST` attachment for the other players, which is synced but not saved.
- **Direction.** One angle describes it, because the rockets turn only in the plane of the side faces. It is worked out once, when the boost starts, by `RocketBoost.angleFor`. This combines the forward, back, ascend and descend keys with the pilot's look as vanilla does for a hovering ghast's movement, and leaves out the sideways part, which is the projection. The pilot's client works it out and sends it in `AimRocketsPayload` just before it uses the rockets, because the server doesn't know about the descend key. A boost started in fly mode has angle 0. The angle belongs to the ghast's frame, so it stays the same if the pilot switches modes.
- **Pushing.** The pilot's client moves the ghast, so it adds the push:
  - in hover mode with the same formula vanilla uses for an elytra rocket, before vanilla's own movement;
  - in fly mode as extra speed along the rockets in `FlightModel.velocity`, which turning doesn't use.
- **Timing.** Every client counts a boost's ticks itself, for both the push and the rockets. It never compares the server's start time with its own clock, because the two drift apart while a server lags.
- **Repeated use.** The pilot's client refuses a new boost while one burns, by its own count. The server accepts the next one even if it is still counting the last, since it may be running late. It only drops a request within 3 ticks of the last boost's start, as a duplicate.
- **Drawing.** `GhastRocketsClient` builds the model from five boxes with an original texture and draws it in a render layer, so the rockets tilt with the ghast. They are drawn exactly while the boost lasts. Each client sprays the sparks itself, from the end of each fuse.
- **Using items through the cross.** Every frame in fly mode, the pilot's look is turned to the cross, while the camera keeps its own rotation. Vanilla then aims everything with that look: throwing, bows, blocks, food and attacks. `EntityMixin` also puts the pilot's eyes where the tilted camera is, on both sides, so reach matches the view.
- **Side effects handled.** Shots with nothing to hit used the pilot's look for straight ahead, and now use the ghast's face. On returning to hover mode the pilot looks ahead again, so the ghast doesn't swing toward the cursor.

## Options considered

- **A separate boost key.** It would avoid item use, but the request was to use rockets like on an elytra.
- **Vanilla's rocket entity.** It is drawn as a flat sprite and flies on its own, so it can't be mounted or turned.
- **Waiting for the server to start the boost.** The first version did. See the bug below.
- **Sending the aim with each item use.** Every kind of use would need its own handling. Turning the player's look covers them all, including items from other mods.

## Verification

- **JUnit** (4 tests) covers durations, the direction for keys and looks, and rockets adding speed without turning.
- **Server game tests** (`GhastRocketsGameTest`, 4 tests) cover the cost, passengers, taking the pilot's direction in spite of the ghast's drift, keeping it during a boost, pointing ahead in fly mode, burning out, and ending when the pilot leaves.
- **Client game test** (`GhastRocketsClientGameTest`), with real key presses:
  - a hover boost raised the speed from 0.15 to 1.31 blocks a tick, straight ahead, and a boost while rising pushed up with the rockets upright, and kept pushing up when the pilot flew ahead instead;
  - with the ghast still drifting ahead, holding only Space boosted straight up, S while looking up boosted back and down, and no keys boosted where the pilot looked;
  - a fly mode boost went from 0.15 to 1.32, with turning unchanged at 2.18 degrees a tick;
  - an egg thrown with the cursor off to the side flew to the cross, not where the ghast faced;
  - four rockets did nothing;
  - a boost lasted as long, and the rockets showed as long, with the client's clock 40 ticks ahead of or behind the server's.

  Screenshots show the rockets from behind, in front and the side, clear of lowered and raised shields on every side.
- **Bug found by the owner: the boost sometimes didn't trigger.** Their log showed the server falling up to 26 seconds behind. The first version waited for the server and compared its clock with the client's. With the client's clock held ahead by 40 ticks, no boost happened. Held behind, the ghast was pushed but the rockets stayed hidden. Without lag, 40 of 40 presses worked. After the fix, all of those cases gave the same full boost. The owner confirmed in game that boosts now trigger reliably. They put the stalls down to the performance of their Mac, where the world has always frozen at times. Samples of the server's thread showed none of the mod's code, though none was taken during a stall.

## Limits

- **Multiplayer is untested.**
- On a ghast rolled far over, thrown items start up to 1.6 blocks to the side of the pilot's eyes, because vanilla starts them above the player's feet. Their direction is right.
- While the server lags, the sound and the rockets leaving the hand can come late, because the server does those.
- If a stalled server handles two boosts at once, it drops the second as a duplicate. The pilot still gets that boost, and keeps the five rockets.
- Other players see a boost once the server tells them. That path has no automated test.
- Rockets with firework stars don't explode or hurt anyone.
- Passengers' eyes stay above their seats, so their aim is unaffected by the tilt.
- The look's left and right don't count. If the pilot looks aside, the boost starts the way the ghast faces. It turns with the ghast only while a movement key is held.
- The server trusts the pilot's client for the push and its direction, as it does for all mount movement.
