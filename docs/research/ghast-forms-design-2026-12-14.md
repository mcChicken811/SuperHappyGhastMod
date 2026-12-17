**Created** 2026-12-14 23:43:12 UTC

**Last modified** 2026-12-17 03:26:30 UTC

# Feeding, forms and favourite riders

## Abstract

**Happy Ghasts can now be fed, follow their favourite rider and turn into bone or dragon ghasts.** Feeding 64 of one form's food in a row triggers a three-second transformation: the ghast turns a full circle, sprays particles in the new form's colour, and changes texture under a cloud of smoke. Bone ghasts fire blue soul fireballs. Dragon ghasts fire dragon fireballs that leave bottleable dragon's breath. Snow blocks turn a ghast back to normal.

The form is saved with the ghast and synced to clients through Fabric data attachments. Each form owns its food, particle and projectile, so adding a form touches one enum on the server and one table on the client. The new textures are built at run time from vanilla textures, as the shooting face already is.

## Behaviour

| Topic | Behaviour | Decided by |
| --- | --- | --- |
| Food | The `superhappyghast:happy_ghast_food` item tag: bone blocks, dragon's breath, snow blocks and vanilla's Happy Ghast food (snowballs). Since 2026-12-17 also bones and end stone, the [sleep food](ghast-sleep-design-2026-12-17.md) of the bone and dragon ghasts. | Owner (the three transformation foods, the sleep foods); **my choice** (snowballs) |
| Feeding while riding | Right-click with food from any seat. It feeds the mount instead of placing a bone or snow block or throwing a snowball. | Owner |
| Feeding from outside | Right-click within 1 block of the mouth centre. Clicks elsewhere keep vanilla's behaviour, such as mounting. | Owner (mouth); **my choice** (1-block reach) |
| Streak | 64 consecutive feeds of one form's food transform the ghast. Any other food restarts the streak. Snowballs heal 1 health and break it, and since 2026-12-17 so do bones and end stone, each also making its form [sleep](ghast-sleep-design-2026-12-17.md). | Owner (64, consecutive); **my choice** (snowballs) |
| Refusals | Adults only. Food for the ghast's current form, another form's sleep food (since 2026-12-17), and any food during a transformation, is refused and not used up. | **My choice**, so players do not waste 64 items |
| Bottles | Dragon's breath leaves its glass bottle, as the item's crafting remainder. | **My choice** |
| Feeding effects | Each feed shows particles at the mouth (blue soul flames, purple dragon's breath, orange flame) and an eating sound. Particle count, spread and speed, and the sound's pitch, grow with the streak. | Owner |
| Transformation | 60 ticks. The ghast turns 360° with ease-in-out. Particles in the new colour shoot outward, and smoke thickens toward the middle. At 30 ticks a burst of explosion puffs covers the texture change. A beacon sound marks the start and an extinguish sound the swap. | Owner (turn, particles, smoke); **my choice** (timing, sounds) |
| Bone ghast | Ivory that warms toward ochre in the shadows, with the stripes carved as grooves ([revamped](#revamped-skins) on 2026-12-17). Faint grey-teal idle eyes and mouth, and glowing soul-blue ones in brown sockets while shooting. Fires soul fireballs: a blue fire charge burning with soul fire flames, with a smoke trail like a regular fireball. | Owner |
| Soul fire on impact | Where vanilla's explosion would set fire, the soul fireball sets soul fire: about one in three open spots with solid ground within the blast radius, and only with mob griefing on. Vanilla soul fire needs soul sand or soul soil, so the block underneath becomes soul sand. Unbreakable blocks and blocks that hold contents are skipped. | Owner (soul sand); **my choice** (which blocks are skipped) |
| Soul fireball damage | 1.5× the impact damage of a charged fireball. The explosion size is unchanged. | Owner (more damage); **my choice** (1.5×, impact only) |
| Dragon ghast | The Ender Dragon's charcoal with a little violet, the stripes catching the light like scales ([revamped](#revamped-skins) on 2026-12-17). Faint violet idle eyes and mouth, and glowing dragon-purple ones in near-black sockets while shooting. Fires dragon fireballs. The cloud's radius is 3 × size. A tap leaves a harmless cloud, a medium charge Instant Damage I, and 2 or more explosion power Instant Damage II, like the Ender Dragon's. | Owner (look, breath); **my choice** (scaling) |
| Favourite rider | An unridden, unleashed adult floats toward a food holder within its tempt range (16 blocks), stopping 7 blocks away as vanilla does. It prefers the player with the most riding time in the last 20 minutes of game time. Ties and non-riders fall back to the nearest. It works with a harness, unlike vanilla's tempt. | Owner (rule); **my choice** (range, ties) |

## Design

- **`GhastForm`** is an enum of normal, bone and dragon. Each value holds its food item, feeding particle and `ShotFactory`, the strategy that creates its projectile.
- **`GhastFormState`** is an immutable record of the form, the streak and the transformation start. Its pure methods (`fed`, `accepts`, `advancedTo`, `spinDegrees`) hold every rule, so unit tests cover them without a game.
- **`GhastAttachments`**:
  - `FORM` is persistent and synced to every client that tracks the ghast, which needs it for the texture and the turn.
  - `RIDE_HISTORY` is persistent and server-only.
- **`RideHistory`** counts riding ticks per player in one-minute game-time buckets. Buckets older than the window are dropped as new time is recorded.
- **`GhastFeeding`** registers Fabric's item, block and entity use callbacks, applies feeds, runs the transformation from the ghast's tick, and picks the favourite rider. The selection takes its candidate players as a parameter, so tests can supply mock players.
- **`FavouriteRiderTemptGoal`** subclasses vanilla's `TemptGoal.ForNonPathfinders` and only replaces who to follow.
- **`HappyGhastMixin`** is the first shared mixin. It adds the goal in `registerGoals`, which vanilla reruns when a ghastling grows up, and calls `GhastFeeding.tick`.
- **The turn** is added to `HappyGhastMouth.bodyToWorld`, the hook left for future body rotation. Shots during a transformation still leave the mouth. The client renderer adds the same angle to the body yaw.
- **Projectiles.** `SoulFireball` extends `ChargedFireball` and overrides its `explode` step to place soul fire and soul sand. The client draws its burning overlay with the `soul_fire_0` and `soul_fire_1` sprites, in place of vanilla's orange flames. `ChargedDragonFireball` extends `AbstractHurtingProjectile`, because vanilla's `DragonFireball` always spawns a fixed cloud on impact. Both implement `SizedProjectile`, so one `BillboardProjectileRenderer`, a camera-facing quad like vanilla's dragon fireball, draws them at any size.

## Textures

`GhastSkinPainter` is plain Java. A scratch program ran it on the vanilla images to tune the look before the game used it.

- **Soul fireball.** The fire charge item with warm flame colours shifted to soul blue.

### Revamped skins

On 2026-12-17 the owner found that the bone and dragon ghasts didn't match the style of Minecraft's textures since 1.14, and asked for them to be redrawn, with their shooting and snoring faces. After seeing mockups, they asked for the idle eyes and mouth to be as faint as vanilla's, and then for the result.

**What was wrong.** The first skins tiled a 16-by-16 block texture over the body at one texture pixel per model unit. Vanilla's sheet has two pixels per unit, so 2 by 2 grain sat next to 1-pixel detail, which textures since 1.14 never mix. The bone was one flat beige with grey stripes and the dragon an almost flat black that lost its stripes. Glowing eyes sat in near-black rims, like a visor.

**What replaced it.** Each of vanilla's tones is swapped for one of the form's, so every shape and shade stays where Mojang drew it, at vanilla's resolution.

| Vanilla's tone | Bone | Dragon |
| --- | --- | --- |
| Highlight `#F9F9F9` | `#F7F4E6` | `#433C4C` |
| Skin `#F0F0F0` | `#EAE4CE` | `#2A2630` |
| Lighter shade `#E4E2E2` and near | `#DFD8BE` | `#25212B` |
| Deeper shade `#DDDADA` | `#D1C8A8` | `#1F1C25` |
| Warm stripes, brows and belly `#D8CCCC` | `#BBAE88` | `#3A3344` |
| Under each stripe, a lit or shaded edge | `#F7F4E6` | `#151218` |
| Idle face lines `#737373` and `#9D9999` | `#5F9C96` and `#93BDB2` | `#8E5AA3` and `#64466F` |
| Shooting face's red eyes and mouth | `#C4FDFF` and `#6DEDF1`, the soul lantern's flame | `#F3C4FF` and `#E079FA`, the Ender Dragon's eyes |
| Shooting face's sockets, darkest to lightest | four browns from `#2E2A22` | four near blacks from `#0C0A0F` |

- The ramps shift hue toward the shadows, as vanilla's own warm stripes do: the bone toward ochre and the dragon toward violet.
- The stripes become grooves lit from the top left, with a lit edge under each on the bone and a shaded one on the dragon.
- The idle and snoring faces are faint, a few shades off the skin, without an outline, as vanilla's idle face is. Only the shooting face glows.
- The shooting face's white lips are the bone's highlight, and the dragon's stripe tone, so they don't ring the mouth in light.

| Decision | Decided by |
| --- | --- |
| Redraw both skins and all three faces in the post-1.14 style | Owner |
| Faint idle eyes and mouth, as vanilla's | Owner |
| Swapping vanilla's tones instead of tiling a material, the ramps, the grooves and the glow colours | **My choice**, shown to the owner as mockups first |
| The snoring faces faint as the idle ones | **My choice**, shown in the mockups |

**Verification.** The mod's painter matched the approved mockups exactly, with no pixel different on any of the six faces. The forms, sleep and armour layer client tests passed, and I looked at their pictures of both forms idle, shooting, snoring and under armour.

**Limits.** A resource pack whose Happy Ghast uses other tones gets them sorted by brightness into the same ramps, which keeps its shapes but not its colours. The old textures were read from the bone block and the Ender Dragon, and aren't any more.

Providers rebuild every texture on each resource reload, so resource packs carry through. Higher-resolution packs are sampled by their scale.

## Verification

- **JUnit (18 tests).** `GhastFormStateTest` covers:
  - the 64-feed trigger and the reset when the food changes;
  - refusals;
  - the change at the halfway point, the turn's angles and the end;
  - the save codec.

  `RideHistoryTest` covers the 20-minute window and the save codec.
- **Server game tests (16 required).** New tests cover:
  - 64 bone blocks producing a bone ghast after the turn;
  - the streak restarting, with a bottle returned and snowball healing;
  - refusals that don't use up the item;
  - mouth hits;
  - the mouth turning with the body;
  - a soul fireball from a bone ghast;
  - a wide dragon's breath cloud from a full charge;
  - favourite-rider choice, and riding time being recorded.
- **Client game test.**
  - A rider fed 64 bone blocks with real right-clicks, and the client saw the change.
  - Dragon's breath and snow blocks, fed on the server, changed the form both ways.
  - Screenshots showed:
    - the feeding particles;
    - the ghast turned sideways mid-turn;
    - smoke over the swap;
    - the bone and dragon ghasts idle and shooting, with blue and purple projectiles;
    - the returned glass bottles.

## Limits

- Automated tests do not drive the roaming movement or a real click on the mouth. Mock players are not in the level's player list, so tests check the choice of whom to follow and the mouth hit test separately. The owner confirmed both in single player.
- Multiplayer is not tested, on dedicated or remote servers. Resource packs that restyle the source textures are also untested.
- The new entity types, attachments and payloads require the mod on both client and server.
