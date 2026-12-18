**Created** 2026-12-15 00:48:54 UTC

**Last modified** 2026-12-18 00:12:38 UTC

# Descend and leave keys for Happy Ghast riders

## Abstract

**Riders now leave a Happy Ghast with a rebindable leave key (default Z), and the pilot descends with a rebindable descend key (default Left Shift).** Shift no longer dismounts, and the boarding prompt reads "Press Z to leave Happy Ghast", naming whatever key is bound. Descending is the exact mirror of vanilla's jump-to-ascend.

The design leaves vanilla alone wherever the mod isn't installed on both sides. A modded client stops sending sneak to the server while it rides a Happy Ghast on a modded server, so the server never sees the sneak that would dismount the rider. Unmodded clients and vanilla servers keep Shift-to-dismount. The leave key sends a small serverbound request, and the descend key changes the pilot's ridden input on the client, which already owns the ghast's movement.

In hover mode the ghast now keeps its heading while its pilot doesn't move it, and turns toward their look only while they do. So a pilot can look round, build and shoot any way while hovering still. See [Hover steering](#hover-steering).

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Keys | Two new rebindable keys, **Leave Happy Ghast** and **Descend Happy Ghast**. Leaving replaces Shift-to-dismount. | Owner |
| Prompt | Boarding shows "Press %s to leave Happy Ghast" with the leave key's current name | Owner |
| Descent | Mirrors Space: the same vertical input, downward | Owner |
| Defaults | Left Shift descends, as in creative flight. Z leaves, since vanilla doesn't bind Z. | Owner, from a recommended option |
| Category | Every key of the mod in its own group, **Better Happy Ghast Mod**, so they are easy to find. At first they were spread over Movement and Gameplay. | Owner |
| Seats | The leave key works from any seat. Only the pilot can descend, since only the pilot steers. | **My choice** |
| Turning while hovering | The ghast holds its heading while no movement key is pressed, and turns toward the pilot's look while one is | Owner |
| Up and down | Ascending and descending alone don't turn it, because they don't depend on the heading | **My choice** |
| Moving off | It flies along the pilot's look at once, even while it is still turning | **My choice** |
| Turning speed | Vanilla's, 8% of the way each tick, reached over the first 5 ticks | Owner (vanilla's speed), **my choice** (the start) |
| Unsupported servers | The new keys do nothing and vanilla controls apply, including Shift-to-dismount | **My choice** |
| Conflicts | Shift is not flagged in the controls screen for being bound to both descend and sneak | **My choice** |

## Options considered

- **Ignore sneak on the server.** A mixin on `Player.wantsToStopRiding` could refuse to dismount on sneak. The server can't reliably tell whether a client has the leave key, though. Fabric only tells it which channels the client can *receive*. An unmodded client would then have no way off, so this option was rejected.
- **Withhold sneak on the client (chosen).** The client already knows whether the server supports the mod: `ClientPlayNetworking.canSend(LeaveGhastPayload.TYPE)`. While that holds and the player rides a Happy Ghast, the client clears the sneak flag before sending its input. Every other combination of client and server keeps vanilla behaviour without any detection.
- **Descend on the server.** The ghast's movement is computed by its pilot's client and accepted by the server, as for all ridden mounts. A server-side change would never run, so descending is client-only and needs no packet.

## How it works

- **`LeaveGhastPayload`** (shared) is an empty serverbound request on `superhappyghast:leave_ghast`. The server calls `stopRiding` if the sender rides a Happy Ghast, as vanilla does when a rider sneaks. Riders of other vehicles are left alone.
- **`client.RiderControls`** registers both keys under a Fabric `KeyMappingContext`, `RIDING_HAPPY_GHAST`. The context is active in game while the player rides a Happy Ghast on a supporting server, and it conflicts only with itself. As a result:
  - the keys read as released everywhere else;
  - the controls screen does not flag Shift, because sneak (in the `IN_GAME` context) and descend no longer compete while riding.

  An end-of-tick listener sends the leave request when the leave key is pressed.
- **`KeyboardInputMixin`** clears the sneak flag at the end of `KeyboardInput.tick` while `RiderControls.replacesSneak` holds. The input packet to the server, and the client's own "sneaking", both see the cleared flag.
- **`HappyGhastDescendMixin`** adjusts `HappyGhast.getRiddenInput` for this client's pilot while the descend key is held. Vanilla adds 0.5 to the vertical input for a held jump, then scales the input by 3.9 × flying speed. The mixin subtracts 0.5 × 3.9 × flying speed, so holding both keys cancels out.
- **`ClientPacketListenerMixin`** wraps the `Component.translatable` call that builds "Press Shift to Dismount" in `handleSetEntityPassengersPacket`. When `RiderControls.leavePrompt` returns a prompt, that prompt replaces vanilla's text. The narrator reads the same text.

### Hover steering

Vanilla turns a ridden ghast 8% of the way to its pilot's look every tick, and moves it along its own heading. The two are never far apart there. With a held heading, the pilot may look behind and then press a key. Vanilla's movement would first fly the wrong way and swing round.

- **`flight.HoverTurn`** works out a tick's heading, and the course to move along. The course starts along the pilot's look when they press a key, and then follows the look at the same rate as the heading. So the ghast flies where they look while it is still turning. Once it has caught up, the two are the same and it steers exactly as in vanilla.
- **`client.HoverSteering`** uses the player's movement input, not the keys, so controllers and changed bindings work. `HappyGhastHoverMixin` applies it in the pilot's own client, which moves the ghast.
- **`HappyGhastFollowMixin`** keeps the server and other players' clients on the heading that the pilot's client sends. Vanilla also turns the ghast toward the pilot's look there, so the body would stand up to 14 degrees off.
- Fly mode, changing between modes, and the squared heading while someone stands on the ghast are as before.

What follows from it:

- **A shot behind** still leaves from the mouth, in front. It passes through the ghast, which vanilla's projectiles ignore at first, and flies to the crosshair. The shooting face stays in front.
- **Rocket boosts** in hover mode stay in the plane of the ghast's side faces, so a boost while looking behind goes the way the ghast faces.
- **A pilot who boards by clicking the face** looks at the ghast, so they start out looking behind. Before, the ghast turned round to their look. Now it does when they move off. The owner chose to keep it this way instead of turning the pilot to face forward.
- The pilot's drawn body turns with their look, as vanilla does for riders.

## Verification

- **Server game tests** (`GhastRiderControlsGameTest`):
  - a leave request removes a back-seat rider, then the pilot;
  - it does nothing for a player on foot;
  - it leaves a boat's rider in place.

  The full build passed with 24 server game tests, NullAway and DocLint.
- **Client game test** (`GhastRiderControlsClientGameTest`), with real key presses on a harnessed ghast:
  - the prompt reads "Press Z to leave Happy Ghast";
  - the riding context does not conflict with sneak's;
  - holding Shift never reaches the server as sneaking and doesn't dismount;
  - 30 ticks of Space raised the ghast 1.76 blocks, and 30 ticks of Shift lowered it 1.85 blocks;
  - Z dismounts on both sides.

  The screenshot shows the prompt above the hotbar. All four client tests passed.

### Hover steering tests

`HoverTurnTest` (JUnit) covers holding, the course, vanilla's steering after catching up, and the short way round. A server game test checks that the server keeps the pilot's heading. `GhastHoverClientGameTest` uses real keys in first and third person. It looks round for five seconds, rises and sinks, flies off while looking 160 degrees away, lets go, flies sideways and backward, and shoots behind. It checks body and head on the client and the server. The ghast flew at most 0.002 degrees off the look, and turned at most 11 degrees in a tick. Another player's client wasn't tested.

## Limits

- This descend key works only in hover mode. [Fly mode](ghast-flight-modes-design-2026-12-15.md), added later, has its own, Left Ctrl by default, because Left Shift is its boost key. The leave key works in both, but in fly mode the pilot gets off only once the ghast has levelled out and stopped.
- **Multiplayer and dedicated servers are untested.**
- The leave and descend keys need the mod on both sides. On a vanilla server, Shift still dismounts and descend does nothing, even if rebound.
- A modded client on an older mod version that lacks the `leave_ghast` channel falls back to vanilla, as intended. Mixed versions are still unsupported for the other features.
- While riding, Shift's other effects are gone too: the rider doesn't sneak, so sneak-plus-use actions don't apply. Vanilla's Shift dismounted the rider immediately, so riders never had those actions anyway.
- If sneak is set to **Toggle**, a sneak toggled on before boarding resumes after leaving.
- The controls screen doesn't flag a clash between a riding key and another in-game key, such as the leave key rebound to V. Fabric's contexts can't flag one in-game key and not another.
