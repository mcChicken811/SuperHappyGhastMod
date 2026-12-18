**Created** 2026-12-14 21:02:13 UTC

**Last modified** 2026-12-18 00:20:11 UTC

# Fabric startup and fireballs

The mod uses one JAR for the game client and dedicated server. Fabric Loader reads [fabric.mod.json](../../src/main/resources/fabric.mod.json) and invokes the shared initializer in both environments. Only the game client runs the second initializer.

```mermaid
sequenceDiagram
    participant Loader as Fabric Loader
    participant Shared as SuperHappyGhast
    participant Client as SuperHappyGhastClient
    participant Net as Fabric Networking
    participant Keys as Key bindings
    Loader->>Shared: onInitialize()
    Shared->>Shared: Register the fireball entity types and ghast attachments, including shields
    Shared->>Shared: Register item, block and entity use callbacks for feeding
    Shared->>Shared: Register the snore particle type and the sleep attachments
    Shared->>Net: Register shoot_fireball, leave_ghast, raise_shields, fly and aim_rockets (to server) and ghast_shot (to clients) payloads
    opt Game client only
        Loader->>Client: onInitializeClient()
        Client->>Client: Register projectile renderers and the snore particle's provider
        Client->>Keys: Register Shoot, Descend, Leave, Raise Shields, Switch Mode, Boost, fly mode Descend and Scroll as Usual keys and tick listeners
        Client->>Client: Replace the HUD info bar with the charge or stamina bar, and the crosshair in fly mode
        Client->>Net: Register the ghast_shot receiver
        Client->>Client: Register the shooting-face texture when the client starts
    end
```

Both environments apply the [shared mixin config](../../src/main/resources/superhappyghast.mixins.json):

- `HappyGhastMixin` adds the favourite-rider goal, the per-tick form, sleep and shield updates, holding a sleeping ghast still and waking it for a pilot, armour wear and drops, shield drops, deflection and blocking, pushing others out of the body, chosen seats with front-seat steering, refusing riders when no seat is open, deck blocks, each ghast's flight attitude, and the equipment screen.
- `EntityMixin` puts the eyes of a tilted ghast's pilot above their seat along the ghast's up direction.
- `EntityOnDeckMixin`, `LivingEntityMixin` and `LevelNoCollisionMixin` make entities walk on [deck blocks](#deck), and ghasts stop when their blocks meet terrain. The last one only matters with Lithium. `ClipContextAccessor` tells which rays belong to projectiles.
- `LeashableMixin` pulls whatever hangs from a tilted ghast toward its turned body. Vanilla turns the rope points only by yaw.
- `StopAttackingIfTargetInvalidMixin` lets piglins and others keep a [ridden ghast as their target](#mobs-that-attack-ridden-ghasts).
- `AbstractArrowAccessor` reads an arrow's base damage for shield wear.
- `ServerPlayerMixin` opens that screen.
- `LevelMixin`, `ServerLevelMixin`, `PlayerListMixin`, `PlayerMixin`, `ServerGamePacketListenerImplMixin`, `ServerPlayerGameModeMixin`, `WorldBorderMixin`, `SignBlockEntityMixin`, `EnchantingTableBlockEntityMixin`, `LevelTicksMixin`, `BlockItemMixin`, `TallBlockMixin`, `ScaffoldingBlockItemMixin`, `PistonBaseBlockMixin`, `PistonMovingBlockEntityMixin`, `FallingBlockEntityMixin`, `HopperBlockEntityMixin`, `LevelChunkMixin`, `ServerExplosionMixin`, `VibrationListenerMixin`, `SculkSensorVibrationUserMixin`, `AbstractBedBlockMixin` and `BedBlockMixin` make blocks on the [deck](#deck) work.

Only the game client applies the [client mixin config](../../src/client/resources/superhappyghast.client.mixins.json):

- `HappyGhastRendererMixin` sets the texture, with the shooting or snoring face, the worn armour, the shields and the transformation turn.
- `HappyGhastModelMixin` shrinks the body inside worn [armour](#armour), and `RopesLayerMixin` draws ropes around it.
- `ClientPacketListenerMixin` opens the equipment screen from vanilla's mount screen packet and names the leave key in the boarding prompt.
- `KeyboardInputMixin` withholds sneak from the server while riding a Happy Ghast.
- `HappyGhastDescendMixin` lowers the pilot's ghast while the descend key is held.
- `LocalPlayerMixin`, `LevelRendererMixin`, `ClientLevelMixin`, `LevelEventHandlerMixin`, `ParticleMixin`, `ParticleEngineMixin` and `VibrationSignalParticleMixin` aim at, outline and sound [deck blocks](#deck) on the ghast, and show their particles. `MultiPlayerGameModeMixin`, `BlockStatePredictionHandlerMixin` and `MinecraftMixin` predict clicks on them.
- `HappyGhastFlightMixin` flies the ghast this client's player pilots in fly mode.
- `CameraMixin` and `LivingEntityRendererMixin` tilt the pilot's view, the ghast and its riders. `CameraMixin` also records where the pilot's eyes are, for aiming in third person, places the [pilot's camera](#pilots-camera), and turns the pilot's look to the cross once the camera is in place.
- `HudMixin`, `MinecraftMixin`, `EntityViewMixin` and `PilotUseMixin` show the crosshair in the pilot's third-person view and make clicks and used items go to what it covers.
- `EntityRendererMixin` draws the four ropes of a hanging boat or animal to the ghast's corners as drawn, and lights the ghast and its riders with deck blocks.
- `MouseHandlerMixin` sends the mouse to the flight cursor in fly mode. It also moves the cursor toward its target every frame, and sends scrolling to the pilot's camera or the aiming circle.

The [compatibility mixin config](../../src/client/resources/superhappyghast.compat.mixins.json) holds optional mixins into other mods, in the `client.compat.mixin` package. They do nothing when those mods are missing. `client.compat.LambDynamicLightsSupport` is an entry point that only LambDynamicLights calls.

## Firing a shot

Each tick the front rider's client feeds the key's state to a `ChargeMeter`. On release it sends the charge as a power from 0 to 100. The server checks the rider in the front seat and ignores duplicate requests for that ghast in the same tick. It then casts a ray from the rider's eyes along their view, or along the direction the client sends, up to 128 blocks. That points through the cursor in [fly mode](#hover-and-fly-modes), and at what the crosshair covers in the [pilot's third-person view](#pilots-camera). The ray stops at blocks that would stop a projectile, and at unloaded chunks so it never loads them. The server spawns a `ChargedFireball` whose `FireballStrength` comes from the charge. It starts at the ghast's mouth and aims at the hit point, or along the rider's look vector on a miss. The ghast owns the vanilla fireball, so its passengers are excluded from the initial collision check. A nearby explosion can still cause damage.

After a shot, the server sends `ghast_shot` with the ghast's ID to modded players tracking it. Each client shows the ghast's shooting face for 10 ticks.

### Charged shots

The charge reuses vanilla's horse jump design without pretending the ghast is a jumping mount. The [design report](../research/charged-shot-design-2026-12-14.md) explains the choice and includes a class diagram.

- `charge.ChargeMeter` reproduces the horse curve and adds a cooldown. It implements `charge.ChargeIndicator`. Both are plain Java in the shared source set, and JUnit tests cover them.
- `client.ChargeBar` implements vanilla's `ContextualBar` with the jump bar sprites. `client.ChargeBarHud` replaces Fabric's `INFO_BAR` and `INFO_BAR_FOREGROUND` elements. It shows the bar when a supplier returns an indicator. An indicator can ask for an all-orange bar, which repeats the orange end of vanilla's sprite.
- `ChargedFireball` extends vanilla `Fireball`. It syncs its size to clients, scales its hitbox, and applies the impact damage and explosion power from its `FireballStrength`. `client.ChargedFireballRenderer` draws it like a vanilla large fireball, scaled by size.

### Mouth position

[HappyGhastMouth](../../src/main/java/io/github/mcchicken811/superhappyghast/HappyGhastMouth.java) treats the ghast as a rigid body. The mouth has a fixed position in the body frame, taken from the vanilla model and texture. The textures centre the mouth on the front face, 4.5 model pixels below the body's middle. `bodyToWorld` builds the transform: turn about the body's centre by `GhastFrame.rotation`, then scale.

| Ghast | Mouth relative to the feet, facing forward |
| --- | --- |
| No harness | 0.879 blocks up, 2.0 forward |
| Harness (the model shrinks the body to 93.75%) | 0.949 blocks up, 1.875 forward |

`GhastFrame.rotation` is the body's yaw, or its whole attitude in [fly mode](#hover-and-fly-modes) and while levelling out, plus any transformation turn. Anything fixed to the body should use `GhastFrame`, so it follows every turn.

### Shooting face

The Ghast's `ghast_shooting.png` and the Happy Ghast's texture share one body layout. The Happy Ghast's texture is twice as tall, with the body in the top half. [HappyGhastShootingFace](../../src/client/java/io/github/mcchicken811/superhappyghast/client/HappyGhastShootingFace.java) builds `superhappyghast:textures/entity/happy_ghast_shooting.png` by copying the Ghast texture into the top half of a square image. The texture manager rebuilds it on every resource reload, so it follows resource packs, and the mod ships no Mojang art. [HappyGhastRendererMixin](../../src/client/java/io/github/mcchicken811/superhappyghast/client/mixin/HappyGhastRendererMixin.java) records the shooting state on Fabric's render state data and returns the generated texture for adult ghasts while it is set.

Place gameplay logic that must work on a dedicated server in `src/main/java`. Keep references to client-only Minecraft classes in `src/client/java`. Client code can use shared classes. Shared code must remain loadable without client classes.

When changing entry points, update this sequence alongside the metadata. Check both launch paths using the [setup guide](../code-base-setup.md). The discovery test checks mod availability, while launch logs show which initializers actually ran.

## Forms and feeding

The `form` package holds the feature, and the [design report](../research/ghast-forms-design-2026-12-14.md) covers it in detail.

- `GhastForm` lists normal, bone and dragon. Each has its food, its sleep food tag, particle and `ShotFactory`. `GhastFireballs` asks the current form for its projectile, so bone ghasts fire `SoulFireball` and dragon ghasts fire `ChargedDragonFireball`.
- `GhastFormState`, an immutable record, holds the form, the feeding streak and the transformation start. The `FORM` attachment saves it and syncs it to clients. `RideHistory` stays on the server in the `RIDE_HISTORY` attachment.
- `GhastFeeding` handles right-clicks through Fabric's use callbacks. `HappyGhastMixin` calls its `tick` each server tick, which records riders and runs the transformation.
- The transformation turn feeds both the renderer's body yaw and `HappyGhastMouth.bodyToWorld`, so shots follow the turning mouth.
- On the client, `GhastFormTextures` builds the bone and dragon textures, idle, shooting and snoring, with `GhastSkinPainter`, which swaps each of vanilla's tones for one of the form's, the normal form's snoring frames, plus the soul fireball texture. `BillboardProjectileRenderer` draws the soul and dragon fireballs at their size. For the soul fireball it replaces vanilla's orange burning overlay with the same flame quads drawn from soul fire sprites.

## Sleeping

The `sleep` package and its [design report](../research/ghast-sleep-design-2026-12-17.md) cover the feature.

- `GhastSleep` counts a ghast's sleep in the saved, server-only `sleep_ticks` attachment, and tells clients only whether it sleeps, through the synced `asleep` attachment. `GhastFeeding` adds a minute for each of the form's sleep food.
- `HappyGhastMixin` counts a sleeping ghast in vanilla's `scanPlayerAboveGhast`, so vanilla's still timeout holds it still. Don't stop a ghast's movement any other way. When someone takes the front seat, `addPassenger` wakes it and asks vanilla's question again, so the pilot can steer at once.
- `client.GhastSleepClient` works out each ghast's breath from its own tick count, picks the snoring frame, and makes the `SNORE` particles in time with it. `client.SnoringFacePainter`, plain Java, draws the frames from vanilla's texture. `scripts/SnoreParticleArt.java` draws the particle's sprite.

## Armour

The `armor` package and its [design report](../research/ghast-armor-design-2026-12-15.md) cover the feature.

- `GhastArmor` registers one item per `GhastArmorMaterial`, with horse armour stats bound to the chest slot, since the body slot holds the harness. `GhastArmorItem` says which enchantments a piece takes, from the tag `happy_ghast_armor`.
- `HappyGhastMixin` implements `HasCustomInventoryScreen`, so the inventory key opens the screen while riding. It also wears the chest slot down in `hurtArmor`.
- The screen reuses vanilla's mount screen packet and `AbstractMountInventoryMenu`. `HappyGhastInventoryScreen` draws the horse layout with a smaller portrait.
- `GhastArmorClient` draws worn armour with vanilla's `SimpleEquipmentLayer` on the `happy_ghast_body` layer, with `GhastArmorModel`: a shell between the skin and the harness. The harness never moves. The body shrinks to make room, so anything drawn from the body's transform, such as shields, must undo that with `GhastArmorModel.SQUEEZE` when `wearsArmor` is true. `scripts/GhastArmorArt.java` draws its textures and the item icons, which are checked in.

## Rider controls

The [design report](../research/rider-controls-design-2026-12-15.md) explains why sneak is withheld on the client rather than ignored on the server.

- `client.ModKeys` holds the controls screen group that every key of the mod belongs to.
- `client.RiderControls` registers **Descend** and **Leave** under the `RIDING_HAPPY_GHAST` key context. The context is active in game while riding a Happy Ghast on a server that advertises `leave_ghast`, and it conflicts only with itself.
- Pressing Leave sends `LeaveGhastPayload`, after `FlightControls` has levelled and stopped the ghast if its pilot was in [fly mode](#hover-and-fly-modes). The server dismounts the sender if they ride a Happy Ghast.
- `KeyboardInputMixin` clears the sneak flag in that context, so the server never dismounts the rider for sneaking. Unmodded clients and vanilla servers keep vanilla behaviour.
- `client.HoverSteering` and `flight.HoverTurn` hold the hovering ghast's heading until its pilot moves it, through `HappyGhastHoverMixin`. Everywhere but on the pilot's client, `HappyGhastFollowMixin` keeps the heading that client sends. So the ghast's heading and its pilot's look can be far apart.
- `HappyGhastDescendMixin` subtracts vanilla's jump lift from `getRiddenInput` for this client's pilot. The pilot's client moves the ghast, so descending needs no packet.

## Shields

The `shield` package and its [design report](../research/ghast-shields-design-2026-12-15.md) cover the feature.

- The `MOUNTS` attachment holds twelve positions, numbered by `ShieldSide`, saved and synced to every client. The front's middle position, in front of the mouth, always stays empty, so eleven hold shields. The `GUARD` attachment holds a `ShieldGuard`: raised, when it changed and the last block. It is synced but not saved.
- `HappyGhastInventoryMenu` passes `ShieldMountContainer`, a live view of the eleven mountable positions in `MOUNTS`, as vanilla's mount container. Vanilla's shift-click logic then fills the shield slots.
- The pilot's client sends `RaiseShieldsPayload` when the B key's state changes. `GhastShields.tick` lowers the shields when that pilot leaves the front seat.
- `HappyGhastMixin.deflection` asks `GhastShields.deflection`. When a raised shield covers the projectile's side and third, it returns vanilla's `REVERSE`. On the server it also plays the block sound, wears the shield and starts the cooldown.
- Other attacks go through vanilla's `LivingEntity.hurtServer` and `applyItemBlocking`. For the time of one attack, `HappyGhastMixin` holds a `ShieldBlock`, from `GhastShields.facing`, and passes that shield off as the item the ghast blocks with. Vanilla decides what is blocked. Don't add rules for kinds of damage here: use the shield item's `BlocksAttacks` component and the damage type tags.
- `blockUsingItem` is where vanilla disables a player's shield. There the ghast calls `GhastShields.strike`, which wears down the synced, unsaved `HEALTH` attachment, a `ShieldHealth`. `GhastShieldsClient.healthShown` gives it to the HUD's charge bar.
- `BodyPush` keeps players and mobs out of the body, from vanilla's `doPush`. It runs on both sides, because each client moves its own player.
- `GhastShieldsClient` resolves each shield with vanilla's `ItemModelResolver` and draws it from a render layer in body-model space. The raise and recoil come from `ShieldGuard` and game time.

## Mobs that attack ridden ghasts

See the [design report](../research/ghast-mob-target-design-2026-12-16.md). `RiddenGhastTargetGoal` is added to every mob when it loads, through Fabric's `ServerEntityEvents.ENTITY_LOAD`. It watches the mob's target and sometimes replaces a player on a ghast with the ghast. Don't change how particular mobs find targets.

## Seats

The `seat` package and its [design report](../research/ghast-seats-design-2026-12-15.md) cover the feature.

- The `SEATS` attachment holds a `SeatMap` of rider UUID to seat, numbered as vanilla's passenger attachment points: front, right, back, left. It is synced to clients and not saved.
- `HappyGhastMixin` takes over vanilla's private `doPlayerRide`. `GhastSeats.board` turns the player's look ray into a seat, and stays off if that seat is taken. Otherwise it boards through `startRiding`, and the `addPassenger` hook records the seat. `removePassenger` frees it.
- `getPassengerAttachmentPoint` places each rider at their own seat. A wrapper in `getControllingPassenger` returns the front seat's rider instead of the first passenger, and `ShootFireballPayload.frontSeatMount` checks the seat.

## Deck

The [free building report](../research/ghast-deck-grid-design-2026-12-15.md) describes the design. The reports on the [first spots](../research/ghast-deck-design-2026-12-15.md) and the [working blocks](../research/ghast-deck-blocks-design-2026-12-15.md) came before it.

- `DeckGrid` is the grid of cells in the ghast's frame, with the limit and the seats' cells. `GhastFrame` converts between the world and that frame, which follows the ghast's drawn body, including the transformation turn. Seat clicks use it too.
- Every ghast has a `DeckRegion`: block positions above any normal world, one for each cell, where neighbouring cells are neighbours. Mixins on `Level` and a few other classes answer for them, so block code, menus and packets work there unchanged. **Never use such a position as a place in the world:** convert it with `DeckRegion.toWorld` or `centre`.
- `DeckBlock` holds a working block with its block entity. `DeckBlocks.of` returns a ghast's blocks on this side, and changes, ticks, counts and syncs them. To change one, call `Level.setBlock` at its anchor. Some mods ask the chunk instead of the level, so `LevelChunkMixin` answers there too. `DeckBlocks.near` finds ghasts by their builds, which can reach far past their hit boxes.
- `DeckCollision` makes blocks solid for entities and projectiles, and lets them act on who touches them. `DeckPose` turns their boxes into the world, exactly at quarter turns. `DeckTerrain` stops a ghast when its blocks meet the world's. They change nothing while no ghast in the level has blocks.
- `GhastDeck` has the rules for players: `refusal` says why a block can't be placed, and `clip` finds what the crosshair aims at. `DeckGrid.canBuildAgainst` says which faces of the body take blocks: the top, and the left, right and back where the harness covers them. Ask it rather than checking for `Direction.UP`. `DeckRules` has the block tags. `DeckView` turns a player's look into the ghast's frame during a click.
- The `DECK` attachment holds each cell's block, saved and synced. `DATA` holds block entities and `TIMERS` scheduled ticks, both saved and not synced. `DeckKeys` names cells in saves and moves blocks from older ones.
- `GhastSeats.isOpen` treats a seat that blocks close as taken, and `canAddPassenger` refuses riders when no seat is open.
- `DeckLight` spreads the blocks' light from cell to cell ([design](../research/deck-block-light-design-2026-12-17.md)). Ask `DeckBlocks.light` for the light in a cell, or the level at its anchor. `client.DeckView` shows vanilla's block renderer the blocks with that light and their turned shading.
- `DeckExplosion` adds the blocks that a blast reaches to vanilla's own list, and `DeckVibrations` passes game events on to sculk sensors there ([design](../research/deck-vanilla-parity-design-2026-12-17.md)). When vanilla acts on a place in the world, hand it the ghast's block by its anchor in the same way, instead of adding rules for single blocks.
- `DeckBeds` keeps those who sleep on a ghast in their beds, and `client.DeckSleepers` draws them there ([design](../research/deck-beds-design-2026-12-17.md)). Vanilla stores a sleeper's bed by its anchor, so never use that as a place in the world.
- `GhastDeckClient` draws the blocks, raises the light on the ghast and its riders, and lets the crosshair hit blocks, and with a block in hand the faces of the body that take blocks.

## Hover and fly modes

The `flight` package and its [design report](../research/ghast-flight-modes-design-2026-12-15.md) cover the feature. Hover mode is vanilla's movement with the steering and keys of the [rider controls](#rider-controls). Everything below is fly mode.

- Each side keeps a `FlightAttitude` per ghast, advanced at the end of its tick. It is a quaternion from the body frame to the world in fly mode and while levelling out, and inactive otherwise. `GhastFrame`, the seats, `client.FlightTilt` and `client.FlightCamera` all read it.
- The pilot's client flies the ghast. `client.FlightControls` steps `FlightModel` from `HappyGhast.tickRidden` and moves it in `travel`. Vanilla's vehicle packet carries the position, and `FlyPayload` carries the attitude and boost each tick.
- Shots aim through the cursor. `client.FlightAim` works out its direction from the field of view and camera, and `ShootFireballPayload` carries it. The server casts the ray, and falls back to the ghast's face.
- With auto-aim on in `client.ClientConfig`, `FlightAim` also locks onto a hostile mob inside the `AimCircle`. The option is the player's own and never reaches the server. `ShotFlight` works out where to aim ahead of it and `AimSway` unsteadies the aim. The shot carries the mob's ID and the aim's offset from it, and the server checks the mob before using them. `client.FlightCrosshair` draws the circle, the second ring when there is a target, and the cross where the shot goes, plus the line to the middle of the screen if `ClientConfig.cursorLine` is on.
- The crosshair's shapes invert what is behind them, and inverting a pixel twice undoes it. So `flight.CrosshairPixels`, plain Java, joins them into rows of pixels without overlaps, and `client.InvertedPixels` draws those as one HUD element with vanilla's invert pipeline. Add new shapes to `CrosshairPixels` rather than drawing them separately.
- `GhastFlight` checks the pilot, drains the saved `STAMINA` attachment during a boost and syncs the `ATTITUDE` attachment. Removing `ATTITUDE` ends fly mode, and each side then levels out on its own.
- The boost and fly mode descend keys use the `FLYING` key context, separate from the riding keys, so they can share keys with them.
- The pilot's client follows its own flight instead of the synced attitude, so it sees no delay.
- Every frame and tick, `client.FlightControls` turns the pilot's look to the cross, so vanilla aims items, reach and attacks there. The camera has its own rotation. Use `GhastFlight.face` for the way the ghast faces, not the pilot's look.

## Inertia

The `inertia` package and its [design report](../research/ghast-inertia-design-2026-12-16.md) cover the feature.

- `BlockMasses` reads what blocks weigh from data packs, in [Valkyrien Skies' format](../research/block-masses-2026-12-16.md). Only the server has them.
- `DeckBlocks.mass` adds up the `BodyMass`, a mass, a centre of mass and an inertia tensor, whenever a block changed. `GhastInertia.tick` puts it in the synced `BODY_MASS` attachment.
- `Handling` turns what the controls ask for into a force and a torque, and those into accelerations. Anything that moves or turns a piloted ghast should go through it, or divide by its slowdowns. The [turning strength](../research/single-ghast-torque-design-2026-12-17.md) includes the offset between the ghast's middle and its loaded centre of mass. Fly mode uses the full matrix, hover steering uses the yaw component and levelling out uses the slowest axis.
- **A piloted ghast's `getDeltaMovement` is the velocity of its centre of mass.** When it turns, its position also moves by a swing round that. Use `GhastInertia.move` to move it, or compare positions to see how far it went.
- `FlightModel` uses it in fly mode. `GhastInertia.hover` wraps vanilla's movement in hover mode, and `HoverTurn` turns there.

## Pilot's camera

See the design reports on [where it stands](../research/pilot-camera-design-2026-12-15.md) and on [its motion and zoom](../research/flight-camera-dynamics-design-2026-12-16.md).

- `client.PilotCamera` switches the view when this client's player takes or leaves the front seat, with `flight.PilotViewSwitch`, and says where the camera stands.
- `flight.PilotFraming` works out where the camera stands from the corners of the ghast, its pilot and its blocks, the field of view and the window. While hovering it keeps the middle of the screen free. In fly mode `centred` puts the middle of the ghast and its build there, and `PilotCamera` eases between the two. It knows nothing of Minecraft, so JUnit covers it. `flight.CameraZoom` holds the zoom, which it applies.
- `flight.ChaseMotion` lets the camera trail the ghast, on top of that place. It moves on once a tick from the ghast's turn and movement, and `flight.CameraLag` gives the exact state for any moment within the tick. Don't add up frames instead: the result would depend on the frame rate.
- In fly mode the camera doesn't look where the ghast faces. For the ghast, use `GhastFlight`. For the picture, use `gameRenderer.mainCamera()`. Never steer by the camera.
- The camera isn't at the pilot's eyes. To find what the crosshair covers, use `FlightAim.line` and `covered`. They follow the line of sight from the camera as it drew the last frame, which is what the player saw.
- `client.PilotPick` lends that direction to vanilla's search for what the crosshair hits and to using items. `GhastDeckClient.pick` searches the pilot's own ghast from the camera while hovering. In fly mode it leaves that ghast out, because the cross is in front of it.

## Rocket boosts

The `rocket` package and its [design report](../research/ghast-rocket-boost-design-2026-12-15.md) cover the feature.

- `GhastRockets.use` starts a boost from the item, block and entity use callbacks, on the pilot's client at once and on the server for everyone else. The `BOOST` attachment holds its start, duration and angle, synced and not saved.
- Clients count a boost's ticks themselves. Don't time short effects by comparing a synced game time with the client's: while a server lags, the clocks can be seconds apart.
- The angle comes from the pilot's keys and look when a boost starts, and belongs to the ghast's frame. The client sends it in `AimRocketsPayload` before it uses the rockets. The pilot's client adds the push, in `travel` for hover mode and through `FlightModel.velocity` for fly mode.
- `client.GhastRocketsClient` draws the rockets from a render layer, and every client sprays their sparks.
