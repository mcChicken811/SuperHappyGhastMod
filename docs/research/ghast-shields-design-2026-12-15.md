**Created** 2026-12-15 01:28:51 UTC

**Last modified** 2026-12-16 18:08:33 UTC

# Happy Ghast shields

> **Update, 2026-12-16:** raised shields now also [block melee attacks, explosions and the rest](#blocking-other-attacks) of what a player's shield blocks. Axes [wear down a shared health](#shield-health), shown as an orange bar, and the ghast [pushes others out of its body](#pushing-others-out).

## Abstract

**A Happy Ghast can carry eleven shields, three on each side except the front, where the mouth's position stays clear, and its pilot holds B to raise them.** The equipment screen rings the portrait with eleven shield slots, laid out like a map with the ghast facing up. Mounted shields hang on the bare bottom of the body below the armour, tilted slightly upward. Raised, they slide up and press flat against the sides.

While raised, a shield deflects projectiles that reach its own part of the ghast. A deflection plays the shield's block sound, wears the shield as a player's shield wears, and starts a quarter-second cooldown shared by all of them. The deflecting shield also swings out and back, with a burst of crit particles. A ghast can't shoot while its shields are up.

The feature reuses vanilla throughout:
- `Entity.deflection`, the hook the breeze uses, bounces projectiles;
- the shield's `BlocksAttacks` component supplies the block sound, the wear formula and the raise delay;
- vanilla's item renderer draws the shields, so patterns, glint and resource packs work as on a player's shield;
- vanilla's mount menu handles shift-clicking.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Slots | Three per side around the portrait in the equipment screen, except the front's middle position in front of the mouth, which has no slot. That leaves eleven. Empty slots show vanilla's off-hand shield outline. | Owner (the mouth slot was removed at the owner's request after the first build) |
| Slot layout | Map view with the ghast facing up: front row above the portrait, back row below, left and right columns beside it. Hovering an empty slot names its side, such as "Front shield". | Owner, from a recommended option |
| Look | Shields hang around the bottom of the body below the armour, slightly tilted upward. They are drawn with the same code as a player's shield, so patterns show. | Owner |
| Raising | Hold a rebindable key, default B, as the pilot. Raising and lowering animate, and raised shields press flat against the body. | Owner |
| Coverage | Each shield covers only its own third of its side, and all share one cooldown | Owner |
| No shooting | The ghast can't shoot while the shields are up, as a player can't attack while blocking | Owner |
| Feedback | Each deflection plays the shield's own block sound and shows a short deflection animation | Owner |
| Wear | Like a player's shield: 1 durability plus the projectile's impact damage, nothing below 3 damage | Owner, from a recommended option |
| Timing | Raising takes 5 ticks (vanilla's 0.25-second shield block delay), and shields block only once fully raised. The cooldown after each deflection is also 5 ticks. | **My choice** |
| Top and bottom | Projectiles steeper than 75° from horizontal hit the top or bottom, which no shield covers | **My choice** |
| Deflection | Vanilla's `REVERSE`: the projectile flies back at half speed, keeping its owner. A reflected ghast fireball can hit its shooter. | **My choice** |
| Who raises | Only the front rider, and only with at least one shield mounted. A new pilot doesn't inherit raised shields. | **My choice** |
| Key category | The mod's own group, with its other keys | Owner |
| Recoil | The deflecting shield swings out on its top edge and back over 6 ticks. The server adds 10 crit particles at the projectile. | **My choice** |
| Other attacks | The shields block melee from players and mobs, and everything else that vanilla's shields block, with vanilla's code where possible | Owner |
| Shield health | Where vanilla would disable a player's shield, the shields lose a fifth of a health instead. At nothing left they break. | Owner |
| Its bar | The same bar as the charge, all orange | Owner |
| Refill | Over time, once the shields haven't been hit for 6 seconds | Owner |
| Pushing | The ghast pushes others out of its body harder, so they can't attack from past the shields | Owner |
| One health | All the ghast's shields share it, as they share one bar and one cooldown | **My choice** |
| What breaking means | What vanilla does to a player's shield: its breaking sound, and it can't be raised for as long as the attacker disables shields, 5 seconds for axes. No item is lost. | **My choice** |
| After breaking | The shields come back with full health, as a player's shield does, and go up again if the pilot still holds the key | **My choice** |
| Refill speed | A fifth each second | **My choice** |
| What puts off the refill | Every block and deflection | **My choice** |
| When the bar shows | While the pilot holds the key, or the shields are broken and no shot is charging. It takes the place of the charge and stamina bars. | **My choice** |
| Cooldown | The shared 5-tick cooldown counts for every kind of attack | **My choice**, from the owner's rule for projectiles |
| Which third | The one nearest to the attacker. Right above, right below and inside the ghast aren't covered. | **My choice** |
| Who is pushed | Players and mobs, by every adult ghast, at any time. Not those on its back, and not what hangs from it. | **My choice** |
| Items | Shields are listed in the `superhappyghast:happy_ghast_shields` item tag, which data packs can extend. They always drop when the ghast dies. | **My choice** |

## How it works

- **Storage.** The `MOUNTS` attachment holds a `ShieldMounts` value: twelve item stacks, one per position, saved with the ghast and synced to every client that sees it. The mouth's position, `ShieldSide.MOUTH_SLOT`, always stays empty. Keeping twelve positions lets saves from before the slot was removed still load. The server drops any shield it finds there, and `setShield` refuses to put one there. Each change sets a new value, which triggers the sync. Slot numbers come from `ShieldSide`: front, back, left, right, three each.
  - On the front and back, position 0 is the ghast's left. Front position 1 is the mouth's.
  - On the sides, position 0 is the front.
- **Menu.** `HappyGhastInventoryMenu` passes a `ShieldMountContainer` as vanilla's mount container on the server, and a plain client copy on the client.
  - The server container is a live view of the attachment, so durability changes and two open screens stay in step. It has one container slot per mountable position: container index n is `ShieldSide.mountableSlot(n)`.
  - Because the shields take the place of a horse's chest, vanilla's `quickMoveStack` shift-clicks shields into the first free slot. It still sends armour and harnesses to their own slots.
  - The screen reuses the horse texture's top, a plain row stretched down, and its inventory section, to fit the taller layout.
- **Raising.** The client sends `RaiseShieldsPayload` whenever the pilot's hold state changes. The key uses the riding context, so opening a screen releases it.
  - The server keeps a `ShieldGuard` in the `GUARD` attachment, synced but not saved: raised or not, when it changed, and the last deflection.
  - `ShieldGuard.progress` gives the raise position from game time for both the server and the renderer. Turning back midway continues from the current position.
  - Every tick the server lowers the shields if the player who raised them is no longer the front rider, or no shield is left.
- **Deflecting.** `HappyGhastMixin` overrides `Entity.deflection`, which every vanilla projectile asks before hitting an entity. `GhastShields.deflection` checks:
  1. the guard is fully raised and off cooldown;
  2. `ShieldCoverage` maps the projectile to a slot: its heading in the body frame picks the side, and its offset along that side picks the third;
  3. that slot holds a shield.

  It then returns `REVERSE`. On the server it also calls the shield's `BlocksAttacks.onBlocked` for the sound, wears the shield with `itemDamage`, records the deflection and sends the particles. The client gets the same answer without side effects, so it predicts the bounce.
- **Impact damage.** Only for projectiles: a deflected projectile deals no damage, so `GhastShields.impactDamage` mirrors what each vanilla projectile would deal:
  - arrows: speed × base damage, rounded up, before enchantments;
  - tridents 8, large fireballs 6, small fireballs 5, wither skulls 8, shulker bullets 4, llama spit 1, wind charges 1;
  - the mod's charged and soul fireballs: their strength's impact damage.

  An accessor mixin reads the arrow's private base damage.
- **No shooting.** The client cancels the charge while the shield key is held. The server's `GhastFireballs.fire` also refuses while the guard is raised.
- **Drawing.** `GhastShieldsClient` copies the shields into the render state with vanilla's `ItemModelResolver`, then a render layer submits each `ItemStackRenderState`. That is the path a player's held shield takes, so the shield special renderer draws the base colour and patterns.
  - The layer works in the body's model pixels, after the model's root and body transforms, so the harness's 93.75% shrink applies. Worn armour [shrinks the body further](ghast-armor-design-2026-12-15.md#the-worn-layer), which the layer undoes, so the shields stay outside the armour.
  - Each shield is drawn at 6.555 times item size, about 2.25 blocks tall. The owner asked twice for larger shields, 20% and then 15%, so they are 38% larger than first built. Neighbouring shields nearly touch. A lowered shield sits 5 pixels below the body's centre, in front of the armour's skirt, hinged 20° out at the bottom. Raised, it moves to 2.3 pixels below the centre, about 0.6 blocks, lowered there in two steps at the owner's request, and stands flat.
  - Item models draw from a corner half a unit off their centre, so the layer shifts each shield back by half a unit.

### Blocking other attacks

Vanilla blocks with the item a living thing is using, in `LivingEntity.hurtServer` and `applyItemBlocking`. The ghast isn't using one. So `HappyGhastMixin` overrides the few methods that vanilla asks, and answers them with the facing shield for the time of one attack:

| Vanilla asks | The ghast answers |
| --- | --- |
| `getItemBlockingWith` and `getUseItem` | The mounted shield facing the attack |
| `getYHeadRot`, to measure the attack's angle | A look from which the angle comes out as seen from that shield's side |
| `blockUsingItem`, after a block by melee | Vanilla's own answer first, which lets a ravager be stunned, and then [shield health](#shield-health) |

Everything else is vanilla's: the `bypasses_shield` damage type tag, piercing arrows, the shield's damage reductions and angle, the block sound, no knockback, and what an attacker does when blocked. Shields from data packs and other mods bring their own `BlocksAttacks` component, and mixins that other mods put into these methods still run, because the ghast calls them.

Our own parts, and why:

- **Which shield.** `GhastShields.facing` finds it from where the attack comes from, in the body's frame, so it works on a turned or rolled ghast. Vanilla has one shield and one direction.
- **Wear.** `BlocksAttacks.hurtBlockingItem` only wears the shields of players. The ghast uses the same component's `itemDamage` formula, as for projectiles.
- **No hurt sound on a full block.** Vanilla plays it over the block sound. For a mob as loud as a ghast that sounds like a hit.

### Shield health

Vanilla disables a player's shield in `Player.blockUsingItem`, when the attacker's `getSecondsToDisableBlocking` isn't 0. That covers axes, wardens, and any weapon whose `Weapon` component says so. It doesn't take a critical hit. The ghast does the same check at the same place and calls `GhastShields.strike`.

`ShieldHealth` is plain numbers: the level after the last hit, its time, and how long the shields stay broken. The rest follows from the time passed, as with the stamina, so nothing needs a tick. It is synced for the bar and not saved, as vanilla doesn't save a disabled shield.

At nothing left, `BlocksAttacks.disable` plays the sound, and the shields go down. The server remembers that the pilot holds the key and raises them once they are whole.

**The bar** is the charge bar with `ChargeIndicator.orange`. Vanilla's jump bar is blue with two orange cells at its end. `ChargeBar` repeats one of those cells along the whole bar, so it follows resource packs and needs no new texture.

### Pushing others out

Vanilla pushes mobs and players apart in `pushEntities`, but by at most 0.05 blocks a tick, and anyone walks through that. Iron golems, wardens and parrots add to `doPush`, and so does the ghast. `BodyPush` brings whoever is inside up to a speed out through the nearest side: 0.1 blocks a tick at the edge and 0.3 more for each block inside. One tick adds at most 0.25, which is more than a sprinting player gains, so they can't hold against it, and it doesn't fling anyone away.

It leaves out whoever stands on the ghast, so a rising ghast doesn't throw them off, other ghasts, and what is tied to this one. Riders are moved with their mount. Vanilla's team rules for pushing still apply. It works on the hit box, which stays upright.

### Options considered

- **Cancelling damage in Fabric's `ServerLivingEntityEvents.ALLOW_DAMAGE`.** Simple, but it skips vanilla's blocking: the mod would copy the tags, angles, sounds and effects on attackers, and drift from them.
- **Making the ghast use a shield item for real.** Vanilla would then do more by itself, but one item in one hand can't be eleven shields, and other code would see a ghast holding something.
- **Making the ghast solid.** Vanilla does that while a player stands on it. A solid ghast that moves would shove or trap others, and players could stand on one in flight.

## Verification

- **JUnit.** `ShieldCoverageTest` checks sides, thirds, diagonals and steep shots. `ShieldGuardTest` checks the raise timing, turning back, the shared cooldown and the recoil window.
- **Server game tests** (`GhastShieldsGameTest`, 6 tests):
  - a real arrow at a raised front shield flies back out, the ghast takes no damage, and the shield wears by exactly 4 (1 + ceil(1.5 × 2));
  - lowered shields, an empty third and an uncovered side don't deflect;
  - two front shields share the cooldown, and it ends after 5 ticks;
  - only the pilot with a shield can raise, and the ghast can't fire while raised;
  - shields drop when the pilot leaves, a rider behind an empty front seat can't raise them, and a rider who moves to the front starts with them down;
  - the menu has 49 slots with none for the mouth, only accepts shields, and two shift-clicks fill the front's left and right, skipping the mouth;
  - a shield saved in front of the mouth by the earlier version drops on the ground;
  - an arrow at the uncovered mouth is not deflected;
  - mounted shields drop on death.
- **For the attacks, health and pushing added on 2026-12-16:**
  - `ShieldHealthTest` and `ShieldCoverageTest`: five strikes, breaking, coming back, the refill and what puts it off, and which side an attacker is at;
  - server tests with real mobs: a zombie's hit blocked and worn by 4, its back uncovered, all sides of a ghast turned by 0, 45 and 110 degrees with vanilla agreeing on the angle, an explosion blocked, magic not, attackers inside and on top, an axe breaking the shields on the fifth hit, and their return after 5 seconds, a player's axe, and mobs kept out. The last one fails without the new push;
  - the client test reads the bar's pixels: all orange, a fifth less for each strike, filling up again, and the charge bar back afterwards. A sprinting player got no nearer than 2.1 blocks to the ghast's middle, at its side.
- **Client game test** (`GhastShieldsClientGameTest`), with real key presses:
  - the "Front shield" tooltip and a real shift-click in the menu;
  - B raises the shields on the server, and V does not fire while B is held;
  - an arrow bounces off the front shield and wears it;
  - releasing B lowers the shields.

  The screenshots show the menu, lowered, raising, raised, deflecting and lowering shields, and a shielded ghast from the front, its left side and a corner.
- **Bugs found while testing.**
  - The first screenshots showed every shield half a unit low, inward and to the right, because of vanilla's item-model corner offset. The layer now shifts each shield back.
  - Recoiling shields first sank into the body, so they now swing out on their top edge.
  - The first physical arrow test passed straight through the ghast. The arrow had stopped exactly on the hitbox face after one tick, and vanilla's box test misses paths that start on the boundary. The test now starts the arrow off that alignment. Real arrows rarely land on a face exactly, but vanilla misses them the same way, shields or not.

## Limits

- **Multiplayer and dedicated servers are untested.**
- What a player's shield lets through, such as dragon's breath and magic, still reaches the ghast.
- The shared cooldown lets a second attacker hit the ghast within 5 ticks of a block. It also applies to the second check that vanilla makes for a ramming goat, so the goat knocks the ghast back in full.
- The nearest third to the attacker counts, not where they aim.
- Riders aren't covered. They are hit as before, also by an explosion that the shields block.
- Something very fast can still get into the ghast for a moment before it is pushed out, and a tilted ghast's corners reach past the hit box.
- Attackers don't see the shields' health. Only the pilot has the bar. While it shows in fly mode, the stamina bar doesn't.
- Wear estimates for projectiles leave out enchantments such as Power, and critical arrows' extra damage. Projectiles from other mods count as 0 damage, so they don't wear shields.
- Raised shields are drawn just below the middle of each side, but coverage depends only on the side and third, not the height.
- There is no cooldown indicator. The cooldown is shorter than the recoil animation, so the recoil shows it.
- A projectile already deflected by this ghast doesn't bounce off it again; vanilla's `lastDeflectedBy` blocks that. It passes through without hitting, but the shield still plays its sound and wears. A reversed projectile rarely comes back, so this is unlikely in play.
- The shields need the mod on both sides, like the other features.
