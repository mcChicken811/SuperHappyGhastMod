**Created** 2026-12-16 18:21:03 UTC

**Last modified** 2026-12-16 18:21:03 UTC

# Mobs that attack ridden ghasts

## Abstract

**A mob that goes after a player on a Happy Ghast turns on the ghast instead 66% of the time.** The ghast gives its rider a strong advantage, so it should be at risk too. The mob decides once each time it starts to target such a player.

It works for every mob, from vanilla or another mod, because it doesn't touch how they find targets. Fabric's `ServerEntityEvents.ENTITY_LOAD` gives each mob one more vanilla `Goal`, which looks at whom the mob targets. One small mixin lets piglins and a few others keep the ghast as their target.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Chance | 66% that the target becomes the ghast, whenever a mob starts to come toward a player on one | Owner |
| Method | Vanilla's code and Fabric API where possible, so that it stays general | Owner |
| When it decides | Each time the mob gets the player as a new target, and also when a player it already targets gets on. Never again while the target stays the same. | **My choice** |
| Which players | Riders in any seat, not only the pilot | **My choice** |
| Which mobs | Every mob that targets a player, neutral ones such as wolves and iron golems included | **My choice** |
| Exceptions | Mobs on the same ghast, on its team, or that can't attack it stay after the player | **My choice** |
| When the rider gets off | The mob stays with the ghast until it loses it, as it would any target | **My choice** |

## How it works

`RiddenGhastTargetGoal` has no flags, so it never stops another goal or waits for one. Vanilla asks every goal every second tick whether it can start. This one compares the mob's target with the one it saw last. If a player on a ghast is new there, it rolls, and starting it sets the ghast as the target. Then it is done.

- **Mobs with goals,** such as zombies, skeletons and creepers, get the ghast through `Mob.setTarget`. Their own goals follow whatever `getTarget` returns, so they chase, shoot at and lose the ghast by their usual rules.
- **Mobs with a brain,** such as piglins, hoglins and wardens, get it in their `ATTACK_TARGET` memory, with the time it had left.

Vanilla runs the goals of every mob, also of those with a brain, so one goal is enough.

**The mixin.** Piglins, piglin brutes, creakings and breezes ask every tick whether they would still pick their target, and they would never pick a ghast. All do it through vanilla's `StopAttackingIfTargetInvalid`. `StopAttackingIfTargetInvalidMixin` changes the condition it is given: a ghast stays the target while a player on it would. Mobs from other mods that use that class are covered too. Without it, a brute dropped the ghast at once in the test.

## Options considered

- **A mixin into `Mob.setTarget`.** It misses mobs with a brain, vanilla calls it again and again for the same target, and several mobs override it.
- **Mixins into each way of finding a target.** There are dozens in vanilla, and mods add their own.
- **An event from Fabric API.** There is none for targets.

## Verification

`GhastMobTargetGameTest`, on the server:

- of 2,000 decisions, the share for the ghast is within 5.5 points of 66%;
- a mob that stays after the player doesn't decide again in 200 checks, one that picked the ghast stays with it, getting on counts as a new target, and a mob aboard never picks its own ghast;
- a zombie finds a survival player on a ghast by itself, targets the ghast and hits it;
- a piglin brute does the same and keeps the ghast as its target for over 40 ticks. This fails without the mixin.

All server tests passed, and these also with Lithium, Krypton and FerriteCore.

## Limits

- Only zombies and piglin brutes were tested in play. The others follow from vanilla's code.
- Slimes and magma cubes come after the ghast but can't hurt it, because vanilla lets them hurt only players and iron golems.
- Mobs on the ground can't reach a ghast high above them, as they couldn't reach its rider.
- The ender dragon picks its targets in its own way and isn't affected.
- A neutral mob that loses the ghast stays angry at the ghast rather than at the player.
