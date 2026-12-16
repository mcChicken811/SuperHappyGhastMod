**Created** 2026-12-16 05:40:18 UTC

**Last modified** 2026-12-16 05:40:18 UTC

# How space games move the camera behind the ship

## Abstract

**In every game with readable evidence, the third-person camera follows the ship with a delay, so the ship turns, banks and slides on screen before the view catches up.** No Man's Sky has settings for exactly that: spring strengths, a largest lag angle for turning and another for pitch, roll amounts, and a field of view that widens with a boost. Star Fox 64 eases its camera toward a place behind the ship, and tilts it by only a fifth to a third of the ship's roll. When Empyrion fixed its camera rigidly to the ship in 2021, a player called the result "incredibly dull".

The common method is **exponential following**: each moment the camera closes a fixed share of the gap. It never overshoots, and written with an exponential it behaves the same at any frame rate. A limit keeps the ship on screen.

Where aiming is documented, **the aim is a direction of its own**, apart from the lagging camera, and the marker on screen shows where it really points.

For this mod: follow the ghast's turns and its movement with a short exponential delay, cap both, work out the aim from the camera that drew the picture, and give players a way to turn the motion off.

## What is documented

### No Man's Sky

The game's data files have been decoded by modders. They give names and types of settings, not values. These come from [`GcCameraGlobals`](https://raw.githubusercontent.com/monkeyman192/MBINCompiler/development/libMBIN/Source/NMS/Globals/GcCameraGlobals.cs), [`GcCameraFollowSettings`](https://raw.githubusercontent.com/monkeyman192/MBINCompiler/development/libMBIN/Source/NMS/GameComponents/GcCameraFollowSettings.cs) and [`GcSpaceshipGlobals`](https://raw.githubusercontent.com/monkeyman192/MBINCompiler/development/libMBIN/Source/NMS/Globals/GcSpaceshipGlobals.cs):

| Setting | Likely role (inferred from the name) |
| --- | --- |
| `ShipCamSpringStrengthMin`, `ShipCamSpringStrengthMax`, and the same pair with `Fast` | The camera follows the ship on a spring, whose strength changes |
| `ShipCamMotionTurn`, `ShipCamMotionPitch`, `ShipCamMotionInterp` | Extra camera motion while turning and pitching, eased |
| `ShipCamMotionMaxLagTurnAngle`, `ShipCamMotionMaxLagPitchAngle` | The furthest the camera falls behind, with separate limits for turning and pitch |
| `ShipCamRollAmountMin`, `ShipCamRollAmountMax`, `ShipCamRollSpeedScaler` | How much of the ship's roll the camera takes, depending on speed |
| `3rdPersonRollAngle`, `3rdPersonPitchAngle`, `3rdPersonAngleSpringTime`, with variants by ship type | How far the ship model leans in this view, and how quickly |
| `ShipFoVMin3rdPerson`, `ShipFoVMax3rdPerson`, `ShipFoVBoost`, `ShipFoVSpring` | The field of view widens with speed and the boost, on a spring |
| `BackMinDistance`, `BackMaxDistance`, `SpeedRange`, `DistSpeed`, `DistStiffness` | The distance depends on speed |
| `VelocityAnticipate`, `VelocityAnticipateSpringSpeed` | Looking ahead along the movement |

`SpaceshipFollowCam` and its siblings use the follow settings, so each kind of ship has its own camera. The [Step Modifications wiki](https://stepmodifications.org/wiki/NoMansSky:Reference_Guides/XML_Files/GcCameraFollowSettings) describes the back distances and lists the springs without explaining them.

A [mod for the game](https://www.nexusmods.com/nomanssky/mods/1216?tab=logs) advertises a third-person camera with "no camera lag". The lag is therefore real and noticeable, and some players don't want it.

### Star Fox 64

The [decompiled source](https://raw.githubusercontent.com/sonicdcer/sf64/HEAD/src/engine/fox_play.c) shows the whole method in `Camera_UpdateArwingOnRails` and `Camera_UpdateArwing360`.

- Each frame the camera's place and the point it looks at close a share of the gap to their goals. In the open levels the share settles at 0.2 for the camera's place and 1.0 sideways for the point it looks at. So the view direction stays prompt while the camera's body trails.
- On rails the camera moves only part of the way the ship moves, so the ship slides across the screen.
- The camera rolls by 0.2 (space) or 0.3 (planets) of the ship's roll.
- A somersault pulls the camera back by 200 to 500 units and follows more loosely.

The shares are per frame, so this code depends on its fixed frame rate.

### Others

| Game or engine | What it says |
| --- | --- |
| [XNA chase camera sample](https://jordonmd.blogspot.com/p/92-chase-camera.html) | "When the ship speeds away, the camera pulls back." It lags behind turns "to show a partial profile view of the ship", and compared with a fixed camera "provides a greater sense of speed, and the ship feels more natural to control". |
| [Empyrion, December 2021](https://empyriononline.com/posts/446282) | Before version 1.7 "you could see your ship turning before the camera caught up and settled". A player found the fixed view that replaced it "incredibly dull". The developers had changed it on purpose, to match first person. |
| [Star Citizen 2.6 patch notes](https://www.gosunoob.com/star-citizen/alpha-2-6-0-patch-notes/) | A chase camera from the upper rear, with adjustable lens, offset and reset. Alpha [3.8](https://robertsspaceindustries.com/spectrum/community/SC/forum/4/thread/star-citizen-alpha-3-8-0m-ptu-3879175-patch-notes) mentions "spring movement on third person camera". |
| [Space Engineers 2](https://blog.marekrosa.org/2025/04/space-engineers-2-alpha-vertical-slice/) | Ships get a vertical camera offset that keeps the crosshair and target in view, and the mouse aims at a point in space that the ship turns toward |
| [MouseFlight](https://github.com/Unity3D-Projects/MouseFlight), a Unity rig like War Thunder's ([code](https://raw.githubusercontent.com/brihernandez/MouseFlight/master/Assets/MouseFlight/Scripts/MouseFlightController.cs)) | The mouse turns an aim direction directly. The camera follows that direction with its own damping, `1 - exp(-5 × time)`, and markers show the aim and the nose separately. |
| [Unreal's spring arm](https://dev.epicgames.com/documentation/en-us/unreal-engine/python-api/class/SpringArmComponent) | Separate lag speeds for place and rotation, a largest lag distance, and smaller steps when frame rates vary |
| [Elite Dangerous](https://steamcommunity.com/app/359320/discussions/0/3976176932750530129) | A player explains that it has no third-person flight view like a combat simulator's, only a camera for pictures |

### General technique

- **Frame-rate independence.** Closing a fixed share each frame runs at a different speed at each frame rate. `1 - exp(-rate × time)` gives the same result however the time is divided ([Improved Lerp Smoothing](https://howlingmoonsoftware.com/improved-lerp-smoothing/), [Spring-It-On: The Game Developer's Spring-Roll-Call](https://theorangeduck.com/page/spring-roll-call)).
- **Critically damped springs** return as fast as possible without swinging past, and also have an exact formula ([same source](https://theorangeduck.com/page/spring-roll-call)). They keep a velocity, so they start more gently than exponential following and take longer.
- **Failures to avoid.** The camera in Star Trek Online [swung back and forth](https://forum.arcgames.com/startrekonline/discussion/1214378/high-turn-rate-causes-chase-camera-to-swing-sharply-back-and-forth) at high turn rates. Unreal users report [jitter](https://forums.unrealengine.com/questions/62723/camera-spring-arm-jitters.html) with camera lag. The MouseFlight notes trace jitter to moving the aircraft and the camera on different clocks.
- **Motion sickness.** Microsoft's [guideline 117](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117) asks for a way to turn off camera motion the player didn't ask for, and for a choice of first or third person and of camera distance.

## What is inferred or unknown

- **The values in No Man's Sky.** No published ones were found, and the roles above come from names. Whether its springs swing past their goal is unknown.
- **Everspace and Ace Combat.** The searches found nothing dependable about how their cameras move.
- **Star Citizen's spring** is named in one patch note, without details.
- **How No Man's Sky aims while its camera lags.** Not documented. Its cursor settings are described in the [mouse flight report](no-mans-sky-mouse-flight-2026-12-15.md).
- **Read only as search excerpts,** not as whole pages: the No Man's Sky mod (Nexus Mods refuses automated reading), both Star Citizen patch notes, the Elite Dangerous and Star Trek Online threads, the Unreal jitter thread and Improved Lerp Smoothing.

## What it means for this mod

1. **Follow, don't fix.** The view should trail the ghast's yaw, pitch and roll, and its position should trail the movement. The second alone gives the pull-back on a boost.
2. **Exponential following is enough.** The ghast's own turning and speed already ease in and out, so the delay adds a second, softer ease. A spring with velocity would add delay to the steering without looking different.
3. **Separate the angle shown from the shift on screen.** Star Fox 64 does it with different shares for the camera's place and the point it looks at. If only the view lags, the ghast slides and looks rigid. If the camera swings fully round the ghast, it turns on the spot.
4. **Limit both,** as No Man's Sky and Unreal do.
5. **Aim from the picture.** The cross is drawn on screen, so what it covers has to be worked out from the camera that drew it.
6. **Keep the camera out of the steering.** In this mod the cursor's offset sets a turning rate. If the camera's lag fed into that rate, the two could chase each other.
7. **Leave the field of view alone.** Minecraft already has its own field of view effects and an option for them, and the existing framing depends on the player's setting. Pulling back gives a sense of speed without it.
8. **Offer a way out,** and let the player choose the distance.
