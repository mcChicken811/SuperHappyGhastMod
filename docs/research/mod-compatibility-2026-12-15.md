**Created** 2026-12-15 08:56:56 UTC

**Last modified** 2026-12-17 01:08:51 UTC

# Compatibility with popular Fabric mods

## Abstract

**The mod works with Sodium, Iris, Lithium and eleven other popular performance and visual mods for Minecraft 26.4.** All server and client game tests pass with them loaded. Comparing screenshots found problems that the tests don't check. This report lists each one and its fix.

## How it was tested

`scripts/install-compat-mods.sh` downloads pinned versions from Modrinth and checks their SHA-512. Gradle then loads them into the same game tests as usual, as the [setup guide](../code-base-setup.md#test-with-other-mods) describes. The screenshots were compared by eye with those taken without other mods.

| Mod | Version | Loaded in |
| --- | --- | --- |
| Lithium | 0.27.0 | Server and client tests |
| FerriteCore | 9.0.0 | Server and client tests |
| Krypton | 0.3.3 | Server and client tests |
| C2ME | 0.4.2-alpha.0.159 | Server tests |
| Sodium | 0.9.4 | Client tests |
| Sodium Extra | 0.9.9 | Client tests |
| Iris | 1.12.4 | Client tests |
| ImmediatelyFast | 1.18.0 | Client tests |
| EntityCulling | 1.12.3 | Client tests |
| MoreCulling | 1.10.0-beta.1 | Client tests |
| LambDynamicLights | 4.14.1 | Deck client test |
| Not Enough Animations | 1.12.8 | Flight client tests |
| 3D Skin Layers | 1.12.0 | Flight client tests |
| Jade | 26.4.1 | Deck client test |

**Shaders.** The whole client suite ran with Iris and Complementary Reimagined r5.10.1, and the deck test also with BSL 10.1.9 and MakeUp UltraFast 9.6b. Fly mode's tilted camera, shields, rockets, ropes and menus looked right. In all three packs, lights on the deck brighten the ghast at night, which the owner asked for. The packs light an entity from its block light, so the mod needs no code for Iris.

**Pilot's camera.** Added later. Its two client tests and the deck test passed with Sodium, Iris and Complementary at once. Other camera mods are untested. `pilotCamera` turns it off ([design](pilot-camera-design-2026-12-15.md)).

**Fly mode's crosshair.** Added later, and drawn with vanilla's invert blend. Its client test compares every pixel with what is behind it. It passed exactly with Sodium and ImmediatelyFast, which batches HUD drawing. With Iris and Complementary added it passed with a wider tolerance, because the shaders' smoothing changes the picture between two frames. Those lines are hard to see on sunlit stone ([how visible](ghast-flight-modes-design-2026-12-15.md#verification)).

**Building, collision and hover steering.** Added later. The deck, collision, camera, hover and seat client tests passed with Sodium, Iris, Lithium, ImmediatelyFast, EntityCulling, MoreCulling and Complementary at once. All 101 server tests passed with Lithium, C2ME, FerriteCore and Krypton.

**Worn armour layer.** Added later. Both armour client tests passed with Sodium, Iris, ImmediatelyFast, EntityCulling and Complementary at once ([design](ghast-armor-design-2026-12-15.md#the-worn-layer)).

**Moving camera, inverted crosshair and armour layer.** Added later. Merged, their client tests and those of building, collision and flight passed with Sodium, Iris, Lithium, ImmediatelyFast, EntityCulling, MoreCulling and Complementary at once.

**Light between deck blocks.** Added later. Its client test passed with Sodium, Iris and each of the three packs, and the deck test with those, ImmediatelyFast, EntityCulling, MoreCulling and Complementary. With LambDynamicLights it fails, as described [below](#known-issue-with-lambdynamiclights).

**Together.** With all fifteen mods and Complementary at once, the deck, flight, shield and armour client tests passed, and so did every server test.

**Redstone, explosions and sculk sensors.** Added later. Their server tests passed with Lithium, C2ME, Krypton and FerriteCore, and their client test with Lithium, Sodium and Iris ([design](deck-vanilla-parity-design-2026-12-17.md#verification)).

## Support added

**LambDynamicLights** lets moving things light the world. With it installed, deck blocks also light the ground and walls around the ghast, with or without shaders. `LambDynamicLightsSupport` tells it how bright the ghast is. Only that mod loads the class, and the mod is not needed otherwise.

## Problems found and fixed

| With | Problem | Cause | Fix |
| --- | --- | --- | --- |
| Sodium | No cracks on a deck block while it is mined | Vanilla draws the cracks in the same pass as a deck block. Sodium's order within the pass differs, and the block covered them. | The cracks are drawn in a later pass. |
| MoreCulling | No text on deck signs | It hides the text of signs that face away from the camera, judging by the sign's position. A deck sign's position is its virtual one, far above the world. | An optional mixin, `MoreCullingMixin`, keeps deck signs' text. |
| Lithium | Players and mobs would walk through blocks on a ghast | It replaces vanilla's movement and free space checks with code that only knows whole entities. | `EntityOnDeckMixin` and `LevelNoCollisionMixin` add the blocks to both. |
| Lithium | Hoppers on a ghast didn't pick up dropped items | It watches only the hopper's own position, which is a virtual one. | `HopperBlockEntityMixin` looks at the ghast. |
| Lithium | Redstone dust on a ghast never got power. Found by the owner. | It reads the blocks around dust from the chunk instead of the level. | `LevelChunkMixin` lets chunks answer for a ghast's blocks. |

## Known issue with LambDynamicLights

With LambDynamicLights 4.14.1, light on a ghast doesn't fade as it should. Seen on 2026-12-17 in the `decklight` client test, with one lantern on the ghast at night:

- **The ghast is fully lit.** That mod raises any light source to its own level, and `LambDynamicLightsSupport` registers the ghast as the source.
- **Its blocks hardly get darker** away from the lantern. The mod's own light map is right, because the test's comparison with the world passed. The extra light is added when the blocks are drawn. Exactly how wasn't found out.

The test stops at the ghast's brightness, so it fails with that mod. Registering each glowing block as a light of its own, instead of the whole ghast, might fix both. That wasn't tried.

## Limits

- Only the versions above were tested, on one Mac with an Apple M2.
- The tests never showed Jade's tooltip, so how it labels deck blocks is unknown.
- Multiplayer with other mods is untested.
- ModernFix, Continuity and AppleSkin had no version for 26.4 on 2026-12-15.
