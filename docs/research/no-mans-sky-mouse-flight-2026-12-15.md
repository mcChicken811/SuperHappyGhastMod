**Created** 2026-12-15 04:42:31 UTC

**Last modified** 2026-12-15 04:42:31 UTC

# How No Man's Sky damps its mouse flight cursor

## Abstract

**No Man's Sky appears to pull its flight crosshair after the mouse on a spring, and the spring's strength depends on how far behind the crosshair is.** The evidence is the names of settings in the game's own data files, which modders have decoded. They include a mouse smoothing mode called `Sprung`, spring strengths with a minimum and maximum gap, a dead zone, a maximum length and a response curve.

The values, and the code that uses them, are not public. The feel is therefore reproduced from the mechanism, not copied. Fly mode's circle now follows the mouse the same way: softly over small gaps and quickly over large ones. The numbers are our own and need a play test.

## What the sources show

| Source | What it says |
| --- | --- |
| [Hello Games, patch 1.37 (September 2017)](https://www.nomanssky.com/2017/09/atlas-rises-patch-1-37/) | Added "a new tethered ship control scheme for PC mouse & keyboard players" that makes the controls "cursor based" |
| [Hello Games, Outlaws update, 3.85](https://www.nomanssky.com/outlaws-update/) | "The tethered mouse flight model has been tweaked to make ship control more precise and responsive." No details. |
| [MBINCompiler, `GcPlayerGlobals`](https://raw.githubusercontent.com/monkeyman192/MBINCompiler/development/libMBIN/Source/NMS/Globals/GcPlayerGlobals.cs) | Decoded setting names (below) |
| [MBINCompiler, `GcUserSettingsData`](https://raw.githubusercontent.com/monkeyman192/MBINCompiler/development/libMBIN/Source/NMS/GameComponents/GcUserSettingsData.cs) | Player options `MouseSpringSmoothing` and `UseOldMouseFlight` |
| [PwrDown guide (January 2020)](https://www.pwrdown.com/gaming/no-mans-sky-change-ship-steering-controls-back/) | Describes a circle with a line that follows the mouse, a dead zone inside it, and "mouse movement speed differences on the inside and outside of the circle" |
| Players on Steam ([1](https://steamcommunity.com/app/275850/discussions/0/6257258483699297568/), [2](https://steamcommunity.com/app/275850/discussions/0/2254559285376009686/)) | The further the mouse is from the centre, the faster the ship turns. Two suggest a mouse smoothing setting of about 25. |

The relevant names in `GcPlayerGlobals`:

| Setting | Likely role (inferred from the name) |
| --- | --- |
| `MouseSmoothMode`: `Off` or `Sprung` | Whether the crosshair follows the mouse on a spring |
| `MouseSpringStrength`, `MouseSpringStrengthMinDelta`, `MouseSpringStrengthMaxDelta` | The spring's strength, changing between two sizes of gap. Each has two components, probably one per axis. |
| `MouseDeadZone`, `MouseMaxLength` | No turning near the centre, and the crosshair's limit |
| `MouseFlightCurve` | How the offset maps to turning |
| `MouseFlightCorrectionMultiplier`, `MouseFlightCorrectionBrakeMultiplier` | Probably extra turning or braking when steering back |
| `MouseCrosshairLineWidth`, `MouseCrosshairLineAlpha` | The line from the centre to the crosshair |

Separate spaceship settings, such as `AngularDamping` and `LowSpeedTurnDamper`, damp the ship's turning rather than the cursor.

## What is not known

- **Values.** The decoded files list names and types only. A search found no published values for the mouse settings.
- **Direction of the strength change.** The names show that it depends on the gap, not whether a larger gap makes the spring stronger. We chose stronger.
- **The exact formula,** and what changed in 3.85.
- The wiki's pages for both patches could not be opened. The official notes above were read instead.

## What fly mode does

Before this change the circle was fixed to the mouse, so hand tremor and every uneven movement went straight into steering and aim.

| | No Man's Sky | Fly mode |
| --- | --- | --- |
| Smoothing | A spring whose strength depends on the gap | The circle closes a share of the gap each moment, at 10 per second for small gaps, rising to 28 per second at 60% of the limit |
| Overshoot | Unknown | None, so the circle never swings past where it was dragged |
| Dead zone and limit | Yes | Already present |
| Response curve | Yes, shape unknown | Not added. Turning still rises evenly with the offset. |
| Ship turning | Damped | Already eased by `FlightModel` |

A small correction covers about two thirds of its distance in a tenth of a second, and a large flick over 80%. Steering, aiming and drawing all use the circle, so shots still go exactly where it is seen.

**Alternatives considered.** A true spring with momentum can swing past its target, which works against precision. Averaging recent mouse movement adds the same delay to everything, including flicks. Lowering the sensitivity alone makes small movements finer but keeps the tremor, and it slows large turns.

**To adjust the feel,** change `SOFT_FOLLOW` and `FIRM_FOLLOW` in [FlightCursor](../../src/main/java/io/github/mcchicken811/superhappyghast/flight/FlightCursor.java). Lower values feel heavier. If turning near the centre still feels too sharp, a response curve like No Man's Sky's is the next thing to try.

## Verification

JUnit tests check that the circle never jumps or overshoots, that large flicks arrive sooner than small corrections, that a trembling hand hardly moves it, and that it feels the same at 30, 60 and 240 frames a second. The client tests confirm that shots still land under the circle. Whether it feels right needs a person to fly it.
