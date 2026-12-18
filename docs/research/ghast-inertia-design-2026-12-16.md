**Created** 2026-12-16 19:36:25 UTC

**Last modified** 2026-12-18 00:20:11 UTC

# Inertia

## Abstract

**A piloted Happy Ghast now has a mass and an inertia tensor, worked out again for every block placed or broken on it.** The controls no longer set its speed and turn rate directly. They tell the ghast what to aim for, the ghast pushes, and the push accelerates its body. A heavy ghast therefore takes longer to start, stop and turn, and a long plank makes it slow about some axes and not others. It turns about the centre of mass of its body and blocks together.

**It still flies the same way.** The ghast works against its inertia with damped control, and reaches the same top speeds with any load. Without blocks it flies in fly mode exactly as before. It pushes as hard with any load, so a ghast that is four times as heavy takes four times as long to change its speed.

Blocks weigh what they do in Valkyrien Skies 2, and data packs made for it work here ([research](block-masses-2026-12-16.md)).

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Inertia | A mass and an inertia tensor, updated for every block placed or destroyed | Owner |
| Dynamics | Accelerations for position and rotation, in the attitude's quaternion form, with the controls going through them | Owner |
| Control | Damping or a controller, so that the controls still mean roughly the same | Owner |
| Block masses | A map that other mods use, for consistency | Owner |
| Which map | Valkyrien Skies 2's values and file format | **My choice**, after research |
| The ghast's mass | 32,000 kg: 64 blocks of wool, at 500 each | **My choice** |
| How hard it pushes | As hard with any load, so the more it carries, the harder it is to move. At first it pushed harder with more. | Owner |
| What it turns about | Its centre of mass, so that the dynamics follow real physics. At first it was the middle of its body. | Owner |
| Where it pushes | Through the centre of mass, so that speeding up doesn't turn it | **My choice** |
| Modes | Hover and fly mode, rockets, levelling out, and stopping to let the pilot off | **My choice** |
| Hovering turn | The ghast now slows its turn down when the pilot lets go, instead of stopping dead. Without blocks it runs on by a few degrees. | **My choice** |
| Without a pilot | The ghast floats as in vanilla | **My choice** |
| What doesn't count | Riders, armour, shields and what is in chests | **My choice** |

## How it works

### Mass

`BlockMasses` reads what blocks weigh from data packs. `DeckBlocks.mass` adds the blocks up whenever one has changed, or the data packs were reloaded:

- The mass *m* is the sum.
- The centre of mass **c** is measured from the middle of the body, in the ghast's own frame.
- The tensor **I** is about the centre of mass. The ghast is an even cube 4 blocks wide. Each block is a cube one block wide, with its offset counted by the parallel axis theorem. `BodyMass` adds them up about the middle of the body, where that is simple, and `BodyMass.tensor` moves the result to the centre of mass by the same theorem.

Only the server has the data packs. `GhastInertia` puts the result in an attachment, `BODY_MASS`, which is synced to every client, because each client moves the ghast its player pilots. There are at most 50 blocks, so it adds them all up again rather than adjusting the last result.

### Dynamics

**Update of 2026-12-18.** The equations and timing examples below describe the original controller. The [current torque calculation](single-ghast-torque-design-2026-12-17.md) replaces the bare moment in the turn controller with a matrix. When a load moves the centre of mass, the ghast turns more readily than the original figures below suggest.

`Handling` has two halves.

**The ghast's effort.** The controls give a wanted velocity **v***w* and turn rate **ω***w*. The ghast pushes in proportion to what is missing:

- Force **F** = *k* · *m*₀ · (**v***w* − **v**)
- Torque **τ** = *k* · *I*₀ · (**ω***w* − **ω**) + **ω** × (**I** **ω**)

*k* is the response that the mod had before: 0.12 a tick for speed and 0.25 for turning. *m*₀ and *I*₀ are a bare ghast's mass and moment. The last part holds against the tumbling of a lopsided body, so that the controls keep their meaning.

**The body.** The force and torque move it by Newton's and Euler's equations:

- Δ**v** = **F** / *m*
- Δ**ω** = **I**⁻¹ (**τ** − **ω** × (**I** **ω**))

The attitude's quaternion **q** then turns by **ω**.

**v** is the velocity of the centre of mass, and the ghast turns about that. So the middle of its body, which is where the game keeps the ghast, moves by **v** and also swings round: by **q** **c** before the turn minus **q** **c** after it. Between ticks the ghast's movement in the game is **v** alone. Where a block in the way stops the body along an axis, it stops **v** along it too.

When a block is placed or broken, **c** jumps. **v** changes by **ω** × the jump, so the body goes on as it was.

This is proportional control of the speed, which is also its damping: when the controls ask for nothing, the push is against the movement. It needs no integral part, because nothing pulls the ghast away for good. It can't swing past the wanted speed, since it never makes up more than a quarter of the gap in a tick.

**How much slower.** The push is no stronger with a load, so the ghast needs as many times longer as it is heavier, or as its moment of inertia is larger. A moment grows with the square of the distance, so blocks far out count the most.

A bare ghast makes up 63% of a missing turn rate in 0.2 seconds, and of a missing speed in 0.4.

| Build | Mass | Centre of mass, from the body's middle | Speed changes | Yaw while level | Slowest of pitch, yaw and roll |
| --- | --- | --- | --- | --- | --- |
| None | 32 t | In the middle | 1× | 1× | 1× |
| A chest | 33 t | 0.1 up | 1.0× | 1.1× | 1.1× |
| House of planks, 42 blocks | 53 t | 1.6 up | 1.7× | 1.8× | 4.2× |
| The same of stone | 137 t | 3.1 up | 4.3× | 4.7× | 9.6× |
| The same of gold | 843 t | 3.9 up | 26× | 30× | 37× |
| Wooden plank, 20 to the left | 42 t | 2.6 left, 0.6 up | 1.3× | 16× | 16× |
| Wooden tower, 20 high | 42 t | 2.9 up | 1.3× | 1.4× | 18× |
| Stone tower, 50 high | 157 t | 21.5 up | 4.9× | 2.0× | 525× |

### Where it applies

- **Fly mode.** `FlightModel` turns and moves through `Handling`. A block placed in flight changes it at once, and the ghast keeps its speed.
- **Hovering.** Vanilla moves the ghast, with an acceleration from the keys and the air's drag. `GhastInertia.hover` wraps that call and divides both by how many times heavier the ghast is, so the top speed stays.
- **Very slow movement,** which vanilla would stop, is kept for a loaded ghast.
- **Turning about the centre of mass** works the same while hovering and while levelling out. `FlightAttitude.upcoming` tells how the ghast will turn in a tick before it moves.
- **Turning while hovering.** `HoverTurn` has a turn speed of its own now. It aims for a speed in proportion to how far the pilot looks away, which makes it a controller for position and speed. Both parts shrink with the load, so it never swings past.
- **Rockets** push less, and for as long as before.
- **Levelling out** after fly mode, and braking before the pilot gets off, take longer, but at most 2.5 times. Here alone the ghast does more than its strength allows, because hover mode needs it level and a pilot who leaves shouldn't wait for minutes.

## Options considered

- **Turning about the middle of the body.** This was built first. The seats and the hit box stay nearly in place, but a free body doesn't turn like that.
- **Pushing from the middle of the body.** With the centre of mass elsewhere, that would also turn the ghast whenever it speeds up or slows down. With a stone house on top, it would pitch over faster than the pilot can steer. The ghast is taken to balance its push.
- **A load that tips the ghast** by its weight. The ghast floats, and is taken to carry its load evenly.
- **A push that grows with the load.** This was built first, with the square root of the mass and the cube root of the moment. It kept the largest builds easy to fly, but the owner wanted the load to be felt in full.
- **The same response for every load.** That is how it was, and feels weightless.
- **A physics engine.** Far more than one body with no contacts needs, and no common one is available for 26.4.
- **Inertia without a pilot.** Vanilla adds speed for a floating ghast directly, from several places. Less drag without less of that would make it faster.

## Verification

- **JUnit:**
  - `BodyMassTest`: a ghast added up from 64 blocks of wool has the mass and moments of the bare one; a block counts by its distance; the centre of mass; the tensor is the same wherever the body is measured from;
  - `HandlingTest`: a bare ghast answers as before; F = ma; a free lopsided body keeps its angular momentum and energy while it tumbles; the push is the same with any load; a plank slows yaw and roll far more than pitch; 400 random builds, of up to 50 blocks and up to gold, get closer to the wanted turn rate with every tick;
  - `BlockMassesTest`: priorities, tags and mistakes in files;
  - `FlightModelTest`: a bare ghast's flight matches the old formula tick by tick, and a loaded one's top speeds stay; while a lopsided ghast turns, its centre of mass moves exactly as the forces say; a block placed in a turn doesn't jolt the body;
  - `HoverTurnTest` and `FlightAttitudeTest`: stopping, heavy ghasts, levelling out, and the upcoming rotation.
- **Server game tests** (`GhastInertiaGameTest`): placing and breaking planks and gold changes the synced mass and tensor, down to nothing left, and blocks weigh what the map says.
- **Client game test** (`GhastInertiaClientGameTest`): flies a bare ghast and one with 48 blocks of stone with the same keys.

| With the same keys | Bare | 48 blocks of stone, 152 t |
| --- | --- | --- |
| Hovering ahead or up: share of the top speed after 10 ticks | 57% | 16% |
| The same: share left 10 ticks after letting go | 43% | 84% |
| Flying ahead: share of the thrust after 8 ticks | 64% | 19% |
| The same: share left 8 ticks after letting go | 36% | 81% |
| Turning in fly mode: share of the turn rate after 4 ticks | 68% | 23% |
| Top speeds and turn rate | | Within 0.4% of the bare ghast's |

It never moved or turned back past rest, and 48 blocks placed in flight at once changed the speed by less than 0.02 blocks a tick. With a plank of 12 to the left, the centre of mass kept its course in fly mode to within rounding while the body swung by up to 0.1 blocks a tick. Hovering and levelling out, it differed only by a tick of drag.

With 48 blocks of gold, 29 times as heavy, the ghast still gets going in both modes.

**Found this way:** a heavy ghast couldn't move at all. Vanilla stops any movement along an axis that is slower than 0.003 blocks a tick, and a heavy ghast gains less than that in a tick. `GhastInertia.keepSlowMovement` now gives such movement back while someone pilots a loaded ghast.

## Limits

- **How it feels needs a person.** A larger `GHAST_MASS` makes every load count less.
- **Large builds can be almost impossible to turn in fly mode.** The stone house takes 2 seconds to get up to 63% of a roll, and as long to stop it. The 50-high stone tower would take almost 2 minutes.
- **The body and its riders swing** when a lopsided ghast turns. With a tall stone tower the centre of mass is 21 blocks above the ghast, so in a roll the pilot travels round a circle of that size.
- Without a pilot, a ghast that is still levelling out does it about the middle of its body.
- A loaded ghast drifts further when it turns or brakes, so it runs into things more easily.
- Knockback and explosions push a ghast as hard as before, whatever it weighs.
- A block's shape doesn't count, only its cell, and a data pack can't tell states of a block apart. Double slabs count as two.
- Only blocks in the map or in a data pack have a fitting mass. Others weigh 1,000 kg.
- Nothing shows the pilot how heavy their ghast is.
- Multiplayer wasn't tested with this.
