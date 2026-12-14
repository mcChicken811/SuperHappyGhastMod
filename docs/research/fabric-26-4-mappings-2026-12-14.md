**Created** 2026-12-14 20:50:31 UTC

**Last modified** 2026-12-14 20:50:40 UTC

# Does Minecraft Java 26.4 need deobfuscation mappings?

## Abstract

**The current build is correctly configured.** Minecraft Java 26.4 includes readable class and method names in the game JAR. Fabric Loom uses them directly. The loader's informational message `Mappings not present!` is expected for this project. No extra mappings dependency or editor extension is needed.

## What changed

[Mojang's announcement](https://www.minecraft.net/en-us/article/removing-obfuscation-in-java-edition) explains two separate changes. In 2019 Mojang began publishing files that translated obfuscated names. Later it stopped obfuscating Java Edition. [Fabric's migration guide](https://docs.fabricmc.net/develop/porting/mappings/) identifies 1.21.11 as the final obfuscated release and 26.1 as the first release with readable names, including parameters.

[Fabric's Loom documentation](https://docs.fabricmc.net/develop/loom/) assigns `net.fabricmc.fabric-loom` to 26.1 and newer. The remapping plugin serves older targets through 1.21.11. [Fabric's 26.4 release notes](https://fabricmc.net/2026/12/08/264.html) use the game's own names and recommend Loom 1.19.

## Project verification

- [build.gradle](../../build.gradle) uses `net.fabricmc.fabric-loom`. [gradle.properties](../../gradle.properties) pins Minecraft 26.4 and Loom 1.19.7. Keep the current dependencies without Yarn or `loom.officialMojangMappings()`.
- The cached 26.4 version metadata lists client and server downloads without separate mapping files. The original client JAR's SHA-1 matched the client checksum in that metadata.
- JDK 25's `javap` found `net.minecraft.world.entity.animal.happyghast.HappyGhast` and `getControllingPassenger()` directly in that client JAR. Loom's generated common sources also contain the same names.
- The local launch log recorded the mappings message at INFO level, followed by successful initialization of both mod entry points.

## Browsing the code

In VS Code, open the Gradle project. When working with a reference to `HappyGhast` in Java code, use **Go to Definition** (F12) on the type. If sources are missing, run `./gradlew genSources` from the repository root and refresh the Gradle project. This task decompiles bytecode into readable Java for navigation. It does not install a naming map. Keep generated game sources in the local cache.
