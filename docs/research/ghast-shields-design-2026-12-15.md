**Created** 2026-12-15 01:28:51 UTC

**Last modified** 2026-12-16 06:12:25 UTC

# Happy Ghast shields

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
- **Impact damage.** A deflected projectile deals no damage, so `GhastShields.impactDamage` mirrors what each vanilla projectile would deal:
  - arrows: speed × base damage, rounded up, before enchantments;
  - tridents 8, large fireballs 6, small fireballs 5, wither skulls 8, shulker bullets 4, llama spit 1, wind charges 1;
  - the mod's charged and soul fireballs: their strength's impact damage.

  An accessor mixin reads the arrow's private base damage.
- **No shooting.** The client cancels the charge while the shield key is held. The server's `GhastFireballs.fire` also refuses while the guard is raised.
- **Drawing.** `GhastShieldsClient` copies the shields into the render state with vanilla's `ItemModelResolver`, then a render layer submits each `ItemStackRenderState`. That is the path a player's held shield takes, so the shield special renderer draws the base colour and patterns.
  - The layer works in the body's model pixels, after the model's root and body transforms, so the harness's 93.75% shrink applies. Worn armour [shrinks the body further](ghast-armor-design-2026-12-15.md#the-worn-layer), which the layer undoes, so the shields stay outside the armour.
  - Each shield is drawn at 6.555 times item size, about 2.25 blocks tall. The owner asked twice for larger shields, 20% and then 15%, so they are 38% larger than first built. Neighbouring shields nearly touch. A lowered shield sits 5 pixels below the body's centre, in front of the armour's skirt, hinged 20° out at the bottom. Raised, it moves to 2.3 pixels below the centre, about 0.6 blocks, lowered there in two steps at the owner's request, and stands flat.
  - Item models draw from a corner half a unit off their centre, so the layer shifts each shield back by half a unit.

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
- Only projectiles are blocked. Melee hits, explosions and area clouds such as dragon's breath reach the ghast as before.
- Wear estimates leave out enchantments such as Power, and critical arrows' extra damage. Projectiles from other mods count as 0 damage, so they don't wear shields.
- Raised shields are drawn just below the middle of each side, but coverage depends only on the side and third, not the height.
- There is no cooldown indicator. The cooldown is shorter than the recoil animation, so the recoil shows it.
- A projectile already deflected by this ghast doesn't bounce off it again; vanilla's `lastDeflectedBy` blocks that. It passes through without hitting, but the shield still plays its sound and wears. A reversed projectile rarely comes back, so this is unlikely in play.
- The shields need the mod on both sides, like the other features.
