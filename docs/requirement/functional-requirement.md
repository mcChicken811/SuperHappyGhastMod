**Created** 2026-12-14 20:05:54 UTC

**Last modified** 2026-12-14 21:23:35 UTC

# Functional requirements

This document defines what SuperHappyGhastMod must do. For each behavior,
describe the starting conditions, the action or event that triggers it,
and the observable result that confirms it works. Link any associated
[performance requirements](performance-requirement.md).

## Defined requirements

### FR-1 — Front-seat fireball

- A player in the front seat of a Happy Ghast can press **Shoot Happy Ghast Fireball** (default **V**, rebindable under Gameplay) to fire one vanilla large fireball from the ghast. Holding the key does not repeat the action.
- A selected block directs the shot from the ghast's eyes toward the point where the rider's crosshair meets the block. Selection uses the player's normal block interaction reach.
- If the crosshair selects an entity, points into empty space or the server finds no block along the aim line, the shot follows the rider's yaw and pitch.
- Players on foot or in other seats cannot fire. When the first rider dismounts, the new front rider can fire. A dismounted rider's delayed request must have no effect.
- The server owns spawning and validates the seat. A successful shot plays the ghast shooting sound and uses vanilla fireball collision and explosion behavior.

See the [test commands](../code-base-setup.md#commands) for automated coverage.
