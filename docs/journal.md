**Created** 2026-12-14 20:05:32 UTC

**Last modified** 2026-12-18 00:27:49 UTC

# Development journal

**Journal entries must appear in reverse chronological order, with the newest at the top and the oldest at the bottom.**

Use a UTC timestamp and a short title for each entry. Record what changed, why, how it was checked, and any bugs,
flaky tests, workarounds, or open issues relevant to the next contributor.

## 2026-12-18 00:27:49 UTC — Mod description

- Replaced the generic description in [Fabric metadata](../src/main/resources/fabric.mod.json) with the owner's wording, “The mod that makes the happy ghast you had always wanted”. Rebuilt the JAR offline and verified that the packaged description matches exactly.

## 2026-12-18 00:23:04 UTC — Extra turning torque for a single Happy Ghast

- At the owner's request, ported the [single-ghast calculation](research/single-ghast-torque-design-2026-12-17.md) from `53150b4` onto `main` at `d8e31f6`. Kept the 3D offset term in fly mode, hover steering and levelling out. A centred load adds no extra torque. The port leaves linear movement alone and needs no chained ghasts.
- Two off-centre tests reproduced the missing torque before the port. Added coverage for a balanced load and for doubling the offset. The client test now waits for a measurable tilt before levelling out because a fixed roll duration can leave the ghast nearly upright.
- Torque, angular acceleration and all three slowdowns matched `53150b4` in 10,000 single-ghast cases. The offline build passed 150 unit tests and 136 server game tests. The inertia client test passed, including levelling out from 59° and flying with stone and gold loads. Verified the packaged controller and icon against the build outputs and resources.

## 2026-12-18 00:13:56 UTC — Better Happy Ghast Mod

- Renamed the mod in Fabric, Key Binds, startup messages and current documentation. Gradle produces `better-happy-ghast-mod-0.1.0-SNAPSHOT.jar`. Kept the `superhappyghast` ID, namespace and configuration path so existing data and settings continue to work.
- The offline build passed all 147 unit tests and 136 server game tests. The rider controls client test verified the new label on all eight bindings. Checked the packaged name, ID, key category and winking icon.

## 2026-12-18 00:10:07 UTC — Shading around the wink

- Refined the [icon](../src/main/resources/assets/superhappyghast/icon.png) at the owner's request. The lid now has grey edges and a raised cheek that meets the streak below it. Checked it at 256 and 48 pixels, rebuilt the JAR offline and verified the packaged PNG byte for byte.
- Used the built-in image generator with the vanilla face and this final prompt.

> Change just the eye on the viewer’s right of this Minecraft Happy Ghast texture to a playful wink. Draw a chunky dark grey pixelated closed eyelid like an upside-down U with broad stepped corners, shaded with the same middle grey edge pixels as the open eye. Make it feel sculpted into the cheek: fill the entire area IMMEDIATELY under that arch with a solid band of the face's light warm grey shading several pixels deep, merging into the existing rosy-grey hanging cheek streak just like under the open eye. Tuck a couple tiny pale wrinkle pixels at the outside corner. Match the contrast, chunky square pixels, soft palette and precise style of the existing face. Keep the other eye, forehead, smile and rest of the skin exactly as shown. Full bleed flat square texture. No visible grid lines, gradients, text or accessories.

## 2026-12-18 00:08:02 UTC — Winking Happy Ghast mod icon

- Added a [256 × 256 PNG](../src/main/resources/assets/superhappyghast/icon.png) to the shared resources and registered it in `fabric.mod.json`. The in-game textures are unchanged.
- Used the built-in image generator with the front face of Minecraft 26.4's Happy Ghast as the reference. The first draft had visible grid lines. The final prompt was “Make the Happy Ghast wink with a raised, stepped arch for the viewer’s right eye. Keep its sleepy left eye, smile, soft grey markings and square framing. Use crisp, seamless blocks of flat colour, with no visible grid lines, outlines between pixels, gradients, borders or text.”
- Checked the PNG at 256 and 48 pixels. The offline `jar` task passed and the icon at the path in the packaged metadata matched the source PNG byte for byte.

## 2026-12-17 03:26:30 UTC — Bone and dragon ghasts redrawn

- **Note: only the relevant client game tests were run,** at the owner's request: forms, sleep and armour layers. All unit tests and server game tests were run.
- **Request.** The owner found that the bone and dragon ghasts didn't match the style of Minecraft's textures since 1.14 and asked for them to be redrawn, shooting and snoring faces included, with mockups first. After the first mockups they asked for the idle eyes and mouth to be as faint as vanilla's. Extended the [forms report](research/ghast-forms-design-2026-12-14.md#revamped-skins) and FR-3, and updated FR-16 and the [sleep report](research/ghast-sleep-design-2026-12-17.md).
- **Change.** `GhastSkinPainter` swaps each of vanilla's tones for one of the form's instead of tiling the bone block or the Ender Dragon's scales over the body. Shapes, shading and resolution stay vanilla's. The stripes become grooves, the idle and snoring faces stay faint, and the shooting face glows in vanilla's soul lantern and Ender Dragon eye colours inside dark sockets. `GhastFormTextures` no longer reads the bone block or the dragon's texture.
- **Why the old ones didn't fit.** They mixed 2 by 2 grain with vanilla's 1-pixel detail, had flat colours with no ramp, and outlined glowing features in near black.
- **Owner's choices.** The redraw of both forms and all three faces, and faint idle features. **My choices.** The tone swap, the ramps, the grooves, the glow colours, and faint snoring faces, all shown in the mockups.
- **Checks.**
  - The mod's painter matched the approved mockups exactly, with no pixel different on any of the six faces.
  - The forms, sleep and armour layer client tests passed, and I looked at their pictures. The full offline build passed.
- **Open.** A resource pack with other tones for the Happy Ghast gets them sorted into the form's ramps by brightness.

## 2026-12-17 02:47:35 UTC — Sleeping ghasts

- **Note: the full client game test suite was not run for this change,** to save time. All unit tests, all server game tests and the client tests for sleep, forms, seats, armour, rider controls, shields and hover were.
- **Request.** The owner found that a Happy Ghast floats away once its riders get off. They asked that snowballs add a minute of sleep each, during which the ghast sleeps with a snoring face, a small animation and Zs, in the style of vanilla's Happy Ghast and textures since 1.14, and that taking the pilot's seat resets it. Then, that the bone and dragon ghasts get the same, and that they sleep on bones and end stone. Wrote the [design report](research/ghast-sleep-design-2026-12-17.md) and [FR-16](requirement/functional-requirement.md#fr-16--sleeping), and updated FR-3 and the [forms report](research/ghast-forms-design-2026-12-14.md).
- **Change.**
  - The new `sleep` package counts the sleep on the server and tells clients whether the ghast sleeps. Each form's sleep food is an item tag, `superhappyghast:sleep_food/<form>`.
  - A sleeping ghast holds still through vanilla's own still timeout, which `scanPlayerAboveGhast` now counts it for. A new pilot wakes it in `addPassenger`.
  - `SnoringFacePainter` paints three mouth frames from vanilla's texture, and the bone and dragon ghasts run them through their skin painter. `GhastSleepClient` animates the breath and makes the new `superhappyghast:snore` particle, whose sprite `scripts/SnoreParticleArt.java` draws.
- **Owner's choices.** Snowballs, bones and end stone, a minute each, a snoring face with a small animation and Zs, in vanilla's style, for all three forms, and the pilot's seat resetting the sleep.
- **My choices.** Riders in other seats don't wake it, and sleep food with a pilot aboard only heals. Feeds add up without a limit and count down while the ghast is loaded. Another form's sleep food is refused, so bone and dragon ghasts no longer eat snowballs. The drawing, the 4-second breath, three Zs per breath trailing to the side, and no sound. The design report lists the rest.
- **Checks.**
  - The full offline build passed with 136 server game tests, 4 of them new, and Javadoc built. All 147 unit tests passed.
  - `GhastSleepClientGameTest` passed: a real right-click with a snowball at the mouth, all three forms snoring through every frame, no movement with AI on, and a pilot who wakes it. I looked at its pictures, and at enlarged renders of every frame beside vanilla's face. The first pictures had the Zs crossing the eyes, so they now trail out to the side.
  - The forms, seats, armour, rider controls, shields and hover client tests passed.
  - Not run with other mods, on a dedicated server, or with two players.
- **For tests.** `ClientGameTestInput.lookAt` takes a block position or a yaw and pitch, not a point. Clients don't see entity tags, so tell entities apart some other way.
- **Open.** How the snoring looks and feels, and whether it needs a sound, is for the owner to judge. Nothing but the pilot wakes a ghast, not even damage.

## 2026-12-17 02:23:19 UTC — Building against the harnessed sides

- **Note: the full client game test suite was not run for this change,** to save time. All unit tests, all server game tests and the client tests for the deck, camera, seats and hover were.
- **Request.** The owner asked that players can also place blocks against the left, right and back sides of a ghast, two blocks down from the top, where the harness covers them. Before, only the top face took blocks. Extended the [free building report](research/ghast-deck-grid-design-2026-12-15.md#harnessed-sides) and [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Change.** `DeckGrid.canBuildAgainst` is the one rule for which faces of the body take blocks. `GhastDeck.clip` asks vanilla's `AABB.clip` which face the crosshair's ray goes in by, and the server's `use` check asks the same rule, so nothing else can be clicked. The client's "top face" names are now "body face", since the code covers the sides too.
- **Owner's choices.** The left, right and back, two rows down. The front takes nothing.
- **My choices.** The whole body cell is outlined, as on the top. Corner cells take blocks on both faces. Blocks on the sides don't close seats. A hovering pilot who can reach the back of their own ghast from the seat can build there too.
- **Checks.**
  - The full offline build passed with 132 server game tests, 1 of them new, and Javadoc built. All 147 unit tests passed, 1 of them new.
  - The deck client test has a new step with real clicks: it outlines both harness rows on the left and nothing below, and places planks on the left, right and back and a torch on the left. I looked at its pictures. The deck, camera, seats and hover client tests passed. The deck's server test ran in single player.
  - Not run with other mods.
- **For tests.** `standAt` in the deck client test rounds the player to the world's blocks, and the ghast isn't on that grid. So 3.4 blocks out can really be 2.9, inside the cell beside the body, and vanilla then refuses the block without a message. Stand 4.2 blocks out.
- **Open.** Raised shields press flat against the sides, so blocks there may look odd beside them. Two players weren't tested with this.

## 2026-12-17 01:58:41 UTC — Enchanting Happy Ghast armour in survival

- **Note: the full client game test suite was not run for this change,** to save time. All unit tests, all server game tests and two of the three armour client tests were. `GhastArmorLayersClientGameTest` wasn't, because the drawing didn't change.
- **Request.** The owner asked whether the armour takes what horse armour takes in creative mode, and to be told if an enchantment does nothing there. A temporary test showed that it already did, and which ones do something. They then asked for those, except Feather Falling, in survival, at the anvil and the enchanting table, and then for Unbreaking to be as weak as on the player's armour.
- **Change.** `GhastArmorItem` accepts the eight enchantments in the new tag `happy_ghast_armor`, through Fabric's `canBeEnchantedWith`. The pieces are as enchantable as the player's armour of their material, and in vanilla's tag `enchantable/armor`, which gives Unbreaking its rate for armour. Extended the [design report](research/ghast-armor-design-2026-12-15.md#enchanting) and [FR-5](requirement/functional-requirement.md#fr-5--armour-and-equipment-screen).
- **Kept from vanilla.** The table never offers the two curses. Creative mode's anvil still takes any book.
- **Checks.** The full offline build passed with 131 server game tests, 5 of them new. The armour's also passed with Lithium, C2ME, Krypton and FerriteCore. `GhastArmorEnchantingClientGameTest`, which enchants with a real click, and `GhastArmorClientGameTest` passed with Lithium, Sodium and Iris, before Unbreaking was made weaker, which only the server tests cover.
- **For tests.** Vanilla runs Thorns when a mob swings (`doHurtTarget`), not in `hurtServer`. Press the mouse with `InputConstants.MOUSE_BUTTON_LEFT`, not 0.
- **Open.** Other mods' enchantments for armour now fit the ghast's too. None was tried.

## 2026-12-17 01:26:48 UTC — Sleeping in beds on the ghast

- **Note: the full client game test suite was not run for this change,** to save time. All unit tests, all server game tests and the relevant client tests were.
- **Request.** The owner asked that beds on a ghast can be slept in, without setting a spawn point. Wrote the [design report](research/deck-beds-design-2026-12-17.md) and updated [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Change.** Vanilla does the sleeping. The mod lays players down where the bed is, keeps them in it while the ghast moves, and gets them up on the ghast. Beds are no longer only for show.
- **My choices.** A pilot can fly on while someone sleeps, and a ghast without a pilot holds still. Waking in fly mode seats the player. Beds explode at the ghast in the Nether and the End.
- **Checks.**
  - The full offline build passed with 126 server game tests, 6 of them new. They also passed with Lithium, C2ME, Krypton and FerriteCore.
  - The new `GhastDeckBedsClientGameTest` plays a whole night. It passed without other mods and with Lithium, Sodium and Iris, and I looked at its pictures. The deck, seat and first camera client tests passed with those mods.
- **For tests.** Set the time of day with a test environment, such as `night` and `noon`, and wait a few ticks for the sky. Test worlds don't advance the time, so a night only passes after `gamerule minecraft:advance_time true`. A ghast waits for people on it without end in its first 60 ticks.
- **Open.** Two real players weren't tested with this.

## 2026-12-17 01:08:51 UTC — Redstone with Lithium, TNT and sculk sensors on the ghast

- **Note: the full client game test suite was not run for this change,** to save time. All unit tests, all server game tests and the relevant client tests were.
- **Request.** The owner found that redstone and TNT don't work on a ghast and asked for general code. After a proposal they asked for the redstone fix, TNT, and both sculk sensors. Wrote the [design report](research/deck-vanilla-parity-design-2026-12-17.md) and updated [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Bug fixed.** With Lithium, redstone dust on a ghast never got power, because Lithium asks the chunk instead of the level. The owner's development client loads Lithium. The earlier tests passed with it, but none used dust.
- **Change.**
  - Chunks answer for a ghast's blocks.
  - Explosions reach a ghast's blocks, and TNT there breaks the ground and hurts the ghast. This relaxes the owner's rule that blocks on a ghast never affect the ground.
  - Sculk sensors on a ghast hear the world, and the world hears a ghast's blocks.
- **My choices.** That sounds cross too, and that the ghast's body weakens a blast as dirt does.
- **Checks.**
  - The full offline build passed with 120 server game tests, 6 of them new. They also passed with Lithium, C2ME, Krypton and FerriteCore, and the new ones in four more runs.
  - `GhastDeckParityGameTest` compares circuits and sensors on a ghast with the same on the ground, tick by tick.
  - `GhastDeckRedstoneClientGameTest`, `GhastDeckClientGameTest` and `GhastDeckLightClientGameTest` passed with Lithium, Sodium and Iris. I looked at the pictures of the first.
- **For tests.** Compare with the ground instead of testing single blocks. Tests that make noise or explode high above the arenas reach each other, so they have [environments](../src/gametest/resources/data/superhappyghast-test/test_environment/) of their own.
- **Open.** Crops and copper still don't change, and bone meal doesn't work. How it plays with two players wasn't tested, and speed wasn't measured.

## 2026-12-17 00:35:15 UTC — Light spreads between the blocks on a ghast

- **Note: the full in-game test suites were not run for this change,** at the owner's request, to save time. All unit tests and the relevant game tests were run. Run the full suites before a release.
- **Request.** The owner noticed that a lantern lit the ghast's whole body. They first asked how Minecraft and shaders handle block light and whether a neat fix is worth it, and then to try the proposal, with the ghast dimmer as well. After seeing it they kept it. Updated [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast) and wrote the [design report](research/deck-block-light-design-2026-12-17.md).
- **Change.** `DeckLight` spreads light from cell to cell by vanilla's rule. Deck blocks are drawn as vanilla draws moving blocks, with smooth light, so shader packs treat solid and cutout ones as terrain. The body gets the average light over its skin, and riders the light at their head.
- **My choices.** How the average is taken, the riders' light, and that grass and leaves take the biome's colour.
- **Checks.**
  - All unit tests passed, and Javadoc built. The deck's 48 server game tests passed, also with Lithium.
  - The new `GhastDeckLightClientGameTest` finds the same light in every cell as around the same blocks in the world. It passed alone, and with Sodium, Iris and each of Complementary, BSL and MakeUp. I compared the pictures.
  - `GhastDeckClientGameTest` passed alone and with Sodium, Iris, ImmediatelyFast, EntityCulling, MoreCulling and Complementary, and `GhastSeatsClientGameTest` passed.
- **For tests.** Leaves placed in the world without a log decay, so make them persistent.
- **Known issue.** With LambDynamicLights the ghast stays fully lit and its blocks hardly get darker away from a light, so the new test fails with it. The owner asked for a note in the README. The [compatibility report](research/mod-compatibility-2026-12-15.md#known-issue-with-lambdynamiclights) has the details and an idea for a fix.
- **Open.** Speed wasn't measured.

## 2026-12-16 20:32:48 UTC — Licences

- **Request.** The owner chose the MIT License for the mod, with LGPL-3.0 for the block masses, which are based on Valkyrien Skies 2's data.
- **Change.** Added `LICENSE` and `LICENSES/`, which the build puts in every JAR, and the licences in `fabric.mod.json`. `SOURCE.txt` now names the licence of the masses and lists what was changed. The [research](research/block-masses-2026-12-16.md#licence) says why. This settles the open question in the entry below.
- **Checks.** The full offline build passed with 114 server game tests. The JARs contain the licences, and the texts are those from gnu.org. No client game tests were run, because no code changed.
- **Owner's decision.** The copyright line names mcChicken811, the project's Git user.

## 2026-12-16 20:28:39 UTC — Inertia from the ghast's blocks

- **Request.** The owner asked for inertia: a mass and an inertia tensor updated for every block placed or destroyed, accelerations for position and rotation with the controls going through them, damping or a controller so that the controls still mean roughly the same, and a map of block masses that other mods use. After a first version, where the ghast pushed harder the more it carried, they asked for that to go, so that a load is felt in full. Then they asked for it to turn about its centre of mass, to follow real physics. Added [FR-15](requirement/functional-requirement.md#fr-15--inertia), the [design report](research/ghast-inertia-design-2026-12-16.md) and the [research on block masses](research/block-masses-2026-12-16.md).
- **Change.**
  - The new `inertia` package weighs the blocks on the server and syncs the result. `Handling` turns what the controls ask for into a force and a torque, and those into accelerations.
  - Fly mode, hovering, rockets, levelling out and stopping use it. Top speeds are unchanged.
  - Masses come from data packs in Valkyrien Skies 2's format. The mod ships a map with its values, with ours for newer blocks.
- **My choices.** It pushes through its centre of mass, so speeding up doesn't turn it. A hovering turn now runs on for a moment after the pilot lets go. The design report lists the rest.
- **For the owner.** The map follows an LGPL-3.0 project, which `SOURCE.txt` credits. This mod has no licence yet. Choose one before a release and check that it fits.
- **Checks.**
  - The full offline build passed with 114 server game tests, 2 of them new. The inertia, deck and flight server tests also passed with Lithium, Krypton and FerriteCore, with the first version.
  - Every client game test passed with the first version, except the two-player test, which needs the EULA flag.
  - **The full client suite was not run again after the push was made constant and the ghast turned about its centre of mass,** at the owner's request. `GhastInertiaClientGameTest` and `GhastCameraBuildClientGameTest` were, and passed.
  - JUnit checks that a free body keeps its angular momentum, that a lopsided ghast's centre of mass keeps its course while it turns, that 400 random builds settle without swinging past, and that a bare ghast flies in fly mode as before.
- **Bugs found by the tests.** The first hover turn started with a jerk and ran on too far. Its responses are now the fastest that can't swing past. And a heavy ghast couldn't climb, or with gold move at all, because vanilla stops movement below 0.003 blocks a tick. Loaded ghasts now keep it.
- **For tests.** After a long flight, bring the player back and wait before boarding a new ghast.
- **Open.** How it feels is for the owner to judge. Large builds are now very slow to turn in fly mode: a stone house 10 times slower than a bare ghast, a 50-high stone tower 500 times. And with such a tower the pilot swings round a point 21 blocks above. A larger `GHAST_MASS` makes every load count less. Knockback ignores the mass, and multiplayer wasn't tested with this.

## 2026-12-16 18:21:03 UTC — Mobs attack the ghast of a player they are after

- **Request.** The owner asked that a mob that targets a player on a ghast targets the ghast instead 66% of the time, each time it starts to come after them, with vanilla's code or Fabric API where possible. Added [FR-14](requirement/functional-requirement.md#fr-14--mobs-attack-ridden-ghasts) and the [design report](research/ghast-mob-target-design-2026-12-16.md).
- **Change.** `RiddenGhastTargetGoal`, a vanilla goal that Fabric's entity load event gives to every mob. One mixin, into `StopAttackingIfTargetInvalid`, keeps piglins, brutes, creakings and breezes from dropping the ghast at once.
- **My choices.** Riders in any seat count, getting on counts as a new target, neutral mobs are included, and a mob stays with the ghast when its rider gets off.
- **Checks.** The full offline build passed with 112 server game tests, 4 of them new. The new tests and the shields' also passed with Lithium, Krypton and FerriteCore. The brute's test fails without the mixin. **No client game tests were run,** because only the server changed.
- **For tests.** Vanilla's mock player in the level is always creative, and mobs ignore those. `MockPlayers.survivalInLevel` makes one they find.
- **Open.** Whether 66% feels right in play, and how fast a ghast without shields now dies at night, is for the owner to judge.

## 2026-12-16 18:08:33 UTC — Shields block melee and more, shield health, and keeping others out

- **Request.** The owner asked that raised shields block melee attacks and everything else a player's shield blocks, with vanilla's code where possible. Attacks that disable a player's shield, such as an axe's, should take a fifth of a shield health, shown on an all-orange charge bar, that refills 6 seconds after the last hit. They also asked that the ghast push others out of its body harder, so nobody attacks from past the shields. Updated [FR-7](requirement/functional-requirement.md#fr-7--mounted-shields) and the [design report](research/ghast-shields-design-2026-12-15.md#blocking-other-attacks).
- **Change.**
  - For the time of one attack, `HappyGhastMixin` passes the facing shield off as the item the ghast blocks with. Vanilla's damage code does the rest.
  - `ShieldHealth` is shared by all the shields. At nothing left they break for as long as vanilla would disable a player's shield, and come back whole.
  - `BodyPush` adds to vanilla's pushing from `doPush`.
  - The orange bar repeats the orange end of vanilla's own sprite.
- **My choices.** One health for all shields, what breaking means, the refill speed of a fifth a second, that any block puts it off, when the bar shows, and that the shared 5-tick cooldown counts for every attack. The design report lists them all.
- **Bug fixed on the way.** Beside a ghast standing at an angle, an attacker can be within a corner of its turned body, and counted as standing underneath. A test that goes round a turned ghast found it.
- **Checks.**
  - The full offline build passed with 108 server game tests, 7 of them new. The shield tests also passed with Lithium, Krypton and FerriteCore.
  - The client game tests for shields, seats, rider controls, hovering, forms, fireballs, ropes, armour, the deck and rockets passed, and `GhastFlightClientGameTest`. The deck's server test ran in single player. I looked at the screenshots of the bar.
  - **Not run:** the camera tests, the other flight tests and the two-player test.
- **For tests.** `spawnWithNoFreeWill` leaves a mob its physics, so it can be pushed. `getServerPlayer` only works on the server thread.
- **Open.** Two players fighting over a ghast haven't been tested. How strong the push and how fast the refill feel is for the owner to judge.

## 2026-12-16 17:45:29 UTC — An option for the line to fly mode's circle

- **Note: the full in-game test suites were not run for this change.** The owner asked for the unit tests and the relevant in-game tests only. Neither the other client game tests nor the server game tests were run.
- **Request.** The owner asked for a config option that enables the line from the circle to the middle of the screen in fly mode, off by default. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), [FR-11](requirement/functional-requirement.md#fr-11--client-options), the [design report](research/ghast-flight-modes-design-2026-12-15.md), the introduction, the architecture, the setup guide and the README.
- **Change.** `cursorLine` in `config/superhappyghast.json`, `false` by default. Until now the line always showed, so it disappears for everyone who doesn't turn it on. The option applies in every view, the next time the pilot enters fly mode.
- **Checks.** All unit tests passed, and Javadoc built. Two client game tests passed: `GhastFlightCrosshairClientGameTest`, which compares the crosshair's pixels with the line on and then checks that nothing is drawn there by default, and `GhastFlightLockClientGameTest`, which covers the options file.
- **For tests.** Tests that expect the line must turn the option on before entering fly mode.

## 2026-12-16 17:32:28 UTC — Fly mode looks at the middle of the ghast and its build

- **Request.** The owner asked that the pilot's third-person camera in fly mode point at the geometric centre of the ghast and its build, instead of above or beside them. Hover mode stays as it was, with a smooth transition between the two. Updated [FR-13](requirement/functional-requirement.md#fr-13--pilots-third-person-view) and the [design report](research/pilot-camera-design-2026-12-15.md#centred-in-fly-mode).
- **Change.**
  - In fly mode `PilotFraming.centred` puts the camera straight behind the middle of the box around the ghast and its blocks. `PilotCamera` eases between that place and hover mode's.
  - The camera swings round that middle when it trails, so a tower doesn't slide across the screen in a roll. Zooming stops short of the build.
- **My choices.** The camera moves behind the middle rather than turning toward it, so the view still points where the ghast flies. The middle is that of the box, without the pilot. Clicks in fly mode go past the pilot's own ghast and build, which the cross is now in front of. So blocks on it can't be clicked in that view.
- **Bug avoided.** The line of sight now starts inside the pilot's own ghast, and vanilla's entity search counts any box it starts in. `FlightAim.covered` leaves out everything on the pilot's mount.
- **Checks.** The full offline build passed with 101 server game tests, and every client game test passed. The two-player test was skipped, because it needs the EULA flag, and the deck's server test ran in single player. I looked at screenshots of the builds, the transition, the manoeuvres and the zoom.
- **For tests.** `pressKey` and `takeScreenshot` let the game go on, so don't use them while measuring movement per tick. After long flights, the world's origin may not be loaded for a new ghast.
- **Open.** The ghast now hides what is straight ahead, and the cross is hard to see on a grey harness. How it feels is for the owner to judge. Other mods and shaders weren't tested with this.

## 2026-12-16 16:37:06 UTC — Camera, crosshair, armour and two-player test merged

- **Request.** The owner asked for a moving flight camera with zoom, an inverted flight crosshair and floating armour, each in its own worktree, and for me to merge the work and its documents. `feat/flight-camera`, `feat/inverted-crosshair` and `feat/armor-layer` are now in `feat/flee-mode`. The entries below describe each.
- **Checks on the merged code.**
  - The full offline build passed with 101 server game tests, and every client game test passed, including two players on a server.
  - The camera, flight, armour, building and collision client tests passed with Sodium, Iris, Lithium, ImmediatelyFast, EntityCulling, MoreCulling and Complementary shaders, after one fix to a test.
- **Test fixed.** With shaders, the new camera put the grainy edge of a shadow behind the circle in the crosshair test. Its grain changes every frame, which the test took for something drawn beside the lines. The cursor is now placed away from it, and the test passes with and without shaders.
- **For tests.** Two games fit in 8 GB of memory at once, in separate worktrees. One more than that swaps.
- **Open.** How the camera's motion and zoom feel is for the owner to judge. The crosshair is hard to see on middle grey. Shields, rockets, forms and armour are untested with two players.

## 2026-12-16 16:00:39 UTC — Flight camera and zoom finished

- **Request.** Finish the dynamic camera for fly mode and zooming by scrolling, saved unfinished below. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), [FR-11](requirement/functional-requirement.md#fr-11--client-options) and [FR-13](requirement/functional-requirement.md#fr-13--pilots-third-person-view), and wrote the [design report](research/flight-camera-dynamics-design-2026-12-16.md).
- **Change.**
  - The pilot's third-person camera trails the ghast's turns in fly mode, and its movement in both modes. The new option `cameraMotion` turns that off.
  - Scrolling in that view zooms between 0.35 and 2.5 times the automatic distance. It stays for later rides.
  - Aiming uses the camera of the last frame drawn, in every view but the front one. Before, it worked out where the camera would be, up to a tick ahead of the picture.
- **Decisions.** The owner decided that holding Left Alt while scrolling resizes the circle in fly mode. That it also switches items in hover mode is my default, as are the delays, the limits and the option.
- **Rule 10.** The owner's new rule, to follow vanilla and Fabric where possible, arrives with the merge. The report says what was used. Fabric's `ClientHotbarScrollEvents` wasn't, because it sees only whole steps and a trackpad would zoom in jumps.
- **For tests.** From behind, plain scrolling zooms now. Set the view before scrolling the circle: views carry over from one client test to the next, and the locking test failed that way until it set its own. To measure the camera, place it with `gameRenderer.update(DeltaTracker.ONE)` first, because the last frame can be from any moment of a tick.
- **Checks.** On the final code, the full offline `build` passed, with JUnit and 101 server game tests, and all camera, flight, hover, rocket and rider controls client tests passed in one run. Shots during hard turns passed within 0.1 blocks of what the cross covered. I looked at the screenshots of the manoeuvres and the zoom.
- **Open.** How the motion and the zoom feel needs a person, also on a real trackpad. Other camera mods, shaders and multiplayer weren't tested with this.

## 2026-12-16 15:52:21 UTC — Inverted flight crosshair finished

- **Request.** The owner asked for "the fly mode cross hair and circles should be made to invert the pixel colour instead of rendering as white (also remove their black outline)." This finishes the work saved below. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), the [design report](research/ghast-flight-modes-design-2026-12-15.md#the-crosshairs-colours), the architecture, the setup guide, the README and the compatibility report.
- **Change.** The circles, the line and the cross invert what is behind them with vanilla's own blend, and the dark edge is gone. Inverting a pixel twice undoes it, so `CrosshairPixels` joins all the shapes into pixels without overlaps, and `InvertedPixels` draws them as one HUD element.
- **Vanilla and Fabric first.** [Rule 10](project-rule.md). The blend, the HUD element's interface and the registry are theirs, with no new mixin or shader. Only choosing the pixels is our own. The design report says why.
- **Bugs found by the tests.** Rounding could leave out a pixel where a circle's edge fell exactly on pixel centres, and a level line one pixel thick could vanish.
- **Checks.**
  - The full offline build passed with 101 server game tests. The four flight client tests passed without other mods, and with Sodium, Iris, ImmediatelyFast and Complementary shaders. The new crosshair test also passed with only Sodium and ImmediatelyFast. The other client tests were not run.
  - The crosshair test compares pixels with and without the HUD in 62 pictures. I also looked at enlarged pictures over light, dark and grey backgrounds.
- **For tests.** Don't use grass blocks as a background. Covered ones turn to dirt at random and change the picture.
- **Open.** The crosshair nearly disappears on middle grey, such as sunlit smooth stone, or sunlit stone with Complementary. That comes with inverting. The owner can judge it in play.

## 2026-12-16 15:50:29 UTC — New project rules for working with agents

- **Request.** The owner asked for three rules in [project-rule.md](project-rule.md), which is the consent that Rule 1 needs: agents read the introduction and `docs/` before they start (Rule 11), no forks (Rule 12), and a one-hour prompt cache (Rule 13).
- **Why.** Forks carry the whole conversation with them. With the default cache of five minutes, agents that waited for a game test paid to load their whole conversation again.
- **Checks.** None needed, because no code changed. The logs of both running agents show that the one-hour cache is in use.

## 2026-12-16 15:47:00 UTC — Two players tested on a server

- **Request.** The owner asked to test building, riding and flying with two players, and slow connections. Extended the [free building report](research/ghast-deck-grid-design-2026-12-15.md#verification) and the [setup guide](code-base-setup.md#test-two-players).
- **Result.** Every scene passed on a fast and on a slow connection. Both players and the server agreed on blocks, places and headings, and the server took back no movement.
- **Bug fixed.** After two players clicked one square at once, the slower one saw a block too few in their hand. Vanilla has the same fault. On a ghast the server now sends the items again, with vanilla's own call.
- **Checks.** The two-player test passed. The full build and the client suite run once the open worktree branches are merged.
- **Lesson.** Java doesn't list `-XstartOnFirstThread` among a game's options, so a second game started from the first needs it added on macOS. The test server also has a whitelist.
- **Open.** Shields, rockets, forms and armour are untested with two players.

## 2026-12-16 06:28:31 UTC — Two-player test, saved unfinished

- **Change.** `GhastTwoPlayersClientGameTest` runs two games on a dedicated server, the second through `SecondPlayer`, and can delay it with `SlowLink`. Run it with `-PgameTests=twoplayers -PminecraftEula=true`.
- **Fixed.** When two players click one square at once, the slower one saw a block missing from their hand. The server now sends the items again with vanilla's `sendAllDataToRemote`.
- **Passed on a fast connection.** Building side by side, the race for one square, mining each other's block, sharing a chest, and holding still for someone standing on the ghast.
- **Not run yet.** Riding and flying together, joining late, and everything on the slow connection. The last change to the test was never run, and neither was the full build.
- **Settings.** `.claude/settings.json` keeps agents' prompt cache for an hour, because game tests often take longer than five minutes.
- **Next.** Finish these checks, then merge `feat/armor-layer` (finished, `299866c`), `feat/flight-camera` and `feat/inverted-crosshair` (both unfinished) from `.worktrees/`.

## 2026-12-16 06:28:31 UTC — Inverted flight crosshair, saved unfinished

- **Unfinished.** The agent was stopped because the usage limit was reached. Its work is saved as it stood. The final build and test runs were not finished or not checked, so run them before merging.

## 2026-12-16 06:28:31 UTC — Flight camera and zoom, saved unfinished

- **Unfinished.** The agent was stopped because the usage limit was reached. Its work is saved as it stood. The final build and test runs were not finished or not checked, so run them before merging.
- **Owner's decision.** In fly mode, Left Alt with scrolling resizes the circle, because plain scrolling zooms.

## 2026-12-16 06:12:25 UTC — Armour as a layer of its own

- **Request.** The owner asked for worn armour to appear "as a separate floating layer between the happy ghast bare skin and the harness layer", like armour that is worn. Before, it stood 0.02 blocks off the skin. Extended the [armour design report](research/ghast-armor-design-2026-12-15.md#the-worn-layer) and [FR-5](requirement/functional-requirement.md#fr-5--armour-and-equipment-screen).
- **Change.**
  - `GhastArmorModel` is a shell 0.05 blocks thick. Its inside is 0.18 blocks off the skin and its outside 0.05 blocks under the harness. The body shrinks further under armour, so the harness and everything on the ghast stay where they were.
  - The worn textures have a dark inside with a lighter edge, and the skirt is cut into separate flaps with open corners. The style is unchanged.
  - Ropes are drawn around the armour instead of under it, and shields keep their place.
- **My choices.** Shrinking the body instead of enlarging the harness, the sizes, the thickness and the cuts.
- **Vanilla's way.** [Rule 10](project-rule.md) is to follow vanilla's and Fabric's code where possible. The shell was first a model class of its own. It is now a model layer for vanilla's `HappyGhastModel`, registered with Fabric, as horse armour and the ghast's ropes are. The report lists the two small mixins that remain, and why.
- **Checks.**
  - The full offline build passed with 101 server game tests. The armour, shield, form, rocket, deck and rope client tests passed. The deck's server test ran in single player.
  - Both armour client tests also passed with Sodium, Iris, ImmediatelyFast, EntityCulling and Complementary shaders.
  - `GhastArmorLayersClientGameTest` is new. It measures the layers and photographs every material and everything that sits on a ghast. I compared its pictures with the old drawing's.
- **For tests.** Don't put a camera exactly in the plane of a ghast's side, 2.0 blocks from its middle. The harness then shows as loose dots.
- **Open.** Flicker was only looked for in still pictures. Resource packs and multiplayer are untested. Shots start 0.16 blocks in front of an armoured ghast's drawn mouth.

## 2026-12-16 05:53:33 UTC — New project rule: follow vanilla and Fabric

- **Request.** The owner asked for a general guideline in [project-rule.md](project-rule.md) to follow vanilla's or Fabric's code where possible, for compatibility with other mods. It is Rule 10. The request is the consent that Rule 1 needs.
- **Checks.** None needed, because no code changed.

## 2026-12-16 05:40:18 UTC — Research on cameras behind spaceships

- **Request.** The owner wants a dynamic, damped camera in fly mode, "so the ghast does not stay like a fixed model to the screen", researched in games such as No Man's Sky first. They also want to zoom by scrolling in the pilot's third-person view. Work happens in the `feat/flight-camera` worktree.
- **Result.** The [report](research/space-game-chase-camera-2026-12-16.md) covers No Man's Sky's decoded camera settings, Star Fox 64's source, other games and the general technique. The camera should trail the ghast's turns and movement with a short exponential delay, within limits, and aiming should use the camera that drew the picture.
- **Limits.** No Man's Sky's values aren't public. Nothing dependable was found on Everspace or Ace Combat.
- **Checks.** No code changed, so no tests were run.

## 2026-12-16 05:25:17 UTC — Building tested on a dedicated server

- **Owner's decisions.** A pilot who boards by clicking the ghast's face keeps looking back at it; boarding won't turn them. The owner pointed out that they accepted the Minecraft EULA long ago, in `run/eula.txt` on 2026-12-14.
- **Checks.** `GhastDeckServerClientGameTest` passed on a real dedicated server with `-PminecraftEula=true`. The client joined over a local connection, built, used a chest, mined, boarded, walked on the build, left, and found everything intact after rejoining.
- **Docs.** The setup guide now records the owner's acceptance, so nobody has to ask again. The introduction, the free building report and the rider controls report are updated.
- **Open.** Two players together and slow connections are untested.

## 2026-12-16 05:20:42 UTC — Document check after the merge

- **Request.** The owner asked whether every document is up to date and the design reports are present. All design reports were there, linked from the introduction, with an abstract and valid links. Every commit has its journal entry.
- **Fixed.** Older documents that the new features had overtaken:
  - The seats, flight modes and rocket boost reports now say what changed since. The rocket boost requirement and the README said that a boost goes where the pilot looks, but a ghast that holds its heading boosts the way it faces.
  - The requirements' closing list now links the free building report, and FR-9 names every hint.
  - The compatibility report lists the two problems found with Lithium.
  - The setup guide lists all deck tests, and the camera and steering classes. The introduction names the open decisions.
- **Checks.** Links, anchors, timestamps and the index were checked by script. No code changed, so no tests were run.

## 2026-12-15 19:08:29 UTC — Building and the pilot's camera merged

- **Request.** The owner asked for both worktrees to be merged, tested, documented and committed. `feat/deck-grid` and `feat/pilot-camera` are now in `feat/flee-mode`. The entries below describe each phase.
- **Merge.** Only documents and two lists conflicted, in `superhappyghast.mixins.json` and the test mod's `fabric.mod.json`. Both sides were kept.
- **Checks on the merged code.**
  - The full offline build passed with 101 server game tests, and all seventeen client game tests passed. The dedicated server test ran in single player.
  - The deck, collision, camera, hover and seat client tests passed with Sodium, Iris, Lithium, ImmediatelyFast, EntityCulling, MoreCulling and Complementary shaders. All server tests passed with Lithium, C2ME, FerriteCore and Krypton.
- **Open.**
  - Multiplayer is untested. The [dedicated server test](code-base-setup.md#test-on-a-dedicated-server) waits for the owner to accept the Minecraft EULA.
  - A pilot who boards by clicking the ghast's face starts out looking back at it. Whether to turn them forward is the owner's choice.

## 2026-12-15 18:46:56 UTC — A hovering ghast keeps its heading

- **Request.** The owner decided: "make it so that ghast hold its head while player aren't pressing movement key, ghast turn toward player facing direction whilst movement key is pressed in hover mode." This gives pilots time to build from their seat. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), [FR-13](requirement/functional-requirement.md#fr-13--pilots-third-person-view) and the [rider controls report](research/rider-controls-design-2026-12-15.md#hover-steering).
- **My defaults.** Going up and down doesn't turn the ghast. When the pilot presses a key, the ghast flies along their look at once, even while it still has to turn, and the turn starts gently.
- **Change.** `HoverSteering` steers on the pilot's client. The server and other players' clients now only follow the heading that client sends. Vanilla turned the ghast there too, which put its body up to 14 degrees off.
- **Camera.** The crosshair stays on the ghast for as long as a hovering pilot looks round at it. Moving off and stopping ease between the two camera places.
- **Checks.**
  - The full offline build passed with 79 server game tests, one of them new, and all fifteen client game tests passed. The new hover test uses real keys in first and third person and compares the server's heading every tick.
  - From the pilot's seat in survival, a test places three blocks, mines one by hand for almost four seconds and opens a chest.
- **For tests.** Vanilla's plain mock player leaves a ghast's movement to the server. Use `makeMockServerPlayerInLevel` to test a ghast that a client steers.
- **Open.** Another player's client is untested. A pilot who boards by clicking the ghast's face starts out looking at it, because the ghast no longer turns round by itself. Rocket boosts in hover mode still go the way the ghast faces, even if the pilot looks behind.

## 2026-12-15 18:25:15 UTC — Review of building on the ghast

- **Request.** The owner asked for the work to be tested before it is merged. I reviewed free building and collision, and fixed what tests confirmed. Extended the [design report](research/ghast-deck-grid-design-2026-12-15.md#verification).
- **Bugs fixed.**
  - **Contents were lost when a ghast changed dimension.** Fabric gives the new ghast the old one's attachment objects, and `DeckData` had nothing left to hand over. Every chest arrived empty.
  - A button pressed when the ghast was unloaded stayed pressed for good, because vanilla ignores clicks on a pressed one. Scheduled ticks are now saved in the new `deck_timers` attachment.
  - Other players never saw the cracks while someone mined a block on a ghast.
  - Sand that lost its support on a ghast dropped as an item instead of settling on the block below.
  - With Lithium, hoppers on a ghast didn't pick up dropped items.
  - A dying ghast still showed its blocks for a second after they had dropped.
- **Checks.**
  - Each fix has a test that failed before it. The full offline build passed with 99 server game tests, and the deck's also passed with Lithium, and, before the last one was added, with Lithium and C2ME.
  - The deck, collision, seats and new server client tests passed.
- **Not run.** The new client test can join a dedicated server, but that needs the Minecraft EULA accepted, which is the owner's choice. See [Test on a dedicated server](code-base-setup.md#test-on-a-dedicated-server). It ran in single player instead.
- **Open.** Two players together are untested.

## 2026-12-15 18:18:35 UTC — The pilot's camera fits the build

- **Request.** Second phase of the owner's request: the camera adjusts by itself, so that the crosshair has its own space and the view tries to cover the whole ghast. It now also has to cover what is built on it. Updated [FR-13](requirement/functional-requirement.md#fr-13--pilots-third-person-view) and the [design report](research/pilot-camera-design-2026-12-15.md).
- **Merge.** This branch first took in free building (`c3b3c89`). The deck client test clicks from the pilot's own eyes, so it now opens `ClientOptions.ownView()`.
- **Change.**
  - `PilotFraming` works out the nearest place from which the ghast, its pilot and every block are on screen, above the hotbar and clear of the crosshair. Tall builds go beside the crosshair. The camera goes at most 64 blocks back, and then the free middle comes first.
  - The pilot can place and mine on their own ghast in this view: what the crosshair covers is outlined and clicked. They have to look round at it without moving, and the ghast turns after them within about a second.
  - Arrows, eggs and other used items now go to what the crosshair covers while hovering too.
- **Bug fixed.** Looking steeply up put the ghast in front of the crosshair.
- **Checks.**
  - The full offline build passed with 78 server game tests, and all fourteen client game tests passed. A new one checks seven builds at five angles, in flight and on other screens, through the game's own camera.
  - Both camera tests and the deck test also passed with Sodium, Iris and Complementary shaders.
  - The screenshots of every build were compared by eye. One showed a house filling the screen at a narrow field of view, which is fixed.
- **Lesson.** A pilot's click lands a little after they aim, while the ghast turns. Tests should click at once, without a screenshot in between.
- **Open.** Pilots have little time to build, because the ghast turns to where they look. Changing that is the owner's choice. Multiplayer and other camera mods are untested.

## 2026-12-15 18:04:33 UTC — Solid blocks on the ghast

- **Request.** The owner asked for the blocks on a ghast to collide with players, mobs and the ground. This is the second phase of free building. Extended the [design report](research/ghast-deck-grid-design-2026-12-15.md#collision) and [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Change.** `DeckCollision`, `DeckPose` and `DeckTerrain` are new. A player anywhere on a build holds the ghast still. Blocks act on who touches them, projectiles hit them, and a ghast stops when its build meets terrain.
- **Fire.** Fire can't be set on a ghast, because fireballs can now hit its blocks.
- **Checks.**
  - The full offline build passed with 89 server game tests, 13 of them new. All 89 also passed with Lithium, and with Lithium and C2ME.
  - All 13 client game tests passed on the first run, without other mods. The new one also passed with Sodium and Lithium. I looked through its screenshots.
- **Lithium.** It doesn't ask `getEntityCollisions` for movement or free space, so collision has its own way in for both. Test collision with Lithium after changing it.
- **For tests.** The arena of a server game test has invisible walls and a roof at 8 blocks. Any rider, even a pig, turns a ghast.
- **Open.** Multiplayer is untested, and so are blocks meeting players over a slow connection. Pilots can still hardly build.

## 2026-12-15 17:37:58 UTC — Free building on the ghast

- **Request.** The owner asked for building on the ghast's whole 4x4 top, on and against other blocks, up to 50 blocks, instead of fifteen spots. Placing needs no sneaking, removing is by mining, and boarding needs an empty hand. This is the first phase. Collision follows. Wrote the [design report](research/ghast-deck-grid-design-2026-12-15.md) and rewrote [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Change.** `DeckGrid` and `DeckRegion` replace `DeckSpot` and `DeckCell`. Each ghast now has one region of neighbouring positions, so vanilla's blocks see each other. Doors, beds and tall plants fit. The preview outline of the last entry is gone, because vanilla now outlines the aimed square or block itself.
- **Saves.** Cells are saved by coordinates. Blocks from older saves move to the nearest free square with their contents. A world saved with this version can't go back to an older one.
- **Bugs fixed.**
  - Chips and the sound of mining a block on the ghast were missing.
  - What the client predicted could flicker when the server's answer crossed it.
- **Checks.**
  - The full offline build passed with 77 server game tests. The 26 for the deck are rewritten.
  - The deck client test passed alone and with Sodium, Iris, Lithium, MoreCulling, ImmediatelyFast, EntityCulling and Complementary shaders. The seats, rider controls, forms, flight and shields client tests passed without other mods. I looked through the screenshots of the deck test.
- **For tests.** EntityCulling stops ghasts that are out of view, so a test that turns a ghast must look at it and wait for the client's body to turn.
- **Open.** Collision. A pilot can hardly build, because the ghast turns to where they look. Multiplayer is untested.

## 2026-12-15 17:14:24 UTC — A third-person camera for the pilot

- **Request.** The owner asked for third person whenever a player takes the pilot's seat, with the earlier view back on leaving, and a camera further back and slightly higher, so that the player sees where the crosshair points. It had to be possible to turn it off. This is the first of two phases: later the camera will fit what is built on the ghast. Added [FR-13](requirement/functional-requirement.md#fr-13--pilots-third-person-view) and the [design report](research/pilot-camera-design-2026-12-15.md).
- **Change.**
  - `PilotCamera` switches the view and places the camera 18 blocks behind the pilot's eyes and 2.5 above. The crosshair also shows while hovering.
  - Shots, clicks and attacks go to what the crosshair covers. The server now accepts an aim direction while hovering too, checked as in fly mode.
  - `ClientConfig` has two more options, `pilotThirdPerson` and `pilotCamera`. A mistake in one option no longer affects the others.
- **For tests.** Boarding now changes the view. Tests that need the player's own view open `ClientOptions.ownView()`.
- **Checks.** The full offline build passed with 71 server game tests. All thirteen client game tests passed. A new one covers the camera. The screenshots were compared by eye.
- **Open.** Looking steeply up puts the ghast in front of the crosshair. Arrows and thrown items follow the look while hovering, so they land below the crosshair. The camera's line of sight doesn't look for deck blocks. Multiplayer and other camera mods are untested.

## 2026-12-15 17:02:23 UTC — Two worktrees for building on the ghast and the pilot's camera

- **Request.** The owner asked for free building on the ghast's whole 4x4 top, with collision and up to 50 blocks, and for a third-person view for the pilot. They asked for several agents in two git worktrees, merged at the end.
- **Owner's choices.** 50 is the total number of blocks on one ghast. A block on either square under a seat closes it. Builds can go past the 4x4 edge. Blocks on a ghast affect each other, but never blocks on the ground.
- **Change.** `.worktrees/` is ignored by git. It holds `deck-grid` (branch `feat/deck-grid`) and `pilot-camera` (branch `feat/pilot-camera`) until they are merged into `feat/flee-mode`.
- **Checks.** None needed, because no code changed.

## 2026-12-15 16:30:19 UTC — An outline before placing on the deck

- **Request.** The owner found gaps hard to aim at and asked for an outline that shows where a block will go, using vanilla code where possible. They also found the new armour textures good enough. Updated [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast) and the [design report](research/ghast-deck-blocks-design-2026-12-15.md).
- **Change.** While a player sneaks with a block and aims at the ghast, vanilla's block outline shows the spot. `GhastDeck.preview` works out the block and the spot without placing anything. No outline means that the click would place nothing. Small decorations show the space of their spot, because their own outline can be hidden behind the ghast's edge from the ground.
- **Bug fixed.** When the ghast was too far away to click but its deck blocks weren't, the crosshair picked them through its body. The new client test found it.
- **Checks.**
  - The full offline build passed with 70 server game tests. One now checks for every block item that the preview matches what the click places or refuses.
  - All twelve client game tests passed. The deck test checks which spot is outlined from the ground and from on top, and takes screenshots.
  - The deck client test also passed with Sodium, Iris, Lithium and Complementary shaders, and its screenshot shows the outline.
- **For tests.** Twisting and weeping vines pick a random age each time, so their preview can differ in age. It doesn't show in the outline.
- **Open.** Aiming at the side of a deck block doesn't fill the gap beside it. Multiplayer is untested.

## 2026-12-15 09:30:46 UTC — The mod's own key group

- **Request.** The owner asked for the mod's keys to be in a group of their own, so players can find them. All seven are now under **Controls → Key Binds → Super Happy Ghast**, last in the list. They were spread over Movement and Gameplay. Updated FR-1, FR-6, FR-7 and FR-10.
- **Existing settings.** Keys that a player has rebound keep their binding, because only the group changed.
- **Checks.** The rider controls client test checks the group of every key and photographs the screen. The full build and all twelve client game tests passed with this change.

## 2026-12-15 09:30:46 UTC — Detailed armour textures

- **Request.** The owner asked for more detailed Happy Ghast armour textures in the style of Minecraft since 1.14, with vanilla's armour as a reference. Updated the [armour design report](research/ghast-armor-design-2026-12-15.md#the-art).
- **Change.** New original item icons and worn textures for all seven materials, drawn by `scripts/GhastArmorArt.java`. The worn textures now match the resolution of vanilla's ghast, and a skirt of plates shows below the harness. `GhastArmorPainter`, which painted them at run time, is gone.
- **Trade-off.** The worn colours no longer follow a resource pack's armour. Packs can replace the files.
- **Checks.**
  - The full offline build passed with 70 server game tests.
  - All twelve client game tests passed without other mods. The armour test now photographs every material from the front, the back and without a harness.
- **Open.** The look is the owner's to judge. The art script makes changes easy.

## 2026-12-15 09:19:56 UTC — Shaders checked, and LambDynamicLights support

- **Request.** The owner asked that lights on the ghast brighten it with shaders. They also agreed to my looking into LambDynamicLights for lighting the world around it. Updated the [compatibility report](research/mod-compatibility-2026-12-15.md) and [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast).
- **Result.** With Iris, the ghast lights up in Complementary, BSL and MakeUp. No change was needed, because shader packs light entities from the same value that the mod raises.
- **Change.** `LambDynamicLightsSupport` makes deck blocks light the world when LambDynamicLights is installed. Its API comes from `maven.gegy.dev`, is only needed to compile, and isn't in the release JAR. The first build after this change needs network access.
- **Bug found.** Classes beside mixins can't be loaded, so optional mixins moved to `client.compat.mixin`.
- **Checks.**
  - All twelve client game tests passed with Sodium, Iris, Lithium, ImmediatelyFast, EntityCulling and Complementary.
  - The deck, flight, shield and armour client tests passed with all fifteen mods and Complementary, as did all 70 server game tests with all fifteen.
  - The full offline build passed without other mods.
- **Open.** Multiplayer with other mods is untested.

## 2026-12-15 09:01:22 UTC — Sign text with MoreCulling

- **Bug fixed.** With MoreCulling, signs on the deck showed no text. It compares the camera with the sign's block position, which for a deck sign is its virtual one. `MoreCullingMixin` keeps deck signs' text. It is the first mixin in a new optional config for other mods. Updated the [compatibility report](research/mod-compatibility-2026-12-15.md).
- **Checks.** The deck client test passed with ten mods and with Lithium alone. The screenshots show the text in both. The full offline build passed with 70 server game tests.

## 2026-12-15 08:56:56 UTC — Test with other mods, and mining cracks with Sodium

- **Request.** The owner asked for compatibility with well-used Fabric mods such as Sodium, Iris and Lithium, with a commit for each fix. Wrote the [compatibility report](research/mod-compatibility-2026-12-15.md).
- **Change.** `scripts/install-compat-mods.sh` downloads pinned mods into `.gradle/compat/`, inside the project. `-PcompatMods` loads them into any run, and `-PshaderPack` picks a shader pack for the client tests. See [Test with other mods](code-base-setup.md#test-with-other-mods).
- **Bugs fixed.**
  - With Sodium, a deck block showed no cracks while it was mined. They are now drawn in a later pass.
  - Without any mods, deck blocks could vanish when the ghast's body was off screen. The box that decides whether to draw the ghast now includes them.
- **Checks.**
  - All 70 server game tests passed with Lithium, FerriteCore and Krypton, and with Lithium and C2ME.
  - All twelve client game tests passed with ten mods, before the fixes. The deck test passed again after them, and its screenshots show the cracks with Sodium. A new screenshot from the top of the ghast shows the blocks vanishing without the second fix and staying with it.
- **Lesson.** Every test passed while the cracks were missing. Compare the screenshots too.

## 2026-12-15 08:40:39 UTC — Small decorations between the deck's blocks

- **Request.** The owner asked for spots in the gaps between the seven deck spots, where small decorative blocks such as lanterns, torches, skulls and pots can stand, and left me to decide what fits. Updated [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast) and the [design report](research/ghast-deck-blocks-design-2026-12-15.md).
- **Change.** Eight new `DeckSpot`s, each half a block wide, including one on either side of the pilot. A block counts as small if its outline is at most 10 pixels wide and centred. Two new block tags adjust that.
- **My choices.**
  - Banners, standing signs and dragon heads are left out, because they look much larger than their outline.
  - The goggles of an empty ghast stay down while something stands at the front. They used to go up through it.
  - Heavy cores are now too heavy, and structure voids can't be placed.
- **Checks.**
  - The full offline build passed with 70 server game tests (1 new), JUnit (1 new), NullAway and DocLint.
  - The deck client test passed. It places a lantern and a skull from the ground with real clicks, and its screenshots show every gap filled. The other client tests were not rerun, since only the deck changed.
- **Open.** Multiplayer is untested.

## 2026-12-15 08:36:04 UTC — Any block works on the deck

- **Request.** The owner asked that the seven deck spots take any block except ones too heavy for a ghast, such as obsidian and bedrock, and that furnaces, crafting tables and the rest work as in the world. They asked for general code rather than block-by-block changes. In answer to questions they accepted:
  - hardness 50 as the limit;
  - anything that fits in one block space;
  - blocks that act on the world around them only for show;
  - lights that brighten the ghast, and added that this must show with shaders.

  Rewrote [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast) and wrote the [design report](research/ghast-deck-blocks-design-2026-12-15.md).
- **Working overnight.** The owner was asleep during this and the next entries and couldn't answer questions. Their choices came from questions asked beforehand. The design reports mark mine.
- **Design.** Each spot has a fixed block position above any world, where a few mixins make vanilla's own block code find the deck's block. The chest types and menus of the first version are gone. Chests and contents saved by it still load.
- **My choices.** Deck blocks can be mined like blocks in the world, where attacking a chest used to hit the ghast. Clicking a plain block doesn't board. The design report lists the others.
- **Bugs found by the tests.** A dead bush was lost when taken back, carved pumpkins crashed looking for a golem's body, and text went on the back of signs. All are fixed.
- **Checks.**
  - The full offline build passed with 69 server game tests (10 new, 7 rewritten), JUnit (1 new), NullAway and DocLint. One of them places, ticks, saves and takes back all 1,059 block items that fit.
  - All twelve client game tests passed. The deck test now also uses a furnace, writes on a sign, follows a jukebox's music, mines a block and compares the ghast at night with and without lights.
- **Open.**
  - Multiplayer is untested.
  - Lighting under shaders is checked later, with the compatibility work.
  - A running hotswap client needs a restart for the new mixins.

## 2026-12-15 07:55:28 UTC — Rope limits accepted

- **Decision.** The owner reviewed the problems found during the rope fix below and accepted them, so no work is planned on them:
  - on an upside-down ghast the ropes pass through its body and cross each other;
  - at high speed the boat is drawn behind the ghast and the ropes look stretched, up to about 11 blocks with rockets, though the boat stays within 7 blocks on the server;
  - the boat itself stays level, as in vanilla;
  - an animal on a single lead is still tied to a fixed point inside the ghast's body.
- **Open.** Multiplayer is untested: nobody has yet seen another player's tilted ghast, with or without a boat. Four ropes on an animal, such as a horse or camel, use the same code but were not tested either.

## 2026-12-15 07:53:03 UTC — Ropes stay tied to a tilted ghast

- **Request.** The owner noticed that in fly mode the ropes of a boat hanging from the ghast weren't attached where they should be, because the ghast turns and tilts. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes) and the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Cause.** Vanilla places the four rope points by the ghast's yaw alone, both when drawing the ropes and when pulling the boat.
- **Change.** `EntityRendererMixin` and `LeashableMixin` turn the points with `GhastFrame` instead. The pull changes only while the ghast is tilted.
- **Checks.**
  - The full offline build passed with 59 server game tests (1 new), JUnit, NullAway and DocLint.
  - All twelve client game tests passed. The new ropes test checks the drawn ropes in every attitude and flies with a boat at thrust, boost and rocket speed. Screenshots from outside show the ropes on the corner knots.
- **Open.** On an upside-down ghast the ropes pass through its body and cross. Multiplayer is untested.

## 2026-12-15 07:34:40 UTC — Ascend and descend in fly mode

- **Request.** The owner asked that the ascend and descend keys work in fly mode along the ghast's own up and down, so that descending climbs when it is upside down. They set the speed at 20% more than in hover mode, unaffected by the boost or anything else. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes) and the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Decision.** Left Shift was both the boost and the descend key. The owner chose to keep it as the boost and to give fly mode its own descend key, Left Ctrl by default. Both can be rebound.
- **Change.** `FlightInput` carries the keys, and `FlightModel.riseSpeed` derives the speed from vanilla's hover formula.
- **Checks.**
  - The full offline build passed with 58 server game tests, JUnit (2 new), NullAway and DocLint.
  - All eleven client game tests passed. The flight test compares rising in both modes and while boosting, and descends upside down.
- **Open.** Multiplayer is untested.

## 2026-12-15 07:18:45 UTC — Hover boosts follow the pilot's keys and look

- **Request.** The owner found that hover mode boosts didn't go quite where they expected, and asked for the pilot's keys and facing direction to decide instead of the ghast's movement, which its momentum affects. Updated [FR-12](requirement/functional-requirement.md#fr-12--rocket-boost) and the [design report](research/ghast-rocket-boost-design-2026-12-15.md).
- **Change.** `RocketBoost.angleFor` combines the forward, back, ascend and descend keys with the pilot's look as vanilla does for a hovering ghast. The client sends the result in the new `AimRocketsPayload`, so other players see the same direction. Clients and servers must run the same version.
- **My choice.** Without any of those keys the boost goes where the pilot looks, up or down included.
- **Checks.**
  - The full offline build passed with 58 server game tests, JUnit (1 new), NullAway and DocLint.
  - All eleven client game tests passed. The rocket test now boosts with Space while the ghast drifts ahead, with S while looking up, and without keys.
- **Open.** Multiplayer is untested.

## 2026-12-15 07:04:48 UTC — Rocket model, places and fixed direction

- **Request.** The owner asked for changes to the mounted rockets:
  - two at the top back of the left and right faces and two around the middle of the harness's panels, so they don't collide with the shields;
  - no smooth appearing and disappearing;
  - 40% smaller;
  - a model closer to a 3D version of vanilla's rocket, guided by well-known 3D packs;
  - no turning during a boost: the first direction decides everything.

  Wrote the [modelling research](research/minecraft-3d-rocket-model-2026-12-15.md), and updated [FR-12](requirement/functional-requirement.md#fr-12--rocket-boost) and the [design report](research/ghast-rocket-boost-design-2026-12-15.md).
- **Changes.**
  - The model is vanilla's sprite in five boxes with a new original texture. It replaces a design with rings and fins that resembled no version of the game's rocket.
  - The boost's angle is fixed when it starts, for both the push and the rockets, in the ghast's own frame. The server no longer updates it, and the movement keys no longer steer it.
- **My choice.** When the ghast itself turns during a boost, the rockets and the push turn with it, since they are mounted on it.
- **Checks.**
  - The full offline build passed with 58 server game tests, JUnit, NullAway and DocLint.
  - All eleven client game tests passed. The rocket test now mounts shields on every side for its screenshots, and changes keys during a boost.
- **Flaky.** One client test run hung at startup, before any test began, while a game was running and the computer was busy. Thread dumps showed Fabric's test harness waiting on itself, with none of the mod's code. Stopping and rerunning it worked.
- **Owner check.** The owner confirmed in game that boosts now trigger reliably, after the fix in the previous entry. They also said the world's freezes have always been there and put them down to the performance of their Mac. No work on them is planned.
- **Open.** Multiplayer is untested.

## 2026-12-15 06:34:17 UTC — Rocket boosts, and items in fly mode

- **Request.** The owner asked for a boost from five firework rockets, as on an elytra:
  - in hover mode along the ghast's movement, projected onto its left and right faces;
  - in fly mode straight ahead, without faster turning;
  - with 3D rockets on the left and right faces that point along the boost and spit sparks behind.

  Because it needs item use, they also asked that the pilot can use items in fly mode, aimed through the cross, with only the view locked. Added [FR-12](requirement/functional-requirement.md#fr-12--rocket-boost) and the [design report](research/ghast-rocket-boost-design-2026-12-15.md), and updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes).
- **Changes.**
  - A new `rocket` package and `GhastRocketsClient`, with an original texture for the model.
  - Nothing is blocked in fly mode any more, so `MinecraftMixin` and the server's refusals are gone. The pilot's look follows the cross every frame, and `EntityMixin` puts their eyes where the tilted camera is.
  - Fly mode shots without a target now use the ghast's face instead of the pilot's look.
- **My choices.** Four rockets, at the top and bottom of each side. Their duration and speeds, and boosting ahead when there is no clear direction. Attacking, dropping and the equipment screen are allowed in fly mode along with items.
- **Bug found by the owner.** The boost sometimes didn't trigger, in creative mode with 64 rockets.
  - Their log showed the server up to 26 seconds behind. The first version waited for the server to start a boost and compared its clock with the client's to time it. With the client's clock ahead, the boost was short or missing. With it behind, the push worked but the rockets were hidden, as the owner suspected.
  - The pilot's client now starts the boost itself, and every client counts the ticks. The client test holds the clock 40 ticks off in both directions, and fails if the boost or the rockets are cut short.
  - The server no longer refuses a boost because its own count of the last one is behind. It drops only requests within 3 ticks of each other.
  - What made the server stall is unknown. 45 samples of its thread showed none of the mod's code, but no stall happened while sampling. Some stalls came while the client tests ran on the same computer, but a later session without them stalled for up to 21 seconds too.
- **Checks.**
  - The full offline build passed with 58 server game tests (4 new), JUnit (4 new), NullAway and DocLint.
  - All eleven client game tests passed. The new one boosts ahead, upward and in fly mode, compares the speeds and turning, and throws an egg through the cross.
- **Open.**
  - Speeds and durations need a play test.
  - The lower rockets overlap shields in the middle of the sides.
  - The shields, the transformation turn and the stamina bar also compare synced game times on the client, so they can look wrong during lag. Their rules run on the server.
  - Multiplayer is untested.

## 2026-12-15 05:34:37 UTC — Target ring and mob locking in fly mode

- **Request.** The owner asked for:
  - a second circle around the cursor when it aims at something;
  - a cross at the circle's centre that locks onto mobs inside the circle, with fireballs flying to them;
  - scrolling to resize the circle, within limits, by steps in proportion to the square root of its radius.

  After seeing the first version, they decided that it should lock onto hostile mobs only and aim ahead of moving ones. To weaken the lock, the cross should sway at random, less and less while the aim holds, and start over when it ends.

  After playing with it, they found the auto-aim distracting and asked for a config option, off by default, that keeps the cross in the centre. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), added [FR-11](requirement/functional-requirement.md#fr-11--client-options) and updated the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Changes.**
  - `AimCircle` holds the circle's size, `ShotFlight` aims ahead and `AimSway` adds the sway. `FlightAim` combines them every tick, and `FlightCrosshair` draws the ring and the cross.
  - The cross shows exactly where the shot goes. The shoot payload carries the locked mob's ID and the aim's offset from it, so clients and servers must run the same version. The server checks the mob first.
  - The default circle is larger than before, so there is room for the cross and for mobs.
  - `ClientConfig` holds the `autoAim` option in `config/superhappyghast.json`. It is the player's own, unlike the removed server config of the same name, so it isn't synced. It is read again on entering fly mode.
- **My choices.**
  - The size limits, and locking the mob nearest the centre and holding it slightly past the edge.
  - Vanilla's `Enemy` marker for hostile, which includes calm endermen and zombified piglins.
  - A sway of up to 80% of the circle's radius that takes 2 seconds to settle.
- **Checks.**
  - The full offline build passed with 54 server game tests (1 new), JUnit (9 new), NullAway and DocLint.
  - All ten client game tests passed. The new one checks the option off, broken and on, ignores a cow, locks onto a husk by scrolling, watches the sway shrink and restart, and hits the walking husk with a real shot.
- **Open.**
  - The sway's strength needs a play test. `START` and `STEADY_TICKS` in `AimSway` adjust it.
  - With auto-aim off, a shot at a mob with only sky behind it still goes straight ahead, because only blocks count as targets.
  - Multiplayer is untested.

## 2026-12-15 04:50:56 UTC — Level out and stop before the pilot gets off

- **Request.** The owner asked that a pilot leaving in fly mode first waits for the ghast to return to hovering, with no tilt or speed, so they don't fall off. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes) and the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Change.** The leave key in fly mode, or while levelling out, switches to hover mode and brakes. The client sends the leave request once the ghast is upright and still. Leaving in hover mode is still immediate.
- **My choices.** X calls off leaving. After 3 seconds the pilot gets off regardless.
- **Passengers.** They still leave at once and drop in fly mode. The owner confirmed this is intended.
- **Checks.**
  - The full offline build passed with 53 server game tests, JUnit, NullAway and DocLint.
  - All nine client game tests passed. The flight test now leaves a fast, rolled ghast with W held, and checks that the player still stands on it two seconds later.
- **Open.** The wait is untested over a real network connection, like the rest of multiplayer.

## 2026-12-15 04:42:31 UTC — Damped flight cursor

- **Request.** The owner asked for research into how No Man's Sky damps dragging its flight cursor, and for the same or similar in fly mode, for a more precise feel. Wrote the [research report](research/no-mans-sky-mouse-flight-2026-12-15.md) and updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes).
- **Finding.** Decoded setting names show a mouse smoothing mode called `Sprung`, with spring strengths that depend on the gap between mouse and crosshair. The values and formula are not public.
- **Change.** The mouse now drags a hidden target in `FlightCursor`, and the circle follows it every frame, softly over small gaps and quickly over large ones. Steering and aim use the circle. The strengths are my choice.
- **Not added.** The game also has a response curve for turning, which is a separate change to how the ghast turns. The report suggests it as the next step if turning near the centre feels too sharp.
- **Checks.**
  - The full offline build passed with 53 server game tests, JUnit (4 new), NullAway and DocLint.
  - All nine client game tests passed, and shots still land under the circle.
- **Open.** The feel needs a play test. `SOFT_FOLLOW` and `FIRM_FOLLOW` in `FlightCursor` adjust it.

## 2026-12-15 04:24:46 UTC — Fly mode shots aim through the cursor

- **Request.** The owner asked for fly mode fireballs to aim at what the circle cursor covers instead of the screen's centre, and to go the way the ghast faces when it covers nothing. Updated [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes) and the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Changes.**
  - The new `client.FlightAim` works out the cursor's direction from the field of view and camera, and `ShootFireballPayload` carries it. The server still casts the ray, from the pilot's eyes. Hover mode aims as before.
  - In third person the aim corrects for the camera sitting behind the ghast, so the shot goes to what the circle covers on screen.
  - Angled shots carry more of the ghast's speed. Otherwise a boosting ghast, which also turns toward the cursor, could catch its own shot.
  - The shoot payload changed shape, so clients and servers must run the same version.
- **Checks.**
  - The full offline build passed with 53 server game tests (3 new), JUnit (1 new), NullAway and DocLint.
  - All nine client game tests passed. The new one projects the aimed block through the game's camera and compares it with the circle, then fires at a wall and at the sky.
- **Open.** Multiplayer is untested. Mobs don't count as targets, as in hover mode.

## 2026-12-15 04:05:26 UTC — Hover and fly modes replace flee mode

- **Request.** After playing with flee mode, the owner found it too much fun to keep for fleeing. They asked for:
  - two modes toggled by the same key, X: hover with the normal controls, and fly with the flee controls;
  - stamina drained only by boosting;
  - fireballs and shields allowed in fly mode;
  - the config removed, to keep the change simple.

  Rewrote [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes), removed FR-11, noted in FR-6 and the rider controls report that descending is for hover mode, and rewrote and renamed the [design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Changes.**
  - The `flee` package and its classes are now `flight`, because the old name no longer fits. The attachments, payload and key names changed too. No released version used the old ones, but a development world's ghasts start again with full stamina.
  - Removed the `config` package, `FleeRules` and its sync. The mod ignores an existing `config/superhappyghast.json`, which can be deleted.
  - Running out of stamina ends the boost, not fly mode.
- **My choices.**
  - Z now leaves from fly mode. Flee mode blocked it, but fly mode can stay on indefinitely.
  - Items and the inventory stay blocked in fly mode, because the mouse steers.
  - Opening a screen keeps fly mode on and flies straight.
  - Every ride starts in hover mode.
- **Checks.**
  - The full offline build passed with 50 server game tests, JUnit, NullAway and DocLint.
  - All eight client game tests passed. The flight test now toggles with real key presses, shoots at full boost, raises shields, opens chat, runs out of stamina and leaves from fly mode.
- **Open.**
  - Multiplayer is untested.
  - The server trusts the client's report of boosting, as it trusts the pilot's movement.
  - Speeds and stamina need a play test.
  - A running hotswap client needs a restart for the new keys and mixins.

## 2026-12-15 03:44:29 UTC — Config file for flee mode

- **Request.** The owner asked for a config file with an option to allow shooting while fleeing, off by default, and a multiplier for the stamina drain, where 0 makes fleeing free. Added FR-11 (since removed) and updated the [flee design report](research/ghast-flight-modes-design-2026-12-15.md).
- **Design.**
  - `config/superhappyghast.json`, read by the server at each world start and on `/reload`, and synced to clients in `FleeRulesPayload`.
  - A missing file is written with every option. A file with a mistake is left alone and all the defaults apply, with an error in the log.
  - Shots fired while fleeing carry the ghast's forward speed and aim from the pilot's tilted eyes. Fireballs start almost still, so a boosting ghast could otherwise run into its own shot.
- **Bugs found.**
  - The first version wrote an empty `{}`, because the codec leaves out values equal to their defaults. `ConfigOption` always writes them.
  - The fix first put that helper in `ModConfig`, which made its static initializer and `FleeRules`' depend on each other. JUnit loaded them in an order that worked, and the game server crashed at startup. The helper now has its own class.
- **Checks.**
  - The full offline build passed with 50 server game tests (2 new), JUnit (5 new), NullAway and DocLint.
  - All nine client game tests passed. The new one edits the real file, runs `/reload`, flees without stamina and fires at full boost.
- **Open.**
  - Syncing the rules to a remote client is untested, like the rest of multiplayer.
  - There is no in-game options screen.

## 2026-12-15 03:32:46 UTC — Flee mode

- **Request.** The owner asked for a key, X by default, that makes the ridden ghast fly like a ship in No Man's Sky while held, with:
  - a cursor dragged off centre, drawn as a circle with a thin line to the centre;
  - a slow default speed, W and S to fly forward and backward, Shift to boost, and A and D as in that game;
  - the two missing degrees of rotation, pitch and roll;
  - a smooth quaternion return to normal on release;
  - a ghast nobody can stand on, and a pilot who can do nothing else;
  - a stamina bar in place of the charge bar, drained faster by harder flying, refilling slowly and kept between uses.

  Added [FR-10](requirement/functional-requirement.md#fr-10--hover-and-fly-modes) and the [design report](research/ghast-flight-modes-design-2026-12-15.md), which lists every choice I made where the request gave no number or rule. No Man's Sky's PC controls roll with A and D.
- **Design.**
  - A new `flee` package. The pilot's client flies the ghast from a body-frame quaternion. The server owns the stamina and syncs the attitude.
  - `GhastFrame` now carries the full attitude about the body's centre. The mouth and shield coverage moved onto it, so they, the deck and the seats all tilt together.
  - Five new client mixins: the camera, living entity rendering, the ghast's movement, key handling and the mouse.
- **Bugs found.**
  - The drawn ghast never turned in the first client run. `HappyGhast.tick` returns early on the client, so the mod's `TAIL` hook had only ever run on the server. It now hooks every `RETURN`.
  - **Flaky tests, now fixed.** `takingAChestBackDropsItsContents` and `chestsAndContentsDropOnDeath` failed together in some runs. The previous commit failed the same way in 1 of 8 runs, and the new tests raised that to about half.
    - Mock players start at the world's origin. On a rider's first tick its pickup area spans the rider and its mount, so it collected items from every arena in between.
    - `MockPlayers.survival` now puts them inside their arena, and every server test uses it. The server suite then passed 14 times in a row.
- **Checks.**
  - The full offline build passed with 48 server game tests (6 new), JUnit (15 new), NullAway and DocLint.
  - All eight client game tests passed. The new one uses real keys and mouse movement, and its screenshots show the cursor, the stamina bar, the rolled view and the return to level.
- **Open.**
  - Multiplayer is untested, including how another player sees a fleeing ghast.
  - The hitbox stays upright, so tilted corners and riders can pass into walls. Riders don't suffocate while tilted.
  - Speeds and stamina costs need a play test.
  - A running hotswap client needs a restart for the new mixins and keys.

## 2026-12-15 02:46:14 UTC — Deck chests follow the ghast's body

- **Report.** The owner saw deck chests twitch while turning the ghast, and sit off its corners after leaving the seat.
- **Cause.** The deck used the ghast's yaw, while the body is drawn at its own yaw, interpolated between ticks.
  - The renderer turned chests by the difference between the current tick's yaw and the interpolated body yaw. That gap grew through each tick and reset at the next, so chests jittered while turning.
  - While anyone rides, vanilla keeps the body at the yaw. An empty ghast's body lags its yaw, so after the rider left, the chests sat where the yaw pointed, not on the drawn body.
- **Fix.**
  - `GhastFrame` now turns with the body yaw plus any transformation turn, as the mouth and shields do. Placing, opening and drawing all use it.
  - The renderer drops its correction, because model space already follows the interpolated body.
  - Seat clicks also use `GhastFrame`, so an empty ghast seats by what the player sees. Riders are still placed at vanilla's yaw, which equals the body yaw whenever anyone rides.
- **Checks.**
  - Added `theDeckFollowsTheDrawnBodyNotTheYaw`, which sets a body yaw 90° from the yaw and checks spot positions and aiming. The full build passed with 42 server game tests.
  - All seven client game tests passed, and the deck screenshot is unchanged where body and yaw agree.
  - Jitter only shows between ticks while turning, so no automated test covers it.
- **Owner check.** At 2026-12-15 02:49:11 UTC the owner confirmed in game that the twitch is gone.

## 2026-12-15 02:38:29 UTC — Chests on the deck

- **Request.** The owner asked for sneak-placing chests, trapped chests and ender chests on top of a harnessed Happy Ghast, facing the player, with:
  - seat blocking both ways;
  - placing code general enough for other things later.

  They first described 16 edge positions with three under the pilot (13 usable), then reduced it to 8 with one under the pilot (7 usable). In answer to questions, they chose real storage, and taking a chest back by sneak-using an empty hand, which drops its contents. Added [FR-9](requirement/functional-requirement.md#fr-9--building-on-the-ghast) and the [design report](research/ghast-deck-design-2026-12-15.md).
- **Design.**
  - A new `deck` package: `DeckSpot` (the seven spots), and `DeckFixtureType` as the extension point, with chest and ender chest types registered in `DeckFixtureTypes`.
  - A saved, synced `DECK` attachment and a saved, unsynced `STORAGE` attachment.
  - `GhastDeck.interact` runs on Fabric's `UseEntityCallback` on both sides, and menus go through a `DeckContainer` that closes when the fixture goes.
  - `GhastFrame` now converts between the world and the ghast's frame.
  - `GhastSeats.isOpen` counts fixtures, and `canAddPassenger` refuses riders when no seat is open.
  - On the client, a render layer draws each fixture's item, and `LocalPlayerMixin` adds fixture boxes to the crosshair, because chests stand above the hitbox.
- **My choices.**
  - Full-block chests 1.5 blocks from the centre line.
  - Nearest-spot aiming when sneaking.
  - Quarter-turn facing.
  - Only clicks on the chest itself open it.
  - Drops on death.
- **Bugs found.**
  - Forced riding boarded a full ghast. Vanilla's forced riding skips `canAddPassenger`, and `/ride` forces, so that remains possible and is documented.
  - The first client run aimed from 3.1 blocks, past survival reach. The test now stands closer.
  - A debug log during that run showed the hit becoming a miss, and was removed.
- **Checks.**
  - The full offline build passed: 41 server game tests (6 new), JUnit with `DeckSpotTest`, NullAway and DocLint.
  - All seven client game tests passed. The new one places three chest types with real sneak-clicks, opens a chest above the hitbox through the crosshair, and takes it back.
  - Screenshots show the chests on the harness with latches toward the player, and the chest menu.
  - `-PgameTests=deck` ran the deck client test alone in about 30 seconds.
- **Open.**
  - Multiplayer is untested.
  - Lids don't animate.
  - Riders can't place or remove.
  - Chests can't be reached without a harness.
  - `/ride` can overfill.
  - No redstone or hoppers.

## 2026-12-15 02:15:21 UTC — Run selected game test sections

- **Request.** The owner asked for in-game tests to run by section, because every run went through the whole suite. The client suite takes about two minutes.
- **Change.**
  - `-PgameTests=<sections>` filters the test mod's processed `fabric.mod.json`, keeping only game test classes whose names contain a section word. Unselected classes never load. It works for `runGameTest`, `runClientGameTest` and `build`.
  - `-PgameTestFilter=<selector>` passes vanilla's selector through Fabric's `fabric-api.gametest.filter` property, for single server tests.
  - Both are declared task inputs, so changing them reruns the right tasks.
  - Fabric's client runner only filters by mod ID, and all our tests share one test mod, so filtering the entrypoints was the one approach that covers both sides without changing the tests. Documented under [Run selected game tests](code-base-setup.md#run-selected-game-tests).
- **Checks.**
  - `-PgameTests=seats runGameTest` loaded only the seat classes and ran 5 server tests, the 4 seat tests plus one built-in `minecraft:` test that every run includes.
  - `-PgameTests=fireball,armor` ran 12.
  - `-PgameTestFilter='superhappyghast-test:*'` with seats ran 4, and `'minecraft:*'` ran the 1 vanilla test.
  - A section that matches nothing stops the build with a message.
  - A single server test ran by its ID. My first documented example used the wrong ID, because Fabric adds underscores only between a lower-case letter and a capital, so `shareACooldown` becomes `share_acooldown`. The guide now states the rule, and every example in it was run.
  - `-PclientGameTests -PgameTests=seats runClientGameTest` passed in 31 seconds, against about 1 minute 50 seconds for the full client suite.
  - A full `build` without the property still ran all 35 server tests.
- **Notes.**
  - Fabric empties the client screenshot folder at the start of each run, so a filtered run leaves only that section's screenshots.
  - The source `fabric.mod.json` is unchanged.

## 2026-12-15 02:06:52 UTC — Choose a seat by clicking

- **Request.** The owner asked for players to sit in the seat their cursor points at, instead of always taking the front. In answer to questions:
  - riders keep their seats when the front empties, so a ghast with an empty front seat has no pilot;
  - clicking a taken seat does nothing (my recommendation had been the nearest free seat).

  Added [FR-8](requirement/functional-requirement.md#fr-8--choosing-a-seat) and the [design report](research/ghast-seats-design-2026-12-15.md). Updated FR-1 and its manual check, which described the old slide-forward behaviour.
- **Design.**
  - A new `seat` package. A synced `SEATS` attachment maps each rider to one of vanilla's four seats.
  - `HappyGhastMixin` takes over vanilla's private `doPlayerRide` to seat a clicking player by their look ray, and stays off if that seat is taken. It records seats in `addPassenger`, frees them in `removePassenger`, and places riders in `getPassengerAttachmentPoint`.
  - A MixinExtras wrapper makes `getControllingPassenger` return the front seat's rider. `frontSeatMount` now checks the seat, so firing, shields and the charge bar follow the front seat.
- **My choices.**
  - The clicked point on the hitbox picks the side.
  - `/ride` and re-boarding take the first free seat, front first.
  - Seats are not saved.
- **Tests.**
  - Two existing tests expected the next rider to slide forward when the pilot left. They now check that a rider behind an empty front seat can't fire or raise shields until moving to the front.
  - Added `SeatChoiceTest` (JUnit) and `GhastSeatsGameTest` (4 server tests, including vanilla's real click path).
  - Added `GhastSeatsClientGameTest` with real mouse clicks.
  - A first client run failed on a test mistake: `getServerPlayer` was called off the server thread.
- **Checks.**
  - The full offline build passed with 35 server game tests, JUnit, NullAway and DocLint.
  - All six client game tests passed. Clicking a ghast's back seated the player there without the charge bar and V didn't fire. Clicking its face made them the pilot.
- **Open.**
  - Multiplayer is untested, and it matters most for this feature.
  - Players without the mod see riders in boarding-order positions.
  - Riders must get off to change seats, and re-boarding after a reload takes the first free seat.

## 2026-12-15 01:51:30 UTC — No shield in front of the mouth

- The owner asked to remove the front middle shield slot, so no shield can cover the ghast's mouth.
- **Changes.**
  - `ShieldSide.MOUTH_SLOT`, the front's position 1, is never mountable. The menu now has eleven shield slots, with a gap in the middle of the top row. The container behind it maps its eleven slots to positions with `ShieldSide.mountableSlot`, skipping the mouth.
  - Saved data keeps twelve positions, so ghasts saved earlier still load.
  - The server drops a shield it finds in front of the mouth, which only a save from the previous version can have.
  - `GhastShields.setShield` refuses to put a shield there.
  - With no shield there, projectiles at the mouth's third of the front are never deflected.
- **Tests.**
  - The server tests now use the front's left shield.
  - New checks cover the uncovered mouth, two shift-clicks skipping it, the refused placement, and a saved mouth shield dropping.
  - A new JUnit test checks the slot mapping.
  - The client test fills the eleven slots and fires its arrow at the front's left third.
- **Checks.**
  - The full offline build passed with 31 server game tests, JUnit (10 shield tests), NullAway and DocLint.
  - All five client game tests passed.
  - Screenshots show the gap in the menu's top row and the front's two shields either side of the mouth.

## 2026-12-15 01:44:43 UTC — Shields another 15% larger and a lower raised position

- The owner asked for the mounted shields to be another 15% larger, and the raised position 0.2 blocks lower.
- **Changes.**
  - The shield scale rose from 5.7 to 6.555. Shields are now about 2.25 blocks tall, 38% larger than first built, and neighbouring shields nearly touch.
  - The raised centre moved from 1.5 to 2.3 model pixels below the side's centre. At a quarter block per pixel, that is 0.2 blocks lower.
  - The lowered centre is unchanged.
  - Updated the [design report](research/ghast-shields-design-2026-12-15.md).
- **Checks.** All five client game tests passed. The front and raised screenshots show the larger shields still separate, and raised shields lower than before. No gameplay code changed.

## 2026-12-15 01:38:41 UTC — Larger shields and a lower raised position

- The owner asked for mounted shields 20% larger, and a slightly lower raised position with the lowered position unchanged.
- **Changes.**
  - The shield scale rose from 4.75 to 5.7, so shields are about 2 blocks tall instead of 1.6.
  - The raised centre moved from the side's centre to 1.5 model pixels below it, about 0.4 blocks.
  - The lowered centre stays 5 pixels below the body's centre, hinged at the top edge as before.
  - Updated the [design report](research/ghast-shields-design-2026-12-15.md), FR-7 and the setup guide's checks.
- **Checks.** All five client game tests passed. The screenshots show three larger shields per side with small gaps between them, and lower raised shields. No server or gameplay code changed. Coverage still depends only on side and third.

## 2026-12-15 01:28:51 UTC — Mounted shields and the raise-shields key

- **Request.** The owner asked for:
  - twelve shield slots, three per side, around the portrait in the equipment screen, with shield icons;
  - mounted shields drawn with the player shield code, patterns included, around the bare bottom of the body and tilted slightly upward;
  - a B key for the pilot to raise them, animated, with no shooting while raised;
  - deflection like a player's shield: per-shield coverage, a shared fast cooldown, the player's block sound and a deflection animation.

  Asked about two points, they chose a map-view slot layout (front at the top) and player-shield wear. Added [FR-7](requirement/functional-requirement.md#fr-7--mounted-shields) and the [design report](research/ghast-shields-design-2026-12-15.md).
- **Design.**
  - A new shared `shield` package. A saved, synced `MOUNTS` attachment holds twelve stacks. A synced, unsaved `GUARD` attachment holds the raise state and last deflection.
  - The menu passes a live attachment view as vanilla's mount container, so vanilla's shift-click logic fills the shield slots.
  - Deflection overrides vanilla's `Entity.deflection` hook, the one the breeze uses, and returns `REVERSE`. The shield's own `BlocksAttacks` gives the block sound, the wear formula and the 5-tick raise delay.
  - Drawing goes through vanilla's `ItemModelResolver` and `ItemStackRenderState`, as a player's held shield does.
- **My choices.**
  - A 5-tick cooldown, matching the raise delay.
  - Projectiles steeper than 75° are uncovered.
  - Only the front rider with a shield can raise, and a new pilot doesn't inherit raised shields.
  - The key is under Gameplay.
  - A 6-tick swing-out recoil with crit particles.
  - An item tag for valid shields.
  - Shields always drop on death.
- **Bugs found.**
  - The first screenshots showed every shield half a unit low, inward and to the right, from vanilla's item-model corner offset. The layer now shifts each shield back.
  - Recoiling shields sank into the body, so they now swing out on their top edge.
  - Turning a no-AI display ghast didn't turn its body on the client, so the test moves the camera instead.
  - The physical arrow test first missed the ghast entirely. The arrow stopped exactly on the hitbox face after one tick, and vanilla's box test misses paths that start on the boundary. The test start is now offset. Real arrows can hit this rarely, with or without shields.
- **Checks.**
  - The full offline build passed: 30 server game tests (6 new), JUnit with 8 new shield tests, NullAway and DocLint.
  - All five client game tests passed. The new one uses real keys: the tooltip, a shift-click, B raising, V blocked, an arrow deflected with wear, and lowering.
  - The screenshots confirm the menu with patterned shields, the lowered, raising, raised, recoiling and lowering poses, and views from the front, left side and corner.
- **Open problems.** These are also listed under [Known shield problems](code-base-setup.md#known-shield-problems) and in the design report.
  - Multiplayer is not tested.
  - Only projectiles are blocked.
  - Wear leaves out Power and critical bonuses, and other mods' projectiles cause no wear.
  - There is no cooldown indicator.
  - A projectile this ghast already deflected passes through on a second contact and still wears the shield.
  - A running hotswap client needs a restart.

## 2026-12-15 00:48:54 UTC — Descend and leave keys for Happy Ghast riders

- **Request.** The owner asked for:
  - a rebindable leave key replacing Shift-to-dismount, with the boarding text naming it;
  - a descend key that mirrors Space's ascent.

  Asked about defaults, they chose Left Shift to descend and Z to leave. Added [FR-6](requirement/functional-requirement.md#fr-6--descend-and-leave-keys) and the [design report](research/rider-controls-design-2026-12-15.md), the first under the new Rule 9.
- **Design.**
  - The server dismounts a rider who sneaks, and it can't tell whether a client has the leave key. So the modded client withholds sneak while riding a Happy Ghast on a server that advertises the new `leave_ghast` channel. Unmodded clients and vanilla servers keep Shift-to-dismount.
  - The leave key sends `LeaveGhastPayload`.
  - Descending subtracts vanilla's jump lift in `getRiddenInput` on the pilot's client, which already owns the ghast's movement, so it needs no packet.
  - Both keys use a Fabric key context active only while riding. It conflicts only with itself, so Shift isn't flagged against Sneak.
  - Three client mixins: the new `KeyboardInputMixin` and `HappyGhastDescendMixin`, and a MixinExtras `@WrapOperation` added to `ClientPacketListenerMixin` for the prompt.
- **My choices.**
  - Both keys under Movement.
  - Leaving works from any seat, and only the pilot can descend.
  - The keys do nothing on servers without the mod.
- **Checks.**
  - The full offline build passed with 24 server game tests, including 2 new ones, plus NullAway and DocLint.
  - All four client game tests passed twice. The new one uses real keys:
    - the prompt reads "Press Z to leave Happy Ghast";
    - Shift doesn't reach the server or dismount;
    - 30 ticks of Space raised the ghast 1.76 blocks, and 30 ticks of Shift lowered it 1.85;
    - Z dismounts on both sides.
  - The screenshot shows the prompt above the hotbar.
- **Note.** The owner's `runClientHotswap` client was running during the tests. The client tests use `build/run/clientGameTest/`, so `run/` was not touched. The new mixins and key bindings register at startup, so that client needs a restart to pick them up.
- **Open problems.** These are also listed under [Known problems](code-base-setup.md#known-problems) in the setup guide and in the [design report](research/rider-controls-design-2026-12-15.md#limits).
  - Multiplayer is not tested.
  - The vanilla-server fallback is reasoned from the code, not tested.
  - The controls screen doesn't flag a riding key that clashes with another in-game key, such as the leave key rebound to V.
  - On a modded server, riders can't sneak, so sneak-plus-use actions are unavailable while riding.
  - With Sneak set to Toggle, a sneak toggled on before boarding resumes after leaving.
  - A running hotswap client can't pick up the new mixins or key bindings without a restart.

## 2026-12-15 00:36:51 UTC — Require a design report for each major design

- Added Rule 9 to the [project rules](project-rule.md) at the owner's request, which gives the explicit consent Rule 1 requires. Each major design now gets a report in `docs/research/` named `<topic>-design-<YYYY-MM-DD>.md`, following Rule 6's format.
- The rule's list of contents is drawn from the three existing design reports: [charged shot](research/charged-shot-design-2026-12-14.md), [forms](research/ghast-forms-design-2026-12-14.md) and [armour](research/ghast-armor-design-2026-12-15.md). They were not revised to match it.
- Updated the agent guide's description of the rules. No code or build changes.

## 2026-12-15 00:22:26 UTC — Happy Ghast armour and equipment screen

- **Request.** The owner asked for Happy Ghast armour in every current armour material, a horse-style equipment screen opened with the inventory key while riding, and damage worked out as for horses and players.
  - In answer to questions, they chose the seven player materials, horse armour protection values, player-style wear, and crafting from 8 material around a harness, with netherite upgraded from diamond.
  - Added [FR-5](requirement/functional-requirement.md#fr-5--armour-and-equipment-screen) and the [design report](research/ghast-armor-design-2026-12-15.md).
- **Design.**
  - The body slot holds the harness, so armour lives in the chest slot. Items bind the material's horse armour stats to that slot, so vanilla's `CombatRules` and `doHurtEquipment` apply unchanged.
  - The screen reuses `HasCustomInventoryScreen`, vanilla's mount screen packet and `AbstractMountInventoryMenu`, through small `ServerPlayer` and `ClientPacketListener` mixins.
  - Worn armour uses vanilla's `SimpleEquipmentLayer` on the `happy_ghast_body` layer, just inside the harness. Leather dyes through vanilla's tint path.
- **Assets.**
  - Original item icons from a generator script.
  - Worn textures painted at run time from each material's vanilla armour colours. A palette fix gave light materials visible outlines.
  - The portrait was scaled down after a screenshot showed only the face.
- **My choices.**
  - Iron chains for the chainmail recipe, since iron ingots would collide with iron armour.
  - The `happy_ghast_armor` slot tag.
  - Chestplate durability.
  - Any rider can open the screen.
  - Dyeable leather.
- **Bug found.** The first test run showed vanilla chestplates fitting the armour slot, because they suit any entity's chest slot. The slot now requires the `superhappyghast:happy_ghast_armor` tag.
  - The same run had two test mistakes. Equipment stats apply on the next tick. One test ghast overlapped the arena wall, so suffocation plus vanilla's damage cooldown hid a point of damage.
- **Checks.**
  - The full build passed with 22 server game tests, JUnit, NullAway and DocLint.
  - The client tests passed: the E key opened the screen, and real shift-clicks equipped and swapped armour.
  - Screenshots confirmed the screen, the diamond, dyed leather and netherite looks, and the harness staying on top.
- **Open.**
  - Multiplayer is not tested.
  - Commands can still put any item in the chest slot.
  - Enchanting, dispensers and right-click equipping are not included.

## 2026-12-14 23:57:27 UTC — Soul fireballs burn with soul fire and leave it on impact

- **Request.** The owner asked to drop the soul flame particle trail, light the soul fireball with soul fire the way a regular fireball burns with fire, and have impacts leave soul fire.
  - I pointed out that vanilla soul fire only survives on soul sand or soul soil. The owner chose to turn the ground under each flame into soul sand, and to raise the soul fireball's damage above a regular fireball's.
- **Changes.**
  - `SoulFireball` now uses the default smoke trail and burns like other fireballs.
  - The client hides vanilla's orange overlay for it and draws the same flame quads with the `soul_fire_0` and `soul_fire_1` sprites through `BillboardProjectileRenderer`.
  - On impact it explodes without vanilla fire. With mob griefing on, about one in three open spots with solid ground within the blast radius gets soul fire, with soul sand placed underneath. `ChargedFireball.explode` is now an overridable step.
- **My choices.**
  - Unbreakable blocks and blocks that hold contents are not turned into soul sand.
  - The damage bonus is 1.5× impact damage. The explosion size is unchanged, so terrain damage doesn't grow too.
- **Checks.**
  - The full build passed with 17 server game tests. The new test fires a full charge into the arena floor. It finds soul fire, soul sand or soil under every flame, and no regular fire, and confirms the 1.5× damage.
  - The client test passed. Screenshots show a motionless soul fireball wrapped in blue flames, and a crater with soul fire on soul sand.
- Multiplayer is still not tested.

## 2026-12-14 23:43:12 UTC — Feeding, bone and dragon ghasts, and favourite riders

- **Request.** The owner asked for:
  - feeding while riding or at the mouth;
  - following the longest recent rider holding food;
  - 64-in-a-row transformations into bone, dragon and normal ghasts, each with its own textures and projectiles;
  - growing particles while feeding;
  - a turning, smoke-covered transformation.

  Added [FR-3 and FR-4](requirement/functional-requirement.md#fr-3--feeding-and-forms), the [design report](research/ghast-forms-design-2026-12-14.md), and updates to the architecture notes, setup guide, README and agent guide.
- **Design.**
  - A `GhastForm` enum owns each form's food, particle and projectile factory.
  - The immutable `GhastFormState` holds all feeding and transformation rules, saved and synced through a Fabric data attachment.
  - A server-only `RideHistory` attachment counts riding per player in minute buckets.
  - `GhastFeeding` handles the use callbacks and the tick logic, and `FavouriteRiderTemptGoal` extends vanilla's tempt goal.
  - The first shared mixin adds the goal and the tick hook. The transformation turn goes through `HappyGhastMouth.bodyToWorld`, so shots follow the mouth.
  - Added `SoulFireball`, `ChargedDragonFireball` (a sibling of vanilla's `DragonFireball`, whose cloud size is fixed), the `SizedProjectile` interface and one billboard renderer.
- **Textures.** `GhastSkinPainter` builds bone and dragon skins, idle and shooting, and the soul fireball texture, at run time from vanilla textures. A scratch preview program tuned them before the game used them. After the first client screenshots showed thin smoke, I made the swap smoke much thicker.
- **My choices**, because the request did not specify them:
  - Snowballs count as food: they heal and break the streak.
  - Food for the current form, or offered during a transformation, is refused and kept.
  - Dragon's breath returns its bottle.
  - Mouth reach is 1 block.
  - The transformation takes 60 ticks.
  - Dragon cloud harm scales with the charge.
  - Following uses the 16-block tempt range and vanilla's 7-block stop distance, and works with a harness.

  All of these are listed in the design report.
- **Checks.**
  - The full build passed with 18 JUnit tests, 16 server game tests, NullAway and DocLint.
  - The client tests passed. A rider fed 64 bone blocks with real right-clicks.
  - Screenshots confirmed the feeding particles, the turn, the smoke cover, the bone and dragon looks and projectiles, and the returned bottles.
  - Mock players are not in the level's player list, so the favourite-rider selection now takes its candidates as a parameter.
- **Owner check.** The owner confirmed in single player that a ghast flies to its favourite rider holding food and that clicking its mouth feeds it.
- **Open.**
  - **Multiplayer is not tested.** Nobody has checked feeding, transformations, form syncing to other players, favourite-rider following or the new projectiles on a dedicated or remote server.
  - The new entities, attachments and payloads require the mod on both sides.

## 2026-12-14 23:10:55 UTC — Enforce null checks in the Gradle build

- The owner asked for null analysis to be activated. VS Code's analysis was already `automatic`. The owner chose to enforce it in Gradle and fail the build. Added Error Prone 2.54.0 with NullAway 0.14.4 through the `net.ltgt.errorprone` 5.2.0 and `net.ltgt.nullaway` 3.3.0 plugins, with versions in `gradle.properties`.
- NullAway runs at ERROR in JSpecify mode, only on `@NullMarked` code. Error Prone's other checks are off. Documented the [choice and verification](research/nullaway-gradle-2026-12-14.md) and added a [Null checking](code-base-setup.md#null-checking) section to the setup guide.
- **Bug found.** `GhastFireballs.aimPoint` returned `null` from a callback that Minecraft declares non-null. It now returns a miss result, as vanilla's `clip` does. Behaviour is unchanged. A game test gained an explicit null check, because NullAway does not understand `assertTrue(hit != null, …)`.
- **Checks.**
  - Temporary methods that dereference a `@Nullable` parameter failed `compileJava` and `compileClientJava`. Removing them restored the build.
  - The full build passed on JDK 25 with JUnit, 7 game tests and DocLint. All four source sets also compiled on the shell's Java 26.0.1.
  - The release JAR contains no checker classes.
- The new dependencies are stored in the user-level Gradle cache, which the owner approved as an exception. The first build needs network access to fetch them. Calls into unannotated JDK and Fabric code remain unchecked.

## 2026-12-14 23:02:34 UTC — Charge shots with a horse-style bar

- The owner asked for a horse-style charge bar. Holding fires bigger, stronger fireballs, and spamming causes a delay with barely harmful shots. They asked to reuse the horse code where possible and to choose the design by OOP principles. Added [FR-2](requirement/functional-requirement.md#fr-2--charged-shot) and the [design report](research/charged-shot-design-2026-12-14.md). Updated the architecture notes, setup guide, README and agent guide.
- **Design decision.** Vanilla cannot be reused directly:
  - Its charge curve is private to `LocalPlayer` and reads only the jump key.
  - `JumpableVehicleBar` requires a jumping mount.
  - Making the Happy Ghast a jumping mount would take over the jump key it uses to fly up.

  Added these classes instead:
  - `charge.ChargeMeter`, the exact horse curve plus a cooldown, and `charge.ChargeIndicator`.
  - `ChargeBar` on vanilla's `ContextualBar` with the jump bar sprites, and `ChargeBarHud` through Fabric's HUD registry.
  - The `FireballStrength` value object, and the new `superhappyghast:charged_fireball` entity extending vanilla `Fireball` with a synced, scaled hitbox and renderer.
- **Tuning.** These values are my choice, because the request gave no numbers:
  - **Tap:** size 0.5, 1 impact damage, no explosion.
  - **Full charge:** size 2, 12 damage, explosion power 3.
  - **Cooldown:** 10 ticks, matching the horse's post-jump delay.
  - Presses during the cooldown are ignored, a deliberate difference from the horse, which restarts the charge. That ignoring is what makes spamming slow and weak.
- **Bug found.** The first client test lost a quick tap. `pressKey` presses and releases within one tick, and the meter only saw `isDown()`. A press queued during the tick now counts as held for that tick, so taps fire the weakest shot.
- JUnit tests now run in `build/junit/`. Fabric Loader treats the working directory as the game folder, and the new tests had created `logs/` at the repository root, which I removed. The empty root `mods/` came from earlier test runs and was left in place.
- Added `@NullMarked` package-info files to every mod package. VS Code's null-analysis warnings dropped to unannotated JDK and Fabric calls. Removed an unused import.
- **Checks.**
  - Ran 11 JUnit tests: the curve against vanilla's formula, peak and drain, cooldown, spam, a held key, a tap, cancelling and strength interpolation.
  - Server game tests now total 7. They show an uncharged shot costing a husk at most 1.5 health, a full charge costing at least 10, and hitboxes matching size.
  - The offline `build` passed with DocLint.
  - The graphical client test passed. It covers a partial charge on the jump bar, a large rising shot at the peak, a tap ignored during the cooldown, and a small tapped shot at a block beyond reach. Screenshots confirmed the bar, the cooldown sprite, the shooting face, and sizes 0.5, 1 and 2 next to a vanilla fireball (size 1 matches).
- **Open.**
  - The server trusts the client's charge, as vanilla does for horse jumps, and does not enforce the cooldown.
  - The charged fireball is a new entity type, so both sides need the mod.
  - Remote multiplayer is untested.
  - The shooting face shows after the shot, not while charging. Showing it during the charge would need a charging-state message to other players.

## 2026-12-14 22:44:18 UTC — Fire from the mouth, aim along the view ray and show the shooting face

- The owner reported that shots appeared to leave the rider's feet. They asked for three changes: shots from the ghast's mouth through its rigid-body transform, a shooting animation using the Ghast's shooting texture, and aim along a view ray instead of the crosshair selection. Updated [FR-1](requirement/functional-requirement.md#defined-requirements), the [architecture notes](architecture/overview.md#mouth-position), the setup guide's manual checks, the README and the agent guide.
- **Bug found.** `LargeFireball`'s constructor snaps the projectile to the ghast's feet. The old code then called `setPos`, which moves only the current position, so the previous position stayed at the feet. Shots also started at the ghast's eye height, inside the body. The fix uses `snapTo` with the mouth position, which sets both positions.
- **Mouth.** Added `HappyGhastMouth`. It derives the mouth from the vanilla model and texture and maps it through translation, body yaw, pitch, roll and scale. Pitch and roll stay zero until the renderer tilts the body. The mouth sits 0.879 blocks up and 2.0 forward, or 0.949 up and 1.875 forward with a harness, because the model shrinks a harnessed body.
- **Aim.** The client now sends an empty request. The server casts the rider's view ray up to 128 blocks against projectile collision shapes, ignoring fluids and entities, and stops at unloaded chunks instead of loading them. The 128-block range is my choice, because the request named no limit. The owner can change `GhastFireballs.AIM_RANGE`.
- **Shooting face.** Added the `ghast_shot` clientbound payload, sent to modded players tracking the ghast. Added a runtime texture that puts `ghast_shooting.png` in the top half of a square image to match the Happy Ghast's texture layout. It reloads with resource packs and ships no Mojang art. Added the project's first mixin, on `HappyGhastRenderer`, which uses Fabric render state data. The face shows for 10 ticks, matching how long a vanilla Ghast shows it while charging.
- **Checks.**
  - Rewrote the server game tests. They check the mouth for both harness states and a turned body, a ray hit 5.6 blocks away (beyond the 4.5-block reach), the look fallback, seat rules and duplicate requests.
  - The first run failed because each test arena is enclosed in barriers about 8 blocks deep, which the long ray hits. Tests now take an internal short aim range or aim downward inside the arena.
  - The offline `build` passed with all five required tests and DocLint.
  - The opt-in graphical client test passed. It checks rising sky and block shots, and that the face turns on and expires. The shooting screenshot shows red eyes, an open mouth and the fireball leaving the lower front face.
- **Not verified.** Remote multiplayer and resource packs that change `ghast_shooting.png` are untested.
- **Compatibility.** The serverbound payload changed shape, so clients and servers must run the same mod version.
- VS Code's null analysis flags unannotated payload and provider code, as with the existing classes. Gradle does not enforce these warnings.

## 2026-12-14 22:23:32 UTC — Hotswap code changes into the dev client

- The owner asked whether code changes reach a running dev client without a restart. They did not. `runClient` has no debugger. Under a debugger, the standard JDK 25 replaced a method body but rejected an added method. Wrote the [hotswap research report](research/hotswap-fabric-26-4-2026-12-14.md).
- Fabric documents hotswapping only for IntelliJ, using JetBrains Runtime with `-XX:+AllowEnhancedClassRedefinition` and the Mixin Java agent. Followed that guidance for VS Code with a [new hotswap section](code-base-setup.md#hotswap-code-changes) in the setup guide.
  - Added [scripts/install-hotswap-jbr.sh](../scripts/install-hotswap-jbr.sh). It pins JBR 25.0.5.1 b635.117 with JetBrains' SHA-512 checksums for both macOS architectures and installs it under the ignored `.gradle/jbr/`, following Rules 7 and 8.
  - Added the Loom run `clientHotswap` (`./gradlew runClientHotswap`). It runs on that JBR with the flag, the Mixin agent from the Gradle cache and a non-suspending debugger on localhost 5005. Its VS Code launch entry is disabled, because VS Code's default JVM rejects the JBR-only flag.
  - Locally added `java.debug.settings.hotCodeReplace: auto` and an **Attach to Minecraft Client (Hotswap)** entry under the ignored `.vscode/`. `./gradlew vscode` kept the attach entry and added a game test launch entry.
- **Checks.**
  - Verified the JBR archive checksum. Reran the installer through its checksum, extraction and cleanup path.
  - On JBR, both a standalone client and `runClientHotswap` applied an added method and its removal through `jdb`. The Mixin agent logged each redefinition.
  - The offline `build` passed with all five required game tests.
- **Not verified.**
  - The VS Code attach and automatic hot code replace were not exercised through the editor interface.
  - The Intel macOS JBR build and resource reloading with F3+T and `/reload` are untested.
- **Incident.** The owner's own `runClient` was running during testing. A Gradle init script meant to give my test client a separate folder had no effect, because Loom sets the working directory itself. For about a minute both clients shared `run/`.
  - The owner's session log up to 22:21 UTC was rotated into `run/logs/2026-12-14-4.log.gz`. Its later output goes to a deleted file, so it is not saved on disk.
  - `latest.log` and `debug.log` now contain test output, and my client rewrote `options.txt` on exit.
  - The setup guide now says to run one client at a time.
- The owner's open client was started from a shell on Java 26.0.1, not the documented JDK 25. It worked, but builds should still use JDK 25.
- Rule 7 and 8 notes. The Mixin agent JAR comes from `~/.gradle`, which is covered by the approved Gradle cache exception. Probe classes and logs stayed in the session's temporary scratch folder, and the probe game folder under `build/tmp/` was deleted.

## 2026-12-14 22:09:07 UTC — Require local project files and isolated setup

- Added Rules 7 and 8 to the [project rules](project-rule.md) with the owner's explicit consent. Project files must stay inside the project directory unless the owner explicitly approves an exception. All setup must happen in an isolated, project-local environment and must not change the computer's global setup.
- Updated the agent guide's rules summary and noted that the existing setup predates these rules. No build, Java or setup changes were made.
- **Approved exceptions to Rules 7 and 8.** At 22:10 UTC the owner explicitly approved keeping these three items, which were set up before the rules. No migration is needed.
  - JDK 25 comes from a global Homebrew install at `/opt/homebrew/opt/openjdk@25`.
  - The Gradle wrapper distribution, dependency caches and Loom's Minecraft files live in the user-level `~/.gradle`.
  - The Java extension pack is installed in a VS Code user profile.
  - These exceptions cover only these items. Any other global or out-of-project change still needs the owner's explicit permission.
- **Known documentation inconsistencies.** The owner said to leave these as they are for now.
  - `introduction.md` has no explicit open-decisions or next-steps section, though Rule 5 asks for both and the README says the guide covers them.
  - Before this entry, the introduction's **Last modified** time (21:23:35 UTC) was older than the 22:05 fireball commit that changed the project's state.
  - [The UMLDoclet evaluation](research/umldoclet-2026-12-14.md) says the download's SHA-512 was verified, but its script and the [setup guide](code-base-setup.md#generate-the-site) check a SHA-256 checksum.

## 2026-12-14 22:05:19 UTC — Add front-seat Happy Ghast fireballs

- Documented [FR-1](requirement/functional-requirement.md#defined-requirements), client and server responsibilities, controls and [manual checks](code-base-setup.md#verify-the-pilot-key). Updated the README and agent guide.
- Added the rebindable **Shoot Happy Ghast Fireball** action under Gameplay. Press V once per shot. The client ignores held repeats and checks the server supports the request.
- The client reports whether it selected a block. The server verifies the front seat, limits each ghast to one shot per tick and traces from the rider's eyes within normal block reach. A miss uses rider yaw and pitch. Vanilla large fireballs start at the ghast's eyes and can cause damage at close range.
- Testing exposed a difference between animated head rotation and the rider's current look direction. The server uses the latter. Fixed the test setup by pinning mock rotation and checking clearance before the shot hits the test arena wall.
- Added isolated Fabric game tests for seat changes, invalid riders, duplicate requests, block aiming, missing blocks and clearing the mount. The offline clean build passed, including JUnit, DocLint and all five required game tests.
- The opt-in graphical client test passed with a held V aimed at the sky and a second press aimed at stone. Remote multiplayer remains untested. Verified the release JAR includes the gameplay classes and translation, excludes game tests and has a matching Javadoc archive. Regenerated the local UMLDoclet site and checked its diagram links.

## 2026-12-14 21:11:31 UTC — Document UMLDoclet generation and viewing

- Added a [macOS walkthrough](code-base-setup.md#generate-and-view-umldoclet-documentation) covering JDK 25, a checksum-verified local JAR cache, regeneration after a clean build, browser navigation and SVG viewing in VS Code.
- Ran the generation commands from the project root. Verified the checksum, both HTML sites and all five embedded UML diagrams. Git ignores the cache and generated site. The standard build remains unchanged.

## 2026-12-14 21:09:37 UTC — Remove the manually maintained class diagram

- Removed the hand-written class diagram at the owner's request. Updated the guides and research notes to point to generated UMLDoclet diagrams. Kept the Mermaid startup sequence.
- Checked local Markdown links and confirmed no references to the deleted file remain. No build or Java changes.

## 2026-12-14 21:05:06 UTC — Exclude generated documentation from version control

- Confirmed that `build/` already excludes Gradle's HTML, SVG previews and archives. Added targeted ignores for exported Javadoc sites, `docs/generated/` and standalone `*-javadoc.jar` files. Updated the README and setup guide with output locations.
- Verified ignore rules with `git check-ignore --no-index`. The Mermaid Markdown, research reports and wrapper JAR remain trackable. No tracked paths match the exclusions. An offline `build --rerun-tasks` passed with DocLint, the discovery test and both class pages in the Javadoc JAR.

## 2026-12-14 21:04:36 UTC — Evaluate UMLDoclet 2.3.4 on JDK 25

- Tested the Maven Central artifact with the combined Gradle Javadoc inputs. Verified its checksum, five SVG files and their HTML embeds. Reproduced the [evaluation recipe](research/umldoclet-2026-12-14.md) on macOS.
- Kept the preview optional under `build/docs/uml/`. The class views describe signatures but omit the client logger usage and Fabric startup sequence. No third-party dependency was added to the standard build.

## 2026-12-14 21:02:13 UTC — Maintain startup and class diagrams in Mermaid

- Added an [initialization sequence](architecture/overview.md) and moved the class diagram out of the research report to keep one maintained copy. Linked both from the agent guide.
- Checked the diagram names and calls against Fabric metadata and the Java sources. Diagrams are maintained by hand when entry points or dependencies change.

## 2026-12-14 21:01:36 UTC — Validate API documentation with DocLint

- Enabled all DocLint groups on the Javadoc task and made error handling explicit. Documented both entry points, their public no-argument constructors and the shared constants. This cleared the six warnings.
- An isolated temporary source with a broken `@link` failed Javadoc as expected. The zsh probe used a reserved variable after that failure, so I inspected the Gradle log and ran the clean offline build separately. Both HTML pages, the Javadoc JAR and the Fabric test passed without documentation warnings.

## 2026-12-14 21:00:48 UTC — Include client classes in the API reference

- Extended Gradle's main Javadoc task with Loom's client sources and compile classpath. The runtime source sets remain separate.
- A clean offline build and discovery test passed. Verified that both initializer pages match the JAR contents and that the test class is absent. Six documentation warnings remain for the two entry points.

## 2026-12-14 21:00:24 UTC — Generate Javadoc on every build

- Enabled `withJavadocJar()` and included the preceding Javadoc research report. Gradle now builds HTML and a separate documentation archive, reusing unchanged outputs.
- Ran `./gradlew --offline clean build` on JDK 25. Verified the index and shared initializer page against the JAR and checked the Fabric test result. Four missing documentation warnings remain. Client coverage follows separately.

## 2026-12-14 20:56 UTC — Evaluate Javadoc and class diagrams

- Added the [research report](research/javadoc-class-diagrams-2026-12-14.md) with a Mermaid diagram of the current initializers. Linked the report from the setup guide and introduction.
- The default Javadoc task covered only shared code and logged four warnings. A temporary Gradle script added client sources and their compile classpath. Verified both pages in the generated HTML and Javadoc JAR. The combined task logged six documentation warnings. The tracked build remains unchanged.
- Checked the diagram against source and compiled dependencies. The initial `jdeps` run could not resolve Fabric interfaces until the Loader JAR was on the classpath. Its multi-release format required `--multi-release 25`. Confirmed local Mermaid support. No third-party tools were installed.

## 2026-12-14 20:50 UTC — Verify Minecraft 26.4 naming and source navigation

- Checked Fabric's Loom and migration guides against the 26.4 build. Added the [mappings report](research/fabric-26-4-mappings-2026-12-14.md) and linked it from setup and the agent guide.
- Verified the client JAR checksum and inspected the Happy Ghast class with JDK 25's `javap`. Readable names were present in both the original game and generated sources. The loader's mappings notice is expected.
- Checked document links and journal order. No build changes were needed.

## 2026-12-14 20:46 UTC — Commit the Fabric 26.4 development environment

- Included the Gradle wrapper, shared and client initializers, mod metadata, client resources, discovery test and Git exclusions. Included the previously approved research rule and all three research reports.
- Verified the Java extension pack installation and the owner's `java.compile.nullAnalysis.mode` setting of `automatic`. Updated the [setup guide](code-base-setup.md) and research notes so a fresh checkout can reproduce the editor configuration. Null analysis runs in VS Code only.
- Ran `./gradlew --offline clean build` on JDK 25. The discovery test passed. Verified Minecraft 26.4 and both entry points in the packaged JAR. Checked documentation links and the staged diff.
- The owner's local EULA setting is true. The server has yet to be tested beyond the EULA prompt. Editor settings, server files, game assets and build outputs stay local.

## 2026-12-14 20:45 UTC — Investigate the Java null analysis prompt

- Added the [null analysis report](research/java-null-analysis-2026-12-14.md) and indexed it in the agent guide. Recommended enabling workspace diagnostics.
- Checked the installed Red Hat Java extension, JSpecify documentation, the mod sources and the generated 26.4 Happy Ghast source. A controlling passenger can be absent. The exact dependency that triggered the notice is unconfirmed.
- No editor settings, Java code or build configuration changed. Verified local documentation links and entry order.

## 2026-12-14 20:41 UTC — Check VS Code support for Minecraft 26.4

- Compared Fabric's VS Code guide and 26.4 release notes with Microsoft's extension list. Documented the [extension check](research/vscode-fabric-26-4-2026-12-14.md) and linked it from setup and the agent guide.
- The Java pack and its relevant components were absent from all seven local VS Code profiles. Verified both Java launch configurations against the project name and Loom file. No extensions were installed or launched.
- Confirmed the owner set `eula=true` locally. The server was not restarted during this check.

## 2026-12-14 20:38 UTC — Set up Fabric for Minecraft Java 26.4

- Recorded the owner's 26.4 decision in [codebase setup](code-base-setup.md), the introduction and README. Added the checksum-verified Gradle 9.8.2 wrapper, Loom 1.19.7, Loader 0.20.1, Fabric API 0.169.4+26.4 and a Java 25 build. Used Homebrew JDK 25.0.2 for this session and left the default Java 26 installation alone.
- Chose `superhappyghast` as the mod ID, `io.github.mcchicken811` as the group and `0.1.0-SNAPSHOT` as the initial development version. Added shared and client initializers, a Fabric Loader discovery test and ignores for generated files. No gameplay logic yet.
- Both the clean build and offline rebuild passed with one test. Checked the JAR's expanded metadata, Java 25 classes and client resources. Generated local Minecraft sources, client assets and VS Code launch configurations.
- The first client run warned about a missing client resource directory. Added an empty English language file and confirmed the warning disappeared. Both client launches logged both initializers and loaded graphics and sound. Stopped each with Ctrl+C (exit 130) before entering a world. Online services returned HTTP 401 and Metal logged rendering warnings. Online play remains untested.
- The server loaded the common initializer, reported missing first-run settings and created `run/server.properties` and `run/eula.txt`. It stopped at the EULA check with `eula=false`. No server world was started.

## 2026-12-14 20:30 UTC — Research Minecraft versions for Fabric development

- Added the [Fabric version comparison](research/fabric-minecraft-versions-2026-12-14.md) and linked it from the agent guide. The report recommends testing 26.4 first. No project version or dependencies were pinned.
- The sandbox blocked the initial Modrinth lookup. Retried with approved network access, matched projects to builds, and checked the result against release-only and newest-project samples. Compared the findings with Fabric API downloads and official release notes.
- Verified the report counts, local links, UTC timestamps and journal order. The sample covers launch week, so player demand remains uncertain.

## 2026-12-14 20:27 UTC — Define the research report format

- Added Rule 6 at the owner's request and indexed `docs/research/` in the agent guide. Each assigned research task gets a separate Markdown report with an opening abstract summarizing the key findings.
- Verified the directory, document links, UTC timestamps and journal order. The directory is empty until the first report is written.

## 2026-12-14 20:24 UTC — Commit the initial project documentation

- Added the project rules, agent guide, setup notes, journal and two requirements documents after the owner's README commit (`3bfe449`). The README now links to the guide.
- Added the owner's rule for a concise introduction. Shortened the guide to highlight the project's status, open decisions and next steps. Updated setup notes to reflect Git tracking on `main`.
- Used blank lines between UTC fields to avoid trailing whitespace. Checked the document index, local links, timestamps, journal order and staged diff. There is no application test suite yet.

## 2026-12-14 20:21 UTC — Add the agent guide and documentation index

- Added [the starting guide](introduction.md) with a reading order, an index of all six documents and a pre-commit checklist.
- Defined the purpose of each requirements document and updated the setup guide. Gameplay behavior and performance targets remain open.
- Checked index coverage, relative links, UTC headers and journal order. No application tests are available yet.

## 2026-12-14 20:16 UTC — Add document timestamps and clarify journal order

- Added the UTC timestamp rule and applied it to all five documents using their filesystem creation times. Both requirements files remain placeholders.
- Clarified where to insert new entries. Checked the timestamps against file metadata and verified that entries run from newest to oldest.

## 2026-12-14 20:13 UTC — Establish the documentation workflow

- Recorded the owner's three [project rules](project-rule.md) and documented the [local environment and project setup](code-base-setup.md). Left both requirements files empty for future specifications.
- Inspected the workspace and checked macOS, CPU architecture, shell, Git, Java, Maven and Gradle availability. Maven runs on Java 25.0.2 while the shell defaults to Java 26.0.1. Gradle was absent from the shell path.
- Git status and history checks failed because the workspace has no Git repository. This entry records the initial setup before the first commit.
- Verified all seven internal links, the three numbered rules, the UTC timestamp format and the empty requirements files. No application build or tests could run because the workspace has no source code, build configuration or test suite.
