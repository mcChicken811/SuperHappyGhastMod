**Created** 2026-12-15 08:56:56 UTC

**Last modified** 2026-12-15 09:01:22 UTC

# Compatibility with popular Fabric mods

## Abstract

**The mod works with Sodium, Iris, Lithium and nine other popular performance and visual mods for Minecraft 26.4.** All server and client game tests pass with them loaded. Comparing screenshots found problems that the tests don't check. This report lists each one and its fix.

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

## Problems found and fixed

| With | Problem | Cause | Fix |
| --- | --- | --- | --- |
| Sodium | No cracks on a deck block while it is mined | Vanilla draws the cracks in the same pass as a deck block. Sodium's order within the pass differs, and the block covered them. | The cracks are drawn in a later pass. |
| MoreCulling | No text on deck signs | It hides the text of signs that face away from the camera, judging by the sign's position. A deck sign's position is its virtual one, far above the world. | An optional mixin keeps deck signs' text. |

## Limits

- Only the versions above were tested, on one Mac with an Apple M2.
