**Created** 2026-12-14 23:02:34 UTC

**Last modified** 2026-12-14 23:02:34 UTC

# Charged shots modelled on horse jumping

## Abstract

**Holding the shoot key now charges a horse-style bar. The released charge sets the fireball's size and damage.** The owner asked to reuse the horse's charging setup where possible, and to keep the mod general.

Vanilla's horse classes cannot be reused directly:
- The jump bar requires the player's vehicle to be a jumping mount.
- The charge curve is private to `LocalPlayer`.
- Treating the Happy Ghast as a jumping mount would take over the jump key, which it uses to fly up.

The mod instead reuses vanilla's bar interface, sprites and charge curve:
- **`ChargeMeter`:** the charge logic, with no game dependencies.
- **`ChargeIndicator`:** an interface the HUD draws from.
- **`ChargedFireball`:** a reusable fireball whose size and damage come from a `FireballStrength`.

Unit tests and game tests cover the curve, the cooldown and the damage range.

## How vanilla charges a horse jump

| Part | Vanilla 26.4 | Can it be reused? |
| --- | --- | --- |
| Charge curve | `LocalPlayer.aiStep` keeps `jumpRidingTicks` and `jumpRidingScale` in private fields. The charge is `ticks * 0.1` below 10 ticks, then `0.8 + 2 / (ticks - 9) * 0.1`. It peaks at 1 and sinks toward 0.8. On release it sends `floor(scale * 100)`. | No. It runs only for the jump key and a `PlayerRideableJumping` vehicle. |
| Bar | `JumpableVehicleBar` implements `ContextualBar` and draws `hud/jump_bar_background`, `jump_bar_progress` and `jump_bar_cooldown`. | Only the interface and sprites. Its constructor requires `player.jumpableVehicle()`. |
| Bar selection | `Hud` swaps the experience or locator bar for the jump bar while the player rides a jumping mount. With waypoints, it does so only while charging or cooling down. | The rule can be mirrored. Fabric's `HudElementRegistry` can replace `INFO_BAR`. |
| Cooldown | The `getJumpCooldown()` sprite. The camel uses it for its dash. | Only the sprite. |

## Options considered

| Option | Verdict | Reason |
| --- | --- | --- |
| Make `HappyGhast` implement `PlayerRideableJumping` with a mixin | Rejected | The vanilla code reads only the jump key. The Happy Ghast uses that key to fly up, so it would stop flying up while charging. A ghast is not a jumping mount, so this breaks Liskov substitution. It would also reuse `START_RIDING_JUMP` for a shot. |
| Subclass `JumpableVehicleBar` | Rejected | Its constructor throws unless the player rides a jumping mount, and its data comes from fields we cannot supply. |
| Copy the horse logic into the key handler | Rejected | It would mix input, timing and networking in one lambda that cannot be tested. |
| **Separate meter, indicator interface, bar and strength value** | **Chosen** | Each part has one job. The HUD depends on an interface, and fireball tuning stays out of the entity. |

## Design

```mermaid
classDiagram
    class ChargeIndicator {
        <<interface>>
        charge() float
        coolingDown() boolean
        active() boolean
    }
    class ChargeMeter {
        tick(down) OptionalDouble
        cancel()
        chargeAfter(ticks)$ float
    }
    class ContextualBar {
        <<interface, vanilla>>
    }
    class ChargeBar
    class ChargeBarHud
    class FireballStrength {
        <<record>>
        size
        impactDamage
        explosionPower
        lerp(other, t)
    }
    class Fireball {
        <<vanilla>>
    }
    class ChargedFireball
    ChargeIndicator <|.. ChargeMeter
    ContextualBar <|.. ChargeBar
    ChargeBar --> ChargeIndicator
    ChargeBarHud --> ChargeIndicator : supplier
    Fireball <|-- ChargedFireball
    ChargedFireball --> FireballStrength
```

- **Single responsibility.** `ChargeMeter` only turns held ticks into a charge and a cooldown. The client entry point maps the key to the meter and the released charge to a packet. `GhastFireballs` maps a charge to a strength. `ChargedFireball` only applies a strength.
- **Dependency inversion.** `ChargeBar` and `ChargeBarHud` depend on `ChargeIndicator`, not on the ghast or the key. Another charged ability needs only a supplier that returns its own meter.
- **Open for extension.** `FireballStrength` is a value object. New tuning or a new launcher creates strengths without changing the entity. `ChargedFireball` extends vanilla `Fireball`, a sibling of `LargeFireball`, because `LargeFireball` hard-codes 6 damage and keeps its explosion power private.
- **Reuse of vanilla.** The bar uses `ContextualBar`'s layout and the jump bar sprites, so resource packs style both bars alike. The meter reproduces the horse curve exactly, and the tests check it against vanilla's formula.

## Behavior and tuning

- **Release.** Holding charges the bar. Releasing fires at the current charge, sent as `floor(charge * 100)` like a horse jump. The server clamps it to 0–100.
- **Cooldown.** After each release the bar shows the cooldown sprite for 10 ticks, the same delay vanilla applies after a horse jump. Unlike vanilla's horse, which restarts the charge on a new press, presses during the cooldown are ignored. Rapid tapping therefore fires only small shots about every half second.
- **Short taps.** A tap shorter than one tick still fires the weakest shot. Without that, the first client test showed that the key's queued click would be lost.
- **Strength.** Charge interpolates linearly between two strengths in `GhastFireballs`. A half charge is close to a vanilla Ghast fireball.

| Charge | Size | Impact damage | Explosion power |
| --- | --- | --- | --- |
| 0 (tap) | 0.5 | 1 | none |
| 0.5 | 1.25 | 6.5 | 1.5 |
| 1 (peak) | 2.0 | 12 | 3.0 |
| Vanilla Ghast, for reference | 1.0 | 6 | 1 |

## Verification

- **JUnit.** `ChargeMeterTest` covers the vanilla curve, the peak and drain, the bar state, spamming during cooldown, a key held through the cooldown, an instant tap and cancelling. `FireballStrengthTest` covers interpolation, clamping and validation.
- **Server game tests.** An uncharged shot cost a husk at most 1.5 health. A full-charge shot cost at least 10, and its hitbox matched its size.
- **Client game test.** Holding V showed a partial charge on the vanilla jump bar, and releasing at the peak fired a large rising shot. A tap during the cooldown fired nothing, and a later tap fired a small shot at a block beyond reach. A screenshot comparing the 0.5, 1 and 2 sizes with a vanilla fireball confirmed the scaling.

## Limits

- The client reports the charge, as vanilla does for horse jumps. A modified client could send full charge on every shot. The server limits shots to one per ghast per tick but does not enforce the cooldown.
- The charged fireball is a new entity type, so clients and servers must both run the mod.
- While piloting, the charge bar replaces the experience bar, as the jump bar does on a horse. The experience level number still shows.
